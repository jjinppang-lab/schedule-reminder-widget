package com.jo.schedulewidget;
import android.app.PendingIntent; import android.appwidget.*; import android.content.*; import android.net.Uri; import android.os.Bundle; import android.widget.RemoteViews;
import java.util.*;
public class ScheduleWidgetProvider extends AppWidgetProvider {
    public void onUpdate(Context c,AppWidgetManager m,int[] ids){ for(int id:ids) update(c,m,id); }
    public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle o){ update(c,m,id); }
    static void update(Context c,AppWidgetManager m,int id){
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_schedule);
        WidgetUtil.styleHeader(c,v,m.getAppWidgetOptions(id));
        v.setTextViewText(R.id.header,"남은 일정");
        v.setOnClickPendingIntent(R.id.add,WidgetUtil.quickIntent(c,"schedule",100+id));
        v.setOnClickPendingIntent(R.id.header,WidgetUtil.mainIntent(c,200+id));
        Intent svc=new Intent(c,ScheduleWidgetService.class);
        svc.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
        svc.setData(Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME)));
        v.setRemoteAdapter(R.id.list,svc);
        v.setEmptyView(R.id.list,R.id.empty);
        v.setTextViewText(R.id.empty,CalendarUtil.canRead(c)?"남은 일정 없음 · + 눌러 추가":"캘린더 권한 필요 · 눌러서 설정");
        v.setOnClickPendingIntent(R.id.empty,WidgetUtil.mainIntent(c,250+id));
        Intent tpl=new Intent(c,OpenEventActivity.class);
        tpl.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi=PendingIntent.getActivity(c,600+id,tpl,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE);
        v.setPendingIntentTemplate(R.id.list,pi);
        m.notifyAppWidgetViewDataChanged(id,R.id.list);
        m.updateAppWidget(id,v);
    }
}
