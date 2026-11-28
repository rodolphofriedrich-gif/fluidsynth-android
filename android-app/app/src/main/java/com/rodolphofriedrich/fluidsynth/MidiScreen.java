package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.content.res.Configuration;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.ProgressBar;

/** Constrói a interface MIDI sem concentrar nela a lógica de áudio ou roteamento. */
public final class MidiScreen {
    public static final int[] NOTES = {60,62,64,65,67,69,71,72,74,76,77,79};
    public final ScrollView scrollView;
    public final LinearLayout topControls;
    public final TextView status, audioDiagnostics, midiActivity;
    public final Button[] trackButtons=new Button[16], trackMuteButtons=new Button[16], trackSoloButtons=new Button[16];
    public final SeekBar[] trackVolumeSeekBars=new SeekBar[16];
    public final TextView[] trackVolumeValues=new TextView[16];
    public final TextView[] trackInstrumentLabels=new TextView[16];
    public final Button selectInstrumentButton, trackEnableButton, soloButton;
    public final SeekBar masterVolumeSeekBar, velocitySeekBar;
    public final KnobView masterVolumeKnob, velocityKnob;
    public final TextView masterVolumeValue, velocityValue;
    public final TextView selectedChannelLabel, selectedInstrumentLabel;
    public final LinearLayout importProgressPanel;
    public final TextView importProgressText;
    public final ProgressBar importProgressBar;
    public final Button effectsToggleButton;
    public final Button panicButton;
    public final Button[] keyboardKeys=new Button[NOTES.length];
    public final LinearLayout keyboardPanel;
    public final Button addChannelButton;
    public final TextView hiddenChannelsLabel;
    public final LinearLayout[] trackRows = new LinearLayout[16];
    private final GridLayout trackGrid;
    private final Context context;

    public MidiScreen(Context c) {
        context=c;
        LinearLayout root=new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AppUi.dp(c,12),AppUi.dp(c,16),AppUi.dp(c,12),AppUi.dp(c,32));
        root.setBackgroundColor(AppUi.BG);

        topControls=new LinearLayout(c);
        topControls.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        topControls.setPadding(0,AppUi.dp(c,8),0,AppUi.dp(c,8));
        topControls.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        topControls.setElevation(0);
        LinearLayout master = knobGroup(c, c.getString(R.string.master_volume_label));
        masterVolumeValue = value(c, "100%");
        masterVolumeValue.setGravity(Gravity.CENTER);
        masterVolumeValue.setTextColor(android.graphics.Color.WHITE);
        masterVolumeValue.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        masterVolumeValue.setTextSize(12);
        masterVolumeKnob = new KnobView(c, 64);
        masterVolumeKnob.setContentDescription(c.getString(R.string.master_volume_accessibility));
        master.addView(masterVolumeKnob, new LinearLayout.LayoutParams(AppUi.dp(c, 64), AppUi.dp(c, 64)));
        master.addView(masterVolumeValue, new LinearLayout.LayoutParams(-1, AppUi.dp(c, 20)));
        topControls.addView(master, new LinearLayout.LayoutParams(AppUi.dp(c, 82), -2));

        LinearLayout velocity = knobGroup(c, c.getString(R.string.velocity_label));
        velocityValue = value(c, "100");
        velocityValue.setGravity(Gravity.CENTER);
        velocityValue.setTextColor(android.graphics.Color.WHITE);
        velocityValue.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        velocityValue.setTextSize(12);
        velocityKnob = new KnobView(c, 64);
        velocityKnob.setContentDescription(c.getString(R.string.velocity_accessibility));
        velocity.addView(velocityKnob, new LinearLayout.LayoutParams(AppUi.dp(c, 64), AppUi.dp(c, 64)));
        velocity.addView(velocityValue, new LinearLayout.LayoutParams(-1, AppUi.dp(c, 20)));
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(AppUi.dp(c, 82), -2);
        vp.leftMargin = AppUi.dp(c, 6);
        topControls.addView(velocity, vp);
        LinearLayout selectedChannel = new LinearLayout(c);
        selectedChannel.setOrientation(LinearLayout.VERTICAL);
        selectedChannel.setGravity(Gravity.CENTER);
        selectedChannel.setPadding(AppUi.dp(c, 4), 0, AppUi.dp(c, 4), 0);

