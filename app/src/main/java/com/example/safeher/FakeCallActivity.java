package com.example.safeher;
import android.app.Activity;import android.graphics.Color;import android.media.*;import android.os.*;import android.speech.tts.TextToSpeech;import android.view.*;import android.widget.*;import java.util.*;
public class FakeCallActivity extends Activity implements TextToSpeech.OnInitListener {
    Ringtone ring; TextToSpeech tts; Handler h=new Handler(Looper.getMainLooper()); boolean ready,answered; TextView st;
    static final String LINE="हैलो, मैं पुलिस कंट्रोल रूम से बोल रहा हूँ। आप कहाँ हो? हम आ रहे हैं, एक मिनट में पहुँच रहे हैं। लाइन पर बने रहिए।";
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setGravity(Gravity.CENTER);l.setBackgroundColor(Color.rgb(15,10,30));
        TextView n=new TextView(this);n.setText("Police Control Room");n.setTextColor(Color.WHITE);n.setTextSize(28);
        st=new TextView(this);st.setText("Incoming call…");st.setTextColor(Color.LTGRAY);st.setTextSize(16);
        Button a=new Button(this);a.setText("Answer");a.setOnClickListener(v->answer());
        Button d=new Button(this);d.setText("Decline");d.setOnClickListener(v->finish());
        l.addView(n);l.addView(st);l.addView(a);l.addView(d);setContentView(l);
        tts=new TextToSpeech(this,this);
        ring=RingtoneManager.getRingtone(this,RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE));ring.setLooping(true);ring.play();
        h.postDelayed(this::answer,2500); // auto-answer so it works with phone in pocket
    }
    @Override public void onInit(int s){tts.setLanguage(new Locale("hi","IN"));ready=true;if(answered)speak();}
    void answer(){
        if(answered)return;answered=true;if(ring!=null)ring.stop();st.setText("Connected • 00:01");
        AudioManager am=getSystemService(AudioManager.class);am.setStreamVolume(AudioManager.STREAM_MUSIC,am.getStreamMaxVolume(AudioManager.STREAM_MUSIC),0);
        if(ready)speak();
    }
    void speak(){
        Bundle p=new Bundle();p.putInt(TextToSpeech.Engine.KEY_PARAM_STREAM,AudioManager.STREAM_MUSIC);
        for(int i=0;i<3;i++){tts.speak(LINE,TextToSpeech.QUEUE_ADD,p,"l"+i);tts.playSilentUtterance(1200,TextToSpeech.QUEUE_ADD,"s"+i);}
    }
    @Override protected void onDestroy(){if(ring!=null)ring.stop();if(tts!=null){tts.stop();tts.shutdown();}h.removeCallbacksAndMessages(null);super.onDestroy();}
}
