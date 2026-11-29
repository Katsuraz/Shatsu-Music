# Project: Shatsu — Immersive Music & Lyrics

## 1. Project Objective

Develop a complete, premium-quality, client-side music and synchronized lyrics mod for Minecraft Fabric 26.3 and Java 25.

Use the supplied Kangetsu Lyrics v29 mod as a functional and technical reference. Study its implementation, successful features, previous bug fixes, limitations, and supplied gameplay logs before beginning development.

Do not simply reskin Kangetsu or repeatedly patch its existing architecture. Build a cleaner, modular, maintainable system that improves upon it.

The finished mod should feel like a standalone music application integrated naturally into Minecraft.

Take inspiration from:

- Spotify's music player and library management.
- Apple Music's animated synchronized lyrics.
- YouTube Music's discovery and playback queue.
- Brave's advertisement filtering architecture.
- Sound Physics Remastered's environmental acoustics.
- Kangetsu's customizable Studio interface and immersive lyrics rendering.

Use the project name Shatsu and mod ID `shatsu_music`. Create an original visual identity.

## 2. Technical Requirements

- Minecraft Fabric 26.3.
- Java 25.
- Client-side functionality.
- Fabric API compatibility.
- Mod Menu integration.
- MCEF Modern compatibility where necessary.
- Sound Physics Remastered integration.
- Sodium, Iris, ImmediatelyFast and ModernFix compatibility.
- Compatibility with large modpacks.
- Support for Windows 10 and Windows 11.
- Linux and macOS support where technically feasible.
- Support cloud gaming environments where PowerShell and external process execution may be restricted.

Avoid unnecessary dependencies, outdated APIs, unsafe native modifications and excessive resource consumption.

Use source-level implementations rather than relying exclusively on bytecode patches.

## 3. Modular Architecture

Separate the project into independent systems:

- Music provider API.
- Embedded browser engine.
- Browser communication bridge.
- Playback controller.
- Playback state manager.
- Queue manager.
- Lyrics provider engine.
- Lyrics synchronization engine.
- Media session detector.
- Advertisement filtering engine.
- Environmental audio engine.
- Artwork and metadata cache.
- Local music library.
- Configuration manager.
- UI rendering framework.
- Diagnostics and recovery system.

Each system must be independently testable and replaceable.

All music providers should communicate through a common interface, allowing additional services to be integrated without rewriting the entire mod.

Use event-driven communication wherever possible instead of excessive polling.

## 4. Music Provider Support

### YouTube Music — Primary Provider

Provide a fully integrated YouTube Music experience through embedded Chromium or another suitable browser engine.

Support:

- Account sign-in.
- Music search.
- Songs, albums, artists and playlists.
- Playback queue.
- Radio and recommendations.
- Autoplay.
- Liked songs.
- Shuffle and repeat.
- Music videos.
- Album artwork.
- Playback history.
- Persistent browser sessions.
- Background playback during gameplay.

Users should be able to perform common music operations directly through the native Minecraft interface without repeatedly opening the browser.

### Spotify — Secondary Provider

Investigate legitimate Spotify integration using currently supported official APIs, SDKs, authentication and media session mechanisms.

Where supported, provide:

- Secure OAuth authentication.
- Currently playing song detection.
- Album artwork.
- Playback position.
- Play and pause.
- Next and previous track.
- Seeking and volume.
- Spotify Connect device selection.
- Playlists and saved songs.
- Playback queue.
- Music search.
- Synchronized lyrics.

Investigate embedded Spotify Web Player playback, including Chromium media codecs, Widevine availability, supported operating systems and subscription requirements.

Do not assume that standard embedded Chromium can play DRM-protected Spotify content.

If direct Spotify playback is unsupported, implement a reliable companion mode that controls an authorized external Spotify application and synchronizes lyrics with its playback.

Clearly communicate which features require Spotify Premium, external playback, application authorization or additional platform support.

Do not bypass DRM, authentication, subscription restrictions or account permissions.

### Additional Music Providers

Design optional integrations for:

- Regular YouTube.
- Local music files.
- Windows media sessions.
- Supported Linux media sessions.
- SoundCloud.
- Other supported music services.

Only implement integrations that are functional and technically feasible.

## 5. Embedded Browser Engine

