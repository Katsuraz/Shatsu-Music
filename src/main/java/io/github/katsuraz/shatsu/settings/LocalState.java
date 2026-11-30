package io.github.katsuraz.shatsu.settings;
import com.google.gson.Gson;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
import java.util.function.Predicate;

/** Bounded asynchronous state snapshots with atomic replacement and corrupt-file protection. */
public final class LocalState<T> implements AutoCloseable {
    private static final Gson GSON=new Gson();
    private final Path path;private final Class<T> type;private final Predicate<T> valid;private final int limit;
    private final ScheduledThreadPoolExecutor worker=new ScheduledThreadPoolExecutor(1,r->{Thread t=new Thread(r,"Shatsu local state");t.setDaemon(true);return t;});
    private T value,saved;private boolean ready,closed,loaded;private ScheduledFuture<?> pending;
    public LocalState(Path path,Class<T> type,Predicate<T> valid,int limit){
        this.path=path.toAbsolutePath();this.type=type;this.valid=valid;this.limit=limit;worker.setRemoveOnCancelPolicy(true);worker.execute(this::load);
    }
    private void load(){
        try{
            T read=null;
            if(Files.exists(path)){
                byte[] bytes;try(InputStream in=Files.newInputStream(path)){bytes=in.readNBytes(limit+1);}
                if(bytes.length>limit)throw new IOException("oversize state");
                read=GSON.fromJson(new String(bytes,StandardCharsets.UTF_8),type);
                if(read==null||!valid.test(read))throw new IOException("invalid state");
            }
            synchronized(this){value=read;saved=read;ready=true;}
        }catch(Exception e){org.slf4j.LoggerFactory.getLogger("Shatsu").warn("Invalid local state; original preserved: {}",path.getFileName());}
        finally{synchronized(this){loaded=true;}}
    }
    public synchronized boolean loaded(){return loaded;}
    public synchronized boolean ready(){return ready;}
    public synchronized T value(){return value;}
    public synchronized boolean put(T next){
        if(closed||!ready||next==null||!valid.test(next))return false;
        if(java.util.Objects.equals(value,next))return true;
        value=next;if(pending==null)pending=worker.schedule(this::save,750,TimeUnit.MILLISECONDS);return true;
    }
    private void save(){
        T copy;synchronized(this){pending=null;if(!ready||java.util.Objects.equals(saved,value))return;copy=value;}
        Path tmp=null;
        try{
            byte[] bytes=GSON.toJson(copy).getBytes(StandardCharsets.UTF_8);
            if(bytes.length>limit)throw new IOException("oversize state");
            Files.createDirectories(path.getParent());tmp=Files.createTempFile(path.getParent(),"shatsu-", ".tmp");Files.write(tmp,bytes);
            try{Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}
            synchronized(this){saved=copy;}
        }catch(Exception e){org.slf4j.LoggerFactory.getLogger("Shatsu").warn("Local state save failed: {}",path.getFileName());synchronized(this){if(!closed&&pending==null)pending=worker.schedule(this::save,5,TimeUnit.SECONDS);}}
        finally{if(tmp!=null)try{Files.deleteIfExists(tmp);}catch(IOException ignored){}}
    }
    @Override public void close(){
        synchronized(this){if(closed)return;closed=true;if(pending!=null)pending.cancel(false);worker.execute(this::save);worker.shutdown();}
        try{worker.awaitTermination(2,TimeUnit.SECONDS);}catch(InterruptedException e){Thread.currentThread().interrupt();}
    }
}
