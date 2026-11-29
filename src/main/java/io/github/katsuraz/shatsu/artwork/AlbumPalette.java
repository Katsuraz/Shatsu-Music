package io.github.katsuraz.shatsu.artwork;

import java.awt.Color;

/** A bounded cover-derived menu palette. The stored manual theme is never mutated. */
public record AlbumPalette(int background,int end,int accent) {
    public static AlbumPalette extract(int[] pixels){
        long[] weights=new long[24], reds=new long[24], greens=new long[24], blues=new long[24];
        long r=0,g=0,b=0,n=0;float[] h=new float[3];
        for(int c:pixels){
            if((c>>>24)<180)continue;
            int rr=c>>16&255,gg=c>>8&255,bb=c&255;
            r+=rr;g+=gg;b+=bb;n++;
            Color.RGBtoHSB(rr,gg,bb,h);
            if(h[1]<.15f||h[2]<.10f)continue;
            int i=Math.min(23,(int)(h[0]*24)),w=1+Math.round(100*h[1]*h[2]);
            weights[i]+=w;reds[i]+=(long)rr*w;greens[i]+=(long)gg*w;blues[i]+=(long)bb*w;
        }
        if(n==0)return null;
        int primary=-1,secondary=-1;
        for(int i=0;i<24;i++)if(weights[i]>0&&(primary<0||weights[i]>weights[primary]))primary=i;
        int mean=rgb(r/n,g/n,b/n);
        if(primary<0){int bg=Artwork.mix(0xff101014,mean,.14f);return new AlbumPalette(bg,Artwork.mix(0xff101014,mean,.30f),Artwork.mix(mean,0xffeeeeee,.65f));}
        for(int i=0;i<24;i++){int distance=Math.abs(i-primary);distance=Math.min(distance,24-distance);if(distance>=3&&weights[i]>=weights[primary]*.12&&(secondary<0||weights[i]>weights[secondary]))secondary=i;}
        int a=rgb(reds[primary]/weights[primary],greens[primary]/weights[primary],blues[primary]/weights[primary]);
        int other=secondary<0?a:rgb(reds[secondary]/weights[secondary],greens[secondary]/weights[secondary],blues[secondary]/weights[secondary]);
        return new AlbumPalette(Artwork.mix(0xff101014,a,.20f),Artwork.mix(0xff101014,other,.35f),Artwork.mix(a,0xfff5f5f5,.53f));
    }
    private static int rgb(long r,long g,long b){return 0xff000000|((int)r<<16)|((int)g<<8)|(int)b;}
    public static int ink(int original,int accent,int start,int end){
        int candidate=Artwork.mix(original,accent,.42f);
        if(contrast(candidate,start)>=4.5&&contrast(candidate,end)>=4.5)return candidate;
        return 0xfff8f5fc;
    }
    public static double contrast(int a,int b){double x=luma(a),y=luma(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
    private static double luma(int c){return .2126*linear(c>>16&255)+.7152*linear(c>>8&255)+.0722*linear(c&255);}
    private static final double[] LINEAR=linearTable();private static double[] linearTable(){double[] values=new double[256];for(int i=0;i<256;i++){double x=i/255.;values[i]=x<=.04045?x/12.92:Math.pow((x+.055)/1.055,2.4);}return values;}
    private static double linear(int n){return LINEAR[n];}
}
