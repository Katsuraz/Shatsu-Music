package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.core.MenuViewport;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
/** Shared logical canvas for native auxiliary pages. HUD placement remains in real GUI units. */
abstract class AuxiliaryScreen extends Screen {
    protected final Screen owner;
    protected final MarqueeText marquee=new MarqueeText();
    protected void scrollingText(GuiGraphicsExtractor g,String text,int x,int y,int width,int color,boolean centered){marquee.draw(g,font,this::styled,text,x,y,width,color,false,centered,motion());}
    protected MenuViewport canvas=MenuViewport.fit(640,360);
    AuxiliaryScreen(Component title,Screen owner){super(title);this.owner=owner;}
    private float originX,originY;
    protected boolean fullscreen(){return false;}
    protected final void fitCanvas(){var base=MenuViewport.fit(width,height);if(fullscreen()){canvas=base;originX=originY=0;return;}int size=owner instanceof SearchScreen parent?parent.chromeMenuSize():0;float w=io.github.katsuraz.shatsu.core.PlayerLayout.menuWidth(base.width(),size)*base.scale(),h=io.github.katsuraz.shatsu.core.PlayerLayout.menuHeight(base.height(),size)*base.scale();float scale=Math.max(.01f,Math.min(h/404f,w/434f));int cw=(int)Math.floor(w/scale)+16,ch=(int)Math.floor(h/scale)+16;canvas=new MenuViewport(cw,ch,scale);originX=(width-cw*scale)/2;originY=(height-ch*scale)/2;}
    protected double localX(double x){return canvas.logical(x-originX);}protected double localY(double y){return canvas.logical(y-originY);}
    protected int vw(){return canvas.width();} protected int vh(){return canvas.height();}
    protected boolean motion(){return !(owner instanceof SearchScreen s)||s.menuAnimations();}
    protected int accent(){return owner instanceof SearchScreen s?s.chromeAccent():0xffd2bee8;}
    protected int background(){return owner instanceof SearchScreen s?s.chromeBackground():0xff25212c;}
    protected Component styled(String s){return owner instanceof SearchScreen parent?parent.chromeText(s):Component.literal(s);}
    protected MouseButtonEvent local(MouseButtonEvent e){return new MouseButtonEvent(localX(e.x()),localY(e.y()),e.buttonInfo());}
    @Override public void extractBackground(GuiGraphicsExtractor g,int x,int y,float p){}
    @Override public final void extractRenderState(GuiGraphicsExtractor g,int x,int y,float p){
        fitCanvas();var pose=g.pose();pose.pushMatrix();pose.translate(originX,originY);pose.scale(canvas.scale(),canvas.scale());
        try{drawPage(g,(int)Math.floor(localX(x)),(int)Math.floor(localY(y)),p);}finally{pose.popMatrix();}
    }
    protected abstract void drawPage(GuiGraphicsExtractor g,int x,int y,float p);
}
