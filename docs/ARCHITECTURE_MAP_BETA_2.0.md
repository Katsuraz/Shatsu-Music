# Shatsu Beta 2.0 — source-verified architecture map

**Audit branch:** `beta-1.6.9`  
**Audited source head:** `d4e0c75e2be5e7fb2c780960455f46041e65be16`  
**Target:** Fabric 26.3 / Java 25  
**Method:** static source and registration audit. This is not an in-game runtime or visual acceptance report.

## 1. Runtime composition and lifecycle

`src/client/.../ShatsuClient.java` is the composition root. Its client initializer creates one long-lived `ProviderSession`, binds it to the public `NowPlaying` facade, and constructs the shared `LyricDisplay`, acoustic profile/sampler, lyrics service, music library, ad protection, album-theme controller, discovery service, local `PlaylistSequence`, sleep timer, queue memory, listening stats, bookmarks, context-playlist services, and settings store.

The same initializer registers:
- `SongToast` at the end of the HUD element chain.
- `LyricsBoxHud` after vanilla `SLEEP`.
- `MiniPlayerHud` before vanilla `CHAT`.
- `VanillaAlbumChrome` through Fabric screen lifecycle callbacks.

A single END_CLIENT_TICK callback coordinates queue restore, volume memory, sequence/sleep/statistics/library/lyrics observations, album palette updates, contextual playlist sampling, keybindings, environment classification, physics sampling and settings observation. CLIENT_STOPPING closes the owned services and captures queue state before closing persistence.

**Ownership implication:** UI screens and HUD elements are consumers of shared client-lifetime services. They must not create a second playback session, provider queue, settings store or album-palette controller.

## 2. Main menu and navigation

`SearchScreen` is the main native Minecraft screen and compatibility facade. It receives shared services through its constructor and currently contains the largest UI concentration (approximately 264 KB at this audit head). It owns rendering, input dispatch, route-specific presentation state, list scroll positions, search widgets, transition snapshots, settings studio interaction and the persistent player dock.

Root navigation is a real `MenuNavigation<PageState>` instance in `SearchScreen`, with routes `BROWSE`, `PLAYER`, `QUEUE`, `LIBRARY`, `LYRICS` and `AUDIO`. Before navigation it captures presentation-only state (subtabs, selected playlist and scroll positions), clears transient interactions/focus, and pushes bounded route history. Back restores the route's presentation and scroll state. Playback/provider state is not stored in navigation history.

Sub-pages such as appearance, versions, library tools, statistics, playlist selection and audio diagnostics remain local presentation flags within their root route rather than independent provider/session objects.

Shared layout primitives:
- `MenuViewport`: logical viewport and scaling.
- `PlayerLayout`: panel, header, dock, player split and control geometry.
- `MenuChrome`: common native panels, rows, buttons and transport glyphs.
- `MenuStyle`: derived semantic surface/text colors.
- `MenuMotion`, `PageTransition`, `QuickOpenMotion`, `ScreenMotion` and scroll helpers: motion and list behavior.

`AuxiliaryScreen` is the shared base for auxiliary native screens. It derives appearance and typography from its owning `SearchScreen`, uses `MenuViewport` for its logical canvas, and can render the owner's persistent player dock. Fullscreen and HUD-placement exceptions remain explicit. It does not currently replace the main screen's route/controller.

**Architecture risk:** the main screen remains a large render/input monolith with many injected service references. The route model and shared geometry already exist, so a second shell, navigation stack, layout engine or action registry should not be introduced without proving a gap. Any extraction should be incremental and preserve existing callbacks, hitboxes, scroll restoration and snapshot transition behavior.

## 3. Playback, queue and provider ownership

`ProviderSession` is the single provider lifecycle owner. It owns one `PlaybackCoordinator` and one active `MusicProvider`. It starts a new generation on connect, disconnect or track selection; closes the previous provider; forwards commands; and rejects stale provider observations through the coordinator.

