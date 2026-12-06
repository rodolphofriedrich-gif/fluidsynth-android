#include "synth_engine.h"
#include <fluidsynth/mod.h>
#include <fluidsynth/sfont.h>
#include <fluidsynth/voice.h>
#include <algorithm>
#include <cstring>
#include <cmath>

SynthEngine& SynthEngine::instance() {
    static SynthEngine engine;
    return engine;
}

bool SynthEngine::initialize() {
    std::lock_guard<std::mutex> lock(mutex_);
    if (synth_) return true;
    soundfontIds_.fill(FLUID_FAILED);
    enabled_.fill(true);
    bankMsb_.fill(0);
    bankLsb_.fill(0);
    programs_.fill(0);
    channelVolumes_.fill(127);
    coarseTune_.fill(0);
    fineTune_.fill(0.0f);
    filterCutoffHz_.fill(20000.0f); filterResonance_.fill(0.0f);
    envelopeAttack_.fill(0.01f); envelopeDecay_.fill(0.1f);
    envelopeSustain_.fill(100.0f); envelopeRelease_.fill(0.1f);
    lfoRateHz_.fill(8.176f); lfoDepthCents_.fill(0.0f);
    reverbSend_.fill(0); chorusSend_.fill(0);
    for (auto& p : cs80Params_) p = {0.f,0.f,0.f,0.f,0.01f,0.1f,100.f,0.1f,0.f,0.f,0.f,0.f,0.f,0.f,8.176f,0.f};
    settings_ = new_fluid_settings();
    if (!settings_) return false;
    fluid_settings_setnum(settings_, "synth.sample-rate", 48000.0);
    fluid_settings_setint(settings_, "synth.polyphony", 512);
    fluid_settings_setnum(settings_, "synth.gain", 0.7);
    fluid_settings_setint(settings_, "synth.reverb.active", 1);
    fluid_settings_setint(settings_, "synth.chorus.active", 1);
    synth_ = new_fluid_synth(settings_);
    if (!synth_) {
        delete_fluid_settings(settings_);
        settings_ = nullptr;
        return false;
    }
    for (int channel = 0; channel < 16; ++channel) {
        modulationMatrix_[channel].fill(0.0f);
        pendingPreviousModulationMatrix_[channel].fill(0.0f);
        pendingModulationMatrixUpdate_[channel] = false;
        for (int gate = 0; gate < 16; ++gate) {
            fluid_synth_cc(synth_, channel, 102 + gate, gate == channel ? 127 : 0);
        }
    }
    return true;
}

void SynthEngine::setReverb(double roomSize, double damping, double width, double level) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (synth_) fluid_synth_set_reverb(synth_, roomSize, damping, width, level);
}
void SynthEngine::setChorus(int voices, double level, double speed, double depthMs) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (synth_) fluid_synth_set_chorus(synth_, voices, level, speed, depthMs, FLUID_CHORUS_MOD_SINE);
}
void SynthEngine::setReverbActive(bool active) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (synth_) fluid_synth_set_reverb_on(synth_, active ? 1 : 0);
}
void SynthEngine::setChorusActive(bool active) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (synth_) fluid_synth_set_chorus_on(synth_, active ? 1 : 0);
}

bool SynthEngine::setPolyphony(int voices) {
    voices = std::clamp(((voices + 4) / 8) * 8, 8, 2048);
    std::lock_guard<std::mutex> lock(mutex_);
    if (!synth_) return false;
    return fluid_synth_set_polyphony(synth_, voices) == FLUID_OK;
}

