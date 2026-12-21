# Spec: Kotlin CI: fail when a module runs fewer tests than expected

| | |
|---|---|
| Ticket | `t-mxtfng2q-da21` |
| State | approved |
| Versions | 1 |

## Spec

## Problem
A Kotlin test run that stops early can still report success. During #257, one local `./gradlew check --rerun-tasks` ran only 138 of ui-compose's 1,809 tests and still said BUILD SUCCESSFUL. The CI `kotlin` job uploads test results only when it fails, so a run cut short on CI would pass and nobody would see it. Maintainers need CI to catch a short run, and they need to be able to read each module's test count on every run.

(The Kotlin build and its CI `kotlin` job live on the Kotlin migration branch (`claude/kotlin-rewrite`), not yet on `main`. This change goes where that job lives.)

## Requirements
R1. After the Kotlin checks run in the CI `kotlin` job, CI counts the tests each Kotlin module ran, using that run's own test results.

R2. A test counts as "ran" when it was executed: it passed or it failed. Skipped or disabled tests don't count.

R3. The repository keeps a minimum test count (a "floor") for each Kotlin module that has tests. The floors are plain, reviewable data that people edit by hand in the same change that adds tests.

R4. CI fails when any module ran fewer tests than its floor. The failure message names each module that fell short, with the number it ran and its floor.

R5. CI fails when a module has a floor but produced no test results at all, for example because its tests never started or its results are missing. The message names the module and says no results were found.

R6. CI fails when a module produced test results but has no floor recorded, for example a new module. The message names the module and the count it ran, so the floor can be added.

R7. When a module runs more than 10% above its floor, CI still passes but shows a visible notice in the run, naming the module, its count and its floor, so someone raises the floor.

R8. Every run of the `kotlin` job publishes a summary of each module's count next to its floor, whether the job passed or failed, and it can be read from the run page without downloading anything. The job also uploads the raw test results as an artifact on every run, pass or fail, not only on failure.

R9. The count check runs on every OS the `kotlin` job runs on, and each OS is checked on its own.

R10. If the Kotlin checks themselves fail, the job still fails as it does today. The summary and the artifact upload from R8 still happen.

R11. Nothing changes about how many tests run, which tests run, or how long they take. The check only reads results that already exist.

R12. As part of delivering this, it is shown once that a cut-short run fails CI. On a throwaway branch, a test is planted that ends the test JVM early in one module. A CI run on that branch fails because of the count check, not because of an ordinary test failure. The run is linked from issue #274 or from the merge commit. The planted test is never merged.

R13. The first floors match the counts of a full, healthy run on the branch at the time of the change.

## Acceptance criteria
AC1. Given every module runs at least its floor, when the `kotlin` job runs, then the job passes and its summary lists each module with its count and its floor.

AC2. Given ui-compose's floor is 1,809, when a run executes only 138 of its tests and Gradle still reports success, then the job fails with a message naming ui-compose, 138 and 1,809.

AC3. Given the throwaway branch with a planted test that ends the test JVM early, when CI runs on it, then the `kotlin` job fails at the count check, and the run is linked from #274 or the merge commit. The planted test does not exist on the target branch after the merge.

AC4. Given a module with a recorded floor whose test results are missing, when the job runs, then it fails and names that module as having no results.

AC5. Given a new module with tests but no floor recorded, when the job runs, then it fails and names the module and its count. After the floor is added, it passes.

AC6. Given a module with a floor of 100 that runs 111 tests, when the job runs, then it passes and shows a notice asking for that module's floor to be raised. With 110 tests, no notice appears.

AC7. Given a module where 5 of its 100 tests are skipped and its floor is 100, when the job runs, then its count is 95 and the job fails.

AC8. Given a run where an ordinary Kotlin test fails, when the job finishes, then the job fails, the per-module summary is still shown, and the test-result artifact is still uploaded.

AC9. Given a passing run, when someone opens the run page, then the per-module counts are readable there and the test-result artifact can be downloaded.

AC10. Given the `kotlin` job runs on more than one OS, when one OS runs short and the others don't, then only that OS's job fails.

## Non-goals
- Finding or fixing why the local run in #257 stopped early.
- Checking local `./gradlew` runs. This is a CI check only.
- Updating floors automatically, or failing when a count goes above its floor.
- The TypeScript test suites (`npm test`, `npm run test:ui`) and the book-gated tests.
- A permanent self-test of the count check inside CI.

## Open questions
None
