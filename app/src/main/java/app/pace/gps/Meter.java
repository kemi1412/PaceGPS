package app.pace.gps;

final class Meter {
    static final int UNKNOWN = -1;
    static final long TIMEOUT = 5500;
    static int diameter(int requested,int width,int height) {
        return Math.max(1,Math.min(requested,Math.min(width,height)));
    }
    static boolean fresh(long now, long fix) {return fix > 0 && now >= fix && now-fix <= TIMEOUT;}
    static int kmh(float mps) {
        return Float.isFinite(mps) && mps >= 0 ? Math.round(mps * 3.6f) : UNKNOWN;
    }
    static int fallback(float meters, long elapsedMs, float uncertainty) {
        if (elapsedMs < 800 || elapsedMs > TIMEOUT || uncertainty > 30) return UNKNOWN;
        return meters <= uncertainty ? 0 : kmh(meters * 1000f / elapsedMs);
    }
    static float fit(float requested, float width, float height, float diameter) {
        // Centered at (0.5, 0.435). Even the top outer corner lies inside the circle.
        return requested * Math.min(1f, Math.min(.76f * diameter / Math.max(1,width),
                                                 .34f * diameter / Math.max(1,height)));
    }
    static int clamp(int value, int max) {return Math.max(0,Math.min(value,max));}
}
