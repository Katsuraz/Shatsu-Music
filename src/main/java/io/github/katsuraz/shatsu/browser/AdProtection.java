package io.github.katsuraz.shatsu.browser;

import com.google.gson.*;
import java.util.List;
import java.util.Objects;

/** Narrow, browser-local network rules. No media, auth, consent or general API hosts are blocked. */
public final class AdProtection {
    public enum State { IDLE, DISABLED, INSTALLING, ACTIVE, UNAVAILABLE }
    public record View(boolean enabled, boolean sessionEnabled, State state, long inspectorBlocks) {}
    // Chromium URL wildcard syntax; exact ad-serving origins only.
    private static final List<String> PATTERNS=List.of(
        "*://googleads.g.doubleclick.net/*",
        "*://ad.doubleclick.net/*",
        "*://securepubads.g.doubleclick.net/*",
        "*://pagead2.googlesyndication.com/*",
        "*://tpc.googlesyndication.com/*",
        "*://www.googleadservices.com/pagead/*"
    );
    private boolean enabled=true,sessionEnabled;
    private long serial,blocks;
    private State state=State.IDLE;
    public synchronized View view(){return new View(enabled,sessionEnabled,state,blocks);}
    public synchronized void setEnabled(boolean value){enabled=value;}
    public synchronized long begin(){
        sessionEnabled=enabled;blocks=0;state=enabled?State.INSTALLING:State.DISABLED;return ++serial;
    }
    public synchronized boolean requested(long token){return serial==token&&sessionEnabled;}
    public synchronized void update(long token,State next){if(serial==token)state=Objects.requireNonNull(next);}
    public synchronized void inspectorBlock(long token,String json){
        if(serial!=token||state!=State.ACTIVE||json==null||json.length()>16384)return;
        try{
            JsonObject event=JsonParser.parseString(json).getAsJsonObject();
            if(event.has("blockedReason")&&"inspector".equals(event.get("blockedReason").getAsString()))blocks++;
        }catch(RuntimeException ignored){}
    }
    public synchronized void end(long token){if(serial==token){state=State.IDLE;sessionEnabled=false;blocks=0;}}
    public static String parameters(){
        JsonObject params=new JsonObject();JsonArray urls=new JsonArray();
        PATTERNS.forEach(urls::add);params.add("urls",urls);return params.toString();
    }
}
