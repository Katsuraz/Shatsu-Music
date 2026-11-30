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
    private final YoutubeMusicSearch homeCatalog,personalCatalog,categoryCatalog,artistCatalog,artistCatalog2;
    private Shelf publicLoading;private long publicRequest;
    private final LinkedHashMap<String,String> artistImages=new LinkedHashMap<>(64,.75f,true);
    public record ArtistImage(String url,long at){}
    public record ArtistIndex(Map<String,ArtistImage> entries){public static boolean valid(ArtistIndex x){return x!=null&&x.entries()!=null&&x.entries().size()<=256&&x.entries().entrySet().stream().allMatch(e->e.getKey().matches("UC[A-Za-z0-9_-]{22}")&&e.getValue()!=null&&e.getValue().at()>0&&!io.github.katsuraz.shatsu.artwork.Artwork.allowed(e.getValue().url()).isBlank());}}
    private final io.github.katsuraz.shatsu.settings.LocalState<ArtistIndex> artistState;
    private final LinkedHashMap<String,ArtistImage> artistDisk=new LinkedHashMap<>();private boolean artistIndexLoaded;
    private void loadArtistIndex(){if(artistState==null||artistIndexLoaded||!artistState.loaded())return;artistIndexLoaded=true;var index=artistState.value();if(index!=null){long now=System.currentTimeMillis();for(var e:index.entries().entrySet())if(now-e.getValue().at()<7L*86400000&&e.getValue().at()<=now){artistDisk.put(e.getKey(),e.getValue());artistImages.putIfAbsent(e.getKey(),e.getValue().url());}}}
    private void persistArtist(String id,String url){if(artistState==null||!id.matches("UC[A-Za-z0-9_-]{22}")||io.github.katsuraz.shatsu.artwork.Artwork.allowed(url).isBlank())return;loadArtistIndex();if(!artistIndexLoaded||!artistState.ready())return;var old=artistDisk.get(id);if(old!=null&&old.url().equals(url)&&System.currentTimeMillis()-old.at()<86400000)return;artistDisk.remove(id);artistDisk.put(id,new ArtistImage(url,System.currentTimeMillis()));while(artistDisk.size()>256)artistDisk.remove(artistDisk.keySet().iterator().next());artistState.put(new ArtistIndex(Map.copyOf(artistDisk)));}
    private final Map<String,Long> artistFailures=new HashMap<>();private final Set<String> artistPending=new HashSet<>();private final Set<YoutubeMusicSearch> artistBusy=new HashSet<>();
    public synchronized boolean publicLoading(Shelf s){return s==Shelf.FOR_YOU?home.loading():publicLoading==s;}
    private void rememberArtists(List<Hit> hits){rememberArtists(hits,false);}
    private void rememberArtists(List<Hit> hits,boolean persist){loadArtistIndex();for(Hit h:hits)if(h.kind()==Kind.ARTIST&&!h.artworkUrl().isBlank()){artistImages.put(h.id(),h.artworkUrl());artistFailures.remove(h.id());if(persist)persistArtist(h.id(),h.artworkUrl());}while(artistImages.size()>256)artistImages.remove(artistImages.keySet().iterator().next());}
    public synchronized String artistCover(String id){return artistCover(id,"",false);}
    public synchronized String artistCover(String id,String supplied,boolean failedImage){loadArtistIndex();if(id==null||!id.matches("UC[A-Za-z0-9_-]{22}"))return "";String safe=io.github.katsuraz.shatsu.artwork.Artwork.allowed(supplied);String known=artistImages.get(id);if(!failedImage&&known==null&&!safe.isBlank()){artistImages.put(id,safe);while(artistImages.size()>256)artistImages.remove(artistImages.keySet().iterator().next());return safe;}if(failedImage&&known!=null&&known.equals(safe)){artistImages.remove(id);artistDisk.remove(id);known=null;}if(known!=null)return known;if(closed||artistPending.contains(id)||System.nanoTime()<artistFailures.getOrDefault(id,0L)||!id.matches("UC[A-Za-z0-9_-]{22}"))return "";
        boolean busy=home.loading()||publicLoading!=null||privateLoading!=null||accountProbe.running();YoutubeMusicSearch worker=!artistBusy.contains(artistCatalog)?artistCatalog:!busy&&!artistBusy.contains(artistCatalog2)?artistCatalog2:null;if(worker==null)return "";artistBusy.add(worker);artistPending.add(id);long epoch=accountEpoch;
        worker.artistImage(id).whenComplete((image,e)->{synchronized(this){if(closed||epoch!=accountEpoch)return;artistBusy.remove(worker);artistPending.remove(id);if(e==null&&image!=null&&!io.github.katsuraz.shatsu.artwork.Artwork.allowed(image).isBlank()&&(!failedImage||!image.equals(safe))){artistFailures.remove(id);artistImages.put(id,image);persistArtist(id,image);while(artistImages.size()>256)artistImages.remove(artistImages.keySet().iterator().next());}else{if(artistFailures.size()>256)artistFailures.clear();artistFailures.put(id,System.nanoTime()+45_000_000_000L);}}});return "";}
    public synchronized void selectPublic(Shelf s){if(personal(s)||s==Shelf.FOR_YOU)return;if(!items(s,List.of()).isEmpty()){refreshShelf(s);return;}if(publicLoading!=null&&publicLoading!=s){Shelf old=publicLoading;publicRequest++;publicLoading=null;requested.remove(old);sections.put(old,new Home(section(old).tracks(),false,false));if(old==Shelf.HITS)charts=new Home(charts.tracks(),false,false);if(old==Shelf.TRENDING)explore=new Home(explore.tracks(),false,false);categoryCatalog.invalidate();}refreshShelf(s);}
    public synchronized void prefetchPublic(Shelf selected){if(closed||personal(selected))return;refreshHome();refreshShelf(selected);if(publicLoading!=null||home.loading()||accountProbe.running())return;for(Shelf s:new Shelf[]{Shelf.ARTISTS,Shelf.ALBUMS,Shelf.PLAYLISTS,Shelf.HITS,Shelf.TRENDING})if(!requested.containsKey(s)){refreshShelf(s);break;}}
    private final EnumMap<Shelf,Home> personalSections=new EnumMap<>(Shelf.class);
    private final EnumMap<Shelf,Long> personalRequested=new EnumMap<>(Shelf.class);
    private long privateSession=-1,privateRequest;
    private Shelf privateLoading;
    private void checkPrivateSession(){long current=io.github.katsuraz.shatsu.browser.AccountProfile.librarySession();if(current==privateSession)return;privateSession=current;privateRequest++;privateLoading=null;personalSections.clear();personalRequested.clear();personalCatalog.invalidate();}
    public synchronized void refreshPersonal(Shelf key,boolean force){
        if(closed||!personal(key))return;checkPrivateSession();
        if(io.github.katsuraz.shatsu.browser.AccountProfile.source(io.github.katsuraz.shatsu.browser.AccountProfile.Source.CATALOG).state()!=io.github.katsuraz.shatsu.browser.AccountProfile.State.SIGNED_IN)return;
        if(privateLoading!=null){if(!force||privateLoading==key)return;privateRequest++;personalSections.remove(privateLoading);personalRequested.remove(privateLoading);privateLoading=null;personalCatalog.invalidate();}
        long now=System.nanoTime();var old=personalSections.getOrDefault(key,new Home(List.of(),false,false));long previous=personalRequested.getOrDefault(key,0L);
        if(!force&&previous!=0&&now-previous<(old.unavailable()?20_000_000_000L:180_000_000_000L))return;
        long request=++privateRequest,session=privateSession;privateLoading=key;personalRequested.put(key,now);personalSections.put(key,new Home(old.tracks(),true,false));
        personalCatalog.account(key.name()).whenComplete((hits,error)->{synchronized(this){if(closed||request!=privateRequest)return;privateLoading=null;if(session!=io.github.katsuraz.shatsu.browser.AccountProfile.librarySession()){checkPrivateSession();return;}personalSections.put(key,error==null?new Home(List.copyOf(hits),false,false):new Home(old.tracks(),false,true));if(error==null)rememberArtists(hits);}});
    }
    public synchronized void selectPersonal(Shelf key){if(!personal(key)||closed)return;checkPrivateSession();Home cached=section(key);if(!cached.tracks().isEmpty()||cached.loading())return;refreshPersonal(key,true);}
    public synchronized void prefetchPersonal(Shelf selected){if(!personal(selected)||closed)return;checkPrivateSession();if(privateLoading!=null)return;refreshPersonal(selected,false);if(privateLoading!=null)return;for(Shelf key:new Shelf[]{Shelf.MY_PLAYLISTS,Shelf.HISTORY,Shelf.LIKED,Shelf.MY_SONGS,Shelf.MY_ARTISTS,Shelf.MY_ALBUMS,Shelf.SUBSCRIPTIONS})if(!personalRequested.containsKey(key)){refreshPersonal(key,false);break;}}
    public synchronized boolean personalBusy(){return privateLoading!=null;}
    private final io.github.katsuraz.shatsu.browser.AccountProbe accountProbe;
    public boolean accountChecking(){return accountProbe.running();}
    public void checkAccount(){accountProbe.refresh(false);}
    private final ScheduledThreadPoolExecutor worker=new ScheduledThreadPoolExecutor(1,r->{Thread t=new Thread(r,"Shatsu suggestions");t.setDaemon(true);return t;});
    private final LinkedHashMap<String,List<String>> cache=new LinkedHashMap<>(32,.75f,true);
    private final ArrayDeque<String> recent=new ArrayDeque<>();
    private volatile Home home=new Home(List.of(),false,false),charts=new Home(List.of(),false,false),explore=new Home(List.of(),false,false);
    public Home charts(){return charts;}public Home explore(){return explore;}
    private volatile boolean chartFallback,trendFallback;
    public boolean chartFallback(){return chartFallback;}public boolean trendFallback(){return trendFallback;}
    /** Explicit search shortcuts, not inferred mood metadata or editorial playlists. */
    public enum Mood {
        CHILL("Chill","chill music"), FOCUS("Focus","instrumental focus music"), ENERGY("Energy","upbeat music"), SLEEP("Sleep","relaxing sleep music"), SAD("Sad","sad songs");
        private final String label,query;
        Mood(String label,String query){this.label=label;this.query=query;}
        public String label(){return label;}public String query(){return query;}
    }
    public enum Shelf { FOR_YOU, ARTISTS, PLAYLISTS, HITS, TRENDING, ALBUMS, HISTORY, LIKED, MY_PLAYLISTS, MY_ARTISTS, MY_ALBUMS, MY_SONGS, SUBSCRIPTIONS }
    private final EnumMap<Shelf,Home> sections=new EnumMap<>(Shelf.class);
    private final EnumMap<Shelf,Long> requested=new EnumMap<>(Shelf.class);
    private long accountEpoch;
    public synchronized Home section(Shelf key){if(personal(key)){checkPrivateSession();return personalSections.getOrDefault(key,new Home(List.of(),false,false));}return sections.getOrDefault(key,new Home(List.of(),false,false));}
    public synchronized void accountRefresh(){accountEpoch++;publicRequest++;publicLoading=null;categoryCatalog.invalidate();artistPending.clear();artistBusy.clear();artistFailures.clear();artistCatalog.invalidate();artistCatalog2.invalidate();checkPrivateSession();privateRequest++;privateLoading=null;personalSections.clear();personalRequested.clear();personalCatalog.invalidate();homeCatalog.invalidate();home=new Home(List.of(),false,false);charts=new Home(List.of(),false,false);explore=new Home(List.of(),false,false);sections.clear();requested.clear();lastHome=lastCharts=lastExplore=0;chartFallback=trendFallback=false;accountProbe.refresh(true);refreshHome();}
    public static boolean personal(Shelf key){return key.ordinal()>=Shelf.HISTORY.ordinal();}
    public synchronized List<Hit> items(Shelf key,List<Hit> ranked){if(personal(key)){if(io.github.katsuraz.shatsu.browser.AccountProfile.source(io.github.katsuraz.shatsu.browser.AccountProfile.Source.CATALOG).state()!=io.github.katsuraz.shatsu.browser.AccountProfile.State.SIGNED_IN)return List.of();return section(key).tracks().stream().filter(h->switch(key){case HISTORY,LIKED,MY_SONGS->h.kind()==Kind.TRACK||h.kind()==Kind.VIDEO;case MY_PLAYLISTS->h.kind()==Kind.PLAYLIST;case MY_ARTISTS,SUBSCRIPTIONS->h.kind()==Kind.ARTIST;case MY_ALBUMS->h.kind()==Kind.ALBUM;default->false;}).toList();}var a=shelf(key,ranked,home.tracks(),charts.tracks(),explore.tracks());if(key==Shelf.ARTISTS||key==Shelf.PLAYLISTS||key==Shelf.ALBUMS){var extra=shelf(key,List.of(),section(key).tracks(),List.of(),List.of());var merged=new LinkedHashMap<String,Hit>();for(var h:extra)merged.putIfAbsent(h.id(),h);for(var h:a)merged.merge(h.id(),h,(old,next)->old.artworkUrl().isBlank()&&!next.artworkUrl().isBlank()?next:old);return List.copyOf(merged.values());}return a;}
    public static List<Hit> shelf(Shelf shelf,List<Hit> ranked,List<Hit> provider,List<Hit> charts,List<Hit> explore){
        var out=new LinkedHashMap<String,Hit>();if(shelf==Shelf.FOR_YOU)return ranked;
        List<Hit> source=shelf==Shelf.HITS?charts:shelf==Shelf.TRENDING?explore:java.util.stream.Stream.of(provider,charts,explore).flatMap(List::stream).toList();
        for(Hit h:source){boolean include=switch(shelf){case ARTISTS->h.kind()==Kind.ARTIST;case PLAYLISTS->h.kind()==Kind.PLAYLIST;case ALBUMS->h.kind()==Kind.ALBUM;case HITS,TRENDING->h.kind()==Kind.TRACK||h.kind()==Kind.VIDEO||h.kind()==Kind.PLAYLIST;default->false;};if(include)out.merge(h.id(),h,(a,b)->a.artworkUrl().isBlank()&&!b.artworkUrl().isBlank()?b:a);if(out.size()>=50)break;}return List.copyOf(out.values());
    }
    private volatile Predictions predictions=new Predictions("",List.of());
    private volatile boolean online=true;
    private boolean closed;private long lastHome,serial,lastCharts,lastExplore;
    public synchronized void refreshShelf(Shelf shelf){
        if(closed)return;if(personal(shelf)){refreshPersonal(shelf,false);return;}if(shelf==Shelf.FOR_YOU||publicLoading!=null)return;
        long now=System.nanoTime();Home old=shelf==Shelf.HITS?charts:shelf==Shelf.TRENDING?explore:section(shelf);long prev=requested.getOrDefault(shelf,0L);
        if(prev!=0&&now-prev<(old.unavailable()||old.tracks().isEmpty()?20_000_000_000L:180_000_000_000L))return;
        long req=++publicRequest,epoch=accountEpoch;publicLoading=shelf;requested.put(shelf,now);setPublic(shelf,new Home(old.tracks(),true,false));
        var future=switch(shelf){case HITS->categoryCatalog.charts();case TRENDING->categoryCatalog.explore();case ARTISTS->categoryCatalog.category("artists");case PLAYLISTS->categoryCatalog.category("playlists");default->categoryCatalog.category("albums");};
        future.whenComplete((hits,error)->{synchronized(this){if(closed||req!=publicRequest||epoch!=accountEpoch)return;
            boolean empty=error!=null||hits==null||shelf(shelf,List.of(),hits,hits,hits).isEmpty();
            if(empty&&(shelf==Shelf.HITS||shelf==Shelf.TRENDING)){if(shelf==Shelf.HITS)chartFallback=true;else trendFallback=true;categoryCatalog.search(shelf==Shelf.HITS?"YouTube Music top songs":"trending music").whenComplete((fallback,e)->{synchronized(this){if(closed||req!=publicRequest||epoch!=accountEpoch)return;publicLoading=null;setPublic(shelf,e==null?new Home(List.copyOf(fallback),false,false):new Home(old.tracks(),false,true));}});return;}
            if(shelf==Shelf.HITS)chartFallback=false;if(shelf==Shelf.TRENDING)trendFallback=false;publicLoading=null;setPublic(shelf,empty?new Home(old.tracks(),false,true):new Home(List.copyOf(hits),false,false));
        }});
    }
    private void setPublic(Shelf s,Home value){rememberArtists(value.tracks(),true);if(s==Shelf.HITS)charts=value;else if(s==Shelf.TRENDING)explore=value;else sections.put(s,value);}
    private ScheduledFuture<?> pending;
    public DiscoveryService(YoutubeMusicSearch catalog){this(catalog,null);}
    public DiscoveryService(YoutubeMusicSearch catalog,java.nio.file.Path index){artistState=index==null?null:new io.github.katsuraz.shatsu.settings.LocalState<>(index,ArtistIndex.class,ArtistIndex::valid,1024*1024);homeCatalog=Objects.requireNonNull(catalog);personalCatalog=catalog.fork();categoryCatalog=catalog.fork();artistCatalog=catalog.fork();artistCatalog2=catalog.fork();accountProbe=catalog.newAccountProbe();worker.setRemoveOnCancelPolicy(true);}
    public Home home(){return home;}
    public Predictions predictions(){return predictions;}
    public boolean online(){return online;}
    public synchronized void setOnline(boolean value){online=value;serial++;if(pending!=null)pending.cancel(true);predictions=new Predictions("",List.of());}
    public synchronized void refreshHome(){
        long now=System.nanoTime();
        if(closed||home.loading()||lastHome!=0&&now-lastHome<(home.unavailable()?30_000_000_000L:300_000_000_000L))return;
        lastHome=now;home=new Home(home.tracks(),true,false);long epoch=accountEpoch;
        homeCatalog.home().whenComplete((hits,e)->{
            synchronized(this){if(!closed&&epoch==accountEpoch){home=e==null?new Home(List.copyOf(hits),false,false):new Home(home.tracks(),false,true);rememberArtists(home.tracks());}}
        });
    }
    public synchronized void recordQuery(String query){
        String q=query.strip();if(q.isEmpty()||q.length()>120)return;
        recent.removeIf(s->s.equalsIgnoreCase(q));recent.addFirst(q);while(recent.size()>30)recent.removeLast();
    }
    public synchronized List<String> local(String query,MusicLibrary.View library,List<Hit> previous){
        List<String> candidates=new ArrayList<>(recent);
        for(Track t:library.favorites()){candidates.add(t.title());candidates.add(t.artist());}
        for(var p:library.playlists())for(Track t:p.tracks()){candidates.add(t.title());candidates.add(t.artist());}
        for(var e:library.history()){candidates.add(e.track().title());candidates.add(e.track().artist());}
        for(Hit h:previous){candidates.add(h.title());candidates.add(h.artist());}
        for(Hit h:home.tracks()){candidates.add(h.title());candidates.add(h.artist());}
        return rank(query,candidates,8);
    }
    static List<String> rank(String query,List<String> candidates,int limit){
        String q=normalized(query);if(q.isEmpty())return List.of();String[] tokens=q.split(" +");
        Map<String,String> unique=new LinkedHashMap<>();
        for(String value:candidates){
            if(value==null)continue;String s=value.strip();String lower=normalized(s);
            if(!s.isBlank()&&s.length()<=120&&!lower.equals(q)&&Arrays.stream(tokens).allMatch(lower::contains))unique.putIfAbsent(lower,s);
        }
        return unique.values().stream().sorted(Comparator.comparingInt(s->normalized(s).startsWith(q)?0:normalized(s).contains(q)?1:2)).limit(limit).toList();
    }
    private static String normalized(String s){return java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFKD).replaceAll("\\p{M}+","").strip().toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");}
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
        },300,TimeUnit.MILLISECONDS);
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
        // Interleave discovery and personal replay rather than letting a long queue occupy the whole feed.
        Map<String,Integer> taste=new HashMap<>();Set<String> played=new HashSet<>();
        for(Track t:library.favorites()){taste.merge(artistKey(t.artist()),5,Integer::sum);played.add(t.id());}
        int seen=0;for(var e:library.history()){
            if(seen++>=100)break;Track t=e.track();taste.merge(artistKey(t.artist()),Math.max(1,4-seen/25),Integer::sum);played.add(t.id());
        }
        for(var p:library.playlists())for(Track t:p.tracks())taste.merge(artistKey(t.artist()),2,Integer::sum);
        taste.remove("");
        var recentlyPlayed=new HashSet<String>();for(var e:library.history().stream().limit(15).toList())recentlyPlayed.add(e.track().id());
        var candidates=new LinkedHashMap<String,Hit>();for(Hit h:provider)if(h!=null&&"youtube_music".equals(h.provider())&&!h.id().equals(current)&&!h.title().isBlank()&&(h.id().matches("[A-Za-z0-9_-]{11}")||YoutubeMusicSearch.browseId(h.id())))candidates.merge(h.id(),h,(old,next)->old.artworkUrl().isBlank()&&!next.artworkUrl().isBlank()?next:old);
        var ranked=candidates.values().stream().sorted(Comparator.comparingInt((Hit h)->Math.min(24,taste.getOrDefault(artistKey(h.artist()),0))+(played.contains(h.id())?0:8)-(recentlyPlayed.contains(h.id())?12:0)).reversed()).toList();
        var diverse=new ArrayList<Hit>();var deferred=new ArrayList<Hit>();var perArtist=new HashMap<String,Integer>();for(Hit h:ranked){String artist=artistKey(h.kind()==Kind.ARTIST?h.title():h.artist());if(!artist.isBlank()&&perArtist.merge(artist,1,Integer::sum)>3)deferred.add(h);else diverse.add(h);}diverse.addAll(deferred);ranked=List.copyOf(diverse);
        var q=queue.stream().map(e->hit(e.track())).filter(Objects::nonNull).toList();
        var favorites=library.favorites().reversed().stream().map(DiscoveryService::hit).filter(Objects::nonNull).toList();
        var history=library.history().stream().map(e->hit(e.track())).filter(Objects::nonNull).toList();
        var saved=library.playlists().stream().flatMap(p->p.tracks().stream()).map(DiscoveryService::hit).filter(Objects::nonNull).limit(50).toList();
        for(int i=0;i<50&&out.size()<50;i++){
            if(i*2<ranked.size())add(out,ranked.get(i*2),current);
            if(i<q.size())add(out,q.get(i),current);
            if(i*2+1<ranked.size())add(out,ranked.get(i*2+1),current);
            if(i<favorites.size())add(out,favorites.get(i),current);
            if(i<history.size())add(out,history.get(i),current);
            if(i<saved.size())add(out,saved.get(i),current);
        }
        return List.copyOf(out.values());
    }
    public record HomeSection(String label,List<Hit> items){}
    public synchronized List<HomeSection> homeSections(List<Hit> ranked,MusicLibrary.View library){return sectionsFor(ranked,library,items(Shelf.ARTISTS,List.of()),items(Shelf.ALBUMS,List.of()),items(Shelf.PLAYLISTS,List.of()),items(Shelf.HITS,List.of()),chartFallback);}
    public static List<HomeSection> sectionsFor(List<Hit> ranked,MusicLibrary.View library,List<Hit> artists,List<Hit> albums,List<Hit> playlists,List<Hit> charts,boolean fallback){
        var out=new ArrayList<HomeSection>();var recent=library.history().stream().map(e->hit(e.track())).filter(Objects::nonNull).toList();var favorite=library.favorites().reversed().stream().map(DiscoveryService::hit).filter(Objects::nonNull).toList();
        var played=new HashSet<String>();for(Hit h:recent)played.add(h.id());var fresh=ranked.stream().filter(h->!played.contains(h.id())&&(h.kind()==Kind.TRACK||h.kind()==Kind.VIDEO||h.kind()==Kind.PLAYLIST)).toList();
        addSection(out,"Recommended for you",fresh.isEmpty()?ranked:fresh,12);addSection(out,"Recently played",recent,12);addSection(out,"Saved songs",favorite,8);
        var taste=new HashMap<String,Integer>();for(Hit h:recent)taste.merge(artistKey(h.artist()),1,Integer::sum);for(Hit h:favorite)taste.merge(artistKey(h.artist()),3,Integer::sum);
        addSection(out,"Explore artists",artists.stream().sorted(Comparator.comparingInt((Hit h)->taste.getOrDefault(artistKey(h.title()),0)).reversed()).toList(),8);
        addSection(out,"Explore albums",albums,8);addSection(out,"Playlists and mixes",playlists,8);addSection(out,fallback?"Popular music search":"Hits and charts",charts,8);return List.copyOf(out);
    }
    private static void addSection(List<HomeSection> out,String label,List<Hit> hits,int limit){var unique=new LinkedHashMap<String,Hit>();for(Hit h:hits){if(h!=null)unique.putIfAbsent(h.id(),h);if(unique.size()>=limit)break;}if(!unique.isEmpty())out.add(new HomeSection(label,List.copyOf(unique.values())));}
    public static List<Track> mixTracks(List<Hit> hits,String firstId,int limit){
        var tracks=new LinkedHashMap<String,Track>();for(Hit h:hits){if(h==null||!h.provider().equals("youtube_music")||!h.id().matches("[A-Za-z0-9_-]{11}")||h.title().isBlank()||h.kind()==Kind.ARTIST||h.kind()==Kind.ALBUM||h.kind()==Kind.PLAYLIST||h.id().equals(firstId))continue;tracks.putIfAbsent(h.id(),new Track(h.provider(),h.id(),h.title(),h.artist(),h.durationMs(),h.artworkUrl()));if(tracks.size()>=Math.max(1,Math.min(40,limit)))break;}return List.copyOf(tracks.values());}
    /** Seeded mix from real catalog/queue/library candidates. No fabricated tracks or inferred genre. */
    public static List<Track> radio(Track seed,List<QueueEntry> queue,List<Hit> provider,MusicLibrary.View library){
        if(seed==null||!seed.id().matches("[A-Za-z0-9_-]{11}"))return List.of();
        var candidates=new LinkedHashMap<String,Track>();
        for(var q:queue){Track t=q.track();if(t!=null&&!t.id().equals(seed.id())&&t.providerId().equals("youtube_music")&&t.id().matches("[A-Za-z0-9_-]{11}")&&!t.title().isBlank())candidates.putIfAbsent(t.id(),t);}
        for(Track t:mixTracks(recommendations(queue,provider,library,seed.id()),seed.id(),40))candidates.putIfAbsent(t.id(),t);
        var recent=new HashSet<String>();for(var h:library.history().stream().limit(20).toList())recent.add(h.track().id());
        String artist=artistKey(seed.artist());var ranked=new ArrayList<>(candidates.values());ranked.sort(Comparator.comparingInt((Track t)->(!artist.isBlank()&&artist.equals(artistKey(t.artist()))?24:0)+(recent.contains(t.id())?-14:0)).reversed());
        var result=new ArrayList<Track>();var deferred=new ArrayList<Track>();var counts=new HashMap<String,Integer>();
        for(Track t:ranked){String a=artistKey(t.artist());if(!a.isBlank()&&counts.merge(a,1,Integer::sum)>4)deferred.add(t);else result.add(t);}
        result.addAll(deferred);return List.copyOf(result.subList(0,Math.min(30,result.size())));
    }
    public static List<Hit> filterResults(List<Hit> hits,int filter){return switch(filter){case 1->hits.stream().filter(h->h.kind()==Kind.TRACK||h.kind()==Kind.VIDEO).toList();case 2->hits.stream().filter(h->h.kind()==Kind.ARTIST).toList();case 3->hits.stream().filter(h->h.kind()==Kind.ALBUM).toList();case 4->hits.stream().filter(h->h.kind()==Kind.PLAYLIST).toList();default->hits;};}
    private static String artistKey(String artist){return java.text.Normalizer.normalize(artist,java.text.Normalizer.Form.NFKC).strip().toLowerCase(Locale.ROOT);}
    private static Hit hit(Track t){
        if(t==null||t.title().isBlank())return null;
        return new Hit(t.providerId(),t.id(),Kind.TRACK,t.title(),t.artist(),t.durationMs(),t.artworkUrl());
    }
    private static void add(Map<String,Hit> out,Hit h,String current){
        if(out.size()<50&&h!=null&&"youtube_music".equals(h.provider())&&(h.id().matches("[A-Za-z0-9_-]{11}")||YoutubeMusicSearch.browseId(h.id()))&&!h.id().equals(current))out.putIfAbsent(h.id(),h);
    }
    @Override public synchronized void close(){closed=true;serial++;if(pending!=null)pending.cancel(true);worker.shutdownNow();accountProbe.close();personalCatalog.close();categoryCatalog.close();artistCatalog.close();artistCatalog2.close();homeCatalog.close();if(artistState!=null)artistState.close();}
}
