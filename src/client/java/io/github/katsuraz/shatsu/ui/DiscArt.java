package io.github.katsuraz.shatsu.ui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import io.github.katsuraz.shatsu.core.PlaybackModel.Track;

/** Shared rotating disc detail with a stationary, separately rendered album label. */
final class DiscArt {
    private DiscArt(){}
    private static void circle(GuiGraphicsExtractor g,int x,int y,int r,int color){
        for(int row=-r;row<=r;row++){int w=(int)Math.sqrt(Math.max(0,r*r-row*row));g.fill(x-w,y+row,x+w+1,y+row+1,color);}
    }
    static void draw(GuiGraphicsExtractor g,HudCover cover,Track track,int cx,int cy,int radius,boolean cd,double angle,boolean animate,int bg,int accent){
        if(radius<3)return;
        circle(g,cx,cy,radius,cd?0xffbac7d9:0xff171820);
        circle(g,cx,cy,radius*3/4,cd?0xffdce1eb:0xff30303a);
        if(radius>=8)circle(g,cx,cy,radius*2/3,cd?0xffc5d0df:0xff202129);
        // Only the disc's asymmetric grooves and reflections rotate.
        int count=radius>=15?5:3;
        for(int i=0;i<count;i++){
            double a=angle+i*.16;int x=cx+(int)Math.round(radius*.85*Math.cos(a)),y=cy+(int)Math.round(radius*.85*Math.sin(a));
            int c=((210-i*28)<<24)|(accent&0xffffff);int d=radius>=20?2:1;
            g.fill(x-d,y-d,x+d+1,y+d+1,c);
        }
        int label=Math.max(2,radius);
        if(track!=null)cover.draw(g,track,cx-label/2,cy-label/2,label,animate,bg);
        else circle(g,cx,cy,Math.max(1,radius/3),accent);
        circle(g,cx,cy,Math.max(1,radius/20),0xff16141a);
    }
}
