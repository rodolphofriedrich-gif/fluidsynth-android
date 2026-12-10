package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.Locale;

/** Controles CS-80-inspired; mantém a ligação de parâmetros existente sem alterar o motor. */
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
    private final SeekBar[] bars = new SeekBar[NAMES.length];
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
    public void setChannel(int channel, float[] newValues) {
        this.channel = Math.max(0, Math.min(15, channel));
        bindValues(newValues);
    }

    private void addSection(String title, int start, int end) {
        LinearLayout section = AppUi.panel(context, root);
        section.addView(AppUi.sectionLabel(context, title));
        for (int i = start; i < end; i++) {
            final int index = i;
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0, AppUi.dp(context, 8), 0, AppUi.dp(context, 5));

            LinearLayout labels = new LinearLayout(context);
            labels.setGravity(Gravity.CENTER_VERTICAL);
            TextView name = new TextView(context);
            name.setText(NAMES[i]);
            name.setTextColor(AppUi.TEXT);
            name.setTextSize(12);
            labels.addView(name, new LinearLayout.LayoutParams(0, -2, 1f));

            TextView number = new TextView(context);
            number.setTextColor(VisualTheme.ACCENT_WARM);
            number.setTextSize(11);
            number.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            number.setGravity(Gravity.END);
            valuesText[i] = number;
            labels.addView(number);
            row.addView(labels);

            SeekBar bar = new SeekBar(context);
            bar.setMax(1000);
            bars[i] = bar;
            AppUi.tint(bar);
            row.addView(bar, new LinearLayout.LayoutParams(-1, AppUi.dp(context, 34)));
            section.addView(row);

            if (i < end - 1) {
                View divider = new View(context);
                divider.setBackgroundColor(VisualTheme.BORDER);
                section.addView(divider, new LinearLayout.LayoutParams(-1,
                        Math.max(1, AppUi.dp(context, 1))));
            }

            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar b, int progress, boolean fromUser) {
                    if (binding || !fromUser) return;
                    values[index] = fromProgress(index, progress);
                    updateValue(index);
                    if (listener != null) listener.onChanged(channel, values.clone(), true);
                }
                @Override public void onStartTrackingTouch(SeekBar b) {}
                @Override public void onStopTrackingTouch(SeekBar b) {
                    if (listener != null) listener.onChanged(channel, values.clone(), false);
                }
            });
        }
    }

    private void bindValues(float[] source) {
        binding = true;
        float[] safe = source == null || source.length < Cs80TimbreSettingsStore.PARAM_COUNT
                ? Cs80TimbreSettingsStore.defaults() : source;
        for (int i = 0; i < Cs80TimbreSettingsStore.PARAM_COUNT; i++) {
            values[i] = Cs80TimbreSettingsStore.clamp(i, safe[i]);
            bars[i].setProgress(toProgress(i, values[i]));
            updateValue(i);
        }
        binding = false;
    }

    private int toProgress(int i, float value) {
        float normalized = LOG[i]
                ? (float) (Math.log(Math.max(MIN[i], value) / MIN[i]) / Math.log(MAX[i] / MIN[i]))
                : (value - MIN[i]) / (MAX[i] - MIN[i]);
        return Math.max(0, Math.min(1000, Math.round(normalized * 1000f)));
    }

    private float fromProgress(int i, int progress) {
        float normalized = progress / 1000f;
        return LOG[i] ? (float) (MIN[i] * Math.pow(MAX[i] / MIN[i], normalized))
                : MIN[i] + (MAX[i] - MIN[i]) * normalized;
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
        bars[i].setContentDescription(NAMES[i] + ": " + formatted);
    }
}
