package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.core.MenuMotion;
import io.github.katsuraz.shatsu.artwork.Artwork;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
/** Screen-local decorative motion. Never transform input coordinates or browser pixels. */
final class ScreenMotion {
    private final MenuMotion motion=new MenuMotion();private long last;private double dt=.016;
    private final Screen parent;
    ScreenMotion(Screen parent){this.parent=parent;}
    void frame(int section){long now=System.nanoTime();dt=last==0?.016:Math.min(.12,Math.max(0,(now-last)/1e9));last=now;if(parent instanceof SearchScreen s)dt=s.chromeDelta(dt);motion.frame(section,dt,enabled());}
    double delta(){return dt;}
    boolean enabled(){return !(parent instanceof SearchScreen s)||s.menuAnimations();}
    float amount(String key,boolean hot){return motion.hover(key,hot);}
    int hover(String key,boolean hot,int base,int highlight){return Artwork.mix(base,highlight,amount(key,hot));}
    void reveal(GuiGraphicsExtractor g,int x,int y,int r,int b,int accent){
        if(r-x<4||b-y<3||!enabled())return;float a=Math.max(motion.opening(),motion.reveal());if(a<.01f)return;
        int alpha=Math.round(100*a),mid=(x+r)/2,half=Math.round((r-x-4)*(1-a*.7f)/2);
        g.fill(mid-half,y+1,mid+half,y+3,(alpha<<24)|(accent&0xffffff));
        if(b-y>16){int depth=Math.min(12,b-y-4);g.fillGradient(x+2,y+3,r-2,y+3+depth,((alpha/3)<<24)|(accent&0xffffff),0);}
    }
}
