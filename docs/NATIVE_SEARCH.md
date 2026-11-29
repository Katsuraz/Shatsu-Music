# Shatsu Native Search — glossy music application

## Requirement
Search and everyday browsing must occur inside a custom Shatsu Minecraft screen, never primarily in a visible YouTube website. The embedded browser is an invisible provider backend and a separate optional fallback surface for unsupported actions and authorized sign-in (after security review).

## Visual direction
Dark obsidian/violet glass, subtle gradients and glossy highlights, rounded cards, restrained accents, smooth hover/press transitions, readable typography, scalable layouts, and album-art-derived colors. No expensive blur in performance mode. Persistent bottom player, native text entry, keyboard navigation, scrollable/paginated results. Use actual artwork when available, otherwise a clearly neutral placeholder. No invented results or inert controls.

## Search contract
The provider-independent catalog must support capability-aware track, video, artist, album and playlist search. Result types expose stable provider IDs, title, artist, duration and optional artwork; unavailable data is explicit. Add supported Play, Play Next, Add to Queue, Favorite and playlist actions. Artist/album detail views and categories appear only when supported. A failed or timed-out search is distinct from no results.

The initial alpha searches tracks/videos with a dedicated MCEF browser, extracts bounded results from the trusted YouTube Music page, closes the search browser, and renders them in a native Minecraft screen. Searching must not navigate the active playback browser. Selecting a song explicitly replaces the current playback session. No login UI yet; MCEF upstream security flags require review. The DOM selectors and native rendering need live verification.

## Stages
1. Search contract, catalog adapter, native glossy preview, real result click and basic player controls.
2. Verify live playback/search, lifecycle and input, add artwork cache, animated transitions and accessible focus.
3. Extend search categories, provider capability flags, album/artist pages, queue actions, favorites and library.
4. Authorized Spotify search/provider support where API permits; keep the same native UI.
5. Responsive and low-resource benchmarks, filtering/lyrics integration, no regressions.

## First preview
Install matching MCEF Modern and bind **Open Shatsu Music** in Minecraft Controls. Search text and click a result; the browser runs behind the interface. No visible browser website. This checkpoint is experimental; automated compile is not proof of native playback, metadata, or search success.
