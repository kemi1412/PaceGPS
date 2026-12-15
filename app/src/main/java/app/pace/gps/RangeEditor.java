package app.pace.gps;

import android.app.AlertDialog;
import android.graphics.Color;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import static android.view.ViewGroup.LayoutParams.*;

final class RangeEditor extends BaseAdapter {
    private final Dashboard d;
    private final Home h;
    private final Pace a;
    private ListView list;
    private TextView title;
    RangeEditor(Dashboard dash) {d=dash;h=d.h;a=d.a;}
    private String t(String zh,String en) {return a.t(zh,en);}
    private TextView action(String s,Runnable callback) {
        TextView v=d.text(s,14,d.accent,true);v.setGravity(Gravity.CENTER);v.setMinHeight(a.dp(44));
        v.setBackground(d.bg(d.mint,12));v.setOnClickListener(x->callback.run());return v;
    }
    void show() {
        LinearLayout panel=d.group(false);d.pad(panel,16,12);
        title=d.text("",18,d.ink,true);d.block(panel,title,6,0);
        d.block(panel,d.text(t("点击区间改上限，点击色块调色。分界值归前一档。","Tap a range to edit its upper limit or a swatch to change color. Limits are inclusive."),13,d.muted,false),8,0);
        list=new ListView(h);list.setAdapter(this);list.setMinimumHeight(a.dp(58));
        panel.addView(list,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
        LinearLayout tools=d.group(true);d.block(panel,tools,6,0);
        d.flex(tools,action(t("＋ 添加区间","+ Add"),()->boundary(-1)));d.gap(tools,8);
        d.flex(tools,action(t("恢复五档","Defaults"),()->confirm(t("恢复默认五档和颜色？","Restore default ranges and colors?"),()->{a.bands=Bands.defaults();save(0);} )));
        AlertDialog dialog=new AlertDialog.Builder(h).setView(panel).setPositiveButton(t("完成","Done"),null).create();
        d.editing(dialog);dialog.show();
        dialog.getWindow().setLayout(MATCH_PARENT,(int)(Screen.usable(h.getWindowManager()).y*.94f));
        updateTitle();list.setSelection(d.selected);
    }
    private void updateTitle() {title.setText(t("速度区间","Speed ranges")+"  ·  "+getCount()+"   km/h");}
    private void confirm(String msg,Runnable yes) {
        new AlertDialog.Builder(h).setMessage(msg).setNegativeButton(t("取消","Cancel"),null)
            .setPositiveButton(t("确定","OK"),(dialog,w)->yes.run()).show();
    }
    private void save(int index) {
        a.prefs.edit().putString("bands",a.bands.save()).apply();
        d.selected=Math.min(index,getCount()-1);d.refreshPreview();h.render();
        updateTitle();notifyDataSetChanged();list.smoothScrollToPosition(d.selected);
    }
    private void boundary(int i) {
        Bands b=a.bands;
        if (i==getCount()-1) {boundary(-1);return;}
        boolean add=i<0;
        LinearLayout box=d.group(false);d.pad(box,22,8);
        String help=add?t("输入新上限，所在区间会自动分成两档。","Enter a new upper limit to split the matching range."):
            t("允许的上限范围 ","Allowed limits ")+b.start(i)+" – "+(b.end(i+1)==Bands.END?"∞":b.end(i+1)-1);
        d.block(box,d.text(help,14,d.muted,false),0,0);
        EditText e=new EditText(h);e.setInputType(InputType.TYPE_CLASS_NUMBER);e.setHint("km/h");e.setSingleLine(true);
        if (!add) {e.setText(Integer.toString(b.end(i)));e.selectAll();}
        d.block(box,e,8,0);
        AlertDialog dialog=new AlertDialog.Builder(h).setTitle(add?t("新增分界值","New limit"):t("修改区间上限","Edit upper limit"))
            .setView(box).setNegativeButton(t("取消","Cancel"),null).setPositiveButton(t("保存","Save"),null).create();
        dialog.show();dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            try {
                int value=Integer.parseInt(e.getText().toString());
                int index=i;
                if (add) {
                    int old=b.color(b.find(value));
                    float[] hsv=new float[3];Color.colorToHSV(old,hsv);
                    hsv[0]=(hsv[0]+137)%360;hsv[1]=Math.max(.55f,hsv[1]);hsv[2]=Math.max(.8f,hsv[2]);
                    index=b.insert(value,Color.HSVToColor(hsv));
                } else b.move(i,value);
                dialog.dismiss();save(index);
            } catch(IllegalArgumentException ex) {e.setError(t("请填写有效且不重复的整数分界值。","Enter a valid, unique whole number."));}
        });
    }
    public int getCount() {return a.bands.count();}
    public Object getItem(int i) {return a.bands.end(i);}
    public long getItemId(int i) {return i;}
    public View getView(int i,View reuse,ViewGroup parent) {
        LinearLayout row=(LinearLayout)reuse;
        if (row==null) {
            row=d.group(true);d.pad(row,0,6);
            TextView range=d.text("",15,d.ink,true);range.setMinHeight(a.dp(46));d.flex(row,range);
            TextView color=d.text("",13,Color.WHITE,true);color.setGravity(Gravity.CENTER);row.addView(color,a.dp(92),a.dp(42));
            TextView remove=d.text("×",23,d.muted,false);remove.setGravity(Gravity.CENTER);row.addView(remove,a.dp(42),a.dp(46));
        }
        TextView range=(TextView)row.getChildAt(0),chip=(TextView)row.getChildAt(1),remove=(TextView)row.getChildAt(2);
        String label=a.bands.label(i);int color=a.bands.color(i);
        range.setText(label+"  ›");range.setOnClickListener(v->boundary(i));
        chip.setText(Bands.hex(color));chip.setTextColor(Color.luminance(color)>.18f?Color.BLACK:Color.WHITE);
        android.graphics.drawable.GradientDrawable bg=d.bg(color,12);bg.setStroke(1,0x40000000);chip.setBackground(bg);
        chip.setOnClickListener(v->new ColorPanel(d).open(label+" km/h",color,false,c->{a.bands.recolor(i,c);save(i);}));
        remove.setVisibility(getCount()==1?View.INVISIBLE:View.VISIBLE);
        remove.setContentDescription(t("删除区间 ","Remove range ")+label);
        remove.setOnClickListener(v->confirm(t("将此区间合并到相邻区间？","Merge this range into its neighbor?")+"  "+label,()->{a.bands.remove(i);save(i);}));
        return row;
    }
}
