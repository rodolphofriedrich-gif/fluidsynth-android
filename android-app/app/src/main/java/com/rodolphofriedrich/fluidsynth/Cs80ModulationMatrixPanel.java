package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Locale;

/** Matriz de quatro rotas de modulação, independente por canal MIDI. */
public final class Cs80ModulationMatrixPanel {
    public interface Listener {
        void onChanged(int channel, float[] values, boolean tracking);
    }

    public static final int ROUTE_COUNT = 4;
    private static final String[] DESTINATIONS = {
            "Filtro · Cutoff", "Afinação · Pitch", "Panorama · Pan", "Volume · Attenuation"
    };
    private static final String[] SOURCES = {
            "Velocity", "Tecla · Key", "Aftertouch por tecla", "Aftertouch de canal",
            "Pitch Wheel", "Mod Wheel · CC1", "Breath · CC2", "Foot · CC4",
            "Expression · CC11", "Brilho · CC74"
    };
    // Valores codificados reconhecidos pelo NativeBridge/SynthEngine.
    private static final int[] SOURCE_CODES = {0, 1, 2, 3, 4, 101, 102, 104, 111, 174};

    private final LinearLayout root;
    private final Switch[] enabledSwitches = new Switch[ROUTE_COUNT];
    private final Spinner[] sourceSpinners = new Spinner[ROUTE_COUNT];
    private final SeekBar[] amountBars = new SeekBar[ROUTE_COUNT];
    private final TextView[] amountLabels = new TextView[ROUTE_COUNT];
    private final float[] values = Cs80ModulationMatrixStore.defaults();
    private int channel;
    private boolean binding;
    private Listener listener;

    public Cs80ModulationMatrixPanel(Context context) {
        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AppUi.dp(context, 14), AppUi.dp(context, 14),
                AppUi.dp(context, 14), AppUi.dp(context, 14));
        root.setBackground(AppUi.rounded(context, AppUi.PANEL, 10, AppUi.BORDER));

        TextView heading = new TextView(context);
        heading.setText("MATRIZ DE MODULAÇÃO  ·  MODULATION MATRIX");
        heading.setTextColor(VisualTheme.ACCENT);
        heading.setTextSize(11);
        heading.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(heading);

