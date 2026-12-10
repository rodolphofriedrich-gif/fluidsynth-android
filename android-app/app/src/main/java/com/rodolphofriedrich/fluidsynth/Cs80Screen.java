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

    public Cs80Screen(Context context, View editorPanel) {
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AppUi.dp(context, 14), AppUi.dp(context, 14),
                AppUi.dp(context, 14), AppUi.dp(context, 28));
        root.setBackgroundColor(AppUi.BG);

        LinearLayout identity = AppUi.panel(context, root);
        identity.addView(AppUi.sectionLabel(context, "ANALOG VOICE ARCHITECTURE  /  CS-80"));
        TextView title = new TextView(context);
        title.setText("SYNTHESIS CONTROL");
        title.setTextColor(AppUi.TEXT);
        title.setTextSize(21);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setLetterSpacing(0.035f);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = AppUi.dp(context, 5);
        identity.addView(title, titleParams);

        TextView subtitle = new TextView(context);
        subtitle.setText("Modelagem de timbre • envelopes • modulação");
        subtitle.setTextColor(AppUi.MUTED);
        subtitle.setTextSize(12);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = AppUi.dp(context, 3);
        identity.addView(subtitle, subtitleParams);

        LinearLayout selected = AppUi.panel(context, root);
        selected.addView(AppUi.sectionLabel(context, "VOICE SELECT  /  CANAL E INSTRUMENTO"));
        LinearLayout channelRow = new LinearLayout(context);
        channelRow.setOrientation(LinearLayout.HORIZONTAL);
        channelRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        channelRow.setPadding(0, AppUi.dp(context, 8), 0, 0);
        channelLabel = new TextView(context);
        channelLabel.setTextColor(VisualTheme.ACCENT);
        channelLabel.setTextSize(14);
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
                AppUi.dp(context, 116), AppUi.dp(context, 46)));
        selected.addView(channelRow);

        channelSelector.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!bindingChannel && listener != null) listener.onChannelSelected(position);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        instrumentLabel = new TextView(context);
        instrumentLabel.setTextColor(AppUi.MUTED);
        instrumentLabel.setTextSize(12);
        instrumentLabel.setSingleLine(true);
        instrumentLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams instrumentParams = new LinearLayout.LayoutParams(-1, -2);
        instrumentParams.topMargin = AppUi.dp(context, 4);
        selected.addView(instrumentLabel, instrumentParams);

        if (editorPanel != null) root.addView(editorPanel,
                new LinearLayout.LayoutParams(-1, -2));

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
