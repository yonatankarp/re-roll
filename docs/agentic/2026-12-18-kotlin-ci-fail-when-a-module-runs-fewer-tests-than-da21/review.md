# Review: Kotlin CI: fail when a module runs fewer tests than expected

| | |
|---|---|
| Ticket | `t-mxtfng2q-da21` |
| Rounds | 9 |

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

## Round 1: 2 blocking, sent back to the build

2026-12-19 23:20:39 UTC · strong (high), opus

The `verifyTestCounts` task in kotlin/build.gradle.kts, the floors file and the CI wiring (an `if: always()` count step and an `if: always()` upload of the results on each OS) do what the spec and plan ask. The task reads results only, counts tests minus skipped, fails on a short count, on missing results and on a missing floor, prints a notice when a count is more than 10% above its floor, and writes the summary table before it fails. The one gap is R12/AC3: nothing in the repository records the cut-short demo run or links it, and the merge commit that is supposed to carry the link doesn't exist yet.

### Acceptance criteria

- ✓ **AC1**: build.gradle.kts verifyTestCounts: rows with status `ok` don't fail, and the table `### Kotlin test counts (<label>)` / `| Module | Ran | Floor | Status |` goes to GITHUB_STEP_SUMMARY. Local run 7 in verification.md shows every module ok.
- ✓ **AC2**: `ran < floor` gives `below floor` and `::error title=Test count::<path> ran X tests, floor Y`, then a GradleException. The CI step runs with `if: always()`, so it runs even when check reported success.
- ✗ **AC3**: No demo run link is found in the repository or in a merge commit (none made yet). tasks.md still lists the demo as pending. AaaHaltTest is correctly absent.
- ✓ **AC4**: `ran == null` gives `no results` with the message "no results found, floor N", which fails. A module counts as having results only if its test-results dir holds at least one *.xml.
- ✓ **AC5**: `floor == null` gives `no floor`: "ran X tests but has no floor; add `<path>=X` to test-floors.properties", which fails.
- ✓ **AC6**: `ran * 10L > floor * 11L` gives `raise floor` with `::notice` and no failure: 111 against 100 notifies, 110 doesn't.
- ✓ **AC7**: The count adds `tests - skipped` for each testsuite element, so 95 is below 100 and fails.
- ✓ **AC8**: In code: the count step and the upload both have `if: always()`, and the summary is written before the exception. The demo run showing it on CI isn't recorded (see the AC3 finding).
- ✓ **AC9**: The summary goes to GITHUB_STEP_SUMMARY, and upload-artifact `kotlin-test-results-${{ matrix.os }}` runs with `if: always()` on every OS.
- ✓ **AC10**: The kotlin job has an OS matrix (ubuntu, windows, macos), each with its own count step, label (`runner.os`) and result. macOS is continue-on-error, as it already was.

### Blocking

- **Cut-short demo run (R12/AC3, and the AC8 failure demo) is not linked or recorded anywhere visible**: The plan's step 4 says to link the CI run on `claude/test-count-demo` from #274 and from the merge commit. The branch's last commit is titled "record the cut-short demo run", but no run URL appears anywhere in the tree. tasks.md still lists item 3 (the demo) as pending, and the merge commit hasn't been written. The second demo commit, an ordinary failing assertion that should show the table and the artifact still appear (AC8), isn't recorded either. Fix: put the demo run's URL (and the AC8 run's) in the #274 comment and in the merge commit message, and confirm that run failed at the `Kotlin test counts` step with `::error … :reroll-adapters:input:ui-compose ran N tests, floor 1899`. AaaHaltTest is correctly absent from the tree.
- **AC3 is missing**: No demo run link is found in the repository or in a merge commit (none made yet). tasks.md still lists the demo as pending. AaaHaltTest is correctly absent.

### Suggestions