int SynthEngine::loadSoundFontForChannel(const std::string& path, int channel) {
    if (channel < 0 || channel >= 16 || path.empty()) return FLUID_FAILED;

    // Serialize loads so concurrent channel requests cannot import the same path twice.
    // SF2 parsing happens in a persistent staging synth, outside the live audio mutex.
    // The staging synth must outlive transferred SoundFonts: their file callbacks point
    // to its loader and may be used later when presets/samples are requested.
    std::lock_guard<std::mutex> loadLock(soundFontLoadMutex_);

    {
        std::lock_guard<std::mutex> lock(mutex_);
        if (!synth_) return FLUID_FAILED;
        const auto cached = pathToId_.find(path);
        if (cached != pathToId_.end()) {
            const int id = cached->second;
            ++idReferences_[id];
            if (fluid_synth_program_select(synth_, channel, id, 0, 0) != FLUID_OK) {
                releaseSoundFont(id);
                return FLUID_FAILED;
            }

            fluid_synth_cc(synth_, channel, 7, channelVolumes_[channel]);
            const int oldId = soundfontIds_[channel];
            soundfontIds_[channel] = id;
            bankMsb_[channel] = 0;
            bankLsb_[channel] = 0;
            programs_[channel] = 0;
            if (oldId >= 0) releaseSoundFont(oldId);
            enabled_[channel] = true;
            applyTrackTuning(channel);
            applyTrackFilterAdsr(channel);
            applyTrackLfo(channel);
            applyTrackEffectSends(channel);
            applyTrackCs80(channel);
            return id;
        }
    }

    if (!stagingSynth_) {
        stagingSettings_ = new_fluid_settings();
        if (!stagingSettings_) return FLUID_FAILED;
        fluid_settings_setnum(stagingSettings_, "synth.sample-rate", 48000.0);
        fluid_settings_setint(stagingSettings_, "synth.polyphony", 1);
        fluid_settings_setint(stagingSettings_, "synth.reverb.active", 0);
        fluid_settings_setint(stagingSettings_, "synth.chorus.active", 0);
        stagingSynth_ = new_fluid_synth(stagingSettings_);
        if (!stagingSynth_) {
            delete_fluid_settings(stagingSettings_);
            stagingSettings_ = nullptr;
            return FLUID_FAILED;
        }
    }

    const int stagingId = fluid_synth_sfload(stagingSynth_, path.c_str(), 0);
    if (stagingId == FLUID_FAILED) return FLUID_FAILED;

    fluid_sfont_t* stagedSoundFont = fluid_synth_get_sfont_by_id(stagingSynth_, stagingId);
    if (!stagedSoundFont
            || fluid_synth_remove_sfont(stagingSynth_, stagedSoundFont) != FLUID_OK) {
        return FLUID_FAILED;
    }

    // The detached SoundFont retains its loader callbacks. The persistent staging
    // synth remains alive until shutdown so those callbacks never dangle.
    std::lock_guard<std::mutex> lock(mutex_);
    if (!synth_) {
        delete_fluid_sfont(stagedSoundFont);
        return FLUID_FAILED;
    }

    const int newId = fluid_synth_add_sfont(synth_, stagedSoundFont);
    if (newId == FLUID_FAILED) {
        delete_fluid_sfont(stagedSoundFont);
        return FLUID_FAILED;
    }

    pathToId_[path] = newId;
    idReferences_[newId] = 1;

    // fluid_synth_add_sfont() resets channel program assignments. Restore every
    // previously loaded channel before assigning the new SoundFont.
    for (int existingChannel = 0; existingChannel < 16; ++existingChannel) {
        const int existingId = soundfontIds_[existingChannel];
        if (existingId < 0) {
            // add_sfont() may assign the new SoundFont's default preset to
            // previously empty channels. Keep those channels explicitly unassigned.
            fluid_synth_unset_program(synth_, existingChannel);
            continue;
        }

        const int bank = (bankMsb_[existingChannel] << 7) | bankLsb_[existingChannel];
        if (fluid_synth_program_select(synth_, existingChannel, existingId,
                bank, programs_[existingChannel]) != FLUID_OK) {
            // Never leave a channel playing an accidental fallback preset.
            fluid_synth_unset_program(synth_, existingChannel);
            continue;
        }
        fluid_synth_cc(synth_, existingChannel, 7, channelVolumes_[existingChannel]);
        fluid_synth_cc(synth_, existingChannel, 91, reverbSend_[existingChannel]);
        fluid_synth_cc(synth_, existingChannel, 93, chorusSend_[existingChannel]);
        for (int gate = 0; gate < 16; ++gate) {
            fluid_synth_cc(synth_, existingChannel, 102 + gate,
                    gate == existingChannel ? 127 : 0);
        }
        applyTrackTuning(existingChannel);
        applyTrackFilterAdsr(existingChannel);
        applyTrackLfo(existingChannel);
        applyTrackEffectSends(existingChannel);
        applyTrackCs80(existingChannel);
        if (!enabled_[existingChannel]) fluid_synth_all_sounds_off(synth_, existingChannel);
    }

    if (fluid_synth_program_select(synth_, channel, newId, 0, 0) != FLUID_OK) {
        releaseSoundFont(newId);
        return FLUID_FAILED;
    }

    fluid_synth_cc(synth_, channel, 7, channelVolumes_[channel]);
    const int oldId = soundfontIds_[channel];
    soundfontIds_[channel] = newId;
    bankMsb_[channel] = 0;
    bankLsb_[channel] = 0;
    programs_[channel] = 0;
    if (oldId >= 0) releaseSoundFont(oldId);
    enabled_[channel] = true;
    applyTrackTuning(channel);
    applyTrackFilterAdsr(channel);
    applyTrackLfo(channel);
    applyTrackEffectSends(channel);
    applyTrackCs80(channel);
    return newId;
}

