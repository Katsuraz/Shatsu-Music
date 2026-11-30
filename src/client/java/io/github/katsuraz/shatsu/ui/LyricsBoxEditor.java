package io.github.katsuraz.shatsu.ui;

import io.github.katsuraz.shatsu.core.*;
import io.github.katsuraz.shatsu.artwork.Artwork;
import io.github.katsuraz.shatsu.lyrics.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Native HUD placement only; every appearance control remains in the shared Looks page. */
final class LyricsBoxEditor extends Screen {
    private final Screen parent;
    private final ProviderSession playback;
    private final LyricsService lyrics;
    private final LyricDisplay display;
    private LyricsBoxHud preview;
    private MiniPlayerHud miniPreview;
    private MenuViewport canvas=MenuViewport.fit(640,360);
    private final MarqueeText marquee=new MarqueeText();
    private boolean mini,dragging,resizing,snapping=true,sample;
    private double grabX,grabY,pressX,pressY;
    private int startX,startY,startW,startRows,startStep;
    private Integer guideX,guideY;
    private record Rect(int x,int y,int w,int h){
        boolean contains(double px,double py){return px>=x&&px<x+w&&py>=y&&py<y+h;}
        boolean handle(double px,double py){return px>=x+w-9&&px<x+w+2&&py>=y+h-9&&py<y+h+2;}
    }
    LyricsBoxEditor(Screen parent,ProviderSession playback,LyricsService lyrics,LyricDisplay display){super(Component.literal("HUD layout editor"));this.parent=parent;this.playback=playback;this.lyrics=lyrics;this.display=display;}
    private LyricsBoxSettings p(){return display.lyricsBox();}
    @Override protected void init(){canvas=MenuViewport.fit(width,height);dragging=resizing=false;guideX=guideY=null;if(preview==null)preview=new LyricsBoxHud(minecraft,playback,lyrics,display);if(miniPreview==null)miniPreview=new MiniPlayerHud(minecraft,playback,display);}
    @Override public void extractBackground(GuiGraphicsExtractor g,int x,int y,float partial){}
    private Rect box(boolean isMini){if(isMini){var b=display.miniBounds(width,height);return new Rect(b.x(),b.y(),b.width(),b.height());}var b=p().bounds(width,height);return new Rect(b.x(),b.y(),b.width(),b.height());}
    private int accent(){return display.menuLook().accent();}
    private void outline(GuiGraphicsExtractor g,Rect b,boolean selected){
        int x=b.x(),y=b.y(),r=x+b.w(),bottom=y+b.h(),col=selected?accent():0x997f8797;
        g.fill(x,y,r,y+1,col);g.fill(x,bottom-1,r,bottom,col);g.fill(x,y,x+1,bottom,col);g.fill(r-1,y,r,bottom,col);
        if(selected){g.fill(r-7,bottom-7,r,bottom,col);g.fill(r-5,bottom-5,r-2,bottom-2,0xff171820);}
    }
    private void drawPreview(GuiGraphicsExtractor g,boolean isMini){if(isMini){if(miniPreview!=null)miniPreview.preview(g);}else if(preview!=null)preview.render(g,true,sample);}
    private int toolbarWidth(){return Math.max(1,Math.min(380,canvas.width()-12));}
    private int toolbarX(){return (canvas.width()-toolbarWidth())/2;}
    private int toolbarY(){return canvas.height()-56;}
    private boolean toolbarAt(double x,double y){return x>=toolbarX()&&x<toolbarX()+toolbarWidth()&&y>=toolbarY()&&y<toolbarY()+50;}
    private void label(GuiGraphicsExtractor g,String text,int x,int y,int w,int ink){marquee.draw(g,font,v->MenuTypography.component(v,display.effectiveFont()),text,x,y,w,ink,false,false,display.animate());}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial){
        canvas=MenuViewport.fit(width,height);
        drawPreview(g,!mini);drawPreview(g,mini);
        outline(g,box(!mini),false);outline(g,box(mini),true);
        if(guideX!=null)g.fill(guideX,0,guideX+1,height,0xbb000000|(accent()&0xffffff));
        if(guideY!=null)g.fill(0,guideY,width,guideY+1,0xbb000000|(accent()&0xffffff));
        var pose=g.pose();pose.pushMatrix();pose.scale(canvas.scale(),canvas.scale());
        try{
            int x=toolbarX(),y=toolbarY(),w=toolbarWidth(),bg=display.menuLook().background();
            MenuChrome.round(g,x,y,x+w,y+50,0xf5000000|(bg&0xffffff));
            var b=box(mini);
            label(g,(mini?"Mini player":"Lyrics HUD")+"  •  "+b.w()+" × "+b.h()+"  •  Drag corner to resize",x+6,y+5,w-12,0xfff5eff8);
            String[] buttons={"Lyrics","Mini",snapping?"Snap on":"Snap off",sample?"Sample":"Live", "Done"};
            for(int i=0;i<buttons.length;i++){
                int l=x+4+i*(w-8)/5,r=x+4+(i+1)*(w-8)/5-2;
                boolean selected=i==0&&!mini||i==1&&mini||i==2&&snapping||i==3&&sample||i==4;
                boolean hovered=canvas.logical(mx)>=l&&canvas.logical(mx)<r&&canvas.logical(my)>=y+21&&canvas.logical(my)<y+45;
                MenuChrome.round(g,l,y+21,r,y+45,Artwork.mix(bg,accent(),selected?.36f:hovered?.24f:.12f));
                label(g,buttons[i],l+3,y+29,Math.max(1,r-l-6),0xfff5eff8);
            }
        }finally{pose.popMatrix();}
    }
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean doubled){
        if(e.button()!=0)return true;
        double x=canvas.logical(e.x()),y=canvas.logical(e.y());
        if(toolbarAt(x,y)){
            if(y>=toolbarY()+21&&y<toolbarY()+45){
                int i=Math.max(0,Math.min(4,(int)((x-toolbarX()-4)*5/Math.max(1,toolbarWidth()-8))));
                MenuChrome.click(minecraft);
                switch(i){case 0->mini=false;case 1->mini=true;case 2->snapping=!snapping;case 3->sample=!sample;case 4->onClose();}
            }
            return true;
        }
        var active=box(mini);var other=box(!mini);
        if(!active.contains(e.x(),e.y())&&!active.handle(e.x(),e.y())){
            if(!other.contains(e.x(),e.y())&&!other.handle(e.x(),e.y()))return true;
            mini=!mini;active=other;
        }
        dragging=true;resizing=active.handle(e.x(),e.y());grabX=e.x()-active.x();grabY=e.y()-active.y();
        pressX=e.x();pressY=e.y();startX=active.x();startY=active.y();startW=active.w();startRows=p().rows();startStep=p().bounds(width,height).step();
        return true;
    }
    private void place(double x,double y){var b=box(mini);if(mini)display.extras().placeMini(x,y,width,height,b.w(),b.h());else p().place(x,y,width,height);}
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){
        if(!dragging)return true;
        if(resizing){
            if(mini){display.extras().setMiniWidth(HudPlacement.resizeWidth(startW,e.x()-pressX,startX,width,4,88,320));}
            else{
                p().width(HudPlacement.resizeWidth(startW,e.x()-pressX,startX,width,6,100,420));
                int maxRows=Math.max(1,(height-6-startY-(p().title()?p().artwork()?27:18:5)-6)/Math.max(1,startStep));
                p().rows(Math.min(maxRows,startRows+(int)Math.round((e.y()-pressY)/Math.max(1,startStep))));
            }
            place(startX,startY);
        }else{
            var b=box(mini);var other=box(!mini);int margin=mini?4:6;
            var xx=HudPlacement.snap(e.x()-grabX,b.w(),width,margin,snapping,other.x(),other.w());
            var yy=HudPlacement.snap(e.y()-grabY,b.h(),height,margin,snapping,other.y(),other.h());
            guideX=xx.guide();guideY=yy.guide();place(xx.start(),yy.start());
        }
        return true;
    }
    @Override public boolean mouseReleased(MouseButtonEvent e){dragging=resizing=false;guideX=guideY=null;return true;}
    @Override public boolean keyPressed(KeyEvent e){if(e.isEscape()){onClose();return true;}return super.keyPressed(e);}
    @Override public void onClose(){dragging=resizing=false;guideX=guideY=null;minecraft.gui.setScreen(parent);}
    @Override public void removed(){if(preview!=null){preview.close();preview=null;}if(miniPreview!=null){miniPreview.close();miniPreview=null;}}
}