        TextView hint = new TextView(context);
        hint.setText("Escolha a fonte e a intensidade de cada destino. As quatro rotas são independentes por canal. As alterações passam a valer nas próximas notas; notas já soando mantêm a modulação aplicada ao serem iniciadas. CC 102–117 são reservados internamente para isolamento entre canais.");
        hint.setTextColor(AppUi.MUTED);
        hint.setTextSize(10);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, -2);
        hintParams.topMargin = AppUi.dp(context, 4);
        root.addView(hint, hintParams);

        ArrayAdapter<String> sourceAdapter = new ArrayAdapter<>(context,
                android.R.layout.simple_spinner_item, SOURCES);
        sourceAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);

        for (int i = 0; i < ROUTE_COUNT; i++) {
            final int route = i;
            LinearLayout card = new LinearLayout(context);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(AppUi.dp(context, 9), AppUi.dp(context, 8),
                    AppUi.dp(context, 9), AppUi.dp(context, 8));
            card.setBackground(AppUi.rounded(context, AppUi.CONTROL, 8, AppUi.BORDER));
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(-1, -2);
            cardParams.topMargin = AppUi.dp(context, 9);
            root.addView(card, cardParams);

            LinearLayout header = new LinearLayout(context);
            header.setGravity(Gravity.CENTER_VERTICAL);
            TextView destination = new TextView(context);
            destination.setText(DESTINATIONS[i]);
            destination.setTextColor(AppUi.TEXT);
            destination.setTextSize(11);
            destination.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            header.addView(destination, new LinearLayout.LayoutParams(0, -2, 1f));

            Switch active = new Switch(context);
            active.setText("Ativa");
            active.setTextSize(10);
            active.setTextColor(AppUi.MUTED);
            enabledSwitches[i] = active;
            header.addView(active);
            card.addView(header);

            Spinner source = new Spinner(context);
            source.setAdapter(sourceAdapter);
            source.setContentDescription("Fonte da rota " + (i + 1));
            sourceSpinners[i] = source;
            LinearLayout.LayoutParams sourceParams = new LinearLayout.LayoutParams(-1, AppUi.dp(context, 42));
            sourceParams.topMargin = AppUi.dp(context, 4);
            card.addView(source, sourceParams);

            LinearLayout amountRow = new LinearLayout(context);
            amountRow.setGravity(Gravity.CENTER_VERTICAL);
            TextView amountTitle = new TextView(context);
            amountTitle.setText("Intensidade");
            amountTitle.setTextColor(AppUi.MUTED);
            amountTitle.setTextSize(10);
            amountRow.addView(amountTitle, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView amountValue = new TextView(context);
            amountValue.setTextColor(VisualTheme.ACCENT);
            amountValue.setTextSize(10);
            amountValue.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            amountLabels[i] = amountValue;
            amountRow.addView(amountValue);
            card.addView(amountRow);

            SeekBar amount = new SeekBar(context);
            amount.setMax(200);
            amount.setContentDescription("Intensidade da rota " + (i + 1) + ", de menos cem a mais cem por cento");
            amountBars[i] = amount;
            card.addView(amount, new LinearLayout.LayoutParams(-1, AppUi.dp(context, 34)));

            active.setOnCheckedChangeListener((button, checked) -> {
                if (binding) return;
                values[route * 3] = checked ? 1f : 0f;
                dispatch(false);
            });
            source.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(android.widget.AdapterView<?> parent, View view,
                        int position, long id) {
                    if (binding) return;
                    values[route * 3 + 1] = SOURCE_CODES[position];
                    dispatch(false);
                }
                @Override public void onNothingSelected(android.widget.AdapterView<?> parent) {}
            });
            amount.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                    if (binding) return;
                    values[route * 3 + 2] = progress - 100;
                    updateAmountLabel(route);
                    if (fromUser) dispatch(true);
                }
                @Override public void onStartTrackingTouch(SeekBar bar) {}
                @Override public void onStopTrackingTouch(SeekBar bar) { dispatch(false); }
            });
        }
        setChannel(0, values);
    }

    public View view() { return root; }
    public void setListener(Listener listener) { this.listener = listener; }

    public void setChannel(int channel, float[] source) {
        this.channel = Math.max(0, Math.min(15, channel));
        float[] safe = source == null || source.length < Cs80ModulationMatrixStore.VALUE_COUNT
                ? Cs80ModulationMatrixStore.defaults() : source;
        binding = true;
        for (int i = 0; i < ROUTE_COUNT; i++) {
            int offset = i * 3;
            values[offset] = safe[offset] >= 0.5f ? 1f : 0f;
            values[offset + 1] = Cs80ModulationMatrixStore.clampSource(safe[offset + 1]);
            values[offset + 2] = Cs80ModulationMatrixStore.clampAmount(safe[offset + 2]);
            enabledSwitches[i].setChecked(values[offset] >= 0.5f);
            sourceSpinners[i].setSelection(sourcePosition((int) values[offset + 1]));
            amountBars[i].setProgress(Math.round(values[offset + 2]) + 100);
            updateAmountLabel(i);
        }
        binding = false;
    }

    private int sourcePosition(int code) {
        for (int i = 0; i < SOURCE_CODES.length; i++) if (SOURCE_CODES[i] == code) return i;
        return 0;
    }

    private void updateAmountLabel(int route) {
        amountLabels[route].setText(String.format(Locale.ROOT, "%+.0f%%", values[route * 3 + 2]));
    }

    private void dispatch(boolean tracking) {
        if (listener != null) listener.onChanged(channel, values.clone(), tracking);
    }
}
