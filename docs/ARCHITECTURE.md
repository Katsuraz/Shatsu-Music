## Album Sync surface preference ownership

AlbumSync.Preferences is the persisted owner for the opt-in vanilla decorative surfaces. AlbumSync.Style derives one immutable frame snapshot. The scoreboard sidebar, player-list panel and boss-bar background now have separate preference/style fields; their mixin consumers read only their corresponding field. Missing fields in legacy settings normalize to OFF, while the pre-existing scoreboard preference is preserved. The settings UI mutates this shared owner rather than introducing parallel state.

AlbumContainerMixin remains scoped to an explicit screen-class and texture allowlist. The 26.3 class-hierarchy cross-check confirms the current furnace and anvil paths; it does not justify applying tint to every AbstractContainerScreen. See ALBUM_SYNC_COVERAGE_AUDIT.md for the coverage matrix and remaining runtime acceptance.

---



## Album Sync surface coverage

For the current Beta 2.0 screen allowlist, widget/container/HUD mixin scope, preference gates, test gaps and runtime matrix, see [ALBUM_SYNC_COVERAGE_AUDIT.md](ALBUM_SYNC_COVERAGE_AUDIT.md). The architecture map describes ownership; the coverage audit describes which vanilla surfaces are actually opted into today.


## Current implementation map

The table above is a high-level proposal and includes deferred integrations. For the current Beta 2.0 implementation, ownership and registration have been verified against the active branch in [ARCHITECTURE_MAP_BETA_2.0.md](ARCHITECTURE_MAP_BETA_2.0.md). Use that source map for current class boundaries, client lifecycle, provider/queue state, theme/settings flow and Album Sync rendering scope; do not treat proposed or deferred modules in this overview as implemented.
# Architecture proposal

The provider layer exposes immutable playback snapshots, track identity, capabilities, queue revisions and asynchronous commands. Every command has a request ID, bounded timeout and confirmation from authoritative state. The UI consumes snapshots, never owns playback.

| Module | Responsibility |
|---|---|
| core/provider | Capability negotiation and provider lifecycle |
| core/playback | State, clock, command confirmation and recovery |
| browser | MCEF lifecycle, trusted-origin routing, navigation and filtering |
| providers/youtube | YouTube Music and YouTube adapter |
| providers/spotify | Authorized companion integration; embedded DRM feasibility separately |
| lyrics | Retrieval, normalization, matching, cache and synchronization |
| render | HUD, world, sky, karaoke and GUI |
| audio | Optional Sound Physics integration and fallback |
| library | History, playlists, favorites and persistence |
| diagnostics | Bounded logs, privacy-redacted export and performance metrics |

Threading: Minecraft client thread owns UI and texture lifecycle. Bounded workers own network, cache and provider operations. Browser callbacks enqueue validated messages. Use cancellation on navigation and shutdown.

Security: exact trusted origin/frame checks, session generation and command IDs; no credentials in logs, no arbitrary native bridge actions. Spotify authorization uses supported APIs; respect scopes and DRM.

Reference: [Fabric 26.3 example](https://github.com/FabricMC/fabric-example-mod/tree/26.3). Original third-party assets and binary references stay outside Git pending license review.
