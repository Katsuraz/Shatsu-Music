package io.github.katsuraz.shatsu.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.katsuraz.shatsu.core.*;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonInfo;
import java.util.List;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

/** Optional gameplay mini-player. Mouse controls are active only during explicit cursor mode. */
public final class MiniPlayerHud {
    private static volatile MiniPlayerHud active;
    private static volatile boolean inputHookReady;

    private final Minecraft mc;
    private final ProviderSession playback;
    private final PlaylistSequence sequence;
    private final LyricDisplay settings;
    private final Runnable openOverlay;
    private final Runnable openQueueOverlay;
    private final HudCover cover;
    private final MarqueeText marquee = new MarqueeText();
    private final QueueProjection queueProjection = new QueueProjection();
    private boolean interactionMode;
    private boolean restoreMouseOnExit;
    private boolean expanded;
    private int expandedQueueOffset;
    private double expandedScrollRemainder;
    private List<QueueEntry> expandedQueue = List.of();
    private List<Track> expandedLocalOrder = List.of();
    private int expandedLocalIndex = -1;
    private long expandedQueueGeneration = -1, expandedQueueRevision = -1;
    private String expandedQueueCurrent = "";
    private boolean expandedLocal;

    /** Settings-screen preview instance; it never owns or intercepts gameplay input. */
    public MiniPlayerHud(Minecraft mc, ProviderSession playback, LyricDisplay settings) {
        this(mc, playback, null, settings, () -> {}, () -> {}, false);
    }

    /** Live gameplay instance with explicit mouse interaction support. */
    public MiniPlayerHud(Minecraft mc, ProviderSession playback, PlaylistSequence sequence,
                         LyricDisplay settings, Runnable openOverlay) {
        this(mc, playback, sequence, settings, openOverlay, () -> {}, true);
    }

    /** Live HUD with separate Now Playing and full queue entry points. */
    public MiniPlayerHud(Minecraft mc, ProviderSession playback, PlaylistSequence sequence,
                         LyricDisplay settings, Runnable openOverlay, Runnable openQueueOverlay) {
        this(mc, playback, sequence, settings, openOverlay, openQueueOverlay, true);
    }

    private MiniPlayerHud(Minecraft mc, ProviderSession playback, PlaylistSequence sequence,
                          LyricDisplay settings, Runnable openOverlay, Runnable openQueueOverlay,
                          boolean inputOwner) {
        this.mc = mc;
        this.playback = playback;
        this.sequence = sequence;
        this.settings = settings;
        this.openOverlay = openOverlay == null ? () -> {} : openOverlay;
        this.openQueueOverlay = openQueueOverlay == null ? () -> {} : openQueueOverlay;
        this.cover = new HudCover(mc);
        if (inputOwner) active = this;
    }

    /** Called only from the optional MouseHandler mixin; mode stays unavailable without it. */
    public static void markInputHookReady() { inputHookReady = true; }

    public static boolean interceptMouseButton(MouseButtonInfo button, int action) {
        MiniPlayerHud hud = active;
        return hud != null && hud.onMouseButton(button, action);
    }

    public static boolean interceptMouseScroll(double horizontal, double vertical) {
        MiniPlayerHud hud = active;
        return hud != null && hud.onMouseScroll(horizontal, vertical);
    }

    public void close() {
        exitInteractionMode(false);
        if (active == this) active = null;
        cover.close();
    }

    public void toggleInteractionMode() {
        if (interactionMode) {
            exitInteractionMode(true);
            return;
        }
        if (!inputHookReady || !canActivate()) return;
        restoreMouseOnExit = mc.mouseHandler.isMouseGrabbed();
        interactionMode = true;
        if (restoreMouseOnExit) mc.mouseHandler.releaseMouse();
    }

    /** Reconcile mode against screen/world/HUD state each client tick. */
    public void tickInteractionMode() {
        if (!interactionMode) return;
        if (mc.gui.screen() != null) {
            exitInteractionMode(false);
        } else if (!canActivate()) {
            exitInteractionMode(true);
        }
    }