Study the existing Kangetsu browser implementation and improve its architecture.

Requirements:

- Persistent browser instance.
- Persistent account sessions.
- Fast initial navigation.
- Optional background initialization after Minecraft finishes loading.
- Browser readiness detection.
- Reliable page navigation.
- Browser back, forward and refresh.
- Search and address bar.
- Fullscreen browser mode.
- Embedded browser mode.
- Adjustable browser resolution.
- Configurable browser rendering FPS.
- Background rendering throttling.
- Automatic recovery from stalled pages.
- Browser crash recovery.

Support normal keyboard input, text selection, clipboard operations, scrolling and mouse interaction.

Special keys including Backspace, Delete, Enter, Escape, Home, End and arrow keys must work correctly.

Do not block Minecraft's render thread while initializing Chromium or performing network operations.

Preserve the browser instance and ongoing playback when switching menus, closing the Studio screen or changing worlds.

## 6. Reliable Browser Communication

The browser communication bridge must be treated as a critical system.

Previous Kangetsu versions suffered from JavaScript-to-Java callback failures.

Implement:

- Message-router registration before browser creation.
- Correct JCEF native-reference handling.
- Browser and frame identification.
- Bidirectional communication.
- Handshake verification.
- Request and response identifiers.
- Command acknowledgements.
- Navigation-aware message routing.
- Automatic reconnection.
- Duplicate message rejection.
- Stale message rejection.
- Restricted and validated fallback communication.

Maintain a single authoritative playback state.

Never report a playback command as successful merely because it was submitted.

Verify that the requested operation actually occurred.

## 7. Complete Native Music Player

Create a polished music player that operates independently of the visible browser.

Required functionality:

- Play and pause.
- Next and previous track.
- Interactive playback progress.
- Accurate seeking.
- Volume control.
- Mute and unmute.
- Shuffle.
- Repeat track and repeat queue.
- Like and unlike.
- Album artwork.
- Artist and album information.
- Track duration.
- Playback source selection.
- Music search.
- Playback device selection where supported.
- Loading and buffering indicators.
- Playback error recovery.

Add support for crossfade, gapless playback, loudness normalization and equalization only where the active provider exposes the necessary functionality.

Do not introduce fake controls that have no effect on playback.

## 8. Advanced Queue Management

Improve upon Kangetsu's Up Next implementation.

Support:

- Real-time upcoming song detection.
- Full scrollable queue.
- Track thumbnails.
- Accurate song titles and artists.
- Track durations.
- Currently playing indicator.
- Click any upcoming song to play it.
- Play Next.
- Add to queue.
- Remove from queue.
- Reorder tracks.
- Clear queue.
- Shuffle queue.
- Save queue as a local playlist.

Use the actual provider queue rather than a fabricated recommendation list.

Where provider limitations prevent editing the remote queue, distinguish between provider-managed and locally managed queues.

Preserve playlist context when selecting upcoming songs.

Handle temporary queue loading without unnecessary flickering or empty states.

Confirm that a selected track actually begins playing.

## 9. Advanced Synchronized Lyrics Engine

Build a highly reliable lyrics system that is superior to Kangetsu's current implementation.

Support multiple lyric providers, including LRCLIB and other legitimate available services.

Features:

- Automatic synchronized lyrics detection.
- Timestamped line lyrics.
- Word-by-word karaoke lyrics.
- Plain lyrics fallback.
- Instrumental section detection.
- Background vocal support where timestamp data exists.
- Duet lyrics with separate vocal alignment.
- Translation support.
- Romanized lyrics.
- Manual lyrics selection.
- Local LRC and enhanced LRC imports.
- Custom lyrics editing.
- Global synchronization offset.
- Per-song synchronization offset.
- Automatic lyrics caching.
- Persistent manual corrections.

Improve matching for:

- Acoustic versions.
- Duets.
- Covers.
- Remixes.
- Live performances.
- Extended versions.
- Alternate recordings.
- Different languages.
- Unofficial music uploads.

Normalize unnecessary title information without removing meaningful version identifiers.

Use artist, duration, album, provider track ID and recording identifiers when available.

Do not incorrectly assign the original song's lyrics to a substantially different recording.

If precise word timestamps are unavailable, clearly distinguish estimated karaoke timing from verified synchronized timing.

