package com.rodolphofriedrich.fluidsynth;

import android.content.Context;
import android.content.SharedPreferences;

/** Persistência dos geradores avançados inspirados no CS-80, por canal interno. */
public final class Cs80TimbreSettingsStore {
    public static final int PARAM_COUNT=16;
    private static final String PREFS="cs80_timbre_settings_v1";
    private static final float[] DEFAULTS={0f,0f,0f,0f,0.01f,0.1f,100f,0.1f,0f,0f,0f,0f,0f,0f,8.176f,0f};
    private static final float[] MIN={0f,0f,0f,0f,0.001f,0.001f,0f,0.001f,-12000f,-2400f,-12000f,-960f,0f,0f,0.1f,0f};
    private static final float[] MAX={5f,5f,5f,5f,10f,10f,100f,10f,12000f,2400f,12000f,960f,5f,5f,20f,1200f};
    private Cs80TimbreSettingsStore(){}
    public static float[] defaults(){return DEFAULTS.clone();}
    public static boolean hasSaved(Context c,int channel){
        check(channel); SharedPreferences p=prefs(c); String prefix="channel_"+channel+"_param_";
        for(int i=0;i<PARAM_COUNT;i++)if(p.contains(prefix+i))return true;
        return false;
    }
    public static float clamp(int i,float v){
        if(i<0||i>=PARAM_COUNT)throw new IllegalArgumentException("Parâmetro CS-80 inválido");
        if(Float.isNaN(v)||Float.isInfinite(v))return DEFAULTS[i];
        return Math.max(MIN[i],Math.min(MAX[i],v));
    }
    public static float[] load(Context c,int channel){
        check(channel); SharedPreferences p=prefs(c); float[] r=new float[PARAM_COUNT];
        for(int i=0;i<PARAM_COUNT;i++)r[i]=clamp(i,p.getFloat(key(channel,i),DEFAULTS[i]));
        return r;
    }
    public static void save(Context c,int channel,float[] values){
        check(channel); if(values==null||values.length<PARAM_COUNT)throw new IllegalArgumentException("Configuração CS-80 incompleta");
        SharedPreferences.Editor e=prefs(c).edit(); for(int i=0;i<PARAM_COUNT;i++)e.putFloat(key(channel,i),clamp(i,values[i])); e.apply();
    }
    private static String key(int c,int i){return "channel_"+c+"_param_"+i;}
    private static SharedPreferences prefs(Context c){return c.getApplicationContext().getSharedPreferences(PREFS,Context.MODE_PRIVATE);}
    private static void check(int c){if(c<0||c>=16)throw new IllegalArgumentException("Canal MIDI inválido: "+c);}
}
