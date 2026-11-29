package io.github.katsuraz.shatsu.api;

import java.util.Optional;
import io.github.katsuraz.shatsu.core.PlaybackModel.Status;
import io.github.katsuraz.shatsu.core.ProviderSession;

/** Optional in-process integration API. Consumers must explicitly use it; not an OS media session. */
public final class NowPlaying {
    private NowPlaying(){}
    public record Media(String provider,String id,String title,String artist,long durationMs,long positionMs,boolean playing){}
    private static volatile ProviderSession session;
    public static void bind(ProviderSession value){session=value;}
    public static Optional<Media> current(){var p=session;if(p==null)return Optional.empty();var v=p.view();var s=v.snapshot();if(s==null||s.track()==null)return Optional.empty();var t=s.track();return Optional.of(new Media(t.providerId(),t.id(),t.title(),t.artist(),t.durationMs(),v.estimatedPositionMs(),s.status()==Status.PLAYING));}
}
