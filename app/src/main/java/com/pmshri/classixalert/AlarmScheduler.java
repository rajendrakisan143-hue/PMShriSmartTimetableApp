package com.pmshri.classixalert;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AlarmScheduler {
    private static final String PREF="smart_timetable_settings";
    private static final class Candidate { long at; String title, body, voice; }
    public static String teacherKey(String name){ return "teacher:"+name; }
    public static String classKey(int c){ return "class:"+c; }
    public static String enabledKey(String id){ return "enabled_"+id; }
    public static String voiceKey(String id){ return "voice_"+id; }
    public static String advanceKey(String id){ return "advance_"+id; }
    public static String addressKey(String teacher){ return "address_"+teacher; }
    public static String classVoiceKey(String teacher){ return "class_voice_"+teacher; }
    public static String pronunciationKey(String teacher){ return "pronunciation_"+teacher; }
    public static String classPronunciationKey(String teacher){ return "class_pronunciation_"+teacher; }
    public static SharedPreferences prefs(Context c){ return c.getSharedPreferences(PREF,Context.MODE_PRIVATE); }

    public static synchronized void scheduleNext(Context context) {
        TimetableData.load(context);
        SharedPreferences p=prefs(context);
        List<String> profiles=new ArrayList<>();
        for(String t:TimetableData.teachers()) if(p.getBoolean(enabledKey(teacherKey(t)),false)) profiles.add(teacherKey(t));
        for(Integer c:TimetableData.classes()) if(p.getBoolean(enabledKey(classKey(c)),false)) profiles.add(classKey(c));
        AlarmManager am=(AlarmManager)context.getSystemService(Context.ALARM_SERVICE);
        Intent intent=new Intent(context,AlarmReceiver.class);
        PendingIntent pi=PendingIntent.getBroadcast(context,721,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        if(profiles.isEmpty()) { if(am!=null) am.cancel(pi); return; }
        long now=System.currentTimeMillis(); List<Candidate> candidates=new ArrayList<>();
        Calendar base=Calendar.getInstance();
        for(int offset=0;offset<8;offset++) {
            Calendar date=(Calendar)base.clone(); date.add(Calendar.DAY_OF_YEAR,offset);
            int dow=date.get(Calendar.DAY_OF_WEEK); int day=dow==Calendar.MONDAY?0:dow==Calendar.TUESDAY?1:dow==Calendar.WEDNESDAY?2:dow==Calendar.THURSDAY?3:dow==Calendar.FRIDAY?4:dow==Calendar.SATURDAY?5:-1;
            if(day<0) continue;
            for(String profile:profiles) {
                boolean teacher=profile.startsWith("teacher:"); String selected=profile.substring(profile.indexOf(':')+1);
                Map<Integer,List<TimetableData.Entry>> byPeriod=new HashMap<>();
                for(TimetableData.Entry e:TimetableData.all()) {
                    if(e.day!=day) continue;
                    boolean match=teacher?e.teacher.equals(selected):String.valueOf(e.clazz).equals(selected);
                    if(match) byPeriod.computeIfAbsent(e.period,k->new ArrayList<>()).add(e);
                }
                for(Map.Entry<Integer,List<TimetableData.Entry>> group:byPeriod.entrySet()) {
                    int period=group.getKey(); Calendar start=(Calendar)date.clone(); String[] hm=TimetableData.STARTS[period-1].split(":");
                    start.set(Calendar.HOUR_OF_DAY,Integer.parseInt(hm[0])); start.set(Calendar.MINUTE,Integer.parseInt(hm[1])); start.set(Calendar.SECOND,0); start.set(Calendar.MILLISECOND,0);
                    boolean advance=p.getBoolean(advanceKey(profile),false); long trigger=start.getTimeInMillis()-(advance?120000L:0L);
                    if(trigger<=now) continue;
                    List<TimetableData.Entry> list=group.getValue();
                    String body=buildBody(profile,list,period,advance);
                    String voice=p.getBoolean(voiceKey(profile),true)?buildVoice(context,profile,list,period):"";
                    Candidate c=new Candidate(); c.at=trigger; c.title=advance?"Upcoming period in 2 minutes":"Period started"; c.body=body; c.voice=voice; candidates.add(c);
                }
            }
        }
        if(candidates.isEmpty()){ if(am!=null)am.cancel(pi); return; }
        long first=Long.MAX_VALUE; for(Candidate c:candidates) if(c.at<first) first=c.at;
        StringBuilder body=new StringBuilder(), voice=new StringBuilder(); boolean isAdvance=false;
        for(Candidate c:candidates) if(c.at==first){ if(body.length()>0)body.append("\n"); body.append(c.body); if(c.voice!=null&&!c.voice.isEmpty()){if(voice.length()>0)voice.append(" ");voice.append(c.voice);} isAdvance=c.title.startsWith("Upcoming"); }
        intent.putExtra("title",isAdvance?"Upcoming period in 2 minutes":"Period started"); intent.putExtra("body",body.toString()); intent.putExtra("voice",voice.toString());
        pi=PendingIntent.getBroadcast(context,721,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        if(am!=null){
            try { if(Build.VERSION.SDK_INT>=23) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,first,pi); else am.setExact(AlarmManager.RTC_WAKEUP,first,pi); }
            catch(SecurityException ex){ am.set(AlarmManager.RTC_WAKEUP,first,pi); }
        }
    }
    private static String buildBody(String profile,List<TimetableData.Entry> list,int period,boolean advance){
        StringBuilder b=new StringBuilder();
        if(profile.startsWith("teacher:")){
            TimetableData.Entry e=list.get(0); b.append(TimetableData.nice(e.teacher)).append(" · ").append(TimetableData.ordinal(period)).append(" period · Class ").append(e.clazz).append(" · ").append(TimetableData.subjectName(e.subject));
        } else {
            for(TimetableData.Entry e:list){ if(b.length()>0)b.append(" | "); b.append("Class ").append(e.clazz).append(" · P").append(period).append(" · ").append(TimetableData.subjectName(e.subject)).append(" · ").append(TimetableData.nice(e.teacher)); }
        }
        return b.toString();
    }
    private static String buildVoice(Context c,String profile,List<TimetableData.Entry> list,int period){
        SharedPreferences p=prefs(c); StringBuilder b=new StringBuilder();
        if(profile.startsWith("teacher:")){
            TimetableData.Entry e=list.get(0); String address=p.getString(addressKey(e.teacher),TimetableData.defaultTeacherVoice(e.teacher));
            String pronunciation=p.getString(pronunciationKey(e.teacher),"");
            if(!pronunciation.isEmpty()) address=address.replace(TimetableData.nice(e.teacher),pronunciation).replace(e.teacher,pronunciation);
            return address+", your next period, "+TimetableData.ordinal(period)+" period, Class "+TimetableData.classWord(e.clazz)+" – "+TimetableData.subjectName(e.subject)+".";
        }
        for(TimetableData.Entry e:list){
            if(b.length()>0)b.append(" ");
            String label=p.getString(classVoiceKey(e.teacher),TimetableData.nice(e.teacher.split("\\s+")[0])+" Sir");
            String pronunciation=p.getString(classPronunciationKey(e.teacher),"");
            if(!pronunciation.isEmpty()) label=pronunciation;
            b.append("Class ").append(TimetableData.classWord(e.clazz)).append(". ").append(TimetableData.ordinal(period)).append(" period. ").append(TimetableData.subjectName(e.subject)).append(" by ").append(label).append(".");
        }
        return b.toString();
    }
    private AlarmScheduler(){}
}
