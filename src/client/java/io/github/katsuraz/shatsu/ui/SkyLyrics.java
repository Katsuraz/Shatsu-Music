package io.github.katsuraz.shatsu.ui;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.katsuraz.shatsu.core.ProviderSession;
import io.github.katsuraz.shatsu.core.PlaybackModel.Status;
import io.github.katsuraz.shatsu.lyrics.*;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.network.chat.Component;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Camera-relative sky billboard, submitted via the standard 26.3 world feature pipeline. */
public final class SkyLyrics {
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger("Shatsu");
    private final Minecraft mc;
    private final ProviderSession playback;
    private final LyricsService lyrics;
    private final LyricDisplay display;
    private volatile Frame frame;
    private boolean failed;
    private float headingX=0,headingZ=-1;
    private boolean anchored;
    private long lineChanged;
    private String lastLine="",previousLine="",lastTrack="";
    private record Frame(String line,String prefix,String next,int color,float scale,double elevation){}
    public SkyLyrics(Minecraft mc,ProviderSession playback,LyricsService lyrics,LyricDisplay display){
        this.mc=mc;this.playback=playback;this.lyrics=lyrics;this.display=display;
    }
    /** Tick-side state extraction, no browser or network calls in render callback. */
    public void update(){
        if(!display.spatial().enabled()||mc.player==null||mc.gui.screen()!=null||mc.gui.hud.isHidden()){frame=null;return;}
        var v=playback.view();var s=v.snapshot();var l=lyrics.view();
        if(s==null||s.track()==null||s.status()!=Status.PLAYING&&s.status()!=Status.PAUSED||
           l.state()!=LyricsService.State.SYNCED||!l.trackKey().equals(LyricsService.key(s.track()))){frame=null;return;}
        var sp=display.spatial();long pos=Math.max(0,v.estimatedPositionMs()+display.offset()+sp.offset());
        int i=LrcLyrics.active(l.lines(),pos);
        if(i<0||l.lines().get(i).text().isBlank()){frame=null;return;}
        String line=trim(l.lines().get(i).text(),sp.width()),prefix=sp.karaoke()?LrcLyrics.prefix(line,l.lines(),i,pos):"";
        String next=sp.next()&&i+1<l.lines().size()?trim(l.lines().get(i+1).text(),sp.width()):"";
        String trackKey=l.trackKey();if(!trackKey.equals(lastTrack)||!line.equals(lastLine)){previousLine=trackKey.equals(lastTrack)?lastLine:"";lastLine=line;lastTrack=trackKey;lineChanged=System.nanoTime();}
        frame=new Frame(line,prefix,next,sp.color(),sp.scale(),sp.elevation());
    }
    public void submit(LevelRenderContext context){
        Frame f=frame;
        if(!display.spatial().enabled())return;
        var camera=context.levelState().cameraRenderState;
        if(camera==null||camera.viewRotationMatrix==null)return;
        // Only the inverse rotation is used: camera-relative coordinates avoid precision loss.
        Matrix4f inverse=new Matrix4f(camera.viewRotationMatrix).invert();
        Vector3f forward=inverse.transformDirection(new Vector3f(0,0,-1));
        if(!forward.isFinite())return;
        display.skyCamera(Math.atan2(forward.y,Math.hypot(forward.x,forward.z)));
        if(f==null||failed||!display.sky()){anchored=false;return;}
        float length=(float)Math.hypot(forward.x,forward.z);
        var sp=display.spatial();
        if(length>.08f&&(!sp.fixed()||!anchored)){headingX=forward.x/length;headingZ=forward.z/length;anchored=true;}
        float distance=sp.distance();double angle=sp.heading();double hx=headingX*Math.cos(angle)-headingZ*Math.sin(angle),hz=headingX*Math.sin(angle)+headingZ*Math.cos(angle);
        PoseStack pose=context.poseStack();
        pose.pushPose();
        try{
            pose.translate((hx-hz*sp.lateral())*distance,distance*f.elevation(),(hz+hx*sp.lateral())*distance);
            // Billboard follows the viewing orientation without touching the sky render pass.
            pose.mulPose(new Matrix4f(inverse).m30(0).m31(0).m32(0));
            float size=.075f*f.scale();
            pose.scale(size,-size,size);
            double t=display.animate()&&sp.motion()!=1?Math.max(0,Math.min(1,(System.nanoTime()-lineChanged)/(double)display.transitionNanos())):1;
            float shift=(float)((1-t)*(sp.motion()==2?9:5));
            float x=aligned(f.line(),sp.alignment());int aBase=sp.alpha()<<24;
            var queue=context.submitNodeCollector();
            text(queue,pose,f.line(),x,shift,aBase|0xeee6fb,sp.shadow(),sp.through());
            if(t<.85&&!previousLine.isBlank()){int a=Math.max(8,(int)(sp.alpha()*.59*(1-t)));text(queue,pose,previousLine,aligned(previousLine,sp.alignment()),-sp.spacing()-(float)t*5,(a<<24)|0xb4a3c8,sp.shadow(),sp.through());}
            if(!f.prefix().isEmpty()){
                pose.pushPose();
                try{pose.translate(0f,0f,.02f);text(queue,pose,f.prefix(),x,shift,aBase|f.color(),false,sp.through());}
                finally{pose.popPose();}
            }
            if(!f.next().isBlank())text(queue,pose,f.next(),aligned(f.next(),sp.alignment()),sp.spacing()+shift,aBase|0xb4a3c8,sp.shadow(),sp.through());
        }catch(RuntimeException|LinkageError e){
            failed=true;frame=null;display.skyFailed();LOG.warn("Shatsu sky renderer disabled; switch to HUD in Lyrics settings",e);
        }finally{pose.popPose();}
    }
    private static void text(SubmitNodeCollector queue,PoseStack pose,String text,float x,float y,int color,boolean shadow,boolean through){
        queue.submitText(pose,x,y,Component.literal(text).getVisualOrderText(),shadow,through?Font.DisplayMode.SEE_THROUGH:Font.DisplayMode.NORMAL,0x00f000f0,color,0,0);
    }
    private float aligned(String text,int align){return align==1?0:align==2?-mc.font.width(text):-mc.font.width(text)/2f;}
    /** Separate projected fallback, never replaces the regular lyric HUD. */
    public void extractFallback(net.minecraft.client.gui.GuiGraphicsExtractor g,net.minecraft.client.DeltaTracker delta){
        Frame f=frame;var sp=display.spatial();if(f==null||!display.fallback()||mc.player==null||mc.gui.screen()!=null||mc.gui.hud.isHidden())return;
        int y=display.projectedSpatialY(g.guiHeight());if(y<0)return;
        // Keep the regular HUD and projected lyrics in separate vertical bands.
        if(display.hud()&&Math.abs(y-display.projectedY(g.guiHeight()))<58)y=display.projectedY(g.guiHeight())+60;
        if(y+32>=g.guiHeight())return;
        int center=Math.max(10,Math.min(g.guiWidth()-10,(int)(g.guiWidth()*(.5+sp.lateral()))));
        String line=trim(f.line(),Math.max(10,Math.min(sp.width(),g.guiWidth()-24)));int x=center+(int)aligned(line,sp.alignment());x=Math.max(4,Math.min(g.guiWidth()-mc.font.width(line)-4,x));
        int a=sp.alpha()<<24;g.text(mc.font,line,x,y,a|0xeee6fb,sp.shadow());
        if(!f.prefix().isEmpty())g.text(mc.font,trim(f.prefix(),mc.font.width(line)),x,y,a|f.color(),false);
        if(!f.next().isBlank()){String n=trim(f.next(),Math.max(10,g.guiWidth()-24));int nx=Math.max(4,Math.min(g.guiWidth()-mc.font.width(n)-4,center+(int)aligned(n,sp.alignment())));g.text(mc.font,n,nx,y+(int)sp.spacing(),a|0xb4a3c8,sp.shadow());}
    }
    private String trim(String text,int width){
        return mc.font.width(text)<=width?text:mc.font.plainSubstrByWidth(text,Math.max(0,width-mc.font.width("…")))+"…";
    }
}
