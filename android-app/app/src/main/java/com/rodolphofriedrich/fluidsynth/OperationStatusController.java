package com.rodolphofriedrich.fluidsynth;

import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

/** Controla a exibição temporária de mensagens de operação na interface. */
final class OperationStatusController {
    private static final long DISPLAY_DURATION_MS = 4000L;

    private final TextView statusView;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable hideStatus;

    OperationStatusController(TextView statusView) {
        this.statusView = statusView;
        this.hideStatus = () -> {
            if (this.statusView != null) this.statusView.setVisibility(View.GONE);
        };
    }

    void show(String message) {
        if (statusView == null) return;
        handler.removeCallbacks(hideStatus);
        statusView.setText(message);
        statusView.setVisibility(View.VISIBLE);
        handler.postDelayed(hideStatus, DISPLAY_DURATION_MS);
    }

    void close() {
        handler.removeCallbacks(hideStatus);
    }
}
