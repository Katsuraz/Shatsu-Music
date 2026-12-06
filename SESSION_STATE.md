## Minecraft-wide UI removal — 2026-12-06

- Owner requested complete removal, not merely deferral, of Minecraft-wide UI customization.
- Removed the Minecraft UI settings tab, all Album Sync controls/previews/search rows, its persistence model, and the Album Sync implementation.
- Removed vanilla screen styling callbacks and the container, hotbar, chat, scoreboard, player-list and boss-bar mixins; unregistered and deleted the mixin config.
- Removed the obsolete Album Sync self-test and Gradle task; CoreSelfTest now asserts that the retired settings are not exposed.
- Preserved Shatsu-owned menus, Shatsu theme presets, album-art-driven Shatsu menu colors, album-colored lyrics/HUD, playback, and immersive audio. The remaining “Album theme” setting applies only to Shatsu's own presentation, not vanilla Minecraft UI.
- Existing settings JSON may still contain an old `albumSync` object; Gson ignores the unknown field and subsequent settings saves omit it. No user settings file is modified by this code change.
- Code commits: `ca6a6a243cddcd1c1ba100db3a6ab45f3ccdeb2c`, `e1565ddd93546468ed1bf4435fcdd2ad13b322aa`, `f4556db530d4dc88a91ffab4cdddb229e61d68f9`, `03ecb999acab8987a54f4000c3ec2d6dfc7ead6b`, `5ce455c8d60afa7ee69269e110719a4e406b122f`, `f5da694a87bb8760e17117f085d6d9d7796b3d9c`, `fc006edfe6d335c121f4724dabec0c529240e2bb`, `10fd0adbd01957a4fdc252b5a732674c6ff43a28`, `95db242807710ba8d04dcbd78b9a390fb08ade08`, `0db43f235fce59b5459dbeb79fd7f6c09f3592cf`, `06374783497e90966e80c9908bf992cac5a7f3f9`, `f413a103549da5eaefbd43d609650e55dc185bf7`, `59816736ef9ecad88e9dde1e8fe0f74f1f14a18a`, `dc1d9a27e1509941f36740af5171daf61fb9ab1d`, `0c31dddbb78014436bc74657fff1fe052cdc7553`, `22f7de4a36c677f91f8e391d4dfe6e52a4049cee`, `cb9aeb0c48b59763e2bf586a6a7abe2624b022e5`, `d1c90f18a2e8bc18f277085f40b467d083f3bf54`, `8bb046827e21db18bf9296681c9a8dad79f12a2e`, `1a974ad6f85e3e60095809be5c7a005b790f42b1`, `461f674e205db298d82324e9a59c65d878288363`.
- Scope/docs commits: `d96210813d92ef4a1b2d4daea1265b2b91dd0058`, `2330b9c85a1dfb87adb26fa772e88a6b69f9d0e6`, `b083d0aa8ec12804a50ef671b9804e82cba66e1a`, `4a933379ae5adb95c642094c5d8f49215fda889f`.
- First removal CI exposed two compile regressions: AmbientScreen still needs the album palette for Shatsu's lyric-focus view, and AlbumThemeController still needs the accepted artwork URL. Both Shatsu-owned paths were restored without restoring Minecraft UI styling.
- Exact code-head Java 25 CI `47664110710` at `461f674e205db298d82324e9a59c65d878288363` **PASSED** (compileClientJava + all automated checks; no JAR). The documentation/checkpoint-only head `000c478bcee7c5b268777d936b7af78677251737` has CI run `47664185150` in progress. Earlier run `47663887146` failed on the now-fixed compile errors. No JAR built. In-game check still required to confirm vanilla UI is untouched and Shatsu-owned UI/audio remain intact.
- Next: verify documentation-head run `47664185150`; then hand off for user confirmation. Vanilla Minecraft UI visuals and Shatsu-owned UI/audio still require in-game validation.

---

## Immersive audio: Sound Physics parity pass — 2026-12-06

- Audio is now the active Beta 2.0 priority. Minecraft-wide UI reskin work is abandoned/deferred; preserve existing code but do not expand it.
- Environment fallback now distinguishes OPEN, CANOPY, SHELTERED and UNDERWATER. Leaf canopy gets subtle filtering/reflections; enclosed houses retain stronger sheltering. Underwater remains highest priority.
- Re-enabled Shatsu's isolated Sound Physics Remastered 1.5.4+26.3 environment probe when Kangetsu Lyrics is also loaded. The probe uses a reserved synthetic source ID; PhysicsCapture intercepts only that ID and cancels its environment/position writes, leaving native SPR/Kangetsu sound sources untouched.
- Added regression assertions for open sky, sparse/dense canopy, solid enclosure, underwater priority, and relative canopy/house fallback acoustics. CI first exposed the existing legacy assertion that expected canopy=OPEN; updated it to CANOPY. The missing SearchScreen CANOPY label was also fixed after the first compile run.
- Code commits: `f8a6edb39cf52bec5a8341b9baf6d6d3e334d193` (profiles), `74837b87a7df7a3c80ee064b942e531b69e1a935` (probe coexistence), `dc81842b8f600bb73e785f1b025eef767248652d` (probe ownership log), `7777d3ba2dbfed4416548aafd9ac595a9df17f8b` (tests).
- Exact-head Java 25 CI pending. No JAR built. Actual listening test under trees, inside houses/caves, open air and underwater remains NOT RUN.
- Next: inspect exact-head CI; if green, validate the isolated probe's live status and listen for canopy vs enclosed-room distinction in-game.

## Primary playback glyph refinement — 2026-12-06

- Enlarged only the main Play/Pause glyphs by 28% using a dedicated 26px coverage mask; retained 16× supersampling/antialiasing, morph animation, existing hitboxes and secondary transport glyphs.
- Added regression checks for minimum glyph footprint, antialiased pause edges and mask bounds. Code/test head `1051d62c61eeac13cd8cf10ef7440d463688619c`.
- Exact-head Java 25 check-only CI [47619185048](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47619185048) **PASSED**. No JAR built. Runtime appearance and exact match to the reference still require an in-game screenshot.
- Next: continue source audit for remaining Beta 2.0 gaps; do not claim visual acceptance without runtime evidence.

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

- Looks subtabs reordered to Themes → Style → Minecraft UI → Profiles; opening Settings now lands on Themes rather than Style. All settings and saved values preserved.
- Code commit `849abd439b0613a72e722afa9beedeefca29e8f8`; roadmap commit `251e81b910079231d6efce022dee9b1f4c9e0229`.
- Prior exact-head CI with manual package gate succeeded at `47608786427`; latest settings-order commit CI pending. No JAR requested or built by the corrected workflow.
- Next: verify CI, then continue the simple-first settings audit. In-game tab fit remains unverified.

## CI packaging authorization correction — 2026-12-06

- Found `.github/workflows/build.yml` allowed push events on `build/beta-2.0-test` to run Build, distribution verification and artifact uploads, contradicting the owner's no-intermediate-JAR rule.
- Corrected all five packaging gates to require manual `workflow_dispatch` with `package_jar=true`. Workflow commit `4a5ebc3e2b242bf63c2d627502f4687becd5ec14`; roadmap commit `aa3a23721bb542cbcf9147f1ceea05b6d2d1ffc5`.
- The already-running pre-fix run `47608702151` cannot be cancelled using the available GitHub connection and may still package. The corrected workflow applies to subsequent runs. Exact-head CI is pending.
- Transport glyph refresh: geometry commit `e2850a3fd8523355301e8e420ba15255a17680ff`, test commit `67a3f9adcb67f2023bef7a6205201839b9a0a3e8`, roadmap commit `c60a07161903b17128df9d59dde2e9313441ccdb`. Runtime visual confirmation remains NOT RUN.
- Next: verify the exact-head run on the corrected workflow; then continue the simple-first Settings Studio audit. Do not build/package a JAR unless the user explicitly authorizes the consolidated test JAR.

## Transport icon visual refresh — 2026-12-06

- Increased shared playback glyph geometry to its full 1.0 scale (from 0.8); retains coverage antialiasing, 20px mask bounds, morphing and existing control hitboxes/behavior.
- Added CoreSelfTest assertions for the larger primary play/pause footprint; existing bounds, alpha, ordering and mirrored previous/next checks remain.
- Code commits: `e2850a3fd8523355301e8e420ba15255a17680ff` (geometry), `67a3f9adcb67f2023bef7a6205201839b9a0a3e8` (regression test). Roadmap commit: `c60a07161903b17128df9d59dde2e9313441ccdb`.
- Exact-head Java 25 CI pending on `build/beta-2.0-test`; no JAR built. Runtime visual crispness, hover states and GUI scales 1–4 remain unverified.
- Next: verify exact-head CI; then continue the simple-first Settings Studio audit. Do not request an intermediate JAR.

## Scoreboard/chat glass material pass — 2026-12-05

- Scoreboard neutral black panel fills now receive shared rounded glass body, top sheen and lower rim; team colors, text, scores and indicators unchanged. Commit `b5ecb512ecc642881e2687decb8fc48a8cb255a8`.
- Chat neutral black background rectangles receive same material; message text, timestamps, indicators, selection and input untouched. Commit `33ad9796a13f8a58faa63a265b8c9749ef76b57a`.
- Existing independent Chat and Scoreboard toggles remain. No settings/schema/dependencies; no JAR.
- Roadmap and coverage audit updated: `74da9be0286395f4bf87dc07ba909991e0c7e6cb`, `7809072fa0cd10938929bd3d581bec2a8c858817`.
- Prior HUD glass CI [47535838052](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47535838052) passed. This latest batch needs exact-head Java 25 check-only CI; runtime mixin and visual verification still pending.

## HUD glass material refinement — 2026-12-05

- Shared `VanillaAlbumChrome.glassSurface` draws a low-alpha rounded body, top sheen and lower rim for verified decorative HUD rectangles.
- Player-list neutral black fills now use that treatment after the original fill; non-black/team semantic fills are untouched. Boss-bar background sprites use the same treatment; progress fill remains vanilla.
- Existing Player List and Boss Bar toggles remain independent. No settings/schema/dependencies changed. No JAR.
- Commits: `2de3d379f968413238917993f01cc49b1a41e639` shared renderer; `fd98eb0886b8d49dc9b7279d5ae076029715982b` player list; `2065a74a128231ce92e1613b324a5bcb27dd488d` boss bar; `f492875dc5cb9c9b3338f5164b20bd93d15999ea` coverage audit; `ed20815b0f1af40314a454364829b577621fcdf5` roadmap.
- Container material CI passed on exact prior implementation/docs head `cfd98366aed7705247759d5adaf601edf0ec6159`, run [47535138762](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47535138762). This HUD refinement still needs exact-head CI and runtime validation.
- Next: inspect exact-head CI. Do not build JAR; runtime validation remains reserved for the consolidated test artifact.


## Supported container glass material pass — 2026-12-05

- Added rounded translucent glaze, upper reflection and lower rim to the existing exact allowlisted container-background draw, after the vanilla texture and before later semantic layers. Original inventory slots/items, labels, maps, banners, recipes, disabled states, progress and input are untouched.
- Scope remains the existing verified screen-class + texture allowlists only; no slot-level restyle or universal-screen claim. No new settings/schema/dependencies; no JAR.
- Commits: `39520c2c869d6ae0d9e33808d72262061ba45339` initial pass; `78c28317c20bc31e5a59f140d6f252461e5ff2d4` local rounded helper; `3c25f1544f3b4545e419f2bc7947985d952eea6d` roadmap.
- Previous mini-player cleanup CI [47534295184](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47534295184) passed. New container pass needs exact-head Java 25 check-only CI. Runtime appearance/readability/scales/shader compatibility NOT RUN.
- Next: verify latest CI, then continue only source-backed surface coverage. No JAR until the existing owner-authorized consolidated gate.


## Mini-player input-hook cleanup — 2026-12-05

- Removed the obsolete MouseHandler mixin, optional overlay mixin config and Fabric registration; removed MiniPlayerHud's unused static hook API. The passive gameplay HUD no longer installs mouse/scroll interception.
- Commits: `8b45db8d4cdd4f1331d011704b1374ae70107a7e` (metadata), `089e51ef970a4d2f8fbd854d4d1906b98559d0ce` (config), `65c5cb422e7b1f319031dff76f3cb138ec4a9fa2` (mixin), `fac27eead80701a02d5695e85161ac01e5bc7fa8` (HUD hook API), `b1dd447a7b4c6097b800e75bbf2c2667ef60932a` (plan).
- Private legacy interaction/expanded helpers are still present but unreachable; defer their deletion until reference audit. No JAR.
- Next: run exact-head Java 25 check-only CI, then continue glass-surface coverage/remaining Beta 2.0 source work. Runtime appearance and mouse behavior remain pending.

## User screenshot fixes — Beta 2.0 (2026-12-05)

- User requested a button-free gameplay mini-player and a real Minecraft-wide Shatsu surface treatment, not background-only recoloring.
- Gameplay mini-player now uses metadata-only compact layout, draws no controls/expanded panel, and disables mouse/scroll interception and cursor interaction mode. Main Shatsu player controls are untouched. Code: `b686275c6a327c6106a623333314b8aad9f92033`.
- Vanilla Album Sync now adds a soft glass backdrop sheen and rounded low-alpha widget glaze, upper reflection and lower rim while leaving vanilla widget rendering/input intact. Added palette helpers and tests for translucency/focus/alpha preservation. Code: `cdc39030416712c77ce687e70c5bcbbeb657bdd6`, `a9fa09ddb338e7f97f444ed80809b3acf156c846`; tests: `e6baced9907b1dfb58e4d8a80315901f126bd44e`.
- Updated `docs/BETA_2.0_PLAN.md` with full user requirements and acceptance criteria: `5b06f4d36ad322b6ad16459a018b975c3d7133e2`.
- Exact-head Java 25 check-only CI [47532709602](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47532709602) **PASSED** on `047c2bd7c4d4fb41c1f47efc5a8db407cdd63812`; automated checks and client compilation passed, while JAR build, distribution verification and artifact upload were skipped. No JAR, release, merge or backport. Runtime visuals/input remain unverified.
- Next: inspect exact CI result and fix any failure; then continue the remaining Beta 2.0 acceptance work. Respect the no-intermediate-JAR rule.

