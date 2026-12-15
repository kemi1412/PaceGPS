package app.pace.gps;

public final class MeterTest {
    public static void main(String[] args) {
        Bands bands=Bands.defaults();
        int[] values={0,30,31,60,61,90,91,120,121,999};
        for(int i=0;i<values.length;i++) {
            assert bands.find(values[i])==i/2;
            if (i>0 && i%2==0) assert bands.at(values[i],false)!=bands.at(values[i-1],false);
        }
        for (int w:new int[]{320,600,720,1080,1440,2160,3500}) for (int h:new int[]{420,1080,2400,3600}) {
            for (int diameter:new int[]{28,180,390,1440,4500}) {
                int result=Meter.diameter(diameter,w,h);
                assert result<=w && result<=h && result<=diameter && result==Meter.diameter(diameter,h,w);
            }
        }
        assert Meter.kmh(10)==36 && Meter.kmh(0)==0 && Meter.kmh(33.333f)==120;
        assert Meter.kmh(Float.NaN)==-1 && Meter.kmh(-3)==-1;
        assert Meter.fallback(50,2000,4)==90 && Meter.fallback(3,1000,5)==0;
        assert Meter.fallback(60,6000,10)==-1 && Meter.fallback(1,1000,35)==-1;
        assert Meter.fresh(6000,500) && !Meter.fresh(6001,500) && !Meter.fresh(1,2);
        assert Meter.clamp(-6,100)==0 && Meter.clamp(1000,750)==750;
        int count=0;
        for(int d=28;d<=900;d++) for(int size=8;size<=450;size++) for(int digits=1;digits<=10;digits++) {
            float w=size*digits*.63f, h=size*.8f;
            float fit=Meter.fit(size,w,h,d);
            assert fit>0 && fit<=size;
            double distance=Math.hypot(w*fit/size/2, h*fit/size/2+.065*d);
            assert distance<.48*d;
            count++;
        }
        System.out.println("Speed bands, conversions, fallback, signal expiry, drag bounds and "+count+" text layout cases passed.");
    }
}
