package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Locale;

/** Controles CS-80 em quatro colunas com sliders verticais. */
public final class Cs80TimbrePanel {
    public interface Listener { void onChanged(int channel, float[] values, boolean tracking); }

    private static final String[] NAMES = {
            "Delay do volume (Volume Delay)", "Hold do volume (Volume Hold)",
            "Delay do filtro (Modulation Delay)", "Hold do filtro (Modulation Hold)",
            "Ataque do filtro (Filter Attack)", "Decaimento do filtro (Filter Decay)",
            "Sustentação do filtro (Filter Sustain)", "Liberação do filtro (Filter Release)",
            "Intensidade do envelope no filtro", "Intensidade do envelope na afinação",
            "LFO no filtro (Filter Modulation)", "LFO no volume (Tremolo)",
            "Delay do LFO principal (Modulation LFO Delay)", "Delay do vibrato (Vibrato Delay)",
            "Frequência do vibrato (Vibrato Rate)", "Intensidade do vibrato (Vibrato Depth)"
    };
    private static final float[] MIN = {0f,0f,0f,0f,0.001f,0.001f,0f,0.001f,-12000f,-2400f,-12000f,-960f,0f,0f,0.1f,0f};
    private static final float[] MAX = {5f,5f,5f,5f,10f,10f,100f,10f,12000f,2400f,12000f,960f,5f,5f,20f,1200f};
    private static final boolean[] LOG = {false,false,false,false,true,true,false,true,false,false,false,false,false,false,true,false};

    private final Context context;
    private final LinearLayout root;
    private final VerticalSliderView[] sliders = new VerticalSliderView[NAMES.length];
    private final TextView[] valuesText = new TextView[NAMES.length];
    private final float[] values = Cs80TimbreSettingsStore.defaults();
    private int channel;
    private boolean binding;
    private Listener listener;

    public Cs80TimbrePanel(Context context) {
        this.context = context;
        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(0, 0, 0, AppUi.dp(context, 8));
        root.setBackgroundColor(AppUi.BG);

        LinearLayout intro = AppUi.panel(context, root);
        intro.addView(AppUi.sectionLabel(context, "CS-80 INSPIRED  /  VOICE DESIGN"));
        TextView hint = new TextView(context);
        hint.setText("Ajustes independentes do canal selecionado. Os valores são preservados por canal.");
        hint.setTextColor(AppUi.MUTED);
        hint.setTextSize(11);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.topMargin = AppUi.dp(context, 4);
        intro.addView(hint, hp);

        addSection("01  /  ENVELOPE DE AMPLITUDE (VCA)", 0, 2);
        addSection("02  /  ENVELOPE DE MODULAÇÃO (VCF / PITCH)", 2, 10);
        addSection("03  /  DESTINOS DO LFO", 10, 12);
        addSection("04  /  LFO E VIBRATO", 12, 16);
        bindValues(values);
    }

    public View view() { return root; }
    public void setListener(Listener listener) { this.listener = listener; }

    public void setProcessingEnabled(boolean enabled) {
        for (VerticalSliderView slider : sliders) {
            if (slider != null) slider.setEnabled(enabled);
        }
    }

    public void setChannel(int channel, float[] newValues) {
        this.channel = Math.max(0, Math.min(15, channel));
        bindValues(newValues);
    }

    private void addSection(String title, int start, int end) {
        LinearLayout section = AppUi.panel(context, root);
        section.addView(AppUi.sectionLabel(context, title));

        for (int i = start; i < end; i += 4) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.TOP);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
            rowParams.topMargin = AppUi.dp(context, 5);
            section.addView(row, rowParams);

            int rowEnd = Math.min(i + 4, end);
            for (int index = i; index < rowEnd; index++) {
                addParameter(row, index);
            }
            for (int empty = rowEnd; empty < i + 4; empty++) {
                View spacer = new View(context);
                row.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));
            }
        }
    }

    private void addParameter(LinearLayout row, int index) {
        LinearLayout cell = new LinearLayout(context);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setPadding(AppUi.dp(context, 5), AppUi.dp(context, 5),
                AppUi.dp(context, 5), AppUi.dp(context, 4));
        row.addView(cell, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView name = new TextView(context);
        name.setText(NAMES[index]);
        name.setTextColor(AppUi.TEXT);
        name.setTextSize(9);
        name.setMaxLines(3);
        name.setMinHeight(AppUi.dp(context, 42));
        name.setGravity(Gravity.CENTER);
        cell.addView(name, new LinearLayout.LayoutParams(-1, -2));

        VerticalSliderView slider = new VerticalSliderView(context);
        sliders[index] = slider;
        LinearLayout.LayoutParams sliderParams = new LinearLayout.LayoutParams(
                AppUi.dp(context, 48), AppUi.dp(context, 104));
        sliderParams.gravity = Gravity.CENTER_HORIZONTAL;
        sliderParams.topMargin = AppUi.dp(context, 2);
        sliderParams.bottomMargin = AppUi.dp(context, 2);
        cell.addView(slider, sliderParams);

        TextView number = new TextView(context);
        number.setTextColor(VisualTheme.ACCENT_WARM);
        number.setTextSize(10);
        number.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        number.setGravity(Gravity.CENTER);
        valuesText[index] = number;
        cell.addView(number, new LinearLayout.LayoutParams(-1, -2));

        slider.setListener((changedSlider, normalized, tracking) -> {
            if (binding) return;
            values[index] = fromNormalized(index, normalized);
            updateValue(index);
            if (listener != null) listener.onChanged(channel, values.clone(), tracking);
        });
    }

    private void bindValues(float[] source) {
        binding = true;
        float[] safe = source == null || source.length < Cs80TimbreSettingsStore.PARAM_COUNT
                ? Cs80TimbreSettingsStore.defaults() : source;
        for (int i = 0; i < Cs80TimbreSettingsStore.PARAM_COUNT; i++) {
            values[i] = Cs80TimbreSettingsStore.clamp(i, safe[i]);
            sliders[i].setValue(toNormalized(i, values[i]));
            updateValue(i);
        }
        binding = false;
    }

    private float toNormalized(int i, float value) {
        float normalized = LOG[i]
                ? (float) (Math.log(Math.max(MIN[i], value) / MIN[i]) / Math.log(MAX[i] / MIN[i]))
                : (value - MIN[i]) / (MAX[i] - MIN[i]);
        return Math.max(0f, Math.min(1f, normalized));
    }

    private float fromNormalized(int i, float normalized) {
        float position = Math.max(0f, Math.min(1f, normalized));
        return LOG[i] ? (float) (MIN[i] * Math.pow(MAX[i] / MIN[i], position))
                : MIN[i] + (MAX[i] - MIN[i]) * position;
    }

    private void updateValue(int i) {
        float value = values[i];
        String formatted;
        if (i == 8 || i == 9 || i == 10) formatted = String.format(Locale.getDefault(), "%.0f cents", value);
        else if (i == 11) formatted = String.format(Locale.getDefault(), "%.0f cb", value);
        else if (i == 6) formatted = String.format(Locale.getDefault(), "%.0f%%", value);
        else if (i == 15) formatted = String.format(Locale.getDefault(), "%.0f cents", value);
        else if (i == 14) formatted = String.format(Locale.getDefault(), "%.2f Hz", value);
        else formatted = String.format(Locale.getDefault(), "%.3f s", value);
        valuesText[i].setText(formatted);
        sliders[i].setContentDescription(NAMES[i] + ": " + formatted
                + ". Deslize para cima ou para baixo para ajustar.");
    }
}
