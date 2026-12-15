package app.pace.gps;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.view.*;

public final class Home extends Activity {
    Pace app;
    Dashboard dash;
    boolean editing;
    private static final int GPS=1, NOTIFY=2, DRAW=3, LOCATION=4, DETAIL=5, PHOTO=6;
    private static final int METER=0, BALL=1, RIDE=2, CLOCK=3;
    private int goal;
    private boolean pending, active;
    @Override protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        app=(Pace)getApplication();
        if (saved!=null) {
            goal=saved.getInt("goal");
            pending=saved.getBoolean("pending");
        }
        if (Build.VERSION.SDK_INT>=30) getWindow().setDecorFitsSystemWindows(false);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        dashboard();
    }
    void dashboard() {
        dash=new Dashboard(this);
        setContentView(dash.build());
        render();
    }
    @Override protected void onSaveInstanceState(Bundle b) {
        b.putInt("goal",goal);b.putBoolean("pending",pending);super.onSaveInstanceState(b);
    }
    @Override protected void onStart() {
        super.onStart();app.home=this;dash.refreshPreview();app.reconcile();
    }
    @Override protected void onResume() {
        super.onResume();active=true;
        if (app.service!=null && !app.precise()) app.service.finishTracking();
        if (!Settings.canDrawOverlays(this)) {
            if (app.ball()) app.service.closeBall();
            if (app.clock!=null) app.clock.close();
        }
        if (app.clock!=null) app.clock.sync();
        app.reconcile();
        if (pending) advance();
    }
    @Override protected void onPause() {active=false;super.onPause();}
    @Override protected void onStop() {
        if (app.home==this) {app.home=null;app.reconcile();if(app.clock!=null)app.clock.sync();}
        super.onStop();
    }
    void render() {if (dash!=null) dash.render();}
    void toggle() {
        if (app.ball()) {app.service.closeBall();return;}
        request(true);
    }
    void request(boolean overlay) {goal=overlay?BALL:METER;advance();}
    void startRide() {goal=RIDE;advance();}
    void toggleClock() {
        if (app.clock!=null) {app.clock.close();return;}
        goal=CLOCK;advance();
    }
    void choosePhoto() {
        Intent picker=new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE);
        if (Build.VERSION.SDK_INT>=33) picker=new Intent(android.provider.MediaStore.ACTION_PICK_IMAGES).setType("image/*");
        try {startActivityForResult(picker,PHOTO);}
        catch (RuntimeException e) {
            try {startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),PHOTO);}
            catch (RuntimeException ignored) {app.toast("未找到图片选择器。","No image picker available.");}
        }
    }
    private Uri pkg() {return Uri.parse("package:"+getPackageName());}
    private void open(Intent i,int code) {
        try {startActivityForResult(i,code);}
        catch (RuntimeException ex) {
            if (code==DRAW && i.getData()!=null) {open(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),DRAW);return;}
            app.toast("请在系统设置中手动开启权限。","Please enable permissions in system settings.");
        }
    }
    private void advance() {
        pending=!active;
        if (pending) return;
        if (goal!=CLOCK && !app.precise()) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},GPS);
        } else if (goal!=CLOCK && !app.enabled()) {
            open(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS),LOCATION);
        } else if (goal==METER || (goal==BALL && app.ball()) || (goal==RIDE && app.ride!=null) || (goal==CLOCK && app.clock!=null)) {
            app.reconcile();
        } else if (goal!=RIDE && !Settings.canDrawOverlays(this)) {
            new AlertDialog.Builder(this).setTitle(app.t("允许显示悬浮窗？","Allow floating windows?"))
                .setMessage(app.t("在系统列表中找到「"+getString(R.string.name)+"」，允许显示在其他应用上层，然后返回。",
                    "Select “"+getString(R.string.name)+"” and allow display over other apps, then come back."))
                .setNegativeButton(app.t("暂不开启","Not now"),null)
                .setPositiveButton(app.t("去设置","Settings"),(d,w)->open(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,pkg()),DRAW)).show();
        } else if (Build.VERSION.SDK_INT>=33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED && !app.prefs.getBoolean("asked",false)) {
            app.prefs.edit().putBoolean("asked",true).apply();
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},NOTIFY);
        } else {
            try {
                Intent i=new Intent(this,goal==CLOCK?ClockService.class:FloatService.class);
                i.setAction(goal==RIDE?"RIDE":goal==CLOCK?"CLOCK":"BALL");startForegroundService(i);
            }
            catch (RuntimeException ex) {app.toast("后台服务启动失败。","Could not start background service.");render();}
        }
    }
    @Override protected void onActivityResult(int code,int result,Intent data) {
        super.onActivityResult(code,result,data);
        if (code==PHOTO) {
            if (result==RESULT_OK && data!=null && data.getData()!=null) app.photos.choose(data.getData());
            return;
        }
        if (code==DRAW && !Settings.canDrawOverlays(this)) app.toast("尚未允许悬浮窗。","Overlay permission is off.");
        else if (code==LOCATION && !app.enabled()) app.toast("定位服务未开启。","Location is off.");
        else if (code==DETAIL && !app.precise()) render();
        else if (code==DRAW || code==LOCATION || code==DETAIL) advance();
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(code,permissions,results);
        if (code==GPS && !app.precise()) {
            new AlertDialog.Builder(this).setTitle(app.t("测速需要精确位置","Precise location needed"))
                    .setMessage(app.t("请在权限设置中选择「使用时允许」并开启精确位置。位置仅在本机用于测速。","Allow precise location while using the app. Location stays on your device and is only used for speed."))
                    .setPositiveButton(app.t("去设置","Settings"),(d,w)->open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,pkg()),DETAIL))
                    .setNegativeButton(app.t("取消","Cancel"),null).show();render();
        } else if (code==GPS || code==NOTIFY) {app.reconcile();advance();}
    }
}