std::vector<SoundFontPreset> SynthEngine::listPresets(const std::string& path) {
    std::vector<SoundFontPreset> result;
    if (path.empty()) return result;

    // Preset enumeration uses an isolated, temporary synth. Loading or walking
    // a large SF2 therefore never acquires the live audio engine mutex.
    fluid_settings_t* listingSettings = new_fluid_settings();
    if (!listingSettings) return result;

    fluid_settings_setnum(listingSettings, "synth.sample-rate", 48000.0);
    fluid_settings_setint(listingSettings, "synth.polyphony", 16);
    fluid_settings_setint(listingSettings, "synth.reverb.active", 0);
    fluid_settings_setint(listingSettings, "synth.chorus.active", 0);

    fluid_synth_t* listingSynth = new_fluid_synth(listingSettings);
    if (!listingSynth) {
        delete_fluid_settings(listingSettings);
        return result;
    }

    const int id = fluid_synth_sfload(listingSynth, path.c_str(), 0);
    if (id != FLUID_FAILED) {
        fluid_sfont_t* soundfont = fluid_synth_get_sfont_by_id(listingSynth, id);
        if (soundfont) {
            fluid_sfont_iteration_start(soundfont);
            fluid_preset_t* preset = nullptr;
            while ((preset = fluid_sfont_iteration_next(soundfont)) != nullptr) {
                const char* name = fluid_preset_get_name(preset);
                result.push_back({
                    fluid_preset_get_banknum(preset),
                    fluid_preset_get_num(preset),
                    name ? name : "Preset sem nome"
                });
            }
        }
    }

    delete_fluid_synth(listingSynth);
    delete_fluid_settings(listingSettings);
    return result;
}
bool SynthEngine::selectPreset(int channel, int bank, int program) {
    if (channel < 0 || channel >= 16 || bank < 0 || program < 0 || program > 127) return false;
    std::lock_guard<std::mutex> lock(mutex_);
    if (!synth_ || soundfontIds_[channel] < 0) return false;
    if (fluid_synth_program_select(synth_, channel, soundfontIds_[channel], bank, program) != FLUID_OK) return false;
    bankMsb_[channel] = (bank >> 7) & 0x7f; bankLsb_[channel] = bank & 0x7f; programs_[channel] = program;
    fluid_synth_cc(synth_, channel, 7, channelVolumes_[channel]);
    applyTrackTuning(channel);
    applyTrackFilterAdsr(channel);
    applyTrackLfo(channel);
    applyTrackEffectSends(channel);
    applyTrackCs80(channel);
    return true;
}
void SynthEngine::releaseSoundFont(int id) {
    auto it = idReferences_.find(id);
    if (it == idReferences_.end()) return;
    if (--it->second <= 0) {
        for (auto path = pathToId_.begin(); path != pathToId_.end();) {
            if (path->second == id) path = pathToId_.erase(path);
            else ++path;
        }
        idReferences_.erase(it);
        // The ID is no longer assigned to any channel; avoid resetting every other channel's preset.
        if (synth_) fluid_synth_sfunload(synth_, id, 0);
    }
}

void SynthEngine::setTrackEnabled(int channel, bool enabled) {
    if (channel < 0 || channel >= 16) return;
    std::lock_guard<std::mutex> lock(mutex_);
    if (!synth_) return;
    if (!enabled) {
        fluid_synth_cc(synth_, channel, 64, 0);
        fluid_synth_all_sounds_off(synth_, channel);
    }
    enabled_[channel] = enabled;
}

void SynthEngine::setTrackVolume(int channel, int volume) {
    if (channel < 0 || channel >= 16) return;
    volume = std::clamp(volume, 0, 100);
    std::lock_guard<std::mutex> lock(mutex_);
    if (!synth_) return;
    const int midiVolume = (volume * 127 + 50) / 100;
    channelVolumes_[channel] = midiVolume;
    fluid_synth_cc(synth_, channel, 7, midiVolume);
}

void SynthEngine::applyTrackTuning(int channel) {
    if (!synth_ || channel < 0 || channel >= 16) return;
    fluid_synth_set_gen(synth_, channel, GEN_COARSETUNE,
            static_cast<float>(coarseTune_[channel]));
    fluid_synth_set_gen(synth_, channel, GEN_FINETUNE, fineTune_[channel]);
}

