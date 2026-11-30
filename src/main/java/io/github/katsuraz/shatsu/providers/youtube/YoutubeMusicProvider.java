package io.github.katsuraz.shatsu.providers.youtube;

import com.google.gson.*;
import io.github.katsuraz.shatsu.browser.BrowserTransport;
import io.github.katsuraz.shatsu.core.TrackSelectingProvider;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/**
 * Experimental YouTube Music adapter. Fixed top-frame scripts only.
 * A single bounded worker owns observations/commands; no blocking on the client thread.
 * Queue observation and exact entry selection are supported; editing and sign-in are not.
 */
public final class YoutubeMusicProvider implements TrackSelectingProvider {
    static final String OBSERVE = """
        (()=>{
          """+YoutubeControls.JS+"""
          const p=player,v=media;
          if(!v||document.querySelector('.ad-showing,.ad-interrupting'))return null;
          const data=p?.getVideoData?.()||{}, m=navigator.mediaSession?.metadata;
          const id=data.video_id||new URL(location.href).searchParams.get('v');
          if(!id||!(/^[A-Za-z0-9_-]{11}$/).test(id))return null;

          """+YoutubeQueue.READ+"""
          let q=null;try{q=readQueue(id)}catch(e){}
          return {account:("""+io.github.katsuraz.shatsu.browser.AccountProfile.SCRIPT+"""
          ),queue:q?{entries:q.entries,active:q.active,signature:q.signature}:null,id,playerId:data.video_id||'',urlId:new URL(location.href).searchParams.get('v')||'',title:m?.title||data.title||'',artist:m?.artist||data.author||'',
            artwork:m?.artwork?.slice(-1)?.[0]?.src||'',
            duration:Number.isFinite(v.duration)?Math.round(v.duration*1000):-1,
            position:Math.max(0,Math.round(v.currentTime*1000)),volume:getVolume(),
            status:v.ended?'ENDED':v.paused?'PAUSED':v.readyState<3?'BUFFERING':'PLAYING',
            next:canMove('next'),previous:canMove('previous')};
        })()
        """;
    private final BrowserTransport browser;
    private final io.github.katsuraz.shatsu.audio.AcousticProfile acoustics;
    private final io.github.katsuraz.shatsu.audio.AcousticUpdates audioUpdates;
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r,"Shatsu YouTube provider"); t.setDaemon(true); return t;
    });
    private final String url;
    private String requestedId;
    private volatile boolean reusable,reuseQueued;
    private boolean awaitingSelectedDocument;
    private volatile String observedPlayingId="";
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger("Shatsu");
    private long openedAt,lastStartAttempt;
    private int startAttempts;
    private long retryPollAt;
    private boolean recoveryTried;
    private boolean startConfirmed,reportedTimeout;
    private volatile boolean closed;
    private boolean started;
    private long generation,sequence,occurrence;
    private String previousId="";
    private Snapshot latest;
    private YoutubeQueue.State queue=YoutubeQueue.State.empty();
    private long queueRevision;
    private Consumer<Snapshot> observer;
    private Ticket awaiting;
    private Snapshot before;
    private long deadline;
    private int failures;
    private ScheduledFuture<?> polling;
    public YoutubeMusicProvider(BrowserTransport browser,String videoId){this(browser,videoId,new io.github.katsuraz.shatsu.audio.AcousticProfile());}
    public YoutubeMusicProvider(BrowserTransport browser,String videoId,io.github.katsuraz.shatsu.audio.AcousticProfile acoustics) {
        this.acoustics=Objects.requireNonNull(acoustics);
        this.browser=Objects.requireNonNull(browser);this.audioUpdates=new io.github.katsuraz.shatsu.audio.AcousticUpdates(browser,acoustics);
        if (videoId != null && !videoId.matches("[A-Za-z0-9_-]{11}")) throw new IllegalArgumentException("invalid video id");
        requestedId=videoId;
        url = videoId == null ? "https://music.youtube.com/" : "https://music.youtube.com/watch?v="+videoId;
    }
    @Override public String id(){return "youtube_music";}
    @Override public synchronized CompletionStage<Void> connect(long generation,Consumer<Snapshot> observer) {
        if(closed||started||generation<=0) return CompletableFuture.failedFuture(new IllegalStateException("session unavailable"));
        started=true;this.generation=generation;this.observer=Objects.requireNonNull(observer);
        CompletableFuture<Void> ready = new CompletableFuture<>();
        browser.open(url).whenComplete((v,e)->{
            synchronized(this){
                if(closed||e!=null){ready.completeExceptionally(new IllegalStateException("browser initialization failed"));return;}
                openedAt=System.nanoTime();
                LOG.info("Playback browser created for requested track {}",requestedId);
                polling=worker.scheduleWithFixedDelay(this::poll,0,900,TimeUnit.MILLISECONDS);audioUpdates.start();
                // Initialization is not a playback confirmation; first observation establishes media readiness.
                ready.complete(null);
            }
        });
        return ready;
    }
    @Override public boolean canSelectTrack(String trackId){
        return !closed&&reusable&&!reuseQueued&&trackId!=null&&trackId.matches("[A-Za-z0-9_-]{11}")&&
            !trackId.equals(observedPlayingId)&&browser.canNavigate();
    }
    @Override public synchronized CompletionStage<Void> selectTrack(String trackId,long generation,Consumer<Snapshot> observer){
        if(!canSelectTrack(trackId)||generation<=0)return CompletableFuture.failedFuture(new IllegalStateException("reuse unavailable"));
        reuseQueued=true;reusable=false;audioUpdates.suspend();
        CompletableFuture<Void> ready=new CompletableFuture<>();
        try{worker.execute(()->{
            try{
                if(closed)throw new IllegalStateException("closed");
                reusable=false;this.generation=generation;this.observer=Objects.requireNonNull(observer);
                requestedId=trackId;awaitingSelectedDocument=true;latest=null;awaiting=null;before=null;
                previousId="";observedPlayingId="";sequence=0;occurrence=0;startAttempts=0;
                queue=YoutubeQueue.State.empty();queueRevision=0;
                startConfirmed=false;reportedTimeout=false;failures=0;lastStartAttempt=0;recoveryTried=false;retryPollAt=0;
                openedAt=System.nanoTime();
                browser.navigate("https://music.youtube.com/watch?v="+trackId).toCompletableFuture().get(5,TimeUnit.SECONDS);
                LOG.info("Requested new track in retained playback browser {}",trackId);
                reuseQueued=false;audioUpdates.resume();ready.complete(null);
            }catch(Exception e){reusable=false;reuseQueued=false;ready.completeExceptionally(new IllegalStateException("track navigation failed",e));}
        });}catch(RejectedExecutionException e){reuseQueued=false;ready.completeExceptionally(e);}
        return ready;
    }
    private JsonElement eval(String script) throws Exception {
        return browser.evaluate(script).toCompletableFuture().get(3,TimeUnit.SECONDS);
    }
    private void poll(){
        if(closed||System.nanoTime()<retryPollAt)return;
        if(awaiting!=null && System.nanoTime()-deadline>=0){LOG.warn("Shatsu command {} not confirmed",awaiting.command().type());awaiting=null;before=null;}
        try{
            long accountEpoch=io.github.katsuraz.shatsu.browser.AccountProfile.epoch();
            JsonElement value=eval(OBSERVE);
            if(closed)return;
            if(value==null||value.isJsonNull()){
                failures=0;retryPollAt=0;
                if(!reportedTimeout && System.nanoTime()-openedAt>35_000_000_000L){
                    reportedTimeout=true;LOG.warn("No media observation after 35 seconds (page loading, ad or unavailable media)");
                }
                return;
            }
            JsonObject o=value.getAsJsonObject();
            io.github.katsuraz.shatsu.browser.AccountProfile.observe(io.github.katsuraz.shatsu.browser.AccountProfile.Source.PLAYBACK,o.get("account"),accountEpoch);
            String id=o.get("id").getAsString();
            if(!id.matches("[A-Za-z0-9_-]{11}"))return;
            if(awaitingSelectedDocument){
                // Never publish the old player while a retained browser is navigating.
                if(!requestedId.equals(id)||!requestedId.equals(o.get("playerId").getAsString())||!requestedId.equals(o.get("urlId").getAsString()))return;
                awaitingSelectedDocument=false;
            }
            if(!id.equals(previousId)){occurrence++;previousId=id;LOG.info("Observed media track {}",id);}
            Track track=new Track(id(),id,limit(o.get("title").getAsString()),limit(o.get("artist").getAsString()),o.get("duration").getAsLong(),io.github.katsuraz.shatsu.artwork.Artwork.allowed(o.has("artwork")?o.get("artwork").getAsString():""));
            if(latest!=null&&latest.track()!=null&&latest.track().id().equals(id)){Track old=latest.track();track=new Track(track.providerId(),id,track.title().isBlank()?old.title():track.title(),track.artist().isBlank()?old.artist():track.artist(),track.durationMs()<=0?old.durationMs():track.durationMs(),track.artworkUrl().isBlank()?old.artworkUrl():track.artworkUrl());}
            Status status=Status.valueOf(o.get("status").getAsString());
            long position=o.get("position").getAsLong();
            int volume=o.get("volume").getAsInt();
            if(!startConfirmed&&Objects.equals(requestedId,id)){
                if(status==Status.PLAYING){
                    startConfirmed=true;LOG.info("Requested track confirmed playing {}",id);
                }else if(status==Status.PAUSED&&startAttempts<3&&System.nanoTime()-openedAt<35_000_000_000L&&
                    (startAttempts==0||System.nanoTime()-lastStartAttempt>3_000_000_000L)){
                    // A selected result is an explicit play request. Only start the matching track, never an ad.
                    startAttempts++;lastStartAttempt=System.nanoTime();
                    try{
                        String script="(async()=>{const p=document.querySelector('#movie_player'),v=document.querySelector('video');"+
                            "if(!v||document.querySelector('.ad-showing,.ad-interrupting'))return false;"+
                            "const id=p?.getVideoData?.()?.video_id||new URL(location.href).searchParams.get('v');"+
                            "if(id!=="+new JsonPrimitive(requestedId)+"||!v.paused)return false;"+
                            "try{await v.play();return true}catch(e){return false}})()";
                        JsonElement started=browser.evaluate(script,true).toCompletableFuture().get(3,TimeUnit.SECONDS);
                        LOG.info("Requested playback attempt {} accepted={}",startAttempts,started!=null&&started.isJsonPrimitive()&&started.getAsBoolean());
                    }catch(Exception ex){LOG.warn("Requested playback attempt {} failed: {}",startAttempts,ex.getClass().getSimpleName());}
                }
            }
            EnumSet<Capability> caps=EnumSet.of(Capability.PLAY,Capability.PAUSE,Capability.VOLUME);
            if(track.durationMs()>=0)caps.add(Capability.SEEK);
            if(o.get("next").getAsBoolean())caps.add(Capability.NEXT);
            if(o.get("previous").getAsBoolean())caps.add(Capability.PREVIOUS);
            var nextQueue=YoutubeQueue.decode(o.get("queue"),id);
            if(!nextQueue.equals(queue)){queue=nextQueue;queueRevision++;if(!queue.entries().isEmpty())LOG.debug("Shatsu provider queue: {} entries",queue.entries().size());}
            if(!queue.selectable().isEmpty())caps.add(Capability.SELECT_QUEUE);
            long evidence=0;
            if(awaiting!=null&&confirmed(awaiting.command(),track,status,position,volume)){
                evidence=awaiting.id();LOG.info("Shatsu command {} confirmed",awaiting.command().type());awaiting=null;before=null;
            }
            latest=new Snapshot(generation,++sequence,track,Long.toString(occurrence),status,position,volume,queueRevision,queue.entries(),queue.current(),caps,evidence);
            failures=0;retryPollAt=0;
            if(!closed){observer.accept(latest);if(status==Status.PLAYING){observedPlayingId=id;reusable=true;}}
        }catch(Exception e){
            // Stop producing DevTools traffic after repeated failures; caller must reconnect explicitly.
            failures++;
            if(failures==1||failures==5)LOG.warn("Playback observation failed ({}): {}",failures,e.getClass().getSimpleName());
            if(failures>=5){reusable=false;retryPollAt=System.nanoTime()+Math.min(15,failures)*1_000_000_000L;if(failures==10)LOG.warn("Playback observation backing off; will retry without restarting music");}
        }
    }
    private static String limit(String s){return s.length()<=300?s:s.substring(0,300);}
    private boolean confirmed(Command c,Track t,Status s,long pos,int vol){
        boolean same=before!=null&&before.track()!=null&&before.track().id().equals(t.id());
        return switch(c.type()){
            case PLAY -> s==Status.PLAYING;
            case PAUSE -> s==Status.PAUSED;
            case VOLUME -> vol==c.value();
            case SEEK -> same && Math.abs(pos-c.value())<=2500;
            case NEXT -> !same&&(s==Status.PLAYING||s==Status.PAUSED);
            case PREVIOUS -> (s==Status.PLAYING||s==Status.PAUSED)&&(!same||before!=null&&before.positionMs()>=4000&&pos<=2500&&before.positionMs()-pos>=3000);
            case SELECT_QUEUE -> s==Status.PLAYING&&c.queueEntryId().equals(queue.current())&&before!=null&&before.queue().stream().anyMatch(e->e.queueEntryId().equals(c.queueEntryId())&&e.track().id().equals(t.id()));
        };
    }
    @Override public CompletionStage<Void> dispatch(Ticket ticket){
        CompletableFuture<Void> result=new CompletableFuture<>();
        if(closed){result.completeExceptionally(new IllegalStateException("closed"));return result;}
        try{worker.execute(()->{
            try{
                if(closed||ticket.generation()!=generation||latest==null||awaiting!=null||!latest.capabilities().contains(ticket.command().type()))
                    throw new IllegalStateException("command unavailable");
                Command c=ticket.command();
                String action=switch(c.type()){
                    case PLAY -> "await v.play();return true";
                    case PAUSE -> "v.pause();return true";
                    case SEEK -> "v.currentTime="+(c.value()/1000.0)+";return true";
                    case VOLUME -> "return setVolume("+c.value()+")";
                    case NEXT -> "return move('next')";
                    case PREVIOUS -> "return move('previous')";
                    case SELECT_QUEUE -> "";
                };
                Snapshot baseline=latest;
                if(c.type()==Capability.PAUSE)startConfirmed=true;
                String expression;
                if(c.type()==Capability.SELECT_QUEUE){
                    if(c.queueRevision()!=queueRevision)throw new IllegalStateException("stale queue");
                    expression=YoutubeQueue.selection(queue,c.queueEntryId(),baseline.track().id());
                }else expression="(async()=>{"+YoutubeControls.JS+"const v=media;if(!v||document.querySelector('.ad-showing,.ad-interrupting'))return false;"+action+"})()";
                JsonElement accepted=browser.evaluate(expression,true).toCompletableFuture().get(3,TimeUnit.SECONDS);
                if(accepted==null||!accepted.isJsonPrimitive()||!accepted.getAsBoolean())throw new IllegalStateException("page rejected command");
                awaiting=ticket;before=baseline;deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(6);
                LOG.info("Shatsu command {} submitted",c.type());
                result.complete(null);
            }catch(Exception e){LOG.warn("Shatsu command {} failed: {}",ticket.command().type(),e.getClass().getSimpleName());result.completeExceptionally(new IllegalStateException("command failed",e));}
        });}catch(RejectedExecutionException e){result.completeExceptionally(e);}
        return result;
    }
    @Override public synchronized void close(){closed=true;reusable=false;audioUpdates.close();worker.shutdownNow();browser.close();}
}
