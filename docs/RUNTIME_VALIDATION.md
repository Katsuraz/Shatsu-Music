## Floating reference mini-player — 2026-12-06

- [ ] Confirm the default gameplay HUD is a wide rounded floating card with left album art, title, artist, elapsed/total timestamps and a thin progress bar.
- [ ] Confirm the Artwork Card layout has no status chip or playback buttons; no click/hover hit targets, mouse interception or keyboard actions are installed.
- [ ] Confirm existing saved artwork-off, layout, width, opacity, placement and theme preferences remain respected; new/default settings select the reference-style Artwork Card.
- [ ] Check long titles/artists, missing/loading artwork, paused/buffering/error states, narrow windows and GUI scales 1–4.
- [ ] Check Glass, Liquid Glass, Silver Gloss, Slime Gel and other surface finishes with album/menu palettes and transparency changes.
- [ ] Confirm the main Shatsu player still retains its playback controls.

## User-reported gameplay HUD and audio regressions — NOT RUN

### Mini-player and placement editor
- [ ] Confirm compact and expanded gameplay mini-player show no Play/Pause control or hit target; previous/next and open/expand remain.
- [ ] Confirm the main Shatsu player retains its normal Play/Pause control.
- [ ] Open Lyrics Box Editor > Edit Placement with no live gameplay queue; confirm preview renders without a null-sequence crash and previous/next are disabled in preview.
- [ ] Repeat with a live track, local queue, provider queue, no track, and after screen open/close. Confirm preview instances never become the gameplay HUD input owner.

### Audio environment and reverb
- [ ] Compare open sky, beneath leaf canopy, enclosed ordinary room, deep cave and underwater.
- [ ] Walk between each environment and check transitions, repeated scans, chunk boundaries and world unload.
- [ ] Test acoustic presets OFF / SUBTLE / BALANCED / IMMERSIVE / CINEMATIC, with Sound Physics Remastered absent, present and media-compatibility enabled.
- [ ] Record exact Minecraft/mod versions, audio device, preset, source status and listening observations. Indoor-room versus cave reverb tuning remains pending actual listening; do not infer quality from classification tests.

### Album Sync known exclusions
- [ ] Confirm XP progress, health, armor, food, air, mount and crosshair indicators remain vanilla and readable.
- [ ] Confirm the unimplemented XP-bar surround and status-bar frame are not represented as completed settings or active styling.

## Final Beta 2.0 pre-JAR acceptance additions — source head 38eec88

The exact source head has passed Java 25 compile/check-only CI. The following newly expanded UI and Album Sync behaviors still require the consolidated test JAR and a real Minecraft 26.3 client. They are **NOT RUN**; do not infer them from pure tests or compilation.

### Settings Studio and lyrics scrolling
- [ ] At GUI scales 1–4, inspect compact and wide category/subtab labels; hover compact labels and confirm full-name tooltips remain visible and unclipped.
- [ ] Resize the window and open nested Settings Studio pages with very short content; confirm 20/23/26 px row density, partial-row visibility, wheel scrolling, scrollbar dragging and row/control hitboxes remain aligned.
- [ ] Open plain lyrics and lyric-version lists in short and tall layouts; confirm partial rows remain reachable, empty states do not scroll, and wheel/drag bounds match visible rows.
- [ ] Inspect tooltip placement near all four panel edges and on the smallest supported viewport; confirm no clipping or overlap with modal/choice/color-picker layers.

### Album Sync menus and containers
- [ ] Test the exact allowlisted menu set, including Edit World, both Game Rules screens, Online Options, Font Options, Credits & Attribution, Realms Main, Pack Selection and Skin Customization; verify only decorative background/supported widget outlines change.
- [ ] Test Beacon, Brewing Stand, Cartography Table, Crafter, Dispenser, Grindstone, Hopper, Loom, Shulker Box and Stonecutter backgrounds; verify item icons, map/banner/recipe previews, disabled slots, redstone indicators, progress, errors and scrollers remain vanilla.
- [ ] Test independent Containers, Hotbar, Chat, Scoreboard, Player List and Boss Bar toggles; change palette source/fallback and verify each surface responds independently.
- [ ] Confirm Chat/Social overlays, warning/confirmation/progress screens, unsupported container screens, unknown/modded screens and semantic HUD indicators remain vanilla.
- [ ] Repeat across GUI scales, window resize, resource reload, shader/resource-pack changes and representative inventory/HUD mods; record any mixin application failure or visual regression.

