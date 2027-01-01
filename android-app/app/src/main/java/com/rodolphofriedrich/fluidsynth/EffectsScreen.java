package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/** Interface global de Reverb e Chorus; não acessa o motor nativo. */
public final class EffectsScreen {
    public static final int REVERB = EffectsTabPolicy.REVERB;
    public static final int CHORUS = EffectsTabPolicy.CHORUS;

    public interface Listener {
        void onMidiPageSelected();
        void onEffectActive(int effect, boolean active);
        void onParamChanged(int effect, int param, float value);
        void onPresetApplied(int effect);
    }

    private static final String[] NAMES = {"REVERB", "CHORUS"};
    private static final EffectParameterSpec[][] SPECS = EffectParameterSpec.createAll();

    public final ScrollView scrollView;
    private final Context context;
    private final LinearLayout root;
    private final EffectsParameterState parameterState = new EffectsParameterState(SPECS);
    private final VerticalSliderView[][] faders = new VerticalSliderView[2][4];
    private final TextView[][] labels = new TextView[2][4];
    private final Switch[] active = new Switch[2];
    private final View[] pages = new View[2];
    private final Button[] tabs = new Button[4];
    private View channelEditorPage;
    private final ChannelMidiEffectsPage midiPage;
    private final Button[] resetButtons = new Button[2];
    private final TextView[] effectStateLabels = new TextView[2];
    private final Button[][] presetButtons = new Button[2][];
    private final GridLayout[] parameterGrids = new GridLayout[2];
    private final View[][] parameterCells = new View[2][4];
    private Listener listener;
    private boolean silent;

    public EffectsScreen(Context context) {
        this.context = context;
        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AppUi.dp(context, 16), AppUi.dp(context, 16), AppUi.dp(context, 16), AppUi.dp(context, 36));
        root.setBackgroundColor(AppUi.BG);

        LinearLayout header = AppUi.flatSection(context, root);
        TextView title = AppUi.sectionLabel(context, "PROCESSAMENTO DE ÁUDIO");
        title.setTextColor(VisualTheme.EFFECTS);
        header.addView(title);
        TextView hint = new TextView(context);
        hint.setText(context.getString(R.string.global_effects_hint));
        hint.setTextColor(AppUi.MUTED);
        hint.setTextSize(12);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hintParams.topMargin = AppUi.dp(context, 4);
        header.addView(hint, hintParams);

