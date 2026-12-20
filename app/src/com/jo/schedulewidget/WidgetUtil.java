package com.jo.schedulewidget;
import android.app.*; import android.appwidget.AppWidgetManager; import android.content.*; import android.graphics.*; import android.os.Bundle; import android.util.TypedValue; import android.widget.RemoteViews;
public class WidgetUtil {
    // Background bitmap is generated at the widget's actual dp size (x2 px)
    // so the corner radius setting is honored exactly: radius 0 = square.
    // No border/stroke is drawn.
    public static Bitmap background(Context c,int widthDp,int heightDp){
        int w=Math.max(80,Math.min(1200,widthDp*2));
        int h=Math.max(80,Math.min(1200,heightDp*2));
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888); Canvas cv=new Canvas(b);
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG); int alpha=(int)(Prefs.opacity(c)*2.55f);
        p.setColor(Prefs.themeBgColor(c,alpha));
        float rad=Prefs.radius(c)*2f;
        if(rad<=0){ cv.drawRect(0,0,w,h,p); }
        else { rad=Math.min(rad,Math.min(w,h)/2f); cv.drawRoundRect(new RectF(0,0,w,h),rad,rad,p); }
        return b;
    }
    public static Bitmap background(Context c){ return background(c,300,150); }
    static int optW(Bundle o){ int v=o==null?0:o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,0); return v>0?v:300; }
    static int optH(Bundle o){ int v=o==null?0:o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,0); return v>0?v:150; }
    public static float scaled(Context c,float baseSp){ return baseSp*Prefs.fontScale(c)/100f; }
    public static void textSize(Context c,RemoteViews v,int id,float baseSp){
        v.setTextViewTextSize(id,TypedValue.COMPLEX_UNIT_SP,scaled(c,baseSp));
    }
    public static int textColor(Context c){ return Prefs.textColor(c); }
    public static int subColor(Context c){ return Prefs.subTextColor(c); }
    public static int dimColor(Context c){ return Prefs.dimTextColor(c); }
    public static PendingIntent quickIntent(Context c,String mode,int code){
        Intent i=new Intent(c,QuickEntryActivity.class); i.putExtra("mode",mode); i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS);
        return PendingIntent.getActivity(c,code,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    public static PendingIntent mainIntent(Context c,int code){ return mainIntent(c,code,null); }
    public static PendingIntent mainIntent(Context c,int code,String screen){
        Intent i=new Intent(c,MainActivity.class); i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if(screen!=null){ i.putExtra("screen",screen); i.setData(android.net.Uri.parse("schedulewidget://main/"+screen)); }
        return PendingIntent.getActivity(c,code,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    public static void refreshAll(Context c){
        AppWidgetManager m=AppWidgetManager.getInstance(c);
        for(Class<?> cls:new Class<?>[]{ScheduleWidgetProvider.class,ReminderWidgetProvider.class,QuickAddWidgetProvider.class,MonthWidgetProvider.class}){
            int[] ids=m.getAppWidgetIds(new ComponentName(c,cls));
            Intent i=new Intent(c,cls); i.setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE); i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS,ids);
            c.sendBroadcast(i);
            if(cls==ScheduleWidgetProvider.class||cls==ReminderWidgetProvider.class) m.notifyAppWidgetViewDataChanged(ids,R.id.list);
        }
    }
    public static void styleHeader(Context c,RemoteViews v){ styleHeader(c,v,null); }
    public static void styleHeader(Context c,RemoteViews v,Bundle opts){
        v.setImageViewBitmap(R.id.bg,background(c,optW(opts),optH(opts)));
        v.setTextColor(R.id.header,textColor(c)); v.setTextColor(R.id.add,textColor(c)); v.setTextColor(R.id.empty,subColor(c));
        textSize(c,v,R.id.header,15); textSize(c,v,R.id.add,22); textSize(c,v,R.id.empty,13);
    }
}
