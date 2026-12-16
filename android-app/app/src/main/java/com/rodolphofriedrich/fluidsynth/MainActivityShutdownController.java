package com.rodolphofriedrich.fluidsynth;

import java.util.concurrent.ExecutorService;

/** Owns the ordered, idempotent shutdown of Activity-scoped application components. */
final class MainActivityShutdownController {
    private final OperationStatusController operationStatusController;
    private final MidiInputCoordinator midiInputCoordinator;
    private final BleMidiSearchController bleMidiSearchController;
    private final MidiRouter midiRouter;
    private final AudioLifecycleController audioLifecycleController;
    private final ExecutorService loader;
    private boolean closed;

    MainActivityShutdownController(
            OperationStatusController operationStatusController,
            MidiInputCoordinator midiInputCoordinator,
            BleMidiSearchController bleMidiSearchController,
            MidiRouter midiRouter,
            AudioLifecycleController audioLifecycleController,
            ExecutorService loader) {
        this.operationStatusController = operationStatusController;
        this.midiInputCoordinator = midiInputCoordinator;
        this.bleMidiSearchController = bleMidiSearchController;
        this.midiRouter = midiRouter;
        this.audioLifecycleController = audioLifecycleController;
        this.loader = loader;
    }

    synchronized void close() {
        if (closed) return;
        closed = true;

        if (operationStatusController != null) operationStatusController.close();
        if (midiInputCoordinator != null) midiInputCoordinator.close();
        if (bleMidiSearchController != null) bleMidiSearchController.detach();
        if (midiRouter != null) midiRouter.close();

        if (audioLifecycleController != null) audioLifecycleController.shutdown(loader);
        else if (loader != null) loader.shutdown();
    }
}
