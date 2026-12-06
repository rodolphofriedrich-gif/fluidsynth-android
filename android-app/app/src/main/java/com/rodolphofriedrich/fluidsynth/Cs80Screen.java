package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;

import java.util.Locale;

/** Aba dedicada de edição CS-80, usando toda a área útil da tela. */
public final class Cs80Screen {
    public final ScrollView scrollView;
    private final TextView channelLabel;
    private final TextView instrumentLabel;
    private final Spinner channelSelector;
    private boolean bindingChannel;
    private Listener listener;

    public interface Listener { void onChannelSelected(int channel); }

    public Cs80Screen(Context context, View editorPanel, View modulationMatrixPanel) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AppUi.dp(context, 16), AppUi.dp(context, 16),
                AppUi.dp(context, 16), AppUi.dp(context, 24));
        root.setBackgroundColor(AppUi.BG);

        TextView title = new TextView(context);
        title.setText("EDITOR DE SÍNTESE  ·  CS-80");
        title.setTextColor(VisualTheme.ACCENT);
        title.setTextSize(15);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setLetterSpacing(0.04f);
        root.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView subtitle = new TextView(context);
        subtitle.setText("Controles avançados de envelope, LFO e vibrato em tempo real");
        subtitle.setTextColor(AppUi.MUTED);
        subtitle.setTextSize(12);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = AppUi.dp(context, 4);
        subtitleParams.bottomMargin = AppUi.dp(context, 12);
        root.addView(subtitle, subtitleParams);

        LinearLayout selected = new LinearLayout(context);
        selected.setOrientation(LinearLayout.VERTICAL);
        selected.setPadding(AppUi.dp(context, 12), AppUi.dp(context, 10),
                AppUi.dp(context, 12), AppUi.dp(context, 10));
        selected.setBackground(AppUi.rounded(context, AppUi.PANEL, 10, AppUi.BORDER));

        LinearLayout channelRow = new LinearLayout(context);
        channelRow.setOrientation(LinearLayout.HORIZONTAL);
        channelRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        channelLabel = new TextView(context);
        channelLabel.setTextColor(VisualTheme.ACCENT);
        channelLabel.setTextSize(11);
        channelLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        channelRow.addView(channelLabel, new LinearLayout.LayoutParams(0, -2, 1f));
        channelSelector = new Spinner(context);
        String[] channels = new String[16];
        for (int i = 0; i < channels.length; i++) channels[i] = String.format(Locale.ROOT, "CH %02d", i + 1);
        ArrayAdapter<String> channelAdapter = new ArrayAdapter<>(context,
                android.R.layout.simple_spinner_item, channels);
        channelAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        channelSelector.setAdapter(channelAdapter);
        channelSelector.setContentDescription("Selecionar canal MIDI para edição CS-80");
        channelRow.addView(channelSelector, new LinearLayout.LayoutParams(
                AppUi.dp(context, 112), AppUi.dp(context, 44)));
        selected.addView(channelRow);
        channelSelector.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!bindingChannel && listener != null) listener.onChannelSelected(position);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        instrumentLabel = new TextView(context);
        instrumentLabel.setTextColor(AppUi.MUTED);
        instrumentLabel.setTextSize(13);
        instrumentLabel.setSingleLine(true);
        instrumentLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams instrumentParams = new LinearLayout.LayoutParams(-1, -2);
        instrumentParams.topMargin = AppUi.dp(context, 3);
        selected.addView(instrumentLabel, instrumentParams);
        LinearLayout.LayoutParams selectedParams = new LinearLayout.LayoutParams(-1, -2);
        selectedParams.bottomMargin = AppUi.dp(context, 12);
        root.addView(selected, selectedParams);

        if (editorPanel != null) {
            LinearLayout.LayoutParams editorParams = new LinearLayout.LayoutParams(-1, -2);
            root.addView(editorPanel, editorParams);
        }
        if (modulationMatrixPanel != null) {
            LinearLayout.LayoutParams matrixParams = new LinearLayout.LayoutParams(-1, -2);
            matrixParams.topMargin = AppUi.dp(context, 12);
            root.addView(modulationMatrixPanel, matrixParams);
        }

        scrollView = new ScrollView(context);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        scrollView.addView(root);
        setChannel(0, null, false);
    }

    public void setListener(Listener listener) { this.listener = listener; }

    public void setChannel(int channel, String instrument, boolean hasSoundFont) {
        int safe = Math.max(0, Math.min(15, channel));
        bindingChannel = true;
        if (channelSelector.getSelectedItemPosition() != safe) channelSelector.setSelection(safe, false);
        bindingChannel = false;
        channelLabel.setText(String.format(Locale.ROOT, "CANAL %02d", safe + 1));
        instrumentLabel.setText(instrument == null || instrument.trim().isEmpty()
                ? "Nenhum instrumento selecionado" : instrument);
        instrumentLabel.setTextColor(hasSoundFont ? AppUi.TEXT : AppUi.MUTED);
    }
}

