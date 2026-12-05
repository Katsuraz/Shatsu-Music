package io.github.katsuraz.shatsu.ui;

import io.github.katsuraz.shatsu.lyrics.AlbumSync;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Screen callbacks applying Shatsu's layered glass material to vanilla screens. */
public final class VanillaAlbumChrome {
    private static final Logger LOGGER=LoggerFactory.getLogger("Shatsu/MinecraftUI");
    private static final Set<String> LOGGED=ConcurrentHashMap.newKeySet();
    private VanillaAlbumChrome(){}
    private static LyricDisplay display;
    private static final AlbumSync.Style OFF=new AlbumSync.Style(0,0,0,0,0,0,0,0);
    public static AlbumSync.Style style(){return display==null?OFF:display.albumSync().style(display);}

    public static void register(LyricDisplay display){
        VanillaAlbumChrome.display=display;
        var sync=display.albumSync();
        LOGGER.info("Minecraft UI theme hooks registered: enabled={}, source={}, intensity={}, opacity={}, menus={}, widgets={}, fallback={}",
            sync.enabled(),sync.sourceName(),sync.intensity(),sync.opacity(),sync.menus(),sync.widgets(),sync.fallback());
        ScreenEvents.AFTER_INIT.register((client,screen,w,h)->{
            String name=screen.getClass().getName();
            if(!vanillaScreen(name))return;
            ScreenEvents.afterBackground(screen).register((s,g,mx,my,dt)->background(s,g,display.albumSync().style(display)));
            ScreenEvents.afterForeground(screen).register((s,g,mx,my,dt)->widgets(s,g,display.albumSync().style(display)));
        });
    }

    private static boolean vanillaScreen(String name){
        return name.startsWith("net.minecraft.client.gui.screens.")
            ||name.startsWith("com.mojang.realmsclient.gui.screens.");
    }

    private static void background(Screen screen,GuiGraphicsExtractor g,AlbumSync.Style style){
        if(style.background()==0)return;
        int base=style.background();
        g.fillGradient(0,0,g.guiWidth(),g.guiHeight(),base,AlbumSync.glassShade(base));
        // A single rounded glass shell behind the screen's actual controls.
        int left=g.guiWidth(),top=g.guiHeight(),right=0,bottom=0,count=0;
        for(var element:Screens.getWidgets(screen)){
            if(!(element instanceof AbstractWidget widget)||!widget.visible)continue;
            int x=widget.getX(),y=widget.getY(),w=widget.getWidth(),h=widget.getHeight();
            if(w<=0||h<=0||x+w<0||y+h<0||x>g.guiWidth()||y>g.guiHeight())continue;
            left=Math.min(left,x);top=Math.min(top,y);right=Math.max(right,x+w);bottom=Math.max(bottom,y+h);count++;
        }
        if(count>=2&&right-left>=80&&bottom-top>=32){
            int pad=12,x=Math.max(2,left-pad),y=Math.max(2,top-pad);
            int r=Math.min(g.guiWidth()-2,right+pad),b=Math.min(g.guiHeight()-2,bottom+pad);
            int panelAlpha=Math.min(132,Math.max(52,(base>>>24)*2/3));
            int panel=(panelAlpha<<24)|(base&0xffffff);
            MenuChrome.round(g::fill,x,y,r,b,9,AlbumSync.glassFill(panel,false));
            g.fillGradient(x+3,y+1,r-3,y+Math.max(3,Math.min(16,(b-y)/3)),AlbumSync.glassShine(panel),0);
            g.fill(x+7,b-3,r-7,b-2,AlbumSync.glassEdge(panel));
        }
        logScreen(screen,style);
    }

    /** Apply a proper layered glass body to controls without replacing vanilla rendering or input. */
    private static void widgets(Screen screen,GuiGraphicsExtractor g,AlbumSync.Style style){
        if(style.border()==0&&style.focused()==0)return;
        for(var element:Screens.getWidgets(screen)){
            if(!(element instanceof AbstractWidget widget)||!widget.visible||!widget.active)continue;
            int x=widget.getX(),y=widget.getY(),w=widget.getWidth(),h=widget.getHeight();
            if(w<8||h<8||x<0||y<0||x+w>g.guiWidth()||y+h>g.guiHeight())continue;
            boolean focused=widget.isHoveredOrFocused();
            int fill=AlbumSync.glassFill(style.border(),focused);
            int shine=AlbumSync.glassShine(style.border());
            int edge=focused?style.focused():AlbumSync.glassEdge(style.border());
            MenuChrome.round(g::fill,x,y,x+w,y+h,Math.min(6,h/2),fill);
            if(shine!=0&&h>=10)g.fillGradient(x+2,y+1,x+w-2,y+Math.max(3,Math.min(8,h/2)),shine,0);
            if(edge!=0)g.outline(x,y,x+w,y+h,edge);
            if(edge!=0&&h>=10)g.fill(x+5,y+h-2,x+w-5,y+h-1,edge);
        }
        logScreen(screen,style);
    }

    private static void logScreen(Screen screen,AlbumSync.Style style){
        String name=screen.getClass().getName();
        if(LOGGED.add(name))LOGGER.info("Minecraft UI theme active: screen={}, backgroundAlpha={}, widgetAlpha={}, focusedAlpha={}",
            name,style.background()>>>24,style.border()>>>24,style.focused()>>>24);
    }

    /** Rounded glass surface for verified HUD background rectangles. */
    public static void glassSurface(GuiGraphicsExtractor g,int x,int y,int width,int height,int tint){
        if(tint==0||width<6||height<4)return;
        int right=x+width,bottom=y+height;
        int body=AlbumSync.glassFill(tint,false);
        int shine=AlbumSync.glassShine(tint);
        int rim=AlbumSync.glassEdge(tint);
        MenuChrome.round(g::fill,x,y,right,bottom,Math.min(5,height/2),body);
        if(shine!=0&&height>=8)g.fillGradient(x+2,y+1,right-2,y+Math.max(2,Math.min(5,height/2)),shine,0);
        if(rim!=0&&height>=6)g.fill(x+2,bottom-2,right-2,bottom-1,rim);
    }
}