    /** Never re-grab over a screen; restore the gameplay cursor only when mode released it. */
    public void exitInteractionMode(boolean restoreMouse) {
        boolean shouldGrab = restoreMouse && interactionMode && restoreMouseOnExit;
        interactionMode = false;
        restoreMouseOnExit = false;
        expanded = false;
        expandedQueueOffset = 0;
        expandedScrollRemainder = 0;
        if (shouldGrab && mc.gui.screen() == null && mc.player != null && mc.level != null
            && !mc.mouseHandler.isMouseGrabbed()) {
            mc.mouseHandler.grabMouse();
        }
    }

    private boolean canActivate() {
        var snapshot = playback.view().snapshot();
        return settings.miniPlayer() && mc.player != null && mc.level != null
            && mc.gui.screen() == null && !mc.gui.hud.isHidden()
            && mc.getWindow().getGuiScaledWidth() >= 170
            && snapshot != null && snapshot.track() != null;
    }

    private boolean onMouseButton(MouseButtonInfo button, int action) {
        if (!interactionMode) return false;
        if (mc.gui.screen() != null) {
            exitInteractionMode(false);
            return false;
        }
        if (mc.player == null || mc.level == null || !settings.miniPlayer() || mc.gui.hud.isHidden()) {
            exitInteractionMode(true);
            return true;
        }
        if (button != null && action == InputConstants.PRESS
            && button.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            var window = mc.getWindow();
            double mx = mc.mouseHandler.getScaledXPos(window);
            double my = mc.mouseHandler.getScaledYPos(window);
            if (expanded && clickExpanded(mx, my)) return true;

            var snapshot = playback.view().snapshot();
            if (snapshot != null && snapshot.track() != null) {
                var bounds = settings.miniBounds(window.getGuiScaledWidth(), window.getGuiScaledHeight());
                var panel = new PlayerLayout.Rect(bounds.x(), bounds.y(),
                    bounds.x() + bounds.width(), bounds.y() + bounds.height());
                int side = settings.miniArt();
                if (bounds.width() < 96 && bounds.layout() != 2) side = 0;
                if (bounds.layout() == 2 && side == 0) side = 1;
                var controls = MiniPlayerLayout.controls(panel, side == 2);
                var hit = MiniPlayerLayout.hit(controls, panel, mx, my);
                if (hit == MiniPlayerLayout.Action.EXPAND) {
                    if (expandedLayout() != null) {
                        expanded = !expanded;
                        expandedQueueOffset = 0;
                        expandedScrollRemainder = 0;
                    } else {
                        exitInteractionMode(false);
                        mc.execute(openOverlay);
                    }
                } else if (hit == MiniPlayerLayout.Action.OPEN) {
                    exitInteractionMode(false);
                    mc.execute(openOverlay);
                } else {
                    TrackNavigation.Action command = switch (hit) {
                        case PREVIOUS -> TrackNavigation.Action.PREVIOUS;
                        case PLAY_PAUSE -> TrackNavigation.Action.PLAY_PAUSE;
                        case NEXT -> TrackNavigation.Action.NEXT;
                        default -> null;
                    };
                    if (command != null && TrackNavigation.perform(playback, sequence, command)) {
                        MenuChrome.click(mc);
                    } else if (hit == MiniPlayerLayout.Action.NONE) {
                        // Clicking outside both surfaces exits without leaking a block interaction.
                        exitInteractionMode(true);
                    }
                }
            }
        }
        // While the cursor is released for this explicit mode, no click reaches block/entity input.
        return true;
    }

