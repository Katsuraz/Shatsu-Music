package io.github.katsuraz.shatsu.ui;

import io.github.katsuraz.shatsu.lyrics.LrcLyrics;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import java.util.List;

/** Clip the full highlighted glyph run rather than changing glyph spacing at each word. */
final class KaraokeText {
    static void draw(GuiGraphics g,Font font,String line,int x,int y,int base,int highlight,boolean glow,List<LrcLyrics.Line> lines,int index,long position){
        g.drawString(font,line,x,y,base,true);
        var sweep=LrcLyrics.sweep(line,lines,index,position);
        int width=Math.min(font.width(line),font.width(sweep.completed())+(int)Math.round(font.width(sweep.current())*sweep.fraction()));
        if(width<=0)return;
        g.enableScissor(x,y-2,x+width,y+11);
        if(glow){
            int soft=(Math.min(80,highlight>>>24)<<24)|(highlight&0xffffff);
            g.drawString(font,line,x-1,y,soft,false);g.drawString(font,line,x+1,y,soft,false);
        }
        g.drawString(font,line,x,y,highlight,true);
        g.disableScissor();
    }
}
