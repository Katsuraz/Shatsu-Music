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
