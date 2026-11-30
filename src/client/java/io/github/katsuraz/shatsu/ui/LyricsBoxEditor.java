package io.github.katsuraz.shatsu.ui;

import io.github.katsuraz.shatsu.core.ProviderSession;
import io.github.katsuraz.shatsu.lyrics.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** A focused layout editor. Sample lyrics are shown only in the editor when no song is synced. */
final class LyricsBoxEditor extends Screen {
    private final Screen parent;private ScreenMotion entrance;private final ProviderSession playback;private final LyricsService lyrics;private final LyricDisplay display;
    private LyricsBoxHud preview;private int page,drag=-1;private double grabX,grabY;private int initialWidth,initialRows;private double resizeX,resizeY;
    private int chooser=-1,first,rowOffset;private int moving=0;
    LyricsBoxEditor(Screen parent,ProviderSession playback,LyricsService lyrics,LyricDisplay display){super(Component.literal("HUD layout editor"));this.parent=parent;this.playback=playback;this.lyrics=lyrics;this.display=display;}
    private LyricsBoxSettings p(){return display.lyricsBox();}private LyricStudio ls(){return display.lyricStudio();}
    @Override protected void init(){if(preview==null)preview=new LyricsBoxHud(minecraft,playback,lyrics,display);}
    private int panelW(){return Math.min(230,width-16);}private int panelX(){return width-panelW()-8;}private int panelY(){return 8;}
    private int rowH(){return Math.max(19,Math.min(28,(height-72)/8));}
    private int rowY(int n){return panelY()+45+(n-rowOffset)*rowH();}
    private int rowSlots(){return Math.max(1,(height-16-(panelY()+45))/rowH());}
    private boolean rowVisible(int i){return i>=rowOffset&&i<rowOffset+rowSlots();}
    private boolean inside(double x,double y,int l,int t,int r,int b){return x>=l&&x<r&&y>=t&&y<b;}
    private void label(GuiGraphicsExtractor g,String text,int x,int y,int color){g.text(font,MenuTypography.component(text,display.effectiveFont()),x,y,color,false);}
    private void button(GuiGraphicsExtractor g,String text,int x,int y,int r,int b,int mx,int my,boolean selected){MenuChrome.round(g,x,y,r,b,selected?io.github.katsuraz.shatsu.artwork.Artwork.mix(display.menuLook().background(),display.menuLook().accent(),.36f):entrance.hover("btn:"+x+":"+y,inside(mx,my,x,y,r,b),io.github.katsuraz.shatsu.artwork.Artwork.mix(display.menuLook().background(),display.menuLook().accent(),.12f),io.github.katsuraz.shatsu.artwork.Artwork.mix(display.menuLook().background(),display.menuLook().accent(),.28f)));String s=font.width(text)<=r-x-6?text:font.plainSubstrByWidth(text,Math.max(1,r-x-13))+"…";label(g,s,x+(r-x-font.width(MenuTypography.component(s,display.effectiveFont())))/2,(y+b-9)/2,0xfff4edf9);}
    private void setting(GuiGraphicsExtractor g,String name,String value,int i,int mx,int my){if(!rowVisible(i))return;int x=panelX()+7,r=width-15,y=rowY(i),split=x+(r-x)/2;label(g,name,x,y+5,0xffdcd3e7);button(g,value,split,y,r,y+rowH()-3,mx,my,false);}
    private void slider(GuiGraphicsExtractor g,String name,int val,int min,int max,int i,int mx,int my){if(!rowVisible(i))return;int x=panelX()+7,r=width-15,y=rowY(i),l=x+(r-x)/2;label(g,name,x,y+5,0xffe0d6ed);int cy=y+rowH()/2,k=l+Math.round((r-31-l)*(val-min)/(float)(max-min));g.fill(l,cy-2,r-31,cy+2,0xff4c435a);g.fill(l,cy-2,k,cy+2,display.menuLook().accent());g.fill(k-2,cy-4,k+3,cy+5,0xfff8f2fd);label(g,Integer.toString(val),r-font.width(Integer.toString(val)),cy-4,0xffeee4f8);}
    private String on(boolean b){return b?"On":"Off";}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial){if(entrance==null)entrance=new ScreenMotion(parent);entrance.frame(page);
        // Screen base extraction supplies its normal background; no festive objects are rendered.
        super.extractRenderState(g,mx,my,partial);if(preview!=null)preview.render(g,true);var b=p().bounds(width,height);if(page==2||display.miniPlayer()){int mw=display.miniWidth(width),xx=display.miniX(width,mw),yy=display.miniY(height,38);g.fill(xx,yy,xx+mw,yy+38,0xde211e2a);g.fill(xx+5,yy+5,xx+29,yy+29,0xff4a3d5b);label(g,"♪",xx+14,yy+12,0xffd5b9ff);label(g,"Mini player",xx+35,yy+7,0xffeee5f9);label(g,"Now playing",xx+35,yy+19,0xffc2b3d2);g.fill(xx+5,yy+32,xx+mw-5,yy+34,0xff9f83bd);if(page==2){g.fill(xx,yy,xx+mw,yy+1,0xffd5b9ff);g.fill(xx,yy+37,xx+mw,yy+38,0xffd5b9ff);}}
        if(page==2){int x=b.x(),y=b.y(),r=x+b.width(),bt=y+b.height();g.fill(x,y,r,y+1,0xffd5b9ff);g.fill(x,bt-1,r,bt,0xffd5b9ff);g.fill(x,y,x+1,bt,0xffd5b9ff);g.fill(r-1,y,r,bt,0xffd5b9ff);g.fill(r-8,bt-8,r,bt,0xffd5b9ff);int bar=Math.min(290,width-12),l=(width-bar)/2,yy=height-25;g.fill(l,yy-14,l+bar,yy+20,0xee17151e);label(g,"Drag either HUD • lyric corner resizes",l+5,yy-11,0xffe8dcf5);button(g,"Done",l+5,yy+1,l+bar-5,yy+18,mx,my,true);return;}
        int x=panelX(),r=width-8,y=panelY();MenuChrome.round(g,x,y,r,height-8,0xf5000000|(display.menuLook().background()&0xffffff));entrance.reveal(g,x,y,r,height-8,display.menuLook().accent());label(g,"HUD editor",x+8,y+7,0xfff7effc);button(g,"Back",r-48,y+3,r-5,y+18,mx,my,false);
        int mid=(x+r)/2;button(g,"Layout",x+6,y+23,mid-2,y+40,mx,my,page==0);button(g,"Behavior",mid+2,y+23,r-6,y+40,mx,my,page==1);
        if(page==0){setting(g,"Show HUD",on(p().enabled()),0,mx,my);setting(g,"Move & resize","Edit position",1,mx,my);slider(g,"Box width",p().width(),100,420,2,mx,my);slider(g,"Visible lines",p().rows(),1,9,3,mx,my);slider(g,"Text size",p().scale(),65,160,4,mx,my);setting(g,"Song title",on(p().title()),5,mx,my);setting(g,"Cover art",on(p().artwork()),6,mx,my);setting(g,"Mini player",on(display.miniPlayer()),7,mx,my);setting(g,"Reset positions","Reset",8,mx,my);}
        else{setting(g,"Smooth scroll",on(p().smooth()),0,mx,my);setting(g,"Show with F1",on(p().showWhenHidden()),1,mx,my);if(rowVisible(2))label(g,"Appearance follows menu.",x+7,rowY(2)+4,0xffbbaecf);}
        if(rowSlots()<(page==0?9:3)){int barTop=rowY(rowOffset),barBottom=height-13,thumb=Math.max(10,(barBottom-barTop)*rowSlots()/(page==0?9:3)),yy=barTop+(barBottom-barTop-thumb)*rowOffset/Math.max(1,(page==0?9:3)-rowSlots());g.fill(r-4,barTop,r-2,barBottom,0xff383041);g.fill(r-4,yy,r-2,yy+thumb,0xffbba3e6);}
        if(chooser>=0){String[] options=choices();int slots=slots(),yy=y+43;g.fill(x+3,yy,r-3,height-12,0xff20202b);label(g,"Select "+(chooser==0?"surface":chooser==2?"font":"highlight"),x+9,yy+4,0xfff4ebfc);button(g,"Cancel",r-58,yy,r-7,yy+16,mx,my,false);for(int i=0;i<slots&&first+i<options.length;i++){int j=first+i,top=yy+20+i*18;button(g,options[j],x+8,top,r-8,top+16,mx,my,selected()==j);if(chooser==2&&j>0){var sample=MenuTypography.component("Aa",j-1);g.text(font,sample,r-30,top+4,0xffcdb6ec,false);}}}
    }
    private int slots(){return Math.max(1,(height-83)/18);}
    private String[] choices(){if(chooser==0)return LyricsBoxSettings.SURFACES;if(chooser==3)return LyricStudio.HIGHLIGHTS;String[] s=new String[LyricDisplay.fontCount()+1];s[0]="Follow menu";for(int i=1;i<s.length;i++)s[i]=LyricDisplay.fontName(i-1);return s;}
    private int selected(){return chooser==0?p().surface():chooser==3?ls().highlight():ls().independentFont()?ls().font(0)+1:0;}
    private void choose(int i){if(chooser==0)p().surface(i);else if(chooser==3)ls().selectHighlight(i);else ls().selectFont(i-1);chooser=-1;}
    private void open(int k){chooser=k;first=Math.max(0,Math.min(Math.max(0,choices().length-slots()),selected()-slots()/2));}
    private void slide(double x){int l=panelX()+7+(width-15-(panelX()+7))/2,r=width-46;double f=Math.max(0,Math.min(1,(x-l)/Math.max(1,r-l)));if(page==0){if(drag==2)p().width(100+(int)Math.round(f*320));if(drag==3)p().rows(1+(int)Math.round(f*8));if(drag==4)p().scale(65+(int)Math.round(f*95));}else if(drag==1)p().opacity((int)Math.round(f*100));}
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean doubled){if(e.button()!=1)return super.mouseClicked(e,doubled);double x=e.x(),y=e.y();var b=p().bounds(width,height);
        if(page==2){int bar=Math.min(290,width-12),l=(width-bar)/2;if(inside(x,y,l,height-25,l+bar,height-5)){MenuChrome.click(minecraft);page=0;rowOffset=0;return true;}int mw=display.miniWidth(width),xx=display.miniX(width,mw),yy=display.miniY(height,38);if(inside(x,y,xx,yy,xx+mw,yy+38)){drag=12;grabX=x-xx;grabY=y-yy;return true;}if(b.contains(x,y)){drag=x>=b.x()+b.width()-10&&y>=b.y()+b.height()-10?11:10;grabX=x-b.x();grabY=y-b.y();resizeX=x;resizeY=y;initialWidth=p().width();initialRows=p().rows();return true;}return true;}
        int l=panelX(),r=width-8,top=panelY();if(chooser>=0){if(inside(x,y,r-58,top+43,r-7,top+59)){MenuChrome.click(minecraft);chooser=-1;return true;}int i=(int)Math.floor((y-(top+63))/18);if(x>=l+8&&x<r-8&&i>=0&&i<slots()&&first+i<choices().length){MenuChrome.click(minecraft);choose(first+i);}else if(x<l)chooser=-1;return true;}
        if(inside(x,y,r-48,top+3,r-5,top+18)){MenuChrome.click(minecraft);onClose();return true;}if(inside(x,y,l+6,top+23,r-6,top+40)){MenuChrome.click(minecraft);page=x<(l+r)/2?0:1;rowOffset=0;return true;}
        int i=rowOffset+(int)Math.floor((y-rowY(rowOffset))/rowH());if(x<l||x>=r||!rowVisible(i)||i<0||i>(page==0?8:1))return true;
        MenuChrome.click(minecraft);if(page==0)switch(i){case 0->p().toggle();case 1->page=2;case 2,3,4->{drag=i;slide(x);}case 5->p().toggleTitle();case 6->p().toggleArtwork();case 7->display.toggleMiniPlayer();case 8->{p().reset();display.extras().resetMini();}}
        else switch(i){case 0->p().toggleSmooth();case 1->p().toggleHidden();}return true;
    }
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){if(drag==12)display.extras().placeMini(e.x()-grabX,e.y()-grabY,width,height,display.miniWidth(width),38);else if(drag==10)p().place(e.x()-grabX,e.y()-grabY,width,height);else if(drag==11){p().width(initialWidth+(int)Math.round(e.x()-resizeX));p().rows(initialRows+(int)Math.round((e.y()-resizeY)/Math.max(12,p().bounds(width,height).step())));}else if(drag>=0)slide(e.x());return true;}
    @Override public boolean mouseReleased(MouseButtonEvent e){drag=-1;return true;}
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){if(vertical==0)return true;if(chooser>=0)first=Math.max(0,Math.min(Math.max(0,choices().length-slots()),first+(int)Math.copySign(3,-vertical)));else if(page!=2)rowOffset=Math.max(0,Math.min(Math.max(0,(page==0?9:3)-rowSlots()),rowOffset+(int)Math.copySign(2,-vertical)));return true;}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public void removed(){if(preview!=null){preview.close();preview=null;}}
}