## 10. Lyrics Synchronization and Continuity

The lyrics engine must not depend on unreliable repeated metadata detection.

Implement:

- A monotonic playback clock.
- Accurate position correction.
- Seek detection.
- Pause and resume handling.
- Buffering detection.
- Automatic song transition detection.
- Playback-speed adjustment.
- Temporary metadata-loss protection.
- Provider-specific synchronization.
- Audio-processing latency compensation.

Prevent lyrics from disappearing during brief browser interruptions.

Preserve lyrics while switching menus, entering worlds, changing dimensions or temporarily losing metadata.

Advertisements must never replace the currently playing song's lyrics or pollute listening history.

## 11. Apple Music-Inspired Lyrics Interface

Create premium-quality animated lyrics with smooth transitions and customizable effects.

Include:

- Smooth vertical scrolling.
- Word-by-word highlighting.
- Gradient karaoke fills.
- Soft glow.
- Focused active lines.
- Adjustable inactive-line opacity.
- Animated lyric entry and exit.
- Configurable blur.
- Adjustable text size and spacing.
- Beat-inspired visual effects.
- Instrumental countdown indicators.
- Translation lines.
- Romanized text.
- Right-to-left language support.
- Proper Unicode and font fallback.

Animations must be frame-rate independent and remain smooth at different Minecraft FPS values.

Do not use expensive rendering effects when the relevant lyrics interface is hidden.

## 12. Immersive In-Game Lyrics

Preserve and improve Kangetsu's immersive lyrics rendering.

Provide multiple display modes:

### HUD Lyrics

- Customizable screen position.
- Drag-and-drop positioning.
- Adjustable scale.
- Adjustable opacity.
- Background and outline settings.
- Minimal and expanded layouts.
- Karaoke highlighting.

### Floating World Lyrics

- Three-dimensional lyrics displayed within the world.
- Adjustable distance and height.
- Camera-facing and fixed-orientation modes.
- Smooth movement.
- Adjustable depth behavior.
- Optional glow.
- Configurable visibility through blocks.

### Sky Lyrics

- Large cinematic lyrics displayed in the sky.
- Smooth transitions.
- Shader compatibility.
- Adjustable sky position.
- Configurable scale and visibility.
- Correct first-person and third-person rendering.

### Lyrics Boards

- World-positioned lyric displays.
- Adjustable size and orientation.
- Persistent placement.
- Custom themes and backgrounds.

Ensure correct behavior with Iris shaders, different camera perspectives, third-person camera mods, swimming, riding and Elytra flight.

Prevent unwanted lighting changes, black rendering, flickering, circular sky artifacts and incorrect occlusion.

## 13. Advertisement Filtering

Study the successful advertisement filtering introduced in Kangetsu v26 and later versions.

Preserve the effective principles of its pre-playback filtering instead of regressing to advertisement muting as the primary approach.

Investigate:

- Established open-source filtering engines.
- EasyList and EasyPrivacy.
- Browser-level request filtering.
- Cosmetic filtering.
- First-party and third-party request matching.
- Document-start script injection.
- Provider-specific filtering.
- Compatible Chromium extensions.

Respect the licenses of any integrated filtering engines and filter lists.

Requirements:

- Optional advertisement protection controls.
- Automatic filter-list caching and updates.
- Accurate filtering statistics.
- Configurable site exceptions.
- Protection against blocking legitimate playback resources.
- Safe recovery when filtering interferes with website functionality.

Distinguish between blocked network requests, filtered advertisement instructions, skipped advertisements and muted advertisements.

Do not claim complete advertisement removal without actual playback testing.

Do not bypass paid content restrictions or DRM.

## 14. Browser Extension Support

Study the supplied `uBOLite_2026.1124.1811.chromium.zip` (Manifest V3) as an optional reference. Support safe local ZIP installation with path traversal protection, size limits, manifest checks, explicit activation, service worker/runtime verification, updates and removal. Keep independent filtering available when extension execution is unsupported. Do not distribute the supplied archive or third-party code until licensing and redistribution obligations are verified.

Investigate actual Chromium extension support, particularly:

- uBlock Origin Lite.
- AdGuard MV3.
- Other compatible Chromium extensions.

Provide:

- Extension installation management.
- Enable and disable controls.
- Extension settings where supported.
- Manifest validation.
- Version information.
- Runtime verification.
- Compatibility warnings.
- Safe startup.
- Automatic recovery after extension-related failures.

A valid manifest does not prove that an extension is running.

Only display an extension as active when its execution has been verified.

If the embedded browser cannot reliably run extensions, expose that limitation clearly rather than maintaining misleading controls.

## 15. Immersive Environmental Audio

Integrate music playback with Sound Physics Remastered.

Music should react naturally to the Minecraft environment.

Examples:

- Stronger reverberation inside caves.
- Reduced reverberation in open fields.
- Enclosed-room acoustics.
- Underwater muffling.
- Smooth transitions when entering and leaving buildings.
- Configurable spatial music sources.

Support:

- Genuine acoustic evaluation where available.
- Stereo preservation.
- Adjustable reverb strength.
- Dry and wet audio mixing.
- Low-pass filtering.
- Environmental transition smoothing.
- Audio-processing latency management.
- Independent music volume.
- Optional voice-chat ducking.
- Automatic recovery from silent audio capture.
- Normal audio fallback if environmental processing fails.

Include presets:

- Off.
- Subtle.
- Balanced.
- Immersive.
- Cinematic.
- Custom.

Investigate direct audio routing through Minecraft's audio engine where technically feasible, without duplicating playback or compromising protected media.

Avoid clipping, excessive echo, unintended muting and expensive continuous acoustic calculations.

## 16. User Interface and Visual Identity

Design an original, polished interface inspired by modern premium music applications.

The UI should feel native to Minecraft while retaining a contemporary desktop music-player aesthetic.

Use:

- Rounded panels.
- Consistent spacing.
- High-quality typography.
- Minimal icons.
- Subtle animations.
- Smooth hover effects.
- Album-art-driven accent colors.
- Optional translucent backgrounds.
- Configurable gradients.
- Responsive layouts.
- Light and dark themes.
- Custom themes.

Avoid clutter, oversized controls, inconsistent text alignment, debug information in normal menus and unnecessary decorative elements.

Support different Minecraft GUI scales, window resolutions and ultrawide displays.

Every interactive element must have accurate click detection.

## 17. Main Application Layout

Create a sidebar with the following sections:

- Home.
- Now Playing.
- Search.
- Lyrics.
- Queue.
- Library.
- Favorites.
- Playlists.
- History.
- Browser.
- Audio.
- Settings.

Maintain a persistent bottom playback bar throughout the application.

Users must be able to switch sections without interrupting playback.

### Home

Display recently played songs, favorites, playlists and recommendations where supported.

### Now Playing

Display large album artwork, song information, playback controls, synchronized lyrics and upcoming tracks.

### Search

Provide native search results with song, album, artist and playlist categories.

### Library

Organize saved tracks, imported music, playlists and favorites.

### Browser

Provide a clean embedded browser with minimal navigation controls.

### Settings

Organize settings into clear categories rather than one excessively long scrolling menu.

Place advanced technical information in a dedicated diagnostics section.

## 18. Mini Player and Gameplay Integration

Provide an optional compact music player accessible during normal gameplay.

Features:

- Draggable positioning.
- Resizable layout.
- Adjustable opacity.
- Album artwork.
- Current song and artist.
- Playback progress.
- Previous, play/pause and next buttons.
- Expandable controls.
- Optional synchronized lyrics.

Provide separate keybinds for:

- Opening the music application.
- Opening the mini player.
- Playing and pausing.
- Next and previous track.
- Volume adjustment.
- Toggling lyrics.
- Changing lyrics display mode.
- Hiding other HUD elements while retaining lyrics.

Ensure keybinds do not unnecessarily conflict with other Minecraft mods.

## 19. Music Library and Personalization

Implement a persistent local library.

Features:

- Favorites.
- Custom playlists.
- Playlist creation, editing and deletion.
- Playlist artwork.
- Listening history.
- Recently played songs.
- Most-played songs.
- Search and sorting.
- Import and export of playlist metadata.
- Provider-specific song links.
- Duplicate detection.

Provide optional personal listening statistics:

- Total listening time.
- Most-played artists.
- Most-played songs.
- Daily and weekly listening summaries.