These checks join the existing Beta 2.0 runtime matrix above. No runtime result is claimed until each scenario is actually observed and recorded with the exact JAR SHA and environment.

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


## Beta 2.0 runtime acceptance — pending final test JAR

Do not treat Java 25 check-only CI as Minecraft acceptance. Run this checklist only against the owner-authorized consolidated Beta 2.0 test JAR after planned source work is complete. Record the exact JAR filename/SHA, Minecraft 26.3, Java 25, Fabric Loader/API versions, renderer, GUI scale, display resolution, shader/resource packs and relevant mod list.

### Navigation, layout and input
- [ ] Open/close the main menu, F6 quick overlay and F7 Now Playing entry from gameplay; verify Escape/back hierarchy and return to the correct prior page.
- [ ] Switch between quick search, Now Playing, queue and full menu; verify search focus is restored only when visible and hidden fields never consume input.
- [ ] Resize the window and change GUI scale while menus, settings, search and playlist text fields are open; verify drafts remain intact and cursor coordinates match the visible controls.
- [ ] Check Compact, Normal and Large menu sizes at narrow, standard and ultrawide aspect ratios; inspect every dialog, dropdown, modal, empty/loading/error state and auxiliary screen.
- [ ] Confirm clicks outside the gameplay mini-player return to normal game input; clicks/wheel inside mouse mode do not activate blocks/entities or change the hotbar accidentally.
- [ ] Verify reduced-motion behavior, hover/press/expand/collapse transitions, fractional scrolling and row hitboxes while scrolling.

### Gameplay player and queue
- [ ] Verify the mini-player remains visible where intended while navigating and does not duplicate the playback session or transport.
- [ ] Test previous, play/pause, next, seek-by-drag, queue open/close, queue selection, play-next, reorder and remove; confirm the displayed track and queue stay synchronized.
- [ ] Change tracks rapidly during seek/queue actions; confirm stale callbacks cannot change the newly selected track or queue.
- [ ] Test the full persistent/expandable HUD player and expanded queue experience once that source work is complete; record any missing affordance or overlap.

### Album palette, lyrics and Album Sync
- [ ] Switch between colorful albums with distinct artwork; confirm palette roles update cleanly and remain stable for each track.
- [ ] Compare lyric body, karaoke highlight, progress, menu lyrics, HUD lyrics and mini-player; verify semantic roles remain consistent and readable.
- [ ] Test missing, monochrome and low-saturation artwork, slow artwork loading, manual theme mode and explicit custom HUD colors; verify deterministic fallbacks and that custom colors are not silently overwritten.
- [ ] Confirm Album Sync is OFF by default, each surface toggle is independent, reset-to-Vanilla restores original rendering, and disabling Album Sync immediately restores vanilla appearance.
- [ ] Test container, hotbar, chat and scoreboard surfaces with resource packs, shaders and common HUD/inventory mods; verify item pixels, counts, durability, health/hunger/XP and gameplay semantics remain unchanged.
- [ ] Reload resources and reopen screens repeatedly; check for stale palettes, flicker, texture leaks or stuck overlays.

### Playback, browser and regression checks
- [ ] Verify YouTube Music search, playback, pause/resume, next/previous, queue, browser keyboard input and advertisement filtering remain functional while navigating.
- [ ] Change the YouTube Music volume, switch tracks, pause/resume and reopen the UI; confirm the last user-selected volume is retained and local audio volume remains independent.
- [ ] Recheck artwork loading/fallback, visible vinyl/CD rotation and particle visibility; these previously reported visual behaviors are not considered fixed without a runtime observation.
- [ ] Verify lyrics timing and original-language fallback. User-supplied translated/romanized LRC variants may be checked, but automatic translation/romanization is not a Beta 2.0 acceptance claim.

