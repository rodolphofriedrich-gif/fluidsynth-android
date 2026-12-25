#include "synth_engine.h"
#include <algorithm>
#include <cstring>
#include <cmath>
#include <cstdint>
#include <fstream>
#include <limits>
#include <utility>


namespace {
std::uint16_t readLe16(const unsigned char* bytes) {
    return static_cast<std::uint16_t>(bytes[0]) | (static_cast<std::uint16_t>(bytes[1]) << 8);
}
std::uint32_t readLe32(const unsigned char* bytes) {
    return static_cast<std::uint32_t>(bytes[0])
            | (static_cast<std::uint32_t>(bytes[1]) << 8)
            | (static_cast<std::uint32_t>(bytes[2]) << 16)
            | (static_cast<std::uint32_t>(bytes[3]) << 24);
}
bool readExact(std::ifstream& input, std::uint64_t offset, char* output, std::size_t size) {
    if (offset > static_cast<std::uint64_t>(std::numeric_limits<std::streamoff>::max())) return false;
    input.clear();
    input.seekg(static_cast<std::streamoff>(offset), std::ios::beg);
    return input.good() && static_cast<bool>(input.read(output, static_cast<std::streamsize>(size)));
}
bool readPresetHeaderChunk(std::ifstream& input, std::uint64_t offset,
        std::uint32_t size, std::vector<SoundFontPreset>& presets) {
    constexpr std::uint32_t RECORD_SIZE = 38;
    if (size < RECORD_SIZE * 2 || size % RECORD_SIZE != 0) return false;
    const std::uint32_t count = size / RECORD_SIZE;
    if (count > 65536U) return false;
    std::array<unsigned char, RECORD_SIZE> record{};
    presets.clear();
    for (std::uint32_t index = 0; index + 1 < count; ++index) {
        if (!readExact(input, offset + static_cast<std::uint64_t>(index) * RECORD_SIZE,
                reinterpret_cast<char*>(record.data()), record.size())) return false;
        std::string name(reinterpret_cast<const char*>(record.data()), 20);
        const auto terminator = name.find('\0');
        if (terminator != std::string::npos) name.resize(terminator);
        while (!name.empty() && name.back() == ' ') name.pop_back();
        if (name.empty()) name = "Preset sem nome";
        const int program = readLe16(record.data() + 20);
        const int bank = readLe16(record.data() + 22);
        if (bank > 16383 || program > 127) return false;
        presets.push_back({bank, program, std::move(name)});
    }
    return !presets.empty();
}
bool readPdtaPresetList(std::ifstream& input, std::uint64_t offset,
        std::uint64_t end, std::vector<SoundFontPreset>& presets) {
    while (offset + 8 <= end) {
        std::array<unsigned char, 8> header{};
        if (!readExact(input, offset, reinterpret_cast<char*>(header.data()), header.size())) return false;
        const std::uint32_t size = readLe32(header.data() + 4);
        const std::uint64_t dataOffset = offset + 8;
        const std::uint64_t chunkEnd = dataOffset + size;
        if (chunkEnd < dataOffset || chunkEnd > end) return false;
        if (std::memcmp(header.data(), "phdr", 4) == 0)
            return readPresetHeaderChunk(input, dataOffset, size, presets);
        const std::uint64_t next = chunkEnd + (size & 1U);
        if (next > end || next <= offset) return false;
        offset = next;
    }
    return false;
}
// Reads only the preset metadata; it never loads the SF2 sample payload.
bool readSf2PresetList(const std::string& path, std::vector<SoundFontPreset>& presets) {
    std::ifstream input(path, std::ios::binary);
    if (!input) return false;
    input.seekg(0, std::ios::end);
    const std::streamoff fileSize = input.tellg();
    if (fileSize < 12) return false;
    std::array<unsigned char, 12> riff{};
    if (!readExact(input, 0, reinterpret_cast<char*>(riff.data()), riff.size())
            || std::memcmp(riff.data(), "RIFF", 4) != 0
            || std::memcmp(riff.data() + 8, "sfbk", 4) != 0) return false;
    const std::uint64_t riffEnd = 8ULL + readLe32(riff.data() + 4);
    if (riffEnd < 12 || riffEnd > static_cast<std::uint64_t>(fileSize)) return false;
    std::uint64_t offset = 12;
    while (offset + 8 <= riffEnd) {
        std::array<unsigned char, 8> header{};
        if (!readExact(input, offset, reinterpret_cast<char*>(header.data()), header.size())) return false;
        const std::uint32_t size = readLe32(header.data() + 4);
        const std::uint64_t dataOffset = offset + 8;
        const std::uint64_t chunkEnd = dataOffset + size;
        if (chunkEnd < dataOffset || chunkEnd > riffEnd) return false;
        if (std::memcmp(header.data(), "LIST", 4) == 0 && size >= 4) {
            std::array<char, 4> listType{};
            if (!readExact(input, dataOffset, listType.data(), listType.size())) return false;
            if (std::memcmp(listType.data(), "pdta", 4) == 0)
                return readPdtaPresetList(input, dataOffset + 4, chunkEnd, presets);
        }
        const std::uint64_t next = chunkEnd + (size & 1U);
        if (next > riffEnd || next <= offset) return false;
        offset = next;
    }
    return false;
}
bool chooseDefaultPreset(fluid_sfont_t* soundfont, int channel,
        int& selectedBank, int& selectedProgram) {
    if (!soundfont) return false;
    bool foundAny = false, foundMelodicDefault = false, foundDrumDefault = false;
    int firstBank = 0, firstProgram = 0;
    selectedBank = 0;
    selectedProgram = 0;
    fluid_sfont_iteration_start(soundfont);
    fluid_preset_t* preset = nullptr;
    while ((preset = fluid_sfont_iteration_next(soundfont)) != nullptr) {
        const int bank = fluid_preset_get_banknum(preset);
        const int program = fluid_preset_get_num(preset);
        if (!foundAny) { firstBank = bank; firstProgram = program; foundAny = true; }
        if (bank == 0 && program == 0) {
            foundMelodicDefault = true;
            if (channel != 9) { selectedBank = bank; selectedProgram = program; }
        }
        if (channel == 9 && bank == 128 && program == 0) {
            foundDrumDefault = true; selectedBank = bank; selectedProgram = program;
        }
    }
    if (!foundAny) return false;
    if (channel == 9 && !foundDrumDefault) {
        selectedBank = foundMelodicDefault ? 0 : firstBank;
        selectedProgram = foundMelodicDefault ? 0 : firstProgram;
    } else if (channel != 9 && !foundMelodicDefault) {
        selectedBank = firstBank; selectedProgram = firstProgram;
    }
    return true;
}
} // namespace

