package com.aljamaltv.live;
import android.content.Context;import android.graphics.*;import android.hardware.usb.UsbDevice;
import android.view.*;import android.widget.*;
import android.app.Activity;import android.util.Size;
import com.herohan.uvcapp.CameraHelper;import com.herohan.uvcapp.ICameraHelper;
import com.serenegiant.usb.USBMonitor;
import com.pedro.common.ConnectChecker;
import com.pedro.encoder.input.sources.audio.MicrophoneSource;
import com.pedro.encoder.input.sources.video.VideoSource;
import com.pedro.library.generic.GenericStream;
public class UvcRtmpActivity extends Activity implements ConnectChecker{
 TextureView view;TextureView enc;MicrophoneSource mic;TextView status;Button btn;String url;
 CameraHelper helper;Surface encSurf;boolean camOpen;GenericStream stream;long startT;int qw=1920,qh=1080;boolean muted;volatile long frames;
 VideoSource src=new VideoSource(){
  boolean run;
  protected boolean create(int w,int h,int f,int r){return true;}
  public void start(SurfaceTexture st){run=true;st.setDefaultBufferSize(qw,qh);
   st.setOnFrameAvailableListener(t->frames++);
 st.setOnFrameAvailableListener(t->frames++);
     encSurf=new Surface(st);if(helper!=null)helper.addSurface(encSurf,true);}
  public void stop(){run=false;if(helper!=null&&encSurf!=null)helper.removeSurface(encSurf);}
  public void release(){stop();}
  public boolean isRunning(){return run;}
 };
 void say(String s){runOnUiThread(()->status.setText(s));}
 protected View getRootView(LayoutInflater i){
  setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE);
  getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  url=getIntent().getStringExtra("url");
  url=getSharedPreferences("live",0).getString("url",url);
  LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.HORIZONTAL);
  root.setBackgroundColor(Color.BLACK);root.setPadding(16,12,16,12);
  FrameLayout f=new FrameLayout(this);
  root.addView(f,new LinearLayout.LayoutParams(0,-1,65));
  enc=new TextureView(this);f.addView(enc,new FrameLayout.LayoutParams(-1,-1));
  view=new TextureView(this);
  FrameLayout.LayoutParams vl=new FrameLayout.LayoutParams(-1,-1);vl.gravity=Gravity.CENTER;f.addView(view,vl);
  status=new TextView(this);status.setTextColor(Color.YELLOW);status.setTextSize(16);
  {android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();
   g.setColor(Color.parseColor("#ffd400"));g.setCornerRadius(60);status.setBackground(g);}
  status.setTextColor(Color.BLACK);status.setPadding(36,10,36,10);
  status.setText("كنتسنى الـ capture... وصلو بـ USB");
  FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2);
  lp.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;lp.topMargin=30;f.addView(status,lp);
  LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
  panel.setBackgroundColor(Color.parseColor("#16181d"));panel.setPadding(24,24,24,24);
  root.addView(panel,new LinearLayout.LayoutParams(0,-1,35));
  TextView title=new TextView(this);title.setText("ALJAMAL LIVE");title.setTextColor(Color.WHITE);
  title.setTextSize(18);panel.addView(title);
  Button srcBtn=new Button(this);srcBtn.setText("USB Capture card");srcBtn.setTextSize(17);
  srcBtn.setOnClickListener(v->say("الكاميرا غادي تزيد من بعد، دابا USB"));{android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();
   g.setColor(Color.parseColor("#262a33"));g.setCornerRadius(24);
   srcBtn.setBackground(g);srcBtn.setTextColor(Color.WHITE);}
  LinearLayout.LayoutParams srcBtnLp=new LinearLayout.LayoutParams(-1,84);srcBtnLp.bottomMargin=18;
  panel.addView(srcBtn,srcBtnLp);
  Button muteBtn=new Button(this);muteBtn.setText("🔊 Sound On");muteBtn.setTextSize(17);
  muteBtn.setOnClickListener(v->{muted=!muted;
   if(mic!=null){if(muted)mic.mute();else mic.unMute();}
   muteBtn.setText(muted?"🔇 الصوت مكتوم":"🔊 Sound On");});{android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();
   g.setColor(Color.parseColor("#262a33"));g.setCornerRadius(24);
   muteBtn.setBackground(g);muteBtn.setTextColor(Color.WHITE);}
  LinearLayout.LayoutParams muteBtnLp=new LinearLayout.LayoutParams(-1,84);muteBtnLp.bottomMargin=18;
  panel.addView(muteBtn,muteBtnLp);
  Button qBtn=new Button(this);qBtn.setText("Quality 1080p");qBtn.setTextSize(17);
  qBtn.setOnClickListener(v->{if(qw==1920){qw=1280;qh=720;qBtn.setText("Quality 720p");}
   else{qw=1920;qh=1080;qBtn.setText("Quality 1080p");}});{android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();
   g.setColor(Color.parseColor("#262a33"));g.setCornerRadius(24);
   qBtn.setBackground(g);qBtn.setTextColor(Color.WHITE);}
  LinearLayout.LayoutParams qBtnLp=new LinearLayout.LayoutParams(-1,84);qBtnLp.bottomMargin=18;
  panel.addView(qBtn,qBtnLp);
  TextView proto=new TextView(this);proto.setText("RTMP / SRT / WHIP\n"+url);
  proto.setTextColor(Color.LTGRAY);proto.setTextSize(13);panel.addView(proto);
  proto.setOnClickListener(v->{android.widget.EditText e=new android.widget.EditText(this);
   e.setText(url);e.setSingleLine(false);
   new android.app.AlertDialog.Builder(this).setTitle("رابط البث").setView(e)
    .setPositiveButton("حفظ",(d,w)->{url=e.getText().toString().trim();
     getSharedPreferences("live",0).edit().putString("url",url).apply();
     proto.setText("RTMP / SRT / WHIP\n"+url);say("تحفظ الرابط");})
    .setNegativeButton("إلغاء",null).show();});
  TextView volT=new TextView(this);volT.setText("Audio Volume");volT.setTextColor(Color.WHITE);
  volT.setTextSize(16);panel.addView(volT);
  SeekBar vol=new SeekBar(this);vol.setMax(100);vol.setProgress(100);
  vol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
   public void onProgressChanged(SeekBar b,int v,boolean u){if(mic!=null)mic.setMicrophoneVolume(v/100f);}
   public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){}});
  panel.addView(vol,new LinearLayout.LayoutParams(-1,90));
  View sp=new View(this);panel.addView(sp,new LinearLayout.LayoutParams(-1,0,1));
  btn=new Button(this);btn.setText("🔴 START STREAM");btn.setTextSize(22);
  btn.setPadding(30,40,30,40);{android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();
   g.setColor(Color.parseColor("#e50914"));g.setCornerRadius(24);btn.setBackground(g);}btn.setTextColor(Color.WHITE);
  panel.addView(btn,new LinearLayout.LayoutParams(-1,-2));
  mic=new MicrophoneSource();stream=new GenericStream(this,this,src,mic);
  helper=new CameraHelper();
  helper.setStateCallback(new ICameraHelper.StateCallback(){
   public void onAttach(UsbDevice d){say("تلقى: "+d.getProductName());helper.selectDevice(d);}
   public void onDeviceOpen(UsbDevice d,boolean f){helper.openCamera((com.serenegiant.usb.Size)null);}
   public void onCameraOpen(UsbDevice d){camOpen=true;helper.startPreview();
    if(view.getSurfaceTexture()!=null)helper.addSurface(view.getSurfaceTexture(),false);
    say("✅ الـ capture خدام، ضغط START STREAM");}
   public void onCameraClose(UsbDevice d){camOpen=false;}
   public void onDeviceClose(UsbDevice d){camOpen=false;}
   public void onDetach(UsbDevice d){camOpen=false;say("تفصل الـ capture");}
   public void onCancel(UsbDevice d){say("تلغى الإذن");}
   public void onError(UsbDevice d,com.herohan.uvcapp.CameraException e){say("غلط USB: "+e);}
  });
  btn.setOnClickListener(v->{
   if(stream.isStreaming()){stream.stopStream();btn.setText("🔴 START STREAM");say("STOP STREAM");}
   else if(!camOpen)say("الـ capture باقي ما تفتحش");
   else try{
    stream.prepareVideo(qw,qh,30,qw>1280?6000000:3000000);stream.prepareAudio(128000,true,44100);
    stream.getGlInterface().setAutoHandleOrientation(false);
    stream.getGlInterface().setAspectRatioMode(com.pedro.encoder.utils.gl.AspectRatioMode.Fill);
    stream.getGlInterface().setForceRender(true,30);
    if(!stream.isOnPreview())stream.startPreview(enc);
    stream.startStream(url);btn.setText("⏹ STOP STREAM");say("كنتصل...");
   }catch(Throwable e){say("غلط: "+e.getMessage());}
  });
  return root;
 }
 protected void onCreate(android.os.Bundle b){super.onCreate(b);setContentView(getRootView(getLayoutInflater()));}
 public void onConnectionStarted(String u){say("كنتصل...");}
 public void onConnectionSuccess(){startT=System.currentTimeMillis();say("🔴 في المباشر");}
 public void onConnectionFailed(String r){say("فشل الاتصال: "+r);runOnUiThread(()->btn.setText("🔴 START STREAM"));}
 public void onDisconnect(){say("Disconnected");}
 public void onAuthError(){say("غلط في الكود / stream key");}
 public void onAuthSuccess(){say("الكود تقبل");}
 public void onNewBitrate(long br){long e=startT>0?(System.currentTimeMillis()-startT)/1000:0;
   say(String.format("🔴 %02d:%02d:%02d  %.2f Mbps  frames=%d",e/3600,e/60%60,e%60,br/1000000.0,frames));}
 protected void onDestroy(){try{if(stream!=null&&stream.isStreaming())stream.stopStream();stream.release();}catch(Throwable e){}super.onDestroy();}
}
