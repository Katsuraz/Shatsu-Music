# Shatsu project state

- Native search preview CI passed (46269137318, commit 5097b12). Actual MCEF search and playback remain unverified.
- Alpha.2 adds bounded artwork retrieval/decoding, per-screen texture cache and cleanup, cover thumbnails, artwork-based animated accents, playback cover and seek progress bar. Artwork uses HTTPS allowlisted CDN hosts, no redirects, no browser credentials, bounded dimensions and download size; JPEG/PNG only. Unsupported artwork falls back to a music-note tile or YouTube video thumbnail.
- Alpha.2 CI succeeded (46269481543). User runtime log: Shatsu initialized; world-entry crash in InputConstants.isKeyDown -> KeyMapping.setAll. Raw -1 keyboard registration is the leading cause. Alpha.2.1 changes default to SDL F8 scancode 65, changes binding ID to avoid old saved invalid value, and replaces GLFW confirmation key codes with KeyEvent.isConfirmation(). New CI and runtime retest pending.
- Target Fabric 26.3 / Java 25 / shatsu_music. Install matching MCEF Modern and press F8 or change Open Shatsu Music in Controls.

## Next
1. Verify alpha.2 CI, live search/audio/rendering and GUI scaling.
2. Improve provider queue and local history; song context menus and favorites.
3. Add synchronized lyrics, search categories and richer UI navigation.
4. Filtering, extension compatibility and authorized Spotify companion after security review.

Independent implementation; no copied ARR code or third-party binaries in Git. MCEF security flags require review before sign-in. No fabricated results, unsupported provider controls, DRM bypass or claims of live testing.

## Alpha.2.2 — live search feedback
- User confirmed native search works in alpha.2.1; song selection did not play. Log confirms MCEF initialized, but prior code had no selection/playback diagnostics. Source review: custom mouse handler rejected SDL left-click 1 (expected obsolete GLFW 0). Fixed hit routing and logging. Explicit selected-track start attempts with observed media ID, ad-state guard, bounded retries and user gesture only for requested playback. No live confirmation yet.
- Smaller centered translucent glossy panel, no full-screen tint. Native search, artwork and player retained. Small GUI scales may have fewer visible results; adjust GUI scale if needed. No adblock yet.

## Alpha.3 — Now Playing and network filter
- Alpha.2.2 CI passed (46271102999); latest live playback still needs retest.
- Dedicated native Playing tab with artwork, adaptive accent, observed title/artist, elapsed time, seek, play/pause/previous/next, volume, filter controls and close. Search selection opens Playing; Search tab retains results. Compact glass layout preserved.
- Experimental narrow CDP Network.setBlockedURLs filter installed on about:blank before playback navigation, only for explicit playback browsers. Six ad-serving URL patterns; no media/auth/general API blocks, no extension runtime or full EasyList engine. Filter defaults on for this game session; toggle applies to next selected song. On setup failure recreate unfiltered browser. Inspector-block counts are diagnostics, not ad-removal counts. No first-party in-stream ad filtering yet. Native playback and actual ad reduction unverified.
- New filter state/rule self-tests; CI pending. Next test search/play/seek/volume/filter fallback with actual MCEF, then evaluate uBlock runtime and expand queue/history/lyrics.

## Alpha.3.1 — Kangetsu-style filtering
- Alpha.3 CI passed (46271858918). Independently reimplemented the document-start player-response strategy inspected in supplied Kangetsu v26 and v29 JARs; no upstream classes/assets copied. Install CDP Page.addScriptToEvaluateOnNewDocument before navigation, keep network rules, restrict scripts to music.youtube.com top frame and known player endpoints/containers. Bound traversal and leave media/metadata/authentication objects intact. Recover to fresh unfiltered browser if registration fails.
- Separate registration from observed execution, page-local removed-field counts from blocked network request counts; neither is an ad count. Add Node fixture tests and extend Java lifecycle tests. No claim of ad-free runtime, no uBlock extension execution yet. Live playback and filtering retest required.

## Alpha.3.2 — Live filter recovery
- User runtime log alpha.3.1 shows repeated registration but no runtime verification, playback succeeds after first attempt; later sessions have protection disabled. Actual supplied Kangetsu v29 bytecode calls live page injection in PlayerFilter.tick every 2s in addition to CDP registration. Its nested serialized player-response traversal is recursive, unlike alpha.3.1's one-level branch. Restore independent bounded live repair and recursive serialized wrappers, report early vs late marker, add fixtures. This cannot retroactively block ads already requested before late injection. Need live test. No browser reuse yet.
- Inspected supplied MCEF 0.3.3 and nested JCEF API: CefRequestContext exposes preferences but no extension-loading method; stock MCEF startup has no extension load arguments. uBlock MV3 runtime remains unverified; needs an early opt-in initialization patch and native runtime validation, not just bundling ZIP.

