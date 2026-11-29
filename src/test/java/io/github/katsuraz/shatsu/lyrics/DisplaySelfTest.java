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
        var sp=restored.spatial();for(int i=0;i<SpatialDesign.PRESETS.length;i++){sp.selectPreset(i);var copy=new SpatialSettings();copy.restore(sp.preferences());if(!copy.preferences().equals(sp.preferences()))throw new AssertionError("preset persistence");}
        for(int i=0;i<SpatialDesign.PLACEMENTS.length;i++){var point=SpatialDesign.point(i,2,5,1,42);if(!Double.isFinite(point.angle())||point.distance()<=0)throw new AssertionError("placement");}
        if(SpatialDesign.words("one two three four",3).size()!=3||SpatialDesign.ease(0,0)!=0||SpatialDesign.ease(1,3)!=1)throw new AssertionError("design math");
        System.out.println("Shatsu display self-test passed");
    }
}