### Performance and stability
- [ ] Compare the same world/scene with Shatsu UI effects and Album Sync enabled/disabled; record average and worst frame time/FPS, heap usage and texture counts rather than estimating improvements.
- [ ] Verify the adaptive visual budget reduces decorative work under sustained slow frames and recovers after sustained healthy frames without flicker.
- [ ] Run for at least 60 minutes with playback, lyrics, menu navigation and queue changes; check memory/thread growth, stale textures, audio interruptions and log spam.
- [ ] Close and restart Minecraft; verify settings, HUD placement, palette preferences and Album Sync defaults/persisted choices survive without resetting user data.

### Result recording

| Area | Result (pass/fail/not tested) | Exact version / setup | Notes or log reference |
| --- | --- | --- | --- |
| Navigation and input | Not tested | | |
| Responsive layout and GUI scale | Not tested | | |
| Gameplay player and queue | Not tested | | |
| Album palette and lyrics | Not tested | | |
| Album Sync compatibility | Not tested | | |
| YouTube Music/browser/volume | Not tested | | |
| Performance and long session | Not tested | | |
| Restart and persistence | Not tested | | |


## Dev.19 expanded gameplay HUD acceptance — pending Minecraft test

- [ ] Enter explicit mini-player cursor mode and expand/collapse using the compact HUD chevron; confirm the compact body still opens Now Playing.
- [ ] Verify expanded panel placement and child hitboxes at GUI scales 1–4, 16:9 and ultrawide aspect ratios, all HUD corners and custom HUD placement.
- [ ] Test previous, play/pause and next; confirm unavailable actions look disabled and do not dispatch.
- [ ] Click different positions on the expanded seek bar; verify exact track position, disabled seeking when unsupported and no stale seek after a rapid track change.
- [ ] Verify the upcoming preview uses the provider queue when no local sequence is active and the local playlist sequence when active.
- [ ] Scroll the preview in both directions; confirm offset clamps at first/last item and scroll does not change the hotbar or held item.
- [ ] Select provider and local queue rows; verify current track/queue updates, including duplicate tracks, stale queue revisions and rapid track changes.
- [ ] Open the full quick queue from the expanded panel; verify quick queue route, row hitboxes, play-next/reorder/remove and return navigation.
- [ ] Click outside the mini-player/expanded panel; verify interaction mode exits and the gameplay cursor is restored without triggering a block/entity interaction.
- [ ] Toggle the HUD, mini-player setting, world, screen and playback state while expanded; confirm the panel collapses and no input hook remains active.
- [ ] On viewports too small for the expanded panel, verify the chevron falls back to Now Playing rather than drawing off-screen.
- [ ] Verify expanded panel theme/album semantic colors, transparency, text contrast, hover states and no overlap with lyrics/HUD widgets.

These checks are not covered by the Java 25 check-only workflow. Do not mark them passed until observed in Minecraft on the consolidated test JAR after the owner authorizes packaging.


## Dev.20 Settings/HUD/auxiliary styling acceptance — pending Minecraft test

- [ ] Switch among dark, light, custom and album-derived menu themes; verify primary, secondary, muted, accent, danger and disabled text remain readable on every surface.
- [ ] Open Settings Studio audio diagnostics, live preview, font/theme choices, dropdowns and modal states at multiple GUI scales; inspect contrast against the actual nested panel background, including hover and selected rows.
- [ ] Visit Bookmark, Context Playlist, Lyrics Editor, Theme Library, Update and Local Music screens; inspect empty, loading, error, selected, disabled and notice states.
- [ ] Open Ambient view with menu styling and album focus; change tracks and verify title, artist, next lyric and karaoke colors follow the active palette without flicker.
- [ ] Trigger SongToast with independent and menu-following HUD appearance; verify surface finish, gradient, opacity, semantic title/artist colors, progress stripe and readability over bright/dark world scenes, including transparent backgrounds.
- [ ] Change themes and reopen screens; verify setting IDs, saved profiles, custom colors, drafts and existing preferences are retained without resets or unintended writes.