        LinearLayout tabRow = new LinearLayout(context);
        tabRow.setGravity(Gravity.CENTER);
        tabRow.setPadding(AppUi.dp(context, 3), AppUi.dp(context, 3), AppUi.dp(context, 3), AppUi.dp(context, 3));
        tabRow.setBackground(AppUi.rounded(context, AppUi.CONTROL, 22, 0));
        LinearLayout.LayoutParams tabRowParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tabRowParams.topMargin = AppUi.dp(context, 12);
        header.addView(tabRow, tabRowParams);
        for (int i = 0; i < EffectsTabPolicy.TAB_COUNT; i++) {
            final int effect = i;
            Button tab = new Button(context);
            tab.setText(i == EffectsTabPolicy.REVERB ? "REVERB"
                    : i == EffectsTabPolicy.CHORUS ? "CHORUS"
                    : i == EffectsTabPolicy.MIDI ? "MIDI" : "EDIÇÃO\nDE TIMBRE");
            tab.setAllCaps(false);
            tab.setTextSize(10);
            tab.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            tab.setMinHeight(0);
            tab.setMinimumHeight(0);
            tab.setPadding(AppUi.dp(context, 3), AppUi.dp(context, 8), AppUi.dp(context, 3), AppUi.dp(context, 8));
            tab.setGravity(Gravity.CENTER);
            tab.setElevation(0);
            // Reserva um pouco mais de largura para "EDIÇÃO DE TIMBRE",
            // evitando cortar o rótulo em telas estreitas.
            float tabWeight = i == 3 ? 1.45f : 1f;
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, AppUi.dp(context, 46), tabWeight);
            params.setMargins(AppUi.dp(context, 1), 0, AppUi.dp(context, 1), 0);
            tabRow.addView(tab, params);
            tabs[i] = tab;
            tab.setOnClickListener(v -> selectTab(effect));
        }

        for (int i = 0; i < 2; i++) buildPage(root, i);
        midiPage = new ChannelMidiEffectsPage(context);
        root.addView(midiPage.view());
        midiPage.view().setVisibility(View.GONE);
        scrollView = new ScrollView(context);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        scrollView.setPadding(0, 0, 0, AppUi.dp(context, 88));
        scrollView.addView(root);
        selectTab(REVERB);
    }

    /** Insere os controles de edição por canal no painel global retrátil. */
    public void addChannelEditor(View editor) {
        if (editor == null || editor.getParent() != null) return;
        channelEditorPage = editor;
        root.addView(editor);
        channelEditorPage.setVisibility(View.GONE);
    }

    /** Retira o editor de timbre para incorporá-lo à tela principal do mixer. */
    public View detachChannelEditorPage() {
        if (channelEditorPage == null) return null;
        View editor = channelEditorPage;
        if (editor.getParent() instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) editor.getParent()).removeView(editor);
        }
        channelEditorPage = null;
        if (tabs.length > 3 && tabs[3] != null) tabs[3].setVisibility(View.GONE);
        return editor;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setMidiListener(ChannelMidiEffectsPage.Listener listener) { midiPage.setListener(listener); }

    public void setMidiChannel(int channel, int[] values) { midiPage.setChannel(channel, values); }

    public void releaseMidiSustain() { midiPage.releaseSustain(); }

    public float[] values(int effect) {
        return parameterState.values(effect);
    }

    public void setParam(int effect, int param, float value) {
        checkParameter(effect, param);
        EffectParameterSpec spec = SPECS[effect][param];
        float safe = parameterState.setValue(effect, param, value);
        faders[effect][param].setValue(spec.norm(safe));
        labels[effect][param].setText(spec.format(safe));
        updateFaderAccessibility(effect, param, safe);
        updatePresetButtons(effect);
        updateResetButton(effect);
        updateEffectStateLabel(effect);
    }

    public void setActive(int effect, boolean enabled) {
        checkEffect(effect);
        silent = true;
        active[effect].setChecked(enabled);
        silent = false;
        for (VerticalSliderView fader : faders[effect]) fader.setEnabled(enabled);
    }

    private static void checkEffect(int effect) {
        if (effect < 0 || effect >= SPECS.length) {
            throw new IllegalArgumentException("Efeito inválido: " + effect);
        }
    }

    private static void checkParameter(int effect, int param) {
        checkEffect(effect);
        if (param < 0 || param >= SPECS[effect].length) {
            throw new IllegalArgumentException("Parâmetro inválido: " + param);
        }
    }

    public void onConfigurationChanged(Configuration configuration) {
        boolean landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE;
        for (int effect = 0; effect < parameterGrids.length; effect++) {
            final int index = effect;
            parameterGrids[effect].post(() -> reflowParameterGrid(index, landscape));
        }
    }

    private void reflowParameterGrid(int effect, boolean landscape) {
        GridLayout grid = parameterGrids[effect];
        if (grid == null) return;
        float density = context.getResources().getDisplayMetrics().density;
        int availableWidthDp = Math.round(grid.getWidth() / density);
        // Quatro colunas só quando cada fader e seu rótulo têm espaço real para respirar.
        int columns = EffectsGridLayoutPolicy.columnCount(landscape, availableWidthDp);
        if (grid.getColumnCount() == columns) return;
        grid.setColumnCount(columns);
        for (int param = 0; param < 4; param++) {
            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(param / columns, 1f),
                    GridLayout.spec(param % columns, 1f));
            params.width = 0;
            parameterCells[effect][param].setLayoutParams(params);
        }
        grid.requestLayout();
    }

    private void buildPage(LinearLayout root, int effect) {
        LinearLayout page = AppUi.flatSection(context, root);
        pages[effect] = page;

        TextView pageTitle = new TextView(context);
        pageTitle.setText(effect == REVERB ? "Ambiência e espaço" : "Espessura e movimento");
        AppUi.styleHeading(pageTitle);
        pageTitle.setTextSize(17);
        page.addView(pageTitle);

        LinearLayout activeRow = new LinearLayout(context);
        activeRow.setGravity(Gravity.CENTER_VERTICAL);
        activeRow.setBackgroundColor(Color.TRANSPARENT);
        activeRow.setPadding(0, AppUi.dp(context, 8), 0, AppUi.dp(context, 8));
        // A altura acompanha as linhas de texto e respeita fontes ampliadas.
        // O mínimo mantém a área de toque confortável sem cortar a descrição.
        activeRow.setMinimumHeight(AppUi.dp(context, 64));
        LinearLayout.LayoutParams activeParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        activeParams.topMargin = AppUi.dp(context, 12);
        page.addView(activeRow, activeParams);

        LinearLayout activeText = new LinearLayout(context);
        activeText.setOrientation(LinearLayout.VERTICAL);
        TextView activeLabel = new TextView(context);
        activeLabel.setText(effect == REVERB ? "Reverb ativo" : "Chorus ativo");
        activeLabel.setTextColor(AppUi.TEXT);
        activeLabel.setTextSize(14);
        activeLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        activeText.addView(activeLabel);
        TextView activeHint = new TextView(context);
        activeHint.setText(context.getString(R.string.applied_globally));
        activeHint.setTextColor(AppUi.MUTED);
        activeHint.setTextSize(10);
        activeText.addView(activeHint);
        activeRow.addView(activeText, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Switch toggle = new Switch(context);
        AppUi.tint(toggle, VisualTheme.EFFECTS);
        toggle.setChecked(true);
        toggle.setContentDescription("Ativar " + NAMES[effect]);
        activeRow.addView(toggle);
        active[effect] = toggle;
        toggle.setOnCheckedChangeListener((button, enabled) -> {
            for (VerticalSliderView fader : faders[effect]) if (fader != null) fader.setEnabled(enabled);
            if (!silent && listener != null) listener.onEffectActive(effect, enabled);
        });
        activeRow.setClickable(true);
        activeRow.setFocusable(true);
        activeRow.setOnClickListener(v -> toggle.setChecked(!toggle.isChecked()));

        TextView presetsTitle = AppUi.sectionLabel(context, "PREDEFINIÇÕES");
        LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        titleParams.topMargin = AppUi.dp(context, 18);
        page.addView(presetsTitle, titleParams);

        LinearLayout presetsRow = new LinearLayout(context);
        presetsRow.setGravity(Gravity.CENTER_VERTICAL);
        presetButtons[effect] = new Button[EffectPresetCatalog.count(effect)];
        for (int i = 0; i < EffectPresetCatalog.count(effect); i++) {
            final int preset = i;
            Button button = new Button(context);
            button.setText(context.getString(EffectPresetCatalog.labelResource(effect, i)));
            button.setTextSize(11);
            button.setAllCaps(false);
            button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            button.setMinHeight(0);
            button.setMinimumHeight(0);
            button.setPadding(AppUi.dp(context, 10), AppUi.dp(context, 4), AppUi.dp(context, 10), AppUi.dp(context, 4));
            button.setElevation(0);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, AppUi.dp(context, 44), 1f);
            params.setMargins(AppUi.dp(context, 3), AppUi.dp(context, 6), AppUi.dp(context, 3), AppUi.dp(context, 2));
            presetsRow.addView(button, params);
            presetButtons[effect][i] = button;
            button.setOnClickListener(v -> applyPreset(effect, preset));
        }
        page.addView(presetsRow);
        updatePresetButtons(effect);

        TextView effectState = new TextView(context);
        effectState.setTextColor(AppUi.MUTED);
        effectState.setTextSize(10);
        effectState.setPadding(AppUi.dp(context, 4), AppUi.dp(context, 2), AppUi.dp(context, 4), 0);
        effectState.setGravity(Gravity.CENTER_VERTICAL);
        effectStateLabels[effect] = effectState;
        page.addView(effectState, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, AppUi.dp(context, 22)));

        GridLayout grid = new GridLayout(context);
        grid.setColumnCount(2);
        parameterGrids[effect] = grid;
        LinearLayout.LayoutParams gridParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        gridParams.topMargin = AppUi.dp(context, 16);
        page.addView(grid, gridParams);
        grid.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> {
            boolean currentLandscape = context.getResources().getConfiguration().orientation
                    == Configuration.ORIENTATION_LANDSCAPE;
            reflowParameterGrid(effect, currentLandscape);
        });

        for (int param = 0; param < 4; param++) {
            final int parameter = param;
            EffectParameterSpec spec = SPECS[effect][param];
            LinearLayout cell = new LinearLayout(context);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER_HORIZONTAL);
            cell.setPadding(AppUi.dp(context, 4), AppUi.dp(context, 8), AppUi.dp(context, 4), AppUi.dp(context, 10));

            TextView name = new TextView(context);
            name.setText(spec.name);
            name.setTextColor(AppUi.MUTED);
            name.setTextSize(11);
            name.setGravity(Gravity.CENTER);
            cell.addView(name);

            VerticalSliderView fader = new VerticalSliderView(context);
            fader.setContentDescription(spec.name + ", " + spec.format(spec.def)
                    + ". Deslize para cima ou para baixo para ajustar.");
            fader.setValue(spec.norm(spec.def));
            fader.setListener((view, value, tracking) -> onFader(effect, parameter, value, tracking));
            LinearLayout.LayoutParams faderParams = new LinearLayout.LayoutParams(
                    AppUi.dp(context, 48), AppUi.dp(context, 104));
            faderParams.topMargin = AppUi.dp(context, 2);
            cell.addView(fader, faderParams);

            TextView value = new TextView(context);
            value.setText(spec.format(spec.def));
            AppUi.styleValue(value);
            value.setTextSize(12);
            value.setTextColor(AppUi.MUTED);
            value.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            valueParams.topMargin = AppUi.dp(context, 2);
            cell.addView(value, valueParams);

            parameterCells[effect][param] = cell;
            faders[effect][param] = fader;
            labels[effect][param] = value;
            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(param / 2, 1f),
                    GridLayout.spec(param % 2, 1f));
            params.width = 0;
            grid.addView(cell, params);
        }

        Button reset = new Button(context);
        reset.setText(R.string.effect_restore_default);
        reset.setAllCaps(false);
        reset.setTextSize(12);
        reset.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        reset.setTextColor(VisualTheme.EFFECTS);
        reset.setBackground(AppUi.ripple(context, AppUi.PANEL, 12, VisualTheme.EFFECTS));
        reset.setMinHeight(0);
        reset.setMinimumHeight(0);
        reset.setPadding(AppUi.dp(context, 14), AppUi.dp(context, 8), AppUi.dp(context, 14), AppUi.dp(context, 8));
        LinearLayout.LayoutParams resetParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, AppUi.dp(context, 48));
        resetParams.topMargin = AppUi.dp(context, 8);
        page.addView(reset, resetParams);
        reset.setOnClickListener(v -> restoreDefaults(effect));
        resetButtons[effect] = reset;
        updateResetButton(effect);
        updateEffectStateLabel(effect);
    }

    private void applyPreset(int effect, int preset) {
        float[] presetValues = EffectPresetCatalog.values(effect, preset);
        for (int param = 0; param < 4; param++) {
            setParam(effect, param, presetValues[param]);
        }
        parameterState.setSelectedPreset(effect, preset);
        updatePresetButtons(effect);
        updateEffectStateLabel(effect);
        notifyPresetApplied(effect);
    }

    private void restoreDefaults(int effect) {
        for (int param = 0; param < 4; param++) {
            setParam(effect, param, SPECS[effect][param].def);
        }
        parameterState.setSelectedPreset(effect, -1);
        updatePresetButtons(effect);
        updateEffectStateLabel(effect);
        notifyPresetApplied(effect);
    }

    private void notifyPresetApplied(int effect) {
        if (listener != null) listener.onPresetApplied(effect);
    }

    private void updateFaderAccessibility(int effect, int param, float value) {
        faders[effect][param].setContentDescription(SPECS[effect][param].name
                + ": " + SPECS[effect][param].format(value)
                + ". Deslize para cima ou para baixo para ajustar.");
    }

    private void onFader(int effect, int param, float normalized, boolean tracking) {
        float value = parameterState.setValue(effect, param,
                SPECS[effect][param].toValue(normalized));
        labels[effect][param].setText(SPECS[effect][param].format(value));
        updateFaderAccessibility(effect, param, value);
        updatePresetButtons(effect);
        updateResetButton(effect);
        updateEffectStateLabel(effect);
        // As APIs globais de efeitos não são realtime-safe: aplica ao soltar o fader.
        if (tracking) return;
        if (listener != null) listener.onParamChanged(effect, param, value);
    }

    private void updatePresetButtons(int effect) {
        Button[] buttons = presetButtons[effect];
        if (buttons == null) return;
        for (int i = 0; i < buttons.length; i++) {
            boolean selected = i == parameterState.selectedPreset(effect);
            buttons[i].setTextColor(selected ? VisualTheme.TEXT_PRIMARY : AppUi.TEXT);
            buttons[i].setBackground(AppUi.ripple(context,
                    selected ? VisualTheme.EFFECTS_SELECTED : VisualTheme.ACCENT_MUTED,
                    18, selected ? VisualTheme.EFFECTS : 0));
            buttons[i].setSelected(selected);
            buttons[i].setContentDescription(buttons[i].getText()
                    + (selected ? ", predefinição selecionada" : ""));
        }
    }

    private void updateEffectStateLabel(int effect) {
        TextView label = effectStateLabels[effect];
        if (label == null) return;

        int preset = parameterState.selectedPreset(effect);
        String presetName = preset >= 0 && presetButtons[effect] != null
                && preset < presetButtons[effect].length
                ? presetButtons[effect][preset].getText().toString() : null;
        String status = EffectsStateLabelFormatter.statusText(
                presetName, parameterState.isModified(effect));
        label.setText(status);
        label.setContentDescription(
                EffectsStateLabelFormatter.contentDescription(NAMES[effect], status));
    }

    private void updateResetButton(int effect) {
        Button button = resetButtons[effect];
        if (button == null) return;
        boolean changed = parameterState.isModified(effect);
        AppUi.setButtonEnabled(button, changed);
        button.setAlpha(changed ? 1f : .62f);
    }

    private void selectTab(int selected) {
        if (EffectsTabPolicy.shouldReleaseMidiSustain(selected)) midiPage.releaseSustain();
        for (int i = 0; i < pages.length; i++) {
            pages[i].setVisibility(EffectsTabPolicy.isEffectPageVisible(i, selected)
                    ? View.VISIBLE : View.GONE);
        }
        midiPage.view().setVisibility(EffectsTabPolicy.isMidiPageVisible(selected)
                ? View.VISIBLE : View.GONE);
        if (channelEditorPage != null) {
            channelEditorPage.setVisibility(EffectsTabPolicy.isChannelEditorVisible(selected)
                    ? View.VISIBLE : View.GONE);
        }
        for (int i = 0; i < tabs.length; i++) {
            boolean on = EffectsTabPolicy.isTabSelected(i, selected);
            tabs[i].setBackground(on
                    ? AppUi.ripple(context, VisualTheme.EFFECTS, 18, 0)
                    : AppUi.ripple(context, Color.TRANSPARENT, 18, 0));
            tabs[i].setTextColor(on ? VisualTheme.TEXT_PRIMARY : AppUi.MUTED);
            tabs[i].setSelected(on);
        }
        if (selected == 2 && listener != null) listener.onMidiPageSelected();
    }

}
