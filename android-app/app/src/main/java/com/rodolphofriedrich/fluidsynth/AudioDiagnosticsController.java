package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;
import android.widget.TextView;

/** Encapsula a apresentação dos diagnósticos da saída de áudio, sem controlar a renderização. */
final class AudioDiagnosticsController implements AudioPlaybackService.Listener {
    interface RouterProvider {
        MidiRouter get();
    }

    interface StatusReporter {
        void show(String message);
    }

    private final Activity activity;
    private final TextView diagnosticsView;
    private final RouterProvider routerProvider;
    private final StatusReporter statusReporter;

    AudioDiagnosticsController(Activity activity, TextView diagnosticsView,
            RouterProvider routerProvider, StatusReporter statusReporter) {
        if (activity == null || diagnosticsView == null
                || routerProvider == null || statusReporter == null) {
            throw new IllegalArgumentException("Dependências dos diagnósticos de áudio são obrigatórias");
        }
        this.activity = activity;
        this.diagnosticsView = diagnosticsView;
        this.routerProvider = routerProvider;
        this.statusReporter = statusReporter;
    }

    @Override
    public void onAudioOutputActive() {
        activity.runOnUiThread(this::showOutputActive);
    }

    @Override
    public void onAudioError(String message) {
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            MidiRouter router = routerProvider.get();
            if (router != null) router.panic();
            diagnosticsView.setText(activity.getString(R.string.audio_output_failed));
            statusReporter.show(message);
        });
    }

    @Override
    public void onAudioUnderruns(int totalUnderruns) {
        activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            diagnosticsView.setText(activity.getResources().getQuantityString(
                    R.plurals.audio_underruns, totalUnderruns, totalUnderruns));
        });
    }

    void showOutputActive() {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        diagnosticsView.setText(activity.getString(R.string.audio_output_active));
    }
}
