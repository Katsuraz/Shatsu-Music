package io.github.katsuraz.shatsu.ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
/** Shared native UI feedback and font-independent geometric icons. */
final class MenuChrome {
    private MenuChrome(){}
    static void click(Minecraft mc){if(mc!=null)mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK,1f));}
    static void chevron(GuiGraphicsExtractor g,int x,int y,boolean right,int color){for(int i=0;i<5;i++){int xx=x+(right?2-Math.abs(i-2):Math.abs(i-2));g.fill(xx,y+i,xx+1,y+i+1,color);}}
}
