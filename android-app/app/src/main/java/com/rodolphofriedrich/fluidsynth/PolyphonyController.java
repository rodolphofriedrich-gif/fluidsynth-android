package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;
import android.widget.SeekBar;
import android.widget.TextView;

/** Coordena o controle, a aplicação e a persistência da polifonia máxima. */
final class PolyphonyController {
    interface InitializationState {
        boolean isInitialized();
    }

    interface StatusListener {
        void onStatus(String message);
    }

    private final Activity activity;
    private final NativeBridge nativeBridge;
    private final SeekBar seekBar;
    private final TextView valueView;
    private final InitializationState initializationState;
    private final StatusListener statusListener;
    private int currentPolyphony = PolyphonySettingsStore.DEFAULT;
    private int appliedPolyphony = PolyphonySettingsStore.DEFAULT;

    PolyphonyController(Activity activity, NativeBridge nativeBridge,
            SeekBar seekBar, TextView valueView,
            InitializationState initializationState, StatusListener statusListener) {
        this.activity = activity;
        this.nativeBridge = nativeBridge;
        this.seekBar = seekBar;
        this.valueView = valueView;
        this.initializationState = initializationState;
        this.statusListener = statusListener;
    }

    void bind() {
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                currentPolyphony = (progress + 1) * PolyphonySettingsStore.STEP;
                updateValue(currentPolyphony);
            }

            @Override public void onStartTrackingTouch(SeekBar bar) {}

            @Override public void onStopTrackingTouch(SeekBar bar) {
                if (initializationState.isInitialized()
                        && !nativeBridge.nativeSetPolyphony(currentPolyphony)) {
                    currentPolyphony = appliedPolyphony;
                    seekBar.setProgress((appliedPolyphony / PolyphonySettingsStore.STEP) - 1);
                    updateValue(appliedPolyphony);
                    statusListener.onStatus(activity.getString(R.string.operation_polyphony_failed));
                    return;
                }
                appliedPolyphony = currentPolyphony;
                PolyphonySettingsStore.save(activity, currentPolyphony);
                statusListener.onStatus(activity.getResources().getQuantityString(
                        R.plurals.operation_polyphony_saved, currentPolyphony, currentPolyphony));
            }
        });
    }

    /** Restaura a preferência depois que o motor nativo foi inicializado. */
    void restoreAfterEngineInitialization() {
        currentPolyphony = PolyphonySettingsStore.load(activity);
        seekBar.setProgress((currentPolyphony / PolyphonySettingsStore.STEP) - 1);
        updateValue(currentPolyphony);
        if (nativeBridge.nativeSetPolyphony(currentPolyphony)) {
            appliedPolyphony = currentPolyphony;
        } else {
            currentPolyphony = PolyphonySettingsStore.DEFAULT;
            appliedPolyphony = PolyphonySettingsStore.DEFAULT;
            seekBar.setProgress((appliedPolyphony / PolyphonySettingsStore.STEP) - 1);
            updateValue(appliedPolyphony);
            statusListener.onStatus(activity.getString(
                    R.string.operation_polyphony_restore_failed));
        }
    }

    private void updateValue(int voices) {
        valueView.setText(activity.getResources().getQuantityString(
                R.plurals.polyphony_value, voices, voices));
    }
}