void SynthEngine::applyTrackFilterAdsr(int channel) {
    if (!synth_ || channel < 0 || channel >= 16) return;

    // UI defaults are neutral. Convert each control to a relative offset so an
    // untouched control contributes exactly zero and preserves the SF2 preset.
    const auto timecentsDelta = [](float value, float neutralValue) {
        const float safeValue = std::max(value, 0.001f);
        const float safeNeutral = std::max(neutralValue, 0.001f);
        return 1200.0f * std::log2(safeValue / safeNeutral);
    };
    fluid_synth_set_gen(synth_, channel, GEN_FILTERFC,
            1200.0f * std::log2(filterCutoffHz_[channel] / 20000.0f));
    fluid_synth_set_gen(synth_, channel, GEN_FILTERQ, filterResonance_[channel] * 9.6f);
    fluid_synth_set_gen(synth_, channel, GEN_VOLENVATTACK,
            timecentsDelta(envelopeAttack_[channel], 0.01f));
    fluid_synth_set_gen(synth_, channel, GEN_VOLENVDECAY,
            timecentsDelta(envelopeDecay_[channel], 0.1f));
    fluid_synth_set_gen(synth_, channel, GEN_VOLENVSUSTAIN,
            (100.0f - envelopeSustain_[channel]) * 14.4f);
    fluid_synth_set_gen(synth_, channel, GEN_VOLENVRELEASE,
            timecentsDelta(envelopeRelease_[channel], 0.1f));
}

bool SynthEngine::setTrackFilterAdsr(int channel, float cutoffHz, float resonance,
        float attackSeconds, float decaySeconds, float sustainPercent, float releaseSeconds) {
    if (channel < 0 || channel >= 16) return false;
    std::lock_guard<std::mutex> lock(mutex_);
    filterCutoffHz_[channel] = std::clamp(cutoffHz, 20.0f, 20000.0f);
    filterResonance_[channel] = std::clamp(resonance, 0.0f, 100.0f);
    envelopeAttack_[channel] = std::clamp(attackSeconds, 0.001f, 10.0f);
    envelopeDecay_[channel] = std::clamp(decaySeconds, 0.001f, 10.0f);
    envelopeSustain_[channel] = std::clamp(sustainPercent, 0.0f, 100.0f);
    envelopeRelease_[channel] = std::clamp(releaseSeconds, 0.001f, 10.0f);
    if (!synth_) return false;
    applyTrackFilterAdsr(channel);
    return true;
}

bool SynthEngine::setTrackLfo(int channel, float rateHz, float depthCents) {
    if (channel < 0 || channel >= 16) return false;
    std::lock_guard<std::mutex> lock(mutex_);
    lfoRateHz_[channel] = std::clamp(rateHz, 0.1f, 20.0f);
    lfoDepthCents_[channel] = std::clamp(depthCents, 0.0f, 100.0f);
    if (!synth_) return false;
    applyTrackLfo(channel);
    return true;
}

void SynthEngine::applyTrackLfo(int channel) {
    if (!synth_ || channel < 0 || channel >= 16) return;
    // The neutral UI rate is 8.176 Hz, so the default produces a zero generator offset.
    const float frequencyOffset = 1200.0f * std::log2(lfoRateHz_[channel] / 8.176f);
    fluid_synth_set_gen(synth_, channel, GEN_MODLFOFREQ, frequencyOffset);
    // Zero depth is also neutral and leaves the preset's own modulation routing unchanged.
    fluid_synth_set_gen(synth_, channel, GEN_MODLFOTOPITCH, lfoDepthCents_[channel]);
}

bool SynthEngine::setTrackCs80(int channel, const std::array<float, 16>& parameters) {
    if (channel < 0 || channel >= 16) return false;
    static const float minimum[16] = {0.f,0.f,0.f,0.f,0.001f,0.001f,0.f,0.001f,-12000.f,-2400.f,-12000.f,-960.f,0.f,0.f,0.1f,0.f};
    static const float maximum[16] = {5.f,5.f,5.f,5.f,10.f,10.f,100.f,10.f,12000.f,2400.f,12000.f,960.f,5.f,5.f,20.f,1200.f};
    std::lock_guard<std::mutex> lock(mutex_);
    for (int i=0;i<16;i++) {
        const float value=std::isfinite(parameters[static_cast<size_t>(i)])?parameters[static_cast<size_t>(i)]:0.f;
        cs80Params_[channel][static_cast<size_t>(i)]=std::clamp(value,minimum[i],maximum[i]);
    }
    if(!synth_)return false;
    applyTrackCs80(channel); return true;
}

