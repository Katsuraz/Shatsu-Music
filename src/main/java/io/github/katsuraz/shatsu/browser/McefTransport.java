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
    public McefTransport(Executor clientExecutor) { client = Objects.requireNonNull(clientExecutor); }
    public static boolean available() {
        try { Class.forName("net.dimaskama.mcef.api.MCEFApi", false, McefTransport.class.getClassLoader()); return true; }
        catch (ClassNotFoundException | LinkageError e) { return false; }
    }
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
        CompletableFuture<Void> result = new CompletableFuture<>();
        client.execute(() -> {
            try {
                Class<?> a = api("net.dimaskama.mcef.api.MCEFApi");
                CompletionStage<?> future = (CompletionStage<?>) invoke(a,null,"getInstanceFuture",new Class<?>[0]);
                future.whenComplete((instance,error) -> client.execute(() -> {
                    if (error != null || closed) { result.completeExceptionally(new IllegalStateException("MCEF initialization unavailable")); return; }
                    Object created = null;
                    try {
                        created = invoke(a,instance,"createBrowser",new Class<?>[]{String.class,boolean.class},url,false);
                        Class<?> b = api("net.dimaskama.mcef.api.MCEFBrowser");
                        invoke(b,created,"resize",new Class<?>[]{int.class,int.class},960,540);
                        synchronized (this) {
                            if (closed) throw new IllegalStateException("browser closed");
                            browser = created;
                        }
                        result.complete(null);
                    } catch (Exception | LinkageError e) {
                        dispose(created);
                        result.completeExceptionally(new IllegalStateException("MCEF browser creation failed",e));
                    }
                }));
            } catch (Exception | LinkageError e) {
                result.completeExceptionally(new IllegalStateException("MCEF unavailable",e));
            }
        });
        return result;
    }
    @Override public CompletionStage<JsonElement> evaluate(String script) {return evaluate(script,false);}
    @Override public CompletionStage<JsonElement> evaluate(String script,boolean userGesture) {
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
                params.addProperty("expression","(()=>{if(window!==window.top||location.origin!=='https://music.youtube.com')return null;return ("+script+");})()");
                params.addProperty("returnByValue",true);
                params.addProperty("awaitPromise",true);
                if(userGesture)params.addProperty("userGesture",true);
                CompletionStage<?> response = (CompletionStage<?>) invoke(api("org.cef.browser.CefDevToolsClient"),dev,
                    "executeDevToolsMethod",new Class<?>[]{String.class,String.class},"Runtime.evaluate",params.toString());
                response.whenComplete((value,error) -> {
                    if (closed || error != null) { result.completeExceptionally(new IllegalStateException("DevTools response unavailable")); return; }
                    try {
                        String json = (String)value;
                        if (json.length() > 262144) throw new IllegalArgumentException("response too large");
                        JsonObject envelope = JsonParser.parseString(json).getAsJsonObject();
                        if (envelope.has("exceptionDetails")) throw new IllegalStateException("page evaluation failed");
                        JsonObject remote = envelope.getAsJsonObject("result");
                        result.complete(remote != null && remote.has("value") ? remote.get("value") : JsonNull.INSTANCE);
                    } catch (RuntimeException e) { result.completeExceptionally(new IllegalStateException("invalid DevTools response",e)); }
                });
            } catch (Exception | LinkageError e) { result.completeExceptionally(new IllegalStateException("browser evaluation unavailable",e)); }
        });
        return result;
    }
    private static void dispose(Object b) {
        if (b != null) try { invoke(api("net.dimaskama.mcef.api.MCEFBrowser"),b,"close",new Class<?>[0]); }
        catch (Exception | LinkageError ignored) {}
    }
    @Override public synchronized void close() {
        closed = true;
        Object old = browser;
        browser = null;
        if (old != null) client.execute(() -> dispose(old));
    }
}
