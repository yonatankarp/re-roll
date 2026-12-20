# Security review: Kotlin CI: fail when a module runs fewer tests than expected

| | |
|---|---|
| Ticket | `t-mxtfng2q-da21` |
| Rounds | 1 |

## Round 1: passed

2026-12-20 00:23:13 UTC · strong (high), opus

I found nothing that blocks shipping. The new count check (`verifyTestCounts` in kotlin/build.gradle.kts) only reads JUnit XML files that the same job's own build wrote. It writes only to `GITHUB_STEP_SUMMARY`, and the only value passed into it from CI is `runner.os`, which GitHub sets, so nobody can inject anything through it. The `kotlin` job runs with `contents: read`. The release workflow gives the signing key only to the `publish` job, which runs on a tag and in the `release` environment. The CI `installers` call starts only when someone runs the workflow by hand, and anyone who can do that can already push tags.

### Trigger

- .github/workflows/ci.yml: +    # Windows runs the sh gradlew under Git Bash, as kotlin-release.yml does, so one command line serves every OS.
- .github/workflows/ci.yml: +    permissions:
- .github/workflows/kotlin-release.yml: +# with the game's own update key, an Ed25519 key kept as the RE_ROLL_UPDATE_KEY secret of the release environment, into
- .github/workflows/kotlin-release.yml: +permissions:
- .github/workflows/kotlin-release.yml: +    permissions:
- .github/workflows/kotlin-release.yml: +          persist-credentials: false
- .github/workflows/kotlin-release.yml: +          RE_ROLL_UPDATE_KEY: ${{ github.ref_type == 'tag' && secrets.RE_ROLL_UPDATE_KEY || '' }}
- .github/workflows/kotlin-release.yml: +            echo "::error::No RE_ROLL_UPDATE_KEY secret in the release environment: a release's latest.json must be sig
- .github/workflows/kotlin-release.yml: +          GH_TOKEN: ${{ github.token }}
- THIRD_PARTY_NOTICES.md: +   permission.
- reviewer: It changes the CI workflow (.github/workflows/ci.yml): new always-run Gradle and artifact-upload steps, plus the merged Kotlin release workflow, which uses a signing secret.

### Suggestions

- **Test-result XML is parsed with default DocumentBuilderFactory (external entities enabled)** (`kotlin/build.gradle.kts:59`): No real risk today. The only files it parses are the test results the same job's Gradle run writes under `build/test-results`. A pull request that could plant an XXE payload there can already run any code it likes through `./gradlew check` with the same `contents: read` token, so an XXE gains it nothing. It would matter only if this parser were ever pointed at XML from outside the build. — Fix: Turn off DTDs and external entities on the factory (`setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)`, `isExpandEntityReferences = false`), so the parser stays safe if later code reuses it on outside input.
