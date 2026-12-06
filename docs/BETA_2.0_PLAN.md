## Scope update — 2026-12-06

- **Active priority:** immersive audio parity with Sound Physics Remastered.
- **Removed:** Minecraft-wide UI reskin / Album Sync. Settings tab, previews, persistence, renderer, vanilla screen/HUD mixins and per-surface controls were deleted on 2026-12-06. Shatsu-owned menus, lyrics HUD, album artwork palettes and album-colored lyrics remain. Do not restore vanilla UI styling unless the owner explicitly requests it. Historical implementation notes below are retained as history, not active requirements.
- Audio implementation: isolated SPR probe coexistence with Kangetsu, separate open/canopy/enclosed/underwater environments, and automated fallback-profile regression checks. Fixed the missing canopy label and updated the legacy test that expected canopy=OPEN. Exact-head Java 25 CI passed on code/test head [47662600397](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47662600397) and documentation head [47662663940](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47662663940); in-game listening acceptance remains required.

## Primary playback glyph refinement — 2026-12-06

- [x] Increase the main Play/Pause glyph footprint by 28% with a dedicated 26px antialiased mask; preserve 16× coverage sampling, animation/morph behavior, hitboxes and secondary transport controls.
- [x] Add regression assertions for glyph size, antialiased pause edges and mask bounds.
- [x] Exact-head Java 25 check-only CI passed: [47619185048](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47619185048), commit `1051d62c61eeac13cd8cf10ef7440d463688619c`.
- [ ] Confirm actual appearance against the reference in Minecraft; no screenshot/runtime confirmation yet.
- No JAR built.

## Minecraft UI label visibility fix — 2026-12-06

- Audit confirmed `VanillaAlbumChrome.widgets()` drew translucent fills and broad reflections in `afterForeground`, after vanilla buttons had already rendered. This could wash over button labels and icons.
- Kept the full rounded glass shell behind screen content. Changed the foreground widget pass to draw only a thin top reflection, outline, and lower rim; it no longer paints over control text or icons.
- Code commit: `bdff68b73802c33ada2c2f0a854b5583bc9f1838`.
- CI pending. No JAR built. This is a render-order correction; actual in-game appearance still needs a screenshot/runtime check.

## Settings audit — remove repeated advanced control — 2026-12-06

- The Style page already exposes setting ID 27 (glass transparency). The Fine RGB Controls expansion repeated the same setting, creating a duplicate control with shared state.
- Removed ID 27 from `RGB_ADVANCED`; the original Style control and all stored values remain unchanged. Fine RGB channels and other advanced appearance controls remain available.
- Code commit: `fde2b78d4a2892fa099c85d62646e40cdd8b6e88`.
- Exact-head Java 25 CI pending. No JAR built. Settings navigation and narrow-screen layout still need in-game confirmation.
- Next: continue auditing repeated controls and verify settings page/category mappings without deleting unique controls.

## Settings navigation simplification — 2026-12-06

- The Looks category previously opened on Style and listed Style before Themes. Reordered it to Themes → Style → Minecraft UI → Profiles, and made Themes the first destination when opening Settings.
- Preserves all settings, existing IDs, saved values, category structure and navigation behavior; only the default landing page and subtab order change.
- Code commit: `849abd439b0613a72e722afa9beedeefca29e8f8`.
- Exact-head CI pending; visual navigation and narrow-screen tab fit still need in-game confirmation.

## Build authorization gate — 2026-12-06

- Pushes to `build/beta-2.0-test` must run compile/check only. Build, runtime-distribution verification and artifact uploads are gated exclusively behind manual `workflow_dispatch` with `package_jar=true`.
- Corrected all five packaging-step conditions in `.github/workflows/build.yml`; commit `4a5ebc3e2b242bf63c2d627502f4687becd5ec14`.
- A run already started on the previous workflow definition (`47608702151`) cannot be cancelled with the available GitHub connection and may still package. The new gate applies to subsequent runs. Exact-head CI for the corrected workflow is pending.

## Playback control visual refresh — implementation committed 2026-12-06

- Increased the actual transport glyph geometry from the undersized 0.8 scale to its full 1.0 design scale while retaining cached 16×16 coverage sampling, alpha antialiasing, the 20px mask bounds and the play/pause morph.
- Applies consistently to play/pause, previous/next, shuffle and repeat; the existing circular primary control, secondary hierarchy, hitboxes, keyboard actions, capability gating and state indicators are unchanged.
- Added a regression assertion that primary play/pause masks occupy the intended larger music-app footprint and retained bounds, alpha, ordering and mirrored-direction checks.
- Exact-head Java 25 CI pending. Actual visual crispness, hover states and GUI scales 1–4 still require in-game confirmation.

## Reference mini-player redesign — 2026-12-06

- Adopt the supplied in-game reference as the default gameplay mini-player: a compact floating horizontal pill with rounded dark/glass surface, square album artwork on the left, title and artist hierarchy, elapsed/total timestamps, and a thin accent progress bar.
- Keep it display-only: no play/pause, previous/next, queue, expand, seek, or other buttons/hit targets. Main Shatsu player controls remain unchanged.
- Remove the current status chip from the reference layout; playback state is communicated subtly only where necessary, without adding controls or visual clutter.
- Respect existing theme/album palette, finish, opacity, font, artwork loading and placement preferences. Keep responsive fallback for narrow screens and preserve the user's explicit artwork-off choice.
- Default to the reference-style Artwork Card layout and a wider horizontal footprint for new/default configurations; preserve explicitly saved layout/width/placement values.
- Acceptance: verify art crop/loading, long-title marquee/truncation, artist baseline, timestamps/progress alignment, transparency/finish variants, GUI scales, narrow screens, and no mouse/keyboard interception. Runtime visual confirmation remains required.

---

## Scoreboard and chat glass-material pass — 2026-12-05

- Scoreboard sidebar: neutral black background fills retain their vanilla alpha and receive the shared rounded translucent glass body, upper sheen and lower rim. Team-colored rows, text, scores and semantic indicators remain unchanged.
- Chat: neutral black background rectangles receive the same glass overlay; message text, timestamps, indicators, selection and chat input are not recolored by this hook.
- Existing independent Scoreboard and Chat Album Sync toggles gate the treatment. No settings/schema/dependency changes.
- Injection targets use the existing verified fill call sites; exact mixin application and screen-specific geometry still require Java 25 CI plus runtime testing with chat focused/unfocused and scoreboard visible.
- No JAR built.

---

## HUD glass-material refinement — player list and boss bar (2026-12-05)

- Added one shared rounded glass-surface renderer for verified decorative HUD rectangles.
- Player-list neutral black fills now get the same translucent body, restrained top sheen and lower rim; original alpha is preserved. Team colors, player names, hearts, scores, ping icons and non-black fills are untouched.
- Boss-bar background sprites use the same material after the original background draw. Boss progress fill and boss colors remain vanilla.
- Existing independent Player List and Boss Bar toggles gate the effects. No new settings, schema, dependencies or JAR.
- Automated exact-head Java 25 CI required. Static source review only; live mixin application, HUD overlap, GUI scale and shader compatibility remain runtime gates.

---

## Container material pass — 2026-12-05

- Updated the existing exact-class/exact-texture container background hook to apply a rounded, low-alpha glass body with a restrained upper reflection and lower rim, using the current Album Sync container accent.
- Scope remains limited to the existing verified container classes and textures. The original vanilla background is still drawn first; item slots, item stacks, labels, maps, banners, recipes, disabled-slot/redstone states, progress and other semantic layers are not modified.
- This is a first material pass over broad container panels, not a claim that individual inventory slots or every screen is now fully reskinned. Exact GUI scale, readability, shader and mod compatibility require runtime validation.
- No new settings, schema migration, dependencies or JAR. Check-only Java 25 CI required before considering this source batch complete.

---

## Follow-up — remove obsolete mini-player input infrastructure (2026-12-05)

- Removed the no-longer-used gameplay mouse-input Mixin, its optional Mixin config, and its Fabric registration. The display-only gameplay HUD no longer installs a mouse interception hook at all.
- Removed the obsolete static hook readiness/interception API from MiniPlayerHud. This is cleanup of the earlier display-only change; no full-player transport or settings interaction is changed.
- The gameplay mini-player still renders metadata/artwork/progress only. The older private interaction/expanded helper code remains unreachable and is queued for a separate careful dead-code cleanup after reference audit.
- Acceptance: Fabric metadata contains only active mixin configs; client compile and all checks pass; no input mixin is loaded; normal Minecraft mouse/scroll behavior remains untouched. Runtime confirmation still requires the consolidated in-game test.
- No JAR built.

---

## User screenshot feedback — gameplay mini-player and Minecraft-wide material overhaul (2026-12-05)

The user's in-game screenshot shows visible previous/next/open affordances on the gameplay mini-player and vanilla Minecraft screens receiving mostly a flat background tint. This is not the requested Beta 2.0 finish.

### Required behavior and visual direction
- **Gameplay mini-player is display-only:** album art, title, artist, playback state and progress only. No play/pause, previous/next, open/expand, queue, seek, or other visible buttons; no invisible click targets, mouse-capture mode, or scroll interception. Keep the full Shatsu player transport and its controls unchanged. Settings previews must match the passive gameplay presentation.
- **Minecraft-wide Album Sync must restyle surfaces, not only recolor the backdrop:** use the Shatsu menu's rounded, layered slimegel/glass language: translucent raised bodies, soft upper sheen, subtle lower rim, rounded corners and coherent focus/hover states. Apply only to explicitly supported vanilla menus/widgets and already-verified decorative surfaces. Keep vanilla labels, icons, slider values, inventory slots/items, gameplay/status indicators, accessibility semantics and all input behavior intact.
- Preserve Album Sync as opt-in, its existing source/intensity/opacity controls and per-surface toggles. Album-derived colors should supply the accent/material tint, while geometry/material treatment remains consistent with Shatsu's own menu.
- Do not claim a complete Minecraft UI replacement: unsupported screens and semantic gameplay indicators remain vanilla until their exact 26.3 draw paths and safe treatment are verified.

### Acceptance
- Compact and expanded gameplay HUD previews show no controls; gameplay input is never intercepted by the mini-player.
- Mini-player layout uses the freed width for track metadata and progress; no blank control gutter remains.
- Vanilla menu widgets have rounded translucent surface treatment and restrained highlight/rim, not just a flat color wash; text and controls remain readable.
- Album Sync OFF/Vanilla source is exact pass-through; opacity/intensity zero is visually unchanged; existing per-surface isolation and persistence/migration tests remain green.
- Automated checks and exact-head Java 25 CI pass. Actual 26.3 screenshots at GUI scales 1–4, keyboard/mouse interaction, focus/hover, shader/mod compatibility and visual parity remain a separate in-game acceptance gate. No JAR until the existing consolidated test-JAR authorization/gate is met; no release or publication.

### Initial implementation checkpoint
- Gameplay mini-player rendering now requests metadata-only layout, does not draw compact or expanded controls, and its input interception/cursor-mode entry points are disabled. Old layout helpers remain for compatibility but are no longer used by gameplay rendering.
- Vanilla menu chrome now adds a restrained glass backdrop sheen and low-alpha rounded widget glaze/upper reflection/lower rim while preserving vanilla widget drawing and input.
- Added pure palette helper tests for translucency, focus depth and alpha preservation.
- Runtime visual verification remains pending; no JAR built.

---

## User-reported mini-player, placement-editor and audio follow-up — 2026-12-05

- The compact and expanded gameplay mini-player Play/Pause controls were removed, including geometry and hit targets; the main Shatsu player transport remains unchanged. The placement-editor preview no longer assumes a live `PlaylistSequence`; previous/next are disabled for preview instances. Commit `884a3c781dfc9f3c91921acc8db313dcb43fe64e`, exact Java 25 CI [47391246695](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47391246695) passed.
- Tree-canopy classification now treats leaves overhead as open-air rather than an enclosed room. The initial change was corrected for the exact 26.3 `BlockState.isSolidRender()` mapping; corrected source commit `0289297a7209c7469ed9bd541a2b2e4479766745`, exact Java 25 CI [47409682331](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47409682331) passed. Four deterministic classification checks cover open sky, leaf canopy, solid roof and underwater precedence.
- **Audio is not runtime-verified:** the current classifier has OPEN / SHELTERED / UNDERWATER only. Enclosed rooms and caves still share SHELTERED; indoor reverb tuning requires actual listening, not guessed DSP constants.
- **Album Sync HUD scope limitation:** the optional XP-bar surround and status-bar frame from the original proposal are not implemented. Existing coverage is the hotbar background/selection, chat, scoreboard, player-list and boss-bar backgrounds plus the explicit menu/container allowlists. Health, armor, food, air, XP progress, mount and crosshair indicators remain vanilla. The XP background callback is a known candidate, but the exact 26.3 draw invocation has not been verified from the configured Loom source; the dynamic status-row geometry also lacks a safe background-only frame proof. Do not claim full Minecraft HUD replacement.
- These are explicit runtime/source-evidence limitations, not silently completed features. See `docs/RUNTIME_VALIDATION.md` and `docs/ALBUM_SYNC_COVERAGE_AUDIT.md`.

## Exact pre-JAR source verification — 2026-12-05

- Active branch `beta-1.6.9`, source/docs head before this checkpoint `639b05fc7183cb363369e211daf1f493cb9c4618`.
- Exact Java 25 check-only CI [47528008635](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47528008635) passed: player-response filter, codec fixtures, client compilation and all automated checks. Build, distribution verification and artifact uploads were skipped.
- Ready for an owner-authorized consolidated **test JAR** to perform the remaining Minecraft 26.3 visual, input, mixin, compatibility and audio-listening acceptance. This is not a public-release or final-runtime-acceptance claim. No JAR has been built.

## Beta 2.0 pre-JAR readiness — 2026-12-05

**Status: ready for a consolidated test JAR, not final acceptance.** The latest source implementation and automated checks are green. The optional XP-bar surround and status-bar frame are explicitly not implemented; indoor-room versus cave reverb tuning requires actual listening. The test JAR is the next required step for the remaining Minecraft 26.3 runtime validation.

