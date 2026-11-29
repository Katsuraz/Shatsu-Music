package io.github.katsuraz.shatsu.browser;

import java.util.concurrent.*;
import java.util.function.Supplier;

/** Independent short-lived browser for account verification; does not cancel search or playback. */
public final class AccountProbe implements AutoCloseable {
    private final Supplier<BrowserTransport> factory;
    private final ExecutorService worker=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"Shatsu account check");t.setDaemon(true);return t;});
    private BrowserTransport browser;
    private boolean closed,running;
    private long last,serial;
    public AccountProbe(Supplier<BrowserTransport> factory){this.factory=factory;}
    public synchronized boolean running(){return running;}
    public synchronized void refresh(boolean force){
        if(closed)return;long now=System.nanoTime();
        var p=AccountProfile.source(AccountProfile.Source.CATALOG);boolean complete=p.state()==AccountProfile.State.GUEST||p.state()==AccountProfile.State.SIGNED_IN&&!p.name().isBlank()&&!p.avatar().isBlank();
        if(!force&&(running||last!=0&&now-last<(complete?180_000_000_000L:45_000_000_000L)))return;
        if(force&&running&&browser!=null){browser.close();browser=null;}
        long token=++serial,epoch=AccountProfile.epoch();last=now;running=true;
        try{worker.execute(()->run(token,epoch));}catch(RejectedExecutionException e){running=false;}
    }
    private void run(long token,long epoch){
        BrowserTransport b=null;
        try{
            synchronized(this){if(closed||token!=serial)return;b=factory.get();browser=b;}
            b.open("https://music.youtube.com/").toCompletableFuture().get(25,TimeUnit.SECONDS);
            long deadline=System.nanoTime()+15_000_000_000L;
            while(System.nanoTime()<deadline){
                synchronized(this){if(closed||token!=serial)return;}
                try{
                    var raw=b.evaluate(AccountProfile.DETAIL_SCRIPT).toCompletableFuture().get(4,TimeUnit.SECONDS);
                    synchronized(this){if(closed||token!=serial)return;if(AccountProfile.observe(AccountProfile.Source.CATALOG,raw,epoch)){var p=AccountProfile.source(AccountProfile.Source.CATALOG);if(p.state()==AccountProfile.State.GUEST||!p.name().isBlank()&&!p.avatar().isBlank())return;}}
                }catch(ExecutionException|TimeoutException ignored){}
                Thread.sleep(700);
            }
        }catch(Exception ignored){}
        finally{if(b!=null)b.close();synchronized(this){if(browser==b)browser=null;if(token==serial)running=false;}}
    }
    @Override public synchronized void close(){closed=true;serial++;running=false;if(browser!=null)browser.close();worker.shutdownNow();}
}
