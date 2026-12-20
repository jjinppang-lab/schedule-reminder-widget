package com.jo.schedulewidget;
import android.Manifest; import android.app.Activity; import android.content.*; import android.graphics.*; import android.graphics.drawable.GradientDrawable; import android.os.Bundle; import android.text.InputType; import android.view.*; import android.widget.*;
import java.util.*;
public class MainActivity extends Activity {
    enum Screen { HOME, REMINDERS, CALENDAR, DESIGN }
    Screen screen=Screen.HOME;
    java.util.List<Button> themeButtons=new java.util.ArrayList<>();
    java.util.List<Button> bgPaletteButtons=new java.util.ArrayList<>();
    java.util.List<Button> textPaletteButtons=new java.util.ArrayList<>();
    EditText bgHexInput, textHexInput;
    static final int[] PALETTE={
        0xFFFFFF,0xF5F0E6,0xEDE6D6,0xD9D9D9,0xA8B8A0,0x7FA6A3,
        0x5B8DEF,0x2E4A7A,0x1F2A44,0x6B4FA1,0xB565A7,0xD96C85,
        0xC0392B,0x7A2E35,0xE67E22,0xF1C40F,0x8BC34A,0x2E7D5B,
        0x795548,0x9E9E9E,0x61666E,0x33373D,0x191B1F,0x000000
    };
    static String hexOf(int col){ return String.format("#%06X",col&0xFFFFFF); }
    static Integer parseHex(String t){
        if(t==null) return null;
        String h=t.trim(); if(h.startsWith("#")) h=h.substring(1);
        if(h.length()!=6) return null;
        try{ return Color.rgb(Integer.parseInt(h.substring(0,2),16),Integer.parseInt(h.substring(2,4),16),Integer.parseInt(h.substring(4,6),16)); }
        catch(Exception e){ return null; }
    }
    void chooseCustomBg(int col){
        SharedPreferences.Editor e=Prefs.get(this).edit();
        if(!Prefs.customTheme(this)) e.putInt("customText",Prefs.textColor(this));
        e.putInt("theme",Prefs.THEME_CUSTOM).putInt("customBg",col).apply();
        updatePreview(); WidgetUtil.refreshAll(this);
    }
    void chooseCustomText(int col){
        SharedPreferences.Editor e=Prefs.get(this).edit();
        if(!Prefs.customTheme(this)){
            int bg=Prefs.themeBgColor(this,255);
            e.putInt("customBg",Prefs.transparentTheme(this)?Color.rgb(110,115,122):bg);
        }
        e.putInt("theme",Prefs.THEME_CUSTOM).putInt("customText",col)
         .putBoolean("lightText",col==Color.WHITE).apply();
        updatePreview(); WidgetUtil.refreshAll(this);
    }
    void stylePalette(java.util.List<Button> buttons,int selected){
        for(int i=0;i<buttons.size();i++){
            Button b=buttons.get(i); int col=PALETTE[i];
            GradientDrawable d=new GradientDrawable(); d.setCornerRadius(dp(10)); d.setColor(col);
            boolean sel=Prefs.customTheme(this)&&(col&0xFFFFFF)==(selected&0xFFFFFF);
            if(sel) d.setStroke(dp(3),Color.rgb(90,170,255));
            else d.setStroke(dp(1),Color.argb(90,255,255,255));
            b.setBackground(d); b.setText(sel?"\u2713":"");
            double lum=(0.299*Color.red(col)+0.587*Color.green(col)+0.114*Color.blue(col));
            b.setTextColor(lum>150?Color.BLACK:Color.WHITE);
        }
    }
    LinearLayout root; LinearLayout previewBox; ImageView monthPreview; java.util.List<TextView> previewTexts=new java.util.ArrayList<>(); java.util.List<TextView> previewSubs=new java.util.ArrayList<>();
    // v2.4: sample of the month-widget day markers (선택 / 오늘 / 오늘+선택)
    // drawn with the same helper + theme colors as the real widget.
    Bitmap monthMarkerSample(){
        float d=getResources().getDisplayMetrics().density;
        int W=Math.round(320*d), H=Math.round(64*d);
        Bitmap b=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);
        Canvas cv=new Canvas(b); cv.scale(d,d);
        int text=Prefs.textColor(this);
        float fs=Prefs.fontScale(this)/100f;
        String[] labels={"선택","오늘","오늘+선택"};
        String[] nums={"14","15","16"};
        boolean[] todays={false,true,true};
        boolean[] sels={true,false,true};
        Paint tp=new Paint(Paint.ANTI_ALIAS_FLAG); tp.setTextAlign(Paint.Align.CENTER);
        for(int i=0;i<3;i++){
            float cx=56f+i*104f, cy=22f, r=16f;
            int col=MonthWidgetProvider.drawDayMarker(cv,cx,cy,r,todays[i],sels[i],text,text);
            tp.setColor(col); tp.setTextSize(15f*fs); tp.setTypeface(Typeface.DEFAULT_BOLD);
            Paint.FontMetrics fm=tp.getFontMetrics();
            cv.drawText(nums[i],cx,cy-(fm.ascent+fm.descent)/2f,tp);
            tp.setColor(Prefs.subTextColor(this)); tp.setTextSize(12f*fs); tp.setTypeface(Typeface.DEFAULT);
            fm=tp.getFontMetrics();
            cv.drawText(labels[i],cx,52f-(fm.ascent+fm.descent)/2f,tp);
        }
        return b;
    }
    void updatePreview(){
        if(previewBox==null) return;
        GradientDrawable bg=new GradientDrawable();
        int alpha=(int)(Prefs.opacity(this)*2.55f);
        bg.setColor(Prefs.themeBgColor(this,alpha));
        bg.setCornerRadius(dp(Prefs.radius(this)));
        previewBox.setBackground(bg);
        int tc=Prefs.textColor(this);
        int sc=Prefs.subTextColor(this);
        float scale=Prefs.fontScale(this)/100f;
        for(TextView t:previewTexts){ t.setTextColor(tc); if(t.getTag() instanceof Float)t.setTextSize(((Float)t.getTag())*scale); }
        for(TextView t:previewSubs){ t.setTextColor(sc); if(t.getTag() instanceof Float)t.setTextSize(((Float)t.getTag())*scale); }
        for(int i=0;i<themeButtons.size();i++){
            Button b=themeButtons.get(i); boolean sel=i==Prefs.theme(this);
            GradientDrawable d=new GradientDrawable(); d.setCornerRadius(dp(14));
            if(i==Prefs.THEME_TRANSPARENT) d.setColor(Color.argb(60,255,255,255));
            else if(i==Prefs.THEME_CUSTOM) d.setColor(Prefs.customBg(this));
            else { int[] rgb=Prefs.THEME_BG[i]; d.setColor(Color.rgb(rgb[0],rgb[1],rgb[2])); }
            if(sel) d.setStroke(dp(3),Color.rgb(90,170,255));
            b.setBackground(d);
            b.setTextColor(Prefs.THEME_LIGHT[i]?Color.WHITE:Color.rgb(25,25,28));
            b.setText((sel?"\u2713 ":"")+Prefs.THEME_NAMES[i]);
        }
        if(monthPreview!=null) monthPreview.setImageBitmap(monthMarkerSample());
        stylePalette(bgPaletteButtons,Prefs.customBg(this));
        stylePalette(textPaletteButtons,Prefs.customText(this));
        if(bgHexInput!=null&&!bgHexInput.hasFocus()) bgHexInput.setText(hexOf(Prefs.customBg(this)));
        if(textHexInput!=null&&!textHexInput.hasFocus()) textHexInput.setText(hexOf(Prefs.customText(this)));
    }
    TextView pv(String t,int size,boolean bold,boolean sub){
        TextView v=new TextView(this); v.setText(t); v.setTag((float)size); v.setTextSize(size);
        if(bold)v.setTypeface(Typeface.DEFAULT_BOLD);
        (sub?previewSubs:previewTexts).add(v); return v;
    }
    void addPreview(){
        root.addView(label("위젯 미리보기",19,true));
        TextView hint=new TextView(this); hint.setText("테마·투명도·둥글기·글씨 크기·글씨 색을 바꾸면 바로 반영돼."); hint.setTextColor(Color.LTGRAY); hint.setTextSize(13); root.addView(hint);
        FrameLayout stage=new FrameLayout(this);
        GradientDrawable wall=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{Color.rgb(52,58,72),Color.rgb(28,30,36),Color.rgb(72,64,58)});
        wall.setCornerRadius(dp(20)); stage.setBackground(wall); stage.setPadding(dp(16),dp(16),dp(16),dp(16));
        LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(-1,-2); sp.topMargin=dp(10); root.addView(stage,sp);
        previewBox=new LinearLayout(this); previewBox.setOrientation(LinearLayout.VERTICAL); previewBox.setPadding(dp(16),dp(14),dp(16),dp(14));
        stage.addView(previewBox);
        previewTexts.clear(); previewSubs.clear();
        LinearLayout head=new LinearLayout(this); head.setOrientation(LinearLayout.HORIZONTAL);
        head.addView(pv("남은 일정",15,true,false),new LinearLayout.LayoutParams(0,-2,1));
        head.addView(pv("+",20,false,false)); previewBox.addView(head);
        String[][] groups={{"오늘 12/14 (월)","종일","📌 테스트",""},{"내일 12/15 (화)","10:00","🏥 건강검진 확인","📍 정자역"},{"12/20 (일)","10:00","💇 세인트헤어 예약","📍 세인트헤어 수원인계점"},{"12/21 (월)","13:30","📋 1월 결합과제전달 회의","📍 11층 A 코지룸"}};
        for(String[] r:groups){
            LinearLayout block=new LinearLayout(this); block.setOrientation(LinearLayout.VERTICAL); block.setPadding(0,dp(4),0,dp(2));
            LinearLayout line1=new LinearLayout(this); line1.setOrientation(LinearLayout.HORIZONTAL); line1.setGravity(android.view.Gravity.CENTER_VERTICAL);
            TextView d=pv(r[0],15,true,false); d.setSingleLine(true); d.setIncludeFontPadding(false); line1.addView(d,new LinearLayout.LayoutParams(0,-2,1));
            TextView when=pv(r[1],13,false,true); when.setSingleLine(true); when.setIncludeFontPadding(false); LinearLayout.LayoutParams wp=new LinearLayout.LayoutParams(-2,-2); wp.leftMargin=dp(8); line1.addView(when,wp);
            block.addView(line1);
            TextView ttl=pv(r[2],14,false,false); ttl.setSingleLine(true); ttl.setEllipsize(android.text.TextUtils.TruncateAt.END); ttl.setIncludeFontPadding(false);
            LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(-1,-2); tp.leftMargin=dp(14); tp.topMargin=dp(1); block.addView(ttl,tp);
            if(r.length>3&&!r[3].isEmpty()){
                TextView loc=pv(r[3],12,false,true); loc.setSingleLine(true); loc.setEllipsize(android.text.TextUtils.TruncateAt.END); loc.setIncludeFontPadding(false);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.leftMargin=dp(14); lp.topMargin=dp(1); block.addView(loc,lp);
            }
            previewBox.addView(block);
        }
        TextView div=pv("리마인더",15,true,false); div.setPadding(0,dp(14),0,dp(4)); previewBox.addView(div);
        TextView rv1=pv("☐  우유 사기",14,false,false); rv1.setPadding(0,dp(4),0,dp(4)); previewBox.addView(rv1);
        TextView rv2=pv("☑  703 자료 준비",14,false,true); rv2.setPadding(0,dp(4),0,dp(4));
        rv2.setPaintFlags(rv2.getPaintFlags()|Paint.STRIKE_THRU_TEXT_FLAG); previewBox.addView(rv2);
        TextView quick=pv("+  빠른 등록",14,true,false); quick.setPadding(0,dp(12),0,dp(2)); previewBox.addView(quick);
        TextView month=pv("월별 달력",15,true,false); month.setPadding(0,dp(14),0,dp(4)); previewBox.addView(month);
        TextView monthRow=pv("2026년 12월  < 오늘 >    12/15 (화)  +",14,false,false); monthRow.setPadding(0,dp(2),0,dp(2)); previewBox.addView(monthRow);
        TextView monthDays=pv("일  월  화  수  목  금  토   13:30 📋 회의",13,false,true); monthDays.setPadding(0,dp(2),0,dp(0)); previewBox.addView(monthDays);
        TextView monthLoc=pv("📍 11층 A 코지룸",12,false,true); monthLoc.setSingleLine(true); monthLoc.setEllipsize(android.text.TextUtils.TruncateAt.END); monthLoc.setPadding(dp(176),dp(0),0,dp(2)); previewBox.addView(monthLoc);
        monthPreview=new ImageView(this); monthPreview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        previewBox.addView(monthPreview,new LinearLayout.LayoutParams(-1,dp(64)));
        updatePreview();
    }
    int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density); }
    TextView label(String t,int size,boolean bold){ TextView v=new TextView(this); v.setText(t); v.setTag((float)size); v.setTextSize(size); v.setTextColor(Color.WHITE); if(bold)v.setTypeface(Typeface.DEFAULT_BOLD); v.setPadding(0,dp(16),0,dp(8)); return v; }
    Button button(String t){ Button b=new Button(this); b.setText(t); return b; }
    protected void onCreate(Bundle s){ super.onCreate(s); applyScreenExtra(getIntent()); build(); }
    protected void onNewIntent(Intent i){ super.onNewIntent(i); setIntent(i); applyScreenExtra(i); build(); }
    void applyScreenExtra(Intent i){
        if(i==null) return;
        String s=i.getStringExtra("screen");
        if("reminders".equals(s)) screen=Screen.REMINDERS;
        else if("calendar".equals(s)) screen=Screen.CALENDAR;
        else if("design".equals(s)) screen=Screen.DESIGN;
        else if("home".equals(s)) screen=Screen.HOME;
    }
    protected void onResume(){ super.onResume(); build(); WidgetUtil.refreshAll(this); }
    public void onBackPressed(){ if(screen!=Screen.HOME){ screen=Screen.HOME; build(); } else super.onBackPressed(); }
    void header(String title){
        Button back=button("\u2190 뒤로"); back.setOnClickListener(v->{ screen=Screen.HOME; build(); });
        root.addView(back,new LinearLayout.LayoutParams(dp(110),dp(46)));
        root.addView(label(title,24,true));
    }
    Button menuButton(String t,Screen target){
        Button b=button(t); b.setTextSize(17); b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL); b.setPadding(dp(18),0,dp(18),0);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(60)); lp.topMargin=dp(10);
        b.setOnClickListener(v->{ screen=target; build(); }); root.addView(b,lp); return b;
    }
    void build(){
        ScrollView scroll=new ScrollView(this); scroll.setBackgroundColor(Color.rgb(32,34,38));
        root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(22),dp(28),dp(22),dp(40));
        scroll.addView(root); setContentView(scroll);
        previewBox=null; monthPreview=null; themeButtons.clear(); bgPaletteButtons.clear(); textPaletteButtons.clear(); bgHexInput=null; textHexInput=null;
        switch(screen){
            case REMINDERS: buildReminders(); break;
            case CALENDAR: buildCalendar(); break;
            case DESIGN: buildDesign(); break;
            default: buildHome();
        }
    }
    void buildHome(){
        root.addView(label("일정·리마인더",26,true));
        TextView intro=new TextView(this); intro.setText("홈 화면에 ‘남은 일정’, ‘리마인더’, ‘빠른 등록’ 위젯을 따로 추가해서 써줘. +나 빠른 등록을 누르면 빠른 입력 팝업이 떠."); intro.setTextColor(Color.LTGRAY); intro.setTextSize(15); root.addView(intro);
        LinearLayout quick=new LinearLayout(this); quick.setOrientation(LinearLayout.HORIZONTAL); quick.setPadding(0,dp(14),0,dp(6));
        Button qs=button("+ 일정 입력"), qr=button("+ 리마인더 입력");
        LinearLayout.LayoutParams qp=new LinearLayout.LayoutParams(0,dp(52),1); qp.rightMargin=dp(8);
        quick.addView(qs,qp); quick.addView(qr,new LinearLayout.LayoutParams(0,dp(52),1)); root.addView(quick);
        qs.setOnClickListener(v->openQuick("schedule")); qr.setOnClickListener(v->openQuick("reminder"));
        menuButton("리마인더 관리",Screen.REMINDERS);
        menuButton("캘린더 선택",Screen.CALENDAR);
        menuButton("위젯 디자인",Screen.DESIGN);
        if(!CalendarUtil.canRead(this)||!CalendarUtil.canWrite(this)){
            TextView t=new TextView(this); t.setText("\n캘린더 권한이 아직 없어. ‘캘린더 선택’에서 허용해줘."); t.setTextColor(Color.LTGRAY); root.addView(t);
        }
        TextView foot=new TextView(this); foot.setText("\n위젯 추가: 홈 화면 길게 누르기 → 위젯 → 일정·리마인더 → 남은 일정 / 리마인더 / 빠른 등록"); foot.setTextColor(Color.LTGRAY); root.addView(foot);
    }
    void buildReminders(){
        header("리마인더 관리");
        Button add=button("+ 리마인더 입력"); add.setOnClickListener(v->openQuick("reminder"));
        root.addView(add,new LinearLayout.LayoutParams(-1,dp(52)));
        List<ReminderStore.Item> items=ReminderStore.list(this);
        if(items.isEmpty()){ TextView t=new TextView(this); t.setText("\n아직 리마인더가 없어."); t.setTextColor(Color.LTGRAY); root.addView(t); }
        for(ReminderStore.Item it:items){
            LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
            TextView t=new TextView(this); t.setText((it.done?"☑  ":"☐  ")+it.title);
            t.setTextColor(it.done?Color.GRAY:Color.WHITE); t.setTextSize(16);
            if(it.done) t.setPaintFlags(t.getPaintFlags()|Paint.STRIKE_THRU_TEXT_FLAG);
            Button tog=button(it.done?"되돌리기":"완료"); Button del=button("삭제");
            row.addView(t,new LinearLayout.LayoutParams(0,-2,1)); row.addView(tog); row.addView(del); root.addView(row);
            tog.setOnClickListener(v->{ ReminderStore.toggle(this,it.id); WidgetUtil.refreshAll(this); build(); });
            del.setOnClickListener(v->{ ReminderStore.remove(this,it.id); WidgetUtil.refreshAll(this); build(); });
        }
    }
    void buildCalendar(){
        header("캘린더 선택");
        if(!CalendarUtil.canRead(this)||!CalendarUtil.canWrite(this)){
            root.addView(label("캘린더 권한",19,true));
            Button perm=button("캘린더 권한 허용하기"); root.addView(perm);
            perm.setOnClickListener(v->requestPermissions(new String[]{Manifest.permission.READ_CALENDAR,Manifest.permission.WRITE_CALENDAR},3));
            return;
        }
        List<CalendarUtil.Cal> cals=CalendarUtil.calendars(this);
        root.addView(label("일정 등록할 캘린더",19,true));
        RadioGroup group=new RadioGroup(this); long selected=CalendarUtil.defaultWriteCalendar(this);
        for(CalendarUtil.Cal cal:cals){ if(cal.access<500)continue;
            RadioButton rb=new RadioButton(this); rb.setText(cal.name+"  ·  "+cal.account); rb.setTextColor(Color.WHITE); rb.setId(View.generateViewId()); rb.setTag(cal.id); rb.setChecked(cal.id==selected); group.addView(rb); }
        if(group.getChildCount()==0){ TextView t=new TextView(this); t.setText("쓸 수 있는 캘린더가 없어. 폰 캘린더 계정 동기화를 확인해줘."); t.setTextColor(Color.LTGRAY); root.addView(t); }
        group.setOnCheckedChangeListener((g,id)->{ View v=g.findViewById(id); if(v!=null){ Prefs.get(this).edit().putLong("writeCalendar",(Long)v.getTag()).apply(); WidgetUtil.refreshAll(this);} });
        root.addView(group);
        root.addView(label("위젯에 보여줄 캘린더",19,true));
        TextView hint=new TextView(this); hint.setText("아무것도 안 고르면 전부 보여줘."); hint.setTextColor(Color.LTGRAY); root.addView(hint);
        Set<String> show=new HashSet<>(Prefs.showCalendars(this));
        for(CalendarUtil.Cal cal:cals){
            CheckBox cb=new CheckBox(this); cb.setText(cal.name+"  ·  "+cal.account); cb.setTextColor(Color.WHITE); cb.setChecked(show.contains(String.valueOf(cal.id)));
            cb.setOnCheckedChangeListener((v,checked)->{ Set<String> cur=new HashSet<>(Prefs.showCalendars(this)); if(checked)cur.add(String.valueOf(cal.id)); else cur.remove(String.valueOf(cal.id));
                Prefs.get(this).edit().putStringSet("showCalendars",cur).apply(); WidgetUtil.refreshAll(this); });
            root.addView(cb);
        }
    }
    void slider(int min,int max,int value,TextView lab,String prefix,String suffix,String prefKey){
        SeekBar bar=new SeekBar(this); bar.setMin(min); bar.setMax(max); bar.setProgress(value); root.addView(bar);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar s,int p,boolean u){ lab.setText(prefix+p+suffix); Prefs.get(MainActivity.this).edit().putInt(prefKey,p).apply(); updatePreview(); }
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){ WidgetUtil.refreshAll(MainActivity.this); } });
    }

    void addPalette(boolean background){
        java.util.List<Button> list=background?bgPaletteButtons:textPaletteButtons;
        list.clear();
        for(int rowStart=0;rowStart<PALETTE.length;rowStart+=6){
            LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
            for(int i=rowStart;i<Math.min(rowStart+6,PALETTE.length);i++){
                final int col=PALETTE[i];
                Button b=button("");
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(44),1);
                lp.rightMargin=dp(6); lp.topMargin=dp(6);
                b.setOnClickListener(v->{ if(background) chooseCustomBg(col); else chooseCustomText(col); });
                list.add(b); row.addView(b,lp);
            }
            root.addView(row);
        }
    }
    EditText addHexRow(boolean background){
        LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
        EditText input=new EditText(this);
        input.setText(hexOf(background?Prefs.customBg(this):Prefs.customText(this)));
        input.setTextColor(Color.WHITE); input.setHint("#RRGGBB"); input.setHintTextColor(Color.GRAY);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        input.setSingleLine(true);
        Button apply=button("적용");
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(0,dp(52),1); ip.rightMargin=dp(8); ip.topMargin=dp(8);
        LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(dp(96),dp(52)); ap.topMargin=dp(8);
        row.addView(input,ip); row.addView(apply,ap); root.addView(row);
        apply.setOnClickListener(v->{
            Integer col=parseHex(input.getText().toString());
            if(col==null){ Toast.makeText(this,"#RRGGBB 형식으로 입력해줘",Toast.LENGTH_SHORT).show(); return; }
            input.setText(hexOf(col)); input.clearFocus();
            if(background) chooseCustomBg(col); else chooseCustomText(col);
        });
        return input;
    }
    void buildDesign(){
        header("위젯 디자인");
        addPreview();
        root.addView(label("색상 테마",19,true));
        themeButtons.clear();
        for(int rowStart=0;rowStart<Prefs.THEME_NAMES.length;rowStart+=2){
            LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
            for(int i=rowStart;i<Math.min(rowStart+2,Prefs.THEME_NAMES.length);i++){
                final int idx=i;
                Button b=button(Prefs.THEME_NAMES[i]);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(52),1);
                if(i==rowStart) lp.rightMargin=dp(8); lp.topMargin=dp(8);
                b.setOnClickListener(v->{
                    SharedPreferences.Editor te=Prefs.get(this).edit().putInt("theme",idx);
                    if(idx!=Prefs.THEME_CUSTOM) te.putBoolean("lightText",Prefs.THEME_LIGHT[idx]);
                    te.apply();
                    build(); WidgetUtil.refreshAll(this);
                });
                themeButtons.add(b); row.addView(b,lp);
            }
            root.addView(row);
        }

        root.addView(label("사용자 지정 색상",19,true));
        TextView customHint=new TextView(this); customHint.setText("색을 고르면 테마가 ‘사용자 지정’으로 바뀌어. 배경 투명도는 아래 슬라이더가 그대로 적용돼."); customHint.setTextColor(Color.LTGRAY); customHint.setTextSize(13); root.addView(customHint);
        root.addView(label("배경색",16,true));
        addPalette(true);
        bgHexInput=addHexRow(true);
        root.addView(label("글자색",16,true));
        addPalette(false);
        textHexInput=addHexRow(false);
        root.addView(label("세부 조절",19,true));
        final TextView opLabel=new TextView(this); opLabel.setTextColor(Color.WHITE); opLabel.setText("배경 투명도(불투명도) "+Prefs.opacity(this)+"%"); root.addView(opLabel);
        slider(10,90,Prefs.opacity(this),opLabel,"배경 투명도(불투명도) ","%","opacity");
        final TextView radLabel=new TextView(this); radLabel.setTextColor(Color.WHITE); radLabel.setText("모서리 둥글기 "+Prefs.radius(this)); root.addView(radLabel);
        slider(0,40,Prefs.radius(this),radLabel,"모서리 둥글기 ","","radius");
        final TextView fontLabel=new TextView(this); fontLabel.setTextColor(Color.WHITE); fontLabel.setText("글씨 크기 "+Prefs.fontScale(this)+"%"); root.addView(fontLabel);
        slider(80,130,Prefs.fontScale(this),fontLabel,"글씨 크기 ","%","fontScale");
        Switch light=new Switch(this); light.setText("흰 글씨 쓰기"); light.setTextColor(Color.WHITE); light.setChecked(Prefs.lightText(this)); root.addView(light);
        light.setOnCheckedChangeListener((v,checked)->{
            SharedPreferences.Editor e=Prefs.get(this).edit().putBoolean("lightText",checked);
            if(Prefs.customTheme(this)) e.putInt("customText",checked?Color.WHITE:Color.rgb(25,25,28));
            e.apply(); updatePreview(); WidgetUtil.refreshAll(this);
        });
        updatePreview();
    }
    void openQuick(String mode){ Intent i=new Intent(this,QuickEntryActivity.class); i.putExtra("mode",mode); i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS); startActivity(i); }
    public void onRequestPermissionsResult(int code,String[] perms,int[] results){ super.onRequestPermissionsResult(code,perms,results); build(); WidgetUtil.refreshAll(this); }
}