    private boolean clickExpanded(double mx, double my) {
        var layout = expandedLayout();
        if (layout == null) {
            expanded = false;
            return false;
        }
        if (!layout.panel().contains(mx, my)) return false;
        if (layout.collapse().contains(mx, my)) {
            expanded = false;
            expandedQueueOffset = 0;
            expandedScrollRemainder = 0;
            MenuChrome.click(mc);
            return true;
        }
        if (layout.queueButton().contains(mx, my)) {
            exitInteractionMode(false);
            mc.execute(openQueueOverlay);
            return true;
        }
        var controls = layout.controls();
        TrackNavigation.Action command = controls.previous().contains(mx, my)
            ? TrackNavigation.Action.PREVIOUS
            : controls.play().contains(mx, my) ? TrackNavigation.Action.PLAY_PAUSE
            : controls.next().contains(mx, my) ? TrackNavigation.Action.NEXT : null;
        if (command != null) {
            if (TrackNavigation.perform(playback, sequence, command)) MenuChrome.click(mc);
            return true;
        }
        if (layout.seek().contains(mx, my)) {
            var snapshot = playback.view().snapshot();
            if (snapshot != null && snapshot.track() != null
                && snapshot.capabilities().contains(Capability.SEEK) && snapshot.track().durationMs() > 0
                && TrackNavigation.seek(playback, TrackNavigation.seekPosition(
                    snapshot.track().durationMs(), mx, layout.seek().x(), layout.seek().right()))) {
                MenuChrome.click(mc);
            }
            return true;
        }
        for (int i = 0; i < layout.queueRows().size(); i++) {
            if (!layout.queueRows().get(i).contains(mx, my)) continue;
            int target = expandedQueueOffset + i;
            if (target >= 0 && target < expandedQueue.size()) selectExpandedQueueEntry(expandedQueue.get(target));
            return true;
        }
        return true;
    }

    private void selectExpandedQueueEntry(QueueEntry entry) {
        var snapshot = playback.view().snapshot();
        if (snapshot == null || snapshot.generation() != expandedQueueGeneration
            || snapshot.queueRevision() != expandedQueueRevision
            || !snapshot.currentQueueEntryId().equals(expandedQueueCurrent)) return;
        if (expandedLocal) {
            if (sequence == null) return;
            var local = sequence.view();
            if (!local.active() || local.index() != expandedLocalIndex
                || !local.order().equals(expandedLocalOrder)) return;
            if (!entry.queueEntryId().startsWith("local:")) return;
            try {
                int index = Integer.parseInt(entry.queueEntryId().substring(6));
                if (sequence.jump(index)) MenuChrome.click(mc);
            } catch (NumberFormatException ignored) {
                // The queue entry came from an obsolete render; ignore it safely.
            }
            return;
        }
        if (!snapshot.capabilities().contains(Capability.SELECT_QUEUE)
            || !queueProjection.unique(snapshot.queue(), entry.track().id())) return;
        boolean present = snapshot.queue().stream()
            .anyMatch(row -> row.queueEntryId().equals(entry.queueEntryId()));
        if (present && playback.command(Command.select(entry.queueEntryId(), snapshot.queueRevision())).isPresent()) {
            MenuChrome.click(mc);
        }
    }

    private boolean onMouseScroll(double horizontal, double vertical) {
        if (!interactionMode) return false;
        if (mc.gui.screen() != null) {
            exitInteractionMode(false);
            return false;
        }
        if (mc.player == null || mc.level == null || !settings.miniPlayer()
            || mc.gui.hud.isHidden()) {
            exitInteractionMode(true);
            return true;
        }
        if (expanded && vertical != 0) {
            var layout = expandedLayout();
            var window = mc.getWindow();
            double mx = mc.mouseHandler.getScaledXPos(window);
            double my = mc.mouseHandler.getScaledYPos(window);
            if (layout != null && layout.queueViewport().contains(mx, my)) {
                refreshExpandedQueue(playback.view().snapshot());
                expandedScrollRemainder -= vertical;
                int steps = (int) expandedScrollRemainder;
                if (steps != 0) {
                    expandedQueueOffset = MiniPlayerLayout.clampQueueOffset(
                        expandedQueueOffset + steps, expandedQueue.size(), layout.queueRows().size());
                    expandedScrollRemainder -= steps;
                }
            }
        }
        // Outside the queue preview, scrolling is still contained so it cannot change the hotbar.
        return true;
    }

