# Shatsu — live session handoff
Updated 2026-12-01. Repository: Katsuraz/Shatsu-Music.

## Current priority — Beta 2.0

Beta 2.0 Batch A internal candidate 0.1.0-beta.2.0-dev.1 committed at db2a107ccd9943634f1380099dc0b8561a269a11 on beta-1.6.9; root navigation/history, shared responsive header/controls and semantic palette integrated, MenuShellSelfTest registered. Draft PR title updated. Exact CI has not appeared yet; do not use earlier 1.9 artifact. Runtime not tested, local Java unavailable. Verify exact CI and fix errors before Batch B. Published/submitted Beta 1.9 unchanged; no merge/backport/release.


Beta 2.0 roadmap received 2026-12-01. Supersedes previous 1.9 feature freeze and stale next-batch entries for future primary development only. Read docs/BETA_2.0_PLAN.md before coding. Static audit at dd49c27dcf868e6892b9839e9f374c35c649be24; source baseline 869239bd52801dbae95a76e168a3603f872a0319 CI 46514385870 passed; latest listed primary CI 46519306792 passed, no exact ECC-head CI and no Java runtime diff after tested baseline. Latest 1.21.11 CI 46578265421 passed (runtime unverified). Next: grouped Beta 2.0 batch A, shared design tokens, navigation/shell, layout/actions, tests; then music views/motion, settings/all surfaces, regression/performance. Use sequential vendored ECC definitions, not independent agents. Later 2.1 audio, 2.2 karaoke, 2.3 timeline, 2.4 rooms, 2.5 polish deferred. No runtime edit, release, backport or version bump in plan checkpoint. CurseForge 1.9 file 9939005 untouched.

## Resume here
- Active development branch: `beta-1.6.9` (branch name retained despite newer version).
- Active draft PR: https://github.com/Katsuraz/Shatsu-Music/pull/1
- Primary target: Fabric 26.3, Java 25. Main branch remains Beta 1.6.8; do NOT restart from it.
- Latest feature version: **0.1.0-beta.1.9**.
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

- 2026-12-01: Owner explicitly requested upload now. Existing author token/project ID user-confirmed. Prepared package 15425243819 verified against accepted original; all original entries unchanged, dependency comparison passed. Detailed class/source coverage found six omitted Tritonus Java sources, retrieved by CI from exact upstream release tag with pinned Git blob hashes, plus parent POMs and replacement/build instructions; no runtime changes. One-time main workflow triggered by release/submit-beta-1.9.json, performs exact hash/source coverage gates before using existing author credentials to submit Beta 1.9 with full cumulative changelog, held for manual release after moderation. This is practical packaging review, not legal opinion; do not claim upload until CurseForge file ID is returned. No merge, version change, public update feed or backport. Do not retrigger submission blindly.

- CurseForge submission 46520986474 failed before POST at legacy game-version ID uniqueness check for 26.3. Token present and versions endpoint returned successfully; project 1842215 configured. Source coverage and packaging passed; final artifact 15427751200, SHA-256 f8bd5ed067ec91e327b7bf3aeda526057104845838423a1d1ec65cc301053104. Retry once using exact artifact and officially documented gameVersionNames (26.3, Fabric, Client, Java 25), improved sanitized API error output, manual release after moderation. Do not repeat POST after uncertain result without checking author dashboard. No runtime changes.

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

## 26.2 backport checkpoint

Fabric 26.2 Beta 1.9 full backport committed to fabric-26.2 at 9263c088af898d782b8ea482858fff9cad6b7256; exact CI https://github.com/Katsuraz/Shatsu-Music/actions/runs/46522421138 currently in progress. Version 0.1.0-beta.1.9+mc26.2, source 869239bd52801dbae95a76e168a3603f872a0319. GLFW keys/clicks and browser adaptations restored, all 1.9 runtime code/features otherwise copied. Native SPR capture gated off on 26.2. User-approved backport; verify CI and fix compatibility errors, then user runtime test before secondary CurseForge file. No changes to 26.3 submitted file 9939005.

## Additional Fabric backports

2026-12-01: user requests additional popular Fabric versions. 26.2 full 1.9 CI 46522421138 PASSED, artifact 15427342857. 26.1.2 full 1.9 commit f18e9adf519baffb4380b47965841d957d0162d9 CI 46523558445 PASSED, artifact 15426949145. 1.21.11 full 1.9 candidate commit faa2cca4349b0f86ce4041cf5948af66adf04c51 CI 46524078417 currently in progress; uses Java 21, remap Loom, GuiGraphics/render APIs, direct remappable GUI blit invoker, Fabric 0.141.4; dormant world renderer excluded. Native SPR capture disabled on all backports; fallback retained. 1.21.1 (Java21) and 1.20.1 (Java17) are next requested targets, not yet implemented. Need older input signatures, matrix stack and texture rendering, HUD callback and legacy MCEF adapter; verify actual compatible browser dependencies. Do not claim full parity or release until runtime tests, packaging review, user approval. 26.3 primary submission 9939005 untouched.
