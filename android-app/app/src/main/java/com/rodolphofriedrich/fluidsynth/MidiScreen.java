package com.rodolphofriedrich.fluidsynth;

import android.app.Dialog;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.Window;
import android.view.WindowManager;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.ProgressBar;

/** Constrói a tela do mixer multicanal e mantém os 16 canais em dois bancos. */
public final class MidiScreen {
    public final ScrollView scrollView;
    public final ScrollView inspectorScrollView;
    public final LinearLayout topControls;
    public final TextView status, audioDiagnostics, midiActivity;
    public final Button[] trackButtons = new Button[16];
    public final Button[] trackMuteButtons = new Button[16];
    public final Button[] trackSoloButtons = new Button[16];
    public final ChannelVolumeSliderView[] trackVolumeSliders = new ChannelVolumeSliderView[16];
    public final TextView[] trackVolumeValues = new TextView[16];
    public final TextView[] trackInstrumentLabels = new TextView[16];
    public final Button selectInstrumentButton, settingsButton, trackEnableButton, soloButton;
    public final Button selectedPreviousButton, selectedNextButton;
    public final Button[] trackEditButtons = new Button[16];
    public final SeekBar masterVolumeSeekBar;
    public final KnobView masterVolumeKnob;
    public final TextView masterVolumeValue;
    public final TextView selectedChannelLabel, selectedInstrumentLabel;
    public final LinearLayout importProgressPanel;
    public final TextView importProgressText;
    public final ProgressBar importProgressBar;
    public final Button effectsToggleButton;
    public final Button panicButton;
    public final Button addChannelButton;
    public final Button routingButton;
    public final TextView hiddenChannelsLabel;
    public final Button bankOneButton;
    public final Button bankTwoButton;
    public final TextView bankStatusLabel;
    public final LinearLayout bankControls;
    public final LinearLayout addChannelRow;
    public final LinearLayout[] trackRows = new LinearLayout[16];
    public final View[] trackSelectionIndicators = new View[16];
    private final View[] trackActivityIndicators = new View[16];
    private final Runnable[] activityResetTasks = new Runnable[16];
    private final GridLayout trackGrid;
    private final HorizontalScrollView trackHorizontalScroll;
    private final Context context;
    private int activeBank;
    private int activeChannelCount;
    private int selectedChannel;
    private View selectedActivityIndicator;
    private View channelEditor;
    private View fxPanel;
    private View cs80Panel;

    public MidiScreen(Context c) {
        context = c;
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AppUi.dp(c, 8), AppUi.dp(c, 3),
                AppUi.dp(c, 8), AppUi.dp(c, 4));
        root.setBackgroundColor(AppUi.BG);

        topControls = new LinearLayout(c);
        topControls.setOrientation(LinearLayout.HORIZONTAL);
        topControls.setGravity(Gravity.CENTER_VERTICAL);
        topControls.setPadding(AppUi.dp(c, 4), AppUi.dp(c, 2),
                AppUi.dp(c, 4), AppUi.dp(c, 3));
        topControls.setBackground(AppUi.rounded(c, VisualTheme.SURFACE,
                VisualTheme.RADIUS_CARD, VisualTheme.BORDER));

        LinearLayout master = knobGroup(c, "MASTER");
        masterVolumeValue = value(c, "100%");
        masterVolumeValue.setGravity(Gravity.CENTER);
        masterVolumeValue.setTextColor(VisualTheme.TEXT_PRIMARY);
        masterVolumeValue.setTextSize(10);
        masterVolumeKnob = new KnobView(c, 46);
        masterVolumeKnob.setContentDescription(c.getString(R.string.master_volume_accessibility));
        master.addView(masterVolumeKnob, new LinearLayout.LayoutParams(
                AppUi.dp(c, 48), AppUi.dp(c, 48)));
        master.addView(masterVolumeValue, new LinearLayout.LayoutParams(-1, AppUi.dp(c, 16)));
        topControls.addView(master, new LinearLayout.LayoutParams(AppUi.dp(c, 58), -2));

