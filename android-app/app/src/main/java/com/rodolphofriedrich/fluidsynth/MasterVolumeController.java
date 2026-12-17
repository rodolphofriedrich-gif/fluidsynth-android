package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;
import android.widget.SeekBar;
import android.widget.TextView;

/** Coordena o volume de saída sem interferir na velocidade MIDI ou nos canais. */
final class MasterVolumeController {
    interface AudioOutput {
        void setMasterVolume(float volume);
    }

    interface AudioEngineProvider {
        AudioOutput get();
    }

    interface StatusListener {
        void onStatus(String message);
    }

    private final Activity activity;
    private final SeekBar seekBar;
    private final KnobView knob;
    private final TextView valueView;
    private final AudioEngineProvider audioEngineProvider;
    private final StatusListener statusListener;

    MasterVolumeController(Activity activity, SeekBar seekBar, KnobView knob,
            TextView valueView, AudioEngineProvider audioEngineProvider,
            StatusListener statusListener) {
        this.activity = activity;
        this.seekBar = seekBar;
        this.knob = knob;
        this.valueView = valueView;
        this.audioEngineProvider = audioEngineProvider;
        this.statusListener = statusListener;
    }

    void bind() {
        int savedVolume = MasterVolumeSettingsStore.load(activity);
        knob.setValue(savedVolume / 100f);
        seekBar.setProgress(savedVolume);
        updateValue(savedVolume);
        knob.setListener((control, value, tracking) -> {
            int volume = Math.max(0, Math.min(100, Math.round(value * 100f)));
            updateValue(volume);
            seekBar.setProgress(volume);
            AudioOutput engine = audioEngineProvider.get();
            if (engine != null) engine.setMasterVolume(volume / 100f);
            if (!tracking) {
                MasterVolumeSettingsStore.save(activity, volume);
                statusListener.onStatus(activity.getString(
                        R.string.master_volume_saved, volume));
            }
        });
    }

    /** Aplica a preferência ao AudioTrack assim que a saída é criada. */
    void applyTo(AudioOutput engine) {
        if (engine != null) {
            engine.setMasterVolume(MasterVolumeSettingsStore.load(activity) / 100f);
        }
    }

    private void updateValue(int percent) {
        valueView.setText(activity.getString(R.string.master_volume_value, percent));
    }
}
