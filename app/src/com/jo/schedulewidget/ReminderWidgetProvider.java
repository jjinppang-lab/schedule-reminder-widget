package com.jo.schedulewidget;
import android.app.PendingIntent; import android.appwidget.*; import android.content.*; import android.net.Uri; import android.os.Bundle; import android.widget.RemoteViews;
public class ReminderWidgetProvider extends AppWidgetProvider {
    public static final String ACTION_CHECK="com.jo.schedulewidget.CHECK_REMINDER";
    public void onReceive(Context c,Intent i){
        super.onReceive(c,i);
        if(ACTION_CHECK.equals(i.getAction())){
            if("open".equals(i.getStringExtra("kind"))){
                Intent main=new Intent(c,MainActivity.class);
                main.putExtra("screen","reminders");
                main.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
                try{ c.startActivity(main); }catch(Exception e){}
            } else { ReminderStore.toggle(c,i.getLongExtra("id",-1)); WidgetUtil.refreshAll(c); }
        }
    }
    public void onUpdate(Context c,AppWidgetManager m,int[] ids){ for(int id:ids) update(c,m,id); }
    public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle o){ update(c,m,id); }
    static void update(Context c,AppWidgetManager m,int id){
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_reminder);
        WidgetUtil.styleHeader(c,v,m.getAppWidgetOptions(id));
        int n=ReminderStore.activeCount(c);
        v.setTextViewText(R.id.header,n>0?"리마인더 · "+n+"개":"리마인더");
        v.setOnClickPendingIntent(R.id.add,WidgetUtil.quickIntent(c,"reminder",300+id));
        v.setOnClickPendingIntent(R.id.header,WidgetUtil.mainIntent(c,400+id,"reminders"));
        v.setOnClickPendingIntent(R.id.empty,WidgetUtil.mainIntent(c,450+id,"reminders"));
        Intent svc=new Intent(c,ReminderWidgetService.class);
        svc.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
        svc.setData(Uri.parse(svc.toUri(Intent.URI_INTENT_SCHEME)));
        v.setRemoteAdapter(R.id.list,svc);
        v.setEmptyView(R.id.list,R.id.empty);
        v.setTextViewText(R.id.empty,"리마인더 없음 · + 눌러 추가");
        Intent tpl=new Intent(c,ReminderWidgetProvider.class);
        tpl.setAction(ACTION_CHECK);
        tpl.setData(Uri.parse("reminder://check/"+id));
        PendingIntent pi=PendingIntent.getBroadcast(c,700+id,tpl,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE);
        v.setPendingIntentTemplate(R.id.list,pi);
        m.notifyAppWidgetViewDataChanged(id,R.id.list);
        m.updateAppWidget(id,v);
    }
}
