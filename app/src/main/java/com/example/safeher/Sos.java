package com.example.safeher;
import android.Manifest;import android.app.*;import android.content.*;import android.content.pm.*;import android.graphics.SurfaceTexture;import android.hardware.Camera;import android.location.*;import android.media.*;import android.net.Uri;import android.os.*;import android.provider.MediaStore;import android.telephony.SmsManager;import android.widget.Toast;import java.text.SimpleDateFormat;import java.util.*;
public class Sos {
    public static volatile boolean rec,guardian; public static volatile String heard="";
    static LocationListener ll; static AudioTrack sirenT;
    static void toast(Context c,String m){Context a=c.getApplicationContext();new Handler(Looper.getMainLooper()).post(()->Toast.makeText(a,m,Toast.LENGTH_LONG).show());}
    static void channels(Context c){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("guard","Guardian",NotificationManager.IMPORTANCE_LOW));
        nm.createNotificationChannel(new NotificationChannel("alert","SOS Alert",NotificationManager.IMPORTANCE_HIGH));
    }
    /* ---------- LIVE LOCATION ---------- */
    static void save(Context c,Location l){c.getSharedPreferences("p",0).edit().putString("loc",l.getLatitude()+","+l.getLongitude()).putLong("locT",System.currentTimeMillis()).apply();}
    static void startLoc(Context c){
        if(ll!=null)return;
        try{
            final Context a=c.getApplicationContext();
            LocationManager lm=(LocationManager)a.getSystemService(Context.LOCATION_SERVICE);
            ll=new LocationListener(){
                public void onLocationChanged(Location l){save(a,l);}
                public void onProviderEnabled(String p){} public void onProviderDisabled(String p){} public void onStatusChanged(String p,int s,Bundle b){}
            };
            for(String p:new String[]{LocationManager.GPS_PROVIDER,LocationManager.NETWORK_PROVIDER})
                if(lm.isProviderEnabled(p))lm.requestLocationUpdates(p,2000,0,ll,Looper.getMainLooper());
            for(String p:lm.getProviders(true)){Location l=lm.getLastKnownLocation(p);if(l!=null)save(a,l);}
        }catch(SecurityException e){ll=null;}
    }
    static String getLoc(Context c){return c.getSharedPreferences("p",0).getString("loc","");}
    static String loc(Context c){String s=getLoc(c);return s.isEmpty()?"location unavailable":"https://maps.google.com/?q="+s;}
    /* ---------- SMS ---------- */
    static int sms(Context c){
        String msg="SOS! I need help. My live location: "+loc(c);int n=0;
        try{SmsManager sm=c.getSystemService(SmsManager.class);
            for(String x:c.getSharedPreferences("p",0).getString("nums","").split(",")){x=x.trim();
                if(x.length()>5){sm.sendMultipartTextMessage(x,null,sm.divideMessage(msg),null,null);n++;}}
        }catch(Exception e){toast(c,"SMS failed: "+e.getMessage());return 0;}
        toast(c,n>0?"SOS SMS sent to "+n+" number(s)":"No trusted numbers saved – add them in Profile");
        return n;
    }
    /* ---------- SIREN (works even if phone ringtone is silent) ---------- */
    static void sirenOn(Context c){
        if(sirenT!=null)return;
        try{int sr=22050,n=sr*2;short[] b=new short[n];double ph=0;
            for(int i=0;i<n;i++){double f=700+500*Math.sin(2*Math.PI*i/(double)n);ph+=2*Math.PI*f/sr;b[i]=(short)(Math.sin(ph)*30000);}
            AudioManager am=c.getSystemService(AudioManager.class);am.setStreamVolume(AudioManager.STREAM_ALARM,am.getStreamMaxVolume(AudioManager.STREAM_ALARM),0);
            sirenT=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build())
                    .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                    .setBufferSizeInBytes(n*2).setTransferMode(AudioTrack.MODE_STATIC).build();
            sirenT.write(b,0,n);sirenT.setLoopPoints(0,n,-1);sirenT.play();
        }catch(Exception e){sirenT=null;}
    }
    static void sirenOff(){if(sirenT!=null){try{sirenT.stop();sirenT.release();}catch(Exception e){}sirenT=null;}}
    static String mime(String k){return k.equals("v")?"video/mp4":k.equals("a")?"audio/mp4":"image/jpeg";}
    static void addEv(Context c,String uri,String name,String k){SharedPreferences sp=c.getSharedPreferences("p",0);
        sp.edit().putString("ev",sp.getString("ev","")+uri+"|"+name+"|"+new SimpleDateFormat("dd MMM HH:mm",Locale.US).format(new Date())+"|"+k+"\n").apply();}
    static void delEv(Context c,String uri){SharedPreferences sp=c.getSharedPreferences("p",0);StringBuilder sb=new StringBuilder();
        for(String l:sp.getString("ev","").split("\n"))if(!l.isEmpty()&&!l.startsWith(uri+"|"))sb.append(l).append("\n");
        sp.edit().putString("ev",sb.toString()).apply();try{c.getContentResolver().delete(Uri.parse(uri),null,null);}catch(Exception e){}}
    /* ---------- EVIDENCE LIST ---------- */
    static String evJson(Context c){
        StringBuilder sb=new StringBuilder("[");String[] L=c.getSharedPreferences("p",0).getString("ev","").split("\n");boolean first=true;
        for(int i=L.length-1;i>=0;i--){String[] p=L[i].split("\\|");if(p.length<4)continue;if(!first)sb.append(",");first=false;
            sb.append("{\"u\":\"").append(p[0]).append("\",\"n\":\"").append(p[1]).append("\",\"t\":\"").append(p[2]).append("\",\"k\":\"").append(p[3]).append("\"}");}
        return sb.append("]").toString();
    }
    /* ---------- TRIGGER (code word heard) ---------- */
    static void trigger(Context c){
        sms(c);sirenOn(c);new Handler(Looper.getMainLooper()).postDelayed(Sos::sirenOff,60000);
        Intent i=new Intent(c,SosActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        channels(c);
        PendingIntent pi=PendingIntent.getActivity(c,1,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        Notification n=new Notification.Builder(c,"alert").setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("SOS ACTIVE").setContentText("Tap to open").setCategory(Notification.CATEGORY_ALARM)
                .setFullScreenIntent(pi,true).setContentIntent(pi).setAutoCancel(true).build();
        c.getSystemService(NotificationManager.class).notify(2,n);
        try{c.startActivity(i);}catch(Exception e){}
    }
    /* ---------- AUTO VIDEO+AUDIO RECORDING → Gallery (Movies/SafeHer) ---------- */
    public static class EvidenceService extends Service {
        Camera cam; MediaRecorder mr; Uri uri; ParcelFileDescriptor pfd; final Handler h=new Handler(Looper.getMainLooper());
        @Override public IBinder onBind(Intent i){return null;}
        @Override public int onStartCommand(Intent in,int f,int id){
            if(in!=null&&"stop".equals(in.getAction())){stopRec();stopSelf();return START_NOT_STICKY;}
            channels(this);boolean aud=in!=null&&in.getBooleanExtra("audio",false);boolean cm=!aud&&checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED;
            int t=ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;if(cm)t|=ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA;
            Notification n=new Notification.Builder(this,"guard").setSmallIcon(android.R.drawable.ic_menu_camera).setContentTitle("SafeHer is recording evidence").setOngoing(true).build();
            try{startForeground(3,n,t);}catch(Exception e){toast(this,"Recording not allowed: "+e.getMessage());stopSelf();return START_NOT_STICKY;}
            if(mr==null){startRec(cm);h.postDelayed(()->{stopRec();stopSelf();},180000);}
            return START_NOT_STICKY;
        }
        void startRec(boolean v){
            try{
                String name="SOS_"+new SimpleDateFormat("yyyyMMdd_HHmmss",Locale.US).format(new Date())+(v?".mp4":".m4a");
                ContentValues cv=new ContentValues();cv.put(MediaStore.MediaColumns.DISPLAY_NAME,name);cv.put(MediaStore.MediaColumns.MIME_TYPE,v?"video/mp4":"audio/mp4");
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH,v?"Movies/SafeHer":"Music/SafeHer");cv.put(MediaStore.MediaColumns.IS_PENDING,1);
                uri=getContentResolver().insert(v?MediaStore.Video.Media.EXTERNAL_CONTENT_URI:MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,cv);
                pfd=getContentResolver().openFileDescriptor(uri,"w");mr=new MediaRecorder();
                if(v){cam=Camera.open();cam.setPreviewTexture(new SurfaceTexture(0));cam.startPreview();cam.unlock();mr.setCamera(cam);
                    mr.setAudioSource(MediaRecorder.AudioSource.CAMCORDER);mr.setVideoSource(MediaRecorder.VideoSource.CAMERA);
                    mr.setProfile(CamcorderProfile.hasProfile(CamcorderProfile.QUALITY_480P)?CamcorderProfile.get(CamcorderProfile.QUALITY_480P):CamcorderProfile.get(CamcorderProfile.QUALITY_LOW));
                    mr.setOrientationHint(90);
                }else{mr.setAudioSource(MediaRecorder.AudioSource.MIC);mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);}
                mr.setOutputFile(pfd.getFileDescriptor());mr.prepare();mr.start();rec=true;
                addEv(this,uri.toString(),name,v?"v":"a");
                toast(this,v?"Video + audio recording started":"Audio recording started");
            }catch(Exception e){
                try{if(uri!=null)getContentResolver().delete(uri,null,null);}catch(Exception x){}
                release();uri=null;
                if(v)startRec(false);else toast(this,"Recording failed: "+e.getMessage());
            }
        }
        void release(){
            try{if(mr!=null)mr.release();}catch(Exception e){}
            try{if(cam!=null){cam.lock();cam.stopPreview();cam.release();}}catch(Exception e){}
            try{if(pfd!=null)pfd.close();}catch(Exception e){}
            mr=null;cam=null;pfd=null;rec=false;
        }
        void stopRec(){
            if(mr==null)return;
            try{mr.stop();}catch(Exception e){}
            Uri u=uri;release();
            try{ContentValues cv=new ContentValues();cv.put(MediaStore.MediaColumns.IS_PENDING,0);getContentResolver().update(u,cv,null,null);}catch(Exception e){}
            uri=null;toast(this,"Evidence saved to Gallery (SafeHer)");
        }
        @Override public void onDestroy(){h.removeCallbacksAndMessages(null);stopRec();super.onDestroy();}
    }
}