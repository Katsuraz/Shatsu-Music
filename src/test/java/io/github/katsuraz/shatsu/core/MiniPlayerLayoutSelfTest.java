package io.github.katsuraz.shatsu.core;

/** Pure geometry regression tests for the interactive gameplay mini-player. */
public final class MiniPlayerLayoutSelfTest {
    private static int checks;

    private MiniPlayerLayoutSelfTest() {}

    public static void main(String[] args) {
        wideControlsAndHitTargets();
        mediumControlsStayCompact();
        leadingControlsStayInside();
        compactVisualLayout();
        narrowControlsKeepAnExpandTarget();
        invalidBoundsHaveNoHitTargets();
        expandedPanelFitsAndAnchors();
        expandedPanelFailsSafely();
        queueOffsetClampsToVisibleRows();
        System.out.println("MiniPlayerLayoutSelfTest: " + checks + " checks passed");
    }

    private static void wideControlsAndHitTargets() {
        var panel = new PlayerLayout.Rect(20, 30, 260, 68);
        var controls = MiniPlayerLayout.controls(panel);
        check(controls.previous() != null && controls.play() != null
            && controls.next() != null && controls.open() != null,
            "wide panel exposes previous, play/pause, expand and open");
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
        check(hit(controls, panel, controls.open()) == MiniPlayerLayout.Action.EXPAND,
            "chevron expands the HUD in place");
        check(MiniPlayerLayout.hit(controls, panel, panel.x() + 8, panel.y() + 8)
            == MiniPlayerLayout.Action.OPEN, "panel body opens the Now Playing overlay");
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

    private static void leadingControlsStayInside() {
        var panel = new PlayerLayout.Rect(12, 20, 252, 58);
        var controls = MiniPlayerLayout.controls(panel, true);
        check(controls.open() != null && controls.previous() != null
            && controls.play() != null && controls.next() != null,
            "leading artwork mode keeps all transport controls");
        check(inside(panel, controls.open()) && inside(panel, controls.previous())
            && inside(panel, controls.play()) && inside(panel, controls.next()),
            "leading transport bounds stay inside the panel");
        check(controls.open().right() <= controls.previous().x()
            && controls.previous().right() <= controls.play().x()
            && controls.play().right() <= controls.next().x(),
            "leading controls preserve consistent gaps");
    }

    private static void compactVisualLayout() {
        var leftPanel = new PlayerLayout.Rect(8, 8, 166, 46);
        var left = MiniPlayerLayout.compact(leftPanel, 28, 1, true);
        check(left.artwork() != null && left.title() != null && left.artist() != null
            && left.progress() != null && left.controls() != null,
            "standard HUD exposes artwork, two-line metadata, progress and controls");
        check(inside(leftPanel, left.artwork()) && inside(leftPanel, left.title())
            && inside(leftPanel, left.artist()) && inside(leftPanel, left.progress()),
            "standard HUD visual regions stay inside the panel");
        check(left.artwork().right() <= left.title().x()
            && left.title().right() <= left.controls().play().x(),
            "left artwork, metadata and right transport do not overlap");

        var rightPanel = new PlayerLayout.Rect(8, 8, 248, 46);
        var right = MiniPlayerLayout.compact(rightPanel, 28, 2, true);
        check(right.artwork() != null && right.controls().open().x() < right.title().x(),
            "right artwork moves transport to the leading edge");
        check(right.controls().next().right() <= right.title().x()
            && right.title().right() <= right.artwork().x(),
            "leading transport, metadata and right artwork do not overlap");

        var tallPanel = new PlayerLayout.Rect(8, 8, 248, 74);
        var tall = MiniPlayerLayout.compact(tallPanel, 46, 0, true);
        check(tall.status() != null && inside(tallPanel, tall.status()),
            "tall HUD exposes a bounded playback status row");
        var tinyPanel = new PlayerLayout.Rect(0, 0, 64, 24);
        var tiny = MiniPlayerLayout.compact(tinyPanel, 0, 0, true);
        check(tiny.title().width() > 0 && tiny.progress().width() > 0
            && inside(tinyPanel, tiny.title()),
            "small HUD keeps a usable title and progress region");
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

    private static void expandedPanelFitsAndAnchors() {
        var topAnchor = new PlayerLayout.Rect(8, 8, 166, 46);
        var top = MiniPlayerLayout.expanded(1280, 720, topAnchor);
        check(top != null && inside(new PlayerLayout.Rect(0, 0, 1280, 720), top.panel()),
            "expanded panel fits the standard viewport");
        check(top.panel().y() >= topAnchor.bottom() + 8,
            "top-corner player expands below its anchor");
        check(inside(top.panel(), top.artwork()) && inside(top.panel(), top.title())
            && inside(top.panel(), top.artist()) && inside(top.panel(), top.status())
            && inside(top.panel(), top.collapse()) && inside(top.panel(), top.queueButton())
            && inside(top.panel(), top.seek()) && inside(top.panel(), top.controls().previous())
            && inside(top.panel(), top.controls().play()) && inside(top.panel(), top.controls().next())
            && inside(top.panel(), top.queueViewport()),
            "expanded content stays inside the panel");
        check(top.queueRows().size() >= 1 && top.queueRows().size() <= 3,
            "expanded queue preview is bounded to one through three rows");
        for (var row : top.queueRows()) check(inside(top.queueViewport(), row),
            "queue preview row stays inside its scroll viewport");
        for (int i = 1; i < top.queueRows().size(); i++) {
            check(!overlaps(top.queueRows().get(i - 1), top.queueRows().get(i)),
                "queue preview rows do not overlap");
        }

        var bottomAnchor = new PlayerLayout.Rect(1112, 630, 1272, 668);
        var bottom = MiniPlayerLayout.expanded(1280, 720, bottomAnchor);
        check(bottom != null && bottom.panel().bottom() <= bottomAnchor.y() - 8,
            "bottom-corner player expands above its anchor");
        var small = MiniPlayerLayout.expanded(320, 240, new PlayerLayout.Rect(8, 8, 166, 46));
        check(small != null && inside(new PlayerLayout.Rect(0, 0, 320, 240), small.panel()),
            "expanded panel remains bounded on a small supported viewport");
    }

    private static void expandedPanelFailsSafely() {
        check(MiniPlayerLayout.expanded(247, 720, new PlayerLayout.Rect(8, 8, 160, 46)) == null,
            "expanded panel is unavailable when the viewport is too narrow");
        check(MiniPlayerLayout.expanded(1280, 195, new PlayerLayout.Rect(8, 8, 160, 46)) == null,
            "expanded panel is unavailable when the viewport is too short");
        check(MiniPlayerLayout.expanded(1280, 720, null) == null,
            "expanded panel handles a missing anchor");
    }

    private static void queueOffsetClampsToVisibleRows() {
        check(MiniPlayerLayout.clampQueueOffset(9, 10, 3) == 7,
            "queue offset clamps to the last full viewport");
        check(MiniPlayerLayout.clampQueueOffset(-4, 10, 3) == 0,
            "queue offset clamps below zero");
        check(MiniPlayerLayout.clampQueueOffset(4, 2, 3) == 0,
            "short queue cannot scroll past its end");
        check(MiniPlayerLayout.clampQueueOffset(4, 8, 0) == 0,
            "queue with no visible rows has no scroll offset");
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
