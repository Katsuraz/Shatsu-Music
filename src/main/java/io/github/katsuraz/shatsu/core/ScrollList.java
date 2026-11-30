package io.github.katsuraz.shatsu.core;

/** Row-based scroll state, independent of rendering and input API. */
public final class ScrollList {
    private int first;
    private double remainder,visual;
    public int first(){return first;}
    public double visual(){return visual;}
    public int visualFirst(){return (int)Math.floor(visual);}
    public int pixelOffset(int rowHeight){return (int)Math.round((visual-visualFirst())*rowHeight);}
    public void animate(int total,int visible,double seconds){
        clamp(total,visible);visual=Math.max(0,Math.min(max(total,visible),visual));
        visual+=(first-visual)*(1-Math.exp(-Math.max(0,Math.min(.12,seconds))*18));
        if(Math.abs(first-visual)<.01)visual=first;
    }
    public void snap(){visual=first;}
    public void jump(int row,int total,int visible){first=row;clamp(total,visible);remainder=0;snap();}
    public int rowAt(double y,int top,int stride){return visualFirst()+(int)Math.floor((y-top+pixelOffset(stride))/stride);}
    public void reset(){first=0;remainder=0;visual=0;}
    public int max(int total,int visible){return Math.max(0,total-Math.max(1,visible));}
    public int clamp(int total,int visible){first=Math.max(0,Math.min(max(total,visible),first));return first;}
    public void wheel(double delta,int total,int visible){
        if(!Double.isFinite(delta)||visible<=0)return;
        remainder+=Math.max(-30,Math.min(30,-delta*3));
        int rows=(int)remainder;remainder-=rows;first+=rows;clamp(total,visible);
    }
    public void seek(double fraction,int total,int visible){
        if(!Double.isFinite(fraction))return;
        first=(int)Math.round(Math.max(0,Math.min(1,fraction))*max(total,visible));remainder=0;visual=first;
    }
}
