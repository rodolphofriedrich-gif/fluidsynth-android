package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.Locale;

/** Controles CS-80-inspired mapeados para geradores reais do FluidSynth/SF2. */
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
        root.setPadding(AppUi.dp(context,14),AppUi.dp(context,14),AppUi.dp(context,14),AppUi.dp(context,14));
        root.setBackground(AppUi.rounded(context,AppUi.PANEL,10,AppUi.BORDER));
        TextView heading = new TextView(context);
        heading.setText("SÍNTESE AVANÇADA  ·  CS-80 INSPIRED");
        heading.setTextColor(VisualTheme.ACCENT); heading.setTextSize(11);
        heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD); heading.setLetterSpacing(0.04f);
        root.addView(heading);
        TextView hint = new TextView(context);
        hint.setText("Os valores iniciais são neutros e preservam o preset SF2. Ajustes de envelope e LFO são relativos ao padrão do editor.");
        hint.setTextColor(AppUi.MUTED); hint.setTextSize(10);
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1,-2);
        hp.topMargin=AppUi.dp(context,4); root.addView(hint,hp);
        addSection("ENVELOPE DE AMPLITUDE (VCA)",0,2);
        addSection("ENVELOPE DE MODULAÇÃO (VCF / PITCH)",2,10);
        addSection("DESTINOS DO LFO",10,12);
        addSection("LFO E VIBRATO",12,16);
        bindValues(values);
    }
    public android.view.View view(){return root;}
    public void setListener(Listener listener){this.listener=listener;}
    public void setChannel(int channel,float[] newValues){this.channel=Math.max(0,Math.min(15,channel));bindValues(newValues);}
    private void addSection(String title,int start,int end){
        TextView section=new TextView(context); section.setText(title); section.setTextColor(AppUi.TEXT);
        section.setTextSize(10); section.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2); sp.topMargin=AppUi.dp(context,14);
        root.addView(section,sp);
        for(int i=start;i<end;i++){
            final int index=i;
            LinearLayout row=new LinearLayout(context); row.setOrientation(LinearLayout.VERTICAL);
            row.setPadding(0,AppUi.dp(context,5),0,AppUi.dp(context,3));
            LinearLayout labels=new LinearLayout(context); labels.setGravity(Gravity.CENTER_VERTICAL);
            TextView name=new TextView(context); name.setText(NAMES[i]); name.setTextColor(AppUi.TEXT); name.setTextSize(10);
            labels.addView(name,new LinearLayout.LayoutParams(0,-2,1f));
            TextView number=new TextView(context); number.setTextColor(VisualTheme.ACCENT); number.setTextSize(10);
            number.setTypeface(Typeface.DEFAULT,Typeface.BOLD); number.setGravity(Gravity.END); valuesText[i]=number;
            labels.addView(number); row.addView(labels);
            SeekBar bar=new SeekBar(context); bar.setMax(1000); bars[i]=bar;
            row.addView(bar,new LinearLayout.LayoutParams(-1,AppUi.dp(context,30))); root.addView(row);
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                @Override public void onProgressChanged(SeekBar b,int progress,boolean fromUser){
                    if(binding||!fromUser)return; values[index]=fromProgress(index,progress); updateValue(index);
                    if(listener!=null)listener.onChanged(channel,values.clone(),true);
                }
                @Override public void onStartTrackingTouch(SeekBar b){}
                @Override public void onStopTrackingTouch(SeekBar b){if(listener!=null)listener.onChanged(channel,values.clone(),false);}
            });
        }
    }
    private void bindValues(float[] source){
        binding=true; float[] safe=source==null||source.length<Cs80TimbreSettingsStore.PARAM_COUNT?Cs80TimbreSettingsStore.defaults():source;
        for(int i=0;i<Cs80TimbreSettingsStore.PARAM_COUNT;i++){values[i]=Cs80TimbreSettingsStore.clamp(i,safe[i]);bars[i].setProgress(toProgress(i,values[i]));updateValue(i);}
        binding=false;
    }
    private int toProgress(int i,float v){
        float n=LOG[i]?(float)(Math.log(Math.max(MIN[i],v)/MIN[i])/Math.log(MAX[i]/MIN[i])):(v-MIN[i])/(MAX[i]-MIN[i]);
        return Math.max(0,Math.min(1000,Math.round(n*1000f)));
    }
    private float fromProgress(int i,int p){
        float n=p/1000f; return LOG[i]?(float)(MIN[i]*Math.pow(MAX[i]/MIN[i],n)):MIN[i]+(MAX[i]-MIN[i])*n;
    }
    private void updateValue(int i){
        float v=values[i]; String f;
        if(i==8||i==9||i==10)f=String.format(Locale.getDefault(),"%.0f cents",v);
        else if(i==11)f=String.format(Locale.getDefault(),"%.0f cb",v);
        else if(i==6)f=String.format(Locale.getDefault(),"%.0f%%",v);
        else if(i==15)f=String.format(Locale.getDefault(),"%.0f cents",v);
        else if(i==14)f=String.format(Locale.getDefault(),"%.2f Hz",v);
        else f=String.format(Locale.getDefault(),"%.3f s",v);
        valuesText[i].setText(f); bars[i].setContentDescription(NAMES[i]+": "+f);
    }
}
