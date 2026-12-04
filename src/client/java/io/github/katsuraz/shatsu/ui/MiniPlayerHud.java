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
                var controls = MiniPlayerLayout.controls(panel);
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
        int progress = appearance.lyric(settings, 6, 100) & 0xffffff;
        MenuChrome.hudSurface(g, settings, x, y, right, bottom, settings.miniAlpha());

        PlayerLayout.Rect panel = new PlayerLayout.Rect(x, y, right, bottom);
        MiniPlayerLayout.Controls controls = interactionMode ? MiniPlayerLayout.controls(panel) : null;
        String symbol = status == Status.BUFFERING ? "…" : status == Status.ERROR ? "!" : "II";
        int side = settings.miniArt();
        if (interactionMode && side == 2) side = 1;
        int size = Math.min(layout == 2 ? 46 : layout == 1 ? 16 : 27,
            layout == 2 ? Math.max(22, w / 3) : settings.artPixels());
        if (layout == 2 && side == 0) side = 1;
        if (w < 96 && layout != 2) side = 0;
        int bar = bottom - 7, contentTop = y + 3, contentBottom = bar - 2;
        int lines = layout == 1 ? 9 : layout == 2 ? 31 : 20;
        int tx = x + 21, tw = w - 28;
        int ty = contentTop + Math.max(0, (contentBottom - contentTop - lines) / 2);
        size = Math.min(size, Math.max(1, contentBottom - contentTop));
        if (side != 0) {
            int artX = side == 1 ? x + 5 : right - size - 5;
            int artY = contentTop + Math.max(0, (contentBottom - contentTop - size) / 2);
            if ("preview".equals(track.providerId())) {
                MenuChrome.round(g, artX, artY, artX + size, artY + size,
                    io.github.katsuraz.shatsu.artwork.Artwork.mix(bg, accent, .35f));
                if(size>=8)MenuChrome.musicNote(g,artX+size/2,artY+size/2,Math.max(6,Math.min(16,size-4)),accent);
            } else {
                cover.draw(g, track, artX, artY, size, settings.animate(), bg);
            }
            tx = side == 1 ? x + size + 10 : x + 6;
            tw = w - size - 16;
        } else {
            if(status==Status.PLAYING)MenuChrome.musicNote(g,x+10,ty+5,10,accent);
            else g.text(mc.font,symbol,x+6,ty,accent,true);
        }
        if (controls != null && controls.open() != null) {
            tw = Math.max(1, Math.min(tw, controls.contentRight() - tx - 4));
        }
        marquee.draw(g, mc.font, v -> MenuTypography.component(v, appearance.font(settings)),
            track.title(), tx, ty, Math.max(1, tw), appearance.lyric(settings, 0, 100), true, false, settings.animate());
        if (layout != 1) {
            marquee.draw(g, mc.font, v -> MenuTypography.component(v, appearance.font(settings)),
                track.artist(), tx, ty + 11, Math.max(1, tw), appearance.lyric(settings, 1, 100), false, false, settings.animate());
        }
        if (layout == 2) {
            g.text(mc.font, caption(clock(position) + " / " + clock(track.durationMs()), Math.max(1, tw)),
                tx, ty + 22, accent, false);
        }
        g.fill(x + 6, bar, right - 6, bar + 3, 0x66000000 | progress);
        if (track.durationMs() > 0) {
            int length = (int) Math.round((w - 12) * Math.max(0,
                Math.min(1, position / (double) track.durationMs())));
            if (length > 0) g.fill(x + 6, bar, x + 6 + length, bar + 3, progress);
        }
        if (controls != null && controls.open() != null) {
            drawInteractiveControls(g, controls, status, accent);
        }
        if (expanded && interactionMode) {
            drawExpanded(g, track, status, position, playback.view().snapshot());
        }
    }

    private void drawInteractiveControls(GuiGraphicsExtractor g, MiniPlayerLayout.Controls controls,
                                         Status status, int accent) {
        double mx = mc.mouseHandler.getScaledXPos(mc.getWindow());
        double my = mc.mouseHandler.getScaledYPos(mc.getWindow());
        drawControl(g, controls.previous(), "previous",
            TrackNavigation.available(playback, sequence, TrackNavigation.Action.PREVIOUS),
            accent, mx, my, false);
        drawControl(g, controls.play(), status == Status.PLAYING ? "pause" : "play",
            TrackNavigation.available(playback, sequence, TrackNavigation.Action.PLAY_PAUSE),
            accent, mx, my, true);
        drawControl(g, controls.next(), "next",
            TrackNavigation.available(playback, sequence, TrackNavigation.Action.NEXT),
            accent, mx, my, false);
        drawControl(g, controls.open(), "open", true, accent, mx, my, false);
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
        MenuChrome.hudSurface(g, settings, panel.x(), panel.y(), panel.right(), panel.bottom(),
            settings.miniAlpha());
        cover.draw(g, track, layout.artwork().x(), layout.artwork().y(),
            layout.artwork().width(), settings.animate(), background);
        g.text(mc.font, caption(track.title(), layout.title().width()),
            layout.title().x(), layout.title().y(), body, true);
        g.text(mc.font, caption(track.artist(), layout.artist().width()),
            layout.artist().x(), layout.artist().y(), secondary, false);
        String state = status == Status.PLAYING ? "Playing"
            : status == Status.PAUSED ? "Paused"
            : status == Status.BUFFERING ? "Buffering"
            : status == Status.ERROR ? "Playback unavailable"
            : status == Status.ENDED ? "Ended" : "Ready";
        g.text(mc.font, state, layout.status().x(), layout.status().y(),
            status == Status.ERROR ? 0xffe3a6a6 : accent, false);

        double mx = mc.mouseHandler.getScaledXPos(mc.getWindow());
        double my = mc.mouseHandler.getScaledYPos(mc.getWindow());
        drawExpandedButton(g, layout.collapse(), "×", accent, mx, my);
        drawExpandedButton(g, layout.queueButton(), "Queue", accent, mx, my);

        var seek = layout.seek();
        g.fill(seek.x(), seek.y(), seek.right(), seek.bottom(), 0x664b4358);
        if (track.durationMs() > 0) {
            double ratio = Math.max(0, Math.min(1, position / (double) track.durationMs()));
            int end = seek.x() + (int) Math.round(seek.width() * ratio);
            if (end > seek.x()) g.fill(seek.x(), seek.y(), end, seek.bottom(), progress);
        }
        g.text(mc.font, clock(position), seek.x(), seek.bottom() + 4, secondary, false);
        String duration = clock(track.durationMs());
        g.text(mc.font, duration, seek.right() - mc.font.width(duration), seek.bottom() + 4, secondary, false);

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

        g.text(mc.font, "UP NEXT", layout.queueViewport().x(), layout.queueButton().y() + 5,
            secondary, true);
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
                if (hovered) MenuChrome.round(g, row.x(), row.y(), row.right(), row.bottom(),
                    MenuChrome.tint(accent, 42));
                g.text(mc.font, caption(entry.track().title(), Math.max(8, row.width() - 12)),
                    row.x() + 6, row.y() + 2, body, true);
                g.text(mc.font, caption(entry.track().artist(), Math.max(8, row.width() - 12)),
                    row.x() + 6, row.y() + 11, secondary, false);
            }
        }
    }

    private void drawExpandedButton(GuiGraphicsExtractor g, PlayerLayout.Rect rect, String label,
                                    int accent, double mx, double my) {
        boolean hovered = rect.contains(mx, my);
        MenuChrome.round(g, rect.x(), rect.y(), rect.right(), rect.bottom(),
            MenuChrome.tint(accent, hovered ? 100 : 48));
        int width = mc.font.width(label);
        g.text(mc.font, label, rect.x() + (rect.width() - width) / 2,
            rect.y() + (rect.bottom() - rect.y() - 9) / 2, 0xfff5effa, true);
    }

    private void drawExpandedControl(GuiGraphicsExtractor g, PlayerLayout.Rect rect, String glyph,
                                     boolean enabled, int accent, double mx, double my, boolean primary) {
        boolean hovered = enabled && rect.contains(mx, my);
        if (primary || hovered) {
            MenuChrome.round(g, rect.x(), rect.y(), rect.right(), rect.bottom(),
                MenuChrome.tint(accent, hovered ? 100 : 48));
        }
        int color = enabled ? accent : MenuChrome.tint(accent, 110);
        int cx = (rect.x() + rect.right()) / 2, cy = (rect.y() + rect.bottom()) / 2;
        MenuChrome.transport(g::fill, glyph, cx, cy, color, 0);
    }

    private void drawControl(GuiGraphicsExtractor g, PlayerLayout.Rect rect, String glyph,
                             boolean enabled, int accent, double mx, double my, boolean primary) {
        if (rect == null) return;
        boolean hovered = rect.contains(mx, my);
        if (primary || hovered) {
            MenuChrome.round(g, rect.x(), rect.y(), rect.right(), rect.bottom(),
                MenuChrome.tint(accent, hovered ? 100 : 48));
        }
        int color = enabled ? accent : MenuChrome.tint(accent, 110);
        int cx = (rect.x() + rect.right()) / 2, cy = (rect.y() + rect.bottom()) / 2;
        if ("open".equals(glyph)) {
            MenuChrome.chevron(g, cx - 2, cy - 2, true, color);
        } else {
            MenuChrome.transport(g::fill, glyph, cx, cy, color, 0);
        }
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
