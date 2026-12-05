package io.github.katsuraz.shatsu.core;

import io.github.katsuraz.shatsu.lyrics.VisualBudget;

/** Final pure acceptance matrix for GUI scaling, responsive settings bounds and visual-budget hysteresis. */
public final class ResponsiveAcceptanceSelfTest {
    private static int checks;

    private ResponsiveAcceptanceSelfTest() {}

    public static void main(String[] args) {
        viewportMatrix();
        settingsMatrix();
        settingsDensityMatrix();
        lyricListDensityMatrix();
        visualBudgetHysteresis();
        System.out.println("ResponsiveAcceptanceSelfTest: " + checks + " checks passed");
    }

    private static void viewportMatrix() {
        int[] widths = {1, 80, 160, 230, 320, 360, 480, 640, 854, 1280, 1920, 2560};
        int[] heights = {1, 90, 160, 180, 240, 360, 480, 720, 1080, 1440};
        for (int width : widths) {
            for (int height : heights) {
                var base = MenuViewport.fit(width, height);
                check(base.width() > 0 && base.height() == 420, "positive logical viewport");
                check(Float.isFinite(base.scale()) && base.scale() > 0, "finite GUI scale");
                for (double coordinate : new double[] {0, 1, 17.25, base.width() / 2.0, base.width()}) {
                    check(Math.abs(base.logical(coordinate * base.scale()) - coordinate) < .001,
                        "draw/input transform round trip");
                }
                for (int size = 0; size < 3; size++) {
                    var panel = MenuViewport.panel(width, height, size);
                    int panelWidth = PlayerLayout.menuWidth(base.width(), size);
                    int panelHeight = PlayerLayout.menuHeight(base.height(), size);
                    check(Float.isFinite(panel.scale()) && panel.scale() > 0
                            && panel.scale() <= base.scale(), "panel scale remains bounded");
                    check(panel.width() > 0 && panel.height() > 0, "panel logical bounds remain positive");
                    if (width >= 12) {
                        check(panelWidth * base.scale() <= width + .01
                                && panelHeight * base.scale() <= height + .01,
                            "menu remains inside physical GUI viewport " + width + "x" + height);
                    }
                    check(Math.abs((panel.width() - 16) * panel.scale()
                            - panelWidth * base.scale()) <= panel.scale() + .01,
                        "panel width transform preserves measured bounds");
                    check(Math.abs((panel.height() - 16) * panel.scale()
                            - panelHeight * base.scale()) <= panel.scale() + .01,
                        "panel height transform preserves measured bounds");
                }
            }
        }
    }

    private static void settingsMatrix() {
        for (int width : new int[] {230, 260, 320, 480, 640, 900}) {
            for (int height : new int[] {178, 220, 280, 420}) {
                int left = 13, top = 7, right = left + width, bottom = top + height;
                var layout = SettingsLayout.create(left, right, top, bottom);
                var area = layout.area();
                check(area.x() >= left && area.right() <= right
                        && area.y() >= top && area.bottom() <= bottom,
                    "settings content stays inside panel");
                check(layout.status().x() >= area.x() && layout.status().right() <= area.right()
                        && layout.status().y() >= area.y(),
                    "settings status stays inside content width");
                check(layout.preset().x() >= area.x() && layout.preset().right() <= area.right()
                        && layout.route().x() >= area.x() && layout.route().right() <= area.right(),
                    "settings controls stay inside content width");
                check(layout.preset().bottom() < layout.route().y(),
                    "settings controls keep vertical separation");
            }
        }
    }


    private static void settingsDensityMatrix() {
        for (int height : new int[] {178, 188, 200, 220, 280, 420}) {
            var compact = SettingsStudio.appearance(0, 320, 0, height, true);
            int space = compact.contentBottom() - compact.contentTop();
            check(compact.rowStep() == SettingsStudio.rowStep(space), "settings row density follows available height");
            check(compact.contentTop() < compact.contentBottom(), "nested settings content remains ordered at height " + height);
            check(SettingsStudio.visibleRows(space, compact.rowStep()) == Math.max(1, space / compact.rowStep()),
                "nested settings exposes a scrollable row at height " + height);
            var first = compact.row(0);
            var control = compact.control(0);
            check(first.y() >= compact.contentTop() && control.y() >= first.y()
                    && control.bottom() <= first.bottom() && control.right() <= first.right(),
                "compact settings control remains inside its row at height " + height);
        }
        check(SettingsStudio.rowStep(89) == 20 && SettingsStudio.rowStep(90) == 23
                && SettingsStudio.rowStep(119) == 23 && SettingsStudio.rowStep(120) == 26,
            "settings row density thresholds are stable");
        check(SettingsStudio.visibleRows(1, 20) == 1 && SettingsStudio.visibleRows(0, 20) == 0,
            "partial content remains scrollable while empty content does not");
    }
    private static void lyricListDensityMatrix() {
        for (int panelHeight : new int[] {80, 96, 97, 112, 113, 125, 126, 129, 130, 144, 160, 180, 220}) {
            int contentHeight = panelHeight - 96;
            int plainRows = SettingsStudio.visibleRows(contentHeight, 17);
            int versionRows = SettingsStudio.visibleRows(contentHeight, 30);
            check(plainRows == (contentHeight <= 0 ? 0 : Math.max(1, contentHeight / 17)),
                "plain lyric visible rows match clipped content at panel height " + panelHeight);
            check(versionRows == (contentHeight <= 0 ? 0 : Math.max(1, contentHeight / 30)),
                "version visible rows match clipped content at panel height " + panelHeight);
        }
        check(SettingsStudio.visibleRows(17, 17) == 1 && SettingsStudio.visibleRows(17, 30) == 1,
            "partially visible plain lyric and version rows remain scrollable");
    }

    private static void visualBudgetHysteresis() {
        var budget = new VisualBudget();
        check(!budget.reduced(), "visual budget starts at full quality");
        for (double invalid : new double[] {Double.NaN, Double.POSITIVE_INFINITY, 0, -0.01, 1.01}) {
            budget.sample(invalid, true);
            check(!budget.reduced(), "invalid frame sample is ignored");
        }
        for (int i = 0; i < 160; i++) budget.sample(.05, true);
        check(budget.reduced(), "sustained slow menu frames reduce optional visuals");
        for (int i = 0; i < 250; i++) budget.sample(.016, true);
        check(budget.reduced(), "quality does not oscillate during recovery window");
        for (int i = 250; i < 420; i++) budget.sample(.016, true);
        check(!budget.reduced(), "sustained recovery restores optional visuals");
        for (int i = 0; i < 160; i++) budget.sample(.05, true);
        check(budget.reduced(), "budget can reduce quality again after recovery");
        budget.sample(.05, false);
        check(!budget.reduced(), "disabled adaptive budget restores full quality immediately");
        for (int i = 0; i < 20; i++) budget.sample(.05, true);
        check(!budget.reduced(), "disabled state clears accumulated slow-frame history");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
}
