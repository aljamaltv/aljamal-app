package com.aljamaltv.live;
import android.app.Activity;import android.os.Bundle;import android.view.*;
import android.widget.*;import android.graphics.Color;
import com.pedro.common.ConnectChecker;
import com.pedro.encoder.input.sources.audio.MicrophoneSource;
import com.pedro.encoder.input.sources.video.Camera2Source;
import com.pedro.library.generic.GenericStream;
public class RtmpActivity extends Activity implements ConnectChecker{
 GenericStream stream;TextView status;Button btn;String url;
 void say(String s){runOnUiThread(()->status.setText(s));}
 protected void onCreate(Bundle b){super.onCreate(b);
  url=getIntent().getStringExtra("url");
  FrameLayout root=new FrameLayout(this);
  SurfaceView sv=new SurfaceView(this);root.addView(sv);
  status=new TextView(this);status.setTextColor(Color.WHITE);status.setTextSize(18);
  status.setBackgroundColor(0x88000000);status.setPadding(24,16,24,16);
  status.setText("واجد: "+url);
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);root.addView(status,lp);
  btn=new Button(this);btn.setText("🔴 بدا البث");btn.setTextSize(20);
  FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
  bp.setMargins(40,0,40,60);root.addView(btn,bp);
  setContentView(root);
  stream=new GenericStream(this,this,new Camera2Source(this),new MicrophoneSource());
  sv.getHolder().addCallback(new SurfaceHolder.Callback(){
   public void surfaceCreated(SurfaceHolder h){ if(!stream.isOnPreview())stream.startPreview(sv); }
   public void surfaceChanged(SurfaceHolder h,int f,int w,int hh){}
   public void surfaceDestroyed(SurfaceHolder h){ if(stream.isOnPreview())stream.stopPreview(); }
  });
  btn.setOnClickListener(v->{
   if(stream.isStreaming()){stream.stopStream();btn.setText("🔴 بدا البث");say("وقف البث");}
   else{
    boolean ok=stream.prepareVideo(1920,1080,30,6000000)&&stream.prepareAudio(128000,true,44100);
    if(!ok){say("الكاميرا ما قبلاتش 1920، كنحاول 1280");
      ok=stream.prepareVideo(1280,720,30,4000000)&&stream.prepareAudio(128000,true,44100);}
    if(ok){stream.startStream(url);btn.setText("⏹ وقف البث");say("كنتصل...");}
    else say("ما قدرتش نوجد الكاميرا");
   }});
 }
 public void onConnectionStarted(String u){say("كنتصل بـ "+u);}
 public void onConnectionSuccess(){say("🔴 في المباشر");}
 public void onConnectionFailed(String r){say("فشل الاتصال: "+r);runOnUiThread(()->btn.setText("🔴 بدا البث"));}
 public void onDisconnect(){say("تقطع الاتصال");}
 public void onAuthError(){say("غلط في الكود / stream key");}
 public void onAuthSuccess(){say("الكود تقبل");}
 public void onNewBitrate(long br){say("🔴 في المباشر - "+(br/1000000.0)+" Mbps");}
 protected void onDestroy(){try{if(stream.isStreaming())stream.stopStream();stream.release();}catch(Throwable e){}super.onDestroy();}
}
