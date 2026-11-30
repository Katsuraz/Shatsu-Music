# Shatsu — live session handoff
Updated 2026-12-01. Repository: Katsuraz/Shatsu-Music.

## Resume here
- Active development branch: `beta-1.6.9` (branch name retained despite newer version).
- Active draft PR: https://github.com/Katsuraz/Shatsu-Music/pull/1
- Primary target: Fabric 26.3, Java 25. Main branch remains Beta 1.6.8; do NOT restart from it.
- Latest feature version: **0.1.0-beta.1.8.1**.
- Last feature checkpoint commit: `863d5e1aa6ebba1187b7d8b4c4070dbc21765653`.
- Prior Beta 1.8 intermediate UI commit a9a2554ee82b7753c442f4aa278f1a1ba6a49452 CI 46485828557 success (before added color test); subsequent run 46485928794 failed reset assertion. Beta 1.8.1 version commit d600b346d68d4fdd82db3e33d0901e17dcd38490 CI pending. Previous verified complete artifact 1.7.8: https://github.com/Katsuraz/Shatsu-Music/actions/runs/46471914773/artifacts/15404620452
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

## Next agreed batch
1. Verify Beta 1.8.1 CI and fix failures before new features; verify actual artifact.
2. User retest: marquee full text, start/end holds, static short labels and reduced motion; smooth scrolling/clicks, menu sizes and input at different GUI scales, HUD/mini colors and presets, loading/intro/instrumental indicators, particles, vinyl/CD, offline shortcut. Investigate Kangetsu translation/romanization with actual supplied reference or documented supported API; don't claim automatic translation yet. Keep disabled spatial lyrics disabled.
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
