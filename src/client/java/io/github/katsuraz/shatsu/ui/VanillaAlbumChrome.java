package io.github.katsuraz.shatsu.ui;

import io.github.katsuraz.shatsu.lyrics.AlbumSync;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** Scoped Fabric screen callbacks: no mixin, geometry/input mutation or replacement UI. */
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
        if(style.background()!=0)g.fill(0,0,g.guiWidth(),g.guiHeight(),style.background());
    }
    private static void widgets(Screen screen,GuiGraphicsExtractor g,AlbumSync.Style style){
        if(style.border()==0&&style.focused()==0)return;
        for(var widget:Screens.getWidgets(screen)){
            if(!widget.visible||!widget.active||!AlbumSync.widget(widget.getClass().getName()))continue;
            int x=widget.getX(),y=widget.getY(),w=widget.getWidth(),h=widget.getHeight();
            if(w<6||h<6||x<0||y<0||x+w>g.guiWidth()||y+h>g.guiHeight())continue;
            // Outline only: never paint over vanilla label, icon, slider value or focus semantics.
            int color=widget.isHoveredOrFocused()?style.focused():style.border();
            if(color!=0)g.outline(x,y,w,h,color);
        }
    }
}
