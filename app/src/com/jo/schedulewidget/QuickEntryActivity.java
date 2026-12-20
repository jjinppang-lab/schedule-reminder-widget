package com.jo.schedulewidget;
import android.Manifest; import android.app.Activity; import android.content.Intent; import android.content.pm.PackageManager; import android.graphics.*; import android.graphics.drawable.GradientDrawable; import android.os.Bundle; import android.text.*; import android.view.*; import android.widget.*;
public class QuickEntryActivity extends Activity {
    boolean schedule=true; EditText input; TextView preview; Button btnSchedule,btnReminder;
    int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density); }
    GradientDrawable bg(int color,int rad){ GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(rad)); return d; }
    protected void onCreate(Bundle s){ super.onCreate(s);
        schedule=!"reminder".equals(getIntent().getStringExtra("mode"));
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(22),dp(20),dp(22),dp(20));
        // Popup card is intentionally near-opaque (~96%) regardless of widget opacity,
        // so home/settings text behind it never shows through.
        GradientDrawable card=bg(Color.argb(245,43,46,51),28);
        card.setStroke(dp(1),Color.argb(90,255,255,255));
        root.setBackground(card);
        TextView title=new TextView(this); title.setText("빠른 입력"); title.setTextSize(20); title.setTextColor(Color.WHITE); title.setTypeface(Typeface.DEFAULT_BOLD); root.addView(title);
        LinearLayout toggle=new LinearLayout(this); toggle.setOrientation(LinearLayout.HORIZONTAL); toggle.setPadding(0,dp(14),0,dp(12));
        btnSchedule=new Button(this); btnSchedule.setText("일정"); btnReminder=new Button(this); btnReminder.setText("리마인더");
        LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,dp(48),1); tp.rightMargin=dp(8);
        toggle.addView(btnSchedule,tp); toggle.addView(btnReminder,new LinearLayout.LayoutParams(0,dp(48),1)); root.addView(toggle);
        btnSchedule.setOnClickListener(v->{schedule=true;styleToggle();updatePreview();});
        btnReminder.setOnClickListener(v->{schedule=false;styleToggle();updatePreview();});
        input=new EditText(this); input.setHint("21일 9시 703 코드리뷰"); input.setSingleLine(true); input.setTextColor(Color.WHITE); input.setHintTextColor(Color.argb(170,255,255,255));
        input.setBackground(bg(Color.rgb(28,30,34),16)); input.setPadding(dp(16),dp(14),dp(16),dp(14)); input.setTextSize(17);
        root.addView(input,new LinearLayout.LayoutParams(-1,dp(56)));
        preview=new TextView(this); preview.setTextColor(Color.WHITE); preview.setTextSize(15); preview.setPadding(dp(4),dp(12),dp(4),dp(12)); root.addView(preview);
        LinearLayout buttons=new LinearLayout(this); buttons.setOrientation(LinearLayout.HORIZONTAL);
        Button cancel=new Button(this); cancel.setText("취소"); Button ok=new Button(this); ok.setText("등록");
        LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,dp(50),1); bp.rightMargin=dp(8);
        buttons.addView(cancel,bp); buttons.addView(ok,new LinearLayout.LayoutParams(0,dp(50),1)); root.addView(buttons);
        cancel.setBackground(bg(Color.rgb(62,66,72),14)); cancel.setTextColor(Color.WHITE);
        ok.setBackground(bg(Color.WHITE,14)); ok.setTextColor(Color.BLACK); ok.setTypeface(Typeface.DEFAULT_BOLD);
        cancel.setOnClickListener(v->close()); ok.setOnClickListener(v->register());
        input.addTextChangedListener(new TextWatcher(){ public void beforeTextChanged(CharSequence a,int b,int c,int d){} public void onTextChanged(CharSequence a,int b,int c,int d){updatePreview();} public void afterTextChanged(Editable e){} });
        setContentView(root);
        getWindow().setLayout((int)(getResources().getDisplayMetrics().widthPixels*0.92),WindowManager.LayoutParams.WRAP_CONTENT);
        styleToggle(); updatePreview();
        input.requestFocus(); getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
    }
    void styleToggle(){
        btnSchedule.setBackground(bg(schedule?Color.WHITE:Color.rgb(62,66,72),24)); btnSchedule.setTextColor(schedule?Color.BLACK:Color.WHITE);
        btnReminder.setBackground(bg(!schedule?Color.WHITE:Color.rgb(62,66,72),24)); btnReminder.setTextColor(!schedule?Color.BLACK:Color.WHITE);
    }
    void updatePreview(){ String t=input.getText().toString().trim();
        preview.setText(t.isEmpty()?"예: 내일 3시 회의 @정자역 · 12월 25일 18시 저녁":QuickParser.preview(QuickParser.parse(t,schedule),schedule)); }
    void register(){ String t=input.getText().toString().trim(); if(t.isEmpty()){ Toast.makeText(this,"내용을 입력해줘",Toast.LENGTH_SHORT).show(); return; }
        QuickParser.Result r=QuickParser.parse(t,schedule);
        if(schedule){
            if(!CalendarUtil.canWrite(this)){ requestPermissions(new String[]{Manifest.permission.READ_CALENDAR,Manifest.permission.WRITE_CALENDAR},7); Toast.makeText(this,"캘린더 권한을 허용한 뒤 다시 눌러줘",Toast.LENGTH_LONG).show(); return; }
            if(CalendarUtil.insertEvent(this,r)){ Toast.makeText(this,"일정 등록 완료",Toast.LENGTH_SHORT).show(); WidgetUtil.refreshAll(this); close(); }
            else Toast.makeText(this,"등록 실패 · 설정에서 캘린더를 골라줘",Toast.LENGTH_LONG).show();
        } else { ReminderStore.add(this,QuickParser.withEmoji(r.title),r.hasDate?r.when.getTimeInMillis():0); Toast.makeText(this,"리마인더 등록 완료",Toast.LENGTH_SHORT).show(); WidgetUtil.refreshAll(this); close(); }
    }
    void close(){ finishAndRemoveTask(); }
    protected void onNewIntent(Intent i){ super.onNewIntent(i); setIntent(i);
        schedule=!"reminder".equals(i.getStringExtra("mode")); styleToggle(); updatePreview();
        if(input!=null){ input.requestFocus(); getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE); } }
}
