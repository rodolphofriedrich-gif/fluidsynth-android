package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;
import android.app.AlertDialog;
import android.widget.Button;

/** Encapsula a confirmação e a execução do comando Panic MIDI. */
final class MidiPanicController {
    interface RouterProvider {
        MidiRouter get();
    }

    private final Activity activity;
    private final Button panicButton;
    private final RouterProvider routerProvider;
    private final Runnable onPanicExecuted;

    MidiPanicController(Activity activity, Button panicButton,
            RouterProvider routerProvider, Runnable onPanicExecuted) {
        if (activity == null || panicButton == null || routerProvider == null
                || onPanicExecuted == null) {
            throw new IllegalArgumentException("Dependências do Panic MIDI são obrigatórias");
        }
        this.activity = activity;
        this.panicButton = panicButton;
        this.routerProvider = routerProvider;
        this.onPanicExecuted = onPanicExecuted;
    }

    void bind() {
        panicButton.setOnClickListener(view -> {
            if (routerProvider.get() == null || activity.isFinishing() || activity.isDestroyed()) {
                return;
            }
            new AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Panic MIDI")
                    .setMessage("Interromper todas as notas e liberar o sustain nos 16 canais?")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Interromper", (dialog, which) -> {
                        MidiRouter router = routerProvider.get();
                        if (router == null || activity.isFinishing() || activity.isDestroyed()) return;
                        router.panic();
                        onPanicExecuted.run();
                    })
                    .show();
        });
    }
}
