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
        var appearance=settings.lyricsBox().appearance();boolean independent=appearance.independent();int bg=independent?appearance.background(settings):settings.themeBackground();int accent=independent?appearance.accent(settings):0xff000000|settings.color();int a=independent?appearance.alpha(settings):settings.miniAlpha();if(a>0)g.fillGradient(x,y,r,y+38,(a<<24)|(bg&0xffffff),((Math.max(40,a-23))<<24)|(io.github.katsuraz.shatsu.artwork.Artwork.mix(bg,0xff101016,.40f)&0xffffff));
        if(independent&&appearance.surface(settings)==2&&a>0){g.fill(x,y,r,y+1,accent);g.fill(x,y+37,r,y+38,accent);g.fill(x,y,x+1,y+38,accent);g.fill(r-1,y,r,y+38,accent);}
        g.fill(x+6,y+1,r-6,y+2,0x55000000|(accent&0xffffff));
        String symbol=s.status()==Status.PLAYING?"♪":s.status()==Status.BUFFERING?"…":s.status()==Status.ERROR?"!":"II";
        int side=settings.miniArt(),size=Math.min(27,settings.artPixels());
        if(w<96)side=0;
        int tx=x+21,tw=w-28;
        if(side!=0){cover.draw(g,s.track(),side==1?x+5:r-size-5,y+2,size,settings.animate(),bg);tx=side==1?x+size+10:x+6;tw=w-size-16;}
        else g.text(mc.font,symbol,x+6,y+7,accent,true);
        g.text(mc.font,caption(s.track().title(),tw),tx,y+5,0xfff6f4f8,true);
        g.text(mc.font,caption(s.track().artist(),tw),tx,y+16,0xffc3c0cc,false);
        g.fill(x+6,y+31,r-6,y+34,0x66000000|(accent&0xffffff));
        if(s.track().durationMs()>0){int length=(int)Math.round((w-12)*Math.max(0,Math.min(1,view.estimatedPositionMs()/(double)s.track().durationMs())));if(length>0)g.fill(x+6,y+31,x+6+length,y+34,accent);}
    }
    private net.minecraft.network.chat.Component caption(String s,int w){var ap=settings.lyricsBox().appearance();if(!ap.independent())return net.minecraft.network.chat.Component.literal(trim(s,w));int font=ap.font(settings);int lo=0,hi=s.codePointCount(0,s.length());if(mc.font.width(MenuTypography.component(s,font))<=w)return MenuTypography.component(s,font);while(lo<hi){int m=(lo+hi+1)/2;if(mc.font.width(MenuTypography.component(s.substring(0,s.offsetByCodePoints(0,m))+"…",font))<=w)lo=m;else hi=m-1;}return MenuTypography.component(lo==0?"":s.substring(0,s.offsetByCodePoints(0,lo))+"…",font);}
    private String trim(String s,int width){return mc.font.width(s)<=width?s:mc.font.plainSubstrByWidth(s,Math.max(0,width-mc.font.width("…")))+"…";}
}
