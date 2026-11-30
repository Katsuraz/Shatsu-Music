package io.github.katsuraz.shatsu.core;

/** Distance-sensitive marquee with readable endpoint holds and continuous, eased return. */
public final class MarqueeMotion {
    private MarqueeMotion(){}
    /** Tiny label overflow can fit without motion, with at most 5% horizontal compression. */
    public static float fitScale(int pixels,int available){
        if(available<=0||pixels<=available||pixels-available>6)return 1f;
        float scale=available/(float)pixels;return scale>=.95f?scale:1f;
    }
    public static double travelSeconds(int distance){return Math.max(.95,distance/27.0+.48);}
    public static double returnSeconds(int distance){return Math.max(.9,distance/45.0+.38);}
    private static double glide(double t,double duration){
        double ramp=Math.min(.34,duration*.28),speed=1/(duration-ramp);
        t=Math.max(0,Math.min(duration,t));
        if(t<ramp)return speed*t*t/(2*ramp);
        if(t>duration-ramp){double remaining=duration-t;return 1-speed*remaining*remaining/(2*ramp);}
        return speed*(t-ramp/2);
    }
    public static double cycleSeconds(int distance){return 1.6+travelSeconds(distance)+1.4+returnSeconds(distance);}
    public static double offsetPixels(int textWidth,int available,double seconds){
        int distance=Math.max(0,textWidth-Math.max(0,available));
        if(distance==0||!Double.isFinite(seconds)||seconds<=0)return 0;
        double travel=travelSeconds(distance),back=returnSeconds(distance),phase=seconds%cycleSeconds(distance);
        if(phase<=1.6)return 0;
        phase-=1.6;if(phase<travel)return distance*glide(phase,travel);
        phase-=travel;if(phase<=1.4)return distance;
        return distance*(1-glide(phase-1.4,back));
    }
    public static int offset(int textWidth,int available,double seconds){return (int)Math.round(offsetPixels(textWidth,available,seconds));}
}
