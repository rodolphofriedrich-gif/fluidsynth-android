package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.Locale;

/** Editor de timbre por canal com controles deslizantes padronizados. */
public final class TimbreScreen {
    public interface Listener {
        void onSampleTuningChanged(int channel, int coarseSemitones, int fineCents, boolean tracking);
        void onFilterAdsrChanged(int channel, float cutoffHz, float resonance, float attack, float decay, float sustain, float release, boolean tracking);
        void onLfoChanged(int channel, float rateHz, float depthCents, boolean tracking);
        void onCs80SettingsChanged(int channel, float[] values, boolean tracking);
    }

    public final ScrollView scrollView;

    private final Context context;
    private final TextView channelLabel;
    private final TextView instrumentLabel;
    private final GridLayout moduleGrid;
    private final TimbreModuleGridController moduleGridController;
    private final Cs80TimbrePanel cs80Panel;
    private final VerticalSliderView transposeSlider;
    private final VerticalSliderView fineTuneSlider;
    private final TextView transposeValue;
    private final TextView fineTuneValue;
    private final VerticalSliderView[] timbreSliders = new VerticalSliderView[6];
    private final TextView[] timbreValues = new TextView[6];
    private final float[] timbreParams = {20000f, 0f, 0.01f, 0.1f, 100f, 0.1f};
    private VerticalSliderView lfoRateSlider;
    private VerticalSliderView lfoDepthSlider;
    private TextView lfoRateValue;
    private TextView lfoDepthValue;
    private float lfoRateHz = TimbreLfoSettingsStore.DEFAULT_RATE_HZ;
    private float lfoDepthCents = TimbreLfoSettingsStore.DEFAULT_DEPTH_CENTS;
    private int activeChannel;
    private int coarseSemitones;
    private int fineCents;
    private Listener listener;

    private static final String[] MODULE_TITLES = {
            "AFINAÇÃO DO SAMPLE",
            "FILTRO",
            "ENVELOPE ADSR",
            "LFO / VIBRATO"
    };

    private final View[] moduleViews = new View[MODULE_TITLES.length];
    private LinearLayout envelopeFirstRow;
    private LinearLayout envelopeSecondRow;
    private final View[] envelopeControls = new View[4];

