package io.github.katsuraz.shatsu.ui;

import io.github.katsuraz.shatsu.core.ProviderSession;
import io.github.katsuraz.shatsu.core.PlaybackModel.Status;
import io.github.katsuraz.shatsu.lyrics.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.DeltaTracker;

/** Lightweight screen-space floating lyrics; no world/shader or audio pipeline changes. */
public final class LyricsHud {
    private final Minecraft mc;
    private final ProviderSession playback;
    private final LyricsService lyrics;
    private final LyricDisplay display;
    private int lastLine=-2;
    private final HudCover cover;
    private long changed;
    private Object source;
    private String outgoing="",current="";
    public LyricsHud(Minecraft mc,ProviderSession playback,LyricsService lyrics,LyricDisplay display){
        this.mc=mc;this.playback=playback;this.lyrics=lyrics;this.display=display;this.cover=new HudCover(mc);
    }
    public void close(){cover.close();}
    public void extract(GuiGraphics g,DeltaTracker delta){
        if(!display.hud()||mc.player==null||mc.screen!=null||mc.options.hideGui){source=null;outgoing="";return;}
        var v=playback.view();var s=v.snapshot();var l=lyrics.view();
        if(s==null||s.track()==null||s.status()!=Status.PLAYING&&s.status()!=Status.PAUSED||
           l.state()!=LyricsService.State.SYNCED||!l.trackKey().equals(LyricsService.key(s.track()))){source=null;outgoing="";return;}
        long position=Math.max(0,v.estimatedPositionMs()+display.offset());
        int active=LrcLyrics.active(l.lines(),position);
        if(active<0){source=null;outgoing="";return;}
        int side=display.lyricArt(),art=display.artPixels(),reserve=side==0?0:art+8;
        if(g.guiWidth()<110||g.guiHeight()<65){side=0;reserve=0;}
        String line=trim(l.lines().get(active).drawString(),Math.max(10,g.guiWidth()-32-reserve));
        if(line.isBlank()){source=null;outgoing="";return;}
        long now=System.nanoTime();
        if(source!=l||active!=lastLine){
            outgoing=source==l&&active==lastLine+1&&display.animate()?current:"";
            current=line;source=l;lastLine=active;changed=now;
        }
        double ease=display.animate()?1-Math.pow(1-Math.max(0,Math.min(1,(now-changed)/(double)display.transitionNanos())),3):1;
        int projected=display.projectedY(g.guiHeight());if(projected<0)return;
        String next=display.nextLine()&&active+1<l.lines().size()?trim(l.lines().get(active+1).drawString(),Math.max(10,g.guiWidth()-32-reserve)):"";
        int center=g.guiWidth()/2+(side==1?reserve/2:side==2?-reserve/2:0),y=projected+(int)Math.round((1-ease)*4);
        String title=switch(display.hudHeader()){case 1->"";case 2->s.track().title();case 3->s.track().title()+" • "+s.track().artist();default->"Playing now: "+s.track().title();};
        title=trim(title,Math.max(10,g.guiWidth()-32-reserve));
        if(!title.isBlank()){g.drawString(mc.font,title,center-mc.font.width(title)/2,Math.max(2,projected-24),0xff000000|display.color(),true);}
        int textWidth=Math.max(mc.font.width(title),Math.max(mc.font.width(line),mc.font.width(next)));
        if(side!=0){int ax=side==1?center-textWidth/2-art-6:center+textWidth/2+6;cover.draw(g,s.track(),ax,Math.max(1,y+(next.isBlank()?9:22)/2-art/2),art,display.animate(),display.themeBackground());}
        int alpha=Math.max(8,(int)(255*ease));
        int background=display.themeBackground()&0xffffff;
        int muted=io.github.katsuraz.shatsu.artwork.Artwork.mix(0xffd4d0dc,0xff000000|display.color(),.25f)&0xffffff;
        if(!outgoing.isEmpty()&&ease<.99){int a=(int)(140*(1-ease));if(a>=8)g.drawString(mc.font,outgoing,center-mc.font.width(outgoing)/2,projected-12-(int)(ease*5),(a<<24)|muted,true);}
        int x=center-mc.font.width(line)/2;
        int fade=Math.min(110,alpha/2);
        int half=Math.min(g.guiWidth()/2-4,Math.max(35,mc.font.width(line)/2+13));
        if(display.glow())g.fillGradient(center-half,y-5,center+half,y+14,(fade<<24)|background,background);
        KaraokeText.draw(g,mc.font,line,x,y,(alpha<<24)|0xf4f2f7,(alpha<<24)|display.color(),display.glow(),l.lines(),active,position);
        if(display.nextLine()&&active+1<l.lines().size()){
            if(!next.isBlank()&&alpha>=16)g.drawString(mc.font,next,center-mc.font.width(next)/2,y+14,(Math.min(160,alpha*160/255)<<24)|muted,true);
        }
    }
    private String trim(String value,int width){
        if(mc.font.width(value)<=width)return value;
        return mc.font.plainSubstrByWidth(value,Math.max(0,width-mc.font.width("…")))+"…";
    }
}
