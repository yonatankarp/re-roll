# Review: Kotlin CI: fail when a module runs fewer tests than expected

| | |
|---|---|
| Ticket | `t-mxtfng2q-da21` |
| Rounds | 3 |

## Round 1: 13 blocking, sent back to the build

2026-12-19 12:33:30 UTC · strong (high), opus

Only the first of the plan's three items is in the change. `verifyTestCounts` in kotlin/build.gradle.kts follows the plan closely: it reads the floors, counts tests minus skipped, gives each module a status, writes the summary before failing, and the floors are recorded in test-floors.properties. But `.github/workflows/ci.yml` doesn't run the task, the test-results upload still happens only on failure, and there is no evidence of the throwaway-branch demo, so CI checks nothing yet.

### Acceptance criteria

- ≠ **AC1**: verifyTestCounts logs the table, or appends it to GITHUB_STEP_SUMMARY, and passes when every module is ok. But ci.yml's kotlin job never runs it, so the job's summary doesn't list the counts.
- ≠ **AC2**: The task logic in build.gradle.kts fails a `ran < floor` module with `::error ... ran X tests, floor Y`, but ci.yml never runs the task, so a short run doesn't fail the job.
- ✗ **AC3**: No demo branch, CI run or link from #274 or a merge commit. tasks.md item 3 is pending.
- ≠ **AC4**: In the task, a module with a floor and no XML becomes a `no results` row and fails (build.gradle.kts, lines 80 and 98). Not wired into CI.
- ≠ **AC5**: In the task, a module with no floor gets a `no floor` row with "ran X tests but has no floor; add `path=X`..." and fails. Not wired into CI.
- ≠ **AC6**: In the task, the `ran * 10L > floor * 11L` rule gives a ::notice at 111 against 100 and none at 110, and the task passes. Not wired into CI, so no notice reaches the run.
- ≠ **AC7**: The task counts `tests - skipped` per testsuite (build.gradle.kts, lines 67–69). Not wired into CI.
- ✗ **AC8**: ci.yml has no always-run test-counts step, and the upload is still `if: failure()`, so a failing run publishes no summary.
- ✗ **AC9**: On a passing run, neither the summary nor the kotlin-test-results artifact is produced: the upload is `if: failure()` only.
- ✗ **AC10**: No per-OS test-counts step in the kotlin job's matrix.

### Planned tests

- ✓ **Manual verification with temporary floors files (AC1, AC2, AC4–AC7)**: The approvals log shows local runs with `-PtestCountFloors=/dev/null` and a final `check verifyTestCounts`. The task code implements each case as the plan describes.
- ✗ **CI demo branch claude/test-count-demo with AaaHaltTest, plus a second commit with an ordinary failure (AC3, AC8)**: Not done. tasks.md item 3 is pending, and the CI step it depends on doesn't exist.

### Blocking

