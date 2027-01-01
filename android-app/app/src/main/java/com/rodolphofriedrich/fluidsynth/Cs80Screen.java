package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Button;

/** Aba dedicada de edição CS-80, usando toda a área útil da tela. */
public final class Cs80Screen {
    public final ScrollView scrollView;
    private final View editorPanel;
    private Listener listener;

    public interface Listener {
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
        identity.addView(AppUi.sectionLabel(context, "PROCESSAMENTO CS-80"));
        TextView title = new TextView(context);
        title.setText("Síntese e modulação");
        AppUi.stylePageTitle(title);
        title.setLetterSpacing(0.035f);
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(-1, -2);
        titleParams.topMargin = AppUi.dp(context, 5);
        identity.addView(title, titleParams);

        TextView subtitle = new TextView(context);
        subtitle.setText("Controles avançados de envelope, filtro, LFO e vibrato por canal.");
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
        enableButton.setTextColor(cs80Enabled ? VisualTheme.ACCENT : VisualTheme.TEXT_SECONDARY);
        enableButton.setBackground(AppUi.rounded(enableButton.getContext(), AppUi.CONTROL,
                VisualTheme.RADIUS_CONTROL, cs80Enabled ? VisualTheme.ACCENT : AppUi.BORDER));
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


}
