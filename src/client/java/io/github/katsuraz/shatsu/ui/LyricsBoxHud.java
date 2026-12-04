package io.github.katsuraz.shatsu.ui;

import io.github.katsuraz.shatsu.core.*;
import io.github.katsuraz.shatsu.lyrics.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import java.util.List;

/** Detached scrolling lyrics panel. No world geometry or decorative renderer. */
public final class LyricsBoxHud implements AutoCloseable {
    private final Minecraft mc;private final ProviderSession playback;private final LyricsService lyrics;private final LyricDisplay display;private final HudCover cover;
    private final LyricMotion motion=new LyricMotion();private long frame,fallbackFrame;private double fallbackAngle;private String fallbackTrack="";
    private static final List<LrcLyrics.Line> SAMPLE=List.of(new LrcLyrics.Line(0,"Underneath the quiet sky"),new LrcLyrics.Line(3000,"Hold on to this moment"),new LrcLyrics.Line(6000,"We could stay here forever"),new LrcLyrics.Line(10000,"Until the morning comes"),new LrcLyrics.Line(14000,"Never let this feeling go"));
    public LyricsBoxHud(Minecraft mc,ProviderSession playback,LyricsService lyrics,LyricDisplay display){this.mc=mc;this.playback=playback;this.lyrics=lyrics;this.display=display;cover=new HudCover(mc);}
    @Override public void close(){cover.close();}
    public void extract(GuiGraphicsExtractor g,DeltaTracker delta){var p=display.lyricsBox();if(!p.enabled()||mc.player==null||mc.gui.screen()!=null||mc.gui.hud.isHidden()&&!p.showWhenHidden())return;render(g,false);}
    private int ink(int slot,int alpha){return display.lyricsBox().appearance().lyric(display,slot,alpha);}
    private net.minecraft.network.chat.Component text(String s){return MenuTypography.component(s,display.lyricsBox().appearance().font(display));}
    private int width(String s){return mc.font.width(text(s));}
    private float fit(String s,float requested,int available){return io.github.katsuraz.shatsu.lyrics.LyricsFit.scale(requested,width(s),available);}
    private int visibleInk(int slot,int opacity,int bg){int c=ink(slot,opacity);if(slot<=3&&!display.lyricsBox().appearance().customLyric(slot)&&!( display.lyricsBox().appearance().colorMode()==0&&display.lyricStudio().customPalette())){int rgb=io.github.katsuraz.shatsu.lyrics.LyricsFit.readable(c,bg,slot==0||slot==3?4.5:3.0);return (c&0xff000000)|(rgb&0xffffff);}return c;}
    private String trim(String s,int max){if(width(s)<=max)return s;int l=0,r=s.codePointCount(0,s.length());while(l<r){int m=(l+r+1)/2;if(width(s.substring(0,s.offsetByCodePoints(0,m))+"…")<=max)l=m;else r=m-1;}return l==0?"":s.substring(0,s.offsetByCodePoints(0,l))+"…";}
    private void draw(GuiGraphicsExtractor g,String s,int x,int y,int color,boolean shadow){if(color>>>24<4)return;var t=text(s);var p=display.atmosphere();if(p.shadow()>=2){int shade=tint(p.shadow()==2?0xff101016:display.lyricsBox().appearance().accent(display),Math.min(140,color>>>24));g.text(mc.font,t,x-1,y+1,shade,false);g.text(mc.font,t,x+1,y+1,shade,false);}g.text(mc.font,t,x,y,color,shadow||p.shadow()>0);}
    private static int tint(int c,int a){return a<<24|(c&0xffffff);}
    private void round(GuiGraphicsExtractor g,int x,int y,int r,int b,int c){MenuChrome.round(g::fill,x,y,r,b,3,c);}
    public void render(GuiGraphicsExtractor g,boolean preview){render(g,preview,false);}
    public void render(GuiGraphicsExtractor g,boolean preview,boolean forceSample){
        var p=display.lyricsBox();var l=lyrics.displayView(display.lyricsBox().variant());var v=playback.view();var snap=v.snapshot();boolean actual=!forceSample&&snap!=null&&snap.track()!=null&&l.state()==LyricsService.State.SYNCED&&l.trackKey().equals(LyricsService.key(snap.track()))&&!l.lines().isEmpty();
        boolean hasTrack=!forceSample&&snap!=null&&snap.track()!=null;if(!hasTrack&&!preview)return;var lines=actual?l.lines():preview?SAMPLE:List.<LrcLyrics.Line>of();long pos=actual?Math.max(0,v.estimatedPositionMs()+lyrics.offset(display.offset())):display.animate()?(System.nanoTime()/1_000_000L)%18000:7850;int active=LrcLyrics.active(lines,pos);boolean gap=actual&&LrcLyrics.instrumentalGap(lines,active,pos);String waiting=preview?"":LyricWaiting.label(l,hasTrack&&l.trackKey().equals(LyricsService.key(snap.track())),active,gap);
        var look=display.menuLook();var atmosphere=display.atmosphere();var track=hasTrack?snap.track():null;String art=cover.prepare(track);
        var b=p.bounds(g.guiWidth(),g.guiHeight());int x=b.x(),y=b.y(),r=x+b.width(),bottom=y+b.height();var appearance=p.appearance();int a=p.backgroundAlpha(),bg=appearance.background(display),accent=appearance.accent(display);
        MenuChrome.hudCard(g,display,x,y,r,bottom,a);
        int header=p.title()?p.artwork()?27:18:5;
        if(p.title()){
            String title=hasTrack?snap.track().title():"Lyrics preview";
            int tx=x+7,badgeWidth=p.artwork()&&r-x>=180?46:0;
            if(p.artwork()){
                MenuChrome.round(g::fill,x+4,y+3,x+26,y+25,5,tint(accent,72));
                if(hasTrack)cover.draw(g,snap.track(),x+5,y+4,19,display.animate(),bg);
                else{g.fill(x+5,y+4,x+24,y+23,tint(accent,90));MenuChrome.musicNote(g,x+14,y+13,12,accent);}
                tx=x+30;
            }
            int titleRight=r-6-badgeWidth-(badgeWidth>0?5:0);
            float titleScale=fit(title,1,Math.max(1,titleRight-tx));
            var titlePose=g.pose();titlePose.pushMatrix();titlePose.translate(tx,y+5);titlePose.scale(titleScale,titleScale);
            try{draw(g,title,0,0,visibleInk(0,100,bg),true);}finally{titlePose.popMatrix();}
            if(p.artwork())draw(g,"LYRICS",tx,y+15,visibleInk(1,78,bg),false);
            if(badgeWidth>0){
                int bx=r-6-badgeWidth;
                MenuChrome.round(g::fill,bx,y+6,r-6,y+20,5,tint(accent,48));
                String badge=preview?"PREVIEW":actual?"SYNCED":hasTrack?"WAITING":"READY";
                draw(g,badge,bx+(badgeWidth-width(badge))/2,y+9,visibleInk(1,96,bg),false);
            }
            g.fill(x+6,y+header-2,r-6,y+header-1,tint(accent,65));
        }
        int start=y+header,end=bottom-4;if(end<=start)return;if(!preview&&hasTrack&&p.fallback()!=3&&l.trackKey().equals(LyricsService.key(track))&&LyricsBoxSettings.missingLyrics(l.state())){drawFallback(g,track,snap.status(),x+4,start,r-4,end,bg,accent);motion.reset();return;}if(!waiting.isEmpty()){int cy=(start+end)/2;if(LyricWaiting.animated(waiting)){LyricWaiting.draw(g,(x+r)/2,cy-(end-start>=27?5:0),accent,display.animate());if(end-start>=27){String status=trim(waiting,r-x-12);draw(g,status,(x+r-width(status))/2,cy+5,visibleInk(1,85,bg),false);}}else{String status=trim(waiting,r-x-12);draw(g,status,(x+r-width(status))/2,cy-4,visibleInk(1,85,bg),false);}motion.reset();return;}long now=System.nanoTime();double dt=frame==0?0:Math.min(.12,Math.max(0,(now-frame)/1e9));frame=now;int count=b.rows();double origin=motion.update(actual?l:SAMPLE,active,lines.size(),count,display.animationDelta(dt),p.smooth()&&display.animate(),switch(display.lyricStudio().anchor()){case 1->0;case 2->count-1;default->count/2;});int first=(int)Math.floor(origin);float requested=b.scale();int pixel=Math.round((float)(origin-first)*b.step());var ls=display.lyricStudio();
        g.enableScissor(x+4,start,r-4,end);
        try{for(int i=0;i<count+1&&first+i<lines.size();i++){int index=first+i;String s=lines.get(index).text();float z=fit(s,requested,b.width()-16);int yy=start+i*b.step()-pixel+(b.step()-Math.round(9*z))/2;int tw=width(s);int xx=x+(b.width()-Math.round(tw*z))/2;int opacity=ls.overlayOpacity();if(index==active&&!gap&&ls.separator()){
                round(g,x+4,yy-2,r-4,yy+Math.round(10*z)+2,tint(accent,Math.round(opacity*.40f)));
                g.fill(x+5,yy+1,x+7,yy+Math.max(5,Math.round(8*z)),tint(accent,Math.round(opacity*.9f)));
            }
            if(index!=active||gap){opacity=(int)(opacity*Math.max(.72,1-Math.abs(index-active)*.055));var pose=g.pose();pose.pushMatrix();pose.translate(xx,yy);pose.scale(z,z);try{draw(g,s,0,0,visibleInk(index<=active?2:1,opacity,bg),true);}finally{pose.popMatrix();}continue;}
            var sw=LrcLyrics.sweep(s,lines,index,pos);int done=Math.min(tw,width(sw.completed())),sweep=VisualMotion.sweep(tw,done,width(sw.current()),sw.fraction());if(ls.highlight()==6)sweep=Math.min(tw,done+(sw.fraction()>0?width(sw.current()):0));if(ls.highlight()==1)sweep=tw;
            if(ls.highlight()==3&&sweep>0)round(g,xx-2,yy-2,xx+Math.round(sweep*z)+2,yy+Math.round(10*z)+2,tint(accent,Math.round(opacity*.55f)));
            var pose=g.pose();pose.pushMatrix();pose.translate(xx,yy);pose.scale(z,z);try{draw(g,s,0,0,visibleInk(0,opacity,bg),true);if(ls.highlight()==2){g.fill(0,10,sweep,12,ink(3,opacity));}else if(sweep>0){g.enableScissor(0,-2,sweep,12);try{if(ls.glow()&&(ls.highlight()==4||display.glow())){draw(g,s,-1,0,ink(6,Math.min(35,opacity)),false);draw(g,s,1,0,ink(6,Math.min(35,opacity)),false);}if(ls.highlight()==5){int segments=Math.min(8,Math.max(1,sweep/6));for(int k=0;k<segments;k++){g.enableScissor(k*sweep/segments,-2,(k+1)*sweep/segments,12);try{int rgb=io.github.katsuraz.shatsu.artwork.Artwork.mix(ink(3,opacity),ink(7,opacity),(k+.5f)/segments);draw(g,s,0,0,tint(rgb,opacity*255/100),false);}finally{g.disableScissor();}}}else draw(g,s,0,0,visibleInk(3,opacity,bg),false);}finally{g.disableScissor();}}}finally{pose.popMatrix();}
        }}finally{g.disableScissor();}
    }
    private void drawFallback(GuiGraphicsExtractor g,PlaybackModel.Track track,PlaybackModel.Status status,int l,int t,int r,int b,int bg,int accent){
        if(r-l<8||b-t<8)return;
        boolean animated=display.animate()&&!display.extras().budget().reduced(),playing=status==PlaybackModel.Status.PLAYING;
        long now=System.nanoTime();if(!fallbackTrack.equals(track.id())){fallbackTrack=track.id();fallbackAngle=0;fallbackFrame=0;}
        double dt=fallbackFrame==0?0:(now-fallbackFrame)/1e9;fallbackFrame=now;
        fallbackAngle=VisualMotion.discAngle(fallbackAngle,dt,playing,animated);
        int mode=display.lyricsBox().fallback(),cy=(t+b)/2,available=r-l;
        int radius=Math.min(24,Math.min((b-t-4)/2,available/5)),cx=l+radius+4;
        if(radius<5){String title=trim(track.title(),available-4);draw(g,title,(l+r-width(title))/2,cy-4,visibleInk(0,100,bg),true);return;}
        g.enableScissor(l,t,r,b);try{
            if(mode==1||mode==2)DiscArt.draw(g,cover,track,cx,cy,radius,mode==2,fallbackAngle,animated,bg,accent);
            else{
                int bars=5,gap=Math.max(2,radius/3),bar=Math.max(1,gap-1);
                for(int i=0;i<bars;i++){double pulse=animated&&playing?.35+.65*Math.pow(Math.sin(fallbackAngle*2+i*.83),2):.35;int h=Math.max(2,(int)Math.round(radius*pulse));int x=cx+(i-2)*gap;MenuChrome.round(g::fill,x,cy-h,x+bar,cy+h+1,accent);}
            }
            int tx=cx+radius+7,tw=Math.max(1,r-tx-3);
            String title=trim(track.title(),tw),artist=trim(track.artist(),tw);
            draw(g,title,tx,cy-(b-t>=24?10:4),visibleInk(0,100,bg),true);
            if(b-t>=24)draw(g,artist,tx,cy+3,visibleInk(1,85,bg),false);
        }finally{g.disableScissor();}
    }

}
