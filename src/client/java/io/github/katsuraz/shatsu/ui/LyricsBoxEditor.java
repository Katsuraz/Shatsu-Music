package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.core.*;
import io.github.katsuraz.shatsu.artwork.Artwork;
import io.github.katsuraz.shatsu.lyrics.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** The settings panel is scaled independently. The HUD preview and placement use native GUI coordinates. */
final class LyricsBoxEditor extends Screen {
    private final Screen parent;private final ProviderSession playback;private final LyricsService lyrics;private final LyricDisplay display;private final ScreenMotion motion;
    private LyricsBoxHud preview;private MiniPlayerHud miniPreview;private MenuViewport canvas=MenuViewport.fit(640,360);
    private final ScrollList layoutScroll=new ScrollList(),behaviorScroll=new ScrollList(),appearanceScroll=new ScrollList();
    private int page,drag=-1,initialWidth,initialRows;private double grabX,grabY,resizeX,resizeY;private boolean placement,confirmReset,snapping=true;
    private Integer guideX,guideY;private float[] knobs=new float[4];private boolean knobsReady;
    private static final int TOP=64,STEP=32;
    LyricsBoxEditor(Screen parent,ProviderSession playback,LyricsService lyrics,LyricDisplay display){super(Component.literal("HUD layout editor"));this.parent=parent;this.playback=playback;this.lyrics=lyrics;this.display=display;motion=new ScreenMotion(parent);}
    private LyricsBoxSettings p(){return display.lyricsBox();}
    @Override protected void init(){canvas=MenuViewport.fit(width,height);if(preview==null)preview=new LyricsBoxHud(minecraft,playback,lyrics,display);if(miniPreview==null)miniPreview=new MiniPlayerHud(minecraft,playback,display);}
    @Override public void extractBackground(GuiGraphicsExtractor g,int x,int y,float partial){}
    private int right(){return canvas.width()-10;}private int left(){return Math.max(8,right()-300);}private int end(){return canvas.height()-43;}private int slots(){return Math.max(1,(end()-TOP)/STEP);}
    private int count(){return page==0?10:page==1?4:5;}private ScrollList scroll(){return page==0?layoutScroll:page==1?behaviorScroll:appearanceScroll;}
    private int bg(){return display.menuLook().background();}private int accent(){return display.menuLook().accent();}
    private int surface(float blend){return Artwork.mix(bg(),accent(),blend);}
    private boolean inside(double x,double y,int l,int t,int r,int b){return x>=l&&x<r&&y>=t&&y<b;}
    private void label(GuiGraphicsExtractor g,String s,int x,int y,int color){g.text(font,MenuTypography.component(s,display.effectiveFont()),x,y,color,false);}
    private void btn(GuiGraphicsExtractor g,String s,int x,int y,int r,int b,int mx,int my,boolean selected){int col=selected?surface(.34f):motion.hover("btn:"+s,inside(mx,my,x,y,r,b),surface(.12f),surface(.28f));MenuChrome.round(g,x,y,r,b,col);var c=MenuTypography.component(s,display.effectiveFont());g.text(font,c,x+(r-x-font.width(c))/2,(y+b-9)/2,0xfff5eff8,false);}
    private void toggle(GuiGraphicsExtractor g,String name,boolean on,int y,int mx,int my){int x=left()+12,r=right()-12;label(g,name,x,y+11,0xffede5f1);int cy=y+15,l=r-32;MenuChrome.round(g,l,cy-6,r,cy+7,on?accent():surface(.15f));int k=on?r-8:l+8;MenuChrome.round(g,k-5,cy-5,k+5,cy+6,0xfff6f1fa);}
    private void slider(GuiGraphicsExtractor g,String name,int val,int min,int max,int idx,int y){int x=left()+12,r=right()-12,l=(x+r)/2;label(g,name,x,y+8,0xffede5f1);label(g,Integer.toString(val),r-27,y+8,0xffede5f1);float target=(val-min)/(float)(max-min);knobs[idx]=knobsReady?MenuMotion.approach(knobs[idx],target,motion.delta(),20,display.animate()&&drag!=idx+2):target;int k=l+Math.round((r-34-l)*knobs[idx]);MenuChrome.round(g,l,y+23,r-34,y+26,surface(.13f));MenuChrome.round(g,l,y+23,k,y+26,accent());MenuChrome.round(g,k-3,y+20,k+4,y+29,0xfff5eff8);}
    private void outline(GuiGraphicsExtractor g,int x,int y,int w,int h,int col){g.fill(x,y,x+w,y+1,col);g.fill(x,y+h-1,x+w,y+h,col);g.fill(x,y,x+1,y+h,col);g.fill(x+w-1,y,x+w,y+h,col);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial){
        canvas=MenuViewport.fit(width,height);motion.frame(placement?2:page);if(preview!=null)preview.render(g,true);
        var b=p().bounds(width,height);var mini=display.miniBounds(width,height);int mw=mini.width(),mh=mini.height(),xx=mini.x(),yy=mini.y();
        if((placement||display.miniPlayer())&&miniPreview!=null)miniPreview.preview(g);
        if(placement){outline(g,b.x(),b.y(),b.width(),b.height(),accent());outline(g,xx,yy,mw,mh,accent());g.fill(b.x()+b.width()-7,b.y()+b.height()-7,b.x()+b.width(),b.y()+b.height(),accent());if(guideX!=null)g.fill(guideX,0,guideX+1,height,0x99000000|(accent()&0xffffff));if(guideY!=null)g.fill(0,guideY,width,guideY+1,0x99000000|(accent()&0xffffff));}
        var pose=g.pose();pose.pushMatrix();pose.scale(canvas.scale(),canvas.scale());try{drawControls(g,canvas.pixel(mx),canvas.pixel(my));}finally{pose.popMatrix();}
    }
    private void drawControls(GuiGraphicsExtractor g,int mx,int my){
        if(placement){int w=Math.min(320,canvas.width()-16),x=(canvas.width()-w)/2,y=canvas.height()-52;MenuChrome.round(g,x,y,x+w,y+44,0xf5000000|(bg()&0xffffff));label(g,"Drag HUD • resize lyrics at corner",x+9,y+7,0xffeee5f9);btn(g,snapping?"Snap: On":"Snap: Off",x+6,y+20,x+w/2-2,y+39,mx,my,snapping);btn(g,"Done",x+w/2+2,y+20,x+w-6,y+39,mx,my,true);return;}
        int l=left(),r=right();MenuChrome.round(g,l,10,r,canvas.height()-10,0xf5000000|(bg()&0xffffff));motion.reveal(g,l,10,r,48,accent());
        label(g,"HUD editor",l+12,19,0xfff8f1fa);btn(g,"Back",r-58,14,r-8,33,mx,my,false);
        int mid=(l+r)/2,tabW=(r-l-16)/3;btn(g,"Layout",l+8,39,l+8+tabW-3,59,mx,my,page==0);btn(g,"Behavior",l+8+tabW,39,l+8+2*tabW-3,59,mx,my,page==1);btn(g,"Appearance",l+8+2*tabW,39,r-8,59,mx,my,page==2);
        var s=scroll();s.animate(count(),slots(),motion.delta());if(!display.animate())s.snap();
        g.enableScissor(l+6,TOP,r-5,end());try{for(int j=0;j<=slots()&&s.visualFirst()+j<count();j++){int i=s.visualFirst()+j,y=TOP+j*STEP-s.pixelOffset(STEP);if(y+STEP<TOP)continue;g.fill(l+12,y+STEP-1,r-12,y+STEP,0x22000000|(accent()&0xffffff));if(page==0)switch(i){
            case 0->toggle(g,"Show lyrics HUD",p().enabled(),y,mx,my);
            case 1->{label(g,"Position & size",l+12,y+10,0xffede5f1);btn(g,"Edit placement",mid,y+4,r-12,y+26,mx,my,false);}
            case 2->slider(g,"Box width",p().width(),100,420,0,y);
            case 3->slider(g,"Visible lines",p().rows(),1,9,1,y);
            case 4->slider(g,"Text size",p().scale(),65,160,2,y);
            case 5->toggle(g,"Song title",p().title(),y,mx,my);
            case 6->toggle(g,"Cover art",p().artwork(),y,mx,my);
            case 7->toggle(g,"Mini player",display.miniPlayer(),y,mx,my);
            case 8->{label(g,"Mini layout",l+12,y+10,0xffede5f1);btn(g,display.extras().miniLayoutName(),mid,y+4,r-12,y+26,mx,my,false);}
            case 9->{label(g,"Restore defaults",l+12,y+10,0xffede5f1);btn(g,"Reset",mid,y+4,r-12,y+26,mx,my,false);}
        }else if(page==1)switch(i){case 0->toggle(g,"Smooth lyrics",p().smooth(),y,mx,my);case 1->toggle(g,"Keep lyrics with F1",p().showWhenHidden(),y,mx,my);case 2->toggle(g,"Snap placement",snapping,y,mx,my);case 3->{label(g,"Lyrics language",l+12,y+10,0xffede5f1);btn(g,p().variantName(),mid,y+4,r-12,y+26,mx,my,false);}}else{var ap=p().appearance();if(i==0)toggle(g,"Independent HUD",ap.independent(),y,mx,my);else{String[] names={"","Palette","Font","Surface","Opacity"};String[] values={"",ap.paletteName(),ap.fontName(),ap.surfaceName(),ap.opacity()+"%"};label(g,names[i],l+12,y+10,ap.independent()?0xffede5f1:0xff887e90);btn(g,values[i],mid,y+4,r-12,y+26,mx,my,false);}}}}finally{g.disableScissor();}
        knobsReady=true;MenuChrome.scroll(g,s,count(),slots(),r-5,TOP,end(),accent());label(g,p().appearance().independent()?"Live preview • independent HUD":"Live preview • appearance follows menu",l+12,canvas.height()-29,0xffc8bed2);
        if(confirmReset){int y=canvas.height()/2-40;MenuChrome.round(g,l+8,y,r-8,y+77,0xff211e29);label(g,"Reset HUD layout and preferences?",l+16,y+12,0xfff7edf9);btn(g,"Cancel",l+16,y+43,mid-3,y+66,mx,my,false);btn(g,"Reset",mid+3,y+43,r-16,y+66,mx,my,true);}
    }
    private void click(){MenuChrome.click(minecraft);}
    private void slide(double x){int l=(left()+right())/2,r=right()-46;double f=Math.max(0,Math.min(1,(x-l)/Math.max(1,r-l)));if(drag==2)p().width(100+(int)Math.round(f*320));if(drag==3)p().rows(1+(int)Math.round(f*8));if(drag==4)p().scale(65+(int)Math.round(f*95));}
    @Override public boolean mouseClicked(MouseButtonEvent e,boolean doubled){
        if(e.button()!=1)return true;double x=canvas.logical(e.x()),y=canvas.logical(e.y());int l=left(),r=right(),mid=(l+r)/2;
        if(placement){int w=Math.min(320,canvas.width()-16),a=(canvas.width()-w)/2,t=canvas.height()-52;if(inside(x,y,a+6,t+20,a+w-6,t+39)){click();if(x<a+w/2)snapping=!snapping;else{placement=false;drag=-1;guideX=guideY=null;}return true;}var b=p().bounds(width,height);var mini=display.miniBounds(width,height);int mw=mini.width(),xx=mini.x(),yy=mini.y();if(inside(e.x(),e.y(),xx,yy,xx+mw,yy+mini.height())){drag=12;grabX=e.x()-xx;grabY=e.y()-yy;}else if(b.contains(e.x(),e.y())){drag=e.x()>=b.x()+b.width()-10&&e.y()>=b.y()+b.height()-10?11:10;grabX=e.x()-b.x();grabY=e.y()-b.y();resizeX=e.x();resizeY=e.y();initialWidth=p().width();initialRows=p().rows();}return true;}
        if(confirmReset){int t=canvas.height()/2-40;if(inside(x,y,l+16,t+43,mid-3,t+66)){click();confirmReset=false;}else if(inside(x,y,mid+3,t+43,r-16,t+66)){click();p().reset();display.extras().resetMini();display.extras().resetMiniLayout();confirmReset=false;knobsReady=false;}return true;}
        if(inside(x,y,r-58,14,r-8,33)){click();onClose();return true;}if(inside(x,y,l+8,39,r-8,59)){click();page=Math.min(2,Math.max(0,(int)((x-l-8)*3/(r-l-16))));return true;}
        int i=scroll().rowAt(y,TOP,STEP);if(x<l+8||x>=r-8||y<TOP||y>=end()||i<0||i>=count())return true;
        if(page==0){if(i>=2&&i<=4&&x<mid)return true;click();switch(i){case 0->p().toggle();case 1->placement=true;case 2,3,4->{drag=i;slide(x);}case 5->p().toggleTitle();case 6->p().toggleArtwork();case 7->display.toggleMiniPlayer();case 8->display.extras().cycleMiniLayout();case 9->confirmReset=true;}}else if(page==1){click();switch(i){case 0->p().toggleSmooth();case 1->p().toggleHidden();case 2->snapping=!snapping;case 3->{p().cycleVariant();lyrics.reloadVariants();}}}else{var ap=p().appearance();if(i==0){click();ap.toggle();}else if(ap.independent()&&x>=mid){click();switch(i){case 1->ap.cyclePalette();case 2->ap.cycleFont();case 3->ap.cycleSurface();case 4->ap.opacity(ap.opacity()>=100?0:Math.min(100,ap.opacity()+10));}}}return true;
    }
    private double snap(double value,int size,int total,boolean horizontal){Integer line=null;double best=value,dist=7;int[] anchors={6,total/2,total-6};double[] starts={6,(total-size)/2.0,total-6-size};if(snapping)for(int i=0;i<3;i++){double d=Math.abs(value-starts[i]);if(d<dist){dist=d;best=starts[i];line=anchors[i];}}if(horizontal)guideX=line;else guideY=line;return best;}
    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy){if(drag==12){var mini=display.miniBounds(width,height);int w=mini.width(),h=mini.height();display.extras().placeMini(snap(e.x()-grabX,w,width,true),snap(e.y()-grabY,h,height,false),width,height,w,h);}else if(drag==10){var b=p().bounds(width,height);p().place(snap(e.x()-grabX,b.width(),width,true),snap(e.y()-grabY,b.height(),height,false),width,height);}else if(drag==11){p().width(initialWidth+(int)Math.round(e.x()-resizeX));p().rows(initialRows+(int)Math.round((e.y()-resizeY)/Math.max(12,p().bounds(width,height).step())));}else if(drag>=0)slide(canvas.logical(e.x()));return true;}
    @Override public boolean mouseReleased(MouseButtonEvent e){drag=-1;guideX=guideY=null;return true;}
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){if(!placement&&!confirmReset&&drag<0&&canvas.logical(x)>=left()&&canvas.logical(y)>=TOP&&canvas.logical(y)<end())scroll().wheel(vertical,count(),slots());return true;}
    @Override public boolean keyPressed(KeyEvent e){if(e.isEscape()){if(confirmReset)confirmReset=false;else if(placement){placement=false;drag=-1;guideX=guideY=null;}else onClose();return true;}return super.keyPressed(e);}
    @Override public void onClose(){minecraft.gui.setScreen(parent);}
    @Override public void removed(){if(preview!=null){preview.close();preview=null;}if(miniPreview!=null){miniPreview.close();miniPreview=null;}}
}