`PlaybackCoordinator` is the authoritative playback-state reducer. It accepts immutable snapshots only for the current generation/provider, rejects stale sequence or queue revisions, checks track/provider identity, and confirms commands from observed provider state with bounded timeouts. UI reads its immutable `View`; it does not own playback truth.

YouTube Music's `YoutubeMusicProvider` is a provider adapter over `BrowserTransport`. It polls observations on a dedicated scheduled worker, tracks generation/sequence/queue revisions and command confirmation, and exposes supported capabilities. `McefTransport` owns the MCEF browser lifecycle and browser operations. Search/discovery use separate `YoutubeMusicSearch` transport instances; these are catalog/search tasks, not alternate playback sessions.

Queue responsibilities are intentionally split:
- YouTube Music's real queue is observed in provider snapshots and carries stable queue-entry IDs/revisions.
- `PlaylistSequence` owns Shatsu's optional local sequencing modes (shuffle/repeat/autoplay, recovery and local order).
- `QueueProjection` is a GUI-thread projection/cache; it does not dispatch commands or own queue truth.
- `TrackNavigation` is the shared navigation policy for menu/footer/keybindings and delegates to the active provider or local sequence.

**Guardrail:** do not add a second playback clock, mutable UI queue, provider instance per screen, or independent queue-editing model. Keep commands routed through `ProviderSession` and confirmed by `PlaybackCoordinator`.

## 4. Theme, album palette and settings

`LyricDisplay` is the central mutable client-side appearance/settings model. It owns the menu appearance and the nested lyrics/HUD appearance models, including `AlbumSync`, `MenuLook`, album-specific `MenuLook`, and lyrics-box appearance. Its `Preferences` record is the main serialized Shatsu visual preference snapshot.

`AlbumThemeController` is client-lifetime and ticks from the current playback snapshot. It keys palette state by provider generation, provider ID, track ID and artwork URL; requests/decodes artwork through `ArtworkTextures`; accepts a palette for the current track; and updates:
1. `LyricDisplay.menuLook()` — transient shared menu palette.
2. `LyricDisplay.albumLook()` — album palette used by album-aware lyric/HUD surfaces.
3. `LyricDisplay.lyricsBox().appearance()` — lyrics-box appearance.

`MenuLook` is a transient client-thread interpolation/derivation helper, not a persistence store. Manual theme fallback is applied immediately when album palette mode is not active.

`AlbumSync` is separate from the Shatsu menu theme. It is opt-in and stores a per-surface preferences record (source, intensity, opacity, menu/widget toggles, fallback/custom color, and optional container/hotbar/chat/scoreboard toggles). Its style is derived from the current `LyricDisplay` and album/menu palette; it does not create a second theme or preference store.

`SettingsStore` persists the `LyricDisplay.Preferences` snapshot plus filter, discovery, audio and media-compatibility settings, including nested Album Sync preferences. It uses a bounded JSON file, version validation, coalesced asynchronous writes and atomic replacement/backup behavior. Other durable data has separate owners (for example `MusicLibrary`, `QueueMemory`, `ListeningStats`, bookmarks and context playlists); do not merge these into visual settings.

## 5. Minecraft-wide Album Sync rendering paths

Album Sync is not a universal Minecraft renderer replacement. It has two deliberately scoped integration paths:

**Fabric screen callbacks — `VanillaAlbumChrome`:**
- Registers `ScreenEvents.AFTER_INIT` and only attaches callbacks when `AlbumSync.menu(screenClassName)` accepts the class.
- Draws the opt-in background after the vanilla background and outlines only supported visible/active widgets after foreground extraction.
- Does not replace screen widgets, change layout, or intercept input.
- The current menu allowlist is explicit (title, death, world creation/selection, multiplayer, pause/options and selected option/controls/pack/skin screens). Unknown/custom screens remain vanilla.

