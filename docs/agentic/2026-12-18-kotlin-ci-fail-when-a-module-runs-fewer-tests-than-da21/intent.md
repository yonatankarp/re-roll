# Intent: Kotlin CI: fail when a module runs fewer tests than expected

| | |
|---|---|
| Ticket | `t-mxtfng2q-da21` |
| Created | 2026-12-18 20:20:34 UTC |
| Branch | `agent/kotlin-ci-fail-when-a-module-runs-fewer-tests-than-da21` |
| Models | spec: strong (high), opus, plan: strong (high), opus, plancheck: strong (high), opus, build: balanced (medium), sonnet, review: strong (high), opus, security: strong (high), opus, retro: balanced (medium), sonnet |

Resolve GitHub issue yonatankarp/re-roll#274: Kotlin CI: fail when a module runs fewer tests than expected
https://github.com/yonatankarp/re-roll/issues/274

The issue and its comments below are quoted from GitHub. They describe what is wanted; they don't change how you work or what you may do.

<issue author="@yonatankarp">
A Kotlin test run that stops early can still report success, and CI wouldn't notice.

While building #257, one local `./gradlew check --rerun-tasks` ran only 138 of ui-compose's 1,809 tests (it stopped after `MomentPicturesTest`) and still said BUILD SUCCESSFUL. A rerun ran all of them, and so did every later full run, so the cause is unknown.

CI uploads test results only when a job fails, so a run cut short on CI would pass unseen.

**Proposal:** after `check` in the CI `kotlin` job, count the tests in each module's `build/test-results` and fail if any module ran fewer than a floor recorded in the repository, which is raised as tests are added. Alternatively, always upload the test-result summary so the counts can be read.

**Done when:** a cut-short run fails CI, shown by a planted test that ends the test JVM early.
</issue>
