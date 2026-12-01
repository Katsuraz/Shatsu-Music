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
        }finally{Files.deleteIfExists(file);Files.deleteIfExists(dir.resolve("settings.backup.json"));Files.deleteIfExists(dir);}
        sync.reset();check(!sync.enabled()&&sync.preferences().equals(AlbumSync.DEFAULT),"reset vanilla");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.PauseScreen"),"pause allowlist");
        check(AlbumSync.menu("net.minecraft.client.gui.screens.options.OptionsScreen"),"options allowlist");
        check(!AlbumSync.menu("other.mod.OptionsScreen")&&!AlbumSync.menu("net.minecraft.client.gui.screens.inventory.InventoryScreen"),"unknown and unverified screen excluded");
        check(AlbumSync.widget("net.minecraft.client.gui.components.Button")&&!AlbumSync.widget("other.mod.Button"),"widget allowlist");
        System.out.println("Album Sync checks: "+checks);
    }
}
