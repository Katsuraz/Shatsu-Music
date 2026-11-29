package io.github.katsuraz.shatsu.core;
public final class PageTransition {
    public record Shift(int outgoing,int incoming,boolean active){}
    private long start,duration;private int direction=1;private boolean active;
    private int major=-1;private String section="";private long revealStart;private boolean revealing;
    public void reset(){active=false;major=-1;section="";revealing=false;}public boolean active(){return active;}
    public void start(long now,int direction,long duration,boolean animate){start=now;this.direction=direction<0?-1:1;this.duration=Math.max(1,duration);active=animate;}
    /** Returns true only when a new major page requires an outgoing snapshot. */
    public boolean navigate(int nextMajor,String nextSection,long now,long duration,boolean animate,boolean hasSnapshot){
        if(major!=nextMajor){int previous=major;major=nextMajor;section=nextSection;revealing=false;start(now,nextMajor>=previous?1:-1,duration,animate&&previous>=0&&hasSnapshot);return active;}
        if(!section.equals(nextSection)){section=nextSection;if(!active&&animate){revealing=true;revealStart=now;}}
        if(!animate){active=false;revealing=false;}return false;
    }
    public float submenuReveal(long now,boolean animate){if(!animate||!revealing||active){revealing=false;return 0;}double t=Math.max(0,Math.min(1,(now-revealStart)/160_000_000.0));if(t>=1){revealing=false;return 0;}return (float)((1-t)*(1-t));}
    public Shift frame(long now,int width,boolean animate){if(!active||!animate){active=false;return new Shift(0,0,false);}double t=Math.max(0,Math.min(1,(now-start)/(double)duration));if(t>=1){active=false;return new Shift(0,0,false);}int distance=(int)Math.round(width*t*t*(3-2*t));return new Shift(-direction*distance,direction*(width-distance),true);}
}
