package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.core.*;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

public final class MiniPlayerHud {
    private final Minecraft mc;private final ProviderSession playback;private final LyricDisplay settings;
    private final HudCover cover;private final MarqueeText marquee=new MarqueeText();
    public MiniPlayerHud(Minecraft mc,ProviderSession playback,LyricDisplay settings){this.mc=mc;this.playback=playback;this.settings=settings;this.cover=new HudCover(mc);}
    public void close(){cover.close();}
    public void extract(GuiGraphicsExtractor g,DeltaTracker delta){
        if(!settings.miniPlayer()||mc.player==null||mc.gui.screen()!=null||mc.gui.hud.isHidden()||g.guiWidth()<170)return;
        var view=playback.view();var s=view.snapshot();if(s==null||s.track()==null)return;
        render(g,s.track(),s.status(),view.estimatedPositionMs());
    }
    public void preview(GuiGraphicsExtractor g){
        var view=playback.view();var s=view.snapshot();
        if(s!=null&&s.track()!=null)render(g,s.track(),s.status(),view.estimatedPositionMs());
        else render(g,new Track("preview","preview","Midnight Reverie","Shatsu preview",240000),Status.PLAYING,96000);
    }
    private void render(GuiGraphicsExtractor g,Track track,Status status,long position){
        var bounds=settings.miniBounds(g.guiWidth(),g.guiHeight());
        int x=bounds.x(),y=bounds.y(),w=bounds.width(),h=bounds.height(),r=x+w,b=y+h,layout=bounds.layout();if(w<64||h<24)return;
        var appearance=settings.lyricsBox().appearance();
        String art=cover.prepare(track);settings.menuLook().update(settings,art,cover.palette(),cover.accent(),System.nanoTime());appearance.updateAlbum(settings,art,cover.palette(),cover.accent(),System.nanoTime());int bg=appearance.background(settings),accent=appearance.accent(settings);
        int a=appearance.alpha(settings);
        if(a>0){int lower=Math.max(0,a-23);if(!appearance.gradient(settings))MenuChrome.round(g,x,y,r,b,(a<<24)|(bg&0xffffff));else g.fillGradient(x,y,r,b,(a<<24)|(bg&0xffffff),(lower<<24)|(io.github.katsuraz.shatsu.artwork.Artwork.mix(bg,appearance.end(settings),.75f)&0xffffff));}
        if(appearance.surface(settings)==2&&a>0){g.fill(x,y,r,y+1,accent);g.fill(x,b-1,r,b,accent);g.fill(x,y,x+1,b,accent);g.fill(r-1,y,r,b,accent);}
        String symbol=status==Status.PLAYING?"♪":status==Status.BUFFERING?"…":status==Status.ERROR?"!":"II";
        int side=settings.miniArt(),size=Math.min(layout==2?46:layout==1?16:27,layout==2?Math.max(22,w/3):settings.artPixels());
        if(layout==2&&side==0)side=1;if(w<96&&layout!=2)side=0;
        int bar=b-7,contentTop=y+3,contentBottom=bar-2,lines=layout==1?9:layout==2?31:20;int tx=x+21,tw=w-28,ty=contentTop+Math.max(0,(contentBottom-contentTop-lines)/2);size=Math.min(size,Math.max(1,contentBottom-contentTop));
        if(side!=0){int ax=side==1?x+5:r-size-5,ay=contentTop+Math.max(0,(contentBottom-contentTop-size)/2);if("preview".equals(track.providerId())){MenuChrome.round(g,ax,ay,ax+size,ay+size,io.github.katsuraz.shatsu.artwork.Artwork.mix(bg,accent,.35f));g.text(mc.font,"♪",ax+size/2-3,ay+size/2-4,accent,true);}else cover.draw(g,track,ax,ay,size,settings.animate(),bg);tx=side==1?x+size+10:x+6;tw=w-size-16;}
        else g.text(mc.font,symbol,x+6,ty,accent,true);
        marquee.draw(g,mc.font,v->MenuTypography.component(v,appearance.font(settings)),track.title(),tx,ty,tw,appearance.lyric(settings,0,100),true,false,settings.animate());
        if(layout!=1)marquee.draw(g,mc.font,v->MenuTypography.component(v,appearance.font(settings)),track.artist(),tx,ty+11,tw,appearance.lyric(settings,1,100),false,false,settings.animate());
        if(layout==2)g.text(mc.font,caption(clock(position)+" / "+clock(track.durationMs()),Math.max(1,tw)),tx,ty+22,accent,false);
        g.fill(x+6,bar,r-6,bar+3,0x66000000|(accent&0xffffff));
        if(track.durationMs()>0){int length=(int)Math.round((w-12)*Math.max(0,Math.min(1,position/(double)track.durationMs())));if(length>0)g.fill(x+6,bar,x+6+length,bar+3,accent);}
    }
    private static String clock(long ms){if(ms<0)return "--:--";long sec=ms/1000;return (sec/60)+":"+String.format(java.util.Locale.ROOT,"%02d",sec%60);}
    private net.minecraft.network.chat.Component caption(String s,int w){var ap=settings.lyricsBox().appearance();int font=ap.font(settings);int lo=0,hi=s.codePointCount(0,s.length());if(mc.font.width(MenuTypography.component(s,font))<=w)return MenuTypography.component(s,font);while(lo<hi){int m=(lo+hi+1)/2;if(mc.font.width(MenuTypography.component(s.substring(0,s.offsetByCodePoints(0,m))+"…",font))<=w)lo=m;else hi=m-1;}return MenuTypography.component(lo==0?"":s.substring(0,s.offsetByCodePoints(0,lo))+"…",font);}
    private String trim(String s,int width){return mc.font.width(s)<=width?s:mc.font.plainSubstrByWidth(s,Math.max(0,width-mc.font.width("…")))+"…";}
}
