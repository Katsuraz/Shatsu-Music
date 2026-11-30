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