    private MiniPlayerLayout.Expanded expandedLayout() {
        var window = mc.getWindow();
        var bounds = settings.miniBounds(window.getGuiScaledWidth(), window.getGuiScaledHeight());
        var anchor = new PlayerLayout.Rect(bounds.x(), bounds.y(),
            bounds.x() + bounds.width(), bounds.y() + bounds.height());
        return MiniPlayerLayout.expanded(window.getGuiScaledWidth(), window.getGuiScaledHeight(), anchor);
    }

    private void refreshExpandedQueue(Snapshot snapshot) {
        if (sequence != null) {
            var local = sequence.view();
            if (local.active()) {
                boolean changed = !expandedLocal || local.index() != expandedLocalIndex
                    || !local.order().equals(expandedLocalOrder);
                if (changed) {
                    expandedQueueOffset = 0;
                    expandedScrollRemainder = 0;
                }
                expandedLocal = true;
                expandedLocalIndex = local.index();
                expandedLocalOrder = local.order();
                expandedQueueGeneration = snapshot == null ? -1 : snapshot.generation();
                expandedQueueRevision = snapshot == null ? -1 : snapshot.queueRevision();
                expandedQueueCurrent = snapshot == null ? "" : snapshot.currentQueueEntryId();
                expandedQueue = queueProjection.local(local.order(), local.index());
                return;
            }
        }
        boolean changed = expandedLocal || snapshot == null
            || snapshot.generation() != expandedQueueGeneration
            || snapshot.queueRevision() != expandedQueueRevision
            || !snapshot.currentQueueEntryId().equals(expandedQueueCurrent);
        if (changed) {
            expandedQueueOffset = 0;
            expandedScrollRemainder = 0;
        }
        expandedLocal = false;
        expandedLocalIndex = -1;
        expandedLocalOrder = List.of();
        expandedQueueGeneration = snapshot == null ? -1 : snapshot.generation();
        expandedQueueRevision = snapshot == null ? -1 : snapshot.queueRevision();
        expandedQueueCurrent = snapshot == null ? "" : snapshot.currentQueueEntryId();
        expandedQueue = snapshot == null ? List.of()
            : queueProjection.provider(snapshot.queue(), snapshot.currentQueueEntryId());
    }

    public void extract(GuiGraphicsExtractor g, DeltaTracker delta) {
        if (mc.gui.screen() != null) {
            if (interactionMode) exitInteractionMode(false);
            return;
        }
        if (!settings.miniPlayer() || mc.player == null || mc.level == null
            || mc.gui.hud.isHidden() || g.guiWidth() < 170) {
            if (interactionMode) exitInteractionMode(true);
            return;
        }
        var view = playback.view();
        var snapshot = view.snapshot();
        if (snapshot == null || snapshot.track() == null) {
            if (interactionMode) exitInteractionMode(true);
            return;
        }
        render(g, snapshot.track(), snapshot.status(), view.estimatedPositionMs());
    }

    public void preview(GuiGraphicsExtractor g) {
        var view = playback.view();
        var snapshot = view.snapshot();
        if (snapshot != null && snapshot.track() != null) {
            render(g, snapshot.track(), snapshot.status(), view.estimatedPositionMs());
        } else {
            render(g, new Track("preview", "preview", "Midnight Reverie", "Shatsu preview", 240000),
                Status.PLAYING, 96000);
        }
    }

