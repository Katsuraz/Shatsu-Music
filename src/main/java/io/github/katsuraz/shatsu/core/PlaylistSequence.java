package io.github.katsuraz.shatsu.core;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

/** Local playlist sequencing, separate from YouTube Music's own queue. Client thread only. */
public final class PlaylistSequence {
    public enum Repeat { OFF, ALL, ONE }
    public record View(String name,List<Track> order,int index,boolean active,boolean shuffle,Repeat repeat,String status){}
    private final Supplier<Snapshot> observe;
    private final Function<Track,CompletionStage<Void>> select;
    private final Runnable pause;
    private final LongSupplier clock;
    private final Random random;
    private List<Track> original=List.of(),order=List.of();
    private String name="",status="";
    private int index=-1;
    private boolean active,shuffle,confirmed,finishing;
    private Repeat repeat=Repeat.OFF;
    private long request,deadline,generation=-1,sequence=-1,position,duration;
    private CompletableFuture<Void> opening;
    public PlaylistSequence(ProviderSession session,Function<Track,CompletionStage<Void>> select){
        this(()->session.view().snapshot(),select,()->session.command(Command.simple(Capability.PAUSE)),System::nanoTime,new Random());
    }
    PlaylistSequence(Supplier<Snapshot> observe,Function<Track,CompletionStage<Void>> select,Runnable pause,LongSupplier clock,Random random){
        this.observe=observe;this.select=select;this.pause=pause;this.clock=clock;this.random=random;
    }
    public View view(){return new View(name,order,index,active,shuffle,repeat,status);}
    public void cancel(){active=false;confirmed=false;finishing=false;opening=null;order=List.of();original=List.of();index=-1;status="";}
    public void start(String name,List<Track> tracks,int first){
        if(first<0||first>=tracks.size()||tracks.size()>200)return;
        cancel();this.name=name;original=List.copyOf(tracks);order=original;index=first;active=true;
        if(shuffle)reorder();open(index);
    }
    private void reorder(){
        if(!active||index<0)return;
        var prefix=new ArrayList<>(order.subList(0,index+1));
        var remaining=new ArrayList<>(order.subList(index+1,order.size()));
        if(shuffle)Collections.shuffle(remaining,random);
        else remaining.sort(Comparator.comparingInt(original::indexOf));
        prefix.addAll(remaining);order=List.copyOf(prefix);
    }
    public void toggleShuffle(){shuffle=!shuffle;reorder();}
    public void cycleRepeat(){repeat=Repeat.values()[(repeat.ordinal()+1)%Repeat.values().length];}
    public boolean canNext(){return active&&!finishing&&(index+1<order.size()||repeat==Repeat.ALL);}
    public boolean canPrevious(){return active&&!finishing&&(index>0||repeat==Repeat.ALL);}
    public boolean next(){if(!canNext())return false;advance(false);return true;}
    public boolean previous(){if(!canPrevious())return false;open(index>0?index-1:order.size()-1);return true;}
    public boolean jump(int target){if(!active||finishing||target<0||target>=order.size())return false;open(target);return true;}
    private void open(int target){
        index=target;confirmed=false;finishing=false;generation=-1;sequence=-1;position=0;duration=-1;
        deadline=clock.getAsLong()+45_000_000_000L;status="Opening "+order.get(index).title();request++;
        try{opening=select.apply(order.get(index)).toCompletableFuture();}
        catch(RuntimeException e){opening=CompletableFuture.failedFuture(e);}
    }
    private void advance(boolean automatic){
        if(automatic&&repeat==Repeat.ONE){open(index);return;}
        if(index+1<order.size()){open(index+1);return;}
        if(repeat==Repeat.ALL){
            if(shuffle){var list=new ArrayList<>(original);Collections.shuffle(list,random);
                if(list.size()>1&&list.getFirst().equals(order.get(index)))Collections.swap(list,0,1);
                order=List.copyOf(list);}
            open(0);return;
        }
        finishing=true;deadline=clock.getAsLong()+8_000_000_000L;status="Playlist finished";
    }
    public void tick(){
        if(!active)return;
        Snapshot s=observe.get();long now=clock.getAsLong();
        if(finishing){
            if(s!=null&&s.status()==Status.PLAYING)pause.run();
            if(s!=null&&s.status()==Status.PAUSED||now>=deadline){active=false;finishing=false;}
            return;
        }
        if(opening!=null&&opening.isCompletedExceptionally()||!confirmed&&now>=deadline){active=false;status="Track unavailable";return;}
        if(s==null||s.track()==null)return;
        String expected=order.get(index).id();
        if(!confirmed){
            if(expected.equals(s.track().id())&&s.status()==Status.PLAYING){
                confirmed=true;generation=s.generation();sequence=s.sequence();position=s.positionMs();duration=s.track().durationMs();status="Playlist playing";
            }return;
        }
        if(s.generation()!=generation){active=false;status="Playlist interrupted";return;}
        if(s.sequence()<=sequence)return;sequence=s.sequence();
        if(!expected.equals(s.track().id())){
            if(duration>0&&position>=Math.max(0,duration-5000))advance(true);
            else{active=false;status="Provider changed track";}
            return;
        }
        position=s.positionMs();duration=s.track().durationMs();
        if(s.status()==Status.ENDED)advance(true);
        else if(s.status()==Status.ERROR){active=false;status="Playback error";}
    }
}
