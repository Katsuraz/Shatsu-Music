package io.github.katsuraz.shatsu.lyrics;

/** Stable visual row origin. Large seeks and source changes snap rather than scroll through unrelated verses. */
public final class LyricMotion {
    private Object source;
    private int previous=-2;
    private double visual;
    public void reset(){source=null;previous=-2;visual=0;}
    public double update(Object identity,int active,int count,int visible,double dt,boolean animate){
        return update(identity,active,count,visible,dt,animate,visible/2);}
    public double update(Object identity,int active,int count,int visible,double dt,boolean animate,int focus){
        int target=Math.max(0,Math.min(Math.max(0,count-visible),active-Math.max(0,Math.min(visible-1,focus))));
        if(source!=identity||!animate||Math.abs(active-previous)>1||!Double.isFinite(dt))visual=target;
        else{
            visual+=(target-visual)*(1-Math.exp(-Math.max(0,Math.min(.12,dt))*13));
            if(Math.abs(target-visual)<.01)visual=target;
        }
        source=identity;previous=active;
        visual=Math.max(0,Math.min(Math.max(0,count-visible),visual));return visual;
    }
}
