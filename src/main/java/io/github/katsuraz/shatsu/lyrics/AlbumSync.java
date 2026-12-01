package io.github.katsuraz.shatsu.lyrics;

import java.util.Set;
import io.github.katsuraz.shatsu.artwork.Artwork;

/** Local, opt-in decorative styling. Independent from shareable Shatsu themes. */
public final class AlbumSync {
    public static final String[] SOURCES={"Album colors","Shatsu theme","Custom color","Vanilla"};
    public record Preferences(boolean enabled,int source,int intensity,int opacity,boolean menus,boolean widgets,boolean fallback,int color){
        public Preferences {
            source=Math.max(0,Math.min(3,source));intensity=percent(intensity);opacity=percent(opacity);
            color=0xff000000|(color&0xffffff);
        }
    }
    public static final Preferences DEFAULT=new Preferences(false,0,65,65,true,true,false,0xffb89be6);
    private Preferences prefs=DEFAULT;
    private static int percent(int n){return Math.max(0,Math.min(100,n));}
    public Preferences preferences(){return prefs;}
    public void restore(Preferences p){prefs=p==null?DEFAULT:p;}
    public void reset(){prefs=DEFAULT;}
    public boolean enabled(){return prefs.enabled();}
    public int source(){return prefs.source();}
    public String sourceName(){return SOURCES[source()];}
    public int intensity(){return prefs.intensity();}
    public int opacity(){return prefs.opacity();}
    public boolean menus(){return prefs.menus();}
    public boolean widgets(){return prefs.widgets();}
    public boolean fallback(){return prefs.fallback();}
    public int color(){return prefs.color();}
    public void enabled(boolean v){prefs=new Preferences(v,source(),intensity(),opacity(),menus(),widgets(),fallback(),color());}
    public void source(int v){prefs=new Preferences(enabled(),v,intensity(),opacity(),menus(),widgets(),fallback(),color());}
    public void intensity(int v){prefs=new Preferences(enabled(),source(),v,opacity(),menus(),widgets(),fallback(),color());}
    public void opacity(int v){prefs=new Preferences(enabled(),source(),intensity(),v,menus(),widgets(),fallback(),color());}
    public void menus(boolean v){prefs=new Preferences(enabled(),source(),intensity(),opacity(),v,widgets(),fallback(),color());}
    public void widgets(boolean v){prefs=new Preferences(enabled(),source(),intensity(),opacity(),menus(),v,fallback(),color());}
    public void fallback(boolean v){prefs=new Preferences(enabled(),source(),intensity(),opacity(),menus(),widgets(),v,color());}
    public void color(int v){prefs=new Preferences(enabled(),source(),intensity(),opacity(),menus(),widgets(),fallback(),v);}
    public int channel(int i){return color()>>((2-Math.floorMod(i,3))*8)&255;}
    public void channel(int i,int v){int shift=(2-Math.floorMod(i,3))*8;color((color()&~(255<<shift))|(Math.max(0,Math.min(255,v))<<shift));}
    public record Style(int background,int border,int focused){}
    private static final Style OFF=new Style(0,0,0);
    private static int alpha(int rgb,int a){return a<=0?0:(Math.min(255,a)<<24)|(rgb&0xffffff);}
    private Preferences cachedPreferences;private int cachedBg,cachedAccent;private Style cached=OFF;
    /** One small immutable snapshot; do not modify vanilla text or gameplay colors. */
    public Style style(LyricDisplay d){
        if(!enabled()||source()==3||intensity()==0||opacity()==0||!menus()&&!widgets())return OFF;
        MenuLook look=source()==0&&d.albumLook().album()?d.albumLook():d.menuLook();
        if(source()==0&&!d.albumLook().album()&&!fallback())return OFF;
        int ac=source()==2?color():look.accent();
        int bg=source()==2?Artwork.mix(0xff101014,ac,.32f):Artwork.mix(look.background(),ac,.20f);
        if(prefs.equals(cachedPreferences)&&bg==cachedBg&&ac==cachedAccent)return cached;
        cachedPreferences=prefs;cachedBg=bg;cachedAccent=ac;
        float strength=intensity()/100f*opacity()/100f;
        return cached=new Style(menus()?alpha(bg,Math.round(150*strength)):0,
            widgets()?alpha(ac,Math.round(155*strength)):0,
            widgets()?alpha(ac,Math.round(245*strength)):0);
    }
    private static final Set<String> MENUS=Set.of(
        "net.minecraft.client.gui.screens.PauseScreen",
        "net.minecraft.client.gui.screens.options.OptionsScreen",
        "net.minecraft.client.gui.screens.options.VideoSettingsScreen",
        "net.minecraft.client.gui.screens.options.SoundOptionsScreen",
        "net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen",
        "net.minecraft.client.gui.screens.options.ChatOptionsScreen",
        "net.minecraft.client.gui.screens.options.LanguageSelectScreen",
        "net.minecraft.client.gui.screens.options.MouseSettingsScreen",
        "net.minecraft.client.gui.screens.options.controls.ControlsScreen",
        "net.minecraft.client.gui.screens.options.controls.KeyBindsScreen");
    private static final Set<String> WIDGETS=Set.of(
        "net.minecraft.client.gui.components.Button",
        "net.minecraft.client.gui.components.CycleButton",
        "net.minecraft.client.gui.components.AbstractOptionSliderButton",
        "net.minecraft.client.gui.components.OptionsList$OptionInstanceWidget",
        "net.minecraft.client.gui.components.Checkbox");
    public static boolean menu(String type){return type!=null&&MENUS.contains(type);}
    public static boolean widget(String type){return type!=null&&WIDGETS.contains(type);}
}
