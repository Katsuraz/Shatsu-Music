package io.github.katsuraz.shatsu.core;

/** Regression coverage for quick-overlay draw and inverse pointer transforms. */
public final class QuickOpenMotionSelfTest {
    private static int checks;

    private QuickOpenMotionSelfTest() {}

    public static void main(String[] args) {
        inverseMappingMatchesRenderedFrame();
        reducedMotionUsesIdentityTransform();
        animationClampsAtBothEnds();
        System.out.println("QuickOpenMotionSelfTest: " + checks + " checks passed");
    }

    private static void inverseMappingMatchesRenderedFrame() {
        for (long elapsed : new long[] {0L, 90_000_000L, 180_000_000L, 300_000_000L}) {
            var frame = QuickOpenMotion.frame(elapsed, true, 175f, 135f);
            double logicalX = 243.25, logicalY = 91.75;
            double renderedX = logicalX * frame.scale() + frame.tx();
            double renderedY = logicalY * frame.scale() + frame.ty();
            check(close(frame.x(renderedX), logicalX),
                "mouse X maps back to the rendered logical point at " + elapsed);
            check(close(frame.y(renderedY), logicalY),
                "mouse Y maps back to the rendered logical point at " + elapsed);
        }
    }

    private static void reducedMotionUsesIdentityTransform() {
        var frame = QuickOpenMotion.frame(0L, false, 175f, 135f);
        check(frame.scale() == 1f && frame.tx() == 0f && frame.ty() == 0f,
            "reduced motion skips the entrance transform");
        check(frame.x(243.25) == 243.25 && frame.y(91.75) == 91.75,
            "reduced-motion pointer coordinates remain unchanged");
    }

    private static void animationClampsAtBothEnds() {
        var start = QuickOpenMotion.frame(-1L, true, 175f, 135f);
        var zero = QuickOpenMotion.frame(0L, true, 175f, 135f);
        check(close(start.scale(), zero.scale()) && close(start.tx(), zero.tx())
            && close(start.ty(), zero.ty()), "negative elapsed time clamps to the start frame");
        var end = QuickOpenMotion.frame(QuickOpenMotion.DURATION, true, 175f, 135f);
        var after = QuickOpenMotion.frame(QuickOpenMotion.DURATION + 1L, true, 175f, 135f);
        check(end.scale() == 1f && end.tx() == 0f && end.ty() == 0f,
            "animation reaches identity at its duration");
        check(after.scale() == 1f && after.tx() == 0f && after.ty() == 0f,
            "animation stays at identity after completion");
    }

    private static boolean close(double actual, double expected) {
        return Math.abs(actual - expected) < 0.0001;
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) throw new AssertionError(message);
    }
}
