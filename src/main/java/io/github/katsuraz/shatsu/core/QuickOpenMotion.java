package io.github.katsuraz.shatsu.core;

/** Critically damped, non-overshooting quick panel entrance. Inverse mapping shares the rendered frame. */
public final class QuickOpenMotion {
    public static final long DURATION=360_000_000L;
    private QuickOpenMotion(){}
    public record Frame(float scale,float tx,float ty){
        public double x(double logical){return (logical-tx)/scale;}
        public double y(double logical){return (logical-ty)/scale;}
    }
    public static final Frame IDENTITY=new Frame(1,0,0);
    public static Frame frame(long elapsed,boolean animate,float cx,float cy){
        if(!animate||elapsed>=DURATION)return IDENTITY;
        double t=Math.max(0,elapsed)/(double)DURATION;
        double remaining=((1+8*t)*Math.exp(-8*t)-9*Math.exp(-8))/(1-9*Math.exp(-8));
        float s=1-.045f*(float)remaining;
        return new Frame(s,cx*(1-s),cy*(1-s)+18*(float)remaining);
    }
}