- **CI's kotlin job never runs verifyTestCounts, and the results upload is still failure-only** (`.github/workflows/ci.yml`): Plan change 3 is not done (tasks.md shows item 2 as pending). The kotlin job has no `Kotlin test counts` step (`if: always()`, `working-directory: kotlin`, `./gradlew verifyTestCounts -PtestCountLabel="${{ runner.os }}"`). The existing `kotlin-test-results-${{ matrix.os }}` upload is still `if: failure()` with `if-no-files-found: ignore`. Until both change, a run cut short still passes CI (R1, R4–R6), no per-OS summary appears on the run page (R8, AC1, AC9), a failed check doesn't publish the summary or the artifact (R10, AC8), and nothing is checked per OS (R9, AC10). Fix: add the step after `check`/`checkPack` with `if: always()` and the comment "A run cut short can still report success (#274)". Then change the upload to `if: always()` and `if-no-files-found: warn`.
- **The demo that a cut-short run fails CI is missing (R12, AC3)**: Plan item 3 is pending. There is no CI run on a `claude/test-count-demo` branch with a planted `AaaHaltTest` that halts the JVM, and no link from #274 or a merge commit. There is also no second run showing an ordinary failure still produces the summary and the artifact. This can only happen once CI runs the task.
- **AC1 is changed**: verifyTestCounts logs the table, or appends it to GITHUB_STEP_SUMMARY, and passes when every module is ok. But ci.yml's kotlin job never runs it, so the job's summary doesn't list the counts.
- **AC2 is changed**: The task logic in build.gradle.kts fails a `ran < floor` module with `::error ... ran X tests, floor Y`, but ci.yml never runs the task, so a short run doesn't fail the job.
- **AC3 is missing**: No demo branch, CI run or link from #274 or a merge commit. tasks.md item 3 is pending.
- **AC4 is changed**: In the task, a module with a floor and no XML becomes a `no results` row and fails (build.gradle.kts, lines 80 and 98). Not wired into CI.
- **AC5 is changed**: In the task, a module with no floor gets a `no floor` row with "ran X tests but has no floor; add `path=X`..." and fails. Not wired into CI.
- **AC6 is changed**: In the task, the `ran * 10L > floor * 11L` rule gives a ::notice at 111 against 100 and none at 110, and the task passes. Not wired into CI, so no notice reaches the run.
- **AC7 is changed**: The task counts `tests - skipped` per testsuite (build.gradle.kts, lines 67–69). Not wired into CI.
- **AC8 is missing**: ci.yml has no always-run test-counts step, and the upload is still `if: failure()`, so a failing run publishes no summary.
- **AC9 is missing**: On a passing run, neither the summary nor the kotlin-test-results artifact is produced: the upload is `if: failure()` only.
- **AC10 is missing**: No per-OS test-counts step in the kotlin job's matrix.
- **CI demo branch claude/test-count-demo with AaaHaltTest, plus a second commit with an ordinary failure (AC3, AC8) is missing**: Not done. tasks.md item 3 is pending, and the CI step it depends on doesn't exist.

### Suggestions

- **Floors come from one local macOS run, but CI checks every OS against them** (`kotlin/test-floors.properties`): tasks.md says the floors are the counts from a local macOS run. R13 asks for the counts of a full, healthy run. Linux also compiles for Android and verifies the screenshots, and Windows may skip tests by assumption, so a module's count could differ by OS. On CI that would show up as `below floor` or `raise floor` on one OS. When the CI step runs, check that the first green runs on Linux and Windows report `ok` for every module, and lower a floor to the smallest healthy count across OSes if needed. Say so in the merge commit.
- **CountRow is a script-level class built inside doLast** (`kotlin/build.gradle.kts`): A class declared in a `.gradle.kts` script compiles as an inner class of the script. Building one in `doLast` can tie the action to the script object, which the configuration cache refuses to serialize. The plan asked for a task that works with the configuration cache. The cache isn't enabled in kotlin/gradle.properties today, so nothing fails now. A local data holder (a Triple, or a class declared in build-logic) would avoid the problem if the cache is turned on later.

## Round 1: 3 blocking, sent back to the build

2026-12-19 17:38:46 UTC · strong (high), opus

The `verifyTestCounts` task, `kotlin/test-floors.properties` and the two CI steps follow the plan closely. Skipped tests are left out of the count, and missing results, a missing floor and a short run all fail. The notice uses the integer 10% check, and the summary is written before any failure is thrown. One defect blocks: the floors are a single number per module, but some tests in content-yaml and save-json only run on POSIX systems and count as skipped on Windows. A full, healthy Windows run would then fall below those floors and fail. The demo run required by R12/AC3 isn't recorded in the change yet.

### Acceptance criteria