---

## Latest handoff — pre-JAR source verification (2026-12-05)

- Branch `beta-1.6.9`; source/docs head before this checkpoint `639b05fc7183cb363369e211daf1f493cb9c4618`. Exact Java 25 check-only CI [47528008635](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47528008635) PASSED. Player filter, codec fixtures, client compile and automated checks passed; Build/distribution/artifact steps were skipped.
- Verified earlier user-reported fixes remain in branch: compact + expanded gameplay mini-player Play/Pause removed and Edit Placement preview null-`PlaylistSequence` guarded (commit `884a3c781dfc9f3c91921acc8db313dcb43fe64e`, CI [47391246695](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47391246695) passed); tree-canopy classified as open air after exact 26.3 mapping correction (commit `0289297a7209c7469ed9bd541a2b2e4479766745`, CI [47409682331](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47409682331) passed).
- Current audio classifier remains OPEN / SHELTERED / UNDERWATER; indoor room and cave share SHELTERED. Indoor reverb tuning requires real listening. No runtime acoustic claim.
- Album Sync covers the documented allowlists and safe decorative backgrounds. XP-bar surround and status-bar frame remain unimplemented due unverified exact draw path/dynamic status geometry; semantic indicators remain vanilla. This gap is now explicit in the audit.
- Ready for owner-authorized consolidated **test JAR** so remaining Minecraft 26.3 mixin, GUI-scale, input, compatibility and audio-listening checks can run. No JAR built, no release/merge/backport/publication.

## Latest handoff — Beta 2.0 pre-JAR readiness (2026-12-05)

- The current source candidate is ready for a consolidated test JAR, not final acceptance. Active branch `beta-1.6.9`; the XP-bar surround/status-bar frame remain unimplemented, and indoor reverb tuning awaits real listening.
- Dev.31 fixes partial-row scrolling in plain lyrics and lyric-version lists; regression tests cover short panel heights and wheel scrolling.
- Exact Java 25 check-only CI [47527137618](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47527137618) passed at that exact head. Player filter, codec fixtures, compilation and all automated checks passed. Build, runtime distribution, and artifact upload steps were skipped.
- Final documentation audit corrected stale Album Sync coverage statements; Crafter and nine other new container backgrounds are implemented, and the menu candidate evidence/CI state is current. Added the latest settings/lyrics/Album Sync runtime scenarios to `docs/RUNTIME_VALIDATION.md`.
- No further source change is safe to claim without runtime evidence. The XP/status-bar backgrounds are known unimplemented gaps; Fabric mixin application, visuals, GUI-scale/input, compatibility, acoustic listening and 60+ minute stability remain NOT RUN.
- No JAR has been built. Next is owner authorization for manual workflow `package_jar=true`; then run the runtime checklist against the exact artifact. Public distribution still needs human review of dependency/source/notice obligations and owner license choice. No release, merge, backport or publication.

## Settings Studio and lyrics short-panel scroll audit — 2026-12-05

- Fixed plain-lyrics and lyric-version lists on short panels: both now keep one partially visible row scrollable when the clipped content area is positive. Plain-lyrics rendering and shared wheel/drag scrollbar geometry now use the same content height; this also removes the previous 4px visible-row mismatch.
- Added responsive panel-height coverage and wheel-scroll regression checks for partial plain-lyric and version rows. Empty content remains non-scrollable.
- Static tooltip audit: tooltip width is trimmed to the available panel width and its horizontal position is clamped; it flips above the pointer near the panel bottom. No additional source-level clipping defect confirmed. Actual screen-edge behavior still requires Minecraft runtime validation.
- Code commit: `13475cb6387ad88af21860597440242bcaa6a12d`; test commits: `0d145420e62084b66383764bf3a18efdaa907e59`, `50e1979e361b7a94a8dec0373bdeab0bd8903bf8`. Exact final-head Java 25 check-only CI pending.
- No JAR, runtime test, release, merge or backport. Tooltip appearance, GUI-scale clipping and mouse/scroll behavior in Minecraft remain NOT RUN.
- **Next:** verify exact-head CI; continue Settings Studio input/scrollbar and tooltip runtime acceptance audit. No JAR until explicitly authorized.

## Latest handoff — Settings Studio search coverage (2026-12-05)

- Fixed global settings search: all Album Sync / Minecraft UI controls are now indexed, including source-specific fallback/custom RGB and Player List/Boss Bar toggles. Previously this entire settings group was absent from search results.
- Added `SettingsStudio.albumSyncSearchRows()` and a CoreSelfTest assertion covering IDs 220–236. No settings schema, defaults, persistence or runtime rendering changed.
- Code/test/docs batch committed; exact-head Java 25 check-only CI pending. In-game search usability and GUI scaling remain NOT RUN. No JAR, release, merge or backport.
- **Next:** continue Settings Studio navigation/compact-layout audit; keep fixes grouped and regression-tested. No JAR until explicitly authorized.

---

## Latest handoff — Album Sync HUD boundary audit (2026-12-05)

- Exact latest branch head `91bbc86529cf8661ae366bbdf60cfbf740594fb4` passed Java 25 check-only CI [47493407375](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47493407375); branch head matched. No JAR/package artifact was built.
- Static audit found no additional vanilla HUD overlay that is clearly decorative under the current safe background-only policy. Documented exclusions for gameplay indicators, dynamic/contextual text and camera/post effects in `docs/ALBUM_SYNC_COVERAGE_AUDIT.md`.
- No code, mixin, settings, tests or runtime behavior changed. The exclusion inventory is a conservative design boundary, not a full per-renderer 26.3 descriptor trace. Actual HUD mixin application, visual parity, GUI scales 1–4 and shader compatibility remain NOT RUN.
- **Next:** continue Beta 2.0 work outside expanding HUD tint scope; audit remaining Settings Studio/Album Sync usability gaps, then group safe fixes with regression tests. No JAR until explicitly authorized.

---

## Latest handoff — Album Sync live-preview coverage (2026-12-05)

- Settings Studio preview now displays seven Album Sync samples: menu, containers, hotbar, chat, scoreboard, player list and boss bar. Each uses its existing independent style channel; hotbar slot outlines and boss-bar progress remain neutral.
- Code commits: `5d0a5beb171f51ef8adbdef24c12a3c8d1346972` (preview implementation), `311044006a847ce4fbd4b7efb61cd6cb5d3c1a82` (cleanup), `c72f6a61a4d6b61677bda977080cad54ed9352b7` (move source label into header to avoid footer overlap). Audit `36dc733e7011212567c4f5bc1542d1e209655068`; roadmap `bcd5a6913131ca8a0d63251569244b215cc9bb20`; earlier checkpoint commits `051a920734974e6779c409963da8566a5eb43bb2` and `1210d08df08085b34e08ba9f9e866834810f6520`.
- Exact final-head Java 25 check-only CI pending. Runtime appearance/clipping and actual Fabric mixin rendering remain NOT RUN. No JAR, release, merge or backport.
- **Next:** verify exact-head CI; if green, continue source-backed audit of remaining safe vanilla HUD/screen surfaces. No JAR until explicitly authorized.

---


## Latest handoff — Album Sync live-preview coverage (2026-12-05)

- Expanded the Settings Studio Album Sync preview to show all seven relevant surfaces: menu, containers, hotbar, chat, scoreboard, player list and boss bar. Previously it showed only a menu mock and hotbar.
- Each sample consumes its existing independent `AlbumSync.Style` tint. Semantic hotbar slot outlines and boss-bar progress remain neutral. No new settings/state/mixins/dependencies.
- Updated `docs/ALBUM_SYNC_COVERAGE_AUDIT.md` and `docs/BETA_2.0_PLAN.md`. Existing `AlbumSyncSelfTest` already exercises per-surface style isolation.
- Code commit `5d0a5beb171f51ef8adbdef24c12a3c8d1346972`; audit commit `36dc733e7011212567c4f5bc1542d1e209655068`. Roadmap/checkpoint commits follow; exact-head Java 25 check-only CI pending.
- Runtime preview appearance, GUI-scale clipping and actual Fabric mixin rendering remain NOT RUN. No JAR, release, merge or backport.
- **Next:** verify exact-head CI; if green, continue audit of remaining safe vanilla HUD/screen surfaces and update runtime acceptance matrix. No JAR until explicitly authorized.

---


## Latest handoff — Album Sync options-page regression coverage (2026-12-05)

- Previous exact branch head `fde5ce8fbbbcc46ff81d34ecabba3ab576aeb7c0` passed Java 25 check-only CI [47489216152](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47489216152). Player-response filter, codec test-tone generation and automated checks passed; build, runtime distribution and artifact steps were skipped.
- Added positive allowlist assertions for eight already-supported Minecraft 26.3 options screens: Accessibility, Chat Options, Language Selection, Mouse Settings, Sound Options, Video Settings, Controls and Key Bindings. Updated the candidate evidence matrix and coverage audit with exact source/hierarchy links and semantic exclusions.
- Chat Options remains distinct from live Chat; language search and keybinding capture stay vanilla; Video's Unsupported Graphics Warning remains excluded. No abstract-base or package-wide allowlist.
- Code/docs checkpoint is being committed; exact-head CI pending. Runtime callbacks/visuals remain NOT RUN. No JAR, release, merge or backport.
- **Next:** verify exact-head CI; then audit remaining non-menu Album Sync surfaces and runtime acceptance coverage. No JAR until explicitly requested.

---

## Latest handoff — Album Sync menu coverage (2026-12-05)\n\n- Previous exact branch head `0b9b9795a4afef8e437306d1bcd6d799f34baa64` passed Java 25 check-only CI [47487956009](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47487956009). Automated checks passed; JAR build, runtime distribution verification and artifact uploads were skipped.\n- Added two source-verified ordinary menu screens: `CreditsAndAttributionScreen` and exact `com.mojang.realmsclient.RealmsMainScreen`. Credits roll, disconnect/error screens, external-link confirmation, Realms sub-screens and Realms semantic status/content remain untouched.\n- Added positive/negative regression assertions and updated `docs/ALBUM_SYNC_MENU_CANDIDATES.md`, `docs/ALBUM_SYNC_COVERAGE_AUDIT.md` and Beta 2.0 roadmap.\n- Code/docs checkpoint is being committed; exact-head CI pending. Runtime visuals/callbacks remain NOT RUN.\n- **Next:** verify exact-head CI; then continue source-backed menu coverage audit or move to other Album Sync surfaces. No JAR, release, merge or backport.\n\n---\n\n## Latest handoff — Album Sync surface-control polish (2026-12-05)

- Previous exact branch head `9b006d8301ee56bd0334eee9da24bb03f0b09090` passed Java 25 check-only CI [47486781811](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47486781811). All automated checks passed; build, runtime distribution and artifacts were skipped.
- Fixed a UI mismatch: Player List (235) and Boss Bar (236) had working click handlers and ON/OFF values but were omitted from the animated switch-render predicate. Centralized toggle-row classification in `SettingsStudio.toggleSetting`, included all six Album Sync surface controls, and added regression assertions.
- Updated `docs/ALBUM_SYNC_COVERAGE_AUDIT.md` and Beta 2.0 roadmap. No settings schema, defaults, mixins or rendering behavior changed.
- **Next:** verify new exact-head CI; then continue source-backed audit of remaining vanilla Album Sync surfaces. Runtime visuals/mixin application remain NOT RUN. No JAR, release, merge or backport.

---

## Latest handoff — Album Sync settings menu expansion (2026-12-05)

- Previous exact branch head `6b75f166c01d98f9639d4754a9cf0390e8aea802` passed Java 25 check-only CI [47485595132](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47485595132). Automated checks passed; packaging/build/artifact steps were skipped.
- Added `OnlineOptionsScreen` and `FontOptionsScreen` to Album Sync's strict Minecraft 26.3 menu allowlist. Added positive assertions and negative assertions for abstract `OptionsSubScreen` and `UnsupportedGraphicsWarningScreen`. Evidence: `docs/ALBUM_SYNC_MENU_CANDIDATES.md`.
- Online Options only receives existing decorative background/widget styling; friend/privacy/account actions, async state and confirmation screens remain vanilla. Font rendering remains vanilla. Chat/social overlays and unknown screens remain excluded.
- **Next:** verify exact-head Java 25 check-only CI; then continue source-backed ordinary menu coverage or move to remaining Album Sync surface gaps. Runtime visuals/mixin application remain NOT RUN. No JAR, release, merge or backport.

---

## Latest handoff — Album Sync menu coverage (2026-12-05)

- Verified previous branch head `4748e1606c7973f2e7f06bc82ce54618bf3e6b82`; exact-head check-only CI [47484841135](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47484841135) SUCCESS. Earlier code/test CI [47484811766](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47484811766) also SUCCESS.
- Added `EditWorldScreen`, `WorldCreationGameRulesScreen` and `InWorldGameRulesScreen` to Album Sync's strict menu allowlist. Added positive tests and explicit transient Confirm/Progress exclusions. No new settings, mixins, geometry or input behavior.
- Source evidence and safety notes: `docs/ALBUM_SYNC_MENU_CANDIDATES.md`; coverage audit and Beta 2.0 roadmap updated.
- Code commit `c100d78b9cdc111c8122f3276073bea6a6995e8d`; test commit `71bc9f3940a9b223a443927ada1d749cc16e02d7`; candidate doc commit `8840613a6e8d994c277ac50878a749176dca5217`. Final docs/checkpoint CI pending.
- **Next:** verify exact final branch-head Java 25 check-only CI; if green, continue source-backed ordinary menu coverage or move to next Album Sync surface gap. Runtime callback ordering and visuals remain NOT RUN. No JAR, release, merge or backport.

---

## Latest handoff — Album Sync Crafter coverage (2026-12-05)

