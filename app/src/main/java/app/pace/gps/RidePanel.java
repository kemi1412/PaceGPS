package app.pace.gps;

import android.app.AlertDialog;
import android.database.Cursor;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;

final class RidePanel {
    final Dashboard d;
    final Home h;
    final Pace a;
    private TextView timer,distance,state,action;
    private Switch clock,auto;
    RidePanel(Dashboard dash) {d=dash;h=d.h;a=d.a;}
    private String t(String zh,String en) {return a.t(zh,en);}
    private TextView button(String s,Runnable click) {
        TextView v=d.text(s,14,d.accent,true);v.setGravity(Gravity.CENTER);v.setMinHeight(a.dp(44));d.pad(v,10,4);
        v.setBackground(d.bg(d.mint,14));v.setOnClickListener(x->click.run());return v;
    }
    void build(LinearLayout root) {
        LinearLayout card=d.card(root,false),header=d.group(true);d.block(card,header,0,0);
        d.flex(header,d.text(t("骑行记录","Ride tracker"),18,d.ink,true));
        header.addView(button(t("历史记录  ›","History  ›"),()->new History().show()));
        LinearLayout stats=d.group(true);stats.setBackground(d.bg(0xffeef6f3,16));d.pad(stats,10,13);d.block(card,stats,10,0);
        distance=d.text("",19,d.ink,true);timer=d.text("",19,d.accent,true);
        for (TextView v:new TextView[]{distance,timer}) {
            v.setGravity(Gravity.CENTER);v.setSingleLine();v.setAutoSizeTextTypeUniformWithConfiguration(10,21,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            stats.addView(v,new LinearLayout.LayoutParams(0,a.dp(30),1));
        }
        state=d.text("",13,d.muted,false);state.setGravity(Gravity.CENTER);d.block(card,state,8,0);
        LinearLayout controls=d.group(true);d.block(card,controls,10,0);
        auto=new Switch(h);auto.setText(t("零速自动暂停","Auto-pause at zero"));auto.setTextColor(d.ink);auto.setSwitchPadding(a.dp(10));auto.setChecked(a.autoPause());auto.setMinHeight(a.dp(46));
        d.block(card,auto,6,0);
        auto.setOnCheckedChangeListener((v,on)->{a.prefs.edit().putBoolean("autoPause",on).apply();a.refresh();});
        action=button("",()->{
            if (a.ride==null) h.startRide();
            else if (a.service!=null) {
                Ride.Stats r=a.service.finishRide();
                if (r!=null) summary(r,true);
            }
        });
        action.setTextColor(Color.WHITE);d.flex(controls,action);
        LinearLayout clockRow=d.card(root,true);LinearLayout title=d.group(false);d.flex(clockRow,title);
        String label=t("时钟悬浮窗","Floating clock");d.block(title,d.text(label,16,d.ink,true),0,0);
        d.block(title,d.text(t("时、分、秒 · 可单独拖动","HH:mm:ss · Drag to move"),13,d.muted,false),4,0);
        clock=new Switch(h);clock.setContentDescription(label);clock.setMinHeight(a.dp(46));clockRow.addView(clock);
        clock.setOnClickListener(v->{clock.setChecked(a.clock!=null);h.toggleClock();});clockRow.setOnClickListener(v->h.toggleClock());
    }
    void render() {
        clock.setChecked(a.clock!=null);
        boolean active=a.ride!=null;
        long now=SystemClock.elapsedRealtime();
        Ride.Stats r=active?a.ride.stats(now):null;
        timer.setText(active?r.timer(a.autoPause()):"00:00:00");distance.setText(active?r.distance():"0.000 km");
        action.setText(active?t("结束并保存","Finish & save"):t("开始骑行","Start ride"));
        action.setBackground(d.bg(active?0xffb23e44:d.accent,14));
        String status=!active?t("开启记录后可切换到其他应用","Recording continues in the background"):
            !a.autoPause()?t("记录中 · 总时间","Recording · Elapsed time"):
            a.speed<0?t("等待 GPS · 移动计时暂停","Waiting for GPS · Timer paused"):
            !a.ride.inMotion(now)?t("计时暂停 · 记录仍在继续","Timer paused · Still recording"):t("骑行中 · 移动时间","Riding · Moving time");
        state.setText(status);
    }
    private String date(long wall) {return new SimpleDateFormat("yyyy-MM-dd  HH:mm:ss",Locale.US).format(new Date(wall));}
    private void summary(Ride.Stats r,boolean fresh) {
        ScrollView scroll=new ScrollView(h);LinearLayout panel=d.group(false);d.pad(panel,19,8);scroll.addView(panel,MATCH_PARENT,WRAP_CONTENT);
        d.block(panel,d.text(date(r.wall),14,d.muted,false),0,0);
        if (r.interrupted) d.block(panel,d.text(t("记录意外中断，已保留上次保存的数据。","Interrupted ride. Last saved progress shown."),13,0xffa15323,false),8,0);
        String[] names={t("骑行里程","Distance"),t("实际骑行时间","Moving time"),t("总骑行时间","Elapsed time"),t("均速（不含停车）","Moving average"),t("均速（含停车）","Overall average"),t("最高速度","Top speed")};
        String[] values={r.distance(),Ride.time(r.moving),Ride.time(r.total),Ride.speed(r.average(true)),Ride.speed(r.average(false)),Ride.speed(r.peak)};
        for (int i=0;i<6;i++) {
            LinearLayout row=d.group(true);d.pad(row,8,12);if (i%2==0) row.setBackground(d.bg(0xfff0f7f4,12));
            d.flex(row,d.text(names[i],14,d.muted,false));d.gap(row,5);row.addView(d.text(values[i],16,d.ink,true));d.block(panel,row,i==0?12:2,0);
        }
        AlertDialog dialog=new AlertDialog.Builder(h).setTitle(fresh?t("骑行已保存","Ride saved"):t("骑行详情","Ride details")).setView(scroll).setPositiveButton(t("完成","Done"),null).create();
        if (fresh) d.editing(dialog);dialog.show();
    }
    private final class History extends BaseAdapter {
        Cursor cursor;
        long through;
        final HashSet<Long> exceptions=new HashSet<>();
        boolean all;
        TextView header,select,remove,empty;
        private int selected() {return all?getCount()-exceptions.size():exceptions.size();}
        private void reload() {
            if (cursor!=null) cursor.close();cursor=a.store.history();through=cursor.moveToFirst()?cursor.getLong(0):0;
            all=false;exceptions.clear();update();
        }
        private void update() {
            header.setText(t("历史记录","Ride history")+"  ·  "+getCount());
            select.setText(getCount()>0 && selected()==getCount()?t("取消全选","Clear"):t("全选","Select all"));
            remove.setText(t("删除","Delete")+" ("+selected()+")");remove.setEnabled(selected()>0);remove.setAlpha(selected()>0?1f:.5f);
            empty.setVisibility(getCount()==0?View.VISIBLE:View.GONE);notifyDataSetChanged();
        }
        void show() {
            LinearLayout panel=d.group(false);d.pad(panel,16,12);
            header=d.text("",18,d.ink,true);d.block(panel,header,6,0);
            d.block(panel,d.text(t("点击查看详情，勾选要删除的记录。","Tap for details. Check rides to delete."),13,d.muted,false),6,0);
            empty=d.text(t("还没有已结束的骑行","No completed rides yet"),15,d.muted,false);empty.setGravity(Gravity.CENTER);d.block(panel,empty,18,0);
            ListView list=new ListView(h);list.setMinimumHeight(a.dp(60));panel.addView(list,new LinearLayout.LayoutParams(MATCH_PARENT,0,1));
            LinearLayout buttons=d.group(true);d.block(panel,buttons,10,0);
            select=button("",()->{all=selected()!=getCount();exceptions.clear();update();});
            remove=button("",this::confirm);remove.setBackground(d.bg(0xffffe7e8,14));remove.setTextColor(0xffae343e);
            d.flex(buttons,select);d.gap(buttons,10);d.flex(buttons,remove);
            reload();list.setAdapter(this);
            AlertDialog dialog=new AlertDialog.Builder(h).setView(panel).setPositiveButton(t("完成","Done"),null).create();
            d.editing(dialog);dialog.setOnDismissListener(v->{cursor.close();h.editing=false;d.syncWindows();});dialog.show();
            dialog.getWindow().setLayout(MATCH_PARENT,(int)(Screen.usable(h.getWindowManager()).y*.93f));
        }
        private void confirm() {
            int n=selected();if(n<=0) return;
            new AlertDialog.Builder(h).setTitle(t("删除 "+n+" 条记录？","Delete "+n+" rides?"))
                .setMessage(t("删除后无法恢复。","This cannot be undone."))
                .setNegativeButton(t("取消","Cancel"),null).setPositiveButton(t("删除","Delete"),(dlg,w)->{
                    try {a.store.delete(exceptions,all,through);reload();}
                    catch (android.database.SQLException e) {a.toast("操作失败，记录未能删除。","Could not delete rides.");}
                }).show();
        }
        public int getCount() {return cursor==null || cursor.isClosed()?0:cursor.getCount();}
        public Ride.Stats getItem(int pos) {cursor.moveToPosition(pos);return RideStore.read(cursor);}
        public long getItemId(int pos) {return getItem(pos).id;}
        public View getView(int pos,View reuse,ViewGroup parent) {
            LinearLayout row=(LinearLayout)reuse;
            if(row==null) {
                row=d.group(true);d.pad(row,0,9);LinearLayout content=d.group(false);d.flex(row,content);
                d.block(content,d.text("",13,d.muted,false),0,0);d.block(content,d.text("",15,d.ink,true),6,0);
                row.addView(new CheckBox(h),a.dp(46),a.dp(50));
            }
            Ride.Stats r=getItem(pos);LinearLayout content=(LinearLayout)row.getChildAt(0);
            ((TextView)content.getChildAt(0)).setText(date(r.wall)+(r.interrupted?t(" · 中断"," · Interrupted"):""));
            ((TextView)content.getChildAt(1)).setText(r.distance()+"   ·   "+Ride.time(r.moving)+"   ›");
            content.setOnClickListener(v->summary(r,false));
            CheckBox check=(CheckBox)row.getChildAt(1);check.setChecked(all!=exceptions.contains(r.id));check.setContentDescription(date(r.wall));
            check.setOnClickListener(v->{if(!exceptions.add(r.id)) exceptions.remove(r.id);update();});
            row.setOnLongClickListener(v->{check.performClick();return true;});return row;
        }
    }
}