These checks are not covered by the Java 25 check-only workflow. Do not mark them passed until observed in Minecraft on the consolidated test JAR after the owner authorizes packaging.


## Dev.21 antialiased icon acceptance — pending Minecraft test

- [ ] Inspect shuffle, repeat and repeat-one in SearchScreen, AmbientScreen and gameplay mini-player at GUI scales 1–4; verify visual weight, antialiasing and repeat-one marker clarity.
- [ ] Inspect left/right chevrons in gameplay mini-player and Settings dropdowns at multiple GUI scales, narrow widths and ultrawide layouts; verify optical centering, hitbox alignment and no clipping.
- [ ] Repeat under dark, light, custom and album-derived palettes, including hover/selected/disabled states and partial-alpha colors.
- [ ] Compare at high-DPI and standard displays; confirm icon edges remain crisp without appearing too thin or too bold.

These checks are not covered by Java 25 check-only CI. Do not mark them passed until observed in Minecraft on the owner-authorized consolidated test JAR.


## Dev.22 high-resolution artwork and fallback glyph acceptance — pending Minecraft test

- [ ] Inspect music-note placeholders in SearchScreen home/feed, account, library, playlists, queue, Now Playing, compact dock and volume indicator; confirm centering and consistent weight.
- [ ] Inspect MiniPlayerHud, LyricsBoxHud preview and HudCover fallbacks used by Ambient and SongToast; confirm they match the shared geometric note style.
- [ ] Switch among built-in and custom fonts; verify missing font glyphs cannot blank the music-note fallback. Test dark, light, custom and album-derived colors, transparency and reduced-motion settings.
- [ ] Compare 256×256 album covers at GUI scales 1–4 and high-DPI resolutions, especially the large Now Playing and lyric-artwork layouts; inspect fine detail, interpolation, center crop and no clipping in compact covers.
- [ ] Test missing, slow and rapidly changing artwork; reopen/close screens, reload resources and change tracks repeatedly. Confirm no stale image, flicker, texture leak or delayed old cover.
- [ ] Browse more covers than the bounded cache holds; inspect memory/texture counts and verify eviction/reload remains stable without persistent churn or frame-time spikes.
- [ ] Recheck all previous Dev.17–Dev.21 icon, layout, input, theme, HUD, Album Sync, browser, audio and long-session runtime acceptance items.

These checks are not covered by Java 25 check-only CI. Do not mark them passed until observed in Minecraft on the owner-authorized consolidated test JAR.


## Dev.23 gameplay HUD and Library visual redesign — pending Minecraft test

- [ ] Inspect the compact gameplay HUD at GUI scales 1–4 and 16:9/ultrawide aspect ratios. Test the single-line, standard and tall layouts at widths around 64, 96, 158 and 220 logical pixels.
- [ ] Test artwork disabled, left and right. Confirm the cover, title, artist, status, progress rail and transport never overlap or clip; right-side artwork should move transport to the opposite edge.
- [ ] Confirm play/pause, previous/next and expand affordances remain visible but do not accept clicks outside explicit cursor-interaction mode. Inside that mode, verify hover states, hitbox alignment and that clicks do not leak into world/entity/hotbar input.
- [ ] Expand/collapse the HUD. Inspect NOW PLAYING header, artwork frame, status pill, seek rail/knob, time labels, UP NEXT count and queue rows. Verify seek and queue selection/scroll use the existing playback/queue session and remain correct after rapid track changes.
- [ ] Inspect LyricsBoxHud with artwork/title on/off, synced/plain/loading/error lyrics, instrumental gaps, active-line highlight, long titles, custom fonts, transparency 0/50/100 and album/custom/light/dark palettes. Confirm lyrics timing and scrolling are unchanged.
- [ ] Inspect Library track play/favorite buttons, playlist play/reorder/remove, queue reorder/next/remove, lyric bookmarks, collapsed navigation, create and close controls. Verify icons are crisp, centered, antialiased and visually consistent at GUI scales 1–4.
- [ ] Test icon hover, selected/favorite, disabled, partial-alpha, dark/light/custom/album palettes and reduced-motion settings. Reopen screens and transition between pages to confirm captured snapshots do not omit or duplicate icon spans.
- [ ] Compare with the main player transport buttons and confirm the Library controls use the same visual weight, radius and antialiased geometry.
- [ ] Recheck input ownership, tooltips, row hitboxes, keyboard navigation and existing Library/queue/playback behavior.

