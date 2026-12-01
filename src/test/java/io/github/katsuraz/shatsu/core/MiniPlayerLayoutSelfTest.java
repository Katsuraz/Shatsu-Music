package io.github.katsuraz.shatsu.core;

/** Pure geometry regression tests for the interactive gameplay mini-player. */
public final class MiniPlayerLayoutSelfTest {
    private static int checks;

    private MiniPlayerLayoutSelfTest() {}

    public static void main(String[] args) {
        wideControlsAndHitTargets();
        mediumControlsStayCompact();
        narrowControlsKeepAnExpandTarget();
        invalidBoundsHaveNoHitTargets();
        System.out.println("MiniPlayerLayoutSelfTest: " + checks + " checks passed");
    }

    private static void wideControlsAndHitTargets() {
        var panel = new PlayerLayout.Rect(20, 30, 260, 68);
        var controls = MiniPlayerLayout.controls(panel);
        check(controls.previous() != null && controls.play() != null
            && controls.next() != null && controls.open() != null,
            "wide panel exposes previous, play/pause, next and open");
        check(inside(panel, controls.previous()) && inside(panel, controls.play())
            && inside(panel, controls.next()) && inside(panel, controls.open()),
            "wide control bounds stay inside the panel");
        check(!overlaps(controls.previous(), controls.play())
            && !overlaps(controls.play(), controls.next())
            && !overlaps(controls.next(), controls.open()),
            "wide hit targets do not overlap");
        check(controls.contentRight() <= controls.previous().x(),
            "track text is reserved before the first control");
        check(hit(controls, panel, controls.previous()) == MiniPlayerLayout.Action.PREVIOUS,
            "previous hit target maps to previous");
        check(hit(controls, panel, controls.play()) == MiniPlayerLayout.Action.PLAY_PAUSE,
            "play hit target maps to play/pause");
        check(hit(controls, panel, controls.next()) == MiniPlayerLayout.Action.NEXT,
            "next hit target maps to next");
        check(hit(controls, panel, controls.open()) == MiniPlayerLayout.Action.OPEN,
            "open hit target maps to expand");
        check(MiniPlayerLayout.hit(controls, panel, panel.x() + 8, panel.y() + 8)
            == MiniPlayerLayout.Action.OPEN, "panel body opens the compact overlay");
        check(MiniPlayerLayout.hit(controls, panel, panel.right(), panel.y() + 8)
            == MiniPlayerLayout.Action.NONE, "right panel edge is half-open");
    }

    private static void mediumControlsStayCompact() {
        var panel = new PlayerLayout.Rect(0, 0, 180, 38);
        var controls = MiniPlayerLayout.controls(panel);
        check(controls.previous() == null && controls.next() == null,
            "medium panel omits side transport actions");
        check(controls.play() != null && controls.open() != null,
            "medium panel keeps play/pause and expand");
        check(!overlaps(controls.play(), controls.open()), "medium targets do not overlap");
    }

    private static void narrowControlsKeepAnExpandTarget() {
        var panel = new PlayerLayout.Rect(0, 0, 120, 24);
        var controls = MiniPlayerLayout.controls(panel);
        check(controls.previous() == null && controls.play() == null && controls.next() == null,
            "narrow panel avoids cramped transport buttons");
        check(controls.open() != null && inside(panel, controls.open()),
            "narrow panel keeps one usable expand target");
    }

    private static void invalidBoundsHaveNoHitTargets() {
        var panel = new PlayerLayout.Rect(0, 0, 30, 12);
        var controls = MiniPlayerLayout.controls(panel);
        check(controls.open() == null, "undersized panel has no buttons");
        check(MiniPlayerLayout.hit(controls, panel, 4, 4) == MiniPlayerLayout.Action.NONE,
            "undersized panel cannot dispatch a click");
        check(MiniPlayerLayout.controls(null).open() == null, "null panel is safe");
    }

    private static MiniPlayerLayout.Action hit(MiniPlayerLayout.Controls controls,
                                                PlayerLayout.Rect panel, PlayerLayout.Rect target) {
        return MiniPlayerLayout.hit(controls, panel, target.x() + target.width() / 2.0,
            target.y() + (target.bottom() - target.y()) / 2.0);
    }

    private static boolean inside(PlayerLayout.Rect outer, PlayerLayout.Rect inner) {
        return inner != null && inner.width() > 0 && inner.bottom() > inner.y()
            && inner.x() >= outer.x() && inner.y() >= outer.y()
            && inner.right() <= outer.right() && inner.bottom() <= outer.bottom();
    }

    private static boolean overlaps(PlayerLayout.Rect a, PlayerLayout.Rect b) {
        return a != null && b != null && a.x() < b.right() && b.x() < a.right()
            && a.y() < b.bottom() && b.y() < a.bottom();
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
}
