package io.github.katsuraz.shatsu.lyrics;

import com.google.gson.*;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.io.*;

public final class LyricsService implements AutoCloseable {
    public enum State { IDLE, LOADING, SYNCED, PLAIN, INSTRUMENTAL, NOT_FOUND, ERROR }
    public record View(String trackKey,State state,List<LrcLyrics.Line> lines,List<String> plain,String source){
        public View(String trackKey,State state,List<LrcLyrics.Line> lines,List<String> plain){this(trackKey,state,lines,plain,"LRCLIB");}
    }
    private final java.nio.file.Path localDir;private final LyricVariants variants;
    private final io.github.katsuraz.shatsu.settings.LocalState<Pins> pins;
    private final io.github.katsuraz.shatsu.settings.LocalState<Offsets> offsets;
    public record Offsets(Map<String,Integer> entries){public Offsets{entries=Map.copyOf(entries);}static boolean valid(Offsets p){return p!=null&&p.entries().size()<=512&&p.entries().entrySet().stream().allMatch(e->validKey(e.getKey())&&e.getValue()!=null&&Math.abs((long)e.getValue())<=10000);}}
    private static boolean validKey(String k){return k!=null&&(k.matches("youtube_music:[A-Za-z0-9_-]{11}")||k.matches("local_audio:[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"));}
    public record Pin(long id,String title,String artist,long duration){}
    public record Pins(Map<String,Pin> entries){
        public Pins{entries=Map.copyOf(entries);}
        static boolean valid(Pins p){return p!=null&&p.entries().size()<=256&&p.entries().entrySet().stream().allMatch(e->e.getKey().matches("youtube_music:[A-Za-z0-9_-]{11}")&&e.getValue()!=null&&e.getValue().id()>0&&e.getValue().title()!=null&&e.getValue().title().length()<=240&&e.getValue().artist()!=null&&e.getValue().artist().length()<=240&&e.getValue().duration()>0&&e.getValue().duration()<=86400000);}
    }
    public LyricsService(){this(null);}
    public LyricsService(java.nio.file.Path localDir){this.localDir=localDir==null?null:localDir.toAbsolutePath();variants=new LyricVariants(this.localDir);pins=this.localDir==null?null:new io.github.katsuraz.shatsu.settings.LocalState<>(this.localDir.resolveSibling("lyric-versions.json"),Pins.class,Pins::valid,512*1024);offsets=this.localDir==null?null:new io.github.katsuraz.shatsu.settings.LocalState<>(this.localDir.resolveSibling("lyric-offsets.json"),Offsets.class,Offsets::valid,128*1024);}
    public record Version(long id,String title,String artist,String album,long duration,View lyrics){}
    public record Versions(String trackKey,boolean loading,List<Version> entries,String message){}
    private volatile Versions versions=new Versions("",false,List.of(),"");
    private final ExecutorService versionWorker=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Shatsu lyric versions");t.setDaemon(true);return t;});
    private Future<?> versionTask;private long versionToken;
    public Versions versions(){return versions;}
    public synchronized void findVersions(Track t){
        if(closed||t==null||t.title().isBlank()||!t.providerId().equals("youtube_music"))return;
        long token=++versionToken;if(versionTask!=null)versionTask.cancel(true);
        String id=key(t);versions=new Versions(id,true,List.of(),"Searching versions…");
        versionTask=versionWorker.submit(()->{
            List<Version> result=List.of();String message="";
            try{result=parseVersions(t,request("/api/search?q="+enc(cleanTitle(t.title())+" "+cleanArtist(t.artist()))));message=result.isEmpty()?"No alternatives found":"Select the correct recording";}
            catch(Exception e){message="Version search unavailable";}
            synchronized(this){if(!closed&&token==versionToken)versions=new Versions(id,false,result,message);}
        });
    }
    public synchronized boolean chooseVersion(String trackKey,long id){
        if(closed||!requested.equals(trackKey)||!versions.trackKey().equals(trackKey))return false;
        for(var v:versions.entries())if(v.id()==id){
            generation++;if(pending!=null)pending.cancel(true);view=new View(trackKey,v.lyrics().state(),v.lyrics().lines(),v.lyrics().plain(),"Selected LRCLIB");remember(trackKey,new Pin(v.id(),v.title(),v.artist(),v.duration()));rememberCache(trackKey,view);errors=0;return true;
        }
        return false;
    }
    private void remember(String key,Pin pin){
        if(pins==null||!pins.ready())return;
        var old=pins.value();var entries=new LinkedHashMap<String,Pin>(old==null?Map.of():old.entries());
        entries.remove(key);if(pin!=null){while(entries.size()>=256)entries.remove(entries.keySet().iterator().next());entries.put(key,pin);}
        pins.put(new Pins(entries));
    }
    public synchronized void autoMatch(){remember(view.trackKey(),null);retry();}
    private View pinned(Track t)throws Exception{
        if(pins==null||pins.value()==null)return null;
        Pin pin=pins.value().entries().get(key(t));if(pin==null)return null;
        JsonElement result=request("/api/get/"+pin.id());
        if(result==null||!result.isJsonObject())return null;
        JsonObject o=result.getAsJsonObject();
        if(o.get("id").getAsLong()!=pin.id()||!norm(cleanTitle(str(o,"trackName"))).equals(norm(cleanTitle(pin.title())))||!artistMatches(str(o,"artistName"),pin.artist()))return null;
        View v=match(new Track(t.providerId(),t.id(),pin.title(),pin.artist(),pin.duration()),o);
        return v==null?null:new View(key(t),v.state(),v.lines(),v.plain(),"Selected LRCLIB");
    }
    static List<Version> parseVersions(Track t,JsonElement value){
        if(value==null||!value.isJsonArray())return List.of();
        var list=new ArrayList<Version>();var seen=new HashSet<Long>();
        for(var element:value.getAsJsonArray()){
            if(list.size()>=20)break;
            try{
                var o=element.getAsJsonObject();long id=o.get("id").getAsLong();double raw=o.get("duration").getAsDouble()*1000;
                String title=str(o,"trackName"),artist=str(o,"artistName");
                if(id<=0||!Double.isFinite(raw)||raw<=0||raw>86400000||title.isBlank()||artist.isBlank()||!norm(cleanTitle(title)).equals(norm(cleanTitle(t.title())))||!seen.add(id))continue;
                long duration=Math.round(raw);
                var candidate=new Track(t.providerId(),t.id(),title,artist,duration);
                View result=match(candidate,o);
                if(result!=null&&result.state()!=State.INSTRUMENTAL)list.add(new Version(id,shortText(title),shortText(artist),shortText(str(o,"albumName")),duration,result));
            }catch(RuntimeException ignored){}
        }
        list.sort(Comparator.comparingInt((Version v)->artistMatches(v.artist(),t.artist())?0:1).thenComparingLong(v->Math.abs(v.duration()-t.durationMs())));
        return List.copyOf(list);
    }
    private static String shortText(String s){return s.substring(0,Math.min(240,s.length()));}
    private final ExecutorService worker=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Shatsu lyrics");t.setDaemon(true);return t;});
    private final LinkedHashMap<String,View> cache=new LinkedHashMap<>(32,.75f,true);
    private final Map<String,String> cacheMetadata=new HashMap<>();private final Map<String,Long> cacheExpiry=new HashMap<>();
    private void rememberCache(String id,View v){cache.put(id,v);cacheMetadata.put(id,requestedMetadata);cacheExpiry.put(id,v.state()==State.NOT_FOUND?System.nanoTime()+120_000_000_000L:Long.MAX_VALUE);while(cache.size()>64){String key=cache.keySet().iterator().next();cache.remove(key);cacheMetadata.remove(key);cacheExpiry.remove(key);}}
    private void evict(String id){cache.remove(id);cacheMetadata.remove(id);cacheExpiry.remove(id);}
    private volatile View view=new View("",State.IDLE,List.of(),List.of());
    private Track requestedTrack,lastMetadataTrack;private String lastMetadataValue="";
    private String metadata(Track t){if(t.equals(lastMetadataTrack))return lastMetadataValue;lastMetadataTrack=t;return lastMetadataValue=norm(cleanTitle(t.title()))+"|"+artistKey(t.artist())+"|"+Math.round(t.durationMs()/1000.0);}
    static boolean sameRecording(Track a,Track b){return a!=null&&b!=null&&key(a).equals(key(b))&&norm(cleanTitle(a.title())).equals(norm(cleanTitle(b.title())))&&artistMatches(a.artist(),b.artist())&&a.durationMs()>0&&b.durationMs()>0&&Math.abs(a.durationMs()-b.durationMs())<=1500;}
    private String requested="",requestedMetadata="";private long generation,retryAt;private int errors;private boolean closed;private Future<?> pending;
    public View view(){return view;}
    public View displayView(int mode){return variants.display(view,mode);}
    public String variantFilename(Track t,int mode){return LyricVariants.filename(key(t),mode==1?LyricVariants.Kind.TRANSLATION:mode==2?LyricVariants.Kind.ROMANIZED:LyricVariants.Kind.ORIGINAL);}
    public void reloadVariants(){variants.invalidate();}
    public int offset(int fallback){var p=offsets==null?null:offsets.value();return p==null?fallback:p.entries().getOrDefault(view.trackKey(),fallback);}
    public synchronized boolean adjustOffset(Track t,int fallback,int delta){if(t==null||!key(t).equals(view.trackKey()))return false;return setOffset(t,Math.max(-10000,Math.min(10000,offset(fallback)+delta)));}
    public synchronized boolean setOffset(Track t,Integer value){String k=key(t);if(!validKey(k)||offsets==null||!offsets.ready()||value!=null&&Math.abs((long)value)>10000)return false;var p=offsets.value();var rows=new LinkedHashMap<String,Integer>(p==null?Map.of():p.entries());rows.remove(k);if(value!=null){while(rows.size()>=512)rows.remove(rows.keySet().iterator().next());rows.put(k,value);}return offsets.put(new Offsets(rows));}
    public java.nio.file.Path overridePath(Track t){String k=key(t);if(localDir==null||!validKey(k))return null;return localDir.resolve(t.providerId().equals("local_audio")?"local-"+t.id()+".lrc":t.id()+".lrc");}
    public CompletableFuture<Boolean> saveCustom(Track t,String text){var path=overridePath(t);if(path==null||text==null||text.getBytes(StandardCharsets.UTF_8).length>256000||LrcLyrics.parse(text).stream().noneMatch(l->!l.text().isBlank()))return CompletableFuture.completedFuture(false);return CompletableFuture.supplyAsync(()->{java.nio.file.Path tmp=null;try{java.nio.file.Files.createDirectories(localDir);tmp=java.nio.file.Files.createTempFile(localDir,"lyrics-",".tmp");java.nio.file.Files.writeString(tmp,text,StandardCharsets.UTF_8);try{java.nio.file.Files.move(tmp,path,java.nio.file.StandardCopyOption.ATOMIC_MOVE,java.nio.file.StandardCopyOption.REPLACE_EXISTING);}catch(java.nio.file.AtomicMoveNotSupportedException e){java.nio.file.Files.move(tmp,path,java.nio.file.StandardCopyOption.REPLACE_EXISTING);}synchronized(this){evict(key(t));if(requested.equals(key(t)))retry();}return true;}catch(IOException e){return false;}finally{if(tmp!=null)try{java.nio.file.Files.deleteIfExists(tmp);}catch(IOException ignored){}}},versionWorker);}

