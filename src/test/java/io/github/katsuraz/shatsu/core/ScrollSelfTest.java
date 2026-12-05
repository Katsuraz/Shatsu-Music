package io.github.katsuraz.shatsu.core;
public final class ScrollSelfTest {
    public static void main(String[] args){
        var s=new ScrollList();s.wheel(-1,20,5);s.snap();if(s.visual()!=1.5||s.first()!=1)throw new AssertionError("wheel");
        s.wheel(-100,20,5);if(s.first()!=15)throw new AssertionError("end");
        s.seek(.5,20,5);if(s.visual()!=7.5||s.first()!=7)throw new AssertionError("seek");
        s.clamp(3,5);if(s.first()!=0)throw new AssertionError("resize");
        s.wheel(-.1,20,5);s.wheel(-.3,20,5);s.snap();if(Math.abs(s.visual()-.6)>1e-8||s.pixelOffset(30)!=18)throw new AssertionError("fractional wheel");
        s.reset();if(s.first()!=0)throw new AssertionError("reset");
        int compactVisible=SettingsStudio.visibleRows(8,20);s.reset();s.wheel(-1,8,compactVisible);s.snap();if(compactVisible!=1||s.first()!=1)throw new AssertionError("short settings content remains scrollable");
        s.reset();int noContent=SettingsStudio.visibleRows(0,20);s.wheel(-1,8,noContent);if(s.first()!=0)throw new AssertionError("empty settings content does not scroll");
        s.reset();int versionRows=SettingsStudio.visibleRows(17,30);s.wheel(-1,8,versionRows);s.snap();if(versionRows!=1||s.first()!=1)throw new AssertionError("partial version row remains scrollable");
        s.reset();int plainRows=SettingsStudio.visibleRows(17,17);s.wheel(-1,8,plainRows);s.snap();if(plainRows!=1||s.first()!=1)throw new AssertionError("partial plain lyric row remains scrollable");
        s.wheel(-1,20,5);s.animate(20,5,.016);
        if(s.visual()<=0||s.visual()>=s.first()||s.pixelOffset(32)<0||s.pixelOffset(32)>32)throw new AssertionError("animated scroll");
        s.seek(1,20,5);if(s.visual()!=15)throw new AssertionError("direct drag");
        s.animate(3,5,.016);if(s.visual()!=0)throw new AssertionError("clamp animation");
        s.jump(5,20,5);if(s.visual()!=5||s.rowAt(100,100,24)!=5)throw new AssertionError("jump/hit");
        s.wheel(-1,20,5);s.animate(20,5,.016);int start=s.visualFirst();int pixel=s.pixelOffset(24);if(s.rowAt(100+24-pixel,100,24)!=start+1)throw new AssertionError("moving row hit");
        s.snap();if(s.visual()!=6.5||s.first()!=6)throw new AssertionError("reduced motion");
        System.out.println("Shatsu scroll self-test passed");
    }
}