        selectedChannelLabel = new TextView(c);
        selectedChannelLabel.setText("CANAL 01");
        selectedChannelLabel.setTextColor(VisualTheme.ACCENT);
        selectedChannelLabel.setTextSize(11);
        selectedChannelLabel.setTypeface(android.graphics.Typeface.DEFAULT,
                android.graphics.Typeface.BOLD);
        selectedChannelLabel.setGravity(Gravity.CENTER);
        selectedChannel.addView(selectedChannelLabel,
                new LinearLayout.LayoutParams(-1, AppUi.dp(c, 18)));

        selectedInstrumentLabel = new TextView(c);
        selectedInstrumentLabel.setText(c.getString(R.string.soundfont_missing));
        selectedInstrumentLabel.setTextColor(AppUi.MUTED);
        selectedInstrumentLabel.setTextSize(10);
        selectedInstrumentLabel.setGravity(Gravity.CENTER);
        selectedInstrumentLabel.setSingleLine(true);
        selectedInstrumentLabel.setEllipsize(android.text.TextUtils.TruncateAt.END);
        selectedChannel.addView(selectedInstrumentLabel,
                new LinearLayout.LayoutParams(-1, AppUi.dp(c, 18)));

        LinearLayout.LayoutParams selectedChannelParams =
                new LinearLayout.LayoutParams(0, -2, 1f);
        selectedChannelParams.leftMargin = AppUi.dp(c, 4);
        selectedChannelParams.rightMargin = AppUi.dp(c, 4);
        topControls.addView(selectedChannel, selectedChannelParams);

        masterVolumeSeekBar = slider(c, 100, 100, c.getString(R.string.master_volume_accessibility));
        velocitySeekBar = slider(c, 126, 99, c.getString(R.string.velocity_accessibility));
        masterVolumeSeekBar.setVisibility(View.GONE);
        velocitySeekBar.setVisibility(View.GONE);
        effectsToggleButton=new Button(c);
        effectsToggleButton.setText("☰");
        effectsToggleButton.setTextSize(20);
        effectsToggleButton.setAllCaps(false);
        effectsToggleButton.setTextColor(AppUi.MUTED);
        effectsToggleButton.setGravity(Gravity.CENTER);
        effectsToggleButton.setContentDescription(c.getString(R.string.effects_panel_open));
        effectsToggleButton.setBackground(AppUi.ripple(c, android.graphics.Color.TRANSPARENT, 12, android.graphics.Color.TRANSPARENT));
        LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(AppUi.dp(c,36),AppUi.dp(c,40));
        topControls.addView(effectsToggleButton,ep);