        LinearLayout selectedChannel = new LinearLayout(c);
        selectedChannel.setOrientation(LinearLayout.VERTICAL);
        selectedChannel.setGravity(Gravity.CENTER_VERTICAL);
        selectedChannel.setPadding(AppUi.dp(c, 8), AppUi.dp(c, 4),
                AppUi.dp(c, 8), AppUi.dp(c, 4));
        selectedChannel.setBackground(AppUi.rounded(c, VisualTheme.SELECTED_SURFACE,
                VisualTheme.RADIUS_CONTROL, VisualTheme.ACCENT));
        LinearLayout selectedChannelHeading = new LinearLayout(c);
        selectedChannelHeading.setOrientation(LinearLayout.HORIZONTAL);
        selectedChannelHeading.setGravity(Gravity.CENTER_VERTICAL);
        View selectedLed = new View(c);
        selectedLed.setBackground(AppUi.rounded(c, Color.rgb(42, 54, 70), 8, 0));
        selectedActivityIndicator = selectedLed;
        selectedChannelHeading.addView(selectedLed, new LinearLayout.LayoutParams(
                AppUi.dp(c, 7), AppUi.dp(c, 7)));
        selectedChannelLabel = new TextView(c);
        selectedChannelLabel.setText(c.getString(R.string.channel_label_format, 1));
        selectedChannelLabel.setTextColor(VisualTheme.ACCENT);
        selectedChannelLabel.setTextSize(11);
        selectedChannelLabel.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        selectedChannelHeading.addView(selectedChannelLabel,
                new LinearLayout.LayoutParams(0, AppUi.dp(c, 20), 1f));
        selectedPreviousButton = smallButton(c, "‹");
        selectedPreviousButton.setTextSize(17);
        selectedNextButton = smallButton(c, "›");
        selectedNextButton.setTextSize(17);
        selectedChannelHeading.addView(selectedPreviousButton,
                new LinearLayout.LayoutParams(AppUi.dp(c, 28), AppUi.dp(c, 24)));
        selectedChannelHeading.addView(selectedNextButton,
                new LinearLayout.LayoutParams(AppUi.dp(c, 28), AppUi.dp(c, 24)));
        selectedChannel.addView(selectedChannelHeading,
                new LinearLayout.LayoutParams(-1, AppUi.dp(c, 20)));
        selectedInstrumentLabel = new TextView(c);
        selectedInstrumentLabel.setText(c.getString(R.string.soundfont_missing));
        selectedInstrumentLabel.setTextColor(VisualTheme.TEXT_PRIMARY);
        selectedInstrumentLabel.setTextSize(11);
        selectedInstrumentLabel.setMaxLines(2);
        selectedInstrumentLabel.setIncludeFontPadding(false);
        selectedInstrumentLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);
        selectedChannel.addView(selectedInstrumentLabel,
                new LinearLayout.LayoutParams(-1, AppUi.dp(c, 32)));
        LinearLayout.LayoutParams selectedParams =
                new LinearLayout.LayoutParams(0, AppUi.dp(c, 60), 1f);
        selectedParams.setMargins(AppUi.dp(c, 5), 0, AppUi.dp(c, 5), 0);
        topControls.addView(selectedChannel, selectedParams);

        selectInstrumentButton = smallButton(c, "SF2 · Biblioteca");
        selectInstrumentButton.setTextSize(12);
        selectInstrumentButton.setContentDescription("Abrir biblioteca SF2 e trocar instrumento do canal selecionado");
        settingsButton = smallButton(c, "⚙");
        settingsButton.setTextSize(18);
        settingsButton.setContentDescription("Abrir configurações globais");
        LinearLayout.LayoutParams settingsParams = new LinearLayout.LayoutParams(
                AppUi.dp(c, 46), AppUi.dp(c, 40));
        settingsParams.leftMargin = AppUi.dp(c, 3);
        topControls.addView(settingsButton, settingsParams);

        masterVolumeSeekBar = slider(c, 100, 100,
                c.getString(R.string.master_volume_accessibility));
        masterVolumeSeekBar.setVisibility(View.GONE);
        effectsToggleButton = smallButton(c, "FX");
        effectsToggleButton.setTextSize(11);
        effectsToggleButton.setContentDescription(c.getString(R.string.effects_panel_open));
        effectsToggleButton.setVisibility(View.GONE);

        panicButton = smallButton(c, "PANIC");
        panicButton.setTextSize(9);
        panicButton.setTextColor(VisualTheme.MUTE);
        panicButton.setBackground(AppUi.ripple(c, VisualTheme.CONTROL,
                VisualTheme.RADIUS_CONTROL, Color.rgb(224, 90, 101)));
        panicButton.setContentDescription(
                "Panic MIDI: interromper todas as notas e liberar sustain");
        LinearLayout.LayoutParams panicParams =
                new LinearLayout.LayoutParams(AppUi.dp(c, 58), AppUi.dp(c, 42));
        panicParams.leftMargin = AppUi.dp(c, 4);
        topControls.addView(panicButton, panicParams);

        status = new TextView(c);
        audioDiagnostics = new TextView(c);
        midiActivity = new TextView(c);
        status.setVisibility(View.GONE);
        audioDiagnostics.setVisibility(View.GONE);
        midiActivity.setVisibility(View.GONE);

        LinearLayout panel = AppUi.flatSection(c, root);
        panel.setBackgroundColor(AppUi.BG);
        panel.setElevation(0f);
        panel.setPadding(0, 0, 0, 0);
        LinearLayout bankRow = new LinearLayout(c);
        bankControls = bankRow;
        bankRow.setOrientation(LinearLayout.HORIZONTAL);
        bankRow.setGravity(Gravity.CENTER_VERTICAL);
        bankRow.setPadding(AppUi.dp(c, 12), AppUi.dp(c, 1), AppUi.dp(c, 12), AppUi.dp(c, 3));

        bankOneButton = smallButton(c, "1–8");
        bankTwoButton = smallButton(c, "9–16");
        bankOneButton.setTextSize(10);
        bankTwoButton.setTextSize(10);
        bankRow.addView(bankOneButton, new LinearLayout.LayoutParams(
                0, AppUi.dp(c, 28), 1f));
        LinearLayout.LayoutParams bankTwoParams =
                new LinearLayout.LayoutParams(0, AppUi.dp(c, 28), 1f);
        bankTwoParams.leftMargin = AppUi.dp(c, 5);
        bankRow.addView(bankTwoButton, bankTwoParams);
        bankStatusLabel = new TextView(c);
        bankStatusLabel.setText("0/16 ativos");
        bankStatusLabel.setTextColor(VisualTheme.ACCENT_WARM);
        bankStatusLabel.setTextSize(9);
        bankStatusLabel.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        bankStatusLabel.setSingleLine(true);
        bankStatusLabel.setPadding(AppUi.dp(c, 6), 0, 0, 0);
        bankRow.addView(bankStatusLabel, new LinearLayout.LayoutParams(
                AppUi.dp(c, 82), AppUi.dp(c, 28)));
        panel.addView(bankRow);

        trackGrid = new GridLayout(c);
        trackGrid.setUseDefaultMargins(false);
        trackHorizontalScroll = new HorizontalScrollView(c);
        trackHorizontalScroll.setHorizontalScrollBarEnabled(true);
        trackHorizontalScroll.setFillViewport(true);
        trackHorizontalScroll.setClipToPadding(false);
        trackHorizontalScroll.addView(trackGrid, new HorizontalScrollView.LayoutParams(
                HorizontalScrollView.LayoutParams.MATCH_PARENT,
                HorizontalScrollView.LayoutParams.WRAP_CONTENT));
        panel.addView(trackHorizontalScroll);
        for (int i = 0; i < 16; i++) {
            final int channel = i;
            LinearLayout card = new LinearLayout(c);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setPadding(AppUi.dp(c, 4), AppUi.dp(c, 5),
                    AppUi.dp(c, 4), AppUi.dp(c, 5));
            card.setBackground(AppUi.rounded(c, VisualTheme.SURFACE,
                    VisualTheme.RADIUS_CONTROL, VisualTheme.BORDER));

            LinearLayout header = new LinearLayout(c);
            header.setGravity(Gravity.CENTER);
            header.setOrientation(LinearLayout.HORIZONTAL);
            Button ch = smallButton(c, String.format(java.util.Locale.ROOT, "CH %02d", i + 1));
            ch.setTextSize(10);
            ch.setTextColor(VisualTheme.TEXT_PRIMARY);
            ch.setGravity(Gravity.CENTER);
            ch.setContentDescription(c.getString(R.string.track_accessibility, i + 1));
            View activityLed = new View(c);
            activityLed.setBackground(AppUi.rounded(c, Color.rgb(42, 54, 70), 8, 0));
            LinearLayout.LayoutParams ledParams =
                    new LinearLayout.LayoutParams(AppUi.dp(c, 7), AppUi.dp(c, 7));
            ledParams.rightMargin = AppUi.dp(c, 4);
            header.addView(activityLed, ledParams);
            header.addView(ch, new LinearLayout.LayoutParams(0, AppUi.dp(c, 28), 1f));
            card.addView(header);
            trackButtons[i] = ch;
            trackActivityIndicators[i] = activityLed;

            TextView instrument = new TextView(c);
            instrument.setText(c.getString(R.string.track_empty_state));
            instrument.setTextColor(VisualTheme.TEXT_SECONDARY);
            instrument.setTextSize(10);
            instrument.setMaxLines(1);
            instrument.setMinLines(1);
            instrument.setIncludeFontPadding(false);
            instrument.setEllipsize(android.text.TextUtils.TruncateAt.END);
            instrument.setGravity(Gravity.CENTER);
            instrument.setPadding(AppUi.dp(c, 2), AppUi.dp(c, 3),
                    AppUi.dp(c, 2), AppUi.dp(c, 3));
            card.addView(instrument, new LinearLayout.LayoutParams(
                    -1, AppUi.dp(c, 20)));
            trackInstrumentLabels[i] = instrument;

            LinearLayout actions = new LinearLayout(c);
            actions.setGravity(Gravity.CENTER);
            Button mute = smallButton(c, "M");
            Button solo = smallButton(c, "S");
            mute.setTextSize(11);
            solo.setTextSize(11);
            mute.setContentDescription(c.getString(R.string.channel_toggle_accessibility, i + 1));
            solo.setContentDescription(c.getString(R.string.solo_accessibility, i + 1));
            LinearLayout.LayoutParams actionParams =
                    new LinearLayout.LayoutParams(AppUi.dp(c, 58), AppUi.dp(c, 30));
            actionParams.setMargins(AppUi.dp(c, 2), 0, AppUi.dp(c, 2), 0);
            actions.addView(mute, actionParams);
            LinearLayout.LayoutParams soloParams = new LinearLayout.LayoutParams(AppUi.dp(c, 58), AppUi.dp(c, 30));
            actions.addView(solo, soloParams);
            card.addView(actions);
            trackMuteButtons[i] = mute;
            trackSoloButtons[i] = solo;

            ChannelVolumeSliderView fader = new ChannelVolumeSliderView(c);
            fader.setContentDescription(c.getString(
                    R.string.channel_volume_accessibility, i + 1));
            LinearLayout.LayoutParams faderParams =
                    new LinearLayout.LayoutParams(AppUi.dp(c, 36), AppUi.dp(c, 96));
            faderParams.gravity = Gravity.CENTER_HORIZONTAL;
            faderParams.topMargin = AppUi.dp(c, 5);
            card.addView(fader, faderParams);
            trackVolumeSliders[i] = fader;

            TextView volume = value(c, "100%");
            volume.setTextColor(VisualTheme.TEXT_SECONDARY);
            volume.setTextSize(9);
            volume.setGravity(Gravity.CENTER);
            volume.setVisibility(View.GONE);
            card.addView(volume, new LinearLayout.LayoutParams(
                    -1, AppUi.dp(c, 16)));
            trackVolumeValues[i] = volume;

            Button edit = smallButton(c, "Controles");
            edit.setTextSize(10);
            edit.setContentDescription("Abrir controles de timbre, FX e CS-80 do canal " + (i + 1));
            LinearLayout.LayoutParams editParams =
                    new LinearLayout.LayoutParams(-1, AppUi.dp(c, 32));
            editParams.topMargin = AppUi.dp(c, 2);
            card.addView(edit, editParams);
            trackEditButtons[i] = edit;

            LinearLayout rowFrame = new LinearLayout(c);
            rowFrame.setOrientation(LinearLayout.HORIZONTAL);
            rowFrame.setGravity(Gravity.CENTER_VERTICAL);
            View selectionIndicator = new View(c);
            selectionIndicator.setBackgroundColor(VisualTheme.ACCENT);
            selectionIndicator.setVisibility(View.GONE);
            rowFrame.addView(selectionIndicator, new LinearLayout.LayoutParams(
                    AppUi.dp(c, 3), -1));
            rowFrame.addView(card, new LinearLayout.LayoutParams(0, -2, 1f));
            trackRows[i] = rowFrame;
            trackSelectionIndicators[i] = selectionIndicator;
            trackGrid.addView(rowFrame);
        }

        addChannelRow = new LinearLayout(c);
        addChannelRow.setOrientation(LinearLayout.HORIZONTAL);
        addChannelRow.setGravity(Gravity.CENTER_VERTICAL);
        addChannelButton = smallButton(c, c.getString(R.string.add_channel_button));
        addChannelButton.setTextColor(VisualTheme.ACCENT);
        addChannelRow.addView(addChannelButton,
                new LinearLayout.LayoutParams(0, AppUi.dp(c, 34), 1f));
        routingButton = smallButton(c, c.getString(R.string.midi_routing_button));
        addChannelRow.addView(routingButton,
                new LinearLayout.LayoutParams(0, AppUi.dp(c, 34), 1f));
        hiddenChannelsLabel = new TextView(c);
        hiddenChannelsLabel.setTextColor(VisualTheme.TEXT_SECONDARY);
        hiddenChannelsLabel.setTextSize(9);
        hiddenChannelsLabel.setGravity(Gravity.CENTER);
        addChannelRow.addView(hiddenChannelsLabel,
                new LinearLayout.LayoutParams(AppUi.dp(c, 58), AppUi.dp(c, 40)));
        panel.addView(addChannelRow);

        importProgressPanel = AppUi.flatSection(c, root);
        importProgressPanel.setVisibility(View.GONE);
        importProgressPanel.addView(AppUi.sectionLabel(c,
                c.getString(R.string.import_progress_title)));
        importProgressText = new TextView(c);
        importProgressText.setTextColor(VisualTheme.TEXT_SECONDARY);
        importProgressText.setTextSize(12);
        importProgressPanel.addView(importProgressText);
        importProgressBar = new ProgressBar(c, null,
                android.R.attr.progressBarStyleHorizontal);
        importProgressBar.setMax(1000);
        importProgressPanel.addView(importProgressBar,
                new LinearLayout.LayoutParams(-1, AppUi.dp(c, 8)));

        trackEnableButton = smallButton(c, "Mute");
        soloButton = smallButton(c, "Solo");
        trackEnableButton.setVisibility(View.GONE);
        soloButton.setVisibility(View.GONE);

        scrollView = new ScrollView(c);
        scrollView.setFillViewport(true);
        scrollView.setClipToPadding(false);
        scrollView.addView(root);
        inspectorScrollView = new ScrollView(c);
        inspectorScrollView.setFillViewport(false);
        inspectorScrollView.setClipToPadding(false);
        inspectorScrollView.setBackgroundColor(AppUi.BG);
        updateTrackGridOrientation(c.getResources().getConfiguration());
        setBank(0);
    }

    /** Mantém o editor desacoplado do mixer e o apresenta em uma janela modal. */
    public void setInspector(View editor) {
        if (editor == null) return;
        if (editor.getParent() instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) editor.getParent()).removeView(editor);
        }
        channelEditor = editor;
        channelEditor.setVisibility(View.VISIBLE);
    }

    /** Registra os painéis FX e CS-80 para acesso pelo menu Controles de cada faixa. */
    public void setProcessingPanels(View fx, View cs80) {
        fxPanel = fx;
        cs80Panel = cs80;
    }

    /** Abre timbre, FX e CS-80 em um único painel modal sem recriar o estado do mixer. */
    public void showChannelEditor(int channel) {
        if (channelEditor == null || channel < 0 || channel >= 16) return;
        Dialog dialog = new Dialog(context);
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, AppUi.dp(context, 10), 0, AppUi.dp(context, 18));
        content.setBackground(AppUi.rounded(context, VisualTheme.SURFACE,
                VisualTheme.RADIUS_CARD, VisualTheme.BORDER));

        LinearLayout heading = new LinearLayout(context);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(context);
        String instrument = trackInstrumentLabels[channel].getText().toString();
        title.setText(String.format(java.util.Locale.ROOT, "CONTROLES — CANAL %02d",
                channel + 1));
        title.setTextColor(Color.rgb(183, 156, 255));
        title.setTextSize(13);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        LinearLayout titleBlock = new LinearLayout(context);
        titleBlock.setOrientation(LinearLayout.VERTICAL);
        titleBlock.addView(title, new LinearLayout.LayoutParams(-1, -2));
        TextView subtitle = new TextView(context);
        subtitle.setText(instrument == null || instrument.trim().isEmpty()
                || instrument.startsWith("+")
                || instrument.toLowerCase(java.util.Locale.ROOT).contains("sem soundfont")
                ? "Sem instrumento" : instrument);
        subtitle.setTextColor(VisualTheme.TEXT_SECONDARY);
        subtitle.setTextSize(10);
        subtitle.setSingleLine(true);
        subtitle.setEllipsize(android.text.TextUtils.TruncateAt.END);
        titleBlock.addView(subtitle, new LinearLayout.LayoutParams(-1, -2));
        heading.addView(titleBlock, new LinearLayout.LayoutParams(0, -2, 1f));
        Button previous = smallButton(context, "‹");
        previous.setTextSize(18);
        previous.setContentDescription("Canal anterior");
        heading.addView(previous, new LinearLayout.LayoutParams(
                AppUi.dp(context, 34), AppUi.dp(context, 40)));
        Button next = smallButton(context, "›");
        next.setTextSize(18);
        next.setContentDescription("Próximo canal");
        heading.addView(next, new LinearLayout.LayoutParams(
                AppUi.dp(context, 34), AppUi.dp(context, 40)));
        Button close = smallButton(context, "X");
        close.setContentDescription("Fechar controles do canal");
        heading.addView(close, new LinearLayout.LayoutParams(
                AppUi.dp(context, 42), AppUi.dp(context, 40)));
        Runnable refreshDrawerChannel = () -> {
            int active = selectedChannel;
            title.setText(String.format(java.util.Locale.ROOT,
                    "CONTROLES — CANAL %02d", active + 1));
            String name = trackInstrumentLabels[active].getText().toString();
            subtitle.setText(name == null || name.trim().isEmpty() || name.startsWith("+")
                    || name.toLowerCase(java.util.Locale.ROOT).contains("sem soundfont")
                    ? "Sem instrumento" : name);
            if (fxPanel instanceof ScrollView) ((ScrollView) fxPanel).scrollTo(0, 0);
        };
        previous.setOnClickListener(v -> {
            selectedPreviousButton.performClick();
            refreshDrawerChannel.run();
        });
        next.setOnClickListener(v -> {
            selectedNextButton.performClick();
            refreshDrawerChannel.run();
        });
        content.addView(heading);

        LinearLayout tabs = new LinearLayout(context);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setPadding(0, AppUi.dp(context, 8), 0, AppUi.dp(context, 8));
        Button timbreTab = smallButton(context, "TIMBRE");
        Button fxTab = smallButton(context, "FX");
        Button cs80Tab = smallButton(context, "CS-80");
        Button[] tabButtons = {timbreTab, fxTab, cs80Tab};
        for (Button tab : tabButtons) {
            tab.setTextSize(10);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0,
                    AppUi.dp(context, 40), 1f);
            params.setMargins(AppUi.dp(context, 2), 0, AppUi.dp(context, 2), 0);
            tabs.addView(tab, params);
        }
        content.addView(tabs);
        View tabDivider = new View(context);
        tabDivider.setBackgroundColor(VisualTheme.BORDER);
        content.addView(tabDivider, new LinearLayout.LayoutParams(-1, AppUi.dp(context, 1)));

        FrameLayout panelHost = new FrameLayout(context);
        content.addView(panelHost, new LinearLayout.LayoutParams(-1, 0, 1f));
        ScrollView timbreScroll = new ScrollView(context);
        timbreScroll.setFillViewport(false);
        timbreScroll.setClipToPadding(false);
        timbreScroll.setPadding(0, AppUi.dp(context, 8), 0, AppUi.dp(context, 48));
        if (channelEditor.getParent() instanceof android.view.ViewGroup) {
            ((android.view.ViewGroup) channelEditor.getParent()).removeView(channelEditor);
        }
        timbreScroll.addView(channelEditor);
        panelHost.addView(timbreScroll, new FrameLayout.LayoutParams(-1, -1));
        if (fxPanel != null) {
            if (fxPanel.getParent() instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) fxPanel.getParent()).removeView(fxPanel);
            }
            panelHost.addView(fxPanel, new FrameLayout.LayoutParams(-1, -1));
            panelHost.setBackgroundColor(VisualTheme.SURFACE);
            fxPanel.setVisibility(View.GONE);
        }
        if (cs80Panel != null) {
            if (cs80Panel.getParent() instanceof android.view.ViewGroup) {
                ((android.view.ViewGroup) cs80Panel.getParent()).removeView(cs80Panel);
            }
            panelHost.addView(cs80Panel, new FrameLayout.LayoutParams(-1, -1));
            cs80Panel.setVisibility(View.GONE);
        }

        final View[] activePanel = {timbreScroll};
        Runnable selectTimbre = () -> selectControlPanel(timbreScroll, activePanel, tabButtons, 0);
        Runnable selectFx = () -> selectControlPanel(fxPanel, activePanel, tabButtons, 1);
        Runnable selectCs80 = () -> selectControlPanel(cs80Panel, activePanel, tabButtons, 2);
        timbreTab.setOnClickListener(v -> selectTimbre.run());
        fxTab.setOnClickListener(v -> selectFx.run());
        cs80Tab.setOnClickListener(v -> selectCs80.run());
        fxTab.setEnabled(fxPanel != null);
        cs80Tab.setEnabled(cs80Panel != null);
        updateControlTabStyle(tabButtons, 0);

        dialog.setContentView(content);
        dialog.setCanceledOnTouchOutside(true);
        close.setOnClickListener(v -> {
            Window drawerWindow = dialog.getWindow();
            if (drawerWindow != null) {
                android.animation.ValueAnimator dimOut =
                        android.animation.ValueAnimator.ofFloat(.58f, 0f);
                dimOut.setDuration(250);
                dimOut.addUpdateListener(animation -> {
                    WindowManager.LayoutParams dimParams = drawerWindow.getAttributes();
                    dimParams.dimAmount = (float) animation.getAnimatedValue();
                    drawerWindow.setAttributes(dimParams);
                });
                dimOut.start();
            }
            content.animate().translationX(content.getWidth())
                    .setDuration(330).withEndAction(dialog::dismiss).start();
        });
        final float[] dragStartX = {0f};
        heading.setOnTouchListener((view, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                dragStartX[0] = event.getRawX();
                return true;
            }
            if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                float distance = event.getRawX() - dragStartX[0];
                if (distance > AppUi.dp(context, 64)) {
                    content.animate().translationX(content.getWidth()).setDuration(280)
                            .withEndAction(dialog::dismiss).start();
                }
                return true;
            }
            return true;
        });
        dialog.setOnDismissListener(d -> {
            for (View panel : new View[]{timbreScroll, fxPanel, cs80Panel}) {
                if (panel != null && panel.getParent() instanceof android.view.ViewGroup) {
                    ((android.view.ViewGroup) panel.getParent()).removeView(panel);
                }
            }
        });
        dialog.show();
        timbreScroll.post(() -> timbreScroll.scrollTo(0, 0));
        if (fxPanel instanceof ScrollView) {
            ((ScrollView) fxPanel).setPadding(0, 0, 0, AppUi.dp(context, 52));
        }
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(android.R.color.transparent);
            int widthDp = context.getResources().getConfiguration().screenWidthDp;
            boolean wideLandscape = context.getResources().getConfiguration().orientation
                    == Configuration.ORIENTATION_LANDSCAPE && widthDp >= 1000;
            float panelFraction = wideLandscape ? .68f : (widthDp < 400 ? 1f : .93f);
            int panelWidth = Math.min(context.getResources().getDisplayMetrics().widthPixels,
                    Math.round(context.getResources().getDisplayMetrics().widthPixels * panelFraction));
            window.setLayout(panelWidth, WindowManager.LayoutParams.MATCH_PARENT);
            window.setGravity(Gravity.RIGHT | Gravity.TOP);
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            WindowManager.LayoutParams params = window.getAttributes();
            params.dimAmount = 0f;
            window.setAttributes(params);
            android.animation.ValueAnimator dimIn =
                    android.animation.ValueAnimator.ofFloat(0f, .58f);
            dimIn.setDuration(250);
            dimIn.addUpdateListener(animation -> {
                WindowManager.LayoutParams dimParams = window.getAttributes();
                dimParams.dimAmount = (float) animation.getAnimatedValue();
                window.setAttributes(dimParams);
            });
            dimIn.start();
            content.setTranslationX(panelWidth);
            content.animate().translationX(0f).setDuration(330)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        }
    }

    private void selectControlPanel(View panel, View[] activePanel, Button[] tabs, int selected) {
        if (panel == null) return;
        if (panel instanceof ScrollView) ((ScrollView) panel).scrollTo(0, 0);
        activePanel[0].setVisibility(View.GONE);
        panel.setVisibility(View.VISIBLE);
        activePanel[0] = panel;
        updateControlTabStyle(tabs, selected);
    }

    private void updateControlTabStyle(Button[] tabs, int selected) {
        for (int i = 0; i < tabs.length; i++) {
            boolean active = i == selected;
            tabs[i].setTextColor(active ? VisualTheme.TEXT_PRIMARY : VisualTheme.TEXT_SECONDARY);
            tabs[i].setBackground(AppUi.ripple(context,
                    active ? VisualTheme.EFFECTS_SELECTED : VisualTheme.CONTROL,
                    VisualTheme.RADIUS_CONTROL, active ? VisualTheme.EFFECTS : VisualTheme.BORDER));
        }
    }

    public void setSelectedChannel(int channel) {
        if (channel >= 0 && channel < 16 && selectedChannel != channel) {
            selectedChannel = channel;
            selectedActivityIndicator.setBackground(
                    AppUi.rounded(context, Color.rgb(42, 54, 70), 8, 0));
        }
    }

    public int getActiveBank() {
        return activeBank;
    }

    public void setBank(int bank) {
        activeBank = bank == 1 ? 1 : 0;
        boolean first = activeBank == 0;
        bankOneButton.setTextColor(first ? VisualTheme.TEXT_PRIMARY : VisualTheme.TEXT_SECONDARY);
        bankTwoButton.setTextColor(first ? VisualTheme.TEXT_SECONDARY : VisualTheme.TEXT_PRIMARY);
        bankOneButton.setBackground(AppUi.ripple(context,
                first ? VisualTheme.SELECTED_SURFACE : VisualTheme.CONTROL,
                VisualTheme.RADIUS_CONTROL, first ? VisualTheme.ACCENT : VisualTheme.CONTROL_BORDER));
        bankTwoButton.setBackground(AppUi.ripple(context,
                first ? VisualTheme.CONTROL : VisualTheme.SELECTED_SURFACE,
                VisualTheme.RADIUS_CONTROL, first ? VisualTheme.CONTROL_BORDER : VisualTheme.ACCENT));
        bankStatusLabel.setText(activeChannelCount + "/16 ativos");
        for (int i = 0; i < 16; i++) {
            if (trackRows[i] != null) {
                trackRows[i].setVisibility(i / 8 == activeBank ? View.VISIBLE : View.GONE);
            }
        }
    }

    public void setActiveChannelCount(int count) {
        activeChannelCount = Math.max(0, Math.min(16, count));
        bankStatusLabel.setText(activeChannelCount + "/16 ativos");
    }

    private static TextView value(Context c, String text) {
        TextView view = new TextView(c);
        view.setText(text);
        AppUi.styleValue(view);
        return view;
    }

    private static LinearLayout knobGroup(Context context, String title) {
        LinearLayout group = new LinearLayout(context);
        group.setOrientation(LinearLayout.VERTICAL);
        group.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView label = new TextView(context);
        label.setText(title);
        label.setTextColor(VisualTheme.TEXT_SECONDARY);
        label.setTextSize(8);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label.setGravity(Gravity.CENTER);
        group.addView(label, new LinearLayout.LayoutParams(
                -1, AppUi.dp(context, 14)));
        return group;
    }

    private static SeekBar slider(Context c, int max, int progress, String description) {
        SeekBar bar = new SeekBar(c);
        bar.setMax(max);
        bar.setProgress(progress);
        bar.setContentDescription(description);
        bar.setPadding(AppUi.dp(c, 4), 0, AppUi.dp(c, 4), 0);
        AppUi.tint(bar);
        return bar;
    }

    private static Button smallButton(Context c, String text) {
        Button button = new Button(c);
        button.setText(text);
        button.setTextSize(10);
        button.setAllCaps(false);
        button.setTextColor(VisualTheme.TEXT_PRIMARY);
        button.setPadding(AppUi.dp(c, 3), 0, AppUi.dp(c, 3), 0);
        button.setMinHeight(0);
        button.setMinimumHeight(0);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setBackground(AppUi.ripple(c, VisualTheme.CONTROL,
                VisualTheme.RADIUS_CONTROL, VisualTheme.CONTROL_BORDER));
        return button;
    }

    /** Organiza os canais em oito colunas na paisagem e duas no retrato. */
    public void updateTrackGridOrientation(Configuration configuration) {
        if (configuration == null) return;
        boolean landscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE;
        int widthDp = configuration.screenWidthDp;
        int columns = MixerGridLayoutPolicy.columnCount(landscape, widthDp);
        boolean compactLandscape = landscape && widthDp < 1000;
        int childCount = trackGrid.getChildCount();
        View[] channelViews = new View[childCount];
        for (int i = 0; i < childCount; i++) channelViews[i] = trackGrid.getChildAt(i);
        trackGrid.removeAllViews();
        trackGrid.setColumnCount(columns);
        trackGrid.setRowCount((childCount + columns - 1) / columns);
        for (int i = 0; i < childCount; i++) {
            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(i / columns, 1f), GridLayout.spec(i % columns, 1f));
            params.width = 0;
            params.height = GridLayout.LayoutParams.WRAP_CONTENT;
            params.setMargins(AppUi.dp(context, 2), AppUi.dp(context, 3),
                    AppUi.dp(context, 2), AppUi.dp(context, 3));
            trackGrid.addView(channelViews[i], params);
        }
        boolean wideMixer = MixerGridLayoutPolicy.fillsAvailableHeight(landscape, widthDp);
        trackGrid.setMinimumWidth(compactLandscape
                ? AppUi.dp(context, columns * 92) : 0);
        trackHorizontalScroll.setHorizontalScrollBarEnabled(false);
        trackHorizontalScroll.setFillViewport(true);
        LinearLayout.LayoutParams gridHostParams = (LinearLayout.LayoutParams)
                trackHorizontalScroll.getLayoutParams();
        gridHostParams.height = wideMixer ? 0 : LinearLayout.LayoutParams.WRAP_CONTENT;
        gridHostParams.weight = wideMixer ? 1f : 0f;
        trackHorizontalScroll.setLayoutParams(gridHostParams);
        scrollView.setVerticalScrollBarEnabled(!wideMixer);
        scrollView.setFillViewport(wideMixer);
        trackGrid.setLayoutParams(new HorizontalScrollView.LayoutParams(
                HorizontalScrollView.LayoutParams.MATCH_PARENT,
                wideMixer ? HorizontalScrollView.LayoutParams.MATCH_PARENT
                        : HorizontalScrollView.LayoutParams.WRAP_CONTENT));
        for (int i = 0; i < childCount; i++) {
            LinearLayout row = (LinearLayout) channelViews[i];
            LinearLayout card = (LinearLayout) row.getChildAt(1);
            row.setLayoutParams(new GridLayout.LayoutParams(
                    GridLayout.spec(i / columns, 1f), GridLayout.spec(i % columns, 1f)));
            LinearLayout.LayoutParams cardParams = (LinearLayout.LayoutParams) card.getLayoutParams();
            cardParams.height = wideMixer ? LinearLayout.LayoutParams.MATCH_PARENT
                    : LinearLayout.LayoutParams.WRAP_CONTENT;
            card.setPadding(AppUi.dp(context, compactLandscape ? 2 : 4),
                    AppUi.dp(context, compactLandscape ? 2 : 4),
                    AppUi.dp(context, compactLandscape ? 2 : 4),
                    AppUi.dp(context, compactLandscape ? 2 : 4));
            card.setMinimumHeight(AppUi.dp(context,
                    MixerGridLayoutPolicy.minimumStripHeightDp(landscape, widthDp)));
            card.setLayoutParams(cardParams);
            int actionWidthDp = wideMixer ? 48 : 58;
            LinearLayout.LayoutParams muteParams =
                    (LinearLayout.LayoutParams) trackMuteButtons[i].getLayoutParams();
            muteParams.width = AppUi.dp(context, actionWidthDp);
            muteParams.height = AppUi.dp(context, compactLandscape ? 26 : 30);
            trackMuteButtons[i].setLayoutParams(muteParams);
            LinearLayout.LayoutParams soloParams =
                    (LinearLayout.LayoutParams) trackSoloButtons[i].getLayoutParams();
            soloParams.width = AppUi.dp(context, actionWidthDp);
            soloParams.height = AppUi.dp(context, compactLandscape ? 26 : 30);
            trackSoloButtons[i].setLayoutParams(soloParams);
            LinearLayout.LayoutParams editParams =
                    (LinearLayout.LayoutParams) trackEditButtons[i].getLayoutParams();
            editParams.height = AppUi.dp(context, compactLandscape ? 28 : 32);
            trackEditButtons[i].setLayoutParams(editParams);
            ChannelVolumeSliderView slider = trackVolumeSliders[i];
            LinearLayout.LayoutParams sliderParams = (LinearLayout.LayoutParams) slider.getLayoutParams();
            sliderParams.height = wideMixer ? 0 : AppUi.dp(context,
                    compactLandscape ? 68 : MixerGridLayoutPolicy.minimumFaderHeightDp(landscape, widthDp));
            sliderParams.weight = wideMixer ? 1f : 0f;
            slider.setLayoutParams(sliderParams);
        }
        updateTopBarLayout(configuration.screenWidthDp);
        for (int i = 0; i < 16; i++) {
            trackRows[i].setVisibility(i / 8 == activeBank ? View.VISIBLE : View.GONE);
        }
        trackGrid.requestLayout();
    }

    private void updateTopBarLayout(int widthDp) {
        boolean compact = widthDp < 600;
        boolean veryNarrow = widthDp < 400;
        View masterGroup = topControls.getChildAt(0);
        masterGroup.setVisibility(View.VISIBLE);
        if (veryNarrow) {
            View knob = ((LinearLayout) masterGroup).getChildAt(1);
            knob.getLayoutParams().width = AppUi.dp(context, 36);
            knob.getLayoutParams().height = AppUi.dp(context, 36);
            masterGroup.getLayoutParams().width = AppUi.dp(context, 46);
            masterVolumeValue.setTextSize(8);
        }
        if (veryNarrow) {
            int[] weights = {0, 2, 1, 1};
            for (int i = 1; i < topControls.getChildCount(); i++) {
                View child = topControls.getChildAt(i);
                LinearLayout.LayoutParams params =
                        (LinearLayout.LayoutParams) child.getLayoutParams();
                params.width = 0;
                params.weight = weights[i];
                child.setLayoutParams(params);
            }
            LinearLayout.LayoutParams actions = (LinearLayout.LayoutParams)
                    topControls.getChildAt(2).getLayoutParams();
            actions.width = LinearLayout.LayoutParams.WRAP_CONTENT;
            actions.weight = 0f;
            topControls.getChildAt(2).setLayoutParams(actions);
            selectInstrumentButton.setText("SF2");
        } else {
            int[] widths = compact ? new int[]{48, 0, -2, 58}
                    : new int[]{58, 0, -2, 58};
            for (int i = 0; i < widths.length && i < topControls.getChildCount(); i++) {
                View child = topControls.getChildAt(i);
                LinearLayout.LayoutParams params =
                        (LinearLayout.LayoutParams) child.getLayoutParams();
                params.width = widths[i] == -2
                        ? LinearLayout.LayoutParams.WRAP_CONTENT
                        : AppUi.dp(context, widths[i]);
                params.weight = i == 1 ? 1f : 0f;
                child.setLayoutParams(params);
            }
            selectInstrumentButton.setText("SF2");
        }
        selectedInstrumentLabel.setTextSize(veryNarrow ? 8 : compact ? 9 : 11);
    }

    public void showMidiActivity(int channel) {
        if (channel < 0 || channel >= 16) return;
        View led = trackActivityIndicators[channel];
        led.post(() -> {
            // O LED só acende se o canal estiver visível e audível no mixer.
            if (trackRows[channel].getVisibility() != View.VISIBLE
                    || trackRows[channel].getAlpha() < .9f) return;
            led.setBackground(AppUi.rounded(context, VisualTheme.SUCCESS, 8, 0));
            if (selectedChannel == channel) selectedActivityIndicator.setBackground(
                    AppUi.rounded(context, VisualTheme.SUCCESS, 8, 0));
            Runnable previous = activityResetTasks[channel];
            if (previous != null) led.removeCallbacks(previous);
            Runnable reset = () -> {
                led.setBackground(AppUi.rounded(context, Color.rgb(42, 54, 70), 8, 0));
                if (selectedChannel == channel) selectedActivityIndicator.setBackground(
                        AppUi.rounded(context, Color.rgb(42, 54, 70), 8, 0));
                activityResetTasks[channel] = null;
            };
            activityResetTasks[channel] = reset;
            led.postDelayed(reset, 140);
        });
    }
}