- Previous exact commit `066a0b7328728d2340279f88988b4a7155650a50` passed Java 25 check-only CI [47484485134](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47484485134).
- Added source-verified `CrafterScreen` / `crafter.png` to concrete Mixin targets, strict class/texture allowlists and self-test pairs. Its disabled-slot and redstone indicators remain separate sprites and are not tinted.
- Updated [container evidence matrix](docs/ALBUM_SYNC_CONTAINER_CANDIDATES.md), coverage audit and Beta 2.0 roadmap.
- Next: verify exact-head Java 25 check-only CI. Runtime Mixin application and visuals remain NOT RUN. No JAR, release, merge or backport.

---

## Latest handoff — Album Sync 26.3 container expansion (2026-12-05)

- Previous exact checkpoint `f8b0f444abf79158dde7d52469eb678448f048ee` passed Java 25 check-only CI [47483831064](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47483831064).
- Added nine source-verified vanilla container backgrounds: Beacon, Brewing Stand, Cartography Table, Dispenser, Grindstone, Hopper, Loom, Shulker Box and Stonecutter. Evidence: [docs/ALBUM_SYNC_CONTAINER_CANDIDATES.md](docs/ALBUM_SYNC_CONTAINER_CANDIDATES.md).
- Added regression assertions for every class/texture pair and negative exclusions. Crafter deferred; Smithing, Horse and Nautilus excluded.
- Next: verify exact-head Java 25 check-only CI. Runtime Mixin application, visuals and mod/shader compatibility remain NOT RUN. No JAR, release, merge or backport.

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

## Album Sync HUD controls — implementation follow-up (2026-12-05)

- Implemented independent scoreboard sidebar, playerList panel and bossBar background preferences. Existing scoreboard setting remains unchanged; missing legacy fields normalize to OFF for player list and boss bar.
- Updated AlbumSync.Style, all preference mutators (preserve sibling values), AlbumPlayerListMixin, AlbumBossBarMixin, and Settings Studio rows 234–236 (“Scoreboard sidebar”, “Player list background”, “Boss bar background”).
- Added regression checks for per-surface style isolation, settings round-trip, old grouped-scoreboard migration and mutator preservation. No user settings files were changed.
- Corrected the container audit using 26.3 class-hierarchy references: furnace subclasses are all explicitly supported; ItemCombiner's Anvil is supported while Smithing remains excluded by texture; several other vanilla containers remain intentionally vanilla. See docs/ALBUM_SYNC_COVERAGE_AUDIT.md.
- Relevant code commits: 43c8ae0b51e09e5b6678adcfa70772bef0325b5d, fde96de5adc884ce5d40fe9780c6fe6f1b16fe26, eaca751c2325af28ba4962e174edacdff57dc5ee, 64c4e9e25d26f1d15000542fb203a2ceda04ee3f, e24201b78f6a00a70fed6714f653582425321f18, b2458ed83930dab8199b86d1bd1447f496cde7f0, 6292ff1cc85000f0557677e885f2c13b2db1c6b2, 9fa6473d065d2ec60408d7d0b5b497a1b08b0b9b, 50b27b9169556728fcf566b34dc49f0d17f659d3.
- Latest audit document update: 5dab1abac2d8d54397a2502998ca3d335ed20b2c. Legacy Style constructor is also guarded so the old eight-argument form does not turn on new surfaces. Test commit: 50b27b9169556728fcf566b34dc49f0d17f659d3. Final docs-head CI remains pending.
- Runtime Fabric callback/mixin application, visual output, shader/mod compatibility and all manual scenarios remain NOT RUN. No JAR, release, merge or backport.
- Next: verify Java 25 check-only CI for the final code/docs head; then decide whether any currently vanilla-only 26.3 container screens merit inclusion after verifying each texture/draw site. Keep packaging deferred.

---

## Album Sync coverage audit — 2026-12-05

- Applied the Minecraft UI & Rendering, Runtime QA and Fabric Mixin Compatibility review roles to the current Album Sync paths. Full evidence and matrix: [docs/ALBUM_SYNC_COVERAGE_AUDIT.md](docs/ALBUM_SYNC_COVERAGE_AUDIT.md).
- Audit source head: `9a5110827c24ebc7bd8658cf952e1854d14271c8`; exact-head Java 25 check-only CI [47480847261](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47480847261) PASSED. Audit commit: `05a0b85fff5ad2a8fd958e95b7c7a936f0df2668`; new docs-head CI must be checked before marking it green.
- Confirmed gaps: Scoreboard preference also gates player-list and boss-bar backgrounds despite UI label “Scoreboard backgrounds”; container mixin targets are broader than exact class-name runtime allowlist; menu allowlist remains intentionally limited; existing tests do not prove Fabric callback or mixin application at runtime.
- No source/runtime changes, preference schema/default changes, JAR, runtime validation, release, merge or backport.
- Next: inspect exact Fabric/Minecraft 26.3 class hierarchy and render targets for container screens; decide whether player-list and boss-bar controls should be independent or grouped/renamed before changing preferences. Add migration-safe tests first. Keep all runtime scenarios NOT RUN until actual Minecraft session.

## Beta 2.0 architecture map — 2026-12-05

- Completed source-verified mapping of client lifecycle, main menu/navigation, playback/provider/queue ownership, theme/settings flow, HUD registrations and Album Sync integrations. Full map: [docs/ARCHITECTURE_MAP_BETA_2.0.md](docs/ARCHITECTURE_MAP_BETA_2.0.md).
- Audited code at parent source SHA `d4e0c75e2be5e7fb2c780960455f46041e65be16`; exact-head Java 25 check-only CI [47480470205](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47480470205) completed SUCCESS. This audit made no source/runtime changes.
- Confirmed owners: `ShatsuClient` composes shared client-lifetime services; `ProviderSession/PlaybackCoordinator` own provider and authoritative playback state; `PlaylistSequence` owns local sequence policy; `LyricDisplay` owns shared visual preferences; `AlbumThemeController` derives current-track palette; `SettingsStore` persists visual/app preferences.
- `SearchScreen` remains the large root UI/controller with `MenuNavigation<PageState>`; `AuxiliaryScreen` reuses its style and persistent player. Existing shared geometry/chrome helpers should be extended rather than replaced.
- Album Sync is opt-in and scoped: Fabric callbacks cover an explicit menu allowlist; optional mixins cover selected container, hotbar/scoreboard, chat, player-list and boss-bar decorative backgrounds. It is not a global replacement of all Minecraft screens or semantic UI.
- Architecture-map commit: `020d2a1b94f864e5a1a5455e745df725957a7396`. This is documentation-only; no JAR, runtime test, release, merge or backport.
- Next: focused Album Sync coverage audit using the Minecraft UI & Rendering and Runtime QA roles; compare expected surfaces against allowlists/mixins and tests before any code changes. Exact-head CI for this checkpoint must be verified before marking it green.

## Tooling integration — Shatsu specialist agents (2026-12-05)

- Added seven Shatsu-specific agent role definitions under `docs/ecc/agents/`: Minecraft Runtime QA, Minecraft UI & Rendering, Audio & Acoustics, YouTube Music Integration, Fabric Mixin Compatibility, Dependency & License Auditor, and Repository Architect Mapper.
- Updated ECC routing guide, root `AGENTS.md`, and Beta 2.0 roadmap with activation triggers and guardrails. They complement existing nine ECC roles and six Ponytail skills; use only relevant roles per task.
- Documentation-only change. No source/runtime code, dependencies, hooks, local agent-host installation, JAR, artifact, release, merge or backport. These are repository-local instructions, not independent agents executing in parallel.
- Parent before this integration: `56e3aa0d669bd41b5b698761e47160681920fb37`. Previous latest-head CI for that parent: run `47480140419`, SUCCESS. New documentation commit CI must be checked against its exact SHA before claiming green.
- Next: verify exact-head CI. Then route future Shatsu work through the appropriate specialist(s), keeping runtime acceptance distinct from compile/self-tests and preserving the owner's packaging deferral.

## Tooling integration — Ponytail (2026-12-05)

- Added the six upstream Ponytail skills under `.agents/skills/` and appended compatible smallest-complete-change guidance to the existing root `AGENTS.md`; the existing Shatsu/ECC workflow instructions remain intact.
- Upstream: `DietrichGebert/ponytail`, pinned to commit `ebd8654c2c627f721eb8f9c0d1bd4090a29f9e10` (MIT). Skills include ponytail, review, audit, debt, gain and help.
- This is repository-level rules/skills integration only. It does not install a machine-level plugin, add executable lifecycle hooks, or automatically activate modes in every agent host. No runtime code, dependencies, game JAR or release changed.
- Next: use project skills when supported by the coding agent; refresh from upstream deliberately rather than auto-running external hooks.

---

## Beta 2.0 latest checkpoint — Dev.29 (2026-12-05)

**Status: implementation committed; Java 25 check-only CI pending on the latest test commit. No JAR or in-game validation.**

- Active branch `beta-1.6.9`; target Fabric 26.3 / Java 25. Previous verified CI: run [47472835425](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47472835425), exact code SHA `495f10043f605210604d862f55a0ccf58e64f1e8`, SUCCESS; compile and automated checks passed, packaging steps skipped.
- Extended opt-in Album Sync menu styling to the vanilla resource/data-pack selection screen and skin customization screen. Existing global menu toggle, album/theme/custom source, opacity and intensity remain authoritative; no new settings or defaults.
- Added allowlist regression assertions for both screens and explicit exclusions for chat/social overlays. Code commit `312267cccb405014a12d9664920422ee8286ec30`; test commit `022892dfd42eaa57e8ecb7eaec02865ece3ba000`.
- CI run `47479363491` was triggered for code commit `312267...`; test commit `022892...` is later and must receive its own exact-head CI confirmation. No JAR built; runtime screen appearance remains unverified.
- Current verified scope: vanilla title/death/world/multiplayer/options plus pack/skin settings; inventory/container, hotbar, chat backgrounds, scoreboard/player-list panels and boss-bar backgrounds have separate opt-ins. Gameplay semantic indicators, player/team colors, ping/hearts/scores and boss progress remain untouched.
- Next: verify CI for exact head `022892...`; if green, continue only with source-confirmed safe vanilla menu/HUD surfaces. Keep packaging deferred until the owner explicitly asks. No release, merge or backport.

---

## Beta 2.0 latest checkpoint — Dev.24 Phase 1

**Status: Phase 1 source changes prepared. Exact Java 25 CI and Minecraft runtime acceptance pending.**

- Active branch: `beta-1.6.9`; parent source head: `92181673a0cefc2812b4f4440f5f9c63bdaf89a5`; target Fabric 26.3 / Java 25.
- Removed Play/Pause from both compact gameplay mini-player and expanded floating player, including its geometry and hit target. Previous/next and open/expand remain; main Shatsu player transport is unchanged.
- Hardened `TrackNavigation` for a missing optional `PlaylistSequence`. The placement editor preview intentionally constructs a mini-player without a gameplay sequence; previous/next are drawn disabled there, and provider fallback navigation no longer dereferences a missing sequence.
- Updated `MiniPlayerLayoutSelfTest` for compact/expanded control geometry without a playback-toggle hit target.
- Exact Java 25 CI and runtime editor verification are pending. No JAR has been built; no release, merge or backport is authorized.

## Beta 2.0 latest checkpoint — Dev.23 (2026-12-04)

**Status: Dev.23 gameplay HUD and library visual redesign source changes are complete. Exact Java 25 automated checks passed. Minecraft runtime acceptance remains pending.**

- Active branch: `beta-1.6.9` (legacy branch name); target Fabric 26.3 / Java 25. Current source head: `67d885ae993b1fb2ef93971932c7bf9dc9f3ea76`. Product target remains Beta 2.0.
- User feedback driving this batch: the gameplay HUD still looked like the previous box with recolored surfaces, and Library/queue controls still used pixelated font symbols.
- Reworked `MiniPlayerLayout` compact geometry for artwork-left/right/off, non-overlapping metadata, progress and transport. Controls remain visible but only interactive in the explicit cursor mode. Artwork on the right moves controls to the leading edge.
- Rebuilt `MiniPlayerHud` composition: menu-aligned glass card, framed cover, two-line title/artist, tall-layout playback status, progress rail/knob and circular primary play/pause control. Expanded panel now has a NOW PLAYING header, status pill, seek knob, UP NEXT count and individually surfaced queue rows with artwork placeholders.
- Reworked `LyricsBoxHud` to share the menu-aligned HUD shell, framed artwork, LYRICS subtitle/status chip and an active-line card with an accent rail. Existing lyric timing, motion and input behavior remain intact.
- Replaced Library, playlist, queue, bookmark and compact navigation font symbols (play, favorite, grip, close, plus and chevrons) with cached antialiased masks routed through `MenuChrome`. Existing hitboxes/actions are retained.
- Added regression coverage for antialiased icon masks and compact HUD visual geometry. `MiniPlayerLayoutSelfTest: 46 checks passed`; `CoreSelfTest: 3224 assertions passed`; `ArtworkSelfTest: 36 assertions passed`.
- Exact Java 25 check-only CI [47365096846](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47365096846) **PASSED** at the exact source SHA `67d885ae993b1fb2ef93971932c7bf9dc9f3ea76`. `compileClientJava`, `compileTestJava`, Gradle `check` and all automated checks passed. Build, runtime distribution, artifact upload and redistribution-evidence steps were skipped.
- Version is now `0.1.0-beta.2.0-dev.5`. No new dependencies, settings IDs, playback state, persistence schema or queue/session changes. No Dev.5 JAR has been built.
- Runtime acceptance remains pending: inspect the redesigned HUD at GUI scales 1–4, art left/right/off, compact/single/tall layouts, cursor mode on/off, album/custom/light/dark themes and transparency. Verify expanded panel seek/queue hitboxes and no world-input leakage. Inspect Library/playlist/queue icons for crispness, centering, hover/disabled states and snapshot transitions. See `docs/RUNTIME_VALIDATION.md`.
- The previous Dev.4 test JAR was built and recovered from workflow #522; that run failed only in the later dependency-evidence fetch when the runner connection reset while requesting `LGPL-2.1.txt`. That artifact does not include Dev.23 changes.
- Next: wait for owner authorization before packaging the new Dev.5 consolidated test JAR, then perform Minecraft runtime acceptance. No release, merge or backport is authorized.

# Shatsu — live session handoff

