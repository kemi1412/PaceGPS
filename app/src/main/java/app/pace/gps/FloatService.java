package app.pace.gps;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.content.pm.ServiceInfo;
import android.graphics.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import android.graphics.drawable.GradientDrawable;
import android.view.WindowManager.LayoutParams;

public final class FloatService extends Service {
    private static final String CHANNEL = "speed";
    private Pace app;
    boolean visible;
    private WindowManager wm;
    private Bubble bubble;
    private LayoutParams params;
    private int maxX, maxY;
    private float downX,downY;
    private int initialX,initialY;
    private boolean moved,compact;
    private int lastDiameter;
    Dock.Box dialBox,panelBox;
    private int areaW,areaH,cardW,cardH;
    private LinearLayout card;
    private TextView timer,distance;
    private GradientDrawable cardBg;
    private LayoutParams info;
    private boolean expanded,second;
    private long tapAt;
    private float tapX,tapY;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable single=()->{tapAt=0;if(visible && bubble.getParent()!=null) bubble.performClick();};
    @Override public IBinder onBind(Intent intent) {return null;}
    @Override public void onCreate() {
        super.onCreate();
        app=(Pace)getApplication();
        Context overlay=this;
        if (Build.VERSION.SDK_INT >= 30) {
            android.hardware.display.DisplayManager dm=getSystemService(android.hardware.display.DisplayManager.class);
            overlay=createDisplayContext(dm.getDisplay(Display.DEFAULT_DISPLAY)).createWindowContext(LayoutParams.TYPE_APPLICATION_OVERLAY,null);
        }
        wm=overlay.getSystemService(WindowManager.class);
        bubble=new Bubble(overlay);
        bubble.setOnTouchListener(this::drag);
        bubble.setOnClickListener(v -> {
            if (app.home!=null) {
                if (app.size()>72) {compact=!compact;reposition();}
                return;
            }
            try {startActivity(new Intent(this,Home.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
            catch (RuntimeException ignored) {}
        });
        params=new LayoutParams(1,1,LayoutParams.TYPE_APPLICATION_OVERLAY,
                LayoutParams.FLAG_NOT_FOCUSABLE | LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        params.gravity=Gravity.LEFT | Gravity.TOP;
        card=new LinearLayout(overlay);card.setOrientation(LinearLayout.VERTICAL);card.setGravity(Gravity.CENTER);
        card.setPadding(app.dp(9),app.dp(5),app.dp(9),app.dp(5));
        cardBg=new GradientDrawable();cardBg.setColor(0xf410282d);cardBg.setCornerRadius(app.dp(18));card.setBackground(cardBg);
        timer=new TextView(overlay);distance=new TextView(overlay);
        for(TextView v:new TextView[]{timer,distance}) {
            v.setTextColor(Color.WHITE);v.setTypeface(Typeface.MONOSPACE,Typeface.BOLD);v.setGravity(Gravity.CENTER);
            v.setSingleLine();v.setAutoSizeTextTypeUniformWithConfiguration(6,18,1,android.util.TypedValue.COMPLEX_UNIT_DIP);
            card.addView(v,new LinearLayout.LayoutParams(-1,0,1));
        }
        info=new LayoutParams(1,1,LayoutParams.TYPE_APPLICATION_OVERLAY,
            LayoutParams.FLAG_NOT_FOCUSABLE|LayoutParams.FLAG_NOT_TOUCH_MODAL,PixelFormat.TRANSLUCENT);
        info.gravity=Gravity.LEFT | Gravity.TOP;
        card.setOnClickListener(v->{expanded=false;reposition();});
    }
    Notification notice() {
        NotificationManager manager=getSystemService(NotificationManager.class);
        manager.createNotificationChannel(new NotificationChannel(CHANNEL,app.t("悬浮测速","Floating speed"),NotificationManager.IMPORTANCE_LOW));
        PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,Home.class),PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,FloatService.class).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder=new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.status)
                .setContentTitle(app.ride==null?app.t("轻速 · GPS 测速中","Pace · GPS speed active"):app.t("轻速 · 正在记录骑行","Pace · Recording ride"))
                .setContentText(app.ride==null?app.t("双击速度球查看骑行信息","Double-tap the bubble for ride details"):app.t("轻点返回主页结束并保存记录","Tap to return and finish your ride"))
                .setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false)
                ;
        if (visible) builder.addAction(new Notification.Action.Builder((android.graphics.drawable.Icon)null,app.t("关闭速度球","Hide speed"),stop).build());
        return builder.build();
    }
    void languageChanged() {getSystemService(NotificationManager.class).notify(7,notice());}
    @Override public int onStartCommand(Intent intent,int flags,int id) {
        if (intent==null || "STOP".equals(intent.getAction())) {closeBall();return START_NOT_STICKY;}
        boolean rideRequest="RIDE".equals(intent.getAction());
        try {
            if (!app.precise()) throw new SecurityException();
            if (!rideRequest) {
                if (!Settings.canDrawOverlays(this)) throw new SecurityException();
                visible=true;
            }
            if (Build.VERSION.SDK_INT>=29) startForeground(7,notice(),ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
            else startForeground(7,notice());
            app.service=this;
            if (rideRequest) {
                try {app.beginRide();languageChanged();}
                catch (android.database.SQLException ex) {
                    app.toast("无法建立骑行记录，请检查存储空间。","Unable to create ride. Check storage.");
                    if (!visible) {finishTracking();return START_NOT_STICKY;}
                }
            }
            app.reconcile();
            if (app.failed) {app.toast("GPS 启动失败。","GPS could not start.");finishTracking();}
        } catch (RuntimeException e) {failure();}
        return START_NOT_STICKY;
    }
    private void failure() {
        app.toast("悬浮窗未能启动，请检查定位和悬浮窗权限。","Could not start. Check location and overlay permissions.");
        closeBall();
    }
    void closeBall() {
        visible=false;expanded=false;hide();
        if (app.ride==null) finishTracking();
        else {languageChanged();app.refresh();}
    }
    Ride.Stats finishRide() {
        Ride.Stats result=app.endRide(false);
        if (result!=null) {
            if (visible) {languageChanged();app.refresh();} else finishTracking();
        }
        return result;
    }
    private void position() {
        Point p=Screen.usable(wm);
        int width=p.x,height=p.y;
        areaW=width;areaH=height;
        cardW=Math.max(1,Math.min(app.dp(144),width));cardH=Math.max(1,Math.min(app.dp(68),height/2));
        lastDiameter=wanted();
        params.width=params.height=expanded?Dock.size(lastDiameter,width,height,cardW,cardH):Meter.diameter(lastDiameter,width,height);
        maxX=Math.max(0,width-params.width);maxY=Math.max(0,height-params.height);
        params.x=Meter.clamp(Math.round(maxX*app.prefs.getFloat("x",.94f)),maxX);
        params.y=Meter.clamp(Math.round(maxY*app.prefs.getFloat("y",.17f)),maxY);
    }
    private void content() {
        Ride.Stats r=app.ride==null?null:app.ride.stats(SystemClock.elapsedRealtime());
        timer.setText(r==null?app.t("未开始骑行","No ride"):r.timer(app.autoPause()));
        distance.setText(r==null?"0.000 km":r.distance());
        int accent=app.bands.at(app.speed,false);cardBg.setStroke(app.dp(2),accent);
        distance.setTextColor(Color.luminance(accent)>.21f?accent:0xffc1f8ea);
        timer.setTextColor(r!=null && app.autoPause() && !app.ride.inMotion(SystemClock.elapsedRealtime())?0xffffd58a:Color.WHITE);
    }
    private void place() {
        dialBox=new Dock.Box(params.x,params.y,params.width,params.height);
        panelBox=expanded?Dock.attach(dialBox,areaW,areaH,cardW,cardH):null;
        params.x=dialBox.x;params.y=dialBox.y;
        if(bubble.getParent()==null) wm.addView(bubble,params);else wm.updateViewLayout(bubble,params);
        if (expanded) {
            content();info.width=cardW;info.height=cardH;info.x=panelBox.x;info.y=panelBox.y;
            if(card.getParent()==null) wm.addView(card,info);else wm.updateViewLayout(card,info);
        } else if(card.getParent()!=null) wm.removeViewImmediate(card);
        if(app.clock!=null) app.clock.sync();
    }
    private int wanted() {return app.dp(compact ? Math.min(app.size(),72) : app.size());}
    void fullSize() {compact=false;sync();}
    void sync() {
        if (!visible) {hide();return;}
        if (app.home==null) compact=false;
        if (expanded) content();
        if (app.home!=null && app.home.editing) {hide();return;}
        bubble.show(app.speed);
        if (bubble.getParent()==null) {
            try {position();place();} catch (RuntimeException e) {failure();}
        } else if (lastDiameter!=wanted()) {
            reposition();
        }
    }
    void reposition() {
        if (!visible || (app.home!=null && app.home.editing)) return;
        try {position();place();} catch (RuntimeException ex) {failure();}
    }
    private boolean drag(View v, MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                second=tapAt!=0 && e.getEventTime()-tapAt<=ViewConfiguration.getDoubleTapTimeout()
                    && Math.hypot(e.getRawX()-tapX,e.getRawY()-tapY)<ViewConfiguration.get(this).getScaledDoubleTapSlop();
                handler.removeCallbacks(single);tapAt=0;
                initialX=params.x; initialY=params.y;downX=e.getRawX();downY=e.getRawY();moved=false;break;
            case MotionEvent.ACTION_MOVE:
                float dx=e.getRawX()-downX, dy=e.getRawY()-downY;
                if (!moved && Math.hypot(dx,dy)<ViewConfiguration.get(this).getScaledTouchSlop()) break;
                moved=true;params.x=Meter.clamp(Math.round(initialX+dx),maxX);params.y=Meter.clamp(Math.round(initialY+dy),maxY);
                try {place();} catch (RuntimeException ex) {failure();}
                break;
            case MotionEvent.ACTION_UP:
                if (!moved && second) {expanded=!expanded;reposition();}
                else if (!moved) {
                    tapAt=e.getEventTime();tapX=e.getRawX();tapY=e.getRawY();
                    handler.postDelayed(single,ViewConfiguration.getDoubleTapTimeout());
                } else app.prefs.edit().putFloat("x",params.x/(float)Math.max(1,maxX)).putFloat("y",params.y/(float)Math.max(1,maxY)).apply();
                break;
        }
        return true;
    }
    @Override public void onConfigurationChanged(Configuration config) {
        super.onConfigurationChanged(config);
        reposition();
    }
    private void hide() {
        handler.removeCallbacks(single);tapAt=0;
        boolean attached=dialBox!=null;
        dialBox=panelBox=null;
        if (card.getParent()!=null) try {wm.removeViewImmediate(card);} catch(RuntimeException ignored) {}
        if (attached && app.clock!=null) app.clock.sync();
        if (bubble.getParent()!=null) try {wm.removeViewImmediate(bubble);} catch (RuntimeException ignored) {}
    }
    private void detach() {
        hide();
        if (app.service==this) {app.endRide(true);app.service=null;app.reconcile();}
    }
    void finishTracking() {detach();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
    @Override public void onDestroy() {detach();super.onDestroy();}
}
