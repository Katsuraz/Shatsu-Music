package io.github.katsuraz.shatsu.ui;

import io.github.katsuraz.shatsu.core.*;
import io.github.katsuraz.shatsu.lyrics.LyricDisplay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import static io.github.katsuraz.shatsu.core.PlaybackModel.*;

/** Optional gameplay mini-player. Gameplay rendering is intentionally display-only. */
public final class MiniPlayerHud {
    private final Minecraft mc;
    private final ProviderSession playback;
    private final LyricDisplay settings;
    private final HudCover cover;
    private final MarqueeText marquee = new MarqueeText();

    public MiniPlayerHud(Minecraft mc, ProviderSession playback, LyricDisplay settings) {
        this.mc = mc;
        this.playback = playback;
        this.settings = settings;
        this.cover = new HudCover(mc);
    }

    public void close() {
        cover.close();
    }

    public void extract(GuiGraphicsExtractor g, DeltaTracker delta) {
        if (mc.gui.screen() != null) return;
        if (!settings.miniPlayer() || mc.player == null || mc.level == null
            || mc.gui.hud.isHidden() || g.guiWidth() < 170) return;
        var view = playback.view();
        var snapshot = view.snapshot();
        if (snapshot == null || snapshot.track() == null) return;
        render(g, snapshot.track(), snapshot.status(), view.estimatedPositionMs());
    }

    public void preview(GuiGraphicsExtractor g) {
        var view = playback.view();
        var snapshot = view.snapshot();
        if (snapshot != null && snapshot.track() != null) {
            render(g, snapshot.track(), snapshot.status(), view.estimatedPositionMs());
        } else {
            render(g, new Track("preview", "preview", "Midnight Reverie", "Shatsu preview", 240000),
                Status.PLAYING, 96000);
        }
    }

