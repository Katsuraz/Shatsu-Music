package io.github.katsuraz.shatsu.ui;

import io.github.katsuraz.shatsu.core.MarqueeMotion;
import java.util.LinkedHashMap;
import java.util.function.Function;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** Bounded per-label animation state; stable across moving list rows and reset on re-entry. */
final class MarqueeText {
    private record Key(String text,int width,int pixels){}
    private record Timing(long start,long last){}
    private final LinkedHashMap<Key,Timing> times=new LinkedHashMap<>(64,.75f,true);
    int offset(String text,int pixels,int width,boolean animate){return (int)Math.round(offsetPixels(text,pixels,width,animate));}
    double offsetPixels(String text,int pixels,int width,boolean animate){
        if(!animate||pixels<=width||width<=0)return 0;
        long now=System.nanoTime();var key=new Key(text,width,pixels);
        var old=times.get(key);long start=old==null||now-old.last()>750_000_000L?now:old.start();
        if(old==null&&times.size()>=256)times.remove(times.keySet().iterator().next());
        times.put(key,new Timing(start,now));return MarqueeMotion.offsetPixels(pixels,width,(now-start)/1e9);
    }
    static String truncate(Font font,Function<String,Component> style,String text,int width){
        if(width<=0)return "";if(font.width(style.apply(text))<=width)return text;
        if(font.width(style.apply("…"))>width)return "";
        int lo=0,hi=text.codePointCount(0,text.length());
        while(lo<hi){int mid=(lo+hi+1)/2;String candidate=text.substring(0,text.offsetByCodePoints(0,mid))+"…";
            if(font.width(style.apply(candidate))<=width)lo=mid;else hi=mid-1;}
        return text.substring(0,text.offsetByCodePoints(0,lo))+"…";
    }
    void draw(GuiGraphics g,Font font,Function<String,Component> style,String text,int x,int y,int width,int color,boolean shadow,boolean centered,boolean animate){
        if(width<=0||text.isEmpty())return;
        Component c=style.apply(text);int pixels=font.width(c);
        if(pixels<=width){g.drawString(font,c,centered?x+(width-pixels)/2:x,y,color,shadow);return;}
        if(!animate){c=style.apply(truncate(font,style,text,width));g.drawString(font,c,centered?x+(width-font.width(c))/2:x,y,color,shadow);return;}
        float fit=MarqueeMotion.fitScale(pixels,width);float shift=fit<1?0:(float)offsetPixels(text,pixels,width,true);
        g.enableScissor(x,y-2,x+width,y+12);var pose=g.pose();pose.pushMatrix();pose.translate(x-shift,0);pose.scale(fit,1);try{g.drawString(font,c,0,y,color,shadow);}finally{pose.popMatrix();g.disableScissor();}
    }
}
