package io.github.katsuraz.shatsu.core;

/** Pixel marquee: start hold, steady right-to-left travel, end hold, then restart. */
public final class MarqueeMotion {
    private MarqueeMotion(){}
    public static int offset(int textWidth,int available,double seconds){
        int distance=Math.max(0,textWidth-Math.max(0,available));
        if(distance==0||!Double.isFinite(seconds)||seconds<=0)return 0;
        double travel=distance/30.0,phase=seconds%(1.15+travel+1.25);
        return (int)Math.round(Math.max(0,Math.min(distance,(phase-1.15)*30)));
    }
}