- **Artifact named after matrix.os rather than runner.os as planned** (`.github/workflows/ci.yml`): The plan names the artifact `kotlin-test-results-${{ runner.os }}`. The step uses `${{ matrix.os }}`, which gives names like `kotlin-test-results-ubuntu-latest`. The names are still unique and usable, but they don't match the plan or the summary heading's label (`runner.os`). Either choice is fine; just keep them consistent.
- **No message for the stale tasks.md / plan's 1809 expectation** (`kotlin/build.gradle.kts`): The floors file records ui-compose at 1899 (the module has grown since #257), and the content-yaml and save-json floors are the Windows counts, 2 below macOS and Linux. The file's header explains the OS difference, which is good. Saying in the merge commit that these are deliberate departures from the plan's "about 1809" and from R13's "match a full run" would help reviewers of the floors.

## Round 2: 1 blocking, sent back to the build

2026-12-19 23:25:08 UTC · strong (high), opus

The change does what the spec and plan ask. `verifyTestCounts` in kotlin/build.gradle.kts reads the floors, counts tests minus skipped, writes the summary before it fails, and handles each status the plan lists. The CI `kotlin` job runs the count step and the artifact upload with `if: always()` on each OS. The demo run is now recorded: demo-run.md has the run URL, says the owner linked it from #274, and there is no AaaHaltTest in the tree. Two suggestions are left: the artifact name doesn't match the plan, and the merge commit should explain why some floors differ from the plan's numbers.

### Acceptance criteria

- ✓ **AC1**: kotlin/build.gradle.kts verifyTestCounts: every row `ok` means no throw; the summary table (Module | Ran | Floor | Status) is appended to GITHUB_STEP_SUMMARY. ci.yml step `Kotlin test counts` runs it.
- ✓ **AC2**: The `ran < floor` branch gives `::error title=Test count::<path> ran X tests, floor Y`. The floor for :reroll-adapters:input:ui-compose is 1899, since the module has grown past the spec's 1809. The demo run failed with ui-compose ran 0 tests, floor 1899.
- ✓ **AC3**: demo-run.md records https://github.com/yonatankarp/re-roll/actions/runs/50551305314, linked from #274. Linux passed `check` and then failed at the `Kotlin test counts` step. No AaaHaltTest is in the tree.
- ✓ **AC4**: `ran == null` gives `no results` with the message "no results found, floor N", and fails.
- ✓ **AC5**: `floor == null` gives `no floor` with "ran X tests but has no floor; add `<path>=X` to test-floors.properties", and fails.
- ✓ **AC6**: `ran * 10L > floor * 11L` gives a `raise floor` notice and doesn't fail: 111 against 100 notifies, 110 doesn't.
- ✓ **AC7**: Each testsuite adds `tests - skipped`, so 100 tests with 5 skipped count as 95, which is below a floor of 100 and fails.
- ✓ **AC8**: The ci.yml count step and the kotlin-test-results upload both have `if: always()`, and the summary is written before the throw. In the demo, the Windows job failed `check` and still ran the count step and uploaded the artifact. This is the owner's report; see the suggestion about the skipped second commit.
- ✓ **AC9**: The summary goes to GITHUB_STEP_SUMMARY on every run, and the upload-artifact step (if: always(), retention 14 days) uploads kotlin/**/build/test-results/**/*.xml.
- ✓ **AC10**: The kotlin job uses an os matrix (ubuntu, windows, macos) with fail-fast: false. Each job runs its own count step, labelled with runner.os.

### Planned tests

- ✓ **Demo AaaHaltTest on claude/test-count-demo (never merged)**: demo-run.md: the run on the throwaway branch failed at the count step. The branch is deleted, and AaaHaltTest is absent from the tree.
- ≠ **Demo second commit with an ordinary failing assertion (AC8)**: There was no separate commit. AC8 is shown by the Windows job in the same run, which failed `check` and still produced the summary and the artifact.

### Previous round

