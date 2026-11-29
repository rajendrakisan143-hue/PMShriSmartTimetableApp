package com.pmshri.classixalert;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BLUE=Color.rgb(7,70,158), PALE=Color.rgb(239,246,255), INK=Color.rgb(28,43,65), MUTED=Color.rgb(91,105,125);
    private LinearLayout root, content, scheduleBox;
    private boolean teacherMode=true, building=false;
    private String selectedTeacher=""; private int selectedClass=9;
    private AutoCompleteTextView selector;
    private Switch alertSwitch, voiceSwitch, advanceSwitch;
    private EditText voiceAddress, classVoiceAddress, pronunciationAddress, classPronunciationAddress;
    private TextView profileTitle, statusText;

    @Override public void onCreate(Bundle state){ super.onCreate(state); TimetableData.load(this); selectedTeacher=getPreferences(0).getString("selected_teacher", TimetableData.teachers().isEmpty()?"":TimetableData.teachers().get(0)); selectedClass=getPreferences(0).getInt("selected_class",9); teacherMode=getPreferences(0).getBoolean("teacher_mode",true); buildScreen(); AlarmScheduler.scheduleNext(this); }
    @Override protected void onResume(){ super.onResume(); if(root!=null) refreshSettings(); AlarmScheduler.scheduleNext(this); }

    private void buildScreen(){
        ScrollView scroll=new ScrollView(this); scroll.setFillViewport(true); root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(16),dp(14),dp(16),dp(24)); root.setBackgroundColor(Color.rgb(247,249,253)); scroll.addView(root); setContentView(scroll);
        LinearLayout header=new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(dp(8),dp(8),dp(8),dp(12));
        android.widget.ImageView icon=new android.widget.ImageView(this); icon.setImageResource(com.pmshri.classixalert.R.drawable.app_icon); header.addView(icon,new LinearLayout.LayoutParams(dp(58),dp(58)));
        LinearLayout titles=new LinearLayout(this); titles.setOrientation(LinearLayout.VERTICAL); titles.setPadding(dp(12),0,0,0);
        TextView title=text("PM SHRI SMART TIMETABLE",21,BLUE,true); titles.addView(title); TextView sub=text("Teacher-wise  •  Class-wise  •  Period alerts",12,MUTED,false); titles.addView(sub); header.addView(titles,new LinearLayout.LayoutParams(0,-2,1)); root.addView(header);
        LinearLayout tabs=new LinearLayout(this); tabs.setOrientation(LinearLayout.HORIZONTAL); Button teacherBtn=button("TEACHER-WISE",BLUE,Color.WHITE); Button classBtn=button("CLASS-WISE",Color.rgb(230,237,248),BLUE); tabs.addView(teacherBtn,new LinearLayout.LayoutParams(0,dp(48),1)); LinearLayout.LayoutParams tab2=new LinearLayout.LayoutParams(0,dp(48),1);tab2.leftMargin=dp(8);tabs.addView(classBtn,tab2);root.addView(tabs);
        teacherBtn.setOnClickListener(v->{teacherMode=true;getPreferences(0).edit().putBoolean("teacher_mode",true).apply();buildScreen();}); classBtn.setOnClickListener(v->{teacherMode=false;getPreferences(0).edit().putBoolean("teacher_mode",false).apply();buildScreen();});
        profileTitle=text(teacherMode?"SELECT TEACHER":"SELECT CLASS",16,INK,true); profileTitle.setPadding(dp(4),dp(18),0,dp(6)); root.addView(profileTitle);
        selector=new AutoCompleteTextView(this); selector.setSingleLine(true); selector.setTextSize(16); selector.setPadding(dp(12),dp(10),dp(12),dp(10)); selector.setThreshold(0); selector.setBackgroundColor(Color.WHITE);
        List<String> options=new ArrayList<>(); if(teacherMode){for(String t:TimetableData.teachers())options.add(TimetableData.nice(t));}else{for(Integer c:TimetableData.classes())options.add("Class "+c);}
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_dropdown_item_1line,options); selector.setAdapter(adapter);
        String selected=teacherMode?TimetableData.nice(selectedTeacher):"Class "+selectedClass; selector.setText(selected,false); root.addView(selector,new LinearLayout.LayoutParams(-1,dp(52)));
        selector.setOnClickListener(v->selector.showDropDown()); selector.setOnItemClickListener((parent,view,pos,id)->{ String chosen=String.valueOf(parent.getItemAtPosition(pos)); if(teacherMode){for(String t:TimetableData.teachers())if(TimetableData.nice(t).equals(chosen)){selectedTeacher=t;break;}getPreferences(0).edit().putString("selected_teacher",selectedTeacher).apply();}else{try{selectedClass=Integer.parseInt(chosen.replace("Class ","").trim());}catch(Exception ignored){}getPreferences(0).edit().putInt("selected_class",selectedClass).apply();} buildScreen(); });
        addAlertPanel();
        TextView scheduleTitle=text("WEEKLY TIMETABLE",17,BLUE,true);scheduleTitle.setPadding(0,dp(20),0,dp(8));root.addView(scheduleTitle);
        scheduleBox=new LinearLayout(this); scheduleBox.setOrientation(LinearLayout.VERTICAL); root.addView(scheduleBox); renderSchedule();
        TextView footer=text("School time: 10:15 AM – 4:00 PM   •   Lunch: 1:15–1:45 PM\nOffline timetable • Monday to Saturday",12,MUTED,false);footer.setGravity(Gravity.CENTER);footer.setPadding(0,dp(20),0,dp(6));root.addView(footer);
    }

    private void addAlertPanel(){
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(14),dp(12),dp(14),dp(12));panel.setBackgroundColor(Color.WHITE);LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2);pp.topMargin=dp(14);root.addView(panel,pp);
        TextView h=text("ALERT SETTINGS",15,BLUE,true);panel.addView(h);
        String id=currentProfile();
        alertSwitch=new Switch(this);alertSwitch.setText("Enable alerts for this selection");alertSwitch.setTextSize(14);panel.addView(alertSwitch);
        voiceSwitch=new Switch(this);voiceSwitch.setText("English voice announcement");voiceSwitch.setTextSize(14);panel.addView(voiceSwitch);
        advanceSwitch=new Switch(this);advanceSwitch.setText("Notify 2 minutes before period");advanceSwitch.setTextSize(14);panel.addView(advanceSwitch);
        if(teacherMode){
            TextView label=text("Teacher-wise greeting name",12,MUTED,true);label.setPadding(0,dp(8),0,dp(3));panel.addView(label);
            voiceAddress=new EditText(this);voiceAddress.setSingleLine(true);voiceAddress.setTextSize(14);voiceAddress.setHint("Example: Kishan Sir");voiceAddress.setText(AlarmScheduler.prefs(this).getString(AlarmScheduler.addressKey(selectedTeacher),TimetableData.defaultTeacherVoice(selectedTeacher)));panel.addView(voiceAddress);
            TextView classLabel=text("Name spoken in class-wise announcements",12,MUTED,true);classLabel.setPadding(0,dp(8),0,dp(3));panel.addView(classLabel);
            classVoiceAddress=new EditText(this);classVoiceAddress.setSingleLine(true);classVoiceAddress.setTextSize(14);classVoiceAddress.setHint("Example: Rajendra Sir");classVoiceAddress.setText(AlarmScheduler.prefs(this).getString(AlarmScheduler.classVoiceKey(selectedTeacher),TimetableData.nice(selectedTeacher.split("\\s+")[0])+" Sir"));panel.addView(classVoiceAddress);
            TextView pronLabel=text("Teacher name pronunciation (how the voice should say your name)",12,MUTED,true);pronLabel.setPadding(0,dp(8),0,dp(3));panel.addView(pronLabel);
            pronunciationAddress=new EditText(this);pronunciationAddress.setSingleLine(true);pronunciationAddress.setTextSize(14);pronunciationAddress.setHint("Example: Raa-jen-dra Kee-shun");pronunciationAddress.setText(AlarmScheduler.prefs(this).getString(AlarmScheduler.pronunciationKey(selectedTeacher),""));panel.addView(pronunciationAddress);
            TextView classPronLabel=text("Pronunciation used in class-wise announcements",12,MUTED,true);classPronLabel.setPadding(0,dp(8),0,dp(3));panel.addView(classPronLabel);
            classPronunciationAddress=new EditText(this);classPronunciationAddress.setSingleLine(true);classPronunciationAddress.setTextSize(14);classPronunciationAddress.setHint("Example: Raa-jen-dra Kee-shun");classPronunciationAddress.setText(AlarmScheduler.prefs(this).getString(AlarmScheduler.classPronunciationKey(selectedTeacher),""));panel.addView(classPronunciationAddress);
            Button previewName=button("PREVIEW NAME PRONUNCIATION",Color.rgb(232,241,255),BLUE);LinearLayout.LayoutParams pn=new LinearLayout.LayoutParams(-1,dp(42));pn.topMargin=dp(6);panel.addView(previewName,pn);
            previewName.setOnClickListener(v->{String pronunciation=pronunciationAddress.getText().toString().trim();if(pronunciation.isEmpty())pronunciation=voiceAddress.getText().toString().trim();speak(pronunciation.isEmpty()?TimetableData.nice(selectedTeacher):pronunciation);});
            Button saveName=button("SAVE VOICE NAMES",Color.rgb(232,241,255),BLUE);LinearLayout.LayoutParams sn=new LinearLayout.LayoutParams(-1,dp(42));sn.topMargin=dp(6);panel.addView(saveName,sn);saveName.setOnClickListener(v->{String value=voiceAddress.getText().toString().trim();String classValue=classVoiceAddress.getText().toString().trim();android.content.SharedPreferences.Editor ed=AlarmScheduler.prefs(this).edit();if(!value.isEmpty())ed.putString(AlarmScheduler.addressKey(selectedTeacher),value);if(!classValue.isEmpty())ed.putString(AlarmScheduler.classVoiceKey(selectedTeacher),classValue);ed.putString(AlarmScheduler.pronunciationKey(selectedTeacher),pronunciationAddress.getText().toString().trim());ed.putString(AlarmScheduler.classPronunciationKey(selectedTeacher),classPronunciationAddress.getText().toString().trim());ed.apply();Toast.makeText(this,"Voice names saved",Toast.LENGTH_SHORT).show();});
        }
        LinearLayout actions=new LinearLayout(this);Button enable=button("ENABLE / UPDATE ALERTS",BLUE,Color.WHITE);Button test=button("TEST VOICE",Color.rgb(232,241,255),BLUE);LinearLayout.LayoutParams a=new LinearLayout.LayoutParams(0,dp(46),1);a.topMargin=dp(10);actions.addView(enable,a);LinearLayout.LayoutParams b=new LinearLayout.LayoutParams(0,dp(46),1);b.leftMargin=dp(8);b.topMargin=dp(10);actions.addView(test,b);panel.addView(actions);
        Button testNotification=button("TEST NOTIFICATION",Color.rgb(242,245,250),INK);LinearLayout.LayoutParams tn=new LinearLayout.LayoutParams(-1,dp(42));tn.topMargin=dp(7);panel.addView(testNotification,tn);
        statusText=text("Alerts are off for this selection",12,MUTED,false);statusText.setPadding(0,dp(8),0,0);panel.addView(statusText);
        refreshSettings();
        alertSwitch.setOnCheckedChangeListener((v,checked)->saveSwitch(AlarmScheduler.enabledKey(id),checked));
        voiceSwitch.setOnCheckedChangeListener((v,checked)->AlarmScheduler.prefs(this).edit().putBoolean(AlarmScheduler.voiceKey(id),checked).apply());
        advanceSwitch.setOnCheckedChangeListener((v,checked)->{AlarmScheduler.prefs(this).edit().putBoolean(AlarmScheduler.advanceKey(id),checked).apply();AlarmScheduler.scheduleNext(this);});
        enable.setOnClickListener(v->{
            if(Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},41);}
            if(Build.VERSION.SDK_INT>=31){AlarmManager am=(AlarmManager)getSystemService(ALARM_SERVICE);if(am!=null&&!am.canScheduleExactAlarms()){startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:"+getPackageName())));}}
            alertSwitch.setChecked(true);saveSwitch(AlarmScheduler.enabledKey(id),true);Toast.makeText(this,"Alerts enabled for this selection",Toast.LENGTH_SHORT).show();
        });
        test.setOnClickListener(v->speak(testVoiceText()));
        testNotification.setOnClickListener(v->AlarmReceiver.showNotification(this,"Test notification","PM SHRI Smart Timetable notifications are working."));
    }
    private void saveSwitch(String key,boolean checked){AlarmScheduler.prefs(this).edit().putBoolean(key,checked).apply();AlarmScheduler.scheduleNext(this);if(statusText!=null)statusText.setText(checked?"Alerts enabled for this selection":"Alerts are off for this selection");}
    private void refreshSettings(){if(alertSwitch==null)return;String id=currentProfile();building=true;alertSwitch.setChecked(AlarmScheduler.prefs(this).getBoolean(AlarmScheduler.enabledKey(id),false));voiceSwitch.setChecked(AlarmScheduler.prefs(this).getBoolean(AlarmScheduler.voiceKey(id),true));advanceSwitch.setChecked(AlarmScheduler.prefs(this).getBoolean(AlarmScheduler.advanceKey(id),false));if(statusText!=null)statusText.setText(alertSwitch.isChecked()?"Alerts enabled for this selection":"Alerts are off for this selection");building=false;}
    private String currentProfile(){return teacherMode?AlarmScheduler.teacherKey(selectedTeacher):AlarmScheduler.classKey(selectedClass);}

    private void renderSchedule(){
        if(scheduleBox==null)return;scheduleBox.removeAllViews();boolean landscape=getResources().getConfiguration().orientation==Configuration.ORIENTATION_LANDSCAPE;
        if(landscape){
            GridLayout grid=new GridLayout(this);grid.setColumnCount(3);grid.setUseDefaultMargins(true);scheduleBox.addView(grid,new LinearLayout.LayoutParams(-1,-2));
            for(int d=0;d<6;d++){LinearLayout card=dayCard(d);GridLayout.LayoutParams lp=new GridLayout.LayoutParams();lp.width=0;lp.height=-2;lp.columnSpec=GridLayout.spec(d%3,1f);lp.setMargins(dp(3),dp(3),dp(3),dp(3));grid.addView(card,lp);}
        }else{for(int d=0;d<6;d++)scheduleBox.addView(dayCard(d));}
    }
    private LinearLayout dayCard(int day){
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setPadding(dp(12),dp(10),dp(12),dp(10));card.setBackgroundColor(Color.WHITE);LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=dp(8);card.setLayoutParams(cp);
        TextView dh=text(TimetableData.DAYS[day].toUpperCase(),14,BLUE,true);card.addView(dh);
        List<TimetableData.Entry> found=new ArrayList<>();for(TimetableData.Entry e:TimetableData.all())if(e.day==day&&(teacherMode?e.teacher.equals(selectedTeacher):e.clazz==selectedClass))found.add(e);
        if(found.isEmpty()){TextView none=text("No scheduled periods",12,MUTED,false);none.setPadding(0,dp(6),0,0);card.addView(none);}
        else for(TimetableData.Entry e:found){LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.VERTICAL);row.setPadding(0,dp(6),0,dp(6));TextView line=text("P"+e.period+"  "+TimetableData.STARTS[e.period-1]+"–"+TimetableData.ENDS[e.period-1]+"   "+TimetableData.subjectName(e.subject),13,INK,true);row.addView(line);String detail=teacherMode?"Class "+e.clazz:"Teacher: "+TimetableData.nice(e.teacher);TextView who=text(detail,12,MUTED,false);row.addView(who);card.addView(row);}
        return card;
    }
    private String testVoiceText(){
        TimetableData.Entry sample=null;
        for(TimetableData.Entry e:TimetableData.all()){
            if(teacherMode?e.teacher.equals(selectedTeacher):e.clazz==selectedClass){sample=e;break;}
        }
        if(sample==null)return "PM SHRI Smart Timetable voice test.";
        if(teacherMode){String address=AlarmScheduler.prefs(this).getString(AlarmScheduler.addressKey(selectedTeacher),TimetableData.defaultTeacherVoice(selectedTeacher));String pronunciation=AlarmScheduler.prefs(this).getString(AlarmScheduler.pronunciationKey(selectedTeacher),"");if(!pronunciation.isEmpty())address=address.replace(TimetableData.nice(selectedTeacher),pronunciation).replace(selectedTeacher,pronunciation);return address+", your next period, "+TimetableData.ordinal(sample.period)+" period, Class "+TimetableData.classWord(sample.clazz)+" – "+TimetableData.subjectName(sample.subject)+".";}
        String label=AlarmScheduler.prefs(this).getString(AlarmScheduler.classVoiceKey(sample.teacher),TimetableData.nice(sample.teacher.split("\\s+")[0])+" Sir");
        String pronunciation=AlarmScheduler.prefs(this).getString(AlarmScheduler.classPronunciationKey(sample.teacher),"");if(!pronunciation.isEmpty())label=pronunciation;
        return "Class "+TimetableData.classWord(sample.clazz)+". "+TimetableData.ordinal(sample.period)+" period. "+TimetableData.subjectName(sample.subject)+" by "+label+".";
    }
    private void speak(String message){ttsSpeak(message);}
    private TextToSpeech testEngine;
    private void ttsSpeak(String message){if(testEngine!=null)testEngine.shutdown();testEngine=new TextToSpeech(this,status->{if(status==TextToSpeech.SUCCESS){testEngine.setLanguage(Locale.UK);testEngine.speak(message,TextToSpeech.QUEUE_FLUSH,null,"test_voice");}});}
    private TextView text(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    private Button button(String s,int bg,int fg){Button b=new Button(this);b.setText(s);b.setTextSize(12);b.setAllCaps(false);b.setTextColor(fg);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(bg));return b;}
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
}