bool SynthEngine::setTrackModulationMatrix(int channel, const std::array<float, 12>& parameters) {
    if (channel < 0 || channel >= 16) return false;
    std::lock_guard<std::mutex> lock(mutex_);
    const auto previous = modulationMatrix_[channel];
    for (int route = 0; route < 4; ++route) {
        const size_t offset = static_cast<size_t>(route * 3);
        modulationMatrix_[channel][offset] = parameters[offset] >= 0.5f ? 1.0f : 0.0f;
        const int source = static_cast<int>(std::lround(parameters[offset + 1]));
        const bool validSource = source == 0 || source == 1 || source == 2 || source == 3
                || source == 4 || source == 101 || source == 102 || source == 104
                || source == 111 || source == 174;
        modulationMatrix_[channel][offset + 1] = validSource ? static_cast<float>(source) : 0.0f;
        const float amount = std::isfinite(parameters[offset + 2]) ? parameters[offset + 2] : 0.0f;
        modulationMatrix_[channel][offset + 2] = std::clamp(amount, -100.0f, 100.0f);
    }
    if (!synth_) return false;
    applyTrackModulationMatrix(channel, previous);
    if (!pendingModulationMatrixUpdate_[channel]) {
        pendingPreviousModulationMatrix_[channel] = previous;
    }

    // Prepare modulator objects on the control thread. The render path only
    // copies these objects into active voices and performs no heap allocation.
    for (int route = 0; route < 4; ++route) {
        delete_fluid_mod(pendingOldMatrixMods_[channel][route]);
        delete_fluid_mod(pendingNewMatrixMods_[channel][route]);
        pendingOldMatrixMods_[channel][route] = nullptr;
        pendingNewMatrixMods_[channel][route] = nullptr;
    }

    static const int destinations[4] = {
        GEN_FILTERFC, GEN_PITCH, GEN_PAN, GEN_ATTENUATION
    };
    static const double amountRanges[4] = {1200.0, 1200.0, 500.0, 960.0};
    const auto makeModulator = [](int sourceCode, int gateController,
            int destination, double amount) -> fluid_mod_t* {
        int source = sourceCode;
        int sourceFlags = 0;
        if (sourceCode >= 100) {
            source = sourceCode - 100;
            sourceFlags = FLUID_MOD_CC;
        } else {
            static const int generalSources[5] = {
                FLUID_MOD_VELOCITY, FLUID_MOD_KEY, FLUID_MOD_KEYPRESSURE,
                FLUID_MOD_CHANNELPRESSURE, FLUID_MOD_PITCHWHEEL
            };
            if (sourceCode < 0 || sourceCode >= 5) return nullptr;
            source = generalSources[sourceCode];
            if (sourceCode == 4) sourceFlags = FLUID_MOD_BIPOLAR;
        }
        fluid_mod_t* mod = new_fluid_mod();
        if (!mod) return nullptr;
        fluid_mod_set_source1(mod, source, sourceFlags);
        fluid_mod_set_source2(mod, gateController, FLUID_MOD_CC);
        fluid_mod_set_dest(mod, destination);
        fluid_mod_set_amount(mod, amount);
        return mod;
    };

    const auto& pendingPrevious = pendingPreviousModulationMatrix_[channel];
    const auto& current = modulationMatrix_[channel];
    const int gateController = 102 + channel;
    for (int route = 0; route < 4; ++route) {
        const size_t offset = static_cast<size_t>(route * 3);
        const bool wasActive = pendingPrevious[offset] >= 0.5f
                && std::abs(pendingPrevious[offset + 2]) >= 0.001f;
        const bool isActive = current[offset] >= 0.5f
                && std::abs(current[offset + 2]) >= 0.001f;
        const int oldCode = static_cast<int>(std::lround(pendingPrevious[offset + 1]));
        const int newCode = static_cast<int>(std::lround(current[offset + 1]));
        const bool sameIdentity = wasActive && isActive && oldCode == newCode;

        if (wasActive && !sameIdentity) {
            pendingOldMatrixMods_[channel][route] = makeModulator(oldCode,
                    gateController, destinations[route], 0.0);
        }
        if (isActive) {
            pendingNewMatrixMods_[channel][route] = makeModulator(newCode,
                    gateController, destinations[route],
                    current[offset + 2] * amountRanges[route] / 100.0);
        }
    }
    pendingModulationMatrixUpdate_[channel] = true;
    return true;
}

