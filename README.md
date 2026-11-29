# Shatsu — Immersive Music & Lyrics

An independently developed client-side music and synchronized lyrics mod for Minecraft Fabric, targeting 26.3 and Java 25.

**Status: experimental native search preview; live playback not yet verified.**

Install matching MCEF Modern and press F8 (change Open Shatsu Music in Controls if needed). See [native search design and limitations](docs/NATIVE_SEARCH.md).

## Goals
- YouTube Music playback via an embedded browser; verified playback commands and queue.
- Spotify companion mode using supported authorization and playback APIs; embedded playback only if supported.
- Synchronized lyrics, karaoke, customizable HUD, world and sky displays.
- Local playlists, favorites, history, mini player, and environmental audio integration.
- Optional ad filtering and verified extension support; no claims of complete ad removal without live tests.

## Development
See [PROJECT_STATE.md](PROJECT_STATE.md), [architecture](docs/ARCHITECTURE.md) and [roadmap](docs/ROADMAP.md). Target mod ID: `shatsu_music`.

Third-party JARs, extension ZIPs, game logs and account credentials are not committed. License for original project code is not yet selected. Spotify and YouTube are independent services; this project is not affiliated with them.
