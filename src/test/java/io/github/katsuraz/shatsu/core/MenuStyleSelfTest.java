package io.github.katsuraz.shatsu.core;

import io.github.katsuraz.shatsu.lyrics.LyricsFit;

/** Contrast checks for shared Settings and auxiliary-page text roles. */
public final class MenuStyleSelfTest {
    public static void main(String[] args) {
        int[] backgrounds = {0xff08090b, 0xff25223c, 0xfff5f1f8, 0xffb8a6a0, 0xff142a20};
        int[] accents = {0xff111111, 0xffb89be6, 0xffeeeeee, 0xff35dc85, 0xffed809a};
        for (int background : backgrounds) {
            for (int accent : accents) {
                MenuStyle style = MenuStyle.of(background, accent, 0xfff6eff9);
                check(LyricsFit.contrast(style.primaryText(), background) >= 4.49, "primary text contrast");
                check(LyricsFit.contrast(style.secondaryText(), background) >= 2.99, "secondary text contrast");
                check(LyricsFit.contrast(style.mutedText(), background) >= 2.99, "muted text contrast");
                check(LyricsFit.contrast(style.accentText(), background) >= 2.99, "accent text contrast");
                check(LyricsFit.contrast(style.dangerText(), background) >= 2.99, "danger text contrast");
                int disabled = style.button(false, false, 0);
                check(LyricsFit.contrast(style.buttonText(disabled, false), disabled) >= 2.99, "disabled button text contrast");
            }
        }
        System.out.println("Menu style self-test passed");
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