- ✓ fixed: **Cut-short demo run (R12/AC3, and the AC8 failure demo) is not linked or recorded anywhere visible**: demo-run.md now records the run URL (actions/runs/50551305314), says it is linked from #274, and reports that Linux failed at the `Kotlin test counts` step and that Windows' failed check still produced the summary and the artifact. AaaHaltTest is not in the tree. The skipped separate AC8 commit is now a new suggestion.
- ● still open (suggestion): **Artifact named after matrix.os rather than runner.os as planned**: ci.yml line 128 still uses `kotlin-test-results-${{ matrix.os }}`, while the summary label uses runner.os.
- ● still open (suggestion): **No message for the stale tasks.md / plan's 1809 expectation**: The floors are still 1899 for ui-compose, and content-yaml and save-json keep their Windows counts. The merge commit, which should explain these departures, isn't written yet.
- ✓ fixed: **AC3 is missing**: The demo run's URL is recorded in demo-run.md and linked from #274, which is what AC3 accepts (#274 or the merge commit).

### Blocking

- **Demo second commit with an ordinary failing assertion (AC8) is changed**: There was no separate commit. AC8 is shown by the Windows job in the same run, which failed `check` and still produced the summary and the artifact.

### Suggestions

- **AC8 rests on the Windows job failing `check`, not on the planned separate failing-assertion commit** (`docs/agentic/2026-12-18-kotlin-ci-fail-when-a-module-runs-fewer-tests-than-da21/demo-run.md`): The plan's step 4 calls for a second temporary commit with an ordinary failing assertion, to show that the table and the artifact still appear (AC8). demo-run.md instead points to the Windows job in the same run. That job failed `check` for an unstated reason (likely the halt itself), and the count step and the artifact upload still ran. The mechanism is the same: the count step and the upload both run under `if: always()` whatever makes `check` fail, so AC8 holds. Still, say in the merge commit why the separate commit was skipped, or name the cause of the Windows failure, so the departure from the plan is recorded. The merge commit should also repeat the run URL, as demo-run.md says.
- **Artifact named after matrix.os rather than runner.os as planned** (`.github/workflows/ci.yml`): The plan names the artifact `kotlin-test-results-${{ runner.os }}`. The step uses `${{ matrix.os }}`, which gives names like `kotlin-test-results-ubuntu-latest`. The names are still unique and usable, but they don't match the plan or the summary heading's label (`runner.os`). Either choice is fine; just keep them consistent.
- **No message for the stale tasks.md / plan's 1809 expectation** (`kotlin/build.gradle.kts`): The floors file records ui-compose at 1899 (the module has grown since #257), and the content-yaml and save-json floors are the Windows counts, 2 below macOS and Linux. The file's header explains the OS difference, which is good. Saying in the merge commit that these are deliberate departures from the plan's "about 1809" and from R13's "match a full run" would help reviewers of the floors.

## Round 3: 1 blocking, sent back to the build

2026-12-19 23:25:46 UTC · strong (high), opus

The change is the same as last round. `verifyTestCounts` in kotlin/build.gradle.kts, kotlin/test-floors.properties and the `Kotlin test counts` step plus the always-on artifact upload in ci.yml follow the plan and meet every acceptance criterion as written. The demo run on the throwaway branch shows a cut-short run failing at the count check. The one gap left is the plan's second demo commit, the one with an ordinary failing assertion (AC8). That commit was never made, so that planned test is still recorded as changed and still blocks.

### Acceptance criteria

- ✓ **AC1**: kotlin/build.gradle.kts verifyTestCounts: rows with status ok, the summary table '| Module | Ran | Floor | Status |' is appended to GITHUB_STEP_SUMMARY, and the task throws only when a row is failing
- ✓ **AC2**: `ran < floor` gives 'below floor' and the line `::error title=Test count::<path> ran X tests, floor Y`. demo-run.md: on Linux, ui-compose ran 0 against a floor of 1899 and failed at the count step
- ✓ **AC3**: demo-run.md links run 50551305314 and says it is linked from #274. The Linux job failed at the `Kotlin test counts` step. AaaHaltTest is not in the tree, and the merge commit is asked to repeat the URL
- ✓ **AC4**: `ran == null` gives 'no results' and the message 'no results found, floor N', which fails
- ✓ **AC5**: `floor == null` gives 'no floor' with 'ran X tests but has no floor; add `<path>=X` to test-floors.properties', which fails
- ✓ **AC6**: `ran * 10L > floor * 11L` gives 'raise floor' and a ::notice that doesn't fail. 111 against 100 notifies and 110 doesn't
- ✓ **AC7**: The count is `tests - skipped` for each testsuite element, so 95 against a floor of 100 is below floor
- ✓ **AC8**: In ci.yml both the `Kotlin test counts` step and the kotlin-test-results upload have `if: always()`, so they run even when `check` failed. The demo Windows job failed `check` and still produced the summary and the artifact
- ✓ **AC9**: The summary goes to GITHUB_STEP_SUMMARY, and every run uploads `kotlin-test-results-${{ matrix.os }}` (XML, kept 14 days)
- ✓ **AC10**: The kotlin job's matrix runs ubuntu, windows and macos with fail-fast false. Each job runs its own count step with the label `runner.os`

