package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Spinner;
import android.widget.Button;
import android.widget.ArrayAdapter;
import android.widget.AdapterView;
import java.util.Locale;

/** Aba dedicada de edição CS-80, usando toda a área útil da tela. */
public final class Cs80Screen {
    public final ScrollView scrollView;
    private final TextView channelLabel;
    private final TextView instrumentLabel;
    private final View editorPanel;
    private final Spinner channelSelector;
    private boolean bindingChannel;
    private Listener listener;

    public interface Listener {
        void onChannelSelected(int channel);
        void onCs80EnabledChanged(boolean enabled);
    }

    private final Button enableButton;
    private boolean cs80Enabled = true;

    public Cs80Screen(Context context, View editorPanel) {
        this.editorPanel = editorPanel;
        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AppUi.dp(context, 14), AppUi.dp(context, 14),
                AppUi.dp(context, 14), AppUi.dp(context, 28));
        root.setBackgroundColor(AppUi.BG);

        LinearLayout identity = AppUi.panel(context, root);
        identity.addView(AppUi.sectionLabel(context, "ANALOG VOICE ARCHITECTURE  /  CS-80"));
        TextView title = new TextView(context);
        title.setText(context.getString(R.string.synthesis_control_title));
        AppUi.stylePageTitle(title);
        title.setLetterSpacing(0.035f);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = AppUi.dp(context, 5);
        identity.addView(title, titleParams);

        TextView subtitle = new TextView(context);
        subtitle.setText(context.getString(R.string.timbre_modeling_subtitle));
        AppUi.styleBody(subtitle);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(-1, -2);
        subtitleParams.topMargin = AppUi.dp(context, 3);
        identity.addView(subtitle, subtitleParams);

        enableButton = new Button(context);
        enableButton.setAllCaps(false);
        enableButton.setOnClickListener(v -> {
            setCs80Enabled(!cs80Enabled);
            if (listener != null) listener.onCs80EnabledChanged(cs80Enabled);
        });
        LinearLayout.LayoutParams enableParams = new LinearLayout.LayoutParams(-1, AppUi.dp(context, 44));
        enableParams.topMargin = AppUi.dp(context, 10);
        identity.addView(enableButton, enableParams);
        updateEnableButton();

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

    public void setCs80Enabled(boolean enabled) {
        cs80Enabled = enabled;
        if (enableButton != null) updateEnableButton();
        if (editorPanel instanceof LinearLayout) setChildrenEnabled((LinearLayout) editorPanel, enabled);
        if (editorPanel instanceof LinearLayout) ((LinearLayout) editorPanel).setAlpha(enabled ? 1f : 0.55f);
    }

    private void updateEnableButton() {
        enableButton.setText(cs80Enabled ? "CS-80 ATIVADO  ·  TOCAR PARA DESATIVAR"
                : "CS-80 DESATIVADO  ·  TOCAR PARA ATIVAR");
        enableButton.setTextColor(cs80Enabled ? VisualTheme.ACCENT_WARM : AppUi.MUTED);
        enableButton.setBackground(AppUi.rounded(enableButton.getContext(), AppUi.CONTROL,
                VisualTheme.RADIUS_CONTROL, cs80Enabled ? VisualTheme.ACCENT_WARM : AppUi.BORDER));
        enableButton.setContentDescription(cs80Enabled
                ? "Desativar processamento CS-80" : "Ativar processamento CS-80");
    }

    private static void setChildrenEnabled(android.view.ViewGroup group, boolean enabled) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            child.setEnabled(enabled);
            if (child instanceof android.view.ViewGroup) {
                setChildrenEnabled((android.view.ViewGroup) child, enabled);
            }
        }
    }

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
