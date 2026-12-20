package com.jo.schedulewidget;
import java.util.*;
import java.util.regex.*;
public class QuickParser {
    public static class Result { public String title=""; public String location=""; public Calendar when; public boolean hasDate=false; public boolean hasTime=false; }
    public static Result parse(String input){ return parse(input,true); }
    // Schedule mode: "@장소" splits location off ("21일 9시 회의 @11층 A 코지룸"
    // -> title 회의, location "11층 A 코지룸"; everything after the first @,
    // spaces included). Reminder mode keeps the text whole in the title,
    // since reminders have no location field and nothing must be dropped.
    public static Result parse(String input,boolean schedule){
        Result r=new Result(); String s=input==null?"":input.trim();
        if(schedule){
            int at=s.indexOf('@');
            if(at>=0){
                r.location=s.substring(at+1).replaceAll("\\s+"," ").trim();
                s=s.substring(0,at).trim();
            }
        }
        String work=" "+s+" ";
        Calendar cal=Calendar.getInstance(); cal.set(Calendar.SECOND,0); cal.set(Calendar.MILLISECOND,0);
        boolean weekday=false;
        Matcher m;
        // time first (remove)
        String ampm=null; int hour=-1,min=0;
        m=Pattern.compile("(오전|오후)?\\s*(\\d{1,2})\\s*:\\s*(\\d{2})").matcher(work);
        if(m.find()){ ampm=m.group(1); hour=Integer.parseInt(m.group(2)); min=Integer.parseInt(m.group(3)); work=work.replace(m.group(0)," "); }
        else { m=Pattern.compile("(오전|오후)?\\s*(\\d{1,2})\\s*시(?:\\s*(\\d{1,2})\\s*분)?").matcher(work);
            if(m.find()){ ampm=m.group(1); hour=Integer.parseInt(m.group(2)); min=m.group(3)==null?0:Integer.parseInt(m.group(3)); work=work.replace(m.group(0)," "); } }
        if(hour>=0){ r.hasTime=true; if("오후".equals(ampm)&&hour<12)hour+=12; if("오전".equals(ampm)&&hour==12)hour=0; }
        // date
        if(work.contains("모레")){ cal.add(Calendar.DAY_OF_YEAR,2); r.hasDate=true; work=work.replace("모레"," "); }
        else if(work.contains("내일")){ cal.add(Calendar.DAY_OF_YEAR,1); r.hasDate=true; work=work.replace("내일"," "); }
        else if(work.contains("오늘")){ r.hasDate=true; work=work.replace("오늘"," "); }
        else {
            m=Pattern.compile("(\\d{1,2})\\s*월\\s*(\\d{1,2})\\s*일").matcher(work);
            if(m.find()){ int mo=Integer.parseInt(m.group(1))-1, d=Integer.parseInt(m.group(2));
                Calendar now=Calendar.getInstance(); cal.set(now.get(Calendar.YEAR),mo,d);
                if(cal.getTimeInMillis()<now.getTimeInMillis()-86400000L) cal.add(Calendar.YEAR,1);
                r.hasDate=true; work=work.replace(m.group(0)," "); }
            else {
                String[] names={"일요일","월요일","화요일","수요일","목요일","금요일","토요일"};
                for(int i=0;i<names.length;i++) if(work.contains(names[i])){
                    int target=i+1; int diff=(target-cal.get(Calendar.DAY_OF_WEEK)+7)%7; cal.add(Calendar.DAY_OF_YEAR,diff);
                    r.hasDate=true; weekday=true; work=work.replace(names[i]," "); break; }
                if(!r.hasDate){ m=Pattern.compile("(\\d{1,2})\\s*일").matcher(work);
                    if(m.find()){ int d=Integer.parseInt(m.group(1)); Calendar now=Calendar.getInstance();
                        cal.set(Calendar.DAY_OF_MONTH,1); cal.set(Calendar.DAY_OF_MONTH,Math.min(d,cal.getActualMaximum(Calendar.DAY_OF_MONTH)));
                        if(d<now.get(Calendar.DAY_OF_MONTH)) cal.add(Calendar.MONTH,1);
                        r.hasDate=true; work=work.replace(m.group(0)," "); } }
            }
        }
        if(r.hasTime){ cal.set(Calendar.HOUR_OF_DAY,hour); cal.set(Calendar.MINUTE,min); }
        else { cal.set(Calendar.HOUR_OF_DAY,0); cal.set(Calendar.MINUTE,0); }
        if(weekday && r.hasTime && cal.getTimeInMillis()<System.currentTimeMillis()) cal.add(Calendar.DAY_OF_YEAR,7);
        r.when=cal;
        r.title=work.replaceAll("\\s+"," ").trim();
        if(r.title.isEmpty()) r.title="새 일정";
        return r;
    }
    // Extensive Korean keyword -> emoji dictionary. Longest keyword wins,
    // so e.g. 건강검진 beats 검진, 코드리뷰 beats 리뷰/코드, 미용실 beats 미용.
    private static final String[][] EMOJI_MAP={
        {"건강검진","🩺"}, {"코드리뷰","🔍"}, {"운전면허","🪪"}, {"장보기","🛒"}, {"미용실","💇"}, {"회의","📋"},
        {"미팅","🤝"}, {"개발","💻"}, {"코딩","💻"}, {"배포","🚀"}, {"테스트","🧪"}, {"버그","🐛"},
        {"병원","🏥"}, {"검진","🩺"}, {"진료","🏥"}, {"치과","🦷"}, {"약국","💊"}, {"약","💊"},
        {"운동","🏃"}, {"헬스","🏋️"}, {"요가","🧘"}, {"수영","🏊"}, {"등산","🥾"}, {"골프","⛳"},
        {"헤어","💇"}, {"미용","💇"}, {"네일","💅"}, {"저녁","🍽️"}, {"점심","🍽️"}, {"아침식사","🍽️"},
        {"식사","🍽️"}, {"밥약속","🍽️"}, {"커피","☕"}, {"카페","☕"}, {"술","🍺"}, {"맥주","🍺"},
        {"와인","🍷"}, {"생일","🎂"}, {"결혼","💍"}, {"데이트","💕"}, {"약속","🤝"}, {"여행","✈️"},
        {"비행기","✈️"}, {"항공","✈️"}, {"호텔","🏨"}, {"숙소","🏨"}, {"펜션","🏨"}, {"보험","🛡️"},
        {"자동차","🚗"}, {"정비","🔧"}, {"주유","⛽"}, {"주차","🅿️"}, {"쇼핑","🛍️"}, {"택배","📦"},
        {"반품","↩️"}, {"배송","🚚"}, {"은행","🏦"}, {"입금","💰"}, {"송금","💰"}, {"돈","💰"},
        {"월급","💰"}, {"요금","🧾"}, {"결제","💳"}, {"구독","🔄"}, {"해지","❌"}, {"학교","📚"},
        {"수업","📚"}, {"강의","📚"}, {"스터디","📚"}, {"공부","📚"}, {"시험","📝"}, {"과제","📝"},
        {"면접","👔"}, {"출근","🏢"}, {"퇴근","🏠"}, {"휴가","🌴"}, {"연차","🌴"}, {"영화","🎬"},
        {"공연","🎤"}, {"콘서트","🎤"}, {"게임","🎮"}, {"청소","🧹"}, {"빨래","👕"}, {"마트","🛒"},
        {"예약","📌"}, {"전화","📞"}, {"메일","✉️"}, {"이메일","✉️"}, {"보고서","📄"}, {"발표","🎤"},
        {"마감","⏰"}, {"만기","⏳"}, {"점검","🛠️"}, {"수리","🔧"}, {"이사","📦"}, {"계약","✍️"},
        {"세금","🧾"}, {"비자","🛂"}, {"여권","🛂"}, {"프로젝트","💼"}, {"업무","💼"}, {"상담","💬"},
        {"방문","🚪"}, {"신청","📝"}, {"서류","📄"}, {"갱신","🔄"}, {"리뷰","🔍"}, {"보고","📄"},
        {"야근","🌙"}, {"출장","🧳"}, {"교육","🎓"}, {"워크숍","🛠️"}, {"세미나","🎓"}, {"결혼식","💍"},
        {"돌잔치","🎂"}, {"장례","🕯️"}, {"제사","🙏"}, {"집들이","🏠"}, {"모임","🍻"}, {"회식","🍺"},
        {"동창회","🎓"}, {"졸업","🎓"}, {"입학","🎒"}, {"안과","👁️"}, {"피부과","🧴"}, {"한의원","🌿"},
        {"백신","💉"}, {"수술","🏥"}, {"입원","🏥"}, {"퇴원","🏠"}, {"커트","✂️"}, {"염색","🎨"},
        {"파마","🌀"}, {"수령","📦"}, {"카드값","💳"}, {"대출","🏦"}, {"가입","✍️"}, {"환불","↩️"},
        {"세차","🚿"}, {"자동차검사","🚗"}, {"타이어","🛞"}, {"기차","🚄"}, {"캠핑","🏕️"}, {"기념일","💐"},
        {"축구","⚽"}, {"야구","⚾"}, {"자격증","📜"}
    };
    public static boolean hasEmoji(String t){
        if(t==null) return false;
        return t.codePoints().anyMatch(cp->
            (cp>=0x1F000&&cp<=0x1FAFF)||(cp>=0x2600&&cp<=0x27BF)||cp==0xFE0F);
    }
    public static String emojiFor(String t){
        String best=null; int bestLen=-1;
        for(String[] e:EMOJI_MAP){
            if(t.contains(e[0]) && e[0].length()>bestLen){ best=e[1]; bestLen=e[0].length(); }
        }
        return best!=null?best:"📌";
    }
    // Prepend chosen emoji only when the title has no emoji already.
    public static String withEmoji(String t){
        return hasEmoji(t)?t:emojiFor(t)+" "+t;
    }
    public static String preview(Result r, boolean schedule){
        String[] wd={"일","월","화","수","목","금","토"};
        StringBuilder sb=new StringBuilder();
        if(r.hasDate){ sb.append(r.when.get(Calendar.MONTH)+1).append("월 ").append(r.when.get(Calendar.DAY_OF_MONTH)).append("일 ")
            .append(wd[r.when.get(Calendar.DAY_OF_WEEK)-1]).append("요일"); }
        if(r.hasTime) sb.append(String.format(Locale.KOREA," %02d:%02d",r.when.get(Calendar.HOUR_OF_DAY),r.when.get(Calendar.MINUTE)));
        else if(schedule&&r.hasDate) sb.append(" 종일");
        if(sb.length()>0) sb.append(" · ");
        sb.append(withEmoji(r.title));
        if(schedule&&r.location!=null&&!r.location.isEmpty()) sb.append(" 📍 ").append(r.location);
        return sb.toString();
    }
}
