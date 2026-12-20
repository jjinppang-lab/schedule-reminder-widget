package com.jo.schedulewidget;
import android.content.*;
import org.json.*;
import java.util.*;
public class ReminderStore {
    public static class Item { public long id; public String title; public long due; public boolean done; public long doneAt; }
    public static final long KEEP_DONE_MS=7L*24*60*60*1000;
    private static SharedPreferences p(Context c){ return c.getSharedPreferences("reminders",Context.MODE_PRIVATE); }
    private static List<Item> raw(Context c){
        List<Item> out=new ArrayList<>();
        try{ JSONArray a=new JSONArray(p(c).getString("items","[]"));
            for(int i=0;i<a.length();i++){ JSONObject o=a.getJSONObject(i); Item it=new Item();
                it.id=o.optLong("id"); it.title=o.optString("title"); it.due=o.optLong("due",0);
                it.done=o.optBoolean("done",false); it.doneAt=o.optLong("doneAt",0); out.add(it); }
        }catch(Exception e){}
        return out;
    }
    private static void save(Context c,List<Item> items){
        JSONArray a=new JSONArray();
        try{ for(Item it:items){ JSONObject o=new JSONObject(); o.put("id",it.id); o.put("title",it.title);
            o.put("due",it.due); o.put("done",it.done); o.put("doneAt",it.doneAt); a.put(o);} }catch(Exception e){}
        p(c).edit().putString("items",a.toString()).apply();
    }
    // Purges completed items older than 7 days; called on widget update / app open via list().
    public static synchronized List<Item> list(Context c){
        List<Item> out=raw(c);
        long cutoff=System.currentTimeMillis()-KEEP_DONE_MS;
        boolean changed=out.removeIf(it->it.done && it.doneAt>0 && it.doneAt<cutoff);
        if(changed) save(c,out);
        Collections.sort(out,(a,b)->{
            if(a.done!=b.done) return a.done?1:-1;               // completed sink to bottom
            if(a.done) return Long.compare(b.doneAt,a.doneAt);  // newest completed first
            if(a.due==0&&b.due!=0)return 1; if(a.due!=0&&b.due==0)return -1;
            int d=Long.compare(a.due,b.due); return d!=0?d:Long.compare(a.id,b.id);
        });
        return out;
    }
    public static synchronized int activeCount(Context c){ int n=0; for(Item it:list(c)) if(!it.done)n++; return n; }
    public static synchronized void add(Context c,String title,long due){ List<Item> l=raw(c); Item it=new Item();
        it.id=System.currentTimeMillis(); it.title=title; it.due=due; l.add(it); save(c,l); }
    public static synchronized void toggle(Context c,long id){ List<Item> l=raw(c);
        for(Item it:l) if(it.id==id){ it.done=!it.done; it.doneAt=it.done?System.currentTimeMillis():0; }
        save(c,l); }
    public static synchronized void remove(Context c,long id){ List<Item> l=raw(c); l.removeIf(it->it.id==id); save(c,l); }
}
