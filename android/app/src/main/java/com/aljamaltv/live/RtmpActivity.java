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
  btn=new Button(this);btn.setText("🔴 بدا البث");btn.setTextSize(22);btn.setMinWidth(700);
  btn.setPadding(40,35,40,35);btn.setBackgroundColor(Color.parseColor("#e50914"));btn.setTextColor(Color.WHITE);
  FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(-2,-2);
  bp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;bp.bottomMargin=160;root.addView(btn,bp);
  setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
  setContentView(root);
  stream=new GenericStream(this,this,new Camera2Source(this),new MicrophoneSource());
  sv.getHolder().addCallback(new SurfaceHolder.Callback(){
   public void surfaceCreated(SurfaceHolder h){ try{
     stream.prepareVideo(1920,1080,30,6000000);stream.prepareAudio(128000,true,44100);
     if(!stream.isOnPreview())stream.startPreview(sv);say("الكاميرا واجدة، ضغط بدا البث");
    }catch(Throwable e){say("غلط في الكاميرا: "+e.getMessage());} }
   public void surfaceChanged(SurfaceHolder h,int f,int w,int hh){}
   public void surfaceDestroyed(SurfaceHolder h){ if(stream.isOnPreview())stream.stopPreview(); }
  });
  btn.setOnClickListener(v->{
   if(stream.isStreaming()){stream.stopStream();btn.setText("🔴 بدا البث");say("وقف البث");}
   else{
    try{stream.startStream(url);btn.setText("⏹ وقف البث");say("كنتصل...");}
    catch(Throwable e){say("غلط: "+e.getMessage());}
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
