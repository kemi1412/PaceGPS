package app.pace.gps;

import android.graphics.*;
import android.view.View;

final class Gauge extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect b=new Rect();
    private final Path lines=new Path();
    private final Typeface numeric=Typeface.create("sans-serif",Typeface.BOLD);
    private final Typeface medium=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    private final Pace app;
    private final float dp;
    private int speed=-1;
    private String label="",number="--";
    private LinearGradient background;
    Gauge(Home h) {super(h); app=h.app;dp=getResources().getDisplayMetrics().density;}
    void bind(String status,int value) {
        speed=value;label=status;
        number=value<0 ? "--" : Integer.toString(value);
        setContentDescription(label+"  "+number+" km/h");invalidate();
    }
    @Override protected void onSizeChanged(int w,int h,int oldw,int oldh) {
        background=new LinearGradient(0,0,w,h,0xff1a383c,0xff0b1a21,Shader.TileMode.CLAMP);
        lines.reset();
        for (int i=0;i<15;i++) {
            float x=w*.76f+i*8*dp;
            lines.moveTo(x-32*dp,-4*dp);
            lines.cubicTo(x+90*dp,h*.32f,x-60*dp,h*.47f,x+54*dp,h*.85f);
        }
    }
    @Override protected void onDraw(Canvas c) {
        float w=getWidth(),h=getHeight();
        p.setShader(background);p.setStyle(Paint.Style.FILL);
        c.drawRoundRect(0,0,w,h,24*dp,24*dp,p);p.setShader(null);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.8f*dp);p.setColor(0x1466e9bd);c.drawPath(lines,p);
        p.setStyle(Paint.Style.FILL);
        p.setColor(speed<0?0xffffcf74:0xff64edbf);
        c.drawCircle(23*dp,24*dp,3.5f*dp,p);
        p.setColor(0xffd8e9ea);p.setTypeface(medium);p.setTextSize(13*dp);
        if (p.measureText(label)>w-52*dp) p.setTextSize(13*dp*(w-52*dp)/p.measureText(label));
        c.drawText(label,34*dp,28.5f*dp,p);
        p.setTypeface(numeric);p.setTextSize(82*dp);p.setColor(app.bands.at(speed,false));
        if (p.measureText(number)>w*.78f) p.setTextSize(p.getTextSize()*w*.78f/p.measureText(number));
        p.getTextBounds(number,0,number.length(),b);
        int color=p.getColor();
        if (Color.luminance(color)<.24f) {
            p.setColor(0xffe3f2ed);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.8f*dp);
            c.drawText(number,w/2-b.exactCenterX(),h*.433f-b.exactCenterY(),p);
            p.setStyle(Paint.Style.FILL);p.setColor(color);
        }
        c.drawText(number,w/2-b.exactCenterX(),h*.433f-b.exactCenterY(),p);
        p.setTypeface(medium);p.setTextSize(15*dp);p.setColor(0xffb7cccd);
        c.drawText("km/h",(w-p.measureText("km/h"))/2,h*.713f,p);
        float left=24*dp, end=w-left, base=h-31*dp;
        for (int i=0;i<=40;i++) {
            float x=left+(end-left)*i/40;
            p.setColor(speed>=i*4?app.bands.at(i*4,false):0x51c2d9da);
            p.setStrokeWidth(2*dp);
            c.drawLine(x,base,x,base-(i%10==0?12:6)*dp,p);
            if (i%10==0) {
                p.setTextSize(10*dp);p.setColor(0xffb7cccd);
                String s=Integer.toString(i*4);
                c.drawText(s,x-p.measureText(s)/2,base+17*dp,p);
            }
        }
    }
}
