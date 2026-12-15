package app.pace.gps;

final class Crop {
    static final int EDGE = 512;
    final int side, left, top;
    Crop(int width, int height) {
        if (width<=0 || height<=0) throw new IllegalArgumentException("Empty image");
        side=Math.min(width,height);
        left=(width-side)/2; top=(height-side)/2;
    }
    static int sample(int width,int height) {
        int s=1;
        while (Math.max(width,height)/s>2048 || Math.min(width,height)/s>=2*EDGE) s*=2;
        return s;
    }
}
