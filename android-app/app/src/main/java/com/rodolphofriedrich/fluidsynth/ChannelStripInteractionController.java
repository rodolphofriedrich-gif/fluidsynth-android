package com.rodolphofriedrich.fluidsynth;

import android.content.Context;

/** Encaminha as interações dos controles de canal sem assumir o roteamento MIDI. */
public final class ChannelStripInteractionController {
    public interface Listener {
        boolean isAudioInitialized();
        void onChannelSelected(int channel);
        void onVolumeSaved(int channel, int volume);
        void onChannelMixChanged();
    }

    private final Context context;
    private final MidiScreen screen;
    private final TrackManager tracks;
    private final ChannelMixController mix;
    private final NativeBridge nativeBridge;
    private final Listener listener;

    public ChannelStripInteractionController(Context context, MidiScreen screen,
            TrackManager tracks, ChannelMixController mix, NativeBridge nativeBridge,
            Listener listener) {
        if (context == null || screen == null || tracks == null || mix == null
                || nativeBridge == null || listener == null) {
            throw new IllegalArgumentException("Dependências dos controles de canal são obrigatórias");
        }
        this.context = context;
        this.screen = screen;
        this.tracks = tracks;
        this.mix = mix;
        this.nativeBridge = nativeBridge;
        this.listener = listener;
    }

    public void bind() {
        for (int i = 0; i < 16; i++) {
            final int channel = i;
            screen.trackButtons[i].setOnClickListener(v -> selectChannel(channel));
            screen.trackEditButtons[i].setOnClickListener(v -> {
                selectChannel(channel);
                screen.showChannelEditor(channel);
            });
            screen.trackInstrumentLabels[i].setOnClickListener(v -> selectChannel(channel));
            screen.trackMuteButtons[i].setOnClickListener(v -> toggleMute(channel));
            screen.trackSoloButtons[i].setOnClickListener(v -> toggleSolo(channel));
            screen.trackVolumeSliders[i].setListener((slider, value, tracking) ->
                    updateVolume(channel, value, tracking));
        }

        screen.selectedPreviousButton.setOnClickListener(v ->
                selectChannel((tracks.getActiveChannel() + 15) % 16));
        screen.selectedNextButton.setOnClickListener(v ->
                selectChannel((tracks.getActiveChannel() + 1) % 16));

        screen.bankOneButton.setOnClickListener(v -> {
            screen.setBank(0);
            listener.onChannelMixChanged();
        });
        screen.bankTwoButton.setOnClickListener(v -> {
            screen.setBank(1);
            listener.onChannelMixChanged();
        });

        screen.trackEnableButton.setOnClickListener(v -> {
            int channel = tracks.getActiveChannel();
            mix.setMuted(channel, tracks.get(channel).isEnabled());
            listener.onChannelMixChanged();
        });
        screen.soloButton.setOnClickListener(v -> {
            toggleSolo(tracks.getActiveChannel());
            listener.onChannelMixChanged();
        });
    }

    private void selectChannel(int channel) {
        screen.setBank(channel / 8);
        tracks.select(channel);
        listener.onChannelSelected(channel);
    }

    private void toggleMute(int channel) {
        mix.setMuted(channel, tracks.get(channel).isEnabled());
        listener.onChannelMixChanged();
    }

    private void toggleSolo(int channel) {
        mix.toggleSolo(channel);
        listener.onChannelMixChanged();
    }

    private void updateVolume(int channel, float value, boolean tracking) {
        int volume = Math.max(0, Math.min(100, Math.round(value * 100f)));
        screen.trackVolumeValues[channel].setText(context.getString(R.string.volume_percent_format, volume));
        screen.trackVolumeValues[channel].setVisibility(tracking || channel == tracks.getActiveChannel()
                ? android.view.View.VISIBLE : android.view.View.GONE);
        if (listener.isAudioInitialized()) nativeBridge.nativeSetTrackVolume(channel, volume);
        if (!tracking) {
            ChannelVolumeSettingsStore.save(context, channel, volume);
            listener.onVolumeSaved(channel, volume);
        }
    }
}
