# Runtime validation checklist

Target: Fabric 26.3, Java 25. CI is compilation and self-tests only; these checks require a real game session. Record the mod version, renderer, shader status, device and log if a check fails.

| Area | Test | Expected |
|---|---|---|
| Search | Type rapidly, submit, change query, return from a secondary page | No stale results or permanently stuck loading |
| Resize | Change GUI scale/window size while editing a playlist and settings search | Draft text remains; input follows actual visible widgets |
| Playback | Switch songs rapidly, pause, seek, next/previous, restore online queue | Correct track and confirmed state; no stale callbacks |
| Account | Sign in/out in browser, reload after failure, refresh personal library | No previous-account results shown; retry works |
| Lyrics | Switch recordings, edit/save LRC, vary per-song offset, select supplied variants | Correct song and timing; original fallback |
| Audio | Open air, cave, underwater, exit water, disconnect/rejoin | Stable playback and smooth acoustics; no native sound corruption |
| Offline | Resume local song, seek, shuffle, repeat, gapless and crossfade | Correct file and position; unreadable files handled |
| Visuals | Open/close menu repeatedly, switch covers and blurred backgrounds | No accumulating textures or stale artwork |
| Performance | Compare Balanced/Lightweight and adaptive quality in main/ambient screens | Reduced decorative load on slow frames; recovery after sustained good frames |
| Persistence | Drag sliders continuously, close game, restart | Latest settings saved; old or corrupt files preserved |
| Compatibility | Test Fabric API/MCEF versions and 2D HUD with shaders; world/sky lyrics disabled | No crashes or shader regressions |
| Long session | Play for 60+ minutes and switch menu modes | No unbounded memory/thread growth; record measured FPS and heap, not assumptions |

Use the exact CI artifact for this version. No public release, 26.2 backport or measured performance claim until the corresponding checks are verified.

## User runtime report — 2026-12-01

The user returned the full testing checklist after upgrading from Beta 1.3. 67 of 71 items were marked checked; no specific failure was reported in that message. Exact installed JAR version, hardware, FPS/heap measurements and logs were not supplied. The most recently verified artifact offered was Beta 1.7.8, so do not attribute these results to the unverified Beta 1.7.9 build.

- UI/navigation: 5/5 checked.
- Themes/customization: 6/6.
- Visual effects: 5/6; rotating vinyl/CD artwork not checked.
- Lyrics/karaoke: 7/8; supplied translation/romanized LRC files not checked. Original fallback checked.
- HUD: 5/7; floating world/sky lyrics and their shader test are not applicable because the renderer is disabled. Ordinary HUD shader behavior was not separately confirmed.
- YouTube Music/browser: 7/7.
- Playback/playlists: 8/8.
- Immersive audio: 5/5, including cave comparison, underwater transitions and optional SPR.
- Offline music: 10/10, including five audio formats, playlists, EQ/normalization, gapless/crossfade, LRC, visualizer, resume and missing-file recovery.
- Statistics/update center: 4/4 (unavailable-feed behavior, not live release feed).
- Performance/stability: 5/5 checked, including reported long-session/modpack test; no numerical benchmark provided.

**67/69 applicable checks marked tested.** Remaining: rotating artwork and local lyric variant files; confirm actual tested build and any issues. Retest changes specific to 1.7.9 after CI passes. User previously had difficulty locating offline music; consider a direct sidebar shortcut in next approved UI polish. Public release and 26.2 backport still require approval; original/third-party licensing remains an independent gate.
