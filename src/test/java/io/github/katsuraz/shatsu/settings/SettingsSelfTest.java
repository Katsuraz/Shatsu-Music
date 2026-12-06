package io.github.katsuraz.shatsu.settings;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import io.github.katsuraz.shatsu.audio.AcousticProfile;
import java.nio.file.*;
public final class SettingsSelfTest {
    public static void main(String[] args)throws Exception{
        var d=new LyricDisplay();var a=new AcousticProfile();
        var defaults=new SettingsStore.Settings(1,d.preferences(),true,true,a.preset());
        Path dir=Files.createTempDirectory("shatsu-settings"),file=dir.resolve("settings.json");
        try{
            d.cycleMode();d.cycleColor();d.adjust(300);d.atmosphere().toggleAlbumTheme();d.atmosphere().menuSize(1);
            if(io.github.katsuraz.shatsu.core.PlayerLayout.menuWidth(1000,0)!=790||io.github.katsuraz.shatsu.core.PlayerLayout.menuHeight(500,1)!=340||io.github.katsuraz.shatsu.core.PlayerLayout.menuWidth(240,1)>228)throw new AssertionError("menu sizing");
            var red=io.github.katsuraz.shatsu.artwork.AlbumPalette.extract(new int[]{0xffff0000,0xffff0000,0xff0000ff});
            var gray=io.github.katsuraz.shatsu.artwork.AlbumPalette.extract(new int[]{0xffffffff,0xff000000});
            if(red==null||gray==null||red.background()==red.end()||red.accent()==gray.accent()||io.github.katsuraz.shatsu.artwork.AlbumPalette.extract(new int[]{0})!=null)throw new AssertionError("album palette");
            var look=d.menuLook();look.update(d,"red",red,red.accent(),1);if(!look.album()||look.palette()!=red)throw new AssertionError("shared album look");look.update(d,"",null,0xffb89be6,2);if(look.album()||look.background()!=d.themeBackground())throw new AssertionError("manual theme fallback");
            var transitions=new LyricDisplay();transitions.atmosphere().albumTheme(true);
            var animated=transitions.menuLook();animated.update(transitions,"red",red,red.accent(),1L);
            int redBg=animated.background();animated.update(transitions,"gray",gray,gray.accent(),50_000_001L);
            if(!animated.album()||animated.palette()!=gray||animated.background()==redBg||animated.background()==gray.background())throw new AssertionError("Album-to-album color transition");
            transitions.atmosphere().albumTheme(false);animated.update(transitions,"gray",gray,gray.accent(),100_000_001L);
            if(animated.album()||animated.background()!=transitions.themeBackground()||animated.end()!=transitions.atmosphere().gradientEnd()||animated.accent()!=transitions.themeAccent(gray.accent()))throw new AssertionError("Immediate manual theme restore");
            transitions.atmosphere().albumTheme(true);animated.update(transitions,"gray",gray,gray.accent(),150_000_001L);
            animated.update(transitions,"",null,0xffb89be6,200_000_001L);
            if(animated.album()||animated.background()!=transitions.themeBackground()||animated.end()!=transitions.atmosphere().gradientEnd()||animated.accent()!=transitions.themeAccent(0xffb89be6))throw new AssertionError("Missing art clears all album colors");
            int ink=io.github.katsuraz.shatsu.artwork.AlbumPalette.ink(0xff202020,red.accent(),red.background(),red.end());
            if(io.github.katsuraz.shatsu.artwork.AlbumPalette.contrast(ink,red.background())<4.5||io.github.katsuraz.shatsu.artwork.AlbumPalette.contrast(ink,red.end())<4.5)throw new AssertionError("album contrast");
            var saved=new SettingsStore.Settings(1,d.preferences(),false,false,AcousticProfile.Preset.BALANCED,true);
            try(var s=new SettingsStore(file)){if(!s.load(defaults).equals(defaults))throw new AssertionError("defaults");s.observe(saved);}
            try(var s=new SettingsStore(file)){if(!s.load(defaults).equals(saved))throw new AssertionError("roundtrip");}
            Files.writeString(file,"invalid");
            try(var s=new SettingsStore(file)){if(!s.load(defaults).equals(defaults))throw new AssertionError("invalid");s.observe(saved);}
            if(!Files.readString(file).equals("invalid"))throw new AssertionError("preserve original");
            if(a.mediaCompatibility()||defaults.mediaCompatible())throw new AssertionError("full effects default");
            a.set(AcousticProfile.Preset.IMMERSIVE);a.environment(AcousticProfile.Environment.SHELTERED);
            if(a.mix().wet()<=0||a.mix().cutoff()>=20000)throw new AssertionError("sheltered");
            a.environment(AcousticProfile.Environment.UNDERWATER);if(a.mix().cutoff()>=7000)throw new AssertionError("water");
            a.set(AcousticProfile.Preset.OFF);if(a.mix().wet()!=0||a.mix().cutoff()!=20000)throw new AssertionError("off");
            float[] v={.1f,.2f,.3f,.4f,1,1,1,1,.7f,1},g={.2f,.3f,.4f,.5f};
            a.physics(v,g);v[0]=9;if(a.physics()==null||a.physics().coefficients()[0]!=.1f)throw new AssertionError("immutable physics");
            a.set(AcousticProfile.Preset.IMMERSIVE);
            if(!io.github.katsuraz.shatsu.audio.BrowserAcoustics.apply(a).contains("3.2"))throw new AssertionError("immersive strength");
            a.worldActive(true);if(!io.github.katsuraz.shatsu.audio.BrowserAcoustics.apply(a).endsWith(",3.2,false);"))throw new AssertionError("full route");
            String route=io.github.katsuraz.shatsu.audio.BrowserAcoustics.apply(a);if(route.contains("el.muted=true")||!route.contains("r.userVolume*.06")||!route.contains("ms.setPositionState")||!route.contains("r.el.volume=r.userVolume"))throw new AssertionError("native media preservation contract");a.toggleRoute();if(!io.github.katsuraz.shatsu.audio.BrowserAcoustics.apply(a).endsWith(",3.2,true);"))throw new AssertionError("lyrics-safe route");
            a.clearPhysics("missing");if(a.physics()!=null)throw new AssertionError("dry fallback");
            Path contextFile=dir.resolve("context.json");
            try(var rules=new io.github.katsuraz.shatsu.core.ContextPlaylists(contextFile)){
                for(int i=0;i<200&&!rules.ready();i++)Thread.sleep(10);
                if(!rules.ready()||!rules.assign("World: Test","world")||!rules.assign("Biome: test","biome")||!rules.assign("Activity: Mining","mining")||!rules.toggle())throw new AssertionError("context settings");
                var contexts=java.util.List.of("Activity: Mining","Biome: test","World: Test");
                if(rules.decide(contexts,1,true).isPresent()||rules.decide(contexts,9_000_000_001L,false).isPresent())throw new AssertionError("context debounce or interruption");
                if(!rules.decide(contexts,10_000_000_001L,true).orElseThrow().playlist().equals("mining")||rules.decide(contexts,20_000_000_001L,true).isPresent())throw new AssertionError("context priority or retry");
                var next=java.util.List.of("Biome: test","World: Test");rules.decide(next,21_000_000_001L,true);
                if(!rules.decide(next,30_000_000_001L,true).orElseThrow().playlist().equals("biome"))throw new AssertionError("context change");
            }
            try(var rules=new io.github.katsuraz.shatsu.core.ContextPlaylists(contextFile)){for(int i=0;i<200&&!rules.ready();i++)Thread.sleep(10);if(!rules.enabled()||!rules.assigned("World: Test").equals("world"))throw new AssertionError("context persistence");}
            Files.deleteIfExists(contextFile);
            if(!LyricDisplay.presetName(41).equals("Dusk")||!LyricDisplay.presetName(42).equals("Cloud Slate")||!LyricDisplay.presetName(53).equals("Forest Rain"))throw new AssertionError("Preserve preset IDs");if(!java.util.Arrays.equals(LyricDisplay.matchingPresets("rain forest"),new int[]{53})||LyricDisplay.matchingPresets("no such theme").length!=0||LyricDisplay.matchingPresets("").length!=54)throw new AssertionError("Theme search");
            var design=new LyricDisplay();if(LyricDisplay.themeCount()!=54)throw new AssertionError("preset count");for(int i=0;i<LyricDisplay.themeCount();i++){design.applyDisplayPreset(i);if(design.presetIndex()!=i||design.themeBackground()!=LyricDisplay.presetBackground(i)||design.atmosphere().albumTheme()!=(i==0))throw new AssertionError("preset identity");}
            var hud=design.lyricsBox().appearance();if(hud.independent()||hud.background(design)!=design.menuLook().background())throw new AssertionError("Shared HUD defaults");
            int menu=design.themeBackground();hud.toggle();hud.cyclePalette();hud.cycleFont();hud.cycleSurface();hud.opacity(35);
            if(hud.background(design)!=LyricDisplay.presetBackground(2)||design.themeBackground()!=menu||hud.font(design)!=0||hud.surface(design)!=2||hud.alpha(design)!=89)throw new AssertionError("Independent HUD styling");
            var restored=new LyricDisplay();restored.restore(design.preferences());if(!restored.lyricsBox().appearance().preferences().equals(hud.preferences()))throw new AssertionError("HUD preferences roundtrip");
            hud.cycleSurface();if(hud.alpha(design)!=0)throw new AssertionError("Transparent HUD");
            hud.toggle();if(hud.independent()||hud.font(design)!=design.effectiveFont())throw new AssertionError("Shared HUD restore");
            restored.lyricsBox().appearance().restore(null);if(restored.lyricsBox().appearance().independent())throw new AssertionError("Legacy HUD defaults");
            hud.toggle();
            hud.color(0,0x112233);hud.color(1,0x445566);hud.color(2,0x778899);hud.color(3,0xaabbcc);if(hud.swatch(design,0)!=0xff112233||hud.swatch(design,1)!=0xff445566||hud.accent(design)!=0xff778899||hud.swatch(design,3)!=0xffaabbcc)throw new AssertionError("Independent HUD colors");var customCopy=new LyricDisplay();customCopy.restore(design.preferences());if(!customCopy.lyricsBox().appearance().preferences().equals(hud.preferences()))throw new AssertionError("HUD custom color persistence");hud.resetColor(3);if(hud.customized(3)||hud.swatch(design,3)!=io.github.katsuraz.shatsu.lyrics.LyricsFit.readable(hud.accent(design),hud.background(design),4.5)||hud.swatch(design,0)!=0xff112233||hud.swatch(design,1)!=0xff445566||hud.accent(design)!=0xff778899)throw new AssertionError("Reset only karaoke color");hud.toggle();if(hud.accent(design)!=design.menuLook().accent())throw new AssertionError("Shared appearance fallback");hud.toggle();
            var quick=new LyricDisplay();quick.lyricsBox().appearance().toggle();quick.adjust(500);int oldTheme=quick.presetIndex();checkQuick(quick,0,true,4);checkQuick(quick,1,false,0);checkQuick(quick,2,false,0);if(quick.offset()!=500||quick.presetIndex()!=oldTheme||quick.lyricsBox().appearance().independent()||!quick.animate())throw new AssertionError("Quick setup preserves timing and shares appearance");quick.lyricStudio().selectLayout(4);var albumLayout=new LyricDisplay();albumLayout.restore(quick.preferences());if(albumLayout.lyricStudio().layout()!=4)throw new AssertionError("Album lyric layout persistence");
            var albumHud=new LyricDisplay();albumHud.atmosphere().albumTheme(false);var ap=albumHud.lyricsBox().appearance();ap.colorMode(1);ap.updateAlbum(albumHud,"red",red,red.accent(),1);if(ap.background(albumHud)!=red.background()||albumHud.atmosphere().albumTheme()||ap.colorMode()!=1)throw new AssertionError("Independent album HUD source");int albumHudInk=ap.lyric(albumHud,0,100);albumHud.lyricsBox().backgroundTransparency(100);if(albumHud.lyricsBox().backgroundAlpha()!=0||ap.lyric(albumHud,0,100)!=albumHudInk)throw new AssertionError("HUD background-only transparency");albumHud.lyricsBox().backgroundTransparency(0);if(albumHud.lyricsBox().backgroundAlpha()!=255)throw new AssertionError("Opaque HUD");var albumSaved=new LyricDisplay();albumSaved.restore(albumHud.preferences());if(albumSaved.lyricsBox().appearance().colorMode()!=1||albumSaved.lyricsBox().backgroundTransparency()!=0)throw new AssertionError("HUD appearance persistence");ap.updateAlbum(albumHud,"",null,0xffb89be6,2);if(ap.background(albumHud)!=albumHud.menuLook().background())throw new AssertionError("Missing artwork fallback");
            var newHud=new io.github.katsuraz.shatsu.lyrics.HudAppearance();newHud.toggle();for(int pIndex=0;pIndex<20;pIndex++)newHud.cyclePalette();if(!newHud.paletteName().equals("Forest Rain"))throw new AssertionError("New HUD palette IDs");var hudCopy=new io.github.katsuraz.shatsu.lyrics.HudAppearance();hudCopy.restore(newHud.preferences());if(!hudCopy.paletteName().equals(newHud.paletteName()))throw new AssertionError("HUD palette persistence");
            var miniDesign=new LyricDisplay();var defaultCard=miniDesign.miniBounds(640,360);if(defaultCard.height()!=66||defaultCard.layout()!=2)throw new AssertionError("Artwork card default");
            miniDesign.extras().cycleMiniLayout();if(miniDesign.miniBounds(640,360).height()!=38)throw new AssertionError("Classic mini layout");
            miniDesign.extras().cycleMiniLayout();if(miniDesign.miniBounds(640,360).height()!=24)throw new AssertionError("Slim layout");
            miniDesign.extras().cycleMiniLayout();var card=miniDesign.miniBounds(640,360);if(card.height()!=66||card.layout()!=2)throw new AssertionError("Artwork card cycle");
            miniDesign.extras().placeMini(9999,9999,640,360,card.width(),card.height());var moved=miniDesign.miniBounds(640,360);if(moved.x()+moved.width()>640||moved.y()+moved.height()>360)throw new AssertionError("Mini bounds");
            var smaller=miniDesign.miniBounds(180,80);if(smaller.layout()!=0||smaller.x()+smaller.width()>180||smaller.y()+smaller.height()>80)throw new AssertionError("Small screen layout fallback");
            var independentMini=new LyricDisplay();int oldHudAlpha=independentMini.lyricsBox().backgroundAlpha();int oldInk=independentMini.lyricsBox().appearance().lyric(independentMini,0,100);
            if(independentMini.miniTransparency()!=20||independentMini.miniAlpha()!=204)throw new AssertionError("Legacy mini transparency default");
            independentMini.miniTransparency(100);if(independentMini.miniAlpha()!=0||independentMini.lyricsBox().backgroundAlpha()!=oldHudAlpha||independentMini.lyricsBox().appearance().lyric(independentMini,0,100)!=oldInk)throw new AssertionError("Mini transparency changes background only");
            independentMini.lyricsBox().backgroundTransparency(100);independentMini.miniTransparency(0);if(independentMini.miniAlpha()!=255||independentMini.lyricsBox().backgroundAlpha()!=0)throw new AssertionError("Independent HUD surface alpha");
            independentMini.miniTransparency(37);var persistedMini=new LyricDisplay();persistedMini.restore(independentMini.preferences());if(persistedMini.miniTransparency()!=37||persistedMini.miniAlpha()!=161)throw new AssertionError("Mini transparency persistence");
            for(int mode=0;mode<3;mode++){persistedMini.lyricsBox().appearance().colorMode(mode);if(persistedMini.miniTransparency()!=37)throw new AssertionError("Mini transparency independent of color source");}
            persistedMini.applyDisplayPreset(7);if(persistedMini.miniTransparency()!=37)throw new AssertionError("Preserve explicit mini transparency across themes");
            persistedMini.miniTransparency(-2);if(persistedMini.miniAlpha()!=255)throw new AssertionError("Mini transparency lower clamp");persistedMini.miniTransparency(101);if(persistedMini.miniAlpha()!=0)throw new AssertionError("Mini transparency upper clamp");
            var miniRestored=new LyricDisplay();miniRestored.restore(miniDesign.preferences());if(miniRestored.extras().miniLayout()!=2||!miniRestored.miniBounds(640,360).equals(moved))throw new AssertionError("Mini layout persistence");
            design.extras().cycleMiniLayout();
            Path profileDir=dir.resolve("profiles");var profiles=new DesignProfiles(profileDir);if(!profiles.exportCurrent(design.preferences()))throw new AssertionError("export");Files.copy(profileDir.resolve("export.json"),profileDir.resolve("import.json"));if(!design.preferences().equals(profiles.importCurrent()))throw new AssertionError("import roundtrip");Files.writeString(profileDir.resolve("import.json"),"invalid");if(profiles.importCurrent()!=null)throw new AssertionError("invalid import");Files.copy(profileDir.resolve("export.json"),profileDir.resolve("profile-1.json"));
            if(!profiles.slots().getFirst().occupied()||!profiles.slots().getFirst().name().equals("Profile 1")||!design.preferences().equals(profiles.load(0)))throw new AssertionError("Legacy profile migration");
            if(profiles.slots().size()!=12||!profiles.saveNamed(11,"Night theme",design.preferences(),false))throw new AssertionError("Named theme slots");
            if(profiles.saveNamed(11,"Overwrite",design.preferences(),false)||profiles.rename(11,"bad\nname"))throw new AssertionError("Profile safety");
            if(!profiles.rename(11,"Moonlight custom")||!profiles.slots().get(11).name().equals("Moonlight custom")||!profiles.exportSlot(11))throw new AssertionError("Named export");
            Files.copy(profileDir.resolve("export.json"),profileDir.resolve("import.json"),StandardCopyOption.REPLACE_EXISTING);
            if(!profiles.importSlot(10)||profiles.importSlot(10)||!profiles.slots().get(10).name().equals("Moonlight custom")||!design.preferences().equals(profiles.load(10)))throw new AssertionError("Named import");
            Files.writeString(profileDir.resolve("profile-2.json"),"bad");if(!profiles.slots().get(1).invalid()||profiles.saveNamed(1,"Safe",design.preferences(),true)||profiles.delete(1))throw new AssertionError("Corrupt profile preserved");
            if(!profiles.delete(10)||profiles.slots().get(10).occupied()||!profiles.delete(11)||!profiles.delete(0))throw new AssertionError("Profile deletion");
            Files.delete(profileDir.resolve("profile-2.json"));Files.delete(profileDir.resolve("export.json"));Files.delete(profileDir.resolve("import.json"));Files.delete(profileDir);
            var budget=new io.github.katsuraz.shatsu.lyrics.VisualBudget();for(int frame=0;frame<20;frame++)budget.sample(.3,true);if(!budget.reduced())throw new AssertionError("Sustained stalls reduce quality");for(int frame=0;frame<600;frame++)budget.sample(1.0/60,true);if(budget.reduced())throw new AssertionError("Quality recovers after stable frames");
            Path coalesced=dir.resolve("coalesced.json");
            try(var state=new LocalState<>(coalesced,Integer.class,vv->vv>=0,4096)){
                for(int wait=0;wait<200&&!state.ready();wait++)Thread.sleep(10);
                if(!state.ready())throw new AssertionError("State ready");
                for(int edit=0;edit<20;edit++){if(!state.put(edit))throw new AssertionError("State put");Thread.sleep(75);}
                if(!Files.isRegularFile(coalesced))throw new AssertionError("Continuous changes must not starve persistence");
            }
            if(!Files.readString(coalesced).strip().equals("19"))throw new AssertionError("Latest state flushed");Files.delete(coalesced);
            System.out.println("Shatsu settings and acoustics self-test passed");
        }finally{Files.deleteIfExists(file);Files.deleteIfExists(dir);}
    }
    private static void checkQuick(LyricDisplay d,int n,boolean album,int layout){d.applyQuickSetup(n);if(d.atmosphere().albumTheme()!=album||d.lyricStudio().layout()!=layout||LyricDisplay.QUICK_SETUPS.length!=3||d.extras().blurredArtwork()!=album||d.lyricsBox().appearance().independent())throw new AssertionError("Quick setup "+n);}
}
