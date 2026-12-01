package io.github.katsuraz.shatsu.core;

/** Shared draw and hit geometry for the optional gameplay mini-player controls. */
public final class MiniPlayerLayout {
    private MiniPlayerLayout() {}

    public enum Action { NONE, OPEN, PREVIOUS, PLAY_PAUSE, NEXT }

    public record Controls(PlayerLayout.Rect previous, PlayerLayout.Rect play,
                           PlayerLayout.Rect next, PlayerLayout.Rect open, int contentRight) {}

    /** Test-first placeholder; the next implementation commit fills responsive hit targets. */
    public static Controls controls(PlayerLayout.Rect panel) {
        return new Controls(null, null, null, null, panel == null ? 0 : panel.right());
    }

    public static Action hit(Controls controls, PlayerLayout.Rect panel, double x, double y) {
        return Action.NONE;
    }
}
