package com.aljamaltv.live;
import android.content.Context;
import android.graphics.Color;
import android.hardware.usb.UsbDevice;
import android.view.*;
import android.widget.*;
import com.jiangdg.ausbc.MultiCameraClient;
import com.jiangdg.ausbc.base.MultiCameraActivity;
import com.jiangdg.ausbc.callback.ICameraStateCallBack;
import com.jiangdg.ausbc.camera.CameraUVC;
import com.jiangdg.ausbc.camera.bean.CameraRequest;
import com.jiangdg.ausbc.widget.AspectRatioTextureView;
public class UvcActivity extends MultiCameraActivity implements ICameraStateCallBack {
    AspectRatioTextureView view; TextView status;
    protected View getRootView(LayoutInflater i){
        FrameLayout f=new FrameLayout(this); f.setBackgroundColor(Color.BLACK);
        view=new AspectRatioTextureView(this);
        f.addView(view,new FrameLayout.LayoutParams(-1,-1));
        status=new TextView(this); status.setTextColor(Color.YELLOW); status.setTextSize(18);
        status.setText("كنتسنى الـ capture... وصلو بـ USB");
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(-2,-2);
        lp.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL; lp.topMargin=40;
        f.addView(status,lp);
        Button back=new Button(this); back.setText("⬅ رجوع");
        back.setOnClickListener(v->finish());
        FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(-2,-2);
        bp.gravity=Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL; bp.bottomMargin=80;
        f.addView(back,bp);
        return f;
    }
    public MultiCameraClient.ICamera generateCamera(Context c,UsbDevice d){return new CameraUVC(c,d);}
    protected void onCameraAttached(MultiCameraClient.ICamera c){
        runOnUiThread(()->status.setText("تلقى: "+c.getUsbDevice().getProductName()));}
    protected void onCameraDetached(MultiCameraClient.ICamera c){
        runOnUiThread(()->status.setText("تفصل الـ capture"));}
    protected void onCameraConnected(MultiCameraClient.ICamera c){
        runOnUiThread(()->status.setText("كنفتح الكاميرا..."));
        c.setCameraStateCallBack(this);
        c.openCamera(view,new CameraRequest.Builder()
            .setPreviewWidth(1280).setPreviewHeight(720).create());
    }
    protected void onCameraDisConnected(MultiCameraClient.ICamera c){c.closeCamera();}
    public void onCameraState(MultiCameraClient.ICamera c,State s,String m){
        runOnUiThread(()->status.setText(s==State.OPENED?"✅ الكاميرا خدامة":s+" "+(m==null?"":m)));}
}