Keep statistics local unless the user explicitly enables synchronization.

## 20. Quality-of-Life Features

Implement:

- Resume the last song after restarting Minecraft.
- Remember playback position.
- Remember volume and audio preset.
- Optional autoplay on startup.
- Remember the last opened application section.
- Persistent browser sessions.
- Song-change notifications.
- Animated album artwork transitions.
- Sleep timer.
- Automatic pause when requested conditions occur.
- Manual lyrics refresh.
- Saved lyric corrections.
- Per-song lyric offsets.
- Quick search keyboard shortcut.
- Right-click song menus.
- Copy song title and artist.
- Copy song link.
- Open song in the active provider.
- Import and export settings.
- Reset individual settings categories.
- Configurable behavior when Minecraft loses focus.

Provide these as optional features with sensible defaults.

## 21. Performance and Resource Management

The mod must remain lightweight despite its large feature set.

Implement configurable performance modes:

### Lightweight

- Reduced browser rendering FPS.
- Minimal animations.
- Reduced artwork resolution.
- Disabled visualizers.
- Limited background processing.

### Balanced

- Smooth interface.
- Efficient artwork caching.
- Moderate browser rendering FPS.
- Optimized lyrics effects.

### Quality

- Full animations.
- Higher-quality artwork.
- Enhanced lyrics rendering.
- Optional music visualizers.

Use:

- Background worker threads for network requests.
- Bounded memory caches.
- Disk caching.
- Texture lifecycle management.
- Lazy loading.
- Event-driven metadata updates.
- Adaptive polling.
- Retry limits and exponential backoff.
- Efficient browser texture updates.

Stop browser rendering when it is unnecessary without interrupting music playback.

Do not repeatedly launch unsupported PowerShell processes.

Do not repeatedly download filter lists or artwork.

Benchmark memory usage, CPU usage, GPU usage and Minecraft FPS with the mod enabled and disabled.

## 22. Diagnostics and Automatic Recovery

Provide understandable diagnostics for:

- Browser initialization.
- Browser communication.
- Active music provider.
- Playback state.
- Queue synchronization.
- Lyrics detection.
- Lyrics provider availability.
- Advertisement filtering.
- Extension execution.
- Audio processing.
- Network failures.
- Memory and cache usage.

Implement automatic recovery for stalled browser navigation, lost callbacks, failed playback commands, temporary metadata interruptions and failed audio routing.

Add an Export Diagnostics button that creates a dedicated mod-only diagnostic report.

Redact authentication tokens, cookies, passwords and other private information.

Avoid flooding Minecraft's latest.log with repetitive messages.

## 23. Security and Privacy

- Use secure authentication methods.
- Use OAuth with appropriate security protections where supported.
- Never store account passwords.
- Protect authentication tokens.
- Validate browser messages.
- Restrict sensitive browser communication to trusted origins.
- Do not expose unnecessary local network services.
- Do not execute arbitrary untrusted scripts with Minecraft privileges.
- Respect provider permissions.
- Keep listening data local by default.
- Avoid unnecessary telemetry.
- Provide clear privacy settings.

## 24. Development Roadmap

Do not attempt to implement every feature in one untested build.

### Phase 1 — Research and Foundation

Study Kangetsu v29, MCEF Modern, lyrics providers, Sound Physics Remastered and relevant music APIs.

Produce an architecture, compatibility assessment, dependency plan and proposed UI design.

### Phase 2 — Core Playback

Implement browser communication, YouTube Music playback, accurate metadata, playback controls, queue management and history.

### Phase 3 — Lyrics Engine

Implement synchronized lyrics, multiple providers, caching, karaoke animation, matching and synchronization recovery.

### Phase 4 — Browser and Filtering

Implement persistent browser sessions, startup optimization, advertisement filtering, extension compatibility assessment and browser recovery.

### Phase 5 — Complete Interface

Implement the full native music application, modern themes, responsive layouts, search, library and settings.

### Phase 6 — Immersive Features

Implement environmental audio, HUD lyrics, world lyrics, sky lyrics, lyrics boards and mini player.

### Phase 7 — Additional Providers

Implement Spotify integration and other feasible music providers using supported methods.

### Phase 8 — Quality of Life

