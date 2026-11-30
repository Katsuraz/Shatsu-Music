package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.artwork.Artwork;
import net.minecraft.client.gui.GuiGraphicsExtractor;
/** Bounded placeholder rows, no click areas or fake results. */
final class LoadingChrome {
    private LoadingChrome(){}
    static void rows(GuiGraphicsExtractor g,int x,int y,int r,int b,int count,int bg,int accent,double time,boolean animate){
        if(r-x<64||b-y<16)return;
        int n=Math.min(5,Math.min(count,(b-y)/30));
        for(int i=0;i<n;i++){
            int yy=y+i*30;float pulse=animate?(float)(.5+.5*Math.sin(time*3-i*.55)):0;
            int surface=Artwork.mix(bg,accent,.09f),ink=Artwork.mix(bg,accent,.16f+.12f*pulse);
            MenuChrome.round(g,x,yy,r,yy+26,surface);MenuChrome.round(g,x+4,yy+4,x+22,yy+22,ink);
            int space=r-x-34;MenuChrome.round(g,x+28,yy+5,x+28+Math.max(4,space*2/3),yy+10,ink);
            MenuChrome.round(g,x+28,yy+15,x+28+Math.max(4,space/3),yy+19,ink);
        }
    }
}
