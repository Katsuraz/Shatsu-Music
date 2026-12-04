package io.github.katsuraz.shatsu.core;

import java.util.ArrayList;
import java.util.List;

/** Shared draw and hit geometry for the optional gameplay mini-player. */
public final class MiniPlayerLayout {
    private MiniPlayerLayout() {}

    public enum Action { NONE, OPEN, EXPAND, PREVIOUS, PLAY_PAUSE, NEXT }

    public record Controls(PlayerLayout.Rect previous, PlayerLayout.Rect play,
                           PlayerLayout.Rect next, PlayerLayout.Rect open, int contentRight) {}

    public record ExpandedControls(PlayerLayout.Rect previous, PlayerLayout.Rect play,
                                   PlayerLayout.Rect next) {}

    public record Expanded(PlayerLayout.Rect panel, PlayerLayout.Rect artwork,
                           PlayerLayout.Rect title, PlayerLayout.Rect artist, PlayerLayout.Rect status,
                           PlayerLayout.Rect collapse, PlayerLayout.Rect queueButton,
                           PlayerLayout.Rect seek, ExpandedControls controls,
                           PlayerLayout.Rect queueViewport, List<PlayerLayout.Rect> queueRows) {}

    /**
     * Allocates progressively richer controls as the widget grows. Every rectangle is
     * half-open, centered vertically, and kept inside the visible panel.
     */
    public static Controls controls(PlayerLayout.Rect panel) {
        if (panel == null || panel.width() < 42 || panel.bottom() - panel.y() < 18) {
            return new Controls(null, null, null, null, panel == null ? 0 : panel.right());
        }
        int buttonHeight = Math.min(18, panel.bottom() - panel.y() - 4);
        int top = panel.y() + (panel.bottom() - panel.y() - buttonHeight) / 2;
        int right = panel.right() - 4;
        PlayerLayout.Rect open = new PlayerLayout.Rect(right - 16, top, right, top + buttonHeight);
        PlayerLayout.Rect previous = null, play = null, next = null;
        int contentRight = open.x() - 4;

        if (panel.width() >= 150) {
            play = new PlayerLayout.Rect(open.x() - 20, top, open.x() - 4, top + buttonHeight);
            contentRight = play.x() - 4;
        }
        if (panel.width() >= 220) {
            next = new PlayerLayout.Rect(play.x() - 20, top, play.x() - 4, top + buttonHeight);
            previous = new PlayerLayout.Rect(next.x() - 20, top, next.x() - 4, top + buttonHeight);
            contentRight = previous.x() - 4;
        }
        return new Controls(previous, play, next, open, contentRight);
    }

    /** Creates a transient expanded panel anchored to the current compact HUD position. */
    public static Expanded expanded(int screenWidth, int screenHeight, PlayerLayout.Rect anchor) {
        if (anchor == null || screenWidth < 248 || screenHeight < 196) return null;
        int width = Math.min(340, screenWidth - 16);
        int height = Math.min(224, screenHeight - 16);
        if (width < 232 || height < 196) return null;

        int left = anchor.x() + anchor.width() / 2 < screenWidth / 2 ? 8 : screenWidth - width - 8;
        int top = anchor.y() + (anchor.bottom() - anchor.y()) / 2 < screenHeight / 2
            ? anchor.bottom() + 8 : anchor.y() - height - 8;
        left = Math.max(8, Math.min(screenWidth - width - 8, left));
        top = Math.max(8, Math.min(screenHeight - height - 8, top));

        int right = left + width, bottom = top + height;
        PlayerLayout.Rect panel = new PlayerLayout.Rect(left, top, right, bottom);
        PlayerLayout.Rect artwork = new PlayerLayout.Rect(left + 12, top + 12, left + 62, top + 62);
        PlayerLayout.Rect title = new PlayerLayout.Rect(left + 72, top + 15, right - 38, top + 30);
        PlayerLayout.Rect artist = new PlayerLayout.Rect(left + 72, top + 31, right - 38, top + 46);
        PlayerLayout.Rect status = new PlayerLayout.Rect(left + 72, top + 47, right - 38, top + 62);
        PlayerLayout.Rect collapse = new PlayerLayout.Rect(right - 28, top + 8, right - 8, top + 28);
        PlayerLayout.Rect seek = new PlayerLayout.Rect(left + 14, top + 76, right - 14, top + 80);

        int center = left + width / 2;
        ExpandedControls controls = new ExpandedControls(
            new PlayerLayout.Rect(center - 47, top + 96, center - 25, top + 118),
            new PlayerLayout.Rect(center - 15, top + 93, center + 15, top + 121),
            new PlayerLayout.Rect(center + 25, top + 96, center + 47, top + 118));

        PlayerLayout.Rect queueButton = new PlayerLayout.Rect(right - 76, top + 128, right - 12, top + 147);
        PlayerLayout.Rect queueViewport = new PlayerLayout.Rect(left + 10, top + 150, right - 10, bottom - 8);
        int visibleRows = Math.min(3, Math.max(0, (queueViewport.bottom() - queueViewport.y() + 1) / 22));
        List<PlayerLayout.Rect> queueRows = new ArrayList<>(visibleRows);
        for (int i = 0; i < visibleRows; i++) {
            int rowTop = queueViewport.y() + i * 22;
            queueRows.add(new PlayerLayout.Rect(queueViewport.x(), rowTop,
                queueViewport.right(), Math.min(queueViewport.bottom(), rowTop + 20)));
        }
        return new Expanded(panel, artwork, title, artist, status, collapse, queueButton,
            seek, controls, queueViewport, List.copyOf(queueRows));
    }

    public static int clampQueueOffset(int offset, int total, int visibleRows) {
        if (total <= 0 || visibleRows <= 0) return 0;
        int maximum = Math.max(0, total - visibleRows);
        return Math.max(0, Math.min(maximum, offset));
    }

    /** The compact panel body opens Now Playing; its chevron expands the HUD in place. */
    public static Action hit(Controls controls, PlayerLayout.Rect panel, double x, double y) {
        if (controls == null || panel == null || controls.open() == null || !panel.contains(x, y)) {
            return Action.NONE;
        }
        if (controls.open().contains(x, y)) return Action.EXPAND;
        if (controls.previous() != null && controls.previous().contains(x, y)) return Action.PREVIOUS;
        if (controls.play() != null && controls.play().contains(x, y)) return Action.PLAY_PAUSE;
        if (controls.next() != null && controls.next().contains(x, y)) return Action.NEXT;
        return Action.OPEN;
    }
}