    public static String key(Track t){return t==null?"":t.providerId()+":"+t.id();}
    public synchronized void observe(Snapshot s){
        if(closed||pins!=null&&!pins.loaded())return;variants.observe(view);
        Track t=s==null||s.track()==null||!Set.of("youtube_music","local_audio").contains(s.track().providerId())?null:s.track();String id=key(t);
        if(id.isEmpty()){if(!requested.isEmpty()||!view.trackKey().isEmpty()){requested="";requestedTrack=null;generation++;if(pending!=null)pending.cancel(true);view=new View("",State.IDLE,List.of(),List.of());}return;}
        if(s.status()!=Status.PLAYING&&s.status()!=Status.PAUSED&&s.status()!=Status.BUFFERING||t.title().isBlank()||t.artist().isBlank()||t.durationMs()<=0)return;
        boolean same=sameRecording(requestedTrack,t);String metadata=same?requestedMetadata:metadata(t);
        if(id.equals(requested)&&metadata.equals(requestedMetadata)){
            if(view.state()==State.NOT_FOUND){if(System.nanoTime()<cacheExpiry.getOrDefault(id,Long.MAX_VALUE))return;evict(id);}else if(view.state()!=State.ERROR||System.nanoTime()<retryAt||errors>=5)return;
        }else{errors=0;if(id.equals(requested))evict(id);}
        View retained=same&&id.equals(view.trackKey())&&(view.state()==State.SYNCED||view.state()==State.PLAIN)?view:null;
        requested=id;requestedMetadata=metadata;if(!same)requestedTrack=t;long token=++generation;
        if(pending!=null)pending.cancel(true);
        View cached=cache.get(id);if(cached!=null&&metadata.equals(cacheMetadata.get(id))&&System.nanoTime()<cacheExpiry.getOrDefault(id,0L)){view=cached;return;}if(cached!=null)evict(id);
        if(retained==null)view=new View(id,State.LOADING,List.of(),List.of());
        pending=worker.submit(()->{
            View result;
            try{result=local(t);if(t.providerId().equals("local_audio")){if(result==null)result=new View(id,State.NOT_FOUND,List.of(),List.of(),"Local LRC");}else{if(result==null)result=pinned(t);if(result==null)result=fetch(t);}}catch(Exception e){result=new View(id,State.ERROR,List.of(),List.of());}
            synchronized(this){
                if(closed||token!=generation)return;
                if(result.state()==State.ERROR){errors++;retryAt=System.nanoTime()+Math.min(120,10L*(1L<<Math.min(4,errors-1)))*1_000_000_000L;if(retained!=null&&!result.source().equals("Invalid local LRC")){view=new View(id,retained.state(),retained.lines(),retained.plain(),"Cached lyrics • refresh unavailable");return;}}else errors=0;
                if(result.state()!=State.ERROR)rememberCache(id,result);
                view=result;
            }
        });
    }
    public synchronized void retry(){variants.invalidate();requested="";errors=0;retryAt=0;generation++;if(pending!=null)pending.cancel(true);evict(view.trackKey());}
    private View local(Track t)throws IOException{
        if(localDir==null)return null;
        java.nio.file.Path path=overridePath(t);if(t.providerId().equals("local_audio")&&(path==null||!java.nio.file.Files.isRegularFile(path,java.nio.file.LinkOption.NOFOLLOW_LINKS)))path=io.github.katsuraz.shatsu.providers.local.LocalAudio.lyricFile(localDir.resolveSibling("music"),t.id());
        if(path==null)return null;
        if(!java.nio.file.Files.isRegularFile(path,java.nio.file.LinkOption.NOFOLLOW_LINKS))return null;
        byte[] bytes;
        try(InputStream in=java.nio.file.Files.newInputStream(path,java.nio.file.LinkOption.NOFOLLOW_LINKS)){bytes=in.readNBytes(256001);}
        if(bytes.length>256000)return new View(key(t),State.ERROR,List.of(),List.of(),"Invalid local LRC");
        String content=new String(bytes,StandardCharsets.UTF_8);
        if(content.startsWith("\ufeff"))content=content.substring(1);
        var lines=LrcLyrics.parse(content);
        if(lines.stream().anyMatch(x->!x.text().isBlank()))return new View(key(t),State.SYNCED,lines,List.of(),"Local LRC");
        return new View(key(t),State.ERROR,List.of(),List.of(),"Invalid local LRC");
    }
    public String localFilename(Track t){var p=overridePath(t);return p==null?"":p.getFileName().toString();}
    private static String enc(String s){return URLEncoder.encode(s,StandardCharsets.UTF_8);}
    private static String norm(String s){return java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFKC).strip().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");}
    private static View empty(Track t,State s){return new View(key(t),s,List.of(),List.of());}
    static String cleanTitle(String s){String previous;do{previous=s;s=s.replaceAll("(?i)\\s*[\\[(](?:official (?:music )?video|official audio|lyrics?|lyric video|visualizer|official lyric video|official visualizer|audio only)[\\])]\\s*$","").strip();}while(!s.equals(previous));return s;}
    static String cleanArtist(String s){return s.replaceAll("(?i)\\s*-\\s*topic$","").strip();}
    static String artistKey(String artist){
        String normalized=norm(cleanArtist(artist));
        // Only equivalent explicit collaborator delimiters; never drop a credited vocalist.
        return normalized.replaceAll("\\s+(?:feat\\.?|ft\\.?|featuring|and|&)\\s+"," & ").replaceAll("\\s*,\\s*"," & ");
    }
    static boolean artistMatches(String a,String b){String x=artistKey(a),y=artistKey(b);if(x.equals(y))return true;var left=new ArrayList<>(Arrays.asList(x.split(" & ")));var right=new ArrayList<>(Arrays.asList(y.split(" & ")));if(left.size()<2||right.size()!=left.size())return false;Collections.sort(left);Collections.sort(right);return left.equals(right); }
    private static View fetch(Track t)throws Exception{
        String title=cleanTitle(t.title()),artist=cleanArtist(t.artist());
        if(title.isBlank()||artist.isBlank())return empty(t,State.NOT_FOUND);
        String query="track_name="+enc(title)+"&artist_name="+enc(artist);
        JsonElement exact=request("/api/get?"+query+"&duration="+Math.round(t.durationMs()/1000.0));
        View exactMatch=null;
        if(exact!=null&&exact.isJsonObject()){
            try{exactMatch=match(t,exact.getAsJsonObject());}catch(RuntimeException ignored){}if(exactMatch!=null&&rank(exactMatch)>=3)return exactMatch;
        }
        if(Thread.currentThread().isInterrupted())throw new InterruptedException();
        JsonElement search;
        try{search=request("/api/search?"+query);}catch(Exception e){if(exactMatch!=null)return exactMatch;throw e;}
        Candidate best=exactMatch==null?null:new Candidate(exactMatch,Math.abs(exact.getAsJsonObject().get("duration").getAsDouble()*1000-t.durationMs()));
        best=bestCandidate(t,search,best);
        if(best==null&&!Thread.currentThread().isInterrupted())best=bestCandidate(t,request("/api/search?q="+enc(title+" "+artist)),null);
        return best==null?empty(t,State.NOT_FOUND):best.view();
    }
    private record Candidate(View view,double distance){}
    private static Candidate bestCandidate(Track t,JsonElement search,Candidate best){
        if(search==null||!search.isJsonArray())return best;
        int limit=0;
        for(JsonElement candidate:search.getAsJsonArray()){
            if(++limit>30||Thread.currentThread().isInterrupted())break;
            try{
                JsonObject o=candidate.getAsJsonObject();View result=match(t,o);if(result==null)continue;
                double delta=Math.abs(o.get("duration").getAsDouble()*1000-t.durationMs());
                if(best==null||rank(result)>rank(best.view())||rank(result)==rank(best.view())&&delta<best.distance())best=new Candidate(result,delta);
            }catch(RuntimeException ignored){}
        }
        return best;
    }
    private static int rank(View v){return v.state()==State.SYNCED?(LrcLyrics.hasWordSync(v.lines())?3:2):v.state()==State.PLAIN?1:0;}
    private static View match(Track t,JsonObject o){
        double duration=o.has("duration")&&!o.get("duration").isJsonNull()?o.get("duration").getAsDouble()*1000:Double.NaN;if(!Double.isFinite(duration)||duration<=0||duration>86400000)return null;
        if(!norm(cleanTitle(str(o,"trackName"))).equals(norm(cleanTitle(t.title())))||
           !artistMatches(str(o,"artistName"),t.artist())||
           Math.abs(duration-t.durationMs())>2500)return null;
        if(o.has("instrumental")&&o.get("instrumental").getAsBoolean())return empty(t,State.INSTRUMENTAL);
        var lines=List.<LrcLyrics.Line>of();
        if(o.has("hasWordSync")&&o.get("hasWordSync").getAsBoolean())
            lines=Lyricsfile.parse(str(o,"lyricsfile"),str(o,"trackName"),str(o,"artistName"),t.durationMs());
        if(lines.isEmpty())lines=LrcLyrics.parse(str(o,"syncedLyrics"));
        if(!lines.isEmpty())return new View(key(t),State.SYNCED,lines,List.of());
        String plain=str(o,"plainLyrics");
        if(!plain.isBlank())return new View(key(t),State.PLAIN,List.of(),plain.lines().limit(1000).map(x->x.substring(0,Math.min(600,x.length()))).toList());
        return null;
    }
    private static JsonElement request(String path)throws Exception{
        HttpURLConnection connection=(HttpURLConnection)URI.create("https://lrclib.net"+path).toURL().openConnection();
        connection.setInstanceFollowRedirects(false);connection.setConnectTimeout(4000);connection.setReadTimeout(5000);
        connection.setRequestProperty("User-Agent","ShatsuMusic/0.1.0-beta.1 (Minecraft lyrics client)");
        try{
            int status=connection.getResponseCode();
            if(status==404)return null;
            if(status!=200)throw new IOException("lyrics service response");
            byte[] bytes;try(InputStream in=connection.getInputStream()){bytes=in.readNBytes(2000001);}
            if(bytes.length>2000000)throw new IOException("lyrics response too large");
            return JsonParser.parseString(new String(bytes,StandardCharsets.UTF_8));
        }finally{connection.disconnect();}
    }
    private static String str(JsonObject o,String key){return o.has(key)&&!o.get(key).isJsonNull()?o.get(key).getAsString():"";}
    @Override public synchronized void close(){closed=true;variants.close();generation++;if(pending!=null)pending.cancel(true);worker.shutdownNow();versionToken++;if(versionTask!=null)versionTask.cancel(true);versionWorker.shutdownNow();if(pins!=null)pins.close();if(offsets!=null)offsets.close();
}
}
