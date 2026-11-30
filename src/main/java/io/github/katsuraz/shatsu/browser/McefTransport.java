package io.github.katsuraz.shatsu.browser;

import com.google.gson.*;
import java.net.URI;
import java.lang.reflect.Method;
import java.util.Objects;
import java.util.concurrent.*;

/**
 * Optional MCEF Modern 0.3.3 integration via its documented public API and JCEF DevTools.
 * Keep native browser operations on the supplied Minecraft client executor.
 * Does not install native binaries or alter browser security flags.
 */
public final class McefTransport implements BrowserTransport {
    private final Executor client;
    private volatile boolean closed;
    private volatile Object browser;
    private boolean opening;
    private volatile long navigationEpoch;
    private final AdProtection protection;
    private long filterToken;
    private String filterSource="";
    private long lastLiveInjection;
    private Object eventClient,eventListener;
    private static final org.slf4j.Logger LOG=org.slf4j.LoggerFactory.getLogger("Shatsu");
    public McefTransport(Executor clientExecutor) { this(clientExecutor,null); }
    public McefTransport(Executor clientExecutor,AdProtection protection) { client = Objects.requireNonNull(clientExecutor);this.protection=protection; }
    /** Borrowed only by the owning client screen after open completes. Transport owns disposal. */
    public Object browserHandle(){return closed?null:browser;}
    public static boolean available() {
        try { Class.forName("net.dimaskama.mcef.api.MCEFApi", false, McefTransport.class.getClassLoader()); return true; }
        catch (ClassNotFoundException | LinkageError e) { return false; }
    }
    public static boolean ready(){try{Class<?> a=api("net.dimaskama.mcef.api.MCEFApi");var f=(CompletionStage<?>)invoke(a,null,"getInstanceFuture",new Class<?>[0]);var c=f.toCompletableFuture();return c.isDone()&&!c.isCompletedExceptionally()&&!c.isCancelled();}catch(Exception|LinkageError e){return false;}}
    private static Class<?> api(String name) throws ClassNotFoundException { return Class.forName(name); }
    private static Object invoke(Class<?> type, Object object, String name, Class<?>[] args, Object... values) throws Exception {
        Method m = type.getMethod(name,args);
        return m.invoke(object, values);
    }
    private static boolean allowed(String url) {
        try {
            URI u = URI.create(url);
            return "https".equals(u.getScheme()) && "music.youtube.com".equals(u.getHost())
                && u.getUserInfo() == null && (u.getPort() == -1 || u.getPort() == 443);
        } catch (RuntimeException e) { return false; }
    }
    @Override public synchronized CompletionStage<Void> open(String url) {
        if (closed || opening || browser != null || !allowed(url))
            return CompletableFuture.failedFuture(new IllegalStateException("browser unavailable or invalid destination"));
        opening = true;
        if(protection!=null)filterToken=protection.begin();
        CompletableFuture<Void> result = new CompletableFuture<>();
        result.orTimeout(30,TimeUnit.SECONDS).whenComplete((v,e)->{if(e!=null)close();});
        client.execute(() -> {
            if(closed)return;
            try {
                Class<?> a = api("net.dimaskama.mcef.api.MCEFApi");
                CompletionStage<?> future = (CompletionStage<?>) invoke(a,null,"getInstanceFuture",new Class<?>[0]);
                future.whenComplete((instance,error) -> client.execute(() -> {
                    if (error != null || closed) { if(!closed&&protection!=null)protection.update(filterToken,AdProtection.State.UNAVAILABLE);result.completeExceptionally(new IllegalStateException("MCEF initialization unavailable")); return; }
                    Object created = null;
                    try {
                        boolean filtering=protection!=null&&protection.requested(filterToken);
                        created = invoke(a,instance,"createBrowser",new Class<?>[]{String.class,boolean.class},filtering?"about:blank":url,false);
                        Class<?> b = api("net.dimaskama.mcef.api.MCEFBrowser");
                        invoke(b,created,"resize",new Class<?>[]{int.class,int.class},960,540);
                        synchronized (this) {
                            if (closed||result.isDone()) throw new IllegalStateException("browser closed");
                            browser = created;
                        }
                        if(filtering)installFilter(instance,a,url,result,System.nanoTime()+8_000_000_000L);
                        else result.complete(null);
                    } catch (Exception | LinkageError e) {
                        synchronized(this){if(browser==created)browser=null;}
                        dispose(created);
                        if(protection!=null)protection.update(filterToken,AdProtection.State.UNAVAILABLE);
                        result.completeExceptionally(new IllegalStateException("MCEF browser creation failed",e));
                    }
                }));
            } catch (Exception | LinkageError e) {
                if(protection!=null)protection.update(filterToken,AdProtection.State.UNAVAILABLE);
                result.completeExceptionally(new IllegalStateException("MCEF unavailable",e));
            }
        });
        return result;
    }
    /** Install before navigation; fall back to a fresh browser if filter setup fails. */
    private void installFilter(Object instance,Class<?> a,String url,CompletableFuture<Void> result,long deadline){
        if(closed){result.completeExceptionally(new IllegalStateException("closed"));return;}
        if(System.nanoTime()-deadline>=0){fallback(instance,a,url,result);return;}
        try{
            Object cef=invoke(api("net.dimaskama.mcef.api.MCEFBrowser"),browser,"getCefBrowser",new Class<?>[0]);
            Object dev=invoke(api("org.cef.browser.CefBrowser"),cef,"getDevToolsClient",new Class<?>[0]);
            if(dev==null)throw new IllegalStateException("DevTools not ready");
            Class<?> d=api("org.cef.browser.CefDevToolsClient");
            // The browser is still blank. Enable Network before installing URL patterns.
            @SuppressWarnings("unchecked")
            CompletableFuture<String> enabled=(CompletableFuture<String>)invoke(d,dev,"executeDevToolsMethod",new Class<?>[]{String.class,String.class},"Network.enable","{}");
            enabled.orTimeout(2,TimeUnit.SECONDS).whenComplete((v,error)->client.execute(()->{
                if(closed){result.completeExceptionally(new IllegalStateException("closed"));return;}
                if(error!=null){retryFilter(instance,a,url,result,deadline);return;}
                try{
                    @SuppressWarnings("unchecked")
                    CompletableFuture<String> installed=(CompletableFuture<String>)invoke(d,dev,"executeDevToolsMethod",new Class<?>[]{String.class,String.class},"Network.setBlockedURLs",AdProtection.parameters());
                    installed.orTimeout(3,TimeUnit.SECONDS).whenComplete((ok,e)->client.execute(()->{
                        if(closed){result.completeExceptionally(new IllegalStateException("closed"));return;}
                        if(e!=null){fallback(instance,a,url,result);return;}
                        try{
                            // Count inspector-blocked events only, not advertisements or successful ad removal.
                            try{
                                Class<?> listenerType=api("org.cef.browser.CefDevToolsClient$EventListener");
                                Object listener=java.lang.reflect.Proxy.newProxyInstance(listenerType.getClassLoader(),new Class<?>[]{listenerType},(proxy,method,args)->{
                                    if(method.getName().equals("hashCode"))return System.identityHashCode(proxy);
                                    if(method.getName().equals("equals"))return proxy==args[0];
                                    if(method.getName().equals("toString"))return "Shatsu network diagnostics";
                                    if(method.getName().equals("onEvent")&&"Network.loadingFailed".equals(args[0]))
                                        protection.inspectorBlock(filterToken,(String)args[1]);
                                    return null;
                                });
                                invoke(d,dev,"addEventListener",new Class<?>[]{listenerType},listener);
                                eventClient=dev;eventListener=listener;
                            }catch(Exception | LinkageError diagnosticError){LOG.warn("Filter diagnostics listener unavailable");}
                            installPlayerFilter(instance,a,url,result,cef,dev,d);
                        }catch(Exception | LinkageError navigationError){fallback(instance,a,url,result);}
                    }));
                }catch(Exception | LinkageError failure){fallback(instance,a,url,result);}
            }));
        }catch(Exception | LinkageError e){retryFilter(instance,a,url,result,deadline);}
    }
    private void installPlayerFilter(Object instance,Class<?> a,String url,CompletableFuture<Void> result,Object cef,Object dev,Class<?> d){
        try(var resource=McefTransport.class.getResourceAsStream("/assets/shatsu_music/browser/player-filter.js")){
            if(resource==null)throw new IllegalStateException("missing player filter");
            String source=new String(resource.readNBytes(65537),java.nio.charset.StandardCharsets.UTF_8);
            if(source.length()>65536)throw new IllegalStateException("oversized player filter");
            filterSource=source;
            JsonObject params=new JsonObject();params.addProperty("source",source);
            @SuppressWarnings("unchecked")
            CompletableFuture<String> installed=(CompletableFuture<String>)invoke(d,dev,"executeDevToolsMethod",
                new Class<?>[]{String.class,String.class},"Page.addScriptToEvaluateOnNewDocument",params.toString());
            installed.orTimeout(3,TimeUnit.SECONDS).whenComplete((raw,error)->client.execute(()->{
                if(closed){result.completeExceptionally(new IllegalStateException("closed"));return;}
                boolean registered=false;
                if(error==null)try{
                    String id=JsonParser.parseString(raw).getAsJsonObject().get("identifier").getAsString();
                    registered=!id.isBlank();
                }catch(RuntimeException ignored){}
                if(!registered){
                    // A timed-out injection might complete later; discard this browser to avoid ambiguous state.
                    LOG.warn("Shatsu document-start filter registration failed; use unfiltered recovery");
                    fallback(instance,a,url,result);return;
                }
                protection.scriptRegistered(filterToken,true);
                try{
                    protection.update(filterToken,AdProtection.State.ACTIVE);
                    invoke(api("org.cef.browser.CefBrowser"),cef,"loadURL",new Class<?>[]{String.class},url);
                    LOG.info("Shatsu network rules and document-start filter registered; awaiting page runtime evidence");
                    result.complete(null);
                }catch(Exception|LinkageError e){fallback(instance,a,url,result);}
            }));
        }catch(Exception|LinkageError e){fallback(instance,a,url,result);}
    }
    private void retryFilter(Object instance,Class<?> a,String url,CompletableFuture<Void> result,long deadline){
        CompletableFuture.delayedExecutor(400,TimeUnit.MILLISECONDS).execute(()->client.execute(()->installFilter(instance,a,url,result,deadline)));
    }
    private void removeListener(){
        if(eventClient!=null&&eventListener!=null)try{
            invoke(api("org.cef.browser.CefDevToolsClient"),eventClient,"removeEventListener",
                new Class<?>[]{api("org.cef.browser.CefDevToolsClient$EventListener")},eventListener);
        }catch(Exception | LinkageError ignored){}
        eventClient=null;eventListener=null;
    }
    private synchronized void fallback(Object instance,Class<?> a,String url,CompletableFuture<Void> result){
        if(closed){result.completeExceptionally(new IllegalStateException("closed"));return;}
        protection.scriptRegistered(filterToken,false);
        protection.update(filterToken,AdProtection.State.UNAVAILABLE);
        LOG.warn("Shatsu network filter unavailable; restarting playback browser without filtering (Filter unavailable in menu)");
        removeListener();dispose(browser);browser=null;
        try{
            browser=invoke(a,instance,"createBrowser",new Class<?>[]{String.class,boolean.class},url,false);
            invoke(api("net.dimaskama.mcef.api.MCEFBrowser"),browser,"resize",new Class<?>[]{int.class,int.class},960,540);
            result.complete(null);
        }catch(Exception | LinkageError e){dispose(browser);browser=null;result.completeExceptionally(new IllegalStateException("browser recovery failed"));}
    }
    @Override public boolean canNavigate(){
        if(closed||browser==null||protection==null)return false;
        // A retained CEF document intermittently starts before its filter (observed late=true followed by ad media). Use fresh protected browsers.
        return protection.canReuse();
    }
    @Override public CompletionStage<Void> navigate(String url){
        CompletableFuture<Void> result=new CompletableFuture<>();
        client.execute(()->{
            try{
                if(!allowed(url)||!canNavigate())throw new IllegalStateException("browser reuse unavailable");
                Object cef=invoke(api("net.dimaskama.mcef.api.MCEFBrowser"),browser,"getCefBrowser",new Class<?>[0]);
                navigationEpoch++;
                protection.newDocument(filterToken);
                lastLiveInjection=0;
                invoke(api("org.cef.browser.CefBrowser"),cef,"loadURL",new Class<?>[]{String.class},url);
                LOG.info("Shatsu reused playback browser; existing document-start registration retained");
                result.complete(null);
            }catch(Exception|LinkageError e){result.completeExceptionally(new IllegalStateException("reuse navigation failed",e));}
        });
        return result;
    }
    @Override public CompletionStage<JsonElement> evaluate(String script) {return evaluate(script,false);}
    @Override public CompletionStage<JsonElement> evaluate(String script,boolean userGesture) {return evaluateInternal(script,userGesture,true);}
    @Override public CompletionStage<JsonElement> evaluateAudio(String script){return evaluateInternal(script,false,false);}
    private CompletionStage<JsonElement> evaluateInternal(String script,boolean userGesture,boolean reportFilter) {
        CompletableFuture<JsonElement> result = new CompletableFuture<>();
        client.execute(() -> {
            try {
                Object b = browser;
                if (closed || b == null) throw new IllegalStateException("browser not ready");
                Object cef = invoke(api("net.dimaskama.mcef.api.MCEFBrowser"),b,"getCefBrowser",new Class<?>[0]);
                Class<?> c = api("org.cef.browser.CefBrowser");
                Object dev = invoke(c,cef,"getDevToolsClient",new Class<?>[0]);
                if (dev == null) throw new IllegalStateException("DevTools not ready");
                // Wrap even fixed scripts: execution is denied outside the trusted top-level page.
                JsonObject params = new JsonObject();
                boolean report=reportFilter&&protection!=null&&protection.view().scriptRegistered();
                boolean repair=report&&!protection.view().scriptRunning()&&!filterSource.isBlank()&&
                    (lastLiveInjection==0||System.nanoTime()-lastLiveInjection>=2_000_000_000L);
                if(repair)lastLiveInjection=System.nanoTime();
                String expression="(()=>{if(window!==window.top||location.origin!=='https://music.youtube.com')return null;return ("+script+");})()";
                if(report)expression="(async()=>{if(window!==window.top||location.origin!=='https://music.youtube.com')return {payload:null,filter:null};"+
                    (repair?"if(!window.__shatsuPlayerFilter){try{"+filterSource+"; }catch(e){}}":"")+
                    "const payload=await ("+script+");return {payload:payload??null,filter:window.__shatsuPlayerFilter??null};})()";
                params.addProperty("expression",expression);
                params.addProperty("returnByValue",true);
                params.addProperty("awaitPromise",true);
                if(userGesture)params.addProperty("userGesture",true);
                long epoch=navigationEpoch;
                CompletionStage<?> response = (CompletionStage<?>) invoke(api("org.cef.browser.CefDevToolsClient"),dev,
                    "executeDevToolsMethod",new Class<?>[]{String.class,String.class},"Runtime.evaluate",params.toString());
                response.whenComplete((value,error) -> {
                    if (closed || epoch!=navigationEpoch || error != null) { result.completeExceptionally(new IllegalStateException("DevTools response unavailable")); return; }
                    try {
                        String json = (String)value;
                        if (json.length() > 262144) throw new IllegalArgumentException("response too large");
                        JsonObject envelope = JsonParser.parseString(json).getAsJsonObject();
                        if (envelope.has("exceptionDetails")) throw new IllegalStateException("page evaluation failed");
                        JsonObject remote = envelope.getAsJsonObject("result");
                        JsonElement payload=remote != null && remote.has("value") ? remote.get("value") : JsonNull.INSTANCE;
                        if(report&&payload.isJsonObject()){
                            JsonObject packet=payload.getAsJsonObject();
                            boolean wasRunning=protection.view().scriptRunning();
                            long previous=protection.view().removedFields();
                            protection.observeScript(filterToken,packet.get("filter"));
                            var status=protection.view();
                            if(status.scriptRunning()&&!wasRunning)LOG.info("Shatsu player filter verified executing in playback page (late={})",status.late());
                            if(repair&&!status.scriptRunning())LOG.debug("Shatsu live filter marker absent after guarded probe");
                            if(status.removedFields()>previous)LOG.info("Shatsu player-response ad fields removed in current document: {}",status.removedFields());
                            payload=packet.has("payload")?packet.get("payload"):JsonNull.INSTANCE;
                        }
                        result.complete(payload);
                    } catch (RuntimeException e) { result.completeExceptionally(new IllegalStateException("invalid DevTools response",e)); }
                });
            } catch (Exception | LinkageError e) { result.completeExceptionally(new IllegalStateException("browser evaluation unavailable",e)); }
        });
        return result.orTimeout(4,TimeUnit.SECONDS);
    }
    private static void dispose(Object b) {
        if (b != null) try { invoke(api("net.dimaskama.mcef.api.MCEFBrowser"),b,"close",new Class<?>[0]); }
        catch (Exception | LinkageError ignored) {}
    }
    @Override public synchronized void close() {
        closed = true;
        Object old = browser;
        browser = null;
        if(protection!=null)protection.end(filterToken);
        if (old != null) client.execute(() -> {removeListener();dispose(old);});
    }
}
