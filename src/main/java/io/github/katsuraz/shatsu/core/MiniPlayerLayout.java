package io.github.katsuraz.shatsu.core;

import java.util.ArrayList;
import java.util.List;

/** Shared draw and hit geometry for the optional gameplay mini-player. */
public final class MiniPlayerLayout {
    private MiniPlayerLayout() {}

    public enum Action { NONE, OPEN, EXPAND, PREVIOUS, PLAY_PAUSE, NEXT }

    public record Controls(PlayerLayout.Rect previous, PlayerLayout.Rect play,
                           PlayerLayout.Rect next, PlayerLayout.Rect open, int contentRight) {}

    public record Compact(PlayerLayout.Rect artwork, PlayerLayout.Rect title,
                          PlayerLayout.Rect artist, PlayerLayout.Rect status,
                          PlayerLayout.Rect progress, Controls controls) {}

    public record ExpandedControls(PlayerLayout.Rect previous, PlayerLayout.Rect play,
                                   PlayerLayout.Rect next) {}

    public record Expanded(PlayerLayout.Rect panel, PlayerLayout.Rect artwork,
                           PlayerLayout.Rect title, PlayerLayout.Rect artist, PlayerLayout.Rect status,
                           PlayerLayout.Rect collapse, PlayerLayout.Rect queueButton,
                           PlayerLayout.Rect seek, ExpandedControls controls,
                           PlayerLayout.Rect queueViewport, List<PlayerLayout.Rect> queueRows) {}

    /** Controls can sit on either edge so artwork placement never collides with transport. */
    public static Controls controls(PlayerLayout.Rect panel) { return controls(panel, false); }

    public static Controls controls(PlayerLayout.Rect panel, boolean leading) {
        if (panel == null || panel.width() < 42 || panel.bottom() - panel.y() < 18) {
            return new Controls(null, null, null, null, panel == null ? 0 : panel.right());
        }
        int buttonHeight = Math.min(18, panel.bottom() - panel.y() - 4);
        int top = panel.y() + (panel.bottom() - panel.y() - buttonHeight) / 2;
        if (leading) {
            int x = panel.x() + 4;
            PlayerLayout.Rect open = new PlayerLayout.Rect(x, top, x + 16, top + buttonHeight);
            x = open.right() + 4;
            PlayerLayout.Rect previous = null, play = null, next = null;
            if (panel.width() >= 220) {
                previous = new PlayerLayout.Rect(x, top, x + 16, top + buttonHeight);
                x = previous.right() + 4;
                play = new PlayerLayout.Rect(x, top, x + 16, top + buttonHeight);
                x = play.right() + 4;
                next = new PlayerLayout.Rect(x, top, x + 16, top + buttonHeight);
            } else if (panel.width() >= 150) {
                play = new PlayerLayout.Rect(x, top, x + 16, top + buttonHeight);
            }
            return new Controls(previous, play, next, open, panel.right() - 4);
        }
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

    /** Menu-like artwork, metadata, status and progress regions for the compact HUD. */
    public static Compact compact(PlayerLayout.Rect panel, int requestedArtwork, int artworkSide,
                                  boolean showControls) {
        if (panel == null || panel.width() <= 0 || panel.bottom() <= panel.y()) {
            return new Compact(null, null, null, null, null, null);
        }
        int side = Math.max(0, Math.min(2, artworkSide));
        Controls controls = showControls ? controls(panel, side == 2) : null;
        int left = panel.x() + 8, right = panel.right() - 8;
        if (controls != null) {
            if (side == 2) {
                PlayerLayout.Rect last = controls.next() != null ? controls.next()
                    : controls.play() != null ? controls.play()
                    : controls.previous() != null ? controls.previous() : controls.open();
                if (last != null) left = Math.max(left, last.right() + 4);
            } else {
                right = Math.min(right, controls.contentRight());
            }
        }
        PlayerLayout.Rect artwork = null;
        int size = Math.max(0, Math.min(requestedArtwork, panel.bottom() - panel.y() - 8));
        if (size >= 8 && side == 1) {
            int y = panel.y() + (panel.bottom() - panel.y() - size) / 2;
            artwork = new PlayerLayout.Rect(panel.x() + 7, y, panel.x() + 7 + size, y + size);
            left = Math.max(left, artwork.right() + 8);
        } else if (size >= 8 && side == 2) {
            int x = panel.right() - size - 7;
            int y = panel.y() + (panel.bottom() - panel.y() - size) / 2;
            artwork = new PlayerLayout.Rect(x, y, x + size, y + size);
            right = Math.min(right, artwork.x() - 8);
        }
        if (right <= left) {
            int center = panel.x() + panel.width() / 2;
            left = Math.max(panel.x() + 1, Math.min(panel.right() - 2, center - 1));
            right = left + 1;
        }
        int height = panel.bottom() - panel.y();
        int progressY = panel.bottom() - 4;
        PlayerLayout.Rect progress = new PlayerLayout.Rect(panel.x() + 7, progressY,
            panel.right() - 7, progressY + 2);
        int titleY = height < 30 ? panel.y() + Math.max(2, (height - 9) / 2) : panel.y() + 5;
        PlayerLayout.Rect title = new PlayerLayout.Rect(left, titleY, right, titleY + 9);
        PlayerLayout.Rect artist = height >= 32
            ? new PlayerLayout.Rect(left, panel.y() + 17, right, panel.y() + 26) : null;
        PlayerLayout.Rect status = height >= 54
            ? new PlayerLayout.Rect(left, panel.y() + 30, right, panel.y() + 39) : null;
        return new Compact(artwork, title, artist, status, progress, controls);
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
        PlayerLayout.Rect artwork = new PlayerLayout.Rect(left + 12, top + 18, left + 62, top + 68);
        PlayerLayout.Rect title = new PlayerLayout.Rect(left + 72, top + 24, right - 38, top + 37);
        PlayerLayout.Rect artist = new PlayerLayout.Rect(left + 72, top + 39, right - 38, top + 52);
        PlayerLayout.Rect status = new PlayerLayout.Rect(left + 72, top + 54, right - 38, top + 67);
        PlayerLayout.Rect collapse = new PlayerLayout.Rect(right - 28, top + 8, right - 8, top + 28);
        PlayerLayout.Rect seek = new PlayerLayout.Rect(left + 14, top + 78, right - 14, top + 82);

        int center = left + width / 2;
        ExpandedControls controls = new ExpandedControls(
            new PlayerLayout.Rect(center - 47, top + 96, center - 25, top + 118),
            new PlayerLayout.Rect(center - 15, top + 93, center + 15, top + 121),
            new PlayerLayout.Rect(center + 25, top + 96, center + 47, top + 118));

        PlayerLayout.Rect queueButton = new PlayerLayout.Rect(right - 82, top + 128, right - 12, top + 147);
        PlayerLayout.Rect queueViewport = new PlayerLayout.Rect(left + 10, top + 151, right - 10, bottom - 8);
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
