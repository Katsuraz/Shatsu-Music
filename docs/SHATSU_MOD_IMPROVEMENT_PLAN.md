# Shatsu Music Mod — Improvement & Integration Plan

**Scope:** Minecraft Fabric 26.3 client mod, Java 25. This plan applies only to the Shatsu Minecraft mod. It is separate from the standalone Shatsu app.

## Explicit scope boundary

The following belong to the standalone Shatsu app and are **not part of this mod roadmap**:
- Randomized environmental events and adventure-scene transitions.
- Dynamic journeys between underwater, caves, forests, settlements, ruins, and similar sound-event sequences.
- App-style ambient world/soundscape generation.

The mod may retain its existing Minecraft-contextual audio behavior and optional Sound Physics Remastered integration (including currently supported open/sheltered/underwater classification). Do not expand that into the app's randomized event system.

## Product direction

Make Shatsu feel like a polished, premium music player embedded naturally in Minecraft. Liquid Glass is the default visual identity, not an optional theme. Preserve Minecraft readability, semantic indicators, input behavior, and low-end performance.

## Workstreams

### 1. Liquid Glass design system — first priority
- Audit the existing Shatsu menu, Settings Studio, HUD, mini-player, quick search, dialogs, and Album Sync surfaces before adding new components.
- Consolidate shared material tokens: surface levels, opacity, accent, border/rim, highlight, shadow, radius, spacing, and motion.
- Use consistent layered translucent surfaces, restrained blur/tint, top sheen, edge/rim highlights, and clear focus/hover/pressed states.
- Make the main player, search, queue, library, lyrics, settings, dialogs, and profile/theme screens visually consistent.
- Keep gameplay mini-player display-only: artwork, title, artist, state, and progress; no transport controls or input interception.
- Make Liquid Glass the default Shatsu menu treatment. Keep theme customization as controlled variations of the same design language, not unrelated visual systems.
- Prefer cached/precomputed artwork treatments and cheap geometry; avoid expensive per-frame blur or shader dependencies.
- Preserve vanilla semantics and only style verified decorative Minecraft surfaces through explicit allowlists.

### 2. Main music experience
- Improve the main player hierarchy and metadata/artwork presentation.
- Ensure persistent playback state is independent of screen navigation.
- Audit play/pause/seek/previous/next/volume command submission, authoritative confirmation, timeout, and recovery.
- Improve queue visibility and consistency, including play-next/add-to-queue, shuffle, repeat, and source-aware limitations.
- Improve native search and discovery navigation; keep the native Shatsu UI primary and the embedded browser as backend/fallback where appropriate.
- Improve library organization: history, favorites, local playlists, online account/library views, sorting, filtering, and contextual actions.
- Avoid duplicate systems; extend shared components and existing editors.

### 3. Lyrics experience
- Improve synchronized lyric readability, current-line focus, scrolling, offset controls, and alternate-version selection.
- Distinguish verified word timing from estimated highlighting.
- Keep user-supplied translations/romanizations clearly identified; do not claim automatic translation where none exists.
- Improve lyric HUD/editor previews and ensure they share the same layout and style logic as the live HUD.

### 4. Audio and playback quality
- Audit local decoder/output pipeline, buffering, seek behavior, volume, EQ, normalization, conditional gapless playback, and crossfade.
- Keep local and browser/provider audio capabilities clearly separated.
- Retain optional Sound Physics Remastered integration and existing contextual audio behavior; tune only with reproducible tests/listening evidence.
- Add clipping protection and further effects only where they can be implemented safely and efficiently.
- Do not add the standalone app's randomized environmental event system.

### 5. Spotify companion research
Treat Spotify account/library access and full-track playback as separate capabilities.
- Study Aurora and Rustify source implementations and record exactly how login, catalog/library requests, tokens, caching, and playback work.
- Verify which flows are official/supported, which depend on private endpoints or desktop-client state, and which require Premium.
- Design a secure, user-authorized companion for supported Spotify metadata/library functions first.
- Do not copy third-party code or credentials, extract DRM-protected streams, bypass subscription/licensing controls, or promise unsupported no-Premium playback.
- Evaluate any playback path independently and only implement one with a sustainable, policy-compliant basis.
- No Spotify feature is considered implemented until account security, scope, service-policy, and live compatibility reviews pass.

