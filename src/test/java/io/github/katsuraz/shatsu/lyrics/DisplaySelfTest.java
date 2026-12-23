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
        d.setColorChannel(false,0,247);d.setColorChannel(true,2,11);d.selectFont(2);var studio=new LyricDisplay();studio.restore(d.preferences());if(studio.colorChannel(false,0)!=247||studio.colorChannel(true,2)!=11||studio.fontChoice()!=2)throw new AssertionError("studio precise color and font");var atm=d.atmosphere();atm.toggleStartup();atm.toggleWorldOnly();atm.transparency(73);atm.gloss(45);atm.textColor(0xff9600ff);atm.gradientEnd(0xffaebaf8);atm.toggleGradient();d.selectFont(15);var ar=new LyricDisplay();ar.restore(d.preferences());if(!ar.atmosphere().preferences().equals(atm.preferences())||ar.fontChoice()!=15)throw new AssertionError("atmosphere persistence");if(Atmosphere.hsv(0,1,1)!=0xffff0000||Atmosphere.contrast(0xff111111,0xff111111)!=0xfff8f5fc)throw new AssertionError("color math");var studio51=d.lyricStudio();studio51.cycleFestival();studio51.cycleLayout();studio51.cycleHighlight();studio51.decorOpacity(37);studio51.spacing(22);studio51.color(3,0xff112233,0xffabcdef);studio51.cycleFont();var copy51=new LyricDisplay();copy51.restore(d.preferences());if(!studio51.preferences().equals(copy51.lyricStudio().preferences())||copy51.lyricStudio().color(3,0)!=0xff112233)throw new AssertionError("lyric studio persistence");if(LyricStudio.calendar(java.time.LocalDate.of(2026,12,25))!=2||LyricStudio.calendar(java.time.LocalDate.of(2026,10,31))!=5||LyricStudio.calendar(java.time.LocalDate.of(2027,1,1))!=7)throw new AssertionError("festival calendar");var box52=d.lyricsBox();box52.toggle();box52.rows(7);box52.opacity(43);box52.width(220);box52.scale(125);box52.place(999,999,640,360);var bounds52=box52.bounds(320,180);if(bounds52.x()+bounds52.width()>314||bounds52.y()+bounds52.height()>174)throw new AssertionError("HUD clamping");var restored52=new LyricDisplay();restored52.restore(d.preferences());if(!restored52.lyricsBox().preferences().equals(box52.preferences()))throw new AssertionError("HUD settings roundtrip");if(Math.abs(LyricsFit.scale(1.5f,200,100)-.5f)>.001f||LyricsFit.scale(1f,20,200)!=1f||LyricsFit.contrast(LyricsFit.readable(0xff45414c,0xff201d29,3),0xff201d29)<3)throw new AssertionError("adaptive HUD text");var budget54=new VisualBudget();for(int i=0;i<150;i++)budget54.sample(.05,true);if(!budget54.reduced())throw new AssertionError("visual budget downshift");for(int i=0;i<500;i++)budget54.sample(.016,true);if(budget54.reduced())throw new AssertionError("visual budget recovery");d.extras().placeMini(999,999,640,360,158,38);var mini54=new LyricDisplay();mini54.restore(d.preferences());if(!mini54.extras().customMini()||mini54.miniX(320,158)!=158||mini54.miniY(180,38)!=138)throw new AssertionError("mini position");d.extras().setMiniWidth(240);var wide=new LyricDisplay();wide.restore(d.preferences());if(wide.miniBounds(640,360).width()!=240||!wide.extras().customMiniWidth()||wide.miniBounds(120,90).width()>112)throw new AssertionError("custom mini width persistence and clamp");wide.cycleMiniSize();if(wide.extras().customMiniWidth())throw new AssertionError("preset clears custom width");
        var a=io.github.katsuraz.shatsu.core.HudPlacement.snap(103,80,400,6,true,100,80);if(a.start()!=100||a.guide()==null||a.guide()!=100)throw new AssertionError("peer edge snap");
        var off=io.github.katsuraz.shatsu.core.HudPlacement.snap(103,80,400,6,false,100,80);if(off.start()!=103||off.guide()!=null)throw new AssertionError("snap disabled");
        var clamp=io.github.katsuraz.shatsu.core.HudPlacement.snap(900,80,400,6,true,100,80);if(clamp.start()!=314||clamp.guide()!=null)throw new AssertionError("screen clamping");
        if(io.github.katsuraz.shatsu.core.HudPlacement.resizeWidth(150,500,200,400,6,100,420)!=194)throw new AssertionError("anchored resize");
        var fallback=new LyricsBoxSettings();if(fallback.fallback()!=0)throw new AssertionError("default music animation");fallback.fallback(2);var fallbackCopy=new LyricsBoxSettings();fallbackCopy.restore(fallback.preferences());if(fallbackCopy.fallback()!=2||!fallbackCopy.fallbackName().equals("CD"))throw new AssertionError("HUD fallback persistence");fallbackCopy.fallback(99);if(fallbackCopy.fallback()!=3)throw new AssertionError("fallback clamp");
        if(!LyricsBoxSettings.missingLyrics(LyricsService.State.NOT_FOUND)||!LyricsBoxSettings.missingLyrics(LyricsService.State.ERROR)||!LyricsBoxSettings.missingLyrics(LyricsService.State.PLAIN)||LyricsBoxSettings.missingLyrics(LyricsService.State.LOADING)||LyricsBoxSettings.missingLyrics(LyricsService.State.SYNCED))throw new AssertionError("fallback only for missing timed lyrics");
        // The live Lyrics Box and mini-player share semantic album roles.
        var paletteOne=new io.github.katsuraz.shatsu.artwork.AlbumPalette(
            0xff20202a,0xff303040,0xffcc66aa,0xff3366cc,0xfff6effb,
            0xff55ddaa,0xffffcc44,55,30,15);
        var rolesDisplay=new LyricDisplay();
        rolesDisplay.menuLook().update(rolesDisplay,"cover-one",paletteOne,paletteOne.accent(),1_000_000_000L,true);
        int bodyRole=rolesDisplay.menuLook().lyric(rolesDisplay,0,100)&0xffffff;
        int highlightRole=rolesDisplay.menuLook().lyric(rolesDisplay,3,100)&0xffffff;
        int progressRole=rolesDisplay.menuLook().lyric(rolesDisplay,6,100)&0xffffff;
        if(bodyRole!=(paletteOne.lyric()&0xffffff)||highlightRole!=(paletteOne.highlight()&0xffffff)||progressRole!=(paletteOne.progress()&0xffffff))throw new AssertionError("shared album semantic roles");
        var hudLook=new HudAppearance();hudLook.colorMode(1);
        hudLook.updateAlbum(rolesDisplay,"cover-one",paletteOne,paletteOne.accent(),1_000_000_000L);
        if((hudLook.lyric(rolesDisplay,0,100)&0xffffff)!=bodyRole||(hudLook.lyric(rolesDisplay,3,100)&0xffffff)!=highlightRole||(hudLook.lyric(rolesDisplay,6,100)&0xffffff)!=progressRole)throw new AssertionError("HUD follows shared body, karaoke and progress roles");
        var paletteTwo=new io.github.katsuraz.shatsu.artwork.AlbumPalette(
            0xff20202a,0xff303040,0xff6699dd,0xffcc8844,0xffaaccff,
            0xffff8866,0xff66ddff,45,35,20);
        rolesDisplay.menuLook().update(rolesDisplay,"cover-two",paletteTwo,paletteTwo.accent(),1_050_000_000L,true);
        int transitioning=rolesDisplay.menuLook().lyric(rolesDisplay,0,100)&0xffffff;
        if(transitioning==bodyRole||transitioning==(paletteTwo.lyric()&0xffffff))throw new AssertionError("album palette roles interpolate between tracks");
        rolesDisplay.setPaletteColor(false,0xff55aaff);
        rolesDisplay.setPaletteColor(true,0xff12121a);
        rolesDisplay.menuLook().update(rolesDisplay,"",null,0xffb89be6,1_100_000_000L,true);
        hudLook.updateAlbum(rolesDisplay,"",null,0xffb89be6,1_100_000_000L);
        if(rolesDisplay.menuLook().album()||(hudLook.lyric(rolesDisplay,0,100)&0xffffff)!=(rolesDisplay.menuLook().lyric(rolesDisplay,0,100)&0xffffff))throw new AssertionError("missing artwork exits album mode and falls back to menu roles");
        if((rolesDisplay.menuLook().accent()&0xffffff)!=0x55aaff)throw new AssertionError("manual accent survives missing-art fallback");
        hudLook.colorMode(2);hudLook.color(0,0xfffefefe);hudLook.color(3,0xff55aaff);
        int customBody=hudLook.lyric(rolesDisplay,0,100)&0xffffff;
        hudLook.updateAlbum(rolesDisplay,"cover-one",paletteOne,paletteOne.accent(),1_150_000_000L);
        if((hudLook.lyric(rolesDisplay,0,100)&0xffffff)!=customBody)throw new AssertionError("custom HUD colors override album palette");
        // Verify independent Glass HUD surface and fresh Liquid Glass opacity behavior.
        var freshGlass=new LyricDisplay();
        if(freshGlass.surface()!=4||!freshGlass.glossy())throw new AssertionError("fresh display defaults to Liquid Glass");
        var independentHud=new HudAppearance();independentHud.colorMode(2);
        if(independentHud.surface(freshGlass)!=3||!independentHud.gradient(freshGlass))throw new AssertionError("independent Glass HUD enables sheen and gradient");
        independentHud.cycleSurface();if(independentHud.surface(freshGlass)!=2||independentHud.gradient(freshGlass))throw new AssertionError("independent Outline HUD disables gradient");
        System.out.println("Shatsu display self-test passed");
    }
}