- Dev.31 fixed short-panel plain-lyrics and version-list scrolling and added responsive/wheel-scroll regression tests.
- Final static Album Sync audit corrected stale coverage documentation; ten additional container backgrounds including Crafter and the concrete menu additions are documented. The strict allowlists and semantic exclusions remain.
- Final runtime acceptance additions are recorded in `docs/RUNTIME_VALIDATION.md`.
- All approved source changes that can be safely completed without a live Minecraft/audio session are in. Runtime-dependent audio tuning and the explicitly unimplemented XP/status-bar background surfaces remain open; see the follow-up audit below.
- **Remaining before user testing:** owner authorization for the manual `package_jar=true` workflow, then run the full Minecraft 26.3 runtime matrix against that exact artifact. No JAR has been built.
- Public distribution is a separate gate: dependency/font/filter evidence must be reviewed by a human; the automated audit is not legal clearance. No release, merge, backport or publication is authorized.

## Settings Studio and lyrics short-panel scroll audit — 2026-12-05

- Fixed plain-lyrics and lyric-version lists on short panels: both now keep one partially visible row scrollable when the clipped content area is positive. Plain-lyrics rendering and shared wheel/drag scrollbar geometry now use the same content height; this also removes the previous 4px visible-row mismatch.
- Added responsive panel-height coverage and wheel-scroll regression checks for partial plain-lyric and version rows. Empty content remains non-scrollable.
- Static tooltip audit: tooltip width is trimmed to the available panel width and its horizontal position is clamped; it flips above the pointer near the panel bottom. No additional source-level clipping defect confirmed. Actual screen-edge behavior still requires Minecraft runtime validation.
- Code commit: `13475cb6387ad88af21860597440242bcaa6a12d`; test commits: `0d145420e62084b66383764bf3a18efdaa907e59`, `50e1979e361b7a94a8dec0373bdeab0bd8903bf8`. Exact final-head Java 25 check-only CI [47527137618](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47527137618) passed at `38eec88a078879b40d2e2d530630caac7b6d8a98`.
- No JAR, runtime test, release, merge or backport. Tooltip appearance, GUI-scale clipping and mouse/scroll behavior in Minecraft remain NOT RUN.
- **Next:** owner-authorize the consolidated test JAR when ready; then execute `docs/RUNTIME_VALIDATION.md` against the exact artifact. Source implementation is complete; runtime checks remain NOT RUN.

## Settings Studio search coverage — 2026-12-05

- Fixed global Settings Studio search omitting the entire Minecraft UI / Album Sync group. Search now indexes all Album Sync controls (source, intensity, opacity, menu/widget toggles, fallback, custom RGB, all six surfaces and restore), regardless of the currently selected source.
- Centralized the complete searchable Album Sync row IDs in `SettingsStudio.albumSyncSearchRows()`; added CoreSelfTest coverage asserting the full contiguous control set.
- Static review only; search interaction and result rendering still require the consolidated in-game pass. No settings schema, persistence, defaults or rendering behavior changed. No JAR.

## Album Sync remaining HUD boundary audit — 2026-12-05

- Reviewed remaining vanilla HUD/overlay families against the current background-only styling contract. No additional surface was clearly safe to tint without touching gameplay, accessibility, contextual text or camera-effect semantics.
- Explicit exclusions recorded in `docs/ALBUM_SYNC_COVERAGE_AUDIT.md`: health/armor/food/air/experience/mount indicators, crosshair/cooldown/item-use indicators, actionbar/title/subtitle/subtitles/tooltips/overlay messages, and camera/post effects. Existing hotbar, chat, scoreboard, player-list and boss-bar background scope remains unchanged.
- Audit is a conservative design boundary, not a claim that every excluded renderer's exact 26.3 method descriptor was traced. Reopen only with exact source evidence and semantic-preservation tests.
- No Java, mixin, setting, test, dependency or runtime behavior changed. Runtime HUD matrix remains NOT RUN. No JAR, release, merge or backport.

## Album Sync live-preview completion — 2026-12-05

- Expanded the Settings Studio Album Sync preview from a menu + hotbar mock into seven compact samples: menu, containers, hotbar, chat, scoreboard, player list and boss bar.
- Each sample reads its own existing `AlbumSync.Style` channel; no new settings, state, mixins or dependencies. Hotbar selection/slot outlines and boss-bar progress remain semantic/neutral.
- Updated `docs/ALBUM_SYNC_COVERAGE_AUDIT.md` with the preview coverage and explicit runtime limitation. Existing style-isolation tests cover the independent channels.
- Exact Java 25 check-only CI pending for this code/docs batch. Static source review only; preview layout/appearance and actual mixin rendering remain NOT RUN in Minecraft.
- No JAR, release, merge or backport.

## Album Sync options-page regression coverage — 2026-12-05

- Audited existing strict allowlist entries and added positive regression assertions for Accessibility, Chat Options, Language Selection, Mouse Settings, Sound Options, Video Settings, Controls and Key Bindings.
- Recorded exact Minecraft 26.3 source/hierarchy evidence and safety boundaries in `docs/ALBUM_SYNC_MENU_CANDIDATES.md`; updated the coverage audit.
- Preserved the distinction between Chat Options and live Chat, excluded warning/confirmation screens and kept abstract `OptionsSubScreen` / unknown / modded screens out of the allowlist.
- Prior exact-head check-only CI passed on `fde5ce8fbbbcc46ff81d34ecabba3ab576aeb7c0`, run [47489216152](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47489216152). New checkpoint CI pending.
- No runtime validation or JAR.

---

## Album Sync ordinary menu coverage — 2026-12-05\n\n- Added exact Minecraft 26.3 `CreditsAndAttributionScreen` and `com.mojang.realmsclient.RealmsMainScreen` to the strict menu allowlist.\n- Credits roll (`WinScreen`), disconnect/error screens, external-link confirmation, other Realms sub-screens and custom Realms status/content remain vanilla. No package-wide or base-class allowlist.\n- Added positive/negative self-test assertions and updated the menu candidate matrix and coverage audit with 26.3 source evidence.\n- Runtime callback/visual behavior remains NOT RUN. No JAR.\n\n---\n\n## Album Sync surface-control polish — 2026-12-05

- Fixed Player List and Boss Bar settings rows: they now use the same animated ON/OFF switch as the other Album Sync surface toggles.
- Centralized settings switch-row classification in `SettingsStudio.toggleSetting`; added automated assertions for all six surface controls and exclusions for reset/RGB rows.
- No changes to Album Sync defaults, persistence, rendering mixins, or game behavior. Runtime visuals remain NOT RUN.
- Next: continue audit of safe vanilla surface gaps and verify exact-head Java 25 check-only CI. No JAR until explicitly requested.

---

## Album Sync menu coverage update — 2026-12-05

- Added concrete 26.3 `OnlineOptionsScreen` and `FontOptionsScreen` to the strict menu allowlist. Source evidence and semantic boundaries are recorded in `docs/ALBUM_SYNC_MENU_CANDIDATES.md`.
- Added positive tests for both screens and negative tests for abstract `OptionsSubScreen` and `UnsupportedGraphicsWarningScreen`. Chat/social overlays remain excluded.
- Only existing decorative background and known widget-outline behavior is reused; no new mixin, setting, geometry or input behavior.
- Next: continue only with verified ordinary vanilla screens; then audit other Album Sync surfaces. Runtime rendering/mixin application remains NOT RUN. No JAR until explicitly authorized.

---

## Verification update — 2026-12-05

- Exact branch head `8d5b6f5db547deace2572177ee9763caff0f1275` passed Java 25 check-only CI [47483502575](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47483502575). Compile and automated checks passed; packaging, runtime distribution verification and artifact uploads were skipped.
- Confirmed a public Minecraft 26.3 decompiled-source browser generated from Fabric Loom `genSources` exists at https://mc-packet-reference.netlify.app/26.x/ and uses Mojang names matching Loom. It is suitable target-version evidence, unlike the earlier 26.2 mirror. The browser's class-page retrieval did not succeed in this pass, so no candidate method body or exact blit call is yet verified.
- No source, mixin targets, allowlists, tests, settings, JAR or runtime state changed. Runtime remains NOT RUN.
- **Next:** retrieve the ten candidate class bodies from the 26.3 source browser or generate the exact 26.3 Loom sources; verify each draw invocation/texture; then implement only confirmed candidates and regression tests. Continue check-only CI; no JAR until explicitly requested.

---

## Container coverage follow-up — 2026-12-05

- Final prior checkpoint CI passed on exact branch head `938fdb1b18ca631797951800230e9a3556a93665`: Java 25 check-only run [47482426533](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47482426533). The code/test commit `50b27b9169556728fcf566b34dc49f0d17f659d3` also passed [47482282188](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47482282188); packaging and runtime distribution steps were skipped.
- Researched ten additional vanilla 26.3 container-screen candidates: Beacon, Brewing Stand, Cartography Table, Crafter, Dispenser, Grindstone, Hopper, Loom, Shulker Box and Stonecutter. Their 26.3 Javadocs confirm concrete screen classes, `extractBackground` overrides and dedicated background Identifier fields.
- Important version boundary: the decompiled source mirror found during research identifies itself as Minecraft 26.2. Its matching texture blit patterns are a useful cross-check, not proof for the 26.3 Mixin descriptor. No class or texture allowlist was expanded until exact 26.3 source/bytecode is verified.
- Candidate matrix and safety notes: [docs/ALBUM_SYNC_CONTAINER_CANDIDATES.md](docs/ALBUM_SYNC_CONTAINER_CANDIDATES.md), commit `c67188400ed74e32d860d2b3000567adf1dfeac4`. Linked from the main audit in commit `c23990241998277fd31a70398bd412f15bbc0fb8`.
- No Java/Mixin source, settings, user data, JAR, release, merge, backport or runtime state changed in this batch. Runtime remains NOT RUN.
- **Next exact task:** inspect the actual vanilla 26.3 source/decompiled artifact produced by the project's Loom/Minecraft dependency (or its exact bytecode/mappings). Verify each candidate's `extractBackground` method contains the precise wrapped `GuiGraphicsExtractor.blit(RenderPipeline, Identifier, int, int, float, float, int, int, int, int)` call and expected base texture. Then add only confirmed class/texture pairs with positive and negative allowlist tests. Continue check-only CI; no JAR until explicitly requested.

---

## Verification update — Album Sync follow-up (2026-12-05)

- Exact code/test commit 50b27b9169556728fcf566b34dc49f0d17f659d3 passed Java 25 check-only CI [47482282188](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47482282188). The player-response filter, codec tone generation and “Compile and run all automated checks (no mod JAR)” steps passed. Build/package, runtime distribution verification and artifact uploads were skipped as required.
- Earlier staged commits had temporary compile failures while the new preference API and UI wiring were being added; the logs were inspected, the missing mutators/accessor issue was corrected, and the exact final code/test commit above passed.
- The latest documentation-only checkpoint before this verification note was 0d41275baa46c53c43e8edd814b91e51596bf7e0; its exact-head docs CI was still in progress when this note was written. Verify the newest checkpoint's CI before claiming the full handoff green.
- Runtime Minecraft rendering/mixin application remains NOT RUN. No JAR, release, merge or backport.

---

## Album Sync HUD controls — follow-up implementation (2026-12-05)

Completed the follow-up to the Album Sync coverage audit:

- Independent settings now control the scoreboard sidebar, player-list background and boss-bar background.
- Old settings preserve their existing scoreboard choice; newly split player-list and boss-bar fields default OFF when absent.
- Settings Studio exposes all three surfaces separately. Regression tests cover independent styles, persistence and legacy migration.
- The container hierarchy finding was corrected: the selected furnace subclasses are all allowlisted; Anvil is included, Smithing is intentionally excluded by the texture allowlist; other vanilla container screens remain vanilla until their exact background draw paths are reviewed.

Latest code/test head: 50b27b9169556728fcf566b34dc49f0d17f659d3 (including legacy Style constructor guard). Latest audit update: 5dab1abac2d8d54397a2502998ca3d335ed20b2c. Exact-head Java 25 CI for this batch remains to be verified. No JAR or runtime validation; all live mixin/render scenarios remain NOT RUN.

**Next:** verify exact-head check-only CI, then assess candidate container screens one at a time using exact 26.3 texture/draw evidence. Preserve the packaging deferral.

---

## Album Sync coverage audit checkpoint — 2026-12-05

See [ALBUM_SYNC_COVERAGE_AUDIT.md](ALBUM_SYNC_COVERAGE_AUDIT.md) for the source-backed coverage matrix, settings/test findings and runtime acceptance matrix.

Confirmed:
- Current Album Sync covers an explicit menu allowlist, a narrow widget allowlist, selected container textures, hotbar background/selection, chat background, scoreboard sidebar, player-list panel and boss-bar background.
- The “Scoreboard backgrounds” setting currently gates scoreboard, player-list and boss-bar surfaces together; this needs an explicit UX decision (grouped HUD panels vs independent controls).
- Container mixin target classes are broader than the exact runtime class-name allowlist; verify the actual 26.3 class hierarchy before extending it.
- Source-level tests cover palette/settings helpers but do not prove live Fabric callback registration or optional mixin application.
- Preserve default OFF, semantic vanilla indicators and exclusions for chat/social/unknown modded screens.

This was an audit-only checkpoint at source head `9a5110827c24ebc7bd8658cf952e1854d14271c8`; exact-head check-only CI [47480847261](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47480847261) passed. Audit commit `05a0b85fff5ad2a8fd958e95b7c7a936f0df2668`; no Java/runtime or preference changes, no JAR, and no runtime claim. New docs-head CI must be verified.

**Next:** establish exact 26.3 class/render evidence, settle player-list/boss-bar preference semantics, then add migration-safe tests and narrowly scoped coverage.

---

## Architecture mapping checkpoint — 2026-12-05

The Repository Architect Mapper completed a source-verified ownership map at source head `d4e0c75e2be5e7fb2c780960455f46041e65be16`. See [ARCHITECTURE_MAP_BETA_2.0.md](ARCHITECTURE_MAP_BETA_2.0.md).

