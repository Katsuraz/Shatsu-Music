package io.github.katsuraz.shatsu.search;
import com.google.gson.*;
import java.util.*;
import io.github.katsuraz.shatsu.library.MusicLibrary;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;
import static io.github.katsuraz.shatsu.search.MusicSearch.*;
public final class DiscoverySelfTest {
    public static void main(String[] args){
        var ranked=DiscoveryService.rank("la",List.of("Ella","Laufey","laufey","Lana Del Rey","Jazz"),8);
        if(!ranked.equals(List.of("Laufey","Lana Del Rey","Ella")))throw new AssertionError("rank");
        var suggestions=DiscoveryService.parsePredictions(JsonParser.parseString("[\"la\",[\"laufey\",\"la\",\"lana del rey\",\"laufey\",5]]"),"la");
        if(!suggestions.equals(List.of("laufey","lana del rey")))throw new AssertionError("parse");
        if(!DiscoveryService.parsePredictions(JsonParser.parseString("[\"old\",[\"x\"]]"),"new").isEmpty())throw new AssertionError("stale");
        var t=new Track("youtube_music","aaaaaaaaaaa","A","Artist",1000);
        var h=new Hit("youtube_music","bbbbbbbbbbb",Kind.TRACK,"B","Artist",1000,"");
        var v=new MusicLibrary.View(true,false,List.of(new MusicLibrary.Entry(t,0)),List.of(t));
        var list=DiscoveryService.recommendations(List.of(new QueueEntry("a",t)),List.of(h,h),v,"aaaaaaaaaaa");
        if(!list.equals(List.of(h)))throw new AssertionError("exclude current and duplicates");
        if(!DiscoveryService.rank("bey song",List.of("Beyoncé new song","Other"),8).equals(List.of("Beyoncé new song")))throw new AssertionError("multi token predictions");
        var mix=DiscoveryService.mixTracks(List.of(h,h),t.id(),20);if(mix.size()!=1||!mix.getFirst().id().equals(h.id()))throw new AssertionError("recommended queue");
        if(!DiscoveryService.shelf(DiscoveryService.Shelf.HITS,List.of(),List.of(),List.of(h,h),List.of()).equals(List.of(h)))throw new AssertionError("chart category");
        if(!DiscoveryService.shelf(DiscoveryService.Shelf.ARTISTS,List.of(),List.of(h),List.of(),List.of()).isEmpty())throw new AssertionError("artist category excludes songs");
        io.github.katsuraz.shatsu.browser.AccountProfile.observe(JsonParser.parseString("{\"state\":\"SIGNED_IN\",\"name\":\"Example\",\"avatar\":\"\"}"));if(io.github.katsuraz.shatsu.browser.AccountProfile.view().state()!=io.github.katsuraz.shatsu.browser.AccountProfile.State.SIGNED_IN)throw new AssertionError("account evidence");
        var AP=io.github.katsuraz.shatsu.browser.AccountProfile.view();long epoch=io.github.katsuraz.shatsu.browser.AccountProfile.epoch();
        io.github.katsuraz.shatsu.browser.AccountProfile.refreshRequested();
        if(io.github.katsuraz.shatsu.browser.AccountProfile.observe(io.github.katsuraz.shatsu.browser.AccountProfile.Source.PLAYBACK,JsonParser.parseString("{\"state\":\"SIGNED_IN\",\"name\":\"Example\",\"avatar\":\"\"}"),epoch))throw new AssertionError("stale account evidence");
        if(io.github.katsuraz.shatsu.browser.AccountProfile.source(io.github.katsuraz.shatsu.browser.AccountProfile.Source.PLAYBACK).state()!=io.github.katsuraz.shatsu.browser.AccountProfile.State.UNKNOWN)throw new AssertionError("unverified player");
        long session=io.github.katsuraz.shatsu.browser.AccountProfile.librarySession();io.github.katsuraz.shatsu.browser.AccountProfile.refreshRequested();if(io.github.katsuraz.shatsu.browser.AccountProfile.librarySession()<=session)throw new AssertionError("private collection generation");if(!DiscoveryService.personal(DiscoveryService.Shelf.MY_SONGS)||!DiscoveryService.personal(DiscoveryService.Shelf.SUBSCRIPTIONS))throw new AssertionError("personal categories");
        var home=DiscoveryService.sectionsFor(List.of(h,h),v,List.of(),List.of(),List.of(),List.of(h),true);if(home.size()!=4||!home.getFirst().label().equals("Recommended for you")||home.getFirst().items().size()!=1||!home.get(1).label().equals("Recently played")||!home.getLast().label().equals("Popular music search"))throw new AssertionError("home sections and honest fallback");
        String artistId="UCabcdefghijklmnopqrstuv",bad="https://yt3.googleusercontent.com/old",fresh="https://yt3.googleusercontent.com/new";
        JsonArray artistResult=new JsonArray();JsonObject artistRow=new JsonObject();artistRow.addProperty("id",artistId);artistRow.addProperty("title","Example artist");artistRow.addProperty("artist","Artist");artistRow.addProperty("kind","ARTIST");artistRow.addProperty("duration",-1);artistRow.addProperty("artwork",fresh);artistResult.add(artistRow);
        try(var discovery=new DiscoveryService(new YoutubeMusicSearch(()->new io.github.katsuraz.shatsu.browser.BrowserTransport(){
            public java.util.concurrent.CompletionStage<Void> open(String url){return java.util.concurrent.CompletableFuture.completedFuture(null);}
            public java.util.concurrent.CompletionStage<JsonElement> evaluate(String script){return java.util.concurrent.CompletableFuture.completedFuture(artistResult);}
            public void close(){}
        }))){if(!discovery.artistCover(artistId,bad,false).equals(bad))throw new AssertionError("catalog thumbnail");discovery.artistCover(artistId,bad,true);long deadline=System.nanoTime()+3_000_000_000L;String recovered="";while(System.nanoTime()<deadline){recovered=discovery.artistCover(artistId,bad,false);if(fresh.equals(recovered))break;try{Thread.sleep(10);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new AssertionError(e);}}if(!fresh.equals(recovered))throw new AssertionError("artist thumbnail recovery");if(!discovery.artistCover("../bad",bad,false).isEmpty())throw new AssertionError("invalid artist ID");}
        var moodQueries=new HashSet<String>();for(var mood:DiscoveryService.Mood.values())if(mood.label().isBlank()||mood.query().isBlank()||!moodQueries.add(mood.query()))throw new AssertionError("mood search shortcuts");
        var artHit=new Hit("youtube_music",h.id(),Kind.TRACK,h.title(),h.artist(),h.durationMs(),"https://i.ytimg.com/vi/bbbbbbbbbbb/hqdefault.jpg");
        var merged=DiscoveryService.recommendations(List.of(),List.of(h,artHit),v,t.id());if(merged.size()!=1||!merged.getFirst().artworkUrl().equals(artHit.artworkUrl()))throw new AssertionError("recommendations prefer available artwork and deduplicate before ranking");
        System.out.println("Shatsu discovery self-test passed");
    }
}
