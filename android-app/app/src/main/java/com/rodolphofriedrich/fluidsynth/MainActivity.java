package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;
import android.content.Intent;
import android.content.ComponentName;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.IBinder;
import android.content.res.Configuration;
import android.view.Gravity;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Spinner;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private final NativeBridge nativeBridge = new NativeBridge();
    private MidiScreen midiScreen;
    private TimbreScreen timbreScreen;
    private Cs80Screen cs80Screen;
    private SettingsScreen settingsScreen;
    private EffectsScreen effectsScreen;
    private EffectsSettingsController effectsSettingsController;
    private EffectsInteractionController effectsInteractionController;
    private final Object channelControlsMidiSource = new Object();
    private MidiRouter midiRouter;
    private MidiBackgroundRuntime retainedMidiRuntime;
    private MidiRoutingController.Listener midiRoutingUiListener;
    private MidiInputCoordinator.Listener midiInputUiListener;
    private MidiRoutingController midiRoutingController;
    private AudioDiagnosticsController audioDiagnosticsController;
    private TextView status;
    private TextView audioDiagnostics;
    private TextView operationStatus;
    private TextView usbStatus;
    private TextView bleStatus;
    private MidiInputCoordinator midiInputCoordinator;
    private Button trackEnableButton;
    private Button soloButton;
    private ChannelMixController channelMixController;
    private ChannelControlsController channelControlsController;
    private ChannelAssignmentController channelAssignmentController;
    private TrackRestoreController trackRestoreController;
    private MainScreenInteractionController mainScreenInteractionController;
    private BleMidiSearchController bleMidiSearchController;
    private Button[] trackButtons = new Button[16];
    private Button[] trackMuteButtons = new Button[16];
    private Button[] trackSoloButtons = new Button[16];
    private ChannelVolumeSliderView[] trackVolumeSliders = new ChannelVolumeSliderView[16];
    private TextView[] trackVolumeValues = new TextView[16];
    private TextView[] trackInstrumentLabels = new TextView[16];
    private EffectsWorkspaceController effectsWorkspaceController;
    private MainScreenNavigationController mainScreenNavigationController;
    private MasterVolumeController masterVolumeController;
    private PolyphonyController polyphonyController;
    private TimbreSettingsController timbreSettingsController;
    private Spinner deviceSelector;
    private MidiDeviceSelectionController midiDeviceSelectionController;
    private TrackManager trackManager;
    private InstrumentPartStore instrumentPartStore;
    private MidiRoutingStore midiRoutingStore;
    private SoundFontManager soundFontManager;
    private SoundFontLibraryStore soundFontLibraryStore;
    private SoundFontWorkflowController soundFontWorkflowController;
    private SoundFontImportController soundFontImportController;
    private AudioLifecycleController audioLifecycleController;
    private AudioPlaybackService.LocalBinder audioPlaybackService;
    private boolean audioPlaybackServiceBound;
    private boolean activityResumed;
    private final ServiceConnection audioServiceConnection = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder service) {
            if (!(service instanceof AudioPlaybackService.LocalBinder)) return;
            audioPlaybackService = (AudioPlaybackService.LocalBinder) service;
            if (trackManager != null && midiRouter != null && midiRoutingController != null
                    && midiInputCoordinator != null) {
                audioPlaybackService.adoptMidiRuntime(new MidiBackgroundRuntime(trackManager,
                        midiRouter, midiRoutingController, midiInputCoordinator));
            }
            if (audioDiagnosticsController != null) audioPlaybackService.setListener(audioDiagnosticsController);
            if (masterVolumeController != null) masterVolumeController.applyTo(audioPlaybackService);
            if (activityResumed) audioPlaybackService.onActivityResumed();
        }
        @Override public void onServiceDisconnected(ComponentName name) {
            audioPlaybackService = null;
        }
    };
    // Shared across Activity recreation so queued native SF2 work remains serialized.
    private static final ExecutorService loader = Executors.newSingleThreadExecutor();
    private static final int PICK_SF2 = 71;
    private int pendingImportChannel = -1;
    private static final String STATE_SHOWING_SETTINGS = "showing_settings";
    private static final String STATE_SHOWING_EFFECTS = "showing_effects";
    private static final String STATE_SHOWING_CS80 = "showing_cs80";
    private static final int IMPORT_LIBRARY_ONLY = -2;
    private boolean showingSettings;
    private boolean showingEffects;
    private boolean showingCs80;
    private OperationStatusController operationStatusController;
    private MidiPanicController midiPanicController;
    private ResponsiveLayoutController responsiveLayoutController;

    private static final int MUTED = AppUi.MUTED;

    private NativeEngineLifecycle.Bridge createNativeEngineBridge() {
        return new NativeEngineLifecycle.Bridge() {
            @Override public boolean initialize() { return nativeBridge.nativeInit(); }
            @Override public void shutdown() { nativeBridge.nativeShutdown(); }
        };
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        requestNotificationPermissionIfNeeded();
        SystemInsetsController.configureWindow(this);
        showingSettings = state != null && state.getBoolean(STATE_SHOWING_SETTINGS, false);
        showingEffects = state != null && state.getBoolean(STATE_SHOWING_EFFECTS, false);
        showingCs80 = state != null && state.getBoolean(STATE_SHOWING_CS80, false);
        if (showingEffects || showingCs80) showingSettings = false;
        if (showingCs80) showingEffects = false;

        midiScreen = new MidiScreen(this);
        timbreScreen = new TimbreScreen(this);
        cs80Screen = new Cs80Screen(this, timbreScreen.detachCs80Panel());
        cs80Screen.setCs80Enabled(Cs80EnabledSettingsStore.load(this));
        cs80Screen.setListener(new Cs80Screen.Listener() {
            @Override public void onChannelSelected(int channel) {
                if (trackManager != null && trackManager.getActiveChannel() != channel) {
                    trackManager.select(channel);
                    updateTrackControls();
                }
            }
            @Override public void onCs80EnabledChanged(boolean enabled) {
                Cs80EnabledSettingsStore.save(MainActivity.this, enabled);
                if (audioLifecycleController != null && audioLifecycleController.isInitialized()) {
                    nativeBridge.nativeSetCs80Enabled(enabled);
                }
                showOperationStatus(enabled ? "Processamento CS-80 ativado." : "Processamento CS-80 desativado.");
            }
        });
        settingsScreen = new SettingsScreen(this);
        effectsScreen = new EffectsScreen(this);
        effectsSettingsController = new EffectsSettingsController(this, nativeBridge, effectsScreen);
        effectsScreen.addChannelEditor(timbreScreen.detachContent());

        status = midiScreen.status;
        audioDiagnostics = midiScreen.audioDiagnostics;
        trackButtons = midiScreen.trackButtons;
        trackMuteButtons = midiScreen.trackMuteButtons;
        trackSoloButtons = midiScreen.trackSoloButtons;
        trackVolumeSliders = midiScreen.trackVolumeSliders;
        trackVolumeValues = midiScreen.trackVolumeValues;
        trackInstrumentLabels = midiScreen.trackInstrumentLabels;
        trackEnableButton = midiScreen.trackEnableButton;
        soloButton = midiScreen.soloButton;

        deviceSelector = settingsScreen.deviceSelector;
        usbStatus = settingsScreen.usbStatus;
        bleStatus = settingsScreen.bleStatus;
        bleMidiSearchController = new BleMidiSearchController(this, settingsScreen.bleSearchButton, bleStatus);
        bleMidiSearchController.bind();
        settingsScreen.importLibraryButton.setOnClickListener(v -> openLibraryDocument());

        operationStatus = new TextView(this);
        operationStatus.setTextColor(MUTED);
        operationStatus.setTextSize(10);
        operationStatus.setGravity(Gravity.CENTER);
        operationStatus.setMaxLines(1);
        operationStatusController = new OperationStatusController(operationStatus);

        midiDeviceSelectionController = new MidiDeviceSelectionController(this, deviceSelector);
        midiDeviceSelectionController.bind();

        midiPanicController = new MidiPanicController(this, midiScreen.panicButton,
                () -> midiRouter,
                () -> showOperationStatus("Panic executado: todas as notas foram interrompidas."));
        midiPanicController.bind();

        // Os controladores mantêm os estados globais de áudio fora da Activity.
        masterVolumeController = new MasterVolumeController(this,
                midiScreen.masterVolumeSeekBar, midiScreen.masterVolumeKnob,
                midiScreen.masterVolumeValue, () -> audioPlaybackService, 
                message -> showOperationStatus(message));
        masterVolumeController.bind();
        polyphonyController = new PolyphonyController(this, nativeBridge,
                settingsScreen.polyphonySeekBar, settingsScreen.polyphonyValue,
                () -> audioLifecycleController.isInitialized(), message -> showOperationStatus(message));
        polyphonyController.bind();

        // A busca BLE é controlada por BleMidiSearchController.

        int initialScreen = showingSettings
                ? MainScreenNavigationController.SCREEN_SETTINGS
                : showingCs80 ? MainScreenNavigationController.SCREEN_CS80
                : MainScreenNavigationController.SCREEN_MIXER;
        MainScreenLayoutController.Layout screenLayout = new MainScreenLayoutController(
                this, midiScreen, timbreScreen, effectsScreen, settingsScreen, cs80Screen,
                operationStatus, showingEffects && initialScreen == MainScreenNavigationController.SCREEN_MIXER,
                initialScreen, new MainScreenLayoutController.Listener() {
            @Override public void onScreenSelected(int screen) {
                showMainScreen(screen);
            }
            @Override public void onEffectsOpenChanged(boolean open) {
                showingEffects = open;
            }
        }).build();
        effectsWorkspaceController = screenLayout.effectsWorkspaceController;
        mainScreenNavigationController = screenLayout.navigationController;
        responsiveLayoutController = screenLayout.responsiveLayoutController;
        setContentView(screenLayout.root);

        audioLifecycleController = new AudioLifecycleController(createNativeEngineBridge());
        if (audioLifecycleController.acquire()) {
            nativeBridge.nativeSetCs80Enabled(Cs80EnabledSettingsStore.load(this));
            retainedMidiRuntime = AudioPlaybackService.getRetainedMidiRuntime();
            if (retainedMidiRuntime == null) {
                TrackStateInitializationController.State trackState =
                        new TrackStateInitializationController(this, nativeBridge).initialize();
                soundFontManager = trackState.soundFontManager;
                soundFontLibraryStore = trackState.soundFontLibraryStore;
                trackManager = trackState.trackManager;
                instrumentPartStore = trackState.instrumentPartStore;
                midiRoutingStore = trackState.midiRoutingStore;
            } else {
                soundFontManager = new SoundFontManager(this);
                soundFontLibraryStore = new SoundFontLibraryStore(this, soundFontManager);
                trackManager = retainedMidiRuntime.trackManager;
                instrumentPartStore = trackManager.getInstrumentPartStore();
                midiRoutingStore = trackManager.getMidiRoutingStore();
                midiRoutingController = retainedMidiRuntime.midiRoutingController;
                midiRouter = retainedMidiRuntime.midiRouter;
            }
            soundFontWorkflowController = new SoundFontWorkflowController(this, nativeBridge,
                    loader, soundFontManager, soundFontLibraryStore, trackManager,
                    settingsScreen.libraryListContainer, new SoundFontWorkflowController.Listener() {
                @Override public void onStatus(String message) { showOperationStatus(message); }
                @Override public void onTrackUpdated() { updateTrackControls(); }
            });
            soundFontImportController = new SoundFontImportController(this, loader,
                    soundFontManager, trackManager,
                    midiScreen.importProgressBar, midiScreen.importProgressText, midiScreen.importProgressPanel,
                    settingsScreen.importProgressBar, settingsScreen.importProgressText,
                    settingsScreen.importProgressPanel, new SoundFontImportController.Listener() {
                @Override public void onStatus(String message) { showOperationStatus(message); }
                @Override public void onLibrariesChanged() {
                    if (soundFontWorkflowController != null) soundFontWorkflowController.refreshLibraryList();
                }
                @Override public void onTrackUpdated() { updateTrackControls(); }
            });

            timbreSettingsController = new TimbreSettingsController(this, nativeBridge,
                    () -> audioLifecycleController.isInitialized(), message -> showOperationStatus(message));
            timbreScreen.setListener(timbreSettingsController);
            for (int channel = 0; channel < 16; channel++) {
                timbreSettingsController.restoreChannel(channel);
            }
            if (midiRoutingController == null) {
                midiRoutingController = new MidiRoutingController(this, nativeBridge,
                        trackManager, instrumentPartStore, midiRoutingStore, createMidiRoutingListener());
                midiRouter = midiRoutingController.createRouter();
            } else {
                midiRoutingController.attach(this, createMidiRoutingListener());
            }
            polyphonyController.restoreAfterEngineInitialization();
            effectsSettingsController.restore();
            effectsInteractionController = new EffectsInteractionController(this,
                    nativeBridge, effectsScreen, effectsSettingsController,
                    trackManager, midiRouter, channelControlsMidiSource);
            effectsInteractionController.bind();
            soundFontWorkflowController.refreshLibraryList();
            channelMixController = new ChannelMixController(trackManager, nativeBridge);
            channelControlsController = new ChannelControlsController(this, midiScreen,
                    trackManager, channelMixController, timbreScreen, cs80Screen,
                    () -> { if (midiRouter != null) midiRouter.refreshPartRouting(); });
            channelAssignmentController = new ChannelAssignmentController(this, trackManager,
                    soundFontWorkflowController, new ChannelAssignmentController.Listener() {
                @Override public void onNoEmptyChannels() {
                    showOperationStatus("Todos os canais já possuem instrumento.");
                }
                @Override public void onChannelSelected(int channel) {
                    updateTrackControls();
                }
            });
            mainScreenInteractionController = new MainScreenInteractionController(
                    this, midiScreen, trackManager, instrumentPartStore, midiRoutingStore,
                    midiRouter, soundFontWorkflowController, channelAssignmentController,
                    this::updateTrackControls);
            mainScreenInteractionController.bind();
            new ChannelStripInteractionController(this, midiScreen, trackManager,
                    channelMixController, nativeBridge,
                    new ChannelStripInteractionController.Listener() {
                @Override public boolean isAudioInitialized() { return audioLifecycleController.isInitialized(); }
                @Override public void onChannelSelected(int channel) {
                    effectsScreen.setMidiChannel(channel,
                            ChannelMidiSettingsStore.load(MainActivity.this, channel));
                    updateTrackControls();
                }
                @Override public void onInstrumentRequested(int channel) {
                    soundFontWorkflowController.showLibraryPicker(channel);
                }
                @Override public void onVolumeSaved(int channel, int volume) {
                    showOperationStatus(getString(R.string.channel_volume_saved, channel + 1, volume));
                }
                @Override public void onChannelMixChanged() {
                    updateTrackControls();
                }
            }).bind();
            for (int channel = 0; channel < 16; channel++) {
                nativeBridge.nativeSetTrackVolume(channel, ChannelVolumeSettingsStore.load(this, channel));
            }
            trackRestoreController = new TrackRestoreController(this, trackManager, loader,
                    audioLifecycleController.shouldRestoreNativeState(),
                    channelControlsController, midiRouter, channelControlsMidiSource,
                    this::showOperationStatus);
            trackRestoreController.restore();
            audioDiagnosticsController = new AudioDiagnosticsController(this, audioDiagnostics,
                    () -> midiRouter, this::showOperationStatus);
            if (retainedMidiRuntime == null) {
                midiInputCoordinator = new MidiInputCoordinator(this, midiRouter,
                        midiDeviceSelectionController, bleMidiSearchController, createMidiInputListener());
                midiInputCoordinator.start();
            } else {
                midiInputCoordinator = retainedMidiRuntime.midiInputCoordinator;
                midiInputCoordinator.attachUi(this, midiDeviceSelectionController,
                        bleMidiSearchController, createMidiInputListener());
            }
            connectAudioPlaybackService();
        } else status.setText(getString(R.string.engine_start_failed));
    }


    private MidiRoutingController.Listener createMidiRoutingListener() {
        midiRoutingUiListener = new MidiRoutingController.Listener() {
            @Override public void onPresetChanged() { updateTrackControls(); }
            @Override public void onMidiActivity(int channel) {
                if (midiScreen != null) midiScreen.showMidiActivity(channel);
            }
        };
        return midiRoutingUiListener;
    }

    private MidiInputCoordinator.Listener createMidiInputListener() {
        midiInputUiListener = message -> {
            if (isFinishing() || isDestroyed()) return;
            usbStatus.setText(getString(R.string.usb_status, message));
            usbStatus.setTextColor((message.startsWith("Conectado")
                    || message.startsWith("Controlador conectado"))
                    ? VisualTheme.SUCCESS : MUTED);
        };
        return midiInputUiListener;
    }

    private void requestNotificationPermissionIfNeeded() {
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 8205);
        }
    }

    private void connectAudioPlaybackService() {
        try {
            AudioPlaybackService.start(this);
            audioPlaybackServiceBound = bindService(
                    new Intent(this, AudioPlaybackService.class),
                    audioServiceConnection, BIND_AUTO_CREATE);
            if (!audioPlaybackServiceBound) {
                showOperationStatus("Não foi possível conectar à sessão de áudio.");
            }
        } catch (RuntimeException error) {
            showOperationStatus("Não foi possível ativar a reprodução em segundo plano.");
        }
    }

    @Override protected void onResume() {
        super.onResume();
        activityResumed = true;
        if (audioPlaybackService != null) audioPlaybackService.onActivityResumed();
    }

    @Override protected void onPause() {
        activityResumed = false;
        if (audioPlaybackService != null) audioPlaybackService.onActivityPaused();
        super.onPause();
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (midiInputCoordinator != null) midiInputCoordinator.onPermissionResult(requestCode, grantResults);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_SF2) return;
        int requestedChannel = pendingImportChannel;
        pendingImportChannel = -1;
        if (resultCode != RESULT_OK || data == null || data.getData() == null
                || soundFontImportController == null) return;
        soundFontImportController.importSelectedDocument(data.getData(), requestedChannel);
    }

    private void openLibraryDocument() {
        pendingImportChannel = IMPORT_LIBRARY_ONLY;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, PICK_SF2);
    }


    private void updateTrackControls() {
        if (channelControlsController != null) channelControlsController.refresh();
    }

    private void showOperationStatus(String message) {
        if (operationStatusController != null) operationStatusController.show(message);
    }

    private void showMainScreen(int screen) {
        if (mainScreenNavigationController == null) return;
        mainScreenNavigationController.show(screen);
        showingSettings = mainScreenNavigationController.isSettingsVisible();
        showingCs80 = mainScreenNavigationController.isCs80Visible();
        effectsWorkspaceController.setOpen(false);
        showingEffects = false;
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        outState.putBoolean(STATE_SHOWING_SETTINGS, showingSettings);
        outState.putBoolean(STATE_SHOWING_EFFECTS,
                effectsWorkspaceController != null && effectsWorkspaceController.isOpen());
        outState.putBoolean(STATE_SHOWING_CS80, showingCs80);
        super.onSaveInstanceState(outState);
    }

    @Override public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);

        if (responsiveLayoutController != null) {
            responsiveLayoutController.onConfigurationChanged(newConfig);
        }
    }

    @Override protected void onDestroy() {
        if (audioPlaybackService != null && audioDiagnosticsController != null) {
            audioPlaybackService.clearListener(audioDiagnosticsController);
        }
        if (audioPlaybackServiceBound) {
            unbindService(audioServiceConnection);
            audioPlaybackServiceBound = false;
        }
        audioPlaybackService = null;
        boolean runtimeRetained = AudioPlaybackService.ownsMidiRuntime(midiRouter);
        if (runtimeRetained) {
            if (midiInputCoordinator != null) midiInputCoordinator.detachUi(this);
            if (midiRoutingController != null) midiRoutingController.detach(this);
        }
        new MainActivityShutdownController(operationStatusController,
                runtimeRetained ? null : midiInputCoordinator, bleMidiSearchController,
                runtimeRetained ? null : midiRouter, audioLifecycleController, loader).close();
        midiInputCoordinator = null;
        bleMidiSearchController = null;
        midiRouter = null;
        super.onDestroy();
    }
}
