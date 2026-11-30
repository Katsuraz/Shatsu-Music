package io.github.katsuraz.shatsu.library;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;
public final class LibrarySelfTest {
    private static int checks;
    static void check(boolean b){if(!b)throw new AssertionError("library assertion "+(checks+1));checks++;}
    static final Track A=new Track("youtube_music","aaaaaaaaaaa","A","Artist",10000);
    static final Track B=new Track("youtube_music","bbbbbbbbbbb","B","Artist",10000);
    static Snapshot snap(long gen,long seq,String occurrence,Track t,Status status){
        return new Snapshot(gen,seq,t,occurrence,status,10,50,0,List.of(),"",Set.of(),0);
    }
    public static void main(String[] args)throws Exception{
        Path dir=Files.createTempDirectory("shatsu-library-test"),path=dir.resolve("library.json");
        try{
            try(var l=new MusicLibrary(path)){
                l.loaded().toCompletableFuture().get(5,TimeUnit.SECONDS);check(l.view().ready());
                l.observe(snap(1,1,"1",A,Status.PAUSED));check(l.view().history().isEmpty());
                l.observe(snap(1,2,"1",A,Status.PLAYING));l.observe(snap(1,3,"1",A,Status.PLAYING));check(l.view().history().size()==1);
                l.observe(snap(1,4,"2",B,Status.PLAYING));check(l.view().history().get(0).track().equals(B));
                l.observe(snap(1,3,"1",A,Status.PLAYING));check(l.view().history().size()==2);
                l.observe(snap(2,1,"1",A,Status.PLAYING));check(l.view().history().size()==3);
                check(l.toggleFavorite(A)&&l.isFavorite(A));check(l.toggleFavorite(B)&&l.isFavorite(B));check(l.toggleFavorite(B)&&!l.isFavorite(B));
            }
            check(Files.exists(path));
            String playlist;
            try(var l=new MusicLibrary(path)){
                l.loaded().toCompletableFuture().get(5,TimeUnit.SECONDS);check(l.view().playlists().isEmpty());
                playlist=l.createPlaylist("Late night").orElseThrow();check(l.createPlaylist("late NIGHT").isEmpty());
                check(l.addToPlaylist(playlist,A)&&!l.addToPlaylist(playlist,A));check(l.addToPlaylist(playlist,B));
            }
            try(var l=new MusicLibrary(path)){
                l.loaded().toCompletableFuture().get(5,TimeUnit.SECONDS);
                check(l.view().history().size()==3&&l.view().history().get(0).track().equals(A));
                check(l.view().favorites().equals(List.of(A)));
                check(l.playlist(playlist).orElseThrow().tracks().equals(List.of(A,B)));check(l.moveTrack(playlist,List.of(A,B),0,1));check(!l.moveTrack(playlist,List.of(A,B),0,1));check(l.playlist(playlist).orElseThrow().tracks().equals(List.of(B,A)));l.exportPlaylist(playlist);
                check(l.removeFromPlaylist(playlist,A));check(l.deletePlaylist(playlist));
            }
            Path exported=dir.resolve("playlist-export.json"),incoming=dir.resolve("playlist-import.json");check(Files.exists(exported));String shared=Files.readString(exported);check(shared.contains("\"history\":[]")&&shared.contains("\"favorites\":[]"));Files.copy(exported,incoming);
            try(var l=new MusicLibrary(path)){l.loaded().toCompletableFuture().get(5,TimeUnit.SECONDS);l.importPlaylist();for(int i=0;i<100&&l.transferStatus().startsWith("Importing");i++)Thread.sleep(10);check(l.view().playlists().size()==1&&l.view().playlists().getFirst().tracks().equals(List.of(B,A)));l.importPlaylist();for(int i=0;i<100&&l.transferStatus().startsWith("Importing");i++)Thread.sleep(10);check(l.view().playlists().size()==2&&l.view().playlists().get(1).name().equals("Late night (2)"));}
            Files.deleteIfExists(exported);Files.deleteIfExists(incoming);
            String invalid="{\"version\":999}";Files.writeString(path,invalid);
            try(var l=new MusicLibrary(path)){
                try{l.loaded().toCompletableFuture().get(5,TimeUnit.SECONDS);throw new AssertionError("invalid file");}catch(ExecutionException expected){checks++;}
                check(!l.view().ready()&&!l.toggleFavorite(A));
            }
            check(Files.readString(path).equals(invalid));
            System.out.println("Shatsu library self-test: "+checks+" assertions passed");
        }finally{Files.deleteIfExists(path);Files.deleteIfExists(dir);}
    }
}