### Planned tests

- ✓ **Demo AaaHaltTest on claude/test-count-demo (never merged)**: demo-run.md: the run on the throwaway branch failed at the count step (ui-compose ran 0, floor 1899). The branch is deleted, and AaaHaltTest is absent from the tree.
- ≠ **Demo second commit with an ordinary failing assertion (AC8)**: There is still no separate commit with an ordinary failing assertion. demo-run.md points instead to the Windows job of the halt run, which failed `check` for an unstated reason and still produced the summary and the artifact.

### Previous round

- ● still open (suggestion): **AC8 rests on the Windows job failing `check`, not on the planned separate failing-assertion commit**
- ● still open (suggestion): **Artifact named after matrix.os rather than runner.os as planned**
- ● still open (suggestion): **No message for the stale tasks.md / plan's 1809 expectation**
- ● still open (blocking): **Demo second commit with an ordinary failing assertion (AC8) is changed**

### Blocking

- **Demo second commit with an ordinary failing assertion (AC8) is changed**: There was no separate commit. AC8 is shown by the Windows job in the same run, which failed `check` and still produced the summary and the artifact.

### Suggestions

- **AC8 rests on the Windows job failing `check`, not on the planned separate failing-assertion commit** (`docs/agentic/2026-12-18-kotlin-ci-fail-when-a-module-runs-fewer-tests-than-da21/demo-run.md`): The plan's step 4 calls for a second temporary commit with an ordinary failing assertion, to show that the table and the artifact still appear (AC8). demo-run.md instead points to the Windows job in the same run. That job failed `check` for an unstated reason (likely the halt itself), and the count step and the artifact upload still ran. The mechanism is the same: the count step and the upload both run under `if: always()` whatever makes `check` fail, so AC8 holds. Still, say in the merge commit why the separate commit was skipped, or name the cause of the Windows failure, so the departure from the plan is recorded. The merge commit should also repeat the run URL, as demo-run.md says.
- **Artifact named after matrix.os rather than runner.os as planned** (`.github/workflows/ci.yml`): The plan names the artifact `kotlin-test-results-${{ runner.os }}`. The step uses `${{ matrix.os }}`, which gives names like `kotlin-test-results-ubuntu-latest`. The names are still unique and usable, but they don't match the plan or the summary heading's label (`runner.os`). Either choice is fine; just keep them consistent.
- **No message for the stale tasks.md / plan's 1809 expectation** (`kotlin/build.gradle.kts`): The floors file records ui-compose at 1899 (the module has grown since #257), and the content-yaml and save-json floors are the Windows counts, 2 below macOS and Linux. The file's header explains the OS difference, which is good. Saying in the merge commit that these are deliberate departures from the plan's "about 1809" and from R13's "match a full run" would help reviewers of the floors.

## Round 1: 1 blocking, sent back to the build

2026-12-20 00:19:41 UTC · strong (high), opus

The change does what the spec and plan ask. `verifyTestCounts` in kotlin/build.gradle.kts counts tests minus skipped from each module's own JUnit XML. It fails when a module is below its floor, has no results, or has results but no floor, and it prints a notice when a count is more than 10% above its floor. It writes the per-OS table to the step summary before it fails. In ci.yml, the count step and the XML upload both run with `if: always()` in every matrix job. Both demo runs are now recorded in demo-run.md: the cut-short run (50551305314) and the ordinary-failure run (50553783806). Neither planted test is in the tree. One problem is left before merging: a branch commit message carries a Co-Authored-By line, which the repository forbids.

