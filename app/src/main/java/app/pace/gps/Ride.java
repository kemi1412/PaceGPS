package app.pace.gps;

import java.util.Locale;

// All durations use elapsed realtime, never wall clock or UI tick counts.
final class Ride {
    static final long HOLD_MS=3000;
    final long started,wall;
    long id;
    private long sample, moving;
    private double meters, velocity, peak;
    Ride(long now,long wall) {started=sample=now;this.wall=wall;}
    private long span(long now) {return velocity>0 ? Math.max(0,Math.min(HOLD_MS,now-sample)) : 0;}
    void fix(long now,double mps) {
        if (now<sample) return;
        long dt=span(now);
        moving+=dt;meters+=velocity*dt/1000.0;
        sample=now;
        velocity=Double.isFinite(mps) && mps>0 ? mps : 0;
        peak=Math.max(peak,velocity*3.6);
    }
    boolean inMotion(long now) {return velocity>0 && now-sample<HOLD_MS;}
    Stats stats(long now) {
        long dt=span(now);
        return new Stats(id,wall,Math.max(0,now-started),moving+dt,meters+velocity*dt/1000.0,peak,false);
    }
    static String time(long ms) {
        long sec=ms/1000;
        return String.format(Locale.US,"%02d:%02d:%02d",sec/3600,sec/60%60,sec%60);
    }
    static String speed(double kmh) {return String.format(Locale.US,"%.2f km/h",kmh);}
    static final class Stats {
        final long id,wall,total,moving;
        final double meters,peak;
        final boolean interrupted;
        Stats(long id,long wall,long total,long moving,double meters,double peak,boolean interrupted) {
            this.id=id;this.wall=wall;this.total=total;this.moving=moving;this.meters=meters;this.peak=peak;this.interrupted=interrupted;
        }
        String distance() {return String.format(Locale.US,"%.3f km",meters/1000);}
        double average(boolean excludeStops) {
            long duration=excludeStops?moving:total;
            return duration==0?0:meters*3600.0/duration;
        }
        String timer(boolean auto) {return time(auto?moving:total);}
    }
}