        panicButton = smallButton(c, "⚠");
        panicButton.setTextSize(23);
        panicButton.setTextColor(VisualTheme.MUTE);
        panicButton.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.NORMAL);
        panicButton.setGravity(Gravity.CENTER);
        panicButton.setContentDescription("Alerta Panic MIDI: interromper todas as notas e liberar sustain");
        panicButton.setBackground(AppUi.ripple(c, android.graphics.Color.TRANSPARENT, 12, android.graphics.Color.TRANSPARENT));
        LinearLayout.LayoutParams panicParams = new LinearLayout.LayoutParams(AppUi.dp(c,40),AppUi.dp(c,44));
        panicParams.leftMargin=AppUi.dp(c,4);
        topControls.addView(panicButton,panicParams);

        status=new TextView(c); audioDiagnostics=new TextView(c); midiActivity=new TextView(c);
        status.setVisibility(View.GONE); audioDiagnostics.setVisibility(View.GONE); midiActivity.setVisibility(View.GONE);

        LinearLayout panel=AppUi.flatSection(c,root);
        panel.addView(AppUi.sectionLabel(c,c.getString(R.string.tracks_title)));
        LinearLayout instructionRow = new LinearLayout(c);
        instructionRow.setOrientation(LinearLayout.HORIZONTAL);
        instructionRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView hint = new TextView(c);
        hint.setText(c.getString(R.string.track_hint));
        hint.setTextColor(AppUi.MUTED);
        hint.setTextSize(12);
        hint.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, AppUi.dp(c, 36));
        instructionRow.addView(hint, hintParams);
        panel.addView(instructionRow);

        trackGrid=new GridLayout(c); trackGrid.setUseDefaultMargins(false); panel.addView(trackGrid);
        for(int i=0;i<16;i++){
            LinearLayout strip=new LinearLayout(c);
            strip.setOrientation(LinearLayout.HORIZONTAL);
            strip.setGravity(Gravity.CENTER_VERTICAL);
            strip.setPadding(0,AppUi.dp(c,1),0,AppUi.dp(c,1));
            strip.setBackgroundColor(android.graphics.Color.TRANSPARENT);

            // Identificação do canal à esquerda; volume e ações permanecem na mesma linha.
            Button ch=new Button(c);
            ch.setText("CH " + (i + 1));
            ch.setTextSize(11);
            ch.setTextColor(android.graphics.Color.WHITE);
            ch.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);
            ch.setAllCaps(false);
            ch.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            ch.setSingleLine(true);
            ch.setEllipsize(android.text.TextUtils.TruncateAt.END);
            ch.setPadding(0,0,0,0);
            ch.setMinHeight(0); ch.setMinimumHeight(0);
            ch.setBackground(AppUi.ripple(c,android.graphics.Color.TRANSPARENT,8,0));
            ch.setContentDescription(c.getString(R.string.track_accessibility,i+1));
            strip.addView(ch,new LinearLayout.LayoutParams(AppUi.dp(c,54),AppUi.dp(c,34)));
            trackButtons[i]=ch;

            LinearLayout volumeGroup=new LinearLayout(c);
            volumeGroup.setOrientation(LinearLayout.HORIZONTAL);
            volumeGroup.setGravity(Gravity.CENTER_VERTICAL);
            volumeGroup.setPadding(AppUi.dp(c,2),0,AppUi.dp(c,4),0);
            SeekBar vol=slider(c,100,100,c.getString(R.string.channel_volume_accessibility,i+1));
            volumeGroup.addView(vol,new LinearLayout.LayoutParams(0,AppUi.dp(c,34),1f));
            trackVolumeSeekBars[i]=vol;
            TextView vl=value(c,"100%");
            vl.setVisibility(View.GONE);
            trackVolumeValues[i]=vl;
            volumeGroup.addView(vl,new LinearLayout.LayoutParams(0,AppUi.dp(c,1)));
            strip.addView(volumeGroup,new LinearLayout.LayoutParams(0,AppUi.dp(c,34),1f));

            LinearLayout actions=new LinearLayout(c);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.setGravity(Gravity.CENTER);
            Button mute=smallButton(c,"M");
            mute.setTextSize(11);
            mute.setContentDescription(c.getString(R.string.channel_toggle_accessibility,i+1));
            Button solo=smallButton(c,"S");
            solo.setTextSize(11);
            solo.setContentDescription(c.getString(R.string.solo_accessibility,i+1));
            int idleAction = android.graphics.Color.TRANSPARENT;
            mute.setBackground(AppUi.ripple(c,idleAction,0,android.graphics.Color.TRANSPARENT));
            solo.setBackground(AppUi.ripple(c,idleAction,0,android.graphics.Color.TRANSPARENT));
            LinearLayout.LayoutParams actionButtonParams =
                    new LinearLayout.LayoutParams(AppUi.dp(c,24),AppUi.dp(c,30));
            actions.addView(mute,actionButtonParams);
            LinearLayout.LayoutParams soloParams =
                    new LinearLayout.LayoutParams(AppUi.dp(c,24),AppUi.dp(c,30));
            soloParams.leftMargin=AppUi.dp(c,2);
            actions.addView(solo,soloParams);
            strip.addView(actions,new LinearLayout.LayoutParams(AppUi.dp(c,68),AppUi.dp(c,34)));
            trackMuteButtons[i]=mute; trackSoloButtons[i]=solo;

            LinearLayout rowContainer=new LinearLayout(c);
            rowContainer.setOrientation(LinearLayout.VERTICAL);
            rowContainer.setPadding(0,AppUi.dp(c,1),0,AppUi.dp(c,1));
            rowContainer.addView(strip,new LinearLayout.LayoutParams(-1,-2));

            TextView instrument=new TextView(c);
            instrument.setText(c.getString(R.string.track_empty_state));
            instrument.setTextColor(AppUi.MUTED);
            instrument.setTextSize(11);
            instrument.setSingleLine(true);
            instrument.setEllipsize(android.text.TextUtils.TruncateAt.END);
            instrument.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
            instrument.setPadding(0,0,AppUi.dp(c,8),0);
            rowContainer.addView(instrument,new LinearLayout.LayoutParams(-1,AppUi.dp(c,17)));
            trackInstrumentLabels[i]=instrument;

            if(i<15){
                View divider=new View(c);
                divider.setBackgroundColor(android.graphics.Color.rgb(62,62,62));
                rowContainer.addView(divider,new LinearLayout.LayoutParams(-1,AppUi.dp(c,1)));
            }
            GridLayout.LayoutParams cell=new GridLayout.LayoutParams();
            cell.width=-1; cell.height=GridLayout.LayoutParams.WRAP_CONTENT;
            cell.setMargins(0,0,0,0);
            trackGrid.addView(rowContainer,cell);
            trackRows[i] = rowContainer;
        }
        updateTrackGridOrientation(c.getResources().getConfiguration());

        LinearLayout addChannelRow = new LinearLayout(c);
        addChannelRow.setOrientation(LinearLayout.HORIZONTAL);
        addChannelRow.setGravity(Gravity.CENTER_VERTICAL);
        addChannelButton = new Button(c);
        addChannelButton.setText("+ Adicionar canal");
        addChannelButton.setTextSize(14);
        addChannelButton.setAllCaps(false);
        addChannelButton.setTextColor(VisualTheme.ACCENT);
        addChannelButton.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        addChannelButton.setBackground(AppUi.ripple(c, android.graphics.Color.TRANSPARENT, 8, 0));
        addChannelRow.addView(addChannelButton, new LinearLayout.LayoutParams(0, AppUi.dp(c, 42), 1f));
        hiddenChannelsLabel = new TextView(c);
        hiddenChannelsLabel.setTextColor(AppUi.MUTED);
        hiddenChannelsLabel.setTextSize(12);
        hiddenChannelsLabel.setGravity(Gravity.CENTER_VERTICAL | Gravity.END);
        addChannelRow.addView(hiddenChannelsLabel, new LinearLayout.LayoutParams(-2, AppUi.dp(c, 42)));
        panel.addView(addChannelRow);

        importProgressPanel=AppUi.flatSection(c,root); importProgressPanel.setVisibility(View.GONE);
        importProgressPanel.addView(AppUi.sectionLabel(c,c.getString(R.string.import_progress_title)));
        importProgressText=new TextView(c); importProgressText.setTextColor(AppUi.MUTED);
        importProgressText.setTextSize(12); importProgressPanel.addView(importProgressText);
        importProgressBar=new ProgressBar(c,null,android.R.attr.progressBarStyleHorizontal);
        importProgressBar.setMax(1000);
        importProgressPanel.addView(importProgressBar,new LinearLayout.LayoutParams(-1,AppUi.dp(c,8)));

        selectInstrumentButton=new Button(c); trackEnableButton=new Button(c); soloButton=new Button(c);
        selectInstrumentButton.setVisibility(View.GONE); trackEnableButton.setVisibility(View.GONE); soloButton.setVisibility(View.GONE);

        keyboardPanel = new LinearLayout(c);
        keyboardPanel.setOrientation(LinearLayout.VERTICAL);
        keyboardPanel.setPadding(AppUi.dp(c, 16), AppUi.dp(c, 8), AppUi.dp(c, 16), AppUi.dp(c, 8));
        keyboardPanel.setBackgroundColor(VisualTheme.SURFACE);
        View keyboardDivider = new View(c);
        keyboardDivider.setBackgroundColor(AppUi.BORDER);
        keyboardPanel.addView(keyboardDivider, new LinearLayout.LayoutParams(-1, AppUi.dp(c, 1)));
        TextView kh=new TextView(c); kh.setText(c.getString(R.string.keyboard_hint));
        kh.setTextColor(AppUi.MUTED); kh.setTextSize(12); kh.setPadding(0,AppUi.dp(c,3),0,AppUi.dp(c,8)); keyboardPanel.addView(kh);
        for(int row=0;row<2;row++){
            LinearLayout line=new LinearLayout(c); line.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2); rp.bottomMargin=AppUi.dp(c,6); keyboardPanel.addView(line,rp);
            for(int col=0;col<6;col++){
                int index=row*6+col,note=NOTES[index]; Button key=smallButton(c,noteName(note));
                key.setTextSize(12); key.setContentDescription(c.getString(R.string.key_accessibility,noteName(note),note));
                LinearLayout.LayoutParams kp=new LinearLayout.LayoutParams(0,AppUi.dp(c,66),1f);
                kp.setMargins(AppUi.dp(c,2),AppUi.dp(c,2),AppUi.dp(c,2),AppUi.dp(c,2));
                line.addView(key,kp); keyboardKeys[index]=key;
            }
        }
        scrollView=new ScrollView(c); scrollView.setFillViewport(true); scrollView.setClipToPadding(false); scrollView.setPadding(0,0,0,AppUi.dp(c,12)); scrollView.addView(root);
    }
    private static LinearLayout sliderGroup(Context c,String label){
        LinearLayout g=new LinearLayout(c); g.setOrientation(LinearLayout.VERTICAL);
        TextView t=AppUi.sectionLabel(c,label); t.setTextSize(10); g.addView(t); return g;
    }
    private static TextView value(Context c,String text){
        TextView v=new TextView(c); v.setText(text); AppUi.styleValue(v); return v;
    }
    private static LinearLayout knobGroup(Context context, String title) {
        LinearLayout group = new LinearLayout(context);
        group.setOrientation(LinearLayout.VERTICAL);
        group.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView label = new TextView(context);
        label.setText(title.toUpperCase(java.util.Locale.ROOT));
        label.setTextColor(android.graphics.Color.rgb(208, 208, 208));
        label.setTextSize(9);
        label.setTypeface(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD);
        label.setGravity(Gravity.CENTER);
        group.addView(label, new LinearLayout.LayoutParams(-1, AppUi.dp(context, 16)));
        return group;
    }

    private static SeekBar slider(Context c,int max,int progress,String description){
        SeekBar b=new SeekBar(c); b.setMax(max); b.setProgress(progress); b.setContentDescription(description);
        b.setPadding(AppUi.dp(c,4),0,AppUi.dp(c,4),0); AppUi.tint(b); return b;
    }
    private static Button smallButton(Context c,String text){
        Button b=new Button(c); b.setText(text); b.setTextSize(10); b.setAllCaps(false); b.setTextColor(AppUi.TEXT);
        b.setPadding(AppUi.dp(c,3),0,AppUi.dp(c,3),0); b.setMinHeight(0); b.setMinimumHeight(0);
        b.setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.BOLD);
        b.setBackground(AppUi.ripple(c,AppUi.CONTROL,10,AppUi.CONTROL_BORDER)); return b;
    }

    /** Reorganiza os 16 canais sem deixar a GridLayout com parâmetros da orientação anterior. */
    public void updateTrackGridOrientation(Configuration cfg){
        int columns = 1;
        int childCount=trackGrid.getChildCount();
        View[] channelViews=new View[childCount];
        for(int i=0;i<childCount;i++) channelViews[i]=trackGrid.getChildAt(i);
        trackGrid.removeAllViews();
        trackGrid.setColumnCount(columns);
        trackGrid.setRowCount((childCount+columns-1)/columns);
        for(int i=0;i<childCount;i++){
            GridLayout.LayoutParams params=new GridLayout.LayoutParams(
                    GridLayout.spec(i/columns,1f),GridLayout.spec(i%columns,1f));
            params.width=0;
            params.height=GridLayout.LayoutParams.WRAP_CONTENT;
            params.setMargins(AppUi.dp(context,3),AppUi.dp(context,3),
                    AppUi.dp(context,3),AppUi.dp(context,3));
            trackGrid.addView(channelViews[i],params);
        }
        trackGrid.requestLayout();
    }
    public void showMidiActivity(int channel) { /* Não ocupa espaço no cabeçalho. */ }
    private static String noteName(int note){
        return new String[]{"C","C#","D","D#","E","F","F#","G","G#","A","A#","B"}[note%12]+(note/12-1);
    }
}