    private void render(GuiGraphicsExtractor g, Track track, Status status, long position) {
        var bounds = settings.miniBounds(g.guiWidth(), g.guiHeight());
        int x = bounds.x(), y = bounds.y(), w = bounds.width(), h = bounds.height();
        int right = x + w, bottom = y + h, layout = bounds.layout();
        if (w < 64 || h < 24) return;

        var appearance = settings.lyricsBox().appearance();
        cover.prepare(track);
        int bg = appearance.background(settings), accent = appearance.accent(settings);
        int body = appearance.lyric(settings, 0, 100);
        int secondary = appearance.lyric(settings, 1, 100);
        int progressColor = appearance.lyric(settings, 6, 100) & 0xffffff;
        MenuChrome.hudCard(g, settings, x, y, right, bottom, settings.miniAlpha());

        PlayerLayout.Rect panel = new PlayerLayout.Rect(x, y, right, bottom);
        int side = settings.miniArt();
        if (w < 96 && layout != 2) side = 0;
        if (layout == 2 && side == 0) side = 1;
        int artworkSize = Math.min(layout == 2 ? 46 : layout == 1 ? 16 : 27,
            layout == 2 ? Math.max(22, w / 3) : settings.artPixels());
        var compact = MiniPlayerLayout.compact(panel, side == 0 ? 0 : artworkSize, side, true);

        if (compact.artwork() != null) {
            var art = compact.artwork();
            MenuChrome.round(g::fill, art.x() - 2, art.y() - 2, art.right() + 2, art.bottom() + 2,
                5, MenuChrome.tint(accent, 42));
            if ("preview".equals(track.providerId())) {
                MenuChrome.round(g::fill, art.x(), art.y(), art.right(), art.bottom(), 4,
                    io.github.katsuraz.shatsu.artwork.Artwork.mix(bg, accent, .34f));
                MenuChrome.musicNote(g, art.x() + art.width() / 2, art.y() + art.width() / 2,
                    Math.max(6, Math.min(18, art.width() - 4)), accent);
            } else {
                cover.draw(g, track, art.x(), art.y(), art.width(), settings.animate(), bg);
            }
        }

        var title = compact.title();
        marquee.draw(g, mc.font, v -> MenuTypography.component(v, appearance.font(settings)),
            track.title(), title.x(), title.y(), title.width(), body, true, false, settings.animate());
        if (compact.artist() != null) {
            var artist = compact.artist();
            marquee.draw(g, mc.font, v -> MenuTypography.component(v, appearance.font(settings)),
                track.artist(), artist.x(), artist.y(), artist.width(), secondary, false, false, settings.animate());
        }
        if (compact.status() != null) {
            var state = compact.status();
            String label = status == Status.PLAYING ? "PLAYING"
                : status == Status.PAUSED ? "PAUSED"
                : status == Status.BUFFERING ? "BUFFERING"
                : status == Status.ERROR ? "UNAVAILABLE"
                : status == Status.ENDED ? "ENDED" : "READY";
            int chipWidth = Math.min(state.width(), mc.font.width(label) + 12);
            MenuChrome.round(g::fill, state.x(), state.y(), state.x() + chipWidth, state.bottom(), 5,
                MenuChrome.tint(status == Status.ERROR ? 0xffe18b9d : accent, 52));
            MenuChrome.primaryCircle(g::fill, state.x() + 6, state.y() + 4, 1,
                status == Status.ERROR ? 0xffe18b9d : accent);
            g.text(mc.font, label, state.x() + 9, state.y() + 1,
                status == Status.ERROR ? 0xffe6a8b4 : secondary, false);
            if (state.width() > chipWidth + 22) {
                String time = clock(position) + " / " + clock(track.durationMs());
                var shown = caption(time, state.width() - chipWidth - 8);
                g.text(mc.font, shown, state.right() - mc.font.width(shown),
                    state.y() + 1, secondary, false);
            }
        }

        var progress = compact.progress();
        if (progress != null && progress.right() > progress.x()) {
            MenuChrome.round(g::fill, progress.x(), progress.y(), progress.right(), progress.bottom(), 1,
                0x77564d65);
            if (track.durationMs() > 0) {
                int length = (int) Math.round(progress.width() * Math.max(0,
                    Math.min(1, position / (double) track.durationMs())));
                if (length > 0) {
                    MenuChrome.round(g::fill, progress.x(), progress.y(), progress.x() + length,
                        progress.bottom(), 1, progressColor);
                    MenuChrome.primaryCircle(g::fill, progress.x() + length,
                        progress.y() + 1, 2, 0xfff5f0fa);
                }
            }
        }

        drawControls(g, compact.controls(), status, accent, interactionMode, side == 2);
        if (expanded && interactionMode) {
            drawExpanded(g, track, status, position, playback.view().snapshot());
        }
    }

