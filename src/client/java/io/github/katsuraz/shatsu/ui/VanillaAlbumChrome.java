package io.github.katsuraz.shatsu.ui;

import io.github.katsuraz.shatsu.lyrics.AlbumSync;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** Scoped Fabric screen callbacks that apply Shatsu's glass/slimegel material to vanilla UI. */
public final class VanillaAlbumChrome {
    private VanillaAlbumChrome(){}
    private static LyricDisplay display;
    private static final AlbumSync.Style OFF=new AlbumSync.Style(0,0,0,0,0,0,0,0);
    public static AlbumSync.Style style(){return display==null?OFF:display.albumSync().style(display);}
    public static void register(LyricDisplay display){
        VanillaAlbumChrome.display=display;
        ScreenEvents.AFTER_INIT.register((client,screen,w,h)->{
            if(!AlbumSync.menu(screen.getClass().getName()))return;
            ScreenEvents.afterBackground(screen).register((s,g,mx,my,dt)->background(g,display.albumSync().style(display)));
            ScreenEvents.afterForeground(screen).register((s,g,mx,my,dt)->widgets(s,g,display.albumSync().style(display)));
        });
    }
    private static void background(GuiGraphicsExtractor g,AlbumSync.Style style){
        if(style.background()==0)return;
        int base=style.background();
        g.fillGradient(0,0,g.guiWidth(),g.guiHeight(),base,
            AlbumSync.glassShade(base));
        // A restrained top sheen gives the screen the same layered glass material as Shatsu panels.
        int shine=AlbumSync.glassShine(style.border());
        if(shine!=0)g.fillGradient(0,0,g.guiWidth(),Math.max(1,g.guiHeight()/3),shine,0);
    }
    /** Draw a restrained glass surface over a verified decorative background rectangle. */
    public static void glassSurface(GuiGraphicsExtractor g,int x,int y,int width,int height,int tint){
        if(tint==0||width<6||height<4)return;
        int right=x+width,bottom=y+height;
        int body=AlbumSync.glassFill(tint,false);
        int shine=AlbumSync.glassShine(tint);
        int rim=AlbumSync.glassEdge(tint);
        MenuChrome.round(g::fill,x,y,right,bottom,Math.min(4,height/2),body);
        if(shine!=0&&height>=8)g.fillGradient(x+2,y+1,right-2,y+Math.max(2,Math.min(4,height/2)),shine,0);
        if(rim!=0&&height>=6)g.fill(x+2,bottom-2,right-2,bottom-1,rim);
    }
    private static void widgets(Screen screen,GuiGraphicsExtractor g,AlbumSync.Style style){
        if(style.border()==0&&style.focused()==0)return;
        for(var widget:Screens.getWidgets(screen)){
            if(!widget.visible||!widget.active||!AlbumSync.widget(widget.getClass().getName()))continue;
            int x=widget.getX(),y=widget.getY(),w=widget.getWidth(),h=widget.getHeight();
            if(w<6||h<6||x<0||y<0||x+w>g.guiWidth()||y+h>g.guiHeight())continue;
            boolean focused=widget.isHoveredOrFocused();
            int fill=AlbumSync.glassFill(style.border(),focused);
            int shine=AlbumSync.glassShine(style.border());
            // Low-alpha rounded glaze overlays vanilla button bodies without replacing labels or behavior.
            MenuChrome.round(g::fill,x,y,x+w,y+h,5,fill);
            if(shine!=0&&h>=12)g.fillGradient(x+2,y+1,x+w-2,y+Math.max(2,Math.min(7,h/2)),shine,0);
            int edge=focused?style.focused():style.border();
            if(edge!=0)g.outline(x,y,x+w,y+h,edge);
            if(edge!=0&&h>=10)g.fill(x+5,y+h-2,x+w-5,y+h-1,AlbumSync.glassEdge(edge));
        }
    }
}
