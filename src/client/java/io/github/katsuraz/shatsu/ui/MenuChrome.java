package io.github.katsuraz.shatsu.ui;
import net.minecraft.client.Minecraft;
import io.github.katsuraz.shatsu.core.TransportGeometry;
import io.github.katsuraz.shatsu.core.MenuStyle;
import io.github.katsuraz.shatsu.core.PlayerLayout;
import java.util.function.Function;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphicsExtractor;
/** Shared native UI feedback and font-independent geometric icons. */
final class MenuChrome {
    private MenuChrome(){}
    static void click(Minecraft mc){if(mc!=null)mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK,1f));}
    @FunctionalInterface interface Fill {void draw(int x,int y,int r,int b,int color);}
    static void round(GuiGraphicsExtractor g,int x,int y,int r,int b,int color){round(g::fill,x,y,r,b,3,color);}
    static void round(Fill fill,int x,int y,int r,int b,int radius,int color){if(r<=x||b<=y)return;int k=Math.max(0,Math.min(radius,Math.min((r-x)/2,(b-y)/2)));fill.draw(x,y+k,r,b-k,color);for(int i=0;i<k;i++){int inset=(int)Math.ceil(k-Math.sqrt(Math.max(0,k*k-(k-i-.5)*(k-i-.5))));fill.draw(x+inset,y+i,r-inset,y+i+1,color);fill.draw(x+inset,b-i-1,r-inset,b-i,color);}}
    /** Shared restrained Liquid Glass edge highlight and top sheen for panels, controls, and HUD cards. */
    private static void glassRim(GuiGraphicsExtractor g,MenuStyle style,int x,int y,int r,int b,int alpha){
        if(alpha<=0||r-x<12||b-y<12)return;
        g.fill(x+5,y+1,r-5,y+2,style.topSheen(alpha));
        g.fill(x+5,b-2,r-5,b-1,style.bottomEdge(alpha));
        g.fill(x+1,y+5,x+2,b-5,style.rimHighlight(alpha));
        g.fill(r-2,y+5,r-1,b-5,style.rimShade(alpha));
    }
    /** Common native button, with identical bounds for its caller's hit test. */
    static void button(GuiGraphicsExtractor g,Font font,Function<String,Component> typography,MarqueeText marquee,
                       MenuStyle style,ScreenMotion motion,PlayerLayout.Rect rect,String label,int mx,int my,boolean enabled,boolean selected){
        if(rect.width()<=0||rect.bottom()<=rect.y())return;
        float hover=motion.amount("button:"+label+":"+rect.x()+":"+rect.y(),enabled&&rect.contains(mx,my));
        int surface=style.button(selected,enabled,hover);
        round(g::fill,rect.x(),rect.y(),rect.right(),rect.bottom(),MenuStyle.RADIUS,surface);
        if(enabled&&rect.width()>=12&&rect.bottom()-rect.y()>=10){
            g.fill(rect.x()+4,rect.y()+1,rect.right()-4,rect.y()+2,style.buttonSheen(selected,true,hover));
            if(selected||hover>.05f)g.fill(rect.x()+4,rect.bottom()-2,rect.right()-4,rect.bottom()-1,style.bottomEdge(Math.round(selected?210:150*hover)));
        }
        marquee.draw(g,font,typography,label,rect.x()+4,(rect.y()+rect.bottom()-9)/2,Math.max(0,rect.width()-8),style.buttonText(surface,enabled),false,true,motion.enabled());
    }
    /** Shared translucent Liquid Glass page surface used by native auxiliary screens. */
    static void panel(GuiGraphicsExtractor g,MenuStyle style,PlayerLayout.Rect rect){
        if(rect.width()<=0||rect.bottom()<=rect.y())return;
        round(g::fill,rect.x(),rect.y(),rect.right(),rect.bottom(),MenuStyle.RADIUS,tint(style.background(),MenuStyle.PANEL_ALPHA));
        glassRim(g,style,rect.x(),rect.y(),rect.right(),rect.bottom(),MenuStyle.PANEL_ALPHA);
    }
    /** Shared semantic list row. The same bounds drive hover feedback and caller hit testing. */
    static void row(GuiGraphicsExtractor g,MenuStyle style,ScreenMotion motion,PlayerLayout.Rect rect,
                    String key,int mx,int my,boolean enabled,boolean selected){
        if(rect.width()<=0||rect.bottom()<=rect.y())return;
        float hover=motion.amount("row:"+key,enabled&&rect.contains(mx,my));
        round(g::fill,rect.x(),rect.y(),rect.right(),rect.bottom(),MenuStyle.RADIUS,style.button(selected,enabled,hover));
        if(enabled&&(selected||hover>.05f)&&rect.width()>=12&&rect.bottom()-rect.y()>=10){
            g.fill(rect.x()+4,rect.y()+1,rect.right()-4,rect.y()+2,style.buttonSheen(selected,true,hover));
        }
    }
    static void stroke(Fill fill,int x,int y,int r,int b,int color){int dx=Math.abs(r-x),dy=Math.abs(b-y),sx=x<r?1:-1,sy=y<b?1:-1,err=dx-dy;while(true){fill.draw(x,y,x+1,y+1,color);if(x==r&&y==b)break;int e=err*2;if(e>-dy){err-=dy;x+=sx;}if(e<dx){err+=dx;y+=sy;}}}
    static void triangle(Fill fill,int cx,int cy,int size,boolean right,int color){for(int i=0;i<size;i++){int h=Math.max(0,(int)Math.round((size-1-i)*.8));int x=right?cx-size/2+i:cx+size/2-i;fill.draw(x,cy-h,x+1,cy+h+1,color);}}
    /** One optical glyph renderer for all native transports. Crossfade keeps the center visible during morph. */
    static void transport(Fill fill,String kind,int x,int y,int color,double morph){transport(fill,kind,x,y,color,morph,false);}
    static void transport(Fill fill,String kind,int x,int y,int color,double morph,boolean one){
        switch(kind){
            case "play","pause","previous","next","shuffle"->mask(fill,TransportGeometry.glyph(kind,morph),x,y,color);
            case "repeat"->mask(fill,TransportGeometry.glyph(one?"repeat-one":"repeat",morph),x,y,color);
            case "favorite","favorite-filled","grip","close","plus","chevron-left","chevron-right",
                 "music-note-small","music-note-medium","music-note","music-note-large","music-notes-medium","music-notes"
                ->mask(fill,TransportGeometry.glyph(kind,0),x,y,color);
        }
    }
    static void musicNote(GuiGraphicsExtractor g,int cx,int cy,int size,int color){musicNote(g::fill,cx,cy,size,color);}
    static void musicNote(Fill fill,int cx,int cy,int size,int color){
        if(size<6)return;
        String kind=size<=9?"music-note-small":size<=13?"music-note-medium":size<=20?"music-note":"music-note-large";
        mask(fill,TransportGeometry.glyph(kind,0),cx,cy,color);
    }
    static void musicNotes(GuiGraphicsExtractor g,int cx,int cy,int size,int color){musicNotes(g::fill,cx,cy,size,color);}
    static void musicNotes(Fill fill,int cx,int cy,int size,int color){
        if(size<10)return;
        mask(fill,TransportGeometry.glyph(size<=13?"music-notes-medium":"music-notes",0),cx,cy,color);
    }
    private static void mask(Fill fill,java.util.List<TransportGeometry.Span> spans,int x,int y,int color){
        int opacity=color>>>24;
        for(var s:spans){int alpha=(opacity*s.alpha()+127)/255;if(alpha>0)fill.draw(x+s.left(),y+s.y(),x+s.right(),y+s.y()+1,(alpha<<24)|(color&0xffffff));}
    }
    static void primaryCircle(Fill fill,int x,int y,int radius,int color){mask(fill,TransportGeometry.circle(radius),x,y,color);}
    static int tint(int color,int alpha){return (Math.max(0,Math.min(255,alpha))<<24)|(color&0xffffff);}
    /** Same backdrop for the actual HUDs and their live settings previews. Foreground opacity is independent. */
    static void hudSurface(GuiGraphicsExtractor g,io.github.katsuraz.shatsu.lyrics.LyricDisplay d,int x,int y,int r,int b,int alpha){
        if(alpha<=0||r<=x||b<=y)return;
        var ap=d.lyricsBox().appearance();var atmosphere=d.atmosphere();int bg=ap.background(d),accent=ap.accent(d),surface=ap.surface(d);
        round(g::fill,x,y,r,b,4,tint(bg,alpha));
        if(ap.gradient(d)&&r-x>8&&b-y>8){int strips=d.lightweight()?6:12,w=r-x-6;double rad=Math.toRadians(atmosphere.angle())+(atmosphere.animateGradient()&&d.animate()?Math.sin(System.nanoTime()/1e9*.45)*.35:0);for(int i=0;i<strips;i++){float px=(i+.5f)/strips-.5f,t0=(float)Math.max(0,Math.min(1,.5+px*Math.cos(rad)-.5*Math.sin(rad))),t1=(float)Math.max(0,Math.min(1,.5+px*Math.cos(rad)+.5*Math.sin(rad)));int l=x+3+i*w/strips,rr=x+3+(i+1)*w/strips;if(rr>l)g.fillGradient(l,y+3,rr,b-3,tint(io.github.katsuraz.shatsu.artwork.Artwork.mix(bg,ap.end(d),t0),alpha/2),tint(io.github.katsuraz.shatsu.artwork.Artwork.mix(bg,ap.end(d),t1),alpha/2));}}
        if(surface>=3&&r-x>8&&b-y>8){int shine=Math.round(90*(ap.independent()?45:atmosphere.gloss())/100f);g.fillGradient(x+3,y+1,r-3,y+Math.min(13,(b-y)/2),tint(0xffffff,shine*alpha/255),0);g.fill(x+4,b-2,r-4,b-1,tint(accent,alpha/4));}
        if(surface==2&&r-x>8&&b-y>8){int c=tint(accent,alpha);g.fill(x+3,y,r-3,y+1,c);g.fill(x+3,b-1,r-3,b,c);g.fill(x,y+3,x+1,b-3,c);g.fill(r-1,y+3,r,b-3,c);}
    }
    /** Shared menu surface with a restrained edge highlight for detached HUD cards. */
    static void hudCard(GuiGraphicsExtractor g,io.github.katsuraz.shatsu.lyrics.LyricDisplay d,
                        int x,int y,int r,int b,int alpha){
        if(r<=x||b<=y)return;
        hudSurface(g,d,x,y,r,b,alpha);
        if(alpha<=0||r-x<12||b-y<12)return;
        var appearance=d.lyricsBox().appearance();
        glassRim(g,MenuStyle.of(appearance.background(d),appearance.accent(d),0xfff5effb),x,y,r,b,alpha);
    }
    static void artistPlaceholder(GuiGraphicsExtractor g,int x,int y,int size,int bg,int accent){if(size<4)return;round(g,x,y,x+size,y+size,bg);int cx=x+size/2,head=Math.max(1,size/7),cy=y+size/3;round(g::fill,cx-head,cy-head,cx+head+1,cy+head+1,head,accent);int shoulder=Math.max(2,size/4);round(g::fill,cx-shoulder,y+size*3/5,cx+shoulder+1,y+size*4/5+1,shoulder/2,accent);}
    static void scroll(GuiGraphicsExtractor g,io.github.katsuraz.shatsu.core.ScrollList s,int count,int slots,int x,int top,int bottom,int accent){if(count<=slots||bottom<=top)return;int h=bottom-top,thumb=Math.min(h,Math.max(10,h*slots/count));int y=top+(int)Math.round((h-thumb)*s.visual()/Math.max(1,s.max(count,slots)));g.fill(x,top,x+2,bottom,0x554b4358);g.fill(x,y,x+2,y+thumb,accent);}
    static void chevron(GuiGraphicsExtractor g,int x,int y,boolean right,int color){
        mask(g::fill,TransportGeometry.glyph(right?"chevron-right":"chevron-left",0),x+2,y+2,color);
    }
}
