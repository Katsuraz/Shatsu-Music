package io.github.katsuraz.shatsu.search;

import com.google.gson.*;
import io.github.katsuraz.shatsu.browser.BrowserTransport;
import java.util.concurrent.*;
import java.util.List;

public final class SearchSelfTest {
    static int count;
    static void check(boolean b){if(!b)throw new AssertionError("search assertion "+(count+1));count++;}
    public static void main(String[] args)throws Exception{
        String url=YoutubeMusicSearch.url("Laufey & café");
        check(url.equals("https://music.youtube.com/search?q=Laufey+%26+caf%C3%A9"));
        check(!YoutubeMusicSearch.url("a#b").contains("#"));
        try{YoutubeMusicSearch.url("  ");throw new AssertionError();}catch(IllegalArgumentException ok){count++;}
        check(YoutubeMusicSearch.safeArtwork("https://i.ytimg.com/vi/a/default.jpg").length()>0);
        check(YoutubeMusicSearch.safeArtwork("https://lh3.googleusercontent.com/a").length()>0);
        check(YoutubeMusicSearch.safeArtwork("https://i.ytimg.com.evil.example/a").isEmpty());
        check(YoutubeMusicSearch.safeArtwork("https://i.ytimg.com@evil.example/a").isEmpty());
        JsonArray data=new JsonArray();
        for(String id:List.of("abcdefghijk","abcdefghijk","invalid","12345678901")){
            JsonObject o=new JsonObject();o.addProperty("id",id);o.addProperty("title","Song "+id);
            o.addProperty("artist","Artist");o.addProperty("duration",123000);
            o.addProperty("artwork","https://i.ytimg.com/a");o.addProperty("kind","TRACK");data.add(o);
        }
        check(YoutubeMusicSearch.parse(data).size()==2);
        check(YoutubeMusicSearch.parse(data).getFirst().durationMs()==123000);
        check(YoutubeMusicSearch.parse(data).getFirst().provider().equals("youtube_music"));
        check(YoutubeMusicSearch.browseId("UCabcdefghijklmnopqrstuv"));check(YoutubeMusicSearch.browseId("MPREb_abc123"));check(!YoutubeMusicSearch.browseId("../watch"));check(YoutubeMusicSearch.browseId("VLLM"));
        class Fake implements BrowserTransport{
            volatile boolean closed;String destination;int evaluations;
            public CompletionStage<Void> open(String u){destination=u;return CompletableFuture.completedFuture(null);}
            public CompletionStage<JsonElement> evaluate(String s){evaluations++;return CompletableFuture.completedFuture(s.equals(io.github.katsuraz.shatsu.browser.AccountProfile.DETAIL_SCRIPT)?JsonParser.parseString("{\"state\":\"GUEST\",\"name\":\"\",\"avatar\":\"\"}"):data);}
            public void close(){closed=true;}
        }
        Fake fake=new Fake();
        try(YoutubeMusicSearch search=new YoutubeMusicSearch(()->fake)){
            var result=search.search("Song").toCompletableFuture().get(3,TimeUnit.SECONDS);
            check(result.size()==2);check(fake.destination.endsWith("q=Song"));check(fake.evaluations==1);check(fake.closed);
        }
        JsonArray artists=new JsonArray();
        String artistId="UCabcdefghijklmnopqrstuv";JsonObject artistBlank=new JsonObject();
        artistBlank.addProperty("id",artistId);artistBlank.addProperty("title","Artist");artistBlank.addProperty("artist","Artist");artistBlank.addProperty("duration",-1);artistBlank.addProperty("artwork","");artistBlank.addProperty("kind","ARTIST");artists.add(artistBlank);
        JsonObject artistImage=artistBlank.deepCopy();artistImage.addProperty("artwork","//yt3.googleusercontent.com/avatar");artists.add(artistImage);
        check(YoutubeMusicSearch.parse(artists).size()==1);
        check(YoutubeMusicSearch.parse(artists).getFirst().artworkUrl().equals("https://yt3.googleusercontent.com/avatar"));
        java.util.concurrent.atomic.AtomicInteger artistVisits=new java.util.concurrent.atomic.AtomicInteger();
        try(YoutubeMusicSearch catalog=new YoutubeMusicSearch(()->new BrowserTransport(){
            public CompletionStage<Void> open(String u){artistVisits.incrementAndGet();return CompletableFuture.completedFuture(null);}
            public CompletionStage<JsonElement> evaluate(String script){check(script.equals(YoutubeMusicSearch.ARTIST_IMAGE_SCRIPT));return CompletableFuture.completedFuture(artists);}
            public void close(){}
        })){check(catalog.artistImage(artistId).toCompletableFuture().get(3,TimeUnit.SECONDS).equals("https://yt3.googleusercontent.com/avatar"));check(catalog.artistImage(artistId).toCompletableFuture().get(3,TimeUnit.SECONDS).equals("https://yt3.googleusercontent.com/avatar"));check(artistVisits.get()==2);}
        Fake home=new Fake();try(YoutubeMusicSearch search=new YoutubeMusicSearch(()->home)){
            check(search.home().toCompletableFuture().get(3,TimeUnit.SECONDS).size()==2);check(home.evaluations==2);check(home.closed);check(io.github.katsuraz.shatsu.browser.AccountProfile.view().state()==io.github.katsuraz.shatsu.browser.AccountProfile.State.GUEST);
        }
        Fake privatePage=new Fake();try(YoutubeMusicSearch search=new YoutubeMusicSearch(()->privatePage)){try{search.account("HISTORY").toCompletableFuture().get(3,TimeUnit.SECONDS);throw new AssertionError("guest history accepted");}catch(ExecutionException expected){count++;}check(privatePage.destination.endsWith("/history"));}
        check(io.github.katsuraz.shatsu.browser.YoutubeLinks.videoId("https://music.youtube.com/watch?v=abcdefghijk").equals("abcdefghijk"));
        check(io.github.katsuraz.shatsu.browser.YoutubeLinks.videoId("https://youtu.be/abcdefghijk").equals("abcdefghijk"));
        check(io.github.katsuraz.shatsu.browser.YoutubeLinks.videoId("https://music.youtube.com.evil.test/watch?v=abcdefghijk").isEmpty());
        check(io.github.katsuraz.shatsu.browser.YoutubeLinks.videoId("https://music.youtube.com/watch?v=abcdefghijk&v=12345678901").isEmpty());
        var guest=JsonParser.parseString("{\"state\":\"GUEST\",\"name\":\"\",\"avatar\":\"\"}");var signed=JsonParser.parseString("{\"state\":\"SIGNED_IN\",\"name\":\"Test\",\"avatar\":\"\"}");
        long epoch=io.github.katsuraz.shatsu.browser.AccountProfile.epoch();long session=io.github.katsuraz.shatsu.browser.AccountProfile.librarySession();
        check(io.github.katsuraz.shatsu.browser.AccountProfile.observe(io.github.katsuraz.shatsu.browser.AccountProfile.Source.BROWSER,signed,epoch));
        check(io.github.katsuraz.shatsu.browser.AccountProfile.librarySession()>session);
        check(io.github.katsuraz.shatsu.browser.AccountProfile.source(io.github.katsuraz.shatsu.browser.AccountProfile.Source.CATALOG).state()==io.github.katsuraz.shatsu.browser.AccountProfile.State.UNKNOWN);
        check(!io.github.katsuraz.shatsu.browser.AccountProfile.observe(io.github.katsuraz.shatsu.browser.AccountProfile.Source.CATALOG,guest,epoch));
        check(io.github.katsuraz.shatsu.browser.AccountProfile.view().state()==io.github.katsuraz.shatsu.browser.AccountProfile.State.SIGNED_IN);
        long currentEpoch=io.github.katsuraz.shatsu.browser.AccountProfile.epoch();
        check(io.github.katsuraz.shatsu.browser.AccountProfile.observe(io.github.katsuraz.shatsu.browser.AccountProfile.Source.CATALOG,signed,currentEpoch));
        check(io.github.katsuraz.shatsu.browser.AccountProfile.observe(io.github.katsuraz.shatsu.browser.AccountProfile.Source.PLAYBACK,signed,currentEpoch));
        long privateSession=io.github.katsuraz.shatsu.browser.AccountProfile.librarySession();
        check(io.github.katsuraz.shatsu.browser.AccountProfile.observe(io.github.katsuraz.shatsu.browser.AccountProfile.Source.CATALOG,guest,currentEpoch));
        check(io.github.katsuraz.shatsu.browser.AccountProfile.librarySession()>privateSession);
        check(io.github.katsuraz.shatsu.browser.AccountProfile.source(io.github.katsuraz.shatsu.browser.AccountProfile.Source.PLAYBACK).state()==io.github.katsuraz.shatsu.browser.AccountProfile.State.UNKNOWN);
        System.out.println("Shatsu search self-test: "+count+" assertions passed");
    }
}
