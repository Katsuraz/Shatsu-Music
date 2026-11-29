package io.github.katsuraz.shatsu.lyrics;
/** Pure layout and contrast helpers, no game dependencies. */
public final class LyricsFit {
    private LyricsFit(){}
    public static float scale(float requested,int measured,int available){if(!Float.isFinite(requested)||requested<=0)requested=1;return Math.min(requested,Math.max(1,available)/(float)Math.max(1,measured));}
    private static double lin(int n){double x=n/255.;return x<=.04045?x/12.92:Math.pow((x+.055)/1.055,2.4);}
    private static double lum(int c){return .2126*lin(c>>16&255)+.7152*lin(c>>8&255)+.0722*lin(c&255);}
    public static double contrast(int a,int b){double x=lum(a),y=lum(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
    public static int readable(int c,int bg,double target){if(contrast(c,bg)>=target)return c;int end=contrast(0xffffffff,bg)>contrast(0xff000000,bg)?0xffffffff:0xff000000;for(int i=1;i<=16;i++){int out=0xff000000;for(int s=0;s<=16;s+=8){int a=c>>s&255,b=end>>s&255;out|=(a+(b-a)*i/16)<<s;}if(contrast(out,bg)>=target)return out;}return end;}
}
