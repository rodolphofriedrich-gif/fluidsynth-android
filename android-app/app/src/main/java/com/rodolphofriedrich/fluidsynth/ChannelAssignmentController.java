package com.rodolphofriedrich.fluidsynth;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/** Coordena a atribuição de instrumentos aos canais MIDI ainda vazios. */
public final class ChannelAssignmentController {
    public interface Listener {
        void onNoEmptyChannels();
        void onChannelSelected(int channel);
    }

    private final Context context;
    private final TrackManager tracks;
    private final SoundFontWorkflowController soundFonts;
    private final Listener listener;

    public ChannelAssignmentController(Context context, TrackManager tracks,
            SoundFontWorkflowController soundFonts, Listener listener) {
        if (context == null || tracks == null || soundFonts == null || listener == null) {
            throw new IllegalArgumentException("Dependências da atribuição de canais são obrigatórias");
        }
        this.context = context;
        this.tracks = tracks;
        this.soundFonts = soundFonts;
        this.listener = listener;
    }

    public void showEmptyChannelPicker() {
        List<Integer> emptyChannels = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int channel = 0; channel < 16; channel++) {
            if (!tracks.get(channel).hasSoundFont()) {
                emptyChannels.add(channel);
                labels.add("CH " + (channel + 1));
            }
        }
        if (emptyChannels.isEmpty()) {
            listener.onNoEmptyChannels();
            return;
        }

        new android.app.AlertDialog.Builder(context,
                android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("Adicionar instrumento")
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    if (which < 0 || which >= emptyChannels.size()) return;
                    int channel = emptyChannels.get(which);
                    tracks.select(channel);
                    listener.onChannelSelected(channel);
                    soundFonts.showLibraryPicker(channel);
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }
}
