package app.pace.gps;

import java.util.ArrayList;
import java.util.Locale;

// Each entry owns its inclusive upper bound. The last entry is open-ended.
final class Bands {
    static final int END=Integer.MAX_VALUE;
    private final ArrayList<Integer> ends=new ArrayList<>(), colors=new ArrayList<>();
    static Bands defaults() {
        Bands b=new Bands();
        b.add(30,0xff63f2c2);b.add(60,0xff75c9ff);b.add(90,0xffffd268);
        b.add(120,0xffff9959);b.add(END,0xffff7387);return b;
    }
    private void add(int end,int color) {ends.add(end);colors.add(color);}
    int count() {return ends.size();}
    int end(int i) {return ends.get(i);}
    int start(int i) {return i==0?0:end(i-1)+1;}
    int color(int i) {return colors.get(i);}
    void recolor(int i,int color) {colors.set(i,color | 0xff000000);}
    int find(int v) {
        int lo=0,hi=count()-1;
        while(lo<hi) {int mid=(lo+hi)>>>1; if (v<=end(mid)) hi=mid;else lo=mid+1;}
        return lo;
    }
    int at(int v,boolean light) {
        if (v<0) return light?0xff43505b:0xffdbebe9;
        return color(find(v));
    }
    int sample(int i) {
        int low=start(i);
        return end(i)==END ? (int)Math.min(END,(long)low+9) : low+(end(i)-low)/2;
    }
    String label(int i) {
        if (count()==1) return "0+";
        if (end(i)==END) return ">"+end(i-1);
        if (start(i)==end(i)) return String.valueOf(end(i));
        return (i==0?0:end(i-1))+"–"+end(i);
    }
    int insert(int v,int color) {
        int i=find(v);
        if (v<0 || end(i)==v) throw new IllegalArgumentException();
        ends.add(i,v);colors.add(i,color | 0xff000000);return i;
    }
    void move(int i,int v) {
        if (i>=count()-1 || v<start(i) || v>=end(i+1)) throw new IllegalArgumentException();
        ends.set(i,v);
    }
    void remove(int i) {
        if (count()==1) throw new IllegalArgumentException();
        ends.remove(i);colors.remove(i);ends.set(count()-1,END);
    }
    static String hex(int c) {return String.format(Locale.ROOT,"#%06X",c&0xffffff);}
    static int parse(String s) {
        String t=s.trim();if (t.startsWith("#")) t=t.substring(1);
        if (!t.matches("[a-fA-F0-9]{6}")) throw new IllegalArgumentException();
        return 0xff000000 | Integer.parseInt(t,16);
    }
    String save() {
        StringBuilder out=new StringBuilder();
        for (int i=0;i<count();i++) out.append(end(i)).append(':').append(color(i)).append(',');
        return out.toString();
    }
    static Bands load(String s) {
        if (s==null || s.isEmpty()) return defaults();
        Bands b=new Bands();
        try {
            for (String row:s.split(",")) {
                int k=row.indexOf(':');int v=Integer.parseInt(row.substring(0,k));
                if (v<0 || (b.count()>0 && v<=b.end(b.count()-1))) return defaults();
                b.add(v,Integer.parseInt(row.substring(k+1)) | 0xff000000);
            }
            if (b.count()>0 && b.end(b.count()-1)==END) return b;
        } catch (RuntimeException ignored) {}
        return defaults();
    }
}
