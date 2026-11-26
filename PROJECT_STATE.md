# Shatsu project state

## Current checkpoint
- Initial starter CI passed (run 45901373391).
- Core CI run 45901724067 compiled and reported 28 self-test assertions passed; Gradle's conventional test task failed because no framework tests were discovered. Configure failOnNoDiscoveredTests=false; keep explicit coreSelfTest required by check.
- Added experimental MCEF transport, YouTube Music provider, and provider session lifecycle. Independent source; no reference classes copied.
- New CI and native Minecraft browser testing pending. No usable music-player release yet; the adapter is not wired to a game screen or commands.
- Target: Fabric 26.3, Java 25; mod ID shatsu_music.

## Next work
1. Verify new CI and add mock transport/integration tests.
2. Build a client screen with browser texture rendering and input via verified MCEF API; expose open/close and playback actions.
3. Test actual DevTools response, media detection and playback controls in isolated Fabric instance; handle timeouts and navigation.
4. Add queue extraction and exact entry selection; local history.
5. Add lyrics cache and synchronization; then filtering, UI, optional extensions and Spotify companion.

## Constraints
Kangetsu ARR metadata: independently implement. uBlock Lite runtime unverified. MCEF shared security flags need review before account authentication. Do not commit third-party binaries, private logs or credentials. No DRM bypass, no fake controls, no live claims without tests.
