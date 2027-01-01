package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;

/** Controles MIDI por canal, incluindo sensibilidade Pitch Bend via RPN 0,0. */
public final class ChannelMidiEffectsPage {
    public interface Listener {
        void onControlChanged(int channel, int controller, int value);
        void onControlCommitted(int channel, int controller, int value);
        void onSustainChanged(int channel, boolean active);
        void onVelocityCurveChanged(int channel, int curve);
    }

    private static final String[] LABELS = {
            "Modulação", "Expressão", "Panorâmica", "Envio de Reverb",
            "Envio de Chorus", "Brilho", "Ressonância"
    };
    private static final String[] TRADITIONAL_LABELS = {
            "Modulation", "Expression", "Pan", "Reverb Send",
            "Chorus Send", "Cutoff", "Resonance"
    };
    private static final int COLUMNS = 3;
    private final Context context;
    private final LinearLayout root;
    private final TextView channelLabel;
    private final TextView[] values = new TextView[ChannelMidiSettingsStore.CONTROLLERS.length];
    private final VerticalSliderView[] sliders = new VerticalSliderView[ChannelMidiSettingsStore.CONTROLLERS.length];
    private final Switch sustain;
    private final VerticalSliderView pitchBendRangeSlider;
    private final TextView pitchBendRangeValue;
    private final Button[] velocityCurveButtons = new Button[3];
    private Listener listener;
    private int channel;
    private boolean binding;

