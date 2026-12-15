package app.pace.gps;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.content.pm.ServiceInfo;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.view.WindowManager.LayoutParams;
import android.widget.TextClock;

public final class ClockService extends Service {
    private Pace a;
    private WindowManager wm;
    private TextClock face;
    private LayoutParams lp;
    private int startX,startY,maxX,maxY;
    private float downX,downY;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable check=new Runnable(){
        public void run() {
            if (!Settings.canDrawOverlays(ClockService.this)) close();
            else handler.postDelayed(this,3000);
        }
    };
    @Override public IBinder onBind(Intent intent) {return null;}
    @Override public void onCreate() {
        super.onCreate();a=(Pace)getApplication();
        Context c=this;
        if (Build.VERSION.SDK_INT>=30) {
            android.hardware.display.DisplayManager dm=getSystemService(android.hardware.display.DisplayManager.class);
            c=createDisplayContext(dm.getDisplay(Display.DEFAULT_DISPLAY)).createWindowContext(LayoutParams.TYPE_APPLICATION_OVERLAY,null);
        }
        wm=c.getSystemService(WindowManager.class);
        face=new TextClock(c);face.setFormat12Hour("HH:mm:ss");face.setFormat24Hour("HH:mm:ss");
        face.setSingleLine();face.setTextColor(0xffedfff8);face.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);face.setGravity(Gravity.CENTER);
        face.setAutoSizeTextTypeUniformWithConfiguration(8,20,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
        face.setPadding(a.dp(8),0,a.dp(8),0);
        GradientDrawable bg=new GradientDrawable();bg.setColor(0xf2152e33);bg.setCornerRadius(a.dp(22));bg.setStroke(a.dp(1),0x805ce7bf);face.setBackground(bg);
        lp=new LayoutParams(a.dp(126),a.dp(44),LayoutParams.TYPE_APPLICATION_OVERLAY,
            LayoutParams.FLAG_NOT_FOCUSABLE|LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.LEFT|Gravity.TOP;
        face.setOnTouchListener((v,e)->{
            switch(e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: startX=lp.x;startY=lp.y;downX=e.getRawX();downY=e.getRawY();break;
                case MotionEvent.ACTION_MOVE:
                    place(Meter.clamp(Math.round(startX+e.getRawX()-downX),maxX),Meter.clamp(Math.round(startY+e.getRawY()-downY),maxY));break;
                case MotionEvent.ACTION_UP:
                    a.prefs.edit().putFloat("clockX",lp.x/(float)Math.max(maxX,1)).putFloat("clockY",lp.y/(float)Math.max(maxY,1)).apply();break;
            }
            return true;
        });
    }
    private Notification notice() {
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("clock",a.t("悬浮时钟","Floating clock"),NotificationManager.IMPORTANCE_LOW));
        PendingIntent open=PendingIntent.getActivity(this,2,new Intent(this,Home.class),PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop=PendingIntent.getService(this,3,new Intent(this,ClockService.class).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,"clock").setSmallIcon(R.drawable.status).setContentIntent(open).setShowWhen(false).setOngoing(true)
            .setContentTitle(a.t("轻速 · 悬浮时钟已开启","Pace · Floating clock active"))
            .addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,a.t("关闭时钟","Stop clock"),stop).build()).build();
    }
    void languageChanged() {getSystemService(NotificationManager.class).notify(8,notice());}
    @Override public int onStartCommand(Intent i,int flags,int id) {
        if(i==null || "STOP".equals(i.getAction()) || !Settings.canDrawOverlays(this)) {close();return START_NOT_STICKY;}
        try {
            if(Build.VERSION.SDK_INT>=34) startForeground(8,notice(),ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            else if(Build.VERSION.SDK_INT>=29) startForeground(8,notice(),0);
            else startForeground(8,notice());
            a.clock=this;handler.removeCallbacks(check);handler.postDelayed(check,3000);sync();a.refresh();
        } catch(RuntimeException ex) {failure();}
        return START_NOT_STICKY;
    }
    private void failure() {a.toast("无法显示时钟，请检查悬浮窗权限。","Check clock overlay permission.");close();}
    private void place(int x,int y) {
        FloatService f=a.service;
        Dock.Box pos=Dock.clock(x,y,lp.width,lp.height,maxX+lp.width,maxY+lp.height,f==null?null:f.dialBox,f==null?null:f.panelBox);
        lp.x=pos.x;lp.y=pos.y;
        try {if(face.getParent()==null) wm.addView(face,lp);else wm.updateViewLayout(face,lp);}
        catch(RuntimeException ex) {failure();}
    }
    void sync() {
        if(a.home!=null && a.home.editing) {hide();return;}
        Point size=Screen.usable(wm);lp.width=Math.min(a.dp(126),size.x);lp.height=Math.min(a.dp(44),size.y);
        maxX=size.x-lp.width;maxY=size.y-lp.height;
        place(Math.round(a.prefs.getFloat("clockX",.5f)*maxX),Math.round(a.prefs.getFloat("clockY",.02f)*maxY));
    }
    @Override public void onConfigurationChanged(Configuration c) {super.onConfigurationChanged(c);if (a.clock==this) sync();}
    private void hide() {if(face.getParent()!=null) try {wm.removeViewImmediate(face);} catch(RuntimeException ignored) {}}
    private void detach() {handler.removeCallbacks(check);hide();if (a.clock==this) {a.clock=null;a.refresh();}}
    void close() {detach();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
    @Override public void onDestroy() {detach();super.onDestroy();}
}
