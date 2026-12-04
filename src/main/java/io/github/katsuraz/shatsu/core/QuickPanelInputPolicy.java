package io.github.katsuraz.shatsu.core;

/** Prevents hidden quick-panel search input from consuming confirmation while Now Playing is shown. */
public final class QuickPanelInputPolicy {
    private QuickPanelInputPolicy() {}

    public static boolean shouldSubmitSearch(boolean confirmation, boolean quickNowPlaying,
            boolean nowPlaying, boolean queueTab, boolean libraryTab, boolean lyricsTab, boolean audioTab) {
        return confirmation && !quickNowPlaying && !nowPlaying && !queueTab
            && !libraryTab && !lyricsTab && !audioTab;
    }
}