    private void drawControls(GuiGraphicsExtractor g, MiniPlayerLayout.Controls controls,
                              Status status, int accent, boolean interactive, boolean leading) {
        if (controls == null || controls.open() == null) return;
        double mx = mc.mouseHandler.getScaledXPos(mc.getWindow());
        double my = mc.mouseHandler.getScaledYPos(mc.getWindow());
        drawControl(g, controls.previous(), "previous",
            TrackNavigation.available(playback, sequence, TrackNavigation.Action.PREVIOUS),
            accent, mx, my, false, interactive, leading);
        drawControl(g, controls.play(), status == Status.PLAYING ? "pause" : "play",
            TrackNavigation.available(playback, sequence, TrackNavigation.Action.PLAY_PAUSE),
            accent, mx, my, true, interactive, leading);
        drawControl(g, controls.next(), "next",
            TrackNavigation.available(playback, sequence, TrackNavigation.Action.NEXT),
            accent, mx, my, false, interactive, leading);
        drawControl(g, controls.open(), "open", true, accent, mx, my, false, interactive, leading);
    }

    private void drawExpanded(GuiGraphicsExtractor g, Track track, Status status, long position,
                              Snapshot snapshot) {
        var layout = expandedLayout();
        if (layout == null) {
            expanded = false;
            return;
        }
        refreshExpandedQueue(snapshot);
        expandedQueueOffset = MiniPlayerLayout.clampQueueOffset(
            expandedQueueOffset, expandedQueue.size(), layout.queueRows().size());

        var appearance = settings.lyricsBox().appearance();
        int accent = appearance.accent(settings);
        int body = appearance.lyric(settings, 0, 100);
        int secondary = appearance.lyric(settings, 1, 100);
        int progress = appearance.lyric(settings, 6, 100) & 0xffffff;
        int background = appearance.background(settings);
        var panel = layout.panel();
        MenuChrome.hudCard(g, settings, panel.x(), panel.y(), panel.right(), panel.bottom(),
            settings.miniAlpha());

        var art = layout.artwork();
        MenuChrome.round(g::fill, art.x() - 2, art.y() - 2, art.right() + 2, art.bottom() + 2,
            7, MenuChrome.tint(accent, 48));
        cover.draw(g, track, art.x(), art.y(), art.width(), settings.animate(), background);

        int eyebrowY = panel.y() + 10;
        MenuChrome.round(g::fill, layout.title().x(), panel.y() + 7,
            layout.title().x() + 78, panel.y() + 21, 6, MenuChrome.tint(accent, 48));
        g.text(mc.font, "NOW PLAYING", layout.title().x() + 7, eyebrowY, accent, true);
        g.text(mc.font, caption(track.title(), layout.title().width()),
            layout.title().x(), layout.title().y(), body, true);
        g.text(mc.font, caption(track.artist(), layout.artist().width()),
            layout.artist().x(), layout.artist().y(), secondary, false);
        String state = status == Status.PLAYING ? "Playing"
            : status == Status.PAUSED ? "Paused"
            : status == Status.BUFFERING ? "Buffering"
            : status == Status.ERROR ? "Playback unavailable"
            : status == Status.ENDED ? "Ended" : "Ready";
        int stateColor = status == Status.ERROR ? 0xffe3a6a6 : accent;
        MenuChrome.round(g::fill, layout.status().x(), layout.status().y() - 1,
            layout.status().x() + Math.min(layout.status().width(), mc.font.width(state) + 12),
            layout.status().bottom(), 5, MenuChrome.tint(stateColor, 42));
        g.text(mc.font, state, layout.status().x() + 6, layout.status().y() + 1,
            stateColor, false);

        double mx = mc.mouseHandler.getScaledXPos(mc.getWindow());
        double my = mc.mouseHandler.getScaledYPos(mc.getWindow());
        drawExpandedButton(g, layout.collapse(), "close", accent, mx, my);
        drawExpandedButton(g, layout.queueButton(), "Queue", accent, mx, my);

        var seek = layout.seek();
        MenuChrome.round(g::fill, seek.x(), seek.y(), seek.right(), seek.bottom(), 2, 0x88544a61);
        if (track.durationMs() > 0) {
            double ratio = Math.max(0, Math.min(1, position / (double) track.durationMs()));
            int end = seek.x() + (int) Math.round(seek.width() * ratio);
            if (end > seek.x()) {
                MenuChrome.round(g::fill, seek.x(), seek.y(), end, seek.bottom(), 2, progress);
                MenuChrome.primaryCircle(g::fill, end, seek.y() + 2, 3, 0xfff5f0fa);
            }
        }
        g.text(mc.font, clock(position), seek.x(), seek.bottom() + 4, secondary, false);
        String duration = clock(track.durationMs());
        g.text(mc.font, duration, seek.right() - mc.font.width(duration), seek.bottom() + 4,
            secondary, false);

        var controls = layout.controls();
        drawExpandedControl(g, controls.previous(), "previous",
            TrackNavigation.available(playback, sequence, TrackNavigation.Action.PREVIOUS),
            accent, mx, my, false);
        drawExpandedControl(g, controls.play(), status == Status.PLAYING ? "pause" : "play",
            TrackNavigation.available(playback, sequence, TrackNavigation.Action.PLAY_PAUSE),
            accent, mx, my, true);
        drawExpandedControl(g, controls.next(), "next",
            TrackNavigation.available(playback, sequence, TrackNavigation.Action.NEXT),
            accent, mx, my, false);

        g.text(mc.font, "UP NEXT  •  " + expandedQueue.size(),
            layout.queueViewport().x(), layout.queueButton().y() + 5, secondary, true);
        if (expandedQueue.isEmpty()) {
            g.text(mc.font, "No upcoming tracks", layout.queueViewport().x() + 2,
                layout.queueViewport().y() + 4, secondary, false);
        } else {
            for (int i = 0; i < layout.queueRows().size(); i++) {
                int index = expandedQueueOffset + i;
                if (index >= expandedQueue.size()) break;
                var row = layout.queueRows().get(i);
                var entry = expandedQueue.get(index);
                boolean hovered = row.contains(mx, my);
                if (hovered) MenuChrome.round(g::fill, row.x(), row.y(), row.right(), row.bottom(),
                    5, MenuChrome.tint(accent, 44));
                MenuChrome.round(g::fill, row.x() + 4, row.y() + 3, row.x() + 19,
                    row.bottom() - 3, 4, MenuChrome.tint(accent, 38));
                MenuChrome.musicNote(g, row.x() + 11, row.y() + 10, 9, accent);
                g.text(mc.font, caption(entry.track().title(), Math.max(8, row.width() - 34)),
                    row.x() + 25, row.y() + 2, body, true);
                g.text(mc.font, caption(entry.track().artist(), Math.max(8, row.width() - 34)),
                    row.x() + 25, row.y() + 11, secondary, false);
            }
        }
    }

