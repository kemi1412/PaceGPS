package app.pace.gps;

public final class CropTest {
    public static void main(String[] args) {
        int[] edges={1,17,28,256,511,512,1024,1080,2048,3049,4000,8000,36000,100000};
        for (int w:edges) for (int h:edges) {
            int sample=Crop.sample(w,h);
            assert sample>0 && (sample & (sample-1))==0;
            assert Math.max(w,h)/sample<=2048;
            int x=Math.max(1,w/sample), y=Math.max(1,h/sample);
            Crop c=new Crop(x,y);
            assert c.side>0 && c.side==Math.min(x,y);
            assert c.left>=0 && c.top>=0 && c.left+c.side<=x && c.top+c.side<=y;
            assert Math.abs(x-2*c.left-c.side)<=1 && Math.abs(y-2*c.top-c.side)<=1;
        }
        boolean rejected=false;
        try { new Crop(0,2); } catch (IllegalArgumentException expected) { rejected=true; }
        assert rejected;
        System.out.println("Passed "+edges.length*edges.length+" crop and sample cases plus invalid dimensions");
    }
}
