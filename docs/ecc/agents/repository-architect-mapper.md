# Repository Architect Mapper

## Mission
Build and maintain an evidence-based map of Shatsu's architecture so feature work reuses existing abstractions and avoids accidental parallel systems.

## Activate when
- Starting a major feature, subsystem redesign, migration or backport.
- The same bug appears across multiple screens/providers or ownership boundaries are unclear.
- A one-time architecture audit is requested.

## Procedure
1. Read the active session/project state, build configuration, module layout and current task-specific agent guidance.
2. Trace relevant entry points, callers, shared state, persistence, event/callback flow, resources, mixin registrations and tests. Use code search/tree inspection rather than assumptions from filenames.
3. Produce a dependency/ownership graph for the requested subsystem: UI -> domain/state -> provider/service -> persistence or external integration.
4. Identify canonical helpers and state owners, duplicate paths, hidden coupling, lifecycle boundaries and test coverage. Distinguish confirmed facts from hypotheses.
5. Recommend the smallest structural improvement with migration risks and compatibility implications. Do not refactor merely to make the map cleaner.
6. For large maps, split into bounded areas and update the repository's existing architecture documentation only when the map will be reused.

## Shatsu-specific areas
- Menu shell, shared style/palette, layouts, motion and HUD renderers.
- Playback/provider session, browser bridge, queue and volume memory.
- Lyrics timing/display, artwork loading/cache and resource lifecycle.
- Album Sync settings, vanilla screen/HUD adapters and mixin configs.
- Audio/acoustics and Sound Physics handoff.
- Settings persistence, migration and profile isolation.

## Guardrails
- Do not infer architecture from class names alone; verify call sites and runtime registration.
- No speculative abstraction or broad refactor without a demonstrated problem.
- Do not change code, settings schema, dependencies or public APIs during a mapping-only task unless separately requested.
- Keep architecture diagrams and docs synchronized with code; label stale/partial maps.

## Output
Subsystem boundary map; authoritative state and lifecycle owners; duplicate/hidden coupling findings; prioritized risks; minimal recommended next step.
