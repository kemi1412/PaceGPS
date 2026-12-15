package app.pace.gps;

import android.app.AlertDialog;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.*;
import android.widget.*;

import static android.view.ViewGroup.LayoutParams.*;

final class Dashboard {
    final Home h;
    final Pace a;
    final int ink=0xff152d32, muted=0xff576e72, accent=0xff006f60, mint=0xffd9f5eb;
    int selected;
    private TextView selection;
    private FrameLayout sampleArea;
    private Gauge gauge;
    private RidePanel rides;
    private Switch toggle;
    private TextView hint,skinName,photoButton,photoLabel;
    private ImageView thumb;
    private LinearLayout photoRow;
    private Bubble preview;
    private final TextView[] swatches=new TextView[6];
    Dashboard(Home h) {this.h=h;a=h.app;}
    private int dp(int n) {return a.dp(n);}
    private String t(String zh,String en) {return a.t(zh,en);}
    GradientDrawable bg(int color,int radius) {
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    LinearLayout group(boolean row) {
        LinearLayout l=new LinearLayout(h);l.setOrientation(row?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        if (row) l.setGravity(Gravity.CENTER_VERTICAL);return l;
    }
    TextView text(String s,int size,int color,boolean bold) {
        TextView v=new TextView(h);v.setText(s);v.setTextColor(color);v.setTextSize(size);
        if (bold) v.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        v.setGravity(Gravity.CENTER_VERTICAL);v.setIncludeFontPadding(false);return v;
    }
    void pad(View v,int x,int y) {v.setPadding(dp(x),dp(y),dp(x),dp(y));}
    void block(LinearLayout parent,View v,int top,int height) {
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(MATCH_PARENT,height==0?WRAP_CONTENT:dp(height));
        p.topMargin=dp(top);parent.addView(v,p);
    }
    void flex(LinearLayout p,View v) {p.addView(v,new LinearLayout.LayoutParams(0,WRAP_CONTENT,1));}
    void gap(LinearLayout p,int px) {p.addView(new Space(h),dp(px),1);}
    LinearLayout card(LinearLayout root,boolean row) {
        LinearLayout c=group(row);c.setBackground(bg(Color.WHITE,22));pad(c,17,16);block(root,c,12,0);return c;
    }
    View build() {
        ScrollView scroll=new ScrollView(h);scroll.setVerticalScrollBarEnabled(false);scroll.setFillViewport(true);
        if (Build.VERSION.SDK_INT>=30) scroll.setOnApplyWindowInsetsListener((view,in)->{
            Insets bars=in.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            view.setPadding(bars.left,bars.top,bars.right,bars.bottom);return in;
        });
        LinearLayout root=group(false);int margin=dp(Math.max(14,(h.getResources().getConfiguration().screenWidthDp-520)/2));
        root.setPadding(margin,dp(12),margin,dp(26));scroll.addView(root,MATCH_PARENT,WRAP_CONTENT);
        LinearLayout header=group(true);block(root,header,0,0);
        ImageView icon=new ImageView(h);icon.setImageResource(R.drawable.logo);header.addView(icon,dp(36),dp(36));gap(header,10);
        TextView title=text(t("轻速 GPS","Pace GPS"),22,ink,true);title.setTypeface(Typeface.DEFAULT_BOLD);flex(header,title);
        TextView lang=text(t("English","中文"),14,accent,true);lang.setBackground(bg(Color.WHITE,22));pad(lang,16,11);lang.setMinHeight(dp(44));
        lang.setOnClickListener(v->{a.prefs.edit().putBoolean("en",!a.english()).apply();if (a.service!=null) a.service.languageChanged();if(a.clock!=null)a.clock.languageChanged();h.dashboard();});header.addView(lang);
        gauge=new Gauge(h);gauge.setOnClickListener(v->{if (!a.precise() || !a.enabled() || a.failed) h.request(false);});block(root,gauge,12,208);
        rides=new RidePanel(this);rides.build(root);
        LinearLayout row=card(root,true),summary=group(false);flex(row,summary);
        String switchName=t("速度悬浮窗","Floating speed");
        block(summary,text(switchName,17,ink,true),0,0);
        hint=text("",13,muted,false);block(summary,hint,5,0);gap(row,8);
        toggle=new Switch(h);toggle.setContentDescription(switchName);toggle.setShowText(false);toggle.setMinHeight(dp(48));
        toggle.setOnClickListener(v->{toggle.setChecked(a.ball());h.toggle();});row.addView(toggle);row.setOnClickListener(v->h.toggle());
        LinearLayout style=card(root,false);
        LinearLayout heading=group(true);block(style,heading,0,0);
        flex(heading,text(t("悬浮球预览","Bubble preview"),17,ink,true));
        TextView reset=text(t("恢复默认","Reset"),13,accent,true);reset.setMinHeight(dp(36));
        reset.setOnClickListener(v->{a.prefs.edit().remove("diameter").remove("font").remove("theme").remove("color").remove("x").remove("y").apply();if (a.service!=null) a.service.reposition();h.dashboard();});heading.addView(reset);
        sampleArea=new FrameLayout(h);sampleArea.setBackground(bg(0xffeef4f3,16));
        preview=new Bubble(h);preview.preview=true;sampleArea.addView(preview,new FrameLayout.LayoutParams(1,1,Gravity.CENTER));
        sampleArea.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->resizePreview());
        block(style,sampleArea,8,188);
        sampleArea.setOnClickListener(v->step(1));
        LinearLayout ranges=group(true);block(style,ranges,10,0);
        TextView prev=text("‹",25,accent,true),next=text("›",25,accent,true);
        prev.setGravity(Gravity.CENTER);next.setGravity(Gravity.CENTER);
        prev.setContentDescription(t("上一档","Previous range"));next.setContentDescription(t("下一档","Next range"));
        prev.setOnClickListener(v->step(-1));next.setOnClickListener(v->step(1));
        ranges.addView(prev,dp(44),dp(46));selection=text("",14,Color.WHITE,true);selection.setMinHeight(dp(44));
        selection.setGravity(Gravity.CENTER);selection.setOnClickListener(v->new RangeEditor(this).show());flex(ranges,selection);
        ranges.addView(next,dp(44),dp(46));
        TextView edit=text(t("设置速度区间与颜色  ›","Edit speed ranges & colors  ›"),15,accent,true);
        edit.setGravity(Gravity.CENTER);edit.setBackground(bg(mint,14));edit.setOnClickListener(v->new RangeEditor(this).show());block(style,edit,8,48);
        int max=Screen.maxDp(h);
        slider(style,t("悬浮窗大小","Bubble size"),"diameter",28,max,Math.min(max,a.size()));
        int maxFont=Math.max(84,max/2);
        slider(style,t("数字大小","Number size"),"font",8,maxFont,Math.min(maxFont,a.font()));
        block(style,text(t("大球预览按比例缩放。主页轻点大球可临时缩小，再点恢复。","Large previews scale to fit. Tap a large overlay here to shrink or restore it."),12,muted,false),0,0);
        LinearLayout bgRow=group(true);block(style,bgRow,20,0);flex(bgRow,text(t("背景样式","Background"),16,ink,true));
        skinName=text("",14,accent,true);bgRow.addView(skinName);
        LinearLayout skins=group(true);block(style,skins,12,0);
        for (int i=0;i<6;i++) {
            final int n=i;
            TextView skin=swatches[i]=text("",19,Color.WHITE,true);skin.setGravity(Gravity.CENTER);skin.setMinHeight(dp(46));
            skin.setContentDescription(name(i));skin.setOnClickListener(v->{if (n==5) new ColorPanel(this).open(t("自定义背景","Custom background"),a.custom(),true,c->applySkin(5,c));else applySkin(n,a.custom());});
            if (i>0) gap(skins,6);flex(skins,skin);
        }
        TextView details=text(t("点最后一个色块可自定义背景颜色。","Tap the last swatch to choose a custom color."),12,muted,false);block(style,details,10,0);
        photoRow=group(true);pad(photoRow,10,8);block(style,photoRow,14,0);
        thumb=new ImageView(h);thumb.setBackground(bg(0xffd8ebe7,22));thumb.setClipToOutline(true);
        photoRow.addView(thumb,dp(44),dp(44));gap(photoRow,10);
        photoLabel=text("",14,ink,true);flex(photoRow,photoLabel);
        photoRow.setOnClickListener(v->{
            if (a.photos.current==null) h.choosePhoto();
            else applySkin(Photos.THEME,a.custom());
        });
        photoButton=text("",14,accent,true);pad(photoButton,10,8);photoButton.setMinHeight(dp(44));
        photoButton.setBackground(bg(Color.WHITE,14));photoButton.setOnClickListener(v->h.choosePhoto());photoRow.addView(photoButton);
        TextView foot=text(t("骑行统计仅保存在本机，不保存位置轨迹。","Ride stats stay on this device. Routes are not stored."),12,muted,false);
        foot.setGravity(Gravity.CENTER);block(root,foot,18,0);
        refreshPreview();return scroll;
    }
    private void slider(LinearLayout parent,String label,String key,int min,int max,int value) {
        LinearLayout row=group(true);block(parent,row,16,0);flex(row,text(label,15,ink,true));
        TextView val=text(value+" dp",14,accent,true);row.addView(val);
        SeekBar bar=new SeekBar(h);bar.setMax(max-min);bar.setProgress(value-min);bar.setContentDescription(label);block(parent,bar,0,44);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
            public void onProgressChanged(SeekBar s,int p,boolean user) {
                if (!user) return;
                a.prefs.edit().putInt(key,min+p).apply();val.setText((min+p)+" dp");
                resizePreview();preview.invalidate();
                if (a.service!=null) a.service.fullSize();
            }
        });
    }
    private String name(int id) {
        return new String[]{t("墨绿","Pine"),t("月白","Pearl"),t("深海","Ocean"),t("暮紫","Dusk"),t("半透","Glass"),t("自定义","Custom"),t("图片","Photo")}[id];
    }
    private void applySkin(int id,int color) {a.prefs.edit().putInt("theme",id).putInt("color",color).apply();refreshPreview();}
    void refreshPreview() {
        boolean hasImage=a.photos.current!=null;
        boolean chosen=a.theme()==Photos.THEME;
        if (hasImage) thumb.setImageBitmap(a.photos.current);
        else thumb.setImageResource(android.R.drawable.ic_menu_gallery);
        photoLabel.setText(chosen?t("图片背景  ✓","Photo  ✓"):hasImage?t("使用这张图","Use photo"):t("自定义图片","Photo background"));
        photoButton.setText(a.photos.busy?t("处理中…","Loading…"):hasImage?t("更换","Change"):t("选择图片","Choose"));
        photoButton.setEnabled(!a.photos.busy);photoRow.setEnabled(!a.photos.busy);
        photoRow.setBackground(bg(chosen?mint:0xffeef4f3,16));
        selected=Math.min(selected,a.bands.count()-1);
        preview.show(a.bands.sample(selected));skinName.setText(name(a.theme()));
        if (a.service!=null) a.service.sync();
        int color=a.bands.color(selected);
        GradientDrawable chip=bg(color,12);chip.setStroke(1,0x40000000);selection.setBackground(chip);
        selection.setTextColor(Color.luminance(color)>.18?Color.BLACK:Color.WHITE);
        selection.setText(a.bands.label(selected)+" km/h   ·   "+(selected+1)+"/"+a.bands.count());
        for (int i=0;i<6;i++) {
            int[] colors=Bubble.skin(i,a.custom());
            GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,colors);d.setCornerRadius(dp(13));
            boolean active=i==a.theme();d.setStroke(active?dp(2):dp(1),active?0xff009881:0x22254849);
            swatches[i].setBackground(d);swatches[i].setSelected(active);
            swatches[i].setTextColor(Color.luminance(colors[1])>.28f?ink:Color.WHITE);
            swatches[i].setText(active?"✓":i==5?"+":"");
        }
    }
    private void step(int delta) {
        selected=Math.floorMod(selected+delta,a.bands.count());refreshPreview();
    }
    void editing(AlertDialog dialog) {
        h.editing=true;syncWindows();
        dialog.setOnDismissListener(x->{h.editing=false;syncWindows();});
    }
    void syncWindows() {
        if (a.service!=null) a.service.sync();
        if (a.clock!=null) a.clock.sync();
    }
    private void resizePreview() {
        int size=Math.min(dp(a.size()),Math.min(sampleArea.getWidth(),sampleArea.getHeight())-dp(8));
        if (size<1) return;
        ViewGroup.LayoutParams lp=preview.getLayoutParams();
        if (lp.width!=size) {lp.width=lp.height=size;preview.setLayoutParams(lp);}
    }
    void render() {
        boolean on=a.ball();toggle.setChecked(on);rides.render();
        hint.setText(on?t("双击速度球展开或隐藏骑行时间和里程。","Double-tap the bubble for time and distance."):
                t("在主页和其他应用上显示 GPS 速度","Show speed here and over other apps"));
        String status=!a.precise()?t("点击授权精确位置，开始测速  ›","Tap to allow precise location  ›"):
                !a.enabled()?t("点击开启系统定位  ›","Tap to turn on location  ›"):
                a.failed?t("GPS 不可用，点击重试  ›","GPS unavailable · Tap to retry  ›"):
                a.speed<0?t("正在搜索 GPS 信号","Searching for GPS"):t("GPS 已连接","GPS connected");
        gauge.bind(status,a.speed);
    }
}
