# Shatsu project state

## Current checkpoint
- Phase 1: project foundation and research.
- Target: Fabric 26.3, Java 25, mod ID shatsu_music.
- Starter client entrypoint and Gradle configuration created. Build and in-game verification pending.
- No music provider, playback, lyrics, browser, or UI functionality implemented yet.

## References (local only)
- Kangetsu Lyrics v29 Studio Polish: study behavior, transport, startup, playback and audio integration; do not copy third-party code without license review.
- uBOLite_2026.1124.1811.chromium.zip: optional MV3 extension, runtime unverified.
- Sound Physics Remastered 1.5.4+26.3; MCEF Modern 0.3.3+mc26.3.jcef146.0.10 (reference versions from test environment).
- Existing gameplay logs: do not commit private logs or browser data.

## Next work
1. Verify CI and launch minimal mod.
2. Audit reference licenses and APIs.
3. Implement provider interfaces and immutable playback snapshots with command confirmation.
4. Prototype MCEF browser bridge, readiness and document-start hook.
5. Test queue and history against actual playback before adding UI.

## Guardrails
No fake features or test claims. Keep browser I/O off the render thread. Verify extension execution rather than manifest presence. Never bypass DRM or access restrictions. Redact credentials. Keep working versions available for rollback.