These checks are not covered by Java 25 check-only CI. The Dev.5 source is verified by CI but is not packaged. Do not mark the visual or runtime checks passed until observed in Minecraft on an owner-authorized Dev.5 test JAR.

## Passive gameplay mini-player cleanup — NOT RUN

- [ ] Confirm the gameplay HUD renders only artwork, title, artist, status and progress; no transport, expand, queue or seek controls.
- [ ] Confirm no Mini Player Interaction key mapping appears in Controls and ordinary mouse clicks/scroll still reach vanilla gameplay.
- [ ] Confirm main Shatsu player transport and global playback keybindings still work.
- [ ] Confirm opening/closing Shatsu screens and stopping the client closes HUD artwork resources without stale callbacks.


## Minecraft UI material coverage correction — 2026-12-06

- User confirmed the previous Minecraft-wide UI treatment did not work as intended. Source audit found a narrow exact-class screen allowlist, a narrow exact-class widget allowlist, and glass body opacity reduced to roughly one-fifth of the tint alpha. The result could look like a backdrop tint with barely visible controls.
- Updated `AlbumSync.glassFill/glassShine/glassEdge` to provide visible translucent bodies, broad top reflections and defined lower rims.
- Reworked `VanillaAlbumChrome` to register on vanilla screen packages rather than only the old screen-name allowlist, style all visible `AbstractWidget` controls, and draw a rounded glass shell behind each screen's control group. Vanilla labels, icons, values and input remain owned by the original widgets.
- Added one-time per-screen diagnostics under logger `Shatsu/MinecraftUI` reporting screen class and active material alpha. Expected log markers: hook registration and `Minecraft UI theme active` when a supported screen is rendered with Album Sync enabled.
- Source commits: material `1b4e1c89cac57ae848f749585f954332e4aba3c0`; screen renderer `728b6138e1122a58b5bb2fda234b77205ccadf29`. Exact-head build/compile and runtime visual checks pending.
- **NOT RUN:** real Minecraft 26.3 screenshots, all GUI scales, input/focus checks, shader/resource-pack compatibility, and mixin HUD surfaces. Do not claim the Minecraft UI is fixed until the user confirms the test JAR visually.


## Minecraft UI rendering correction — 2026-12-06

- Source correction: increased glass body/reflection/rim visibility, applied rounded control-group panels to vanilla screens, broadened visible `AbstractWidget` coverage, and added one-time `Shatsu/MinecraftUI` diagnostics. Container draw hook now logs screen, texture and material alpha.
- Zero-alpha source colors remain transparent; `AlbumSyncSelfTest` covers this edge case.
- Test JAR artifact from run [47542768352](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47542768352), exact source head `ce54da045a4f172a57fb2ad713dacc7506e96da2`. Build and distribution audit passed, but automated Java self-tests were skipped by workflow condition. Treat as compile/package artifact only.
- Workflow corrected in `c733e6419b1836f01754d8c9519311f5d39d6e27` to run `compileClientJava check` before packaging on the test branch. Exact-head CI pending.
- Runtime visual/mixin/input/GUI-scale/shader compatibility checks remain NOT RUN. Confirm actual glass material and log markers in Minecraft 26.3 before marking fixed.
