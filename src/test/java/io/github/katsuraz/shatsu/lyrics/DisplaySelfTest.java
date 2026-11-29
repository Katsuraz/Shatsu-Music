package io.github.katsuraz.shatsu.lyrics;
public final class DisplaySelfTest {
    public static void main(String[] args){
        var d=new LyricDisplay();
        if(!d.hud()||d.sky())throw new AssertionError("safe default");
        d.cycleMode();if(!d.sky()||d.hud())throw new AssertionError("sky");
        d.shaderActive(true);if(!d.fallback()||!d.hud()||d.sky())throw new AssertionError("shader fallback");
        d.toggleShaderFallback();if(!d.sky())throw new AssertionError("explicit sky");
        d.toggle();if(d.sky()||d.hud())throw new AssertionError("hidden");
        int color=d.color();d.cycleColor();if(color==d.color())throw new AssertionError("color");
        d.adjust(20000);if(d.offset()!=10000)throw new AssertionError("offset");
        d.reset();if(d.offset()!=0)throw new AssertionError("reset");
        d.cycleMiniArt();d.cycleLyricArt();d.cycleArtSize();d.cycleDistance();d.cycleAnchor();
        var restored=new LyricDisplay();restored.restore(d.preferences());if(restored.miniArt()!=1||restored.lyricArt()!=1||restored.artPixels()!=20||restored.skyDistance()!=16||!restored.fixedHeading())throw new AssertionError("new appearance persistence");
        System.out.println("Shatsu display self-test passed");
    }
}
