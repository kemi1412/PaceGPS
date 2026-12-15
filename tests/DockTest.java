package app.pace.gps;

public final class DockTest {
    static void check(Dock.Box b,int w,int h) {
        assert b.x>=0 && b.y>=0 && b.w>0 && b.h>0 && b.x+b.w<=w && b.y+b.h<=h:
            b.x+","+b.y+" "+b.w+"x"+b.h+" inside "+w+"x"+h;
    }
    public static void main(String[] args) {
        int count=0;
        for(int w:new int[]{160,240,280,320,360,390,430,550,720,1080})
        for(int h:new int[]{160,220,260,320,360,480,620,720,800,1024})
        for(int size:new int[]{28,72,104,180,260,340,720,1080})
        for(int x=0;x<=10;x++) for(int y=0;y<=10;y++) {
            int s=Dock.size(size,w,h,144,68);
            Dock.Box ball=new Dock.Box((w-s)*x/10,(h-s)*y/10,s,s);
            Dock.Box card=Dock.attach(ball,w,h,144,68);
            check(ball,w,h);check(card,w,h);assert !ball.overlaps(card);
            assert ball.x+ball.w==card.x || card.x+card.w==ball.x || ball.y+ball.h==card.y || card.y+card.h==ball.y;
            Dock.Box clock=Dock.clock((w-126)*x/10,(h-44)*y/10,126,44,w,h,ball,card);
            check(clock,w,h);assert !clock.overlaps(card);
            count++;
        }
        System.out.println(count+" layouts passed");
    }
}
