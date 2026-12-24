package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;
import java.util.concurrent.Executor;

/** Coordena a restauração assíncrona dos canais e a atualização da interface. */
final class TrackRestoreController {
    interface Listener {
        void onStatus(String message);
    }

    private final Activity activity;
    private final TrackManager trackManager;
    private final Executor executor;
    private final boolean restoreNativeState;
    private final ChannelControlsController channelControlsController;
    private final Listener listener;

    TrackRestoreController(Activity activity, TrackManager trackManager, Executor executor,
            boolean restoreNativeState, ChannelControlsController channelControlsController,
            Listener listener) {
        if (activity == null || trackManager == null || executor == null
                || channelControlsController == null) {
            throw new IllegalArgumentException(
                    "Activity, gerenciador de faixas, executor e controles são obrigatórios");
        }
        this.activity = activity;
        this.trackManager = trackManager;
        this.executor = executor;
        this.restoreNativeState = restoreNativeState;
        this.channelControlsController = channelControlsController;
        this.listener = listener;
    }

    void restore() {
        channelControlsController.refresh();
        channelControlsController.setControlsEnabled(false);
        showStatus(R.string.operation_restoring);

        trackManager.restoreAsync(executor, () -> activity.runOnUiThread(() -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;

            channelControlsController.refresh();
            channelControlsController.setControlsEnabled(true);
            int failures = trackManager.getRestoreFailureCount();
            if (failures == 0) {
                showStatus(R.string.operation_restore_ok);
            } else if (listener != null) {
                listener.onStatus(activity.getResources().getQuantityString(
                        R.plurals.operation_restore_failures, failures, failures));
            }
        }), restoreNativeState);
    }

    private void showStatus(int resourceId, Object... arguments) {
        if (listener == null) return;
        listener.onStatus(arguments.length == 0
                ? activity.getString(resourceId)
                : activity.getString(resourceId, arguments));
    }
}
