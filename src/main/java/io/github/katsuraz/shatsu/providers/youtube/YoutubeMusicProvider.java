package io.github.katsuraz.shatsu.providers.youtube;

import com.google.gson.*;
import io.github.katsuraz.shatsu.browser.BrowserTransport;
import io.github.katsuraz.shatsu.core.MusicProvider;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

/**
 * Experimental YouTube Music adapter. Fixed top-frame scripts only.
 * A single bounded worker owns observations/commands; no blocking on the client thread.
 * Queue editing, sign-in UI and filtering are intentionally absent in this checkpoint.
 */
public final class YoutubeMusicProvider implements MusicProvider {
    static final String OBSERVE = """
        (()=>{
          const p=document.querySelector('#movie_player'), v=document.querySelector('video');
          if(!v||document.querySelector('.ad-showing,.ad-interrupting'))return null;
          const data=p?.getVideoData?.()||{}, m=navigator.mediaSession?.metadata;
          const id=data.video_id||new URL(location.href).searchParams.get('v');
          if(!id||!(/^[A-Za-z0-9_-]{11}$/).test(id))return null;
          const next=document.querySelector('ytmusic-player-bar .next-button,ytmusic-player-bar [aria-label="Next song"]');
          const previous=document.querySelector('ytmusic-player-bar .previous-button,ytmusic-player-bar [aria-label="Previous song"]');
          return {id,title:m?.title||data.title||'',artist:m?.artist||data.author||'',
            artwork:m?.artwork?.slice(-1)?.[0]?.src||'',
            duration:Number.isFinite(v.duration)?Math.round(v.duration*1000):-1,
            position:Math.max(0,Math.round(v.currentTime*1000)),volume:Math.round(v.volume*100),
            status:v.ended?'ENDED':v.paused?'PAUSED':v.readyState<3?'BUFFERING':'PLAYING',
            next:!!(next&&!next.disabled),previous:!!(previous&&!previous.disabled)};
        })()
        """;
    private final BrowserTransport browser;
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r,"Shatsu YouTube provider"); t.setDaemon(true); return t;
    });
    private final String url;
    private volatile boolean closed;
    private boolean started;
    private long generation,sequence,occurrence;
    private String previousId="";
    private Snapshot latest;
    private Consumer<Snapshot> observer;
    private Ticket awaiting;
    private Snapshot before;
    private long deadline;
    private int failures;
    private ScheduledFuture<?> polling;
    public YoutubeMusicProvider(BrowserTransport browser,String videoId) {
        this.browser=Objects.requireNonNull(browser);
        if (videoId != null && !videoId.matches("[A-Za-z0-9_-]{11}")) throw new IllegalArgumentException("invalid video id");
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
                polling=worker.scheduleWithFixedDelay(this::poll,0,900,TimeUnit.MILLISECONDS);
                // Initialization is not a playback confirmation; first observation establishes media readiness.
                ready.complete(null);
            }
        });
        return ready;
    }
    private JsonElement eval(String script) throws Exception {
        return browser.evaluate(script).toCompletableFuture().get(3,TimeUnit.SECONDS);
    }
    private void poll(){
        if(closed)return;
        if(awaiting!=null && System.nanoTime()-deadline>=0){awaiting=null;before=null;}
        try{
            JsonElement value=eval(OBSERVE);
            failures=0;
            if(value==null||value.isJsonNull()||closed)return;
            JsonObject o=value.getAsJsonObject();
            String id=o.get("id").getAsString();
            if(!id.matches("[A-Za-z0-9_-]{11}"))return;
            if(!id.equals(previousId)){occurrence++;previousId=id;}
            Track track=new Track(id(),id,limit(o.get("title").getAsString()),limit(o.get("artist").getAsString()),o.get("duration").getAsLong(),io.github.katsuraz.shatsu.artwork.Artwork.allowed(o.has("artwork")?o.get("artwork").getAsString():""));
            Status status=Status.valueOf(o.get("status").getAsString());
            long position=o.get("position").getAsLong();
            int volume=o.get("volume").getAsInt();
            EnumSet<Capability> caps=EnumSet.of(Capability.PLAY,Capability.PAUSE,Capability.VOLUME);
            if(track.durationMs()>=0)caps.add(Capability.SEEK);
            if(o.get("next").getAsBoolean())caps.add(Capability.NEXT);
            if(o.get("previous").getAsBoolean())caps.add(Capability.PREVIOUS);
            long evidence=0;
            if(awaiting!=null&&confirmed(awaiting.command(),track,status,position,volume)){
                evidence=awaiting.id();awaiting=null;before=null;
            }
            latest=new Snapshot(generation,++sequence,track,Long.toString(occurrence),status,position,volume,0,List.of(),"",caps,evidence);
            if(!closed)observer.accept(latest);
        }catch(Exception e){
            // Stop producing DevTools traffic after repeated failures; caller must reconnect explicitly.
            if(++failures>=3){ScheduledFuture<?> p=polling;if(p!=null)p.cancel(false);}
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
            case NEXT,PREVIOUS -> !same&&s==Status.PLAYING;
            case SELECT_QUEUE -> false;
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
                    case VOLUME -> "v.volume="+(c.value()/100.0)+";return true";
                    case NEXT -> "const b=document.querySelector('ytmusic-player-bar .next-button,ytmusic-player-bar [aria-label=\"Next song\"]');if(!b||b.disabled)return false;b.click();return true";
                    case PREVIOUS -> "const b=document.querySelector('ytmusic-player-bar .previous-button,ytmusic-player-bar [aria-label=\"Previous song\"]');if(!b||b.disabled)return false;b.click();return true";
                    case SELECT_QUEUE -> throw new IllegalStateException("queue unsupported");
                };
                Snapshot baseline=latest;
                JsonElement accepted=eval("(async()=>{const v=document.querySelector('video');if(!v||document.querySelector('.ad-showing,.ad-interrupting'))return false;"+action+"})()");
                if(accepted==null||!accepted.isJsonPrimitive()||!accepted.getAsBoolean())throw new IllegalStateException("page rejected command");
                awaiting=ticket;before=baseline;deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(6);
                result.complete(null);
            }catch(Exception e){result.completeExceptionally(new IllegalStateException("command failed",e));}
        });}catch(RejectedExecutionException e){result.completeExceptionally(e);}
        return result;
    }
    @Override public synchronized void close(){closed=true;worker.shutdownNow();browser.close();}
}
