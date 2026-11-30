package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.core.ProviderSession;
import io.github.katsuraz.shatsu.core.VisualMotion;
import io.github.katsuraz.shatsu.core.PlaybackModel.*;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import io.github.katsuraz.shatsu.artwork.Artwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Track-confirmed themed notification with bounded placement; no additional playback session. */
public final class SongToast implements AutoCloseable {
    private final Minecraft mc;private final ProviderSession playback;private final LyricDisplay settings;private final HudCover cover;private String last="";private long shown;private Track track;
    public SongToast(Minecraft mc,ProviderSession playback,LyricDisplay settings){this.mc=mc;this.playback=playback;this.settings=settings;cover=new HudCover(mc);}
    public void tick(){var s=playback.view().snapshot();if(s==null||s.track()==null||s.status()!=Status.PLAYING)return;String id=s.track().providerId()+":"+s.track().id();if(id.equals(last))return;last=id;if(settings.extras().songToast()){shown=System.nanoTime();track=s.track();}}
    private static boolean intersects(int x,int y,int w,int h,int bx,int by,int bw,int bh){return x<bx+bw&&x+w>bx&&y<by+bh&&y+h>by;}
    public void extract(GuiGraphicsExtractor g,DeltaTracker delta){
        if(!settings.extras().songToast()||track==null||mc.player==null||mc.gui.screen()!=null||mc.gui.hud.isHidden())return;
        double age=(System.nanoTime()-shown)/1e9;if(age>=4.5||age<0)return;int sw=g.guiWidth(),sh=g.guiHeight(),w=Math.min(196,sw-16),h=42;if(w<100)return;
        int target=sw-w-8,y=8;var box=settings.lyricsBox().bounds(sw,sh);var mini=settings.miniBounds(sw,sh);int mw=mini.width(),mh=mini.height(),mx=mini.x(),my=mini.y();
        for(int i=0;i<3;i++){int old=y;if(settings.lyricsBox().enabled()&&intersects(target,y,w,h,box.x(),box.y(),box.width(),box.height()))y=box.y()+box.height()+5;if(settings.miniPlayer()&&intersects(target,y,w,h,mx,my,mw,mh))y=my+mh+5;if(old==y)break;}
        if(y+h>sh-35)return;boolean animate=settings.animate()&&!settings.extras().budget().reduced();double f=animate?VisualMotion.ease(Math.min(age/.28,(4.5-age)/.3)):1;int x=target+(int)Math.round((1-f)*(w+8));var appearance=settings.lyricsBox().appearance();int accent=appearance.accent(settings),bg=appearance.background(settings);
        g.enableScissor(0,0,sw,sh);try{
            int a=appearance.independent()?appearance.alpha(settings):238;if(a>0)MenuChrome.round(g,x,y,x+w,y+h,(a<<24)|(bg&0xffffff));if(a>0&&(!appearance.independent()||appearance.gradient(settings)))g.fillGradient(x+3,y+3,x+w-3,y+h-3,0x99000000|(Artwork.mix(bg,accent,.18f)&0xffffff),0x22000000|(bg&0xffffff));g.fill(x+4,y+5,x+6,y+h-5,accent);cover.draw(g,track,x+10,y+6,29,animate,bg);
            text(g,"NOW PLAYING",x+45,y+5,w-50,accent);text(g,track.title(),x+45,y+16,w-50,0xfff7f2fb);text(g,track.artist(),x+45,y+27,w-50,0xffd5cbe0);
            int elapsed=(int)Math.round((w-12)*Math.max(0,1-age/4.5));if(elapsed>0)g.fill(x+6,y+h-2,x+6+elapsed,y+h-1,accent);
        }finally{g.disableScissor();}
    }
    private void text(GuiGraphicsExtractor g,String s,int x,int y,int w,int color){int font=settings.lyricsBox().appearance().font(settings);var c=MenuTypography.component(s,font);if(mc.font.width(c)>w){int lo=0,hi=s.codePointCount(0,s.length());while(lo<hi){int mid=(lo+hi+1)/2;String q=s.substring(0,s.offsetByCodePoints(0,mid))+"…";if(mc.font.width(MenuTypography.component(q,font))<=w)lo=mid;else hi=mid-1;}c=MenuTypography.component(lo==0?"":s.substring(0,s.offsetByCodePoints(0,lo))+"…",font);}g.text(mc.font,c,x,y,color,false);}
    @Override public void close(){cover.close();}
}
