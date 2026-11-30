package io.github.katsuraz.shatsu.providers.local;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
/** Small, versioned local playback preferences; all IO ordered off the render thread. */
public final class LocalPreferences {
    public record Values(LocalEqualizer.Options effects,int crossfadeMs,boolean folder,boolean shuffle,LocalQueue.Repeat repeat){
        public Values(LocalEqualizer.Options effects,int crossfadeMs,boolean folder){this(effects,crossfadeMs,folder,false,LocalQueue.Repeat.OFF);}
        public Values{Objects.requireNonNull(effects);Objects.requireNonNull(repeat);if(!Set.of(0,2000,4000,6000,10000).contains(crossfadeMs))throw new IllegalArgumentException("Crossfade");}
    }
    public static final Values DEFAULT=new Values(LocalEqualizer.DEFAULT,0,true);
    private static final ExecutorService IO=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Shatsu local preferences");t.setDaemon(true);return t;});
    private LocalPreferences(){}
    private static boolean bool(String s)throws IOException{if("true".equals(s))return true;if("false".equals(s))return false;throw new IOException("Invalid boolean");}
    public static Values read(Path p)throws IOException{
        if(!Files.exists(p))return DEFAULT;
        if(!Files.isRegularFile(p,LinkOption.NOFOLLOW_LINKS))throw new IOException("Invalid preferences");
        byte[] raw;try(var in=Files.newInputStream(p)){raw=in.readNBytes(1025);}if(raw.length>1024)throw new IOException("Preferences too large");
        var rows=new String(raw,StandardCharsets.UTF_8).lines().toList();
        boolean v1=rows.size()==5&&rows.get(0).equals("SHATSU_LOCAL_PREFS_1");boolean v2=rows.size()==7&&rows.get(0).equals("SHATSU_LOCAL_PREFS_2");if(!v1&&!v2)throw new IOException("Invalid preferences");
        try{return new Values(new LocalEqualizer.Options(LocalEqualizer.Preset.valueOf(rows.get(1)),bool(rows.get(2))),Integer.parseInt(rows.get(3)),bool(rows.get(4)),v2&&bool(rows.get(5)),v2?LocalQueue.Repeat.valueOf(rows.get(6)):LocalQueue.Repeat.OFF);}
        catch(IllegalArgumentException e){throw new IOException("Invalid preferences",e);}
    }
    public static void write(Path p,Values v)throws IOException{
        read(p); // never overwrite an unrecognized or corrupt file
        Path parent=p.toAbsolutePath().getParent();Files.createDirectories(parent);Path tmp=Files.createTempFile(parent,"local-prefs-",".tmp");
        try{Files.writeString(tmp,"SHATSU_LOCAL_PREFS_2\n"+v.effects().preset().name()+"\n"+v.effects().normalize()+"\n"+v.crossfadeMs()+"\n"+v.folder()+"\n"+v.shuffle()+"\n"+v.repeat().name()+"\n",StandardCharsets.UTF_8);
            try{Files.move(tmp,p,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}catch(AtomicMoveNotSupportedException e){Files.move(tmp,p,StandardCopyOption.REPLACE_EXISTING);}
        }finally{Files.deleteIfExists(tmp);}
    }
    public static CompletableFuture<Values> load(Path p){return CompletableFuture.supplyAsync(()->{try{return read(p);}catch(IOException e){throw new CompletionException(e);}},IO);}
    public static CompletableFuture<Void> save(Path p,Values v){return CompletableFuture.runAsync(()->{try{write(p,v);}catch(IOException e){throw new CompletionException(e);}},IO);}
}
