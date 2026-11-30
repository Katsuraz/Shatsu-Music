package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.core.*;
import io.github.katsuraz.shatsu.core.PlaybackModel.*;
import io.github.katsuraz.shatsu.lyrics.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Distraction-free native listening view; reuses the confirmed provider session. */
final class AmbientScreen extends Screen{
    private final Screen parent;private ScreenMotion entrance;private final ProviderSession playback;private final PlaylistSequence sequence;private final LyricsService lyrics;private final LyricDisplay display;private final io.github.katsuraz.shatsu.audio.AcousticProfile acoustics;private HudCover cover;private final float[] bars=new float[12];
    AmbientScreen(Screen parent,ProviderSession playback,PlaylistSequence sequence,LyricsService lyrics,LyricDisplay display,io.github.katsuraz.shatsu.audio.AcousticProfile acoustics){super(Component.literal("Ambient listening"));this.parent=parent;this.playback=playback;this.sequence=sequence;this.lyrics=lyrics;this.display=display;this.acoustics=acoustics;}
    @Override protected void init(){if(cover==null)cover=new HudCover(minecraft);}
    private int cx(){return width/2;}private int controls(){return height-29;}
    private void center(GuiGraphicsExtractor g,String s,int y,int rgb,int size){var c=MenuTypography.component(s,display.effectiveFont());float z=LyricsFit.scale(size/100f,font.width(c),Math.max(1,width-24));var p=g.pose();p.pushMatrix();p.translate(cx()-font.width(c)*z/2,y);p.scale(z,z);try{g.text(font,c,0,0,rgb,true);}finally{p.popMatrix();}}
    private void disc(GuiGraphicsExtractor g,int x,int y,int r,int c){for(int row=-r;row<=r;row++){int w=(int)Math.sqrt(Math.max(0,r*r-row*row));g.fill(x-w,y+row,x+w+1,y+row+1,c);}}
    private void btn(GuiGraphicsExtractor g,String s,int x,int y,int w,int mx,int my){g.fill(x,y,x+w,y+17,entrance.hover("btn:"+x+":"+y,mx>=x&&mx<x+w&&my>=y&&my<y+17,0xff302c3a,0xff51455f));g.text(font,s,x+(w-font.width(s))/2,y+4,0xfff5eefa,false);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial){if(entrance==null)entrance=new ScreenMotion(parent);entrance.frame(display.extras().artworkStyle());super.extractRenderState(g,mx,my,partial);var v=playback.view();var s=v.snapshot();String art=cover.prepare(s==null?null:s.track());var look=display.menuLook();look.update(display,art,cover.palette(),cover.accent(),System.nanoTime());int accent=look.accent(),bg=look.background();g.fillGradient(0,0,width,height,io.github.katsuraz.shatsu.artwork.Artwork.mix(bg,accent,.22f),0xff101018);entrance.reveal(g,8,4,width-8,25,accent);btn(g,"Back",8,8,38,mx,my);btn(g,PlayerExtras.ART[display.extras().artworkStyle()],width-70,8,62,mx,my);if(s==null||s.track()==null){center(g,"Nothing playing",height/2,0xffeae4f1,100);return;}
        int size=Math.max(20,Math.min(148,Math.min(width/3,height-132))),y=30;double time=display.animate()?System.nanoTime()/1e9:0;int style=display.extras().artworkStyle();boolean playing=s.status()==Status.PLAYING;int artY=y+(style==3&&playing?(int)(3*Math.sin(time*1.2)):0);
        if(style==1||style==2){int r=size/2;disc(g,cx(),y+r,r,style==1?0xff171820:0xffbbc8d9);disc(g,cx(),y+r,r*3/4,style==1?0xff252530:0xffe3e6ec);int label=size/2;cover.draw(g,s.track(),cx()-label/2,y+r-label/2,label,display.animate(),bg);if(display.animate()&&s.status()==Status.PLAYING){double a=time*.8;int xx=cx()+(int)(r*.82*Math.cos(a)),yy=y+r+(int)(r*.82*Math.sin(a));g.fill(xx-1,yy-1,xx+2,yy+2,accent);}}
        else cover.draw(g,s.track(),cx()-size/2,artY,size,display.animate(),bg);
        center(g,s.track().title(),y+size+7,0xfff6f2fb,125);center(g,s.track().artist(),y+size+22,0xffd4c9e2,90);
        var l=lyrics.view();int active=l.state()==LyricsService.State.SYNCED&&l.trackKey().equals(LyricsService.key(s.track()))?LrcLyrics.active(l.lines(),Math.max(0,v.estimatedPositionMs()+display.offset())):-1;
        if(active>=0&&LrcLyrics.instrumentalGap(l.lines(),active,Math.max(0,v.estimatedPositionMs()+display.offset())))active=-1;
        if(active>=0&&y+size+40<controls()-9)center(g,l.lines().get(active).text(),y+size+40,display.menuLook().lyric(display,3,100),110);
        if(active>=0&&active+1<l.lines().size()&&y+size+54<controls()-9)center(g,l.lines().get(active+1).text(),y+size+54,0xffc6bbd2,90);
        int meterY=y+size+(active>=0?70:38),meterH=Math.min(22,controls()-14-meterY);var spectrum=playing?acoustics.spectrum(s.track().id(),System.nanoTime()):null;
        if(meterH>=10&&spectrum!=null){float[] measured=spectrum.bands();int mw=Math.min(150,width-36),mx0=cx()-mw/2;for(int i=0;i<bars.length;i++){bars[i]=display.animate()?bars[i]+(measured[i]-bars[i])*.24f:measured[i];int h=Math.round(meterH*bars[i]);if(h>0)g.fill(mx0+i*mw/12,meterY+meterH-h,mx0+(i+1)*mw/12-2,meterY+meterH,accent);}}else java.util.Arrays.fill(bars,0);
        int sy=controls()-8;g.fill(18,sy,width-18,sy+3,0x664b4358);if(s.track().durationMs()>0){int end=18+(int)((width-36)*Math.max(0,Math.min(1,v.estimatedPositionMs()/(double)s.track().durationMs())));g.fill(18,sy,end,sy+3,accent);}
        btn(g,"Previous",cx()-79,controls(),51,mx,my);btn(g,s.status()==Status.PLAYING?"Pause":"Play",cx()-25,controls(),50,mx,my);btn(g,"Next",cx()+28,controls(),51,mx,my);
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean doubled){if(e.button()!=1)return true;double x=e.x(),y=e.y();if(x<46&&y>=8&&y<25){MenuChrome.click(minecraft);onClose();return true;}if(x>=width-70&&y>=8&&y<25){MenuChrome.click(minecraft);display.extras().artworkStyle((display.extras().artworkStyle()+1)%4);return true;}var s=playback.view().snapshot();if(s==null||s.track()==null)return true;if(y>=controls()&&y<controls()+17){if(x>=cx()-79&&x<cx()+79)MenuChrome.click(minecraft);if(x>=cx()-79&&x<cx()-28)TrackNavigation.move(playback,sequence,false);else if(x>=cx()-25&&x<cx()+25)playback.command(Command.simple(s.status()==Status.PLAYING?Capability.PAUSE:Capability.PLAY));else if(x>=cx()+28&&x<cx()+79)TrackNavigation.move(playback,sequence,true);}else if(y>=controls()-11&&y<controls()-2&&x>=18&&x<width-18&&s.track().durationMs()>0&&s.capabilities().contains(Capability.SEEK))playback.command(Command.seek((long)(s.track().durationMs()*(x-18)/(width-36))));return true;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}@Override public void removed(){if(cover!=null){cover.close();cover=null;}}
}
