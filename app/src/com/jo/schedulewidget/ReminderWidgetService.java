package com.jo.schedulewidget;
import android.content.*; import android.graphics.Paint; import android.view.View; import android.widget.*;
import java.util.*;
public class ReminderWidgetService extends RemoteViewsService {
    public RemoteViewsFactory onGetViewFactory(Intent intent){ return new Factory(getApplicationContext()); }
    static class Factory implements RemoteViewsFactory {
        final Context c; List<ReminderStore.Item> items=new ArrayList<>();
        Factory(Context c){ this.c=c; }
        public void onCreate(){ load(); }
        public void onDataSetChanged(){ load(); }
        void load(){ items=ReminderStore.list(c); }
        public void onDestroy(){ items.clear(); }
        public int getCount(){ return items.size(); }
        public RemoteViews getViewAt(int pos){
            ReminderStore.Item it=items.get(pos);
            RemoteViews row=new RemoteViews(c.getPackageName(),R.layout.row_reminder);
            row.setTextViewText(R.id.title,it.title);
            row.setTextViewText(R.id.check,it.done?"☑":"☐");
            row.setInt(R.id.title,"setPaintFlags",it.done?(Paint.STRIKE_THRU_TEXT_FLAG|Paint.ANTI_ALIAS_FLAG):Paint.ANTI_ALIAS_FLAG);
            String due="";
            if(it.due>0){ Calendar cal=Calendar.getInstance(); cal.setTimeInMillis(it.due);
                due=(cal.get(Calendar.MONTH)+1)+"/"+cal.get(Calendar.DAY_OF_MONTH); }
            row.setTextViewText(R.id.due,due);
            row.setViewVisibility(R.id.due,due.isEmpty()?View.GONE:View.VISIBLE);
            row.setTextColor(R.id.check,it.done?WidgetUtil.dimColor(c):WidgetUtil.textColor(c));
            row.setTextColor(R.id.title,it.done?WidgetUtil.dimColor(c):WidgetUtil.textColor(c));
            row.setTextColor(R.id.due,WidgetUtil.subColor(c));
            WidgetUtil.textSize(c,row,R.id.check,20); WidgetUtil.textSize(c,row,R.id.title,14); WidgetUtil.textSize(c,row,R.id.due,11);
            Intent fill=new Intent(); fill.putExtra("id",it.id); fill.putExtra("kind","check");
            row.setOnClickFillInIntent(R.id.check,fill);
            Intent fill2=new Intent(); fill2.putExtra("id",it.id); fill2.putExtra("kind","open");
            row.setOnClickFillInIntent(R.id.title,fill2);
            row.setOnClickFillInIntent(R.id.due,fill2);
            row.setOnClickFillInIntent(R.id.row,fill2);
            return row;
        }
        public RemoteViews getLoadingView(){ return null; }
        public int getViewTypeCount(){ return 1; }
        public long getItemId(int pos){ return items.get(pos).id; }
        public boolean hasStableIds(){ return true; }
    }
}
