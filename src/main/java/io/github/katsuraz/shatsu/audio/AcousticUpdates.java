package io.github.katsuraz.shatsu.audio;

import io.github.katsuraz.shatsu.browser.BrowserTransport;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** 200ms audio-only updates, independent of expensive metadata/queue observations. */
public final class AcousticUpdates implements AutoCloseable {
    private final BrowserTransport browser;
    private final AcousticProfile profile;
    private final ScheduledExecutorService clock=Executors.newSingleThreadScheduledExecutor(r->{Thread t=new Thread(r,"Shatsu acoustics");t.setDaemon(true);return t;});
    private final AtomicBoolean inFlight=new AtomicBoolean();
    private volatile boolean closed,suspended=true,cleanup;
    private volatile long epoch;
    private long lastPulse;
    private AcousticProfile.Environment lastEnvironment;
    private AcousticProfile.Preset lastPreset;
    private boolean lastCompatibility;
    public AcousticUpdates(BrowserTransport browser,AcousticProfile profile){this.browser=browser;this.profile=profile;}
    public void start(){suspended=false;clock.scheduleWithFixedDelay(this::pulse,0,200,TimeUnit.MILLISECONDS);}
    public void suspend(){suspended=true;epoch++;profile.clearSpectrum();}
    public void resume(){epoch++;suspended=false;}
    private void pulse(){
        if(closed||suspended)return;
        boolean enabled=profile.effectivePhysics()!=null;
        if(!enabled&&!cleanup)return;
        long now=System.nanoTime();boolean changed=lastEnvironment!=profile.environment()||lastPreset!=profile.preset()||lastCompatibility!=profile.mediaCompatibility();
        if(enabled&&!changed&&profile.routeStatus().endsWith("routed")&&now-lastPulse<350_000_000L)return;
        if(!inFlight.compareAndSet(false,true))return;
        lastPulse=now;lastEnvironment=profile.environment();lastPreset=profile.preset();lastCompatibility=profile.mediaCompatibility();
        long token=epoch;
        try{
            browser.evaluateAudio(BrowserAcoustics.measuredExpression(profile)).toCompletableFuture().orTimeout(3,TimeUnit.SECONDS).whenComplete((value,error)->{
                try{
                    if(closed||suspended||token!=epoch)return;
                    if(error==null&&value!=null&&value.isJsonObject()){
                        var o=value.getAsJsonObject();String status=o.get("status").getAsString();profile.status(status);profile.observeSpectrum(o,System.nanoTime());
                        cleanup=enabled||!"off".equals(status);
                    }else{profile.clearSpectrum();if(enabled){cleanup=true;profile.status("error");}}
                }finally{inFlight.set(false);}
            });
        }catch(RuntimeException e){inFlight.set(false);if(enabled)profile.status("error");}
    }
    @Override public void close(){closed=true;suspend();clock.shutdownNow();}
}
