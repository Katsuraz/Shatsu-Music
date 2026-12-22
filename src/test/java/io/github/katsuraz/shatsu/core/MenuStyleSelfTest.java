package io.github.katsuraz.shatsu.core;

import io.github.katsuraz.shatsu.lyrics.LyricsFit;

/** Contrast and Liquid Glass token checks for shared Settings and auxiliary-page surfaces. */
public final class MenuStyleSelfTest {
    public static void main(String[] args) {
        check(MenuStyle.PANEL_ALPHA > 180 && MenuStyle.PANEL_ALPHA < 255, "panel surface remains translucent");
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

                // Shared Liquid Glass rim and sheen tokens
                check((style.topSheen(0) >>> 24) == 0, "top sheen respects zero alpha");
                check((style.bottomEdge(0) >>> 24) == 0, "bottom edge respects zero alpha");
                check((style.rimHighlight(0) >>> 24) == 0, "rim highlight respects zero alpha");
                check((style.rimShade(0) >>> 24) == 0, "rim shade respects zero alpha");
                int panelSheen = style.topSheen(MenuStyle.PANEL_ALPHA) >>> 24;
                int panelEdge = style.bottomEdge(MenuStyle.PANEL_ALPHA) >>> 24;
                int rimLeft = style.rimHighlight(MenuStyle.PANEL_ALPHA) >>> 24;
                int rimRight = style.rimShade(MenuStyle.PANEL_ALPHA) >>> 24;
                check(panelSheen > 0 && panelSheen <= 34, "restrained top sheen alpha");
                check(panelEdge > 0 && panelEdge <= 72, "restrained bottom edge alpha");
                check(rimLeft > rimRight && rimRight > 0, "bevel highlight stronger than shade");
                check(style.buttonSheen(false, false, 1f) == 0, "disabled button has no sheen");
                check((style.buttonSheen(false, true, 1f) >>> 24) > (style.buttonSheen(false, true, 0f) >>> 24), "hover increases button sheen");
                check((style.buttonSheen(true, true, 0f) >>> 24) > (style.buttonSheen(false, true, 0f) >>> 24), "selected increases button sheen");
                check((style.buttonSheen(false, true, Float.NaN) >>> 24) == (style.buttonSheen(false, true, 0f) >>> 24), "NaN hover is sanitized");
            }
        }
        System.out.println("Menu style self-test passed");
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
