package io.github.katsuraz.shatsu.core;
/** Visual-only response to measured spectrum. Never changes playback position or timing. */
public final class VisualMotion {
    private float level;
    public float update(float[] bands,double dt,boolean enabled){
        if(!enabled||bands==null||bands.length==0){level=0;return 0;}
        float sum=0;int n=Math.min(4,bands.length);
        for(int i=0;i<n;i++)if(Float.isFinite(bands[i]))sum+=Math.max(0,Math.min(1,bands[i]));
        float target=sum/n;
        level=MenuMotion.approach(level,target,dt,target>level?18:7,true);
        return level;
    }
    public static double ease(double t){t=Double.isFinite(t)?Math.max(0,Math.min(1,t)):0;return t*t*(3-2*t);}
    public static double discAngle(double angle,double dt,boolean playing,boolean animate){if(!Double.isFinite(angle))angle=0;if(!animate||!playing||!Double.isFinite(dt))return angle;return (angle+Math.max(0,Math.min(.12,dt))*2.25)%(Math.PI*2);}
    public static int sweep(int width,int completed,int current,double fraction){
        int w=Math.max(0,width),c=Math.max(0,Math.min(w,completed));
        double f=Double.isFinite(fraction)?Math.max(0,Math.min(1,fraction)):0;
        return Math.min(w,c+(int)Math.round(Math.min(w,Math.max(0,current))*f));
    }
}
