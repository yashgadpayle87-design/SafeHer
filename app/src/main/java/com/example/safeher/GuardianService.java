package com.example.safeher;
import android.Manifest;import android.app.*;import android.content.*;import android.content.pm.*;import android.os.*;import android.speech.*;import java.util.*;
public class GuardianService extends Service {
    SpeechRecognizer sr; final Handler h=new Handler(Looper.getMainLooper()); boolean run,hi=true; long last; Notification.Builder nb;
    static final Map<String,String[]> AL=new HashMap<>();
    static{AL.put("bachao",new String[]{"बचाओ","बचाव","बचा ओ","bachaao","bacchao","bachau"});AL.put("redalert",new String[]{"रेड अलर्ट","रेडअलर्ट"});
        AL.put("helpme",new String[]{"हेल्प मी","हेल्पमी","help me"});AL.put("madad",new String[]{"मदद","मदत","madat"});}
    String code(){return getSharedPreferences("p",0).getString("code","Bachao");}
    void note(String s){try{getSystemService(NotificationManager.class).notify(1,nb.setContentText(s).build());}catch(Exception e){}}
    @Override public int onStartCommand(Intent in,int f,int id){
        Sos.channels(this);Sos.startLoc(this);
        nb=new Notification.Builder(this,"guard").setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("SafeHer Guardian active").setContentText("Listening for '"+code()+"'").setOngoing(true);
        int t=ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)t|=ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION;
        try{startForeground(1,nb.build(),t);}catch(Exception e){Sos.toast(this,"Guardian start nahi hua: "+e.getMessage());stopSelf();return START_NOT_STICKY;}
        if(!SpeechRecognizer.isRecognitionAvailable(this))Sos.toast(this,"Is phone me speech recognition nahi hai (Google app / Speech services chahiye)");
        Sos.guardian=true;run=true;h.post(this::listen);return START_STICKY;
    }
    void listen(){
        if(!run)return;
        if(Sos.rec){h.postDelayed(this::listen,3000);return;}
        if(sr!=null)sr.destroy();
        sr=SpeechRecognizer.createSpeechRecognizer(this);
        sr.setRecognitionListener(new RecognitionListener(){
            public void onPartialResults(Bundle b){check(b);}
            public void onResults(Bundle b){check(b);h.postDelayed(GuardianService.this::listen,200);}
            public void onError(int e){h.postDelayed(GuardianService.this::listen,(e==SpeechRecognizer.ERROR_RECOGNIZER_BUSY||e==SpeechRecognizer.ERROR_CLIENT)?1500:400);}
            public void onReadyForSpeech(Bundle b){} public void onBeginningOfSpeech(){} public void onRmsChanged(float v){}
            public void onBufferReceived(byte[] b){} public void onEndOfSpeech(){} public void onEvent(int t,Bundle b){}
        });
        hi=!hi; // alternate Hindi / English so both pronunciations are caught
        Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE,hi?"hi-IN":"en-IN");i.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true);
        sr.startListening(i);
    }
    void check(Bundle b){
        ArrayList<String> r=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);if(r==null||r.isEmpty())return;
        Sos.heard=r.get(0);note("Heard: "+r.get(0));
        for(String s:r)if(match(s,code())){long n=System.currentTimeMillis();if(n-last>30000){last=n;Sos.trigger(this);}return;}
    }
    static String norm(String s){return s.toLowerCase().replaceAll("[^a-z\\u0900-\\u097F]","");}
    static boolean match(String heard,String code){
        String h=norm(heard),c=norm(code);if(h.isEmpty()||c.isEmpty())return false;
        if(h.contains(c))return true;
        String[] al=AL.get(c);if(al!=null)for(String a:al)if(h.contains(norm(a)))return true;
        for(String w:heard.toLowerCase().split("\\s+")){String x=norm(w);if(x.length()>=3&&c.length()>=4&&lev(x,c)<=Math.max(1,c.length()/4))return true;}
        return false;
    }
    static int lev(String a,String b){int[] p=new int[b.length()+1],q=new int[b.length()+1];for(int j=0;j<=b.length();j++)p[j]=j;
        for(int i=1;i<=a.length();i++){q[0]=i;for(int j=1;j<=b.length();j++)q[j]=Math.min(Math.min(q[j-1],p[j])+1,p[j-1]+(a.charAt(i-1)==b.charAt(j-1)?0:1));int[] t=p;p=q;q=t;}return p[b.length()];}
    @Override public void onDestroy(){run=false;Sos.guardian=false;h.removeCallbacksAndMessages(null);if(sr!=null)sr.destroy();super.onDestroy();}
    @Override public IBinder onBind(Intent i){return null;}
}