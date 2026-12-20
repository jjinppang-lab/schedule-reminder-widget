package com.jo.schedulewidget;
import android.appwidget.*; import android.content.*; import android.os.Bundle; import android.widget.RemoteViews;
public class QuickAddWidgetProvider extends AppWidgetProvider {
    public void onUpdate(Context c,AppWidgetManager m,int[] ids){ for(int id:ids) update(c,m,id); }
    public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle o){ update(c,m,id); }
    static void update(Context c,AppWidgetManager m,int id){
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_quick);
        Bundle opts=m.getAppWidgetOptions(id);
        v.setImageViewBitmap(R.id.bg,WidgetUtil.background(c,WidgetUtil.optW(opts),WidgetUtil.optH(opts)));
        v.setTextColor(R.id.quick_plus,WidgetUtil.textColor(c));
        v.setTextColor(R.id.quick_label,WidgetUtil.textColor(c));
        WidgetUtil.textSize(c,v,R.id.quick_plus,40); WidgetUtil.textSize(c,v,R.id.quick_label,14);
        // Same quick-entry popup (일정/리마인더 toggle) as the + buttons.
        v.setOnClickPendingIntent(R.id.root,WidgetUtil.quickIntent(c,"schedule",900+id));
        m.updateAppWidget(id,v);
    }
}
