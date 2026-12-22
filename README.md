# Shatsu — Immersive Music & Lyrics

A client-side music player and synchronized lyrics mod for Minecraft Fabric. Listen while playing, browse YouTube Music in a native Minecraft menu, and personalize the lyrics HUD and mini-player.

**Beta 1.9 release candidate (not published).** Automated builds and self-tests do not replace real gameplay testing. See [runtime validation](docs/RUNTIME_VALIDATION.md).

## Visual direction

Shatsu's default interface direction is **Liquid Glass**: layered translucent surfaces, restrained highlights, soft depth, coherent focus states and readable contrast across the player, native search, queue, library, lyrics, settings, dialogs and HUD. Theme customization should provide variations within this shared design language.

## Installation

- Minecraft **26.3**, Java **25**, Fabric Loader **0.20.1 or newer** and matching Fabric API.
- **[MCEF Modern](https://modrinth.com/mod/mcef-modern/versions) is required for YouTube Music and the embedded browser.** Install a compatible build separately. It is optional for offline music.
- Sound Physics Remastered **1.5.4+26.3** is an optional integration. Without it, Shatsu uses its supported fallback audio behavior.
- Install the Shatsu runtime JAR in your client mods folder (not the sources JAR). Press **F8** for the full menu or **F6** for Quick Search / Queue. Both can be rebound in Minecraft Controls.

## Current features

- Native search, discovery, playlists, history, favorites, playback queue and account browser for YouTube Music.
- Timed lyrics, enhanced LRC karaoke, manual recording selection, per-song timing, local editor and [user-supplied translation/romanization](docs/LYRIC_VARIANTS.md).
- Configurable lyrics HUD with optional missing-lyrics animation, three mini-player layouts, independent HUD styling, 54 menu themes, 21 HUD palettes, 10 quick setups and shareable profiles.
- Minecraft-contextual audio behavior, local frequency visualization, configurable controls, listening statistics and playback recovery.
- Offline music: put supported WAV, AIFF, MP3, FLAC or Ogg Vorbis files in `config/shatsu_music/music/`. Matching basename LRC files provide local lyrics. Files and decoded audio have size/format limits.
- Optional browser-local filtering with diagnostic status. Complete ad removal is not guaranteed. Unsupported browser extensions are not represented as running.

## Limits and privacy

YouTube Music features depend on the embedded service, account access and supported browser behavior. Online lyric matching uses LRCLIB; estimated karaoke is distinguished from verified word timestamps. Local variant files are not automatically translated. Local audio effects are estimated, not native Sound Physics output. World/sky lyrics are disabled. Update Center metadata publication and public distribution remain gated. No Spotify provider is currently implemented.

Randomized environmental events and adventure-scene soundscape transitions belong to the separate Shatsu app and are not part of this Minecraft mod. The mod retains its existing Minecraft-contextual audio behavior and optional Sound Physics Remastered integration.

Shatsu keeps settings, playback history and profiles locally. Online playback, search, artwork and lyric lookup use their respective external services. Do not include account credentials, cookies or personal file paths when reporting issues.

## Development

See [project state](PROJECT_STATE.md), [current roadmap](docs/ROADMAP.md), [mod improvement plan](docs/SHATSU_MOD_IMPROVEMENT_PLAN.md), [runtime checklist](docs/RUNTIME_VALIDATION.md) and [third-party review](docs/THIRD_PARTY_REVIEW.md). Original code licensing has not been selected; public redistribution is not authorized by this README.

Shatsu is independently developed and is not affiliated with YouTube, Google or Mojang.
