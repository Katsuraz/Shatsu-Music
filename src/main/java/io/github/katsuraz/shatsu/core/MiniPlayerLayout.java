package io.github.katsuraz.shatsu.core;

/** Shared draw and hit geometry for the optional gameplay mini-player controls. */
public final class MiniPlayerLayout {
    private MiniPlayerLayout() {}

    public enum Action { NONE, OPEN, PREVIOUS, PLAY_PAUSE, NEXT }

    public record Controls(PlayerLayout.Rect previous, PlayerLayout.Rect play,
                           PlayerLayout.Rect next, PlayerLayout.Rect open, int contentRight) {}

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

    /** Panel body opens the compact player; specific controls take precedence. */
    public static Action hit(Controls controls, PlayerLayout.Rect panel, double x, double y) {
        if (controls == null || panel == null || controls.open() == null || !panel.contains(x, y)) {
            return Action.NONE;
        }
        if (controls.open().contains(x, y)) return Action.OPEN;
        if (controls.previous() != null && controls.previous().contains(x, y)) return Action.PREVIOUS;
        if (controls.play() != null && controls.play().contains(x, y)) return Action.PLAY_PAUSE;
        if (controls.next() != null && controls.next().contains(x, y)) return Action.NEXT;
        return Action.OPEN;
    }
}
