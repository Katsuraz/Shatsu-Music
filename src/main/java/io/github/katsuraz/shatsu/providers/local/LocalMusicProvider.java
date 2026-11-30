package io.github.katsuraz.shatsu.providers.local;
import io.github.katsuraz.shatsu.core.MusicProvider;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;
import javax.sound.sampled.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
/** Single-worker, finite local folder queue. No external provider calls. */
public final class LocalMusicProvider implements MusicProvider {
    private final List<LocalAudio.Song> songs;private final List<QueueEntry> queue;private final boolean advance;private final LocalEqualizer.Options effects;private int index;private long occurrence;
    private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"Shatsu local audio");t.setDaemon(true);return t;});
    private volatile CompletableFuture<Void> connection;private volatile Future<?> opening;private volatile boolean closed;private volatile String error="";private Clip clip;private Consumer<Snapshot> observer;private long generation,sequence;private Track track;private Status state=Status.BUFFERING;private int volume=70;private boolean gain;
    public LocalMusicProvider(LocalAudio.Song song){this(List.of(song),0,false);}
    public LocalMusicProvider(List<LocalAudio.Song> songs,int start,boolean advance){this(songs,start,advance,LocalEqualizer.DEFAULT);}
    public LocalMusicProvider(List<LocalAudio.Song> songs,int start,boolean advance,LocalEqualizer.Options effects){this.effects=Objects.requireNonNull(effects);if(songs.isEmpty()||songs.size()>500||start<0||start>=songs.size())throw new IllegalArgumentException("Local queue");this.songs=List.copyOf(songs);this.index=start;this.advance=advance;var rows=new ArrayList<QueueEntry>();for(int i=0;i<songs.size();i++)rows.add(new QueueEntry("local:"+i,metadata(songs.get(i),-1)));queue=List.copyOf(rows);}
    private static Track metadata(LocalAudio.Song s,long duration){return new Track("local_audio",s.id(),s.title(),"Local file",duration);}
    public String id(){return "local_audio";}public String error(){return error;}
    public CompletionStage<Void> connect(long gen,Consumer<Snapshot> sink){
        var future=new CompletableFuture<Void>();connection=future;generation=gen;observer=sink;
        try{opening=worker.submit(()->{try{open(index,0);future.complete(null);worker.scheduleWithFixedDelay(this::poll,200,200,TimeUnit.MILLISECONDS);}catch(Exception|LinkageError e){fail(e);release();future.completeExceptionally(e);}});}catch(RejectedExecutionException e){future.completeExceptionally(e);}return future;
    }
    private void open(int at,long evidence)throws Exception{
        if(closed)throw new CancellationException();release();index=at;occurrence++;gain=false;error="";state=Status.BUFFERING;track=metadata(songs.get(at),-1);emit(0);
        var decoded=LocalAudio.decode(songs.get(at));LocalEqualizer.apply(decoded,effects);if(closed)throw new CancellationException();
        clip=AudioSystem.getClip();clip.open(decoded.format(),decoded.pcm(),0,decoded.pcm().length);track=metadata(songs.get(at),clip.getMicrosecondLength()/1000);
        gain=clip.isControlSupported(FloatControl.Type.MASTER_GAIN);if(gain)setVolume(volume);
        synchronized(this){if(closed)throw new CancellationException();clip.start();state=Status.PLAYING;}emit(evidence);
    }
    private void poll(){if(closed||state==Status.ERROR||clip==null)return;try{
        if(state==Status.PLAYING&&!clip.isRunning()&&clip.getFramePosition()>=clip.getFrameLength()-1){if(advance&&index+1<songs.size()){open(index+1,0);return;}state=Status.ENDED;}emit(0);
    }catch(Exception|LinkageError e){fail(e);release();}}
    private void fail(Throwable e){if(closed)return;error=e instanceof UnsupportedAudioFileException?"Unsupported or damaged audio file":e instanceof LineUnavailableException?"No available audio output device":e instanceof IllegalArgumentException?"Audio format or output unsupported":e instanceof java.io.IOException?"Cannot read audio file (size, format or access)":"Local audio unavailable";state=Status.ERROR;emit(0);}
    private void emit(long evidence){if(closed||observer==null||track==null)return;var caps=EnumSet.noneOf(Capability.class);if(clip!=null&&state!=Status.ERROR&&state!=Status.BUFFERING){caps.addAll(Set.of(Capability.PLAY,Capability.PAUSE,Capability.SEEK,Capability.SELECT_QUEUE));if(gain)caps.add(Capability.VOLUME);if(index+1<songs.size())caps.add(Capability.NEXT);if(index>0)caps.add(Capability.PREVIOUS);}long pos=clip==null?0:Math.max(0,clip.getMicrosecondPosition()/1000);observer.accept(new Snapshot(generation,++sequence,track,"local:"+occurrence,state,pos,gain?volume:-1,1,queue,"local:"+index,caps,evidence));}
    private void setVolume(int percent){var control=(FloatControl)clip.getControl(FloatControl.Type.MASTER_GAIN);float db=percent==0?control.getMinimum():(float)(20*Math.log10(percent/100.0));control.setValue(Math.max(control.getMinimum(),Math.min(control.getMaximum(),db)));volume=percent;}
    public CompletionStage<Void> dispatch(Ticket t){var result=new CompletableFuture<Void>();try{worker.execute(()->{try{if(closed||clip==null||t.generation()!=generation||state==Status.ERROR)throw new IllegalStateException("Local audio unavailable");var c=t.command();switch(c.type()){
        case NEXT->{if(index+1>=songs.size())throw new IllegalArgumentException();open(index+1,t.id());result.complete(null);return;}
        case PREVIOUS->{if(index<=0)throw new IllegalArgumentException();open(index-1,t.id());result.complete(null);return;}
        case SELECT_QUEUE->{if(c.queueRevision()!=1)throw new IllegalArgumentException();int at=-1;for(int i=0;i<queue.size();i++)if(queue.get(i).queueEntryId().equals(c.queueEntryId())){at=i;break;}if(at<0)throw new IllegalArgumentException();open(at,t.id());result.complete(null);return;}
        case PLAY->{if(state==Status.ENDED){clip.setFramePosition(0);occurrence++;}clip.start();state=Status.PLAYING;}
        case PAUSE->{clip.stop();state=Status.PAUSED;}
        case SEEK->{boolean resume=state==Status.PLAYING;clip.stop();clip.setMicrosecondPosition(Math.min(clip.getMicrosecondLength(),c.value()*1000));if(resume)clip.start();else state=Status.PAUSED;}
        case VOLUME->{if(!gain)throw new IllegalStateException("No mixer gain control");setVolume((int)c.value());}
        }emit(t.id());result.complete(null);}catch(Exception|LinkageError e){if(state==Status.BUFFERING){fail(e);release();}result.completeExceptionally(e);}});}catch(RejectedExecutionException e){result.completeExceptionally(e);}return result;}
    private void release(){if(clip!=null){try{clip.stop();clip.close();}finally{clip=null;}}}
    @Override public synchronized void close(){if(closed)return;closed=true;if(opening!=null)opening.cancel(true);if(connection!=null)connection.completeExceptionally(new CancellationException("Local session closed"));try{worker.execute(this::release);}catch(RejectedExecutionException ignored){}worker.shutdown();}
}
