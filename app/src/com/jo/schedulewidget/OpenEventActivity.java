package com.jo.schedulewidget;
import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.CalendarContract;

// Trampoline: schedule widget row tap -> open the event in the calendar app.
// Tries the event URI first, then the calendar time URI, then any calendar app.
public class OpenEventActivity extends Activity {
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        long eventId = getIntent().getLongExtra("eventId", -1);
        long begin = getIntent().getLongExtra("begin", 0);
        long end = getIntent().getLongExtra("end", 0);
        boolean opened = false;
        if (eventId > 0) {
            Intent view = new Intent(Intent.ACTION_VIEW);
            view.setData(ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, eventId));
            view.putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin);
            view.putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end);
            opened = tryStart(view);
        }
        if (!opened && begin > 0) {
            Intent time = new Intent(Intent.ACTION_VIEW);
            time.setData(Uri.parse("content://com.android.calendar/time/" + begin));
            opened = tryStart(time);
        }
        if (!opened) {
            Intent cal = new Intent(Intent.ACTION_MAIN);
            cal.addCategory(Intent.CATEGORY_APP_CALENDAR);
            opened = tryStart(cal);
        }
        if (!opened) {
            // Last resort: our own app, so the tap never feels dead.
            Intent main = new Intent(this, MainActivity.class);
            main.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            tryStart(main);
        }
        finish();
    }
    boolean tryStart(Intent i) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(i);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
