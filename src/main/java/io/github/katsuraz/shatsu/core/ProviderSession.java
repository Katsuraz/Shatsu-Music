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
    public synchronized CompletionStage<Void> connect(MusicProvider provider) {
        Objects.requireNonNull(provider);
        if(closed)return CompletableFuture.failedFuture(new IllegalStateException("session closed"));
        if(active==provider)return CompletableFuture.failedFuture(new IllegalStateException("provider already selected"));
        MusicProvider old=active;
        long generation=coordinator.beginSession(provider.id());
        active=provider;
        if(old!=null)old.close();
        try{return provider.connect(generation,coordinator::observe);}
        catch(RuntimeException e){return CompletableFuture.failedFuture(e);}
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
    public PlaybackCoordinator.View view(){return coordinator.view();}
    @Override public synchronized void close(){
        closed=true;
        coordinator.beginSession("closed");
        MusicProvider old=active;active=null;if(old!=null)old.close();
    }
}
