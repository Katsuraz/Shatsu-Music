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
    public synchronized boolean addToPlaylist(String id,Track value){
        Playlist p=playlists.get(id);Track t=clean(value);
        if(!ready||closed||p==null||t==null||p.tracks().size()>=MAX_PLAYLIST_TRACKS||
            playlists.values().stream().mapToInt(x->x.tracks().size()).sum()>=MAX_TOTAL_PLAYLIST_TRACKS||
            p.tracks().stream().anyMatch(x->key(x).equals(key(t))))return false;
        var tracks=new ArrayList<>(p.tracks());tracks.add(t);playlists.put(id,new Playlist(id,p.name(),tracks));changed();return true;
    }
    public synchronized boolean removeFromPlaylist(String id,Track t){
        Playlist p=playlists.get(id);if(!ready||closed||p==null||t==null)return false;
        var tracks=new ArrayList<>(p.tracks());if(!tracks.removeIf(x->key(x).equals(key(t))))return false;
        playlists.put(id,new Playlist(id,p.name(),tracks));changed();return true;
    }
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
    private void load(){
        try{
            List<Entry> h=new ArrayList<>();LinkedHashMap<String,Track> f=new LinkedHashMap<>();LinkedHashMap<String,Playlist> p=new LinkedHashMap<>();
            if(Files.exists(path)){
                byte[] bytes;try(InputStream in=Files.newInputStream(path)){bytes=in.readNBytes(MAX_BYTES+1);}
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
            }
            synchronized(this){history.addAll(h);favorites.putAll(f);playlists.putAll(p);ready=true;publish();}
            loaded.complete(null);
        }catch(Exception e){
            synchronized(this){ready=false;writeFailed=true;publish();}
            LOG.warn("Shatsu library could not load; original file preserved ({})",e.getClass().getSimpleName());
            loaded.completeExceptionally(e);
        }
    }
    private void save(){
        View copy;
        synchronized(this){pending=null;if(!ready||!dirty)return;copy=view;dirty=false;}
        Path tmp=null;
        try{
            JsonObject data=new JsonObject();data.addProperty("version",1);
            data.add("history",GSON.toJsonTree(copy.history()));data.add("favorites",GSON.toJsonTree(copy.favorites()));data.add("playlists",GSON.toJsonTree(copy.playlists()));
            byte[] bytes=GSON.toJson(data).getBytes(StandardCharsets.UTF_8);
            if(bytes.length>MAX_BYTES)throw new IOException("library too large");
            Files.createDirectories(path.getParent());
            tmp=Files.createTempFile(path.getParent(),"shatsu-library-", ".tmp");
            Files.write(tmp,bytes);
            try{Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}
            synchronized(this){writeFailed=false;publish();}
        }catch(Exception e){
            synchronized(this){writeFailed=true;dirty=true;publish();}
            LOG.warn("Shatsu library save failed ({})",e.getClass().getSimpleName());
        }finally{if(tmp!=null)try{Files.deleteIfExists(tmp);}catch(IOException ignored){}}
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
