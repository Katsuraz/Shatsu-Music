# Shatsu project state

## Current checkpoint
- Phase 1: foundation and initial reference review.
- Target Fabric 26.3, Java 25, mod ID shatsu_music.
- Initial GitHub Actions build succeeded: https://github.com/Katsuraz/Shatsu-Music/actions/runs/45901373391 (commit 810a59b).
- Provider-neutral core, immutable snapshots, command confirmation, session isolation and monotonic clock implemented; new CI verification pending at commit creation.
- No provider adapter, real playback, lyrics, browser or UI functionality yet. Not a usable music mod.

## References
- See docs/REFERENCE_REVIEW.md. Kangetsu declares ARR; independently implement functionality.
- uBlock Lite MV3 archive inspected; runtime unverified, optional only.
- MCEF Modern 0.3.3 and Sound Physics Remastered 1.5.4+26.3 are reference versions. Third-party binaries and logs remain out of Git.

## Next
1. Verify new core self-test build.
2. Define and implement MCEF provider adapter with trusted frame/origin checks, handshake and bounded callbacks.
3. Add provider lifecycle integration, real playback observations and command evidence.
4. Test live playback and actual queue/history before UI.
5. Confirm extension execution and legal Spotify integration feasibility separately.

## Guardrails
Never claim submission as success; no copied ARR code, fake controls, DRM bypass, credentials in logs or unbounded retries. Keep I/O off the render thread.
