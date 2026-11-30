# Release candidate gate — 0.1.0-beta.1.9

Status: submitted to CurseForge, moderation and manual release pending.

- Minecraft Fabric 26.3 / Java 25.
- Runtime code commit: 869239bd52801dbae95a76e168a3603f872a0319
- Successful CI: https://github.com/Katsuraz/Shatsu-Music/actions/runs/46514385870
- Exact tested-by-CI artifact: https://github.com/Katsuraz/Shatsu-Music/actions/runs/46514385870/artifacts/15422344963
- Release notes: [RELEASE_NOTES_1.9.md](RELEASE_NOTES_1.9.md)

## Required before submission

- [x] Build, self-tests, generated codec fixtures and runtime JAR structure verification passed.
- [x] User reports Beta 1.9 tested in Minecraft and all good (2026-12-01; exact artifact hash not independently confirmed).
- [ ] Complete exact nested codec/SnakeYAML license, notice and corresponding-source/replacement review; verify all included assets and filter provenance. See docs/THIRD_PARTY_REVIEW.md. Original-code licensing remains the owner's decision.
- [ ] Approve the exact tested file for public distribution; use beta release type. Do not mark it stable merely by changing the filename.
- [ ] Verify official CurseForge project ID and uploader authorization. Prefer the exact approved runtime artifact, rather than assuming a later rebuild is identical. Active branch is beta-1.6.9; main still contains an older implementation.
- [ ] Submit for moderation, verify published file ID and primary 26.3 file, then publish update metadata only after approval.

No public upload, PR merge, version change, backport, or update-feed publication has occurred. Latest user report explicitly confirms 1.9 works in game. Earlier reports are historical.

## Audit evidence

Release audit 2026-12-01: downloaded actual runtime JAR from artifact 15422344963 (CI 46514385870). SHA-256 13d9b241ca2b4a785882d134cf11a1962855cf836df27985b1e07f954b61f58d. Six exact nested dependencies (MP3SPI, JLayer, JOrbis, Tritonus Share, jFLAC, SnakeYAML), all contained Maven metadata but no standalone license/notice files detected. 15 font notice files present; filter script SHA-256 e69def50a21c6d0c48f1415c19c4624b86a7475ceb56dde1acac24bd0b0e377e. No supplied third-party reference JAR or extension ZIP present in runtime archive. This is inventory, not clearance. Maven network from current local environment unavailable; added CI audit to fetch exact upstream binaries, source JARs, POMs and license texts, compare class bytes and report other entry differences, extract upstream notices, and upload review evidence separately. Human review still required for complete source/build instructions, nested library replacement/relinking, asset/filter rights, distribution of notices and owner license decision. Latest release-preparation CI 46516365246 passed, artifact 15426331157, no runtime code changes. No publication, merge or backport.

2026-12-01: owner confirms Beta 1.9 tested in Minecraft and all good. Runtime acceptance recorded as user-reported; exact JAR hash and individual test measurements not supplied. Feature freeze retained. Owner has requested release; finish dependency redistribution review before public submission. Audit commit d8f3eea8c841148161a911668b508d45feb12feb did not yet have a discoverable workflow run; trigger CI with a normal checkpoint commit. No public upload or merge.

## Prepared package

Release workflow 46519693511 completed successfully: candidate assembly passed, build and submit skipped, artifact 15425243819 (curseforge-release). User requested cumulative Beta 1.3–1.9 public changelog, compiled from actual PROJECT_STATE.md including intermediate builds and final behavior. Existing tested runtime preserved; no public file uploaded. Credentials user-confirmed configured. Redistribution review gate remains incomplete; do not mark reviewed falsely.

## CurseForge submission confirmed

2026-12-01: CurseForge upload confirmed by GitHub Actions run 46521258537, job 142210331477, returned file ID 9939005. Exact verified final JAR from artifact 15427751200 retained, cumulative Beta 1.3–1.9 changelog, version 0.1.0-beta.1.9, gameVersionNames 26.3/Fabric/Client/Java 25, held for manual release after moderation. File URL https://www.curseforge.com/minecraft/mc-mods/shatsu/files/9939005 (may not be publicly accessible pending approval). No update feed publication, merge or backport. Do not submit again.