### Acceptance criteria

- ✓ **AC1**: kotlin/build.gradle.kts verifyTestCounts: rows marked `ok` don't throw, and step 5 appends `### Kotlin test counts (<label>)` with `| Module | Ran | Floor | Status |` to GITHUB_STEP_SUMMARY. The ci.yml step `Kotlin test counts` runs it after check and checkPack.
- ✓ **AC2**: `ran < floor` gives `below floor`, logs `::error title=Test count::<path> ran X tests, floor Y`, then throws GradleException. demo-run.md: on Linux, check passed and the count step then failed with ui-compose at 0 against a floor of 1899. The floor is the current healthy count.
- ✓ **AC3**: demo-run.md links https://github.com/yonatankarp/re-roll/actions/runs/50551305314 on branch claude/test-count-demo (deleted) and says it is linked from #274. Linux failed at the `Kotlin test counts` step. No AaaHaltTest is in the tree (Glob kotlin/**/AaaHalt* finds nothing).
- ✓ **AC4**: build.gradle.kts: a module with a floor and no *.xml under build/test-results has `ran == null`. That gives the `no results` status and the message `no results found, floor N`, which fails.
- ✓ **AC5**: `floor == null` gives `no floor` with "ran X tests but has no floor; add `<path>=X` to test-floors.properties", which fails. It passes once the line is in test-floors.properties.
- ✓ **AC6**: `ran * 10L > floor * 11L` gives `raise floor` and a `::notice` without failing. 111 against 100 notifies; 110 against 100 gives `ok`.
- ✓ **AC7**: Each `testsuite` element adds `tests - skipped`, with a missing attribute counted as 0. 100 tests with 5 skipped count as 95, which is below a floor of 100 and fails.
- ✓ **AC8**: In ci.yml, the count step and the `kotlin-test-results-*` upload both have `if: always()`, and a failed check step still fails the job. demo-run.md records run 50553783806 (AaaFailTest in reroll-domain:kernel): check failed on every OS, the count step ran, and all three artifacts were uploaded.
- ✓ **AC9**: The summary goes to GITHUB_STEP_SUMMARY on the run page. upload-artifact (if: always(), path kotlin/**/build/test-results/**/*.xml, if-no-files-found: warn) runs on every result.
- ✓ **AC10**: The kotlin job runs a matrix over ubuntu, windows and macos with fail-fast: false. Each job runs its own `verifyTestCounts -PtestCountLabel=runner.os` against its own results. macOS keeps its existing continue-on-error.

### Planned tests

- ✓ **Manual verification with temporary floors files (AC1, AC2, AC4–AC7)**: The task supports `-PtestCountFloors`. The earlier rounds' approvals and verification logs show local runs with an empty or temporary floors file. The evaluation code implements each case as the plan describes.
- ✓ **Demo AaaHaltTest on claude/test-count-demo (never merged)**: demo-run.md: run 50551305314 failed at the count step on Linux (ui-compose ran 0, floor 1899). The branch is deleted and AaaHaltTest is absent from the tree.
- ✓ **Demo second commit with an ordinary failing assertion (AC8)**: demo-run.md: run 50553783806 with AaaFailTest (`assertEquals(1, 2)` in reroll-domain:kernel). check failed, the count step ran and passed, and all kotlin-test-results-<os> artifacts uploaded. AaaFailTest is not in the tree.

### Blocking

- **Branch commit carries a Co-Authored-By line, which CLAUDE.md forbids**: CLAUDE.md, under Git, says to never add Co-Authored-By or other attribution lines to commits. The approvals log (docs/agentic/.../approvals.md, line 35) shows that the amended commit "Record the cut-short demo run for the test-count check (#274)" (365b39c) was written with a `Co-Authored-By: Claude Sonnet 5.5 …` trailer. The repository merges with `--no-ff`, so this commit would land in main's history for good. Fix: reword that commit, and any other branch commit with the trailer (check line 31's commit too), before merging.

