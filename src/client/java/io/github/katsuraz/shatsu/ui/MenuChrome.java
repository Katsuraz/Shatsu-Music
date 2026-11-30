package io.github.katsuraz.shatsu.ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
/** Shared native UI feedback and font-independent geometric icons. */
final class MenuChrome {
    private MenuChrome(){}
    static void click(Minecraft mc){if(mc!=null)mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK,1f));}
    static void round(GuiGraphicsExtractor g,int x,int y,int r,int b,int color){if(r<=x||b<=y)return;int k=Math.min(3,Math.min((r-x)/2,(b-y)/2));g.fill(x,y+k,r,b-k,color);g.fill(x+k,y,r-k,y+k,color);g.fill(x+k,b-k,r-k,b,color);}
    static void scroll(GuiGraphicsExtractor g,io.github.katsuraz.shatsu.core.ScrollList s,int count,int slots,int x,int top,int bottom,int accent){if(count<=slots||bottom<=top)return;int h=bottom-top,thumb=Math.min(h,Math.max(10,h*slots/count));int y=top+(int)Math.round((h-thumb)*s.visual()/Math.max(1,s.max(count,slots)));g.fill(x,top,x+2,bottom,0x554b4358);g.fill(x,y,x+2,y+thumb,accent);}
    static void chevron(GuiGraphicsExtractor g,int x,int y,boolean right,int color){for(int i=0;i<5;i++){int xx=x+(right?2-Math.abs(i-2):Math.abs(i-2));g.fill(xx,y+i,xx+1,y+i+1,color);}}
}
