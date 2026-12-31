package com.aljamaltv.live;
import android.app.Activity;import android.os.Bundle;import android.view.*;
import android.widget.*;import android.graphics.Color;
import com.pedro.common.ConnectChecker;
import com.pedro.encoder.input.sources.audio.MicrophoneSource;
import com.pedro.encoder.input.sources.video.Camera2Source;
import com.pedro.library.generic.GenericStream;
public class RtmpActivity extends Activity implements ConnectChecker{
 GenericStream stream;TextView status;Button btn;String url;long startT;
 void say(String s){runOnUiThread(()->status.setText(s));}
 protected void onCreate(Bundle b){super.onCreate(b);
  url=getIntent().getStringExtra("url");
  FrameLayout root=new FrameLayout(this);
  SurfaceView sv=new SurfaceView(this);root.addView(sv);
  status=new TextView(this);status.setTextColor(Color.YELLOW);status.setTextSize(20);
  status.setBackgroundColor(Color.argb(180,0,0,0));status.setPadding(30,15,30,15);
  status.setText("كنوجد الكاميرا...");
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2);
  lp.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;lp.topMargin=60;root.addView(status,lp);
  btn=new Button(this);btn.setText("🔴 بدا البث");btn.setTextSize(22);btn.setMinWidth(700);
  btn.setPadding(40,35,40,35);btn.setBackgroundColor(Color.parseColor("#e50914"));btn.setTextColor(Color.WHITE);
  FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(-2,-2);
  bp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;bp.bottomMargin=160;root.addView(btn,bp);
  setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
  setContentView(root);
  stream=new GenericStream(this,this,new Camera2Source(this),new MicrophoneSource());
  sv.getHolder().addCallback(new SurfaceHolder.Callback(){
   public void surfaceCreated(SurfaceHolder h){
     String err="";
     for(int[] z:new int[][]{{1920,1080},{1280,720},{640,480}}){
      try{stream.prepareVideo(z[0],z[1],30,6000000);stream.prepareAudio(128000,true,44100);
       if(!stream.isOnPreview())stream.startPreview(sv);
       say("الكاميرا واجدة "+z[0]+"x"+z[1]+"، ضغط بدا البث");return;
      }catch(Throwable e){err=e.getMessage();}
     }
     say("غلط في الكاميرا: "+err);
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
 public void onConnectionSuccess(){startT=System.currentTimeMillis();say("🔴 في المباشر");}
 public void onConnectionFailed(String r){say("فشل الاتصال: "+r);runOnUiThread(()->btn.setText("🔴 بدا البث"));}
 public void onDisconnect(){say("تقطع الاتصال");}
 public void onAuthError(){say("غلط في الكود / stream key");}
 public void onAuthSuccess(){say("الكود تقبل");}
 public void onNewBitrate(long br){long e=startT>0?(System.currentTimeMillis()-startT)/1000:0;
   say(String.format("🔴 %02d:%02d:%02d   %.2f Mbps",e/3600,e/60%60,e%60,br/1000000.0));}
 protected void onDestroy(){try{if(stream.isStreaming())stream.stopStream();stream.release();}catch(Throwable e){}super.onDestroy();}
}
