package io.github.katsuraz.shatsu.core;

/** Keeps keyboard focus policy explicit when switching quick overlay modes. */
public final class QuickSearchFocus {
    private QuickSearchFocus() {}

    public static boolean shouldFocus(boolean quickMode, boolean nowPlaying, boolean queryVisible) {
        return quickMode && !nowPlaying && queryVisible;
    }
}
