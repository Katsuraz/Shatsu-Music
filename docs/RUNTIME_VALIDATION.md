# Beta 1.7.7 runtime validation checklist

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
| Compatibility | Test Fabric API/MCEF versions and shaders, HUD and world lyrics | No crashes or shader regressions |
| Long session | Play for 60+ minutes and switch menu modes | No unbounded memory/thread growth; record measured FPS and heap, not assumptions |

Use the exact CI artifact for this version. No public release, 26.2 backport or measured performance claim until the corresponding checks are verified.
