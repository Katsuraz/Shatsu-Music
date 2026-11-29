package io.github.katsuraz.shatsu;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.katsuraz.shatsu.browser.McefTransport;
import io.github.katsuraz.shatsu.core.ProviderSession;
import io.github.katsuraz.shatsu.search.YoutubeMusicSearch;
import io.github.katsuraz.shatsu.ui.SearchScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ShatsuClient implements ClientModInitializer {
    public static final String MOD_ID="shatsu_music";
    private static final Logger LOGGER=LoggerFactory.getLogger(MOD_ID);
    @Override public void onInitializeClient(){
        KeyMapping.Category category=KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID,"music"));
        // Minecraft 26.3 uses SDL keyboard scancodes. F8 = 65.
        // New translation ID avoids restoring the invalid alpha.2 saved binding.
        KeyMapping open=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.open_player",
            InputConstants.Type.KEYBOARD,65,category));
        KeyMapping hudToggle=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.toggle_lyrics",InputConstants.Type.KEYBOARD,64,category));
        KeyMapping spatialToggle=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.toggle_spatial",InputConstants.Type.KEYBOARD,0,category));
        KeyMapping miniToggle=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.mini_player",InputConstants.Type.KEYBOARD,66,category));
        KeyMapping playPause=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.play_pause",InputConstants.Type.KEYBOARD,67,category));
        KeyMapping nextTrack=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.next_track",InputConstants.Type.KEYBOARD,69,category));
        KeyMapping previousTrack=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.previous_track",InputConstants.Type.KEYBOARD,0,category));
        ProviderSession playback=new ProviderSession();
        var lyricDisplay=new io.github.katsuraz.shatsu.lyrics.LyricDisplay();
        var acoustics=new io.github.katsuraz.shatsu.audio.AcousticProfile();
        var physics=new io.github.katsuraz.shatsu.audio.PhysicsSampler();
        var lyrics=new io.github.katsuraz.shatsu.lyrics.LyricsService(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/lyrics"));
        var library=new io.github.katsuraz.shatsu.library.MusicLibrary(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/library.json"));
        var protection=new io.github.katsuraz.shatsu.browser.AdProtection();
        Minecraft mc=Minecraft.getInstance();
        var hud=new io.github.katsuraz.shatsu.ui.LyricsHud(mc,playback,lyrics,lyricDisplay);
        var mini=new io.github.katsuraz.shatsu.ui.MiniPlayerHud(mc,playback,lyricDisplay);
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementBefore(net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CHAT,Identifier.fromNamespaceAndPath(MOD_ID,"mini_player"),mini::extract);
        var sky=new io.github.katsuraz.shatsu.ui.SkyLyrics(mc,playback,lyrics,lyricDisplay);
        var shader=new io.github.katsuraz.shatsu.ui.ShaderStatus();
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementBefore(net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CHAT,Identifier.fromNamespaceAndPath(MOD_ID,"spatial_fallback"),sky::extractFallback);
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.COLLECT_SUBMITS.register(sky::submit);
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementBefore(net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CHAT,Identifier.fromNamespaceAndPath(MOD_ID,"lyrics"),hud::extract);
        YoutubeMusicSearch search=new YoutubeMusicSearch(()->new McefTransport(mc::execute));
        var discovery=new io.github.katsuraz.shatsu.search.DiscoveryService(new YoutubeMusicSearch(()->new McefTransport(mc::execute)));
        var sequence=new io.github.katsuraz.shatsu.core.PlaylistSequence(playback,t->playback.selectTrack("youtube_music",t.id(),()->new io.github.katsuraz.shatsu.providers.youtube.YoutubeMusicProvider(new McefTransport(mc::execute,protection),t.id(),acoustics)));
        var sleep=new io.github.katsuraz.shatsu.core.SleepTimer();
        var queueMemory=new io.github.katsuraz.shatsu.core.QueueMemory(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/queue.json"));
        var stats=new io.github.katsuraz.shatsu.core.ListeningStats(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/listening.json"));
        var settings=new io.github.katsuraz.shatsu.settings.SettingsStore(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/settings.json"));
        var saved=settings.load(new io.github.katsuraz.shatsu.settings.SettingsStore.Settings(1,lyricDisplay.preferences(),protection.view().enabled(),discovery.online(),acoustics.preset()));
        lyricDisplay.restore(saved.lyrics());protection.setEnabled(saved.filter());discovery.setOnline(saved.predictions());acoustics.set(saved.audio());
        ClientTickEvents.END_CLIENT_TICK.register(game->{
            sleep.tick(playback,sequence);sequence.tick();queueMemory.observe(sequence,System.nanoTime());var snapshot=playback.view().snapshot();library.observe(snapshot);lyrics.observe(snapshot);stats.observe(snapshot,System.nanoTime());stats.tickResume(playback,System.nanoTime());
            if(game.gui.screen() instanceof io.github.katsuraz.shatsu.ui.BrowserWindow){
                // Do not let rebound music hotkeys consume browser typing or change screens.
                while(hudToggle.consumeClick()){}while(spatialToggle.consumeClick()){}while(miniToggle.consumeClick()){}while(playPause.consumeClick()){}while(nextTrack.consumeClick()){}while(previousTrack.consumeClick()){}while(open.consumeClick()){}
            }
            while(hudToggle.consumeClick())lyricDisplay.toggle();
            while(spatialToggle.consumeClick())lyricDisplay.toggleSpatial();
            while(miniToggle.consumeClick())lyricDisplay.toggleMiniPlayer();
            while(playPause.consumeClick()){if(snapshot!=null)playback.command(io.github.katsuraz.shatsu.core.PlaybackModel.Command.simple(snapshot.status()==io.github.katsuraz.shatsu.core.PlaybackModel.Status.PLAYING?io.github.katsuraz.shatsu.core.PlaybackModel.Capability.PAUSE:io.github.katsuraz.shatsu.core.PlaybackModel.Capability.PLAY));}
            while(nextTrack.consumeClick()){if(sequence.view().active())sequence.next();else playback.command(io.github.katsuraz.shatsu.core.PlaybackModel.Command.simple(io.github.katsuraz.shatsu.core.PlaybackModel.Capability.NEXT));}
            while(previousTrack.consumeClick()){if(sequence.view().active())sequence.previous();else playback.command(io.github.katsuraz.shatsu.core.PlaybackModel.Command.simple(io.github.katsuraz.shatsu.core.PlaybackModel.Capability.PREVIOUS));}
            lyricDisplay.shaderActive(shader.active());sky.update();
            if(acoustics.preset()!=io.github.katsuraz.shatsu.audio.AcousticProfile.Preset.OFF&&game.player!=null&&game.level!=null){
                var env=game.player.isUnderWater()?io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.UNDERWATER:game.level.canSeeSky(game.player.blockPosition().above())?io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.OPEN:io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.SHELTERED;
                acoustics.environment(env);
            }else acoustics.environment(io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.OPEN);
            physics.update(game,acoustics,snapshot!=null&&snapshot.status()==io.github.katsuraz.shatsu.core.PlaybackModel.Status.PLAYING);
            settings.observe(new io.github.katsuraz.shatsu.settings.SettingsStore.Settings(1,lyricDisplay.preferences(),protection.view().enabled(),discovery.online(),acoustics.preset()));
            while(open.consumeClick()){
                if(game.gui.screen() instanceof SearchScreen s)s.onClose();
                else game.gui.setScreen(new SearchScreen(game.gui.screen(),search,playback,protection,library,lyrics,discovery,lyricDisplay,acoustics,sequence,sleep,stats,queueMemory));
            }
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(game->{hud.close();mini.close();queueMemory.capture(sequence);queueMemory.close();search.close();playback.close();library.close();stats.close();lyrics.close();discovery.close();settings.observe(new io.github.katsuraz.shatsu.settings.SettingsStore.Settings(1,lyricDisplay.preferences(),protection.view().enabled(),discovery.online(),acoustics.preset()));settings.close();});
        LOGGER.info("Shatsu native search preview initialized; press F8 or change Open Shatsu Music in Controls. MCEF present: {}",McefTransport.available());
    }
}
