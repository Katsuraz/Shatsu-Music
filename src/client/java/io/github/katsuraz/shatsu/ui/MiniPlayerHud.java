package io.github.katsuraz.shatsu.ui;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.katsuraz.shatsu.core.*;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonInfo;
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
    private final HudCover cover;
    private final MarqueeText marquee = new MarqueeText();
    private boolean interactionMode;
    private boolean restoreMouseOnExit;

    /** Settings-screen preview instance; it never owns or intercepts gameplay input. */
    public MiniPlayerHud(Minecraft mc, ProviderSession playback, LyricDisplay settings) {
        this(mc, playback, null, settings, () -> {}, false);
    }

    /** Live gameplay instance with explicit mouse interaction support. */
    public MiniPlayerHud(Minecraft mc, ProviderSession playback, PlaylistSequence sequence,
                         LyricDisplay settings, Runnable openOverlay) {
        this(mc, playback, sequence, settings, openOverlay, true);
    }

    private MiniPlayerHud(Minecraft mc, ProviderSession playback, PlaylistSequence sequence,
                          LyricDisplay settings, Runnable openOverlay, boolean inputOwner) {
        this.mc = mc;
        this.playback = playback;
        this.sequence = sequence;
        this.settings = settings;
        this.openOverlay = openOverlay == null ? () -> {} : openOverlay;
        this.cover = new HudCover(mc);
        if (inputOwner) active = this;
    }

    /** Called only from the optional MouseHandler mixin; mode stays unavailable without it. */
    public static void markInputHookReady() { inputHookReady = true; }

    public static boolean interceptMouseButton(MouseButtonInfo button, int action) {
        MiniPlayerHud hud = active;
        return hud != null && hud.onMouseButton(button, action);
    }

    public static boolean interceptMouseScroll() {
        MiniPlayerHud hud = active;
        return hud != null && hud.onMouseScroll();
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
            var snapshot = playback.view().snapshot();
            if (snapshot != null && snapshot.track() != null) {
                var window = mc.getWindow();
                var bounds = settings.miniBounds(window.getGuiScaledWidth(), window.getGuiScaledHeight());
                var panel = new PlayerLayout.Rect(bounds.x(), bounds.y(),
                    bounds.x() + bounds.width(), bounds.y() + bounds.height());
                var controls = MiniPlayerLayout.controls(panel);
                var hit = MiniPlayerLayout.hit(controls, panel,
                    mc.mouseHandler.getScaledXPos(window), mc.mouseHandler.getScaledYPos(window));
                if (hit == MiniPlayerLayout.Action.OPEN) {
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
                        // Clicking outside the widget exits without leaking a block interaction.
                        exitInteractionMode(true);
                    }
                }
            }
        }
        // While the cursor is released for this explicit mode, no click reaches block/entity input.
        return true;
    }

    private boolean onMouseScroll() {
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
        // Prevent hotbar or item scrolling while the cursor is being used for the widget.
        return true;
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
        String symbol = status == Status.PLAYING ? "♪" : status == Status.BUFFERING ? "…" : status == Status.ERROR ? "!" : "II";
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
                g.text(mc.font, "♪", artX + size / 2 - 3, artY + size / 2 - 4, accent, true);
            } else {
                cover.draw(g, track, artX, artY, size, settings.animate(), bg);
            }
            tx = side == 1 ? x + size + 10 : x + 6;
            tw = w - size - 16;
        } else {
            g.text(mc.font, symbol, x + 6, ty, accent, true);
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