void SynthEngine::applyTrackModulationMatrix(
        int channel, const std::array<float, 12>& previous) {
    if (!synth_ || channel < 0 || channel >= 16) return;
    static const int destinations[4] = {GEN_FILTERFC, GEN_PITCH, GEN_PAN, GEN_ATTENUATION};
    static const double amountRanges[4] = {1200.0, 1200.0, 500.0, 960.0};
    const auto& current = modulationMatrix_[channel];
    const int gateController = 102 + channel;

    for (int route = 0; route < 4; ++route) {
        const size_t offset = static_cast<size_t>(route * 3);
        const bool wasActive = previous[offset] >= 0.5f
                && std::abs(previous[offset + 2]) >= 0.001f;
        const bool isActive = current[offset] >= 0.5f
                && std::abs(current[offset + 2]) >= 0.001f;
        const int oldCode = static_cast<int>(std::lround(previous[offset + 1]));
        const int newCode = static_cast<int>(std::lround(current[offset + 1]));
        const bool sameIdentity = wasActive && isActive && oldCode == newCode;

        if (wasActive && !sameIdentity) {
            fluid_mod_t* oldMod = new_fluid_mod();
            if (oldMod) {
                int oldSource = oldCode;
                int oldFlags = 0;
                if (oldCode >= 100) {
                    oldSource = oldCode - 100;
                    oldFlags = FLUID_MOD_CC;
                } else {
                    static const int generalSources[5] = {
                        FLUID_MOD_VELOCITY, FLUID_MOD_KEY, FLUID_MOD_KEYPRESSURE,
                        FLUID_MOD_CHANNELPRESSURE, FLUID_MOD_PITCHWHEEL
                    };
                    if (oldCode >= 0 && oldCode < 5) oldSource = generalSources[oldCode];
                    if (oldCode == 4) oldFlags = FLUID_MOD_BIPOLAR;
                }
                fluid_mod_set_source1(oldMod, oldSource, oldFlags);
                fluid_mod_set_source2(oldMod, gateController, FLUID_MOD_CC);
                fluid_mod_set_dest(oldMod, destinations[route]);
                fluid_synth_remove_default_mod(synth_, oldMod);
                delete_fluid_mod(oldMod);
            }
        }

        if (!isActive) continue;

        int source = newCode;
        int sourceFlags = 0;
        if (newCode >= 100) {
            source = newCode - 100;
            sourceFlags = FLUID_MOD_CC;
        } else {
            static const int generalSources[5] = {
                FLUID_MOD_VELOCITY, FLUID_MOD_KEY, FLUID_MOD_KEYPRESSURE,
                FLUID_MOD_CHANNELPRESSURE, FLUID_MOD_PITCHWHEEL
            };
            if (newCode < 0 || newCode >= 5) continue;
            source = generalSources[newCode];
            if (newCode == 4) sourceFlags = FLUID_MOD_BIPOLAR;
        }

        fluid_mod_t* mod = new_fluid_mod();
        if (!mod) continue;
        fluid_mod_set_source1(mod, source, sourceFlags);
        // CC 102-117 are reserved internally as channel gates. This lets a
        // global FluidSynth default modulator act on only its owning MIDI channel.
        fluid_mod_set_source2(mod, gateController, FLUID_MOD_CC);
        fluid_mod_set_dest(mod, destinations[route]);
        fluid_mod_set_amount(mod, current[offset + 2] * amountRanges[route] / 100.0);
        const int result = fluid_synth_add_default_mod(synth_, mod, FLUID_SYNTH_OVERWRITE);
        delete_fluid_mod(mod);
        if (result != FLUID_OK) {
            // Keep the remaining routes independent if a modulator allocation fails.
            continue;
        }
    }
}

void SynthEngine::applyPendingModulationMatrixToVoices() {
    if (!synth_) return;

    bool hasPendingUpdate = false;
    for (bool pending : pendingModulationMatrixUpdate_) {
        if (pending) {
            hasPendingUpdate = true;
            break;
        }
    }
    if (!hasPendingUpdate) return;

    // The list and per-voice APIs run on the synthesis thread. A fixed-size
    // buffer avoids heap allocation in the real-time render path.
    std::array<fluid_voice_t*, 2049> voices{};
    const int voiceCapacity = std::clamp(fluid_synth_get_polyphony(synth_), 1, 2048);
    fluid_synth_get_voicelist(synth_, voices.data(), voiceCapacity, -1);

    for (int channel = 0; channel < 16; ++channel) {
        if (!pendingModulationMatrixUpdate_[channel]) continue;

        for (fluid_voice_t* voice : voices) {
            if (!voice) break;
            if (fluid_voice_get_channel(voice) != channel) continue;

            for (int route = 0; route < 4; ++route) {
                fluid_mod_t* oldMod = pendingOldMatrixMods_[channel][route];
                fluid_mod_t* newMod = pendingNewMatrixMods_[channel][route];
                if (oldMod) fluid_voice_add_mod(voice, oldMod, FLUID_VOICE_OVERWRITE);
                if (newMod) fluid_voice_add_mod(voice, newMod, FLUID_VOICE_OVERWRITE);
            }
        }
        pendingModulationMatrixUpdate_[channel] = false;
    }
}

