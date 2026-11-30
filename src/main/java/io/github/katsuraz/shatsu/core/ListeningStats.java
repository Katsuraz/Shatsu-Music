package io.github.katsuraz.shatsu.core;

import com.google.gson.*;
import java.nio.file.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

/** Local playback estimates from consecutive confirmed observations, never predicted seek progress. */
public final class ListeningStats implements AutoCloseable {
    public record Resume(Track track,long position){}
    public record Artist(String name,long millis){}
    public record Data(long playedMillis,long plays,Map<String,Long> artists,Resume resume,Map<String,Long> days,Map<String,Long> providers,Resume localResume){public Data(long playedMillis,long plays,Map<String,Long> artists,Resume resume){this(playedMillis,plays,artists,resume,Map.of(),Map.of(),null);}public Data{days=days==null?Map.of():Map.copyOf(days);providers=providers==null?Map.of():Map.copyOf(providers);}}
    public synchronized boolean ready(){return ready;}
    public synchronized long recentDays(int count){long total=0;var today=java.time.LocalDate.now();for(int i=0;i<Math.min(90,Math.max(0,count));i++)total=add(total,data.days().getOrDefault(today.minusDays(i).toString(),0L));return total;}
    private static final Gson GSON=new Gson();
    private final Path path;
    private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"Shatsu listening stats");t.setDaemon(true);return t;});
    private Data data=new Data(0,0,Map.of(),null);
    private boolean ready,closed,dirty;
    private Snapshot prior;
    private long priorAt,lastGeneration=-1,lastSequence=-1;
    private String occurrence="";
    private long resumeDeadline,resumeTicket;
    private Resume pendingResume;
    private long resumeGeneration=-1;
    private String resumeStatus="";
    public ListeningStats(Path path){this.path=path;worker.execute(this::load);worker.scheduleWithFixedDelay(this::save,15,15,TimeUnit.SECONDS);}
    public synchronized Data view(){return data;}
    public synchronized String resumeStatus(){return resumeStatus;}
    private static boolean valid(Track t){return t!=null&&("youtube_music".equals(t.providerId())&&t.id().matches("[A-Za-z0-9_-]{11}")||"local_audio".equals(t.providerId())&&t.id().matches("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))&&t.title().length()<=300&&t.artist().length()<=300&&t.artworkUrl().length()<=2048;}
    private static boolean valid(Resume r){return r!=null&&valid(r.track())&&r.position()>=0&&r.position()<=86400000&&r.track().durationMs()>r.position();}
    private void load(){
        try{
            Data loaded=new Data(0,0,Map.of(),null);
            if(Files.exists(path)){
                byte[] bytes;try(InputStream in=Files.newInputStream(path)){bytes=in.readNBytes(262145);}
                if(bytes.length>262144)throw new IOException("large stats");
                loaded=GSON.fromJson(new String(bytes,java.nio.charset.StandardCharsets.UTF_8),Data.class);
                if(loaded==null||loaded.playedMillis()<0||loaded.plays()<0||loaded.artists()==null||loaded.artists().size()>256||loaded.resume()!=null&&(!valid(loaded.resume())||!loaded.resume().track().providerId().equals("youtube_music"))||loaded.localResume()!=null&&(!valid(loaded.localResume())||!loaded.localResume().track().providerId().equals("local_audio"))||loaded.days().size()>90||loaded.providers().size()>2)throw new IOException("invalid stats");
                for(var e:loaded.artists().entrySet())if(e.getKey().length()>300||e.getValue()==null||e.getValue()<0)throw new IOException("invalid artist");
                for(var e:loaded.days().entrySet()){java.time.LocalDate.parse(e.getKey());if(e.getValue()==null||e.getValue()<0)throw new IOException("invalid day");}
                for(var e:loaded.providers().entrySet())if(!Set.of("youtube_music","local_audio").contains(e.getKey())||e.getValue()==null||e.getValue()<0)throw new IOException("invalid provider");
            }
            synchronized(this){data=new Data(loaded.playedMillis(),loaded.plays(),Map.copyOf(loaded.artists()),loaded.resume(),loaded.days(),loaded.providers(),loaded.localResume());ready=true;}
        }catch(Exception e){org.slf4j.LoggerFactory.getLogger("Shatsu").warn("Invalid listening stats; original preserved");}
    }
    public synchronized void observe(Snapshot s,long now){
        if(!ready||closed)return;
        if(s==null||!valid(s.track())){prior=null;return;}
        if(s.generation()<lastGeneration||s.generation()==lastGeneration&&s.sequence()<=lastSequence)return;
        lastGeneration=s.generation();lastSequence=s.sequence();
        long elapsed=0,plays=data.plays();
        String key=s.generation()+":"+s.occurrence()+":"+s.track().id();
        if(s.status()==Status.PLAYING&&!key.equals(occurrence)){occurrence=key;plays=Math.min(Long.MAX_VALUE-1,plays+1);}
        if(prior!=null&&prior.generation()==s.generation()&&prior.occurrence().equals(s.occurrence())&&prior.track().id().equals(s.track().id())&&prior.status()==Status.PLAYING&&s.status()==Status.PLAYING){
            long wall=Math.max(0,(now-priorAt)/1000000),delta=s.positionMs()-prior.positionMs();
            if(wall<=4000&&delta>0&&delta<=wall+500)elapsed=Math.min(wall,delta);
        }
        prior=s;priorAt=now;
        Map<String,Long> artists=data.artists();
        if(elapsed>0&&s.track().providerId().equals("youtube_music")&&!s.track().artist().isBlank()){
            var map=new HashMap<>(artists);
            if(map.containsKey(s.track().artist())||map.size()<256)map.merge(s.track().artist(),elapsed,ListeningStats::add);
            artists=Map.copyOf(map);
        }
        boolean local=s.track().providerId().equals("local_audio");Resume resume=local?data.localResume():data.resume();
        if(pendingResume==null&&(s.status()==Status.PLAYING||s.status()==Status.PAUSED)&&s.track().durationMs()>0&&s.positionMs()<s.track().durationMs()){
            resume=new Resume(s.track(),s.positionMs());
        }
        if(s.status()==Status.ENDED&&resume!=null&&resume.track().id().equals(s.track().id()))resume=null;
        Map<String,Long> days=data.days(),providers=data.providers();if(elapsed>0){var d=new TreeMap<>(days);d.merge(java.time.LocalDate.now().toString(),elapsed,ListeningStats::add);while(d.size()>90)d.pollFirstEntry();days=Map.copyOf(d);var p=new HashMap<>(providers);p.merge(s.track().providerId(),elapsed,ListeningStats::add);providers=Map.copyOf(p);}
        var next=new Data(add(data.playedMillis(),elapsed),plays,artists,local?data.resume():resume,days,providers,local?resume:data.localResume());
        if(!next.equals(data)){data=next;dirty=true;}
    }
    public synchronized boolean resetTotals(){if(!ready||closed)return false;data=new Data(0,0,Map.of(),data.resume(),Map.of(),Map.of(),data.localResume());prior=null;dirty=true;return true;}
    private static boolean sameTrack(Track a,Track b){return a.providerId().equals(b.providerId())&&a.id().equals(b.id());}
    private static long add(long a,long b){return a>Long.MAX_VALUE-b?Long.MAX_VALUE:a+b;}
    public synchronized void armResume(Resume r,long now){
        if(!valid(r))return;pendingResume=r;resumeDeadline=now+45_000_000_000L;resumeGeneration=-1;resumeTicket=0;resumeStatus="Opening saved song";
    }
    public synchronized void armRecovery(Resume r,long generation,long now){if(!valid(r)||generation<=0)return;armResume(r,now);resumeGeneration=generation;resumeStatus="Restoring interrupted position";}
    public synchronized void cancelResume(){pendingResume=null;resumeTicket=0;resumeGeneration=-1;resumeStatus="";}
    public synchronized void tickResume(ProviderSession session,long now){
        if(pendingResume==null)return;
        var view=session.view();var s=view.snapshot();
        if(now>=resumeDeadline){cancelResume();resumeStatus="Resume not confirmed";return;}
        if(s==null||s.track()==null)return;
        if(resumeGeneration!=-1&&(s.generation()!=resumeGeneration||!sameTrack(s.track(),pendingResume.track()))){cancelResume();return;}
        if(!sameTrack(s.track(),pendingResume.track())||s.status()!=Status.PLAYING)return;
        resumeGeneration=s.generation();
        if(resumeTicket!=0){
            if(view.result().ticketId()==resumeTicket&&view.result().outcome()==PlaybackCoordinator.Outcome.PENDING)return;
            boolean ok=view.result().ticketId()==resumeTicket&&view.result().outcome()==PlaybackCoordinator.Outcome.CONFIRMED&&Math.abs(s.positionMs()-pendingResume.position())<4500;
            cancelResume();resumeStatus=ok?"Resumed":"Resume not confirmed";return;
        }
        long target=pendingResume.position();
        if(target<2000||Math.abs(s.positionMs()-target)<1500){cancelResume();resumeStatus="Resumed";return;}
        if(s.track().durationMs()<=target){cancelResume();resumeStatus="Saved position unavailable";return;}
        if(s.capabilities().contains(Capability.SEEK)&&view.result().outcome()!=PlaybackCoordinator.Outcome.PENDING)session.command(Command.seek(target)).ifPresent(t->resumeTicket=t.id());
    }
    private void save(){
        Data copy;synchronized(this){if(!ready||!dirty)return;copy=data;dirty=false;}
        Path tmp=null;
        try{
            Files.createDirectories(path.toAbsolutePath().getParent());tmp=Files.createTempFile(path.toAbsolutePath().getParent(),"listening-", ".tmp");
            Files.writeString(tmp,GSON.toJson(copy));try{Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}
        }catch(Exception e){synchronized(this){dirty=true;}}
        finally{if(tmp!=null)try{Files.deleteIfExists(tmp);}catch(IOException ignored){}}
    }
    @Override public void close(){synchronized(this){if(closed)return;closed=true;worker.execute(this::save);worker.shutdown();}try{worker.awaitTermination(2,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}}
}
