package io.github.katsuraz.shatsu.providers.local;
import java.io.IOException;
import javax.sound.sampled.AudioFormat;
/** Offline, bounded, in-place PCM processing for user-owned files. Never processes YouTube audio. */
public final class LocalEqualizer {
    public enum Preset { FLAT("Flat",0,0,0), BASS("Bass boost",6,0,-1), VOCAL("Vocal clarity",-3,3,1), TREBLE("Treble boost",-1,0,5), WARM("Warm",3,0,-3);
        public final String label;final double low,mid,high;
        Preset(String label,double low,double mid,double high){this.label=label;this.low=low;this.mid=mid;this.high=high;}
        public Preset next(){return values()[(ordinal()+1)%values().length];}
    }
    public record Options(Preset preset,boolean normalize){public Options{if(preset==null)preset=Preset.FLAT;}}
    public static final Options DEFAULT=new Options(Preset.FLAT,false);
    private LocalEqualizer(){}
    private static double gain(double db){return Math.pow(10,db/20);}
    private static int read(byte[] a,int i){return (short)((a[i]&255)|(a[i+1]<<8));}
    private static void write(byte[] a,int i,double sample){int v=(int)Math.round(Math.max(-32768,Math.min(32767,sample)));a[i]=(byte)v;a[i+1]=(byte)(v>>8);}
    /** Complementary one-pole bands. Two passes: measure filtered peak/RMS, then render with safe gain. */
    public static void apply(LocalAudio.Decoded audio,Options options)throws IOException{
        if(options==null||options.equals(DEFAULT))return;
        AudioFormat f=audio.format();byte[] a=audio.pcm();int channels=f.getChannels(),stride=channels*2;double rate=f.getSampleRate();
        if(channels<1||channels>2||f.getSampleSizeInBits()!=16||f.isBigEndian()||!AudioFormat.Encoding.PCM_SIGNED.equals(f.getEncoding())||f.getFrameSize()!=stride||!Double.isFinite(rate)||rate<8000||a.length%stride!=0)throw new IOException("Unsupported equalizer PCM");
        double lowAlpha=1-Math.exp(-2*Math.PI*180/rate),highAlpha=1-Math.exp(-2*Math.PI*2800/rate);
        double loGain=gain(options.preset.low),midGain=gain(options.preset.mid),hiGain=gain(options.preset.high);
        double peak=0,squares=0,multiplier=1;long count=a.length/2L;
        if(count==0)return;
        for(int pass=0;pass<2;pass++){
            double[] low=new double[channels],upper=new double[channels];
            for(int i=0;i<a.length;i+=stride){
                if((i&8191)==0&&Thread.currentThread().isInterrupted())throw new IOException("Cancelled");
                for(int c=0;c<channels;c++){
                    int at=i+c*2;double sample=read(a,at);
                    low[c]+=lowAlpha*(sample-low[c]);upper[c]+=highAlpha*(sample-upper[c]);
                    double y=loGain*low[c]+midGain*(upper[c]-low[c])+hiGain*(sample-upper[c]);
                    if(pass==0){peak=Math.max(peak,Math.abs(y));squares+=y*y;}else write(a,at,y*multiplier);
                }
            }
            if(pass==0){double rms=Math.sqrt(squares/count);double target=options.normalize&&rms>32?Math.max(.25,Math.min(3,32768*Math.pow(10,-18.0/20)/rms)):1;multiplier=peak>0?Math.min(target,32000/peak):target;}
        }
    }
}