void SynthEngine::applyTrackCs80(int channel) {
    if (!synth_ || channel < 0 || channel >= 16) return;
    const auto& p = cs80Params_[channel];

    // Delay controls use zero as their neutral value (the SF2 default is
    // -12000 timecents). Positive values are converted to offsets from that default.
    const auto delayOffset = [](float seconds) {
        if (seconds <= 0.0001f) return 0.0f;
        return 1200.0f * std::log2(std::max(seconds, 0.001f)) + 12000.0f;
    };
    // Attack, decay and release controls are relative to their UI defaults.
    const auto timecentsDelta = [](float seconds, float neutralSeconds) {
        return 1200.0f * std::log2(std::max(seconds, 0.001f)
                / std::max(neutralSeconds, 0.001f));
    };

    fluid_synth_set_gen(synth_, channel, GEN_VOLENVDELAY, delayOffset(p[0]));
    fluid_synth_set_gen(synth_, channel, GEN_VOLENVHOLD, delayOffset(p[1]));
    fluid_synth_set_gen(synth_, channel, GEN_MODENVDELAY, delayOffset(p[2]));
    fluid_synth_set_gen(synth_, channel, GEN_MODENVHOLD, delayOffset(p[3]));
    fluid_synth_set_gen(synth_, channel, GEN_MODENVATTACK, timecentsDelta(p[4], 0.01f));
    fluid_synth_set_gen(synth_, channel, GEN_MODENVDECAY, timecentsDelta(p[5], 0.1f));
    fluid_synth_set_gen(synth_, channel, GEN_MODENVSUSTAIN, (100.0f - p[6]) * 10.0f);
    fluid_synth_set_gen(synth_, channel, GEN_MODENVRELEASE, timecentsDelta(p[7], 0.1f));
    fluid_synth_set_gen(synth_, channel, GEN_MODENVTOFILTERFC, p[8]);
    fluid_synth_set_gen(synth_, channel, GEN_MODENVTOPITCH, p[9]);
    fluid_synth_set_gen(synth_, channel, GEN_MODLFOTOFILTERFC, p[10]);
    fluid_synth_set_gen(synth_, channel, GEN_MODLFOTOVOL, p[11]);
    fluid_synth_set_gen(synth_, channel, GEN_MODLFODELAY, delayOffset(p[12]));
    fluid_synth_set_gen(synth_, channel, GEN_VIBLFODELAY, delayOffset(p[13]));
    fluid_synth_set_gen(synth_, channel, GEN_VIBLFOFREQ,
            1200.0f * std::log2(p[14] / 8.176f));
    fluid_synth_set_gen(synth_, channel, GEN_VIBLFOTOPITCH, p[15]);
}

bool SynthEngine::setTrackEffectSends(int channel, int reverbSend, int chorusSend) {
    if (channel < 0 || channel >= 16) return false;
    std::lock_guard<std::mutex> lock(mutex_);
    reverbSend_[channel] = std::clamp(reverbSend, 0, 127);
    chorusSend_[channel] = std::clamp(chorusSend, 0, 127);
    if (!synth_) return false;
    applyTrackEffectSends(channel);
    return true;
}

void SynthEngine::applyTrackEffectSends(int channel) {
    if (!synth_ || channel < 0 || channel >= 16) return;
    // Standard MIDI channel controls: CC91 = Reverb Send, CC93 = Chorus Send.
    fluid_synth_cc(synth_, channel, 91, reverbSend_[channel]);
    fluid_synth_cc(synth_, channel, 93, chorusSend_[channel]);
}

bool SynthEngine::setTrackTuning(int channel, int coarseSemitones, float fineCents) {
    if (channel < 0 || channel >= 16) return false;
    coarseSemitones = std::clamp(coarseSemitones, -24, 24);
    fineCents = std::clamp(fineCents, -100.0f, 100.0f);
    std::lock_guard<std::mutex> lock(mutex_);
    coarseTune_[channel] = coarseSemitones;
    fineTune_[channel] = fineCents;
    if (!synth_) return false;
    applyTrackTuning(channel);
    return true;
}

void SynthEngine::setActiveChannel(int channel) {
    if (channel < 0 || channel >= 16) return;
    std::lock_guard<std::mutex> lock(mutex_);
    activeChannel_ = channel;
}

void SynthEngine::note(int channel, int noteNumber, int velocity, bool on) {
    if (channel < 0 || channel >= 16 || noteNumber < 0 || noteNumber > 127) return;
    std::lock_guard<std::mutex> lock(mutex_);
    if (!synth_) return;
    if (on) {
        if (enabled_[channel]) fluid_synth_noteon(synth_, channel, noteNumber, std::clamp(velocity, 1, 127));
    } else {
        fluid_synth_noteoff(synth_, channel, noteNumber);
    }
}

