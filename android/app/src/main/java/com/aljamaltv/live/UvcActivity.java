package com.aljamaltv.live;
import android.content.Context;
import android.graphics.Color;
import android.hardware.usb.UsbDevice;
import android.view.*;
import android.widget.*;
import com.jiangdg.ausbc.MultiCameraClient;
import com.jiangdg.ausbc.base.MultiCameraActivity;
import com.jiangdg.ausbc.callback.ICameraStateCallBack;
import com.jiangdg.ausbc.callback.IPreviewDataCallBack;
import com.jiangdg.ausbc.camera.CameraUVC;
import com.jiangdg.ausbc.camera.bean.CameraRequest;
import com.jiangdg.ausbc.widget.AspectRatioTextureView;
import org.webrtc.*;
import org.webrtc.audio.JavaAudioDeviceModule;
import java.io.*;
import java.net.*;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.concurrent.*;
public class UvcActivity extends MultiCameraActivity implements ICameraStateCallBack, IPreviewDataCallBack {
    AspectRatioTextureView view; TextView status,stats; ProgressBar meterL,meterR; android.media.AudioRecord monRec; volatile boolean monRun; long lastBytes,lastT; Button liveBtn,recBtn; TextView recInd; long recStart; android.media.MediaRecorder recorder; android.net.Uri recUri; boolean recording;
    String name=""; boolean live,feed=false, camOpen=false; int fc=0; java.util.concurrent.atomic.AtomicBoolean convBusy=new java.util.concurrent.atomic.AtomicBoolean(); java.util.concurrent.ExecutorService convEx=java.util.concurrent.Executors.newSingleThreadExecutor();
    PeerConnectionFactory factory; PeerConnection pc; VideoSource vsrc; CapturerObserver obs;
    EglBase egl; MultiCameraClient.ICamera cam; SurfaceTextureHelper helper;
    protected View getRootView(LayoutInflater i){
        setRequestedOrientation(android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE); getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); egl=EglBase.create(); name=getIntent().getStringExtra("name"); if(name==null)name="";
        FrameLayout f=new FrameLayout(this); f.setBackgroundColor(Color.BLACK);
        view=new AspectRatioTextureView(this);
        view.setAspectRatio(16,9); FrameLayout.LayoutParams vl=new FrameLayout.LayoutParams(-1,-2); vl.gravity=Gravity.CENTER; f.addView(view,vl);
        status=new TextView(this); status.setTextColor(Color.YELLOW); status.setTextSize(20); status.setBackgroundColor(Color.argb(180,0,0,0)); status.setPadding(30,15,30,15);
        status.setText("كنتسنى الـ capture... وصلو بـ USB");
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2);
        lp.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL; lp.topMargin=60;
        f.addView(status,lp);
        liveBtn=new Button(this); liveBtn.setText("🔴 بدء البث");
        liveBtn.setTextSize(22); liveBtn.setMinWidth(700); liveBtn.setPadding(40,35,40,35); liveBtn.setBackgroundColor(Color.parseColor("#e50914")); liveBtn.setTextColor(Color.WHITE);
        liveBtn.setOnClickListener(v->{ if(live) stopLive(); else startLive(); });
        FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(-2,-2);
        bp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL; bp.bottomMargin=160;
        f.addView(liveBtn,bp);
        stats=new TextView(this); stats.setTextColor(Color.WHITE); stats.setTextSize(16); stats.setBackgroundColor(Color.argb(180,0,0,0)); stats.setPadding(25,12,25,12); stats.setText("stats: -");
        FrameLayout.LayoutParams sp=new FrameLayout.LayoutParams(-2,-2); sp.gravity=Gravity.TOP|Gravity.START; sp.topMargin=60; sp.leftMargin=30; f.addView(stats,sp);
        new Thread(()->{while(true){try{Thread.sleep(1000);}catch(Exception e){}
          if(pc==null)continue; pc.getStats(rep->{ long bytes=0; String fps="-",dim="-",codec="-";
            for(RTCStats st:rep.getStatsMap().values()){ if(st.getType().equals("codec")&&String.valueOf(st.getMembers().get("mimeType")).startsWith("video"))codec=String.valueOf(st.getMembers().get("mimeType")); if(st.getType().equals("outbound-rtp")&&"video".equals(String.valueOf(st.getMembers().get("kind")))){
              Object bs=st.getMembers().get("bytesSent"); if(bs instanceof Number)bytes=((Number)bs).longValue();
              fps=String.valueOf(st.getMembers().get("framesPerSecond")); dim=st.getMembers().get("frameWidth")+"x"+st.getMembers().get("frameHeight");}}
            long now=System.currentTimeMillis(); double mbps=lastT>0?(bytes-lastBytes)*8.0/(now-lastT)/1000:0; lastBytes=bytes; lastT=now;
            final String t=String.format("⬆ %.2f Mbps  %s fps  %s  %s\n%s",mbps,fps,dim,name,codec);
            runOnUiThread(()->stats.setText(t));});}}).start();
        LinearLayout meters=new LinearLayout(this); meters.setOrientation(LinearLayout.VERTICAL); meters.setBackgroundColor(Color.argb(180,0,0,0)); meters.setPadding(20,12,20,12);
        for(String lab:new String[]{"L","R"}){ LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL); row.setGravity(Gravity.CENTER_VERTICAL);
          TextView tv=new TextView(this); tv.setText(lab); tv.setTextColor(Color.WHITE); tv.setTextSize(16); tv.setPadding(0,0,14,0); row.addView(tv);
          ProgressBar pb=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal); pb.setMax(100); pb.setProgress(0);
          pb.setLayoutParams(new LinearLayout.LayoutParams(520,26)); row.addView(pb); meters.addView(row);
          if(lab.equals("L"))meterL=pb; else meterR=pb; }
        FrameLayout.LayoutParams mp=new FrameLayout.LayoutParams(-2,-2); mp.gravity=Gravity.BOTTOM|Gravity.START; mp.bottomMargin=40; mp.leftMargin=30; f.addView(meters,mp); meters.post(()->startMonitor());
        recBtn=new Button(this); recBtn.setText("⏺\nتسجيل"); recBtn.setTextSize(18); recBtn.setPadding(35,30,35,30);
        recBtn.setBackground(recStyle(false)); recBtn.setTextColor(Color.WHITE);
        recBtn.setOnClickListener(v->{ if(recording)stopRecord(); else startRecord(); });
        FrameLayout.LayoutParams rp=new FrameLayout.LayoutParams(-2,-2); rp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL; rp.bottomMargin=120; rp.width=230; rp.height=230; f.addView(recBtn,rp); recBtn.setTranslationX(-490);
        recInd=new TextView(this); recInd.setText("● REC 00:00"); recInd.setTextColor(Color.RED); recInd.setTextSize(22);
        recInd.setBackgroundColor(Color.argb(180,0,0,0)); recInd.setPadding(25,10,25,10); recInd.setVisibility(View.INVISIBLE);
        FrameLayout.LayoutParams ip=new FrameLayout.LayoutParams(-2,-2); ip.gravity=Gravity.TOP|Gravity.RIGHT; ip.topMargin=60; ip.rightMargin=30; f.addView(recInd,ip);
        Button back=new Button(this); back.setText("⬅ رجوع");
        back.setOnClickListener(v->{stopLive();finish();});
        FrameLayout.LayoutParams kp=new FrameLayout.LayoutParams(-2,-2);
        kp.gravity=Gravity.BOTTOM|Gravity.START; kp.bottomMargin=160; kp.leftMargin=30;
        f.addView(back,kp);
        return f;
    }
    void say(String s){runOnUiThread(()->status.setText(s));}
    public MultiCameraClient.ICamera generateCamera(Context c,UsbDevice d){return new CameraUVC(c,d);}
    protected void onCameraAttached(MultiCameraClient.ICamera c){say("تلقى: "+c.getUsbDevice().getProductName());}
    protected void onCameraDetached(MultiCameraClient.ICamera c){say("تفصل الـ capture");camOpen=false;}
    protected void onCameraConnected(MultiCameraClient.ICamera c){
        say("كنفتح الكاميرا...");
        cam=c; c.setCameraStateCallBack(this);
        c.openCamera(view,new CameraRequest.Builder()
            .setPreviewWidth(1920).setPreviewHeight(1080).create());
    }
    protected void onCameraDisConnected(MultiCameraClient.ICamera c){c.closeCamera();}
    public void onCameraState(MultiCameraClient.ICamera c,State s,String m){
        camOpen=(s==State.OPENED);
        say(camOpen?"✅ الكاميرا خدامة - "+name:s+" "+(m==null?"":m));}
    public void onPreviewData(byte[] data,int w,int h,DataFormat fmt){
        if(++fc%90==0)say("frame "+fc+" "+fmt+" "+w+"x"+h+" feed="+feed);
        if(!feed||obs==null||data==null||fmt!=DataFormat.RGBA||data.length<w*h*4)return;
        if(!convBusy.compareAndSet(false,true))return;
        final byte[] d=data.clone();
        convEx.execute(()->{ try{
            int W=w&~1,H=h&~1;
            byte[] ya=new byte[W*H],ua=new byte[W*H/4],va=new byte[W*H/4];
            for(int r=0;r<H;r++){
                int row=r*w*4, yr=r*W;
                for(int c=0;c<W;c++){
                    int i=row+(c<<2), R=d[i]&255,G=d[i+1]&255,B=d[i+2]&255;
                    ya[yr+c]=(byte)(((66*R+129*G+25*B+128)>>8)+16);
                    if((r&1)==0&&(c&1)==0){
                        int j=(r>>1)*(W>>1)+(c>>1);
                        ua[j]=(byte)(((-38*R-74*G+112*B+128)>>8)+128);
                        va[j]=(byte)(((112*R-94*G-18*B+128)>>8)+128);
                    }
                }
            }
            JavaI420Buffer buf=JavaI420Buffer.allocate(W,H);
            buf.getDataY().put(ya); buf.getDataU().put(ua); buf.getDataV().put(va);
            VideoFrame frame=new VideoFrame(buf,0,android.os.SystemClock.elapsedRealtimeNanos());
            obs.onFrameCaptured(frame);
            frame.release();
        }catch(Throwable e){} finally{convBusy.set(false);} });
    }
    void startMonitor(){
        if(monRun||live)return;
        if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},7);return;}
        int sr=48000; int buf=android.media.AudioRecord.getMinBufferSize(sr,android.media.AudioFormat.CHANNEL_IN_STEREO,android.media.AudioFormat.ENCODING_PCM_16BIT);
        try{ monRec=new android.media.AudioRecord(android.media.MediaRecorder.AudioSource.MIC,sr,android.media.AudioFormat.CHANNEL_IN_STEREO,android.media.AudioFormat.ENCODING_PCM_16BIT,Math.max(buf,sr/5)); }catch(Throwable e){return;}
        android.media.AudioManager am=(android.media.AudioManager)getSystemService(Context.AUDIO_SERVICE);
        for(android.media.AudioDeviceInfo d:am.getDevices(android.media.AudioManager.GET_DEVICES_INPUTS))
            if(d.getType()==android.media.AudioDeviceInfo.TYPE_USB_DEVICE||d.getType()==android.media.AudioDeviceInfo.TYPE_USB_HEADSET){monRec.setPreferredDevice(d);break;}
        if(monRec.getState()!=android.media.AudioRecord.STATE_INITIALIZED)return;
        monRun=true; monRec.startRecording();
        new Thread(()->{ short[] b=new short[2048];
            while(monRun&&monRec!=null){ int n=monRec.read(b,0,b.length); if(n<=0)continue; int pl=0,pr=0;
                for(int i=0;i+1<n;i+=2){pl=Math.max(pl,Math.abs((int)b[i])); pr=Math.max(pr,Math.abs((int)b[i+1]));}
                final int fl=pl*100/32768, fr=pr*100/32768;
                if(meterL!=null)meterL.post(()->{meterL.setProgress(fl);meterR.setProgress(fr);}); }
        }).start();
    }
    void stopMonitor(){ monRun=false; try{if(monRec!=null){monRec.stop();monRec.release();}}catch(Throwable e){} monRec=null; }
    public void onRequestPermissionsResult(int rq,String[] pm,int[] gr){ super.onRequestPermissionsResult(rq,pm,gr); if(rq==7)startMonitor(); }
    android.graphics.drawable.GradientDrawable recStyle(boolean on){
        android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();
        g.setShape(on?android.graphics.drawable.GradientDrawable.OVAL:android.graphics.drawable.GradientDrawable.RECTANGLE);
        g.setCornerRadius(28); g.setColor(on?Color.parseColor("#e50914"):Color.argb(220,30,30,30));
        g.setStroke(5,Color.parseColor("#e50914")); return g;
    }
    void startRecord(){
        if(!camOpen){say("الكاميرا ما زال ما تحلات");return;}
        try{
            if(!live)stopMonitor();
            String fn="AlJamal_"+new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new java.util.Date())+".mp4";
            android.content.ContentValues cv=new android.content.ContentValues();
            cv.put(android.provider.MediaStore.Video.Media.DISPLAY_NAME,fn);
            cv.put(android.provider.MediaStore.Video.Media.MIME_TYPE,"video/mp4");
            cv.put(android.provider.MediaStore.Video.Media.RELATIVE_PATH,"Movies/AlJamal");
            cv.put(android.provider.MediaStore.Video.Media.IS_PENDING,1);
            recUri=getContentResolver().insert(android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI,cv);
            android.os.ParcelFileDescriptor pfd=getContentResolver().openFileDescriptor(recUri,"w");
            recorder=new android.media.MediaRecorder();
            recorder.setAudioSource(android.media.MediaRecorder.AudioSource.MIC);
            recorder.setVideoSource(android.media.MediaRecorder.VideoSource.SURFACE);
            recorder.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4);
            recorder.setOutputFile(pfd.getFileDescriptor());
            recorder.setVideoEncoder(android.media.MediaRecorder.VideoEncoder.H264);
            recorder.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC);
            recorder.setVideoSize(1920,1080); recorder.setVideoFrameRate(30); recorder.setVideoEncodingBitRate(12000000);
            recorder.setAudioChannels(2); recorder.setAudioSamplingRate(48000); recorder.setAudioEncodingBitRate(192000);
            android.media.AudioManager am=(android.media.AudioManager)getSystemService(Context.AUDIO_SERVICE);
            for(android.media.AudioDeviceInfo d:am.getDevices(android.media.AudioManager.GET_DEVICES_INPUTS))
                if(d.getType()==android.media.AudioDeviceInfo.TYPE_USB_DEVICE||d.getType()==android.media.AudioDeviceInfo.TYPE_USB_HEADSET){recorder.setPreferredDevice(d);break;}
            recorder.prepare();
            cam.startRenderCodec2(recorder.getSurface(),1920,1080);
            recorder.start(); recording=true; recStart=System.currentTimeMillis();
            runOnUiThread(()->{recInd.setVisibility(View.VISIBLE);});
            new Thread(()->{ while(recording){ long t=(System.currentTimeMillis()-recStart)/1000;
                final String txt=String.format("● REC %02d:%02d",t/60,t%60); final boolean on=(t%2==0);
                runOnUiThread(()->{recInd.setText(txt); recInd.setTextColor(on?Color.RED:Color.argb(120,255,0,0)); recBtn.setBackground(recStyle(true)); recBtn.setAlpha(on?1f:0.45f);});
                try{Thread.sleep(500);}catch(Exception e){} } }).start(); recBtn.setText("⏹\nحبس"); say("⏺ كنسجل داخل الهاتف: Movies/AlJamal/"+fn);
        }catch(Throwable e){ say("خطأ التسجيل: "+e); try{if(recorder!=null)recorder.release();}catch(Throwable x){} recorder=null; if(!live)startMonitor(); }
    }
    void stopRecord(){
        recording=false; recBtn.setText("⏺\nتسجيل"); recBtn.setBackground(recStyle(false)); recBtn.setAlpha(1f); if(recInd!=null)recInd.setVisibility(View.INVISIBLE);
        try{ if(cam!=null)cam.stopRenderCodec2(); }catch(Throwable e){}
        try{ if(recorder!=null){recorder.stop();recorder.release();} }catch(Throwable e){say("حبس التسجيل: "+e);}
        recorder=null;
        try{ android.content.ContentValues cv=new android.content.ContentValues();
            cv.put(android.provider.MediaStore.Video.Media.IS_PENDING,0);
            if(recUri!=null)getContentResolver().update(recUri,cv,null,null); }catch(Throwable e){}
        say("✅ تسجل الفيديو في Movies/AlJamal");
        if(!live&&meterL!=null)meterL.postDelayed(()->startMonitor(),700);
    }
    void startLive(){
        if(name.isEmpty()){say("ما كايناش سمية القناة");return;}
        if(!camOpen){say("الكاميرا ما زال ما تحلات");return;}
        stopMonitor(); live=true; liveBtn.setText("⏹ حبس البث"); say("كنتصل بالسيرفر...");
        new Thread(()->{
            try{
                say("1 كنبدا WebRTC");PeerConnectionFactory.initialize(PeerConnectionFactory.InitializationOptions.builder(getApplicationContext()).createInitializationOptions());
                
                factory=PeerConnectionFactory.builder()
                    .setAudioDeviceModule(JavaAudioDeviceModule.builder(getApplicationContext())
                    .setUseStereoInput(true).setUseStereoOutput(true)
                    .setUseHardwareAcousticEchoCanceler(false).setUseHardwareNoiseSuppressor(false)
                    .setSamplesReadyCallback(samples->{
                        byte[] d=samples.getData(); int ch=Math.max(1,samples.getChannelCount()); int peakL=0,peakR=0;
                        for(int i=0;i+1<d.length;i+=2*ch){ int v=(short)((d[i]&0xff)|(d[i+1]<<8)); peakL=Math.max(peakL,Math.abs(v));
                          if(ch>1&&i+3<d.length){ int v2=(short)((d[i+2]&0xff)|(d[i+3]<<8)); peakR=Math.max(peakR,Math.abs(v2)); } else peakR=peakL; }
                        final int pl=(int)(Math.min(1,peakL/32768.0)*100), pr=(int)(Math.min(1,peakR/32768.0)*100);
                        if(meterL!=null)meterL.post(()->{meterL.setProgress(pl); meterR.setProgress(pr);});
                    }).createAudioDeviceModule())
                    .setVideoEncoderFactory(new DefaultVideoEncoderFactory(egl.getEglBaseContext(),true,true))
                    .setVideoDecoderFactory(new DefaultVideoDecoderFactory(egl.getEglBaseContext()))
                    .createPeerConnectionFactory();
                say("2 factory واجد");vsrc=factory.createVideoSource(false);
                obs=vsrc.getCapturerObserver(); obs.onCapturerStarted(true); vsrc.adaptOutputFormat(1920,1080,30);
                helper=SurfaceTextureHelper.create("uvc",egl.getEglBaseContext());
                helper.setTextureSize(1920,1080); helper.startListening(frame->obs.onFrameCaptured(frame));
                if(cam!=null)cam.startRenderCodec(new Surface(helper.getSurfaceTexture()),1920,1080);
                VideoTrack vt=factory.createVideoTrack("v",vsrc);
                AudioSource asrc=factory.createAudioSource(new MediaConstraints());
                AudioTrack at=factory.createAudioTrack("a",asrc);
                List<PeerConnection.IceServer> ice=Arrays.asList(
                    PeerConnection.IceServer.builder("stun:stun.cloudflare.com:3478").createIceServer());
                CountDownLatch gathered=new CountDownLatch(1);
                pc=factory.createPeerConnection(new PeerConnection.RTCConfiguration(ice),new PeerConnection.Observer(){
                    public void onSignalingChange(PeerConnection.SignalingState s){}
                    public void onIceConnectionChange(PeerConnection.IceConnectionState s){say("ICE: "+s); if(s==PeerConnection.IceConnectionState.CONNECTED||s==PeerConnection.IceConnectionState.COMPLETED)say("🔴 في المباشر - "+name);}
                    public void onIceConnectionReceivingChange(boolean b){}
                    public void onIceGatheringChange(PeerConnection.IceGatheringState s){if(s==PeerConnection.IceGatheringState.COMPLETE)gathered.countDown();}
                    public void onIceCandidate(IceCandidate c){}
                    public void onIceCandidatesRemoved(IceCandidate[] c){}
                    public void onAddStream(MediaStream s){}
                    public void onRemoveStream(MediaStream s){}
                    public void onDataChannel(DataChannel d){}
                    public void onRenegotiationNeeded(){}
                    public void onAddTrack(RtpReceiver r,MediaStream[] s){}
                });
                say("3 pc واجد");RtpSender sender=pc.addTrack(vt,Arrays.asList("s"));
                pc.addTrack(at,Arrays.asList("s"));
                RtpParameters p=sender.getParameters();
                if(!p.encodings.isEmpty()){p.encodings.get(0).maxBitrateBps=8000000; p.encodings.get(0).minBitrateBps=3000000; p.encodings.get(0).scaleResolutionDownBy=1.0; p.encodings.get(0).maxFramerate=30; sender.setParameters(p);}
                CountDownLatch offered=new CountDownLatch(1);
                final SessionDescription[] offer=new SessionDescription[1];
                pc.createOffer(new SdpObserver(){
                    public void onCreateSuccess(SessionDescription s){say("4b offer واجد");offer[0]=s;pc.setLocalDescription(new SdpObserver(){
                        public void onCreateSuccess(SessionDescription x){}
                        public void onSetSuccess(){say("4c local تحط");offered.countDown();}
                        public void onCreateFailure(String e){offered.countDown();}
                        public void onSetFailure(String e){say("4x setLocal فشل: "+e);offered.countDown();}
                    },s);}
                    public void onSetSuccess(){}
                    public void onCreateFailure(String e){say("Offer: "+e);offered.countDown();}
                    public void onSetFailure(String e){}
                },new MediaConstraints());
                say("4 كنصايب offer");offered.await(10,TimeUnit.SECONDS);
                say("4d كنتسنى ICE"); gathered.await(3,TimeUnit.SECONDS); say("4e ICE سالا");
                String sdp=preferH264(pc.getLocalDescription().description);
                say("5 كنصيفط للسيرفر");HttpURLConnection conn=(HttpURLConnection)new URL("https://tv.aljamaltv.com/"+name+"/whip").openConnection();
                conn.setRequestMethod("POST"); conn.setDoOutput(true);
                conn.setRequestProperty("Content-Type","application/sdp");
                conn.getOutputStream().write(sdp.getBytes("UTF-8"));
                int code=conn.getResponseCode();
                InputStream in=code<300?conn.getInputStream():conn.getErrorStream();
                StringBuilder sb=new StringBuilder(); byte[] b=new byte[4096]; int n;
                while(in!=null&&(n=in.read(b))>0)sb.append(new String(b,0,n,"UTF-8"));
                if(code>=300){say("السيرفر رفض: "+code+" "+sb);return;}
                pc.setRemoteDescription(new SdpObserver(){
                    public void onCreateSuccess(SessionDescription s){}
                    public void onSetSuccess(){feed=true;say("🔴 كنبث - "+name);}
                    public void onCreateFailure(String e){}
                    public void onSetFailure(String e){say("Answer: "+e);}
                },new SessionDescription(SessionDescription.Type.ANSWER,sb.toString()));
            }catch(Throwable e){say("خطأ: "+e);}
        }).start();
    }
    static String preferH264(String sdp){
        java.util.Map<String,Integer> h264=new java.util.HashMap<>();
        for(String l:sdp.split("\r\n")){ java.util.regex.Matcher m=java.util.regex.Pattern.compile("a=rtpmap:(\\d+) H264/").matcher(l); if(m.find())h264.put(m.group(1),0); }
        for(String l:sdp.split("\r\n")){ java.util.regex.Matcher m=java.util.regex.Pattern.compile("a=fmtp:(\\d+).*profile-level-id=([0-9a-fA-F]{6})").matcher(l); if(m.find()&&h264.containsKey(m.group(1)))h264.put(m.group(1),Integer.parseInt(m.group(2).substring(4),16)); }
        StringBuilder out=new StringBuilder();
        for(String l:sdp.split("\r\n")){ if(l.startsWith("a=fmtp:")&&l.contains("minptime")&&!l.contains("stereo=1"))l=l+";stereo=1;sprop-stereo=1"; if(l.startsWith("m=video ")){ String[] t=l.split(" "); java.util.List<String> pts=new java.util.ArrayList<>(); for(int i=3;i<t.length;i++)pts.add(t[i]); pts.sort((a,b)->h264.getOrDefault(b,-1)-h264.getOrDefault(a,-1)); l=t[0]+" "+t[1]+" "+t[2]+" "+String.join(" ",pts); } out.append(l).append("\r\n"); }
        return out.toString();
    }
    void stopLive(){ if(meterL!=null)meterL.postDelayed(()->startMonitor(),900);
        live=false; feed=false; obs=null;
        if(cam!=null)cam.stopRenderCodec();
        if(helper!=null){helper.stopListening();helper.dispose();helper=null;}
        runOnUiThread(()->liveBtn.setText("🔴 بدء البث"));
        if(pc!=null){pc.close();pc=null;}
        say("تحبس البث");
    }
    protected void onDestroy(){stopLive();super.onDestroy();}
}
