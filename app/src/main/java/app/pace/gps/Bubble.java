package app.pace.gps;

import android.content.Context;
import android.graphics.*;
import android.view.View;

final class Bubble extends View {
    static final int[][] SKINS={
        {0xff1d383e,0xff09171c}, {0xfffbfdfc,0xffd9e7e6}, {0xff174573,0xff101836},
        {0xff472d61,0xff1c162e}, {0xda111d21,0xbe0b1014}
    };
    static int[] skin(int id,int custom) {return id==5 ? new int[]{custom,custom} : SKINS[id];}
    private final Pace app;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Rect box=new Rect();
    private final Typeface digits=Typeface.create("sans-serif",Typeface.BOLD);
    private final Typeface unit=Typeface.create("sans-serif-medium",Typeface.NORMAL);
    private Bitmap picture;
    private BitmapShader photoShader;
    private final Matrix scale=new Matrix();
    private int speed=-1;
    boolean preview;
    private String text="--";
    Bubble(Context context) {super(context);app=(Pace)context.getApplicationContext();}
    void show(int value) {
        speed=value;
        text=value<0 ? "--" : Integer.toString(value);
        setContentDescription(text+" km/h");invalidate();
    }
    @Override protected void onDraw(Canvas c) {
        float d=Math.min(getWidth(),getHeight()), r=d*.49f, x=getWidth()/2f, y=getHeight()/2f;
        if (d<=0) return;
        Bitmap photo=app.theme()==Photos.THEME ? app.photos.current : null;
        boolean light=false;
        paint.setColor(Color.WHITE);
        paint.setStyle(Paint.Style.FILL);
        if (photo!=null) {
            if (picture!=photo) {
                picture=photo;
                photoShader=new BitmapShader(photo,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
            }
            scale.setScale(d/photo.getWidth(),d/photo.getHeight());
            photoShader.setLocalMatrix(scale);
            paint.setFilterBitmap(true);paint.setShader(photoShader);
            c.drawCircle(x,y,r,paint);
            paint.setShader(null);paint.setColor(0x6504141d);
        } else {
            int[] colors=skin(app.theme()==Photos.THEME ? 0 : app.theme(),app.custom());
            light=Color.luminance(colors[1])>.28f;
            paint.setShader(new LinearGradient(0,0,d,d,colors,null,Shader.TileMode.CLAMP));
        }
        c.drawCircle(x,y,r,paint);
        paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(.012f*d);
        paint.setColor(light?0x39204747:0x40ffffff);
        c.drawCircle(x,y,r-.01f*d,paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setTypeface(digits);
        float request=app.dp(app.font());
        if (preview) request*=Math.min(1f,d/app.dp(app.size()));
        paint.setTextSize(request);
        paint.getTextBounds(text,0,text.length(),box);
        float size=Meter.fit(request,Math.max(paint.measureText(text),box.width()),box.height(),d);
        paint.setTextSize(size);
        paint.setColor(app.bands.at(speed,light));
        center(c,text,x,y-.065f*d);
        paint.setTypeface(unit);
        paint.setTextSize(.119f*d);
        paint.setColor(light?0xff344652:0xffe0edee);
        center(c,"km/h",x,y+.235f*d);
    }
    private void center(Canvas c,String text,float x,float y) {
        paint.getTextBounds(text,0,text.length(),box);
        if (speed>=0 || app.theme()==5 || app.theme()==Photos.THEME) {
            int color=paint.getColor();
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1f,paint.getTextSize()*.065f));
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(Color.luminance(color)<.24f ? 0xccffffff : 0xcc07101c);
            c.drawText(text,x-box.exactCenterX(),y-box.exactCenterY(),paint);
            paint.setColor(color);paint.setStyle(Paint.Style.FILL);
        }
        c.drawText(text,x-box.exactCenterX(),y-box.exactCenterY(),paint);
    }
}
