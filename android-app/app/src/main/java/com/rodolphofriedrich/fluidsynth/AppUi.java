package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.view.View;

/**
 * Componentes visuais compartilhados pelas telas.
 *
 * Mantém uma API pequena e estável para as telas existentes; tokens de cor
 * e identidade visual ficam centralizados em VisualTheme.
 */
public final class AppUi {
    public static final int BG = VisualTheme.BACKGROUND;
    public static final int PANEL = VisualTheme.SURFACE;
    public static final int CONTROL = VisualTheme.CONTROL;
    public static final int ACCENT = VisualTheme.ACCENT;
    public static final int TEXT = VisualTheme.TEXT_PRIMARY;
    public static final int MUTED = VisualTheme.TEXT_SECONDARY;
    public static final int BORDER = VisualTheme.BORDER;
    public static final int CONTROL_BORDER = VisualTheme.CONTROL_BORDER;
    public static final int KEY_BORDER = VisualTheme.KEY_BORDER;

    private AppUi() {}

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable rounded(Context context, int color, int radiusDp, int strokeColor) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(context, radiusDp));
        if (strokeColor != 0) shape.setStroke(Math.max(1, dp(context, 1)), strokeColor);
        return shape;
    }

    public static RippleDrawable ripple(Context context, int color, int radiusDp, int strokeColor) {
        ColorStateList rippleColor = ColorStateList.valueOf(Color.argb(58, 255, 255, 255));
        return new RippleDrawable(rippleColor,
                rounded(context, color, radiusDp, strokeColor),
                rounded(context, Color.WHITE, radiusDp, 0));
    }

    public static void styleButton(Context context, Button button, int background,
            int textColor, int heightDp, int textSizeSp) {
        button.setAllCaps(false);
        button.setTextColor(textColor);
        button.setTextSize(textSizeSp);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setPadding(dp(context, 12), dp(context, 8), dp(context, 12), dp(context, 8));
        button.setBackground(ripple(context, background, VisualTheme.RADIUS_CONTROL,
                background == ACCENT ? 0 : CONTROL_BORDER));
        button.setElevation(dp(context, 2));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(context, heightDp));
        params.topMargin = dp(context, 6);
        button.setLayoutParams(params);
    }

    public static void setButtonEnabled(Button button, boolean enabled) {
        if (button == null) return;
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : 0.42f);
    }

    public static void tint(SeekBar seekBar) {
        if (seekBar == null) return;
        ColorStateList accent = ColorStateList.valueOf(ACCENT);
        seekBar.setProgressTintList(accent);
        seekBar.setThumbTintList(accent);
        seekBar.setProgressBackgroundTintList(ColorStateList.valueOf(CONTROL));
    }

    public static void tint(Switch toggle) {
        tint(toggle, VisualTheme.ACCENT);
    }

    /** Aplica o mesmo padrão de switch com a cor semântica da seção. */
    public static void tint(Switch toggle, int accent) {
        if (toggle == null) return;
        int softAccent = accent == VisualTheme.EFFECTS
                ? VisualTheme.EFFECTS_SOFT : VisualTheme.ACCENT_SOFT;
        toggle.setThumbTintList(new ColorStateList(
                new int[][] { new int[] { android.R.attr.state_checked }, new int[] {} },
                new int[] { accent, VisualTheme.TEXT_SECONDARY }));
        toggle.setTrackTintList(new ColorStateList(
                new int[][] { new int[] { android.R.attr.state_checked }, new int[] {} },
                new int[] { softAccent, VisualTheme.CONTROL_BORDER }));
    }

    public static TextView sectionLabel(Context context, String value) {
        TextView label = new TextView(context);
        label.setText(value);
        label.setTextColor(VisualTheme.ACCENT_WARM);
        label.setTextSize(VisualTheme.TEXT_SIZE_CAPTION_SP);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label.setLetterSpacing(0.12f);
        return label;
    }

    /** Aplica tipografia de leitura a títulos de seção ou conteúdo principal. */
    public static void styleHeading(TextView view) {
        if (view == null) return;
        view.setTextColor(TEXT);
        view.setTextSize(VisualTheme.TEXT_SIZE_HEADING_SP);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setLetterSpacing(0.01f);
    }

    /** Título principal compartilhado entre as telas do aplicativo. */
    public static void stylePageTitle(TextView view) {
        if (view == null) return;
        view.setTextColor(TEXT);
        view.setTextSize(VisualTheme.TEXT_SIZE_PAGE_TITLE_SP);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setLetterSpacing(0.04f);
    }

    /** Texto de apoio com contraste secundário e tamanho padronizado. */
    public static void styleBody(TextView view) {
        if (view == null) return;
        view.setTextColor(MUTED);
        view.setTextSize(VisualTheme.TEXT_SIZE_BODY_SP);
    }

    /** Números de mixer e parâmetros usam largura fixa para evitar oscilações visuais. */
    public static void styleValue(TextView view) {
        if (view == null) return;
        view.setTextColor(TEXT);
        view.setTextSize(VisualTheme.TEXT_SIZE_VALUE_SP);
        view.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        view.setFontFeatureSettings("tnum");
    }

    /** Painel modular com relevo discreto, inspirado em equipamentos de estúdio. */
    public static LinearLayout flatSection(Context context, LinearLayout parent) {
        return createPanel(context, parent, 14, 12, 1, 10);
    }

    /** Variante de painel com mais respiro para conteúdo principal. */
    public static LinearLayout panel(Context context, LinearLayout parent) {
        return createPanel(context, parent, 16, 14, 2, 12);
    }

    private static LinearLayout createPanel(Context context, LinearLayout parent,
            int horizontalPaddingDp, int verticalPaddingDp, int elevationDp, int bottomMarginDp) {
        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(context, horizontalPaddingDp), dp(context, verticalPaddingDp),
                dp(context, horizontalPaddingDp), dp(context, verticalPaddingDp));
        panel.setBackground(rounded(context, PANEL, VisualTheme.RADIUS_CARD, BORDER));
        panel.setElevation(dp(context, elevationDp));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(context, bottomMarginDp);
        parent.addView(panel, params);
        return panel;
    }

    /** Divisor hairline discreto entre grupos relacionados. */
    public static void addDivider(Context context, LinearLayout parent) {
        View divider = new View(context);
        divider.setBackgroundColor(VisualTheme.DIVIDER);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(context, 1)));
        params.topMargin = dp(context, 8);
        params.bottomMargin = dp(context, 8);
        parent.addView(divider, params);
    }
}