    public TimbreScreen(Context context) {
        this.context = context;

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(0, AppUi.dp(context, 14), 0, AppUi.dp(context, 24));
        root.setBackgroundColor(AppUi.BG);

        TextView heading = new TextView(context);
        heading.setText(context.getString(R.string.timbre_editor_title));
        AppUi.stylePageTitle(heading);
        root.addView(heading, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        TextView subtitle = new TextView(context);
        subtitle.setText(context.getString(R.string.timbre_channel_subtitle));
        AppUi.styleBody(subtitle);
        LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = AppUi.dp(context, 4);
        subtitleParams.bottomMargin = AppUi.dp(context, 14);
        root.addView(subtitle, subtitleParams);

        LinearLayout selected = new LinearLayout(context);
        selected.setOrientation(LinearLayout.VERTICAL);
        selected.setPadding(AppUi.dp(context, 12), AppUi.dp(context, 10),
                AppUi.dp(context, 12), AppUi.dp(context, 10));
        selected.setBackground(AppUi.rounded(context, AppUi.PANEL, VisualTheme.RADIUS_CARD, AppUi.BORDER));

        channelLabel = new TextView(context);
        channelLabel.setText(context.getString(R.string.channel_label_format, 1));
        channelLabel.setTextColor(VisualTheme.ACCENT);
        channelLabel.setTextSize(11);
        channelLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        selected.addView(channelLabel);

        instrumentLabel = new TextView(context);
        instrumentLabel.setText(context.getString(R.string.no_instrument_selected));
        instrumentLabel.setTextColor(AppUi.MUTED);
        instrumentLabel.setTextSize(13);
        instrumentLabel.setSingleLine(true);
        instrumentLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams instrumentParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        instrumentParams.topMargin = AppUi.dp(context, 3);
        selected.addView(instrumentLabel, instrumentParams);

        LinearLayout.LayoutParams selectedParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        selectedParams.bottomMargin = AppUi.dp(context, 18);
        root.addView(selected, selectedParams);

        moduleGrid = new GridLayout(context);
        moduleGrid.setUseDefaultMargins(false);
        moduleViews[0] = createSampleModule();
        moduleViews[1] = createFilterModule();
        moduleViews[2] = createEnvelopeModule();
        moduleViews[3] = createLfoModule();
        root.addView(moduleGrid, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        moduleGridController = new TimbreModuleGridController(context, moduleGrid, moduleViews);
        moduleGridController.update(context.getResources().getConfiguration());
        configureEnvelopeLayout(context.getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE);
        cs80Panel = new Cs80TimbrePanel(context);
        cs80Panel.setListener((channel, values, tracking) -> {
            if (listener != null) listener.onCs80SettingsChanged(channel, values, tracking);
        });
        LinearLayout.LayoutParams cs80Params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cs80Params.setMargins(AppUi.dp(context, 4), AppUi.dp(context, 10),
                AppUi.dp(context, 4), AppUi.dp(context, 4));
        root.addView(cs80Panel.view(), cs80Params);

        TextView notice = new TextView(context);
        notice.setText(context.getString(R.string.channel_processing_notice));
        notice.setTextColor(AppUi.MUTED);
        notice.setTextSize(11);
        notice.setGravity(Gravity.CENTER);
        notice.setPadding(AppUi.dp(context, 12), AppUi.dp(context, 14),
                AppUi.dp(context, 12), AppUi.dp(context, 8));
        root.addView(notice, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        scrollView = new ScrollView(context);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        scrollView.addView(root);

        transposeSlider = (VerticalSliderView) moduleViews[0].findViewWithTag("sample_transpose_knob");
        fineTuneSlider = (VerticalSliderView) moduleViews[0].findViewWithTag("sample_fine_knob");
        transposeValue = (TextView) moduleViews[0].findViewWithTag("sample_transpose_value");
        fineTuneValue = (TextView) moduleViews[0].findViewWithTag("sample_fine_value");

        transposeSlider.setListener((knob, value, tracking) -> {
            coarseSemitones = SampleTuningSettingsStore.clampCoarse(
                    Math.round(value * 48f) - 24);
            updateTuningLabels();
            dispatchTuning(tracking);
        });
        fineTuneSlider.setListener((knob, value, tracking) -> {
            fineCents = SampleTuningSettingsStore.clampFine(
                    Math.round(value * 200f) - 100);
            updateTuningLabels();
            dispatchTuning(tracking);
        });
        setTuning(0, 0);
    }

    /** Retira o painel CS-80 para exibi-lo na área correspondente do modal Controles. */
    public View detachCs80Panel() {
        View panel = cs80Panel.view();
        if (panel.getParent() instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) panel.getParent()).removeView(panel);
        }
        return panel;
    }

    /** Retira o conteúdo para incorporá-lo ao painel retrátil de processamento. */
    public View detachContent() {
        View content = scrollView.getChildAt(0);
        if (content != null) scrollView.removeView(content);
        return content;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    private View createSampleModule() {
        LinearLayout module = new LinearLayout(context);
        module.setOrientation(LinearLayout.VERTICAL);
        module.setPadding(AppUi.dp(context, 12), AppUi.dp(context, 12),
                AppUi.dp(context, 12), AppUi.dp(context, 12));
        module.setBackground(AppUi.rounded(context, AppUi.PANEL, VisualTheme.RADIUS_CARD, AppUi.BORDER));

        TextView title = new TextView(context);
        title.setText(MODULE_TITLES[0]);
        title.setTextColor(0xFFB79CFF);
        title.setTextSize(10);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setLetterSpacing(0.04f);
        module.addView(title);

        LinearLayout controls = new LinearLayout(context);
        controls.setGravity(Gravity.CENTER);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams controlsParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        controlsParams.topMargin = AppUi.dp(context, 12);
        module.addView(controls, controlsParams);

        LinearLayout transpose = createSampleControl("Transposição", "(Transpose)");
        VerticalSliderView transposeControl = new VerticalSliderView(context);
        transposeControl.setTag("sample_transpose_knob");
        TextView transposeNumber = sampleValue("0 st");
        transposeNumber.setTag("sample_transpose_value");
        transpose.addView(transposeControl, centeredSliderParams());
        transpose.addView(transposeNumber, sampleValueParams());
        controls.addView(transpose, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout fine = createSampleControl("Afinação fina", "(Fine Tuning)");
        VerticalSliderView fineControl = new VerticalSliderView(context);
        fineControl.setTag("sample_fine_knob");
        TextView fineNumber = sampleValue("0 cents");
        fineNumber.setTag("sample_fine_value");
        fine.addView(fineControl, centeredSliderParams());
        fine.addView(fineNumber, sampleValueParams());
        controls.addView(fine, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        return module;
    }

    private LinearLayout createSampleControl(String portuguese, String english) {
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER);
        TextView label = new TextView(context);
        label.setText(portuguese);
        label.setTextColor(AppUi.TEXT);
        label.setTextSize(10);
        label.setMaxLines(1);
        label.setMinLines(1);
        label.setIncludeFontPadding(false);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label.setGravity(Gravity.CENTER);
        column.addView(label);
        TextView secondary = new TextView(context);
        secondary.setText(english);
        secondary.setTextColor(AppUi.MUTED);
        secondary.setTextSize(9);
        secondary.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams secondaryParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        secondaryParams.topMargin = AppUi.dp(context, 1);
        column.addView(secondary, secondaryParams);
        return column;
    }

    private LinearLayout.LayoutParams centeredSliderParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                AppUi.dp(context, 48), AppUi.dp(context, 104));
        params.gravity = Gravity.CENTER_HORIZONTAL;
        params.topMargin = AppUi.dp(context, 6);
        return params;
    }

    private LinearLayout.LayoutParams sampleValueParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = AppUi.dp(context, 3);
        return params;
    }