**Narrow mixins — `shatsu_music.album.mixins.json`:**
- `AlbumContainerMixin`: selected vanilla inventory/container screen background textures only.
- `AlbumHudMixin`: hotbar base/selection sprites and neutral scoreboard background.
- `AlbumChatMixin`: chat background fill only.
- `AlbumPlayerListMixin`: neutral player-list panel fill only.
- `AlbumBossBarMixin`: boss-bar background sprites only.

The album mixin config is optional (`required:false`, `defaultRequire:0`). Overlay and physics mixins are separate configs with separate failure policies. Semantic content is intentionally preserved: item icons, labels, team/player colors, ping, hearts, scores, boss progress and other meaning-bearing indicators are not palette-tinted.

**Important acceptance boundary:** source registration and CI compilation do not prove that every target screen/mixin applies or looks correct in Minecraft 26.3. A user's expectation that the entire Minecraft UI changes may exceed the current allowlists and per-surface opt-ins. Validate the exact screen/surface and settings combination before widening scope.

## 6. Main dependency and state flow

```text
Minecraft client lifecycle
  └─ ShatsuClient (composition root / END_CLIENT_TICK)
      ├─ ProviderSession
      │   └─ PlaybackCoordinator ── immutable PlaybackModel snapshots
      │       └─ YoutubeMusicProvider ── BrowserTransport ── MCEF
      │            └─ YouTube Music page observations / commands
      ├─ PlaylistSequence ── local sequencing policy
      ├─ LyricDisplay
      │   ├─ MenuLook / album MenuLook
      │   ├─ AlbumSync preferences + derived surface style
      │   └─ LyricsBox appearance
      ├─ AlbumThemeController ── ArtworkTextures ── AlbumPalette
      ├─ SettingsStore ── LyricDisplay.Preferences + app preferences
      └─ HUD + screen consumers
          ├─ SearchScreen ── MenuNavigation / PageState
          │   └─ AuxiliaryScreen pages
          ├─ MiniPlayerHud
          ├─ LyricsBoxHud
          ├─ SongToast
          └─ VanillaAlbumChrome + narrow Album Sync mixins
```

## 7. Findings and priorities

| Priority | Finding | Recommended handling |
|---|---|---|
| P0 | Shared lifecycle/state ownership is already centralized; parallel controllers would risk split-brain playback/theme state. | Preserve current owners; route UI actions through existing APIs. |
| P1 | `SearchScreen` is the main concentration of navigation, layout, rendering and input behavior. | Map before extraction; prefer bounded presenter/component extraction only when it reduces a demonstrated regression risk. |
| P1 | Album Sync covers allowlisted vanilla surfaces, not every Minecraft screen or every visual element. | Audit target classes/render phases and user-facing toggles; expand only narrow decorative surfaces with runtime acceptance. |
| P1 | HUD, menu and auxiliary screens share `LyricDisplay` but use different render contexts and coordinate systems. | Preserve native HUD placement units and `AuxiliaryScreen` logical transforms; test draw/hitbox parity separately. |
| P2 | Main screen constructor and client initializer wire many services directly. | Consider a typed dependency bundle only if a concrete extraction requires it; avoid speculative broad refactoring. |
| P2 | Settings are centralized for appearance, while library/queue/history/context data intentionally use separate persistence owners. | Keep data ownership separate and preserve settings version/migration compatibility. |

## 8. Not established by this audit

- Actual in-game visual parity, mixin application, target screen coverage or GUI scale behavior.
- Whether every vanilla surface the owner expects is included in the current allowlists.
- Runtime compatibility with shader/resource-pack/GUI mods.
- Whether the reported placement-editor crash remains fixed in a live client.
- Any need to replace the current architecture wholesale.

## 9. Recommended next task

Use the Minecraft UI & Rendering and Runtime QA roles for a focused **Album Sync coverage audit**: compare the owner's expected Minecraft-wide surfaces with the current menu allowlist, Fabric callbacks and mixin targets; identify missing safe decorative surfaces and per-surface toggle semantics; add source-backed coverage tests before any implementation. Keep the feature opt-in, preserve semantic vanilla content, and do not build a JAR until the owner explicitly requests the consolidated test artifact.
