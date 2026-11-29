package io.github.katsuraz.shatsu.search;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletionStage;

/** A provider-independent catalog. Availability is explicit, never simulated by fake results. */
public interface MusicSearch extends AutoCloseable {
    enum Kind { TRACK, VIDEO, ARTIST, ALBUM, PLAYLIST }
    record Hit(String provider, String id, Kind kind, String title, String artist,
               long durationMs, String artworkUrl) {
        public Hit {
            Objects.requireNonNull(provider);
            Objects.requireNonNull(id);
            Objects.requireNonNull(kind);
            Objects.requireNonNull(title);
            Objects.requireNonNull(artist);
            Objects.requireNonNull(artworkUrl);
            if (provider.isBlank() || id.isBlank() || title.isBlank() || durationMs < -1)
                throw new IllegalArgumentException("invalid search hit");
        }
    }
    CompletionStage<List<Hit>> search(String query);
    default CompletionStage<List<Hit>> browse(String id){return java.util.concurrent.CompletableFuture.failedFuture(new UnsupportedOperationException("Browse unavailable"));}
    @Override void close();
}
