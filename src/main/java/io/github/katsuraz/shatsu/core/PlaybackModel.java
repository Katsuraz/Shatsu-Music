package io.github.katsuraz.shatsu.core;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Provider-independent, immutable state. Unknown duration is -1. */
public final class PlaybackModel {
    private PlaybackModel() {}
    public enum Capability { PLAY, PAUSE, NEXT, PREVIOUS, SEEK, VOLUME, SELECT_QUEUE }
    public enum Status { IDLE, PLAYING, PAUSED, BUFFERING, ENDED, ERROR }
    public record Track(String providerId, String id, String title, String artist, long durationMs, String artworkUrl) {
        public Track(String providerId,String id,String title,String artist,long durationMs){this(providerId,id,title,artist,durationMs,"");}
        public Track {
            providerId = nonblank(providerId);
            id = nonblank(id);
            title = Objects.requireNonNullElse(title, "");
            artist = Objects.requireNonNullElse(artist, "");
            artworkUrl = Objects.requireNonNullElse(artworkUrl, "");
            if (durationMs < -1) throw new IllegalArgumentException("duration");
        }
    }
    /** queueEntryId distinguishes duplicates of the same song within a queue. */
    public record QueueEntry(String queueEntryId, Track track) {
        public QueueEntry { queueEntryId = nonblank(queueEntryId); Objects.requireNonNull(track); }
    }
    /** sequence is increasing within a provider session; occurrence changes on a verified new playback occurrence. */
    public record Snapshot(long generation, long sequence, Track track, String occurrence,
                           Status status, long positionMs, int volume, long queueRevision,
                           List<QueueEntry> queue, String currentQueueEntryId,
                           Set<Capability> capabilities, long commandEvidenceId) {
        public Snapshot {
            if (generation <= 0 || sequence < 0 || positionMs < 0 || volume < -1 || volume > 100
                    || queueRevision < 0 || commandEvidenceId < 0)
                throw new IllegalArgumentException("invalid snapshot");
            Objects.requireNonNull(status);
            occurrence = Objects.requireNonNullElse(occurrence, "");
            currentQueueEntryId = Objects.requireNonNullElse(currentQueueEntryId, "");
            if (track != null && occurrence.isBlank()) throw new IllegalArgumentException("occurrence required");
            queue = List.copyOf(queue);
            capabilities = Set.copyOf(capabilities);
            if (queue.size() > 2000) throw new IllegalArgumentException("queue too large");
            if (queue.stream().map(QueueEntry::queueEntryId).distinct().count() != queue.size())
                throw new IllegalArgumentException("duplicate queue entry");
        }
    }
    public record Command(Capability type, long value, String queueEntryId, long queueRevision) {
        public Command {
            Objects.requireNonNull(type);
            queueEntryId = Objects.requireNonNullElse(queueEntryId, "");
            if (type == Capability.SEEK && value < 0) throw new IllegalArgumentException("seek");
            if (type == Capability.VOLUME && (value < 0 || value > 100)) throw new IllegalArgumentException("volume");
            if (type == Capability.SELECT_QUEUE && (queueEntryId.isBlank() || queueRevision < 0))
                throw new IllegalArgumentException("queue selection");
        }
        public static Command simple(Capability type) { return new Command(type, 0, "", 0); }
        public static Command seek(long ms) { return new Command(Capability.SEEK, ms, "", 0); }
        public static Command volume(int percent) { return new Command(Capability.VOLUME, percent, "", 0); }
        public static Command select(String id, long revision) { return new Command(Capability.SELECT_QUEUE, 0, id, revision); }
    }
    public record Ticket(long id, long generation, Command command) {}
    static String nonblank(String s) {
        if (s == null || s.isBlank()) throw new IllegalArgumentException("blank identity");
        return s;
    }
}