Key conclusions:
- Keep `ShatsuClient` as composition root and preserve the single `ProviderSession/PlaybackCoordinator`, `PlaylistSequence`, `LyricDisplay`, `AlbumThemeController` and `SettingsStore` ownership boundaries.
- Keep `SearchScreen` as the compatibility facade while considering only evidence-driven, incremental extraction. Reuse `MenuNavigation`, `MenuViewport`, `PlayerLayout`, `MenuChrome` and `AuxiliaryScreen`; do not create parallel shell/layout/state systems.
- Minecraft-wide Album Sync is an opt-in set of explicit Fabric screen callbacks and narrow mixins, not a universal UI replacement. Current coverage and runtime behavior need a dedicated surface-by-surface audit.
- This checkpoint is documentation-only. No source changes, JAR, runtime validation, release, merge or backport.

**Next batch:** apply the Minecraft UI & Rendering and Runtime QA roles to audit expected Album Sync coverage, current allowlists/mixins, settings/toggle semantics and regression-test coverage. Implement only source-confirmed safe decorative gaps after the audit.

---

## Beta 2.0 latest checkpoint — Dev.29 (2026-12-05)

**Status: source and regression assertions committed; exact latest-head Java 25 CI pending. No JAR or Minecraft runtime validation.**

- Active branch `beta-1.6.9`; target Fabric 26.3 / Java 25.
- Album Sync menu allowlist now includes vanilla `PackSelectionScreen` and `SkinCustomizationScreen`, inheriting the existing opt-in menu styling and current album/theme/custom palette. No new settings, defaults, input changes or gameplay data changes.
- `AlbumSyncSelfTest` covers both additions and confirms chat/social overlays remain excluded.
- Code SHA `312267cccb405014a12d9664920422ee8286ec30`; test SHA `022892dfd42eaa57e8ecb7eaec02865ece3ba000`.
- Previous player-list/boss-bar code CI [47472835425](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47472835425) passed at `495f100...`. CI [47479363491](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47479363491) started at code SHA `312267...`; it does not yet establish the later test commit's status.
- Runtime appearance remains unverified. No JAR, release, merge or backport.
- Next: check CI for exact head `022892...`; then continue the source-confirmed vanilla menu/HUD coverage audit, preserving semantic gameplay indicators.

---

## Beta 2.0 latest checkpoint — Dev.22 (2026-12-04)

**Status: Dev.22 source audit and Java 25 automated checks passed. Planned source work is complete; Minecraft runtime acceptance remains pending.**

- Active branch: beta-1.6.9 (legacy branch name); target Fabric 26.3 / Java 25. Product target remains Beta 2.0.
- Dev.22 test-first commit: 1b6fdf4247abfe7c122ee8e329d367d92f57e932; expected red CI [47329760174](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47329760174) confirmed the existing 96px artwork limit.
- Dev.22 implementation commit: 017d02b00e62de6d74c2699d3c777f1c130be6d0; source-review refinements: 1ddb9557a0f374e69f202a8675d1aa7f66a3150a and final compact-glyph bounds commit 9169f4023b2cc3d98ef06bd2d43b786165d1b3e6.
- Final exact Java 25 check-only CI [47331425908](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47331425908) PASSED at final code SHA 9169f4023b2cc3d98ef06bd2d43b786165d1b3e6. compileClientJava, compileTestJava, Gradle check and all automated checks passed; CoreSelfTest: 2691 assertions, ArtworkSelfTest: 36 assertions. JAR build, runtime distribution, artifact upload and redistribution-evidence steps were skipped.
- Dev.22 documentation content commit: c1412d422dbf0152dbc8de4e967b57e52c25adb3; exact docs-head Java 25 check-only CI [47331871796](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47331871796) PASSED.
- Artwork textures now use 256×256 pixels and progressive bicubic downsampling; the cover-cache format was versioned and decoded/GPU/disk cache capacities were reduced to keep the larger images bounded.
- Music-note and double-note masks are cached, coverage-antialiased geometry shared across SearchScreen, MiniPlayerHud, LyricsBoxHud and HudCover fallbacks. SearchScreen uses the same font-independent glyphs for rows, artwork placeholders, navigation shortcuts and volume; snapshot commands are recorded only during active transitions.
- Final source review checked input ownership, draw/hitbox preservation, texture lifecycle, bounded caches and steady-state rendering allocations. No new settings IDs, dependencies, playback state or preference changes. No JAR or Minecraft runtime test.
- Remaining runtime acceptance: inspect fallback glyph centering/weight at GUI scales 1–4 and custom fonts/themes; inspect 256px covers in large player views at standard/high-DPI scales; test slow/missing artwork, rapid track changes, screen/resource reloads, cache churn and texture release. Existing YouTube Music, lyrics, Album Sync, shader/resource-pack, performance and 60+ minute checks remain pending.
- Next: wait for explicit owner authorization before creating the consolidated test JAR, then use the runtime checklist. No release, merge or backport is authorized.

# Shatsu Music — Beta 2.0 UI/UX overhaul
Status: approved direction from owner; Beta 2.0 implementation is in progress on `beta-1.6.9`. This document contains the original static audit, grouped plan and subsequent implementation checkpoints; it is not a release or acceptance statement. No public release, merge or backport is authorized.
Target: Fabric 26.3 / Java 25; active branch beta-1.6.9 and draft PR #1. Keep submitted Beta 1.9 immutable.
Historical pre-implementation audit baseline: dd49c27dcf868e6892b9839e9f374c35c649be24. Original 1.9 source/runtime and submission evidence below describe the planning snapshot, not the current Dev.6 source. At that snapshot the last listed primary CI was 46519306792 at ba20a3048a80701d1bc142e0c626677d8dcf812d; later Beta 2.0 implementation checkpoints are recorded below. Owner reported 1.9 worked; no in-game validation or visual capture is inferred from that report. CurseForge file 9939005 was submitted and held for manual release; do not submit again.
Secondary 1.21.11: latest run 46578265421 passed at d0c4521eabb028a55cfad3ec6a202b4b5950a126. Runtime not inferred. Freeze secondary feature work until primary stable.

## Requirements and design direction
Premium compact native music app, not a settings-heavy game menu. Shatsu's own visual identity; Kangetsu Lyrics remains primary inspiration for motion, lyrics and polish. Prior Epsilon/PELUNE references are inspiration only. The actual reference JAR/recordings were not re-opened for this audit; no claim of visual comparison or copied assets/code. Obtain the real reference when a specific detail needs it. No new external design/runtime dependency. Default to restrained neutral surfaces, a single accent, hierarchy through spacing and type, compact track rows, meaningful cover art, no oversized cards or automatic decorative overload. Existing gradients, particles, themes, custom fonts, HUD colors and presets remain opt-in/preserved; do not reset user preferences. No changes to provider selection, audio processing, lyrics providers, filter, account permissions or public distribution in 2.0 unless needed to fix a demonstrated regression with scoped review.

## Source audit / coverage
Paths abbreviated: client UI = src/client/java/io/github/katsuraz/shatsu/ui/; core = src/main/java/io/github/katsuraz/shatsu/core/; lyrics = src/main/java/io/github/katsuraz/shatsu/lyrics/. All named screen and HUD classes below were inspected from the audit snapshot; static source audit, not an in-game usability test. Line numbers refer to that snapshot.
| Surface | Existing evidence | 2.0 action |
| --- | --- | --- |
| SearchScreen (Home/For You, search, artists/albums/playlist browse, account, favorites/history/library, tools/stats, playing, queue, lyrics, versions, audio, appearance/settings, quick search, popup/dialog) | 1718 lines/~230 KB, 272 literal ARGB occurrences (not all defects), 10 ScrollList instances, flags at 259–261/300/343, settings arrays at 232–238, route resets at 715, render/interaction split at 482/1666, style draw/click at 1320/1355; direct onClose at 1715 | One shell and route model, extract grouped page presenters and one registry of actions/settings. Preserve all screens/functions and stable IDs. |
| AuxiliaryScreen | Lines 15–32: centered logical canvas, reserve 46 units for persistent player, parent instanceof SearchScreen for theme, playback, mouse conversion; no independent app shell | Evolve this into shared shell context; don't create another parallel base class. |
| BrowserWindow | Own viewport/CEF texture extraction, chrome button at 142, focus/release at 94, coordinate transform and wheel at 143–169 | Unify native browser chrome only; keep CEF pixel mapping, focus/held key release and actual page rendering separate. |
| AmbientScreen | Auxiliary fullscreen, dedicated lyric sizing/artwork and transport at 17–42; distinct button style at 20 | Intentional immersive fullscreen mode; reuse common controls/typography/transition policy. |
| LocalMusicScreen | Auxiliary; disables persistent footer at 32 because it has own transport; separate folder, naming, playlists, audio options; init refresh at 18 | Keep offline workflow, reuse normal dock and capability actions; one queue, no duplicate transport. Preserve draft/focus/async lifecycle. |
| BookmarkScreen | Own row rendering and click geometry at 19/34; scrolling at 35 | Shared list rows, status, replay/delete actions and search if needed for navigation, not 2.3 timeline work. |
| ContextPlaylistScreen | Own row projection and selected playlist navigation at 19/31–33 | Shared list/chooser; return preserves scroll; retain context priority and idle-only behavior. |
| LyricEditScreen | Custom button at 19, input draft restore at 17, unsaved confirmation at 29 | Shared form, modal and list; preserve capture/edit/save/discard, song identity, no automatic translation yet. |
| ThemeLibraryScreen | Shared canvas/buttons, separate naming grid/confirmation at 18–39 | Shared grid/form/modal; preserve 12 slots, 54 curated themes, palettes, undo and import/export. |
| UpdateScreen | Shared canvas/buttons, distinct text, changelog and retry; lines 17–33 | Shared state panels and navigation; unavailable update feed remains explicit, no new feed publication. |
| LyricsBoxEditor | Native GUI-coordinate full-screen placement, overlap selection, actual HUD preview, snap/drag/resize lines 32–111 | Keep intentional placement exception; consistent toolbar, selection, guides, keyboard accessibility, return to same settings. |
| LyricsBoxHud | Registration guard at 17, local rounded helper at 26, actual preview render at 27–28, missing-lyric fallbacks at 44 | Share surface/text/spacing tokens without replacing timing; retain F1 preference, background-only transparency and Music/Vinyl/CD/Status options. |
| MiniPlayerHud | Live and sample render share geometry; 3 layouts and independent opacity | Keep independent layout/width/position, share typography, artwork fallback and status. No new clickable gameplay HUD requirement. |
| SongToast | Actual confirmed track notification, HUD font/marquee and collision checks | Common compact state/status and spacing; preserve opt-in and collision avoidance. |
| LyricsHud / SkyLyrics | Present source but ShatsuClient registers only mini, song toast and detached lyrics box (52,54,59); legacy/world renderers not active | Audit call sites and saved keys; keep disabled. No speculative shader work or removal of public/mixin/config surfaces. |

### Existing foundations to reuse
- MenuViewport and PlayerLayout: logical scale, rects, columns, controls, dock geometry. Extend one layout model; no second coordinate engine.
- MenuChrome and TransportGeometry: native click sound, rounded primitives, centered optical glyphs. Add semantic button/row/slider/switch/choice/textfield/empty/error/loading components; draw and hit-test the same bounds; one click dispatch.
- MenuTypography, MarqueeText, MarqueeMotion, LyricsFit, KaraokeText: shared measured text, fit and overflow. SearchScreen still has its own text/overflow/capture path (56–76). Reconcile as one behavior while preserving transition recording and karaoke clipping.
- ScrollList, MenuMotion, SettingsMotion, QuickOpenMotion, ScreenMotion, VisualBudget: fractional scroll, easing, bounded animation caches and adaptive quality. Unify timing/policy, retain specialized motion where needed. SearchScreen snapshots up to 1800 draw commands; do not add another capture engine.
- SettingsStudio, MenuLook, HudAppearance, LyricDisplay, SettingsStore, DesignProfiles: use existing appearance/layout and persistence; do not replace schema or renumber saved preset/setting IDs. Settings registry should own stable ID, label/help, category, search keywords, visibility/capability, control type, read/write/validation, undo and default. Move existing behavior incrementally; no duplicate preference store.
- TrackNavigation, ProviderSession, PlaybackCoordinator, PlaylistSequence, QueueProjection: keep confirmed snapshot/generation/revision/pending guards and shared actions. Shared view-model only, never new music session/queue for a page.
- ArtworkTextures/HudCover/LoadingChrome/LyricWaiting/DiscArt/SpectrumView: retain bounded cache and actual source states, no fabricated art/samples. Avoid new per-page downloads or worker pools.

## Architecture decision
Prefer incremental extraction over either reskin-only (would retain duplicated routing and controls) or full rewrite (high regression and migration risk). Keep existing entry screen as compatibility facade during migration and turn auxiliary pages into components or shared shell pages where practical. One client-thread navigation/controller state owns route, subroute, back stack, selection/scroll restoration, active overlay and focus; immutable render view derived from provider/settings snapshots. Existing async workers own network/decode/file I/O; callbacks validated by generation and disposed state; no blocking I/O in extraction or rendering. One layout pass produces visible rectangles and clipping boundaries, passed to both painting and input dispatch; use existing transforms and preserve native HUD/CEF coordinate exceptions. Components accept semantic theme roles and capabilities rather than hardcoded colors or independent playback objects.
Proposed navigation (design decision, validate against actual minimum viewport):
Home | Search | Library | Now Playing. Search available from header; Queue as direct drawer/route, Lyrics from Now Playing and dock; Settings gear accessible throughout. Library contains playlists, favorites, history/stats, offline music, context playlists. Account/browser via account entry. Advanced settings reveal only relevant controls; About/Updates in Advanced. Quick F6 stays compact and expands into same shell; F8 full player, Escape modal -> page back -> close, not a second state engine. Wide uses compact sidebar and optional context pane; narrow collapses to a slim tab bar and single column. Fullscreen Ambient and placement stay explicit exceptions. One transport dock where room permits, compact variant at narrow size, no two simultaneous footers; native browser content may intentionally retain separate chrome with safe return. Do not force a dock over a modal or native HUD placement.

### Proposed design tokens
Start from MenuLook/HudAppearance: background, surface, raised/selected surface, border, primary/secondary/muted text, accent, error, disabled; semantic alpha roles respect independent HUD transparency. Baseline logical spacing 4/8/12/16, compact track rows 36–50 where readable, controls sized by actual text and viewport; proposal not hardcoded universal dimensions. Use contrast-safe text (~4.5:1 normal labels where feasible), short static labels, marquee for overflow and readable reduced-motion truncation/tooltip. Use geometric icons from MenuChrome with label/accessibility hints, no icon font dependency. One header, consistent Back and close, one primary action per empty/error state. No mandatory decorative gradients; retain existing effect options. Test at multiple GUI scales before adopting exact values.

