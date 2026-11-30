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
    private float originX,originY;private HudCover persistentCover;
    @Override public void removed(){if(persistentCover!=null){persistentCover.close();persistentCover=null;}}
    protected boolean fullscreen(){return false;}
    protected boolean persistentPlayer(){return !fullscreen()&&owner instanceof SearchScreen;}
    protected boolean clickPersistentPlayer(MouseButtonEvent e){return persistentPlayer()&&owner instanceof SearchScreen parent&&parent.clickAuxiliaryPlayer(e.x(),e.y(),8,vw()-8,vh()-5);}
    protected int minimumPanelWidth(){return 320;}protected int minimumPanelHeight(){return 260;}
    protected void nativeButton(GuiGraphicsExtractor g,ScreenMotion entrance,String label,int x,int y,int r,int b,int mx,int my){int bg=io.github.katsuraz.shatsu.artwork.Artwork.mix(background(),accent(),.12f),hover=io.github.katsuraz.shatsu.artwork.Artwork.mix(background(),accent(),.28f);MenuChrome.round(g,x,y,r,b,entrance.hover("button:"+label+":"+x+":"+y,mx>=x&&mx<r&&my>=y&&my<b,bg,hover));scrollingText(g,label,x+4,(y+b-9)/2,Math.max(1,r-x-8),0xfff6eff9,true);}
    protected final void fitCanvas(){var base=MenuViewport.fit(width,height);if(fullscreen()){canvas=base;originX=originY=0;return;}int size=owner instanceof SearchScreen parent?parent.chromeMenuSize():0;canvas=MenuViewport.panel(width,height,size,minimumPanelWidth(),minimumPanelHeight()+(persistentPlayer()?46:0));originX=(width-canvas.width()*canvas.scale())/2;originY=(height-canvas.height()*canvas.scale())/2;}
    protected double localX(double x){return canvas.logical(x-originX);}protected double localY(double y){return canvas.logical(y-originY);}
    protected int vw(){return canvas.width();} protected int vh(){return canvas.height()-(persistentPlayer()?46:0);}
    protected boolean motion(){return !(owner instanceof SearchScreen s)||s.menuAnimations();}
    protected int accent(){return owner instanceof SearchScreen s?s.chromeAccent():0xffd2bee8;}
    protected int background(){return owner instanceof SearchScreen s?s.chromeBackground():0xff25212c;}
    protected Component styled(String s){return owner instanceof SearchScreen parent?parent.chromeText(s):Component.literal(s);}
    protected MouseButtonEvent local(MouseButtonEvent e){return new MouseButtonEvent(localX(e.x()),localY(e.y()),e.buttonInfo());}
    @Override public void extractBackground(GuiGraphicsExtractor g,int x,int y,float p){}
    @Override public final void extractRenderState(GuiGraphicsExtractor g,int x,int y,float p){
        fitCanvas();var pose=g.pose();pose.pushMatrix();pose.translate(originX,originY);pose.scale(canvas.scale(),canvas.scale());
        try{int mx=(int)Math.floor(localX(x)),my=(int)Math.floor(localY(y));drawPage(g,mx,my,p);if(persistentPlayer()&&owner instanceof SearchScreen parent){if(persistentCover==null)persistentCover=new HudCover(minecraft);parent.drawAuxiliaryPlayer(g,mx,my,8,vw()-8,vh()-5,persistentCover);}}finally{pose.popMatrix();}
    }
    protected abstract void drawPage(GuiGraphicsExtractor g,int x,int y,float p);
}
