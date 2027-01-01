package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.graphics.Color;
import android.view.View;

/** Atualiza a apresentação dos 16 canais MIDI sem assumir o roteamento ou o motor de áudio. */
public final class ChannelControlsController {
    public interface Listener {
        void onBeforeRefresh();
    }

    private final Context context;
    private final MidiScreen midiScreen;
    private final TrackManager trackManager;
    private final ChannelMixController channelMixController;
    private final TimbreScreen timbreScreen;
    private final Cs80Screen cs80Screen;
    private final Listener listener;

    public ChannelControlsController(Context context, MidiScreen midiScreen,
            TrackManager trackManager, ChannelMixController channelMixController,
            TimbreScreen timbreScreen, Cs80Screen cs80Screen, Listener listener) {
        if (context == null || midiScreen == null || trackManager == null
                || channelMixController == null) {
            throw new IllegalArgumentException("Contexto, tela MIDI, canais e mixagem são obrigatórios");
        }
        this.context = context;
        this.midiScreen = midiScreen;
        this.trackManager = trackManager;
        this.channelMixController = channelMixController;
        this.timbreScreen = timbreScreen;
        this.cs80Screen = cs80Screen;
        this.listener = listener;
    }

    public void refresh() {
        if (listener != null) listener.onBeforeRefresh();

        int channel = trackManager.getActiveChannel();
        Track selected = trackManager.get(channel);
        midiScreen.trackEnableButton.setText(context.getString(
                selected.isEnabled() ? R.string.channel_enabled : R.string.channel_muted, channel + 1));
        midiScreen.trackEnableButton.setContentDescription(context.getString(
                R.string.track_enable_accessibility, channel + 1,
                selected.isEnabled() ? context.getString(R.string.enabled_state)
                        : context.getString(R.string.muted_state)));

        boolean selectedSolo = channelMixController.isSolo(channel);
        midiScreen.soloButton.setText(context.getString(
                selectedSolo ? R.string.solo_active : R.string.solo_channel));
        midiScreen.soloButton.setBackground(AppUi.ripple(context,
                selectedSolo ? VisualTheme.SOLO : AppUi.CONTROL, 12,
                selectedSolo ? VisualTheme.SOLO : AppUi.CONTROL_BORDER));
        midiScreen.soloButton.setContentDescription(context.getString(
                selectedSolo ? R.string.solo_accessibility_active : R.string.solo_accessibility, channel + 1));

        channelMixController.applyIfSoloActive();
        boolean soloMode = channelMixController.hasSolo();

        for (int i = 0; i < 16; i++) {
            Track item = trackManager.get(i);
            String state = item.hasSoundFont()
                    ? compactTrackName(item.getPresetName() == null
                            ? item.getSoundFontName() : item.getPresetName())
                    : context.getString(R.string.track_empty_state);

            midiScreen.trackButtons[i].setText(context.getString(R.string.channel_button_format, i + 1));
            midiScreen.trackButtons[i].setTextColor(i == channel ? VisualTheme.ACCENT : VisualTheme.TEXT_PRIMARY);
            midiScreen.trackButtons[i].setContentDescription(
                    context.getString(R.string.track_accessibility, i + 1) + ": " + state);
            midiScreen.trackButtons[i].setBackground(AppUi.ripple(context, Color.TRANSPARENT, 8, 0));
            midiScreen.trackButtons[i].setElevation(0);
            midiScreen.trackButtons[i].setTypeface(android.graphics.Typeface.DEFAULT,
                    android.graphics.Typeface.BOLD);
            midiScreen.trackButtons[i].setPadding(0, 0, 0, 0);

            midiScreen.trackInstrumentLabels[i].setText(item.hasSoundFont() ? state : "+ Instrumento");
            midiScreen.trackInstrumentLabels[i].setTextColor(
                    item.hasSoundFont() ? VisualTheme.TEXT_PRIMARY : VisualTheme.ACCENT);
            boolean inVisibleBank = i / 8 == midiScreen.getActiveBank();
            midiScreen.trackRows[i].setVisibility(inVisibleBank
                    && (item.hasSoundFont() || i == channel) ? View.VISIBLE : View.GONE);
            midiScreen.trackRows[i].setBackgroundColor(Color.TRANSPARENT);
            View stripCard = midiScreen.trackRows[i].getChildAt(1);
            if (stripCard != null) {
                stripCard.setBackground(AppUi.rounded(context,
                        i == channel ? VisualTheme.SELECTED_SURFACE : VisualTheme.SURFACE,
                        VisualTheme.RADIUS_CONTROL,
                        i == channel ? VisualTheme.ACCENT : VisualTheme.BORDER));
            }
            midiScreen.trackSelectionIndicators[i].setVisibility(
                    i == channel ? View.VISIBLE : View.INVISIBLE);
            midiScreen.trackInstrumentLabels[i].setContentDescription(
                    "Instrumento do canal " + (i + 1) + ": " + state);

            boolean enabled = item.isEnabled();
            midiScreen.trackMuteButtons[i].setText("M");
            midiScreen.trackMuteButtons[i].setTextColor(
                    enabled ? VisualTheme.TEXT_SECONDARY : Color.WHITE);
            midiScreen.trackMuteButtons[i].setBackground(AppUi.ripple(context,
                    enabled ? AppUi.CONTROL : VisualTheme.MUTE_SOFT, 8,
                    enabled ? AppUi.CONTROL_BORDER : VisualTheme.MUTE));
            midiScreen.trackMuteButtons[i].setElevation(0);
            midiScreen.trackMuteButtons[i].setContentDescription(
                    context.getString(R.string.channel_toggle_accessibility, i + 1)
                            + (enabled ? context.getString(R.string.enabled_state)
                                    : context.getString(R.string.muted_state)));

            boolean solo = channelMixController.isSolo(i);
            midiScreen.trackSoloButtons[i].setText("S");
            midiScreen.trackSoloButtons[i].setTextColor(
                    solo ? VisualTheme.SOLO : VisualTheme.TEXT_SECONDARY);
            midiScreen.trackSoloButtons[i].setBackground(AppUi.ripple(context,
                    solo ? VisualTheme.SOLO_SOFT : AppUi.CONTROL, 8,
                    solo ? VisualTheme.SOLO : AppUi.CONTROL_BORDER));
            midiScreen.trackSoloButtons[i].setElevation(0);
            midiScreen.trackSoloButtons[i].setContentDescription(context.getString(
                    solo ? R.string.solo_accessibility_active : R.string.solo_accessibility, i + 1));

            boolean audible = enabled && (!soloMode || solo);
            float audibleAlpha = audible ? 1f : 0.38f;
            midiScreen.trackButtons[i].setAlpha(audible ? 1f : 0.58f);
            midiScreen.trackRows[i].setAlpha(audible ? 1f : 0.45f);
            midiScreen.trackInstrumentLabels[i].setAlpha(audibleAlpha);
            midiScreen.trackVolumeSliders[i].setAlpha(audibleAlpha);
            midiScreen.trackVolumeValues[i].setAlpha(audibleAlpha);
            midiScreen.trackVolumeValues[i].setVisibility(i == channel ? View.VISIBLE : View.GONE);

            int volume = ChannelVolumeSettingsStore.load(context, i);
            midiScreen.trackVolumeSliders[i].setValue(volume / 100f);
            midiScreen.trackVolumeValues[i].setText(context.getString(R.string.volume_percent_format, volume));
            midiScreen.trackVolumeValues[i].setTextSize(9);
            midiScreen.trackVolumeValues[i].setTextColor(VisualTheme.TEXT_SECONDARY);
        }

        int activeChannels = 0;
        for (int i = 0; i < 16; i++) if (trackManager.get(i).hasSoundFont()) activeChannels++;
        midiScreen.setActiveChannelCount(activeChannels);

        int hiddenChannels = 0;
        for (int i = 0; i < 16; i++) {
            if (!trackManager.get(i).hasSoundFont() && i != channel) hiddenChannels++;
        }
        midiScreen.hiddenChannelsLabel.setText(context.getResources().getQuantityString(
                R.plurals.hidden_empty_channels, hiddenChannels, hiddenChannels));
        midiScreen.addChannelButton.setContentDescription(
                "Adicionar instrumento a um canal vazio. " + hiddenChannels + " canais vazios ocultos.");

        String soundFont = selected.hasSoundFont()
                ? selected.getSoundFontName() : context.getString(R.string.soundfont_missing);
        String preset = selected.getPresetName();
        String instrument = preset == null || preset.trim().isEmpty()
                ? soundFont : preset + " — " + soundFont;
        midiScreen.selectedChannelLabel.setText(String.format(
                java.util.Locale.ROOT, "CANAL %02d", channel + 1));
        midiScreen.selectedInstrumentLabel.setText(selected.hasSoundFont()
                ? compactTrackName(instrument) : "Sem SoundFont · carregar");
        boolean selectedAudible = selected.isEnabled() && (!soloMode || selectedSolo);
        midiScreen.selectedInstrumentLabel.setAlpha(selectedAudible ? 1f : 0.42f);
        midiScreen.selectedInstrumentLabel.setTextColor(
                selected.hasSoundFont() ? VisualTheme.TEXT_PRIMARY : VisualTheme.MUTE);
        midiScreen.selectedInstrumentLabel.setContentDescription(selected.hasSoundFont()
                ? "Instrumento do canal " + (channel + 1) + ": " + instrument
                : "Sem SoundFont no canal " + (channel + 1) + ". Toque para carregar.");

        if (timbreScreen != null) {
            timbreScreen.setChannel(channel, instrument, selected.hasSoundFont(),
                    SampleTuningSettingsStore.loadCoarse(context, channel),
                    SampleTuningSettingsStore.loadFine(context, channel));
        }
        if (cs80Screen != null) cs80Screen.setChannel(channel, instrument, selected.hasSoundFont());
        midiScreen.status.setText(context.getString(
                R.string.channel_instrument_status, channel + 1, instrument));
        midiScreen.selectInstrumentButton.setText(context.getString(
                selected.hasSoundFont() ? R.string.replace_instrument : R.string.choose_instrument));
    }

    public void setControlsEnabled(boolean enabled) {
        AppUi.setButtonEnabled(midiScreen.selectInstrumentButton, enabled);
        AppUi.setButtonEnabled(midiScreen.trackEnableButton, enabled);
        AppUi.setButtonEnabled(midiScreen.soloButton, enabled);
        for (int i = 0; i < 16; i++) {
            AppUi.setButtonEnabled(midiScreen.trackButtons[i], enabled);
            AppUi.setButtonEnabled(midiScreen.trackMuteButtons[i], enabled);
            AppUi.setButtonEnabled(midiScreen.trackSoloButtons[i], enabled);
            midiScreen.trackVolumeSliders[i].setEnabled(enabled);
        }
    }

    private String compactTrackName(String name) {
        if (name == null || name.trim().isEmpty()) return context.getString(R.string.soundfont_loaded);
        String clean = name.replaceFirst("(?i)\\.sf2$", "").trim();
        return clean;
    }
}