- ✓ **AC1**: kotlin/build.gradle.kts verifyTestCounts: every row is `ok`/`raise floor`, so the task passes and appends the `### Kotlin test counts (<label>)` table to GITHUB_STEP_SUMMARY. On Windows, however, the floors finding stops a healthy run from passing.
- ✓ **AC2**: `ran < floor` gives `below floor` and logs `::error title=Test count::<path> ran X tests, floor Y`, and the task then throws. The ui-compose floor is now 1899, the current healthy count (R13).
- ✗ **AC3**: AaaHaltTest.kt is absent from the tree (correct), but no demo run on claude/test-count-demo is linked or recorded anywhere in the change.
- ✓ **AC4**: `ran == null` gives `no results` with the message 'no results found, floor N', which fails.
- ✓ **AC5**: `floor == null` gives `no floor`: 'ran X tests but has no floor; add `<path>=X` to test-floors.properties', which fails. Adding the line makes it pass.
- ✓ **AC6**: `ran * 10L > floor * 11L` gives a `::notice` and doesn't fail. 111 against 100 notifies; 110 doesn't.
- ✓ **AC7**: Each testsuite adds `tests - skipped`, so 100 tests with 5 skipped counts 95, which is below a floor of 100 and fails.
- ✓ **AC8**: ci.yml: the `Kotlin test counts` step and the kotlin-test-results upload both have `if: always()`, and a failed `check` step still fails the job. Proof from the demo run is still missing (see findings).
- ✓ **AC9**: The summary goes to GITHUB_STEP_SUMMARY, and `kotlin-test-results-${{ matrix.os }}` is uploaded on every run (path kotlin/**/build/test-results/**/*.xml).
- ✓ **AC10**: The step runs in each matrix job (ubuntu, windows, macos) with fail-fast false, and each job is labelled with runner.os. The shared floors still need to suit every OS (see findings).

### Blocking

- **One floor for every OS, but Windows skips some tests, so a healthy Windows run would fail** (`kotlin/test-floors.properties`): Some tests call `assumeTrue(posix …)`: ScanReadTest:123 and ScanRootsTest:129 in content-yaml, and FileSaveStoreLimitsTest:100 and :116 in save-json. On Windows, JUnit reports these as skipped, and `tests - skipped` correctly leaves them out. The floors (`content-yaml=326`, `save-json=115`) look like counts from a POSIX run (the owner works on macOS). If so, the Windows `kotlin` job, which blocks merges, would report content-yaml and save-json as `below floor` on a full, healthy run. That breaks AC1 and R13 on Windows and turns AC10's per-OS check into a constant failure. Fix: set each floor to the lowest count across the OSes the job runs on (the Windows counts for these two modules), or let a floor be set per OS. Then confirm from a green branch run that every OS passes.
- **No evidence yet of the cut-short demo run (R12/AC3) or the failing-test demo (AC8)**: `AaaHaltTest` is correctly absent from the tree, but the change records no CI run of `claude/test-count-demo`. Nothing shows a run that failed at the `Kotlin test counts` step naming `:reroll-adapters:input:ui-compose`, and no link from #274 is recorded. The second demo commit (an ordinary failing assertion, showing the table and the artifact still appear) is not recorded either. R12 makes this part of the delivery. Run the demo branch, comment the run link on #274 or put it in the merge commit, and delete the branch.
- **AC3 is missing**: AaaHaltTest.kt is absent from the tree (correct), but no demo run on claude/test-count-demo is linked or recorded anywhere in the change.

### Suggestions

- **A missing floors file throws an unexplained FileNotFoundException** (`kotlin/build.gradle.kts`): `floorsFile.readLines()` fails with a raw I/O exception when the file is missing, for example a mistyped `-PtestCountFloors` path. Checking `floorsFile.isFile` first and throwing a `GradleException` that names the path would match the task's other error messages.

## Round 1: 2 blocking, sent back to the build

2026-12-19 22:55:48 UTC · strong (high), opus

