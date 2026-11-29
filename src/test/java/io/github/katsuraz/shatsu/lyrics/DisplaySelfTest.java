package io.github.katsuraz.shatsu.lyrics;
public final class DisplaySelfTest {
    public static void main(String[] args){
        var d=new LyricDisplay();if(!d.hud()||d.sky())throw new AssertionError("safe default");
        d.toggleSpatial();if(!d.sky()||!d.hud())throw new AssertionError("both displays");
        d.shaderActive(true);if(!d.fallback()||!d.hud()||d.sky())throw new AssertionError("independent fallback");
        d.toggleShaderFallback();if(!d.sky()||!d.hud())throw new AssertionError("explicit sky");
        d.toggle();if(!d.sky()||d.hud())throw new AssertionError("HUD toggle must not hide spatial");
        d.toggleSpatial();if(d.sky()||d.hud())throw new AssertionError("independent toggles");
        d.toggle();d.toggleSpatial();d.spatial().cycle(1);d.spatial().cycle(8);d.cycleHudHeader();d.cycleMiniArt();d.cycleLyricArt();d.cycleArtSize();
        var restored=new LyricDisplay();restored.restore(d.preferences());
        if(!restored.hud()||!restored.spatial().enabled()||restored.spatial().distance()!=42||restored.hudHeader()!=1||restored.lyricArt()!=1||restored.artPixels()!=20)throw new AssertionError("appearance persistence");
        var old=new LyricDisplay();old.restore(new LyricDisplay.Preferences(true,LyricDisplay.Mode.SKY,0,0,1,1,true));
        if(!old.hud()||!old.spatial().enabled())throw new AssertionError("legacy sky migration");
        System.out.println("Shatsu display self-test passed");
    }
}
