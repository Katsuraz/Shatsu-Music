package io.github.katsuraz.shatsu.ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
/** Shared native UI feedback and font-independent geometric icons. */
final class MenuChrome {
    private MenuChrome(){}
    static void click(Minecraft mc){if(mc!=null)mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK,1f));}
    @FunctionalInterface interface Fill {void draw(int x,int y,int r,int b,int color);}
    static void round(GuiGraphicsExtractor g,int x,int y,int r,int b,int color){round(g::fill,x,y,r,b,3,color);}
    static void round(Fill fill,int x,int y,int r,int b,int radius,int color){if(r<=x||b<=y)return;int k=Math.max(0,Math.min(radius,Math.min((r-x)/2,(b-y)/2)));fill.draw(x,y+k,r,b-k,color);for(int i=0;i<k;i++){int inset=(int)Math.ceil(k-Math.sqrt(Math.max(0,k*k-(k-i-.5)*(k-i-.5))));fill.draw(x+inset,y+i,r-inset,y+i+1,color);fill.draw(x+inset,b-i-1,r-inset,b-i,color);}}
    static void stroke(Fill fill,int x,int y,int r,int b,int color){int dx=Math.abs(r-x),dy=Math.abs(b-y),sx=x<r?1:-1,sy=y<b?1:-1,err=dx-dy;while(true){fill.draw(x,y,x+1,y+1,color);if(x==r&&y==b)break;int e=err*2;if(e>-dy){err-=dy;x+=sx;}if(e<dx){err+=dx;y+=sy;}}}
    static void triangle(Fill fill,int cx,int cy,int size,boolean right,int color){for(int i=0;i<size;i++){int h=Math.max(0,(int)Math.round((size-1-i)*.8));int x=right?cx-size/2+i:cx+size/2-i;fill.draw(x,cy-h,x+1,cy+h+1,color);}}
    /** One optical glyph renderer for all native transports. Crossfade keeps the center visible during morph. */
    static void transport(Fill fill,String kind,int x,int y,int color,double morph){
        switch(kind){
            case "play","pause"->{double p=Math.max(0,Math.min(1,morph));int a=(int)Math.round(255*(1-p)),b=(int)Math.round(255*p);if(a>0)triangle(fill,x+1,y,9,true,(a<<24)|(color&0xffffff));if(b>0){int c=(b<<24)|(color&0xffffff);fill.draw(x-5,y-6,x-1,y+6,c);fill.draw(x+1,y-6,x+5,y+6,c);}}
            case "previous"->{triangle(fill,x+2,y,7,false,color);fill.draw(x-6,y-5,x-4,y+6,color);}
            case "next"->{triangle(fill,x-2,y,7,true,color);fill.draw(x+4,y-5,x+6,y+6,color);}
        }
    }
    static void artistPlaceholder(GuiGraphicsExtractor g,int x,int y,int size,int bg,int accent){if(size<4)return;round(g,x,y,x+size,y+size,bg);int cx=x+size/2,head=Math.max(1,size/7),cy=y+size/3;round(g::fill,cx-head,cy-head,cx+head+1,cy+head+1,head,accent);int shoulder=Math.max(2,size/4);round(g::fill,cx-shoulder,y+size*3/5,cx+shoulder+1,y+size*4/5+1,shoulder/2,accent);}
    static void scroll(GuiGraphicsExtractor g,io.github.katsuraz.shatsu.core.ScrollList s,int count,int slots,int x,int top,int bottom,int accent){if(count<=slots||bottom<=top)return;int h=bottom-top,thumb=Math.min(h,Math.max(10,h*slots/count));int y=top+(int)Math.round((h-thumb)*s.visual()/Math.max(1,s.max(count,slots)));g.fill(x,top,x+2,bottom,0x554b4358);g.fill(x,y,x+2,y+thumb,accent);}
    static void chevron(GuiGraphicsExtractor g,int x,int y,boolean right,int color){for(int i=0;i<5;i++){int xx=x+(right?2-Math.abs(i-2):Math.abs(i-2));g.fill(xx,y+i,xx+1,y+i+1,color);}}
}
