package com.jo.schedulewidget;
import android.app.PendingIntent; import android.appwidget.*; import android.content.*; import android.graphics.*; import android.net.Uri; import android.os.Bundle; import android.widget.RemoteViews;
import java.util.*;

// v2.1: the whole month+agenda is rendered as ONE bitmap, with a slim
// transparent overlay (67 views) for taps. v2.0 had 245 views and sent
// 42 separate cell bitmaps in one RemoteViews parcel, which exceeded the
// host/Binder limits and showed "위젯을 추가할 수 없습니다" in Mango.
public class MonthWidgetProvider extends AppWidgetProvider {
    public static final String ACT_PREV="com.jo.schedulewidget.MONTH_PREV";
    public static final String ACT_NEXT="com.jo.schedulewidget.MONTH_NEXT";
    public static final String ACT_SELECT="com.jo.schedulewidget.MONTH_SELECT";
    public static final String ACT_TODAY="com.jo.schedulewidget.MONTH_TODAY";
    static final int[] CELL={R.id.cell0,R.id.cell1,R.id.cell2,R.id.cell3,R.id.cell4,R.id.cell5,R.id.cell6,R.id.cell7,R.id.cell8,R.id.cell9,R.id.cell10,R.id.cell11,R.id.cell12,R.id.cell13,R.id.cell14,R.id.cell15,R.id.cell16,R.id.cell17,R.id.cell18,R.id.cell19,R.id.cell20,R.id.cell21,R.id.cell22,R.id.cell23,R.id.cell24,R.id.cell25,R.id.cell26,R.id.cell27,R.id.cell28,R.id.cell29,R.id.cell30,R.id.cell31,R.id.cell32,R.id.cell33,R.id.cell34,R.id.cell35,R.id.cell36,R.id.cell37,R.id.cell38,R.id.cell39,R.id.cell40,R.id.cell41};
    static final int[] AGENDA={R.id.agenda0,R.id.agenda1,R.id.agenda2,R.id.agenda3};
    static final int[] LOC={R.id.loc0,R.id.loc1,R.id.loc2,R.id.loc3};
    // Agenda geometry (dp), shared by bitmap render + tap overlay:
    // title row 24, optional location row 18 under it (B 방식).
    static final float AGENDA_ROW_H=24f, AGENDA_LOC_H=18f;
    static float agendaBlockH(CalendarUtil.Event e){ return AGENDA_ROW_H+(e.hasLocation()?AGENDA_LOC_H:0f); }
    // How many day events fit the agenda pane at this widget height,
    // reserving one row for "+n개 더" when some are hidden. At least 1.
    static int agendaShown(List<CalendarUtil.Event> dayItems,int heightDp){
        if(dayItems.isEmpty()) return 0;
        float avail=heightDp-76f; // pad 12 + header 32 + spacer 20 + pad 12
        int max=Math.min(dayItems.size(),4);
        for(int shown=max;shown>=1;shown--){
            float total=0f;
            for(int i=0;i<shown;i++) total+=agendaBlockH(dayItems.get(i));
            if(dayItems.size()>shown) total+=AGENDA_ROW_H;
            if(total<=avail||shown==1) return shown;
        }
        return 1;
    }