    public ChannelMidiEffectsPage(Context context) {
        this.context = context;
        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(0, AppUi.dp(context, 12), 0, AppUi.dp(context, 72));
        root.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        root.setElevation(0);

        TextView title = new TextView(context);
        title.setText(context.getString(R.string.midi_controls_title));
        AppUi.styleHeading(title);
        root.addView(title);

        channelLabel = new TextView(context);
        channelLabel.setTextColor(AppUi.MUTED);
        channelLabel.setTextSize(12);
        LinearLayout.LayoutParams channelParams = new LinearLayout.LayoutParams(-1, -2);
        channelParams.topMargin = AppUi.dp(context, 4);
        root.addView(channelLabel, channelParams);

        LinearLayout activeRow = new LinearLayout(context);
        activeRow.setGravity(Gravity.CENTER_VERTICAL);
        activeRow.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        activeRow.setPadding(0, AppUi.dp(context, 8), 0, AppUi.dp(context, 8));
        activeRow.setMinimumHeight(AppUi.dp(context, 64));
        LinearLayout.LayoutParams activeParams = new LinearLayout.LayoutParams(-1, -2);
        activeParams.topMargin = AppUi.dp(context, 12);
        root.addView(activeRow, activeParams);

        LinearLayout activeText = new LinearLayout(context);
        activeText.setOrientation(LinearLayout.VERTICAL);
        TextView sustainTitle = new TextView(context);
        sustainTitle.setText(context.getString(R.string.sustain_active));
        sustainTitle.setTextColor(AppUi.TEXT);
        sustainTitle.setTextSize(14);
        sustainTitle.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        activeText.addView(sustainTitle);
        TextView sustainHint = new TextView(context);
        sustainHint.setText(context.getString(R.string.sustain_hint));
        sustainHint.setTextColor(AppUi.MUTED);
        sustainHint.setTextSize(10);
        activeText.addView(sustainHint);
        activeRow.addView(activeText, new LinearLayout.LayoutParams(0, -2, 1f));

        sustain = new Switch(context);
        AppUi.tint(sustain, VisualTheme.EFFECTS);
        activeRow.addView(sustain);
        activeRow.setOnClickListener(v -> sustain.setChecked(!sustain.isChecked()));
        sustain.setOnCheckedChangeListener((button, checked) -> {
            if (!binding && listener != null) listener.onSustainChanged(channel, checked);
        });

        AppUi.addDivider(context, root);
        TextView controlsTitle = AppUi.sectionLabel(context, "CONTROLES MIDI");
        LinearLayout.LayoutParams controlsParams = new LinearLayout.LayoutParams(-1, -2);
        controlsParams.topMargin = AppUi.dp(context, 12);
        root.addView(controlsTitle, controlsParams);

        TextView controlsHint = new TextView(context);
        controlsHint.setText(context.getString(R.string.midi_cc_hint));
        controlsHint.setTextColor(AppUi.MUTED);
        controlsHint.setTextSize(10);
        LinearLayout.LayoutParams controlsHintParams = new LinearLayout.LayoutParams(-1, -2);
        controlsHintParams.topMargin = AppUi.dp(context, 3);
        root.addView(controlsHint, controlsHintParams);

        LinearLayout row = null;
        for (int i = 0; i < ChannelMidiSettingsStore.CONTROLLERS.length; i++) {
            final int index = i;
            final int cc = ChannelMidiSettingsStore.CONTROLLERS[i];
            if (i % COLUMNS == 0) {
                row = new LinearLayout(context);
                row.setGravity(Gravity.CENTER);
                LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
                rowParams.topMargin = AppUi.dp(context, 10);
                root.addView(row, rowParams);
            }

            LinearLayout cell = new LinearLayout(context);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setPadding(AppUi.dp(context, 2), AppUi.dp(context, 4), AppUi.dp(context, 2), AppUi.dp(context, 6));

            LinearLayout labelGroup = new LinearLayout(context);
            labelGroup.setOrientation(LinearLayout.VERTICAL);
            labelGroup.setGravity(Gravity.CENTER);
            TextView label = new TextView(context);
            label.setText(LABELS[i]);
            label.setTextColor(AppUi.TEXT);
            label.setTextSize(10);
            label.setGravity(Gravity.CENTER);
            label.setMaxLines(1);
            labelGroup.addView(label, new LinearLayout.LayoutParams(-1, -2));
            TextView traditionalLabel = new TextView(context);
            traditionalLabel.setText(context.getString(R.string.controller_label_format, TRADITIONAL_LABELS[i]));
            traditionalLabel.setTextColor(AppUi.MUTED);
            traditionalLabel.setTextSize(8);
            traditionalLabel.setGravity(Gravity.CENTER);
            traditionalLabel.setMaxLines(1);
            labelGroup.addView(traditionalLabel, new LinearLayout.LayoutParams(-1, -2));
            cell.addView(labelGroup, new LinearLayout.LayoutParams(-1, AppUi.dp(context, 30)));

            VerticalSliderView slider = new VerticalSliderView(context);
            slider.setContentDescription(LABELS[i] + ", CC " + cc);
            slider.setValue(0f);
            LinearLayout.LayoutParams knobParams = new LinearLayout.LayoutParams(AppUi.dp(context, 48), AppUi.dp(context, 104));
            knobParams.topMargin = AppUi.dp(context, 2);
            cell.addView(slider, knobParams);

            TextView value = new TextView(context);
            AppUi.styleValue(value);
            value.setTextSize(11);
            value.setTextColor(VisualTheme.ACCENT);
            value.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(-1, -2);
            valueParams.topMargin = AppUi.dp(context, 2);
            cell.addView(value, valueParams);

            values[i] = value;
            sliders[i] = slider;
            slider.setListener((view, normalized, tracking) -> {
                int progress = Math.round(normalized * 127f);
                value.setText(String.valueOf(progress));
                view.setContentDescription(LABELS[index] + ", CC " + cc + ", " + progress);
                if (listener != null) {
                    listener.onControlChanged(channel, cc, progress);
                    if (!tracking) listener.onControlCommitted(channel, cc, progress);
                }
            });
            row.addView(cell, new LinearLayout.LayoutParams(0, -2, 1f));
        }

        AppUi.addDivider(context, root);
        TextView pitchTitle = AppUi.sectionLabel(context, "SENSIBILIDADE DO PITCH BEND");
        LinearLayout.LayoutParams pitchTitleParams = new LinearLayout.LayoutParams(-1, -2);
        pitchTitleParams.topMargin = AppUi.dp(context, 14);
        root.addView(pitchTitle, pitchTitleParams);

        LinearLayout pitchRow = new LinearLayout(context);
        pitchRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams pitchRowParams = new LinearLayout.LayoutParams(-1, -2);
        pitchRowParams.topMargin = AppUi.dp(context, 8);
        root.addView(pitchRow, pitchRowParams);

        LinearLayout pitchCell = new LinearLayout(context);
        pitchCell.setOrientation(LinearLayout.VERTICAL);
        pitchCell.setGravity(Gravity.CENTER_HORIZONTAL);
        pitchCell.setPadding(AppUi.dp(context, 4), AppUi.dp(context, 4), AppUi.dp(context, 4), AppUi.dp(context, 6));

        TextView pitchLabel = new TextView(context);
        pitchLabel.setText(context.getString(R.string.pitch_bend_range_label));
        pitchLabel.setTextColor(AppUi.MUTED);
        pitchLabel.setTextSize(11);
        pitchLabel.setGravity(Gravity.CENTER);
        pitchCell.addView(pitchLabel, new LinearLayout.LayoutParams(-1, -2));

        pitchBendRangeSlider = new VerticalSliderView(context);
        pitchBendRangeSlider.setContentDescription("Faixa de Pitch Bend em semitons");
        LinearLayout.LayoutParams pitchKnobParams = new LinearLayout.LayoutParams(AppUi.dp(context, 48), AppUi.dp(context, 104));
        pitchKnobParams.topMargin = AppUi.dp(context, 4);
        pitchCell.addView(pitchBendRangeSlider, pitchKnobParams);

        pitchBendRangeValue = new TextView(context);
        AppUi.styleValue(pitchBendRangeValue);
        pitchBendRangeValue.setTextSize(12);
        pitchBendRangeValue.setTextColor(VisualTheme.ACCENT);
        pitchBendRangeValue.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams pitchValueParams = new LinearLayout.LayoutParams(-1, -2);
        pitchValueParams.topMargin = AppUi.dp(context, 3);
        pitchCell.addView(pitchBendRangeValue, pitchValueParams);

        TextView pitchHint = new TextView(context);
        pitchHint.setText(context.getString(R.string.pitch_bend_hint));
        pitchHint.setTextColor(AppUi.MUTED);
        pitchHint.setTextSize(10);
        pitchHint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams pitchHintParams = new LinearLayout.LayoutParams(-1, -2);
        pitchHintParams.topMargin = AppUi.dp(context, 2);
        pitchCell.addView(pitchHint, pitchHintParams);
        pitchRow.addView(pitchCell, new LinearLayout.LayoutParams(0, -2, 1f));

        pitchBendRangeSlider.setListener((view, normalized, tracking) -> {
            int range = ChannelMidiSettingsStore.MIN_PITCH_BEND_RANGE
                    + Math.round(normalized * (ChannelMidiSettingsStore.MAX_PITCH_BEND_RANGE
                    - ChannelMidiSettingsStore.MIN_PITCH_BEND_RANGE));
            pitchBendRangeValue.setText(context.getResources().getQuantityString(
                    R.plurals.pitch_bend_range_value, range, range));
            view.setContentDescription(context.getResources().getQuantityString(
                    R.plurals.pitch_bend_range_accessibility, range, range));
            if (!tracking) {
                ChannelMidiSettingsStore.savePitchBendRange(context, channel, range);
                applyPitchBendRange(channel, range);
            }
        });

        AppUi.addDivider(context, root);
        TextView velocityCurveTitle = AppUi.sectionLabel(context, "CURVA DE VELOCIDADE");
        LinearLayout.LayoutParams velocityTitleParams = new LinearLayout.LayoutParams(-1, -2);
        velocityTitleParams.topMargin = AppUi.dp(context, 14);
        root.addView(velocityCurveTitle, velocityTitleParams);

        TextView velocityCurveHint = new TextView(context);
        velocityCurveHint.setText(context.getString(R.string.velocity_curve_hint));
        velocityCurveHint.setTextColor(AppUi.MUTED);
        velocityCurveHint.setTextSize(10);
        LinearLayout.LayoutParams velocityHintParams = new LinearLayout.LayoutParams(-1, -2);
        velocityHintParams.topMargin = AppUi.dp(context, 3);
        root.addView(velocityCurveHint, velocityHintParams);

        LinearLayout velocityCurveRow = new LinearLayout(context);
        velocityCurveRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams velocityRowParams = new LinearLayout.LayoutParams(-1, -2);
        velocityRowParams.topMargin = AppUi.dp(context, 8);
        root.addView(velocityCurveRow, velocityRowParams);
        String[] curveLabels = {"Linear", "Suave", "Forte"};
        for (int i = 0; i < velocityCurveButtons.length; i++) {
            final int curve = i;
            Button button = new Button(context);
            button.setText(curveLabels[i]);
            button.setTextSize(11);
            button.setAllCaps(false);
            button.setMinHeight(AppUi.dp(context, 40));
            button.setMinimumHeight(AppUi.dp(context, 40));
            button.setPadding(AppUi.dp(context, 4), 0, AppUi.dp(context, 4), 0);
            button.setOnClickListener(v -> {
                VelocityCurveSettingsStore.save(context, channel, curve);
                updateVelocityCurveButtons(curve);
                if (listener != null) listener.onVelocityCurveChanged(channel, curve);
            });
            LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(0, AppUi.dp(context, 40), 1f);
            if (i > 0) buttonParams.leftMargin = AppUi.dp(context, 6);
            velocityCurveRow.addView(button, buttonParams);
            velocityCurveButtons[i] = button;
        }

        setChannel(0, ChannelMidiSettingsStore.load(context, 0));
    }

