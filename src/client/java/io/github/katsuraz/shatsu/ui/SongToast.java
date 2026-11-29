package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.core.ProviderSession;
import io.github.katsuraz.shatsu.core.PlaybackModel.*;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Track-confirmed, optional notification. Never opens a new browser. */
public final class SongToast implements AutoCloseable{
    private final Minecraft mc;private final ProviderSession playback;private final LyricDisplay settings;private final HudCover cover;private String last="";private long shown;private Track track;
    public SongToast(Minecraft mc,ProviderSession playback,LyricDisplay settings){this.mc=mc;this.playback=playback;this.settings=settings;cover=new HudCover(mc);}
    public void tick(){var s=playback.view().snapshot();if(s==null||s.track()==null||s.status()!=Status.PLAYING)return;String id=s.track().providerId()+":"+s.track().id();if(id.equals(last))return;last=id;if(settings.extras().songToast()){shown=System.nanoTime();track=s.track();}}
    public void extract(GuiGraphicsExtractor g,DeltaTracker delta){if(!settings.extras().songToast()||track==null||mc.player==null||mc.gui.screen()!=null||mc.gui.hud.isHidden())return;double age=(System.nanoTime()-shown)/1e9;if(age>=4.5)return;int w=Math.min(184,g.guiWidth()-16);if(w<90)return;double f=settings.animate()?Math.min(1,Math.min(age/.28,(4.5-age)/.3)):1;int x=g.guiWidth()-w-8+(int)((1-f)*w),y=8;var box=settings.lyricsBox().bounds(g.guiWidth(),g.guiHeight());if(settings.lyricsBox().enabled()&&box.x()+box.width()>x&&box.y()<y+36&&box.y()+box.height()>y)y=box.y()+box.height()+5;if(y+38>g.guiHeight()-35)return;g.enableScissor(0,0,g.guiWidth(),g.guiHeight());try{g.fillGradient(x,y,x+w,y+36,0xee22202b,0xee181821);g.fill(x,y,x+2,y+36,0xff000000|settings.color());cover.draw(g,track,x+6,y+5,26,settings.animate(),settings.themeBackground());g.text(mc.font,trim(track.title(),w-43),x+38,y+7,0xfff7f2fb,true);g.text(mc.font,trim(track.artist(),w-43),x+38,y+20,0xffd5cbe0,false);}finally{g.disableScissor();}}
    private String trim(String s,int w){return mc.font.width(s)<=w?s:mc.font.plainSubstrByWidth(s,Math.max(0,w-7))+"…";}
    @Override public void close(){cover.close();}
}
