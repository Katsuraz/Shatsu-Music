package io.github.katsuraz.shatsu.providers.local;
/** Bounded linear PCM crossfade; signed 16-bit little-endian, frame aligned. */
final class LocalTransition {
    static int overlap(int rate,int incomingFrames,int remainingFrames,int stride,int ms){
        if(stride<=0||rate<=0)return 0;
        return Math.max(0,Math.min(Math.min(incomingFrames-1,remainingFrames),(int)((long)rate*Math.max(0,Math.min(10000,ms))/1000)));
    }
    static void mix(byte[] a,int ai,byte[] b,int bi,byte[] out,int bytes,int stride,int first,int frames){
        for(int i=0;i<bytes;i+=2){int frame=first+i/stride;double t=frames<=1?1:Math.min(1,Math.max(0,frame/(double)(frames-1)));
            int x=(short)((a[ai+i]&255)|(a[ai+i+1]<<8)),y=(short)((b[bi+i]&255)|(b[bi+i+1]<<8));int v=(int)Math.round(x*(1-t)+y*t);out[i]=(byte)v;out[i+1]=(byte)(v>>8);}
    }
}
