package io.github.katsuraz.shatsu.lyrics;
import java.util.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.*;
import java.util.concurrent.*;
/** User-supplied sidecars, never generated or fetched translations. One worker; no render-thread IO. */
final class LyricVariants implements AutoCloseable {
    enum Kind { ORIGINAL, TRANSLATION, ROMANIZED }
    private final Path root;
    private final ExecutorService worker=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Shatsu lyric variants");t.setDaemon(true);return t;});
    private record Result(LyricsService.View original,LyricsService.View translation,LyricsService.View romanized){}
    private volatile Result result;private LyricsService.View requested;private Future<?> pending;private boolean closed;
    LyricVariants(Path root){this.root=root;}
    static List<LrcLyrics.Line> align(List<LrcLyrics.Line> original,List<LrcLyrics.Line> supplied){
        if(original.isEmpty()||supplied.isEmpty())return List.of();
        var byTime=new HashMap<Long,LrcLyrics.Line>();var ambiguous=new HashSet<Long>();
        for(var l:supplied){if(byTime.putIfAbsent(l.atMs(),l)!=null)ambiguous.add(l.atMs());}
        var counts=new HashMap<Long,Integer>();for(var l:original)counts.merge(l.atMs(),1,Integer::sum);
        var out=new ArrayList<LrcLyrics.Line>();boolean matched=false;
        for(var l:original){var other=byTime.get(l.atMs());if(!l.text().isBlank()&&other!=null&&!other.text().isBlank()&&!ambiguous.contains(l.atMs())&&counts.get(l.atMs())==1){out.add(other);matched=true;}else out.add(l);}
        return matched?List.copyOf(out):List.of();
    }
    static String filename(String trackKey,Kind kind){if(kind==Kind.ORIGINAL)return "";String base;if(trackKey.matches("youtube_music:[A-Za-z0-9_-]{11}"))base=trackKey.substring(14);else if(trackKey.matches("local_audio:[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"))base="local-"+trackKey.substring(12);else return "";return base+(kind==Kind.TRANSLATION?".translation.lrc":".romanized.lrc");}
    private LyricsService.View load(LyricsService.View original,Kind kind){
        String name=filename(original.trackKey(),kind);if(root==null||name.isEmpty())return null;
        Path p=root.resolve(name);try{if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))return null;byte[] bytes;try(var in=Files.newInputStream(p,LinkOption.NOFOLLOW_LINKS)){bytes=in.readNBytes(256001);}if(bytes.length>256000)return null;String text=new String(bytes,StandardCharsets.UTF_8);if(text.startsWith("\ufeff"))text=text.substring(1);var aligned=align(original.lines(),LrcLyrics.parse(text));return aligned.isEmpty()?null:new LyricsService.View(original.trackKey(),original.state(),aligned,original.plain(),kind==Kind.TRANSLATION?"Local translation (original fallback)":"Local romanization (original fallback)");}catch(IOException|RuntimeException e){return null;}
    }
    synchronized void observe(LyricsService.View view){if(closed||requested==view)return;requested=view;result=null;if(pending!=null)pending.cancel(true);if(root==null||view.state()!=LyricsService.State.SYNCED)return;pending=worker.submit(()->{var t=load(view,Kind.TRANSLATION);var r=load(view,Kind.ROMANIZED);synchronized(this){if(!closed&&requested==view)result=new Result(view,t,r);}});}
    LyricsService.View display(LyricsService.View original,int mode){if(mode==0)return original;var r=result;if(r==null||r.original()!=original)return original;var v=mode==1?r.translation():r.romanized();return v==null?original:v;}
    synchronized void invalidate(){requested=null;result=null;if(pending!=null)pending.cancel(true);}
    @Override public synchronized void close(){closed=true;invalidate();worker.shutdownNow();}
}
