package io.github.katsuraz.shatsu.search;

import com.google.gson.*;
import io.github.katsuraz.shatsu.browser.BrowserTransport;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Supplier;

/** Search uses an isolated, short-lived browser; it never navigates the playback browser. */
public final class YoutubeMusicSearch implements MusicSearch {
    static final String SCRIPT = """
        (()=>{
          if(document.readyState==='loading'||!(location.pathname==='/search'||location.pathname==='/'||location.pathname.startsWith('/browse/')||location.pathname==='/playlist'||location.pathname==='/explore'||location.pathname==='/history'||location.pathname.startsWith('/library')))return null;
          const rows=[...document.querySelectorAll('ytmusic-responsive-list-item-renderer,ytmusic-two-row-item-renderer,ytmusic-card-shelf-renderer,ytmusic-multi-row-list-item-renderer')];
          const results=[];
          const artistId=location.pathname.match(/^\\/browse\\/(UC[A-Za-z0-9_-]{22})$/)?.[1];
          if(artistId){const header=document.querySelector("ytmusic-immersive-header-renderer,ytmusic-visual-header-renderer,ytmusic-detail-header-renderer,ytmusic-responsive-header-renderer");if(header){const d=header.data||header.__data?.data||{};const a=d.thumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails||d.thumbnail?.thumbnails||d.foregroundThumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails||[];const image=[...a].reverse().find(x=>x.url?.startsWith("https://"))?.url||[...header.querySelectorAll("img")].map(x=>x.currentSrc||x.src).find(x=>x?.startsWith("https://"))||"";const name=d.title?.runs?.map(x=>x.text).join("")||header.querySelector("#title,.title")?.textContent||"";if(image&&name)results.push({id:artistId,title:name,artist:"Artist",duration:-1,artwork:image,kind:"ARTIST"});}}
          const imageUrl=u=>typeof u==='string'&&(u.startsWith('https://')||u.startsWith('//'))?(u.startsWith('//')?'https:'+u:u):'';
          const thumbnail=d=>{const lists=[d?.thumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails,d?.thumbnailRenderer?.musicThumbnailRenderer?.thumbnail?.thumbnails,d?.thumbnail?.thumbnails,d?.musicThumbnailRenderer?.thumbnail?.thumbnails,d?.avatar?.thumbnails,d?.foregroundThumbnail?.musicThumbnailRenderer?.thumbnail?.thumbnails];const candidates=lists.flatMap(x=>Array.isArray(x)?x:[]).filter(x=>imageUrl(x?.url));candidates.sort((a,b)=>Math.abs((a.width||240)-240)-Math.abs((b.width||240)-240));return candidates.length?imageUrl(candidates[0].url):''};
          const runText=x=>x?.simpleText||x?.runs?.map(y=>y.text).join('')||'';
          const browseKind=id=>/^UC[A-Za-z0-9_-]{22}$/.test(id||'')?'ARTIST':/^MPREb_[A-Za-z0-9_-]{3,100}$/.test(id||'')?'ALBUM':(/^(VLLM|VL[A-Za-z0-9_-]{10,120})$/.test(id||''))?'PLAYLIST':'';
          for(const r of rows.slice(0,100)){
            if(location.pathname.startsWith("/browse/MPREb_")&&!r.closest("ytmusic-playlist-shelf-renderer,ytmusic-shelf-renderer[is-playlist]"))continue;
            const a=r.querySelector('a[href*="watch?v="]');
            const titleNode=r.querySelector('.title,yt-formatted-string.title,#title');
            const data=r.data||r.__data?.data||{};
            let id=data.playlistItemData?.videoId||data.navigationEndpoint?.watchEndpoint?.videoId||data.onTap?.watchEndpoint?.videoId||
                (a?new URL(a.href,location.href).searchParams.get('v'):null);
            const title=(runText(data.title)||runText(data.flexColumns?.[0]?.musicResponsiveListItemFlexColumnRenderer?.text)||titleNode?.textContent||a?.textContent||'').trim();
            if(!title)continue;
            const sub=r.querySelector('.subtitle,.secondary-flex-columns');
            const flex=r.querySelectorAll('.flex-column');
            const detail=(sub?.textContent||flex[1]?.textContent||'').trim();
            const parts=detail.split(/[•·]/).map(s=>s.trim()).filter(Boolean);
            const time=parts.find(s=>/^[0-9]{1,3}:[0-9]{2}(:[0-9]{2})?$/.test(s));
            const duration=time?time.split(':').reduce((n,s)=>n*60+Number(s),0)*1000:-1;
            const artist=parts.find(s=>! /^(song|video|music video|[0-9]{1,3}:[0-9]{2}(:[0-9]{2})?)$/i.test(s))||'';
            const artwork=thumbnail(data)||[...r.querySelectorAll('img')].flatMap(x=>[x.currentSrc,x.src,x.getAttribute('data-src')]).map(imageUrl).find(Boolean)||'';
            for(const col of data.flexColumns||[])for(const run of col.musicResponsiveListItemFlexColumnRenderer?.text?.runs||[]){const aid=run?.navigationEndpoint?.browseEndpoint?.browseId;const name=(run?.text||'').trim();if(/^UC[A-Za-z0-9_-]{22}$/.test(aid||'')&&name)results.push({id:aid,title:name,artist:'Artist',duration:-1,artwork:'',kind:'ARTIST'});}
            const directBrowse=data.navigationEndpoint?.browseEndpoint?.browseId||data.onTap?.browseEndpoint?.browseId||data.title?.runs?.[0]?.navigationEndpoint?.browseEndpoint?.browseId||data.flexColumns?.[0]?.musicResponsiveListItemFlexColumnRenderer?.text?.runs?.[0]?.navigationEndpoint?.browseEndpoint?.browseId;
            if(browseKind(directBrowse)){results.push({id:directBrowse,title,artist,duration:-1,artwork,kind:browseKind(directBrowse)});continue;}
            if(!id||!(/^[A-Za-z0-9_-]{11}$/).test(id)||data.navigationEndpoint?.watchPlaylistEndpoint||data.onTap?.watchPlaylistEndpoint){
              const browse=data.navigationEndpoint?.browseEndpoint||data.onTap?.browseEndpoint||data.title?.runs?.[0]?.navigationEndpoint?.browseEndpoint;
              let bid=browse?.browseId||data.flexColumns?.[0]?.musicResponsiveListItemFlexColumnRenderer?.text?.runs?.[0]?.navigationEndpoint?.browseEndpoint?.browseId;
              const playlist=data.navigationEndpoint?.watchPlaylistEndpoint?.playlistId||data.onTap?.watchPlaylistEndpoint?.playlistId||data.navigationEndpoint?.watchEndpoint?.playlistId;
              if(!bid&&typeof playlist==='string'&&/^[A-Za-z0-9_-]{10,120}$/.test(playlist))bid='VL'+playlist;
              if(!bid){
                const link=r.querySelector('a[href*="/browse/"],a[href*="/playlist?list="]');
                try{const u=new URL(link?.href||'',location.href);if(u.origin===location.origin)bid=u.pathname==='/playlist'?'VL'+(u.searchParams.get('list')||''):u.pathname.split('/browse/')[1];}catch(e){}
              }
              if(typeof bid==='string'&&/^UC[A-Za-z0-9_-]{22}$/.test(bid)){results.push({id:bid,title,artist,duration:-1,artwork,kind:'ARTIST'});continue;}
              if(typeof bid==='string'&&/^MPREb_[A-Za-z0-9_-]{3,100}$/.test(bid)){results.push({id:bid,title,artist,duration:-1,artwork,kind:'ALBUM'});continue;}
              if(typeof bid==='string'&&/^(VLLM|VL[A-Za-z0-9_-]{10,120})$/.test(bid)){results.push({id:bid,title,artist,duration:-1,artwork,kind:'PLAYLIST'});continue;}
              continue;
            }
            results.push({id,title,artist,duration,artwork,kind:parts.some(s=>/^(video|music video)$/i.test(s))?'VIDEO':'TRACK'});
          }
          if(!location.pathname.startsWith("/browse/MPREb_")){
            const seen=new WeakSet(),stack=[window.ytInitialData,...[...document.querySelectorAll('ytmusic-browse-response,ytmusic-section-list-renderer,ytmusic-carousel-shelf-renderer,ytmusic-shelf-renderer')].slice(0,40).map(x=>x.data||x.__data?.data)];
            let budget=16000;
            while(stack.length&&budget-->0&&results.length<220){
              const x=stack.pop();if(!x||typeof x!=='object'||seen.has(x))continue;seen.add(x);
              for(const k of ['musicTwoRowItemRenderer','musicResponsiveListItemRenderer','musicMultiRowListItemRenderer']){
                const d=x[k];if(!d)continue;
                const runs=d.flexColumns?.[0]?.musicResponsiveListItemFlexColumnRenderer?.text?.runs||d.title?.runs||[];
                const endpoint=d.navigationEndpoint||d.onTap||runs[0]?.navigationEndpoint||{};
                let id=endpoint.browseEndpoint?.browseId||runs[0]?.navigationEndpoint?.browseEndpoint?.browseId||'';
                if(!id&&endpoint.watchPlaylistEndpoint?.playlistId)id='VL'+endpoint.watchPlaylistEndpoint.playlistId;
                let kind=browseKind(id);if(!kind){id=d.playlistItemData?.videoId||endpoint.watchEndpoint?.videoId||runs[0]?.navigationEndpoint?.watchEndpoint?.videoId||'';if(/^[A-Za-z0-9_-]{11}$/.test(id))kind='TRACK';}
                const title=runText(d.title)||runText(d.flexColumns?.[0]?.musicResponsiveListItemFlexColumnRenderer?.text);
                const artist=runText(d.subtitle)||runText(d.flexColumns?.[1]?.musicResponsiveListItemFlexColumnRenderer?.text);
                if(kind&&title)results.push({id,title,artist,duration:-1,artwork:thumbnail(d),kind});
              }
              for(const [k,value] of Object.entries(x))if(value&&typeof value==='object'&&!/account|auth|credential|token|tracking|responseContext/i.test(k))stack.push(value);
            }
          }
          // An empty array is accepted only after a visible explicit empty-results state.
          const empty=[...document.querySelectorAll('ytmusic-message-renderer')].some(n=>/no results|couldn.t find|no playlists|no songs|nothing here|no history|no albums|no artists/i.test(n.textContent||''));
          return results.length?results:(empty?[]:null);
        })()
        """;
    static final String ARTIST_IMAGE_SCRIPT="""
        (()=>{
            const id=location.pathname.split('/').at(-1);if(!/^UC[A-Za-z0-9_-]{22}$/.test(id||''))return null;
            const valid=u=>typeof u==='string'&&/^(https:)?[/][/](lh[0-9]+[.]googleusercontent[.]com|yt3[.]ggpht[.]com|yt3[.]googleusercontent[.]com)([/]|$)/i.test(u);
            const url=u=>u.startsWith('//')?'https:'+u:u;
            const imageOf=d=>{
                const candidates=[],stack=[d],seen=new WeakSet();let budget=180;
                while(stack.length&&budget-->0){const x=stack.pop();if(!x||typeof x!=='object'||seen.has(x))continue;seen.add(x);
                    if(valid(x.url))candidates.push(x);
                    for(const [k,v] of Object.entries(x))if(v&&typeof v==='object'&&(/thumbnail|avatar|foreground|background|image/i.test(k)||Array.isArray(x)||k==='thumbnails'))stack.push(v);
                }
                candidates.sort((a,b)=>Math.abs((a.width||240)-240)-Math.abs((b.width||240)-240));
                return candidates.length?url(candidates[0].url):'';
            };
            const title=d=>d?.title?.simpleText||d?.title?.runs?.map(x=>x.text).join('')||d?.name?.simpleText||d?.name?.runs?.map(x=>x.text).join('')||'';
            const result=(image,name)=>[{id,title:(name||'Artist').trim()||'Artist',artist:'Artist',duration:-1,artwork:image,kind:'ARTIST'}];
            const selectors='ytmusic-immersive-header-renderer,ytmusic-visual-header-renderer,ytmusic-detail-header-renderer,ytmusic-responsive-header-renderer,ytmusic-header-renderer,ytmusic-editable-playlist-detail-header-renderer';
            for(const h of document.querySelectorAll(selectors)){const d=h.data||h.__data?.data||{};const image=imageOf(d)||[...h.querySelectorAll('img')].flatMap(x=>[x.currentSrc,x.src,x.getAttribute('data-src')]).filter(valid).map(url)[0]||'';
                if(image)return result(image,title(d)||h.querySelector('#title,.title')?.textContent);
            }
            // New browse pages may expose the header in response data before the DOM renders it.
            const stack=[window.ytInitialData,...[...document.querySelectorAll('ytmusic-browse-response')].map(x=>x.data||x.__data?.data)],seen=new WeakSet();let budget=2200;
            while(stack.length&&budget-->0){const x=stack.pop();if(!x||typeof x!=='object'||seen.has(x))continue;seen.add(x);
                for(const [k,v] of Object.entries(x)){if(!v||typeof v!=='object')continue;
                    if(/^music(Immersive|Visual|Detail|Responsive|Header).*HeaderRenderer$/i.test(k)||k==='musicHeaderRenderer'){const image=imageOf(v);if(image)return result(image,title(v));}
                    if(!/account|auth|credential|token|tracking|responseContext/i.test(k))stack.push(v);
                }
            }
            return null;
        })()
        """;
    // Only rows under provider-labelled trending shelves qualify; never relabel arbitrary Explore rows.
    static final String TRENDING_SCRIPT=SCRIPT.replace("for(const r of rows.slice(0,100)){","""
        for(const r of rows.slice(0,100)){
          const shelf=r.closest('ytmusic-carousel-shelf-renderer,ytmusic-shelf-renderer,ytmusic-playlist-shelf-renderer');
          const heading=shelf?.querySelector('ytmusic-carousel-shelf-basic-header-renderer #title,ytmusic-shelf-renderer > #header #title,h2,#header .title');
          if(!heading||!(/trending|viral|急上昇|トレンド|热门|熱門/i).test(heading.textContent||''))continue;
        """).replace("if(!location.pathname.startsWith(\"/browse/MPREb_\")){","if(false){");
    private final Supplier<BrowserTransport> factory;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t=new Thread(r,"Shatsu catalog search");t.setDaemon(true);return t;
    });
    private boolean closed;
    public YoutubeMusicSearch fork(){return new YoutubeMusicSearch(factory);}
    public io.github.katsuraz.shatsu.browser.AccountProbe newAccountProbe(){return new io.github.katsuraz.shatsu.browser.AccountProbe(factory);}
    private CompletableFuture<List<Hit>> active;
    private record Cached(List<Hit> hits,long at){}
    private final LinkedHashMap<String,Cached> cache=new LinkedHashMap<>(24,.75f,true);
    private BrowserTransport browser;
    public YoutubeMusicSearch(Supplier<BrowserTransport> factory){this.factory=Objects.requireNonNull(factory);}
    static String url(String query){
        String q=Objects.requireNonNull(query).strip();
        if(q.isEmpty()||q.length()>120)throw new IllegalArgumentException("enter 1–120 characters");
        return "https://music.youtube.com/search?q="+URLEncoder.encode(q,StandardCharsets.UTF_8);
    }
    @Override public synchronized CompletionStage<List<Hit>> search(String query){
        String destination;
        try{destination=url(query);}catch(RuntimeException e){return CompletableFuture.failedFuture(e);}
        return start(destination);
    }
    public synchronized CompletionStage<List<Hit>> category(String type){return start(url(switch(type){case "artists"->"popular music artists";case "playlists"->"music playlists";default->"new albums";})+"#shatsu-"+type);}
    public synchronized CompletionStage<String> artistImage(String id){if(!id.matches("UC[A-Za-z0-9_-]{22}"))return CompletableFuture.completedFuture("");return start("https://music.youtube.com/browse/"+id+"#shatsu-artist-image").thenApply(hits->hits.stream().filter(h->h.kind()==Kind.ARTIST&&h.id().equals(id)&&!h.artworkUrl().isBlank()).map(Hit::artworkUrl).findFirst().orElse(""));}
    public synchronized CompletionStage<List<Hit>> home(){return start("https://music.youtube.com/");}
    public synchronized CompletionStage<List<Hit>> charts(){return start("https://music.youtube.com/browse/FEmusic_charts");}
    public synchronized CompletionStage<List<Hit>> explore(){return start("https://music.youtube.com/explore");}
    public synchronized CompletionStage<List<Hit>> account(String section){return switch(section){case "HISTORY"->start("https://music.youtube.com/history");case "LIKED"->start("https://music.youtube.com/playlist?list=LM");case "MY_PLAYLISTS"->start("https://music.youtube.com/library/playlists");case "MY_ARTISTS"->start("https://music.youtube.com/library/artists");case "MY_ALBUMS"->start("https://music.youtube.com/library/albums");case "MY_SONGS"->start("https://music.youtube.com/library/songs");case "SUBSCRIPTIONS"->start("https://music.youtube.com/library/subscriptions");default->CompletableFuture.failedFuture(new IllegalArgumentException("account section"));};}
    public synchronized void invalidate(){cache.clear();if(active!=null){var old=active;active=null;old.cancel(false);if(browser!=null)browser.close();}}
    private static boolean personal(String url){return url.endsWith("/history")||url.contains("/library/")||url.endsWith("list=LM");}
    private long accountRevision=-1;
    static boolean browseId(String id){return id!=null&&(id.matches("UC[A-Za-z0-9_-]{22}")||id.matches("MPREb_[A-Za-z0-9_-]{3,100}")||(id.equals("VLLM")||id.matches("VL[A-Za-z0-9_-]{10,120}")));}
    @Override public synchronized CompletionStage<List<Hit>> browse(String id){
        if(!browseId(id))return CompletableFuture.failedFuture(new IllegalArgumentException("Invalid browse id"));
        return start(id.startsWith("VL")?"https://music.youtube.com/playlist?list="+id.substring(2):"https://music.youtube.com/browse/"+id);
    }
    private String activeDestination="";
    private CompletionStage<List<Hit>> start(String destination){
        if(closed)return CompletableFuture.failedFuture(new IllegalStateException("search unavailable"));
        long revision=io.github.katsuraz.shatsu.browser.AccountProfile.librarySession();if(revision!=accountRevision){cache.clear();accountRevision=revision;}
        if(active!=null&&destination.equals(activeDestination)&&!active.isDone())return active;
        if(active!=null){active.cancel(false);if(browser!=null)browser.close();}
        var cached=cache.get(destination);if(cached!=null&&System.nanoTime()-cached.at()<120_000_000_000L){active=null;return CompletableFuture.completedFuture(cached.hits());}
        CompletableFuture<List<Hit>> result=new CompletableFuture<>();
        active=result;activeDestination=destination;
        try{worker.execute(()->run(destination,result));}
        catch(RejectedExecutionException e){active=null;result.completeExceptionally(e);}
        return result;
    }
    private void run(String url,CompletableFuture<List<Hit>> result){
        BrowserTransport b=null;
        List<Hit> hits=null;
        Exception error=null;
        try{
            synchronized(this){
                if(closed||result.isCancelled()||active!=result)throw new IllegalStateException("search superseded");
                b=factory.get();browser=b;
            }
            long profileEpoch=io.github.katsuraz.shatsu.browser.AccountProfile.epoch();
            String category=url.contains("#shatsu-")?url.substring(url.indexOf("#shatsu-")+8):"";String destination=url.split("#",2)[0];
            b.open(destination).toCompletableFuture().get(25,TimeUnit.SECONDS);
            long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(15);
            while(System.nanoTime()<deadline && !result.isCancelled()){
                try {
                    if(!category.isEmpty()&&!category.equals("artist-image")){String filter="(async()=>{const chip=[...document.querySelectorAll('ytmusic-chip-cloud-chip-renderer,yt-chip-cloud-chip-renderer')].find(x=>(x.textContent||'').trim().toLowerCase()==='"+category+"');if(chip&&!window.__shatsuFilterApplied){window.__shatsuFilterApplied=true;chip.click();await new Promise(r=>setTimeout(r,650));return true;}return false;})()";b.evaluate(filter).toCompletableFuture().get(3,TimeUnit.SECONDS);}
                    JsonElement value=b.evaluate(category.equals("artist-image")?ARTIST_IMAGE_SCRIPT:url.equals("https://music.youtube.com/explore")?TRENDING_SCRIPT:SCRIPT).toCompletableFuture().get(3,TimeUnit.SECONDS);
                    if(value!=null&&value.isJsonArray()){
                        List<Hit> parsed=parse(value);if(category.equals("artist-image"))parsed=parsed.stream().filter(h->h.kind()==Kind.ARTIST&&destination.endsWith("/"+h.id())&&!h.artworkUrl().isBlank()).toList();else if(!category.isEmpty())parsed=parsed.stream().filter(h->switch(category){case "artists"->h.kind()==Kind.ARTIST;case "playlists"->h.kind()==Kind.PLAYLIST;default->h.kind()==Kind.ALBUM;}).toList();
                        if(!parsed.isEmpty()||value.getAsJsonArray().isEmpty()){if((url.equals("https://music.youtube.com/")||personal(url))&&!result.isCancelled()){try{var account=b.evaluate(io.github.katsuraz.shatsu.browser.AccountProfile.DETAIL_SCRIPT).toCompletableFuture().get(3,TimeUnit.SECONDS);if(!result.isCancelled())io.github.katsuraz.shatsu.browser.AccountProfile.observe(io.github.katsuraz.shatsu.browser.AccountProfile.Source.CATALOG,account,profileEpoch);if(personal(url)&&(profileEpoch!=io.github.katsuraz.shatsu.browser.AccountProfile.epoch()||account==null||!account.isJsonObject()||!account.getAsJsonObject().has("state")||!"SIGNED_IN".equals(account.getAsJsonObject().get("state").getAsString())))throw new IllegalStateException("Account not verified");}catch(Exception ex){if(personal(url))throw new IllegalStateException("Account not verified in catalog browser",ex);}}hits=parsed;break;}
                    }
                } catch(ExecutionException | TimeoutException transientFailure) {
                    // DevTools may be temporarily unavailable until the first page is ready.
                }
                Thread.sleep(category.equals("artist-image")?300:500);
            }
            if(hits==null)throw new TimeoutException("search results unavailable; retry");
        }catch(Exception e){error=e;}
        finally{
            synchronized(this){
                if(browser==b)browser=null;
                if(active==result){active=null;if(hits!=null&&!result.isCancelled()&&!personal(url)&&!url.contains("/playlist?")&&!url.contains("#shatsu-artist-image")){cache.put(url,new Cached(hits,System.nanoTime()));while(cache.size()>24)cache.remove(cache.keySet().iterator().next());}}
            }
            if(b!=null)try{b.close();}catch(RuntimeException ignored){}
        }
        if(error!=null)result.completeExceptionally(error);else result.complete(hits);
    }
    static List<Hit> parse(JsonElement value){
        Map<String,Hit> hits=new LinkedHashMap<>();
        for(JsonElement row:value.getAsJsonArray()){
            if(hits.size()>=100&&!row.isJsonObject())continue;
            try{
                JsonObject o=row.getAsJsonObject();
                String id=o.get("id").getAsString();
                String type=o.get("kind").getAsString();boolean browse="ARTIST".equals(type)||"ALBUM".equals(type)||"PLAYLIST".equals(type);
                if(browse?(!browseId(id)||("ARTIST".equals(type)!=id.startsWith("UC"))||("PLAYLIST".equals(type)!=id.startsWith("VL"))):!id.matches("[A-Za-z0-9_-]{11}"))continue;
                String title=limit(o.get("title").getAsString());
                if(title.isBlank())continue;
                String artist=limit(o.get("artist").getAsString());
                long duration=o.get("duration").getAsLong();
                if(duration < -1 || duration > 86400000)duration=-1;
                String art=safeArtwork(o.get("artwork").getAsString());
                Kind kind=browse?Kind.valueOf(type):"VIDEO".equals(type)?Kind.VIDEO:Kind.TRACK;
                if(hits.size()>=100&&!hits.containsKey(id))continue;var hit=new Hit("youtube_music",id,kind,title,artist,duration,art);hits.merge(id,hit,(a,b)->a.artworkUrl().isBlank()&&!b.artworkUrl().isBlank()?b:a);
            }catch(RuntimeException ignored){}
        }
        return List.copyOf(hits.values());
    }
    private static String limit(String s){
        s=s.replaceAll("[\\p{Cntrl}]"," ").strip();
        return s.length()>300?s.substring(0,300):s;
    }
    static String safeArtwork(String s){return io.github.katsuraz.shatsu.artwork.Artwork.allowed(s);}
    @Override public synchronized void close(){
        closed=true;
        if(active!=null)active.cancel(false);
        cache.clear();worker.shutdownNow();
        if(browser!=null)browser.close();
    }
}
