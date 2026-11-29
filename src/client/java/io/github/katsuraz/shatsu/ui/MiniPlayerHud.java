package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.core.*;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

public final class MiniPlayerHud {
    private final Minecraft mc;private final ProviderSession playback;private final LyricDisplay settings;
    private final HudCover cover;
    public MiniPlayerHud(Minecraft mc,ProviderSession playback,LyricDisplay settings){this.mc=mc;this.playback=playback;this.settings=settings;this.cover=new HudCover(mc);}
    public void close(){cover.close();}
    public void extract(GuiGraphicsExtractor g,DeltaTracker delta){
        if(!settings.miniPlayer()||mc.player==null||mc.gui.screen()!=null||mc.gui.hud.isHidden()||g.guiWidth()<170)return;
        var view=playback.view();var s=view.snapshot();if(s==null||s.track()==null)return;
        int w=settings.miniWidth(g.guiWidth()),x=settings.miniX(g.guiWidth(),w),y=settings.miniY(g.guiHeight(),38),r=x+w;
        int a=settings.miniAlpha();g.fillGradient(x,y,r,y+38,(a<<24)|(settings.themeBackground()&0xffffff),((Math.max(40,a-23))<<24)|(io.github.katsuraz.shatsu.artwork.Artwork.mix(settings.themeBackground(),0xff101016,.40f)&0xffffff));
        g.fill(x+6,y+1,r-6,y+2,0x55000000|(settings.color()&0xffffff));
        String symbol=s.status()==Status.PLAYING?"♪":s.status()==Status.BUFFERING?"…":s.status()==Status.ERROR?"!":"II";
        int side=settings.miniArt(),size=Math.min(27,settings.artPixels());
        if(w<96)side=0;
        int tx=x+21,tw=w-28;
        if(side!=0){cover.draw(g,s.track(),side==1?x+5:r-size-5,y+2,size,settings.animate(),settings.themeBackground());tx=side==1?x+size+10:x+6;tw=w-size-16;}
        else g.text(mc.font,symbol,x+6,y+7,0xff000000|settings.color(),true);
        g.text(mc.font,trim(s.track().title(),tw),tx,y+5,0xfff6f4f8,true);
        g.text(mc.font,trim(s.track().artist(),tw),tx,y+16,0xffc3c0cc,false);
        g.fill(x+6,y+31,r-6,y+34,0x66000000|(settings.color()&0xffffff));
        if(s.track().durationMs()>0){int length=(int)Math.round((w-12)*Math.max(0,Math.min(1,view.estimatedPositionMs()/(double)s.track().durationMs())));if(length>0)g.fill(x+6,y+31,x+6+length,y+34,0xff000000|settings.color());}
    }
    private String trim(String s,int width){return mc.font.width(s)<=width?s:mc.font.plainSubstrByWidth(s,Math.max(0,width-mc.font.width("…")))+"…";}
}
