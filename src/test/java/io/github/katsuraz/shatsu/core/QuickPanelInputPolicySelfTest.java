package io.github.katsuraz.shatsu.core;

/** Regression checks for quick-panel keyboard routing between search and Now Playing. */
public final class QuickPanelInputPolicySelfTest {
    private static int checks;
    private QuickPanelInputPolicySelfTest() {}

    public static void main(String[] args) {
        check(QuickPanelInputPolicy.shouldSubmitSearch(true, false, false, false, false, false, false),
            "Enter submits from visible search");
        check(!QuickPanelInputPolicy.shouldSubmitSearch(false, false, false, false, false, false, false),
            "non-confirmation key does not submit");
        check(!QuickPanelInputPolicy.shouldSubmitSearch(true, true, false, false, false, false, false),
            "hidden search does not submit while quick Now Playing is visible");
        check(!QuickPanelInputPolicy.shouldSubmitSearch(true, false, true, false, false, false, false),
            "full Now Playing does not submit search");
        check(!QuickPanelInputPolicy.shouldSubmitSearch(true, false, false, true, false, false, false),
            "queue does not submit search");
        check(!QuickPanelInputPolicy.shouldSubmitSearch(true, false, false, false, true, false, false),
            "library does not submit search");
        check(!QuickPanelInputPolicy.shouldSubmitSearch(true, false, false, false, false, true, false),
            "lyrics does not submit search");
        check(!QuickPanelInputPolicy.shouldSubmitSearch(true, false, false, false, false, false, true),
            "audio page does not submit search");
        System.out.println("QuickPanelInputPolicySelfTest: " + checks + " checks passed");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
}
