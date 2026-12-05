package io.github.katsuraz.shatsu.core;
import io.github.katsuraz.shatsu.lyrics.AlbumSync;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import io.github.katsuraz.shatsu.artwork.AlbumPalette;
import io.github.katsuraz.shatsu.settings.SettingsStore;
import io.github.katsuraz.shatsu.audio.AcousticProfile;
import java.nio.file.*;
public final class AlbumSyncSelfTest {
    private static int checks;
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);checks++;}
    public static void main(String[] args)throws Exception{
        var d=new LyricDisplay();var sync=d.albumSync();
        check(!sync.enabled()&&sync.style(d).background()==0&&sync.style(d).border()==0,"legacy default off");
        int glassTint=0x997b83b8;
        check((AlbumSync.glassFill(glassTint,false)>>>24)>0
            &&(AlbumSync.glassFill(glassTint,false)>>>24)<(glassTint>>>24),"glass body stays translucent");
        check((AlbumSync.glassFill(glassTint,true)>>>24)>(AlbumSync.glassFill(glassTint,false)>>>24),"focused glass body gains depth");
        check((AlbumSync.glassShine(glassTint)>>>24)>0
            &&(AlbumSync.glassShine(glassTint)>>>24)<(glassTint>>>24),"glass reflection remains subtle");
        check((AlbumSync.glassEdge(glassTint)>>>24)>0
            &&(AlbumSync.glassShade(glassTint)>>>24)==(glassTint>>>24),"glass rim and backdrop preserve alpha");
        check(AlbumSync.glassFill(0x007b83b8,false)==0
            &&AlbumSync.glassShine(0x007b83b8)==0
            &&AlbumSync.glassEdge(0x007b83b8)==0,"transparent source never creates visible glass");

        sync.restore(new AlbumSync.Preferences(true,0,200,-10,true,true,false,0x123456));
        check(sync.intensity()==100&&sync.opacity()==0,"clamp imported ranges");
        check(sync.style(d).background()==0&&sync.style(d).border()==0,"zero opacity is transparent");
        sync.opacity(75);check(sync.style(d).background()==0,"no album and vanilla fallback");
        var palette=new AlbumPalette(0xff203040,0xff334455,0xff80aaff);
        d.albumLook().update(d,"cover",palette,palette.accent(),1,true);
        check(sync.style(d).background()!=0&&sync.style(d).border()!=0,"real album colors");
        sync.menus(false);check(sync.style(d).background()==0&&sync.style(d).border()!=0,"surface independence");
        sync.widgets(false);check(sync.style(d).border()==0,"widget toggle");
        sync.menus(true);sync.widgets(true);sync.source(3);
        check(sync.style(d).background()==0&&sync.style(d).border()==0,"vanilla source pass through");
        sync.source(2);sync.color(0xfff08020);check(sync.style(d).border()!=0,"custom colors");
        sync.intensity(0);check(sync.style(d).background()==0&&sync.style(d).border()==0,"zero intensity pass through");
        sync.intensity(70);sync.source(0);d.albumLook().update(d,"",null,0xffb89be6,2,true);sync.fallback(true);
        check(sync.style(d).background()!=0,"configured missing artwork fallback");
        var saved=sync.preferences();d.applyDisplayPreset(7);check(sync.preferences().equals(saved),"Shatsu theme independent");
        d.restore(new LyricDisplay().preferences());check(sync.preferences().equals(saved),"import cannot enable global theme");
        Path dir=Files.createTempDirectory("shatsu-album-sync"),file=dir.resolve("settings.json");
        try{
            var defaults=new SettingsStore.Settings(1,d.preferences(),true,true,AcousticProfile.Preset.BALANCED,false);
            check(!defaults.albumSync().enabled(),"legacy settings constructor safe");
            var configured=new SettingsStore.Settings(1,d.preferences(),true,true,AcousticProfile.Preset.BALANCED,false,saved);
            try(var store=new SettingsStore(file)){store.load(defaults);store.observe(configured);}
            try(var store=new SettingsStore(file)){check(store.load(defaults).albumSync().equals(saved),"persist and reload");}
            var json=com.google.gson.JsonParser.parseString(Files.readString(file)).getAsJsonObject();json.remove("albumSync");Files.writeString(file,json.toString());
            try(var store=new SettingsStore(file)){check(!store.load(defaults).albumSync().enabled(),"legacy JSON migration off");}
            var split=new AlbumSync.Preferences(true,2,65,65,false,false,false,0xff123456,true,true,true,true,true,true);
            var splitSettings=new SettingsStore.Settings(1,d.preferences(),true,true,AcousticProfile.Preset.BALANCED,false,split);
            try(var store=new SettingsStore(file)){store.load(defaults);store.observe(splitSettings);}
            try(var store=new SettingsStore(file)){var restored=store.load(defaults).albumSync();check(restored.scoreboard()&&restored.playerList()&&restored.bossBar(),"independent HUD preferences persist");}
            var legacy=com.google.gson.JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            var oldAlbum=legacy.getAsJsonObject("albumSync");oldAlbum.remove("playerList");oldAlbum.remove("bossBar");oldAlbum.addProperty("scoreboard",true);Files.writeString(file,legacy.toString());
            try(var store=new SettingsStore(file)){var restored=store.load(defaults).albumSync();check(restored.scoreboard()&&!restored.playerList()&&!restored.bossBar(),"old grouped scoreboard setting migrates without enabling new panels");}
        }finally{Files.deleteIfExists(file);Files.deleteIfExists(dir.resolve("settings.backup.json"));Files.deleteIfExists(dir);}
        sync.reset();check(!sync.enabled()&&sync.preferences().equals(AlbumSync.DEFAULT),"reset vanilla");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.TitleScreen"),"title screen allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.DeathScreen"),"death screen allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.worldselection.SelectWorldScreen")
            &&AlbumSync.menu("net.minecraft.client.gui.screens.worldselection.CreateWorldScreen"),"world selection screens allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen"),"multiplayer screen allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.packs.PackSelectionScreen"),"resource/data pack screen allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.options.SkinCustomizationScreen"),"skin customization screen allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.options.OnlineOptionsScreen"),"online options screen allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.options.FontOptionsScreen"),"font options screen allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen"),"accessibility options screen allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.options.ChatOptionsScreen"),"chat options page allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.options.LanguageSelectScreen"),"language selection screen allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.options.MouseSettingsScreen"),"mouse settings screen allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.options.SoundOptionsScreen"),"sound options screen allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.options.VideoSettingsScreen"),"video settings screen allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.options.controls.ControlsScreen"),"controls screen allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.options.controls.KeyBindsScreen"),"key bindings screen allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.CreditsAndAttributionScreen"),"credits and attribution screen allowlist");
        check(AlbumSync.menu("com.mojang.realmsclient.RealmsMainScreen"),"Realms main screen allowlist");
        check(!AlbumSync.menu("net.minecraft.client.gui.screens.WinScreen")&&!AlbumSync.menu("net.minecraft.client.gui.screens.DisconnectedScreen"),"credits roll and disconnect/error screens remain excluded");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.worldselection.EditWorldScreen"),"edit world screen allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.worldselection.WorldCreationGameRulesScreen"),"world creation game rules screen allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.options.InWorldGameRulesScreen"),"in-world game rules screen allowlist");
        check(!AlbumSync.menu("net.minecraft.client.gui.screens.ChatScreen")&&!AlbumSync.menu("net.minecraft.client.gui.screens.social.SocialInteractionsScreen"),"chat and social overlays excluded");
        check(!AlbumSync.menu("net.minecraft.client.gui.screens.ConfirmScreen")&&!AlbumSync.menu("net.minecraft.client.gui.screens.ProgressScreen"),"transient confirmation and progress screens excluded");
        check(!AlbumSync.menu("net.minecraft.client.gui.screens.options.UnsupportedGraphicsWarningScreen")&&!AlbumSync.menu("net.minecraft.client.gui.screens.options.OptionsSubScreen"),"warning screen and abstract options base excluded");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.PauseScreen"),"pause allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.options.OptionsScreen"),"options allowlist");
        check(!AlbumSync.menu("other.mod.OptionsScreen")&&!AlbumSync.menu("net.minecraft.client.gui.screens.inventory.InventoryScreen"),"unknown and unverified screen excluded");
        check(AlbumSync.widget("net.minecraft.client.gui.components.Button")&&!AlbumSync.widget("other.mod.Button"),"widget allowlist");
        sync.enabled(true);sync.source(2);sync.menus(false);sync.widgets(false);
        check(sync.style(d).container()==0&&sync.style(d).hotbar()==0&&sync.style(d).chat()==0&&sync.style(d).scoreboard()==0,"new surfaces default off");
        sync.containers(true);sync.hotbar(true);sync.chat(true);sync.scoreboard(true);
        var chrome=sync.style(d);
        check(chrome.container()!=0&&chrome.hotbar()!=0&&chrome.selection()!=0&&chrome.chat()!=0&&chrome.scoreboard()!=0,"independent game surfaces");
        check(chrome.background()==0&&chrome.border()==0,"menu preferences independent");
        check(sync.style(d)==chrome,"cached immutable style");
        int original=0x75000000;
        int tinted=AlbumSync.backgroundTint(original,chrome.chat());
        check((tinted>>>24)==0x75&&tinted!=original,"preserve native chat alpha");
        check(AlbumSync.backgroundTint(0x75ff5555,chrome.chat())==0x75ff5555,"preserve semantic warning");
        check(AlbumSync.backgroundTint(0,chrome.chat())==0,"invisible background remains invisible");
        check(AlbumSync.backgroundTint(original,0)==original,"disabled background pass-through");
        sync.opacity(0);check(sync.style(d).container()==0&&sync.style(d).hotbar()==0,"zero opacity all surfaces");
        sync.opacity(65);sync.enabled(false);check(sync.style(d).chat()==0&&sync.style(d).scoreboard()==0,"master off all surfaces");
        check(AlbumSync.container("net.minecraft.client.gui.screens.inventory.InventoryScreen")&&AlbumSync.container("net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen"),"inventory allowlist");
        String[] verifiedContainers={"CrafterScreen","BeaconScreen","BrewingStandScreen","CartographyTableScreen","DispenserScreen","GrindstoneScreen","HopperScreen","LoomScreen","ShulkerBoxScreen","StonecutterScreen"};
        String[] verifiedTextures={"crafter","beacon","brewing_stand","cartography_table","dispenser","grindstone","hopper","loom","shulker_box","stonecutter"};
        for(int i=0;i<verifiedContainers.length;i++){
            check(AlbumSync.container("net.minecraft.client.gui.screens.inventory."+verifiedContainers[i]),verifiedContainers[i]+" class allowlist");
            check(AlbumSync.containerTexture("minecraft:textures/gui/container/"+verifiedTextures[i]+".png"),verifiedContainers[i]+" base texture allowlist");
        }
        check(!AlbumSync.container("net.minecraft.client.gui.screens.inventory.SmithingScreen")&&!AlbumSync.container("net.minecraft.client.gui.screens.inventory.HorseInventoryScreen")&&!AlbumSync.container("net.minecraft.client.gui.screens.inventory.NautilusInventoryScreen"),"unsupported vanilla screens excluded");
        check(!AlbumSync.containerTexture("minecraft:textures/gui/container/smithing.png"),"unsupported texture excluded");
        check(!AlbumSync.container("modded.InventoryScreen")&&!AlbumSync.container(null),"unknown container excluded");
        check(AlbumSync.containerTexture("minecraft:textures/gui/container/inventory.png")&&AlbumSync.containerTexture("minecraft:textures/gui/container/generic_54.png"),"known decorative textures");
        check(!AlbumSync.containerTexture("other:textures/gui/container/inventory.png")&&!AlbumSync.containerTexture("minecraft:textures/item/diamond.png")&&!AlbumSync.containerTexture("minecraft:textures/gui/container/unknown.png"),"unrelated textures excluded");
        check(AlbumSync.hotbarSprite("minecraft:hud/hotbar")==1&&AlbumSync.hotbarSprite("minecraft:hud/hotbar_selection")==2,"hotbar sprite identity");
        check(AlbumSync.hotbarSprite("minecraft:hud/food_full")==0&&AlbumSync.hotbarSprite("minecraft:hud/hotbar_attack_indicator_progress")==0,"semantic status sprites untouched");
        var migrated=new AlbumSync.Preferences(true,0,65,65,true,true,false,0x123456);
        check(!Boolean.TRUE.equals(migrated.containers())&&!Boolean.TRUE.equals(migrated.hotbar()),"older preferences default new surfaces off");
        var legacyStyle=new AlbumSync.Style(0,0,0,0,0,0,0,0xff123456);
        check(legacyStyle.scoreboard()!=0&&legacyStyle.playerList()==0&&legacyStyle.bossBar()==0,"legacy style constructor does not enable new panels");
        // Every opt-in Minecraft surface must remain independently selectable.
        sync.reset();sync.enabled(true);sync.source(2);sync.menus(false);sync.widgets(false);
        sync.containers(true);
        var containerOnly=sync.style(d);
        check(containerOnly.container()!=0&&containerOnly.hotbar()==0&&containerOnly.selection()==0&&containerOnly.chat()==0&&containerOnly.scoreboard()==0&&containerOnly.playerList()==0&&containerOnly.bossBar()==0,"container-only surface isolation");
        sync.containers(false);sync.hotbar(true);
        var hotbarOnly=sync.style(d);
        check(hotbarOnly.container()==0&&hotbarOnly.hotbar()!=0&&hotbarOnly.selection()!=0&&hotbarOnly.chat()==0&&hotbarOnly.scoreboard()==0&&hotbarOnly.playerList()==0&&hotbarOnly.bossBar()==0,"hotbar-only surface isolation");
        sync.hotbar(false);sync.chat(true);
        var chatOnly=sync.style(d);
        check(chatOnly.container()==0&&chatOnly.hotbar()==0&&chatOnly.chat()!=0&&chatOnly.scoreboard()==0&&chatOnly.playerList()==0&&chatOnly.bossBar()==0,"chat-only surface isolation");
        sync.chat(false);sync.scoreboard(true);
        var scoreboardOnly=sync.style(d);
        check(scoreboardOnly.container()==0&&scoreboardOnly.hotbar()==0&&scoreboardOnly.chat()==0&&scoreboardOnly.scoreboard()!=0&&scoreboardOnly.playerList()==0&&scoreboardOnly.bossBar()==0,"scoreboard-only surface isolation");
        sync.scoreboard(false);sync.playerList(true);var playerListOnly=sync.style(d);
        check(playerListOnly.scoreboard()==0&&playerListOnly.playerList()!=0&&playerListOnly.bossBar()==0,"player-list-only surface isolation");
        sync.playerList(false);sync.bossBar(true);var bossBarOnly=sync.style(d);
        check(bossBarOnly.scoreboard()==0&&bossBarOnly.playerList()==0&&bossBarOnly.bossBar()!=0,"boss-bar-only surface isolation");
        sync.bossBar(false);sync.scoreboard(true);sync.enabled(false);sync.enabled(true);
        check(sync.scoreboard()&&!sync.playerList()&&!sync.bossBar(),"preference edits preserve sibling surface choices");
        // Album fallback is explicit; Shatsu-theme mode remains independent of album availability.
        sync.reset();sync.enabled(true);sync.source(0);sync.menus(true);sync.widgets(true);sync.fallback(false);
        d.albumLook().update(d,"",null,0xffb89be6,3,true);
        check(sync.style(d).background()==0&&sync.style(d).border()==0,"missing album remains vanilla without fallback");
        sync.fallback(true);
        check(sync.style(d).background()!=0&&sync.style(d).border()!=0,"album fallback uses current menu theme");
        sync.source(1);sync.fallback(false);
        check(sync.style(d).background()!=0&&sync.style(d).border()!=0,"Shatsu theme source works without album art");
        // Opacity and intensity scale alpha predictably without changing RGB role selection.
        sync.source(2);sync.color(0xfff08020);sync.intensity(100);sync.opacity(100);
        int fullAlpha=sync.style(d).background()>>>24;
        sync.opacity(50);int halfOpacityAlpha=sync.style(d).background()>>>24;
        sync.opacity(100);sync.intensity(50);int halfIntensityAlpha=sync.style(d).background()>>>24;
        check(fullAlpha>halfOpacityAlpha&&halfOpacityAlpha==halfIntensityAlpha,"intensity and opacity scale alpha consistently");
        sync.intensity(100);sync.opacity(100);
        System.out.println("Album Sync checks: "+checks);
    }
}
