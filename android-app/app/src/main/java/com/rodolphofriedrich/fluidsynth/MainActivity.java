package com.rodolphofriedrich.fluidsynth;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.content.Intent;
import android.media.midi.MidiDeviceInfo;
import android.os.Bundle;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.content.res.Configuration;
import android.view.WindowInsets;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.ProgressBar;
import android.widget.Switch;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class MainActivity extends Activity {
    private final NativeBridge nativeBridge = new NativeBridge();
    private MidiScreen midiScreen;
    private TimbreScreen timbreScreen;
    private Cs80Screen cs80Screen;
    private Cs80ModulationMatrixPanel cs80ModulationMatrixPanel;
    private SettingsScreen settingsScreen;
    private EffectsScreen effectsScreen;
    private final Object channelControlsMidiSource = new Object();
    private MidiRouter midiRouter;
    private AudioEngine audioEngine;
    private TextView status;
    private TextView audioDiagnostics;
    private TextView operationStatus;
    private TextView usbStatus;
    private TextView bleStatus;
    private UsbMidiInput usbMidiInput;
    private BleMidiInput bleMidiInput;
    private Button trackEnableButton;
    private Button soloButton;
    private Button selectInstrumentButton;
    private SeekBar masterVolumeSeekBar;
    private TextView masterVolumeValue;
    private ChannelMixController channelMixController;
    private Switch bleSearchButton;
    private boolean updatingBleSearchSwitch;
    private Button[] trackButtons = new Button[16];
    private Button[] trackMuteButtons = new Button[16];
    private Button[] trackSoloButtons = new Button[16];
    private SeekBar[] trackVolumeSeekBars = new SeekBar[16];
    private TextView[] trackVolumeValues = new TextView[16];
    private TextView[] trackInstrumentLabels = new TextView[16];
    private LinearLayout workspace;
    private EffectsWorkspaceController effectsWorkspaceController;
    private SeekBar polyphonySeekBar;
    private TextView polyphonyValue;
    private SeekBar velocitySeekBar;
    private TextView velocityValue;
    private KnobView masterVolumeKnob, velocityKnob;
    private int currentVelocity = 100;
    private ProgressBar importProgressBar;
    private TextView importProgressText;
    private View importProgressPanel;
    private LinearLayout libraryListContainer;
    private Spinner deviceSelector;
    private int currentPolyphony = 512;
    private int appliedPolyphony = 512;
    private final List<MidiDeviceInfo> availableMidiDevices = new ArrayList<>();
    private TrackManager trackManager;
    private InstrumentPartStore instrumentPartStore;
    private MidiRoutingStore midiRoutingStore;
    private SoundFontManager soundFontManager;
    private SoundFontLibraryStore soundFontLibraryStore;
    private boolean initialized;
    private final ExecutorService loader = Executors.newSingleThreadExecutor();
    private static final int PICK_SF2 = 71;
    private int pendingImportChannel = -1;
    private static final String STATE_SHOWING_SETTINGS = "showing_settings";
    private static final String STATE_SHOWING_EFFECTS = "showing_effects";
    private static final String STATE_SHOWING_CS80 = "showing_cs80";
    private static final int IMPORT_LIBRARY_ONLY = -2;
    private boolean showingSettings;
    private boolean showingEffects;
    private boolean showingCs80;
    private final Handler statusHandler = new Handler(Looper.getMainLooper());
    private final Runnable hideOperationStatus = () -> {
        if (operationStatus != null) operationStatus.setVisibility(View.GONE);
    };

    private static final int BG = AppUi.BG;
    private static final int PANEL = AppUi.PANEL;
    private static final int CONTROL = AppUi.CONTROL;
    private static final int ACCENT = AppUi.ACCENT;
    private static final int TEXT = AppUi.TEXT;
    private static final int MUTED = AppUi.MUTED;

    private NativeEngineLifecycle.Bridge createNativeEngineBridge() {
        return new NativeEngineLifecycle.Bridge() {
            @Override public boolean initialize() { return nativeBridge.nativeInit(); }
            @Override public void shutdown() { nativeBridge.nativeShutdown(); }
        };
    }

    private GradientDrawable rounded(int color, int radiusDp, int strokeColor) {
        return AppUi.rounded(this, color, radiusDp, strokeColor);
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getWindow().setDecorFitsSystemWindows(false);
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
        showingSettings = state != null && state.getBoolean(STATE_SHOWING_SETTINGS, false);
        showingEffects = state != null && state.getBoolean(STATE_SHOWING_EFFECTS, false);
        showingCs80 = state != null && state.getBoolean(STATE_SHOWING_CS80, false);
        if (showingEffects || showingCs80) showingSettings = false;
        if (showingCs80) showingEffects = false;

        midiScreen = new MidiScreen(this);
        timbreScreen = new TimbreScreen(this);
        cs80ModulationMatrixPanel = new Cs80ModulationMatrixPanel(this);
        cs80Screen = new Cs80Screen(this, timbreScreen.detachCs80Panel(),
                cs80ModulationMatrixPanel.view());
        cs80ModulationMatrixPanel.setListener((channel, values, tracking) -> {
            if (initialized) nativeBridge.nativeSetTrackModulationMatrix(channel, values);
            if (!tracking) {
                Cs80ModulationMatrixStore.save(MainActivity.this, channel, values);
                showOperationStatus("Canal " + (channel + 1) + ": matriz de modulação salva.");
            }
        });
        cs80Screen.setListener(channel -> {
            if (trackManager != null && trackManager.getActiveChannel() != channel) {
                trackManager.select(channel);
                updateTrackControls();
            }
        });
        settingsScreen = new SettingsScreen(this);
        effectsScreen = new EffectsScreen(this);
        effectsScreen.addChannelEditor(timbreScreen.detachContent());

        status = midiScreen.status;
        audioDiagnostics = midiScreen.audioDiagnostics;
        trackButtons = midiScreen.trackButtons;
        trackMuteButtons = midiScreen.trackMuteButtons;
        trackSoloButtons = midiScreen.trackSoloButtons;
        trackVolumeSeekBars = midiScreen.trackVolumeSeekBars;
        trackVolumeValues = midiScreen.trackVolumeValues;
        trackInstrumentLabels = midiScreen.trackInstrumentLabels;
        selectInstrumentButton = midiScreen.selectInstrumentButton;
        trackEnableButton = midiScreen.trackEnableButton;
        soloButton = midiScreen.soloButton;
        masterVolumeSeekBar = midiScreen.masterVolumeSeekBar;
        masterVolumeValue = midiScreen.masterVolumeValue;
        masterVolumeKnob = midiScreen.masterVolumeKnob;
        velocitySeekBar = midiScreen.velocitySeekBar;
        velocityValue = midiScreen.velocityValue;
        velocityKnob = midiScreen.velocityKnob;

        deviceSelector = settingsScreen.deviceSelector;
        usbStatus = settingsScreen.usbStatus;
        bleStatus = settingsScreen.bleStatus;
        polyphonySeekBar = settingsScreen.polyphonySeekBar;
        polyphonyValue = settingsScreen.polyphonyValue;
        bleSearchButton = settingsScreen.bleSearchButton;
        importProgressText = midiScreen.importProgressText;
        importProgressBar = midiScreen.importProgressBar;
        importProgressPanel = midiScreen.importProgressPanel;
        libraryListContainer = settingsScreen.libraryListContainer;
        settingsScreen.importLibraryButton.setOnClickListener(v -> openLibraryDocument());

        operationStatus = new TextView(this);
        operationStatus.setTextColor(MUTED);
        operationStatus.setTextSize(10);
        operationStatus.setGravity(Gravity.CENTER);
        operationStatus.setMaxLines(1);

        deviceSelector.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, android.view.View view, int position, long id) {
                if (usbMidiInput == null) return;
                int targetId = position == 0 ? -1
                        : (position - 1 < availableMidiDevices.size()
                            ? availableMidiDevices.get(position - 1).getId() : -1);
                if (usbMidiInput.getSelectedDeviceId() != targetId) {
                    usbMidiInput.selectDevice(targetId);
                }
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        for (int i = 0; i < trackButtons.length; i++) {
            final int channel = i;
            trackButtons[i].setOnClickListener(v -> {
                if (trackManager != null) {
                    trackManager.select(channel);
                    effectsScreen.setMidiChannel(channel,
                            ChannelMidiSettingsStore.load(MainActivity.this, channel));
                    updateTrackControls();
                    showSoundFontLibraryPicker(channel);
                }
            });
            trackMuteButtons[i].setOnClickListener(v -> {
                if (trackManager == null) return;
                boolean enabled = trackManager.get(channel).isEnabled();
                if (channelMixController != null) channelMixController.setMuted(channel, enabled);
                else trackManager.setEnabled(channel, !enabled);
                updateTrackControls();
            });
            trackSoloButtons[i].setOnClickListener(v -> {
                if (channelMixController == null) return;
                channelMixController.toggleSolo(channel);
                updateTrackControls();
            });
            trackVolumeSeekBars[i].setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    trackVolumeValues[channel].setText(progress + "%");
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {
                    int volume = seekBar.getProgress();
                    if (initialized) nativeBridge.nativeSetTrackVolume(channel, volume);
                    ChannelVolumeSettingsStore.save(MainActivity.this, channel, volume);
                    showOperationStatus(getString(R.string.channel_volume_saved, channel + 1, volume));
                }
            });
        }

        midiScreen.panicButton.setOnClickListener(v -> {
            if (midiRouter == null) return;
            new android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle("Panic MIDI")
                    .setMessage("Interromper todas as notas e liberar o sustain nos 16 canais?")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Interromper", (dialog, which) -> {
                        if (midiRouter != null) midiRouter.panic();
                        showOperationStatus("Panic executado: todas as notas foram interrompidas.");
                    })
                    .show();
        });

        selectInstrumentButton.setOnClickListener(v -> {
            if (trackManager != null) showSoundFontLibraryPicker(trackManager.getActiveChannel());
        });
        midiScreen.addChannelButton.setOnClickListener(v -> showAddChannelPicker());
        midiScreen.routingButton.setOnClickListener(v -> MidiRoutingSheet.show(this,
                trackManager, instrumentPartStore, midiRoutingStore, () -> {
                    if (midiRouter != null) midiRouter.panic();
                    updateTrackControls();
                }));
        trackEnableButton.setOnClickListener(v -> {
            if (trackManager == null) return;
            int channel = trackManager.getActiveChannel();
            boolean enabled = !trackManager.get(channel).isEnabled();
            if (channelMixController != null) channelMixController.setMuted(channel, !enabled);
            else trackManager.setEnabled(channel, enabled);
            updateTrackControls();
        });
        soloButton.setOnClickListener(v -> {
            if (trackManager == null || channelMixController == null) return;
            channelMixController.toggleSolo(trackManager.getActiveChannel());
            updateTrackControls();
        });

        polyphonySeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                currentPolyphony = (progress + 1) * PolyphonySettingsStore.STEP;
                polyphonyValue.setText(getString(R.string.polyphony_value, currentPolyphony));
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                if (initialized && !nativeBridge.nativeSetPolyphony(currentPolyphony)) {
                    currentPolyphony = appliedPolyphony;
                    polyphonySeekBar.setProgress((appliedPolyphony / PolyphonySettingsStore.STEP) - 1);
                    polyphonyValue.setText(getString(R.string.polyphony_value, appliedPolyphony));
                    showOperationStatus(getString(R.string.operation_polyphony_failed));
                    return;
                }
                appliedPolyphony = currentPolyphony;
                PolyphonySettingsStore.save(MainActivity.this, currentPolyphony);
                showOperationStatus(getString(R.string.operation_polyphony_saved, currentPolyphony));
            }
        });

        bleSearchButton.setOnCheckedChangeListener((button, checked) -> {
            if (updatingBleSearchSwitch) return;
            if (bleMidiInput == null) {
                updateBleSearchButton();
                return;
            }
            bleMidiInput.setScanningEnabled(checked);
            updateBleSearchButton();
        });
        velocityKnob.setValue((currentVelocity - 1) / 126f);
        velocityValue.setText(String.valueOf(currentVelocity));
        velocityKnob.setListener((knob, value, tracking) -> {
            currentVelocity = Math.max(1, Math.min(127, 1 + Math.round(value * 126f)));
            velocityValue.setText(String.valueOf(currentVelocity));
            velocitySeekBar.setProgress(currentVelocity - 1);
            if (!tracking) {
                VelocitySettingsStore.save(MainActivity.this, currentVelocity);
                showOperationStatus(getString(R.string.operation_velocity_saved, currentVelocity));
            }
        });

        int savedMasterVolume = MasterVolumeSettingsStore.load(this);
        masterVolumeKnob.setValue(savedMasterVolume / 100f);
        masterVolumeSeekBar.setProgress(savedMasterVolume);
        masterVolumeValue.setText(getString(R.string.master_volume_value, savedMasterVolume));
        masterVolumeKnob.setListener((knob, value, tracking) -> {
            int volume = Math.max(0, Math.min(100, Math.round(value * 100f)));
            masterVolumeValue.setText(getString(R.string.master_volume_value, volume));
            masterVolumeSeekBar.setProgress(volume);
            if (audioEngine != null) audioEngine.setMasterVolume(volume / 100f);
            if (!tracking) {
                MasterVolumeSettingsStore.save(MainActivity.this, volume);
                showOperationStatus(getString(R.string.master_volume_saved, volume));
            }
        });

        ScrollView midiScroll = midiScreen.scrollView;
        ScrollView settingsScroll = settingsScreen.scrollView;
        ScrollView effectsScroll = effectsScreen.scrollView;
        ScrollView cs80Scroll = cs80Screen.scrollView;
        // Safe area: mantém a última faixa e o fim das páginas acima da navegação fixa.
        int navigationSafeSpace = AppUi.dp(this, 104);
        midiScroll.setClipToPadding(false);
        midiScroll.setPadding(0, 0, 0, navigationSafeSpace);
        effectsScroll.setClipToPadding(false);
        effectsScroll.setPadding(0, 0, 0, navigationSafeSpace);
        settingsScroll.setClipToPadding(false);
        settingsScroll.setPadding(0, 0, 0, navigationSafeSpace);
        cs80Scroll.setClipToPadding(false);
        cs80Scroll.setPadding(0, 0, 0, navigationSafeSpace);
        workspace = new LinearLayout(this);
        workspace.setOrientation(LinearLayout.HORIZONTAL);
        workspace.setBackgroundColor(BG);
        workspace.addView(midiScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        workspace.addView(effectsScroll, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.MATCH_PARENT, 0f));
        effectsWorkspaceController = new EffectsWorkspaceController(this, workspace,
                midiScroll, effectsScroll, midiScreen.effectsToggleButton);
        effectsWorkspaceController.setOpen(showingEffects && !showingSettings && !showingCs80);
        midiScreen.effectsToggleButton.setOnClickListener(v -> {
            if (showingSettings || showingCs80) return;
            effectsWorkspaceController.toggle();
            showingEffects = effectsWorkspaceController.isOpen();
        });

        LinearLayout screenHost = new LinearLayout(this);
        screenHost.setOrientation(LinearLayout.VERTICAL);
        screenHost.setBackgroundColor(BG);
        screenHost.addView(midiScreen.topControls, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        screenHost.addView(workspace, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        screenHost.addView(settingsScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        screenHost.addView(cs80Scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        settingsScroll.setVisibility(showingSettings ? View.VISIBLE : View.GONE);
        cs80Scroll.setVisibility(showingCs80 ? View.VISIBLE : View.GONE);
        workspace.setVisibility(showingSettings || showingCs80 ? View.GONE : View.VISIBLE);
        midiScreen.topControls.setVisibility(showingSettings || showingCs80 ? View.GONE : View.VISIBLE);

        operationStatus.setPadding(AppUi.dp(this, 12), AppUi.dp(this, 3), AppUi.dp(this, 12), AppUi.dp(this, 3));
        operationStatus.setBackgroundColor(Color.TRANSPARENT);
        operationStatus.setVisibility(View.GONE);
        LinearLayout.LayoutParams operationStatusParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        operationStatusParams.setMargins(AppUi.dp(this, 16), AppUi.dp(this, 2), AppUi.dp(this, 16), AppUi.dp(this, 2));
        operationStatus.setMaxLines(1);
        operationStatus.setEllipsize(android.text.TextUtils.TruncateAt.END);
        operationStatus.setGravity(Gravity.CENTER_VERTICAL);
        operationStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        screenHost.addView(operationStatus, 0, operationStatusParams);

        LinearLayout navigation = new LinearLayout(this);
        navigation.setOrientation(LinearLayout.HORIZONTAL);
        navigation.setPadding(AppUi.dp(this, 12), AppUi.dp(this, 2), AppUi.dp(this, 12), AppUi.dp(this, 2));
        navigation.setBackgroundColor(BG);

        Button midiTab = NavigationTabFactory.create(this, "♫", "Mixer",
                !showingSettings && !showingCs80, "Mixer" + (!showingSettings && !showingCs80 ? " selecionado" : ""));
        Button settingsTab = NavigationTabFactory.create(this, "⚙", "Config.",
                showingSettings, "Configurações" + (showingSettings ? " selecionado" : ""));
        Button cs80Tab = NavigationTabFactory.create(this, "〰", "CS-80",
                showingCs80, "Editor CS-80" + (showingCs80 ? " selecionado" : ""));

        LinearLayout.LayoutParams tabParams = new LinearLayout.LayoutParams(0,
                AppUi.dp(this, 56), 1f);
        tabParams.setMargins(AppUi.dp(this, 4), 0, AppUi.dp(this, 4), 0);
        navigation.addView(midiTab, tabParams);
        navigation.addView(settingsTab, new LinearLayout.LayoutParams(tabParams));
        navigation.addView(cs80Tab, new LinearLayout.LayoutParams(tabParams));
        midiTab.setOnClickListener(v -> showMainScreen(0, workspace, settingsScroll, cs80Scroll,
                midiScreen.topControls, midiTab, settingsTab, cs80Tab));
        settingsTab.setOnClickListener(v -> showMainScreen(1, workspace, settingsScroll, cs80Scroll,
                midiScreen.topControls, midiTab, settingsTab, cs80Tab));
        cs80Tab.setOnClickListener(v -> showMainScreen(2, workspace, settingsScroll, cs80Scroll,
                midiScreen.topControls, midiTab, settingsTab, cs80Tab));

        screenHost.addView(navigation, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        screenHost.setBackgroundColor(BG);
        applySystemInsets(screenHost);
        setContentView(screenHost);
        screenHost.requestApplyInsets();

        initialized = NativeEngineLifecycle.acquire(createNativeEngineBridge());
        if (initialized) {
            for (int channel = 0; channel < 16; channel++) {
                nativeBridge.nativeSetTrackTuning(channel,
                        SampleTuningSettingsStore.loadCoarse(this, channel),
                        SampleTuningSettingsStore.loadFine(this, channel));
                nativeBridge.nativeSetTrackFilterAdsr(channel,
                        TimbreFilterAdsrSettingsStore.load(this, channel, "cutoff", TimbreFilterAdsrSettingsStore.DEFAULT_CUTOFF_HZ),
                        TimbreFilterAdsrSettingsStore.load(this, channel, "resonance", TimbreFilterAdsrSettingsStore.DEFAULT_RESONANCE),
                        TimbreFilterAdsrSettingsStore.load(this, channel, "attack", TimbreFilterAdsrSettingsStore.DEFAULT_ATTACK_SECONDS),
                        TimbreFilterAdsrSettingsStore.load(this, channel, "decay", TimbreFilterAdsrSettingsStore.DEFAULT_DECAY_SECONDS),
                        TimbreFilterAdsrSettingsStore.load(this, channel, "sustain", TimbreFilterAdsrSettingsStore.DEFAULT_SUSTAIN_PERCENT),
                        TimbreFilterAdsrSettingsStore.load(this, channel, "release", TimbreFilterAdsrSettingsStore.DEFAULT_RELEASE_SECONDS));
                nativeBridge.nativeSetTrackLfo(channel,
                        TimbreLfoSettingsStore.loadRate(this, channel),
                        TimbreLfoSettingsStore.loadDepth(this, channel));
                nativeBridge.nativeSetTrackEffectSends(channel,
                        TimbreEffectSendSettingsStore.loadReverb(this, channel),
                        TimbreEffectSendSettingsStore.loadChorus(this, channel));
            }
            midiRouter = new MidiRouter(nativeBridge, (channel, bank, program) ->
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed() && trackManager != null
                                && trackManager.updatePresetFromMidi(channel, bank, program,
                                        getString(R.string.midi_program_fallback, program + 1))) {
                            updateTrackControls();
                        }
                    }));

            instrumentPartStore = new InstrumentPartStore(this);
            midiRoutingStore = new MidiRoutingStore(this, instrumentPartStore);
            midiRouter.setPartRouter(new MidiPartRouter(instrumentPartStore, midiRoutingStore,
                    (status, data1, data2) -> nativeBridge.nativeMidiEvent(status, data1, data2),
                    part -> {
                        String id = part.getId();
                        if (id == null || !id.startsWith("legacy-channel-")) return -1;
                        try {
                            int channel = Integer.parseInt(id.substring("legacy-channel-".length()));
                            return channel >= 0 && channel < 16 && trackManager != null
                                    && trackManager.get(channel).hasSoundFont() ? channel : -1;
                        } catch (NumberFormatException ignored) {
                            return -1;
                        }
                    }));
            for (int channel = 0; channel < 16; channel++) {
                midiRouter.setVelocityCurve(channel, VelocityCurveSettingsStore.load(this, channel));
            }
            midiRouter.setActivityListener((channel, command) ->
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed() && midiScreen != null) {
                            midiScreen.showMidiActivity(channel);
                        }
                    }));
            currentPolyphony = PolyphonySettingsStore.load(this);
            polyphonySeekBar.setProgress((currentPolyphony / PolyphonySettingsStore.STEP) - 1);
            if (nativeBridge.nativeSetPolyphony(currentPolyphony)) {
                appliedPolyphony = currentPolyphony;
            } else {
                currentPolyphony = PolyphonySettingsStore.DEFAULT;
                appliedPolyphony = PolyphonySettingsStore.DEFAULT;
                polyphonySeekBar.setProgress((appliedPolyphony / PolyphonySettingsStore.STEP) - 1);
                polyphonyValue.setText(getString(R.string.polyphony_value, appliedPolyphony));
                showOperationStatus(getString(R.string.operation_polyphony_restore_failed));
            }
            restoreEffectsSettings();
            effectsScreen.setListener(new EffectsScreen.Listener() {
                @Override public void onMidiPageSelected() {
                    if (trackManager != null) {
                        int channel = trackManager.getActiveChannel();
                        effectsScreen.setMidiChannel(channel, ChannelMidiSettingsStore.load(MainActivity.this, channel));
                    }
                }
                @Override public void onEffectActive(int effect, boolean active) {
                    EffectsSettingsStore.saveActive(MainActivity.this, effect, active);
                    if (effect == EffectsScreen.REVERB) nativeBridge.nativeSetReverbActive(active);
                    else nativeBridge.nativeSetChorusActive(active);
                }
                @Override public void onParamChanged(int effect, int param, float value) {
                    applyEffectParameters(effect);
                }
                @Override public void onPresetApplied(int effect) {
                    applyEffectParameters(effect);
                }
            });
            effectsScreen.setMidiListener(new ChannelMidiEffectsPage.Listener() {
                @Override public void onControlChanged(int channel, int controller, int value) {
                    if (midiRouter != null) midiRouter.send(channelControlsMidiSource,
                            0xB0 | channel, controller, value);
                }
                @Override public void onControlCommitted(int channel, int controller, int value) {
                    ChannelMidiSettingsStore.save(MainActivity.this, channel, controller, value);
                }
                @Override public void onSustainChanged(int channel, boolean active) {
                    if (midiRouter != null) midiRouter.send(channelControlsMidiSource,
                            0xB0 | channel, 64, active ? 127 : 0);
                }
                @Override public void onVelocityCurveChanged(int channel, int curve) {
                    if (midiRouter != null) midiRouter.setVelocityCurve(channel, curve);
                }
            });
            timbreScreen.setListener(new TimbreScreen.Listener() {
                @Override public void onSampleTuningChanged(int channel, int coarseSemitones,
                        int fineCents, boolean tracking) {
                    if (initialized) nativeBridge.nativeSetTrackTuning(channel, coarseSemitones, fineCents);
                    if (!tracking) {
                        SampleTuningSettingsStore.save(MainActivity.this, channel, coarseSemitones, fineCents);
                        showOperationStatus("Canal " + (channel + 1) + ": afinação salva.");
                    }
                }
                @Override public void onFilterAdsrChanged(int channel, float cutoff, float resonance,
                        float attack, float decay, float sustain, float release, boolean tracking) {
                    if (initialized) nativeBridge.nativeSetTrackFilterAdsr(channel, cutoff, resonance,
                            attack, decay, sustain, release);
                    if (!tracking) {
                        TimbreFilterAdsrSettingsStore.save(MainActivity.this, channel, cutoff,
                                resonance, attack, decay, sustain, release);
                        showOperationStatus("Canal " + (channel + 1) + ": filtro e envelope salvos.");
                    }
                }
                @Override public void onLfoChanged(int channel, float rateHz, float depthCents,
                        boolean tracking) {
                    if (initialized) nativeBridge.nativeSetTrackLfo(channel, rateHz, depthCents);
                    if (!tracking) {
                        TimbreLfoSettingsStore.save(MainActivity.this, channel, rateHz, depthCents);
                        showOperationStatus("Canal " + (channel + 1) + ": LFO salvo.");
                    }
                }
                @Override public void onEffectSendsChanged(int channel, int reverbSend,
                        int chorusSend, boolean tracking) {
                    if (initialized) nativeBridge.nativeSetTrackEffectSends(channel, reverbSend, chorusSend);
                    if (!tracking) {
                        TimbreEffectSendSettingsStore.save(MainActivity.this, channel, reverbSend, chorusSend);
                        showOperationStatus("Canal " + (channel + 1) + ": envios de efeitos salvos.");
                    }
                }
                @Override public void onCs80SettingsChanged(int channel, float[] values, boolean tracking) {
                    if (initialized) nativeBridge.nativeSetTrackCs80(channel, values);
                    if (!tracking) {
                        Cs80TimbreSettingsStore.save(MainActivity.this, channel, values);
                        showOperationStatus("Canal " + (channel + 1) + ": síntese avançada salva.");
                    }
                }
            });
            currentVelocity = VelocitySettingsStore.load(this);
            velocitySeekBar.setProgress(currentVelocity - 1);
            velocityKnob.setValue((currentVelocity - 1) / 126f);
            velocityValue.setText(String.valueOf(currentVelocity));
            soundFontManager = new SoundFontManager(this);
            soundFontLibraryStore = new SoundFontLibraryStore(this, soundFontManager);
            refreshSoundFontLibraryList();
            trackManager = new TrackManager(this, new TrackManager.Engine() {
                @Override public int loadSoundFont(int channel, String path) {
                    int id = nativeBridge.nativeLoadTrack(channel, path);
                    if (id >= 0) {
                        nativeBridge.nativeSetTrackCs80(channel, Cs80TimbreSettingsStore.load(MainActivity.this, channel));
                        nativeBridge.nativeSetTrackModulationMatrix(channel,
                                Cs80ModulationMatrixStore.load(MainActivity.this, channel));
                    }
                    return id;
                }
                @Override public boolean selectPreset(int channel, int bank, int program) { return nativeBridge.nativeSelectTrackPreset(channel, bank, program); }
                @Override public void setEnabled(int channel, boolean enabled) { nativeBridge.nativeSetTrackEnabled(channel, enabled); }
                @Override public void setActiveChannel(int channel) { nativeBridge.nativeSetActiveTrack(channel); }
            });
            channelMixController = new ChannelMixController(trackManager, nativeBridge);
            for (int channel = 0; channel < 16; channel++) {
                nativeBridge.nativeSetTrackVolume(channel, ChannelVolumeSettingsStore.load(this, channel));
            }
            updateTrackControls();
            setTrackControlsEnabled(false);
            showOperationStatus(getString(R.string.operation_restoring));
            trackManager.restoreAsync(loader, () -> runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    updateTrackControls();
                    setTrackControlsEnabled(true);
                    int restoreFailures = trackManager.getRestoreFailureCount();
                    showOperationStatus(restoreFailures == 0
                            ? getString(R.string.operation_restore_ok)
                            : getString(R.string.operation_restore_failures, restoreFailures));
                }
            }));
            audioEngine = new AudioEngine(nativeBridge, new AudioEngine.Listener() {
                @Override public void onAudioError(String message) {
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed() && operationStatus != null) {
                            if (midiRouter != null) midiRouter.panic();
                            audioDiagnostics.setText(getString(R.string.audio_output_failed));
                            showOperationStatus(message);
                        }
                    });
                }

                @Override public void onAudioUnderruns(int totalUnderruns) {
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed() && audioDiagnostics != null) {
                            audioDiagnostics.setText(getString(R.string.audio_underruns, totalUnderruns));
                        }
                    });
                }
            });
            audioEngine.setMasterVolume(MasterVolumeSettingsStore.load(this) / 100f);
            audioEngine.start();
            if (audioEngine.isPlaying()) audioDiagnostics.setText(getString(R.string.audio_output_active));
            usbMidiInput = new UsbMidiInput(this, new UsbMidiInput.Listener() {
                @Override public void onMidiMessage(Object source, int midiStatus, int data1, int data2) {
                    if (initialized && midiRouter != null) midiRouter.send(source, midiStatus, data1, data2);
                }
                @Override public void onSourceDisconnected(Object source) {
                    if (midiRouter != null) midiRouter.releaseSource(source);
                }
                @Override public void onDeviceStatus(String message) {
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            usbStatus.setText(getString(R.string.usb_status, message));
                            usbStatus.setTextColor((message.startsWith("Conectado") || message.startsWith("Controlador conectado")) ? Color.rgb(16, 185, 129) : MUTED);
                        }
                    });
                }
                @Override public void onDevicesChanged(List<MidiDeviceInfo> devices) {
                    runOnUiThread(() -> updateDeviceSelector(devices));
                }
            });
            usbMidiInput.start();
            bleMidiInput = new BleMidiInput(this, new BleMidiInput.Listener() {
                @Override public void onMidiMessage(Object source, int midiStatus, int data1, int data2) {
                    if (initialized && midiRouter != null) midiRouter.send(source, midiStatus, data1, data2);
                }
                @Override public void onSourceDisconnected(Object source) {
                    if (midiRouter != null) midiRouter.releaseSource(source);
                }
                @Override public void onDeviceStatus(String message) {
                    runOnUiThread(() -> {
                        if (!isFinishing() && !isDestroyed()) {
                            bleStatus.setText(getString(R.string.ble_status, message));
                            bleStatus.setTextColor((message.startsWith("Conectado") || message.startsWith("Controlador conectado")) ? Color.rgb(16, 185, 129) : MUTED);
                        }
                    });
                }
            });
            bleMidiInput.start();
            updateBleSearchButton();
        } else status.setText(getString(R.string.engine_start_failed));
    }

    private String compactTrackName(String name) {
        if (name == null || name.trim().isEmpty()) return getString(R.string.soundfont_loaded);
        String clean = name.replaceFirst("(?i)\\.sf2$", "").trim();
        return clean.length() > 17 ? clean.substring(0, 16) + "…" : clean;
    }

    private String getSoundFontDisplayName(android.net.Uri uri) {
        android.database.Cursor cursor = null;
        try {
            cursor = getContentResolver().query(uri,
                    new String[]{android.provider.OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    String name = cursor.getString(index);
                    if (name != null && !name.trim().isEmpty()) return name;
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) cursor.close();
        }
        String fallback = uri.getLastPathSegment();
        return fallback == null || fallback.trim().isEmpty() ? getString(R.string.soundfont_default_filename) : fallback;
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (bleMidiInput != null && bleMidiInput.handlesPermissionRequest(requestCode)) {
            boolean granted = grantResults.length > 0;
            for (int result : grantResults) granted &= result == android.content.pm.PackageManager.PERMISSION_GRANTED;
            bleMidiInput.onPermissionResult(granted);
            updateBleSearchButton();
        }
    }

    private void showImportProgress() {
        if (importProgressBar == null || importProgressText == null) return;
        importProgressBar.setIndeterminate(true);
        importProgressBar.setProgress(0);
        importProgressBar.setVisibility(View.VISIBLE);
        importProgressText.setText(getString(R.string.import_preparing));
        importProgressText.setVisibility(View.VISIBLE);
        if (importProgressPanel != null) importProgressPanel.setVisibility(View.VISIBLE);
    }

    private void updateImportProgress(long copiedBytes, long totalBytes) {
        runOnUiThread(() -> {
            if (isFinishing() || isDestroyed() || importProgressBar == null) return;
            if (totalBytes > 0) {
                int percent = (int)Math.min(100, (copiedBytes * 100.0) / totalBytes);
                importProgressBar.setIndeterminate(false);
                importProgressBar.setProgress(percent * 10);
                importProgressText.setText(getString(R.string.import_copy_progress, percent,
                        android.text.format.Formatter.formatShortFileSize(this, copiedBytes),
                        android.text.format.Formatter.formatShortFileSize(this, totalBytes)));
            } else {
                importProgressBar.setIndeterminate(true);
                importProgressText.setText(getString(R.string.import_copy_progress_unknown,
                        android.text.format.Formatter.formatShortFileSize(this, copiedBytes)));
            }
        });
    }

    private void hideImportProgress() {
        if (importProgressBar == null || importProgressText == null) return;
        importProgressBar.setIndeterminate(false);
        importProgressBar.setProgress(0);
        importProgressBar.setVisibility(View.GONE);
        importProgressText.setVisibility(View.GONE);
        if (importProgressPanel != null) importProgressPanel.setVisibility(View.GONE);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_SF2 || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        showImportProgress();
        final int requestedChannel = pendingImportChannel;
        final int channel = requestedChannel >= 0 ? requestedChannel
                : (trackManager == null ? 0 : trackManager.getActiveChannel());
        pendingImportChannel = -1;
        if (requestedChannel == IMPORT_LIBRARY_ONLY) {
            loader.execute(() -> {
                String result;
                try {
                    String displayName = getSoundFontDisplayName(data.getData());
                    soundFontManager.importForTrack(data.getData(), 0, displayName,
                            (copiedBytes, totalBytes) -> updateImportProgress(copiedBytes, totalBytes));
                    result = getString(R.string.library_imported, displayName);
                } catch (Exception error) {
                    result = getString(R.string.import_error, error.getMessage());
                }
                final String message = result;
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed()) {
                        hideImportProgress();
                        refreshSoundFontLibraryList();
                        showOperationStatus(message);
                    }
                });
            });
            return;
        }
        showOperationStatus(getString(R.string.import_channel_started, channel + 1));
        final android.net.Uri uri = data.getData();
        loader.execute(() -> {
            String message;
            try {
                String displayName = getSoundFontDisplayName(uri);
                File file = soundFontManager.importForTrack(uri, channel, displayName,
                        (copiedBytes, totalBytes) -> updateImportProgress(copiedBytes, totalBytes));
                runOnUiThread(() -> {
                    if (!isFinishing() && !isDestroyed() && importProgressText != null) {
                        importProgressText.setText(getString(R.string.import_loaded));
                        importProgressBar.setIndeterminate(true);
                    }
                });
                boolean loaded = trackManager.loadSoundFont(channel, file.getAbsolutePath(), displayName);
                message = loaded ? getString(R.string.import_channel_success, channel + 1, displayName)
                        : getString(R.string.import_channel_failed);
            } catch (Exception error) {
                message = getString(R.string.import_error, error.getMessage());
            }
            final String result = message;
            runOnUiThread(() -> {
                if (!isFinishing() && !isDestroyed()) {
                    showOperationStatus(result);
                    hideImportProgress();
                    refreshSoundFontLibraryList();
                    updateTrackControls();
                }
            });
        });
    }

    private void refreshSoundFontLibraryList() {
        if (libraryListContainer == null || soundFontLibraryStore == null) return;
        libraryListContainer.removeAllViews();
        List<File> libraries = soundFontLibraryStore.getLibraries();
        if (libraries.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText(getString(R.string.libraries_empty));
            empty.setTextColor(MUTED);
            empty.setTextSize(13);
            empty.setPadding(0, AppUi.dp(this, 8), 0, AppUi.dp(this, 8));
            libraryListContainer.addView(empty);
            return;
        }

        for (int i = 0; i < libraries.size(); i++) {
            File library = libraries.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, AppUi.dp(this, 6), 0, AppUi.dp(this, 6));

            TextView name = new TextView(this);
            name.setText(soundFontManager.getDisplayName(library));
            name.setTextColor(TEXT);
            name.setTextSize(14);
            name.setMaxLines(1);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            row.addView(name, new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            Switch enabledSwitch = new Switch(this);
            boolean enabled = soundFontLibraryStore.isEnabled(library);
            enabledSwitch.setText(getString(R.string.library_active));
            AppUi.tint(enabledSwitch);
            enabledSwitch.setContentDescription(getString(R.string.library_toggle_accessibility, soundFontManager.getDisplayName(library)));
            enabledSwitch.setTextColor(enabled ? TEXT : MUTED);
            enabledSwitch.setChecked(enabled);
            enabledSwitch.setOnCheckedChangeListener((button, checked) -> {
                soundFontLibraryStore.setEnabled(library, checked);
                button.setText(getString(R.string.library_active));
                button.setTextColor(TEXT);
                showOperationStatus(getString(checked ? R.string.library_enabled : R.string.library_disabled));
            });
            enabledSwitch.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
            LinearLayout.LayoutParams enabledParams = new LinearLayout.LayoutParams(
                    AppUi.dp(this, 112), AppUi.dp(this, 40));
            enabledParams.gravity = Gravity.END | Gravity.CENTER_VERTICAL;
            row.addView(enabledSwitch, enabledParams);

            Button deleteButton = new Button(this);
            deleteButton.setText(R.string.library_delete);
            deleteButton.setTextSize(10);
            deleteButton.setAllCaps(false);
            deleteButton.setTextColor(Color.rgb(185, 75, 88));
            deleteButton.setPadding(AppUi.dp(this, 6), 0, AppUi.dp(this, 6), 0);
            deleteButton.setBackground(AppUi.ripple(this, Color.TRANSPARENT, 8, 0));
            deleteButton.setContentDescription(getString(R.string.library_delete_accessibility,
                    soundFontManager.getDisplayName(library)));
            LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(
                    AppUi.dp(this, 64), AppUi.dp(this, 38));
            deleteParams.leftMargin = 0;
            row.addView(deleteButton, deleteParams);
            deleteButton.setOnClickListener(v -> new android.app.AlertDialog.Builder(this,
                    android.R.style.Theme_DeviceDefault_Dialog_Alert)
                    .setTitle(R.string.library_delete_title)
                    .setMessage(getString(R.string.library_delete_confirm,
                            soundFontManager.getDisplayName(library)))
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.library_delete, (dialog, which) -> {
                        if (soundFontLibraryStore.isLibraryInUse(library, trackManager)) {
                            showOperationStatus(getString(R.string.library_in_use));
                        } else if (soundFontLibraryStore.deleteLibrary(library, trackManager)) {
                            showOperationStatus(getString(R.string.library_deleted));
                        } else {
                            showOperationStatus(getString(R.string.library_delete_failed));
                        }
                        refreshSoundFontLibraryList();
                    }).show());
            libraryListContainer.addView(row);

            if (i < libraries.size() - 1) {
                View divider = new View(this);
                divider.setBackgroundColor(Color.rgb(55, 69, 94));
                libraryListContainer.addView(divider, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        AppUi.dp(this, 1)));
            }
        }
    }

    private void openLibraryDocument() {
        importProgressText = settingsScreen.importProgressText;
        importProgressBar = settingsScreen.importProgressBar;
        importProgressPanel = settingsScreen.importProgressPanel;
        pendingImportChannel = IMPORT_LIBRARY_ONLY;
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, PICK_SF2);
    }

    private void openSoundFontDocument(int channel) {
        importProgressText = midiScreen.importProgressText;
        importProgressBar = midiScreen.importProgressBar;
        importProgressPanel = midiScreen.importProgressPanel;
        pendingImportChannel = Math.max(0, Math.min(15, channel));
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(intent, PICK_SF2);
    }

    private void showSoundFontLibraryPicker(int channel) {
        if (soundFontLibraryStore == null) return;
        List<File> availableLibraries = new ArrayList<>();
        for (File library : soundFontLibraryStore.getLibraries()) {
            if (soundFontLibraryStore.isEnabled(library)) availableLibraries.add(library);
        }
        File[] files = availableLibraries.toArray(new File[0]);
        String[] names = new String[files.length];
        for (int i = 0; i < files.length; i++) names[i] = soundFontManager.getDisplayName(files[i]);
        Track selected = trackManager == null ? null : trackManager.get(channel);
        String subtitle = selected == null || !selected.hasSoundFont()
                ? getString(R.string.track_empty_state)
                : selected.getPresetName() == null ? selected.getSoundFontName()
                : selected.getPresetName() + " — " + selected.getSoundFontName();
        ChannelInstrumentSheet.show(this, channel, subtitle, names,
                new ChannelInstrumentSheet.Listener() {
                    @Override public void onLibrarySelected(int index) {
                        if (index >= 0 && index < files.length) showPresetPicker(channel, files[index]);
                    }
                });
    }

    private void showPresetPicker(int channel, File library) {
        showOperationStatus(getString(R.string.reading_instruments));
        loader.execute(() -> {
            String[] presets = nativeBridge.nativeListPresets(library.getAbsolutePath());
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (presets == null || presets.length == 0) {
                    showOperationStatus(getString(R.string.no_presets));
                    return;
                }
                String[] labels = new String[presets.length];
                for (int i = 0; i < presets.length; i++) {
                    String[] fields = presets[i].split("\\|", 3);
                    labels[i] = fields.length == 3
                            ? getString(R.string.preset_bank_program, fields[2], fields[0], fields[1])
                            : presets[i];
                }
                ChannelInstrumentSheet.showPresets(this, channel,
                        soundFontManager.getDisplayName(library), labels,
                        () -> showSoundFontLibraryPicker(channel), which -> {
                    if (which < 0 || which >= presets.length) return;
                    try {
                        String[] fields = presets[which].split("\\|", 3);
                        int bank = Integer.parseInt(fields[0]);
                        int program = Integer.parseInt(fields[1]);
                        String presetName = fields[2];
                        loader.execute(() -> {
                            boolean loaded = trackManager.loadSoundFont(channel, library.getAbsolutePath(),
                                    soundFontManager.getDisplayName(library));
                            boolean selected = loaded && nativeBridge.nativeSelectTrackPreset(channel, bank, program);
                            runOnUiThread(() -> {
                                if (isFinishing() || isDestroyed()) return;
                                if (selected) {
                                    trackManager.updatePreset(channel, bank, program, presetName);
                                    showOperationStatus(getString(R.string.preset_selected, presetName));
                                    updateTrackControls();
                                } else {
                                    showOperationStatus(getString(R.string.preset_load_failed));
                                }
                            });
                        });
                    } catch (Exception error) {
                        showOperationStatus(getString(R.string.preset_select_error, error.getMessage()));
                    }
                });
            });
        });
    }

    private void showAddChannelPicker() {
        if (trackManager == null) return;
        List<Integer> emptyChannels = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int channel = 0; channel < 16; channel++) {
            if (!trackManager.get(channel).hasSoundFont()) {
                emptyChannels.add(channel);
                labels.add("CH " + (channel + 1));
            }
        }
        if (emptyChannels.isEmpty()) {
            showOperationStatus("Todos os canais já possuem instrumento.");
            return;
        }
        new android.app.AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Adicionar instrumento")
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    if (which < 0 || which >= emptyChannels.size()) return;
                    int channel = emptyChannels.get(which);
                    trackManager.select(channel);
                    updateTrackControls();
                    showSoundFontLibraryPicker(channel);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void updateDeviceSelector(List<MidiDeviceInfo> devices) {
        if (deviceSelector == null || isFinishing() || isDestroyed()) return;
        int previousId = usbMidiInput == null ? -1 : usbMidiInput.getSelectedDeviceId();
        availableMidiDevices.clear();
        availableMidiDevices.addAll(devices);
        List<String> labels = new ArrayList<>();
        labels.add("Nenhum controlador");
        for (MidiDeviceInfo info : devices) {
            String name = info.getProperties().getString(MidiDeviceInfo.PROPERTY_NAME);
            if (name == null || name.trim().isEmpty()) name = getString(R.string.device_name_fallback, info.getId());
            String type = info.getType() == MidiDeviceInfo.TYPE_USB ? getString(R.string.device_usb) : getString(R.string.device_internal_virtual);
            labels.add(getString(R.string.device_label, type, name));
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, labels);
        deviceSelector.setAdapter(adapter);
        int selectedPosition = 0;
        for (int i = 0; i < devices.size(); i++) {
            if (devices.get(i).getId() == previousId) { selectedPosition = i + 1; break; }
        }
        deviceSelector.setSelection(selectedPosition, false);
        // A posição zero representa ausência de controlador MIDI selecionado.
    }

    private void updateTrackControls() {
        if (trackManager == null || trackEnableButton == null) return;
        int channel = trackManager.getActiveChannel();
        Track selected = trackManager.get(channel);
        trackEnableButton.setText(getString(selected.isEnabled() ? R.string.channel_enabled : R.string.channel_muted, channel + 1));
        trackEnableButton.setContentDescription(getString(R.string.track_enable_accessibility, channel + 1, selected.isEnabled() ? getString(R.string.enabled_state) : getString(R.string.muted_state)));
        if (soloButton != null) {
            boolean solo = channelMixController != null && channelMixController.isSolo(channel);
            soloButton.setText(getString(solo ? R.string.solo_active : R.string.solo_channel));
            soloButton.setBackground(AppUi.ripple(this,
                    solo ? VisualTheme.SOLO : CONTROL, 12,
                    solo ? VisualTheme.SOLO : AppUi.CONTROL_BORDER));
            soloButton.setContentDescription(getString(solo ? R.string.solo_accessibility_active : R.string.solo_accessibility, channel + 1));
        }
        if (channelMixController != null) channelMixController.applyIfSoloActive();
        for (int i = 0; i < trackButtons.length; i++) {
            Track item = trackManager.get(i);
            String state = item.hasSoundFont()
                    ? compactTrackName(item.getPresetName() == null
                            ? item.getSoundFontName() : item.getPresetName())
                    : getString(R.string.track_empty_state);
            trackButtons[i].setText("CH " + (i + 1));
            trackButtons[i].setTextColor(i == channel ? VisualTheme.ACCENT : TEXT);
            trackButtons[i].setContentDescription(getString(R.string.track_accessibility, i + 1)
                    + ": " + state);
            trackButtons[i].setBackground(AppUi.ripple(this, Color.TRANSPARENT, 8, 0));
            trackButtons[i].setElevation(0);
            trackButtons[i].setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
            trackButtons[i].setPadding(0, 0, 0, 0);
            trackInstrumentLabels[i].setText(item.hasSoundFont() ? state : "+ Instrumento");
            trackInstrumentLabels[i].setTextColor(item.hasSoundFont() ? TEXT : VisualTheme.ACCENT);
            midiScreen.trackRows[i].setVisibility(item.hasSoundFont() || i == channel
                    ? View.VISIBLE : View.GONE);
            midiScreen.trackRows[i].setBackgroundColor(i == channel
                    ? VisualTheme.ACCENT_SOFT : Color.TRANSPARENT);
            trackInstrumentLabels[i].setContentDescription("Instrumento do canal " + (i + 1) + ": " + state);
            boolean enabled = item.isEnabled();
            trackMuteButtons[i].setText(enabled ? "M" : "M");
            trackMuteButtons[i].setTextColor(enabled ? AppUi.MUTED : VisualTheme.MUTE);
            trackMuteButtons[i].setBackground(AppUi.ripple(this,
                    Color.TRANSPARENT, 0, Color.TRANSPARENT));
            trackMuteButtons[i].setElevation(0);
            trackMuteButtons[i].setContentDescription(getString(R.string.channel_toggle_accessibility, i + 1)
                    + (enabled ? getString(R.string.enabled_state) : getString(R.string.muted_state)));
            boolean solo = channelMixController != null && channelMixController.isSolo(i);
            trackSoloButtons[i].setText("S");
            trackSoloButtons[i].setTextColor(solo ? VisualTheme.SOLO : AppUi.MUTED);
            trackSoloButtons[i].setBackground(AppUi.ripple(this,
                    Color.TRANSPARENT, 0, Color.TRANSPARENT));
            trackSoloButtons[i].setElevation(0);
            trackSoloButtons[i].setContentDescription(getString(solo
                    ? R.string.solo_accessibility_active : R.string.solo_accessibility, i + 1));
            int volume = ChannelVolumeSettingsStore.load(this, i);
            if (trackVolumeSeekBars[i].getProgress() != volume) trackVolumeSeekBars[i].setProgress(volume);
            trackVolumeValues[i].setText(volume + "%");
            trackVolumeValues[i].setTextSize(9);
            trackVolumeValues[i].setTextColor(Color.rgb(160, 160, 160));
        }
        int hiddenChannels = 0;
        for (int i = 0; i < 16; i++) if (!trackManager.get(i).hasSoundFont() && i != channel) hiddenChannels++;
        midiScreen.hiddenChannelsLabel.setText(hiddenChannels + " vazios ocultos");
        midiScreen.addChannelButton.setContentDescription("Adicionar instrumento a um canal vazio. "
                + hiddenChannels + " canais vazios ocultos.");
        String soundFont = selected.hasSoundFont() ? selected.getSoundFontName() : getString(R.string.soundfont_missing);
        String preset = selected.getPresetName();
        String instrument = preset == null || preset.trim().isEmpty()
                ? soundFont : preset + " — " + soundFont;
        midiScreen.selectedChannelLabel.setText(String.format(
                java.util.Locale.ROOT, "CANAL %02d", channel + 1));
        midiScreen.selectedInstrumentLabel.setText(compactTrackName(instrument));
        midiScreen.selectedInstrumentLabel.setTextColor(
                selected.hasSoundFont() ? TEXT : MUTED);
        midiScreen.selectedInstrumentLabel.setContentDescription(
                "Instrumento selecionado do canal " + (channel + 1) + ": " + instrument);
        if (timbreScreen != null) timbreScreen.setChannel(channel, instrument,
                selected.hasSoundFont(),
                SampleTuningSettingsStore.loadCoarse(this, channel),
                SampleTuningSettingsStore.loadFine(this, channel));
        if (cs80Screen != null) cs80Screen.setChannel(channel, instrument, selected.hasSoundFont());
        if (cs80ModulationMatrixPanel != null) {
            cs80ModulationMatrixPanel.setChannel(channel, Cs80ModulationMatrixStore.load(this, channel));
        }
        status.setText(getString(R.string.channel_instrument_status, channel + 1, instrument));
        if (selectInstrumentButton != null) {
            selectInstrumentButton.setText(getString(selected.hasSoundFont() ? R.string.replace_instrument : R.string.choose_instrument));
        }
    }

    private void setTrackControlsEnabled(boolean enabled) {
        AppUi.setButtonEnabled(selectInstrumentButton, enabled);
        AppUi.setButtonEnabled(trackEnableButton, enabled);
        AppUi.setButtonEnabled(soloButton, enabled);
        if (trackButtons != null) {
            for (int i = 0; i < trackButtons.length; i++) {
                AppUi.setButtonEnabled(trackButtons[i], enabled);
                AppUi.setButtonEnabled(trackMuteButtons[i], enabled);
                AppUi.setButtonEnabled(trackSoloButtons[i], enabled);
                trackVolumeSeekBars[i].setEnabled(enabled);
            }
        }
    }

    private void updateBleSearchButton() {
        if (bleSearchButton == null) return;
        boolean enabled = bleMidiInput != null && bleMidiInput.isScanningEnabled();
        updatingBleSearchSwitch = true;
        bleSearchButton.setChecked(enabled);
        bleSearchButton.setContentDescription(getString(enabled ? R.string.ble_search_accessibility_on : R.string.ble_search_accessibility_off));
        bleSearchButton.setThumbTintList(android.content.res.ColorStateList.valueOf(
                enabled ? VisualTheme.SUCCESS : AppUi.MUTED));
        bleSearchButton.setTrackTintList(android.content.res.ColorStateList.valueOf(
                enabled ? 0x6040B98A : AppUi.CONTROL_BORDER));
        updatingBleSearchSwitch = false;
    }

    private void showOperationStatus(String message) {
        if (operationStatus == null) return;
        statusHandler.removeCallbacks(hideOperationStatus);
        operationStatus.setText(message);
        operationStatus.setVisibility(View.VISIBLE);
        statusHandler.postDelayed(hideOperationStatus, 4000L);
    }

    private void showMainScreen(int screen, View midiWorkspace, View settings, View cs80,
            View topControls, Button midiTab, Button settingsTab, Button cs80Tab) {
        showingSettings = screen == 1;
        showingCs80 = screen == 2;
        effectsWorkspaceController.setOpen(false);
        showingEffects = false;

        midiWorkspace.setVisibility(!showingSettings && !showingCs80 ? View.VISIBLE : View.GONE);
        settings.setVisibility(showingSettings ? View.VISIBLE : View.GONE);
        cs80.setVisibility(showingCs80 ? View.VISIBLE : View.GONE);
        topControls.setVisibility(!showingSettings && !showingCs80 ? View.VISIBLE : View.GONE);

        NavigationTabFactory.update(this, midiTab, !showingSettings && !showingCs80);
        NavigationTabFactory.update(this, settingsTab, showingSettings);
        NavigationTabFactory.update(this, cs80Tab, showingCs80);
        midiTab.setContentDescription("Mixer" + (!showingSettings && !showingCs80 ? " selecionado" : ""));
        settingsTab.setContentDescription("Configurações" + (showingSettings ? " selecionado" : ""));
        cs80Tab.setContentDescription("Editor CS-80" + (showingCs80 ? " selecionado" : ""));
    }

    private void applyEffectParameters(int effect) {
        float[] values = effectsScreen.values(effect);
        if (effect == EffectsScreen.REVERB) {
            nativeBridge.nativeSetReverb(values[0], values[1], values[2], values[3]);
        } else {
            nativeBridge.nativeSetChorus(Math.round(values[0]), values[1], values[2], values[3]);
        }
        EffectsSettingsStore.saveValues(this, effect, values);
    }

    private void restoreEffectsSettings() {
        for (int effect = 0; effect < 2; effect++) {
            float[] values = EffectsSettingsStore.loadValues(this, effect);
            for (int param = 0; param < 4; param++) effectsScreen.setParam(effect, param, values[param]);
            boolean active = EffectsSettingsStore.loadActive(this, effect);
            effectsScreen.setActive(effect, active);
            if (effect == EffectsScreen.REVERB) {
                nativeBridge.nativeSetReverb(values[0], values[1], values[2], values[3]);
                nativeBridge.nativeSetReverbActive(active);
            } else {
                nativeBridge.nativeSetChorus(Math.round(values[0]), values[1], values[2], values[3]);
                nativeBridge.nativeSetChorusActive(active);
            }
        }
    }

    private void applySystemInsets(View root) {
        root.setOnApplyWindowInsetsListener((view, insets) -> {
            int left;
            int top;
            int right;
            int bottom;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                android.graphics.Insets safe = insets.getInsets(
                        WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                left = safe.left;
                top = safe.top;
                right = safe.right;
                bottom = safe.bottom;
            } else {
                left = insets.getSystemWindowInsetLeft();
                top = insets.getSystemWindowInsetTop();
                right = insets.getSystemWindowInsetRight();
                bottom = insets.getSystemWindowInsetBottom();
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && insets.getDisplayCutout() != null) {
                    android.view.DisplayCutout cutout = insets.getDisplayCutout();
                    left = Math.max(left, cutout.getSafeInsetLeft());
                    top = Math.max(top, cutout.getSafeInsetTop());
                    right = Math.max(right, cutout.getSafeInsetRight());
                    bottom = Math.max(bottom, cutout.getSafeInsetBottom());
                }
            }
            view.setPadding(left, top, right, bottom);
            return insets;
        });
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

        // Recalcular todas as áreas que dependem da largura/orientação sem reiniciar o motor MIDI.
        if (midiScreen != null) midiScreen.updateTrackGridOrientation(newConfig);
        if (timbreScreen != null) timbreScreen.onConfigurationChanged(newConfig);
        if (effectsScreen != null) effectsScreen.onConfigurationChanged(newConfig);
        if (effectsWorkspaceController != null) effectsWorkspaceController.onConfigurationChanged();

        // O painel SoundFont permanece aberto e muda de painel lateral para tela cheia
        // (ou vice-versa) conforme a nova orientação e o menor tamanho da tela.
        ChannelInstrumentSheet.onConfigurationChanged(this);

        View decor = getWindow().getDecorView();
        decor.requestLayout();
        decor.requestApplyInsets();
    }

    @Override protected void onDestroy() {
        statusHandler.removeCallbacks(hideOperationStatus);
        if (bleMidiInput != null) {
            bleMidiInput.close();
            bleMidiInput = null;
        }
        if (usbMidiInput != null) {
            usbMidiInput.close();
            usbMidiInput = null;
        }

        if (midiRouter != null) {
            midiRouter.close();
            midiRouter = null;
        }

        // Stop audio immediately; wait for native workers away from the UI thread.
        if (audioEngine != null) audioEngine.stop();
        loader.shutdown();
        final AudioEngine pendingAudioEngine = audioEngine;
        audioEngine = null;
        final boolean releaseEngine = initialized;
        initialized = false;
        Thread cleanup = new Thread(() -> {
            boolean interrupted = false;
            try {
                while (!loader.isTerminated()) {
                    try {
                        loader.awaitTermination(1, TimeUnit.DAYS);
                    } catch (InterruptedException error) {
                        interrupted = true;
                    }
                }
                if (pendingAudioEngine != null) {
                    pendingAudioEngine.awaitStoppedAndRelease();
                }
                if (releaseEngine) NativeEngineLifecycle.release(createNativeEngineBridge());
            } finally {
                if (interrupted) Thread.currentThread().interrupt();
            }
        }, "FluidSynth-Shutdown");
        cleanup.start();
        super.onDestroy();
    }
}