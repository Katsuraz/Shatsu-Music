package io.github.katsuraz.shatsu.providers.local;
import io.github.katsuraz.shatsu.core.MusicProvider;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;
import javax.sound.sampled.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
/** Experimental Java Sound provider. All audio IO is off the client thread. */
public final class LocalMusicProvider implements MusicProvider {
    private final LocalAudio.Song song;private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"Shatsu local audio");t.setDaemon(true);return t;});
    private volatile CompletableFuture<Void> connection;private volatile Future<?> opening;private volatile boolean closed;private volatile String error="";private Clip clip;private Consumer<Snapshot> observer;private long generation,sequence;private Track track;private Status state=Status.BUFFERING;private int volume=70;private boolean gain;
    public LocalMusicProvider(LocalAudio.Song song){this.song=song;}
    public String id(){return "local_audio";}public String error(){return error;}
    public CompletionStage<Void> connect(long gen,Consumer<Snapshot> sink){
        var future=new CompletableFuture<Void>();connection=future;generation=gen;observer=sink;track=new Track(id(),song.id(),song.title(),"Local file",-1);
        try{opening=worker.submit(()->{try{if(closed)throw new IllegalStateException("closed");emit(0);var decoded=LocalAudio.decode(song);if(closed)throw new IllegalStateException("closed");
            clip=AudioSystem.getClip();clip.open(decoded.format(),decoded.pcm(),0,decoded.pcm().length);if(closed)throw new IllegalStateException("closed");track=new Track(id(),song.id(),song.title(),"Local file",clip.getMicrosecondLength()/1000);
            gain=clip.isControlSupported(FloatControl.Type.MASTER_GAIN);if(gain)setVolume(volume);synchronized(this){if(closed)throw new CancellationException();clip.start();state=Status.PLAYING;}emit(0);future.complete(null);
            worker.scheduleWithFixedDelay(()->{if(closed||state==Status.ERROR)return;try{if(state==Status.PLAYING&&!clip.isRunning()&&clip.getFramePosition()>=clip.getFrameLength()-1)state=Status.ENDED;emit(0);}catch(RuntimeException e){fail(e);release();}},200,200,TimeUnit.MILLISECONDS);
        }catch(Exception|LinkageError e){fail(e);release();future.completeExceptionally(e);}});}catch(RejectedExecutionException e){future.completeExceptionally(e);}return future;
    }
    private void fail(Throwable e){if(closed)return;error=e instanceof UnsupportedAudioFileException?"Unsupported or damaged audio file":e instanceof LineUnavailableException?"No available audio output device":e instanceof IllegalArgumentException?"Audio format or output unsupported":e instanceof java.io.IOException?"Cannot read audio file (size, format or access)": "Local audio unavailable";state=Status.ERROR;emit(0);}
    private void emit(long evidence){if(closed||observer==null)return;Set<Capability> caps=clip==null||state==Status.ERROR?Set.of():gain?Set.of(Capability.PLAY,Capability.PAUSE,Capability.SEEK,Capability.VOLUME):Set.of(Capability.PLAY,Capability.PAUSE,Capability.SEEK);long pos=clip==null?0:Math.max(0,clip.getMicrosecondPosition()/1000);observer.accept(new Snapshot(generation,++sequence,track,"local",state,pos,gain?volume:-1,0,List.of(),"",caps,evidence));}
    private void setVolume(int percent){var control=(FloatControl)clip.getControl(FloatControl.Type.MASTER_GAIN);float db=percent==0?control.getMinimum():(float)(20*Math.log10(percent/100.0));control.setValue(Math.max(control.getMinimum(),Math.min(control.getMaximum(),db)));volume=percent;}
    public CompletionStage<Void> dispatch(Ticket t){var result=new CompletableFuture<Void>();try{worker.execute(()->{try{if(closed||clip==null||t.generation()!=generation||state==Status.ERROR)throw new IllegalStateException("Local audio unavailable");var c=t.command();switch(c.type()){
        case PLAY->{if(state==Status.ENDED)clip.setFramePosition(0);clip.start();state=Status.PLAYING;}
        case PAUSE->{clip.stop();state=Status.PAUSED;}
        case SEEK->{boolean resume=state==Status.PLAYING;clip.stop();clip.setMicrosecondPosition(Math.min(clip.getMicrosecondLength(),c.value()*1000));if(resume)clip.start();else state=Status.PAUSED;}
        case VOLUME->{if(!gain)throw new IllegalStateException("No mixer gain control");setVolume((int)c.value());}
        default->throw new UnsupportedOperationException("Local command");}emit(t.id());result.complete(null);}catch(Exception e){result.completeExceptionally(e);}});}catch(RejectedExecutionException e){result.completeExceptionally(e);}return result;}
    private void release(){if(clip!=null){try{clip.stop();clip.close();}finally{clip=null;}}}
    @Override public synchronized void close(){if(closed)return;closed=true;if(opening!=null)opening.cancel(true);if(connection!=null)connection.completeExceptionally(new CancellationException("Local session closed"));try{worker.execute(this::release);}catch(RejectedExecutionException ignored){}worker.shutdown();}
}
