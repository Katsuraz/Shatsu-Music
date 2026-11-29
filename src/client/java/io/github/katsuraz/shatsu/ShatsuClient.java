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
        ProviderSession playback=new ProviderSession();
        var lyricDisplay=new io.github.katsuraz.shatsu.lyrics.LyricDisplay();
        var lyrics=new io.github.katsuraz.shatsu.lyrics.LyricsService();
        var library=new io.github.katsuraz.shatsu.library.MusicLibrary(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/library.json"));
        var protection=new io.github.katsuraz.shatsu.browser.AdProtection();
        Minecraft mc=Minecraft.getInstance();
        var hud=new io.github.katsuraz.shatsu.ui.LyricsHud(mc,playback,lyrics,lyricDisplay);
        var sky=new io.github.katsuraz.shatsu.ui.SkyLyrics(mc,playback,lyrics,lyricDisplay);
        var shader=new io.github.katsuraz.shatsu.ui.ShaderStatus();
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents.COLLECT_SUBMITS.register(sky::submit);
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementBefore(net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CHAT,Identifier.fromNamespaceAndPath(MOD_ID,"lyrics"),hud::extract);
        YoutubeMusicSearch search=new YoutubeMusicSearch(()->new McefTransport(mc::execute));
        var discovery=new io.github.katsuraz.shatsu.search.DiscoveryService(new YoutubeMusicSearch(()->new McefTransport(mc::execute)));
        ClientTickEvents.END_CLIENT_TICK.register(game->{
            var snapshot=playback.view().snapshot();library.observe(snapshot);lyrics.observe(snapshot);
            while(hudToggle.consumeClick())lyricDisplay.toggle();
            lyricDisplay.shaderActive(shader.active());sky.update();
            while(open.consumeClick()){
                if(game.gui.screen() instanceof SearchScreen s)s.onClose();
                else game.gui.setScreen(new SearchScreen(game.gui.screen(),search,playback,protection,library,lyrics,discovery,lyricDisplay));
            }
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(game->{search.close();playback.close();library.close();lyrics.close();discovery.close();});
        LOGGER.info("Shatsu native search preview initialized; press F8 or change Open Shatsu Music in Controls. MCEF present: {}",McefTransport.available());
    }
}
