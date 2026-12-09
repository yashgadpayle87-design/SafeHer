package com.example.safeher;
import android.app.Activity;import android.content.*;import android.graphics.Color;import android.os.*;import android.view.*;import android.widget.*;
public class SosActivity extends Activity {
    Handler h=new Handler(Looper.getMainLooper()); boolean toFake;
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD);
        LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setGravity(Gravity.CENTER);l.setBackgroundColor(Color.rgb(190,18,60));l.setPadding(40,40,40,40);
        TextView t=new TextView(this);t.setText("🚨 SOS ACTIVE\nLocation sent to your contacts\nRecording video + audio\nFake police call in 8 seconds");t.setTextColor(Color.WHITE);t.setTextSize(22);t.setGravity(Gravity.CENTER);
        Button stop=new Button(this);stop.setText("I AM SAFE – STOP");stop.setOnClickListener(v->{h.removeCallbacksAndMessages(null);Sos.sirenOff();stopService(new Intent(this,Sos.EvidenceService.class));finish();});
        Button call=new Button(this);call.setText("Fake Police Call now");call.setOnClickListener(v->fake());
        l.addView(t);l.addView(call);l.addView(stop);setContentView(l);
        Sos.sirenOn(this);
        try{startForegroundService(new Intent(this,Sos.EvidenceService.class));}catch(Exception e){}
        ((Vibrator)getSystemService(VIBRATOR_SERVICE)).vibrate(VibrationEffect.createWaveform(new long[]{0,500,300},0));
        if(getSharedPreferences("p",0).getBoolean("fake",true))h.postDelayed(this::fake,8000);
    }
    void fake(){h.removeCallbacksAndMessages(null);Sos.sirenOff();startActivity(new Intent(this,FakeCallActivity.class));finish();}
    @Override protected void onDestroy(){Sos.sirenOff();((Vibrator)getSystemService(VIBRATOR_SERVICE)).cancel();super.onDestroy();}
}