# Shatsu project state

- Native search preview CI passed (46269137318, commit 5097b12). Actual MCEF search and playback remain unverified.
- Alpha.2 adds bounded artwork retrieval/decoding, per-screen texture cache and cleanup, cover thumbnails, artwork-based animated accents, playback cover and seek progress bar. Artwork uses HTTPS allowlisted CDN hosts, no redirects, no browser credentials, bounded dimensions and download size; JPEG/PNG only. Unsupported artwork falls back to a music-note tile or YouTube video thumbnail.
- New artwork self-tests and CI added; compilation/live rendering for alpha.2 pending.
- Target Fabric 26.3 / Java 25 / shatsu_music. Install matching MCEF Modern and bind Open Shatsu Music in Controls.

## Next
1. Verify alpha.2 CI, live search/audio/rendering and GUI scaling.
2. Improve provider queue and local history; song context menus and favorites.
3. Add synchronized lyrics, search categories and richer UI navigation.
4. Filtering, extension compatibility and authorized Spotify companion after security review.

Independent implementation; no copied ARR code or third-party binaries in Git. MCEF security flags require review before sign-in. No fabricated results, unsupported provider controls, DRM bypass or claims of live testing.
