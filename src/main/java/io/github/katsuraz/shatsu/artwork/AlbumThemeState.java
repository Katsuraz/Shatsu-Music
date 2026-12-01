package io.github.katsuraz.shatsu.artwork;
import java.util.Objects;
/** Confirmed-track identity and bounded loading grace. Client-thread state, no I/O. */
public final class AlbumThemeState {
    public static final long GRACE_NANOS=900_000_000L;
    public record Key(long generation,String provider,String id,String art){}
    private Key key;
    private AlbumPalette accepted,previous;
    private long changed;
    public boolean track(Key next,long now){
        if(Objects.equals(key,next))return false;
        previous=next!=null&&!next.art().isBlank()?accepted:null;
        key=next;accepted=null;changed=now;return true;
    }
    public boolean accept(Key candidate,AlbumPalette palette){
        if(key==null||key.art().isBlank()||!key.equals(candidate)||palette==null)return false;
        accepted=palette;previous=null;return true;
    }
    public AlbumPalette palette(long now){
        if(accepted!=null)return accepted;
        if(now-changed>=GRACE_NANOS)previous=null;
        return previous;
    }
    public Key key(){return key;}
}