bool SynthEngine::midiEvent(int status, int data1, int data2) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!synth_) return false;

    const int command = status & 0xF0;
    const int channel = status & 0x0F;
    const int a = std::clamp(data1, 0, 127);
    const int b = std::clamp(data2, 0, 127);

    // CC 102-117 are reserved for per-channel modulation-matrix gates.
    if (command == 0xB0 && a >= 102 && a <= 117) return true;

    if (!enabled_[channel]) {
        if (command == 0x80 || (command == 0x90 && b == 0)) {
            fluid_synth_noteoff(synth_, channel, a);
            return true;
        }
        if (command == 0xB0 && a == 64 && b < 64) {
            fluid_synth_cc(synth_, channel, a, b);
            return true;
        }
        return false;
    }

    switch (command) {
        case 0x80:
            fluid_synth_noteoff(synth_, channel, a);
            return true;
        case 0x90:
            if (b == 0) fluid_synth_noteoff(synth_, channel, a);
            else fluid_synth_noteon(synth_, channel, a, b);
            return true;
        case 0xB0:
            fluid_synth_cc(synth_, channel, a, b);
            if (a == 121) {
                for (int gate = 0; gate < 16; ++gate) {
                    fluid_synth_cc(synth_, channel, 102 + gate, gate == channel ? 127 : 0);
                }
            }
            if (a == 7) channelVolumes_[channel] = b;
            if (a == 91) reverbSend_[channel] = b;
            if (a == 93) chorusSend_[channel] = b;
            if (a == 0) bankMsb_[channel] = b;
            else if (a == 32) bankLsb_[channel] = b;
            // Bank Select is preparatory. Apply the selected bank once when
            // the following Program Change arrives, not on every CC message.
            return true;
        case 0xC0:
            if (soundfontIds_[channel] >= 0 &&
                fluid_synth_program_select(synth_, channel, soundfontIds_[channel],
                    (bankMsb_[channel] << 7) | bankLsb_[channel], a) == FLUID_OK) {
                programs_[channel] = a;
                applyTrackTuning(channel);
                applyTrackFilterAdsr(channel);
                applyTrackLfo(channel);
                applyTrackEffectSends(channel);
                applyTrackCs80(channel);
                return true;
            }
            return false;
        case 0xA0:
            fluid_synth_key_pressure(synth_, channel, a, b);
            return true;
        case 0xD0:
            fluid_synth_channel_pressure(synth_, channel, a);
            return true;
        case 0xE0:
            fluid_synth_pitch_bend(synth_, channel, a | (b << 7));
            return true;
        default:
            return false;
    }
}

int SynthEngine::getTrackBank(int channel) {
    if (channel < 0 || channel >= 16) return -1;
    std::lock_guard<std::mutex> lock(mutex_);
    if (!synth_) return -1;
    return (bankMsb_[channel] << 7) | bankLsb_[channel];
}

void SynthEngine::render(float* output, int frames) {
    if (!output || frames <= 0) return;
    std::lock_guard<std::mutex> lock(mutex_);
    if (synth_) {
        applyPendingModulationMatrixToVoices();
        fluid_synth_write_float(synth_, frames, output, 0, 2, output, 1, 2);
    } else {
        std::fill(output, output + frames * 2, 0.0f);
    }
}

void SynthEngine::shutdown() {
    // Match loadSoundFontForChannel() lock order. Keep the staging loader alive
    // until the live synth has released all transferred SoundFonts.
    std::lock_guard<std::mutex> loadLock(soundFontLoadMutex_);
    std::lock_guard<std::mutex> lock(mutex_);
    if (synth_) { delete_fluid_synth(synth_); synth_ = nullptr; }
    if (settings_) { delete_fluid_settings(settings_); settings_ = nullptr; }
    if (stagingSynth_) { delete_fluid_synth(stagingSynth_); stagingSynth_ = nullptr; }
    if (stagingSettings_) { delete_fluid_settings(stagingSettings_); stagingSettings_ = nullptr; }
    soundfontIds_.fill(FLUID_FAILED);
    enabled_.fill(true);
    bankMsb_.fill(0);
    bankLsb_.fill(0);
    programs_.fill(0);
    channelVolumes_.fill(127);
    coarseTune_.fill(0);
    fineTune_.fill(0.0f);
    filterCutoffHz_.fill(20000.0f); filterResonance_.fill(0.0f);
    envelopeAttack_.fill(0.01f); envelopeDecay_.fill(0.1f);
    envelopeSustain_.fill(100.0f); envelopeRelease_.fill(0.1f);
    lfoRateHz_.fill(8.176f); lfoDepthCents_.fill(0.0f);
    reverbSend_.fill(0); chorusSend_.fill(0);
    for (auto& p : cs80Params_) p = {0.f,0.f,0.f,0.f,0.01f,0.1f,100.f,0.1f,0.f,0.f,0.f,0.f,0.f,0.f,8.176f,0.f};
    for (auto& matrix : modulationMatrix_) matrix.fill(0.0f);
    for (auto& matrix : pendingPreviousModulationMatrix_) matrix.fill(0.0f);
    for (auto& channelMods : pendingOldMatrixMods_) {
        for (fluid_mod_t*& mod : channelMods) {
            delete_fluid_mod(mod);
            mod = nullptr;
        }
    }
    for (auto& channelMods : pendingNewMatrixMods_) {
        for (fluid_mod_t*& mod : channelMods) {
            delete_fluid_mod(mod);
            mod = nullptr;
        }
    }
    pendingModulationMatrixUpdate_.fill(false);
    pathToId_.clear();
    idReferences_.clear();
    activeChannel_ = 0;
}