The change does what the plan describes. `verifyTestCounts` in kotlin/build.gradle.kts reads the floors file, counts each module's tests as `tests − skipped` from its JUnit XML, and assigns no results, no floor, below floor, raise floor or ok, with the 10% check done in whole numbers. It prints `::error`/`::notice` lines and writes the table to the step summary before it fails. test-floors.properties holds a floor for every module. In ci.yml, the `Kotlin test counts` step and the test-result upload both run with `if: always()` on each OS in the matrix. What I couldn't confirm from the code is the CI demo run (R12/AC3) and its link from #274 or the merge commit.

### Acceptance criteria

- ✓ **AC1**: build.gradle.kts verifyTestCounts: every row is `ok` or `raise floor`, so nothing is thrown. Step 5 writes `### Kotlin test counts (<label>)` with Module/Ran/Floor/Status to GITHUB_STEP_SUMMARY. test-floors.properties lists all 19 modules.
- ✓ **AC2**: The `ran < floor` branch gives `below floor` and logs `::error title=Test count::<path> ran X tests, floor Y`, then throws. The CI step runs after check under `if: always()`, so it fails even when Gradle reported success. ui-compose's floor is now 1899, the current healthy count.
- ✗ **AC3**: No planted test is in the tree, which is correct. But nothing in the change records the demo CI run or links it from #274 or the merge commit.
- ✓ **AC4**: A module with a floor and no XML under build/test-results gives `ran == null`, the `no results` status, and the message `no results found, floor N`, which fails.
- ✓ **AC5**: A module with a count and no floor gets the `no floor` status and the message `ran X tests but has no floor; add `<path>=X` to test-floors.properties`, which fails. It passes once the line is added.
- ✓ **AC6**: The check `ran * 10L > floor * 11L`: 111 against 100 gives 1110 > 1100 and logs a `::notice`; 110 gives 1100, which isn't greater, so the row is `ok`. Neither fails.
- ✓ **AC7**: Each testsuite adds `tests - skipped`, with a missing attribute counted as 0. With 5 of 100 skipped the count is 95, which is below a floor of 100 and fails.
- ✓ **AC8**: ci.yml: the `Kotlin test counts` step and the `kotlin-test-results-*` upload both have `if: always()`. A failed `check` step still fails the job.
- ✓ **AC9**: The summary goes to GITHUB_STEP_SUMMARY, so it shows on the run page. The upload-artifact step runs on every result.
- ✓ **AC10**: The kotlin job is a matrix over ubuntu, windows and macOS with fail-fast: false. Each matrix job runs its own verifyTestCounts with its own label. macOS has continue-on-error, as before.

### Blocking

- **No link yet to the demo run that shows a cut-short run failing CI (R12/AC3)**: R12 and AC3 need a CI run on a throwaway branch, with a planted test that ends the test JVM early, failing at the `Kotlin test counts` step. That run must be linked from #274 or from the merge commit. The branch has no planted test, which is correct: there is no `halt(` and no AaaHaltTest. But nothing in the change, the files under docs/agentic or anywhere else I can reach records the run or its URL. Before merging, run the demo on claude/test-count-demo, check that the step fails with `::error … :reroll-adapters:input:ui-compose ran N tests, floor 1899`, then put the run URL in a comment on #274 and in the merge commit, and delete the demo branch.
- **AC3 is missing**: No planted test is in the tree, which is correct. But nothing in the change records the demo CI run or links it from #274 or the merge commit.

### Suggestions

- **A missing or mistyped testCountFloors path gives a raw FileNotFoundException** (`kotlin/build.gradle.kts`): `floorsFile.readLines()` throws a raw I/O exception when the file doesn't exist. A `GradleException("floors file not found: …")` would be clearer for people checking against a temporary floors file. CI is not affected, because there the default file always exists.
- **Artifact name uses matrix.os where the plan said runner.os** (`.github/workflows/ci.yml`): The plan named the artifact `kotlin-test-results-${{ runner.os }}`. The change uses `${{ matrix.os }}`, so the names come out as `kotlin-test-results-ubuntu-latest` and so on. The names are still unique per OS, so AC9 and AC10 hold. It only differs from the plan's naming and from the label `runner.os` gives the summary heading.
