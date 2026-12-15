package app.pace.gps;

import android.Manifest;
import android.app.Application;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.*;
import android.os.*;
import android.provider.Settings;
import android.widget.Toast;
import java.util.Locale;

public final class Pace extends Application implements LocationListener {
    SharedPreferences prefs;
    Home home;
    Photos photos;
    Bands bands;
    FloatService service;
    ClockService clock;
    Ride ride;
    RideStore store;
    private long saved;
    private double velocity;
    boolean ball() {return service!=null && service.visible;}
    boolean autoPause() {return prefs.getBoolean("autoPause",true);}
    void beginRide() {
        if (ride!=null) return;
        long now=SystemClock.elapsedRealtime();
        Ride next=new Ride(now,System.currentTimeMillis());
        if (last!=null && now-fixTime(last)<Ride.HOLD_MS) next.fix(now,velocity);
        store.begin(next);ride=next;saved=now;
    }
    Ride.Stats endRide(boolean interrupted) {
        if (ride==null) return null;
        Ride.Stats stats=ride.stats(SystemClock.elapsedRealtime());
        try {store.write(stats,interrupted?2:0);}
        catch (android.database.SQLException e) {
            toast("存储空间不足或记录写入失败。","Could not save ride. Check storage.");
            if (!interrupted) return null;
        }
        ride=null;return stats;
    }
    private LocationManager gps;
    private Location last;
    private boolean tracking;
    boolean failed;
    int speed = Meter.UNKNOWN;
    private final Handler handler = new Handler(Looper.getMainLooper());
    @Override public void onCreate() {
        super.onCreate();
        prefs = getSharedPreferences("pace", MODE_PRIVATE);
        gps = getSystemService(LocationManager.class);
        bands=Bands.load(prefs.getString("bands",null));
        store=new RideStore(this);
        photos=new Photos(this);
    }
    String t(String zh, String en) { return english() ? en : zh; }
    boolean english() {return prefs.getBoolean("en", !Locale.getDefault().getLanguage().equals("zh"));}
    int dp(int n) {return Math.round(n * getResources().getDisplayMetrics().density);}
    int size() {return prefs.getInt("diameter",104);}
    int font() {return prefs.getInt("font",42);}
    int theme() {return prefs.getInt("theme",0);}
    int custom() {return prefs.getInt("color",0xff292645);}
    boolean precise() {return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;}
    boolean enabled() {
        try {return gps != null && gps.isProviderEnabled(LocationManager.GPS_PROVIDER);}
        catch (RuntimeException e) {return false;}
    }
    void toast(String zh, String en) {Toast.makeText(this,t(zh,en),Toast.LENGTH_LONG).show();}
    void refresh() {
        if (home != null) home.render();
        if (service != null) service.sync();
    }
    void reconcile() {
        boolean want = (service != null || home != null) && precise();
        failed = false;
        if (want && !tracking) {
            try {
                gps.requestLocationUpdates(LocationManager.GPS_PROVIDER, 1000L, 0f, this, Looper.getMainLooper());
                tracking = true;
                handler.postDelayed(tick, 1000);
            } catch (RuntimeException e) {failed = true;}
        } else if (!want && tracking) {
            handler.removeCallbacks(tick);
            try {gps.removeUpdates(this);} catch (RuntimeException ignored) {}
            tracking = false;
            clear();
        }
        refresh();
    }
    private final Runnable tick = new Runnable() {
        public void run() {
            if (!tracking) return;
            if (service!=null && !precise()) service.finishTracking();
            if (ball() && !Settings.canDrawOverlays(Pace.this)) service.closeBall();
            if (!tracking) return;
            if (ride!=null) {
                long now=SystemClock.elapsedRealtime();
                if (now-saved>=5000) {
                    try {store.write(ride.stats(now),1);} catch (android.database.SQLException e) {
                        toast("暂时无法保存骑行进度。","Could not save ride progress.");
                    }
                    saved=now;
                }
                refresh();
            }
            if (last != null && !Meter.fresh(SystemClock.elapsedRealtime(), fixTime(last))) {
                clear(); refresh();
            }
            if (tracking) handler.postDelayed(this,1000);
        }
    };
    private long fixTime(Location l) {return l.getElapsedRealtimeNanos()/1_000_000L;}
    private void clear() {
        last=null;speed=Meter.UNKNOWN;velocity=0;
        if (ride!=null) ride.fix(SystemClock.elapsedRealtime(),0);
    }
    @Override public void onLocationChanged(Location l) {
        long now = fixTime(l);
        if (!tracking || !Meter.fresh(SystemClock.elapsedRealtime(),now) || (last!=null && now<=fixTime(last))) return;
        int next = Meter.UNKNOWN;
        if (l.hasSpeed()) next = Meter.kmh(l.getSpeed());
        else if (last != null && l.hasAccuracy() && last.hasAccuracy()) {
            next = Meter.fallback(last.distanceTo(l), now-fixTime(last), Math.max(l.getAccuracy(),last.getAccuracy()));
        }
        velocity=next>0 ? (l.hasSpeed()?l.getSpeed():next/3.6) : 0;
        if (ride!=null) ride.fix(now,velocity);
        last = l;
        speed = next;
        refresh();
    }
    @Override public void onProviderDisabled(String provider) {clear();refresh();}
    @Override public void onProviderEnabled(String provider) {refresh();}
    @Override public void onStatusChanged(String provider,int status,Bundle extras) {}
}
