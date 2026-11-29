package io.github.katsuraz.shatsu.lyrics;

import java.util.*;

/** Pure spatial design vocabulary. No client or graphics dependencies. */
public final class SpatialDesign {
    private SpatialDesign(){}
    public static final String[] PRESETS={"Custom","Cinematic","Serenity","Velocity","Pure","Cyberpunk","Arcade","Bloom","Ethereal","Rhythm","Chromatic","Liquid","Dimension","Projection","Kawaii","Constellation","Kinetic"};
    public static final String[] PLACEMENTS={"Straight Ahead","Horizon","Sky Ring","Scatter","Orbit","Ground Plane","Wall Plane","Companion","Skywriting","Cinematic Depth","Fixed Heading","Adaptive View"};
    public static final String[] LAYOUTS={"One line","Words","Tilted words","Scatter","Stack","Rows"};
    public static final String[] MOTIONS={"Slide","Static","Float","Typewriter","Drop","Rise","Word by word","Fade","Pop","Wave","Bounce","Shake","Pulse","Sway","Glitch","Liquid wave","Depth zoom"};
    public static final String[] COLORS={"Solid","Gradient","Rainbow flow","Rainbow per verse","Track palette"};
    public static final String[] EFFECTS={"None","Soft glow","Outline","Chromatic","Sparkles"};
    public static final String[] EXITS={"None","Drift","Fade","Drop","Rise"};
    public static final String[] TYPE={"Normal","Bold","Italic","Bold italic","Uppercase"};
    public static final String[] CURVES={"Smooth","Linear","Accelerate","Smooth both","Bounce"};
    public record Style(int placement,int layout,int motion,int color,int effect,int exit,int type,int curve){}
    private static final Style[] STYLES={
        new Style(0,0,0,0,0,0,0,0),new Style(1,0,16,1,1,1,1,3),new Style(0,0,2,1,1,2,0,0),
        new Style(9,1,8,2,3,3,1,4),new Style(0,0,1,0,0,0,0,1),new Style(3,2,14,2,3,2,1,1),
        new Style(0,0,3,0,2,2,4,1),new Style(7,3,10,1,1,4,0,4),new Style(8,0,2,1,1,1,2,3),
        new Style(4,1,12,2,1,3,1,4),new Style(0,0,7,4,1,2,0,0),new Style(0,1,15,1,1,1,2,3),
        new Style(9,2,16,1,3,1,1,3),new Style(5,0,6,0,0,2,1,1),new Style(7,3,10,1,4,4,1,4),
        new Style(2,3,9,3,4,1,0,3),new Style(9,4,5,1,2,3,1,0)
    };
    public static Style preset(int n){return STYLES[Math.max(0,Math.min(STYLES.length-1,n))];}
    public static double clamp(double n){return Math.max(0,Math.min(1,n));}
    public static double ease(double t,int curve){t=clamp(t);return switch(curve){case 1->t;case 2->t*t;case 3->t*t*(3-2*t);case 4->1-Math.pow(1-t,2)*Math.abs(Math.cos(t*7));default->1-Math.pow(1-t,3);};}
    public static List<String> words(String line,int limit){
        if(line==null||line.isBlank())return List.of();
        String[] words=line.strip().split("\\s+");if(words.length<=limit)return List.of(words);
        var out=new ArrayList<String>();for(int i=0;i<limit-1;i++)out.add(words[i]);out.add(String.join(" ",Arrays.copyOfRange(words,limit-1,words.length)));return List.copyOf(out);
    }
    public static int rainbow(double phase){double a=phase*Math.PI*2;int r=(int)(160+95*Math.sin(a)),g=(int)(160+95*Math.sin(a+2.094)),b=(int)(160+95*Math.sin(a+4.189));return (r<<16)|(g<<8)|b;}
    public static int blend(int a,int b,double t){t=clamp(t);return ((int)(((a>>16)&255)*(1-t)+((b>>16)&255)*t)<<16)|((int)(((a>>8)&255)*(1-t)+((b>>8)&255)*t)<<8)|(int)((a&255)*(1-t)+(b&255)*t);}
    public static int palette(String key){return rainbow(Math.floorMod(key==null?0:key.hashCode(),360)/360.0);}
    public record Point(double angle,double distance,double elevation){}
    public static Point point(int placement,int index,int count,double phase,int seed){
        double u=count<=1?0:(index/(double)(count-1)-.5),r=1;
        return switch(placement){
            case 1->new Point(0,1.6,.16);
            case 2->new Point(u*2.0,1.2,.22);
            case 3->new Point(u*1.3+Math.sin(seed*.01+index*4.7)*.18, .7+Math.floorMod(seed+index*31,7)*.10,Math.sin(index*2.3+seed*.03)*.18);
            case 4->new Point(phase*.24+u*2.4,.75, .02);
            case 5->new Point(u*.35,.65,-.34);
            case 6->new Point(u*.35,.8,.04);
            case 7->new Point(.48+u*.5,.65,-.03);
            case 8->new Point(u*.65,1.7,.34);
            case 9->new Point(u*.7,.55+index*.16, u*.16);
            case 11->new Point(u*.45,.85,.08);
            default->new Point(0,r,0);
        };
    }
}