## Alpha.4 — persistent playback browser
- Alpha.3.2 runtime: four verified early injections, three ad fields removed per document, four confirmed playing tracks; user reported no more ads. Preserve exact player-filter.js and URL rules.
- Reuse already-playing browser for a different selected track only when protection state is healthy and unchanged. Same track, disabled/enabled toggle change, failed provider, or not-ready browser uses original fresh-browser path. On reuse submission failure, reconnect once; superseded failures ignored. Navigation retains DevTools registrations, resets document-local counters, rejects prior-epoch callbacks, verifies new player ID plus URL before publishing reused state. No claim of persistent account sign-in or seamless SPA navigation. Tests cover generation isolation, fallback and cancellation; live retest pending. Next queue/history and UI polish.

## Alpha.5 — provider queue preview
- Alpha.4 CI passed (46274225955), in-game reuse still unverified. Preserve byte-identical player-filter.js, network rules and MCEF transport.
- Native Queue tab shows upcoming real YouTube Music DOM queue rows after verified current row, artwork, duration and paginated selection. Now Playing shows first upcoming title when space permits. No invented suggestions. Bounded 100-row snapshot, exact current ID and ordered signature, stable queue revisions, unique-track selection only, checks again in page before player-index or DOM control dispatch; no success without observed current queue entry. Ambiguous duplicate rows disabled, no edit/add/reorder yet. Queue may be unavailable if hidden DOM not populated. Java fixtures test malformed/ambiguous snapshots; live queue selection not verified.

## Alpha.6 — local music library
- Alpha.5 CI passed (46274672979). Provider/queue/filter/transport unchanged in this update.
- Library tab with History and Favorites; exact-ID replay via existing provider session; save/remove favorite from Now Playing and library rows. Local versioned config/shatsu_music/library.json, 500 history occurrences and 500 favorites, bounded metadata, async load/coalesced writes and atomic replace where supported. History records observed PLAYING once per generation/occurrence/id, not clicks or paused/buffering state; no network sync. Invalid/unsupported library kept intact, writes disabled on load failure, save error visible. Shutdown flush bounded to 3 seconds. Tests cover dedup, stale observation, persistence, toggling and corrupt version preservation. No playlists or full listening-duration stats yet. CI and in-game UI verification pending.

## Alpha.7 — playback control repair and synchronized lyrics preview
- Alpha.6 CI passed (46275094219). User log was alpha.5, confirmed early filtering and playback with three observed track transitions, but no command acknowledgement logs. Replace narrow wrapper selectors with real enabled player-bar buttons and playlist-aware fallback; use player getVolume/setVolume/mute APIs with media fallback; allow previous restart confirmation; log submission/confirmation/failure. No adblock changes. Live controls unverified.
- LRCLIB exact title, artist and duration lookup (https://lrclib.net/docs), off render thread, bounded cache and response, stale result suppression, retry; sends current track metadata to LRCLIB. Native Lyrics tab, LRC line highlighting driven by observed playback clock, manual offset, plain fallback, no fabricated word timing. Exact match can fail for covers and metadata variants; word-sync, floating HUD and richer matching pending. Tests cover LRC offsets/multiple timestamps and seek lookup. Live retest required.

## Alpha.8 — scroll-first navigation and lyric matching
- Alpha.7 CI passed (46275428738). User requests no page arrows in lists. Search, Queue, Library/History/Favorites and plain lyrics now have row-based mouse wheel scrolling, proportional draggable scrollbar, fractional wheel accumulation, clamping and stale render click guards; synced lyrics continue auto-follow. Playback previous/next buttons intentionally retained. Future UI: animated pixel scrolling, keyboard navigation, configurable scroll speed, consistent scroll-first lists.
- Lyrics fallback uses documented LRCLIB v1 search after exact lookup, safe cosmetic title/artist suffix normalization and strict version-preserving title/artist and duration matching; prioritize synced results. Add explicitly labeled estimated word highlights from line intervals, not real word timing. LRCLIB now documents actual Lyricsfile word data; parse real word timings with a validated parser in future. Floating HUD and true word sync pending. Adblock, provider, transport and library remain unchanged. Scroll and lyrics tests added; live validation pending.
