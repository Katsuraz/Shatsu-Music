package io.github.katsuraz.shatsu.core;

/** Boundary and non-overlap checks for compact quick-panel geometry. */
public final class QuickPanelLayoutSelfTest {
    private static int checks;
    private QuickPanelLayoutSelfTest() {}

    public static void main(String[] args) {
        for (int width : new int[] {1, 48, 80, 100, 128, 150, 160, 186, 220, 249, 250, 320, 640, 1920}) {
            for (int height : new int[] {1, 80, 180, 240, 420, 1080}) verify(width, height);
        }
        System.out.println("QuickPanelLayoutSelfTest: " + checks + " checks passed");
    }

    private static void verify(int width, int height) {
        var layout = QuickPanelLayout.fit(width, height);
        var panel = layout.panel();
        check(panel.x() >= 0 && panel.y() >= 0 && panel.right() <= width && panel.bottom() <= height,
            "panel stays inside viewport " + width + "x" + height);
        check(panel.width() >= 0 && panel.height() >= 0, "panel dimensions never invert");
        for (var r : new PlayerLayout.Rect[] {layout.title(), layout.now(), layout.queue(),
                layout.fullMenu(), layout.close(), layout.searchInput(), layout.searchButton(), layout.list()}) {
            check(r.x() >= panel.x() && r.y() >= panel.y() && r.right() <= panel.right()
                    && r.bottom() <= panel.bottom() && r.width() >= 0 && r.height() >= 0,
                "child geometry remains inside panel " + width + "x" + height);
        }
        check(!overlap(layout.now(), layout.queue()) && !overlap(layout.queue(), layout.fullMenu())
                && !overlap(layout.fullMenu(), layout.close()), "header actions do not overlap");
        check(!overlap(layout.title(), layout.now()) && !overlap(layout.title(), layout.queue())
                && !overlap(layout.title(), layout.fullMenu()) && !overlap(layout.title(), layout.close()),
            "header title does not collide with actions");
        check(!overlap(layout.searchInput(), layout.searchButton()), "search input and button do not overlap");
    }

    private static boolean overlap(PlayerLayout.Rect a, PlayerLayout.Rect b) {
        return a.width() > 0 && b.width() > 0 && a.height() > 0 && b.height() > 0
            && a.x() < b.right() && b.x() < a.right() && a.y() < b.bottom() && b.y() < a.bottom();
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
}
