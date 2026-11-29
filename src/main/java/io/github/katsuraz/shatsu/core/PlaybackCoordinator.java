package io.github.katsuraz.shatsu.core;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.function.LongSupplier;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

/** Thread-safe state reducer. Adapters dispatch outside this class; UI reads immutable views. */
public final class PlaybackCoordinator {
    public enum Outcome { NONE, PENDING, CONFIRMED, FAILED, TIMED_OUT, CANCELLED }
    public record Result(long ticketId, Outcome outcome, String detail) {}
    public record View(Snapshot snapshot, long estimatedPositionMs, Result result) {}
    private record Pending(Ticket ticket, Snapshot before, long started) {}
    private final LongSupplier nanos;
    private final long timeout;
    private long generation, nextId;
    private String provider;
    private Snapshot snapshot;
    private long received;
    private Pending pending;
    private Result result = new Result(0, Outcome.NONE, "");
    public PlaybackCoordinator() { this(System::nanoTime, Duration.ofSeconds(8)); }
    public PlaybackCoordinator(LongSupplier nanos, Duration timeout) {
        this.nanos = Objects.requireNonNull(nanos);
        this.timeout = timeout.toNanos();
        if (this.timeout <= 0) throw new IllegalArgumentException("timeout");
    }
    /** Invalidate all callbacks from previous provider/browser sessions. */
    public synchronized long beginSession(String providerId) {
        provider = PlaybackModel.nonblank(providerId);
        if (pending != null) finish(Outcome.CANCELLED, "session changed");
        snapshot = null;
        return ++generation;
    }
    public synchronized boolean observe(Snapshot next) {
        Objects.requireNonNull(next);
        long now = nanos.getAsLong();
        expire(now);
        if (provider == null || next.generation() != generation) return false;
        if (snapshot != null && (next.sequence() <= snapshot.sequence()
                || next.queueRevision() < snapshot.queueRevision())) return false;
        if (next.track() != null && !provider.equals(next.track().providerId())) return false;
        if (next.queue().stream().anyMatch(e -> !provider.equals(e.track().providerId()))) return false;
        snapshot = next;
        received = now;
        if (pending != null && next.commandEvidenceId() == pending.ticket().id()
                && confirms(pending, next, now)) finish(Outcome.CONFIRMED, "observed provider state");
        return true;
    }
    public synchronized Optional<Ticket> submit(Command command) {
        Objects.requireNonNull(command);
        long now = nanos.getAsLong();
        expire(now);
        if (pending != null || snapshot == null || !snapshot.capabilities().contains(command.type()))
            return Optional.empty();
        if (command.type() == Capability.SELECT_QUEUE &&
                (snapshot.queueRevision() != command.queueRevision() ||
                 snapshot.queue().stream().noneMatch(e -> e.queueEntryId().equals(command.queueEntryId()))))
            return Optional.empty();
        if (command.type() == Capability.SEEK && (snapshot.track() == null ||
                (snapshot.track().durationMs() >= 0 && command.value() > snapshot.track().durationMs())))
            return Optional.empty();
        Ticket t = new Ticket(++nextId, generation, command);
        pending = new Pending(t, snapshot, now);
        result = new Result(t.id(), Outcome.PENDING, "awaiting observed state");
        return Optional.of(t);
    }
    /** Dispatch errors cannot overwrite a newer command or confirmed result. */
    public synchronized void dispatchFailed(Ticket ticket) {
        expire(nanos.getAsLong());
        if (pending != null && pending.ticket().equals(ticket))
            finish(Outcome.FAILED, "provider dispatch failed");
    }
    public synchronized View view() {
        long now = nanos.getAsLong();
        expire(now);
        long pos = snapshot == null ? 0 : snapshot.positionMs();
        if (snapshot != null && snapshot.status() == Status.PLAYING) {
            // Do not extrapolate indefinitely when provider observations stop.
            long delta = Math.min(3000, Math.max(0, (now - received) / 1_000_000));
            pos = pos > Long.MAX_VALUE - delta ? Long.MAX_VALUE : pos + delta;
        }
        if (snapshot != null && snapshot.track() != null && snapshot.track().durationMs() >= 0)
            pos = Math.min(pos, snapshot.track().durationMs());
        return new View(snapshot, pos, result);
    }
    private boolean confirms(Pending p, Snapshot s, long now) {
        Command c = p.ticket().command();
        Snapshot old = p.before();
        boolean sameTrack = Objects.equals(old.track() == null ? null : old.track().id(),
                s.track() == null ? null : s.track().id()) && old.occurrence().equals(s.occurrence());
        return switch (c.type()) {
            case PLAY -> s.status() == Status.PLAYING;
            case PAUSE -> s.status() == Status.PAUSED;
            case NEXT -> s.track() != null && !sameTrack && (s.status() == Status.PLAYING||s.status()==Status.PAUSED);
            case PREVIOUS -> s.track()!=null && (s.status()==Status.PLAYING||s.status()==Status.PAUSED) && (!sameTrack || old.positionMs()>=4000 && s.positionMs()<=2500 && old.positionMs()-s.positionMs()>=3000);
            case SEEK -> s.track() != null && sameTrack &&
                    s.positionMs() >= Math.max(0, c.value() - 1500) &&
                    s.positionMs() - Math.min(s.positionMs(), c.value()) <=
                            1500 + (s.status() == Status.PLAYING ? Math.max(0, (now - p.started()) / 1_000_000) : 0);
            case VOLUME -> s.volume() == c.value();
            case SELECT_QUEUE -> s.track() != null && s.status() == Status.PLAYING &&
                    c.queueEntryId().equals(s.currentQueueEntryId()) &&
                    old.queue().stream().anyMatch(e -> e.queueEntryId().equals(c.queueEntryId()) &&
                            e.track().id().equals(s.track().id()));
        };
    }
    private void expire(long now) {
        if (pending != null && now - pending.started() >= timeout) finish(Outcome.TIMED_OUT, "no verified response");
    }
    private void finish(Outcome outcome, String detail) {
        result = new Result(pending.ticket().id(), outcome, detail);
        pending = null;
    }
}