## Grouped implementation sequence (one Beta 2.0 milestone; internal batches, not artificial version splits)
A. Foundation + navigation (high complexity, first).
- Read fresh target/CI. Record baseline screenshot/behavior checklist and measurements only if game evidence available. Inventory route and setting call sites including rare dialogs. Add pure route/layout tests before edits (mutually exclusive route, back stack, nested overlays, focus/input transform, resize). Introduce route state and shell facade inside current SearchScreen/AuxiliaryScreen architecture, adapt page entry/back actions and preserve F6/F8; no provider reconnect on navigation. Extract common layout/token/interaction primitives by extending MenuViewport, PlayerLayout, MenuChrome, MenuLook, MarqueeText. Use a single dock presenter based on existing TrackNavigation and snapshots; shared geometry and disabled/pending state. Keep existing page rendering for unmigrated pages. Regressions for pointer transform, dock collision, click sound once, keyboard focus/resize, modal priority and route restoration. Compile/build gate before B.
B. Main music experience + motion (high complexity).
- Migrate Home/Search and catalog, Library/playlist/favorites/history/tools, queue, Now Playing/Lyrics and quick view to composable page presenters with consistent row/section styles, title hierarchy, fewer nested actions, inline context menu and optional queue panel. Maintain drag/reorder validation, provider identities and stale callbacks. Use real loading/empty/error states, retry and unavailable capability feedback.
- Adopt shared dock across music views and auxiliary screens; retain ambient full transport and local preferences without duplicate session. Consolidate scroll/hover/selection/text rendering around existing helpers. Shared entrance/exit and panel reveal: candidate 140–220ms hover/selection, 200–300ms page/panel; adapt existing timings after game review, immediate reduced-motion fallback. Defer setScreen until safe exit completion without blocking gameplay; release held input and cancel drags; keep input bounds synced during transforms; no hidden clicks. Keep animation budget and avoid full-screen replay at reduced quality. Validate no pointer jump, no duplicate input, no stale artwork and no per-frame unbounded allocation. Build gate.
C. Settings + every remaining surface (high complexity).
- Replace repeated magic-ID rendering/event switches incrementally with a stable descriptor registry; keep persisted values, profile and undo semantics. One Settings entry: Looks (themes/fonts/menu), Lyrics & HUD (simple display/size/colors, placement, advanced effects/sync), Playback, Audio (existing only), Advanced (diagnostics/update/privacy/filter). Basic defaults, searchable Advanced controls, reveal in place; common sliders/switches/dropdowns/color picker/confirmation and consistent state previews. No Beta 2.1 audio DSP or Beta 2.2 translation changes yet.
- Migrate LocalMusicScreen, ThemeLibraryScreen, LyricEditScreen, BookmarkScreen, ContextPlaylistScreen and UpdateScreen to shared components; preserve text drafts, bounded asynchronous tasks, file-path validation, confirmation and scroll. Browser chrome, Ambient and HUD editor polish: native CEF focus and transforms preserved, full-screen lyrics and native HUD placement remain deliberate exceptions. LyricsBoxHud, MiniPlayerHud, SongToast consume shared style tokens while retaining independent HUD options, no duplicate timing/animation. Ensure every prior setting/action can still be reached, verify no unrelated settings changes on theme apply. Build gate.
D. Quality, regression and acceptance (medium/high complexity).
- Source cross-reference audit for duplicate helpers, call sites and unused code; remove only proven duplicates after migrations, never delete reflective/mixin/public/config references casually. Inspect render allocations, texture/thread lifecycle, bounded draw commands, frame timings and cache limits. Reuse row projections and invalidate on source changes, not each frame; no unnecessary new dependency or shader path. Compare baseline and candidate on same device/scene/GUI scale/renderer; record frame time and heap/texture counts if measurable, not invented FPS improvements.
- All surface inventory plus complete existing runtime checklist. Verify keyboard/mouse/scroll, resize, small & wide viewports, reduced motion, long multilingual titles, Unicode, live lyric synchronization and unavailability, 0/100 background transparency, palettes and profile roundtrips, playback while navigating, browser editing/sign-in/reload, cave/underwater effects, offline codecs and transitions, 60+ min session and restart. Fix actual regressions before declaring Beta 2.0 stable. Set version once for agreed test candidate, update PR title and exact checkpoint; no public publishing without approval.

## Test and verification gates
Use current Gradle workflow (Java 25, Gradle 9.8.2; no wrapper assumed). Red -> green -> refactor for pure route/layout/actions/setting/motion tests where feasible; no fabricated failing/passing runs. Extend CoreSelfTest, MenuMotionSelfTest, ScrollSelfTest, SettingsSelfTest, DisplaySelfTest, PlaylistSequenceSelfTest, QueueSelfTest, ArtworkSelfTest and relevant provider/lyrics tests. Keep JS filter test, generated MP3/FLAC/OGG fixtures, localAudioSelfTest and distribution check unchanged. Add targeted cases for missing/null/empty states, invalid/edge dimensions, clamped scroll, modal input, held key/focus, long/RTL/CJK strings, stale generation, disabled/pending controls, large queues, profile migration, reduced-motion and resource cleanup. Full CI per coherent batch: exact commit, actual job logs, artifact version and structure; runtime separately. No numeric coverage claim without instrumentation. Stop feature work on failing primary CI and apply minimal build-error-resolver fix. Backports only after primary user acceptance; dependencies/mappings documented per target.

## ECC application and handoff
Read AGENTS, SESSION_STATE, PROJECT_STATE, docs/ecc/README, actual relevant role definitions, and affected source before each batch. For this planning turn planner and architect perspectives used (requirements, dependency-ordered batches, alternatives/tradeoffs), code-reviewer and refactor-cleaner perspectives used for static evidence and duplicate candidates, TDD guide used to define test-first gates; no independent agents ran and no Java diff or actual new test execution. Security/Java review and docs lookup are required on relevant future implementation: inspect version-pinned actual dependency sources and signatures before new APIs, use only authorized tools. No Spring/TypeScript or generic web commands. Browser/file/config boundaries retain bounded data, safe origins/paths, credential isolation and explicit user action. Review actual diff sequentially for Java/Fabric thread/lifecycle/mixins, correctness, geometry, performance and security as applicable. Document confidence, file/line, concrete failure modes; static opportunities are not proven runtime bugs. Build resolver is for failing target only; previous 1.21.11 fix verified via its own CI, no cross-port work in this plan. Before commit and after verified CI update SESSION_STATE and PROJECT_STATE. Keep user response concise.

## Beta 2.1–2.5 backlog (do not implement in 2.0)
2.1 Audio Studio: extend AcousticProfile, LocalEqualizer (current three-band preset and normalize at decode), LocalOutput/LocalEnvironment and measured PcmSpectrum; design per-provider capability model and parametric live processing on authorized routes, stable filter smoothing/headroom/stereo and measured spectrum. Research actual supported browser capture/SPR signatures before touching existing graph; unsupported route displays disabled controls, not fake processing. Preset persistence, bounds, migration and audio regression tests.
2.2 Intelligent Karaoke: build on LyricsService, LrcLyrics, LyricVariants, per-song overrides/editor and existing word timing. Research supported translation and transliteration APIs/libraries, rights/privacy and offline vs network; align only trustworthy original timestamps. Automatic romanization/translation not yet implemented. Singer attribution only from reliable source data; original fallback and no fabricated text/timing.
2.3 Music Timeline: extend ListeningStats.Data (lifetime totals, artist/day/provider totals, bounded 90-day stats, local/online resume); add bounded event history with actual listened duration, occurrence identity, album metadata where reliable, filters and actions; migrate without inventing historical events/album IDs. Local storage, opt-out/delete/export and bounded retention.
2.4 Music Together: architecture/security/docs first; opt-in rooms with authorized server/relay design, host authority and versioned state, bounded request/vote/queue and clock drift handling, explicit permissions/recovery. Each participant uses their own supported source; no audio relay, credentials or local paths, no new network service without approval. Private/local tracks unavailable to peers unless independently resolvable. Threat model/rate limits and integration tests.
2.5 Final polish: comprehensive consistency/performance audit, proven duplicate/dependency cleanup, expand optional presets only after stability, compatibility matrix, CI/runtime and release permission.
Success for 2.0: one coherent native design system, discoverable features and back navigation, persistent transport where appropriate, shared settings without losing any approved preferences/features, responsive draw/hit parity, smooth/reduced-motion behavior, bounded resources, exact CI passed and explicit user in-game acceptance. No feature removal to force parity; no later milestone features until 2.0 gate.

## Revised scope — video-inspired music experience and Album Sync (2026-12-01)

Owner supplied a 198.1-second showcase video and explicitly requested recommendations and optional Minecraft UI styling that follows the current album. Reviewed the supplied video directly using sampled frames across the full duration, not an external download or a reconstruction of its source code. The reference is inspiration only: do not copy its assets, implementation, branding, layout pixel-for-pixel or infer features not visibly demonstrated. Kangetsu Lyrics remains the primary visual and lyric-motion reference.

### What to integrate from the reference
- ~00:21: music player with artwork, progress, transport and lyrics/search/queue tabs. Extend existing Now Playing and persistent dock into a compact split-view, with artwork/control pane and selectable content pane on wide windows; collapse to a single pane and bottom dock on narrow windows. Show real track status and measured progress.
- ~00:45–01:21: consistent small navigation chips, rounded translucent panels, theme preview, opacity and corner radius controls, widget toggles. Use original Shatsu semantic tokens and compact surfaces; optional matte/solid/glass styles, legible contrast, independent opacity, restrained borders. Avoid repeating the reference's two separate settings systems and crowded navigation.
- ~01:27–01:57: a small persistent side player while browsing settings, category bar with simple toggles/sliders and performance page. Reuse the single existing player model, controls and view. Wide side player is an adaptive alternative to the bottom dock, not a second simultaneous player. Provide one consistent settings navigation, searchable advanced sections, immediate previews, clear descriptions and explicit unavailable states.
- ~02:03–02:09: focused active lyric/word treatment shown over the game. Improve existing 2D lyrics HUD with optional centered/floating-screen placement, readable current/adjacent lines and smooth word emphasis using only available trustworthy timestamps. The video does not establish a safe rendering implementation. Do not re-enable the disabled SkyLyrics/world renderer or claim 3D/shader compatibility; any true world-space mode is a separate research/validation task after stable 2D rendering. No invented timings or translation; automatic variants stay Beta 2.2.
- ~02:39–02:45: queue and lyrics visible together, compact rows, immediate playback actions. Provide expandable queue panel with actual shared queue, drag/reorder and pending/disabled states; preserve existing local/online capabilities and avoid duplicated controls.
- The video visibly includes livestream/chat dashboard, timer, tasks, waypoints, unrelated client apps and a paid-mod promotional ending. Do not integrate those. No Spotify/SoundCloud addition, TikTok integration, streaming monetization, custom character, emotes or world/client utility features. Music Together remains 2.4.

### New feature: Album Sync — optional Minecraft-wide interface theming
User explicitly extends 2.0 UI scope beyond Shatsu. Implement client-side visual adapters, not a replacement Minecraft GUI or a mandatory global resource pack. New Settings > Looks > Minecraft UI / Album Sync page, simple master toggle OFF by default (including migrated preferences), source choice Album Colors / Follow Shatsu Theme / Custom / Vanilla, per-surface switches, intensity and panel opacity, transition speed, optional glass/solid presentation and reduced-motion/low-end mode. Provide live representative previews, reset-to-vanilla, restore user choices on restart, and quick disable. Manual Shatsu theme and HUD color settings remain independent. Album Sync can follow the current album even when Shatsu menu/HUD album theming is disabled.

Proposed surface rollout (validate exact 26.3 targets before coding):
1. Low-risk: pause menu, vanilla options/settings, ordinary buttons/sliders/toggles, tabs, tooltips, background panels and selection highlights. Preserve text layout, vanilla widgets, focus, input and hitboxes.
2. Inventory and standard container screens (player/creative inventory, chest, crafting, furnace, anvil, enchanting, villager, etc.), tint only permitted decorative frame/background surfaces and hover/selected slot outlines. Preserve item icon pixels, stack counts, durability bars, slot indices/coordinates, drag/drop, recipe book, tooltips and container logic. Never touch server inventory state.
3. Gameplay HUD: hotbar background/selected slot frame, optional XP bar surround, status bar frame, chat panel, scoreboard/bossbar backgrounds, title/menu accents and player-list decorative backgrounds where supported. Keep health/hunger/armor/air/XP progress, potion state, warning/team/item rarity and other gameplay-semantic colors readable and distinguishable. No recolor of items, blocks, mobs, world, shaders, lighting or camera. No forced UI geometry changes.
4. Optional conservative compatibility for Mod Menu and other mod screens only after target-specific testing; vanilla/allowlisted default, skip unknown custom renderers. Per-surface disable and safe fallback for conflicting resource packs, Sodium/Iris/shaders, inventory/HUD customization, REI/EMI/JEI or other mods if applicable; do not claim compatibility until tested.

### Architecture and constraints
Existing evidence at ec19bc2a68a3516da5384d1ea8197439ae56e28a: MenuLook.update currently runs from SearchScreen and HUD rendering, HudCover owns independent texture lifecycle, ArtworkTextures uses bounded per-screen workers, static HOT prepared cover cache and disk cache with existing URL allowlist; AlbumPalette.extract already extracts cover colors; HudAppearance has independent Follow Menu/Album Colors/Custom Colors modes; MenuStyle derives contrast-safe theme colors. ShatsuClient already owns END_CLIENT_TICK and playback snapshot. Reuse these rather than new downloads, providers, framebuffers or per-screen palette engines.

