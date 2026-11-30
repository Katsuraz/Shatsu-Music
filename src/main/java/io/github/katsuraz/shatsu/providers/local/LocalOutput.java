package io.github.katsuraz.shatsu.providers.local;
import io.github.katsuraz.shatsu.audio.AcousticProfile;
import javax.sound.sampled.*;
/** Small nonblocking output buffer. Only the provider worker accesses the line. */
final class LocalOutput implements AutoCloseable {
    private final PcmSpectrum meter;private final SourceDataLine line;private final AudioFormat format;private byte[] pcm;private final byte[] block,mixed;private LocalEnvironment dsp;private final int stride;private int written,origin;private long baseline;private boolean running,measuring;private int volume;
    private byte[] next;private int nextWritten,overlap,fadeMs;
    LocalOutput(LocalAudio.Decoded audio,int volume)throws LineUnavailableException{
        format=audio.format();meter=new PcmSpectrum(format.getSampleRate(),format.getChannels());pcm=audio.pcm();stride=format.getFrameSize();this.volume=volume;int chunk=Math.max(stride,((int)(format.getSampleRate()*.01))*stride);block=new byte[chunk];mixed=new byte[chunk];
        line=AudioSystem.getSourceDataLine(format);try{line.open(format,chunk*6);baseline=line.getLongFramePosition();dsp=new LocalEnvironment(format,volume);}catch(RuntimeException|LineUnavailableException e){line.close();throw e;}
    }
    long duration(){return Math.round(pcm.length/(double)stride*1000/format.getSampleRate());}
    long position(){return Math.round(Math.min(pcm.length/stride,origin/(long)stride+Math.max(0,line.getLongFramePosition()-baseline))*1000.0/format.getSampleRate());}
    void volume(int v){volume=v;}
    void start(){line.start();running=true;}
    void pause(){line.stop();running=false;meter.reset();}
    float[] spectrum(){return meter.take();}
    void seek(long ms){boolean was=running;pause();line.flush();origin=(int)Math.min(pcm.length/stride,Math.max(0,Math.round(ms*format.getSampleRate()/1000.0)))*stride;written=origin;baseline=line.getLongFramePosition();dsp=new LocalEnvironment(format,volume);resetOverlap();if(was)start();}
    private void resetOverlap(){overlap=next==null?0:LocalTransition.overlap((int)format.getSampleRate(),next.length/stride,(pcm.length-written)/stride,stride,fadeMs)*stride;nextWritten=overlap;}
    boolean stage(LocalAudio.Decoded audio,int ms){if(next!=null||!format.matches(audio.format())||!audio.format().matches(format))return false;next=audio.pcm();fadeMs=ms;resetOverlap();return true;}
    boolean hasNext(){return next!=null;}
    private long boundary(){return baseline+(pcm.length-origin)/(long)stride;}
    /** Change metadata only when the outgoing track has actually passed the device playhead. */
    boolean advanceIfPlayed(){if(next==null||written<pcm.length||line.getLongFramePosition()<boundary())return false;baseline=boundary();origin=overlap;pcm=next;written=nextWritten;next=null;nextWritten=0;overlap=0;return true;}
    boolean ended(){return next==null&&written>=pcm.length&&line.getLongFramePosition()>=boundary();}
    void pump(AcousticProfile.Mix mix,boolean measure){
        if(!running)return;
        if(!measure&&measuring)meter.reset();measuring=measure;
        int available=Math.min(block.length,line.available());available-=available%stride;if(available<=0)return;
        if(written<pcm.length){
            int fadeStart=pcm.length-overlap;
            int bytes=Math.min(available,pcm.length-written);
            if(written<fadeStart)bytes=Math.min(bytes,fadeStart-written);
            if(bytes<=0)return;
            if(next!=null&&overlap>0&&written>=fadeStart){int offset=written-fadeStart;LocalTransition.mix(pcm,written,next,offset,mixed,bytes,stride,offset/stride,overlap/stride);dsp.render(mixed,0,block,bytes,mix,volume);}
            else dsp.render(pcm,written,block,bytes,mix,volume);
            int accepted=line.write(block,0,bytes);if(measure)meter.accept(block,accepted);written+=accepted;
        }else if(next!=null&&nextWritten<next.length){
            int bytes=Math.min(available,next.length-nextWritten);
            if(bytes<=0)return;dsp.render(next,nextWritten,block,bytes,mix,volume);int accepted=line.write(block,0,bytes);if(measure)meter.accept(block,accepted);nextWritten+=accepted;
        }
    }
    @Override public void close(){running=false;try{line.stop();line.flush();}finally{line.close();}}
}
