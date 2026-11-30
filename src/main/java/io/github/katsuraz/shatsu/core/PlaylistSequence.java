package io.github.katsuraz.shatsu.core;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

/** Local playlist sequencing, separate from YouTube Music's own queue. Client thread only. */
public final class PlaylistSequence {
    public enum Repeat { OFF, ALL, ONE }
    public record View(String name,List<Track> order,int index,boolean active,boolean shuffle,Repeat repeat,String status){}
    public record Saved(String name,List<Track> order,int index,boolean shuffle,Repeat repeat,long position,Integer volume){
        public Saved(String name,List<Track> order,int index,boolean shuffle,Repeat repeat,long position){this(name,order,index,shuffle,repeat,position,null);}
        public Saved{order=List.copyOf(order);}
        public static boolean valid(Saved s){
            return s!=null&&s.name()!=null&&s.name().length()<=300&&s.order()!=null&&s.order().size()<=200&&s.repeat()!=null&&s.position()>=0&&s.position()<=86400000&&(s.volume()==null||s.volume()>=0&&s.volume()<=100)&&
                (s.order().isEmpty()?s.index()==-1:s.index()>=0&&s.index()<s.order().size())&&
                s.order().stream().allMatch(t->PlaylistSequence.valid(t)&&t.title().length()<=300&&t.artist().length()<=300&&t.artworkUrl().length()<=2048)&&
                s.order().stream().map(Track::id).distinct().count()==s.order().size();
        }
    }
    public Saved saved(){
        return new Saved(name,order,index,shuffle,repeat,Math.max(0,Math.min(86400000,Math.max(position,recoveryPosition))));
    }
    public boolean restore(Saved s){
        if(!Saved.valid(s)||s.order().isEmpty())return false;
        cancel();name=s.name();order=s.order();original=order;shuffle=s.shuffle();repeat=s.repeat();active=true;open(s.index());return true;
    }
    private final Supplier<Snapshot> observe;
    private final Function<Track,CompletionStage<Void>> select;
    private final Runnable pause;
    private final LongSupplier clock;
    private final Random random;
    private List<Track> original=List.of(),order=List.of();
    private String name="",status="";
    private int index=-1;
    private boolean active,shuffle,confirmed,finishing,autoplay,smartShuffle;
    private final ArrayDeque<String> recent=new ArrayDeque<>();
    public void smartShuffle(boolean enabled){smartShuffle=enabled;}
    public void observeRecent(Snapshot s){if(s==null||s.track()==null||s.status()!=Status.PLAYING)return;String id=s.track().id();if(id.equals(recent.peekLast()))return;recent.remove(id);recent.addLast(id);while(recent.size()>32)recent.removeFirst();}
    private void shuffleTracks(List<Track> tracks){Collections.shuffle(tracks,random);if(smartShuffle)tracks.sort(Comparator.comparingInt(t->recent.contains(t.id())?1:0));}
    private int consecutiveFailures;
    private String pendingAdoption="";private long adoptionDeadline;
    public void armAdoption(String id){pendingAdoption=id;adoptionDeadline=clock.getAsLong()+45_000_000_000L;}
    public void applySelectionModes(){if(pendingAdoption.isEmpty())return;if(clock.getAsLong()>=adoptionDeadline||active){pendingAdoption="";return;}Snapshot s=observe.get();if(s==null||s.track()==null||!pendingAdoption.equals(s.track().id())||s.status()!=Status.PLAYING&&s.status()!=Status.PAUSED)return;if(!shuffle&&repeat==Repeat.OFF&&!autoplay){pendingAdoption="";return;}if(s.queue().isEmpty()&&clock.getAsLong()<adoptionDeadline-35_000_000_000L)return;pendingAdoption="";adopt(s);}
    private Supplier<List<Track>> recommendations=List::of;
    public record Modes(boolean shuffle,Repeat repeat,boolean autoplay){public static boolean valid(Modes m){return m!=null&&m.repeat()!=null;}}
    public Modes modes(){return new Modes(shuffle,repeat,autoplay);}
    public void restoreModes(Modes m){if(!Modes.valid(m))return;shuffle=m.shuffle();repeat=m.repeat();autoplay=m.autoplay();reorder();}
    public boolean autoplay(){return autoplay;}
    public void toggleAutoplay(){autoplay=!autoplay;}
    public void recommendations(Supplier<List<Track>> source){recommendations=Objects.requireNonNull(source);}
    private boolean extend(){if(!autoplay||order.isEmpty())return false;var seen=new HashSet<String>();for(Track t:order)seen.add(t.id());var added=new ArrayList<Track>();var recommended=new ArrayList<>(recommendations.get());if(smartShuffle)recommended.sort(Comparator.comparingInt(t->t!=null&&recent.contains(t.id())?1:0));for(Track t:recommended){if(valid(t)&&seen.add(t.id()))added.add(t);if(added.size()>=12)break;}if(added.isEmpty())return false;var tail=new ArrayList<>(order.subList(Math.max(0,index-80),order.size()));int retainedIndex=index-Math.max(0,index-80);for(Track t:added){if(tail.size()>=200)break;tail.add(t);}if(tail.size()<=retainedIndex+1)return false;order=List.copyOf(tail);original=order;index=retainedIndex;return true;}
    private Repeat repeat=Repeat.OFF;
    private long request,deadline,generation=-1,sequence=-1,position,duration;
    private boolean retried;
    public record Recovery(Track track,long position,long generation){}
    private Consumer<Recovery> recoveryListener=r->{};private long recoveryPosition,bufferingSince=-1;private Status lastStatus=Status.IDLE;
    public void onRecovery(Consumer<Recovery> listener){recoveryListener=Objects.requireNonNull(listener);}
    private CompletableFuture<Void> opening;
    public PlaylistSequence(ProviderSession session,Function<Track,CompletionStage<Void>> select){
        this(()->session.view().snapshot(),select,()->session.command(Command.simple(Capability.PAUSE)),System::nanoTime,new Random());
    }
    PlaylistSequence(Supplier<Snapshot> observe,Function<Track,CompletionStage<Void>> select,Runnable pause,LongSupplier clock,Random random){
        this.observe=observe;this.select=select;this.pause=pause;this.clock=clock;this.random=random;
    }
    public View view(){return new View(name,order,index,active,shuffle,repeat,status);}
    public void cancel(){recoveryPosition=0;bufferingSince=-1;lastStatus=Status.IDLE;pendingAdoption="";consecutiveFailures=0;active=false;confirmed=false;finishing=false;opening=null;order=List.of();original=List.of();index=-1;status="";}
    public void start(String name,List<Track> tracks,int first){
        if(first<0||first>=tracks.size()||tracks.size()>200||tracks.stream().anyMatch(t->!valid(t))||tracks.stream().map(Track::id).distinct().count()!=tracks.size())return;
        cancel();this.name=name;original=List.copyOf(tracks);order=original;index=first;active=true;
        if(shuffle){var shuffled=new ArrayList<>(original);Track chosen=shuffled.remove(first);shuffleTracks(shuffled);shuffled.addFirst(chosen);order=List.copyOf(shuffled);index=0;}open(index);
    }
    /** Start a finite seeded station. Preserve already-confirmed playback instead of restarting it. */
    public boolean startRadio(Track seed,List<Track> suggestions){
        if(!valid(seed))return false;
        var unique=new LinkedHashMap<String,Track>();unique.put(seed.id(),seed);
        for(Track t:suggestions){if(valid(t))unique.putIfAbsent(t.id(),t);if(unique.size()>=31)break;}
        if(unique.size()<2)return false;
        var station=List.copyOf(unique.values());Snapshot s=observe.get();String label="Radio: "+seed.title();
        if(s!=null&&s.track()!=null&&seed.id().equals(s.track().id())&&(s.status()==Status.PLAYING||s.status()==Status.PAUSED)){
            cancel();name=label;original=order=station;index=0;active=confirmed=true;generation=s.generation();sequence=s.sequence();position=s.positionMs();duration=s.track().durationMs();lastStatus=s.status();retried=false;status="Radio playing";return true;
        }
        start(label,station,0);return active;
    }
    private void reorder(){
        if(!active||index<0)return;
        var prefix=new ArrayList<>(order.subList(0,index+1));
        var remaining=new ArrayList<>(order.subList(index+1,order.size()));
        if(shuffle)shuffleTracks(remaining);
        else remaining.sort(Comparator.comparingInt(original::indexOf));
        prefix.addAll(remaining);order=List.copyOf(prefix);
    }
    public void toggleShuffle(){shuffle=!shuffle;reorder();}
    public void cycleRepeat(){repeat=Repeat.values()[(repeat.ordinal()+1)%Repeat.values().length];}
    private static boolean valid(Track t){return t!=null&&"youtube_music".equals(t.providerId())&&t.id().matches("[A-Za-z0-9_-]{11}")&&!t.title().isBlank();}
    /** Adopt confirmed current playback and its observed upcoming rows without navigating. */
    public boolean adopt(Snapshot s){
        if(active)return !finishing;
        if(s==null||!valid(s.track())||s.status()!=Status.PLAYING&&s.status()!=Status.PAUSED&&s.status()!=Status.BUFFERING)return false;
        var list=new ArrayList<Track>();Set<String> seen=new HashSet<>();seen.add(s.track().id());
        boolean matched=s.queue().stream().anyMatch(row->row.queueEntryId().equals(s.currentQueueEntryId()));int current=0;
        if(matched)for(var row:s.queue()){if(row.queueEntryId().equals(s.currentQueueEntryId())){current=list.size();list.add(s.track());continue;}Track t=row.track();if(valid(t)&&seen.add(t.id())&&list.size()<198)list.add(t);}
        else list.add(s.track());
        original=List.copyOf(list);order=original;name="Local queue";index=current;active=true;confirmed=true;finishing=false;opening=null;
        generation=s.generation();sequence=s.sequence();position=s.positionMs();duration=s.track().durationMs();lastStatus=s.status();retried=false;status="Local queue";
        if(shuffle)reorder();
        return true;
    }
    public boolean enqueue(Track t,boolean next){
        if(!valid(t))return false;
        if(!active&&!adopt(observe.get())){start("Local queue",List.of(t),0);return active;}
        if(finishing||order.size()>=200||order.stream().anyMatch(x->x.id().equals(t.id())))return false;
        var list=new ArrayList<>(order);list.add(next?index+1:list.size(),t);order=List.copyOf(list);
        var base=new ArrayList<>(original);
        int at=base.indexOf(order.get(index));base.add(next&&at>=0?at+1:base.size(),t);original=List.copyOf(base);
        status=next?"Added to play next":"Added to queue";return true;
    }
    public boolean remove(int target){
        if(!active||finishing||target<=index||target>=order.size())return false;
        var list=new ArrayList<>(order);Track t=list.remove(target);order=List.copyOf(list);
        original=original.stream().filter(x->!x.id().equals(t.id())).toList();return true;
    }
    public boolean move(int from,int to){
        if(!active||finishing||from<=index||to<=index||from>=order.size()||to>=order.size()||from==to)return false;
        var list=new ArrayList<>(order);Track t=list.remove(from);list.add(to,t);order=List.copyOf(list);
        // Manual order becomes the new baseline, so subsequent shuffle toggles preserve it.
        original=order;return true;
    }
    public boolean canNext(){return active&&confirmed&&!finishing&&(index+1<order.size()||repeat==Repeat.ALL||autoplay); }
    public boolean canPrevious(){return active&&confirmed&&!finishing&&(index>0||repeat==Repeat.ALL&&order.size()>1);}
    public boolean next(){if(!canNext())return false;if(index+1>=order.size()&&repeat!=Repeat.ALL&&!extend())return false;advance(false);return true;}
    public boolean previous(){if(!canPrevious())return false;open(index>0?index-1:order.size()-1);return true;}
    public boolean jump(int target){if(!active||finishing||target<0||target>=order.size())return false;open(target);return true;}
    private void open(int target){retried=false;recoveryPosition=0;openAttempt(target);}
    private void openAttempt(int target){
        index=target;confirmed=false;finishing=false;generation=-1;sequence=-1;position=0;duration=-1;bufferingSince=-1;lastStatus=Status.IDLE;
        deadline=clock.getAsLong()+45_000_000_000L;status="Opening "+order.get(index).title();request++;
        try{opening=select.apply(order.get(index)).toCompletableFuture();}
        catch(RuntimeException e){opening=CompletableFuture.failedFuture(e);}
    }
    private void advance(boolean automatic){
        if(automatic&&repeat==Repeat.ONE){open(index);return;}
        if(index+1<order.size()){open(index+1);return;}
        if(repeat==Repeat.ALL){
            if(shuffle){var list=new ArrayList<>(original);shuffleTracks(list);
                if(list.size()>1&&list.getFirst().equals(order.get(index)))Collections.swap(list,0,1);
                order=List.copyOf(list);}
            open(0);return;
        }
        if(automatic&&extend()){open(index+1);return;}
        finishing=true;deadline=clock.getAsLong()+8_000_000_000L;status="Playlist finished";
    }
    private void failed(String message){if(confirmed&&lastStatus==Status.PAUSED){active=false;status=message;return;}if(!retried){if(confirmed&&position>=2000&&duration>position+1000)recoveryPosition=position;retried=true;openAttempt(index);status=recoveryPosition>0?"Reconnecting to saved position":"Retrying track";return;}if((autoplay||name.startsWith("Radio: "))&&++consecutiveFailures<=2&&index+1<order.size()){open(index+1);status="Skipping unavailable track";return;}active=false;recoveryPosition=0;status=message;}
    public void tick(){
        if(!active)return;
        Snapshot s=observe.get();long now=clock.getAsLong();
        if(finishing){
            if(s!=null&&s.status()==Status.PLAYING)pause.run();
            if(s!=null&&s.status()==Status.PAUSED||now>=deadline){active=false;finishing=false;}
            return;
        }
        if(opening!=null&&opening.isCompletedExceptionally()||!confirmed&&now>=deadline){
            failed("Track unavailable");return;
        }
        if(s==null||s.track()==null)return;
        String expected=order.get(index).id();
        if(!confirmed){
            if(expected.equals(s.track().id())&&s.status()==Status.ERROR&&(opening==null||opening.isDone())){failed("Track unavailable");return;}
            if(expected.equals(s.track().id())&&(s.status()==Status.PLAYING||s.status()==Status.PAUSED)&&(opening==null||opening.isDone()&&!opening.isCompletedExceptionally())){
                confirmed=true;generation=s.generation();sequence=s.sequence();position=s.positionMs();duration=s.track().durationMs();lastStatus=s.status();consecutiveFailures=0;status="Playlist playing";if(recoveryPosition>0){long target=recoveryPosition;recoveryPosition=0;if(duration>target&&s.status()==Status.PLAYING){recoveryListener.accept(new Recovery(s.track(),target,generation));status="Restoring position";}}
            }return;
        }
        if(s.generation()!=generation){active=false;status="Playlist interrupted";return;}
        if(s.sequence()<=sequence)return;sequence=s.sequence();
        if(!expected.equals(s.track().id())){
            if(duration>0&&position>=Math.max(duration/2,duration-3500))advance(true);
            else{active=false;status="Provider changed track";}
            return;
        }
        if(s.status()==Status.ENDED){recoveryPosition=0;advance(true);return;}
        if(s.status()==Status.ERROR){failed("Playback error");return;}
        if(s.status()==Status.BUFFERING){
            if(lastStatus==Status.PAUSED)return;
            if(bufferingSince<0)bufferingSince=now;
            if(now-bufferingSince>=30_000_000_000L){failed("Buffering timed out");return;}
            status="Buffering";lastStatus=Status.BUFFERING;return;
        }
        bufferingSince=-1;lastStatus=s.status();
        if(s.status()==Status.PLAYING||s.status()==Status.PAUSED){position=s.positionMs();duration=s.track().durationMs();status=s.status()==Status.PAUSED?"Playlist paused":"Playlist playing";}
    }
}
