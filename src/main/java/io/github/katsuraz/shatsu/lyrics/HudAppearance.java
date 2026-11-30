package io.github.katsuraz.shatsu.lyrics;
/** Optional independent HUD styling. Shared mode retains all existing rendering behavior. */
public final class HudAppearance {
    public record Preferences(boolean independent,int palette,int font,int surface,int opacity,java.util.List<Integer> colors,Integer colorMode){public Preferences(boolean independent,int palette,int font,int surface,int opacity,java.util.List<Integer> colors){this(independent,palette,font,surface,opacity,colors,null);}public Preferences(boolean independent,int palette,int font,int surface,int opacity){this(independent,palette,font,surface,opacity,java.util.List.of());}}
    private static final int[] PALETTES={1,2,3,4,7,21,30,34,40,42,43,44,45,46,47,48,49,50,51,52,53};
    public static final String[] SURFACES={"Solid","Glass","Outline","None"};
    private boolean independent;private int palette,font=-1,surface=1,opacity=78;private final int[] colors=new int[6];private int colorMode;private final MenuLook albumLook=new MenuLook();
    public static final String[] COLOR_MODES={"Follow Menu","Album Colors","Custom Colors"};
    public int colorMode(){return independent?2:colorMode;}public String colorModeName(){return COLOR_MODES[colorMode()];}public void colorMode(int n){colorMode=Math.max(0,Math.min(2,n));independent=colorMode==2;}public void updateAlbum(LyricDisplay d,String art,io.github.katsuraz.shatsu.artwork.AlbumPalette palette,int accent,long now){albumLook.update(d,art,palette,accent,now,true);}private boolean album(){return colorMode()==1&&albumLook.album();}
    public static final String[] COLOR_NAMES={"Active lyrics","Other lyrics","Highlight","Karaoke","Gradient end","Background"};
    public boolean customized(int i){return i>=0&&i<colors.length&&colors[i]!=0;}
    public void color(int i,int color){if(i>=0&&i<colors.length)colors[i]=0xff000000|(color&0xffffff);}
    public void resetColor(int i){if(i>=0&&i<colors.length)colors[i]=0;}
    private int override(int i,int fallback){return independent&&customized(i)?colors[i]:fallback;}
    public int swatch(LyricDisplay d,int i){return switch(i){case 0->lyric(d,0,100);case 1->lyric(d,1,100);case 2->accent(d);case 3->lyric(d,3,100);case 4->lyric(d,7,100);case 5->background(d);default->0xffffffff;};}
    public boolean customLyric(int slot){return independent&&customized(switch(slot){case 0->0;case 1,2->1;case 3,6->3;case 7->4;default->-1;});}
    public Preferences preferences(){return new Preferences(independent,palette,font,surface,opacity,java.util.Arrays.stream(colors).boxed().toList(),colorMode());}
    public void restore(Preferences p){java.util.Arrays.fill(colors,0);if(p==null){independent=false;colorMode=0;palette=0;font=-1;surface=1;opacity=78;return;}colorMode(p.colorMode()==null?(p.independent()?2:0):p.colorMode());palette=Math.max(0,Math.min(PALETTES.length-1,p.palette()));font=Math.max(-1,Math.min(LyricDisplay.fontCount()-1,p.font()));surface=Math.max(0,Math.min(SURFACES.length-1,p.surface()));opacity=Math.max(0,Math.min(100,p.opacity()));if(p.colors()!=null&&(p.colors().size()==5||p.colors().size()==colors.length))for(int i=0;i<p.colors().size();i++){Integer c=p.colors().get(i);if(c!=null&&c!=0)color(i,c);}}
    public void followMenu(){colorMode(0);}public boolean independent(){return independent;}public void toggle(){colorMode(independent?0:2);}
    public String paletteName(){return LyricDisplay.presetName(PALETTES[palette]);}public void cyclePalette(){palette=(palette+1)%PALETTES.length;}
    public String fontName(){return font<0?"Follow menu":LyricDisplay.fontName(font);}public void cycleFont(){font=font+1>=LyricDisplay.fontCount()?-1:font+1;}
    public String surfaceName(){return SURFACES[surface];}public void cycleSurface(){surface=(surface+1)%SURFACES.length;}
    public static int backgroundAlpha(int transparency){return Math.round((100-Math.max(0,Math.min(100,transparency)))*2.55f);}
    public int opacity(){return opacity;}public void opacity(int value){opacity=Math.max(0,Math.min(100,value));}
    public int background(LyricDisplay d){return independent?override(5,LyricDisplay.presetBackground(PALETTES[palette])):album()?albumLook.background():d.menuLook().background();}
    public int accent(LyricDisplay d){return independent?override(2,LyricDisplay.presetAccent(PALETTES[palette])):album()?albumLook.accent():d.menuLook().accent();}
    public int end(LyricDisplay d){return independent?io.github.katsuraz.shatsu.artwork.Artwork.mix(background(d),accent(d),.25f):album()?albumLook.end():d.menuLook().end();}
    public int font(LyricDisplay d){return independent&&font>=0?font:d.effectiveFont();}
    public int surface(LyricDisplay d){return independent?switch(surface){case 1->3;case 2->2;default->1;}:d.surface();}
    public int alpha(LyricDisplay d){return independent?(surface==3?0:Math.round(opacity*2.55f)):d.menuLook().opacity(d);}
    public boolean gradient(LyricDisplay d){return independent?surface==1:album()||d.menuLook().album()||d.atmosphere().gradient();}
    public int lyric(LyricDisplay d,int slot,int opacity){if(!independent)return album()?albumLook.lyric(d,slot,opacity,false):d.menuLook().lyric(d,slot,opacity);int color=switch(slot){case 0->override(0,0xfff6effb);case 1->override(1,0xffd5cbdc);case 2->override(1,0xffb6adc1);case 3,6->override(3,accent(d));case 5->0xff101016;case 7->override(4,end(d));default->0xffc2b7ce;};if(!customLyric(slot)&&(slot==0||slot==1||slot==2||slot==3||slot==7))color=LyricsFit.readable(color,background(d),slot==0||slot==3?4.5:3);return (Math.max(0,Math.min(100,opacity))*255/100<<24)|(color&0xffffff);}
}
