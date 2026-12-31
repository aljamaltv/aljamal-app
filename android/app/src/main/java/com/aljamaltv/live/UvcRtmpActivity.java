package com.aljamaltv.live;
import android.content.Context;import android.graphics.*;import android.hardware.usb.UsbDevice;
import android.view.*;import android.widget.*;
import com.jiangdg.ausbc.MultiCameraClient;
import com.jiangdg.ausbc.base.MultiCameraActivity;
import com.jiangdg.ausbc.callback.ICameraStateCallBack;
import com.jiangdg.ausbc.camera.CameraUVC;
import com.jiangdg.ausbc.camera.bean.CameraRequest;
import com.jiangdg.ausbc.widget.AspectRatioTextureView;
import com.pedro.common.ConnectChecker;
import com.pedro.encoder.input.sources.audio.MicrophoneSource;
import com.pedro.encoder.input.sources.video.VideoSource;
import com.pedro.library.generic.GenericStream;
public class UvcRtmpActivity extends MultiCameraActivity implements ICameraStateCallBack,ConnectChecker{
 AspectRatioTextureView view;TextureView enc;TextView status;Button btn;String url;
 MultiCameraClient.ICamera cam;boolean camOpen;GenericStream stream;long startT;
 VideoSource src=new VideoSource(){
  boolean run;
  protected boolean create(int w,int h,int f,int r){return true;}
  public void start(SurfaceTexture st){run=true;st.setDefaultBufferSize(1920,1080);
   if(cam!=null)cam.startRenderCodec(new Surface(st),1920,1080);}
  public void stop(){run=false;if(cam!=null)cam.stopRenderCodec();}
  public void release(){stop();}
  public boolean isRunning(){return run;}
 };
 void say(String s){runOnUiThread(()->status.setText(s));}
 protected View getRootView(LayoutInflater i){
  setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  url=getIntent().getStringExtra("url");
  FrameLayout f=new FrameLayout(this);f.setBackgroundColor(Color.BLACK);
  view=new AspectRatioTextureView(this);view.setAspectRatio(16,9);
  FrameLayout.LayoutParams vl=new FrameLayout.LayoutParams(-1,-2);vl.gravity=Gravity.CENTER;f.addView(view,vl);
  status=new TextView(this);status.setTextColor(Color.YELLOW);status.setTextSize(20);
  status.setBackgroundColor(Color.argb(180,0,0,0));status.setPadding(30,15,30,15);
  status.setText("كنتسنى الـ capture... وصلو بـ USB");
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2);
  lp.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;lp.topMargin=60;f.addView(status,lp);
  btn=new Button(this);btn.setText("🔴 بدا البث");btn.setTextSize(22);btn.setMinWidth(700);
  btn.setPadding(40,35,40,35);btn.setBackgroundColor(Color.parseColor("#e50914"));btn.setTextColor(Color.WHITE);
  FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(-2,-2);
  bp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL;bp.bottomMargin=160;f.addView(btn,bp);
  enc=new TextureView(this);
  FrameLayout.LayoutParams ep=new FrameLayout.LayoutParams(480,270);
  ep.gravity=Gravity.BOTTOM|Gravity.LEFT;ep.bottomMargin=40;ep.leftMargin=40;f.addView(enc,ep);
  stream=new GenericStream(this,this,src,new MicrophoneSource());
  btn.setOnClickListener(v->{
   if(stream.isStreaming()){stream.stopStream();btn.setText("🔴 بدا البث");say("وقف البث");}
   else if(!camOpen)say("الـ capture باقي ما تفتحش");
   else try{
    stream.prepareVideo(1920,1080,30,6000000);stream.prepareAudio(128000,true,44100);
    if(!stream.isOnPreview())stream.startPreview(enc);
    stream.startStream(url);btn.setText("⏹ وقف البث");say("كنتصل...");
   }catch(Throwable e){say("غلط: "+e.getMessage());}
  });
  return f;
 }
 public MultiCameraClient.ICamera generateCamera(Context c,UsbDevice d){return new CameraUVC(c,d);}
 protected void onCameraAttached(MultiCameraClient.ICamera c){say("تلقى: "+c.getUsbDevice().getProductName());}
 protected void onCameraDetached(MultiCameraClient.ICamera c){say("تفصل الـ capture");camOpen=false;}
 protected void onCameraConnected(MultiCameraClient.ICamera c){cam=c;c.setCameraStateCallBack(this);
  c.openCamera(view,new CameraRequest.Builder().setPreviewWidth(1920).setPreviewHeight(1080).create());}
 protected void onCameraDisConnected(MultiCameraClient.ICamera c){c.closeCamera();}
 public void onCameraState(MultiCameraClient.ICamera c,State s,String m){
  camOpen=(s==State.OPENED);say(camOpen?"✅ الـ capture خدام، ضغط بدا البث":s+" "+(m==null?"":m));}
 public void onConnectionStarted(String u){say("كنتصل...");}
 public void onConnectionSuccess(){startT=System.currentTimeMillis();say("🔴 في المباشر");}
 public void onConnectionFailed(String r){say("فشل الاتصال: "+r);runOnUiThread(()->btn.setText("🔴 بدا البث"));}
 public void onDisconnect(){say("تقطع الاتصال");}
 public void onAuthError(){say("غلط في الكود / stream key");}
 public void onAuthSuccess(){say("الكود تقبل");}
 public void onNewBitrate(long br){long e=startT>0?(System.currentTimeMillis()-startT)/1000:0;
   say(String.format("🔴 %02d:%02d:%02d   %.2f Mbps",e/3600,e/60%60,e%60,br/1000000.0));}
 protected void onDestroy(){try{if(stream.isStreaming())stream.stopStream();stream.release();}catch(Throwable e){}super.onDestroy();}
}
