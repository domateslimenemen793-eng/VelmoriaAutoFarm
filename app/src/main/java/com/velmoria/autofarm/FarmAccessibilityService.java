package com.velmoria.autofarm;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Path;
import android.graphics.Rect;
import android.view.accessibility.AccessibilityEvent;
import android.os.Handler;
import android.os.Looper;

public class FarmAccessibilityService extends AccessibilityService {
    public static FarmAccessibilityService instance;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private Runnable attackTask, potionTask;
    private int ax,ay,px,py;
    @Override public void onServiceConnected(){super.onServiceConnected();instance=this;}
    @Override public void onAccessibilityEvent(AccessibilityEvent e){}
    @Override public void onInterrupt(){stopFarm();}
    @Override public void onDestroy(){stopFarm();if(instance==this)instance=null;super.onDestroy();}
    public void startFarm(int x1,int y1,int x2,int y2,int attackInterval,int potionInterval){
        stopFarm(); ax=x1;ay=y1;px=x2;py=y2;
        attackTask=new Runnable(){public void run(){tapNormalized(ax,ay);handler.postDelayed(this,attackInterval);}};
        potionTask=new Runnable(){public void run(){tapNormalized(px,py);handler.postDelayed(this,potionInterval);}};
        handler.post(attackTask);handler.postDelayed(potionTask,potionInterval);
    }
    public void stopFarm(){if(attackTask!=null)handler.removeCallbacks(attackTask);if(potionTask!=null)handler.removeCallbacks(potionTask);attackTask=null;potionTask=null;}
    private void tapNormalized(int x,int y){
        float sx=getResources().getDisplayMetrics().widthPixels*x/1000f;
        float sy=getResources().getDisplayMetrics().heightPixels*y/1000f;
        Path p=new Path();p.moveTo(sx,sy);
        GestureDescription.StrokeDescription s=new GestureDescription.StrokeDescription(p,0,70);
        dispatchGesture(new GestureDescription.Builder().addStroke(s).build(),null,null);
    }
}
