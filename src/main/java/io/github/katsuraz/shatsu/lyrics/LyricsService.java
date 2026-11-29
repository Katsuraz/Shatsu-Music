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
    private String requested="";private long generation;private boolean closed;private Future<?> pending;
    public View view(){return view;}
    public static String key(Track t){return t==null?"":t.providerId()+":"+t.id();}
    public synchronized void observe(Snapshot s){
        if(closed)return;
        Track t=s==null?null:s.track();String id=key(t);
        if(id.isEmpty()){if(!requested.isEmpty()){requested="";generation++;if(pending!=null)pending.cancel(true);view=new View("",State.IDLE,List.of(),List.of());}return;}
        if(id.equals(requested)||s.status()!=Status.PLAYING||t.title().isBlank()||t.artist().isBlank()||t.durationMs()<=0)return;
        requested=id;long token=++generation;
        if(pending!=null)pending.cancel(true);
        View cached=cache.get(id);if(cached!=null){view=cached;return;}
        view=new View(id,State.LOADING,List.of(),List.of());
        pending=worker.submit(()->{
            View result;
            try{result=fetch(t);}catch(Exception e){result=new View(id,State.ERROR,List.of(),List.of());}
            synchronized(this){
                if(closed||token!=generation)return;
                if(result.state()!=State.ERROR){cache.put(id,result);while(cache.size()>64)cache.remove(cache.keySet().iterator().next());}
                view=result;
            }
        });
    }
    public synchronized void retry(){requested="";generation++;if(pending!=null)pending.cancel(true);cache.remove(view.trackKey());}
    private static String enc(String s){return URLEncoder.encode(s,StandardCharsets.UTF_8);}
    private static String norm(String s){return java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFKC).strip().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");}
    private static View empty(Track t,State s){return new View(key(t),s,List.of(),List.of());}
    private static View fetch(Track t)throws Exception{
        String uri="https://lrclib.net/api/get?track_name="+enc(t.title())+"&artist_name="+enc(t.artist())+"&duration="+Math.round(t.durationMs()/1000.0);
        HttpURLConnection connection=(HttpURLConnection)URI.create(uri).toURL().openConnection();
        connection.setInstanceFollowRedirects(false);connection.setConnectTimeout(4000);connection.setReadTimeout(5000);
        connection.setRequestProperty("User-Agent","ShatsuMusic/0.1.0-alpha.7 (Minecraft lyrics client)");
        try{
            int status=connection.getResponseCode();
            if(status==404)return empty(t,State.NOT_FOUND);
            if(status!=200)return empty(t,State.ERROR);
            byte[] bytes;try(InputStream in=connection.getInputStream()){bytes=in.readNBytes(512001);}
            if(bytes.length>512000)return empty(t,State.ERROR);
            JsonObject o=JsonParser.parseString(new String(bytes,StandardCharsets.UTF_8)).getAsJsonObject();
            if(!norm(o.get("trackName").getAsString()).equals(norm(t.title()))||
               !norm(o.get("artistName").getAsString()).equals(norm(t.artist()))||
               Math.abs(o.get("duration").getAsDouble()*1000-t.durationMs())>2500)return empty(t,State.NOT_FOUND);
            if(o.has("instrumental")&&o.get("instrumental").getAsBoolean())return empty(t,State.INSTRUMENTAL);
            var lines=LrcLyrics.parse(str(o,"syncedLyrics"));
            if(!lines.isEmpty())return new View(key(t),State.SYNCED,lines,List.of());
            String plain=str(o,"plainLyrics");
            if(!plain.isBlank())return new View(key(t),State.PLAIN,List.of(),plain.lines().limit(1000).map(x->x.substring(0,Math.min(600,x.length()))).toList());
            return empty(t,State.NOT_FOUND);
        }finally{connection.disconnect();}
    }
    private static String str(JsonObject o,String key){return o.has(key)&&!o.get(key).isJsonNull()?o.get(key).getAsString():"";}
    @Override public synchronized void close(){closed=true;generation++;if(pending!=null)pending.cancel(true);worker.shutdownNow();}
}
