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
    public record View(String trackKey,State state,List<LrcLyrics.Line> lines,List<String> plain){}
    private final ExecutorService worker=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Shatsu lyrics");t.setDaemon(true);return t;});
    private final LinkedHashMap<String,View> cache=new LinkedHashMap<>(32,.75f,true);
    private volatile View view=new View("",State.IDLE,List.of(),List.of());
    private String requested="",requestedMetadata="";private long generation,retryAt;private int errors;private boolean closed;private Future<?> pending;
    public View view(){return view;}
    public static String key(Track t){return t==null?"":t.providerId()+":"+t.id();}
    public synchronized void observe(Snapshot s){
        if(closed)return;
        Track t=s==null?null:s.track();String id=key(t);
        if(id.isEmpty()){if(!requested.isEmpty()){requested="";generation++;if(pending!=null)pending.cancel(true);view=new View("",State.IDLE,List.of(),List.of());}return;}
        if(s.status()!=Status.PLAYING&&s.status()!=Status.PAUSED||t.title().isBlank()||t.artist().isBlank()||t.durationMs()<=0)return;
        String metadata=norm(cleanTitle(t.title()))+"|"+artistKey(t.artist())+"|"+Math.round(t.durationMs()/1000.0);
        if(id.equals(requested)&&metadata.equals(requestedMetadata)){
            if(view.state()!=State.ERROR||System.nanoTime()<retryAt||errors>=3)return;
        }else{errors=0;if(id.equals(requested))cache.remove(id);}
        requested=id;requestedMetadata=metadata;long token=++generation;
        if(pending!=null)pending.cancel(true);
        View cached=cache.get(id);if(cached!=null){view=cached;return;}
        view=new View(id,State.LOADING,List.of(),List.of());
        pending=worker.submit(()->{
            View result;
            try{result=fetch(t);}catch(Exception e){result=new View(id,State.ERROR,List.of(),List.of());}
            synchronized(this){
                if(closed||token!=generation)return;
                if(result.state()==State.ERROR){errors++;retryAt=System.nanoTime()+errors*15_000_000_000L;}else errors=0;
                if(result.state()!=State.ERROR){cache.put(id,result);while(cache.size()>64)cache.remove(cache.keySet().iterator().next());}
                view=result;
            }
        });
    }
    public synchronized void retry(){requested="";errors=0;retryAt=0;generation++;if(pending!=null)pending.cancel(true);cache.remove(view.trackKey());}
    private static String enc(String s){return URLEncoder.encode(s,StandardCharsets.UTF_8);}
    private static String norm(String s){return java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFKC).strip().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");}
    private static View empty(Track t,State s){return new View(key(t),s,List.of(),List.of());}
    static String cleanTitle(String s){return s.replaceAll("(?i)\\s*[\\[(](?:official (?:music )?video|official audio|lyrics?|lyric video|visualizer)[\\])]\\s*$","").strip();}
    static String cleanArtist(String s){return s.replaceAll("(?i)\\s*-\\s*topic$","").strip();}
    static String artistKey(String artist){
        String normalized=norm(cleanArtist(artist));
        // Only equivalent explicit collaborator delimiters; never drop a credited vocalist.
        return normalized.replaceAll("\\s+(?:feat\\.?|ft\\.?|featuring|and|&)\\s+"," & ").replaceAll("\\s*,\\s*"," & ");
    }
    static boolean artistMatches(String a,String b){return artistKey(a).equals(artistKey(b));}
    private static View fetch(Track t)throws Exception{
        String title=cleanTitle(t.title()),artist=cleanArtist(t.artist());
        if(title.isBlank()||artist.isBlank())return empty(t,State.NOT_FOUND);
        String query="track_name="+enc(title)+"&artist_name="+enc(artist);
        JsonElement exact=request("/api/get?"+query+"&duration="+Math.round(t.durationMs()/1000.0));
        View exactMatch=null;
        if(exact!=null&&exact.isJsonObject()){
            exactMatch=match(t,exact.getAsJsonObject());if(exactMatch!=null&&rank(exactMatch)>=3)return exactMatch;
        }
        if(Thread.currentThread().isInterrupted())throw new InterruptedException();
        JsonElement search;
        try{search=request("/api/search?"+query);}catch(Exception e){if(exactMatch!=null)return exactMatch;throw e;}
        if((search==null||!search.isJsonArray()||search.getAsJsonArray().isEmpty())&&exactMatch==null){
            search=request("/api/search?q="+enc(title+" "+artist));
        }
        if(search==null||!search.isJsonArray())return exactMatch==null?empty(t,State.NOT_FOUND):exactMatch;
        View best=exactMatch;double distance=exactMatch==null?Double.POSITIVE_INFINITY:Math.abs(exact.getAsJsonObject().get("duration").getAsDouble()*1000-t.durationMs());
        int limit=0;
        for(JsonElement candidate:search.getAsJsonArray()){
            if(++limit>30)break;
            try{
                JsonObject o=candidate.getAsJsonObject();View result=match(t,o);if(result==null)continue;
                double delta=Math.abs(o.get("duration").getAsDouble()*1000-t.durationMs());
                if(best==null||rank(result)>rank(best)||rank(result)==rank(best)&&delta<distance){best=result;distance=delta;}
            }catch(RuntimeException ignored){}
        }
        return best==null?empty(t,State.NOT_FOUND):best;
    }
    private static int rank(View v){return v.state()==State.SYNCED?(LrcLyrics.hasWordSync(v.lines())?3:2):v.state()==State.PLAIN?1:0;}
    private static View match(Track t,JsonObject o){
        if(!norm(cleanTitle(str(o,"trackName"))).equals(norm(cleanTitle(t.title())))||
           !artistMatches(str(o,"artistName"),t.artist())||
           Math.abs(o.get("duration").getAsDouble()*1000-t.durationMs())>2500)return null;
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
        connection.setRequestProperty("User-Agent","ShatsuMusic/0.1.0-alpha.18 (Minecraft lyrics client)");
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
    @Override public synchronized void close(){closed=true;generation++;if(pending!=null)pending.cancel(true);worker.shutdownNow();}
}
