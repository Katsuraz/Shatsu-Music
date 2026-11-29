package io.github.katsuraz.shatsu.browser;

import com.google.gson.*;
import java.util.List;
import java.util.Objects;

/** Narrow, browser-local network rules. No media, auth, consent or general API hosts are blocked. */
public final class AdProtection {
    public enum State { IDLE, DISABLED, INSTALLING, ACTIVE, UNAVAILABLE }
    public record View(boolean enabled, boolean sessionEnabled, State state, long inspectorBlocks, boolean scriptRegistered, boolean scriptRunning, long removedFields, boolean late) {}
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
    private long serial,blocks,removedFields;
    private boolean scriptRegistered,scriptRunning,late;
    private State state=State.IDLE;
    public synchronized View view(){return new View(enabled,sessionEnabled,state,blocks,scriptRegistered,scriptRunning,removedFields,late);}
    public synchronized boolean canReuse(){return !enabled&&!sessionEnabled&&state==State.DISABLED;}
    public synchronized void setEnabled(boolean value){enabled=value;}
    public synchronized long begin(){
        sessionEnabled=enabled;blocks=0;removedFields=0;scriptRegistered=false;scriptRunning=false;late=false;state=enabled?State.INSTALLING:State.DISABLED;return ++serial;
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
    public synchronized void scriptRegistered(long token,boolean value){if(serial==token&&sessionEnabled)scriptRegistered=value;}
    public synchronized void observeScript(long token,JsonElement value){
        if(serial!=token||state!=State.ACTIVE||!scriptRegistered)return;
        scriptRunning=false;late=false;removedFields=0;
        try{
            JsonObject o=value.getAsJsonObject();
            if(o.get("version").getAsInt()!=1)return;
            long n=o.get("removed").getAsLong();
            if(n<0||n>1000000)return;
            scriptRunning=true;removedFields=n;late=o.has("late")&&o.get("late").getAsBoolean();
        }catch(RuntimeException ignored){}
    }
    public synchronized void newDocument(long token){if(serial==token){scriptRunning=false;late=false;removedFields=0;}}
    public synchronized void end(long token){if(serial==token){state=State.IDLE;sessionEnabled=false;blocks=0;removedFields=0;scriptRegistered=false;scriptRunning=false;late=false;}}
    public static String parameters(){
        JsonObject params=new JsonObject();JsonArray urls=new JsonArray();
        PATTERNS.forEach(urls::add);params.add("urls",urls);return params.toString();
    }
}