### Suggestions

- **Artifact named after matrix.os rather than runner.os as planned** (`.github/workflows/ci.yml`): The plan names the artifact `kotlin-test-results-${{ runner.os }}`. The step uses `${{ matrix.os }}`, which gives names like `kotlin-test-results-ubuntu-latest`. The summary heading uses `runner.os` (`Linux`). The names are still unique per OS, so this works. It is just inconsistent with the plan and with the summary label.
- **No message for the stale tasks.md / plan's 1809 expectation** (`kotlin/test-floors.properties`): ui-compose's floor is 1899, not the 1809 from the spec and plan, because the module has grown. The content-yaml and save-json floors are the Windows counts, 2 below a Linux or macOS run, because of POSIX-only `assumeTrue` tests. The file header explains the OS difference. The merge commit should also record both deliberate departures from the plan and from R13's "match a full run", and repeat the demo run URLs, as demo-run.md says it will.

## Round 2: 1 blocking, sent back to the build

2026-12-20 00:21:14 UTC · strong (high), opus

The change does what the spec and plan ask. `verifyTestCounts` and `test-floors.properties` are in place, and the `kotlin` job in ci.yml runs the count step and the results upload on every run. Two demo runs on throwaway branches are recorded: one cut short by a JVM halt and one with an ordinary failing test. The Co-Authored-By finding is still open: the newest commit was also written with the trailer. A `filter-branch` rewrite ran right after it, but I can't confirm from here that the trailers are gone.

### Acceptance criteria

- ✓ **AC1**: kotlin/build.gradle.kts verifyTestCounts writes the Markdown table to GITHUB_STEP_SUMMARY before any failure. In ci.yml the `Kotlin test counts` step runs with if: always() and -PtestCountLabel=runner.os.
- ✓ **AC2**: A row below its floor fails with "ran X tests, floor Y". ui-compose's floor is 1899 (the module grew past the spec's 1809). Demo run 50551305314 failed on Linux with ui-compose ran 0, floor 1899.
- ✓ **AC3**: demo-run.md: run 50551305314 on claude/test-count-demo, where AaaHaltTest calls halt(0) in ui-compose. Linux failed at the count step, and the run is linked from #274 and the commit message. AaaHaltTest is not in the tree.
- ✓ **AC4**: A module with a floor and no XML results gets the `no results` status, which fails.
- ✓ **AC5**: A module with results and no floor gets `no floor`, with "ran X tests but has no floor; add <path>=X". The floors were first recorded with -PtestCountFloors=/dev/null (approvals.md, lines 23–24).
- ✓ **AC6**: The `raise floor` row uses ran*10L > floor*11L and logs ::notice without failing, so 111 against 100 gives a notice and 110 doesn't.
- ✓ **AC7**: The count is tests minus skipped for each testsuite element.
- ✓ **AC8**: demo-run.md: in run 50553783806, AaaFailTest failed check. The count step still ran, the summary showed, and all three kotlin-test-results artifacts uploaded. The upload step has if: always().
- ✓ **AC9**: The summary goes to GITHUB_STEP_SUMMARY on every run, and the upload-artifact step for kotlin/**/build/test-results/**/*.xml runs with if: always().
- ✓ **AC10**: The kotlin job's matrix covers ubuntu, windows and macos with fail-fast: false. Each OS runs its own count step, under its own summary heading labelled with runner.os.

### Planned tests

- ✓ **Manual verification with temporary floors files (AC1, AC2, AC4–AC7)**: The task supports -PtestCountFloors. approvals.md shows runs with /dev/null as the floors file and a final `check verifyTestCounts`. The evaluation code implements each case as the plan describes.
- ✓ **Demo AaaHaltTest on claude/test-count-demo (never merged)**: demo-run.md: run 50551305314 failed at the count step on Linux (ui-compose ran 0, floor 1899). The branch is deleted and AaaHaltTest is absent from the tree.
- ✓ **Demo second commit with an ordinary failing assertion (AC8)**: demo-run.md: run 50553783806 with AaaFailTest (assertEquals(1, 2) in reroll-domain:kernel). check failed, the count step ran and passed, and every kotlin-test-results artifact uploaded. AaaFailTest is not in the tree.

