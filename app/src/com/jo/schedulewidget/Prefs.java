package com.jo.schedulewidget;
import android.content.*; import android.graphics.Color;
import java.util.*;
public class Prefs {
    public static SharedPreferences get(Context c){ return c.getSharedPreferences("settings", Context.MODE_PRIVATE); }
    public static int opacity(Context c){ return get(c).getInt("opacity",55); }
    public static int radius(Context c){ return get(c).getInt("radius",24); }
    public static boolean lightText(Context c){ return get(c).getBoolean("lightText",true); }
    public static int fontScale(Context c){ return Math.max(80,Math.min(130,get(c).getInt("fontScale",100))); }
    public static long writeCalendar(Context c){ return get(c).getLong("writeCalendar",-1); }
    public static Set<String> showCalendars(Context c){ return get(c).getStringSet("showCalendars", new HashSet<String>()); }

    // Color themes: name, bg R,G,B, lightText default. Last = transparent (no bg).
    public static final String[] THEME_NAMES={"회색 유리","검정","크림","세이지","네이비","버건디","모래","투명","화이트","사용자 지정"};
    public static final int[][] THEME_BG={{110,115,122},{18,18,20},{237,230,214},{150,168,150},{32,44,74},{96,34,44},{205,190,165},{0,0,0},{255,255,255},{110,115,122}};
    public static final boolean[] THEME_LIGHT={true,true,false,false,true,true,false,true,false,true};
    public static final int THEME_TRANSPARENT=7;
    public static final int THEME_CUSTOM=9;
    public static int theme(Context c){ return Math.max(0,Math.min(THEME_NAMES.length-1,get(c).getInt("theme",0))); }
    public static boolean transparentTheme(Context c){ return theme(c)==THEME_TRANSPARENT; }
    public static boolean customTheme(Context c){ return theme(c)==THEME_CUSTOM; }
    public static int customBg(Context c){ return get(c).getInt("customBg",Color.rgb(110,115,122)); }
    public static int customText(Context c){ return get(c).getInt("customText",Color.WHITE); }
    public static int themeBgColor(Context c,int alpha){
        if(transparentTheme(c)) return Color.TRANSPARENT;
        if(customTheme(c)){ int col=customBg(c); return Color.argb(alpha,Color.red(col),Color.green(col),Color.blue(col)); }
        int[] rgb=THEME_BG[theme(c)]; return Color.argb(alpha,rgb[0],rgb[1],rgb[2]);
    }
    public static int textColor(Context c){
        if(customTheme(c)) return customText(c);
        return lightText(c)?Color.WHITE:Color.rgb(25,25,28);
    }
    public static int subTextColor(Context c){
        if(customTheme(c)){ int col=customText(c); return Color.argb(205,Color.red(col),Color.green(col),Color.blue(col)); }
        return lightText(c)?Color.rgb(232,232,232):Color.rgb(70,70,75);
    }
    public static int dimTextColor(Context c){
        int col=textColor(c); return Color.argb(150,Color.red(col),Color.green(col),Color.blue(col));
    }
}
