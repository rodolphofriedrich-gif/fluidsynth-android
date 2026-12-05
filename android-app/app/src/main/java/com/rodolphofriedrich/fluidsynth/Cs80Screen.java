package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Locale;

/** Aba dedicada de edição CS-80, usando toda a área útil da tela. */
public final class Cs80Screen {
    public final ScrollView scrollView;
    private final TextView channelLabel;
    private final TextView instrumentLabel;

    public Cs80Screen(Context context, View editorPanel) {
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

        channelLabel = new TextView(context);
        channelLabel.setTextColor(VisualTheme.ACCENT);
        channelLabel.setTextSize(11);
        channelLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        selected.addView(channelLabel);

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

        scrollView = new ScrollView(context);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        scrollView.addView(root);
        setChannel(0, null, false);
    }

    public void setChannel(int channel, String instrument, boolean hasSoundFont) {
        int safe = Math.max(0, Math.min(15, channel));
        channelLabel.setText(String.format(Locale.ROOT, "CANAL %02d", safe + 1));
        instrumentLabel.setText(instrument == null || instrument.trim().isEmpty()
                ? "Nenhum instrumento selecionado" : instrument);
        instrumentLabel.setTextColor(hasSoundFont ? AppUi.TEXT : AppUi.MUTED);
    }
}
