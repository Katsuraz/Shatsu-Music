package io.github.katsuraz.shatsu.ui;
import io.github.katsuraz.shatsu.artwork.AlbumThemeState;
import io.github.katsuraz.shatsu.artwork.Artwork;
import io.github.katsuraz.shatsu.core.PlaybackModel.Snapshot;
import io.github.katsuraz.shatsu.core.PlaybackModel.Status;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import net.minecraft.client.Minecraft;
/** Client-lifetime palette source, including while music screens and HUDs are hidden. */
public final class AlbumThemeController implements AutoCloseable {
    private final ArtworkTextures artwork;
    private final AlbumThemeState state=new AlbumThemeState();
    public AlbumThemeController(Minecraft mc){artwork=new ArtworkTextures(mc,4,1,true);}
    public void tick(Snapshot snapshot,LyricDisplay display,long now){
        var track=snapshot==null||snapshot.status()==Status.IDLE||snapshot.status()==Status.ERROR||snapshot.status()==Status.ENDED?null:snapshot.track();
        String url="";
        if(track!=null){
            url=Artwork.allowed(track.artworkUrl());
            if(url.isEmpty()&&"youtube_music".equals(track.providerId())&&track.id().matches("[A-Za-z0-9_-]{11}"))
                url="https://i.ytimg.com/vi/"+track.id()+"/hqdefault.jpg";
        }
        var key=track==null?null:new AlbumThemeState.Key(snapshot.generation(),track.providerId(),track.id(),url);
        if(state.track(key,now))artwork.clear();
        if(key!=null&&!url.isEmpty()){artwork.requestCover(url);state.accept(key,artwork.palette(url));}
        var palette=state.palette(now);
        int accent=palette==null?0xffb89be6:palette.accent();
        String accepted=palette==null?"":url;
        display.menuLook().update(display,accepted,palette,accent,now);
        display.albumLook().update(display,accepted,palette,accent,now,true);
        display.lyricsBox().appearance().updateAlbum(display,accepted,palette,accent,now);
    }
    @Override public void close(){artwork.close();}
}
