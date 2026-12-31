package com.aljamaltv.live;

import android.Manifest;
import android.os.Bundle;
import android.webkit.PermissionRequest;
import android.webkit.JavascriptInterface;
import android.hardware.usb.*;
import android.content.*;
import android.app.PendingIntent;
import java.util.*;
import androidx.activity.EdgeToEdge;
import androidx.core.app.ActivityCompat;
import com.getcapacitor.BridgeActivity;
import com.getcapacitor.BridgeWebChromeClient;

public class MainActivity extends BridgeActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        ActivityCompat.requestPermissions(this,
            new String[]{Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO}, 1);

        this.bridge.getWebView().getSettings().setMediaPlaybackRequiresUserGesture(false);
        this.bridge.getWebView().setWebChromeClient(new BridgeWebChromeClient(this.bridge) {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> request.grant(request.getResources()));
            }
        });
        this.bridge.getWebView().addJavascriptInterface(new Object(){
            @JavascriptInterface public void openUvc(String n){Intent i=new Intent(MainActivity.this,UvcActivity.class);i.putExtra("name",n);startActivity(i);}
            @JavascriptInterface public void openRtmpCam(String u){Intent i=new Intent(MainActivity.this,RtmpActivity.class);i.putExtra("url",u);startActivity(i);}
            @JavascriptInterface public void openRtmp(String u){Intent i=new Intent(MainActivity.this,RtmpActivity.class);i.putExtra("url",u);i.putExtra("usb",true);startActivity(i);}
            @JavascriptInterface public String list(){
                UsbManager m=(UsbManager)getSystemService(USB_SERVICE);
                StringBuilder b=new StringBuilder();
                for(UsbDevice d:m.getDeviceList().values()){
                    b.append(d.getDeviceName()).append(" | ").append(d.getProductName())
                     .append(" | VID=").append(d.getVendorId()).append(" PID=").append(d.getProductId())
                     .append(" | perm=").append(m.hasPermission(d)).append("\n");
                    if(!m.hasPermission(d)){
                        PendingIntent pi=PendingIntent.getBroadcast(MainActivity.this,0,
                          new Intent("com.aljamaltv.USB"),PendingIntent.FLAG_IMMUTABLE);
                        m.requestPermission(d,pi);
                    }
                }
                return b.length()==0?"ما كاين حتى جهاز USB موصول":b.toString();
            }
        },"AndroidUSB");
    }
}
