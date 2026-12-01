package io.github.katsuraz.shatsu.core;

/** Continuous fractional scroll target and critically damped motion. Row indices are only for drawing/hit tests. */
public final class ScrollList {
    private double target,visual,velocity;
    public int first(){return (int)Math.floor(target);}
    public double visual(){return visual;}
    public int visualFirst(){return (int)Math.floor(visual);}
    public int pixelOffset(int rowHeight){return Math.min(Math.max(0,rowHeight-1),Math.max(0,(int)Math.round((visual-visualFirst())*rowHeight)));}
    public void animate(int total,int visible,double seconds){
        clamp(total,visible);double limit=max(total,visible);
        visual=Math.max(0,Math.min(limit,visual));
        if(!Double.isFinite(seconds)||seconds<=0)return;
        double dt=Math.min(.12,seconds),rate=12,delta=visual-target,change=velocity+rate*delta,decay=Math.exp(-rate*dt);
        visual=target+(delta+change*dt)*decay;velocity=(velocity-rate*change*dt)*decay;
        if(visual<0||visual>limit){visual=Math.max(0,Math.min(limit,visual));velocity=0;}
        if(Math.abs(target-visual)<.001&&Math.abs(velocity)<.015)snap();
    }
    public void snap(){visual=target;velocity=0;}
    public void jump(int row,int total,int visible){target=row;clamp(total,visible);snap();}
    public int rowAt(double y,int top,int stride){return visualFirst()+(int)Math.floor((y-top+pixelOffset(stride))/stride);}
    /** Restore a presentation-only scroll position; the next layout clamps it to current data. */
    public void restore(double position){target=visual=Double.isFinite(position)?Math.max(0,Math.min(Integer.MAX_VALUE,position)):0;velocity=0;}
    public void reset(){target=visual=velocity=0;}
    public int max(int total,int visible){return Math.max(0,total-Math.max(1,visible));}
    public int clamp(int total,int visible){target=Math.max(0,Math.min(max(total,visible),target));return first();}
    public void wheel(double delta,int total,int visible){
        if(!Double.isFinite(delta)||visible<=0)return;
        // One wheel notch advances roughly a row and a half, not a fixed three-row jump.
        target+=Math.max(-30,Math.min(30,-delta*1.5));clamp(total,visible);
    }
    public void seek(double fraction,int total,int visible){
        if(!Double.isFinite(fraction))return;
        target=Math.max(0,Math.min(1,fraction))*max(total,visible);snap();
    }
}
