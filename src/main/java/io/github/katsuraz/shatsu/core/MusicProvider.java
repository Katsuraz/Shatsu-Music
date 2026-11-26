package io.github.katsuraz.shatsu.core;

import java.util.concurrent.CompletionStage;
import java.util.function.Consumer;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

/**
 * A provider adapter must not run network or browser initialization on Minecraft's render thread.
 * A successful dispatch only means submission, never verified playback.
 * Tag commandEvidenceId only after observing provider state causally associated with the command;
 * never echo it from a click or optimistic local update.
 */
public interface MusicProvider extends AutoCloseable {
    String id();
    CompletionStage<Void> connect(long generation, Consumer<Snapshot> observer);
    CompletionStage<Void> dispatch(Ticket ticket);
    @Override void close();
}
