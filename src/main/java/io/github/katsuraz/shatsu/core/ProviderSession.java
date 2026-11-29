package io.github.katsuraz.shatsu.core;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CompletableFuture;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

/** Owns provider lifecycle; transport callbacks remain generation-scoped. */
public final class ProviderSession implements AutoCloseable {
    private final PlaybackCoordinator coordinator = new PlaybackCoordinator();
    private MusicProvider active;
    private boolean closed;
    private long revision;
    public synchronized CompletionStage<Void> connect(MusicProvider provider) {
        Objects.requireNonNull(provider);
        if(closed)return CompletableFuture.failedFuture(new IllegalStateException("session closed"));
        if(active==provider)return CompletableFuture.failedFuture(new IllegalStateException("provider already selected"));
        revision++;
        MusicProvider old=active;
        long generation=coordinator.beginSession(provider.id());
        active=provider;
        if(old!=null)old.close();
        try{return provider.connect(generation,coordinator::observe);}
        catch(RuntimeException e){return CompletableFuture.failedFuture(e);}
    }
    public synchronized CompletionStage<Void> selectTrack(String providerId,String trackId,java.util.function.Supplier<MusicProvider> factory){
        Objects.requireNonNull(factory);
        if(closed)return CompletableFuture.failedFuture(new IllegalStateException("session closed"));
        if(active instanceof TrackSelectingProvider reusable&&providerId.equals(active.id())&&reusable.canSelectTrack(trackId)){
            long request=++revision,generation=coordinator.beginSession(providerId);
            CompletionStage<Void> navigating;
            try{navigating=reusable.selectTrack(trackId,generation,coordinator::observe);}
            catch(RuntimeException e){navigating=CompletableFuture.failedFuture(e);}
            return navigating.handle((v,e)->{
                synchronized(this){
                    if(closed||revision!=request||active!=reusable)
                        return CompletableFuture.<Void>failedFuture(new IllegalStateException("selection superseded"));
                    if(e==null)return CompletableFuture.<Void>completedFuture(null);
                    return connect(factory.get());
                }
            }).thenCompose(stage->stage);
        }
        return connect(factory.get());
    }
    public synchronized Optional<Ticket> command(Command command) {
        if(active==null||closed)return Optional.empty();
        Optional<Ticket> ticket=coordinator.submit(command);
        ticket.ifPresent(t->{
            try{active.dispatch(t).whenComplete((v,e)->{if(e!=null)coordinator.dispatchFailed(t);});}
            catch(RuntimeException e){coordinator.dispatchFailed(t);}
        });
        return ticket;
    }
    public synchronized boolean idle(){return !closed&&active==null;}
    public PlaybackCoordinator.View view(){return coordinator.view();}
    public synchronized void disconnect(){
        if(closed)return;revision++;coordinator.beginSession("idle");MusicProvider old=active;active=null;if(old!=null)old.close();
    }
    @Override public synchronized void close(){
        closed=true;revision++;
        coordinator.beginSession("closed");
        MusicProvider old=active;active=null;if(old!=null)old.close();
    }
}