- Introduce client-lifetime palette coordinator/read-only theme snapshot driven by confirmed playback track identity/generation and accepted artwork from existing bounded artwork/cache pipeline, not only open Shatsu screens or enabled music HUD. Extract palette once per distinct artwork; reject stale async results for prior tracks; handle local media/no cover without claiming artwork exists. Preserve previous valid palette briefly during loading only, then stable configured fallback (not indefinitely stale album). Pause retains track palette; disconnected/stopped/no-track policy configurable fallback or vanilla; return to original vanilla immediately on disable. No re-download per GUI or frame.
- One client-thread update owns palette transition; cache semantic colors by snapshot revision and intensity. All adapters consume the same immutable palette; retain custom theme storage and existing HUD options, do not overwrite stored colors. Smooth limited-duration interpolation on track change, snap in reduced motion. Read-only render path, no network/file/decode/GPU allocation in individual vanilla draw hooks. Do not apply permanent global shader tint or modify vanilla texture files. No per-frame full-screen blur default; optional blur only if bounded and supported, lightweight solid fallback.
- Docs Lookup gate: inspect actual Minecraft 26.3 client rendering source/mappings and Fabric screen/HUD APIs in the target build before selecting events/mixins. Prefer supported scoped hooks; if necessary use small client-only guarded mixins with precise target signatures, texture/GUI-sprite identity checks and no broad global redirect or always-on render override. Preserve draw order, alpha, transform/scissor/render-state restoration, resource reload and shutdown. Strictly separate style-only adapter from gameplay behavior; disable leaves original rendering unchanged. Avoid speculative mixin code before this research.
- Contrast-safe foreground/background pairs via existing LyricsFit/MenuStyle; honor accessibility/reduced motion, GUI scale, high-contrast packs and semantic warnings. Keep separate per-surface controls simple by default; advanced only when requested. SettingsStore migration defaults off; profile import/export validation and ranges, no hidden filesystem changes. User's preferred album sync intensity and opacity preserved; no changing resource pack selection.
- Tests first: palette selection, track change/generation and late completion rejection, missing art/local media, paused/idle/disconnect fallback, no repeated extraction, rapid skips, transition end, reduced motion, bounds/contrast for light/dark/saturated/monochrome art, preference defaults/migration and per-surface mask, disabled pass-through and unknown screen exclusion. Runtime: test main/pause/settings, each supported container, creative and recipe book, HUD slots and bars, chat/tooltips, resource reload/world join/leave, GUI scale, keyboard/focus/controller and drag/drop unchanged, F1 and shader/resource pack combinations, modded UI conflict fallback, low-end frame time/memory and no extra texture/worker leaks. Compare same device/scene with feature off/on. No measured performance/compatibility claim without evidence.

### Revised grouped execution order
A — Foundation: implemented in internal dev.1; exact CI for commit ec19bc2a68a3516da5384d1ea8197439ae56e28a (runtime identical to db2a107ccd9943634f1380099dc0b8561a269a11) run 46584452777 completed successfully, artifact 15456178184, runtime unverified. Existing build trigger now directly includes active branch. Preserve submitted 1.9.
B — Music interface + motion: complete the reference-inspired split view, adaptive persistent dock/side player, shared queue/lyrics, compact feed and navigation, shared row/actions, loading/error states and animation quality; improve existing 2D HUD focus/lyric transitions without changing source timing. Introduce shared album palette lifecycle where needed, tests before changes. No duplicate player.
C — Settings and Minecraft Album Sync: complete shared settings and all auxiliary surfaces; integrate new opt-in Minecraft UI theme controls and preview; implement safe vanilla adapters in rollout order, verify each group against actual 26.3 APIs. Separate coherent CI checkpoints if mixin/render risk warrants, not separate public releases. Keep all previous user options, HUD editor, browser and offline behavior.
D — Polish/acceptance: complete original test matrix plus Album Sync on/off, accessibility, all supported vanilla UI surfaces, mod conflict fallback, low-end comparison, shader/resource reload, texture lifecycle and UI regression checks. Resolve bugs before acceptance; unsupported custom screens stay vanilla, documented. No 2.0 backport or publish until stable and authorized.
2.1–2.5 milestones unchanged; user specifically authorized the new visual scope for 2.0, not unrelated client features. This amendment is documentation only; no runtime changes or new build claimed. ECC planner/architect/TDD definitions reviewed as sequential planning perspectives: prefer scoped style adapters over global render override or generated resource pack (less conflict and no persistent texture mutations); actual Docs Lookup, Java/code/security review required at implementation. No independent agents run.

## Owner-requested test packaging gate

Owner instruction (2026-12-01): defer all intermediate mod JAR packaging, artifact uploads and requests for manual Minecraft testing during the current planned development work. Continue grouped implementation and automated Java 25 compile/check, existing self-tests, codec and JS tests on exact commits. On the active development branch CI defaults to checks only (compileClientJava/check, excluding jar and sourcesJar); full packaging, runtime distribution validation and dependency redistribution audit are opt-in via the manual Build Shatsu workflow with package_jar=true, only after the agreed planned scope is complete and owner requests the consolidated test JAR. Existing artifacts and submitted 1.9 stay unchanged. No public release/backport without existing authorization. Do not treat compile/check as packaging or runtime validation.


## Amendment — gameplay-integrated floating player and music overlay (2026-12-01)
Owner requested integration of additional gameplay-first features inspired by the supplied showcase into the Beta 2.0 plan. This is an approved planning addition, not a claim of implementation.

- **Persistent gameplay mini-player:** an optional compact HUD widget displaying actual confirmed artwork, title/artist, playback state and progress. Controls are capability- and state-gated; avoid fabricated status. Toggle visibility, position, scale/width and opacity; preserve safe HUD placement, F1 behavior, collision checks and independent preference persistence. Default behavior and existing HUD remain unchanged until enabled.
- **Expandable floating music panel:** expand/collapse from the mini-player to a compact native Shatsu overlay for playback, search/browse and Now Playing. Avoid opening the full screen when a compact action suffices. Keep a deliberate full-screen escape route and keyboard/mouse focus handling.
- **Queue-in-overlay:** show the real shared queue, selected/current entry, and supported play-next/reorder/remove actions with stale-state and pending-action validation. Reuse PlaybackCoordinator/TrackNavigation/QueueProjection; never create a separate queue/session or duplicate dock.
- **Gameplay-first context:** compact while exploring/building, configurable controls and surfaces, no blocking modal by default, safe margins/collision avoidance, and no hidden gameplay input interception. Pause/disable restores original HUD drawing and behavior. Unknown/modded screens use fallback or remain vanilla.
- **Shared design and album styling:** floating widget and overlay consume the same MenuChrome, MenuLook, typography, palette lifecycle and optional Album Sync settings as the main interface; no second settings system. Keep album-derived styling opt-in and independent of Minecraft-wide Album Sync.
- **Motion and accessibility:** restrained expand/collapse and panel transitions, stable input hitboxes during animation, immediate reduced-motion/low-end fallback, readable scaling/contrast, and drag cancellation/focus-release safety.

### Placement in the existing grouped plan
Batch B should design shared overlay/panel components and queue view/action state while migrating music views, avoiding a separate player model. Batch C should integrate HUD editor/settings, persistence/migration, collision/placement and per-surface controls. Batch D acceptance adds gameplay overlay enabled/disabled, HUD placement/scaling/opacity, F1, GUI-scale/resizing, reduced-motion, input focus, queue mutation and rapid-track-change checks, with resource/thread lifecycle and low-end comparisons. The widget is optional and off by default. No new provider, networking, music streaming service, world renderer, shader or unrelated utility feature. No implementation, CI or runtime test claimed in this amendment.


