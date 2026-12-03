package io.github.katsuraz.shatsu.core;

/**
 * Remembers the user's YouTube Music volume across track/document changes.
 * A new track's initial player volume is not treated as a user preference.
 */
public final class TrackVolumeMemory {
    private static final int MAX_ATTEMPTS = 8;
    private static final long RETRY_DELAY_NANOS = 1_200_000_000L;
    private static final long RESTORE_WINDOW_NANOS = 45_000_000_000L;

    private Integer preferred;
    private String observedTrack = "";
    private long observedGeneration = -1;
    private int observedVolume = -1;
    private String restoreTrack = "";
    private long restoreDeadline;
    private long retryAt;
    private int attempts;

    public void seed(Integer value) {
        if (preferred == null && value != null && value >= 0 && value <= 100)
            preferred = value;
    }

    /** Observe only confirmed YouTube Music snapshots; local-player volume is independent. */
    public void observe(PlaybackModel.Snapshot snapshot, long now) {
        if (snapshot == null || snapshot.track() == null
                || !snapshot.track().providerId().equals("youtube_music")
                || snapshot.volume() < 0)
            return;

        String id = snapshot.track().id();
        boolean newDocumentOrTrack = !id.equals(observedTrack)
                || snapshot.generation() != observedGeneration;
        if (newDocumentOrTrack) {
            observedTrack = id;
            observedGeneration = snapshot.generation();
            observedVolume = snapshot.volume();
            if (preferred == null)
                preferred = snapshot.volume();
            if (snapshot.volume() != preferred)
                scheduleRestore(id, now);
            else
                clearRestore();
            return;
        }

        if (snapshot.volume() == observedVolume)
            return;

        observedVolume = snapshot.volume();
        if (restoreTrack.equals(id) && snapshot.volume() == preferred) {
            clearRestore();
            return;
        }

        // A different volume observed on the same track is a fresh user adjustment.
        preferred = snapshot.volume();
        clearRestore();
    }

    private void scheduleRestore(String id, long now) {
        restoreTrack = id;
        restoreDeadline = now + RESTORE_WINDOW_NANOS;
        retryAt = now;
        attempts = 0;
    }

    private void clearRestore() {
        restoreTrack = "";
        restoreDeadline = 0;
        retryAt = 0;
        attempts = 0;
    }

    /** Returns the volume to reapply, or -1 when no attempt is currently due. */
    public int target(String trackId, PlaybackModel.Status status, long now) {
        if (preferred == null || !restoreTrack.equals(trackId)
                || status != PlaybackModel.Status.PLAYING && status != PlaybackModel.Status.PAUSED
                || now >= restoreDeadline || now < retryAt || attempts >= MAX_ATTEMPTS)
            return -1;
        return preferred;
    }

    public void attempted(long now) {
        if (restoreTrack.isEmpty())
            return;
        attempts++;
        retryAt = now + RETRY_DELAY_NANOS;
    }

    public void defer(long now) {
        if (!restoreTrack.isEmpty())
            retryAt = now + RETRY_DELAY_NANOS;
    }

    /** Record an explicit Shatsu volume choice before the next provider poll arrives. */
    public void remember(int value) {
        if (value < 0 || value > 100)
            return;
        preferred = value;
        clearRestore();
    }

    public Integer preferred() {
        return preferred;
    }

    public boolean restoring() {
        return !restoreTrack.isEmpty();
    }
}
