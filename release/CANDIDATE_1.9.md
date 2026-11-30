# Release candidate gate — 0.1.0-beta.1.9

Status: feature freeze; public beta candidate, not published.

- Minecraft Fabric 26.3 / Java 25.
- Runtime code commit: 869239bd52801dbae95a76e168a3603f872a0319
- Successful CI: https://github.com/Katsuraz/Shatsu-Music/actions/runs/46514385870
- Exact tested-by-CI artifact: https://github.com/Katsuraz/Shatsu-Music/actions/runs/46514385870/artifacts/15422344963
- Release notes: [RELEASE_NOTES_1.9.md](RELEASE_NOTES_1.9.md)

## Required before submission

- [x] Build, self-tests, generated codec fixtures and runtime JAR structure verification passed.
- [ ] User confirms this exact JAR in Minecraft (launch, online playback/search, HUD/mini-player, missing lyrics, F6, play/pause, cave/water audio, local music and restart persistence).
- [ ] Complete exact nested codec/SnakeYAML license, notice and corresponding-source/replacement review; verify all included assets and filter provenance. See docs/THIRD_PARTY_REVIEW.md. Original-code licensing remains the owner's decision.
- [ ] Approve the exact tested file for public distribution; use beta release type. Do not mark it stable merely by changing the filename.
- [ ] Verify official CurseForge project ID and uploader authorization. Prefer the exact approved runtime artifact, rather than assuming a later rebuild is identical. Active branch is beta-1.6.9; main still contains an older implementation.
- [ ] Submit for moderation, verify published file ID and primary 26.3 file, then publish update metadata only after approval.

No public upload, PR merge, version change, backport, or update-feed publication has occurred. The preceding runtime report concerned an unspecified older JAR; it does not establish this candidate's runtime status.

## Audit evidence

Release audit 2026-12-01: downloaded actual runtime JAR from artifact 15422344963 (CI 46514385870). SHA-256 13d9b241ca2b4a785882d134cf11a1962855cf836df27985b1e07f954b61f58d. Six exact nested dependencies (MP3SPI, JLayer, JOrbis, Tritonus Share, jFLAC, SnakeYAML), all contained Maven metadata but no standalone license/notice files detected. 15 font notice files present; filter script SHA-256 e69def50a21c6d0c48f1415c19c4624b86a7475ceb56dde1acac24bd0b0e377e. No supplied third-party reference JAR or extension ZIP present in runtime archive. This is inventory, not clearance. Maven network from current local environment unavailable; added CI audit to fetch exact upstream binaries, source JARs, POMs and license texts, compare class bytes and report other entry differences, extract upstream notices, and upload review evidence separately. Human review still required for complete source/build instructions, nested library replacement/relinking, asset/filter rights, distribution of notices and owner license decision. Latest release-preparation CI 46516365246 passed, artifact 15426331157, no runtime code changes. No publication, merge or backport.
