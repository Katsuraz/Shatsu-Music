package io.github.katsuraz.shatsu.core;

/** Regression coverage for focus handoff between quick search and Now Playing. */
public final class QuickSearchFocusSelfTest {
    private static int checks;

    private QuickSearchFocusSelfTest() {}

    public static void main(String[] args) {
        check(QuickSearchFocus.shouldFocus(true, false, true),
            "returning to visible quick search restores keyboard focus");
        check(!QuickSearchFocus.shouldFocus(true, true, false),
            "Now Playing never focuses the hidden search field");
        check(!QuickSearchFocus.shouldFocus(true, false, false),
            "hidden search field cannot receive focus");
        check(!QuickSearchFocus.shouldFocus(false, false, true),
            "full-screen menu focus policy remains unchanged");
        System.out.println("QuickSearchFocusSelfTest: " + checks + " checks passed");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
}