## Dev.21 historical checkpoint — 2026-12-04

- Final source code head: `3ff21a6cd2bb5828e6846ba8f62f58815675e333`.
- Exact Java 25 check-only CI: [47325210639](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47325210639) **PASSED** at the exact code SHA. `compileClientJava`, `compileTestJava`, Gradle `check` and all self-tests passed; `CoreSelfTest` passed 1,961 assertions. JAR build, distribution and artifact steps were skipped.
- Shuffle, repeat, repeat-one and left/right chevrons now use cached antialiased coverage masks through the shared renderer. SearchScreen, AmbientScreen, gameplay mini-player and Settings dropdowns reuse the same geometry. No per-frame stroke/array allocation for shuffle/repeat.
- No new dependencies, settings, playback state or persistence changes. The remaining glyph/artwork audit was completed in Dev.22; see the latest checkpoint above. No JAR or Minecraft runtime test.




## Dev.12 — responsive compact quick-panel geometry (2026-12-04)

- Added `QuickPanelLayout` as the shared, pure geometry source for the compact quick overlay panel, header actions, search field/button and scrollable list bounds. Narrow panels use compact header labels and hide actions that cannot fit rather than drawing/clicking outside the panel; regular-width header placement is preserved.
- Search EditBox now uses the measured responsive input rectangle. Search action button is omitted when there is insufficient room, leaving Enter-to-search available. The compact playback dock is hidden below 170 logical pixels so its transport hitboxes cannot spill outside the panel.
- Compact Now Playing layout now supports narrower widths (down to the verified geometry threshold) with smaller artwork/action controls. Queue footer actions share responsive draw/click bounds; queue Add Mix and reorder affordances are gated where they would overlap, while selection/removal remain available.
- Added `QuickPanelLayoutSelfTest` to Gradle `check`: 14 viewport widths × 6 heights, panel/child containment, header/search non-overlap, usable search input bounds and compact player control containment.
- Code commits: `e2e22e0a6e41f09733206fc1f7f201f49328ca99` (layout), `2e96ed8bc269b5169581fddf4fdc8b6a58d3ad88` (tests), `5307ad150c873d718493d050e137f1da1f125770` (SearchScreen integration), `27974e9a635078e5152b94d2a3130923201ff5b7` (PlayerLayout), `920747afb435096a5d17af593881c71417a8e47b` (Gradle registration), `0d1c468aa9861de244fd4da39fc74955ced5e297` (input bounds hardening), `83513dfb56e92ff790620e649b143e4e64f7b12b` (expanded boundary tests/current code head).
- Exact Java 25 check-only CI run [47284310344](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47284310344) is IN PROGRESS at head `83513dfb56e92ff790620e649b143e4e64f7b12b`; do not claim green until completed. JAR/artifact packaging remains skipped. No Minecraft runtime validation.
- Static review: no new playback/provider/session/queue state; existing shared playback and queue actions remain authoritative. No external API, dependencies, network, credentials or settings schema changes. Runtime cursor/render alignment and smallest real device layouts remain unverified.
- Exact next task: verify CI run 47284310344. If green, audit compact queue action affordances and expansion/collapse/focus/input routing across narrow sizes; if red, fix the first failing diagnostic before more feature work. Continue with the existing single playback session and queue. No JAR until all Beta 2.0 work is complete and the owner explicitly requests it; no release, merge or backport.
Updated 2026-12-04. Repository: Katsuraz/Shatsu-Music.

## Current priority — Beta 2.0

### Beta 2.0 Dev.8 — compact overlay drag-to-seek
- Code commit: 5443aef1c1f5cf06c9c9bdd8fd1910a7cd3e8a11. Compact Now Playing seek bar now starts the shared guarded seek-preview flow on press, supports drag updates through existing mouse handling, and displays preview time/progress until release. Existing generation/track identity checks protect against stale seek completion. CI pending; no JAR/artifact or in-game test.

### Beta 2.0 Dev.7 — scrollable Now Playing queue preview
- Code commit: c383e57669db91da75198d75f36f8080eec2f5da. The split Now Playing queue preview now supports fractional wheel scrolling, animated row offsets, scroll-aware hitboxes, and stale-entry checks against the absolute queue index. Scroll resets when provider generation, queue revision, or current entry changes.
- Exact Java 25 check-only CI run [47187783714](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47187783714) PASSED on the final commit. No JAR/artifact or in-game test.
- Next: finish gameplay mini-player queue/overlay interaction polish, then remaining settings/HUD and Album Sync coverage. Keep packaging deferred.
 
### Hotfix — YouTube Music volume resets on track changes (2026-12-04)
- Active branch `beta-1.6.9`; hotfix head `581bec34dff8ea992dab20e8849d40268048c0ad`.
- Added track/document-aware volume memory. It retains the last user-selected YouTube Music volume when a new page reports its default, then reapplies it when the new player is PLAYING or PAUSED. Retry is bounded to 8 attempts within a 45-second window.
- QueueMemory now loads/saves the preference without replacing it with a new track's initial 100%; slider and keyboard volume choices are recorded immediately. Same-track volume adjustments update the preference. Local audio remains independent.
- Exact Java 25 no-JAR CI `47184811017` PASSED; `VolumeSelfTest` reports 29 assertions passed. Build/check only: no JAR or artifact generated.
- In-game YouTube Music transition testing remains pending. No release, merge or backport.