    private void drawExpandedButton(GuiGraphicsExtractor g, PlayerLayout.Rect rect, String label,
                                    int accent, double mx, double my) {
        boolean hovered = rect.contains(mx, my);
        if ("close".equals(label)) {
            if (hovered) MenuChrome.round(g::fill, rect.x(), rect.y(), rect.right(), rect.bottom(),
                5, MenuChrome.tint(accent, 76));
            MenuChrome.transport(g::fill, "close", (rect.x() + rect.right()) / 2,
                (rect.y() + rect.bottom()) / 2, 0xfff5effa, 0);
            return;
        }
        MenuChrome.round(g::fill, rect.x(), rect.y(), rect.right(), rect.bottom(), 6,
            MenuChrome.tint(accent, hovered ? 96 : 48));
        int width = mc.font.width(label);
        g.text(mc.font, label, rect.x() + (rect.width() - width) / 2,
            rect.y() + (rect.bottom() - rect.y() - 9) / 2, 0xfff5effa, true);
    }

    private void drawExpandedControl(GuiGraphicsExtractor g, PlayerLayout.Rect rect, String glyph,
                                     boolean enabled, int accent, double mx, double my, boolean primary) {
        boolean hovered = enabled && rect.contains(mx, my);
        int cx = (rect.x() + rect.right()) / 2, cy = (rect.y() + rect.bottom()) / 2;
        if (primary) {
            MenuChrome.primaryCircle(g::fill, cx, cy, Math.max(1,
                Math.min(rect.width(), rect.bottom() - rect.y()) / 2 - 1),
                enabled ? (hovered ? 0xffffffff : 0xffe9e7ee) : 0xff8c8793);
            MenuChrome.transport(g::fill, glyph, cx, cy,
                enabled ? 0xff17171c : 0xff55515c, 0);
        } else {
            if (hovered) MenuChrome.round(g::fill, rect.x(), rect.y(), rect.right(), rect.bottom(),
                6, MenuChrome.tint(accent, 80));
            MenuChrome.transport(g::fill, glyph, cx, cy,
                enabled ? accent : MenuChrome.tint(accent, 110), 0);
        }
    }

