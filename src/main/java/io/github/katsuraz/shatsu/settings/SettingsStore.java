package io.github.katsuraz.shatsu.settings;

import com.google.gson.*;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import io.github.katsuraz.shatsu.lyrics.AlbumSync;
import io.github.katsuraz.shatsu.audio.AcousticProfile;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.io.*;

public final class SettingsStore implements AutoCloseable {
    public record Settings(int version,LyricDisplay.Preferences lyrics,boolean filter,boolean predictions,AcousticProfile.Preset audio,boolean mediaCompatible,AlbumSync.Preferences albumSync){
        public Settings { if(albumSync==null)albumSync=AlbumSync.DEFAULT; }
        public Settings(int version,LyricDisplay.Preferences lyrics,boolean filter,boolean predictions,AcousticProfile.Preset audio,boolean mediaCompatible){this(version,lyrics,filter,predictions,audio,mediaCompatible,AlbumSync.DEFAULT);}
        public Settings(int version,LyricDisplay.Preferences lyrics,boolean filter,boolean predictions,AcousticProfile.Preset audio){this(version,lyrics,filter,predictions,audio,false);}
    }
    private static final Gson GSON=new GsonBuilder().setPrettyPrinting().create();
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger("Shatsu");
    private final Path path;
    private final ScheduledThreadPoolExecutor worker=new ScheduledThreadPoolExecutor(1,r->{Thread t=new Thread(r,"Shatsu settings");t.setDaemon(true);return t;});
    private Settings last,desired;private boolean valid=true,closed;
    private ScheduledFuture<?> pending;
    public SettingsStore(Path path){this.path=path.toAbsolutePath();worker.setRemoveOnCancelPolicy(true);}
    public synchronized Settings load(Settings defaults){
        last=defaults;
        if(!Files.exists(path))return defaults;
        try{
            byte[] bytes;try(InputStream in=Files.newInputStream(path)){bytes=in.readNBytes(16385);}
            if(bytes.length>16384)throw new IOException("settings too large");
            JsonObject json=JsonParser.parseString(new String(bytes,StandardCharsets.UTF_8)).getAsJsonObject();
            if(json.get("version").getAsInt()!=1)throw new IOException("settings version");
            Settings s=GSON.fromJson(json,Settings.class);
            if(s.lyrics()==null||s.lyrics().mode()==null||s.audio()==null||!json.has("filter")||!json.has("predictions"))throw new IOException("incomplete settings");
            last=s;return s;
        }catch(Exception e){valid=false;LOG.warn("Shatsu settings invalid; original file preserved");return defaults;}
    }
    public synchronized void observe(Settings s){
        if(closed||!valid||s.equals(desired)||desired==null&&s.equals(last))return;
        desired=s;if(pending==null)pending=worker.schedule(this::save,500,TimeUnit.MILLISECONDS);
    }
    private void save(){
        Settings value;
        synchronized(this){pending=null;value=desired;if(!valid||value==null||value.equals(last))return;}
        Path tmp=null;
        try{
            Files.createDirectories(path.getParent());tmp=Files.createTempFile(path.getParent(),"settings-", ".tmp");
            byte[] bytes=GSON.toJson(value).getBytes(StandardCharsets.UTF_8);if(bytes.length>16384)throw new IOException("settings too large");Files.write(tmp,bytes);
            if(Files.isRegularFile(path)){try{Path backup=path.resolveSibling("settings.backup.json");Files.copy(path,backup,StandardCopyOption.REPLACE_EXISTING);}catch(IOException ignored){}}
            try{Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}
            synchronized(this){last=value;}
        }catch(Exception e){LOG.warn("Shatsu settings save failed: {}",e.getClass().getSimpleName());synchronized(this){if(!closed&&pending==null)pending=worker.schedule(this::save,5,TimeUnit.SECONDS);}}
        finally{if(tmp!=null)try{Files.deleteIfExists(tmp);}catch(IOException ignored){}}
    }
    @Override public void close(){
        synchronized(this){if(closed)return;closed=true;if(pending!=null)pending.cancel(false);worker.execute(this::save);worker.shutdown();}
        try{worker.awaitTermination(2,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}
    }
}