    public View view() { return root; }

    public void setListener(Listener listener) { this.listener = listener; }

    public void setChannel(int channel, int[] storedValues) {
        // Liberar sustain antes de trocar o canal evita enviar CC64 ao canal errado.
        releaseSustain();
        this.channel = Math.max(0, Math.min(15, channel));
        int[] safe = storedValues == null
                ? ChannelMidiSettingsStore.load(context, this.channel) : storedValues;
        channelLabel.setText(context.getString(R.string.realtime_channel_settings, this.channel + 1));
        binding = true;
        for (int i = 0; i < ChannelMidiSettingsStore.CONTROLLERS.length; i++) {
            int value = i < safe.length ? Math.max(0, Math.min(127, safe[i])) : 0;
            sliders[i].setValue(value / 127f);
            sliders[i].setContentDescription(LABELS[i] + ", CC "
                    + ChannelMidiSettingsStore.CONTROLLERS[i] + ", " + value);
            values[i].setText(String.valueOf(value));
        }
        int pitchRange = ChannelMidiSettingsStore.loadPitchBendRange(context, this.channel);
        pitchBendRangeSlider.setValue((pitchRange - ChannelMidiSettingsStore.MIN_PITCH_BEND_RANGE)
                / (float) (ChannelMidiSettingsStore.MAX_PITCH_BEND_RANGE
                - ChannelMidiSettingsStore.MIN_PITCH_BEND_RANGE));
        pitchBendRangeValue.setText(context.getResources().getQuantityString(
                R.plurals.pitch_bend_range_value, pitchRange, pitchRange));
        pitchBendRangeSlider.setContentDescription("Faixa de Pitch Bend: "
                + pitchRange + " semitons");
        sustain.setChecked(false);
        int velocityCurve = VelocityCurveSettingsStore.load(context, this.channel);
        updateVelocityCurveButtons(velocityCurve);
        binding = false;
        applyPitchBendRange(this.channel, pitchRange);
    }

    private void updateVelocityCurveButtons(int selected) {
        String[] labels = {"Linear", "Suave", "Forte"};
        for (int i = 0; i < velocityCurveButtons.length; i++) {
            Button button = velocityCurveButtons[i];
            if (button == null) continue;
            boolean active = i == selected;
            button.setText(labels[i]);
            button.setTextColor(active ? AppUi.TEXT : AppUi.MUTED);
            button.setBackground(AppUi.ripple(context,
                    active ? VisualTheme.ACCENT_SOFT : AppUi.CONTROL, 10,
                    active ? VisualTheme.ACCENT : AppUi.CONTROL_BORDER));
        }
    }

    /** RPN 0,0: Pitch Bend Sensitivity (semitons + cents), seguido de RPN null. */
    private void applyPitchBendRange(int targetChannel, int semitones) {
        if (listener == null) return;
        for (int[] message : PitchBendRpnSequence.messagesForRange(semitones)) {
            listener.onControlChanged(targetChannel, message[0], message[1]);
        }
    }

    public void releaseSustain() {
        if (sustain.isChecked()) sustain.setChecked(false);
    }

}
