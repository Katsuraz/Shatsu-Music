package io.github.katsuraz.shatsu.core;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;
public final class PlaylistSequenceSelfTest {
    public static void main(String[] args){
        Track a=new Track("youtube_music","aaaaaaaaaaa","A","Artist",10000),b=new Track("youtube_music","bbbbbbbbbbb","B","Artist",10000);
        var snapshot=new AtomicReference<Snapshot>();var selected=new ArrayList<Track>();var pauses=new AtomicInteger();
        var clock=new AtomicLong(1);
        var q=new PlaylistSequence(snapshot::get,t->{selected.add(t);snapshot.set(null);return CompletableFuture.completedFuture(null);},pauses::incrementAndGet,clock::get,new Random(1));
        q.start("Mix",List.of(a,b),0);
        snapshot.set(s(1,1,a,Status.PLAYING,9500));q.tick();snapshot.set(s(1,2,a,Status.ENDED,10000));q.tick();
        if(!selected.equals(List.of(a,b)))throw new AssertionError("advance");
        q.tick();if(selected.size()!=2)throw new AssertionError("no repeated transition");
        snapshot.set(s(2,1,b,Status.PLAYING,9500));q.tick();q.cycleRepeat();
        snapshot.set(s(2,2,b,Status.ENDED,10000));q.tick();if(!selected.getLast().equals(a))throw new AssertionError("repeat all");
        q.cancel();q.tick();if(q.view().active())throw new AssertionError("cancel");
        System.out.println("Shatsu playlist sequence self-test passed");
    }
    static Snapshot s(long g,long seq,Track t,Status status,long pos){return new Snapshot(g,seq,t,"1",status,pos,50,0,List.of(),"",Set.of(),0);}
}
