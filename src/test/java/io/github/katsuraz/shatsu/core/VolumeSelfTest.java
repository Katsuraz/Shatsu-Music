package io.github.katsuraz.shatsu.core;
public final class VolumeSelfTest {
    public static void main(String[] args){
        var slider=new VolumeSlider();
        if(VolumeSlider.percent(80,20,60)!=100||VolumeSlider.percent(0,20,60)!=0||VolumeSlider.percent(40,20,60)!=50)throw new AssertionError("clamp");
        slider.animate(20,false,.016);slider.begin(1,80);slider.animate(20,true,.016);
        if(slider.display()<=20||slider.display()>=80||slider.shown(20)!=80)throw new AssertionError("smooth preview");
        slider.drag(0);slider.release();if(slider.dragging()||slider.shown(20)!=0)throw new AssertionError("release");
        slider.cancel();if(slider.previewing()||slider.shown(20)!=20)throw new AssertionError("cancel");
        System.out.println("Shatsu volume self-test passed");
    }
}
