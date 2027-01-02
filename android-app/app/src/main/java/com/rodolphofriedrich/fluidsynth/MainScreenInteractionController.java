package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;

/** Binds the primary Mixer actions to their existing workflow controllers. */
public final class MainScreenInteractionController {
    private final Activity activity;
    private final MidiScreen screen;
    private final TrackManager trackManager;
    private final InstrumentPartStore instrumentPartStore;
    private final MidiRoutingStore midiRoutingStore;
    private final MidiRouter midiRouter;
    private final SoundFontWorkflowController soundFontWorkflowController;
    private final ChannelAssignmentController channelAssignmentController;
    private final Runnable onTrackControlsChanged;

    public MainScreenInteractionController(Activity activity, MidiScreen screen,
            TrackManager trackManager, InstrumentPartStore instrumentPartStore,
            MidiRoutingStore midiRoutingStore, MidiRouter midiRouter,
            SoundFontWorkflowController soundFontWorkflowController,
            ChannelAssignmentController channelAssignmentController,
            Runnable onTrackControlsChanged) {
        if (activity == null || screen == null || trackManager == null
                || instrumentPartStore == null || midiRoutingStore == null
                || midiRouter == null || soundFontWorkflowController == null
                || channelAssignmentController == null || onTrackControlsChanged == null) {
            throw new IllegalArgumentException("Dependências das interações principais são obrigatórias");
        }
        this.activity = activity;
        this.screen = screen;
        this.trackManager = trackManager;
        this.instrumentPartStore = instrumentPartStore;
        this.midiRoutingStore = midiRoutingStore;
        this.midiRouter = midiRouter;
        this.soundFontWorkflowController = soundFontWorkflowController;
        this.channelAssignmentController = channelAssignmentController;
        this.onTrackControlsChanged = onTrackControlsChanged;
    }

    public void bind() {
        screen.selectInstrumentButton.setOnClickListener(view ->
                soundFontWorkflowController.showLibraryPicker(trackManager.getActiveChannel()));
        screen.selectedInstrumentLabel.setClickable(true);
        screen.selectedInstrumentLabel.setFocusable(true);
        screen.selectedInstrumentLabel.setOnClickListener(view ->
                soundFontWorkflowController.showLibraryPicker(trackManager.getActiveChannel()));
        screen.addChannelButton.setOnClickListener(view ->
                channelAssignmentController.showEmptyChannelPicker());
        screen.routingButton.setOnClickListener(view -> MidiRoutingSheet.show(activity,
                trackManager, instrumentPartStore, midiRoutingStore, () -> {
                    midiRouter.panic();
                    onTrackControlsChanged.run();
                }));
    }
}
