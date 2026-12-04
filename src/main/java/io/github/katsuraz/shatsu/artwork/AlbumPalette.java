package io.github.katsuraz.shatsu.artwork;

import java.awt.Color;

/** A bounded cover-derived menu palette. The stored manual theme is never mutated. */
public record AlbumPalette(int background,int end,int accent,int secondary,int lyric,int highlight,int progress,
        double primaryShare,double secondaryShare,double tertiaryShare) {
    public AlbumPalette(int background,int end,int accent) {
        this(background,end,accent,accent,0xfff8f5fc,accent,end,100,0,0);
    }
    public static AlbumPalette extract(int[] pixels){
        if(pixels==null||pixels.length==0)return null;
        long[] counts=new long[24],reds=new long[24],greens=new long[24],blues=new long[24];
        long r=0,g=0,b=0,n=0;float[] h=new float[3];
        for(int c:pixels){if((c>>>24)<180)continue;int rr=c>>16&255,gg=c>>8&255,bb=c&255;r+=rr;g+=gg;b+=bb;n++;
            Color.RGBtoHSB(rr,gg,bb,h);if(h[1]<.16f||h[2]<.10f)continue;
            int i=Math.min(23,(int)(h[0]*24));counts[i]++;reds[i]+=rr;greens[i]+=gg;blues[i]+=bb;}
        if(n==0)return null;long usable=java.util.Arrays.stream(counts).sum();int mean=rgb(r/n,g/n,b/n);
        if(usable==0)return neutral(mean);
        int[] centers={-1,-1,-1};long[] peaks=new long[3];
        for(int i=0;i<24;i++)if(counts[i]>0)for(int slot=0;slot<3;slot++){
            if(!separated(i,centers,slot)||counts[i]<=peaks[slot])continue;
            for(int move=2;move>slot;move--){centers[move]=centers[move-1];peaks[move]=peaks[move-1];}
            centers[slot]=i;peaks[slot]=counts[i];break;}
        long[] family={0,0,0},fr={0,0,0},fg={0,0,0},fb={0,0,0};
        for(int i=0;i<24;i++)if(counts[i]>0){int nearest=0,distance=99;
            for(int slot=0;slot<3;slot++)if(centers[slot]>=0){int d=Math.abs(i-centers[slot]);d=Math.min(d,24-d);if(d<distance){distance=d;nearest=slot;}}
            family[nearest]+=counts[i];fr[nearest]+=reds[i];fg[nearest]+=greens[i];fb[nearest]+=blues[i];}
        int primary=rgb(fr[0]/family[0],fg[0]/family[0],fb[0]/family[0]);
        int secondary=family[1]==0?Artwork.mix(primary,0xfff4f1f7,.22f):rgb(fr[1]/family[1],fg[1]/family[1],fb[1]/family[1]);
        int tertiary=family[2]==0?Artwork.mix(primary,0xff101014,.20f):rgb(fr[2]/family[2],fg[2]/family[2],fb[2]/family[2]);
        double p=family[0]*100.0/usable,s=family[1]*100.0/usable,t=family[2]*100.0/usable;
        int bg=Artwork.mix(0xff101014,primary,.20f),end=Artwork.mix(0xff101014,secondary,.34f);
        int body=readable(0xfff6f1fa,bg,4.5),highlight=readable(Artwork.mix(primary,secondary,.32f),bg,4.5);
        int progress=readable(Artwork.mix(secondary,tertiary,.42f),bg,3.0);
        return new AlbumPalette(bg,end,Artwork.mix(primary,0xfff5f5f5,.53f),secondary,body,highlight,progress,p,s,t);
    }
    private static boolean separated(int bin,int[] centers,int before){
        for(int i=0;i<before;i++)if(centers[i]>=0){int d=Math.abs(bin-centers[i]);if(Math.min(d,24-d)<3)return false;}return true;
    }
    private static AlbumPalette neutral(int mean){
        int bg=Artwork.mix(0xff101014,mean,.14f),end=Artwork.mix(0xff101014,mean,.30f),accent=Artwork.mix(mean,0xffeeeeee,.65f);
        return new AlbumPalette(bg,end,accent,Artwork.mix(mean,0xff000000,.18f),readable(0xfff8f5fc,bg,4.5),readable(accent,bg,4.5),readable(end,bg,3),100,0,0);
    }
    private static int readable(int candidate,int surface,double minimum){
        if(contrast(candidate,surface)>=minimum)return candidate;
        int target=contrast(0xffffffff,surface)>=contrast(0xff101014,surface)?0xffffffff:0xff101014,low=0,high=100;
        for(int i=0;i<7;i++){int mid=(low+high)/2;if(contrast(Artwork.mix(candidate,target,mid/100f),surface)>=minimum)high=mid;else low=mid+1;}
        return Artwork.mix(candidate,target,high/100f);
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
