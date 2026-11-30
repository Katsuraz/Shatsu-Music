package io.github.katsuraz.shatsu.core;

/** Main-menu logical canvas independent of the vanilla GUI scale. Uniform transform for drawing and input. */
public record MenuViewport(int width,int height,float scale) {
    public static MenuViewport fit(int guiWidth,int guiHeight){
        int w=Math.max(1,guiWidth),h=Math.max(1,guiHeight);
        float scale=h/420f;
        return new MenuViewport(Math.max(1,(int)Math.floor(w/(double)scale+0.0001)),420,scale);
    }
    public double logical(double coordinate){return coordinate/scale;}
    public int pixel(double coordinate){return (int)Math.floor(logical(coordinate));}
}
