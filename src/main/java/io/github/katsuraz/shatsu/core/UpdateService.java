package io.github.katsuraz.shatsu.core;
import java.net.*;
import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
/** Bounded, asynchronous release checks. No credentials or automatic downloads. */
public final class UpdateService implements AutoCloseable {
    public enum State { IDLE,CHECKING,READY,UNAVAILABLE }
    public record View(State state,ReleaseManifest.Release release,boolean enabled,boolean beta,boolean notice,boolean stale,long lastSuccessMillis,boolean skipped){}
    private static volatile UpdateService active;
    public static UpdateService get(){return active;}
    public static UpdateService start(Path path,String installed,String game){var s=new UpdateService(path,installed,game);active=s;if(s.enabled)s.refresh();s.worker.scheduleWithFixedDelay(s::automaticCheck,5,5,TimeUnit.MINUTES);return s;}
    private final Path path;private final String installed,game;
    private final ScheduledExecutorService worker=Executors.newSingleThreadScheduledExecutor(r->{var t=new Thread(r,"Shatsu release checker");t.setDaemon(true);return t;});
    private State state=State.IDLE;private List<ReleaseManifest.Release> releases=List.of();private boolean enabled=true,beta,closed;private String skipped="",later="";private long last,lastSuccessMillis;private int failures;
    private UpdateService(Path path,String installed,String game){this.path=path;this.installed=installed;this.game=game;beta=installed.contains("-beta")||installed.contains("-alpha");try{var p=new Properties();try(var in=Files.newInputStream(path)){byte[] bytes=in.readNBytes(4097);if(bytes.length>4096)return;p.load(new ByteArrayInputStream(bytes));}enabled=Boolean.parseBoolean(p.getProperty("enabled","true"));beta=Boolean.parseBoolean(p.getProperty("beta",Boolean.toString(beta)));skipped=p.getProperty("skipped","");}catch(IOException ignored){}}
    public String installed(){return installed;}public String game(){return game;}
    public synchronized View view(){var r=ReleaseManifest.latest(releases,game,installed,beta);return new View(state,r,enabled,beta,enabled&&state==State.READY&&r!=null&&!r.version().equals(skipped)&&!r.version().equals(later),state==State.UNAVAILABLE&&lastSuccessMillis>0,lastSuccessMillis,r!=null&&r.version().equals(skipped));}
    private synchronized void automaticCheck(){long interval=failures>0?TimeUnit.MINUTES.toNanos(Math.min(60,5L<<Math.min(4,failures-1))):TimeUnit.HOURS.toNanos(6);if(enabled&&!closed&&(last==0||System.nanoTime()-last>=interval))refresh();}
    public synchronized void refresh(){long now=System.nanoTime();if(closed||state==State.CHECKING||last!=0&&now-last<30_000_000_000L)return;last=now;state=State.CHECKING;worker.execute(()->{List<ReleaseManifest.Release> found=null;HttpURLConnection conn=null;try{conn=(HttpURLConnection)URI.create(ReleaseManifest.FEED).toURL().openConnection();conn.setInstanceFollowRedirects(false);conn.setConnectTimeout(5000);conn.setReadTimeout(5000);conn.setRequestProperty("Accept","application/json");conn.setRequestProperty("User-Agent","Shatsu-UpdateChecker/1");if(conn.getResponseCode()!=200)throw new IOException("feed unavailable");try(var in=conn.getInputStream()){byte[] body=in.readNBytes(65537);if(body.length>65536)throw new IOException("feed too large");found=ReleaseManifest.parse(new String(body,StandardCharsets.UTF_8));}}catch(Exception ignored){}finally{if(conn!=null)conn.disconnect();}synchronized(this){if(closed)return;if(found==null){state=State.UNAVAILABLE;failures=Math.min(8,failures+1);}else{releases=found;state=State.READY;failures=0;lastSuccessMillis=System.currentTimeMillis();}}});}
    public synchronized void toggleEnabled(){if(closed)return;enabled=!enabled;save();if(enabled)refresh();}
    public synchronized void toggleBeta(){if(closed)return;beta=!beta;save();}
    public synchronized void remindLater(){var r=view().release();if(r!=null)later=r.version();}
    public synchronized void skip(){var r=view().release();if(r!=null){skipped=r.version();save();}}
    public synchronized void resetSkipped(){if(closed)return;skipped="";later="";save();}
    private void save(){boolean e=enabled,b=beta;String s=skipped;worker.execute(()->{Path tmp=null;try{Files.createDirectories(path.getParent());tmp=Files.createTempFile(path.getParent(),"updates-",".tmp");var p=new Properties();p.setProperty("enabled",Boolean.toString(e));p.setProperty("beta",Boolean.toString(b));p.setProperty("skipped",s);try(var out=Files.newOutputStream(tmp)){p.store(out,"Shatsu update preferences");}try{Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);}catch(AtomicMoveNotSupportedException ex){Files.move(tmp,path,StandardCopyOption.REPLACE_EXISTING);}}catch(IOException ignored){}finally{if(tmp!=null)try{Files.deleteIfExists(tmp);}catch(IOException ignored){}}});}
    @Override public synchronized void close(){closed=true;worker.shutdown();if(active==this)active=null;}
}
