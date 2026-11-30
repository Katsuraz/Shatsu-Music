package io.github.katsuraz.shatsu.providers.local;
import io.github.katsuraz.shatsu.audio.AcousticProfile;
import javax.sound.sampled.*;
/** Small nonblocking output buffer. Only the provider worker accesses the line. */
final class LocalOutput implements AutoCloseable {
    private final SourceDataLine line;private final AudioFormat format;private final byte[] pcm,block;private LocalEnvironment dsp;private final int stride;private int written,origin;private long baseline;private boolean running;private int volume;
    LocalOutput(LocalAudio.Decoded audio,int volume)throws LineUnavailableException{
        format=audio.format();pcm=audio.pcm();stride=format.getFrameSize();this.volume=volume;int chunk=Math.max(stride,((int)(format.getSampleRate()*.01))*stride);block=new byte[chunk];
        line=AudioSystem.getSourceDataLine(format);try{line.open(format,chunk*6);baseline=line.getLongFramePosition();dsp=new LocalEnvironment(format,volume);}catch(RuntimeException|LineUnavailableException e){line.close();throw e;}
    }
    long duration(){return Math.round(pcm.length/(double)stride*1000/format.getSampleRate());}
    long position(){return Math.round(Math.min(pcm.length/stride,origin/(long)stride+Math.max(0,line.getLongFramePosition()-baseline))*1000.0/format.getSampleRate());}
    void volume(int v){volume=v;}
    void start(){line.start();running=true;}
    void pause(){line.stop();running=false;}
    void seek(long ms){boolean was=running;pause();line.flush();origin=(int)Math.min(pcm.length/stride,Math.max(0,Math.round(ms*format.getSampleRate()/1000.0)))*stride;written=origin;baseline=line.getLongFramePosition();dsp=new LocalEnvironment(format,volume);if(was)start();}
    boolean ended(){return written>=pcm.length&&line.getLongFramePosition()-baseline>= (pcm.length-origin)/(long)stride;}
    void pump(AcousticProfile.Mix mix){if(!running||written>=pcm.length)return;int bytes=Math.min(block.length,Math.min(line.available(),pcm.length-written));bytes-=bytes%stride;if(bytes<=0)return;dsp.render(pcm,written,block,bytes,mix,volume);int n=line.write(block,0,bytes);written+=n;}
    @Override public void close(){running=false;try{line.stop();line.flush();}finally{line.close();}}
}
