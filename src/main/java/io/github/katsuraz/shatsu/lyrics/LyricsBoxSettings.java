package io.github.katsuraz.shatsu.lyrics;

/** Compact lyrics HUD preferences. Coordinates are normalized to available screen space. */
public final class LyricsBoxSettings {
    public static final String[] FALLBACKS={"Music animation","Vinyl","CD","Status text"};
    public static boolean missingLyrics(LyricsService.State state){return state==LyricsService.State.NOT_FOUND||state==LyricsService.State.ERROR||state==LyricsService.State.PLAIN;}
    public static final String[] SURFACES={"Glass","Solid","None","Outline"};
    public record Preferences(boolean enabled,Integer x,Integer y,Integer width,Integer rows,Integer scale,Integer opacity,int surface,boolean hideTitle,boolean artwork,boolean noScroll,boolean showWhenHidden,HudAppearance.Preferences appearance,Integer variant,Integer fallback){public Preferences(boolean enabled,Integer x,Integer y,Integer width,Integer rows,Integer scale,Integer opacity,int surface,boolean hideTitle,boolean artwork,boolean noScroll,boolean showWhenHidden,HudAppearance.Preferences appearance,Integer variant){this(enabled,x,y,width,rows,scale,opacity,surface,hideTitle,artwork,noScroll,showWhenHidden,appearance,variant,0);}public Preferences(boolean enabled,Integer x,Integer y,Integer width,Integer rows,Integer scale,Integer opacity,int surface,boolean hideTitle,boolean artwork,boolean noScroll,boolean showWhenHidden,HudAppearance.Preferences appearance){this(enabled,x,y,width,rows,scale,opacity,surface,hideTitle,artwork,noScroll,showWhenHidden,appearance,0);}public Preferences(boolean enabled,Integer x,Integer y,Integer width,Integer rows,Integer scale,Integer opacity,int surface,boolean hideTitle,boolean artwork,boolean noScroll,boolean showWhenHidden){this(enabled,x,y,width,rows,scale,opacity,surface,hideTitle,artwork,noScroll,showWhenHidden,null);}}
    private final HudAppearance appearance=new HudAppearance();public HudAppearance appearance(){return appearance;}
    private boolean enabled,hideTitle,artwork,noScroll,showWhenHidden;
    private int x=0,y=0,width=190,rows=5,scale=100,opacity=78,surface,variant,fallback;
    public Preferences preferences(){return new Preferences(enabled,x,y,width,rows,scale,opacity,surface,hideTitle,artwork,noScroll,showWhenHidden,appearance.preferences(),variant,fallback);}
    public void restore(Preferences p){if(p==null)return;enabled=p.enabled();x=bound(p.x(),0,0,1000);y=bound(p.y(),0,0,1000);width=bound(p.width(),190,100,420);rows=bound(p.rows(),5,1,9);scale=bound(p.scale(),100,65,160);opacity=bound(p.opacity(),78,0,100);surface=bound(p.surface(),0,0,3);hideTitle=p.hideTitle();artwork=p.artwork();noScroll=p.noScroll();showWhenHidden=p.showWhenHidden();appearance.restore(p.appearance());variant=bound(p.variant(),0,0,2);fallback=bound(p.fallback(),0,0,FALLBACKS.length-1);}
    private static int bound(Integer n,int d,int l,int r){return n==null?d:Math.max(l,Math.min(r,n));}
    public void reset(){boolean was=enabled;restore(new LyricsBoxSettings().preferences());enabled=was;}
    public boolean enabled(){return enabled;}public void toggle(){enabled=!enabled;}
    public void variant(int n){variant=bound(n,0,0,2);}public int variant(){return variant;}public String variantName(){return switch(variant){case 1->"Translation";case 2->"Romanized";default->"Original";};}public void cycleVariant(){variant=(variant+1)%3;}
    public int fallback(){return fallback;}public void fallback(int n){fallback=bound(n,0,0,FALLBACKS.length-1);}public String fallbackName(){return FALLBACKS[fallback];}
    public int width(){return width;}public void width(int n){width=bound(n,190,100,420);}
    public int rows(){return rows;}public void rows(int n){rows=bound(n,5,1,9);}
    public int scale(){return scale;}public void scale(int n){scale=bound(n,100,65,160);}
    public int backgroundTransparency(){return 100-opacity;}public void backgroundTransparency(int n){opacity(100-n);}public int backgroundAlpha(){return HudAppearance.backgroundAlpha(backgroundTransparency());}
    public int opacity(){return opacity;}public void opacity(int n){opacity=bound(n,78,0,100);}
    public int surface(){return surface;}public void surface(int n){surface=bound(n,0,0,3);}
    public boolean title(){return !hideTitle;}public void toggleTitle(){hideTitle=!hideTitle;}
    public boolean artwork(){return artwork;}public void toggleArtwork(){artwork=!artwork;}
    public boolean smooth(){return !noScroll;}public void toggleSmooth(){noScroll=!noScroll;}
    public boolean showWhenHidden(){return showWhenHidden;}public void toggleHidden(){showWhenHidden=!showWhenHidden;}
    public record Bounds(int x,int y,int width,int height,int rows,int step,float scale){public boolean contains(double px,double py){return px>=x&&px<x+width&&py>=y&&py<y+height;}}
    public Bounds bounds(int sw,int sh){int w=Math.max(1,Math.min(width,sw-12)),header=title()?artwork?27:18:5;float zoom=scale/100f;int step=Math.max(12,Math.round(15*zoom));int count=Math.max(1,Math.min(rows,(sh-12-header-6)/step));int h=Math.min(Math.max(1,sh-12),header+count*step+6);int dx=Math.max(0,sw-12-w),dy=Math.max(0,sh-12-h);return new Bounds(6+Math.round(dx*x/1000f),6+Math.round(dy*y/1000f),w,h,count,step,zoom);}
    public void place(double px,double py,int sw,int sh){var b=bounds(sw,sh);x=bound((int)Math.round((px-6)*1000/Math.max(1,sw-12-b.width())),0,0,1000);y=bound((int)Math.round((py-6)*1000/Math.max(1,sh-12-b.height())),0,0,1000);}
}
