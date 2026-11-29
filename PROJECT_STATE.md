# Shatsu project state

## Current checkpoint
- Initial starter CI passed (45901373391); core self-test 28 assertions passed.
- Browser adapter CI passed (45902559161, commit 43f685f). Live MCEF remains unverified.
- Added provider-neutral catalog, experimental YouTube Music track/video search with separate browser, native glossy Search screen and basic persistent player controls, open-menu keybind and search self-tests. See docs/NATIVE_SEARCH.md.
- Native interface is first experimental preview, not a stable release. Search extraction, rendering, audio and playback commands need live testing; CI for new commit pending.
- Fabric 26.3 / Java 25 / shatsu_music. MCEF Modern optional dependency (required to use YouTube Music).
- Assign Open Shatsu Music under Controls; unbound by default to avoid conflicts.

## Next work
1. Verify CI and native search/playback with matching MCEF in isolated game instance.
2. Address search readiness, error recovery, artwork cache, focus and GUI scale.
3. Add real queue/history, exact selection and category/artist/album browsing.
4. Lyrics matching and synchronization, filtering, optional extensions, Spotify authorized companion.
5. Native glossy app navigation, favorites, local library and mini player.

## Constraints
Independent implementation; Kangetsu ARR reference only. No third-party binaries or credentials in Git. MCEF security flags require review before sign-in. uBlock runtime unverified. No DRM bypass, fake controls or fabricated test claims.
