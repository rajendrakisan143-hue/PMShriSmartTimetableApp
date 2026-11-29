package com.pmshri.classixalert;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import java.util.Locale;

public class AlarmReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent){
        String title=intent.getStringExtra("title"); if(title==null)title="Period Alert";
        String body=intent.getStringExtra("body"); if(body==null)body="Your next period is starting.";
        String voice=intent.getStringExtra("voice");
        showNotification(context,title,body);
        if(voice!=null&&!voice.trim().isEmpty()){
            final PendingResult pending=goAsync();
            final TextToSpeech[] engine=new TextToSpeech[1];
            engine[0]=new TextToSpeech(context,status->{
                if(status==TextToSpeech.SUCCESS && engine[0]!=null){
                    engine[0].setLanguage(Locale.UK);
                    engine[0].setOnUtteranceProgressListener(new UtteranceProgressListener(){
                        @Override public void onStart(String id){}
                        @Override public void onDone(String id){ if(engine[0]!=null)engine[0].shutdown(); pending.finish(); }
                        @Override public void onError(String id){ if(engine[0]!=null)engine[0].shutdown(); pending.finish(); }
                    });
                    int result=engine[0].speak(voice,TextToSpeech.QUEUE_FLUSH,null,"period_alert");
                    if(result==TextToSpeech.ERROR){engine[0].shutdown();pending.finish();}
                } else { if(engine[0]!=null)engine[0].shutdown(); pending.finish(); }
            });
        }
        AlarmScheduler.scheduleNext(context);
    }
    static void showNotification(Context c,String title,String body){
        NotificationManager nm=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=26){ NotificationChannel ch=new NotificationChannel("period_alerts","Period alerts",NotificationManager.IMPORTANCE_HIGH); ch.setDescription("School period notifications"); nm.createNotificationChannel(ch); }
        android.app.Notification.Builder b=Build.VERSION.SDK_INT>=26?new android.app.Notification.Builder(c,"period_alerts"):new android.app.Notification.Builder(c);
        b.setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle(title).setContentText(body).setStyle(new android.app.Notification.BigTextStyle().bigText(body)).setAutoCancel(true);
        nm.notify((int)(System.currentTimeMillis()%100000),b.build());
    }
}
