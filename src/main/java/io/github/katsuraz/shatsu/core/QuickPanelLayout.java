package io.github.katsuraz.shatsu.core;

/** Responsive geometry shared by the compact quick overlay's drawing and pointer actions. */
public final class QuickPanelLayout {
    private QuickPanelLayout() {}

    public record Layout(PlayerLayout.Rect panel, PlayerLayout.Rect title,
                         PlayerLayout.Rect now, PlayerLayout.Rect queue,
                         PlayerLayout.Rect fullMenu, PlayerLayout.Rect close,
                         PlayerLayout.Rect searchInput, PlayerLayout.Rect searchButton,
                         PlayerLayout.Rect list, boolean compactHeader) {}

    public static Layout fit(int viewportWidth, int viewportHeight) {
        int width = Math.max(1, Math.min(350, Math.max(1, viewportWidth - 12)));
        if (viewportWidth < 160) width = Math.max(1, viewportWidth);
        int height = Math.max(1, Math.min(270, Math.max(1, viewportHeight - 10)));
        int left = Math.max(0, (viewportWidth - width) / 2);
        int top = Math.max(0, (viewportHeight - height) / 2);
        int right = Math.min(viewportWidth, left + width);
        int bottom = Math.min(viewportHeight, top + height);
        var panel = new PlayerLayout.Rect(left, top, Math.max(left, right), Math.max(top, bottom));

        int inset = Math.min(8, panel.width() / 2);
        int innerLeft = panel.x() + inset, innerRight = panel.right() - inset;
        int available = Math.max(0, innerRight - innerLeft);
        int headerTop = Math.min(panel.bottom(), panel.y() + 5);
        int headerBottom = Math.min(panel.bottom(), panel.y() + 24);
        boolean compact = panel.width() < 250;
        PlayerLayout.Rect now, queue, full, close;
        int titleRight;
        if (!compact) {
            close = rect(panel.right() - 27, headerTop, panel.right() - 8, headerBottom);
            full = rect(panel.right() - 82, headerTop, panel.right() - 31, headerBottom);
            queue = rect(panel.right() - 132, headerTop, panel.right() - 86, headerBottom);
            now = rect(panel.right() - 184, headerTop, panel.right() - 135, headerBottom);
            titleRight = now.x() - 4;
        } else {
            int target = available >= 130 ? 28 : available >= 100 ? 22 : 18;
            int cursor = innerRight;
            int closeWidth = Math.min(16, available);
            close = rect(cursor - closeWidth, headerTop, cursor, headerBottom);
            cursor = Math.max(innerLeft, close.x() - (closeWidth > 0 ? 2 : 0));
            int remaining = Math.max(0, cursor - innerLeft);
            int fullWidth = remaining >= target ? target : 0;
            full = rect(cursor - fullWidth, headerTop, cursor, headerBottom);
            cursor = full.x() - (fullWidth > 0 ? 2 : 0);
            remaining = Math.max(0, cursor - innerLeft);
            int queueWidth = remaining >= target ? target : 0;
            queue = rect(cursor - queueWidth, headerTop, cursor, headerBottom);
            cursor = queue.x() - (queueWidth > 0 ? 2 : 0);
            remaining = Math.max(0, cursor - innerLeft);
            int nowWidth = remaining >= target ? target : 0;
            now = rect(cursor - nowWidth, headerTop, cursor, headerBottom);
            titleRight = nowWidth > 0 ? now.x() - 3 : queueWidth > 0 ? queue.x() - 3 : fullWidth > 0 ? full.x() - 3 : close.x() - 3;
        }
        var title = rect(panel.x() + Math.min(12, panel.width()), headerTop,
            Math.max(panel.x() + Math.min(12, panel.width()), Math.min(panel.right(), titleRight)), headerBottom);

        int contentLeft = panel.x() + Math.min(9, panel.width() / 2);
        int contentRight = panel.right() - Math.min(9, panel.width() / 2);
        int contentWidth = Math.max(0, contentRight - contentLeft);
        int buttonWidth = contentWidth >= 60 ? Math.min(63, Math.max(36, contentWidth / 3)) : 0;
        int buttonLeft = contentRight - buttonWidth;
        int inputLeft = Math.min(Math.max(panel.x(), contentRight - 1), panel.x() + Math.min(13, panel.width()));
        int inputRight = Math.min(contentRight, buttonWidth > 0 ? Math.max(inputLeft + 1, buttonLeft - 4) : contentRight);
        int inputTop = Math.min(panel.bottom(), panel.y() + 36);
        var input = rect(inputLeft, inputTop, Math.min(contentRight, inputRight), Math.min(panel.bottom(), inputTop + 18));
        var searchButton = rect(buttonLeft, Math.min(panel.bottom(), panel.y() + 29), contentRight,
            Math.min(panel.bottom(), panel.y() + 52));
        int listTop = Math.min(panel.bottom(), panel.y() + 76);
        var list = rect(panel.x() + Math.min(8, panel.width() / 2), listTop,
            panel.right() - Math.min(8, panel.width() / 2), Math.max(listTop, panel.bottom() - 50));
        return new Layout(panel, title, now, queue, full, close, input, searchButton, list, compact);
    }

    private static PlayerLayout.Rect rect(int left, int top, int right, int bottom) {
        return new PlayerLayout.Rect(left, top, Math.max(left, right), Math.max(top, bottom));
    }
}