    public void onUpdate(Context c,AppWidgetManager m,int[] ids){ for(int id:ids) update(c,m,id); }
    public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle o){ update(c,m,id); }
    public void onDeleted(Context c,int[] ids){
        SharedPreferences.Editor e=Prefs.get(c).edit();
        for(int id:ids){ e.remove("month_"+id); e.remove("sel_"+id); e.remove("lastToday_"+id); e.remove("followToday_"+id); }
        e.apply();
    }
    public void onReceive(Context c,Intent intent){
        super.onReceive(c,intent);
        String a=intent.getAction(); if(a==null) return;
        int id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1); if(id<0) return;
        SharedPreferences p=Prefs.get(c);
        if(ACT_PREV.equals(a)||ACT_NEXT.equals(a)){
            int cur=storedMonth(c,id); int delta=ACT_PREV.equals(a)?-1:1;
            p.edit().putInt("month_"+id,cur+delta).apply();
        } else if(ACT_SELECT.equals(a)){
            int sel=intent.getIntExtra("sel",0); if(sel<=0) return;
            // Tapping today (re)starts following today; tapping any
            // other date is a deliberate pick kept across midnight.
            p.edit().putInt("sel_"+id,sel)
                    .putBoolean("followToday_"+id,sel==dateKey(Calendar.getInstance()))
                    .apply();
        } else if(ACT_TODAY.equals(a)){
            Calendar now=Calendar.getInstance();
            p.edit().putInt("sel_"+id,dateKey(now))
                    .putInt("month_"+id,monthKey(now.get(Calendar.YEAR),now.get(Calendar.MONTH)))
                    .putBoolean("followToday_"+id,true)
                    .apply();
        } else return;
        update(c,AppWidgetManager.getInstance(c),id);
    }
    static int monthKey(int year,int month0){ return year*12+month0; }
    static int storedMonth(Context c,int id){
        Calendar now=Calendar.getInstance();
        return Prefs.get(c).getInt("month_"+id,monthKey(now.get(Calendar.YEAR),now.get(Calendar.MONTH)));
    }
    static int dateKey(Calendar cal){ return cal.get(Calendar.YEAR)*10000+(cal.get(Calendar.MONTH)+1)*100+cal.get(Calendar.DAY_OF_MONTH); }
    static int storedSel(Context c,int id){
        return Prefs.get(c).getInt("sel_"+id,dateKey(Calendar.getInstance()));
    }
    static PendingIntent broadcast(Context c,String action,int id,int extraSel,int code){
        Intent i=new Intent(c,MonthWidgetProvider.class); i.setAction(action);
        i.putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
        if(extraSel>0) i.putExtra("sel",extraSel);
        i.setData(Uri.parse("schedulewidget://month/"+action+"/"+id+"/"+extraSel));
        return PendingIntent.getBroadcast(c,code,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    static PendingIntent eventIntent(Context c,CalendarUtil.Event e,int code){
        Intent i=new Intent(c,OpenEventActivity.class);
        i.putExtra("eventId",e.id); i.putExtra("begin",e.begin); i.putExtra("end",e.end);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        i.setData(Uri.parse("schedulewidget://event/"+e.id+"/"+e.begin));
        return PendingIntent.getActivity(c,code,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    // Right-pane background tap: open calendar app at the selected date.
    // Reuses OpenEventActivity trampoline with no eventId, so it tries
    // content://com.android.calendar/time/<begin>, then calendar launch.
    static PendingIntent calendarDateIntent(Context c,long selMillis,int code){
        Intent i=new Intent(c,OpenEventActivity.class);
        i.putExtra("eventId",-1L); i.putExtra("begin",selMillis); i.putExtra("end",selMillis);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        i.setData(Uri.parse("schedulewidget://calendar-date/"+selMillis));
        return PendingIntent.getActivity(c,code,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }

    // Events overlapping the selected day, all-day first (same rule as v2.0 service).
    static List<CalendarUtil.Event> dayEvents(Context c,int sel){
        List<CalendarUtil.Event> items=new ArrayList<>();
        Calendar day=Calendar.getInstance(); day.clear(); day.set(sel/10000,(sel/100)%100-1,sel%100);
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
        return items;
    }

    static void update(Context c,AppWidgetManager m,int id){
        try{ updateInner(c,m,id); }
        catch(Exception ex){
            // Never leave a dead black box: fall back to a plain tappable view.
            try{
                RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_month);
                v.setImageViewBitmap(R.id.bg,WidgetUtil.background(c,300,150));
                v.setOnClickPendingIntent(R.id.monthTitle,WidgetUtil.mainIntent(c,20002+id*100));
                v.setOnClickPendingIntent(R.id.prevMonth,broadcast(c,ACT_PREV,id,0,20000+id*100));
                v.setOnClickPendingIntent(R.id.todayBtn,broadcast(c,ACT_TODAY,id,0,20006+id*100));
                v.setOnClickPendingIntent(R.id.nextMonth,broadcast(c,ACT_NEXT,id,0,20001+id*100));
                m.updateAppWidget(id,v);
            }catch(Exception ignored){}
        }
    }

    static void updateInner(Context c,AppWidgetManager m,int id){
        Bundle opts=m.getAppWidgetOptions(id);
        int widthDp=Math.max(250,WidgetUtil.optW(opts));
        int heightDp=Math.max(150,WidgetUtil.optH(opts));
        Calendar today=Calendar.getInstance(); int todayKey=dateKey(today);
        // v2.6: on the first update after the date changes, a selection
        // that was following today (sat on the previous today) moves to
        // today; a deliberately picked date stays. See MonthTodayLogic.
        SharedPreferences prefs=Prefs.get(c);
        MonthTodayLogic.Result resolved=MonthTodayLogic.resolve(
                storedSel(c,id),storedMonth(c,id),
                prefs.getInt("lastToday_"+id,0),
                prefs.contains("followToday_"+id),
                prefs.getBoolean("followToday_"+id,false),
                todayKey);
        if(resolved.autoMoved||resolved.lastSeen!=prefs.getInt("lastToday_"+id,0)
                ||!prefs.contains("followToday_"+id)){
            prefs.edit().putInt("sel_"+id,resolved.sel)
                    .putInt("month_"+id,resolved.month)
                    .putInt("lastToday_"+id,resolved.lastSeen)
                    .putBoolean("followToday_"+id,resolved.follow)
                    .apply();
        }
        int mk=resolved.month; int year=mk/12, month0=mk%12;
        int sel=resolved.sel;
        String[] wd={"일","월","화","수","목","금","토"};

        Calendar first=Calendar.getInstance(); first.clear(); first.set(year,month0,1);
        Calendar gridStart=(Calendar)first.clone(); gridStart.add(Calendar.DAY_OF_MONTH,-(first.get(Calendar.DAY_OF_WEEK)-1));
        Calendar gridEnd=(Calendar)gridStart.clone(); gridEnd.add(Calendar.DAY_OF_MONTH,42);
        Map<Integer,Integer> dotCount=new HashMap<>(); Set<Integer> holidayDays=new HashSet<>();
        for(CalendarUtil.Event e:CalendarUtil.inRange(c,gridStart.getTimeInMillis()-86400000L,gridEnd.getTimeInMillis()+86400000L)){
            Calendar s,eCal;
            if(e.allDay){
                Calendar us=Calendar.getInstance(TimeZone.getTimeZone("UTC")); us.setTimeInMillis(e.begin);
                Calendar ue=Calendar.getInstance(TimeZone.getTimeZone("UTC")); ue.setTimeInMillis(Math.max(e.begin,e.end-1));
                s=Calendar.getInstance(); s.clear(); s.set(us.get(Calendar.YEAR),us.get(Calendar.MONTH),us.get(Calendar.DAY_OF_MONTH));
                eCal=Calendar.getInstance(); eCal.clear(); eCal.set(ue.get(Calendar.YEAR),ue.get(Calendar.MONTH),ue.get(Calendar.DAY_OF_MONTH));
            } else {
                s=Calendar.getInstance(); s.setTimeInMillis(e.begin); s.set(Calendar.HOUR_OF_DAY,0); s.set(Calendar.MINUTE,0); s.set(Calendar.SECOND,0); s.set(Calendar.MILLISECOND,0);
                eCal=Calendar.getInstance(); eCal.setTimeInMillis(Math.max(e.begin,e.end-1)); eCal.set(Calendar.HOUR_OF_DAY,0); eCal.set(Calendar.MINUTE,0); eCal.set(Calendar.SECOND,0); eCal.set(Calendar.MILLISECOND,0);
            }
            for(Calendar d=(Calendar)s.clone();!d.after(eCal);d.add(Calendar.DAY_OF_MONTH,1)){
                int k=dateKey(d);
                dotCount.put(k,Math.min(3,(dotCount.containsKey(k)?dotCount.get(k):0)+1));
                if(e.holiday&&e.allDay) holidayDays.add(k);
                if(dotCount.size()>80) break;
            }
        }
        List<CalendarUtil.Event> dayItems=dayEvents(c,sel);
        Calendar selCal=Calendar.getInstance(); selCal.clear();
        selCal.set(sel/10000,(sel/100)%100-1,sel%100);

        Bitmap bmp=render(c,widthDp,heightDp,year,month0,sel,todayKey,gridStart,dotCount,holidayDays,selCal,dayItems,wd);

        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget_month);
        v.setImageViewBitmap(R.id.bg,bmp);
        v.setOnClickPendingIntent(R.id.prevMonth,broadcast(c,ACT_PREV,id,0,20000+id*100));
        v.setOnClickPendingIntent(R.id.todayBtn,broadcast(c,ACT_TODAY,id,0,20006+id*100));
        v.setOnClickPendingIntent(R.id.nextMonth,broadcast(c,ACT_NEXT,id,0,20001+id*100));
        v.setOnClickPendingIntent(R.id.monthTitle,WidgetUtil.mainIntent(c,20002+id*100));
        // Whole right pane (header date, spacer, empty rows, rest incl.
        // "일정 없음" area) opens calendar app at selected date (noon to
        // avoid midnight timezone day-shift). + and event rows keep theirs.
        long selNoon=selCal.getTimeInMillis()+12L*3600000L;
        v.setOnClickPendingIntent(R.id.dayTitle,calendarDateIntent(c,selNoon,20003+id*100));
        v.setOnClickPendingIntent(R.id.agendaSpacer,calendarDateIntent(c,selNoon,20005+id*100));
        v.setOnClickPendingIntent(R.id.add,WidgetUtil.quickIntent(c,"schedule",20200+id*100));
        v.setOnClickPendingIntent(R.id.agendaRest,calendarDateIntent(c,selNoon,20004+id*100));
        for(int n=0;n<42;n++){
            Calendar d=(Calendar)gridStart.clone(); d.add(Calendar.DAY_OF_MONTH,n);
            v.setOnClickPendingIntent(CELL[n],broadcast(c,ACT_SELECT,id,dateKey(d),20100+id*100+n));
        }
        int shown=agendaShown(dayItems,heightDp);
        for(int i=0;i<4;i++){
            if(i<shown){
                v.setOnClickPendingIntent(AGENDA[i],eventIntent(c,dayItems.get(i),20400+id*100+i));
                v.setOnClickPendingIntent(LOC[i],eventIntent(c,dayItems.get(i),20420+id*100+i));
                v.setViewVisibility(LOC[i],dayItems.get(i).hasLocation()?android.view.View.VISIBLE:android.view.View.GONE);
            } else {
                v.setOnClickPendingIntent(AGENDA[i],calendarDateIntent(c,selNoon,20410+id*100+i));
                v.setOnClickPendingIntent(LOC[i],calendarDateIntent(c,selNoon,20430+id*100+i));
                v.setViewVisibility(LOC[i],android.view.View.GONE);
            }
        }
        m.updateAppWidget(id,v);
    }

    static final int ACCENT=Color.rgb(70,140,210);
    // v2.4 today/selected markers, theme-aware (JO: grey today circle was
    // nearly invisible on the grey-glass theme, esp. when today==selected):
    //  - today: solid fill in the theme text color (white on dark themes,
    //    near-black on white/cream), number in the contrasting color.
    //  - selected only: accent ring + faint accent fill.
    //  - today+selected: today fill plus a bold accent outer ring, so both
    //    states read at once on dark and light themes alike.
    // Returns the number color to draw on top of the marker.
    static int drawDayMarker(Canvas cv,float cx,float cy,float r,boolean today,boolean sel,int textColor,int normalColor){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        if(today){
            if(sel){
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(3f); p.setColor(ACCENT);
                cv.drawCircle(cx,cy,r+2f,p);
            }
            p.setStyle(Paint.Style.FILL); p.setColor(textColor);
            cv.drawCircle(cx,cy,r,p);
            double lum=0.299*Color.red(textColor)+0.587*Color.green(textColor)+0.114*Color.blue(textColor);
            return lum>140?Color.rgb(20,20,24):Color.WHITE;
        }
        if(sel){
            p.setStyle(Paint.Style.FILL); p.setColor(Color.argb(45,Color.red(ACCENT),Color.green(ACCENT),Color.blue(ACCENT)));
            cv.drawCircle(cx,cy,r,p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f); p.setColor(ACCENT);
            cv.drawCircle(cx,cy,r,p);
        }
        return normalColor;
    }

    // Geometry (dp) mirrors widget_month.xml overlay exactly:
    // padding 12, left 55% / right 45% (+12 start padding), header 32,
    // weekday/agenda spacer 20, 6 grid rows, agenda title rows 24
    // plus an 18dp location row under events that have a location.
    static Bitmap render(Context c,int widthDp,int heightDp,int year,int month0,int sel,int todayKey,
                         Calendar gridStart,Map<Integer,Integer> dotCount,Set<Integer> holidayDays,
                         Calendar selCal,List<CalendarUtil.Event> dayItems,String[] wd){
        float scale=Math.min(2f,Math.min(1000f/widthDp,700f/heightDp));
        int W=Math.round(widthDp*scale), H=Math.round(heightDp*scale);
        Bitmap b=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);
        Canvas cv=new Canvas(b); cv.scale(scale,scale);
        float fs=Prefs.fontScale(c)/100f;
        int text=WidgetUtil.textColor(c), sub=WidgetUtil.subColor(c), dim=WidgetUtil.dimColor(c);
        int red=Color.rgb(216,80,80), blue=Color.rgb(90,130,200), accent=Color.rgb(90,160,200);

        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        int alpha=(int)(Prefs.opacity(c)*2.55f);
        p.setColor(Prefs.themeBgColor(c,alpha));
        float rad=Prefs.radius(c);
        if(rad<=0) cv.drawRect(0,0,widthDp,heightDp,p);
        else cv.drawRoundRect(new RectF(0,0,widthDp,heightDp),Math.min(rad,Math.min(widthDp,heightDp)/2f),Math.min(rad,Math.min(widthDp,heightDp)/2f),p);

        float pad=12f, innerW=widthDp-pad*2;
        float leftX=pad, leftW=innerW*0.55f;
        float rightX=pad+leftW+12f, rightW=innerW*0.45f-12f;
        float headerY=pad, headerH=32f, wdY=headerY+headerH, wdH=20f;
        float gridY=wdY+wdH, gridH=heightDp-pad-gridY;
        float cellW=leftW/7f, cellH=gridH/6f;

        Paint tp=new Paint(Paint.ANTI_ALIAS_FLAG);
        // v2.6 header (A안): title left, then < 오늘 > anchored right.
        // Overlay widths in widget_month.xml: prev 28 + today 42 + next 28.
        float ctrlW=98f;
        String title=year+"년 "+(month0+1)+"월";
        tp.setTypeface(Typeface.DEFAULT_BOLD); tp.setColor(text);
        float titleSize=16f*fs;
        tp.setTextSize(titleSize);
        float titleAvail=Math.max(40f,leftW-ctrlW-4f);
        if(tp.measureText(title)>titleAvail){
            titleSize=Math.max(11f,titleSize*titleAvail/tp.measureText(title));
            tp.setTextSize(titleSize);
        }
        drawVCentered(cv,tp,title,leftX,headerY+headerH/2f);
        tp.setTypeface(Typeface.DEFAULT); tp.setTextSize(20f*fs); tp.setTextAlign(Paint.Align.CENTER);
        cv.drawText("<",leftX+leftW-84f,baseline(tp,headerY+headerH/2f),tp);
        cv.drawText(">",leftX+leftW-14f,baseline(tp,headerY+headerH/2f),tp);
        // 오늘 pill button between the arrows (tap target: R.id.todayBtn).
        float pillL=leftX+leftW-68f, pillR=leftX+leftW-30f;
        float pillT=headerY+5f, pillB=headerY+headerH-5f;
        Paint pill=new Paint(Paint.ANTI_ALIAS_FLAG);
        pill.setStyle(Paint.Style.STROKE); pill.setStrokeWidth(1.5f);
        pill.setColor(Color.argb(160,Color.red(text),Color.green(text),Color.blue(text)));
        cv.drawRoundRect(new RectF(pillL,pillT,pillR,pillB),(pillB-pillT)/2f,(pillB-pillT)/2f,pill);
        tp.setTypeface(Typeface.DEFAULT_BOLD);
        float btnSize=13f*Math.min(fs,1.15f);
        tp.setTextSize(btnSize);
        if(tp.measureText("오늘")>pillR-pillL-6f){
            btnSize*= (pillR-pillL-6f)/tp.measureText("오늘");
            tp.setTextSize(btnSize);
        }
        tp.setColor(text);
        cv.drawText("오늘",(pillL+pillR)/2f,baseline(tp,headerY+headerH/2f),tp);
        tp.setTypeface(Typeface.DEFAULT);
        tp.setTextAlign(Paint.Align.LEFT);

        tp.setTextSize(12f*fs); tp.setTextAlign(Paint.Align.CENTER);
        for(int i=0;i<7;i++){
            tp.setColor(i==0?red:i==6?blue:text);
            cv.drawText(wd[i],leftX+cellW*(i+0.5f),baseline(tp,wdY+wdH/2f),tp);
        }
        // v2.3: no horizontal week divider lines; only the vertical
        // section divider between calendar and right agenda is kept.
        Paint line=new Paint(Paint.ANTI_ALIAS_FLAG);
        line.setColor(Color.argb(60,Color.red(text),Color.green(text),Color.blue(text)));
        line.setStrokeWidth(1f);

        for(int n=0;n<42;n++){
            Calendar d=(Calendar)gridStart.clone(); d.add(Calendar.DAY_OF_MONTH,n);
            int k=dateKey(d); boolean inMonth=d.get(Calendar.MONTH)==month0;
            int dow=d.get(Calendar.DAY_OF_WEEK);
            float cx=leftX+cellW*((n%7)+0.5f), cy=gridY+cellH*((n/7)+0.5f);
            float r=Math.min(cellW,cellH)*0.40f;
            int col;
            if(!inMonth) col=dim;
            else if(holidayDays.contains(k)||dow==Calendar.SUNDAY) col=red;
            else if(dow==Calendar.SATURDAY) col=blue;
            else col=text;
            col=drawDayMarker(cv,cx,cy-2f,r,k==todayKey,k==sel,text,col);
            tp.setColor(col); tp.setTextSize(15f*fs);
            tp.setTypeface((k==todayKey||k==sel)?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
            cv.drawText(String.valueOf(d.get(Calendar.DAY_OF_MONTH)),cx,baseline(tp,cy-2f),tp);
            int dots=dotCount.containsKey(k)?dotCount.get(k):0;
            if(dots>0){
                p.setStyle(Paint.Style.FILL); p.setColor(accent);
                float dy=cy-2f+r+((k==todayKey&&k==sel)?6f:4f), gap=7f, startX=cx-gap*(dots-1)/2f;
                for(int i=0;i<dots;i++) cv.drawCircle(startX+gap*i,dy,2.2f,p);
            }
        }
        tp.setTypeface(Typeface.DEFAULT); tp.setTextAlign(Paint.Align.LEFT);

        // Right pane
        cv.drawLine(rightX-6f,headerY,rightX-6f,heightDp-pad,line);
        tp.setTypeface(Typeface.DEFAULT_BOLD); tp.setTextSize(16f*fs); tp.setColor(text);
        drawVCentered(cv,tp,(selCal.get(Calendar.MONTH)+1)+"/"+selCal.get(Calendar.DAY_OF_MONTH)+" ("+wd[selCal.get(Calendar.DAY_OF_WEEK)-1]+")",rightX,headerY+headerH/2f);
        tp.setTypeface(Typeface.DEFAULT); tp.setTextSize(22f*fs); tp.setTextAlign(Paint.Align.CENTER);
        cv.drawText("+",rightX+rightW-18f,baseline(tp,headerY+headerH/2f),tp);
        tp.setTextAlign(Paint.Align.LEFT);

        float rowY=gridY;
        if(dayItems.isEmpty()){
            tp.setTextSize(13f*fs); tp.setColor(sub);
            drawVCentered(cv,tp,CalendarUtil.canRead(c)?"일정 없음":"캘린더 권한 필요",rightX,rowY+12f);
        } else {
            int shown=agendaShown(dayItems,heightDp);
            float cy=rowY;
            for(int i=0;i<shown;i++){
                CalendarUtil.Event e=dayItems.get(i);
                String when;
                if(e.allDay) when="종일";
                else { Calendar cal=Calendar.getInstance(); cal.setTimeInMillis(e.begin);
                    when=String.format(Locale.KOREA,"%02d:%02d",cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE)); }
                tp.setTextSize(13f*fs); tp.setColor(sub);
                drawVCentered(cv,tp,when,rightX,cy+AGENDA_ROW_H/2f);
                float tx=rightX+tp.measureText("00:00")+8f;
                tp.setTextSize(14f*fs); tp.setColor(text);
                drawVCentered(cv,tp,ellipsize(tp,e.title,rightX+rightW-tx),tx,cy+AGENDA_ROW_H/2f);
                cy+=AGENDA_ROW_H;
                // B 방식: 장소는 제목 아래 작은 흐린 줄, 제목과 같은 들여쓰기.
                if(e.hasLocation()){
                    tp.setTextSize(12f*fs); tp.setColor(sub);
                    drawVCentered(cv,tp,ellipsize(tp,"📍 "+e.location.trim(),rightX+rightW-tx),tx,cy+AGENDA_LOC_H/2f);
                    cy+=AGENDA_LOC_H;
                }
            }
            if(dayItems.size()>shown){
                tp.setTextSize(13f*fs); tp.setColor(sub);
                drawVCentered(cv,tp,"+"+(dayItems.size()-shown)+"개 더",rightX,cy+AGENDA_ROW_H/2f);
            }
        }
        return b;
    }
    static float baseline(Paint tp,float centerY){
        Paint.FontMetrics fm=tp.getFontMetrics();
        return centerY-(fm.ascent+fm.descent)/2f;
    }
    static void drawVCentered(Canvas cv,Paint tp,String s,float x,float centerY){
        cv.drawText(s,x,baseline(tp,centerY),tp);
    }
    static String ellipsize(Paint tp,String s,float maxW){
        if(s==null) return "";
        if(tp.measureText(s)<=maxW) return s;
        int n=tp.breakText(s,true,maxW-tp.measureText("…"),null);
        return s.substring(0,Math.max(0,n))+"…";
    }
}