**Latest checkpoint — Dev.6:** the gameplay mini-player now has an optional, explicitly enabled mouse-interaction mode, responsive shared hitboxes and an expandable entry into the existing F6 Now Playing view. Previous/play-pause/next route through the existing player/queue; mouse input is contained while the cursor is released, and narrow GUI widths cannot activate the mode. Exact Java 25 no-JAR CI passed on `30eecd4fab9a23660f4c974bb431153533e2201c` (run [46650382966](https://github.com/Katsuraz/Shatsu-Music/actions/runs/46650382966)); the new layout test reports 18 assertions passed. No JAR/artifact or in-game/runtime test. Remaining: full queue-in-overlay interactions and polish, settings/HUD coverage, remaining Album Sync surfaces and the Beta 2.0 acceptance gate.

Beta 2.0 dev.4 — grouped Album Sync container/HUD adapters. Dev.3 exact no-JAR CI 46597768602 at da2671ada5fa869a9434ba0c7398933fe49830d5 PASSED; all packaging/redistribution/artifact steps skipped. Dev.4 adds independent persisted container, hotbar, chat and scoreboard controls (default off, including migration); source-specific settings rows and representative hotbar preview. Container mixin scopes original background blit calls to InventoryScreen, CreativeModeInventoryScreen, ContainerScreen, CraftingScreen, AbstractFurnaceScreen (vanilla furnace variants), MerchantScreen, ItemCombinerScreen (Anvil only), EnchantmentScreen and exact vanilla texture names/creative tab prefix; draws an inset translucent wash before vanilla labels/items/entity and progress sprites. No slot geometry, inventory/input/server data changes. Hud hook wraps extractItemHotbar decorative base/offhand/selection sprites only, preserves original draws and adds tint/border before items. Scoreboard and chat modify only neutral black fill colors, preserve original alpha and non-neutral semantic colors; chat tag paths untouched. Separate optional client mixin config with require=0; original rendering kept, master/surface off yields no overlays or changed color. No shader changes or new dependency (loader-provided MixinExtras WrapOperation; verified Fabric Wiki and 26.3 source browser method signatures including com.mojang.renderpearl.api.pipeline.RenderPipeline, GuiGraphicsExtractor.blit/blitSprite, Hud.extractItemHotbar/displayScoreboardSidebar, ChatComponent.DrawingBackgroundGraphicsAccess/DrawingFocusedGraphicsAccess.fill, exact relevant container background methods; sources https://mc-packet-reference.netlify.app/26.x/source/net/minecraft/client/gui/ and https://wiki.fabricmc.net/tutorial:mixin_introduction). Reuses shared cached palette/style. Expanded AlbumSyncSelfTest before changes for defaults, migration, per-surface independence, neutral background alpha/pass-through, texture/sprite allowlists, cache, disabled state. No new RED run observed, CI pending. Sequential ECC planner/architect/docs/TDD/Java/code/security reviews, no independent agents. Static review identified optional injection and palette scopes; runtime mixin applicability, visual layering and mod compatibility still unverified. Creative tab texture path and resource pack appearances require actual game validation; unknown containers/other mod screens, bossbar/playerlist/tooltips and unverified decorative sprites remain vanilla. No JAR generated/requested, no publishing/backport. Next after green: finish remaining Shatsu UI consistency, lightweight/shared settings and safe optional remaining Album Sync surfaces, then Beta 2.0 optimization/audit before moving into Beta 2.1. Do not treat this as all Beta 2.0 done.


Beta 2.0 dev.3, Batch C first coherent settings/Album Sync adapter group. Previous check-only CI 46596587733 at f8c6a43737afdc23987544389cca6843bc0afbb1 passed all checks; packaging, distribution, uploads and audit skipped as requested. New Looks > Minecraft UI settings page (same settings geometry, choice, toggle, slider, scroll, search, undo and preview components). Album Sync master OFF by default, sources album/Shatsu/custom/vanilla, intensity, opacity, background/button toggles, configurable missing-cover fallback, source-specific rows, RGB and reset. Independent global preference stored in SettingsStore record with null-safe legacy default, not theme profile, preventing theme import from enabling global style; undo includes global settings. Derived style cached by preferences and palette colors; no downloads or GPU allocations in adapter. Actual first rendering adapter registers Fabric ScreenEvents.AFTER_INIT, afterBackground and afterForeground per allowlisted vanilla pause/options screen, uses Screens.getWidgets and only decorative outlines of allowlisted visible active widget classes. Unknown/custom screens excluded; no new mixins, no global tint, no layout/text/item/gameplay changes. Inventory/containers/hotbar/scoreboard/chat and full sprite skinning remain pending; don't claim they work. Verified actual FabricMC/fabric-api 26.3 source ScreenEvents.java, Screens.java and ScreenMixin.java via public repository, confirms events reset on re-init, afterBackground after vanilla extractBackground and afterForeground before tooltip pass. 26.3 GUI signatures cross-checked with https://aldak0.ru/javadoc/26.3.x/net/minecraft/client/gui/components/AbstractWidget.html and https://github.com/MaxLeiter/vellum/blob/main/docs/MC_26_3_GUI_API.md; exact compile check remains pending. Existing RGB slider hit parity corrected and settings animation uses reduced-motion budget. New AlbumSyncSelfTest covers migration, ranges, source and per-surface independence, reset, persistence, profile isolation, allowlist and fallback. ECC planner/architect/docs lookup/TDD/Java/code/security sequential perspectives used; no independent agents, no observed new red run, no runtime tests. Test-only CI, no mod JAR, no release/backport. Next after green: actual container and HUD decorative adapters with source-verified geometry/texture identity, finish remaining UI consistency work, then D polish. Beta 2.1–2.5 remain later scope.


Dev.2 repair ee85aee487d43a40e319aeeedf12a93c1f6613ff exact CI 46595496869 completed successfully (compilation, self-tests, distribution and artifact). No new in-game evidence. Owner instruction (2026-12-01): defer all intermediate mod JAR packaging, artifact uploads and requests for manual Minecraft testing during the current planned development work. Continue grouped implementation and automated Java 25 compile/check, existing self-tests, codec and JS tests on exact commits. On the active development branch CI defaults to checks only (compileClientJava/check, excluding jar and sourcesJar); full packaging, runtime distribution validation and dependency redistribution audit are opt-in via the manual Build Shatsu workflow with package_jar=true, only after the agreed planned scope is complete and owner requests the consolidated test JAR. Existing artifacts and submitted 1.9 stay unchanged. No public release/backport without existing authorization. Do not treat compile/check as packaging or runtime validation. Next implement grouped Batch C (settings and safe Album Sync UI adapters). Packaging is not a requirement for intermediate CI acceptance.


Beta 2.0 dev.2 CI 46594855848 FAILED at b8a83d54eec99c924a3e79b41698f8ff2eade320: compileJava/compileClientJava/compileTestJava and jar passed; AlbumExperienceSelfTest 410 assertions, MenuShellSelfTest 257, codec fixtures and preceding self-tests passed. First failure settingsSelfTest line 16 'manual theme fallback'. Root cause: Batch B MenuLook interpolated background/end even after album target cleared; previous contract requires immediate manual fallback. Restore immediate manual background/end/accent while retaining valid album-to-album interpolation and reduced motion. Existing assertion unchanged; add tick-spaced album transition, explicit disable and missing artwork fallback regressions. No feature removals, no test bypass, no dependencies or version change. ECC build-error-resolver/TDD/Java/code-review perspectives applied sequentially, existing failing run is RED evidence; full retry pending. Runtime unverified, no release/backport; do not continue features until green.


Beta 2.0 Batch B music-view and album lifecycle candidate (0.1.0-beta.2.0-dev.2), 2026-12-01. Batch A exact CI 46584452777 passed. Added responsive wide Now Playing split with artwork/metadata/real status, measured spectrum, Both/Lyrics/Queue detail tabs, full-view shortcuts, real timed lyric highlights and queue preview actions guarded by provider generation/revision/current entry, exact local order/index, and current queue identity. Existing transport/progress/volume, full queue editing, retry/reconnect, favorites and local controls preserved; existing compact layout remains fallback. Shared theme-aware row surfaces for Home/search/queue, existing entrance animation extended to full menu with inverse pointer transform, reduced-motion budget now applied to scroll snapping, page effects and cover transition, avoid showing indefinitely stale cover. AlbumThemeController runs from client tick regardless of visible UI, uses existing artwork cache/workers with palette-only entry (no texture allocation), shared in-flight cover decode/download, current confirmed track/generation/URL, bounded 900ms grace, stale-result rejection and manual fallback. Menu/album/HUD look updates removed from active music render paths, shared forced album look available for upcoming Minecraft visual adapters. No vanilla hooks yet; opt-in Album Sync controls/adapters belong to C. No new dependency, auth/URL allowlist changes, profile schema changes, playback/audio/lyric source changes or release. Sequential ECC planner/architect/TDD/Java/code/security perspectives: targeted source/diff review, geometry/queue stale checks, bounded worker and client-thread lifecycle, tests for split layouts, hit parity, album changes/rapid skips/no art/disconnect. Test-first design, no observed RED run; Java 25 full verification in CI, runtime unverified. New AlbumExperienceSelfTest registered in check. Remaining B/C work: fully unify auxiliary/dock side-player, settings categories, full surface audit, safe vanilla theme hooks with actual target source verification, closing animation and HUD refinement. Do not claim entire Batch B plan completed or full compatibility until these pass.


2026-12-01: reviewed owner's 198.1s showcase from sampled frames, added reference-inspired compact split-view/persistent player, unified settings, optional glass and focused 2D lyrics/queue, plus explicitly requested optional Minecraft-wide Album Sync to docs/BETA_2.0_PLAN.md (revised scope). Album Sync default OFF, shared confirmed-track palette lifecycle, vanilla pause/settings/widgets/container/HUD decorative adapters, per-surface controls, intensity/opacity, reduced motion, fallback and compatibility gates. Preserve vanilla input/item/status semantics, skip unsupported mod screens; no world/shader recoloring or re-enable dormant sky renderer. Batch A exact CI 46584452777 PASSED at ec19bc2a68a3516da5384d1ea8197439ae56e28a; artifact 15456178184; no runtime confirmation. Next B reference-inspired music views/motion + shared palette lifecycle, then C settings/all surfaces/Album Sync, D acceptance. 2.1–2.5 unchanged. Documentation-only; no release/backport/Java changes.


Beta 2.0 Batch A commit db2a107ccd9943634f1380099dc0b8561a269a11 has no workflow runs or check runs despite open draft PR #1, verified via exact SHA queries. Build-error-resolver perspective: missing CI trigger, not a diagnosed Java compilation failure. Add active beta-1.6.9 branch to existing read-only Build Shatsu push trigger; retain PR and manual triggers, existing Gradle/self-test/codec/distribution steps and permissions. No release workflow or Java runtime changes in this retry. Verify the new exact commit before Batch B. Local JDK 21 exists but target Java 25 full build not locally available. No release or backport.


Beta 2.0 internal Batch A foundation candidate (0.1.0-beta.2.0-dev.1). Replaced five mutually exclusive SearchScreen page flags with bounded MenuNavigation root route/history, restores child selection and fractional scroll (clamped to fresh data), clears pending destructive/drag/modal state on route changes; Escape prioritizes modal/drag/subpage/back, Quick Search Escape and explicit F8/close retain exit behavior. Wide header gives direct Library and Settings access, compact header adds Setup and uses shared draw/hit rectangles, persistent dock remains existing shared implementation. Semantic MenuStyle derives from existing theme/font colors with contrast-safe controls; shared MenuChrome button used by auxiliary and browser chrome, lyric editor and Ambient; main modern buttons use same palette, retain configured legacy/gloss finish, marquee, shadow and transition capture. No new provider session, audio, lyric provider, CEF texture/input mapping, config schema or saved preset changes. Added MenuShellSelfTest for navigation bounds/history, scroll restore, hit geometry and contrast; test source written before implementation, local Java execution unavailable, red run not performed. ECC sequential planner/architect/TDD/Java/code/security perspectives: inspected exact route writes and existing APIs, bounded state, no data/credential transfers or new dependency, reviewed source edits; no independent agents or runtime validation. CI pending. Remaining A follow-through: verify exact CI and runtime; shared persistent player already reused, further local/dock integration and visual page extraction belong to B/C, as do full unified shell and settings. Do not publish or backport. No direct Kangetsu comparison yet.


Beta 2.0 roadmap received 2026-12-01. Supersedes previous 1.9 feature freeze and stale next-batch entries for future primary development only. Read docs/BETA_2.0_PLAN.md before coding. Static audit at dd49c27dcf868e6892b9839e9f374c35c649be24; source baseline 869239bd52801dbae95a76e168a3603f872a0319 CI 46514385870 passed; latest listed primary CI 46519306792 passed, no exact ECC-head CI and no Java runtime diff after tested baseline. Latest 1.21.11 CI 46578265421 passed (runtime unverified). Next: grouped Beta 2.0 batch A, shared design tokens, navigation/shell, layout/actions, tests; then music views/motion, settings/all surfaces, regression/performance. Use sequential vendored ECC definitions, not independent agents. Later 2.1 audio, 2.2 karaoke, 2.3 timeline, 2.4 rooms, 2.5 polish deferred. No runtime edit, release, backport or version bump in plan checkpoint. CurseForge 1.9 file 9939005 untouched.

## Resume here
- Active development branch: `beta-1.6.9` (branch name retained despite newer version).
- Active draft PR: https://github.com/Katsuraz/Shatsu-Music/pull/1
- Primary target: Fabric 26.3, Java 25. Main branch remains Beta 1.6.8; do NOT restart from it.
- Latest feature version: **0.1.0-beta.2.0-dev.2** (internal Batch B candidate).
- Last feature checkpoint commit: `869239bd52801dbae95a76e168a3603f872a0319`.
- Beta 1.8.4 exact run 46505070791 passed, artifact 15420096516. Beta 1.8.5 intermediate regression run 46506586781 passed (older label); exact 1.8.5 CI 46506963470 passed, artifact 15419134882. Exact 1.8.6 CI 46508260999 passed, artifact 15421308198. Exact original 1.9 CI 46509272853 passed (artifact 15422431289); motion polish CI 46512439908 passed; HUD fallback CI 46513648600 passed; latest exact transport polish CI 46514385870 passed, artifact 15422344963.
- 1.6.9 CI also passed: https://github.com/Katsuraz/Shatsu-Music/actions/runs/46454190862
- User runtime report 2026-12-01: 67/69 applicable checks marked tested; exact installed version unspecified, later user reported motion, inconsistent menu sizes, translation/romanization, non-rotating disc and invisible particles. Latest verified offered build 1.7.8; 1.7.9-specific validation remains pending. See active branch docs/RUNTIME_VALIDATION.md. No public release approved.
- Handoff-only documentation commits may be newer than the last feature commit; check current head and CI.

## Last completed work
- 1.6.8: local SourceDataLine PCM output, live software volume, estimated cave/underwater DSP (not native SPR).
- 1.6.9: prefetch, same-format gapless output, 0/2/4/6/10s crossfade for local folder queues; fallback on incompatible formats or missed prefetch.
- 1.6.10: offline ID-only playlist store, numbered playlist creation, choose/filter, add/remove, delete confirmation, ordered local playback; separate from YouTube library.

- 1.6.11: typed local playlist creation/rename, two-click reorder, saved local audio preferences, regression tests; CI passed, runtime pending.

- 1.6.12: local shuffle, repeat off/all/one, preferences v1 migration, bounded automatic unreadable-song skipping; manual selection remains explicit. Standalone queue test and full CI passed; runtime pending.

- 1.7: native custom theme library, 12 named slots, save/load/rename/delete with confirmations, named import/export, legacy compatibility, async filesystem operations; CI passed, runtime pending.

- 1.7.1: optional independent HUD palette/font/surface/opacity in HUD editor Appearance tab; applied to lyrics, mini-player, toast, persisted with legacy shared fallback; CI passed, runtime pending.

- 1.7.2: Classic/Slim/Artwork card mini layouts, actual preview and shared collision/placement geometry, opt-in volume/seek/layout keybinds, text-input protection, geometry regression tests; CI passed, runtime pending.

- 1.7.3: persistent per-song timing, native timed LRC editor and local overrides, enhanced LRC word timestamps, conservative matching improvements; CI passed, runtime pending.

- 1.7.4: local supplied translation/romanized timed LRC variants, saved mode, original fallback, async loader, word pause export; tests and docs committed. Automated translation is not implemented. CI passed, runtime pending.

- 1.7.5: combined listening stats (online/local, day/week/provider), separate local song resume, confirmed reset retaining resumes, periodic update checks with failure backoff and stale metadata disclosure, unskip; tests committed. Local resume recreates folder queue, not original playlist ordering. CI passed, runtime pending; no public feed publication.

- 1.7.6: measured local post-DSP frequency bands with UI-demand gating, malformed prefetch recovery, browser open timeout/retry, account probe scoping and stale library invalidation, queue capture fix; tests committed. Online measurement still uses existing supported browser route. Corrected CI passed; runtime pending.

- 1.7.7: optimized artwork blur, bounded HUD cache and worker cleanup, coalesced persistence and retry, resize/input and stale search fixes, ambient adaptive quality, reduced visual load, regression tests and runtime checklist. CI passed; runtime pending.

- 1.7.8: 54 curated themes, 21 independent HUD palettes, 10 quick setups, searchable gallery, multi-term settings search, basic/advanced grouping, improved compact geometry and profile resize, regression tests. CI passed; runtime pending.

- 1.7.8 release audit: current README, mod metadata, roadmap, third-party preliminary inventory and distribution validation; runtime-only CI artifact. Packaging CI passed; license/runtime validation pending. Version unchanged.

- 1.7.9: same-recording lyric continuity and refresh recovery, local LRC safety, same-video metadata retention, malformed response backoff, release held browser input on blur, account identity invalidation, regression tests. CI/runtime pending.

- 1.8: grouped visual/UI polish, waiting lyric animation in HUD/main/Ambient, fractional scrolling, uniform auxiliary/browser panel sizing, independent HUD colors/HSV picker, shared mini appearance, particle/disc improvements and direct Offline Music shortcut. CI/runtime pending. Automatic translations/romanization still need supported provider/reference; manual sidecars remain.

- 1.8.1: fix failing contrast-safe karaoke reset assertion; add bounded right-to-left marquee to overflowing text across native screens, mini-player and notifications, full-line karaoke clips and reduced-motion fallback. Timing tests added. CI/runtime pending; exact version commit above.

- 1.8.2: true fractional, critically damped scrolling, fixed version list hitboxes and reduced-motion snap; softer menu easing; three quick setups (Cinematic/Normal/Minimal), album artwork lyric layout, shared Looks editor reached from HUD and mini-player with actual style sample, optional advanced separate HUD styling retained. CI/runtime pending.

- 1.8.3: native shared HUD Looks page, color modes including independent album colors, background-only transparency and actual HUD layout/behavior controls; direct placement overlay. Fullscreen album lyric redesign and aligned transport, settings subtabs, dropdown metadata, song cards and mini player. Regression tests added. Runtime screenshots and auxiliary font scaling still need verification.

- Beta 1.8.3 run 46495831114 failed test compilation (duplicate `ink` variable); fix c729115212fc638f43cfb80a4e837d13a4d762c1 preserves all tests. Verify corrected build/artifact before retest.

## Agreed UI roadmap — Beta 1.8.4 through 1.9 (2026-12-01)

Status: Beta 1.8.4–1.8.6 CI verified; final agreed 1.9 batch implemented, exact CI/runtime pending. No further feature batches planned. Supersedes unassigned UI roadmap entries above; keep existing stability, runtime validation and distribution gates. Only these four version batches, group related work and audit already-existing implementations instead of duplicating them.

- **1.8.4 — UI consistency and artist artwork:** audit all screens at different GUI scales; center play/pause and transport icons using actual visual bounds; fix misaligned controls, padding, list rows, labels, dropdowns and settings; adaptive typography, shared layout and component primitives; diagnose missing artist pictures (some load, others blank), use actual artist artwork where available, safe bounded caching/retry and graceful fallback for missing images, not fabricated artist images.
- **1.8.5 — unified player and appearance:** use the same playback actions, state and reusable controls across full player, mini player, persistent player and other views; add persisted mini-player opacity/transparency slider with live preview; unify shared Looks/HUD/menu settings, retaining intentional independent overrides; album-derived lyric HUD colors with menu theme disabled, album artwork lyric layout, clear controls and consistent background-only transparency. Persistent compact player across navigation where appropriate.
- **1.8.6 — HUD editor and lyrics customization:** improve the existing editor, live lyric/mini-player preview, drag positioning, resizing, snapping/alignment guides, responsive layouts, readable lyric animation options and compact grouped settings; use shared appearance controls instead of parallel implementations. Persist and validate geometry; retain reduced-motion behavior.
- **1.9 — discovery and final UI polish:** quick music search without opening the main menu (if feasible, configurable shortcut); refine existing discovery/recommendations and mood browsing using real available provider data; compact queue and persistent player; smooth, consistent menu transitions and scrolling, native visual feedback, restrained translucent surfaces, final alignment/accessibility and regression/performance sweep. No public release implied.

### Reference recordings (inspiration only, no copying)
- PELUNE: quick search (~00:04), album artwork/large synchronized lyrics (~00:16–00:24), persistent player (~00:26–00:34), discovery/mood browsing (~00:38–00:44), organized appearance and Lyrics Studio (~00:52–01:20).
- Java Runtime Epsilon: compact multifunctional menu (~00:07–00:14), persistent player alongside settings (~00:18–00:43), lyric animation customization (~00:24–00:36), compact queue (~00:50), HUD editor with positioning/resizing/alignment guides (~01:21–01:46).
- PELUNE primarily inspires music browsing; Epsilon primarily inspires customization/HUD. Retain Shatsu's own visual identity and Kangetsu as primary lyrics, motion and sound physics reference. Do not copy third-party code, assets or exact layouts. These are prior chat visual notes, not verified audio sync or exact frame-level animation specs; recordings are not committed.

Preserve working YouTube Music playback, ad protection, existing audio/lyrics functionality, user data and local music. No Spotify expansion, unnecessary shaders, public release or unrelated features. Check previous CI before coding; add regression tests for geometry, shared state, artwork fallback and persistence as applicable, verify build/artifact and update both handoff files. In-game validation remains separate from CI. Keep replies short.

- Beta 1.8.4: artist image URL/cache/recovery fixes, shared geometry/rounding/transport glyphs, responsive auxiliary panels, common auxiliary button renderer, dropdown label clearance and regression tests. Intermediate float/double compile error corrected. Real provider/artwork and optical alignment not tested in game. Full CI pending.

- Beta 1.8.5: persisted independent mini transparency 0–100, shared HUD surface/preview and Looks slider, common transport actions/glyphs, persistent compact dock on theme library/lyric editor/bookmark/context playlist/update pages. Existing local player, fullscreen and browser/placement retain intentional layouts. Intermediate tests passed; final version CI and runtime pending. No audio changes.

- Beta 1.8.6: placement-only native HUD editor (removes unreachable duplicate settings UI); select either overlapping HUD explicitly; selected preview drawn above the other; drag and edge/center alignment guides against screen and peer HUD; independent persisted horizontal mini width with legacy preset fallback, anchored lyrics width/row resize, normalized screen-clamped positions. Live/sample lyric preview uses actual HUD renderer, animated demo timing when no matching live lyrics, shared focus anchor/highlight/scroll/motion/opacity/glow/separator settings exposed in HUD Looks; honors reduced motion. Added geometry and mini width migration/roundtrip regression assertions. Mini height still follows existing layout; no audio/provider changes. Exact feature commit d0a914ed30f380ec6624cc8f90918bd6988a913b, CI 46508260999 in progress; in-game validation pending. Next: verify CI and fix failures before 1.9 discovery/quick search/final polish.

- Beta 1.9 final agreed feature batch: configurable F6 (SDL 63) opens compact quick search/queue from gameplay, same SearchScreen search, suggestions, browse, provider playback, queue and compact dock actions (no second playback/search engine). Full menu expansion and Escape return. Five explicit real YouTube Music mood search shortcuts (Chill, Focus, Energy, Sleep, Sad) on quick search and roomy Home, not claimed as editorial categories or inferred moods. Deduplicate valid provider recommendations before ranking, prefer available artwork and improve artist diversity; refresh ranking on observed queue edits. Cache immutable queue projections and duplicate counts for native queue rendering and selection, preserve existing revision/generation guards. Bounded transition command snapshot (1800 commands) and restrained quick-view reveal, existing shared motion and reduced-motion behavior retained. Added mood, recommendation merge and queue projection regression assertions. Feature commit 768a917093c9cc34d67e5565ff566ecbb10ff086 (run 46509069490), final optimization commit 17530ece6d7f0ea855a87a124e4d713088717855 (exact CI 46509272853 in progress). Runtime search, queue, shortcut, resize, transitions and measured performance still require user retest; no provider editorial mood endpoint, no measured FPS claim, no audio changes, no public release/backport. No further feature versions planned: fix exact 1.9 build failures first, then validate the agreed roadmap in game and address regressions only.

- Beta 1.9 motion polish requested after roadmap implementation: exact original 1.9 optimization run 46509272853 passed, artifact 15422431289. Replace fixed 30 px/s marquee with distance-adaptive eased acceleration/deceleration, 1.6s start and 1.4s end holds, continuous eased return instead of teleport, subpixel label transforms in shared MarqueeText and SearchScreen; near-fit labels (<=6px overflow and <=5% compression) stay still and fully readable. Direct karaoke marquee offsets retain integer coordinates for existing highlight clipping but use same easing. Use actual available label width. Quick Search F6 opening now uses a 360ms critically damped scale (95.5% to 100%) and 18px lift, with inverse mouse hit/drag/scroll transforms and reduced-motion/quality fallback. Added continuous-motion, no-jump, fit threshold, monotonic opening and inverse-coordinate assertions. No new version split, playback changes or release. Exact polish commit 36ebfe3ee4ffcd18ca988b595eee5266ae7e243f, CI 46512439908 in progress. Verify final build and in-game optical fluidity, clipping, GUI scales and interaction during entry; no runtime confirmation yet.

- Beta 1.9 transport optical polish: exact feature commit 869239bd52801dbae95a76e168a3603f872a0319, CI 46514385870 in_progress . Shared TransportGeometry coverage-antialiased circle spans, centered play triangle and symmetric pause bars, mirrored previous/next, 65 cached crossfade masks with stable optical centroid, stable play/pause hover key. SearchScreen full/compact dock, quick and auxiliary shared dock, and Ambient use common geometry. Existing local text controls and intentional HUD status indicators unchanged. Reduced-motion and visual quality respected. Added optical centroid, circle partial coverage/cache and common centerline assertions. Previous HUD fallback CI 46513648600 passed, artifact 15424785249. In-game screenshot validation pending; no version split, audio/provider changes or release.

## Release preparation — feature freeze

Release preparation: user requested feature freeze and move toward release. Exact 1.9 transport polish 869239bd52801dbae95a76e168a3603f872a0319 CI 46514385870 passed all jobs including distribution and codec fixture checks; artifact 15422344963. Prepared release notes and candidate gate in release/, corrected stale README/roadmap claims and removed obsolete VorbisSPI entry from codec inventory (not a clearance). Fixed existing publisher release directory collision; 26.3 publisher now runs distribution checker and real codec fixtures. No runtime code/version changes, no public release or merge. Exact in-game acceptance, exact third-party redistribution review and original licensing decision outstanding; publisher still selects main for 26.3, which is older until approved merge.

See release/CANDIDATE_1.9.md and release/RELEASE_NOTES_1.9.md. No new features planned.

- Release audit 2026-12-01: downloaded actual runtime JAR from artifact 15422344963 (CI 46514385870). SHA-256 13d9b241ca2b4a785882d134cf11a1962855cf836df27985b1e07f954b61f58d. Six exact nested dependencies (MP3SPI, JLayer, JOrbis, Tritonus Share, jFLAC, SnakeYAML), all contained Maven metadata but no standalone license/notice files detected. 15 font notice files present; filter script SHA-256 e69def50a21c6d0c48f1415c19c4624b86a7475ceb56dde1acac24bd0b0e377e. No supplied third-party reference JAR or extension ZIP present in runtime archive. This is inventory, not clearance. Maven network from current local environment unavailable; added CI audit to fetch exact upstream binaries, source JARs, POMs and license texts, compare class bytes and report other entry differences, extract upstream notices, and upload review evidence separately. Human review still required for complete source/build instructions, nested library replacement/relinking, asset/filter rights, distribution of notices and owner license decision. Latest release-preparation CI 46516365246 passed, artifact 15426331157, no runtime code changes. No publication, merge or backport.

- Dependency evidence audit commit d8f3eea8c841148161a911668b508d45feb12feb; CI not yet listed. Review report and archive before approving publication; do not mistake successful evidence retrieval for license clearance.

- 2026-12-01: owner confirms Beta 1.9 tested in Minecraft and all good. Runtime acceptance recorded as user-reported; exact JAR hash and individual test measurements not supplied. Feature freeze retained. Owner has requested release; finish dependency redistribution review before public submission. Audit commit d8f3eea8c841148161a911668b508d45feb12feb did not yet have a discoverable workflow run; trigger CI with a normal checkpoint commit. No public upload or merge.

- Release workflow 46519693511 completed successfully: candidate assembly passed, build and submit skipped, artifact 15425243819 (curseforge-release). User requested cumulative Beta 1.3–1.9 public changelog, compiled from actual PROJECT_STATE.md including intermediate builds and final behavior. Existing tested runtime preserved; no public file uploaded. Credentials user-confirmed configured. Redistribution review gate remains incomplete; do not mark reviewed falsely.

## Next agreed batch

- Next grouped 1.9 visual polish (user screenshot feedback): audit actual optical centers of play/pause glyphs and primary circular background, align previous/play/pause/next with common visual centerline, smooth circle silhouette at different GUI scales, ensure play↔pause morph stays centered. Fix via existing shared MenuChrome transport geometry across player/dock/auxiliary views, not per-screen offsets or duplicate controls; verify screenshot in game. Implemented in shared transport geometry; verify latest exact CI and runtime. Previous optional missing-lyrics HUD fallback commit 960a115744747fd86711e66794ff1482c6b1947f passed CI 46513648600; artifact 15424785249. Lyrics HUD-only Music animation (default), Vinyl, CD, Status text dropdown persisted; existing Ambient disc label remains stationary. Previous adaptive marquee/quick opening CI 46512439908 passed. In-game validation still pending.

1. Verify exact Beta 1.9 motion polish CI 46512439908 and artifact; fix failures without introducing extra features. Retest F6 quick search and queue, mood queries, recommendation refresh, queue editing/selection, transitions, HUD selection, peer guides, mini width, sample/live lyrics and reduced motion. Measure actual performance in Minecraft before claiming improvement.
2. User retest: artist images (loaded, missing, failed and recovered), shared button/glyph alignment, narrow/large GUI scales, dropdown labels; HUD Looks native dropdowns and sliders, album colors with menu theme disabled, transparency endpoints, placement return, fullscreen responsive album layout, centered controls, settings and list alignment; continuous wheel/trackpad scrolling and clicks, three quick setups, album artwork lyrics on compact and wide menus, shared Looks from HUD, shared colors and retained independent customization; marquee full text, start/end holds, static short labels and reduced motion; smooth scrolling/clicks, menu sizes and input at different GUI scales, HUD/mini colors and presets, loading/intro/instrumental indicators, particles, vinyl/CD, offline shortcut. Investigate Kangetsu translation/romanization with actual supplied reference or documented supported API; don't claim automatic translation yet. Keep disabled spatial lyrics disabled.
3. Complete exact dependency redistribution review, including source/notice obligations. Public distribution, feed publication, code license selection and 26.2 backport need owner approval and runtime validation.
4. Keep runtime feedback explicit; user requests substantial grouped batches, not micro-updates.

## Roadmap (remaining)
- 1.6: local playlist completion, queue/recovery/persistence, audio transition runtime checks.
- 1.7: curated presets after feature stability, custom/shareable themes, mini-player layouts, configurable keybinds, independent HUD/menu appearance with shared defaults.
- Backlog: lyric matching for versions/duets/covers, translation/romanization, custom lyric editor, per-song offsets, karaoke polish, statistics, playback persistence, measured waveform, browser/account reliability, functional update feed. Some features already partially exist; audit before implementation. Exact later version numbers not assigned.
- Stabilize: performance, memory, responsive UI/input, lyrics/audio, compatibility and long sessions; review codec licenses; backport to 26.2 only after primary validation. Documentation and official CurseForge release only after explicit approval.
- Spotify is out of current scope; no unnecessary shader work. See AGENTS.md and PROJECT_STATE.md for constraints and historical detail.

## User interaction
"Next" = execute next batch directly. Short replies, essential changelog/status/link/blocker only. Do not repeatedly ask to start or recite roadmap. Keep this file current so a new chat can resume without scrolling the long history.

- Keep draft PR title synchronized with the actual feature version before each new batch's CI runs; GitHub Actions displays the PR title. Link the verified version's specific artifact/run, never the stale branch name or main documentation-only build. Historical run titles cannot be assumed to identify the JAR version.

## CurseForge submission confirmed

2026-12-01: CurseForge upload confirmed by GitHub Actions run 46521258537, job 142210331477, returned file ID 9939005. Exact verified final JAR from artifact 15427751200 retained, cumulative Beta 1.3–1.9 changelog, version 0.1.0-beta.1.9, gameVersionNames 26.3/Fabric/Client/Java 25, held for manual release after moderation. File URL https://www.curseforge.com/minecraft/mc-mods/shatsu/files/9939005 (may not be publicly accessible pending approval). No update feed publication, merge or backport. Do not submit again.


## 2026-12-01 — gameplay overlay roadmap amendment
Updated docs/BETA_2.0_PLAN.md on beta-1.6.9 to integrate the reference-inspired optional gameplay mini-player, expandable overlay, shared queue controls, compact context-aware behavior, HUD customization, shared album-style design, accessibility and acceptance tests. Planning/docs-only; no Java/runtime changes, build, JAR, release or in-game verification. Added to Batch B/C/D in the existing dependency order. See amendment section in the plan for details.


## 2026-12-01 — Beta 2.0 Dev.5 implementation checkpoint
- Fixed the Dev.4 Album Sync click-handler compile regression (missing closing brace); exact Java 25 check-only CI passed at commit c35ba0d53d968019837e078852ff415f4b178a96 (run 46638878330).
- Added shared semantic auxiliary panel and list-row primitives; migrated BookmarkScreen, ContextPlaylistScreen, ThemeLibraryScreen, LyricEditScreen, UpdateScreen and LocalMusicScreen. Existing click areas, settings/actions, persistence, drafts, scrolling, playback and asynchronous file operations were retained. MenuShellSelfTest now checks selected/hover/disabled row styles. Exact no-JAR CI passed at 64d6580742577394f6142f19bc30e46cecadec39 (run 46639884368).
- Added PlayerLayout.QuickPlayer with responsive artwork/details/Queue/Lyrics/transport/seek/status bounds plus geometry regression checks. Exact tests passed at run 46640565026.
- Added a Now Playing view inside the existing F6 compact overlay: confirmed artwork and metadata, actual playback status, existing shared transport actions, capability-gated seek, and Queue/Lyrics navigation. Reuses the existing ProviderSession, PlaybackCoordinator and queue; no second playback session or queue. It hides the search field while active, consumes unused wheel input and falls back when the viewport is too small.
- Latest exact source commit: 06deeeed2eb9421c01e9cd40751dae1cddcd00df. Java 25 compileClientJava + full automated check-only workflow passed: run 46640878028. Codec fixtures and filter tests passed; JAR build, distribution validation, artifact uploads and redistribution steps were skipped by design.
- One failed intermediate compile (run 46640687921) exposed an unsupported Rect.height() call; fixed by deriving height from bottom()-y(), then exact current-head CI passed. This is a known corrected intermediate failure, not the current result.
- No mod JAR, artifact, release, merge, backport or in-game/runtime test. The F6 player overlay is an implementation slice; clickable HUD mini-player/expanded gameplay widget, full queue/overlay polish, remaining screens, Album Sync runtime applicability and Beta 2.0 acceptance are still outstanding.
- Next: continue the gameplay overlay/HUD integration without introducing another player model, then finish remaining auxiliary/HUD consistency and safe Album Sync coverage; retain the final consolidated JAR and manual test gate.


## 2026-12-01 — Dev.5 F7 entry follow-up
Added the direct F7 (SDL scancode 64) **Open Shatsu Now Playing Overlay** binding, with an English control label. It opens the compact Now Playing panel from gameplay or switches an already-open Shatsu screen to that panel; the binding is included in the existing text-entry shortcut suppression list. Added geometry/input assertions proving previous, play/pause, next, shuffle and repeat control rectangles map to their corresponding TrackNavigation actions.
Exact latest code commit `e94addb72d1318b36a6fc1a1d22a0538c4715ae5`; Java 25 no-JAR compile/check workflow [46641426934](https://github.com/Katsuraz/Shatsu-Music/actions/runs/46641426934) PASSED. JAR build, distribution validation, artifact upload and redistribution evidence steps were skipped. No runtime/in-game verification. The F7 entry is a keyboard path to the overlay, not yet a clickable HUD widget; passive mini-player interaction and full overlay/HUD acceptance remain outstanding.


## 2026-12-01 — Dev.6 interactive gameplay mini-player

- Added `MiniPlayerLayout` as the shared responsive draw/hit geometry for the optional gameplay mini-player. Wide, medium and narrow widgets get appropriately sized controls; hit targets are half-open, contained and non-overlapping, with a reserved title/artist text region.
- Added an unbound-by-default Controls binding, **Toggle Shatsu Mini Player Mouse Interaction**. Interaction is opt-in, requires the mini-player, an active track, a live world/player and the observed 26.3 mouse hook. The optional client-only `MouseHandler` mixin routes button and wheel input only while this explicit mode is active; if the hook is unavailable, the mode cannot release the cursor.
- In interaction mode, left-click on the HUD body opens the existing F6 Now Playing overlay; previous/play-pause/next use the existing `TrackNavigation`, `ProviderSession` and `PlaylistSequence`. Other mouse buttons and scrolling are consumed so block use/attack and hotbar changes do not leak through. Clicking outside the widget exits and restores camera control. Opening a Shatsu screen exits without re-grabbing the cursor over that screen.
- Kept the Lyrics Box Editor's sample mini-player preview on the old three-argument constructor; preview instances do not become the static gameplay input owner.
- Test-first sequence: `7b4ff8c846c9fbdc4dfd503ec5fbded8f88b30d2` added the initially failing geometry test; `4c9c175b855df0efda54f9fc5c458f9ca40e4280` implemented the responsive geometry; `6de7df57cbee83b82d7109ae9ca81b0c4ca78174` added the interaction path; `7533e39930d28c54878ce82c8c31ab73d8db1ca6` isolated editor-preview input ownership.
- Geometry CI [46648372880](https://github.com/Katsuraz/Shatsu-Music/actions/runs/46648372880) passed. Initial integrated CI [46649159577](https://github.com/Katsuraz/Shatsu-Music/actions/runs/46649159577) exposed the editor preview constructor compatibility issue; it was fixed. Exact latest Java 25 `compileClientJava` + full check-only CI [46650382966](https://github.com/Katsuraz/Shatsu-Music/actions/runs/46650382966) passed at `30eecd4fab9a23660f4c974bb431153533e2201c`, including **18 MiniPlayerLayoutSelfTest assertions**. Final guard also prevents mouse mode from activating below the mini-player's 170 GUI-pixel render threshold. JAR build, distribution check and artifact uploads were skipped.
- No JAR was created in this batch. No in-game/runtime mouse or cursor test has been performed. Compilation and pure geometry tests are green, but actual mouse capture, input routing and overlay transition still need Minecraft runtime acceptance.
- This is the clickable-interaction foundation, not the completed floating player: full queue-in-overlay interactions and polish, settings/HUD integration, remaining Album Sync surfaces and the Beta 2.0 acceptance gate remain open. Continue Batch B without adding another playback session or queue.

## 2026-12-02 — icon correction and crisp UI plan amendment

- Replaced the previous icon rendering with the user-supplied Shatsu artwork. It was re-encoded as a compact PNG palette image for the repository; the original composition/design was not redrawn.
- Added a Beta 2.0 plan item to reduce pixelation across every Shatsu-owned menu, icon, control, dialog and HUD surface. Target is crisp/high-resolution or vector-like assets, smooth rendering, scaling fidelity and multi-GUI-scale acceptance, not a global Minecraft UI replacement.
- No JAR or in-game/runtime validation.


## 2026-12-04 — mandatory GitHub progress checkpoint and current handoff

Owner instruction: save all completed work and remaining work to GitHub every development turn. Each implementation batch must be committed to `beta-1.6.9`, followed by updates to this file, `PROJECT_STATE.md`, and the relevant roadmap. Record exact code/docs SHAs, tests/CI status, unverified runtime behavior, blockers, all open work and the precise next task. Chat history is not the source of truth.

### Completed since the prior checkpoint
- **Dev.7 queue preview scrolling:** fractional animated scrolling in the split Now Playing queue preview; row rendering and pointer hit-testing share offsets; selection validates current queue identity/revision/generation; scroll resets on provider/queue/current-entry changes. Final code commit: `c383e57669db91da75198d75f36f8080eec2f5da`. Exact Java 25 check-only CI [47187783714](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47187783714) PASSED. Earlier intermediate commit `49aaed7e615f9485ab02fd7960a07650e417ea4c` was superseded; do not cite its CI as final.
- **Dev.8 compact overlay drag-to-seek:** compact Now Playing seek bar enters the shared generation/track-bound preview flow; preview progress and elapsed time render during dragging; release uses the existing stale-track guard. Code commit: `5443aef1c1f5cf06c9c9bdd8fd1910a7cd3e8a11`. Exact Java 25 check-only CI run [47189662346](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47189662346) was IN PROGRESS at this checkpoint. No pass is claimed until the run concludes.
- Documentation/workflow rule updated in this checkpoint to require full GitHub handoff records every development turn.

### Current verification and constraints
- Active branch: `beta-1.6.9`; target Fabric 26.3 / Java 25.
- No JAR, distribution artifact, release, merge or backport. Do not build the consolidated test JAR until all agreed planned work is complete and the owner explicitly requests it.
- No Minecraft in-game/runtime test has been performed for Dev.7 or Dev.8. CI compile/self-tests do not establish runtime behavior.

### Remaining Beta 2.0 work
1. Finish gameplay mini-player/compact overlay queue interaction: bring the actual shared queue into the compact overlay, implement only supported play-next/reorder/remove/select actions, and handle pending/stale queue mutations safely.
2. Polish overlay expansion/collapse, focus/cursor restoration, input routing, resize/narrow-screen behavior, and transitions/reduced-motion fallback.
3. Complete remaining settings, auxiliary-screen and HUD consistency; preserve user settings and existing actions.
4. Complete safe Album Sync surfaces and verify it does not override unsupported/custom screens or break resource reloads.
5. Complete the crisp/high-resolution Shatsu UI pass across menus, icons, controls and HUD at multiple GUI scales; avoid costly per-frame allocations.
6. Run the final Beta 2.0 automated acceptance/performance/regression gate, then wait for owner authorization before producing one consolidated test JAR. Runtime acceptance remains pending until the owner can test.

### Exact next task
Check the conclusion of CI run `47189662346` for Dev.8. If it fails, fix the first root diagnostic and re-run checks before new feature work. If it passes, record the exact result, then inspect and implement the next compact-overlay queue interaction slice. Keep this handoff synchronized with `PROJECT_STATE.md` and `docs/BETA_2.0_PLAN.md`.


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


## Dev.13 — compact queue and input-routing audit (2026-12-04)

- Verified Dev.12 exact Java 25 check-only CI run [47285666962](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47285666962) PASSED at code head `7789c837de04a799087be03fd650e0800893271b`; compile and all automated checks succeeded. JAR build, distribution validation, and artifact uploads were skipped. No Minecraft runtime test.
- Audited compact queue draw/click paths: footer button draw and hit rectangles match; queue generation/revision guards remain active for provider selection; local queue order/index guards remain active for drag; unavailable reorder/Next actions stay hidden or disabled at narrow widths; row and footer hit areas remain clipped to the compact panel. Shared playback session and queue are unchanged.
- Fixed a keyboard-routing edge case: Enter while quick Now Playing was visible could reach the hidden search submission path because the quick Now Playing state was not part of the confirmation guard. Added `QuickPanelInputPolicy` and eight regression assertions; entering Now Playing now cancels stale pointer/scroll/volume drags before focus is cleared.
- Code commit: pending CI for this checkpoint. No JAR, no release, no merge/backport. Runtime cursor behavior and visual hit alignment still require later Minecraft testing.
- Next: after exact CI passes, continue Beta 2.0 remaining settings/HUD consistency, safe Album Sync coverage and multi-tone album palette implementation; then final GUI-scale/performance acceptance gate. No consolidated JAR until all planned work is complete and owner explicitly requests it.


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
- Corrected Java 25 check-only CI [47293074201](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47293074201) completed SUCCESS at code head `3b6dfb5333fb308c1a9cee13d007e47367260d9c`. Compile and all automated checks passed; Build, distribution, artifact and redistribution steps were skipped. No JAR or Minecraft runtime test.
- Next: Dev.15 audit mini-player/Lyrics Box HUD semantic roles, preserve manual/fallback behavior, and add missing-art and palette-transition regression coverage.


## Dev.15 — mini-player / Lyrics HUD semantic-role audit (2026-12-04)
- Verified Dev.14 check-only CI [47293074201](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47293074201) SUCCESS at code head `3b6dfb5333fb308c1a9cee13d007e47367260d9c`.
- Audit: the live mini-player and Lyrics Box HUD already share `LyricsBoxSettings.appearance()`; the Lyrics Box uses semantic body (`0`), karaoke (`3`) and progress (`6`) roles. The separate legacy `LyricsHud` is not registered by `ShatsuClient`, so it remains untouched.
- Fixed the mini-player's progress track/fill to consume semantic progress role `6` instead of reusing the accent. Added DisplaySelfTest coverage for shared HUD roles, track-to-track interpolation, missing-art/manual-theme fallback and custom HUD color precedence.
- Code commit: `6488eeadf104d36e9c886658c694751c362632ba`. Exact Java 25 no-JAR CI pending. No JAR or Minecraft runtime validation. Next: verify the exact CI run; fix first diagnostic if needed. Then continue safe Album Sync fallback/coverage and final GUI-scale/performance acceptance. No release, merge or backport.


## Dev.15 CI correction — 2026-12-04
- Exact Java 25 check-only run [47295272074](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47295272074) FAILED at `compileTestJava`. Main and client sources compiled. The regression test incorrectly called nonexistent `HudAppearance.albumLook()`; this was test-only, not a production source failure. No JAR or artifact built.
- Corrected the missing-artwork assertion to verify the public fallback behavior (`HudAppearance.lyric(...)` matches the menu semantic role when artwork is missing), rather than exposing private internals.
- Fix commit: `891ffbd8040be9344e22c1cc1299b876355cf8ea`. Verify the new exact Java 25 CI run before further work. No JAR or Minecraft runtime validation.

- Corrected fix-head check-only workflow: [47297357732](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47297357732), head `891ffbd8040be9344e22c1cc1299b876355cf8ea`; status IN PROGRESS at checkpoint. Do not claim green until complete.


## Dev.16 — Album Sync fallback and surface-isolation coverage (2026-12-04)

- Verified Dev.15 corrected Java 25 check-only CI [47297357732](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47297357732) completed SUCCESS at code head `891ffbd8040be9344e22c1cc1299b876355cf8ea`. Compilation and automated checks passed; build/package, runtime distribution and artifact steps were skipped.
- Expanded `AlbumSyncSelfTest` with independent container-only, hotbar-only, chat-only and scoreboard-only assertions; explicit missing-art behavior with fallback disabled/enabled; Shatsu-theme source without album art; and matching alpha scaling for intensity versus opacity.
- Test-only code commit: `731350be754f57ba7bcfea1b9b7e61d6728caf7b`. Exact Java 25 check-only CI [47298314928](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47298314928) is QUEUED for that exact commit. Do not claim green until completed.
- No production behavior changed, no JAR/artifact, no Minecraft runtime test, no release, merge or backport.
- Exact next task: verify run 47298314928. If it fails, fix the first failing diagnostic before adding more features. If it passes, continue the crisp UI/icon pass and final GUI-scale/performance acceptance gate, then audit remaining Beta 2.0 requirements. Final consolidated JAR still requires explicit owner authorization after all planned work.


## Dev.17 — crisp transport icon geometry regression pass (2026-12-04)

- Verified Dev.16 exact Java 25 check-only run [47298314928](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47298314928) SUCCESS at code head `731350be754f57ba7bcfea1b9b7e61d6728caf7b`. Compilation and automated checks passed; Build, runtime distribution, and artifact steps were skipped.
- Audited the shared geometric transport icon renderer. Added regression assertions to `CoreSelfTest` for 16px mask bounds, span ordering/non-overlap, valid antialias coverage, play/pause morph clamping and NaN handling, unknown glyph behavior, exact previous/next mirroring, and circle-mask bounds/clamping.
- Test-only code commit: `f33e0b5f7e6f3b7b716d707074c1937cf998096a`. Exact Java 25 check-only CI [47300211687](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47300211687) PASSED at that exact code head. Build, distribution and artifact steps were skipped; no Minecraft runtime test.
- No production rendering changes were justified by this audit. No JAR, runtime test, release, merge or backport.
- Dev.17 CI is verified green. Current next task: finish the persistent/expandable HUD and queue-overlay source work, then complete the all-surface settings/HUD and crisp-rendering sweep.


## Dev.18 — responsive GUI and visual-budget checks (2026-12-04)

- Responsive GUI/visual-budget source checks completed at code commit `5ed24535c1db29d06b87741e944404d3b3acaecc`.
- Corrected Java 25 check-only CI [47302469780](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47302469780) **PASSED** at that exact code SHA. No JAR, distribution or artifact was built; no Minecraft runtime test.

## Dev.19 — expandable gameplay HUD and queue preview (2026-12-04)

- Code commit `086944f82dad4066d163929481314d9ba5d8d5df`; exact Java 25 check-only CI [47309889132](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47309889132) **PASSED**. `MiniPlayerLayoutSelfTest` passed 36 checks; packaging and artifact steps were skipped.
- Added the viewport-bounded expanded gameplay mini-player, transport/seek controls, provider/local queue preview, safe selection and scroll guards, and full quick-queue shortcut. It remains restricted to explicit mouse interaction mode; no second playback session or queue state. Minecraft visual/input acceptance remains pending.

## Dev.20 — all-surface Settings/HUD/auxiliary consistency (2026-12-04)

- Added shared contrast-aware primary, secondary, muted, accent and danger text roles to `MenuStyle`; exposed them through `AuxiliaryScreen` and migrated Settings Studio controls/previews plus Bookmark, Context Playlist, Lyrics Editor, Theme Library, Update, Local Music and Ambient screens.
- Ambient track/artist/secondary-line text now follows the active menu or album palette. SongToast now uses the shared HUD surface renderer and semantic lyric text roles, including configured appearance opacity/finish.
- Nested dark Settings panels, live preview and choice modal derive text colors from their actual surfaces. Local Music rename modal now uses contrast-safe text against its own panel. Existing setting IDs, profile data, custom colors, drafts and saved preferences were preserved; no schema or dependency change.
- Added `MenuStyleSelfTest` for 150 contrast assertions across dark/light backgrounds, low/high contrast accents and disabled button text.
- Styling code commit `e85ec3312d247fab9b35c83d81882fb460c37a22`; exact Java 25 check-only CI [47313630454](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47313630454) **PASSED**. Nested-panel contrast follow-up commit `a6232e486da713d6b1c6d701d392f6507e6492a6`; exact Java 25 check-only CI [47314194713](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47314194713) **PASSED** at the final code head. `compileClientJava`, `compileTestJava`, `check` and all self-tests succeeded; JAR build, distribution and artifact steps were skipped.
- No Minecraft runtime test, JAR, release, merge or backport. Next: crisp/high-resolution rendering and icon audit across all screens/HUD surfaces, then final source review and exact check-only gate.


### Dev.21 implementation recorded

- Replaced the one-pixel Bresenham shuffle/repeat strokes with cached 8x-supersampled coverage masks for shuffle, repeat and repeat-one. Added matching antialiased left/right chevrons and routed all of them through the shared `MenuChrome` renderer.
- The common renderer is consumed by SearchScreen, AmbientScreen, MiniPlayerHud and the settings dropdown/expanded HUD affordances. Repeat-one has a distinct center marker; chevrons retain their original 5px footprint.
- Removed per-frame line drawing and the temporary arrow-offset array from shuffle/repeat rendering. Masks are generated once and reused; no new dependencies, settings, playback state or resource lifecycle.
- Extended `CoreSelfTest` to validate non-empty masks, 16px/8px bounds, ordered non-overlapping spans, antialias coverage, repeat-one distinction and exact left/right chevron mirroring.
- Test-first commit: `6ae88b2af5be3ed94ee7a90cf039462ae1ba1768`; expected red CI [47324964705](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47324964705) failed on the new missing-shuffle-mask assertion. Implementation commit: `3ff21a6cd2bb5828e6846ba8f62f58815675e333`; exact Java 25 check-only CI [47325210639](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47325210639) **PASSED**. `CoreSelfTest: 1961 assertions passed`; all compile/check tasks succeeded. JAR, distribution and artifact steps were skipped.
- Static Java/code review found no high/critical issues; masks are cached at class initialization and reused without per-frame allocation. No Minecraft runtime test, JAR, release, merge or backport.



## Dev.25 — extend Minecraft album theme screen coverage (2026-12-05)

- Phase 1 compact mini-player cleanup commit `884a3c781dfc9f3c91921acc8db313dcb43fe64e` passed exact Java 25 check-only CI [47391246695](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47391246695). Compile and automated checks succeeded; JAR build, distribution and artifact steps were skipped. The Edit Placement crash still needs in-game runtime confirmation.
- Phase 2 audit confirmed Album Sync already has independent opt-in controls for menus/widgets, containers, hotbar, chat and scoreboard. The missing coverage was several common vanilla screens.
- Expanded the explicit vanilla screen allowlist to include Title, Death, Select World, Create World and Join Multiplayer screens. Existing scoped background/widget rendering is reused; unknown/modded screens remain excluded. Added allowlist regression assertions.
- Code commit: `132d45520450f17f0edfe993f7e65cafc8abd10b`. Exact Java 25 check-only CI has not yet appeared for this commit; do not claim green until verified. No JAR or runtime test.
- Next: verify CI; then continue the actual gameplay HUD surface audit and fix sheltered-environment detection that incorrectly treats tree canopies as enclosed spaces. Keep JAR packaging deferred until all planned work is complete and the owner explicitly requests it.


## Dev.26 — leaf-canopy environment classification (2026-12-05)

- Added a pure environment classifier: underwater has priority, visible sky is open air, and a detected leaf canopy is also treated as open air rather than an enclosed room.
- The client samples upward for the first canopy/solid obstruction, stopping at a solid roof before considering leaves above it. This prevents tree leaves overhead from automatically applying the sheltered-room acoustic profile while preserving enclosed-roof detection.
- Added four regression assertions for open sky, leaf canopy, solid roof and underwater precedence. This addresses the reported false cave-like reverb under trees; actual sound balance and indoor reverberation still require Minecraft runtime listening.
- Code commit: `8bf05f46322ae7ee00657c8be676d82498d2409e`. Exact Java 25 check-only CI has not yet appeared for this commit. No JAR or runtime test.
- Dev.25 album-screen allowlist code commit `132d45520450f17f0edfe993f7e65cafc8abd10b` passed exact Java 25 check-only CI [47396021245](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47396021245); all automated checks passed and packaging/artifacts were skipped.
- Next: verify the exact Dev.26 CI, then continue reviewing gameplay HUD surfaces and acoustic tuning. Keep all packaging deferred until the planned work is complete and the owner explicitly requests it.


## Dev.27 — compile correction for canopy sampling (2026-12-05)

- Dev.26 CI failed at `compileClientJava`: Minecraft 26.3 mappings expose `BlockState.isSolidRender()` with no world/position parameters. The canopy scan used an older signature.
- Corrected the call to the mapped no-argument method in commit `0289297a7209c7469ed9bd541a2b2e4479766745`. This is a compile-only API correction; behavior is otherwise unchanged.
- Re-run CI for this exact commit before proceeding. No JAR built; runtime behavior remains unverified.


## Dev.28 — gameplay HUD surface and acoustic source audit (2026-12-05)

- Verified corrected canopy code commit `0289297a7209c7469ed9bd541a2b2e4479766745` with exact Java 25 check-only CI [47409682331](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47409682331): SUCCESS. Compile and automated checks completed; JAR build, distribution and artifact steps were skipped.
- Re-audited the current album-theme mixins. Verified coverage is limited to vanilla inventory/container backgrounds, neutral chat backgrounds, hotbar base/selection, scoreboard backgrounds, scoped menu screens and supported vanilla widgets. Gameplay semantic indicators (health, armor, hunger, crosshair, status effects) are intentionally untouched.
- Player-list and boss-bar theme coverage is not implemented. The current repository source audit did not establish safe Minecraft 26.3 render injection points for those overlays, so no speculative mixin was added. Next: confirm exact 26.3 target methods/signatures from the resolved game mappings before adding opt-in player-list/boss-bar surfaces; preserve team colors, boss identity colors, and vanilla text/status semantics.
- Rechecked acoustics routing: Sound Physics Remastered's measured probe coefficients and configured gains feed the browser convolver; the current indoor wet mix can still require in-game listening/tuning. The leaf-canopy classifier is now compile-verified, but neither indoor balance nor tree-canopy sound has been runtime-confirmed.
- No additional production change in this audit. No JAR, runtime test, release, merge or backport. Keep packaging deferred until all planned work is complete and the owner explicitly requests it.


## Dev.29 — compact Settings Studio navigation (2026-12-05)

- Previous exact-head CI [47515245558](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47515245558) PASSED for `aa8e7d81f127e0358a9c5fdf8befc7be43861213`; Album Sync settings search coverage is verified.
- Narrow Settings Studio panels now abbreviate category and long subtab labels below 320 logical pixels, while preserving full names in hover tips. Wide layouts retain full labels; existing hitboxes, navigation, search and settings IDs are unchanged.
- Added `CoreSelfTest` coverage for compact/full label mappings. Code commits: `24181da1af097880bd8a21e9795216817833f8d0`, `e5a1e1c908359dc27db9e693a82c648bbb7dd999`, `e24aeedeebeebd4652cd5bf0748b16e6e6f49e3d`.
- Exact-head Java 25 check-only CI is pending for `e24aeedeebeebd4652cd5bf0748b16e6e6f49e3d`; verify before claiming success. No JAR, runtime test, release, merge or backport.
- Next: verify this CI; if green, continue Settings Studio row-density/scroll and small-height audit. Runtime tooltip placement, GUI scales and actual Minecraft rendering remain NOT RUN. Keep consolidated JAR packaging deferred until the planned scope is complete and owner authorizes it.


## Dev.30 — Settings Studio row density and short-screen scrolling (2026-12-05)

- Dev.29 exact-head Java 25 check-only CI [47523838164](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47523838164) PASSED at `3a0ecb45fbf91f9240996b94357276427ad57ac5`.
- Settings Studio now uses 20/23/26 px row steps based on available content height. Short nested pages can expose one scrollable row when the content strip is positive but shorter than a full row; empty content remains non-scrollable.
- Rendering, wheel/drag bounds and pointer hit-testing share the same visible-row calculation. Added `ResponsiveAcceptanceSelfTest` coverage for height thresholds/geometry and `ScrollSelfTest` coverage for partial/empty content.
- Code commits: `afc4ba12fe1d6fdedb7815cc5470c5fb195961ad`, `509e4cc94b4fe3c22d1a6050253abe4a571ed1fb`, `647b2d879dd8799d8e27856a223f97fb961eb0cc`, `50fe48fc838729ad3a485de9c6969eaea94fb2a4`. Exact-head Java 25 check-only CI pending. No JAR or runtime test.
- Next: verify exact CI, then continue Settings Studio interaction/scroll-bar and tooltip boundary audit. Runtime GUI scale, drag, wheel and clipping behavior remain NOT RUN. Consolidated JAR remains deferred pending completion and owner authorization.

## Passive mini-player dead-code cleanup — 2026-12-06

- Removed unreachable expanded queue/transport UI, mouse/scroll handlers, cursor mode state and obsolete callback constructors from `MiniPlayerHud`: `61a45f88e1866e8fa53a74a0021bf403e5f2cfb8`.
- Removed obsolete Mini Player Interaction key mapping and no-op client tick/toggle/exit calls; simplified HUD construction: `c574d8b2c6a26ebc16afd54db1e45ef5ddb5a18f`.
- Main Shatsu player controls and global playback shortcuts remain unchanged. Updated roadmap/runtime checklist. Exact-head Java 25 CI pending; in-game validation NOT RUN; no JAR built.
- Next: inspect exact-head CI and continue only source-backed cleanup.


## Minecraft UI rendering correction — 2026-12-06

- User confirmed the previous Minecraft-wide Album Sync visuals did not work. Source audit identified exact-class screen/widget filters and glass-fill opacity that was too low to read as a material surface.
- Updated glass body/reflection/rim alpha and replaced the screen-name allowlist callback gate with vanilla-screen package registration. Visible `AbstractWidget` controls now receive rounded glass overlays, and a rounded panel is drawn behind the screen's control group.
- Added one-time `Shatsu/MinecraftUI` diagnostics for hook registration and per-screen material application.
- Commits: `1b4e1c89cac57ae848f749585f954332e4aba3c0` (material), `728b6138e1122a58b5bb2fda234b77205ccadf29` (screen renderer), `0adab300c39e5d3ee5bbc60d423b8a073c9b5e52` (runtime checklist), `77057c6dc1d21a7ef52a83ffcdae6f2784e35750` (roadmap).
- Exact-head CI and in-game visual validation pending. Do not mark Minecraft-wide UI complete until tested on Minecraft 26.3 and visually confirmed by the user.


- Follow-up safety: zero-alpha glass inputs now remain fully transparent; `AlbumSyncSelfTest` covers zero-alpha fill/shine/rim behavior. Test commit `76bf6316b456bd870c5cb3a4efd8fcf6d431adc3`; alpha fix `1cefccfc99bc6eaa428e21559d756aecebd00268`. Latest exact-head CI is running; previous renderer/docs build passed.


## Minecraft UI fix and test-JAR checkpoint — 2026-12-06

- Source fixes on `build/beta-2.0-test`: visible glass material body/reflection/rim; rounded panel behind visible vanilla screen control groups; broad visible `AbstractWidget` overlay; diagnostics for screen registration, per-screen material alpha and container texture hooks; zero-alpha safety test.
- Test JAR artifact exists from [run 47542768352](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47542768352), source head `ce54da045a4f172a57fb2ad713dacc7506e96da2`. Build and distribution audit passed, but automated Java self-tests were skipped because the workflow condition excluded the test branch.
- Fixed workflow condition in commit `c733e6419b1836f01754d8c9519311f5d39d6e27` so automated checks run before test-JAR packaging. Exact-head CI still pending.
- Do not call the Minecraft UI visually fixed until user tests the artifact on Fabric 26.3 and confirms panel surfaces, widgets, and diagnostics. No runtime visual test yet.


## Settings navigation cleanup — 2026-12-06

- Removed duplicate references for Lyrics controls: Overlay layout now appears only in the main Lyrics page; Highlight style, Focus anchor and Lyric opacity stay under Lyrics rather than repeating in the HUD page.
- No setting IDs, saved values, defaults or behavior were deleted. HUD retains its HUD-specific layout, visibility and placement controls.
- Source commit: `95f76486aff038a01ddc17953efac94e8869d68a`. Exact-head check-only CI pending. No JAR or in-game validation.

- Latest code/test head: `77ae88c4fbef61f126b05c430e4025f9fd95396b`; exact-head Java 25 CI [47662600397](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47662600397) **PASSED**. Documentation head `5cc4cfaa8e01bf0503774f38c26069132f97e462` also passed exact-head CI [47662663940](https://github.com/Katsuraz/Shatsu-Music/actions/runs/47662663940). No JAR was built.
