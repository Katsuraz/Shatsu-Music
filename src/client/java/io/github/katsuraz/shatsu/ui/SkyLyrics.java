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
        if(failed||!display.sky()||mc.player==null||mc.gui.screen()!=null||mc.gui.hud.isHidden()){frame=null;return;}
        var v=playback.view();var s=v.snapshot();var l=lyrics.view();
        if(s==null||s.track()==null||s.status()!=Status.PLAYING&&s.status()!=Status.PAUSED||
           l.state()!=LyricsService.State.SYNCED||!l.trackKey().equals(LyricsService.key(s.track()))){frame=null;return;}
        long pos=Math.max(0,v.estimatedPositionMs()+display.offset());
        int i=LrcLyrics.active(l.lines(),pos);
        if(i<0||l.lines().get(i).text().isBlank()){frame=null;return;}
        String line=trim(l.lines().get(i).text(),260),prefix=LrcLyrics.prefix(line,l.lines(),i,pos);
        String next=display.nextLine()&&i+1<l.lines().size()?trim(l.lines().get(i+1).text(),260):"";
        String trackKey=l.trackKey();if(!trackKey.equals(lastTrack)||!line.equals(lastLine)){previousLine=trackKey.equals(lastTrack)?lastLine:"";lastLine=line;lastTrack=trackKey;lineChanged=System.nanoTime();}
        frame=new Frame(line,prefix,next,display.color(),display.scale(),display.elevation());
    }
    public void submit(LevelRenderContext context){
        Frame f=frame;
        if(display.mode()!=LyricDisplay.Mode.SKY||!display.enabled())return;
        var camera=context.levelState().cameraRenderState;
        if(camera==null||camera.viewRotationMatrix==null)return;
        // Only the inverse rotation is used: camera-relative coordinates avoid precision loss.
        Matrix4f inverse=new Matrix4f(camera.viewRotationMatrix).invert();
        Vector3f forward=inverse.transformDirection(new Vector3f(0,0,-1));
        if(!forward.isFinite())return;
        display.skyCamera(Math.atan2(forward.y,Math.hypot(forward.x,forward.z)));
        if(f==null||failed||!display.sky()){anchored=false;return;}
        float length=(float)Math.hypot(forward.x,forward.z);
        if(length>.08f&&(!display.fixedHeading()||!anchored)){headingX=forward.x/length;headingZ=forward.z/length;anchored=true;}
        float distance=display.skyDistance();
        PoseStack pose=context.poseStack();
        pose.pushPose();
        try{
            pose.translate(headingX*distance,(float)(distance*f.elevation()),headingZ*distance);
            // Billboard follows the viewing orientation without touching the sky render pass.
            pose.mulPose(new Matrix4f(inverse).m30(0).m31(0).m32(0));
            float size=.075f*f.scale();
            pose.scale(size,-size,size);
            double t=display.animate()?Math.max(0,Math.min(1,(System.nanoTime()-lineChanged)/(double)display.transitionNanos())):1;
            float shift=(float)((1-t)*5);
            float x=-mc.font.width(f.line())/2f;
            var queue=context.submitNodeCollector();
            text(queue,pose,f.line(),x,shift,0xffeee6fb,true);
            if(t<.85&&!previousLine.isBlank()){int a=Math.max(8,(int)(150*(1-t)));text(queue,pose,previousLine,-mc.font.width(previousLine)/2f,-14-(float)t*5,(a<<24)|0xb4a3c8,true);}
            if(!f.prefix().isEmpty()){
                pose.pushPose();
                try{pose.translate(0f,0f,.02f);text(queue,pose,f.prefix(),x,shift,0xff000000|f.color(),false);}
                finally{pose.popPose();}
            }
            if(!f.next().isBlank())text(queue,pose,f.next(),-mc.font.width(f.next())/2f,14+shift,0xffb4a3c8,true);
        }catch(RuntimeException|LinkageError e){
            failed=true;frame=null;display.skyFailed();LOG.warn("Shatsu sky renderer disabled; switch to HUD in Lyrics settings",e);
        }finally{pose.popPose();}
    }
    private static void text(SubmitNodeCollector queue,PoseStack pose,String text,float x,float y,int color,boolean shadow){
        queue.submitText(pose,x,y,Component.literal(text).getVisualOrderText(),shadow,Font.DisplayMode.NORMAL,0x00f000f0,color,0,0);
    }
    private String trim(String text,int width){
        return mc.font.width(text)<=width?text:mc.font.plainSubstrByWidth(text,Math.max(0,width-mc.font.width("…")))+"…";
    }
}
