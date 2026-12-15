package app.pace.gps;

import android.graphics.*;
import android.os.Build;
import android.view.*;

final class Screen {
    static Point usable(WindowManager wm) {
        Point p=new Point();
        if (Build.VERSION.SDK_INT>=30) {
            WindowMetrics m=wm.getCurrentWindowMetrics();
            Insets in=m.getWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            p.set(m.getBounds().width()-in.left-in.right,m.getBounds().height()-in.top-in.bottom);
        } else wm.getDefaultDisplay().getSize(p);
        return p;
    }
    static int maxDp(Home h) {
        Point p=usable(h.getWindowManager());
        return Math.max(28,(int)(Math.min(p.x,p.y)/h.getResources().getDisplayMetrics().density));
    }
}
