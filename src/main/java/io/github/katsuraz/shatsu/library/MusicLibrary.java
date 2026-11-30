package io.github.katsuraz.shatsu.library;

import com.google.gson.*;
import io.github.katsuraz.shatsu.artwork.Artwork;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import org.slf4j.LoggerFactory;

/** Local-only, bounded library. All filesystem work runs on a single worker. */
public final class MusicLibrary implements AutoCloseable {
    private static final int MAX_HISTORY=500,MAX_FAVORITES=500,MAX_BYTES=8*1024*1024,MAX_PLAYLISTS=30,MAX_PLAYLIST_TRACKS=200,MAX_TOTAL_PLAYLIST_TRACKS=1500;
    private static final Gson GSON=new GsonBuilder().disableHtmlEscaping().create();
    private static final org.slf4j.Logger LOG=LoggerFactory.getLogger("Shatsu");
    public record Entry(Track track,long playedAt){}
    public record Playlist(String id,String name,List<Track> tracks){public Playlist{tracks=List.copyOf(tracks);}}
    public record View(boolean ready,boolean writeFailed,List<Entry> history,List<Track> favorites,List<Playlist> playlists){
        public View(boolean ready,boolean writeFailed,List<Entry> history,List<Track> favorites){this(ready,writeFailed,history,favorites,List.of());}
    }
    private final Path path;
    private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r->{
        Thread t=new Thread(r,"Shatsu library");t.setDaemon(true);return t;
    });
    private final CompletableFuture<Void> loaded=new CompletableFuture<>();
    private final ArrayDeque<Entry> history=new ArrayDeque<>();
    private final LinkedHashMap<String,Track> favorites=new LinkedHashMap<>();
    private final LinkedHashMap<String,Playlist> playlists=new LinkedHashMap<>();
    private View view=new View(false,false,List.of(),List.of());
    private boolean ready,dirty,closed,writeFailed;
    private ScheduledFuture<?> pending;
    private long lastGeneration=-1,lastSequence=-1;
    private String lastOccurrence="",lastId="";
    public MusicLibrary(Path path){this.path=path.toAbsolutePath();worker.execute(this::load);}
    public CompletionStage<Void> loaded(){return loaded;}
    public synchronized View view(){return view;}
    private static String key(Track t){return t.providerId()+":"+t.id();}
    public synchronized boolean isFavorite(Track t){return t!=null&&favorites.containsKey(key(t));}
    private static String bounded(String s,int max){return s==null?"":s.substring(0,Math.min(max,s.length()));}
    private static Track clean(Track t){
        if(t==null||!"youtube_music".equals(t.providerId())||!t.id().matches("[A-Za-z0-9_-]{11}"))return null;
        String title=bounded(t.title(),300).strip();
        if(title.isEmpty())return null;
        long duration=t.durationMs();if(duration<0||duration>86400000L)duration=-1;
        return new Track(t.providerId(),t.id(),title,bounded(t.artist(),300),duration,Artwork.allowed(t.artworkUrl()));
    }
    private synchronized void publish(){view=new View(ready,writeFailed,List.copyOf(history),List.copyOf(favorites.values()),List.copyOf(playlists.values()));}
    /** The currently observed playing occurrence, never a search click or predicted position. */
    public synchronized void observe(Snapshot s){
        if(!ready||closed||s==null||s.status()!=Status.PLAYING)return;
        Track t=clean(s.track());if(t==null)return;
        if(s.generation()<lastGeneration||s.generation()==lastGeneration&&s.sequence()<=lastSequence)return;
        boolean same=s.generation()==lastGeneration&&s.occurrence().equals(lastOccurrence)&&key(t).equals(lastId);
        lastGeneration=s.generation();lastSequence=s.sequence();lastOccurrence=s.occurrence();lastId=key(t);
        if(same)return;
        history.addFirst(new Entry(t,System.currentTimeMillis()));
        while(history.size()>MAX_HISTORY)history.removeLast();
        changed();
    }
    public synchronized boolean toggleFavorite(Track value){
        if(!ready||closed)return false;
        Track t=clean(value);if(t==null)return false;
        if(favorites.remove(key(t))==null){
            if(favorites.size()>=MAX_FAVORITES)return false;
            favorites.put(key(t),t);
        }
        changed();return true;
    }
    private static String playlistName(String name){
        if(name==null)return "";String s=name.strip();
        return s.isEmpty()||s.length()>48||s.codePoints().anyMatch(Character::isISOControl)?"":s;
    }
    public synchronized Optional<Playlist> playlist(String id){return Optional.ofNullable(playlists.get(id));}
    public synchronized Optional<String> createPlaylist(String value){
        String name=playlistName(value);
        if(!ready||closed||name.isEmpty()||playlists.size()>=MAX_PLAYLISTS||playlists.values().stream().anyMatch(p->p.name().equalsIgnoreCase(name)))return Optional.empty();
        String id=UUID.randomUUID().toString();playlists.put(id,new Playlist(id,name,List.of()));changed();return Optional.of(id);
    }
    public record BulkAdd(int added,int skipped){}
    public synchronized BulkAdd addAlbumToPlaylist(String id,List<Track> values){
        Playlist p=playlists.get(id);if(!ready||closed||p==null)return new BulkAdd(0,values.size());
        var tracks=new ArrayList<>(p.tracks());var keys=new java.util.HashSet<String>();for(Track t:tracks)keys.add(key(t));
        int room=Math.min(MAX_PLAYLIST_TRACKS-tracks.size(),MAX_TOTAL_PLAYLIST_TRACKS-playlists.values().stream().mapToInt(x->x.tracks().size()).sum()),added=0;
        for(Track value:values){if(added>=room)break;Track t=clean(value);if(t!=null&&keys.add(key(t))){tracks.add(t);added++;}}
        if(added>0){playlists.put(id,new Playlist(id,p.name(),tracks));changed();}return new BulkAdd(added,values.size()-added);
    }
    public synchronized boolean addToPlaylist(String id,Track value){
        Playlist p=playlists.get(id);Track t=clean(value);
        if(!ready||closed||p==null||t==null||p.tracks().size()>=MAX_PLAYLIST_TRACKS||
            playlists.values().stream().mapToInt(x->x.tracks().size()).sum()>=MAX_TOTAL_PLAYLIST_TRACKS||
            p.tracks().stream().anyMatch(x->key(x).equals(key(t))))return false;
        var tracks=new ArrayList<>(p.tracks());tracks.add(t);playlists.put(id,new Playlist(id,p.name(),tracks));changed();return true;
    }
    /** Compare-and-move: refuse a stale drag after any concurrent playlist edit. */
    public synchronized boolean moveTrack(String id,List<Track> expected,int from,int to){
        Playlist p=playlists.get(id);if(!ready||closed||p==null||!p.tracks().equals(expected)||from<0||to<0||from>=expected.size()||to>=expected.size()||from==to)return false;
        var rows=new ArrayList<>(p.tracks());rows.add(to,rows.remove(from));playlists.put(id,new Playlist(id,p.name(),rows));changed();return true;
    }
    public synchronized boolean removeFromPlaylist(String id,Track t){
        Playlist p=playlists.get(id);if(!ready||closed||p==null||t==null)return false;
        var tracks=new ArrayList<>(p.tracks());if(!tracks.removeIf(x->key(x).equals(key(t))))return false;
        playlists.put(id,new Playlist(id,p.name(),tracks));changed();return true;
    }
    public synchronized boolean renamePlaylist(String id,String value){String name=playlistName(value);Playlist p=playlists.get(id);if(!ready||closed||p==null||name.isEmpty()||playlists.values().stream().anyMatch(other->!other.id().equals(id)&&other.name().equalsIgnoreCase(name)))return false;playlists.put(id,new Playlist(id,name,p.tracks()));changed();return true;}
    public synchronized boolean deletePlaylist(String id){
        if(!ready||closed||playlists.remove(id)==null)return false;changed();return true;
    }
    private void changed(){
        dirty=true;publish();
        if(pending==null)pending=worker.schedule(this::save,350,TimeUnit.MILLISECONDS);
    }
    private static Track readTrack(JsonElement value){
        if(value==null||!value.isJsonObject())return null;
        try{return clean(GSON.fromJson(value,Track.class));}catch(RuntimeException e){return null;}
    }
    private record Data(List<Entry> history,LinkedHashMap<String,Track> favorites,LinkedHashMap<String,Playlist> playlists){}
    private static Data read(Path source)throws IOException{
        List<Entry> h=new ArrayList<>();LinkedHashMap<String,Track> f=new LinkedHashMap<>();LinkedHashMap<String,Playlist> p=new LinkedHashMap<>();
                byte[] bytes;try(InputStream in=Files.newInputStream(source)){bytes=in.readNBytes(MAX_BYTES+1);}
                if(bytes.length>MAX_BYTES)throw new IOException("library too large");
                JsonObject data=JsonParser.parseString(new String(bytes,StandardCharsets.UTF_8)).getAsJsonObject();
                if(data.get("version").getAsInt()!=1)throw new IOException("unsupported library version");
                JsonArray hs=data.getAsJsonArray("history"),fs=data.getAsJsonArray("favorites");
                if(hs.size()>MAX_HISTORY||fs.size()>MAX_FAVORITES)throw new IOException("library limits exceeded");
                for(JsonElement value:hs){
                    JsonObject e=value.getAsJsonObject();Track t=readTrack(e.get("track"));
                    long at=e.get("playedAt").getAsLong();
                    if(t==null||at<0)throw new IOException("invalid history");
                    h.add(new Entry(t,at));
                }
                for(JsonElement value:fs){Track t=readTrack(value);if(t==null||f.putIfAbsent(key(t),t)!=null)throw new IOException("invalid favorites");}
                if(data.has("playlists")){
                    JsonArray ps=data.getAsJsonArray("playlists");if(ps.size()>MAX_PLAYLISTS)throw new IOException("playlist limit");
                    int total=0;Set<String> names=new HashSet<>();
                    for(JsonElement value:ps){
                        JsonObject row=value.getAsJsonObject();String id=row.get("id").getAsString(),name=playlistName(row.get("name").getAsString());
                        if(!UUID.fromString(id).toString().equals(id)||name.isEmpty()||!names.add(name.toLowerCase(Locale.ROOT)))throw new IOException("invalid playlist");
                        JsonArray raw=row.getAsJsonArray("tracks");if(raw.size()>MAX_PLAYLIST_TRACKS||(total+=raw.size())>MAX_TOTAL_PLAYLIST_TRACKS)throw new IOException("playlist track limit");
                        List<Track> tracks=new ArrayList<>();Set<String> keys=new HashSet<>();
                        for(JsonElement item:raw){Track t=readTrack(item);if(t==null||!keys.add(key(t)))throw new IOException("invalid playlist track");tracks.add(t);}
                        if(p.putIfAbsent(id,new Playlist(id,name,tracks))!=null)throw new IOException("duplicate playlist");
                    }
                }

        return new Data(h,f,p);
    }
    private void load(){
        try{
            Data data=Files.exists(path)?read(path):new Data(List.of(),new LinkedHashMap<>(),new LinkedHashMap<>());
            synchronized(this){history.addAll(data.history());favorites.putAll(data.favorites());playlists.putAll(data.playlists());ready=true;publish();}
            loaded.complete(null);
        }catch(Exception e){
            synchronized(this){ready=false;writeFailed=true;publish();}
            LOG.warn("Shatsu library could not load; original file preserved ({})",e.getClass().getSimpleName());
            loaded.completeExceptionally(e);
        }
    }
    private static void write(Path target,View copy)throws IOException{
        JsonObject data=new JsonObject();data.addProperty("version",1);
        data.add("history",GSON.toJsonTree(copy.history()));data.add("favorites",GSON.toJsonTree(copy.favorites()));data.add("playlists",GSON.toJsonTree(copy.playlists()));
        byte[] bytes=GSON.toJson(data).getBytes(StandardCharsets.UTF_8);
        if(bytes.length>MAX_BYTES)throw new IOException("library too large");
        Files.createDirectories(target.getParent());Path tmp=Files.createTempFile(target.getParent(),"shatsu-library-", ".tmp");
        try{
            Files.write(tmp,bytes);
            try{Files.move(tmp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(tmp,target,StandardCopyOption.REPLACE_EXISTING);}
        }finally{Files.deleteIfExists(tmp);}
    }
    private void save(){
        View copy;
        synchronized(this){pending=null;if(!ready||!dirty)return;copy=view;dirty=false;}
        try{write(path,copy);synchronized(this){writeFailed=false;publish();}}
        catch(Exception e){synchronized(this){writeFailed=true;dirty=true;publish();}LOG.warn("Shatsu library save failed ({})",e.getClass().getSimpleName());}
    }
    private volatile String transferStatus="";
    private boolean transferring;
    public String transferStatus(){return transferStatus;}
    /** Share one playlist without history, account state, favorites, or other playlists. */
    public synchronized void exportPlaylist(String id){
        Playlist playlist=playlists.get(id);if(!ready||closed||transferring||playlist==null)return;
        transferring=true;transferStatus="Exporting playlist...";
        worker.execute(()->{try{write(path.resolveSibling("playlist-export.json"),new View(true,false,List.of(),List.of(),List.of(playlist)));transferStatus="Exported playlist-export.json";}catch(Exception e){transferStatus="Playlist export failed";}finally{synchronized(this){transferring=false;}}});
    }
    /** Import as a new playlist, preserving local data and rejecting invalid files before mutation. */
    public synchronized void importPlaylist(){
        if(!ready||closed||transferring)return;transferring=true;transferStatus="Importing playlist...";
        worker.execute(()->{try{
            Data data=read(path.resolveSibling("playlist-import.json"));
            if(data.playlists().size()!=1||!data.history().isEmpty()||!data.favorites().isEmpty())throw new IOException("Expected one shared playlist");
            Playlist source=data.playlists().values().iterator().next();
            synchronized(this){if(closed)return;int total=playlists.values().stream().mapToInt(p->p.tracks().size()).sum();
                if(playlists.size()>=MAX_PLAYLISTS||total+source.tracks().size()>MAX_TOTAL_PLAYLIST_TRACKS){transferStatus="Playlist limit reached";return;}
                String name=source.name();int suffix=2;
                while(nameExists(name)){String tail=" ("+suffix++ +")";name=bounded(source.name(),48-tail.length())+tail;}
                String id=UUID.randomUUID().toString();playlists.put(id,new Playlist(id,name,source.tracks()));changed();transferStatus="Imported "+name;
            }
        }catch(Exception e){transferStatus="Import failed: check playlist-import.json";}finally{synchronized(this){transferring=false;}}});
    }
    private boolean nameExists(String name){return playlists.values().stream().anyMatch(p->p.name().equalsIgnoreCase(name));}
    public synchronized void exportLibrary(){
        if(!ready||closed||transferring)return;transferring=true;transferStatus="Exporting…";View copy=view;
        worker.execute(()->{
            try{write(path.resolveSibling("library-export.json"),copy);transferStatus="Exported library-export.json";}
            catch(Exception e){transferStatus="Export failed";}
            finally{synchronized(this){transferring=false;}}
        });
    }
    /** Explicit merge: keep existing entries and reject malformed imports before mutation. */
    public synchronized void importLibrary(){
        if(!ready||closed||transferring)return;transferring=true;transferStatus="Importing…";
        worker.execute(()->{
            try{
                Data data=read(path.resolveSibling("library-import.json"));
                synchronized(this){
                    if(closed)return;
                    Set<Entry> unique=new HashSet<>(history);
                    for(Entry e:data.history())if(unique.add(e))history.addLast(e);
                    List<Entry> sorted=new ArrayList<>(history);sorted.sort(Comparator.comparingLong(Entry::playedAt).reversed());
                    history.clear();history.addAll(sorted.subList(0,Math.min(MAX_HISTORY,sorted.size())));
                    for(var e:data.favorites().entrySet())if(favorites.size()<MAX_FAVORITES)favorites.putIfAbsent(e.getKey(),e.getValue());
                    Set<String> names=new HashSet<>();for(Playlist p:playlists.values())names.add(p.name().toLowerCase(Locale.ROOT));
                    int total=playlists.values().stream().mapToInt(p->p.tracks().size()).sum();
                    for(Playlist p:data.playlists().values()){
                        if(playlists.size()>=MAX_PLAYLISTS||total+p.tracks().size()>MAX_TOTAL_PLAYLIST_TRACKS||playlists.containsKey(p.id())||!names.add(p.name().toLowerCase(Locale.ROOT)))continue;
                        playlists.put(p.id(),p);total+=p.tracks().size();
                    }
                    changed();transferStatus="Merged library (existing kept)";
                }
            }catch(Exception e){transferStatus="Import failed • check library-import.json";}
            finally{synchronized(this){transferring=false;}}
        });
    }
    @Override public void close(){
        synchronized(this){
            if(closed)return;closed=true;
            if(pending!=null){pending.cancel(false);pending=null;}
            worker.execute(this::save);worker.shutdown();
        }
        try{if(!worker.awaitTermination(3,TimeUnit.SECONDS))LOG.warn("Shatsu library flush not yet complete");}
        catch(InterruptedException e){Thread.currentThread().interrupt();}
    }
}