### 6. Reliability, performance, and compatibility
- Keep network, decoding, cache, and persistence work off the render/client UI path.
- Bound caches, queues, retries, downloads, and metadata.
- Add regression tests for state transitions, malformed provider responses, stale callbacks, cancellation, persistence migration, and GUI geometry.
- Profile render cost, artwork memory, idle CPU, audio latency, and long-session behavior.
- Maintain Fabric 26.3 / Java 25 as the primary target.
- Keep accessibility, keyboard navigation, GUI scale, focus, and normal Minecraft input intact.

### 7. Settings and customization
- Refine the existing Settings Studio rather than creating a duplicate settings system.
- Make previews accurately represent the live main menu, HUD, mini-player, and Album Sync output.
- Keep theme/profile import-export, migration, reset, and persistence safe.
- Offer reduced-motion and performance-friendly rendering choices without abandoning the Liquid Glass identity.

## Recommended implementation order

1. **Source audit and baseline:** inspect current branch, current UI components, shared render helpers, settings, tests, and known runtime gaps.
2. **Liquid Glass foundation:** define shared tokens/material primitives and document component states; do not duplicate existing glass renderers.
3. **Core screen consistency:** main menu/player, native search, queue, library, lyrics, settings, dialogs.
4. **HUD and Album Sync polish:** align previews and supported surfaces; preserve the passive gameplay mini-player and vanilla semantic layers.
5. **Playback/library reliability:** close verified source-level gaps and add regression coverage.
6. **Lyrics polish:** improve shared presentation, timing, and editor/live parity.
7. **Spotify research spike:** produce a source-backed feasibility and compliance report before implementation.
8. **Audio quality pass:** improve only verified local/provider paths; preserve optional SPR integration.
9. **Consolidated acceptance:** automated CI first, then one owner-authorized consolidated test JAR and a single grouped Minecraft runtime validation cycle.

## Working rules

- Plan and integrate related features before producing a test JAR; do not create repeated intermediate JARs.
- Do not perform manual in-game testing until the planned source work is ready for consolidated validation.
- Run check-only CI and automated regression tests at appropriate grouped checkpoints.
- Do not claim runtime behavior from compilation or unit tests.
- Update `PROJECT_STATE.md`, `SESSION_STATE.md`, and this plan after meaningful work.
- No release, public publication, merge, or backport without explicit authorization.


## Initial source audit — 2026-12-23

- The mod already has a Liquid Glass finish (finish index 4), but the fresh `LyricDisplay` default was Modern (index 0). The default has now been changed to Liquid Glass (index 4); explicitly saved appearance choices and named theme presets remain authoritative.
- Existing reusable rendering infrastructure includes `MenuChrome`, `MenuStyle`, `SearchScreen.glossPanel`, `VanillaAlbumChrome.glassSurface`, `MenuLook`, and the existing Settings Studio previews. Extend these rather than introducing a parallel glass renderer or theme store.
- `SearchScreen` currently owns the main native UI routes and a large amount of render/input logic. The architecture map warns against a second shell/navigation/layout engine. Refactor only where a bounded extraction preserves existing hitboxes, route history, scroll state, and transition snapshots.
- Current glass implementation is uneven: the glossy finish has a richer translucent surface treatment, while the modern/default path uses flatter surfaces. The first visual work should unify the shared surface language and then migrate existing components in place.
- Album Sync already has a separate opt-in glass treatment for verified vanilla surfaces. Keep it distinct from the default Shatsu menu finish and preserve its allowlists and vanilla semantic/input behavior.
- The gameplay mini-player is already display-only; preserve that boundary.
- The app-only randomized environmental events/adventure-scene system is explicitly excluded. Existing mod-side Minecraft-contextual audio and optional Sound Physics integration remain in scope.
- Default-finish change commit: `d2f5c67158f73e8a6a25c38686009cea4554ebad`; regression assertion commit: `8ccc5a9881fea17ea06be244c4d6d39233498ae6`. Check-only CI run `51173391831` was queued at this checkpoint; no JAR was requested or built.
