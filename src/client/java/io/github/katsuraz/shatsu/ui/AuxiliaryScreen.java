package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.core.MenuViewport;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
/** Shared logical canvas for native auxiliary pages. HUD placement remains in real GUI units. */
abstract class AuxiliaryScreen extends Screen {
    protected final Screen owner;
    protected MenuViewport canvas=MenuViewport.fit(640,360);
    AuxiliaryScreen(Component title,Screen owner){super(title);this.owner=owner;}
    protected int vw(){return canvas.width();} protected int vh(){return canvas.height();}
    protected boolean motion(){return !(owner instanceof SearchScreen s)||s.menuAnimations();}
    protected int accent(){return owner instanceof SearchScreen s?s.chromeAccent():0xffd2bee8;}
    protected int background(){return owner instanceof SearchScreen s?s.chromeBackground():0xff25212c;}
    protected Component styled(String s){return owner instanceof SearchScreen parent?parent.chromeText(s):Component.literal(s);}
    protected MouseButtonEvent local(MouseButtonEvent e){return new MouseButtonEvent(canvas.logical(e.x()),canvas.logical(e.y()),e.buttonInfo());}
    @Override public void extractBackground(GuiGraphicsExtractor g,int x,int y,float p){}
    @Override public final void extractRenderState(GuiGraphicsExtractor g,int x,int y,float p){
        canvas=MenuViewport.fit(width,height);var pose=g.pose();pose.pushMatrix();pose.scale(canvas.scale(),canvas.scale());
        try{drawPage(g,canvas.pixel(x),canvas.pixel(y),p);}finally{pose.popMatrix();}
    }
    protected abstract void drawPage(GuiGraphicsExtractor g,int x,int y,float p);
}
