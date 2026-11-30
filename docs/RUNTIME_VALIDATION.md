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

## User polish feedback — 2026-12-01 (supersedes initial unchecked/checked interpretation)
- More perceptible, smooth animations throughout all menus, especially song scrolling; actual Home feed and library sidebar use animated scroll indices but omit fractional pixel offsets. Draw and hit-test using the same clipped fractional positions; audit search, queues, library, settings, auxiliary pages, entrance/exit motion and reduced-motion behavior.
- All ordinary menus must share the same outer window geometry, spacing, typography and size preference. The browser's independently sized panel and auxiliary full-canvas screens cause inconsistent dimensions. Keep explicitly fullscreen Ambient lyrics and native HUD placement as intentional exceptions, not accidental sizing differences. Audit actual geometry before changing input transforms.
- Translation/romanization not working like Kangetsu. Shatsu currently requires manually supplied timestamped sidecars; that is not equivalent to automatic language switching. Inspect the actual Kangetsu reference implementation or documented supported provider route before claiming parity. Preserve original fallback, exact timing, caching and privacy; don't invent translation results or a provider.
- Vinyl/CD artwork does not visibly rotate during user test. Existing Ambient disc angle and rotation are gated by playback and visual budget; ensure visible rotation in normal mode, responsive play/pause, consistent rendering, sensible behavior when reduced motion is explicitly chosen. Test actual renderer rather than assuming pose transform works.
- Particle styles not visible. Main screen uses background particle layer, which can be covered by opaque content; festive style may override selected particle style, lyric stage suppresses particles, and reduced motion stops them. Explicit selected style should take precedence, render legibly in a bounded content layer without obscuring text or interfering with clicks; static reduced-motion fallback and low-cost adaptive budget.
- Add an obvious direct Offline Music shortcut, previously difficult to locate.
Group as one polish batch after verified 1.7.9 CI; do not introduce another version until prior build status is resolved. User reports suggestions/visual bugs, not blanket acceptance. No public release/backport approval.

### HUD editor — additional user requirements
- Same design, controls, configuration language and menu sizing as the main settings UI. Shared defaults follow the menu's real theme/font/lyric settings; independent appearance remains optional and clearly labeled, not a competing configuration system.
- Expose understandable color controls with swatches and the same picker UX as main settings: active lyric text, inactive lyrics, highlight/accent, karaoke fill (and gradient end only when gradient mode selected). Independent HUD currently hardcodes lyric slots and couples karaoke to accent; replace with persisted per-color overrides, inherited defaults, per-color reset and reset-to-menu; ensure actual rendered preview uses them. Preserve old palette IDs/profile compatibility and legible defaults; explicit custom colors should not silently be replaced by contrast heuristics. Test all selected colors on real HUD and karaoke modes, persistence and theme/profile migration.
- Simplify to Layout, Appearance, Behavior with concise labels, live actual HUD preview, no duplicate or inert toggles, no unnecessarily nested pages. Keep essential position/size/opacity/font/colors/visibility and playback behavior easy to access; advanced settings only if applicable. No 3D spatial lyrics restoration. Group with Beta 1.8 polish; no audio changes.

## Next UI unification: alignment audit and user feedback (2026-12-01)
- No runtime code changes yet. User supplied Ambient lyrics screenshot (1280x800) and requested audit of all inconsistent alignments, actual shared Looks HUD interface, independent lyrics background transparency even when using shared style, and explicit HUD lyric color source Follow Menu / Album Colors / Custom Colors.
- Confirmed from AmbientScreen: old fullscreen lyrics renderer ignores Album Artwork layout; title and active lyrics are centered independently of artwork (artwork not rendered in lyricFocus); hardcoded upcoming/passed colors and button styling. Play button rectangle is mathematically centered at integer cx, but text-based glyphs and dimensions differ, so audit optical centering; use shared symmetric icon transport and shared render/hit rectangles. Back clickable width exceeds drawn button (x<46 includes x<8); seek hit area begins above the drawn track. Make consistent bounds and intentional hit slop. Center lyric/artwork/title blocks within actual content region; align visualizer, time/progress and transport; use shared typography and colors.
- Confirmed compact dock: previous/play/next widths 30/28/24, their centers are not equally spaced; artist/title widths differ by 8. Replace with common transport geometry and a shared text column; preserve left title and right transport on compact screens rather than forcing overlap.
- Confirmed HUD editor: right-anchored separate max-340 logical panel and 30-pixel rows; main Looks uses centered responsive SettingsStudio rows, hence different layout/control sizes. Current Edit Looks link is not unification. Reuse actual SettingsStudio widgets/layout, common picker, dropdown, toggle and slider components; placement can remain intentional overlay preview. Keep background-only transparency independent of color mode, including shared style. Add actual HUD album palette selection independent of menu palette; missing artwork fallback, contrast and custom overrides. Preserve saved preferences and avoid deleting user colors.
- Confirmed SettingsStudio: equal five-column tabs with trailing 3px inset and nested tabs divided across all five columns even when only two/three entries; reflow to actual group count and equal edge padding. Choice overlay labels can compete with right-hand Aa/Saved badges; reserve metadata columns. Color picker and HUD color modal have separate geometry; unify.
- Confirmed Home recommended feed uses heading-dependent card positions within 50px rows, while regular shelf/sidebar use 37px cards and separate padding. Normalize card height, artwork, text baseline and gap; preserve section headings as independent rows and pixel-scroll hitboxes. Auxiliary menus use independently recalculated scale (404/434 design baseline), so matching outer bounds does not guarantee same font/control scale; move toward one shared logical coordinate system. Audit all list, empty/loading, footer and modal states at Compact/Normal/Large and multiple GUI scales.
- Tests: symmetry, equal gaps, bounds, text/metadata separation, shared rendering and click rectangles, responsive overflow, center rounding; runtime screenshots still needed for actual optical alignment. No audio changes, no public release/backport, automatic translation reference still unresolved.

## Beta 1.9 owner acceptance

2026-12-01: owner confirms Beta 1.9 tested in Minecraft and all good. Runtime acceptance recorded as user-reported; exact JAR hash and individual test measurements not supplied. Feature freeze retained. Owner has requested release; finish dependency redistribution review before public submission. Audit commit d8f3eea8c841148161a911668b508d45feb12feb did not yet have a discoverable workflow run; trigger CI with a normal checkpoint commit. No public upload or merge.
