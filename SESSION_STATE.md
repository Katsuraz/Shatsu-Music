# Shatsu — live session handoff
Updated 2026-11-30. Repository: Katsuraz/Shatsu-Music.

## Resume here
- Active development branch: `beta-1.6.9` (branch name retained despite newer version).
- Active draft PR: https://github.com/Katsuraz/Shatsu-Music/pull/1
- Primary target: Fabric 26.3, Java 25. Main branch remains Beta 1.6.8; do NOT restart from it.
- Latest feature version: **0.1.0-beta.1.7**.
- Last feature checkpoint commit: `417e478abbbd5fd30a3700d884e762215a0a067e`.
- Latest verified CI: Beta 1.6.12, Build Shatsu run 46457503339, success for 1.6.12. Beta 1.7 CI pending. Download: https://github.com/Katsuraz/Shatsu-Music/actions/runs/46457503339/artifacts/15395573400
- 1.6.9 CI also passed: https://github.com/Katsuraz/Shatsu-Music/actions/runs/46454190862
- Actual Minecraft/audio-device runtime testing remains pending. No public release approved.
- Handoff-only documentation commits may be newer than the last feature commit; check current head and CI.

## Last completed work
- 1.6.8: local SourceDataLine PCM output, live software volume, estimated cave/underwater DSP (not native SPR).
- 1.6.9: prefetch, same-format gapless output, 0/2/4/6/10s crossfade for local folder queues; fallback on incompatible formats or missed prefetch.
- 1.6.10: offline ID-only playlist store, numbered playlist creation, choose/filter, add/remove, delete confirmation, ordered local playback; separate from YouTube library.

- 1.6.11: typed local playlist creation/rename, two-click reorder, saved local audio preferences, regression tests; CI passed, runtime pending.

- 1.6.12: local shuffle, repeat off/all/one, preferences v1 migration, bounded automatic unreadable-song skipping; manual selection remains explicit. Standalone queue test and full CI passed; runtime pending.

- 1.7: native custom theme library, 12 named slots, save/load/rename/delete with confirmations, named import/export, legacy compatibility, async filesystem operations; CI and runtime pending.

## Next agreed batch
1. Verify Beta 1.7 CI and resolve failures before feature work.
2. Implement optional independent HUD/menu appearance with shared default; inspect actual HUD renderers and preferences before editing, preserve current themes and lyrics.
3. Add mini-player layouts and keyboard controls in subsequent grouped batches; additional presets only after stability.
4. Keep runtime feedback and release gates explicit.

## Roadmap (remaining)
- 1.6: local playlist completion, queue/recovery/persistence, audio transition runtime checks.
- 1.7: curated presets after feature stability, custom/shareable themes, mini-player layouts, configurable keybinds, independent HUD/menu appearance with shared defaults.
- Backlog: lyric matching for versions/duets/covers, translation/romanization, custom lyric editor, per-song offsets, karaoke polish, statistics, playback persistence, measured waveform, browser/account reliability, functional update feed. Some features already partially exist; audit before implementation. Exact later version numbers not assigned.
- Stabilize: performance, memory, responsive UI/input, lyrics/audio, compatibility and long sessions; review codec licenses; backport to 26.2 only after primary validation. Documentation and official CurseForge release only after explicit approval.
- Spotify is out of current scope; no unnecessary shader work. See AGENTS.md and PROJECT_STATE.md for constraints and historical detail.

## User interaction
"Next" = execute next batch directly. Short replies, essential changelog/status/link/blocker only. Do not repeatedly ask to start or recite roadmap. Keep this file current so a new chat can resume without scrolling the long history.

- Keep draft PR title synchronized with the actual feature version before each new batch's CI runs; GitHub Actions displays the PR title. Link the verified version's specific artifact/run, never the stale branch name or main documentation-only build. Historical run titles cannot be assumed to identify the JAR version.
