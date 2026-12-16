package com.rodolphofriedrich.fluidsynth;

import android.graphics.Color;

/** Tokens visuais compartilhados por todas as telas e controles do aplicativo. */
/** Tamanhos tipográficos em sp; raios e cores seguem papéis semânticos. */
public final class VisualTheme {
    public static final int BACKGROUND = Color.rgb(9, 14, 22);
    public static final int SURFACE = Color.rgb(20, 29, 42);
    public static final int CONTROL = Color.rgb(30, 43, 61);

    public static final int ACCENT = Color.rgb(76, 163, 255);
    public static final int ACCENT_SOFT = Color.argb(72, 76, 163, 255);
    public static final int ACCENT_MUTED = Color.argb(24, 154, 170, 194);
    public static final int ACCENT_WARM = Color.rgb(224, 181, 106);
    public static final int EFFECTS = Color.rgb(166, 139, 250);
    public static final int EFFECTS_SOFT = Color.argb(95, 166, 139, 250);
    public static final int EFFECTS_SELECTED = Color.argb(54, 166, 139, 250);

    public static final int TEXT_PRIMARY = Color.rgb(242, 246, 252);
    public static final int TEXT_SECONDARY = Color.rgb(157, 174, 195);
    public static final int BORDER = Color.rgb(43, 60, 82);
    public static final int CONTROL_BORDER = Color.rgb(65, 85, 111);
    public static final int KEY_BORDER = Color.rgb(92, 113, 141);
    public static final int DIVIDER = Color.argb(45, 157, 174, 195);

    public static final int SUCCESS = Color.rgb(45, 196, 145);
    public static final int SUCCESS_SOFT = Color.argb(96, 45, 196, 145);
    public static final int SOLO = Color.rgb(242, 184, 82);
    public static final int SOLO_SOFT = Color.argb(90, 105, 84, 20);
    public static final int MUTE = Color.rgb(221, 94, 105);
    public static final int MUTE_SOFT = Color.argb(110, 150, 48, 36);

    public static final int KNOB_BODY = Color.rgb(24, 35, 51);
    public static final int KNOB_RIM = Color.argb(190, 104, 139, 181);
    public static final int KNOB_HIGHLIGHT = Color.argb(78, 196, 218, 245);
    public static final int KNOB_GRADIENT_TOP = Color.rgb(91, 111, 139);
    public static final int KNOB_GRADIENT_MIDDLE = Color.rgb(43, 59, 81);
    public static final int KNOB_GRADIENT_BOTTOM = Color.rgb(18, 27, 41);

    public static final int FADER_TRACK = Color.rgb(5, 8, 12);
    public static final int FADER_FILL = Color.rgb(174, 91, 34);
    public static final int FADER_CAP_BORDER = Color.rgb(112, 119, 126);
    public static final int FADER_MARKER = Color.rgb(242, 229, 199);
    public static final int FADER_RIDGE = Color.argb(105, 8, 11, 15);
    public static final int FADER_SHADOW = Color.argb(115, 0, 0, 0);
    public static final int FADER_TICK = Color.rgb(103, 111, 119);
    public static final int FADER_CAP_TOP = Color.rgb(91, 99, 108);
    public static final int FADER_CAP_MIDDLE = Color.rgb(48, 55, 63);
    public static final int FADER_CAP_BOTTOM = Color.rgb(25, 30, 37);

    public static final float TEXT_SIZE_PAGE_TITLE_SP = 20f;
    public static final float TEXT_SIZE_HEADING_SP = 16f;
    public static final float TEXT_SIZE_BODY_SP = 13f;
    public static final float TEXT_SIZE_CAPTION_SP = 10f;
    public static final float TEXT_SIZE_VALUE_SP = 13f;

    public static final int RADIUS_CONTROL = 10;
    public static final int RADIUS_CARD = 16;

    private VisualTheme() {}
}
