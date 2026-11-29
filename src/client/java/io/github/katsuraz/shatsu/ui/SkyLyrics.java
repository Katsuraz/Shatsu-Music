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
        if(length>.08f&&(!sp.headingLocked()||!anchored)){headingX=forward.x/length;headingZ=forward.z/length;anchored=true;}
        double phase=(System.nanoTime()-lineChanged)/1e9;
        boolean animate=display.animate()&&sp.motion()!=1&&sp.visualMotion()!=1;
        double progress=animate?SpatialDesign.ease(phase*2.7,sp.curve()):1;
        int p=sp.placement(),layout=sp.layout();
        boolean distributed=p==2||p==3||p==4||p==9;
        var parts=distributed||layout!=0?SpatialDesign.words(f.line(),display.lightweight()?6:12):java.util.List.of(f.line());
        int prefixLen=f.prefix().length(),consumed=0;
        try{
            for(int i=0;i<parts.size();i++){
                String word=parts.get(i);int n=word.length();
                String lit=word.substring(0,Math.min(n,Math.max(0,prefixLen-consumed)));consumed+=n+1;
                var point=SpatialDesign.point(p,i,parts.size(),animate?phase:0,lastLine.hashCode());
                double u=parts.size()<=1?0:i/(double)(parts.size()-1)-.5;
                double a=sp.heading()+point.angle()*sp.spread();
                double hx=headingX*Math.cos(a)-headingZ*Math.sin(a),hz=headingX*Math.sin(a)+headingZ*Math.cos(a);
                double distance=sp.distance()*point.distance();
                double lateral=sp.lateral()+(distributed?0:layout==1||layout==2?u*.55*sp.spread():layout==3?Math.sin(i*2.4)*.23:layout==5?(i%3-1)*.2:0);
                double elevation=f.elevation()+point.elevation()+(layout==4?(i-(parts.size()-1)/2.0)*-.055:layout==5?-(i/3)*.09:layout==3?Math.cos(i*2.7)*.14:0);
                if(p==5)elevation=-.12;
                if(p==11&&mc.player!=null&&mc.player.isUnderWater())elevation=-.04;
                PoseStack pose=context.poseStack();pose.pushPose();
                try{
                    pose.translate((hx-hz*lateral)*distance,distance*elevation,(hz+hx*lateral)*distance);
                    if(p==5){pose.mulPose(new Matrix4f().rotateY((float)Math.atan2(-hx,-hz)).rotateX((float)(-Math.PI/2)));}
                    else if(p==6){pose.mulPose(new Matrix4f().rotateY((float)Math.atan2(-hx,-hz)));}
                    else pose.mulPose(new Matrix4f(inverse).m30(0).m31(0).m32(0));
                    if(layout==2)pose.mulPose(new Matrix4f().rotateZ((float)(Math.sin(i*2.2)*.16)));
                    float size=.075f*f.scale();if(p==8)size*=1.7f;if(p==9)size*=.8f+i*.07f;
                    int motion=sp.visualMotion();double intensity=sp.intensity(),age=animate?phase:0;
                    float dx=0,dy=0,scale=1;double opacity=1;
                    if(animate)switch(motion){
                        case 0->dy=(float)((1-progress)*5*intensity);case 2->dy=(float)(Math.sin(age*2)*3*intensity);
                        case 4->dy=(float)(-(1-progress)*18*intensity);case 5->dy=(float)((1-progress)*18*intensity);
                        case 7->opacity=progress;case 8->scale=(float)(.55+.45*progress);case 9,15->dy=(float)(Math.sin(age*4+i*.8)*4*intensity);
                        case 10->dy=(float)(-Math.abs(Math.sin(age*5+i*.45))*6*intensity);case 11->dx=(float)(Math.sin(age*29+i)*2*intensity);
                        case 12->scale=(float)(1+Math.sin(age*4)*.07*intensity);case 13->dx=(float)(Math.sin(age*2+i*.3)*5*intensity);
                        case 14->dx=(float)(Math.sin(age*39+i)*1.7*intensity);case 16->scale=(float)(.4+.6*progress);
                    }
                    if(animate&&motion==6&&progress*parts.size()<i)continue;
                    if(animate&&motion==3){int end=Math.min(n,(int)Math.ceil(n*progress));if(end==0)continue;if(end<n&&Character.isHighSurrogate(word.charAt(end-1)))end--;word=word.substring(0,end);if(lit.length()>end)lit=lit.substring(0,end);}
                    pose.scale(size*scale,-size*scale,size*scale);
                    var queue=context.submitNodeCollector();int alpha=Math.max(8,(int)(sp.alpha()*opacity));
                    int color=switch(sp.colorMode()){case 1->SpatialDesign.blend(f.color(),0xffedf5,u+.5);case 2->SpatialDesign.rainbow((animate?phase*.12:0)+i*.13);case 3->SpatialDesign.palette(lastLine);case 4->SpatialDesign.palette(lastTrack);default->f.color();};
                    float x=aligned(word,sp.alignment())+dx;
                    drawStyled(queue,pose,word,x,dy,(alpha<<24)|(sp.karaoke()?0xeee6fb:color),sp,color);
                    if(!lit.isEmpty()&&sp.karaoke()){pose.pushPose();try{pose.translate(0,0,.025f);styledText(queue,pose,lit,x,dy,(alpha<<24)|color,false,sp.through(),sp.type());}finally{pose.popPose();}}
                    if(i==0&&!distributed&&parts.size()==1){
                        if(!f.next().isBlank())styledText(queue,pose,f.next(),aligned(f.next(),sp.alignment()),sp.spacing()+dy,(alpha<<24)|0xb4a3c8,sp.shadow(),sp.through(),sp.type());
                        if(animate&&progress<.9&&!previousLine.isBlank()&&sp.exit()!=0){float ey=-sp.spacing()+(float)(progress*(sp.exit()==3?14:-14));float ex=sp.exit()==1?(float)(progress*18):0;styledText(queue,pose,previousLine,aligned(previousLine,sp.alignment())+ex,ey,((int)(150*(1-progress))<<24)|0xb4a3c8,sp.shadow(),sp.through(),sp.type());}
                    }
                }finally{pose.popPose();}
            }
        }catch(RuntimeException|LinkageError e){failed=true;frame=null;display.skyFailed();LOG.warn("Shatsu spatial renderer disabled; projected fallback active",e);}
    }
    private void drawStyled(SubmitNodeCollector q,PoseStack pose,String word,float x,float y,int color,SpatialSettings sp,int accent){
        int effect=display.lightweight()?0:sp.effect();
        if(effect==1||effect==2||effect==3){int a=(Math.min(90,color>>>24)<<24);int edge=effect==2?0x18121f:accent;
            styledText(q,pose,word,x-1,y,a|edge,false,sp.through(),sp.type());styledText(q,pose,word,x+1,y,a|(effect==3?0x66dfff:edge),false,sp.through(),sp.type());}
        if(effect==4){styledText(q,pose,"·",x-5,y-2,0xff000000|accent,false,sp.through(),0);styledText(q,pose,"·",x+mc.font.width(word)+2,y+3,0xff000000|accent,false,sp.through(),0);}
        styledText(q,pose,word,x,y,color,sp.shadow(),sp.through(),sp.type());
    }
    private static void styledText(SubmitNodeCollector queue,PoseStack pose,String text,float x,float y,int color,boolean shadow,boolean through,int type){
        if(type==4)text=text.toUpperCase(java.util.Locale.ROOT);
        var c=Component.literal(text);
        if(type>=1&&type<=3)c.withStyle(style->style.withBold(type==1||type==3).withItalic(type==2||type==3));
        queue.submitText(pose,x,y,c.getVisualOrderText(),shadow,through?Font.DisplayMode.SEE_THROUGH:Font.DisplayMode.NORMAL,0x00f000f0,color,0,0);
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
