package io.github.katsuraz.shatsu.ui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import io.github.katsuraz.shatsu.core.MenuMotion;
/** Real measured frequency bands only. Dots and mirrored bars are spectrum layouts, not waveforms. */
final class SpectrumView {
    private final float[] levels=new float[12];
    private String track="";
    void clear(){java.util.Arrays.fill(levels,0);track="";}
    void draw(GuiGraphicsExtractor g,String id,float[] data,int style,int x,int y,int w,int h,int color,double dt,boolean animate){
        if(data==null||style==3||w<36||h<5){clear();return;}if(!track.equals(id)){clear();track=id;}
        for(int i=0;i<levels.length;i++){float value=i<data.length&&Float.isFinite(data[i])?Math.max(0,Math.min(1,data[i])):0;levels[i]=MenuMotion.approach(levels[i],value,dt,value>levels[i]?26:12,animate);if(style==4)continue;int a=x+i*w/12,b=x+(i+1)*w/12-2,k=Math.round(h*levels[i]);if(k<=0||b<=a)continue;
            if(style==1){int cy=y+h-k;MenuChrome.round(g,a,cy,b,Math.min(y+h,cy+3),color);}else if(style==2){int cy=y+h/2,half=Math.max(1,k/2);MenuChrome.round(g,a,cy-half,b,Math.min(y+h,cy+half),color);}else MenuChrome.round(g,a,y+h-k,b,y+h,color);
        }
        if(style==4){int radius=Math.max(2,h/4);radial(g,x+w/2,y+h/2,radius,Math.max(1,h/2-radius-1),color);}
    }
    void ring(GuiGraphicsExtractor g,String id,float[] data,int cx,int cy,int radius,int reach,int color,double dt,boolean animate){if(data==null){clear();return;}if(!track.equals(id)){clear();track=id;}for(int i=0;i<levels.length;i++){float v=i<data.length&&Float.isFinite(data[i])?Math.max(0,Math.min(1,data[i])):0;levels[i]=MenuMotion.approach(levels[i],v,dt,v>levels[i]?26:12,animate);}radial(g,cx,cy,radius,reach,color);}
    private void radial(GuiGraphicsExtractor g,int cx,int cy,int radius,int reach,int color){for(int i=0;i<12;i++){double a=i*Math.PI/6-Math.PI/2,dx=Math.cos(a),dy=Math.sin(a);int length=Math.round(reach*levels[i]);for(int k=0;k<length;k+=2){int x=cx+(int)Math.round(dx*(radius+k)),y=cy+(int)Math.round(dy*(radius+k));g.fill(x,y,x+2,y+2,color);}}}
}
