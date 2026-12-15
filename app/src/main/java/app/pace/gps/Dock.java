package app.pace.gps;

final class Dock {
    static final class Box {
        int x,y,w,h;
        Box(int x,int y,int w,int h) {this.x=x;this.y=y;this.w=w;this.h=h;}
        boolean overlaps(Box other) {
            return other!=null && x<other.x+other.w && x+w>other.x && y<other.y+other.h && y+h>other.y;
        }
    }
    // Reserve enough room for a card on the longer axis even with a full-size dial.
    static int size(int requested,int w,int h,int cw,int ch) {
        return Meter.diameter(requested,Math.min(w,h),Math.max(w-cw,h-ch));
    }
    static Box attach(Box b,int w,int h,int cw,int ch) {
        int left=b.x,right=w-b.x-b.w,top=b.y,bottom=h-b.y-b.h;
        int dx=cw-Math.max(left,right),dy=ch-Math.max(top,bottom);
        boolean horizontal=w-b.w>=cw && (h-b.h<ch || dx<=0 || (dy>0 && dx<=dy));
        if (horizontal) {
            boolean before=left>=right;
            b.x=before?Math.max(cw,b.x):Math.min(w-b.w-cw,b.x);
            return new Box(before?b.x-cw:b.x+b.w,Meter.clamp(b.y+(b.h-ch)/2,h-ch),cw,ch);
        }
        boolean above=top>bottom;
        b.y=above?Math.max(ch,b.y):Math.min(h-b.h-ch,b.y);
        return new Box(Meter.clamp(b.x+(b.w-cw)/2,w-cw),above?b.y-ch:b.y+b.h,cw,ch);
    }
    static Box clock(int x,int y,int width,int height,int w,int h,Box ball,Box panel) {
        Box desired=new Box(x,y,width,height);
        if (!desired.overlaps(ball) && !desired.overlaps(panel)) return desired;
        int[] xs={x,0,w-width,ball==null?0:ball.x-width,ball==null?0:ball.x+ball.w,panel==null?0:panel.x-width,panel==null?0:panel.x+panel.w};
        int[] ys={y,0,h-height,ball==null?0:ball.y-height,ball==null?0:ball.y+ball.h,panel==null?0:panel.y-height,panel==null?0:panel.y+panel.h};
        long best=Long.MAX_VALUE;Box result=desired;
        for(int px:xs) for(int py:ys) {
            if(px<0 || py<0 || px+width>w || py+height>h) continue;
            Box option=new Box(px,py,width,height);
            long cost=(long)(px-x)*(px-x)+(long)(py-y)*(py-y);
            if(option.overlaps(ball)) cost+=1L<<40;
            if(option.overlaps(panel)) cost+=1L<<42;
            if(cost<best) {best=cost;result=option;}
        }
        return result;
    }
}
