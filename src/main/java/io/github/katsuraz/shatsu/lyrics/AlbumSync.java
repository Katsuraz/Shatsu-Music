package io.github.katsuraz.shatsu.lyrics;

import java.util.Set;
import io.github.katsuraz.shatsu.artwork.Artwork;

/** Local, opt-in decorative styling. Independent from shareable Shatsu themes. */
public final class AlbumSync {
    public static final String[] SOURCES={"Album colors","Shatsu theme","Custom color","Vanilla"};
    public record Preferences(boolean enabled,int source,int intensity,int opacity,boolean menus,boolean widgets,boolean fallback,int color,Boolean containers,Boolean hotbar,Boolean chat,Boolean scoreboard,Boolean playerList,Boolean bossBar){
        public Preferences(boolean enabled,int source,int intensity,int opacity,boolean menus,boolean widgets,boolean fallback,int color){this(enabled,source,intensity,opacity,menus,widgets,fallback,color,false,false,false,false,false,false);}
        public Preferences(boolean enabled,int source,int intensity,int opacity,boolean menus,boolean widgets,boolean fallback,int color,Boolean containers,Boolean hotbar,Boolean chat,Boolean scoreboard){this(enabled,source,intensity,opacity,menus,widgets,fallback,color,containers,hotbar,chat,scoreboard,false,false);}
        public Preferences {
            source=Math.max(0,Math.min(3,source));intensity=percent(intensity);opacity=percent(opacity);
            color=0xff000000|(color&0xffffff);containers=Boolean.TRUE.equals(containers);hotbar=Boolean.TRUE.equals(hotbar);chat=Boolean.TRUE.equals(chat);scoreboard=Boolean.TRUE.equals(scoreboard);playerList=Boolean.TRUE.equals(playerList);bossBar=Boolean.TRUE.equals(bossBar);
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
    public void enabled(boolean v){prefs=new Preferences(v,source(),intensity(),opacity(),menus(),widgets(),fallback(),color(),containers(),hotbar(),chat(),scoreboard(),playerList(),bossBar());}
    public void source(int v){prefs=new Preferences(enabled(),v,intensity(),opacity(),menus(),widgets(),fallback(),color(),containers(),hotbar(),chat(),scoreboard(),playerList(),bossBar());}
    public void intensity(int v){prefs=new Preferences(enabled(),source(),v,opacity(),menus(),widgets(),fallback(),color(),containers(),hotbar(),chat(),scoreboard(),playerList(),bossBar());}
    public void opacity(int v){prefs=new Preferences(enabled(),source(),intensity(),v,menus(),widgets(),fallback(),color(),containers(),hotbar(),chat(),scoreboard(),playerList(),bossBar());}
    public void menus(boolean v){prefs=new Preferences(enabled(),source(),intensity(),opacity(),v,widgets(),fallback(),color(),containers(),hotbar(),chat(),scoreboard(),playerList(),bossBar());}
    public void widgets(boolean v){prefs=new Preferences(enabled(),source(),intensity(),opacity(),menus(),v,fallback(),color(),containers(),hotbar(),chat(),scoreboard(),playerList(),bossBar());}
    public void fallback(boolean v){prefs=new Preferences(enabled(),source(),intensity(),opacity(),menus(),widgets(),v,color(),containers(),hotbar(),chat(),scoreboard(),playerList(),bossBar());}
    public void color(int v){prefs=new Preferences(enabled(),source(),intensity(),opacity(),menus(),widgets(),fallback(),v,containers(),hotbar(),chat(),scoreboard(),playerList(),bossBar());}
    public boolean containers(){return Boolean.TRUE.equals(prefs.containers());}
    public boolean hotbar(){return Boolean.TRUE.equals(prefs.hotbar());}
    public boolean chat(){return Boolean.TRUE.equals(prefs.chat());}
    public boolean scoreboard(){return Boolean.TRUE.equals(prefs.scoreboard());}
    public boolean playerList(){return Boolean.TRUE.equals(prefs.playerList());}
    public boolean bossBar(){return Boolean.TRUE.equals(prefs.bossBar());}
    public void containers(boolean v){prefs=new Preferences(enabled(),source(),intensity(),opacity(),menus(),widgets(),fallback(),color(),v,hotbar(),chat(),scoreboard(),playerList(),bossBar());}
    public void hotbar(boolean v){prefs=new Preferences(enabled(),source(),intensity(),opacity(),menus(),widgets(),fallback(),color(),containers(),v,chat(),scoreboard(),playerList(),bossBar());}
    public void chat(boolean v){prefs=new Preferences(enabled(),source(),intensity(),opacity(),menus(),widgets(),fallback(),color(),containers(),hotbar(),v,scoreboard(),playerList(),bossBar());}
    public void scoreboard(boolean v){prefs=new Preferences(enabled(),source(),intensity(),opacity(),menus(),widgets(),fallback(),color(),containers(),hotbar(),chat(),v,playerList(),bossBar());}
    public void playerList(boolean v){prefs=new Preferences(enabled(),source(),intensity(),opacity(),menus(),widgets(),fallback(),color(),containers(),hotbar(),chat(),scoreboard(),v,bossBar());}
    public void bossBar(boolean v){prefs=new Preferences(enabled(),source(),intensity(),opacity(),menus(),widgets(),fallback(),color(),containers(),hotbar(),chat(),scoreboard(),playerList(),v);}
    public int channel(int i){return color()>>((2-Math.floorMod(i,3))*8)&255;}
    public void channel(int i,int v){int shift=(2-Math.floorMod(i,3))*8;color((color()&~(255<<shift))|(Math.max(0,Math.min(255,v))<<shift));}
    public record Style(int background,int border,int focused,int container,int hotbar,int selection,int chat,int scoreboard,int playerList,int bossBar){public Style(int background,int border,int focused,int container,int hotbar,int selection,int chat,int scoreboard){this(background,border,focused,container,hotbar,selection,chat,scoreboard,0,0);}}
    private static final Style OFF=new Style(0,0,0,0,0,0,0,0,0,0);
    private static int alpha(int rgb,int a){return a<=0?0:(Math.min(255,a)<<24)|(rgb&0xffffff);}
    private Preferences cachedPreferences;private int cachedBg,cachedAccent;private Style cached=OFF;
    /** One small immutable snapshot; do not modify vanilla text or gameplay colors. */
    public Style style(LyricDisplay d){
        if(!enabled()||source()==3||intensity()==0||opacity()==0||!menus()&&!widgets()&&!containers()&&!hotbar()&&!chat()&&!scoreboard()&&!playerList()&&!bossBar())return OFF;
        MenuLook look=source()==0&&d.albumLook().album()?d.albumLook():d.menuLook();
        if(source()==0&&!d.albumLook().album()&&!fallback())return OFF;
        int ac=source()==2?color():look.accent();
        int bg=source()==2?Artwork.mix(0xff101014,ac,.32f):Artwork.mix(look.background(),ac,.20f);
        if(prefs.equals(cachedPreferences)&&bg==cachedBg&&ac==cachedAccent)return cached;
        cachedPreferences=prefs;cachedBg=bg;cachedAccent=ac;
        float strength=intensity()/100f*opacity()/100f;
        return cached=new Style(menus()?alpha(bg,Math.round(150*strength)):0,
            widgets()?alpha(ac,Math.round(155*strength)):0,
            widgets()?alpha(ac,Math.round(245*strength)):0,
            containers()?alpha(Artwork.mix(0xffeeeeee,ac,.48f),Math.round(85*strength)):0,
            hotbar()?alpha(ac,Math.round(105*strength)):0,
            hotbar()?alpha(ac,Math.round(210*strength)):0,
            chat()?alpha(ac,Math.round(100*strength)):0,
            scoreboard()?alpha(ac,Math.round(100*strength)):0,
            playerList()?alpha(ac,Math.round(100*strength)):0,
            bossBar()?alpha(ac,Math.round(100*strength)):0);
    }
    /** Readable translucent material body; vanilla controls remain visible underneath. */
    public static int glassFill(int tint,boolean focused){
        int a=tint>>>24;
        if(a==0)return 0;
        return alpha(tint,Math.min(a-1,Math.max(8,Math.min(104,Math.round(a*(focused?.82f:.66f))))));
    }
    /** Broad upper reflection, characteristic of liquid glass and slime gel. */
    public static int glassShine(int tint){
        int a=tint>>>24;
        if(a==0)return 0;
        return alpha(0xffffffff,Math.min(a,Math.max(6,Math.min(76,Math.round(a*.48f)))));
    }
    /** Visible lower rim, with a stronger edge on focused surfaces. */
    public static int glassEdge(int tint){
        int a=tint>>>24;
        if(a==0)return 0;
        return alpha(tint,Math.min(a,Math.max(8,Math.min(92,Math.round(a*.78f)))));
    }
    /** Darken the lower half of the themed screen backdrop without changing its hue. */
    public static int glassShade(int tint){
        int a=tint>>>24;
        int rgb=Artwork.mix(0xff08090d,0xff000000|(tint&0xffffff),.72f);
        return alpha(rgb,Math.min(255,a));
    }
    /** Only recolor neutral black backgrounds, retaining vanilla fade/opacity and dark contrast. */
    public static int backgroundTint(int original,int tint){
        if(tint==0||(original>>>24)==0||(original&0xffffff)!=0)return original;
        int rgb=Artwork.mix(0xff000000,0xff000000|(tint&0xffffff),(tint>>>24)/255f);
        return (original&0xff000000)|(rgb&0xffffff);
    }
    private static final Set<String> CONTAINERS=Set.of(
        "net.minecraft.client.gui.screens.inventory.InventoryScreen",
        "net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen",
        "net.minecraft.client.gui.screens.inventory.ContainerScreen",
        "net.minecraft.client.gui.screens.inventory.CraftingScreen",
        "net.minecraft.client.gui.screens.inventory.FurnaceScreen",
        "net.minecraft.client.gui.screens.inventory.BlastFurnaceScreen",
        "net.minecraft.client.gui.screens.inventory.SmokerScreen",
        "net.minecraft.client.gui.screens.inventory.MerchantScreen",
        "net.minecraft.client.gui.screens.inventory.AnvilScreen",
        "net.minecraft.client.gui.screens.inventory.EnchantmentScreen",
        "net.minecraft.client.gui.screens.inventory.CrafterScreen",
        "net.minecraft.client.gui.screens.inventory.BeaconScreen",
        "net.minecraft.client.gui.screens.inventory.BrewingStandScreen",
        "net.minecraft.client.gui.screens.inventory.CartographyTableScreen",
        "net.minecraft.client.gui.screens.inventory.DispenserScreen",
        "net.minecraft.client.gui.screens.inventory.GrindstoneScreen",
        "net.minecraft.client.gui.screens.inventory.HopperScreen",
        "net.minecraft.client.gui.screens.inventory.LoomScreen",
        "net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen",
        "net.minecraft.client.gui.screens.inventory.StonecutterScreen");
    private static final Set<String> TEXTURES=Set.of(
        "minecraft:textures/gui/container/inventory.png",
        "minecraft:textures/gui/container/generic_54.png",
        "minecraft:textures/gui/container/crafting_table.png",
        "minecraft:textures/gui/container/furnace.png",
        "minecraft:textures/gui/container/blast_furnace.png",
        "minecraft:textures/gui/container/smoker.png",
        "minecraft:textures/gui/container/villager.png",
        "minecraft:textures/gui/container/anvil.png",
        "minecraft:textures/gui/container/enchanting_table.png",
        "minecraft:textures/gui/container/beacon.png",
        "minecraft:textures/gui/container/brewing_stand.png",
        "minecraft:textures/gui/container/cartography_table.png",
        "minecraft:textures/gui/container/crafter.png",
        "minecraft:textures/gui/container/dispenser.png",
        "minecraft:textures/gui/container/grindstone.png",
        "minecraft:textures/gui/container/hopper.png",
        "minecraft:textures/gui/container/loom.png",
        "minecraft:textures/gui/container/shulker_box.png",
        "minecraft:textures/gui/container/stonecutter.png");
    public static boolean container(String type){return type!=null&&CONTAINERS.contains(type);}
    public static boolean containerTexture(String id){return id!=null&&(TEXTURES.contains(id)||id.startsWith("minecraft:textures/gui/container/creative_inventory/tab_")&&id.endsWith(".png"));}
    public static int hotbarSprite(String id){
        if(id==null)return 0;
        return switch(id){case "minecraft:hud/hotbar","minecraft:hud/hotbar_offhand_left","minecraft:hud/hotbar_offhand_right"->1;case "minecraft:hud/hotbar_selection"->2;default->0;};
    }
    private static final Set<String> MENUS=Set.of(
        "net.minecraft.client.gui.screens.TitleScreen",
        "net.minecraft.client.gui.screens.DeathScreen",
        "net.minecraft.client.gui.screens.worldselection.SelectWorldScreen",
        "net.minecraft.client.gui.screens.worldselection.CreateWorldScreen",
        "net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen",
        "net.minecraft.client.gui.screens.packs.PackSelectionScreen",
        "net.minecraft.client.gui.screens.options.SkinCustomizationScreen",
        "net.minecraft.client.gui.screens.options.OnlineOptionsScreen",
        "net.minecraft.client.gui.screens.options.FontOptionsScreen",
        "net.minecraft.client.gui.screens.PauseScreen",
        "net.minecraft.client.gui.screens.options.OptionsScreen",
        "net.minecraft.client.gui.screens.options.VideoSettingsScreen",
        "net.minecraft.client.gui.screens.options.SoundOptionsScreen",
        "net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen",
        "net.minecraft.client.gui.screens.options.ChatOptionsScreen",
        "net.minecraft.client.gui.screens.options.LanguageSelectScreen",
        "net.minecraft.client.gui.screens.options.MouseSettingsScreen",
        "net.minecraft.client.gui.screens.options.controls.ControlsScreen",
        "net.minecraft.client.gui.screens.options.controls.KeyBindsScreen",
        "net.minecraft.client.gui.screens.worldselection.EditWorldScreen",
        "net.minecraft.client.gui.screens.worldselection.WorldCreationGameRulesScreen",
        "net.minecraft.client.gui.screens.options.InWorldGameRulesScreen",
        "net.minecraft.client.gui.screens.CreditsAndAttributionScreen",
        "com.mojang.realmsclient.RealmsMainScreen");
    private static final Set<String> WIDGETS=Set.of(
        "net.minecraft.client.gui.components.Button",
        "net.minecraft.client.gui.components.CycleButton",
        "net.minecraft.client.gui.components.AbstractOptionSliderButton",
        "net.minecraft.client.gui.components.OptionsList$OptionInstanceWidget",
        "net.minecraft.client.gui.components.Checkbox");
    public static boolean menu(String type){return type!=null&&MENUS.contains(type);}
    public static boolean widget(String type){return type!=null&&WIDGETS.contains(type);}
}
