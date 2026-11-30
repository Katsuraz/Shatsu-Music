package io.github.katsuraz.shatsu.core;

/** Main-menu logical canvas independent of the vanilla GUI scale. Uniform transform for drawing and input. */
public record MenuViewport(int width,int height,float scale) {
    public static MenuViewport fit(int guiWidth,int guiHeight){
        int w=Math.max(1,guiWidth),h=Math.max(1,guiHeight);
        float scale=h/420f;
        return new MenuViewport(Math.max(1,(int)Math.floor(w/(double)scale+0.0001)),420,scale);
    }
    /** Panel pages use the main logical scale whenever space permits, shrinking only to keep legacy minimum content visible. */
    public static MenuViewport panel(int guiWidth,int guiHeight,int menuSize){return panel(guiWidth,guiHeight,menuSize,320,260);}
    public static MenuViewport panel(int guiWidth,int guiHeight,int menuSize,int minWidth,int minHeight){var base=fit(guiWidth,guiHeight);float w=PlayerLayout.menuWidth(base.width(),menuSize)*base.scale(),h=PlayerLayout.menuHeight(base.height(),menuSize)*base.scale();float scale=Math.max(.001f,Math.min(base.scale(),Math.min(h/Math.max(1,minHeight),w/Math.max(1,minWidth))));return new MenuViewport((int)Math.floor(w/scale)+16,(int)Math.floor(h/scale)+16,scale);}
    public double logical(double coordinate){return coordinate/scale;}
    public int pixel(double coordinate){return (int)Math.floor(logical(coordinate));}
}
