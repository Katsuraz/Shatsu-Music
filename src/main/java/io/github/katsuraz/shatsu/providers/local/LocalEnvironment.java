package io.github.katsuraz.shatsu.providers.local;
import io.github.katsuraz.shatsu.audio.AcousticProfile;
import javax.sound.sampled.AudioFormat;
/** Live local PCM only: smoothed low-pass, short feedback delay and software volume. */
public final class LocalEnvironment {
    private final int channels,frameSize;private final double rate,smoothing;
    private final float[] low,delay;private int cursor;
    private double cutoff,wet,volume;
    public LocalEnvironment(AudioFormat f,int initialVolume){
        channels=f.getChannels();frameSize=f.getFrameSize();rate=f.getSampleRate();
        if(channels<1||channels>2||frameSize!=channels*2||rate<8000||rate>96000)throw new IllegalArgumentException("PCM format");
        low=new float[channels];delay=new float[Math.max(1,(int)(rate*.095))*channels];smoothing=1-Math.exp(-1/(rate*.055));cutoff=Math.min(20000,rate*.45);volume=Math.max(0,Math.min(100,initialVolume))/100.0;
    }
    public void render(byte[] source,int offset,byte[] target,int bytes,AcousticProfile.Mix mix,int percent){
        double dryCutoff=Math.min(20000,rate*.45),desired=Math.max(100,Math.min(dryCutoff,mix.cutoff())),w=Math.max(0,Math.min(.35,mix.wet())),v=Math.max(0,Math.min(100,percent))/100.0;
        // Approximate the filter coefficient once per short block, not per sample.
        double alpha=1-Math.exp(-2*Math.PI*Math.max(100,Math.min(dryCutoff,cutoff))/rate);
        for(int i=0;i<bytes;i+=frameSize){
            cutoff+=(desired-cutoff)*smoothing;wet+=(w-wet)*smoothing;volume+=(v-volume)*smoothing;
            double filter=Math.max(0,Math.min(1,(dryCutoff-cutoff)/Math.max(1,dryCutoff-100)));
            for(int c=0;c<channels;c++){int at=i+c*2,j=offset+at;float sample=(short)((source[j]&255)|(source[j+1]<<8));low[c]+=(sample-low[c])*alpha;double clean=sample+(low[c]-sample)*filter;float echo=delay[cursor+c];delay[cursor+c]=(float)Math.max(-32768,Math.min(32767,clean+echo*.28));double value=(clean*(1-wet*.45)+echo*wet)*volume;int s=(int)Math.round(Math.max(-32768,Math.min(32767,value)));target[at]=(byte)s;target[at+1]=(byte)(s>>8);}
            cursor+=channels;if(cursor>=delay.length)cursor=0;
        }
    }
}
