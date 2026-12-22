# Current roadmap — Shatsu Music Mod

This roadmap is for the Minecraft Fabric mod only. It is not the roadmap for the standalone Shatsu app. See [the mod improvement plan](SHATSU_MOD_IMPROVEMENT_PLAN.md).

| Area | Direction | Next work / acceptance |
|---|---|---|
| Liquid Glass UI | Default visual identity across the mod, not an optional theme | Audit and consolidate shared material tokens/components; align player, search, queue, library, lyrics, settings, dialogs, HUD and previews |
| Main player and navigation | Cohesive native Minecraft music-player experience | Improve hierarchy, navigation, persistent state, artwork, responsive layouts and shared controls |
| Search and providers | Native Shatsu interface first; embedded browser as backend/fallback | Verify provider capabilities, command confirmation, navigation and recovery |
| Library and queue | Unified, source-aware music organization | Improve history, favorites, local playlists, account/library views, contextual actions and queue operations |
| Lyrics | Reliable synchronized lyrics and consistent presentation | Improve timing, scrolling, offsets, alternate versions, editor/live HUD parity and truthful word-sync labels |
| Audio | Reliable playback and efficient local audio processing | Audit buffering, seek, output, EQ, normalization, crossfade/gapless behavior and optional Sound Physics integration |
| Spotify companion | Research before implementation | Study Aurora/Rustify, separate metadata/library access from audio playback, verify policy/security/Premium requirements |
| Minecraft-wide Album Sync | Optional cohesive glass styling on verified decorative surfaces | Preserve vanilla semantics, input, accessibility, allowlists and per-surface controls |
| Performance and reliability | Stable operation alongside Minecraft | Bounded workers/caches, regression tests, low-end rendering path, GUI-scale and long-session validation |
| Release | Consolidated acceptance only | Exact-head Java 25 CI, owner-authorized test JAR, grouped runtime validation, dependency/license review and owner approval |

## Explicitly out of scope for this mod

The standalone Shatsu app owns randomized environmental events, adventure-scene transitions, and dynamic soundscape journeys (for example, moving between underwater, caves, forests, settlements, and ruins). Do not add these app features to the Minecraft mod.

The mod retains its existing Minecraft-contextual audio behavior and optional Sound Physics Remastered integration. That is distinct from the app's randomized event system.

## Implementation order

1. Source audit and baseline.
2. Shared Liquid Glass foundation.
3. Main menu/player and native navigation consistency.
4. Queue, library, lyrics, settings and dialogs.
5. HUD and Album Sync polish.
6. Playback and library reliability.
7. Spotify source/policy/security feasibility research.
8. Audio quality and performance pass.
9. One consolidated runtime acceptance cycle.

## Development constraints

- Fabric 26.3 / Java 25 remains the primary target.
- Keep the native Shatsu menu as the primary UI; do not replace it with a visible provider website.
- Extend shared components and the existing HUD editor/Settings Studio; avoid duplicate systems.
- Gameplay mini-player remains display-only: artwork, title, artist, playback state and progress; no controls or input interception.
- No intermediate JARs or manual runtime testing before source work is ready for consolidated validation.
- Check-only CI and automated regression tests are allowed at grouped checkpoints.
- Compilation and simulated tests must never be described as live runtime verification.
- No release, publication, merge or backport without explicit authorization.
