package com.jo.schedulewidget;
import android.Manifest; import android.content.*; import android.content.pm.PackageManager; import android.database.Cursor; import android.net.Uri; import android.provider.CalendarContract;
import java.util.*;
public class CalendarUtil {
    public static class Cal { public long id; public String name, account; public int access; public boolean primary; }
    public static class Event { public String title,location; public long id,begin,end,calId; public boolean allDay,holiday;
        public boolean hasLocation(){ return location!=null&&!location.trim().isEmpty(); } }
    public static boolean canRead(Context c){ return c.checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED; }
    public static boolean canWrite(Context c){ return c.checkSelfPermission(Manifest.permission.WRITE_CALENDAR)==PackageManager.PERMISSION_GRANTED; }
    public static List<Cal> calendars(Context c){
        List<Cal> out=new ArrayList<>(); if(!canRead(c)) return out;
        String[] proj={CalendarContract.Calendars._ID,CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,CalendarContract.Calendars.ACCOUNT_NAME,CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL,CalendarContract.Calendars.IS_PRIMARY};
        try(Cursor cur=c.getContentResolver().query(CalendarContract.Calendars.CONTENT_URI,proj,null,null,CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)){
            if(cur!=null) while(cur.moveToNext()){ Cal cal=new Cal(); cal.id=cur.getLong(0); cal.name=cur.getString(1); cal.account=cur.getString(2); cal.access=cur.getInt(3); cal.primary=cur.getInt(4)!=0; out.add(cal); }
        }catch(Exception e){}
        return out;
    }
    public static long defaultWriteCalendar(Context c){
        long saved=Prefs.writeCalendar(c); List<Cal> all=calendars(c);
        for(Cal cal:all) if(cal.id==saved&&cal.access>=500) return saved;
        for(Cal cal:all) if(cal.primary&&cal.access>=500) return cal.id;
        for(Cal cal:all) if(cal.access>=500) return cal.id;
        return -1;
    }
    public static List<Event> upcoming(Context c,int limit){
        List<Event> out=new ArrayList<>(); if(!canRead(c)) return out;
        long now=System.currentTimeMillis(); long begin=now-86400000L, end=now+90L*86400000L;
        Uri uri=CalendarContract.Instances.CONTENT_URI.buildUpon().appendPath(String.valueOf(begin)).appendPath(String.valueOf(end)).build();
        String[] proj={CalendarContract.Instances.TITLE,CalendarContract.Instances.BEGIN,CalendarContract.Instances.END,CalendarContract.Instances.ALL_DAY,CalendarContract.Instances.CALENDAR_ID,CalendarContract.Instances.EVENT_ID,CalendarContract.Instances.EVENT_LOCATION};
        Set<String> show=Prefs.showCalendars(c);
        try(Cursor cur=c.getContentResolver().query(uri,proj,null,null,CalendarContract.Instances.BEGIN+" ASC")){
            if(cur!=null) while(cur.moveToNext()&&out.size()<limit){
                long calId=cur.getLong(4); if(!show.isEmpty()&&!show.contains(String.valueOf(calId))) continue;
                Event e=new Event(); e.title=cur.getString(0); e.begin=cur.getLong(1); e.end=cur.getLong(2); e.allDay=cur.getInt(3)!=0; e.id=cur.getLong(5); e.calId=calId; e.location=cur.getString(6);
                if(e.end<=now) continue; if(e.title==null||e.title.trim().isEmpty()) e.title="(제목 없음)";
                out.add(e);
            }
        }catch(Exception e){}
        return out;
    }

    public static boolean isHolidayCalendar(String name){
        if(name==null) return false;
        String n=name.toLowerCase(Locale.ROOT);
        return name.contains("공휴일")||n.contains("holiday");
    }
    // Events overlapping [rangeBegin, rangeEnd), from show-calendars (all if none selected).
    public static List<Event> inRange(Context c,long rangeBegin,long rangeEnd){
        List<Event> out=new ArrayList<>(); if(!canRead(c)) return out;
        Map<Long,String> names=new HashMap<>();
        for(Cal cal:calendars(c)) names.put(cal.id,cal.name);
        Uri uri=CalendarContract.Instances.CONTENT_URI.buildUpon().appendPath(String.valueOf(rangeBegin)).appendPath(String.valueOf(rangeEnd)).build();
        String[] proj={CalendarContract.Instances.TITLE,CalendarContract.Instances.BEGIN,CalendarContract.Instances.END,CalendarContract.Instances.ALL_DAY,CalendarContract.Instances.CALENDAR_ID,CalendarContract.Instances.EVENT_ID,CalendarContract.Instances.EVENT_LOCATION};
        Set<String> show=Prefs.showCalendars(c);
        try(Cursor cur=c.getContentResolver().query(uri,proj,null,null,CalendarContract.Instances.BEGIN+" ASC")){
            if(cur!=null) while(cur.moveToNext()){
                long calId=cur.getLong(4); if(!show.isEmpty()&&!show.contains(String.valueOf(calId))) continue;
                Event e=new Event(); e.title=cur.getString(0); e.begin=cur.getLong(1); e.end=cur.getLong(2); e.allDay=cur.getInt(3)!=0; e.id=cur.getLong(5); e.calId=calId; e.location=cur.getString(6);
                e.holiday=isHolidayCalendar(names.get(calId));
                if(e.title==null||e.title.trim().isEmpty()) e.title="(제목 없음)";
                out.add(e);
            }
        }catch(Exception e){}
        return out;
    }
    public static boolean insertEvent(Context c, QuickParser.Result r){
        if(!canWrite(c)) return false; long calId=defaultWriteCalendar(c); if(calId<0) return false;
        ContentValues v=new ContentValues();
        v.put(CalendarContract.Events.CALENDAR_ID,calId);
        v.put(CalendarContract.Events.TITLE,QuickParser.withEmoji(r.title));
        if(r.location!=null&&!r.location.trim().isEmpty())
            v.put(CalendarContract.Events.EVENT_LOCATION,r.location.trim());
        if(r.hasTime){ long start=r.when.getTimeInMillis(); v.put(CalendarContract.Events.DTSTART,start); v.put(CalendarContract.Events.DTEND,start+3600000L); v.put(CalendarContract.Events.EVENT_TIMEZONE,TimeZone.getDefault().getID()); v.put(CalendarContract.Events.ALL_DAY,0); }
        else { Calendar utc=Calendar.getInstance(TimeZone.getTimeZone("UTC")); utc.clear(); utc.set(r.when.get(Calendar.YEAR),r.when.get(Calendar.MONTH),r.when.get(Calendar.DAY_OF_MONTH));
            v.put(CalendarContract.Events.DTSTART,utc.getTimeInMillis()); v.put(CalendarContract.Events.DTEND,utc.getTimeInMillis()+86400000L); v.put(CalendarContract.Events.EVENT_TIMEZONE,"UTC"); v.put(CalendarContract.Events.ALL_DAY,1); }
        try{ Uri u=c.getContentResolver().insert(CalendarContract.Events.CONTENT_URI,v); return u!=null; }catch(Exception e){ return false; }
    }
}
