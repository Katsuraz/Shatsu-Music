package io.github.katsuraz.shatsu.providers.local;
import io.github.katsuraz.shatsu.core.MusicProvider;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;
import javax.sound.sampled.*;
import io.github.katsuraz.shatsu.audio.AcousticProfile;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
/** Single-worker, finite local folder queue. No external provider calls. */
public final class LocalMusicProvider implements MusicProvider {
    private final List<LocalAudio.Song> songs;private final List<QueueEntry> queue;private final boolean advance;private final LocalEqualizer.Options effects;private final AcousticProfile acoustics;private final int crossfadeMs;private final LocalQueue.Repeat repeat;private long lastEmit;private int index;private long occurrence;
    private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"Shatsu local audio");t.setDaemon(true);return t;});
    private final ExecutorService loader=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Shatsu local prefetch");t.setDaemon(true);return t;});
    private record Prepared(int at,LocalAudio.Decoded audio,int skipped){}
    private Future<Prepared> prefetch;private Prepared ready;private int stagedAt=-1;private boolean exhausted;
    private volatile CompletableFuture<Void> connection;private volatile Future<?> opening;private volatile boolean closed;private volatile String error="";private LocalOutput clip;private Consumer<Snapshot> observer;private long generation,sequence;private Track track;private Status state=Status.BUFFERING;private int volume=70;
    public LocalMusicProvider(LocalAudio.Song song){this(List.of(song),0,false);}
    public LocalMusicProvider(List<LocalAudio.Song> songs,int start,boolean advance){this(songs,start,advance,LocalEqualizer.DEFAULT);}
    public LocalMusicProvider(List<LocalAudio.Song> songs,int start,boolean advance,LocalEqualizer.Options effects){this(songs,start,advance,effects,null);}
    public LocalMusicProvider(List<LocalAudio.Song> songs,int start,boolean advance,LocalEqualizer.Options effects,AcousticProfile acoustics){this(songs,start,advance,effects,acoustics,0);}
    public LocalMusicProvider(List<LocalAudio.Song> songs,int start,boolean advance,LocalEqualizer.Options effects,AcousticProfile acoustics,int crossfadeMs){this(songs,start,advance,effects,acoustics,crossfadeMs,false,LocalQueue.Repeat.OFF);}
    public LocalMusicProvider(List<LocalAudio.Song> songs,int start,boolean advance,LocalEqualizer.Options effects,AcousticProfile acoustics,int crossfadeMs,boolean shuffle,LocalQueue.Repeat repeat){this.repeat=Objects.requireNonNull(repeat);this.crossfadeMs=Math.max(0,Math.min(10000,crossfadeMs));this.acoustics=acoustics;this.effects=Objects.requireNonNull(effects);if(songs.isEmpty()||songs.size()>500||start<0||start>=songs.size())throw new IllegalArgumentException("Local queue");this.songs=LocalQueue.order(songs,start,advance&&shuffle,new Random());this.index=advance&&shuffle?0:start;this.advance=advance;var rows=new ArrayList<QueueEntry>();for(int i=0;i<songs.size();i++)rows.add(new QueueEntry("local:"+i,metadata(this.songs.get(i),-1)));queue=List.copyOf(rows);}
    private static Track metadata(LocalAudio.Song s,long duration){return new Track("local_audio",s.id(),s.title(),"Local file",duration);}
    public String id(){return "local_audio";}public String error(){return error;}
    public CompletionStage<Void> connect(long gen,Consumer<Snapshot> sink){
        var future=new CompletableFuture<Void>();connection=future;generation=gen;observer=sink;
        try{opening=worker.submit(()->{try{open(index,0);future.complete(null);worker.scheduleWithFixedDelay(this::poll,0,5,TimeUnit.MILLISECONDS);}catch(Exception|LinkageError e){fail(e);release();future.completeExceptionally(e);}});}catch(RejectedExecutionException e){future.completeExceptionally(e);}return future;
    }
    private void open(int at,long evidence)throws Exception{open(at,evidence,decode(at));}
    private LocalAudio.Decoded decode(int at)throws Exception{var d=LocalAudio.decode(songs.get(at));LocalEqualizer.apply(d,effects);return d;}
    private void clearPrefetch(){if(prefetch!=null)prefetch.cancel(true);prefetch=null;ready=null;stagedAt=-1;exhausted=false;}
    private void prefetchNext(){
        if(closed)return;var candidates=LocalQueue.candidates(songs.size(),index,advance,repeat);
        if(candidates.isEmpty())return;
        prefetch=loader.submit(()->{int skipped=0;for(int at:candidates){
            if(closed||Thread.currentThread().isInterrupted())throw new CancellationException();
            try{return new Prepared(at,decode(at),skipped);}catch(java.io.IOException|UnsupportedAudioFileException|IllegalArgumentException e){if(Thread.currentThread().isInterrupted())throw new CancellationException();skipped++;}
        }return new Prepared(-1,null,skipped);});
    }
    private void stageReady()throws Exception{
        if(prefetch!=null&&prefetch.isDone()){
            try{ready=prefetch.get();}catch(ExecutionException e){throw new java.io.IOException("Local prefetch failed",e.getCause());}finally{prefetch=null;}
            if(ready.at()<0){error="No readable upcoming songs ("+ready.skipped()+" skipped)";ready=null;exhausted=true;return;}
            if(ready.skipped()>0)error="Skipped "+ready.skipped()+" unreadable song(s)";
            if(clip.stage(ready.audio(),ready.at()==index?0:crossfadeMs)){stagedAt=ready.at();ready=null;}
        }
    }
    private int manualNext(){return index+1<songs.size()?index+1:repeat==LocalQueue.Repeat.ALL&&songs.size()>1?0:-1;}
    private int manualPrevious(){return index>0?index-1:repeat==LocalQueue.Repeat.ALL&&songs.size()>1?songs.size()-1:-1;}
    private void open(int at,long evidence,LocalAudio.Decoded prepared)throws Exception{
        if(closed)throw new CancellationException();clearPrefetch();release();index=at;occurrence++;error="";state=Status.BUFFERING;track=metadata(songs.get(at),-1);emit(0);
        var decoded=prepared==null?decode(at):prepared;if(closed)throw new CancellationException();
        clip=new LocalOutput(decoded,volume);track=metadata(songs.get(at),clip.duration());
        synchronized(this){if(closed)throw new CancellationException();clip.start();state=Status.PLAYING;}emit(evidence);prefetchNext();
    }
    private void poll(){if(closed||state==Status.ERROR||clip==null)return;try{
        if(state==Status.PLAYING){stageReady();if(clip.advanceIfPlayed()){index=stagedAt;stagedAt=-1;occurrence++;track=metadata(songs.get(index),clip.duration());emit(0);prefetchNext();}clip.pump(acoustics==null?new AcousticProfile.Mix(20000,0):acoustics.mix(),acoustics!=null&&acoustics.spectrumDemand());var bands=clip.spectrum();if(!closed&&bands!=null&&acoustics!=null)acoustics.observeLocalSpectrum(track.id(),bands,System.nanoTime());if(clip.ended()){if(prefetch!=null){long now=System.nanoTime();if(now-lastEmit>=200_000_000L){lastEmit=now;emit(0);}return;}if(ready!=null){var next=ready;open(next.at(),0,next.audio());if(next.skipped()>0)error="Skipped "+next.skipped()+" unreadable song(s)";return;}clip.pause();state=Status.ENDED;emit(0);return;}}long now=System.nanoTime();if(now-lastEmit>=200_000_000L){lastEmit=now;emit(0);}
    }catch(Exception|LinkageError e){fail(e);release();}}
    private void fail(Throwable e){if(closed)return;error=e instanceof UnsupportedAudioFileException?"Unsupported or damaged audio file":e instanceof LineUnavailableException?"No available audio output device":e instanceof IllegalArgumentException?"Audio format or output unsupported":e instanceof java.io.IOException?"Cannot read audio file (size, format or access)":"Local audio unavailable";state=Status.ERROR;emit(0);}
    private void emit(long evidence){if(closed||observer==null||track==null)return;var caps=EnumSet.noneOf(Capability.class);if(clip!=null&&state!=Status.ERROR&&state!=Status.BUFFERING){caps.addAll(Set.of(Capability.PLAY,Capability.PAUSE,Capability.SEEK,Capability.SELECT_QUEUE));caps.add(Capability.VOLUME);if(manualNext()>=0)caps.add(Capability.NEXT);if(manualPrevious()>=0)caps.add(Capability.PREVIOUS);}long pos=clip==null?0:clip.position();observer.accept(new Snapshot(generation,++sequence,track,"local:"+occurrence,state,pos,clip==null?-1:volume,1,queue,"local:"+index,caps,evidence));}
    public CompletionStage<Void> dispatch(Ticket t){var result=new CompletableFuture<Void>();try{worker.execute(()->{try{if(closed||clip==null||t.generation()!=generation||state==Status.ERROR)throw new IllegalStateException("Local audio unavailable");var c=t.command();switch(c.type()){
        case NEXT->{int at=manualNext();if(at<0)throw new IllegalArgumentException();open(at,t.id());result.complete(null);return;}
        case PREVIOUS->{int at=manualPrevious();if(at<0)throw new IllegalArgumentException();open(at,t.id());result.complete(null);return;}
        case SELECT_QUEUE->{if(c.queueRevision()!=1)throw new IllegalArgumentException();int at=-1;for(int i=0;i<queue.size();i++)if(queue.get(i).queueEntryId().equals(c.queueEntryId())){at=i;break;}if(at<0)throw new IllegalArgumentException();open(at,t.id());result.complete(null);return;}
        case PLAY->{if(state==Status.ENDED){clip.seek(0);occurrence++;if(exhausted){clearPrefetch();prefetchNext();}}clip.start();state=Status.PLAYING;}
        case PAUSE->{clip.pause();if(acoustics!=null)acoustics.clearLocalSpectrum(track.id());state=Status.PAUSED;}
        case SEEK->{if(acoustics!=null)acoustics.clearLocalSpectrum(track.id());clip.seek(c.value());if(state!=Status.PLAYING)state=Status.PAUSED;}
        case VOLUME->{volume=(int)c.value();clip.volume(volume);}
        }emit(t.id());result.complete(null);}catch(Exception|LinkageError e){if(state==Status.BUFFERING){fail(e);release();}else if(e instanceof java.io.IOException||e instanceof UnsupportedAudioFileException||e instanceof IllegalArgumentException)error="Selected song unreadable; current playback kept";result.completeExceptionally(e);}});}catch(RejectedExecutionException e){result.completeExceptionally(e);}return result;}
    private void release(){clearPrefetch();if(clip!=null){try{clip.close();}finally{clip=null;}}}
    @Override public synchronized void close(){if(closed)return;closed=true;if(opening!=null)opening.cancel(true);if(connection!=null)connection.completeExceptionally(new CancellationException("Local session closed"));try{worker.execute(this::release);}catch(RejectedExecutionException ignored){}worker.shutdown();loader.shutdownNow();}
}
