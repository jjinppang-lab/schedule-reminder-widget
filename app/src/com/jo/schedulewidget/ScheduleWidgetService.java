package com.jo.schedulewidget;
import android.content.*; import android.widget.*;
import java.util.*;
public class ScheduleWidgetService extends RemoteViewsService {
    public RemoteViewsFactory onGetViewFactory(Intent intent){ return new Factory(getApplicationContext()); }
    static class Factory implements RemoteViewsFactory {
        final Context c; List<Object> items=new ArrayList<>();
        Factory(Context c){ this.c=c; }
        public void onCreate(){ load(); }
        public void onDataSetChanged(){ load(); }
        static Calendar eventCal(CalendarUtil.Event e){
            Calendar cal=Calendar.getInstance(e.allDay?TimeZone.getTimeZone("UTC"):TimeZone.getDefault());
            cal.setTimeInMillis(e.begin);
            return cal;
        }
        static int dateKey(Calendar cal){
            return cal.get(Calendar.YEAR)*10000+(cal.get(Calendar.MONTH)+1)*100+cal.get(Calendar.DAY_OF_MONTH);
        }
        static String dateHeader(Calendar cal){
            String[] wd={"일","월","화","수","목","금","토"};
            Calendar today=Calendar.getInstance();
            Calendar day=Calendar.getInstance();
            day.clear();
            day.set(cal.get(Calendar.YEAR),cal.get(Calendar.MONTH),cal.get(Calendar.DAY_OF_MONTH));
            Calendar base=Calendar.getInstance();
            base.clear();
            base.set(today.get(Calendar.YEAR),today.get(Calendar.MONTH),today.get(Calendar.DAY_OF_MONTH));
            long diffDays=Math.round((day.getTimeInMillis()-base.getTimeInMillis())/86400000.0);
            StringBuilder sb=new StringBuilder();
            if(diffDays==0) sb.append("오늘 ");
            else if(diffDays==1) sb.append("내일 ");
            if(cal.get(Calendar.YEAR)!=today.get(Calendar.YEAR)) sb.append(cal.get(Calendar.YEAR)).append("년 ");
            sb.append(cal.get(Calendar.MONTH)+1).append("/").append(cal.get(Calendar.DAY_OF_MONTH));
            sb.append(" (").append(wd[cal.get(Calendar.DAY_OF_WEEK)-1]).append(")");
            return sb.toString();
        }
        void load(){
            items=new ArrayList<>();
            for(CalendarUtil.Event e:CalendarUtil.upcoming(c,30)){
                items.add(e);
            }
        }
        public void onDestroy(){ items.clear(); }
        public int getCount(){ return items.size(); }
        public RemoteViews getViewAt(int pos){
            CalendarUtil.Event e=(CalendarUtil.Event)items.get(pos);
            RemoteViews row=new RemoteViews(c.getPackageName(),R.layout.row_schedule);
            Calendar cal=eventCal(e);
            String when=e.allDay?"종일":String.format(Locale.KOREA,"%02d:%02d",cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE));
            row.setTextViewText(R.id.date,dateHeader(cal));
            row.setTextViewText(R.id.when,when);
            row.setTextViewText(R.id.title,e.title);
            row.setTextColor(R.id.date,WidgetUtil.textColor(c));
            row.setTextColor(R.id.title,WidgetUtil.textColor(c));
            row.setTextColor(R.id.when,WidgetUtil.subColor(c));
            WidgetUtil.textSize(c,row,R.id.date,15); WidgetUtil.textSize(c,row,R.id.when,13); WidgetUtil.textSize(c,row,R.id.title,14);
            // B 방식: 장소는 제목 아래 작은 흐린 줄. 없으면 줄 자체를 없앤다.
            if(e.hasLocation()){
                row.setViewVisibility(R.id.location,android.view.View.VISIBLE);
                row.setTextViewText(R.id.location,"📍 "+e.location.trim());
            } else {
                row.setViewVisibility(R.id.location,android.view.View.GONE);
                row.setTextViewText(R.id.location,"");
            }
            row.setTextColor(R.id.location,WidgetUtil.subColor(c));
            WidgetUtil.textSize(c,row,R.id.location,12);
            // row tap opens the event in the calendar app (via OpenEventActivity template)
            Intent fill=new Intent();
            fill.putExtra("eventId",e.id); fill.putExtra("begin",e.begin); fill.putExtra("end",e.end);
            row.setOnClickFillInIntent(R.id.row,fill);
            row.setOnClickFillInIntent(R.id.date,fill);
            row.setOnClickFillInIntent(R.id.when,fill);
            row.setOnClickFillInIntent(R.id.title,fill);
            row.setOnClickFillInIntent(R.id.location,fill);
            return row;
        }
        public RemoteViews getLoadingView(){ return null; }
        public int getViewTypeCount(){ return 1; }
        public long getItemId(int pos){ CalendarUtil.Event e=(CalendarUtil.Event)items.get(pos); return e.id*1000003L+e.begin/60000L; }
        public boolean hasStableIds(){ return false; }
    }
}