## Implementation checkpoint — Dev.5 slice (2026-12-01)
The first gameplay overlay slice is now implemented on `beta-1.6.9`: the existing F6 compact panel has a Now Playing view with real confirmed artwork/metadata/status, shared transport actions, seek and Queue/Lyrics navigation. It reuses the existing playback session and queue. `PlayerLayout.QuickPlayer` owns shared responsive draw/hit geometry and has automated viewport-bound tests. Shared semantic panel/row styling has also been migrated to Bookmark, Context Playlists, Theme Library, Lyric Editor, Updates and Local Music auxiliary screens, with existing behavior preserved. Exact Java 25 check-only CI passed on `06deeeed2eb9421c01e9cd40751dae1cddcd00df` (run [46640878028](https://github.com/Katsuraz/Shatsu-Music/actions/runs/46640878028)); the JAR, distribution, uploads and artifact steps were skipped as requested. No runtime or in-game test has been performed. This does **not** complete the full gameplay HUD player requirement: clickable/expandable HUD integration, full queue overlay polish, remaining UI/HUD coverage, Album Sync runtime validation and the full Beta 2.0 acceptance gate remain open.


## 2026-12-01 — Dev.5 F7 entry follow-up
Added the direct F7 (SDL scancode 64) **Open Shatsu Now Playing Overlay** binding, with an English control label. It opens the compact Now Playing panel from gameplay or switches an already-open Shatsu screen to that panel; the binding is included in the existing text-entry shortcut suppression list. Added geometry/input assertions proving previous, play/pause, next, shuffle and repeat control rectangles map to their corresponding TrackNavigation actions.
Exact latest code commit `e94addb72d1318b36a6fc1a1d22a0538c4715ae5`; Java 25 no-JAR compile/check workflow [46641426934](https://github.com/Katsuraz/Shatsu-Music/actions/runs/46641426934) PASSED. JAR build, distribution validation, artifact upload and redistribution evidence steps were skipped. No runtime/in-game verification. The F7 entry is a keyboard path to the overlay, not yet a clickable HUD widget; passive mini-player interaction and full overlay/HUD acceptance remain outstanding.


## Implementation checkpoint — Dev.6 interactive gameplay mini-player (2026-12-01)

The existing gameplay mini-player now has an optional mouse-interaction mode. `MiniPlayerLayout` supplies shared responsive render/hit bounds for narrow, medium and wide layouts. A new unbound Controls key activates mouse mode only when a live track/world is present and the optional 26.3 `MouseHandler` hook has initialized. While active, left-click on the panel body opens the existing F6 Now Playing overlay; previous, play/pause and next invoke existing `TrackNavigation` actions. Other clicks and wheel input are contained to avoid accidental block/entity interaction or hotbar changes. Clicking outside returns to normal gameplay input. The overlay reuses the existing playback session and queue.

The lyric-editor sample preview remains a preview-only `MiniPlayerHud` instance and cannot replace the live HUD's static input owner. Test-first geometry assertions cover responsive control allocation, containment, non-overlap, hit routing, body activation and narrow/invalid bounds.

Exact latest source commit: `30eecd4fab9a23660f4c974bb431153533e2201c`. Java 25 check-only CI [46650382966](https://github.com/Katsuraz/Shatsu-Music/actions/runs/46650382966) passed; `MiniPlayerLayoutSelfTest` reports 18 checks passed. The final guard also prevents activating mouse mode below the mini-player's 170 GUI-pixel render threshold. Packaging and artifact steps were skipped. No in-game/runtime validation has been performed.

**Still open:** the floating HUD is not yet the complete queue/expanded overlay described in the roadmap. Full queue-in-overlay actions and polish, transition/focus polish, all planned HUD/settings surfaces, Album Sync acceptance and the full Beta 2.0 gate remain unfinished. This checkpoint must not be treated as feature or release acceptance.


## Amendment — crisp, high-resolution Shatsu menus and icons (2026-12-02)

Owner-requested visual quality improvement: reduce the intentionally pixelated/rough appearance of Shatsu's own interface so the menus and icons look crisp and polished at every GUI scale.

- Audit **all Shatsu-owned menus, screens, submenus, dialogs, settings rows, navigation controls, buttons, icons, mini-player and lyrics/HUD controls** for low-resolution assets, hard pixel edges, blurred/stretching, inconsistent stroke weights and scaling artifacts.
- Replace or redraw low-resolution Shatsu icon assets with high-resolution/vector-like assets or smooth custom rendering. Do not upscale small raster icons as a substitute; use resolution-appropriate sources, careful atlas sizing and filtering.
- Improve anti-aliasing and clean geometry on Shatsu-owned panels, borders, rounded corners, separators, hover/selection states and icon silhouettes. Keep text sharp, legible and consistent with adaptive typography; avoid blur being used to mask jagged edges.
- Make the interface resolution-independent: icons and controls should retain crisp detail at small, normal and large GUI scales and on different viewport sizes. Test resource reloads, texture lifecycle and scaling; avoid per-frame allocations and unnecessary shader/GPU cost.
- Apply one consistent crisp asset/rendering approach across the Shatsu UI rather than fixing isolated screens. Preserve the current style, user fonts/themes and customization options; this is a polish/quality pass, not a redesign of the logo or a global Minecraft pixel-art replacement.
- Acceptance: visually review every Shatsu menu/HUD surface at multiple GUI scales and screen sizes, verify icon clarity and alignment, confirm no blurred or pixelated asset upscaling, check contrast/hover states, and ensure no regressions to navigation, controls or performance.

This is a planned work item for the remaining Beta 2.0 polish and acceptance; no rendering implementation or runtime validation is claimed in this amendment.


## Dev.7 — Now Playing queue preview scrolling (2026-12-04)
- Added fractional, animated wheel scrolling to the split Now Playing queue preview. Visible rows use the same offset for drawing and pointer hit-testing; selection revalidates the absolute queue index and entry identity against the current queue revision/generation. Scroll position resets when the provider generation, queue revision, or current entry changes.
- Commit: 49aaed7e615f9485ab02fd7960a07650e417ea4c. Java 25 check-only CI run 47187620732 pending at checkpoint. No JAR, artifact, or in-game validation.
- Remaining: finish gameplay mini-player queue/overlay interaction and polish; complete remaining settings/HUD surfaces and safe Album Sync coverage; then run the Beta 2.0 acceptance gate.


## Implementation checkpoint — Dev.8 compact overlay seek polish (2026-12-04)

The compact Now Playing overlay now supports drag-to-seek with live preview progress/time. It reuses the existing generation-bound seek lifecycle and release-time stale-track validation rather than submitting a seek on initial click. Exact code commit: `5443aef1c1f5cf06c9c9bdd8fd1910a7cd3e8a11`. Java 25 check-only CI pending. No JAR/artifact or in-game test. Dev.7 queue-preview scrolling passed exact CI on `c383e57669db91da75198d75f36f8080eec2f5da` (run [47187783714](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47187783714)).


## Dev.7/Dev.8 current implementation and handoff (2026-12-04)

- **Dev.7 queue preview scrolling — complete:** animated fractional scrolling in split Now Playing queue preview, offset-aware row hit targets, stale queue entry/revision/generation validation and scroll reset on queue/provider/current-entry changes. Final code commit `c383e57669db91da75198d75f36f8080eec2f5da`; exact Java 25 check-only CI [47187783714](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47187783714) PASSED. Earlier `49aaed7e615f9485ab02fd7960a07650e417ea4c` was superseded.
- **Dev.8 compact overlay drag-to-seek — implemented and automated verification passed:** compact Now Playing seek interaction uses the shared generation-bound preview and release guard, with live progress/time during drag. Code commit `5443aef1c1f5cf06c9c9bdd8fd1910a7cd3e8a11`; exact Java 25 check-only CI run [47189662346](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47189662346) was in progress at the checkpoint. No JAR or runtime validation.

### Dev.9 — compact queue play-next
- Added a dedicated `Next` action to provider queue rows in the compact queue view at widths of at least 300 GUI pixels. It adopts the observed queue and moves the selected unique upcoming track directly after the current entry through the existing `PlaylistSequence.move` guard. Narrow layouts retain the previous Play label and selection behavior.
- Added a `PlaylistSequenceSelfTest` regression for adopting a provider queue and moving a later entry to the next position.
- Test commit `e74356c6a4cd9e8f8ee2b2fbe85ab8f08a44bd04`; code commit `80848c1af665abf13943cc9aeee76ab3f7c0c9d4`.
- Exact Java 25 check-only CI run [47193483079](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47193483079) is in progress. No JAR/artifact or in-game test.

### Remaining work / next execution order

1. Finish the cross-surface Settings/HUD/auxiliary consistency sweep; preserve setting IDs, profiles, custom colors, drafts and existing behavior.
2. Complete the crisp/high-resolution rendering and icon audit across all Shatsu screens and HUD surfaces. Dev.17 transport geometry and Dev.19 expanded HUD geometry do not prove every icon, asset or surface is visually correct.
3. Perform a final source review for input ownership, render/hitbox agreement, resource lifecycle, bounded caches and avoidable per-frame work; run exact Java 25 check-only CI on the final source commit.
4. After all planned source work is complete, wait for explicit owner authorization before creating the consolidated test JAR. Then perform the Minecraft runtime checklist; no release, merge or backport is authorized.

Automated acceptance update (2026-12-04): Dev.17 run 47300211687 PASSED at code SHA f33e0b5f7e6f3b7b716d707074c1937cf998096a; Dev.18 corrected run 47302469780 PASSED at code SHA 5ed24535c1db29d06b87741e944404d3b3acaecc; Dev.19 run 47309889132 PASSED at code SHA 086944f82dad4066d163929481314d9ba5d8d5df. Dev.19 `MiniPlayerLayoutSelfTest` passed 36 checks. All are check-only; no JAR, runtime distribution, artifact upload or Minecraft runtime test.

Owner workflow update (2026-12-04): every development turn must leave a complete GitHub checkpoint. Commit completed code, update `SESSION_STATE.md`, `PROJECT_STATE.md` and this roadmap with exact SHAs, CI/test status, completed work, known remaining tasks, runtime limitations and the exact next task. Chat history must not be the only record.


## Dev.9 CI correction — 2026-12-04

- Initial Dev.9 check-only run [47193483079](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47193483079) FAILED only at `playlistSequenceSelfTest`, line 30. Compilation and earlier self-tests passed. The play-next test correctly moved the queue from `[a,b,c,d]` to `[a,d,b,c]`; removing index 2 then leaves `[a,d,c]`. The test incorrectly expected `[a,d,b]`. This was a stale assertion, not a production queue-removal defect.
- Corrected the expected post-removal order to `[a,d,c]`. Fix commit: `0c366ac991c56326d7c01cf277c257354caf4eca`.
- Exact Java 25 check-only CI rerun [47194080628](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47194080628) is in progress; do not claim pass until the run completes. No JAR, artifact, or in-game test.
- Next: verify run 47194080628. If green, resume compact overlay interaction/focus/resize polish; if red, inspect the first failing diagnostic and fix before feature work. Remaining Beta 2.0 work remains: compact queue audit, overlay expansion/collapse and focus/input polish, remaining settings/auxiliary/HUD consistency, safe Album Sync coverage/fallback, crisp high-resolution UI/icon pass, final automated acceptance/performance/regression gate, and owner-authorized consolidated test JAR only after all planned work. No release, merge, or backport authorized.


## Dev.9 verification and Dev.10 handoff — 2026-12-04

- Corrected Dev.9 regression expectation commit `0c366ac991c56326d7c01cf277c257354caf4eca` verified by exact Java 25 check-only CI [47194080628](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47194080628): **PASSED**. All automated checks completed; JAR build, distribution verification and artifact uploads were skipped. No Minecraft runtime/in-game validation.
- Dev.9 play-next remains in code commit `80848c1af665abf13943cc9aeee76ab3f7c0c9d4`; the original failing run [47193483079](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47193483079) was caused by the stale expected queue order in the new self-test, corrected by the test-only fix above.
- The compact overlay currently has a shared quick-mode screen with Now Playing, queue, search, a Full menu exit, and one shared animated transform whose inverse is used for pointer input. Quick Now Playing currently clears keyboard focus; switching back to quick search only restores visibility, not an explicit focus policy. Existing transform/input mapping and narrow viewport behavior need regression coverage before changing behavior.
- **Dev.10 exact next task:** add pure regression coverage for the quick-panel entrance transform and its inverse pointer mapping at the start, mid-animation, completion, and reduced-motion states; register the self-test in Gradle's `check`. Then inspect and address any demonstrated mismatch in the shared transform/input path. Keep the implementation scoped to the existing quick overlay; do not create another player/session/queue. Follow with focus restoration and resize/narrow-layout polish.
- Remaining Beta 2.0 work: compact overlay queue interaction audit; overlay expansion/collapse, focus/cursor/input/resize/reduced-motion polish; remaining settings/auxiliary/HUD consistency; safe Album Sync coverage/fallback; crisp high-resolution UI/icon pass at multiple GUI scales; final automated acceptance/performance/regression gate. Only after planned work is complete, wait for explicit owner authorization before a consolidated test JAR. No release, merge or backport authorized.
- No JAR/artifact or in-game test. Active branch remains `beta-1.6.9` (legacy branch label); product target remains Beta 2.0.


## Dev.10 — quick overlay transform/input regression coverage — 2026-12-04

- Dev.9 fix is verified green: Java 25 check-only CI [47194080628](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47194080628) PASSED at test-fix commit `0c366ac991c56326d7c01cf277c257354caf4eca`. Build/JAR and distribution steps were skipped.
- Added `QuickOpenMotionSelfTest` to cover inverse pointer mapping against the rendered entrance transform at start/mid/late frames, reduced-motion identity mapping, negative elapsed clamping, and completion stability. Test file commit: `a445a9d526ef7c61842911c5dcb7c2fb86ff7d3c`.
- Registered the test in Gradle `check`. Registration commit / current branch head: `5d75653a70b6a97fb16a372376b9a6c36e7934fb`.
- Exact Java 25 check-only CI [47251136374](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47251136374) is IN PROGRESS; no pass claimed. The earlier test-file-only run [47251123808](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47251123808) was triggered before the Gradle registration commit and is not the authoritative run.
- No production behavior changed in Dev.10 yet. Runtime pointer/cursor behavior remains untested in Minecraft.
- Next: verify run 47251136374. If green, continue focus restoration and quick-overlay resize/narrow-layout behavior using test-first changes. Keep one playback session and shared queue. Remaining Beta 2.0 work: compact overlay queue audit; expansion/collapse, focus/cursor/input/resize/reduced-motion polish; remaining settings/auxiliary/HUD consistency; safe Album Sync coverage/fallback; crisp high-resolution UI/icon pass; final automated acceptance/performance/regression gate. Do not build a JAR until all planned work is complete and the owner explicitly asks. No release, merge or backport authorized.

## Dev.11 — quick search focus restoration (2026-12-04)
- Verified Dev.10 exact Java 25 check-only workflow 47251136374: PASSED. Compile and automated checks succeeded; JAR build, distribution verification and artifact uploads were skipped. No Minecraft runtime test.
- Fixed quick overlay focus handoff: returning from compact Now Playing to visible quick search explicitly restores focus to the existing search EditBox; hidden search and Now Playing states remain unfocused. Full-screen menu focus behavior is unchanged.
- Added pure QuickSearchFocus policy and QuickSearchFocusSelfTest for quick-search restoration, hidden-field exclusion, Now Playing exclusion and full-screen isolation; registered in Gradle check.
- Code commits: SearchScreen 67121a16bd0f65fcc19dab552e2d535ab46a6824; policy 69684ade0b071c9b26dc7c7729cd4f0dc9cb3282; test 779a14757b8e61c97b1bee9b5b36a781636e79af; Gradle registration/current code head ab7e214d60200cc5f58e8147198c6410027d69ec.
- Dev.11 exact Java 25 check-only CI run 47270811916 is IN PROGRESS for code head ab7e214d60200cc5f58e8147198c6410027d69ec; verify this exact run before claiming green. No JAR/artifact or in-game validation.
- Remaining Beta 2.0 work: responsive quick overlay behavior at very narrow viewport sizes; compact queue interaction audit; expansion/collapse and cursor/input/resize/reduced-motion polish; remaining settings/auxiliary/HUD consistency; safe Album Sync coverage and fallback; crisp high-resolution UI/icon pass at multiple GUI scales; final automated acceptance/performance/regression gate. Only after all planned work, wait for explicit owner authorization before a consolidated test JAR. No release, merge or backport authorized.
- Exact next task: verify Dev.11 CI; if green, add regression-tested responsive quick-panel geometry for tiny/narrow viewports, preserving safe input bounds and the existing single playback session/queue. If red, fix the first failing diagnostic before more feature work.

## New Beta 2.0 requirement — multi-tone album-derived color system (2026-12-04)

Owner request: album styling must use a **coordinated palette of distinct colors sampled/derived from the current album artwork**, not one dominant/average color applied everywhere and not merely a flat blend of the artwork.

Design requirements:
- Extract or derive several usable tones from the cover (for example, a primary accent, secondary accent, supporting tone, and lighter/darker variants). Preserve recognizable differences between colors instead of collapsing the palette into one averaged hue.
- Assign palette roles intentionally across lyrics and player UI. Lyrics body text and karaoke/highlight text should use visibly different lightness/brightness levels or related contrasting tones; the highlight may be darker than the base text or lighter than it, depending on the artwork palette and the surface behind it.
- Keep every role recognizably tied to the album palette while maintaining readable contrast. Select the light/dark direction dynamically from the actual cover and UI surface; do not force one universal “light text, dark highlight” rule.
- Apply the same coordinated palette to album-style lyrics, karaoke progress/highlights, HUD lyrics, mini-player and related album-themed controls/surfaces where appropriate. Keep role assignments consistent between menu and HUD.
- Avoid muddy blended colors, low-contrast text, and random per-frame color changes. Palette extraction/assignment should be stable for a track and update cleanly when the artwork or track changes.
- Provide sensible fallback colors when artwork is missing, monochrome, low-saturation, or cannot produce enough distinct usable tones; retain user customization and accessibility/readability safeguards.

Acceptance criteria:
1. A colorful album can produce multiple visibly distinct but harmonious UI/lyrics colors.
2. Base lyric text and highlighted/karaoke text are clearly distinguishable, with their light/dark relationship chosen to suit the palette and background.
3. The result still reads as that album's visual identity, rather than a generic single-color theme.
4. HUD, menu lyrics and mini-player use the same semantic color roles.
5. Monochrome/poor-quality artwork falls back gracefully without sacrificing legibility.

Schedule this with the remaining lyrics/HUD/mini-player appearance consistency work, before the final Beta 2.0 visual acceptance gate. This is a planned requirement only; no implementation or runtime validation is claimed yet.


## Clarification — percentage-weighted album palette (2026-12-04)

Owner approved a percentage-based color direction. Derive a multi-color palette from the album artwork and retain each color's measured/normalized share of the usable artwork palette (shares normalized to 100%). Use those proportions to influence the visual distribution of palette roles across surfaces and accents; do not interpret the percentages as rigid fixed assignments (e.g. always 40% background, 30% accent). Then derive contrast-safe light/dark variants for semantic roles such as surfaces, secondary surfaces, lyric body, karaoke highlight/progress and controls. The actual colors and their proportions must come from the current cover; role mapping adapts to the UI surface and readability. Keep the palette stable per track, update on artwork/track change, preserve distinct hues, and use graceful fallback for monochrome/missing artwork. This is an approved design direction, not implemented or runtime-validated yet.


## CI verification update (2026-12-04)

Dev.11 exact Java 25 check-only CI run [47270811916](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47270811916) completed SUCCESS at code head `ab7e214d60200cc5f58e8147198c6410027d69ec`. Automated compile/check step passed. JAR build, distribution verification, artifact uploads and dependency redistribution evidence steps were skipped by design. No Minecraft runtime test. Percentage-weighted palette remains planned only.


## Dev.12 — responsive compact quick-panel geometry (2026-12-04)

- Added `QuickPanelLayout` as the shared, pure geometry source for the compact quick overlay panel, header actions, search field/button and scrollable list bounds. Narrow panels use compact header labels and hide actions that cannot fit rather than drawing/clicking outside the panel; regular-width header placement is preserved.
- Search EditBox now uses the measured responsive input rectangle. Search action button is omitted when there is insufficient room, leaving Enter-to-search available. The compact playback dock is hidden below 170 logical pixels so its transport hitboxes cannot spill outside the panel.
- Compact Now Playing layout now supports narrower widths (down to the verified geometry threshold) with smaller artwork/action controls. Queue footer actions share responsive draw/click bounds; queue Add Mix and reorder affordances are gated where they would overlap, while selection/removal remain available.
- Added `QuickPanelLayoutSelfTest` to Gradle `check`: 14 viewport widths × 6 heights, panel/child containment, header/search non-overlap, usable search input bounds and compact player control containment.
- Code commits: `e2e22e0a6e41f09733206fc1f7f201f49328ca99` (layout), `2e96ed8bc269b5169581fddf4fdc8b6a58d3ad88` (tests), `5307ad150c873d718493d050e137f1da1f125770` (SearchScreen integration), `27974e9a635078e5152b94d2a3130923201ff5b7` (PlayerLayout), `920747afb435096a5d17af593881c71417a8e47b` (Gradle registration), `0d1c468aa9861de244fd4da39fc74955ced5e297` (input bounds hardening), `83513dfb56e92ff790620e649b143e4e64f7b12b` (expanded boundary tests/current code head).
- Exact Java 25 check-only CI run [47284310344](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47284310344) is IN PROGRESS at head `83513dfb56e92ff790620e649b143e4e64f7b12b`; do not claim green until completed. JAR/artifact packaging remains skipped. No Minecraft runtime validation.
- Static review: no new playback/provider/session/queue state; existing shared playback and queue actions remain authoritative. No external API, dependencies, network, credentials or settings schema changes. Runtime cursor/render alignment and smallest real device layouts remain unverified.
- Exact next task: verify CI run 47284310344. If green, audit compact queue action affordances and expansion/collapse/focus/input routing across narrow sizes; if red, fix the first failing diagnostic before more feature work. Continue with the existing single playback session and queue. No JAR until all Beta 2.0 work is complete and the owner explicitly requests it; no release, merge or backport.


## Dev.12 CI correction — height accessor (2026-12-04)

- First check-only CI [47284411591](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47284411591) FAILED during `compileClientJava`: `PlayerLayout.Rect` exposes `bottom()` and `y()`, not `height()`. This was the first compiler diagnostic; no tests ran and no JAR was built.
- Fixed the panel height assignment to `panel.bottom() - panel.y()` in SearchScreen. Fix commit: `739b3551b8efed85d2962d1d91096ffdca658336`.
- Queue narrow-width polish commit: `eb593373a3352a73b0bf6596faabac70dadb6698` (compact count/title spacing, hide Add Mix below 240 px, prevent title text overlapping queue row controls).
- Exact Java 25 check-only CI [47284625547](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47284625547) is QUEUED for corrected head `739b3551b8efed85d2962d1d91096ffdca658336`; no green result claimed. The earlier run [47284569187](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47284569187) targets pre-fix head `eb593373a3352a73b0bf6596faabac70dadb6698` and is not authoritative.
- Runtime remains untested; JAR/artifact packaging skipped. Exact next task: verify 47284625547; fix the first new diagnostic if it fails before adding features. No release, merge or backport.


## Dev.12 test compile correction — rectangle dimensions (2026-12-04)

- Corrected Dev.12 production compile issue in commit `739b3551b8efed85d2962d1d91096ffdca658336` (panel height now uses `bottom() - y()`). The next exact Java 25 run [47284625547](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47284625547) compiled main and client sources successfully, then FAILED compiling the new self-test because `PlayerLayout.Rect` also has no `height()` method.
- Replaced all test-only rectangle height checks with `bottom() - y()` / bottom-vs-y comparisons. Fix commit: `5ee84e7004f4a7cf74e037d4be3eb8692f1566e3`.
- Latest exact Java 25 check-only CI is not yet verified for this test correction. No JAR/artifact or runtime test. Next: verify the new run for head `5ee84e7004f4a7cf74e037d4be3eb8692f1566e3`; if red, fix its first diagnostic before continuing.


Dev.12 latest verification pointer: exact Java 25 check-only run [47284802962](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47284802962) targets corrected code head `5ee84e7004f4a7cf74e037d4be3eb8692f1566e3` and remains IN PROGRESS at this checkpoint. Verify this exact run; don't substitute docs-only runs. JAR build, distribution and artifact steps are configured to skip.


## Dev.12 second test compile fix (2026-12-04)

- Exact run [47284802962](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47284802962) compiled main/client code, then failed `compileTestJava` because one additional assertion in `QuickPanelLayoutSelfTest` still called unsupported `Rect.height()`. Replaced the remaining call with `bottom() - y()`.
- Fix/current code head: `f7787872f5921978fe54d22d5cbe567ab56c43a0`.
- Exact Java 25 check-only run [47284978912](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47284978912) is IN PROGRESS for that code head. Verify this run; no pass claimed. JAR/artifact and runtime validation remain skipped/pending.


## Dev.12 legacy threshold regression update (2026-12-04)

- Exact Java 25 check-only run [47284978912](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47284978912) passed `compileJava`, `compileClientJava`, and `compileTestJava`, then failed in existing `MenuShellSelfTest`: its old assertion expected `quickPlayer(219px)` to be rejected. Dev.12 intentionally lowers the supported width for responsive compact playback, so the prior test expectation was stale.
- Updated the regression to require 219px to fit and 139px to remain below the compact minimum. Test commit: `85280cbc229743e6d38b3ee792db204446ff4f17`.
- Exact Java 25 check-only CI [47285160352](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47285160352) is IN PROGRESS for that commit. Verify before claiming green. No JAR/artifact or Minecraft runtime test.

## Dev.12 narrowest-viewport CI fix — 2026-12-04

- Exact Java 25 check-only run [47285160352](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47285160352) FAILED at `quickPanelLayoutSelfTest`, first assertion for child containment at viewport 1×1. Main/client/test compilation and preceding self-tests passed; no JAR was built.
- Root cause: compact header hid actions by assigning zero-width rectangles after subtracting a 2px gap from the left edge. At a 1px panel, the hidden Full/Queue/Now rectangles therefore had negative x-coordinates even though they were invisible.
- Fixed the cursor clamp so hidden action rectangles remain anchored at or inside the panel's inner-left boundary. Production fix commit/current code head: `7789c837de04a799087be03fd650e0800893271b`.
- Exact Java 25 check-only CI run [47285666962](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47285666962) is IN PROGRESS for that exact head. Do not claim green until completed. Packaging/JAR/artifact steps remain skipped.
- No Minecraft runtime validation; visual and pointer alignment still require later in-game testing. No playback/session/queue changes, dependency changes, release, merge or backport.
- Exact next task: verify run 47285666962. If it fails, fix its first diagnostic before any new feature work. If green, continue the compact queue action/expansion-collapse/input routing audit across narrow sizes. Keep all Beta 2.0 remaining-work items and owner-authorized final-JAR gate unchanged.


### Dev.13 — compact queue/input routing audit (2026-12-04)

Audit found the quick Now Playing confirmation-key path could fall through to hidden search submission. Added a pure input policy with regression coverage and cancel stale drag/scroll/volume interaction when entering quick Now Playing. Existing queue draw/click bounds, provider generation/revision checks and local queue identity/order guards were reviewed and retained. Dev.12 CI run 47285666962 passed at code head 7789c837de04a799087be03fd650e0800893271b. Dev.13 exact no-JAR Java 25 CI pending; no runtime test. Next after green: continue settings/HUD consistency, Album Sync coverage and percentage-weighted multi-tone album palette, then final GUI-scale/performance acceptance gate. No JAR without explicit owner request after all planned work.


## Dev.14 — percentage-weighted semantic album palette (2026-12-04)

- Verified Dev.13 exact Java 25 check-only CI [47290123530](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47290123530) PASSED at code head `d571653d06aefde07d3ce721b69e4ad18fb2ccdf`; compile and all automated checks passed. Packaging/JAR, distribution and artifact steps were skipped. No Minecraft runtime test.
- Replaced single/dual-hue derivation with three separated hue families sampled from usable cover pixels. Each family absorbs nearby hue bins; primary/secondary/tertiary shares are measured from actual pixel counts and normalized to 100%. Exposes distinct secondary, lyric-body, karaoke-highlight and progress colors with contrast-safe variants. Low-chroma/monochrome artwork uses deterministic fallback roles.
- Shared MenuLook interpolates body/highlight/progress roles alongside background/accent. Existing HUD appearance and album lyric box consume the same MenuLook palette, aligning semantic colors without changing manual theme persistence or playback state.
- Added artwork regression cases for prevalence ordering, normalized shares, distinct role colors, contrast and monochrome fallback. Kept the existing three-argument AlbumPalette constructor source-compatible.
- Code commit: `09b2ad10f8099e25a05eb500e507ce3389925814`. Exact no-JAR CI pending; no runtime visual validation. No schema migration, dependency, release, merge or backport.
- Next after green: audit mini-player and Lyrics HUD consumers for consistent semantic role use, then finish safe Album Sync fallback/coverage and final GUI-scale/performance acceptance. No consolidated JAR until all Beta 2.0 work is complete and owner explicitly requests it.


## Dev.14 CI correction — artwork assertion helper (2026-12-04)

- Exact Java 25 check-only run [47291058979](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47291058979) FAILED at `compileTestJava`. Main and client sources compiled; six new `ArtworkSelfTest` assertions passed a message argument, but the existing helper accepted only `boolean`. No JAR or artifact was built; later packaging steps were skipped.
- Minimal test-only fix: added `check(boolean, String)` overload so descriptive assertions retain their failure messages while existing one-argument checks remain unchanged. No production behavior changed.
- Fix commit: `3b6dfb5333fb308c1a9cee13d007e47367260d9c`. Exact Java 25 check-only run [47293074201](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47293074201) is IN PROGRESS for this exact head. Do not claim green until completed.
- No Minecraft runtime test, JAR, release, merge or backport. After green, continue the mini-player/Lyrics HUD semantic-role audit; if red, fix the first diagnostic before more feature work.


## Dev.14 CI verification — 2026-12-04
Corrected Java 25 check-only run [47293074201](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47293074201) completed SUCCESS at code head `3b6dfb5333fb308c1a9cee13d007e47367260d9c`. Compile and automated checks passed; packaging, distribution, artifacts and redistribution evidence were skipped. No JAR or in-game validation. Next: audit mini-player and Lyrics Box HUD semantic roles, manual/missing-art fallback and track palette transitions, then continue Album Sync and GUI-scale/performance acceptance. This supersedes the earlier in-progress status.


## Dev.15 — mini-player / Lyrics HUD semantic-role audit (2026-12-04)
- Active mini-player and Lyrics Box HUD already share `LyricsBoxSettings.appearance()` and the AlbumThemeController palette lifecycle. Lyrics Box consumes semantic body, karaoke and progress roles; mini-player progress previously reused the accent role.
- Mini-player progress rail/fill now use semantic role 6. The unregistered legacy `LyricsHud` remains unchanged.
- Added DisplaySelfTest coverage for shared semantic roles, palette interpolation between tracks, missing-art/manual theme fallback and custom HUD color precedence.
- Code commit: `6488eeadf104d36e9c886658c694751c362632ba`. Exact Java 25 check-only CI pending; no JAR or Minecraft runtime validation.
- Next: verify this exact CI run, then finish safe Album Sync fallback/coverage, crisp UI/icon pass and final GUI-scale/performance acceptance. No release, merge or backport.


## Dev.15 CI correction — 2026-12-04
- Exact run [47295272074](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47295272074) failed at `compileTestJava`: the test called nonexistent `HudAppearance.albumLook()`. Production main/client compilation succeeded; no JAR was built.
- Replaced it with a public behavior assertion: after artwork is missing, the HUD lyric role must match the shared menu role. Fix commit `891ffbd8040be9344e22c1cc1299b876355cf8ea`.
- New exact Java 25 CI pending. No JAR or Minecraft runtime validation.

- Corrected exact fix-head Java 25 check-only workflow [47297357732](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47297357732), head `891ffbd8040be9344e22c1cc1299b876355cf8ea`, was IN PROGRESS at checkpoint. Await final result before proceeding.


## Dev.16 — Album Sync fallback and surface-isolation coverage (2026-12-04)

- Dev.15 corrected exact Java 25 check-only CI [47297357732](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47297357732) passed at code head `891ffbd8040be9344e22c1cc1299b876355cf8ea`.
- Added test coverage only: independent container/hotbar/chat/scoreboard toggles, missing album-art fallback disabled/enabled, Shatsu-theme source without artwork, and equivalent opacity/intensity alpha scaling. Existing Album Sync implementation was retained after audit; no runtime change was justified.
- Code commit: `731350be754f57ba7bcfea1b9b7e61d6728caf7b`.
- Exact check-only CI [47298314928](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47298314928) is QUEUED for this commit. Do not mark this batch complete until the exact run finishes successfully.
- Remaining Beta 2.0 work: crisp UI/icon pass at multiple GUI scales; final GUI-scale/responsive layout, performance and regression acceptance; review all planned requirements and known runtime-only items. Album Sync rendering and palette transitions still require Minecraft testing.
- No JAR, packaging, distribution or artifact upload until all planned work is complete and the owner explicitly authorizes a consolidated test JAR. No release, merge or backport.


## Dev.17 — crisp transport icon geometry regression pass (2026-12-04)

- Dev.16 exact Java 25 check-only run [47298314928](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47298314928) passed at code head `731350be754f57ba7bcfea1b9b7e61d6728caf7b`.
- Audited centralized transport icon rasterization; existing shared 16px antialiased geometry retained. Added regression coverage for bounds, span ordering, alpha coverage, morph boundaries/non-finite values, unknown glyphs, mirrored previous/next controls, and circle radius limits.
- Test-only commit: `f33e0b5f7e6f3b7b716d707074c1937cf998096a`.
- Exact Java 25 check-only CI [47300211687](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47300211687) **PASSED** at the exact code SHA. Build, distribution and artifact steps were skipped; no runtime validation.
- Next: finish remaining persistent/expandable HUD and queue-overlay source work, then all-surface settings/HUD and crisp-rendering sweep. No JAR until scope is complete and owner authorizes.


## Dev.19 — expandable gameplay HUD and queue preview (2026-12-04)

- Added an in-place expanded HUD panel opened by the compact mini-player chevron. The compact panel body still opens Now Playing, preserving that entry point.
- Expanded panel includes artwork/title/artist/status, previous/play/pause/next, click-to-seek, upcoming-track preview, queue scrolling and a shortcut to the full quick queue overlay.
- Queue preview reuses the existing provider snapshot or local `PlaylistSequence`; it does not create a second queue or playback session. Provider selection is guarded by generation, queue revision, current entry and unique track identity. Local selection validates the rendered order/index before jumping.
- Expanded geometry is anchored to the compact HUD, clamped to the viewport and tested for child/queue-row containment. Small viewports fall back to the existing Now Playing overlay.
- Explicit mouse interaction mode remains required. Expanded panel clicks and queue scrolling are consumed, so they cannot leak into world/entity/hotbar input; leaving interaction mode collapses the panel.
- Added geometry and queue-offset regression coverage: `MiniPlayerLayoutSelfTest: 36 checks passed`.
- Code commit: `086944f82dad4066d163929481314d9ba5d8d5df`. Exact Java 25 check-only CI [47309889132](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47309889132) **PASSED** at the exact code SHA. Build, runtime distribution, artifact upload and redistribution-evidence steps were skipped. No JAR or Minecraft runtime test.
- Next: finish all-surface Settings/HUD/auxiliary consistency, then crisp/high-resolution rendering and icon audit. No JAR until all planned source work is complete and the owner explicitly authorizes it.


## Dev.20 — all-surface Settings/HUD/auxiliary consistency (2026-12-04)

- Added contrast-aware semantic text roles (`primary`, `secondary`, `muted`, `accent`, `danger`) to `MenuStyle`, with shared accessors on `AuxiliaryScreen`.
- Migrated Settings Studio controls/previews and auxiliary surfaces including Bookmark, Context Playlist, Lyrics Editor, Theme Library, Update, Local Music and Ambient. Ambient follows the active menu/album palette. SongToast now shares the HUD surface renderer and semantic lyric text roles with the other HUD surfaces.
- Nested audio/preview/choice panels and the Local Music rename modal derive text colors from their actual backgrounds. Existing setting IDs, profiles, custom colors, drafts and persisted preferences remain unchanged; no schema or dependency change.
- Added `MenuStyleSelfTest`: 150 contrast assertions across dark/light backgrounds, difficult accents and disabled controls.
- Styling commit `e85ec3312d247fab9b35c83d81882fb460c37a22` passed exact Java 25 check-only CI [47313630454](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47313630454). Final nested-panel contrast commit `a6232e486da713d6b1c6d701d392f6507e6492a6` passed exact Java 25 check-only CI [47314194713](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47314194713). Compilation and all automated checks passed; JAR build, distribution and artifact steps were skipped.
- No Minecraft runtime validation, JAR, release, merge or backport. Next: crisp/high-resolution rendering and icon audit across all Shatsu screens/HUD surfaces, then final source review and Java 25 check-only gate.


## Dev.21 — antialiased transport and chevron icon audit (2026-12-04)

### Dev.21 implementation recorded

- Replaced the one-pixel Bresenham shuffle/repeat strokes with cached 8x-supersampled coverage masks for shuffle, repeat and repeat-one. Added matching antialiased left/right chevrons and routed all of them through the shared `MenuChrome` renderer.
- The common renderer is consumed by SearchScreen, AmbientScreen, MiniPlayerHud and the settings dropdown/expanded HUD affordances. Repeat-one has a distinct center marker; chevrons retain their original 5px footprint.
- Removed per-frame line drawing and the temporary arrow-offset array from shuffle/repeat rendering. Masks are generated once and reused; no new dependencies, settings, playback state or resource lifecycle.
- Extended `CoreSelfTest` to validate non-empty masks, 16px/8px bounds, ordered non-overlapping spans, antialias coverage, repeat-one distinction and exact left/right chevron mirroring.
- Test-first commit: `6ae88b2af5be3ed94ee7a90cf039462ae1ba1768`; expected red CI [47324964705](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47324964705) failed on the new missing-shuffle-mask assertion. Implementation commit: `3ff21a6cd2bb5828e6846ba8f62f58815675e333`; exact Java 25 check-only CI [47325210639](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47325210639) **PASSED**. `CoreSelfTest: 1961 assertions passed`; all compile/check tasks succeeded. JAR, distribution and artifact steps were skipped.
- Static Java/code review found no high/critical issues; masks are cached at class initialization and reused without per-frame allocation. No Minecraft runtime test, JAR, release, merge or backport.



## Dev.22 — high-resolution artwork and fallback glyph audit (2026-12-04)

- Test-first regression commit 1b6fdf4247abfe7c122ee8e329d367d92f57e932; expected red check-only CI [47329760174](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47329760174) reproduced the existing 96px artwork limit.
- Raised normalized artwork to 256×256 and added progressive bicubic downsampling on the artwork workers. Center crop and bounded input dimensions remain unchanged. Versioned the disk cache and reduced decoded/GPU/disk cache capacities to keep the larger textures bounded.
- Added cached 8x-supersampled single/double music-note masks at small, medium and large sizes. Replaced font-dependent note placeholders across SearchScreen, MiniPlayerHud, LyricsBoxHud and HudCover; kept the artist silhouette and existing input/action bounds. Small artwork uses a size-appropriate glyph.
- SearchScreen captures the geometric glyph draw command only while a transition snapshot is active; steady-state fallback rendering does not create capture lambdas or rasterize masks.
- Final source head 9169f4023b2cc3d98ef06bd2d43b786165d1b3e6; exact Java 25 check-only CI [47331425908](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47331425908) PASSED. compileClientJava, compileTestJava, check and all self-tests passed. CoreSelfTest: 2691 assertions; ArtworkSelfTest: 36 assertions. Packaging, runtime distribution and artifact steps were skipped.
- Static review: input ownership and hitboxes unchanged; texture upload/release remains client-thread-owned; decode/cache work remains bounded and off the render path; no new settings, dependencies, playback state or persistence changes.
- No JAR or Minecraft runtime validation. Dev.22 runtime acceptance is recorded in docs/RUNTIME_VALIDATION.md; test large covers, custom-font fallback glyphs, GUI scales 1–4, slow/missing artwork, rapid track changes, resource reload and cache stability.
- All planned Beta 2.0 source tasks are complete. Next: wait for explicit owner authorization before the consolidated test JAR and final Minecraft runtime validation. No release, merge or backport.



## Dev.23 — menu-aligned gameplay HUD and Library icon redesign (2026-12-04)

- [x] Replace the old compact gameplay HUD composition with a real menu-aligned layout: artwork placement, title/artist hierarchy, progress rail/knob, status and circular transport.
- [x] Support artwork on either edge without overlapping the transport controls; preserve explicit cursor-mode input gating.
- [x] Redesign the expanded HUD with a NOW PLAYING header, status pill, seek knob, UP NEXT section and surfaced queue rows.
- [x] Bring LyricsBoxHud into the same visual system with framed artwork, LYRICS/status header and active-line card/rail.
- [x] Replace pixel-font play/favorite/reorder/close/create/chevron symbols across Library, playlists, queue and navigation with cached antialiased masks.
- [x] Add regression tests for icon coverage and compact HUD geometry. Exact Java 25 check-only CI [47365096846](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47365096846) passed at `67d885ae993b1fb2ef93971932c7bf9dc9f3ea76`.
- [ ] Minecraft runtime acceptance: GUI scales 1–4, artwork left/right/off, all compact layouts, cursor-mode gating, expanded seek/queue interaction, LyricsBox styling, Library icon centering/hover/disabled states, themes/transparency and snapshot transitions. See `docs/RUNTIME_VALIDATION.md`.
- Version: `0.1.0-beta.2.0-dev.5`. No JAR, release, merge or backport in this checkpoint.


## Agent workflow expansion — 2026-12-05

Added seven repository-local specialist role definitions under `docs/ecc/agents/`, routed through the ECC guide and root `AGENTS.md`:

- [x] Minecraft Runtime QA — reproducible runtime matrices; no conflating check-only CI with game validation.
- [x] Minecraft UI & Rendering — Album Sync, vanilla GUI/HUD, render ordering, scaling and semantic preservation.
- [x] Audio & Acoustics — environment classification, Sound Physics ownership, bounded sampling and listening validation.
- [x] YouTube Music Integration — provider/browser lifecycle, queue, artwork, ad protection and credential isolation.
- [x] Fabric Mixin Compatibility — exact 26.3 descriptors, injection points, configs and compatibility.
- [x] Dependency & License Auditor — provenance, transitive dependencies, codec notices and distribution gates.
- [x] Repository Architect Mapper — subsystem/state/lifecycle mapping before major refactors.
- [x] Updated routing docs and root guidance; use roles selectively according to triggers.
- [x] Exact-head Java 25 check-only CI passed in run [47527137618](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47527137618). No JAR or runtime test.


## Album Sync container coverage update — 2026-12-05

- [x] Verified exact Minecraft 26.3 base blits and added nine screens: Beacon, Brewing Stand, Cartography Table, Dispenser, Grindstone, Hopper, Loom, Shulker Box and Stonecutter.
- [x] Expanded concrete Mixin targets, exact class/texture allowlists and regression assertions together.
- [x] Crafter exact 26.3 source verified and implemented with class/texture allowlist and regression assertions. Smithing, Horse and Nautilus remain excluded.
- [ ] Runtime Mixin application, rendering and mod/shader compatibility remain NOT RUN. No JAR, release, merge or backport.


## Crafter container coverage — 2026-12-05

- [x] Verified exact Minecraft 26.3 `CrafterScreen.extractBackground` base texture blit and added Crafter to concrete Mixin target, class/texture allowlists and regression tests.
- [x] Preserved disabled-slot and powered/unpowered redstone sprites as semantic overlays.
- [ ] Runtime Mixin application, visuals and shader/mod compatibility remain NOT RUN. No JAR, release, merge or backport.


## Album Sync menu coverage expansion — 2026-12-05

- [x] Verified and added three concrete Minecraft 26.3 screens: Edit World, World Creation Game Rules and In-World Game Rules.
- [x] Preserved edit-box text, rule values/validation and custom rule-row rendering; only the existing decorative background callback and known widget outlines apply.
- [x] Added positive allowlist tests and negative checks for transient confirmation/progress screens.
- [x] Recorded exact source evidence and exclusions in `docs/ALBUM_SYNC_MENU_CANDIDATES.md`.
- [x] Exact-head Java 25 check-only CI passed in run [47527137618](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47527137618). Runtime callback ordering, visuals, GUI scales and mod compatibility remain NOT RUN. No JAR, release, merge or backport.


## Dev.29 — compact Settings Studio navigation (2026-12-05)

- Narrow Settings Studio panels now use shorter category labels (`Look`, `Lyric`, `Play`, `FX`, `More`) and compact long subtabs (`MC UI`, `Profile`) below 320 logical pixels; wide layouts retain full names.
- Hover tips retain the full category/subtab names, so compact labels do not remove discoverability. Existing tab rectangles, click targets, category grouping, search behavior and settings IDs are unchanged.
- Added pure regression checks for compact and full labels. No persistence, settings schema, playback, rendering mixin or dependency changes.
- Runtime GUI-scale/tooltip visibility remains NOT RUN. No JAR, release, merge or backport.


## Dev.30 — Settings Studio row density and short-screen scrolling (2026-12-05)

- Settings rows now adapt to the available content height: 20 px on very short panels, 23 px on compact panels and 26 px on taller panels. Text size and shared render/input row geometry are unchanged.
- A positive content strip shorter than one full row now reports one scrollable row, allowing wheel/drag navigation instead of silently disabling scroll. Empty content still reports zero rows.
- Added responsive geometry assertions across short/tall settings panels and scroll regression checks for partial/empty content. No settings IDs, persistence, playback or Album Sync rendering behavior changed.
- [x] Exact-head Java 25 check-only CI passed in run [47527137618](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47527137618). Minecraft runtime GUI-scale, wheel/drag, tooltip and clipping validation remain NOT RUN. No JAR, release, merge or backport.

## Gameplay mini-player dead-code removal — 2026-12-06

- Removed the unreachable expanded queue/transport renderer, stale mouse-click/scroll handlers, cursor interaction state and unused callback constructor overloads from `MiniPlayerHud`.
- Removed the obsolete Mini Player Interaction key mapping and no-op tick/toggle calls from client initialization. Gameplay HUD remains metadata/artwork/status/progress only; the main Shatsu player and global playback keybindings are unchanged.
- Simplified the live HUD constructor to its actual dependencies. No playback, queue, placement, settings schema or saved preference changes.
- Java 25 exact-head CI required. In-game mouse/keyboard and HUD validation remains pending; no JAR built.


## Minecraft UI glass coverage correction — 2026-12-06

- User confirmed the previous vanilla UI treatment did not visually work. The old callback only accepted a strict list of exact screen class names and the widget pass only accepted five exact widget class names. Glass fill opacity was also reduced to a very low fraction of the accent alpha.
- The renderer now attaches to vanilla screen packages, styles visible `AbstractWidget` controls, and creates a rounded glass shell behind the visible control group. Glass body, top sheen and lower rim are now materially stronger.
- Added one-time `Shatsu/MinecraftUI` log markers to prove hook registration and per-screen application. This is instrumentation, not proof of runtime success.
- Exact-head Java 25 build and user visual acceptance remain pending. Keep Minecraft-wide UI marked **IN PROGRESS** until a test JAR is opened in Minecraft 26.3 and the user confirms the actual panel/Slime Gel appearance.

## Simple-first menu and interface direction — 2026-12-06

- Make the entire Shatsu interface feel as simple and easy to navigate as possible. Prioritize clear navigation, familiar labels, consistent layouts and obvious back/close behavior.
- Keep only essential, frequently used controls and important information in the main menu. Remove duplicate, redundant, rarely used or confusing controls from the primary experience.
- Group related settings into a small number of understandable sections; avoid deep nesting, oversized category lists, cluttered pages and unnecessary configuration steps.
- Use sensible defaults and concise descriptions. Put genuinely advanced or specialist options behind a clearly labeled Advanced area, without making ordinary use depend on them.
- Keep the three quick setups (Cinematic, Normal, Minimal) as the simple starting point; do not add more presets or expose every customization by default.
- Audit every menu, submenu, settings page, player and HUD for unnecessary elements and navigation friction. Simplify before adding new controls; preserve important functionality, accessibility, discoverability and existing saved settings.
- Acceptance: a first-time user can find the main playback, lyrics, appearance and essential settings quickly; common tasks require few clear steps; no duplicate controls or confusing labels; advanced options remain available but out of the way.


## Settings navigation cleanup — 2026-12-06

- Removed duplicate references for Lyrics controls: Overlay layout now appears only in the main Lyrics page; Highlight style, Focus anchor and Lyric opacity stay under Lyrics rather than repeating in the HUD page.
- No setting IDs, saved values, defaults or behavior were deleted. HUD retains its HUD-specific layout, visibility and placement controls.
- Source commit: `95f76486aff038a01ddc17953efac94e8869d68a`. Exact-head check-only CI pending. No JAR or in-game validation.
