package io.github.katsuraz.shatsu.providers.local;
import java.util.Arrays;
/** Bounded 1024-sample FFT of actual post-DSP PCM. No audio capture or network access. */
final class PcmSpectrum {
    private static final int N=1024;
    private final float[] samples=new float[N];private final double[] re=new double[N],im=new double[N],window=new double[N];private final int[] bands=new int[N/2];
    private final int channels,stride,interval;private int cursor,filled,remaining;private float[] latest;
    PcmSpectrum(float rate,int channels){this.channels=channels;stride=channels*2;interval=Math.max(N,(int)(rate/20));remaining=N;for(int i=0;i<N;i++)window[i]=.5-.5*Math.cos(2*Math.PI*i/(N-1));for(int i=1;i<N/2;i++){double hz=i*rate/N;bands[i]=Math.max(0,Math.min(11,(int)Math.floor(12*Math.log(Math.max(40,hz)/40)/Math.log(500))));}}
    void accept(byte[] pcm,int bytes){for(int i=0;i+stride<=Math.min(bytes,pcm.length);i+=stride){int sum=0;for(int c=0;c<channels;c++){int p=i+2*c;sum+=(short)((pcm[p]&255)|(pcm[p+1]<<8));}samples[cursor]=sum/(32768f*channels);cursor=(cursor+1)&(N-1);filled=Math.min(N,filled+1);if(--remaining<=0){remaining=interval;if(filled==N)analyze();}}}
    private void analyze(){for(int i=0;i<N;i++){int j=Integer.reverse(i)>>>22;re[j]=samples[(cursor+i)&(N-1)]*window[i];im[j]=0;}for(int size=2;size<=N;size*=2){int half=size/2;double a=-2*Math.PI/size,cr=Math.cos(a),ci=Math.sin(a);for(int start=0;start<N;start+=size){double wr=1,wi=0;for(int j=0;j<half;j++){int l=start+j,r=l+half;double tr=wr*re[r]-wi*im[r],ti=wr*im[r]+wi*re[r];re[r]=re[l]-tr;im[r]=im[l]-ti;re[l]+=tr;im[l]+=ti;double next=wr*cr-wi*ci;wi=wr*ci+wi*cr;wr=next;}}}float[] out=new float[12];for(int i=1;i<N/2;i++){double amp=4*Math.hypot(re[i],im[i])/N;float v=(float)Math.min(1,Math.max(0,(20*Math.log10(Math.max(1e-6,amp))+60)/60));out[bands[i]]=Math.max(out[bands[i]],v);}latest=out;}
    float[] take(){float[] v=latest;latest=null;return v;}
    void reset(){cursor=filled=0;remaining=N;latest=null;Arrays.fill(samples,0);}
}