    private void render(GuiGraphicsExtractor g, Track track, Status status, long position) {
        var bounds = settings.miniBounds(g.guiWidth(), g.guiHeight());
        int x = bounds.x(), y = bounds.y(), w = bounds.width(), h = bounds.height();
        int right = x + w, bottom = y + h, layout = bounds.layout();
        if (w < 64 || h < 24) return;

        var appearance = settings.lyricsBox().appearance();
        cover.prepare(track);
        int bg = appearance.background(settings), accent = appearance.accent(settings);
        int body = appearance.lyric(settings, 0, 100);
        int secondary = appearance.lyric(settings, 1, 100);
        int progressColor = appearance.lyric(settings, 6, 100) & 0xffffff;
        MenuChrome.hudCard(g, settings, x, y, right, bottom, settings.miniAlpha());

        PlayerLayout.Rect panel = new PlayerLayout.Rect(x, y, right, bottom);
        int side = settings.miniArt();
        if (w < 96 && layout != 2) side = 0;
        if (layout == 2 && side == 0) side = 1;
        int artworkSize = Math.min(layout == 2 ? 46 : layout == 1 ? 16 : 27,
            layout == 2 ? Math.max(22, w / 3) : settings.artPixels());
        var compact = MiniPlayerLayout.compact(panel, side == 0 ? 0 : artworkSize, side, false);

        if (compact.artwork() != null) {
            var art = compact.artwork();
            MenuChrome.round(g::fill, art.x() - 2, art.y() - 2, art.right() + 2, art.bottom() + 2,
                5, MenuChrome.tint(accent, 42));
            if ("preview".equals(track.providerId())) {
                MenuChrome.round(g::fill, art.x(), art.y(), art.right(), art.bottom(), 4,
                    io.github.katsuraz.shatsu.artwork.Artwork.mix(bg, accent, .34f));
                MenuChrome.musicNote(g, art.x() + art.width() / 2, art.y() + art.width() / 2,
                    Math.max(6, Math.min(18, art.width() - 4)), accent);
            } else {
                cover.draw(g, track, art.x(), art.y(), art.width(), settings.animate(), bg);
            }
        }

        var title = compact.title();
        marquee.draw(g, mc.font, v -> MenuTypography.component(v, appearance.font(settings)),
            track.title(), title.x(), title.y(), title.width(), body, true, false, settings.animate());
        if (compact.artist() != null) {
            var artist = compact.artist();
            marquee.draw(g, mc.font, v -> MenuTypography.component(v, appearance.font(settings)),
                track.artist(), artist.x(), artist.y(), artist.width(), secondary, false, false, settings.animate());
        }
        if (layout == 2 && compact.status() != null) {
            var timeRow = compact.status();
            String elapsed = clock(position), total = clock(track.durationMs());
            int elapsedWidth = mc.font.width(elapsed), totalWidth = mc.font.width(total);
            g.text(mc.font, elapsed, timeRow.x(), timeRow.y() + 1, secondary, false);
            g.text(mc.font, total, timeRow.right() - totalWidth, timeRow.y() + 1, secondary, false);
            int trackLeft = timeRow.x() + elapsedWidth + 5;
            int trackRight = timeRow.right() - totalWidth - 5;
            if (trackRight > trackLeft) {
                int trackY = timeRow.y() + 4;
                MenuChrome.round(g::fill, trackLeft, trackY, trackRight, trackY + 2, 1, 0x77564d65);
                if (track.durationMs() > 0) {
                    int length = (int) Math.round((trackRight - trackLeft) * Math.max(0,
                        Math.min(1, position / (double) track.durationMs())));
                    if (length > 0) MenuChrome.round(g::fill, trackLeft, trackY, trackLeft + length,
                        trackY + 2, 1, progressColor);
                }
            }
        } else if (compact.status() != null) {
            var state = compact.status();
            String label = status == Status.PLAYING ? "PLAYING"
                : status == Status.PAUSED ? "PAUSED"
                : status == Status.BUFFERING ? "BUFFERING"
                : status == Status.ERROR ? "UNAVAILABLE"
                : status == Status.ENDED ? "ENDED" : "READY";
            int chipWidth = Math.min(state.width(), mc.font.width(label) + 12);
            MenuChrome.round(g::fill, state.x(), state.y(), state.x() + chipWidth, state.bottom(), 5,
                MenuChrome.tint(status == Status.ERROR ? 0xffe18b9d : accent, 52));
            MenuChrome.primaryCircle(g::fill, state.x() + 6, state.y() + 4, 1,
                status == Status.ERROR ? 0xffe18b9d : accent);
            g.text(mc.font, label, state.x() + 9, state.y() + 1,
                status == Status.ERROR ? 0xffe6a8b4 : secondary, false);
        }

        var progress = layout == 2 ? null : compact.progress();
        if (progress != null && progress.right() > progress.x()) {
            MenuChrome.round(g::fill, progress.x(), progress.y(), progress.right(), progress.bottom(), 1,
                0x77564d65);
            if (track.durationMs() > 0) {
                int length = (int) Math.round(progress.width() * Math.max(0,
                    Math.min(1, position / (double) track.durationMs())));
                if (length > 0) {
                    MenuChrome.round(g::fill, progress.x(), progress.y(), progress.x() + length,
                        progress.bottom(), 1, progressColor);
                    MenuChrome.primaryCircle(g::fill, progress.x() + length,
                        progress.y() + 1, 2, 0xfff5f0fa);
                }
            }
        }

        // Gameplay mini-player is informational only: no transport, expand, queue or seek buttons.
    }

    private static String clock(long ms) {
        if (ms < 0) return "--:--";
        long sec = ms / 1000;
        return (sec / 60) + ":" + String.format(java.util.Locale.ROOT, "%02d", sec % 60);
    }

    private net.minecraft.network.chat.Component caption(String s, int width) {
        var appearance = settings.lyricsBox().appearance();
        int font = appearance.font(settings), low = 0, high = s.codePointCount(0, s.length());
        if (mc.font.width(MenuTypography.component(s, font)) <= width) return MenuTypography.component(s, font);
        while (low < high) {
            int mid = (low + high + 1) / 2;
            if (mc.font.width(MenuTypography.component(s.substring(0, s.offsetByCodePoints(0, mid)) + "…", font)) <= width) low = mid;
            else high = mid - 1;
        }
        return MenuTypography.component(low == 0 ? "" : s.substring(0, s.offsetByCodePoints(0, low)) + "…", font);
    }
}
