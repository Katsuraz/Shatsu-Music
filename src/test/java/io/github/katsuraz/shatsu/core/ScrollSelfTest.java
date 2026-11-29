package io.github.katsuraz.shatsu.core;
public final class ScrollSelfTest {
    public static void main(String[] args){
        var s=new ScrollList();s.wheel(-1,20,5);if(s.first()!=3)throw new AssertionError("wheel");
        s.wheel(-100,20,5);if(s.first()!=15)throw new AssertionError("end");
        s.seek(.5,20,5);if(s.first()!=8)throw new AssertionError("seek");
        s.clamp(3,5);if(s.first()!=0)throw new AssertionError("resize");
        s.wheel(-.1,20,5);s.wheel(-.3,20,5);if(s.first()!=1)throw new AssertionError("fractional wheel");
        s.reset();if(s.first()!=0)throw new AssertionError("reset");
        s.wheel(-1,20,5);s.animate(20,5,.016);
        if(s.visual()<=0||s.visual()>=s.first()||s.pixelOffset(32)<0||s.pixelOffset(32)>32)throw new AssertionError("animated scroll");
        s.seek(1,20,5);if(s.visual()!=15)throw new AssertionError("direct drag");
        s.animate(3,5,.016);if(s.visual()!=0)throw new AssertionError("clamp animation");
        System.out.println("Shatsu scroll self-test passed");
    }
}
