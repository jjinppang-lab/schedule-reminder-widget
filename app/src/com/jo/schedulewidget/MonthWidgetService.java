package com.jo.schedulewidget;
import android.content.*; import android.widget.*;
import java.util.*;
public class MonthWidgetService extends RemoteViewsService {
    public RemoteViewsFactory onGetViewFactory(Intent intent){
        return new Factory(getApplicationContext(),intent.getIntExtra("sel",0));
    }
    static class Factory implements RemoteViewsFactory {
        final Context c; final int sel; List<CalendarUtil.Event> items=new ArrayList<>();
        Factory(Context c,int sel){ this.c=c; this.sel=sel; }
        public void onCreate(){ load(); }
        public void onDataSetChanged(){ load(); }
        void load(){
            items=new ArrayList<>();
            int s=sel>0?sel:MonthWidgetProvider.dateKey(Calendar.getInstance());
            Calendar day=Calendar.getInstance(); day.clear(); day.set(s/10000,(s/100)%100-1,s%100);
            long begin=day.getTimeInMillis(), end=begin+86400000L;
            for(CalendarUtil.Event e:CalendarUtil.inRange(c,begin-86400000L,end+86400000L)){
                long eb,ee;
                if(e.allDay){
                    Calendar us=Calendar.getInstance(TimeZone.getTimeZone("UTC")); us.setTimeInMillis(e.begin);
                    Calendar ue=Calendar.getInstance(TimeZone.getTimeZone("UTC")); ue.setTimeInMillis(Math.max(e.begin,e.end-1));
                    Calendar ls=Calendar.getInstance(); ls.clear(); ls.set(us.get(Calendar.YEAR),us.get(Calendar.MONTH),us.get(Calendar.DAY_OF_MONTH));
                    Calendar le=Calendar.getInstance(); le.clear(); le.set(ue.get(Calendar.YEAR),ue.get(Calendar.MONTH),ue.get(Calendar.DAY_OF_MONTH));
                    eb=ls.getTimeInMillis(); ee=le.getTimeInMillis()+86400000L;
                } else { eb=e.begin; ee=Math.max(e.end,e.begin+1); }
                if(eb<end&&ee>begin) items.add(e);
            }
            Collections.sort(items,new Comparator<CalendarUtil.Event>(){
                public int compare(CalendarUtil.Event a,CalendarUtil.Event b){
                    if(a.allDay!=b.allDay) return a.allDay?-1:1;
                    return Long.compare(a.begin,b.begin);
                }
            });
        }
        public void onDestroy(){ items.clear(); }
        public int getCount(){ return items.size(); }
        public RemoteViews getViewAt(int pos){
            CalendarUtil.Event e=items.get(pos);
            RemoteViews row=new RemoteViews(c.getPackageName(),R.layout.row_month_event);
            String when;
            if(e.allDay) when="종일";
            else { Calendar cal=Calendar.getInstance(); cal.setTimeInMillis(e.begin);
                when=String.format(Locale.KOREA,"%02d:%02d",cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE)); }
            row.setTextViewText(R.id.when,when);
            row.setTextViewText(R.id.title,e.title);
            row.setTextColor(R.id.when,WidgetUtil.subColor(c));
            row.setTextColor(R.id.title,WidgetUtil.textColor(c));
            WidgetUtil.textSize(c,row,R.id.when,13); WidgetUtil.textSize(c,row,R.id.title,14);
            Intent fill=new Intent();
            fill.putExtra("eventId",e.id); fill.putExtra("begin",e.begin); fill.putExtra("end",e.end);
            row.setOnClickFillInIntent(R.id.row,fill);
            row.setOnClickFillInIntent(R.id.when,fill);
            row.setOnClickFillInIntent(R.id.title,fill);
            return row;
        }
        public RemoteViews getLoadingView(){ return null; }
        public int getViewTypeCount(){ return 1; }
        public long getItemId(int pos){ CalendarUtil.Event e=items.get(pos); return e.id*1000003L+e.begin/60000L; }
        public boolean hasStableIds(){ return false; }
    }
}
