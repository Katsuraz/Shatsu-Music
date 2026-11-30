# Current roadmap — Beta 1.9

This reflects implemented source and reported automated tests, not confirmed game/device behavior. The historical master prompt is an aspiration; it does not imply every feature exists.

| Area | Current state | Remaining gate |
|---|---|---|
| YouTube Music | Native search, browsing, account/library views, playback controls, queue and recovery implemented | Real account, provider navigation, keyboard and long-session checks |
| Offline music | File scanning, WAV/AIFF/MP3/FLAC/Ogg Vorbis, playlists, shuffle/repeat, resume, EQ and conditional gapless/crossfade | Audio devices and transition checks; codec redistribution review |
| Lyrics | Matching, manual version picker, timed/word LRC, local edits, per-song offset, supplied alternate variants | Real covers/duets and interrupted metadata checks; automatic translations, speaker-specific duet timing and lyrics boards not completed |
| Appearance | HUD, mini-player, live editor, shared playback controls, quick search, custom profiles, 54 themes and responsive settings; spatial lyrics disabled | GUI-scale, low FPS, HUD shader compatibility and in-world checks |
| Audio | Browser environmental effects and optional SPR integration; local DSP and measured local spectrum | Compare cave/water transitions, latency and silence recovery with reference behavior |
| Browser | MCEF readiness, retry, trusted origins, account refresh and filtering diagnostics | Live service/extension/filter compatibility; no universal ad-free guarantee |
| QoL | Local/online stats, hotkeys, persistence, contextual playlists, update checker | Verify restore behavior; public update feed not published |
| Release | Automated builds and regression suites | 1.9 CI and runtime distribution structure passed; exact in-game acceptance, license/redistribution review, dependency validation, owner approval |

## Explicitly deferred

Spotify and other new providers are out of current scope. Automatic translations, separate duet vocal tracks, lyrics boards, voice-chat ducking, and full browser extension execution are not release claims. The 26.2 port and public release require explicit approval after the primary target is validated.

See [runtime checklist](RUNTIME_VALIDATION.md), [third-party review](THIRD_PARTY_REVIEW.md) and SESSION_STATE.md for the exact active build.