### Previous round

- ● still open (blocking): **Branch commit carries a Co-Authored-By line, which CLAUDE.md forbids**: The newest commit, "Record the second demo run…", was also written with the trailer (COMMIT_EDITMSG, line 7). The worktree's reflog shows a `filter-branch: rewrite` in the same second, and refs/original/refs/heads/agent/kotlin-ci-… exists, which suggests the trailers were stripped. I can't read the rewritten commit messages from here to confirm it. Check with `git log origin/main..HEAD --format=%B | grep -i co-authored` before merging.
- ● still open (suggestion): **Artifact named after matrix.os rather than runner.os as planned**: ci.yml line 128 still has `name: kotlin-test-results-${{ matrix.os }}`. The names are still unique per OS, so this is harmless.
- ● still open (suggestion): **No message for the stale tasks.md / plan's 1809 expectation**: The floors file header explains the Windows-count floors. The latest commit message repeats both demo URLs but doesn't note the departures (ui-compose at 1899 rather than 1809, and the Windows-lowest floors rather than R13's "full run"). The merge commit still needs to record them.

### Blocking

- **Branch commit carries a Co-Authored-By line, which CLAUDE.md forbids**: CLAUDE.md, under Git, says to never add Co-Authored-By or other attribution lines to commits. The approvals log (docs/agentic/.../approvals.md, line 35) shows that the amended commit "Record the cut-short demo run for the test-count check (#274)" (365b39c) was written with a `Co-Authored-By: Claude Sonnet 5.5 …` trailer. The repository merges with `--no-ff`, so this commit would land in main's history for good. Fix: reword that commit, and any other branch commit with the trailer (check line 31's commit too), before merging.

### Suggestions

- **Artifact named after matrix.os rather than runner.os as planned** (`.github/workflows/ci.yml`): The plan names the artifact `kotlin-test-results-${{ runner.os }}`. The step uses `${{ matrix.os }}`, which gives names like `kotlin-test-results-ubuntu-latest`. The summary heading uses `runner.os` (`Linux`). The names are still unique per OS, so this works. It is just inconsistent with the plan and with the summary label.
- **No message for the stale tasks.md / plan's 1809 expectation** (`kotlin/test-floors.properties`): ui-compose's floor is 1899, not the 1809 from the spec and plan, because the module has grown. The content-yaml and save-json floors are the Windows counts, 2 below a Linux or macOS run, because of POSIX-only `assumeTrue` tests. The file header explains the OS difference. The merge commit should also record both deliberate departures from the plan and from R13's "match a full run", and repeat the demo run URLs, as demo-run.md says it will.

## Round 3: passed

2026-12-20 00:22:55 UTC · strong (high), opus

The change does what the spec and plan ask. `verifyTestCounts` in kotlin/build.gradle.kts counts tests minus skipped from each module's own XML results. It fails on a short count, on missing results and on a missing floor, prints a notice when a module runs more than 10% above its floor, and writes the summary before it fails. CI runs it on every OS with `if: always()` and uploads the results on every run, and both demo runs are recorded. One previous blocker, the Co-Authored-By trailer, looks fixed: the reflog shows a filter-branch rewrite after the last round. Two earlier suggestions are still open: the artifact name, and recording the departures in the merge commit.

### Acceptance criteria