SynthEngine& SynthEngine::instance() {
    static SynthEngine engine;
    return engine;
}

bool SynthEngine::initialize() {
    std::lock_guard<std::mutex> loadLock(loadMutex_);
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
    cs80Enabled_ = true;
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
    // One lightweight loader synth is kept alive for the whole engine session.
    // Its loader callbacks must outlive SoundFonts transferred to the live synth.
    stagingSettings_ = new_fluid_settings();
    if (!stagingSettings_) {
        delete_fluid_synth(synth_); synth_ = nullptr;
        delete_fluid_settings(settings_); settings_ = nullptr;
        return false;
    }
    fluid_settings_setnum(stagingSettings_, "synth.sample-rate", 48000.0);
    fluid_settings_setint(stagingSettings_, "synth.polyphony", 16);
    fluid_settings_setint(stagingSettings_, "synth.reverb.active", 0);
    fluid_settings_setint(stagingSettings_, "synth.chorus.active", 0);
    stagingSynth_ = new_fluid_synth(stagingSettings_);
    if (!stagingSynth_) {
        delete_fluid_settings(stagingSettings_); stagingSettings_ = nullptr;
        delete_fluid_synth(synth_); synth_ = nullptr;
        delete_fluid_settings(settings_); settings_ = nullptr;
        return false;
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
    // Serialize staging-loader access and shutdown; do not hold the live audio mutex
    // while FluidSynth parses the file and allocates its sample data.
    std::lock_guard<std::mutex> loadLock(loadMutex_);
    int newId = FLUID_FAILED;
    int selectedBank = 0;
    int selectedProgram = 0;

    {
        std::lock_guard<std::mutex> lock(mutex_);
        if (!synth_ || !stagingSynth_) return FLUID_FAILED;
        const auto cached = pathToId_.find(path);
        if (cached != pathToId_.end()) {
            newId = cached->second;
            ++idReferences_[newId];
        }
    }

    int stagedId = FLUID_FAILED;
    fluid_sfont_t* stagedSoundFont = nullptr;
    if (newId == FLUID_FAILED) {
        stagedId = fluid_synth_sfload(stagingSynth_, path.c_str(), 0);
        if (stagedId == FLUID_FAILED) return FLUID_FAILED;
        stagedSoundFont = fluid_synth_get_sfont_by_id(stagingSynth_, stagedId);
        if (!chooseDefaultPreset(stagedSoundFont, channel, selectedBank, selectedProgram)) {
            fluid_synth_sfunload(stagingSynth_, stagedId, 0);
            return FLUID_FAILED;
        }
    }

    {
        std::lock_guard<std::mutex> lock(mutex_);
        if (!synth_ || !stagingSynth_) {
            if (stagedId >= 0) fluid_synth_sfunload(stagingSynth_, stagedId, 0);
            if (newId >= 0) releaseSoundFont(newId);
            return FLUID_FAILED;
        }

        if (newId == FLUID_FAILED) {
            const auto cached = pathToId_.find(path);
            if (cached != pathToId_.end()) {
                newId = cached->second;
                ++idReferences_[newId];
                fluid_synth_sfunload(stagingSynth_, stagedId, 0);
            } else {
                if (!stagedSoundFont
                        || fluid_synth_remove_sfont(stagingSynth_, stagedSoundFont) != FLUID_OK) {
                    fluid_synth_sfunload(stagingSynth_, stagedId, 0);
                    return FLUID_FAILED;
                }
                newId = fluid_synth_add_sfont(synth_, stagedSoundFont);
                if (newId == FLUID_FAILED) {
                    const int returnedId = fluid_synth_add_sfont(stagingSynth_, stagedSoundFont);
                    if (returnedId >= 0) fluid_synth_sfunload(stagingSynth_, returnedId, 0);
                    else delete_fluid_sfont(stagedSoundFont);
                    return FLUID_FAILED;
                }
                pathToId_[path] = newId;
                idReferences_[newId] = 1;

                // add_sfont() resets all FluidSynth programs; restore assigned parts.
                for (int existingChannel = 0; existingChannel < 16; ++existingChannel) {
                    const int existingId = soundfontIds_[existingChannel];
                    if (existingId < 0) {
                        // Do not leave the newly added SoundFont selected on
                        // channels that have no instrument assigned by the app.
                        fluid_synth_unset_program(synth_, existingChannel);
                        continue;
                    }
                    const int bank = (bankMsb_[existingChannel] << 7) | bankLsb_[existingChannel];
                    if (fluid_synth_program_select(synth_, existingChannel,
                            existingId, bank, programs_[existingChannel]) == FLUID_OK) {
                        fluid_synth_cc(synth_, existingChannel, 7, channelVolumes_[existingChannel]);
                        applyTrackTuning(existingChannel);
                        applyTrackFilterAdsr(existingChannel);
                        applyTrackLfo(existingChannel);
                        applyTrackEffectSends(existingChannel);
                        applyTrackCs80(existingChannel);
                    }
                }
            }
        }

        fluid_sfont_t* soundfont = fluid_synth_get_sfont_by_id(synth_, newId);
        if (!chooseDefaultPreset(soundfont, channel, selectedBank, selectedProgram)) {
            releaseSoundFont(newId);
            return FLUID_FAILED;
        }
        const int oldId = soundfontIds_[channel];
        if (fluid_synth_program_select(synth_, channel, newId,
                selectedBank, selectedProgram) != FLUID_OK) {
            releaseSoundFont(newId);
            return FLUID_FAILED;
        }
        fluid_synth_cc(synth_, channel, 7, channelVolumes_[channel]);
        soundfontIds_[channel] = newId;
        bankMsb_[channel] = (selectedBank >> 7) & 0x7f;
        bankLsb_[channel] = selectedBank & 0x7f;
        programs_[channel] = selectedProgram;
        if (oldId >= 0) releaseSoundFont(oldId);
        applyTrackTuning(channel);
        applyTrackFilterAdsr(channel);
        applyTrackLfo(channel);
        applyTrackEffectSends(channel);
        applyTrackCs80(channel);
    }
    return newId;
}

std::vector<SoundFontPreset> SynthEngine::listPresets(const std::string& path) {
    std::vector<SoundFontPreset> result;
    if (path.empty()) return result;
    if (!readSf2PresetList(path, result)) result.clear();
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
    if (it->second > 1) {
        --it->second;
        return;
    }
    // Keep the reference/path record intact if FluidSynth refuses the unload.
    if (!synth_ || fluid_synth_sfunload(synth_, id, 0) != FLUID_OK) return;
    for (auto path = pathToId_.begin(); path != pathToId_.end();) {
        if (path->second == id) path = pathToId_.erase(path);
        else ++path;
    }
    idReferences_.erase(it);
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
    const float cutoffCents = 1200.0f * std::log2(filterCutoffHz_[channel] / 8.176f);
    // fluid_synth_set_gen applies an offset to the SoundFont generator; 13500 cents is the SF2 default cutoff.
    fluid_synth_set_gen(synth_, channel, GEN_FILTERFC, cutoffCents - 13500.0f);
    fluid_synth_set_gen(synth_, channel, GEN_FILTERQ, filterResonance_[channel] * 9.6f);
    // set_gen adds a channel offset to each preset's generator. Treat the UI
    // values as relative multipliers around its neutral defaults so loading a
    // SoundFont does not replace or distort the envelope authored by its creator.
    const auto relativeTimecents = [](float seconds, float referenceSeconds) {
        return 1200.0f * std::log2(std::max(seconds, 0.001f) /
                std::max(referenceSeconds, 0.001f));
    };
    fluid_synth_set_gen(synth_, channel, GEN_VOLENVATTACK,
            relativeTimecents(envelopeAttack_[channel], 0.01f));
    fluid_synth_set_gen(synth_, channel, GEN_VOLENVDECAY,
            relativeTimecents(envelopeDecay_[channel], 0.1f));
    fluid_synth_set_gen(synth_, channel, GEN_VOLENVSUSTAIN,
            (100.0f - envelopeSustain_[channel]) * 14.4f);
    fluid_synth_set_gen(synth_, channel, GEN_VOLENVRELEASE,
            relativeTimecents(envelopeRelease_[channel], 0.1f));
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
    // FluidSynth generator values are additive offsets; 0 cents is the SF2 default of 8.176 Hz.
    const float frequencyOffset = 1200.0f * std::log2(lfoRateHz_[channel] / 8.176f);
    fluid_synth_set_gen(synth_, channel, GEN_MODLFOFREQ, frequencyOffset);
    // The modulation LFO is routed to pitch: this produces vibrato without altering MIDI routing.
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

void SynthEngine::setCs80Enabled(bool enabled) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (cs80Enabled_ == enabled) return;
    cs80Enabled_ = enabled;
    if (!synth_) return;
    for (int channel = 0; channel < 16; ++channel) applyTrackCs80(channel);
}

void SynthEngine::applyTrackCs80(int channel) {
    if(!synth_||channel<0||channel>=16)return;
    static const std::array<float,16> neutral = {
        0.f,0.f,0.f,0.f,0.01f,0.1f,100.f,0.1f,0.f,0.f,0.f,0.f,0.f,0.f,8.176f,0.f
    };
    const auto& p = cs80Enabled_ ? cs80Params_[channel] : neutral;
    // Delay/hold generators default to -12000 timecents (zero seconds).
    // A zero UI value therefore maps to a neutral offset, not +12000.
    const auto delayOffset=[](float seconds){
        if(seconds<=0.0001f)return 0.0f;
        return 1200.0f*std::log2(std::max(seconds,0.001f))+12000.0f;
    };
    // Attack/decay/release are relative to the CS-80 panel's neutral defaults.
    const auto relativeTimecents=[](float seconds,float referenceSeconds){
        return 1200.0f*std::log2(std::max(seconds,0.001f) /
                std::max(referenceSeconds,0.001f));
    };
    fluid_synth_set_gen(synth_,channel,GEN_VOLENVDELAY,delayOffset(p[0]));
    fluid_synth_set_gen(synth_,channel,GEN_VOLENVHOLD,delayOffset(p[1]));
    fluid_synth_set_gen(synth_,channel,GEN_MODENVDELAY,delayOffset(p[2]));
    fluid_synth_set_gen(synth_,channel,GEN_MODENVHOLD,delayOffset(p[3]));
    fluid_synth_set_gen(synth_,channel,GEN_MODENVATTACK,relativeTimecents(p[4],0.01f));
    fluid_synth_set_gen(synth_,channel,GEN_MODENVDECAY,relativeTimecents(p[5],0.1f));
    fluid_synth_set_gen(synth_,channel,GEN_MODENVSUSTAIN,(100.0f-p[6])*10.0f);
    fluid_synth_set_gen(synth_,channel,GEN_MODENVRELEASE,relativeTimecents(p[7],0.1f));
    fluid_synth_set_gen(synth_,channel,GEN_MODENVTOFILTERFC,p[8]);
    fluid_synth_set_gen(synth_,channel,GEN_MODENVTOPITCH,p[9]);
    fluid_synth_set_gen(synth_,channel,GEN_MODLFOTOFILTERFC,p[10]);
    fluid_synth_set_gen(synth_,channel,GEN_MODLFOTOVOL,p[11]);
    fluid_synth_set_gen(synth_,channel,GEN_MODLFODELAY,delayOffset(p[12]));
    fluid_synth_set_gen(synth_,channel,GEN_VIBLFODELAY,delayOffset(p[13]));
    fluid_synth_set_gen(synth_,channel,GEN_VIBLFOFREQ,1200.0f*std::log2(p[14]/8.176f));
    fluid_synth_set_gen(synth_,channel,GEN_VIBLFOTOPITCH,p[15]);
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
        // A newly added SoundFont resets FluidSynth's programs on all channels.
        // Do not let channels without an app-assigned part play that fallback preset.
        if (enabled_[channel] && soundfontIds_[channel] >= 0)
            fluid_synth_noteon(synth_, channel, noteNumber, std::clamp(velocity, 1, 127));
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
            else if (soundfontIds_[channel] >= 0)
                fluid_synth_noteon(synth_, channel, a, b);
            else
                return false;
            return true;
        case 0xB0:
            fluid_synth_cc(synth_, channel, a, b);
            if (a == 7) channelVolumes_[channel] = b;
            if (a == 91) reverbSend_[channel] = b;
            if (a == 93) chorusSend_[channel] = b;
            if (a == 0) {
                bankMsb_[channel] = b;
                bankLsb_[channel] = 0;
            } else if (a == 32) {
                bankLsb_[channel] = b;
            }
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

int SynthEngine::getTrackProgram(int channel) {
    if (channel < 0 || channel >= 16) return -1;
    std::lock_guard<std::mutex> lock(mutex_);
    if (!synth_) return -1;
    return programs_[channel];
}

void SynthEngine::render(float* output, int frames) {
    if (!output || frames <= 0) return;
    // Never block the real-time callback behind a control operation. Reuse the
    // previous complete block during contention rather than injecting silence.
    std::unique_lock<std::mutex> lock(mutex_, std::try_to_lock);
    const size_t sampleCount = static_cast<size_t>(frames) * 2;
    if (!lock.owns_lock()) {
        if (lastOutput_.empty()) {
            std::fill(output, output + sampleCount, 0.0f);
        } else {
            for (size_t i = 0; i < sampleCount; ++i)
                output[i] = lastOutput_[i % lastOutput_.size()];
        }
        return;
    }
    if (!synth_) {
        std::fill(output, output + sampleCount, 0.0f);
        lastOutput_.assign(output, output + sampleCount);
        return;
    }
    fluid_synth_write_float(synth_, frames, output, 0, 2, output, 1, 2);
    lastOutput_.assign(output, output + sampleCount);
}

void SynthEngine::shutdown() {
    std::lock_guard<std::mutex> loadLock(loadMutex_);
    std::lock_guard<std::mutex> lock(mutex_);
    // Live SoundFonts can be lazily unloaded; keep their loader alive until the
    // live synth has destroyed all voices and released all transferred SF2s.
    if (synth_) { delete_fluid_synth(synth_); synth_ = nullptr; }
    if (stagingSynth_) { delete_fluid_synth(stagingSynth_); stagingSynth_ = nullptr; }
    if (stagingSettings_) { delete_fluid_settings(stagingSettings_); stagingSettings_ = nullptr; }
    if (settings_) { delete_fluid_settings(settings_); settings_ = nullptr; }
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
    pathToId_.clear();
    idReferences_.clear();
    activeChannel_ = 0;
}