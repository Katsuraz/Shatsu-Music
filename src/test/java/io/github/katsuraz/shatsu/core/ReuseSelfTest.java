package io.github.katsuraz.shatsu.core;

import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

public final class ReuseSelfTest {
    private static int checks;
    static void check(boolean b){if(!b)throw new AssertionError("reuse assertion "+(checks+1));checks++;}
    static final class Fake implements TrackSelectingProvider {
        long gen;Consumer<Snapshot> observer;boolean closed,allow=true;CompletableFuture<Void> next=CompletableFuture.completedFuture(null);
        public String id(){return "yt";}
        public CompletionStage<Void> connect(long g,Consumer<Snapshot> o){gen=g;observer=o;return CompletableFuture.completedFuture(null);}
        public boolean canSelectTrack(String id){return allow&&!closed;}
        public CompletionStage<Void> selectTrack(String id,long g,Consumer<Snapshot> o){gen=g;observer=o;return next;}
        public CompletionStage<Void> dispatch(Ticket t){return CompletableFuture.completedFuture(null);}
        public void close(){closed=true;}
        void publish(long g,String id){observer.accept(new Snapshot(g,1,new Track("yt",id,id,"",10000),"1",Status.PLAYING,0,50,0,List.of(),"",Set.of(Capability.PLAY),0));}
    }
    public static void main(String[] args){
        var s=new ProviderSession();var first=new Fake();var second=new Fake();
        s.connect(first).toCompletableFuture().join();
        long old=first.gen;first.publish(old,"a");check(s.view().snapshot().track().id().equals("a"));
        s.selectTrack("yt","b",()->{throw new AssertionError("unnecessary factory");}).toCompletableFuture().join();
        check(!first.closed&&first.gen!=old&&s.view().snapshot()==null);
        first.publish(old,"a");check(s.view().snapshot()==null);
        first.publish(first.gen,"b");check(s.view().snapshot().track().id().equals("b"));
        first.next=CompletableFuture.failedFuture(new IllegalStateException("navigation"));
        s.selectTrack("yt","c",()->second).toCompletableFuture().join();
        check(first.closed&&!second.closed);
        second.publish(second.gen,"c");check(s.view().snapshot().track().id().equals("c"));
        var delayed=new CompletableFuture<Void>();second.next=delayed;
        var pending=s.selectTrack("yt","d",()->{throw new AssertionError("stale fallback");});
        second.allow=false;var third=new Fake();s.selectTrack("yt","e",()->third).toCompletableFuture().join();
        delayed.completeExceptionally(new IllegalStateException("stale"));check(pending.toCompletableFuture().isCompletedExceptionally());
        check(second.closed&&!third.closed);
        s.close();check(third.closed);
        System.out.println("Shatsu reuse self-test: "+checks+" assertions passed");
    }
}