- ✓ **AC1**: kotlin/build.gradle.kts verifyTestCounts: when every row is ok or `raise floor`, nothing is thrown and `### Kotlin test counts (<label>)` with Module/Ran/Floor/Status goes to GITHUB_STEP_SUMMARY. ci.yml step `Kotlin test counts` runs it.
- ✓ **AC2**: `ran < floor` gives `below floor` with "ran X tests, floor Y" and the task fails. The floor is 1899, not 1809, because the module has grown. The demo run showed ui-compose ran 0 tests, floor 1899.
- ✓ **AC3**: demo-run.md: run 50551305314 on claude/test-count-demo (AaaHaltTest calls halt(0) in ui-compose) failed at the `Kotlin test counts` step. A commit message links the run. The branch is deleted and AaaHaltTest is not in the tree.
- ✓ **AC4**: build.gradle.kts evaluation: a module with a floor and no count gets `no results`, which fails, and the module is named in the `::error` line.
- ✓ **AC5**: A module with a count and no floor gets `no floor`: "ran X tests but has no floor; add `<path>=X` to test-floors.properties".
- ✓ **AC6**: `ran * 10L > floor * 11L` gives the `raise floor` notice without failing: 111 against 100 notifies, 110 doesn't.
- ✓ **AC7**: Line 68–69: `ran += tests - skipped`, with a missing attribute counting as 0. 95 against a floor of 100 fails as below floor.
- ✓ **AC8**: In ci.yml both the count step and the upload step have `if: always()`. demo-run.md: run 50553783806 with a failing assertion failed the job, the table was shown and the artifacts uploaded.
- ✓ **AC9**: The summary goes to GITHUB_STEP_SUMMARY on the run page. `upload-artifact` with `if: always()` uploads kotlin-test-results-${{ matrix.os }}.
- ✓ **AC10**: The kotlin job is a matrix over ubuntu, windows and macOS with fail-fast: false, and each job runs its own count step with its own runner.os label. The macOS job is still continue-on-error, as before.

### Planned tests

- ✓ **Manual verification with temporary floors files (AC1, AC2, AC4–AC7)**: The task supports -PtestCountFloors (build.gradle.kts). approvals.md shows runs with /dev/null as the floors file and a final `check verifyTestCounts`. The evaluation code implements each case as the plan describes.
- ✓ **Demo AaaHaltTest on claude/test-count-demo (never merged)**: demo-run.md: run 50551305314 failed at the count step on Linux (ui-compose ran 0, floor 1899). The branch is deleted and AaaHaltTest is not in the tree.
- ✓ **Demo second commit with an ordinary failing assertion (AC8)**: demo-run.md: run 50553783806 with AaaFailTest failed `check`, the count step still ran, and the kotlin-test-results artifacts uploaded. AaaFailTest is not in the tree.

### Previous round

- ✓ fixed: **Branch commit carries a Co-Authored-By line, which CLAUDE.md forbids**: The worktree reflog shows a `filter-branch: rewrite` (HEAD 983e6a3 → 5173db8) after the round that raised this, which is the usual way to strip trailers from several commits. My tools can't read commit messages, so before merging confirm with `git log origin/claude/kotlin-rewrite..HEAD --format=%B | grep -i co-authored` that the output is empty.
- ● still open (suggestion): **Artifact named after matrix.os rather than runner.os as planned**: ci.yml still uses `name: kotlin-test-results-${{ matrix.os }}`. The names are still unique per OS, so this is only a naming mismatch.
- ● still open (suggestion): **No message for the stale tasks.md / plan's 1809 expectation**: The floors file header explains the Windows-based floors, and ui-compose is 1899. Nothing records the departures yet because the merge commit doesn't exist. The merge commit should still state both and repeat the demo run URLs.

### Suggestions

- **Artifact named after matrix.os rather than runner.os as planned** (`.github/workflows/ci.yml`): The plan names the artifact `kotlin-test-results-${{ runner.os }}`. The step uses `${{ matrix.os }}`, which gives names like `kotlin-test-results-ubuntu-latest`. The summary heading uses `runner.os` (`Linux`). The names are still unique per OS, so this works. It is just inconsistent with the plan and with the summary label.
- **No message for the stale tasks.md / plan's 1809 expectation** (`kotlin/test-floors.properties`): ui-compose's floor is 1899, not the 1809 from the spec and plan, because the module has grown. The content-yaml and save-json floors are the Windows counts, 2 below a Linux or macOS run, because of POSIX-only `assumeTrue` tests. The file header explains the OS difference. The merge commit should also record both deliberate departures from the plan and from R13's "match a full run", and repeat the demo run URLs, as demo-run.md says it will.
