package io.github.katsuraz.shatsu.lyrics;
/** Optional independent HUD styling. Shared mode retains all existing rendering behavior. */
public final class HudAppearance {
    public record Preferences(boolean independent,int palette,int font,int surface,int opacity){}
    private static final int[] PALETTES={1,2,3,4,7,21,30,34,40,42,43,44,45,46,47,48,49,50,51,52,53};
    public static final String[] SURFACES={"Solid","Glass","Outline","None"};
    private boolean independent;private int palette,font=-1,surface=1,opacity=78;
    public Preferences preferences(){return new Preferences(independent,palette,font,surface,opacity);}
    public void restore(Preferences p){if(p==null){independent=false;palette=0;font=-1;surface=1;opacity=78;return;}independent=p.independent();palette=Math.max(0,Math.min(PALETTES.length-1,p.palette()));font=Math.max(-1,Math.min(LyricDisplay.fontCount()-1,p.font()));surface=Math.max(0,Math.min(SURFACES.length-1,p.surface()));opacity=Math.max(0,Math.min(100,p.opacity()));}
    public boolean independent(){return independent;}public void toggle(){independent=!independent;}
    public String paletteName(){return LyricDisplay.presetName(PALETTES[palette]);}public void cyclePalette(){palette=(palette+1)%PALETTES.length;}
    public String fontName(){return font<0?"Follow menu":LyricDisplay.fontName(font);}public void cycleFont(){font=font+1>=LyricDisplay.fontCount()?-1:font+1;}
    public String surfaceName(){return SURFACES[surface];}public void cycleSurface(){surface=(surface+1)%SURFACES.length;}
    public int opacity(){return opacity;}public void opacity(int value){opacity=Math.max(0,Math.min(100,value));}
    public int background(LyricDisplay d){return independent?LyricDisplay.presetBackground(PALETTES[palette]):d.menuLook().background();}
    public int accent(LyricDisplay d){return independent?LyricDisplay.presetAccent(PALETTES[palette]):d.menuLook().accent();}
    public int end(LyricDisplay d){return independent?io.github.katsuraz.shatsu.artwork.Artwork.mix(background(d),accent(d),.25f):d.menuLook().end();}
    public int font(LyricDisplay d){return independent&&font>=0?font:d.effectiveFont();}
    public int surface(LyricDisplay d){return independent?switch(surface){case 1->3;case 2->2;default->1;}:d.surface();}
    public int alpha(LyricDisplay d){return independent?(surface==3?0:Math.round(opacity*2.55f)):d.menuLook().opacity(d);}
    public boolean gradient(LyricDisplay d){return independent?surface==1:d.menuLook().album()||d.atmosphere().gradient();}
    public int lyric(LyricDisplay d,int slot,int opacity){if(!independent)return d.menuLook().lyric(d,slot,opacity);int color=switch(slot){case 0->0xfff6effb;case 1->0xffd5cbdc;case 2->0xffb6adc1;case 3,6->accent(d);case 5->0xff101016;case 7->end(d);default->0xffc2b7ce;};if(slot==0||slot==1||slot==2||slot==3||slot==7)color=LyricsFit.readable(color,background(d),slot==0||slot==3?4.5:3);return (Math.max(0,Math.min(100,opacity))*255/100<<24)|(color&0xffffff);}
}