Implement playback persistence, favorites, playlists, statistics, notifications, keybinds and personalization.

### Phase 9 — Optimization and Stable Release

Perform compatibility testing, performance benchmarking, regression testing and bug fixing.

Release a stable version only after the core features have been verified.

## 25. Testing Requirements

Test the following before releasing each development build:

- Minecraft startup.
- World loading.
- Browser initialization.
- Account authentication.
- Browser communication.
- Music playback.
- Next and previous commands.
- Queue selection and synchronization.
- History replay.
- Lyrics matching and synchronization.
- Advertisement filtering.
- Audio processing.
- Shader compatibility.
- GUI scaling.
- Keyboard and mouse input.
- Configuration persistence.
- Crash recovery.
- Memory leaks.
- Performance impact.

Include automated unit tests, integration tests and actual Minecraft runtime tests wherever possible.

Clearly distinguish simulated testing from live testing.

Do not fabricate test results.

## 26. Final Deliverables

Provide:

- Complete source code.
- Gradle project.
- Installable Fabric JAR.
- GitHub-ready repository structure.
- Build instructions.
- Installation instructions.
- Dependency documentation.
- Architecture documentation.
- Feature documentation.
- Changelog.
- Known limitations.
- Test reports.
- Performance benchmark results.
- PROJECT_STATE.md for maintaining development progress across sessions.

Keep previous stable builds available for rollback.

## 27. Critical Development Rules

- Study the supplied Kangetsu reference before implementing features.
- Preserve the lessons learned from its previous bugs.
- Do not unnecessarily recreate previously solved problems.
- Do not sacrifice stability for visual appearance.
- Do not create placeholder features or misleading controls.
- Do not claim unsupported Spotify functionality is working.
- Do not treat advertisement muting as advertisement removal.
- Do not clear lyrics because of brief metadata interruptions.
- Do not report playback commands as successful without verification.
- Do not introduce unnecessary dependencies.
- Do not reset user data during updates.
- Respect third-party software licenses.
- Prioritize performance, reliability and maintainability.

The final goal is to create one of the most complete, visually polished and immersive music and synchronized lyrics experiences available for Minecraft, while remaining practical for everyday gameplay.

## 28. Native Glossy Music Search — Required


## Requirement
Search and everyday browsing must occur inside a custom Shatsu Minecraft screen, never primarily in a visible YouTube website. The embedded browser is an invisible provider backend and a separate optional fallback surface for unsupported actions and authorized sign-in (after security review).

## Visual direction
Dark obsidian/violet glass, subtle gradients and glossy highlights, rounded cards, restrained accents, smooth hover/press transitions, readable typography, scalable layouts, and album-art-derived colors. No expensive blur in performance mode. Persistent bottom player, native text entry, keyboard navigation, scrollable/paginated results. Use actual artwork when available, otherwise a clearly neutral placeholder. No invented results or inert controls.

## Search contract
The provider-independent catalog must support capability-aware track, video, artist, album and playlist search. Result types expose stable provider IDs, title, artist, duration and optional artwork; unavailable data is explicit. Add supported Play, Play Next, Add to Queue, Favorite and playlist actions. Artist/album detail views and categories appear only when supported. A failed or timed-out search is distinct from no results.

The initial alpha searches tracks/videos with a dedicated MCEF browser, extracts bounded results from the trusted YouTube Music page, closes the search browser, and renders them in a native Minecraft screen. Searching must not navigate the active playback browser. Selecting a song explicitly replaces the current playback session. No login UI yet; MCEF upstream security flags require review. The DOM selectors and native rendering need live verification.

## Stages
1. Search contract, catalog adapter, native glossy preview, real result click and basic player controls.
2. Verify live playback/search, lifecycle and input, add artwork cache, animated transitions and accessible focus.
3. Extend search categories, provider capability flags, album/artist pages, queue actions, favorites and library.
4. Authorized Spotify search/provider support where API permits; keep the same native UI.
5. Responsive and low-resource benchmarks, filtering/lyrics integration, no regressions.

## First preview
Install matching MCEF Modern and bind **Open Shatsu Music** in Minecraft Controls. Search text and click a result; the browser runs behind the interface. No visible browser website. This checkpoint is experimental; automated compile is not proof of native playback, metadata, or search success.
