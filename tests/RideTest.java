package app.pace.gps;

public final class RideTest {
    public static void main(String[] args) {
        Ride r=new Ride(0,0);
        // 10 minutes at 18 km/h, 5 stopped, 10 at 36 km/h.
        for(int second=0;second<1500;second++) r.fix(second*1000L,second<600?5:second<900?0:10);
        Ride.Stats s=r.stats(1500000);
        assert s.total==1500000 && s.moving==1200000 && s.peak==36 && s.meters==9000;
        assert s.timer(true).equals("00:20:00") && s.timer(false).equals("00:25:00");
        assert s.average(true)==27 && Math.abs(s.average(false)-21.6)<1e-6;
        Ride stopped=new Ride(0,0);stopped.fix(1000,0);assert stopped.stats(360000).average(true)==0;
        stopped.fix(2000,8);stopped.fix(2500,0);assert stopped.stats(9000).meters==4 && stopped.stats(9000).moving==500;
        stopped.fix(10000,10);stopped.fix(11000,10);stopped.fix(130000,0);
        assert stopped.stats(131000).meters==44 && stopped.stats(131000).moving==4500;
        assert Ride.time(367201000L).equals("102:00:01");
        System.out.println("Ride passed: "+s.distance()+", "+s.timer(true)+" / "+s.timer(false)+", "+s.average(true)+" / "+s.average(false)+", peak "+s.peak);
    }
}
