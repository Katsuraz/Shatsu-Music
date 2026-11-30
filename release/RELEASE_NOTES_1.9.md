# Shatsu Music Beta 1.9 — cumulative changes since Beta 1.3

The first planned public beta for Fabric 26.3 brings together the development updates from Beta 1.3 through 1.9, including all intermediate polish builds.

## Beta 1.3–1.4.4 — unified interface and navigation
- Adaptive logical menu scaling, responsive sizing and matching mouse input coordinates.
- Native Minecraft click sounds for enabled actions; no repeated sounds when dragging or scrolling.
- Shared theme, typography, rounded controls, navigation and dropdown styling across native menus and auxiliary screens.
- Improved browser chrome, keyboard forwarding (including Backspace/Delete), focus and resize handling.
- Smooth clipped list scrolling, animated scrollbars, retained navigation position and reduced-motion alternatives.
- HUD editor with live preview, positioning, alignment guides, animated sliders and reset confirmation; configurable HUD visibility with F1.
- Update Center with beta/stable preferences, version compatibility filtering, release notes, manual checks, skip/remind-later and safe external links. The public update feed is not live yet.

## Beta 1.5–1.5.2 — immersive visuals
- Optional shader-free blurred album backgrounds, cached artwork processing and smoother cover transitions.
- Fullscreen Ambient player and lyrics focus with neighboring lyric lines and animated progress.
- Measured spectrum bars, dots, mirrored and circular modes; optional reactive accent colors where audio samples are available.
- Improved karaoke sweep and glyph clipping, loading skeletons, artwork placeholders and song-change notifications.
- Vinyl/CD artwork styles, pause-aware disc motion and collision-aware song notifications.

## Beta 1.6–1.6.12 — music, playlists and offline audio
- Playlist drag/reorder with drop indicators, edge scrolling and safe import/export of individual playlists.
- Search filters for songs, artists, albums and playlists; contextual radio built from actual discovered tracks, artist diversity and deduplication.
- Improved managed-queue recovery, bounded retries for errors/buffering, position restoration and protection against stale playback commands.
- Experimental offline music player with WAV, AIFF, MP3, FLAC and Ogg Vorbis support; improved decoding, malformed-file handling and bounded memory.
- Open music folder shortcut; single-song or folder playback, previous/next, seek and volume.
- Offline matching LRC lyrics, separate offline playlists, custom names, add/remove/reorder, delete confirmation and saved preferences.
- Local shuffle/repeat, automatic skipping of unreadable files and recovery of saved song position.
- Local EQ presets (Flat, Bass, Vocal, Treble, Warm) and optional normalization.
- Redesigned local PCM audio output with estimated cave/underwater effects, live software volume, prefetch, conditional gapless playback and 2/4/6/10-second crossfade. Incompatible formats fall back to ordinary transitions.

## Beta 1.7–1.7.9 — customization, lyrics and reliability
- Custom theme library with 12 named slots, safe save/load/rename/delete, undo and profile import/export.
- 54 curated menu themes and 21 independent HUD palettes; searchable themes and settings, grouped controls and improved compact layouts.
- Classic, Slim and Artwork Card mini-player layouts; shared geometry and real previews.
- Independent HUD font, palette, surface and opacity with shared menu defaults; optional configurable seek, volume and layout shortcuts with text-input protection.
- Persistent per-song lyric timing, manual offsets and reset, timed LRC editor, timestamp capture, local overrides and enhanced word timing.
- User-supplied translation/romanization LRC variants with aligned timestamps and original-language fallback.
- Combined local/online listening statistics, daily and weekly totals, provider breakdown, resume persistence and confirmed statistics reset.
- Measured local 12-band spectrum and reactive accents; pause/seek handling and UI-demand gating.
- Browser initialization timeout, reload recovery, account-aware library invalidation, safer queue capture and stale callback rejection.
- Improved artwork blur/cache and worker cleanup, coalesced settings saves, retry on failed writes, safer settings loading and resize/focus preservation.
- Better lyric continuity during buffering and metadata refresh, retained valid lyrics during temporary service errors, safer local LRC loading and account/browser input recovery.

## Beta 1.8–1.8.6 — HUD, lyrics and UI overhaul
- Consistent menu dimensions, fractional smooth scrolling and accurate clipped hitboxes across main, auxiliary and browser chrome.
- Direct Offline Music access; clearer loading, intro and instrumental indicators; improved particles and disc visuals.
- Shared Looks configuration and simpler Cinematic, Normal and Minimal appearance setups; preserves playback/timing preferences.
- Album artwork lyric layout, responsive fullscreen lyrics and independent album-derived HUD colors.
- Unified HUD controls for color source, font, highlight/karaoke/gradient colors, HSV/hex color picking, transparency and reset.
- Lyrics and mini-player background transparency independently adjustable from 0–100%; foreground artwork and text remain visible.
- Improved lyric motion, karaoke display, focus anchoring, separator, glow and layout customization.
- Native HUD editor with live/sample renderer previews, explicit lyrics/mini-player selection, drag placement, resizing and snapping/alignment guides against the screen and other HUD.
- Persisted mini-player width and lyric panel width/visible rows, with legacy settings compatibility.
- Improved artist thumbnail recovery, URL normalization, bounded artwork caching and graceful missing-art placeholders.
- Unified transport actions, play/pause/seek geometry, shared glyphs and persistent compact player on supported auxiliary menus.
- More consistent adaptive typography, card heights, spacing, menu grids, dropdowns, settings alignment and auxiliary controls.
- Clipped marquee for overflowing titles and lyrics, with static reduced-motion fallback and full-text karaoke clipping.

## Beta 1.9 — discovery and final polish
- Configurable F6 Quick Search and compact queue from gameplay, reusing the full player's search, suggestions, playback and queue actions; expand to the full menu or return with Escape.
- Five mood-search shortcuts: Chill, Focus, Energy, Sleep and Sad.
- Improved recommendations with deduplication, available-artwork preference, artist diversity and refresh when the queue changes.
- Bounded transition snapshots and cached queue projections to avoid unnecessary per-frame work.
- Adaptive marquee: fitting titles stay static, barely overflowing titles fit with subtle compression, longer titles accelerate and decelerate smoothly, pause at the end and glide back without snapping.
- Smooth Quick Search scale-and-slide entrance with matching mouse interaction and reduced-motion support.
- Configurable missing-lyrics display specifically for the Lyrics HUD: music animation, vinyl, CD or status text.
- Stationary album artwork with separately rotating disc details; pause-aware animation.
- Centered play/pause glyphs, aligned previous/next controls, anti-aliased circular button and stable play/pause morph/hover behavior throughout shared transport views.
- Numerous regression fixes for scrolling, sizing, artwork, lyrics, queue state, persistence and shared layout geometry.

## Installation and limitations
Minecraft 26.3, Fabric Loader 0.20.1+, matching Fabric API and Java 25. MCEF Modern is required for YouTube Music and the embedded browser, optional for offline playback. Sound Physics Remastered is optional. Open the full player with F8 or Quick Search with F6 (rebindable).

Online service behavior and lyric availability may vary. Local audio and transitions are experimental; local environmental effects are estimated. Translation/romanization requires supplied timed LRC files. World/sky lyrics are disabled. No Spotify support, guaranteed ad-free playback, automatic translation, or measured FPS improvement is claimed.
