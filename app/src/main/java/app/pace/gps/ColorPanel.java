package app.pace.gps;

import android.app.AlertDialog;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.net.Uri;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.function.IntConsumer;
import static android.view.ViewGroup.LayoutParams.*;

final class ColorPanel {
    final Dashboard d;
    final Pace a;
    final Home h;
    private final TextView[] values=new TextView[3];
    private final SeekBar[] bars=new SeekBar[3];
    private TextView swatch;
    private EditText input;
    private Wheel wheel;
    private int color;
    private boolean updating;
    ColorPanel(Dashboard dash) {d=dash;a=d.a;h=d.h;}
    private String t(String zh,String en) {return a.t(zh,en);}
    private void update(int c,boolean writeText) {
        if (updating) return;
        updating=true;color=c;
        if (writeText) {input.setText(Bands.hex(c));input.setSelection(input.length());}
        input.setError(null);
        swatch.setBackground(d.bg(c,14));swatch.setTextColor(Color.luminance(c)>.18?Color.BLACK:Color.WHITE);
        for (int i=0;i<3;i++) {
            int channel=(c>>((2-i)*8))&255;
            bars[i].setProgress(channel);values[i].setText(Integer.toString(channel));
        }
        wheel.invalidate();updating=false;
    }
    void open(String label,int initial,boolean ownDialog,IntConsumer result) {
        ScrollView scroll=new ScrollView(h);LinearLayout body=d.group(false);d.pad(body,20,8);scroll.addView(body,MATCH_PARENT,WRAP_CONTENT);
        LinearLayout head=d.group(true);d.block(body,head,0,0);
        swatch=d.text("Aa",18,d.ink,true);swatch.setGravity(Gravity.CENTER);head.addView(swatch,a.dp(56),a.dp(46));d.gap(head,10);
        input=new EditText(h);input.setSingleLine(true);input.setTextSize(16);input.setHint("#RRGGBB");input.setSelectAllOnFocus(true);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setContentDescription(t("六位十六进制色号","Six-digit hex color"));d.flex(head,input);
        wheel=new Wheel();d.block(body,wheel,8,164);
        for (int i=0;i<3;i++) {
            final int n=i;
            LinearLayout row=d.group(true);d.block(body,row,0,44);
            String ch="RGB".substring(i,i+1);row.addView(d.text(ch,14,d.ink,true),a.dp(22),MATCH_PARENT);
            SeekBar bar=bars[i]=new SeekBar(h);bar.setMax(255);bar.setContentDescription(ch);
            ColorStateList tint=ColorStateList.valueOf(new int[]{0xffdb4549,0xff009668,0xff287ad9}[i]);
            bar.setThumbTintList(tint);bar.setProgressTintList(tint);d.flex(row,bar);
            values[i]=d.text("",14,d.ink,true);values[i].setGravity(Gravity.CENTER);row.addView(values[i],a.dp(42),MATCH_PARENT);
            bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
                public void onStartTrackingTouch(SeekBar b) {}
                public void onStopTrackingTouch(SeekBar b) {}
                public void onProgressChanged(SeekBar b,int p,boolean user) {
                    if (!user) return;
                    int shift=8*(2-n);update((color&~(255<<shift))|(p<<shift),true);
                }
            });
        }
        TextView link=d.text(t("在线查色  ↗","Online color picker  ↗"),14,d.accent,true);
        link.setGravity(Gravity.CENTER);link.setBackground(d.bg(d.mint,14));d.block(body,link,6,46);
        link.setOnClickListener(v->{
            try {h.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.runoob.com/tags/html-colorpicker.html")));}
            catch (RuntimeException ex) {a.toast("无法打开浏览器，可使用本地调色盘。","Cannot open browser. Use the offline color wheel.");}
        });
        input.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) {}
            public void afterTextChanged(Editable e) {
                if (updating) return;
                try {update(Bands.parse(e.toString()),false);}catch(IllegalArgumentException ignored){}
            }
        });
        update(initial,true);
        AlertDialog dialog=new AlertDialog.Builder(h).setTitle(label).setView(scroll).setNegativeButton(t("取消","Cancel"),null)
            .setPositiveButton(t("应用","Apply"),null).create();
        if (ownDialog) d.editing(dialog);
        dialog.show();dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            try {int picked=Bands.parse(input.getText().toString());result.accept(picked);dialog.dismiss();}
            catch (IllegalArgumentException ex) {input.setError(t("请输入六位色号，如 #33CC99","Use six hex digits, e.g. #33CC99"));input.requestFocus();}
        });
    }
    private final class Wheel extends View {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final float[] hsv=new float[3];
        Shader hues,white;
        float x,y,r;
        Wheel() {super(ColorPanel.this.h);setContentDescription(t("拖动取色","Drag to pick a color"));}
        @Override protected void onSizeChanged(int w,int height,int oldW,int oldH) {
            x=w*.5f;y=height*.5f;r=Math.max(1,Math.min(x,y)-a.dp(8));
            hues=new SweepGradient(x,y,new int[]{Color.RED,Color.YELLOW,Color.GREEN,Color.CYAN,Color.BLUE,Color.MAGENTA,Color.RED},null);
            white=new RadialGradient(x,y,r,Color.WHITE,0x00ffffff,Shader.TileMode.CLAMP);
        }
        @Override protected void onDraw(Canvas c) {
            p.setStyle(Paint.Style.FILL);p.setShader(hues);c.drawCircle(x,y,r,p);p.setShader(white);c.drawCircle(x,y,r,p);p.setShader(null);
            Color.colorToHSV(color,hsv);double angle=Math.toRadians(hsv[0]);
            float sx=x+r*hsv[1]*(float)Math.cos(angle), sy=y+r*hsv[1]*(float)Math.sin(angle);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(a.dp(4));p.setColor(0x9a000000);c.drawCircle(sx,sy,a.dp(6),p);
            p.setStrokeWidth(a.dp(2));p.setColor(Color.WHITE);c.drawCircle(sx,sy,a.dp(6),p);
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            float dx=e.getX()-x,dy=e.getY()-y;float distance=(float)Math.hypot(dx,dy);
            if (e.getActionMasked()==MotionEvent.ACTION_DOWN && distance>r+a.dp(8)) return false;
            boolean done=e.getActionMasked()==MotionEvent.ACTION_CANCEL || e.getActionMasked()==MotionEvent.ACTION_UP;
            getParent().requestDisallowInterceptTouchEvent(!done);
            if (e.getActionMasked()!=MotionEvent.ACTION_CANCEL) {
                hsv[0]=((float)Math.toDegrees(Math.atan2(dy,dx))+360)%360;hsv[1]=Math.min(1,distance/r);hsv[2]=1;
                update(Color.HSVToColor(hsv),true);
            }
            return true;
        }
    }
}
