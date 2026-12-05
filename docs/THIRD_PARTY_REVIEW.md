## Beta 2.0 consolidated test artifact status — 2026-12-05

The historical artifact inspection above is not the current Beta 2.0 candidate. The active branch head `38eec88a078879b40d2e2d530630caac7b6d8a98` has passed Java 25 compile/check-only CI, but no JAR has been built for this candidate. The manual workflow's `package_jar=true` path runs `scripts/check_distribution.py` and `scripts/audit_release_dependencies.py`, then uploads the runtime JAR and a separate evidence bundle. Those checks establish structure and collect provenance evidence; they do not constitute legal clearance or runtime acceptance. Human review of exact notices, source/relinking obligations, font/filter provenance and the owner-selected Shatsu license remains required before public distribution.

No public release, CurseForge upload, update-feed publication, merge or backport is authorized by this checkpoint.

# Third-party redistribution review (preliminary, not clearance)

The current Gradle build includes the following nested dependencies. Published metadata is a starting point, not proof that every byte in the distributed JAR is covered by that license. Do not publish a release until exact artifact contents, notices, corresponding source availability and applicable redistribution/relinking requirements are checked.

| Component | Pinned version | Reported license / source |
|---|---|---|
| MP3SPI | 1.9.5.4 | LGPL 2.1 — https://central.sonatype.com/artifact/com.googlecode.soundlibs/mp3spi/1.9.5.4 |
| JLayer | 1.0.1.4 | LGPL 2.1 — https://central.sonatype.com/artifact/com.googlecode.soundlibs/jlayer/1.0.1.4 |
| JOrbis | 0.0.17.4 | LGPL 2.1 — https://central.sonatype.com/artifact/com.googlecode.soundlibs/jorbis/0.0.17.4 |
| Tritonus Share | 0.3.7.4 | LGPL 2.1 reported by package metadata; inspect component-specific notices — https://central.sonatype.com/artifact/com.googlecode.soundlibs/tritonus-share/0.3.7.4 |
| jFLAC codec | 1.5.2 | LGPL 2.1 — https://central.sonatype.com/artifact/org.jflac/jflac-parent/1.5.2 |
| SnakeYAML | 2.5 | Apache 2.0 per upstream POM; verify exact packaged notice — https://central.sonatype.com/artifact/org.yaml/snakeyaml/2.5 |
| 15 bundled menu fonts | pinned Google Fonts revision in build.gradle | OFL files downloaded alongside each TTF; verify individual license text and notices in assembled JAR |

The original soundlibs packaging project is https://github.com/pdudits/soundlibs. jFLAC parent metadata identifies https://github.com/nguillaumin/jflac. Fonts are fetched from https://github.com/google/fonts at the pinned revision with Git blob hashes.

## Required before public release

- Inspect all included JARs (including generated Loom metadata), copyright notices, license files, upstream source archives and build instructions for exact versions; retain applicable notices and satisfy source/replacement requirements. Separate nested archives alone do not establish LGPL compliance.
- Check any additional code or assets, including filter implementations and lists, against provenance and license. Do not redistribute the user's supplied reference JARs or extension ZIPs by default.
- MCEF Modern, Fabric API and optional Sound Physics Remastered are separately installed dependencies, not intended to be redistributed inside Shatsu.
- Choose an original Shatsu code license only with the owner. This inventory does not grant rights or waive obligations.
- Do not claim license clearance, service endorsement or public release readiness until review is complete.

## Exact artifact inspection

Release audit 2026-12-01: downloaded actual runtime JAR from artifact 15422344963 (CI 46514385870). SHA-256 13d9b241ca2b4a785882d134cf11a1962855cf836df27985b1e07f954b61f58d. Six exact nested dependencies (MP3SPI, JLayer, JOrbis, Tritonus Share, jFLAC, SnakeYAML), all contained Maven metadata but no standalone license/notice files detected. 15 font notice files present; filter script SHA-256 e69def50a21c6d0c48f1415c19c4624b86a7475ceb56dde1acac24bd0b0e377e. No supplied third-party reference JAR or extension ZIP present in runtime archive. This is inventory, not clearance. Maven network from current local environment unavailable; added CI audit to fetch exact upstream binaries, source JARs, POMs and license texts, compare class bytes and report other entry differences, extract upstream notices, and upload review evidence separately. Human review still required for complete source/build instructions, nested library replacement/relinking, asset/filter rights, distribution of notices and owner license decision. Latest release-preparation CI 46516365246 passed, artifact 15426331157, no runtime code changes. No publication, merge or backport.
