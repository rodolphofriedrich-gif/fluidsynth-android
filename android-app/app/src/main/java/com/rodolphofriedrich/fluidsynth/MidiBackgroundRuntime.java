package com.rodolphofriedrich.fluidsynth;

/** Process-lifetime MIDI objects retained by AudioPlaybackService across Activity recreation. */
final class MidiBackgroundRuntime {
    final TrackManager trackManager;
    final MidiRouter midiRouter;
    final MidiRoutingController midiRoutingController;
    final MidiInputCoordinator midiInputCoordinator;

    MidiBackgroundRuntime(TrackManager tracks, MidiRouter router,
            MidiRoutingController routing, MidiInputCoordinator inputs) {
        if (tracks == null || router == null || routing == null || inputs == null) {
            throw new IllegalArgumentException("Runtime MIDI incompleto");
        }
        trackManager = tracks;
        midiRouter = router;
        midiRoutingController = routing;
        midiInputCoordinator = inputs;
    }
}