    private void drawControl(GuiGraphicsExtractor g, PlayerLayout.Rect rect, String glyph,
                             boolean enabled, int accent, double mx, double my, boolean primary,
                             boolean interactive, boolean leading) {
        if (rect == null) return;
        boolean hovered = interactive && enabled && rect.contains(mx, my);
        int cx = (rect.x() + rect.right()) / 2, cy = (rect.y() + rect.bottom()) / 2;
        if ("open".equals(glyph)) {
            if (hovered) MenuChrome.round(g::fill, rect.x(), rect.y(), rect.right(), rect.bottom(),
                5, MenuChrome.tint(accent, 76));
            MenuChrome.chevron(g, cx - 2, cy - 2, !leading,
                enabled ? (interactive ? accent : MenuChrome.tint(accent, 190))
                    : MenuChrome.tint(accent, 110));
            return;
        }
        if (primary) {
            MenuChrome.primaryCircle(g::fill, cx, cy, Math.max(1,
                Math.min(rect.width(), rect.bottom() - rect.y()) / 2 - 1),
                enabled ? (hovered ? 0xffffffff : interactive ? 0xffe9e7ee : 0xffd9d4df)
                    : 0xff8c8793);
            MenuChrome.transport(g::fill, glyph, cx, cy,
                enabled ? 0xff17171c : 0xff55515c, 0);
            return;
        }
        if (hovered) MenuChrome.round(g::fill, rect.x(), rect.y(), rect.right(), rect.bottom(),
            5, MenuChrome.tint(accent, 76));
        MenuChrome.transport(g::fill, glyph, cx, cy,
            enabled ? (interactive ? accent : MenuChrome.tint(accent, 190))
                : MenuChrome.tint(accent, 110), 0);
    }

    private static String clock(long ms) {
        if (ms < 0) return "--:--";
        long sec = ms / 1000;
        return (sec / 60) + ":" + String.format(java.util.Locale.ROOT, "%02d", sec % 60);
    }

    private net.minecraft.network.chat.Component caption(String s, int width) {
        var appearance = settings.lyricsBox().appearance();
        int font = appearance.font(settings), low = 0, high = s.codePointCount(0, s.length());
        if (mc.font.width(MenuTypography.component(s, font)) <= width) return MenuTypography.component(s, font);
        while (low < high) {
            int mid = (low + high + 1) / 2;
            if (mc.font.width(MenuTypography.component(s.substring(0, s.offsetByCodePoints(0, mid)) + "…", font)) <= width) low = mid;
            else high = mid - 1;
        }
        return MenuTypography.component(low == 0 ? "" : s.substring(0, s.offsetByCodePoints(0, low)) + "…", font);
    }
}
