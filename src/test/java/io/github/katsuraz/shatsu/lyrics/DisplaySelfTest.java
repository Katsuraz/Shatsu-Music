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
        var scene=SpatialDesign.scene("one two three four",7,0,java.util.List.of("previous"),java.util.List.of("next"),2,0,0,12);
        if(scene.size()!=6||scene.get(0).prefix()!=3||scene.get(1).prefix()!=3)throw new AssertionError("scene context and karaoke");
        double a0=SpatialDesign.scenePoint(2,scene.get(0),0,42,360,1).angle(),a2=SpatialDesign.scenePoint(2,scene.get(2),0,42,360,1).angle();
        if(Math.abs(Math.abs(a2-a0)-Math.PI)>.001)throw new AssertionError("full circle opposite side");
        if(!SpatialDesign.immersive(2)||SpatialDesign.immersive(0))throw new AssertionError("heading mode");
        sp.cycle(30);sp.cycle(31);var copy=new SpatialSettings();copy.restore(sp.preferences());if(copy.coverage()!=240||copy.sceneContext()!=1)throw new AssertionError("scene settings");
        for(int i=0;i<LyricDisplay.themeCount();i++){d.applyDisplayPreset(i);var round=new LyricDisplay();round.restore(d.preferences());if(!round.themeName().equals(d.themeName())||round.themeBackground()!=d.themeBackground())throw new AssertionError("display preset");}
        d.applyDisplayPreset(29);d.cycleAccent();d.cycleBackground();d.editColor(false,1,1);d.editColor(true,2,1);d.cycleDensity();d.cycleArtworkVisibility();d.cyclePanelOpacity();var custom=new LyricDisplay();custom.restore(d.preferences());if(!custom.preferences().equals(d.preferences())||custom.themeAccent(0)!=d.themeAccent(0)||custom.themeBackground()!=d.themeBackground())throw new AssertionError("custom theme roundtrip");
        d.toggleLibraryPanel();d.togglePlayingPanel();var panels=new LyricDisplay();panels.restore(d.preferences());if(!panels.libraryCollapsed()||!panels.playingCollapsed())throw new AssertionError("panel preferences");panels.applyDisplayPreset(1);if(!panels.libraryCollapsed()||!panels.playingCollapsed())throw new AssertionError("theme should preserve layout");
        d.setColorChannel(false,0,247);d.setColorChannel(true,2,11);d.selectFont(2);var studio=new LyricDisplay();studio.restore(d.preferences());if(studio.colorChannel(false,0)!=247||studio.colorChannel(true,2)!=11||studio.fontChoice()!=2)throw new AssertionError("studio precise color and font");var atm=d.atmosphere();atm.toggleStartup();atm.toggleWorldOnly();atm.transparency(73);atm.gloss(45);atm.textColor(0xff9600ff);atm.gradientEnd(0xffaebaf8);atm.toggleGradient();d.selectFont(15);var ar=new LyricDisplay();ar.restore(d.preferences());if(!ar.atmosphere().preferences().equals(atm.preferences())||ar.fontChoice()!=15)throw new AssertionError("atmosphere persistence");if(Atmosphere.hsv(0,1,1)!=0xffff0000||Atmosphere.contrast(0xff111111,0xff111111)!=0xfff8f5fc)throw new AssertionError("color math");var studio51=d.lyricStudio();studio51.cycleFestival();studio51.cycleLayout();studio51.cycleHighlight();studio51.decorOpacity(37);studio51.spacing(22);studio51.color(3,0xff112233,0xffabcdef);studio51.cycleFont();var copy51=new LyricDisplay();copy51.restore(d.preferences());if(!studio51.preferences().equals(copy51.lyricStudio().preferences())||copy51.lyricStudio().color(3,0)!=0xff112233)throw new AssertionError("lyric studio persistence");if(LyricStudio.calendar(java.time.LocalDate.of(2026,12,25))!=2||LyricStudio.calendar(java.time.LocalDate.of(2026,10,31))!=5||LyricStudio.calendar(java.time.LocalDate.of(2027,1,1))!=7)throw new AssertionError("festival calendar");System.out.println("Shatsu display self-test passed");
    }
}
