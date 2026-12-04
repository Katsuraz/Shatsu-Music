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
        KeyMapping quickSearch=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.quick_search",InputConstants.Type.KEYBOARD,63,category)); // SDL F6
        KeyMapping openNowPlaying=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.open_now_playing",InputConstants.Type.KEYBOARD,64,category)); // SDL F7
        KeyMapping lyricsToggle=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.lyrics_box",InputConstants.Type.KEYBOARD,0,category));
        KeyMapping miniToggle=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.mini_player",InputConstants.Type.KEYBOARD,66,category));
        KeyMapping miniInteraction=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.mini_player_interaction",InputConstants.Type.KEYBOARD,0,category));
        KeyMapping playPause=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.play_pause",InputConstants.Type.KEYBOARD,67,category));
        KeyMapping nextTrack=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.next_track",InputConstants.Type.KEYBOARD,69,category));
        KeyMapping previousTrack=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.previous_track",InputConstants.Type.KEYBOARD,0,category));
        KeyMapping shuffle=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.shuffle",InputConstants.Type.KEYBOARD,0,category));
        KeyMapping repeat=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.repeat",InputConstants.Type.KEYBOARD,0,category));
        KeyMapping autoplay=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.autoplay",InputConstants.Type.KEYBOARD,0,category));
        KeyMapping volumeUp=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.volume_up",InputConstants.Type.KEYBOARD,0,category));
        KeyMapping volumeDown=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.volume_down",InputConstants.Type.KEYBOARD,0,category));
        KeyMapping seekForward=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.seek_forward",InputConstants.Type.KEYBOARD,0,category));
        KeyMapping seekBack=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.seek_back",InputConstants.Type.KEYBOARD,0,category));
        KeyMapping layout=KeyMappingHelper.registerKeyMapping(new KeyMapping("key.shatsu_music.mini_layout",InputConstants.Type.KEYBOARD,0,category));
        KeyMapping[] shortcuts={open,quickSearch,openNowPlaying,lyricsToggle,miniToggle,miniInteraction,playPause,nextTrack,previousTrack,shuffle,repeat,autoplay,volumeUp,volumeDown,seekForward,seekBack,layout};
        ProviderSession playback=new ProviderSession();
        io.github.katsuraz.shatsu.api.NowPlaying.bind(playback);
        var lyricDisplay=new io.github.katsuraz.shatsu.lyrics.LyricDisplay();
        var acoustics=new io.github.katsuraz.shatsu.audio.AcousticProfile();
        var physics=new io.github.katsuraz.shatsu.audio.PhysicsSampler();
        var lyrics=new io.github.katsuraz.shatsu.lyrics.LyricsService(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/lyrics"));
        var library=new io.github.katsuraz.shatsu.library.MusicLibrary(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/library.json"));
        var protection=new io.github.katsuraz.shatsu.browser.AdProtection();
        Minecraft mc=Minecraft.getInstance();
        var albumTheme=new io.github.katsuraz.shatsu.ui.AlbumThemeController(mc);
        var songToast=new io.github.katsuraz.shatsu.ui.SongToast(mc,playback,lyricDisplay);
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(MOD_ID,"song_toast"),songToast::extract);
        var contextRules=new io.github.katsuraz.shatsu.core.ContextPlaylists(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/context-playlists.json"));
        var musicContext=new io.github.katsuraz.shatsu.ui.MusicContext();musicContext.register();long[] contextSample={0};
        var bookmarks=new io.github.katsuraz.shatsu.lyrics.LyricBookmarks(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/bookmarks.json"));
        var lyricsBox=new io.github.katsuraz.shatsu.ui.LyricsBoxHud(mc,playback,lyrics,lyricDisplay);
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementAfter(net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.SLEEP,Identifier.fromNamespaceAndPath(MOD_ID,"lyrics_box"),lyricsBox::extract);
        YoutubeMusicSearch search=new YoutubeMusicSearch(()->new McefTransport(mc::execute));
        var discovery=new io.github.katsuraz.shatsu.search.DiscoveryService(new YoutubeMusicSearch(()->new McefTransport(mc::execute)),net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/artist-covers.json"));
        var sequence=new io.github.katsuraz.shatsu.core.PlaylistSequence(playback,t->playback.selectTrack("youtube_music",t.id(),()->new io.github.katsuraz.shatsu.providers.youtube.YoutubeMusicProvider(new McefTransport(mc::execute,protection),t.id(),acoustics)));
        sequence.recommendations(()->{var s=playback.view().snapshot();if(s==null||s.track()==null)return java.util.List.of();var ranked=io.github.katsuraz.shatsu.search.DiscoveryService.recommendations(s.queue(),discovery.home().tracks(),library.view(),s.track().id());return io.github.katsuraz.shatsu.search.DiscoveryService.mixTracks(ranked,s.track().id(),40);});
        var sleep=new io.github.katsuraz.shatsu.core.SleepTimer();
        var queueMemory=new io.github.katsuraz.shatsu.core.QueueMemory(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/queue.json"));
        var stats=new io.github.katsuraz.shatsu.core.ListeningStats(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/listening.json"));
        sequence.onRecovery(r->stats.armRecovery(new io.github.katsuraz.shatsu.core.ListeningStats.Resume(r.track(),r.position()),r.generation(),System.nanoTime()));
        var mini=new io.github.katsuraz.shatsu.ui.MiniPlayerHud(mc,playback,sequence,lyricDisplay,()->{
            if(mc.gui.screen() instanceof SearchScreen screen)screen.showQuickNowPlaying();
            else if(mc.gui.screen()==null)mc.gui.setScreen(new SearchScreen(null,search,playback,protection,library,lyrics,discovery,lyricDisplay,acoustics,sequence,sleep,stats,queueMemory,bookmarks,contextRules,musicContext).quickNowPlayingMode());
        },()->{
            if(mc.gui.screen() instanceof SearchScreen screen)screen.showQuickQueue();
            else if(mc.gui.screen()==null)mc.gui.setScreen(new SearchScreen(null,search,playback,protection,library,lyrics,discovery,lyricDisplay,acoustics,sequence,sleep,stats,queueMemory,bookmarks,contextRules,musicContext).quickQueueMode());
        });
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementBefore(net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CHAT,Identifier.fromNamespaceAndPath(MOD_ID,"mini_player"),mini::extract);
        var settings=new io.github.katsuraz.shatsu.settings.SettingsStore(net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("shatsu_music/settings.json"));
        var saved=settings.load(new io.github.katsuraz.shatsu.settings.SettingsStore.Settings(1,lyricDisplay.preferences(),protection.view().enabled(),discovery.online(),acoustics.preset(),acoustics.mediaCompatibility(),lyricDisplay.albumSync().preferences()));
        lyricDisplay.restore(saved.lyrics());lyricDisplay.albumSync().restore(saved.albumSync());
        io.github.katsuraz.shatsu.ui.VanillaAlbumChrome.register(lyricDisplay);protection.setEnabled(saved.filter());discovery.setOnline(saved.predictions());acoustics.set(saved.audio());acoustics.mediaCompatibility(saved.mediaCompatible());
        var loader=net.fabricmc.loader.api.FabricLoader.getInstance();
        var updates=io.github.katsuraz.shatsu.core.UpdateService.start(loader.getConfigDir().resolve("shatsu_music/updates.properties"),loader.getModContainer(MOD_ID).orElseThrow().getMetadata().getVersion().getFriendlyString(),loader.getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString());
        long launch=System.nanoTime();boolean[] startupHandled={false};boolean[] wasInWorld={false};
        ClientTickEvents.END_CLIENT_TICK.register(game->{
            mini.tickInteractionMode();
            long now=System.nanoTime();var prefs=lyricDisplay.atmosphere();if(!startupHandled[0]){var observed=playback.view().snapshot();if(sequence.view().active()||observed!=null&&observed.track()!=null||game.gui.screen() instanceof io.github.katsuraz.shatsu.ui.BrowserWindow||game.gui.screen() instanceof SearchScreen)startupHandled[0]=true;else if(!prefs.startup())startupHandled[0]=true;else if(queueMemory.loaded()&&now-launch>=3_000_000_000L&&(!prefs.worldOnly()||game.level!=null)&&McefTransport.ready()){startupHandled[0]=true;queueMemory.restore(sequence,stats,now,prefs.resumePosition());}}
            queueMemory.tickVolume(playback,now);sequence.smartShuffle(lyricDisplay.extras().smartShuffle());boolean inWorld=game.level!=null&&game.player!=null;if(wasInWorld[0]&&!inWorld&&lyricDisplay.extras().pauseOnLeave()){var current=playback.view().snapshot();if(current!=null&&current.status()==io.github.katsuraz.shatsu.core.PlaybackModel.Status.PLAYING)playback.command(io.github.katsuraz.shatsu.core.PlaybackModel.Command.simple(io.github.katsuraz.shatsu.core.PlaybackModel.Capability.PAUSE));}wasInWorld[0]=inWorld;
            sleep.tick(playback,sequence);sequence.applySelectionModes();sequence.tick();var snapshot=playback.view().snapshot();albumTheme.tick(snapshot,lyricDisplay,now);sequence.observeRecent(snapshot);if(now>=contextSample[0]){contextSample[0]=now+1_000_000_000L;musicContext.sample(game,now);boolean idle=startupHandled[0]&&McefTransport.ready()&&library.view().ready()&&game.gui.screen()==null&&!sequence.view().active()&&(playback.idle()||snapshot!=null&&snapshot.track()!=null&&snapshot.track().providerId().equals("youtube_music")&&snapshot.status()==io.github.katsuraz.shatsu.core.PlaybackModel.Status.ENDED);contextRules.decide(musicContext.active(),now,idle).ifPresent(rule->library.playlist(rule.playlist()).ifPresent(p->{if(!p.tracks().isEmpty()){stats.cancelResume();sequence.start(p.name(),p.tracks().stream().limit(200).toList(),0);}}));}songToast.tick();queueMemory.observe(sequence,snapshot,System.nanoTime());library.observe(snapshot);lyrics.observe(snapshot);stats.observe(snapshot,System.nanoTime());stats.tickResume(playback,System.nanoTime());
            var activeScreen=game.gui.screen();
            acoustics.spectrumDemand((activeScreen instanceof SearchScreen||activeScreen instanceof io.github.katsuraz.shatsu.ui.AmbientScreen)&&!lyricDisplay.lightweight()&&!lyricDisplay.extras().budget().reduced()&&(lyricDisplay.extras().visualizer()!=3||lyricDisplay.extras().reactiveAccents()));
            boolean typing=activeScreen instanceof io.github.katsuraz.shatsu.ui.BrowserWindow
                ||activeScreen instanceof net.minecraft.client.gui.screens.ChatScreen
                ||activeScreen!=null&&activeScreen.getFocused() instanceof net.minecraft.client.gui.components.EditBox
                ||activeScreen instanceof SearchScreen screen&&screen.typingMusicText();
            if(typing)for(var key:shortcuts)while(key.consumeClick()){}
            int dv=0,ds=0;while(volumeUp.consumeClick())dv++;while(volumeDown.consumeClick())dv--;while(seekForward.consumeClick())ds++;while(seekBack.consumeClick())ds--;
            var cap=io.github.katsuraz.shatsu.core.PlaybackModel.Capability.VOLUME;
            if(snapshot!=null&&dv!=0&&snapshot.volume()>=0&&snapshot.capabilities().contains(cap)){int target=Math.max(0,Math.min(100,snapshot.volume()+dv*5));playback.command(io.github.katsuraz.shatsu.core.PlaybackModel.Command.volume(target)).ifPresent(ticket->queueMemory.rememberVolume(target));}
            if(snapshot!=null&&ds!=0&&snapshot.track()!=null&&snapshot.track().durationMs()>0&&snapshot.capabilities().contains(io.github.katsuraz.shatsu.core.PlaybackModel.Capability.SEEK))playback.command(io.github.katsuraz.shatsu.core.PlaybackModel.Command.seek(Math.max(0,Math.min(snapshot.track().durationMs(),playback.view().estimatedPositionMs()+ds*10000L))));
            while(layout.consumeClick())lyricDisplay.extras().cycleMiniLayout();
            while(shuffle.consumeClick()){if(snapshot==null||snapshot.track()==null||sequence.adopt(snapshot))sequence.toggleShuffle();}
            while(repeat.consumeClick()){if(snapshot==null||snapshot.track()==null||sequence.adopt(snapshot))sequence.cycleRepeat();}
            while(autoplay.consumeClick()){sequence.toggleAutoplay();}
            while(lyricsToggle.consumeClick())lyricDisplay.lyricsBox().toggle();
            while(miniToggle.consumeClick())lyricDisplay.toggleMiniPlayer();
            while(miniInteraction.consumeClick())mini.toggleInteractionMode();
            while(playPause.consumeClick()){if(snapshot!=null)playback.command(io.github.katsuraz.shatsu.core.PlaybackModel.Command.simple(snapshot.status()==io.github.katsuraz.shatsu.core.PlaybackModel.Status.PLAYING?io.github.katsuraz.shatsu.core.PlaybackModel.Capability.PAUSE:io.github.katsuraz.shatsu.core.PlaybackModel.Capability.PLAY));}
            while(nextTrack.consumeClick()){io.github.katsuraz.shatsu.core.TrackNavigation.move(playback,sequence,true);}
            while(previousTrack.consumeClick()){io.github.katsuraz.shatsu.core.TrackNavigation.move(playback,sequence,false);}
            if(acoustics.preset()!=io.github.katsuraz.shatsu.audio.AcousticProfile.Preset.OFF&&game.player!=null&&game.level!=null){
                var eye=game.player.blockPosition().above();
                boolean leafCanopy=false;
                for(int dy=0;dy<10;dy++){
                    var pos=eye.above(dy);
                    var state=game.level.getBlockState(pos);
                    if(state.is(net.minecraft.tags.BlockTags.LEAVES)){leafCanopy=true;break;}
                    if(state.isSolidRender(game.level,pos))break;
                }
                acoustics.environment(io.github.katsuraz.shatsu.audio.AcousticProfile.classifyEnvironment(
                    game.player.isUnderWater(),game.level.canSeeSky(eye),leafCanopy));
            }else acoustics.environment(io.github.katsuraz.shatsu.audio.AcousticProfile.Environment.OPEN);
            physics.update(game,acoustics,game.gui.screen() instanceof io.github.katsuraz.shatsu.ui.BrowserWindow||snapshot!=null&&snapshot.status()==io.github.katsuraz.shatsu.core.PlaybackModel.Status.PLAYING);
            settings.observe(new io.github.katsuraz.shatsu.settings.SettingsStore.Settings(1,lyricDisplay.preferences(),protection.view().enabled(),discovery.online(),acoustics.preset(),acoustics.mediaCompatibility(),lyricDisplay.albumSync().preferences()));
            while(quickSearch.consumeClick()){
                if(game.gui.screen()==null)game.gui.setScreen(new SearchScreen(null,search,playback,protection,library,lyrics,discovery,lyricDisplay,acoustics,sequence,sleep,stats,queueMemory,bookmarks,contextRules,musicContext).quickMode());
            }
            while(openNowPlaying.consumeClick()){
                if(game.gui.screen() instanceof SearchScreen screen)screen.showQuickNowPlaying();
                else if(game.gui.screen()==null){
                    mini.exitInteractionMode(false);
                    game.gui.setScreen(new SearchScreen(null,search,playback,protection,library,lyrics,discovery,lyricDisplay,acoustics,sequence,sleep,stats,queueMemory,bookmarks,contextRules,musicContext).quickNowPlayingMode());
                }
            }
            while(open.consumeClick()){
                if(game.gui.screen() instanceof SearchScreen s)s.onClose();
                else{
                    mini.exitInteractionMode(false);
                    game.gui.setScreen(new SearchScreen(game.gui.screen(),search,playback,protection,library,lyrics,discovery,lyricDisplay,acoustics,sequence,sleep,stats,queueMemory,bookmarks,contextRules,musicContext));
                }
            }
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(game->{albumTheme.close();updates.close();io.github.katsuraz.shatsu.api.NowPlaying.bind(null);mini.close();lyricsBox.close();bookmarks.close();contextRules.close();songToast.close();queueMemory.capture(sequence,playback.view().snapshot());queueMemory.close();search.close();playback.close();library.close();stats.close();lyrics.close();discovery.close();settings.observe(new io.github.katsuraz.shatsu.settings.SettingsStore.Settings(1,lyricDisplay.preferences(),protection.view().enabled(),discovery.online(),acoustics.preset(),acoustics.mediaCompatibility(),lyricDisplay.albumSync().preferences()));settings.close();});
        LOGGER.info("Shatsu native search preview initialized; press F8 or change Open Shatsu Music in Controls. MCEF present: {}",McefTransport.available());
    }
}
