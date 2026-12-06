#pragma once
#include <array>
#include <string>
#include <unordered_map>
#include <mutex>
#include <vector>
#include <fluidsynth.h>
#include <fluidsynth/gen.h>
#include <fluidsynth/mod.h>
struct SoundFontPreset { int bank; int program; std::string name; };
class SynthEngine {
public:
 static SynthEngine& instance();
 bool initialize(); bool setPolyphony(int voices);
 void setReverb(double roomSize, double damping, double width, double level);
 void setChorus(int voices, double level, double speed, double depthMs);
 void setReverbActive(bool active); void setChorusActive(bool active);
 int loadSoundFontForChannel(const std::string& path,int channel);
 std::vector<SoundFontPreset> listPresets(const std::string& path);
 bool selectPreset(int channel,int bank,int program);
 void setTrackEnabled(int channel,bool enabled); void setTrackVolume(int channel,int volume);
 bool setTrackTuning(int channel,int coarseSemitones,float fineCents);
 bool setTrackFilterAdsr(int channel, float cutoffHz, float resonance, float attackSeconds, float decaySeconds, float sustainPercent, float releaseSeconds);
 bool setTrackLfo(int channel, float rateHz, float depthCents);
 bool setTrackEffectSends(int channel, int reverbSend, int chorusSend);
 bool setTrackCs80(int channel, const std::array<float, 16>& parameters);
 bool setTrackModulationMatrix(int channel, const std::array<float, 12>& parameters);
 void setActiveChannel(int channel); int getTrackBank(int channel);
 void note(int channel,int note,int velocity,bool on); bool midiEvent(int status,int data1,int data2);
 void render(float* output,int frames); void shutdown();
private:
 SynthEngine()=default; ~SynthEngine()=default; void releaseSoundFont(int id); void applyTrackTuning(int channel); void applyTrackFilterAdsr(int channel); void applyTrackLfo(int channel); void applyTrackEffectSends(int channel); void applyTrackCs80(int channel); void applyTrackModulationMatrix(int channel, const std::array<float, 12>& previous); void applyPendingModulationMatrixToVoices();
 std::mutex mutex_; std::mutex soundFontLoadMutex_; fluid_settings_t* settings_=nullptr; fluid_synth_t* synth_=nullptr;
 fluid_settings_t* stagingSettings_=nullptr; fluid_synth_t* stagingSynth_=nullptr;
 std::array<int,16> soundfontIds_{}; std::array<bool,16> enabled_{};
 std::array<int,16> bankMsb_{}; std::array<int,16> bankLsb_{}; std::array<int,16> programs_{};
 std::array<int,16> channelVolumes_{}; std::array<int,16> coarseTune_{}; std::array<float,16> fineTune_{};
 std::array<float,16> filterCutoffHz_{}; std::array<float,16> filterResonance_{};
 std::array<float,16> envelopeAttack_{}; std::array<float,16> envelopeDecay_{};
 std::array<float,16> envelopeSustain_{}; std::array<float,16> envelopeRelease_{};
 std::array<float,16> lfoRateHz_{}; std::array<float,16> lfoDepthCents_{};
 std::array<int,16> reverbSend_{}; std::array<int,16> chorusSend_{};
 std::array<std::array<float,16>,16> cs80Params_{};
 std::array<std::array<float,12>,16> modulationMatrix_{};
 std::array<std::array<float,12>,16> pendingPreviousModulationMatrix_{};
 std::array<std::array<fluid_mod_t*,4>,16> pendingOldMatrixMods_{};
 std::array<std::array<fluid_mod_t*,4>,16> pendingNewMatrixMods_{};
 std::array<bool,16> pendingModulationMatrixUpdate_{};
 int activeChannel_=0; std::unordered_map<std::string,int> pathToId_; std::unordered_map<int,int> idReferences_;
};