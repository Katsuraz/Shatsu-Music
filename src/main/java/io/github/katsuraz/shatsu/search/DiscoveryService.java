package io.github.katsuraz.shatsu.search;

import com.google.gson.*;
import io.github.katsuraz.shatsu.library.MusicLibrary;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;
import static io.github.katsuraz.shatsu.search.MusicSearch.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Separate home catalog plus cancellable query predictions; never touches playback. */
public final class DiscoveryService implements AutoCloseable {
    public record Home(List<Hit> tracks,boolean loading,boolean unavailable){}
    public record Predictions(String query,List<String> values){}
    private final YoutubeMusicSearch homeCatalog;
    private final ScheduledThreadPoolExecutor worker=new ScheduledThreadPoolExecutor(1,r->{Thread t=new Thread(r,"Shatsu suggestions");t.setDaemon(true);return t;});
    private final LinkedHashMap<String,List<String>> cache=new LinkedHashMap<>(32,.75f,true);
    private final ArrayDeque<String> recent=new ArrayDeque<>();
    private volatile Home home=new Home(List.of(),false,false);
    private volatile Predictions predictions=new Predictions("",List.of());
    private volatile boolean online=true;
    private boolean closed;private long lastHome,serial;
    private ScheduledFuture<?> pending;
    public DiscoveryService(YoutubeMusicSearch catalog){homeCatalog=Objects.requireNonNull(catalog);worker.setRemoveOnCancelPolicy(true);}
    public Home home(){return home;}
    public Predictions predictions(){return predictions;}
    public boolean online(){return online;}
    public synchronized void setOnline(boolean value){online=value;serial++;if(pending!=null)pending.cancel(true);predictions=new Predictions("",List.of());}
    public synchronized void refreshHome(){
        long now=System.nanoTime();
        if(closed||home.loading()||lastHome!=0&&now-lastHome<(home.unavailable()?30_000_000_000L:300_000_000_000L))return;
        lastHome=now;home=new Home(home.tracks(),true,false);
        homeCatalog.home().whenComplete((hits,e)->{
            synchronized(this){if(!closed)home=e==null?new Home(List.copyOf(hits),false,false):new Home(home.tracks(),false,true);}
        });
    }
    public synchronized void recordQuery(String query){
        String q=query.strip();if(q.isEmpty()||q.length()>120)return;
        recent.removeIf(s->s.equalsIgnoreCase(q));recent.addFirst(q);while(recent.size()>30)recent.removeLast();
    }
    public synchronized List<String> local(String query,MusicLibrary.View library,List<Hit> previous){
        List<String> candidates=new ArrayList<>(recent);
        for(Track t:library.favorites()){candidates.add(t.title());candidates.add(t.artist());}
        for(var e:library.history()){candidates.add(e.track().title());candidates.add(e.track().artist());}
        for(Hit h:previous){candidates.add(h.title());candidates.add(h.artist());}
        for(Hit h:home.tracks()){candidates.add(h.title());candidates.add(h.artist());}
        return rank(query,candidates,8);
    }
    static List<String> rank(String query,List<String> candidates,int limit){
        String q=query.strip().toLowerCase(Locale.ROOT);if(q.isEmpty())return List.of();
        Map<String,String> unique=new LinkedHashMap<>();
        for(String value:candidates){
            if(value==null)continue;String s=value.strip();String lower=s.toLowerCase(Locale.ROOT);
            if(!s.isBlank()&&s.length()<=120&&!lower.equals(q)&&lower.contains(q))unique.putIfAbsent(lower,s);
        }
        return unique.values().stream().sorted(Comparator.comparingInt(s->s.toLowerCase(Locale.ROOT).startsWith(q)?0:1)).limit(limit).toList();
    }
    public synchronized void predict(String query){
        long token=++serial;if(pending!=null)pending.cancel(true);
        String q=query.strip();predictions=new Predictions(q,List.of());
        if(closed||!online||q.length()<2||q.length()>120)return;
        List<String> cached=cache.get(q);if(cached!=null){predictions=new Predictions(q,cached);return;}
        pending=worker.schedule(()->{
            List<String> values;
            try{values=fetch(q);}catch(Exception e){return;}
            synchronized(this){
                if(closed||!online||serial!=token)return;
                cache.put(q,values);while(cache.size()>64)cache.remove(cache.keySet().iterator().next());
                predictions=new Predictions(q,values);
            }
        },450,TimeUnit.MILLISECONDS);
    }
    public synchronized void cancelPredictions(){serial++;if(pending!=null)pending.cancel(true);predictions=new Predictions("",List.of());}
    private static List<String> fetch(String query)throws Exception{
        // Unofficial public YouTube-scoped suggest endpoint. No account data or history sent.
        String url="https://suggestqueries.google.com/complete/search?client=firefox&ds=yt&ie=utf-8&oe=utf-8&q="+URLEncoder.encode(query,StandardCharsets.UTF_8);
        HttpURLConnection c=(HttpURLConnection)URI.create(url).toURL().openConnection(Proxy.NO_PROXY);
        c.setInstanceFollowRedirects(false);c.setConnectTimeout(3000);c.setReadTimeout(3000);
        c.setRequestProperty("Accept","application/json");c.setRequestProperty("User-Agent","ShatsuMusic/0.1.0-alpha.9");
        try{
            if(c.getResponseCode()!=200)return List.of();
            byte[] bytes;try(InputStream in=c.getInputStream()){bytes=in.readNBytes(65537);}
            if(bytes.length>65536)return List.of();
            return parsePredictions(JsonParser.parseString(new String(bytes,StandardCharsets.UTF_8)),query);
        }finally{c.disconnect();}
    }
    static List<String> parsePredictions(JsonElement value,String query){
        try{
            JsonArray root=value.getAsJsonArray();if(root.size()<2||!root.get(0).getAsString().equals(query))return List.of();
            LinkedHashSet<String> out=new LinkedHashSet<>();
            for(JsonElement e:root.get(1).getAsJsonArray()){
                if(!e.isJsonPrimitive()||!e.getAsJsonPrimitive().isString())continue;
                String s=e.getAsString().strip();if(!s.isBlank()&&s.length()<=120&&!s.equalsIgnoreCase(query)&&s.codePoints().noneMatch(Character::isISOControl))out.add(s);
                if(out.size()>=10)break;
            }
            return List.copyOf(out);
        }catch(RuntimeException e){return List.of();}
    }
    public static List<Hit> recommendations(List<QueueEntry> queue,List<Hit> provider,MusicLibrary.View library,String current){
        Map<String,Hit> out=new LinkedHashMap<>();
        for(var entry:queue)add(out,hit(entry.track()),current);
        for(Hit h:provider)add(out,h,current);
        for(Track t:library.favorites().reversed())add(out,hit(t),current);
        for(var e:library.history())add(out,hit(e.track()),current);
        return List.copyOf(out.values());
    }
    private static Hit hit(Track t){
        if(t==null||t.title().isBlank())return null;
        return new Hit(t.providerId(),t.id(),Kind.TRACK,t.title(),t.artist(),t.durationMs(),t.artworkUrl());
    }
    private static void add(Map<String,Hit> out,Hit h,String current){
        if(out.size()<50&&h!=null&&"youtube_music".equals(h.provider())&&h.id().matches("[A-Za-z0-9_-]{11}")&&!h.id().equals(current))out.putIfAbsent(h.id(),h);
    }
    @Override public synchronized void close(){closed=true;serial++;if(pending!=null)pending.cancel(true);worker.shutdownNow();homeCatalog.close();}
}
