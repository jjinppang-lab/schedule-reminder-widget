package com.jo.schedulewidget;
import java.time.LocalDate;

// v2.6: decides whether the month widget should follow the date change
// to today. Pure logic (no Android deps) so it can be unit-tested.
//
// The widget remembers whether the current selection is "following
// today" (the user tapped today / the 오늘 button, or an auto-move put
// it there). Only a following selection auto-moves when the date
// changes. A date the user deliberately picked (past or future) is
// kept across refreshes and across midnight until they pick today or
// press 오늘. Refreshing on the same day never moves the selection.
final class MonthTodayLogic {
    static final class Result {
        final int sel, month, lastSeen;
        final boolean follow, autoMoved;
        Result(int sel,int month,int lastSeen,boolean follow,boolean autoMoved){
            this.sel=sel; this.month=month; this.lastSeen=lastSeen;
            this.follow=follow; this.autoMoved=autoMoved;
        }
    }

    static int monthKeyOfDateKey(int dateKey){
        return (dateKey/10000)*12+((dateKey/100)%100-1);
    }
    static int yesterdayKey(int todayKey){
        LocalDate d=LocalDate.of(todayKey/10000,(todayKey/100)%100,todayKey%100).minusDays(1);
        return d.getYear()*10000+d.getMonthValue()*100+d.getDayOfMonth();
    }

    // followKnown=false only for widgets carried over from v2.5, which
    // stored no follow flag. Infer it once: a selection sitting on
    // today, or on yesterday (the previous today JO saw stuck), was
    // following today; anything else was a deliberate pick.
    static Result resolve(int sel,int month,int lastSeen,
                          boolean followKnown,boolean follow,int todayKey){
        boolean f=followKnown?follow:(sel==todayKey||sel==yesterdayKey(todayKey));
        boolean moved=false;
        int s=sel, mo=month;
        if(lastSeen!=todayKey&&f&&s<todayKey){
            s=todayKey; mo=monthKeyOfDateKey(todayKey); moved=true;
        }
        return new Result(s,mo,todayKey,f,moved);
    }
}
