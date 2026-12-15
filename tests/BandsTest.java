package app.pace.gps;

public final class BandsTest {
    static void invalid(Runnable r) {
        try {r.run();throw new AssertionError("Input should fail");}catch (IllegalArgumentException expected) {}
    }
    public static void main(String[] args) {
        Bands b=Bands.defaults();
        String[] expected={"0–30","30–60","60–90","90–120",">120"};
        for(int i=0;i<b.count();i++) assert b.label(i).equals(expected[i]);
        assert Bands.parse("#abC123")==0xffabc123 && Bands.parse(" 0012fe ")==0xff0012fe;
        for (String s:new String[]{"#abc","#zz5500","-99999","0x112233","","#FFFFFFFF"}) invalid(()->Bands.parse(s));
        invalid(()->b.insert(30,0));invalid(()->b.insert(-1,0));invalid(()->b.move(1,30));invalid(()->b.move(1,90));
        int i=b.insert(45,0xffabcdef);assert i==1 && b.at(45,true)==0xffabcdef && b.at(46,false)==0xff75c9ff;
        b.move(i,48);b.recolor(i,0xff002244);assert b.find(48)==1 && b.find(49)==2;
        assert Bands.load(b.save()).at(47,true)==0xff002244;
        b.remove(i);assert b.save().equals(Bands.defaults().save());
        for(int k=4;k>0;k--) b.remove(k);
        assert b.count()==1 && b.find(Integer.MAX_VALUE)==0;
        invalid(()->b.remove(0));
        for(int k=0;k<10000;k++) b.insert(k,0xff000000|k);
        Bands loaded=Bands.load(b.save());assert loaded.count()==10001;
        for (int k=0;k<10000;k++) {
            assert loaded.find(k)==k && loaded.at(k,true)==(0xff000000|k);
            assert loaded.find(loaded.sample(k))==k;
            assert Bands.parse(Bands.hex(loaded.color(k)))==loaded.color(k);
        }
        assert loaded.find(10000)==10000;
        assert Bands.load("broken").count()==5;
        System.out.println("10,001 ranges, boundaries, edits, persistence, hex round trips and validation passed");
    }
}
