package io.github.katsuraz.shatsu.core;

import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

/** Optional reuse of an already-open provider transport. Navigation is not playback confirmation. */
public interface TrackSelectingProvider extends MusicProvider {
    boolean canSelectTrack(String trackId);
    CompletionStage<Void> selectTrack(String trackId,long generation,Consumer<Snapshot> observer);
}
