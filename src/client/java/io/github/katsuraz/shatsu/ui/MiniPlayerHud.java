package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.core.*;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

public final class MiniPlayerHud {
    private final Minecraft mc;private final ProviderSession playback;private final LyricDisplay settings;
    public MiniPlayerHud(Minecraft mc,ProviderSession playback,LyricDisplay settings){this.mc=mc;this.playback=playback;this.settings=settings;}
    public void extract(GuiGraphicsExtractor g,DeltaTracker delta){
        if(!settings.miniPlayer()||mc.player==null||mc.gui.screen()!=null||mc.gui.hud.isHidden()||g.guiWidth()<170)return;
        var view=playback.view();var s=view.snapshot();if(s==null||s.track()==null)return;
        int w=settings.miniWidth(g.guiWidth()),x=settings.miniX(g.guiWidth(),w),y=settings.miniY(g.guiHeight(),38),r=x+w;
        int a=settings.miniAlpha();g.fillGradient(x,y,r,y+38,(a<<24)|(settings.themeBackground()&0xffffff),((Math.max(40,a-23))<<24)|0x1a1525);
        g.fill(x+2,y+1,r-2,y+2,0x55e2c8ff);
        String symbol=s.status()==Status.PLAYING?"♪":s.status()==Status.BUFFERING?"…":s.status()==Status.ERROR?"!":"II";
        g.text(mc.font,symbol,x+6,y+7,0xff000000|settings.color(),true);
        g.text(mc.font,trim(s.track().title(),w-28),x+21,y+5,0xfff6edff,true);
        g.text(mc.font,trim(s.track().artist(),w-28),x+21,y+16,0xffcabada,false);
        g.fill(x+6,y+31,r-6,y+34,0x99624c79);
        if(s.track().durationMs()>0){int length=(int)Math.round((w-12)*Math.max(0,Math.min(1,view.estimatedPositionMs()/(double)s.track().durationMs())));if(length>0)g.fill(x+6,y+31,x+6+length,y+34,0xff000000|settings.color());}
    }
    private String trim(String s,int width){return mc.font.width(s)<=width?s:mc.font.plainSubstrByWidth(s,Math.max(0,width-mc.font.width("…")))+"…";}
}
