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
        if(q.canNext()||q.canPrevious())throw new AssertionError("no skip during unconfirmed selection");
        snapshot.set(s(1,1,a,Status.PLAYING,9500));q.tick();snapshot.set(s(1,2,a,Status.ENDED,10000));q.tick();
        if(!selected.equals(List.of(a,b)))throw new AssertionError("advance");
        q.tick();if(selected.size()!=2)throw new AssertionError("no repeated transition");
        snapshot.set(s(2,1,b,Status.PLAYING,9500));q.tick();q.cycleRepeat();
        snapshot.set(s(2,2,b,Status.ENDED,10000));q.tick();if(!selected.getLast().equals(a))throw new AssertionError("repeat all");
        q.cancel();q.tick();if(q.view().active())throw new AssertionError("cancel");
        Track c=new Track("youtube_music","ccccccccccc","C","Artist",10000),d=new Track("youtube_music","ddddddddddd","D","Artist",10000);
        snapshot.set(new Snapshot(4,1,a,"1",Status.PLAYING,1000,50,1,List.of(new QueueEntry("a",a),new QueueEntry("b",b)),"a",Set.of(),0));
        if(!b.equals(TrackNavigation.neighbor(snapshot.get(),true))||TrackNavigation.neighbor(snapshot.get(),false)!=null)throw new AssertionError("verified neighbor routing");
        int before=selected.size();
        if(!q.enqueue(c,true)||!q.view().order().equals(List.of(a,c,b))||selected.size()!=before)throw new AssertionError("adopt and play next");
        if(!q.enqueue(d,false)||q.enqueue(c,false)||!q.move(3,1)||!q.view().order().equals(List.of(a,d,c,b)))throw new AssertionError("append and drag");
        q.cancel();snapshot.set(new Snapshot(5,1,a,"a",Status.PLAYING,1000,50,1,List.of(new QueueEntry("a",a),new QueueEntry("b",b),new QueueEntry("c",c),new QueueEntry("d",d)),"a",Set.of(Capability.SELECT_QUEUE),0));
        if(!q.adopt(snapshot.get()))throw new AssertionError("adopt provider queue for play-next");
        int playNext=q.view().order().indexOf(d);
        if(playNext<=q.view().index()+1||!q.move(playNext,q.view().index()+1)||!q.view().order().equals(List.of(a,d,b,c)))throw new AssertionError("move selected queue entry to next position");
        if(q.remove(0)||!q.remove(2)||!q.view().order().equals(List.of(a,d,c)))throw new AssertionError("remove");
        q.cancel();q.cycleRepeat();if(q.view().repeat()!=PlaylistSequence.Repeat.ONE)throw new AssertionError("repeat one state");q.start("One",List.of(a,b),0);snapshot.set(s(8,1,a,Status.PLAYING,9500));q.tick();snapshot.set(s(8,2,a,Status.ENDED,10000));q.tick();if(!selected.getLast().equals(a))throw new AssertionError("repeat one automatic");q.cancel();q.cycleRepeat();if(q.view().repeat()!=PlaylistSequence.Repeat.OFF)throw new AssertionError("repeat off");q.toggleShuffle();q.start("Shuffle",List.of(a,b,c,d),2);if(!q.view().order().getFirst().equals(c)||q.view().order().size()!=4||q.view().index()!=0)throw new AssertionError("shuffle selected first");q.cancel();
        q.restoreModes(new PlaylistSequence.Modes(false,PlaylistSequence.Repeat.OFF,true));q.recommendations(()->List.of(b,c));q.start("Auto",List.of(a),0);snapshot.set(s(10,1,a,Status.PLAYING,9500));q.tick();snapshot.set(s(10,2,a,Status.ENDED,10000));q.tick();if(!selected.getLast().equals(b)||q.view().order().size()!=3)throw new AssertionError("autoplay extension");q.cancel();q.restoreModes(new PlaylistSequence.Modes(true,PlaylistSequence.Repeat.ONE,false));if(!q.view().shuffle()||q.autoplay()||q.view().repeat()!=PlaylistSequence.Repeat.ONE)throw new AssertionError("mode restore");
        q.cancel();snapshot.set(s(20,1,a,Status.PLAYING,3000));int radioBefore=selected.size();if(!q.startRadio(a,List.of(b,c,b))||selected.size()!=radioBefore||!q.view().order().equals(List.of(a,b,c)))throw new AssertionError("radio preserves playback and deduplicates");q.cancel();if(q.startRadio(a,List.of(a)))throw new AssertionError("empty radio");
        q.cancel();q.restoreModes(new PlaylistSequence.Modes(false,PlaylistSequence.Repeat.OFF,false));var recoveries=new ArrayList<PlaylistSequence.Recovery>();q.onRecovery(recoveries::add);Track longTrack=new Track("youtube_music","eeeeeeeeeee","Long","Artist",120000);
        q.start("Recovery",List.of(longTrack,b),0);snapshot.set(s(30,1,longTrack,Status.PLAYING,42000));q.tick();
        snapshot.set(s(30,2,longTrack,Status.ERROR,0));q.tick();if(q.saved().position()!=42000||!q.view().order().equals(List.of(longTrack,b)))throw new AssertionError("recovery checkpoint");
        snapshot.set(s(31,1,longTrack,Status.PLAYING,0));q.tick();if(recoveries.size()!=1||recoveries.getFirst().position()!=42000||recoveries.getFirst().generation()!=31)throw new AssertionError("generation bound recovery");
        snapshot.set(s(31,2,longTrack,Status.ERROR,0));q.tick();if(q.view().active())throw new AssertionError("bounded retries");
        q.start("Buffer",List.of(longTrack,b),0);snapshot.set(s(32,1,longTrack,Status.PLAYING,22000));q.tick();snapshot.set(s(32,2,longTrack,Status.BUFFERING,0));q.tick();clock.addAndGet(31_000_000_000L);snapshot.set(s(32,3,longTrack,Status.BUFFERING,0));q.tick();if(q.saved().position()!=22000||!q.view().status().startsWith("Reconnecting"))throw new AssertionError("buffer recovery");q.cancel();
        var timer=new SleepTimer(clock::get);timer.cycle();if(!timer.label().equals("Sleep 15:00"))throw new AssertionError("timer");
        clock.addAndGet(60_000_000_000L);if(!timer.label().equals("Sleep 14:00"))throw new AssertionError("countdown");
        System.out.println("Shatsu playlist sequence and queue self-test passed");
    }
    static Snapshot s(long g,long seq,Track t,Status status,long pos){return new Snapshot(g,seq,t,"1",status,pos,50,0,List.of(),"",Set.of(),0);}
}
