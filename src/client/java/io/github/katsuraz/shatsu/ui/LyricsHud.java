package io.github.katsuraz.shatsu.ui;

import io.github.katsuraz.shatsu.core.ProviderSession;
import io.github.katsuraz.shatsu.core.PlaybackModel.Status;
import io.github.katsuraz.shatsu.lyrics.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.DeltaTracker;

/** Lightweight screen-space floating lyrics; no world/shader or audio pipeline changes. */
public final class LyricsHud {
    private final Minecraft mc;
    private final ProviderSession playback;
    private final LyricsService lyrics;
    private final LyricDisplay display;
    private String track="";
    private int lastLine=-2;
    private long changed;
    public LyricsHud(Minecraft mc,ProviderSession playback,LyricsService lyrics,LyricDisplay display){
        this.mc=mc;this.playback=playback;this.lyrics=lyrics;this.display=display;
    }
    public void extract(GuiGraphicsExtractor g,DeltaTracker delta){
        if(!display.hud()||mc.player==null||mc.gui.screen()!=null||mc.gui.hud.isHidden())return;
        var v=playback.view();var s=v.snapshot();var l=lyrics.view();
        if(s==null||s.track()==null||s.status()!=Status.PLAYING&&s.status()!=Status.PAUSED||
           l.state()!=LyricsService.State.SYNCED||!l.trackKey().equals(LyricsService.key(s.track())))return;
        long position=Math.max(0,v.estimatedPositionMs()+display.offset());
        int active=LrcLyrics.active(l.lines(),position);
        if(active<0)return;
        String line=trim(l.lines().get(active).text(),Math.max(10,g.guiWidth()-32));
        if(line.isBlank())return;
        long now=System.nanoTime();
        if(!track.equals(l.trackKey())||active!=lastLine){track=l.trackKey();lastLine=active;changed=now;}
        double ease=1-Math.pow(1-Math.max(0,Math.min(1,(now-changed)/200_000_000.0)),3);
        int center=g.guiWidth()/2,y=Math.max(16,(int)(g.guiHeight()*display.elevation()))+(int)Math.round((1-ease)*4);
        int alpha=Math.max(30,(int)(255*ease));
        int x=center-mc.font.width(line)/2;
        String prefix=LrcLyrics.prefix(line,l.lines(),active,position);
        int fade=Math.min(110,alpha/2);
        int half=Math.min(g.guiWidth()/2-4,Math.max(35,mc.font.width(line)/2+13));
        g.fillGradient(center-half,y-5,center+half,y+14,(fade<<24)|0x1b132b,0x001b132b);
        g.text(mc.font,line,x,y,(alpha<<24)|0xe8dff7,true);
        if(!prefix.isEmpty())g.text(mc.font,prefix,x,y,(alpha<<24)|display.color(),true);
        if(active+1<l.lines().size()){
            String next=trim(l.lines().get(active+1).text(),Math.max(10,g.guiWidth()-32));
            if(!next.isBlank())g.text(mc.font,next,center-mc.font.width(next)/2,y+14,0xaab9a9d0,true);
        }
    }
    private String trim(String value,int width){
        if(mc.font.width(value)<=width)return value;
        return mc.font.plainSubstrByWidth(value,Math.max(0,width-mc.font.width("…")))+"…";
    }
}