    private TextView sampleValue(String value) {
        TextView text = new TextView(context);
        text.setText(value);
        text.setTextColor(VisualTheme.ACCENT);
        text.setTextSize(11);
        text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        text.setGravity(Gravity.CENTER);
        return text;
    }

    private View createFilterModule() {
        LinearLayout module = createActiveModule(MODULE_TITLES[1]);
        LinearLayout controls = new LinearLayout(context);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);
        module.addView(controls, moduleControlsParams());
        addTimbreControl(controls, 0, "Brilho", "(Cutoff)", "20 kHz");
        addTimbreControl(controls, 1, "Ressonância", "(Resonance)", "0%");
        return module;
    }

    private View createEnvelopeModule() {
        LinearLayout module = createActiveModule(MODULE_TITLES[2]);
        envelopeFirstRow = new LinearLayout(context);
        envelopeFirstRow.setTag("envelope_first_row");
        envelopeFirstRow.setOrientation(LinearLayout.HORIZONTAL);
        envelopeFirstRow.setGravity(Gravity.CENTER);
        module.addView(envelopeFirstRow, moduleControlsParams());
        addTimbreControl(envelopeFirstRow, 2, "Ataque", "(Attack)", "0,01 s");
        addTimbreControl(envelopeFirstRow, 3, "Decaimento", "(Decay)", "0,10 s");
        envelopeControls[0] = envelopeFirstRow.getChildAt(0);
        envelopeControls[1] = envelopeFirstRow.getChildAt(1);

        envelopeSecondRow = new LinearLayout(context);
        envelopeSecondRow.setTag("envelope_second_row");
        envelopeSecondRow.setOrientation(LinearLayout.HORIZONTAL);
        envelopeSecondRow.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams secondParams = moduleControlsParams();
        secondParams.topMargin = AppUi.dp(context, 4);
        module.addView(envelopeSecondRow, secondParams);
        addTimbreControl(envelopeSecondRow, 4, "Sustentação", "(Sustain)", "100%");
        addTimbreControl(envelopeSecondRow, 5, "Liberação", "(Release)", "0,10 s");
        envelopeControls[2] = envelopeSecondRow.getChildAt(0);
        envelopeControls[3] = envelopeSecondRow.getChildAt(1);
        return module;
    }

    private LinearLayout createActiveModule(String titleText) {
        LinearLayout module = new LinearLayout(context);
        module.setOrientation(LinearLayout.VERTICAL);
        module.setPadding(AppUi.dp(context, 12), AppUi.dp(context, 12),
                AppUi.dp(context, 12), AppUi.dp(context, 12));
        module.setBackground(AppUi.rounded(context, AppUi.PANEL, VisualTheme.RADIUS_CARD, AppUi.BORDER));
        TextView title = new TextView(context);
        title.setText(titleText);
        title.setTextColor(0xFFB79CFF);
        title.setTextSize(10);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setLetterSpacing(0.04f);
        module.addView(title);
        return module;
    }

    private LinearLayout.LayoutParams moduleControlsParams() {
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.topMargin = AppUi.dp(context, 10);
        return params;
    }

    private void addTimbreControl(LinearLayout parent, int index, String pt, String en, String initial) {
        LinearLayout column = createSampleControl(pt, en);
        VerticalSliderView knob = new VerticalSliderView(context);
        TextView value = sampleValue(initial);
        timbreSliders[index] = knob;
        timbreValues[index] = value;
        column.addView(knob, centeredSliderParams());
        column.addView(value, sampleValueParams());
        parent.addView(column, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        knob.setListener((view, normalized, tracking) -> {
            switch (index) {
                case 0: timbreParams[0] = TimbreParameterScale.fromNormalizedLog(normalized, 20f, 20000f); break;
                case 1: timbreParams[1] = TimbreParameterScale.fromNormalizedLinear(normalized, 0f, 100f); break;
                case 2:
                case 3:
                case 5: timbreParams[index] = TimbreParameterScale.fromNormalizedLog(normalized, 0.001f, 10f); break;
                case 4: timbreParams[4] = TimbreParameterScale.fromNormalizedLinear(normalized, 0f, 100f); break;
            }
            updateTimbreLabels();
            dispatchFilterAdsr(tracking);
        });
    }

    private void setFilterAdsr(float cutoff, float resonance, float attack,
            float decay, float sustain, float release) {
        timbreParams[0] = TimbreFilterAdsrSettingsStore.clamp(cutoff, 20f, 20000f);
        timbreParams[1] = TimbreFilterAdsrSettingsStore.clamp(resonance, 0f, 100f);
        timbreParams[2] = TimbreFilterAdsrSettingsStore.clamp(attack, 0.001f, 10f);
        timbreParams[3] = TimbreFilterAdsrSettingsStore.clamp(decay, 0.001f, 10f);
        timbreParams[4] = TimbreFilterAdsrSettingsStore.clamp(sustain, 0f, 100f);
        timbreParams[5] = TimbreFilterAdsrSettingsStore.clamp(release, 0.001f, 10f);
        timbreSliders[0].setValue(TimbreParameterScale.toNormalizedLog(timbreParams[0], 20f, 20000f));
        timbreSliders[1].setValue(TimbreParameterScale.toNormalizedLinear(timbreParams[1], 0f, 100f));
        timbreSliders[2].setValue(TimbreParameterScale.toNormalizedLog(timbreParams[2], 0.001f, 10f));
        timbreSliders[3].setValue(TimbreParameterScale.toNormalizedLog(timbreParams[3], 0.001f, 10f));
        timbreSliders[4].setValue(TimbreParameterScale.toNormalizedLinear(timbreParams[4], 0f, 100f));
        timbreSliders[5].setValue(TimbreParameterScale.toNormalizedLog(timbreParams[5], 0.001f, 10f));
        updateTimbreLabels();
    }

    private void updateTimbreLabels() {
        timbreValues[0].setText(TimbreValueFormatter.cutoff(timbreParams[0], Locale.getDefault()));
        timbreValues[1].setText(TimbreValueFormatter.percent(timbreParams[1], Locale.getDefault()));
        timbreValues[2].setText(TimbreValueFormatter.seconds(timbreParams[2], Locale.getDefault()));
        timbreValues[3].setText(TimbreValueFormatter.seconds(timbreParams[3], Locale.getDefault()));
        timbreValues[4].setText(TimbreValueFormatter.percent(timbreParams[4], Locale.getDefault()));
        timbreValues[5].setText(TimbreValueFormatter.seconds(timbreParams[5], Locale.getDefault()));
    }

    private void dispatchFilterAdsr(boolean tracking) {
        if (listener != null) listener.onFilterAdsrChanged(activeChannel,
                timbreParams[0], timbreParams[1], timbreParams[2], timbreParams[3],
                timbreParams[4], timbreParams[5], tracking);
    }

    private View createLfoModule() {
        LinearLayout module = createActiveModule(MODULE_TITLES[3]);
        LinearLayout controls = new LinearLayout(context);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);
        module.addView(controls, moduleControlsParams());
        addLfoControl(controls, true);
        addLfoControl(controls, false);

        TextView hint = new TextView(context);
        hint.setText(context.getString(R.string.vibrato_channel_hint));
        hint.setTextColor(AppUi.MUTED);
        hint.setTextSize(10);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hintParams.topMargin = AppUi.dp(context, 8);
        module.addView(hint, hintParams);
        return module;
    }

    private void addLfoControl(LinearLayout parent, boolean rate) {
        LinearLayout column = createSampleControl(
                rate ? "Velocidade" : "Profundidade",
                rate ? "(Rate)" : "(Depth · Pitch)");
        VerticalSliderView knob = new VerticalSliderView(context);
        TextView value = sampleValue(rate ? "8.2 Hz" : "0 cents");
        column.addView(knob, centeredSliderParams());
        column.addView(value, sampleValueParams());
        parent.addView(column, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        if (rate) {
            lfoRateSlider = knob;
            lfoRateValue = value;
            knob.setListener((view, normalized, tracking) -> {
                lfoRateHz = TimbreParameterScale.fromNormalizedLog(normalized, 0.1f, 20f);
                updateLfoLabels();
                dispatchLfo(tracking);
            });
        } else {
            lfoDepthSlider = knob;
            lfoDepthValue = value;
            knob.setListener((view, normalized, tracking) -> {
                lfoDepthCents = TimbreParameterScale.fromNormalizedLinear(normalized, 0f, 100f);
                updateLfoLabels();
                dispatchLfo(tracking);
            });
        }
    }

    private void setLfo(float rateHz, float depthCents) {
        lfoRateHz = Math.max(0.1f, Math.min(20f, rateHz));
        lfoDepthCents = Math.max(0f, Math.min(100f, depthCents));
        lfoRateSlider.setValue(TimbreParameterScale.toNormalizedLog(lfoRateHz, 0.1f, 20f));
        lfoDepthSlider.setValue(TimbreParameterScale.toNormalizedLinear(lfoDepthCents, 0f, 100f));
        updateLfoLabels();
    }

    private void updateLfoLabels() {
        lfoRateValue.setText(TimbreValueFormatter.lfoRate(lfoRateHz, Locale.getDefault()));
        lfoDepthValue.setText(TimbreValueFormatter.cents(lfoDepthCents, Locale.getDefault()));
        lfoRateSlider.setContentDescription("Velocidade do LFO: " + lfoRateValue.getText());
        lfoDepthSlider.setContentDescription("Profundidade do vibrato: " + lfoDepthValue.getText());
    }

    private void dispatchLfo(boolean tracking) {
        if (listener != null) listener.onLfoChanged(activeChannel, lfoRateHz, lfoDepthCents, tracking);
    }

    public void setChannel(int channel, String instrument, boolean hasSoundFont,
            int coarseSemitones, int fineCents) {
        int safeChannel = Math.max(0, Math.min(15, channel));
        channelLabel.setText(String.format(Locale.ROOT, "CANAL %02d", safeChannel + 1));
        instrumentLabel.setText(instrument == null || instrument.trim().isEmpty()
                ? "Nenhum instrumento selecionado" : instrument);
        instrumentLabel.setTextColor(hasSoundFont ? AppUi.TEXT : AppUi.MUTED);
        activeChannel = safeChannel;
        setTuning(coarseSemitones, fineCents);
        setFilterAdsr(
                TimbreFilterAdsrSettingsStore.load(context, safeChannel, "cutoff", TimbreFilterAdsrSettingsStore.DEFAULT_CUTOFF_HZ),
                TimbreFilterAdsrSettingsStore.load(context, safeChannel, "resonance", TimbreFilterAdsrSettingsStore.DEFAULT_RESONANCE),
                TimbreFilterAdsrSettingsStore.load(context, safeChannel, "attack", TimbreFilterAdsrSettingsStore.DEFAULT_ATTACK_SECONDS),
                TimbreFilterAdsrSettingsStore.load(context, safeChannel, "decay", TimbreFilterAdsrSettingsStore.DEFAULT_DECAY_SECONDS),
                TimbreFilterAdsrSettingsStore.load(context, safeChannel, "sustain", TimbreFilterAdsrSettingsStore.DEFAULT_SUSTAIN_PERCENT),
                TimbreFilterAdsrSettingsStore.load(context, safeChannel, "release", TimbreFilterAdsrSettingsStore.DEFAULT_RELEASE_SECONDS));
        setLfo(TimbreLfoSettingsStore.loadRate(context, safeChannel),
                TimbreLfoSettingsStore.loadDepth(context, safeChannel));
        cs80Panel.setChannel(safeChannel, Cs80TimbreSettingsStore.load(context, safeChannel));
    }

    private void setTuning(int coarse, int fine) {
        coarseSemitones = SampleTuningSettingsStore.clampCoarse(coarse);
        fineCents = SampleTuningSettingsStore.clampFine(fine);
        transposeSlider.setValue((coarseSemitones + 24) / 48f);
        fineTuneSlider.setValue((fineCents + 100) / 200f);
        updateTuningLabels();
    }

    private void updateTuningLabels() {
        transposeValue.setText(TimbreValueFormatter.signedSemitones(coarseSemitones, Locale.getDefault()));
        fineTuneValue.setText(TimbreValueFormatter.signedCents(fineCents, Locale.getDefault()));
        transposeSlider.setContentDescription("Transposição: " + coarseSemitones + " semitons");
        fineTuneSlider.setContentDescription("Afinação fina: " + fineCents + " cents");
    }

    private void dispatchTuning(boolean tracking) {
        if (listener != null) {
            listener.onSampleTuningChanged(activeChannel, coarseSemitones, fineCents, tracking);
        }
    }

    public void onConfigurationChanged(Configuration configuration) {
        moduleGridController.update(configuration);
        configureEnvelopeLayout(configuration.orientation == Configuration.ORIENTATION_LANDSCAPE);
    }

    private void configureEnvelopeLayout(boolean landscape) {
        if (envelopeFirstRow == null || envelopeSecondRow == null) return;
        envelopeFirstRow.removeAllViews();
        envelopeSecondRow.removeAllViews();
        for (int i = 0; i < envelopeControls.length; i++) {
            LinearLayout target = landscape || i < 2 ? envelopeFirstRow : envelopeSecondRow;
            target.addView(envelopeControls[i], new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        envelopeSecondRow.setVisibility(landscape ? View.GONE : View.VISIBLE);
        envelopeFirstRow.requestLayout();
        envelopeSecondRow.requestLayout();
    }
}
