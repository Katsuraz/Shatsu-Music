package io.github.katsuraz.shatsu.core;
public final class PageTransition {
    public record Shift(int outgoing,int incoming,boolean active){}
    private long start,duration;private int direction=1;private boolean active;
    public void reset(){active=false;}public boolean active(){return active;}
    public void start(long now,int direction,long duration,boolean animate){start=now;this.direction=direction<0?-1:1;this.duration=Math.max(1,duration);active=animate;}
    public Shift frame(long now,int width,boolean animate){if(!active||!animate){active=false;return new Shift(0,0,false);}double t=Math.max(0,Math.min(1,(now-start)/(double)duration));if(t>=1){active=false;return new Shift(0,0,false);}int distance=(int)Math.round(width*t*t*(3-2*t));return new Shift(-direction*distance,direction*(width-distance),true);}
}
