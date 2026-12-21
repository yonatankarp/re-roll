# Plan: Kotlin CI: fail when a module runs fewer tests than expected

| | |
|---|---|
| Ticket | `t-mxtfng2q-da21` |
| State | approved |
| Checks | `cd "$(dirname "$(git ls-files '*settings.gradle.kts' \| grep -v 'build-logic/' \| head -1)")" && ./gradlew --no-daemon check verifyTestCounts` |
| Versions | 2 |

## Plan

## Goal
Add one Gradle task, `verifyTestCounts`, to the root Kotlin build. It runs after `check` in CI's `kotlin` job. It fails when a module ran fewer tests than its recorded floor, when a module with a floor has no results, or when a module with results has no floor. It prints a notice when a floor is more than 10% stale. On every run it publishes the per-module counts, and the raw results are uploaded on every run too. No new module.

## Changes
**0. Bring in the Kotlin build.** This worktree is on `main`, which has no Kotlin.
- First run `git fetch origin && git merge origin/claude/kotlin-rewrite`. The branch merges back into `claude/kotlin-rewrite`.
- `<kroot>` below means the directory holding the Kotlin root `settings.gradle.kts`. It's the tracked one that isn't under `build-logic/`.
- Don't touch TypeScript. Change only `<kroot>/build.gradle.kts`, `<kroot>/test-floors.properties` and `.github/workflows/ci.yml`.

**1. `<kroot>/build.gradle.kts`: register `verifyTestCounts`.** Write it so it works with the configuration cache: capture plain values at configuration time and never touch `project` inside `doLast`.
- `group = "verification"`. Description: "Fails when a module ran fewer tests than its floor in test-floors.properties (#274)."
- Settings captured at configuration time:
  - `floorsFile`: `providers.gradleProperty("testCountFloors")`, resolved with `file(it)`, falling back to `layout.projectDirectory.file("test-floors.properties").asFile`. The property is there so the task can be checked against a temporary floors file.
  - `label`: `providers.gradleProperty("testCountLabel").orElse(System.getProperty("os.name"))`.
  - `summaryPath`: `providers.environmentVariable("GITHUB_STEP_SUMMARY")`, which may be absent.
  - `resultDirs: Map<String, File>`: `allprojects.associate { it.path to it.layout.buildDirectory.dir("test-results").get().asFile }`. Keys are Gradle paths such as `:ui-compose`, so names come out the same on Windows.
- `mustRunAfter(allprojects.map { p -> p.tasks.withType<Test>() })`, so that `./gradlew check verifyTestCounts` runs in the right order. Add no `dependsOn`: the task only reads results (R11).
- `doLast` steps:
  1. **Read the floors.** Each line is `:path=floor`. Trim it, and skip blank lines and lines starting with `#`. If a line has no `=`, a floor that isn't an integer, a floor below 1 or a module listed twice, throw `GradleException("<file>:<line>: <reason>")`.
  2. **Count.** A module has a count when its `test-results` dir exists and holds at least one `*.xml` file at any depth (`walkTopDown`), which covers every test source set. Parse each file with `DocumentBuilderFactory`. For every `testsuite` element (`getElementsByTagName`), add `tests` minus `skipped`, with a missing attribute counting as 0. Skipped and disabled tests don't count (R2). An unparsable file throws `GradleException("unreadable test result: <path>")`. A module with no XML has no count.
  3. **Evaluate.** Go through the union of modules that have a floor or a count, sorted by path:
     - floor and no count: `no results`, which fails.
     - count and no floor: `no floor`, which fails, with the message "ran X tests but has no floor; add `<path>=X` to test-floors.properties".
     - `ran < floor`: `below floor`, which fails, with the message "ran X tests, floor Y".
     - `ran * 10L > floor * 11L`: `raise floor`, which doesn't fail, with the message "ran X tests, more than 10% above floor Y; raise the floor". So 111 against 100 notifies and 110 doesn't.
     - otherwise: `ok`.
  4. **Output.** For each failing row, `logger.lifecycle("::error title=Test count::<path> <message>")`. For each `raise floor` row, the same line with `::notice`.
  5. **Summary.** Build Markdown: `### Kotlin test counts (<label>)`, then `| Module | Ran | Floor | Status |`, with `—` for a missing value. Append it to `summaryPath` when that is set, otherwise log it. This happens before any failure is thrown.
  6. **Fail.** If any row fails, throw `GradleException("Kotlin test counts: N module(s) failed; see above")`.

**2. `<kroot>/test-floors.properties`** (new):
- Header comment: these are the minimum tests each module must run. CI's `verifyTestCounts` fails below them. Raise a floor by hand in the change that adds tests, and CI prints a notice once a module runs more than 10% above its floor.
- To get the first values, run `./gradlew check` on a healthy tree, then `./gradlew verifyTestCounts -PtestCountFloors=<empty temp file>`. Every module is reported as `no floor` with its count. Record each count exactly (R13); ui-compose should be about 1809.

**3. `.github/workflows/ci.yml`, `kotlin` job, after the step that runs `check`:**
- Step `Kotlin test counts`:
  - `if: always()`, `shell: bash`, `working-directory: <kroot>`
  - run `./gradlew verifyTestCounts -PtestCountLabel="${{ runner.os }}"`
  - Each OS's job runs it on its own (AC10).
- Step `actions/upload-artifact` with the pinned SHA the other upload steps use:
  - `if: always()`
  - `name: kotlin-test-results-${{ runner.os }}`
  - `path: <kroot>/**/build/test-results/**`
  - `if-no-files-found: warn`
  - If the job already uploads test results only on failure, replace that upload with this one.
- A comment above the steps: "A run cut short can still report success (#274)".

**4. Demo, never merged:**
- Branch `claude/test-count-demo` off the finished branch.
- Add `<kroot>/ui-compose/src/<its test source set>/kotlin/.../AaaHaltTest.kt`: one test that calls `Runtime.getRuntime().halt(0)`.
- Push the branch and run `gh workflow run ci.yml --ref claude/test-count-demo`.
- Confirm that the `Kotlin test counts` step fails with `::error … :ui-compose ran N tests, floor 1809`.
- Add a second temporary commit with an ordinary failing assertion in another module. Confirm the job fails, the table still shows and the artifact uploads (AC8).
- Link the first run in a comment on #274 and in the merge commit. Delete the branch locally and on the remote.

## Verification
Run these locally from `<kroot>` after `./gradlew check`. `T` is a temporary floors file made by copying `test-floors.properties` and editing it:
- **AC1:** `./gradlew verifyTestCounts` exits 0 and logs the table. On CI, the table shows on each OS's run page.
- **AC2:** in `T`, set `:ui-compose` to its real count + 1. `-PtestCountFloors=T` fails with `::error … :ui-compose ran X tests, floor X+1`. The demo run shows it again with 1809.
- **AC3:** the demo run fails at `Kotlin test counts`. It's linked from #274 and the merge commit, and `git ls-files | grep AaaHaltTest` is empty on the target branch.
- **AC4:** add `:no-such-module=5` to `T`. The task fails with `:no-such-module no results`.
- **AC5:** remove one module's line from `T`. The task fails with "has no floor; add …". Put the line back and it passes.
- **AC6:** set a module's floor so its count is just above 110% of it. The task logs `::notice` and passes. With the count at exactly 110% of the floor, no notice appears.
- **AC7:** this is the `tests - skipped` rule. Check it on a module that has a `@Disabled` test, or by reading the code: its count must equal executed tests only. Then set its floor to `tests` including the skipped ones, and the task fails.
- **AC8:** the demo's second commit shows the job failing, with the table and the artifact both present.
- **AC9:** a green branch run has the table on the run page and a `kotlin-test-results-<os>` artifact.
- **AC10:** each OS job has its own summary heading and its own result.

## Risks and open questions
- I couldn't read `claude/kotlin-rewrite` from here. The builder has to look up `<kroot>`, the test source set name and the `kotlin` job's OS matrix. If that job runs on only one OS, AC10 holds only per job. Say so in the merge commit.
- With no unit tests, the evaluation logic is checked by the manual runs with temporary floors files and the CI demo, not by automated tests. That's the reviewer's "just a task" choice.
- In the demo, `halt(0)` may also make Gradle fail `check`. The proof is that the `Kotlin test counts` step itself fails and names ui-compose.
- If compilation fails, no results exist. The task then reports every module as `no results`, which is correct.
- The `checkCommand` needs Gradle and its dependencies. With no network and an empty HOME, the sandbox may not be able to run it, and proof then depends on the CI `kotlin` job.

## Task list

1. **Add verifyTestCounts task and floors**: Changes 0, 1 and 2: merge origin/claude/kotlin-rewrite, register verifyTestCounts in the root build.gradle.kts, and record test-floors.properties from a full healthy run. (AC1, AC2, AC4, AC5, AC6, AC7) Check: `cd "$(dirname "$(git ls-files '*settings.gradle.kts' | grep -v 'build-logic/' | head -1)")" && ./gradlew --no-daemon check verifyTestCounts`
2. **Wire the task and results upload into CI**: Change 3: always-run Kotlin test counts step and always-run kotlin-test-results-<os> upload in the kotlin job. (AC1, AC8, AC9, AC10) Check: `grep -q 'verifyTestCounts' .github/workflows/ci.yml && grep -q 'kotlin-test-results-' .github/workflows/ci.yml`
3. **Demo a cut-short run failing CI**: Change 4: on throwaway branch claude/test-count-demo, plant AaaHaltTest in ui-compose (and a temporary failing assertion), dispatch CI, confirm the count step fails naming ui-compose, link the run in #274 and the merge commit, delete the branch. (AC2, AC3, AC8) Check: `! git ls-files | grep -q AaaHaltTest`

## Plan check: handed to you

The checker's design and unit tests cover the counting rules well, and every AC is listed by a task. I wouldn't build it as is, for four reasons. The CI step passes POSIX `$PWD` paths to the JVM, which breaks on a Windows runner. The floors come from a single local run, the same kind of run that cut short in #257, and one value is used for every OS. Gradle may fail the `check` step itself in the demo, so it may not show the count check catching the short run. And the planted test is not sure to make the run short at all.

- ✓ **AC1**: Tasks 1 and 2. Unit tests `passes when every module meets its floor` and `returns 0 and writes the summary when all pass`, plus checking the green CI run's per-module table.
- ✓ **AC2**: Task 1. `fails a module that ran fewer than its floor` checks Short(ui-compose,138,1809), `failed`, and an annotation naming ui-compose, 138 and 1809.
- ✓ **AC3**: Task 3, Change 7. The throwaway branch claude/test-count-demo gets AaaHaltTest, CI is dispatched, the run is linked in #274 and the merge commit, and the check `! git ls-files | grep -q AaaHaltTest` shows the test is gone. See the problems: the demo may fail at the check step rather than the count step, or may not run short at all.
- ✓ **AC4**: Task 1. `fails a floored module with no results` (Missing finding, message "no test results found").
- ✓ **AC5**: Task 1. `fails a module with results but no floor`, then `passes once the floor is added`.
- ✓ **AC6**: Task 1. `notices a floor more than 10 percent stale`: 111 against 100 gives Stale and does not fail; 110 gives nothing. This follows from the rule `ran*10 > floor*11`.
- ✓ **AC7**: Task 1. `does not count skipped tests` (tests=100, skipped=5 gives 95) and `skipped tests leave a module below its floor`.
- ✓ **AC8**: Tasks 1 and 3. MainTest `writes the summary and returns 1 when a module is short`, the `if: always()` count and upload steps, and a temporary failing-assertion commit on the demo branch to show the table and artifact still appear when the job fails.
- ✓ **AC9**: Task 2. The count step appends to GITHUB_STEP_SUMMARY and an always-run upload-artifact step is added, checked on the branch's green CI run.
- ✓ **AC10**: Task 2. The count step runs inside each matrix job with an OS label, and the CI check is that each OS has its own table and its own pass or fail. A real one-OS-short scenario is never exercised, and the plan says so if there is no OS matrix.

### Problems

- Windows paths will break the CI step. Change 6 runs `./gradlew :test-count-check:run --args="--root $PWD --floors $PWD/test-floors.properties ..."` under `shell: bash`. On a Windows runner, Git Bash's `$PWD` is a POSIX path like `/d/a/re-roll/re-roll/...`. MSYS does not convert it here, because it sits inside the `--args=` value. Java then reads it as `D:\d\a\...`, so the floors file can't be found (exit 2) or every module comes back Missing, and the Windows job fails. Use `$(pwd -W)` or `cygpath -w`, or have the checker resolve root and floors relative to the project directory.
- The floors come from a local run. Change 4 records them from one local `./gradlew check`, which is exactly the kind of run that stopped at 138 of 1,809 in #257, and only checks that ui-compose is "about 1,809". R13 needs counts from a full, healthy run. Take the floors from the CI run on each OS, or at least cross-check them against it.
- One floor per module is used for every OS. Each OS is checked on its own (R9), but if any test is OS-gated or skipped on some platform, that OS falls below the floor and fails on a healthy run. The plan neither checks that counts match across OSes nor allows per-OS floors.
- The demo may not show the count check catching the run (AC3/R12). The plan expects that `halt(0)` may make Gradle fail the `check` step and calls that fine. R12 requires the run to fail because of the count check, in the situation where Gradle would otherwise report success. If the check step fails first, the demo shows nothing beyond today's behaviour. The demo should make sure the check step itself passes, for example with `continue-on-error` on the check step in the throwaway branch only, or confirm that it did.
- The planted test may not cut the run short. Naming it `AaaHaltTest` does not make JUnit or Gradle run it first: class order follows the filesystem, and forks can run in parallel. If it runs late, every other test has already finished and ui-compose still reports 1809, which meets its floor, so the demo passes. The plan needs a way to make the halt happen early, or to fall back if the step doesn't fail.
- The check commands may not find the Gradle root or run in order. Tasks 1 and 2 locate it with `git ls-files '*settings.gradle.kts' | grep -v '/build-logic/' | head -1`. A top-level `build-logic/settings.gradle.kts` has no leading slash, so it isn't excluded, and it sorts before a root `settings.gradle.kts`, so the command would cd into build-logic. Task 2 also runs `check` and `:test-count-check:run` in one Gradle invocation. Nothing declares that `run` depends on the other modules' test tasks, so under `--parallel` it can read results before they are written.
- The summary can be missing on a failed run. Running the checker through Gradle means a build-script or configuration failure, or a compile failure in the checker itself, leaves no summary. R8/R10 say a summary is published on every run, pass or fail. The plan accepts the gap instead of closing it, for example by building the checker before `check` or adding a fallback summary line.

## Earlier versions

### Version 1: changes requested, 2026-12-19 08:44:24 UTC

Feedback: i think that it can simply be a task no need for yet another module

<details><summary>Plan text</summary>

## Goal
After `check`, CI's `kotlin` job counts the tests each Kotlin module ran. It fails when a module ran fewer than the floor recorded for it, when a floored module has no results, or when a module has no floor. It prints a notice when a floor is more than 10% stale. Every run, pass or fail, publishes the per-module counts and uploads the raw results. The checker is a small Kotlin Gradle subproject with unit tests.

## Changes
**0. Bring in the Kotlin build.** This worktree is on `main`, which has no Kotlin. Run `git fetch origin && git merge origin/claude/kotlin-rewrite` first, and work on top of that. The branch merges back into `claude/kotlin-rewrite`, not `main`. Below, `<kroot>` means the directory that holds the Kotlin `settings.gradle.kts`, which is the only tracked `settings.gradle.kts`. Find the `kotlin` job in `.github/workflows/ci.yml` and the version catalog there. Nothing outside the Kotlin tree and `ci.yml` changes. No TypeScript is touched.

**1. `<kroot>/settings.gradle.kts`**: add `include(":test-count-check")`.

**2. `<kroot>/test-count-check/build.gradle.kts`**:
- Apply plain Kotlin JVM, the way the other non-UI modules do (reuse their convention plugin if there is one), plus `application`.
- `mainClass = "com.yonatankarp.reroll.tools.testcount.MainKt"`.
- Tests use the same test framework and dependencies as the other modules, taken from the version catalog.
- No other dependencies. Parse XML with the JDK's `javax.xml.parsers.DocumentBuilderFactory`.

**3. `src/main/kotlin/com/yonatankarp/reroll/tools/testcount/`**
- **`TestResults.kt`**: `fun readModuleCounts(root: Path): Map<String, Int>`.
  - Walk `root` and skip directories named `.gradle`, `.git`, `node_modules` and `.kotlin`.
  - For every directory `X/build/test-results`, the module name is `root.relativize(X)` joined with `/`, even on Windows. A root-level module would be `"."`.
  - Its count is the sum over every `*.xml` file under that directory, at any depth, so all test source sets are included. For each `testsuite` element in the file, whether it is the root element or under `testsuites`, add `tests - skipped`. A missing attribute counts as 0.
  - A `test-results` directory with no XML gives a count of 0.
  - An XML file that won't parse throws `IllegalStateException("unreadable test result: <path>")`.
- **`Floors.kt`**: `fun readFloors(file: Path): Map<String, Int>`.
  - Each line is `module=floor`. Trim whitespace. Skip blank lines and lines starting with `#`.
  - A malformed line, a non-integer, a floor below 1 or a duplicate module throws `IllegalArgumentException("<file>:<line>: <reason>")`.
- **`TestCountCheck.kt`**:
  - `sealed interface Finding { val module: String }` with these cases:
    - `Short(module, ran, floor)`: "ran X tests, floor Y".
    - `Missing(module, floor)`: "no test results found, floor Y".
    - `Unfloored(module, ran)`: "ran X tests but has no floor; add `module=X` to test-floors.properties".
    - `Stale(module, ran, floor)`: "ran X tests, more than 10% above floor Y; raise the floor".
  - `val Finding.failing: Boolean` is true for everything except `Stale`.
  - `data class Row(module, ran: Int?, floor: Int?)`.
  - `data class Report(rows: List<Row>, findings: List<Finding>)`, with `failed = findings.any { it.failing }`.
  - `fun evaluate(counts: Map<String, Int>, floors: Map<String, Int>): Report`. Rows are the union of modules, sorted by name. For each module:
    - floor set, no count: `Missing`.
    - count set, no floor: `Unfloored`.
    - `ran < floor`: `Short`.
    - `ran * 10L > floor * 11L`: `Stale`. So 111 against 100 gives a notice and 110 does not.
- **`Render.kt`**:
  - `fun annotations(report): List<String>` returns `::error title=Test count::<module> <message>` for failing findings and `::notice title=Test count::…` for `Stale`.
  - `fun summaryMarkdown(report, label: String): String` returns the heading `### Kotlin test counts (<label>)`, then a table `| Module | Ran | Floor | Status |`. Status is `ok`, `below floor`, `no results`, `no floor` or `raise floor`. A missing value shows as `—`.
- **`Main.kt`**: `fun main(args: Array<String>)`.
  - Arguments: `--root <dir> --floors <file> [--label <text>]`.
  - It prints the annotations to stdout. If the `GITHUB_STEP_SUMMARY` environment variable is set, it appends `summaryMarkdown` to that file; if not, it prints the summary to stdout.
  - Exit codes: `exitProcess(1)` when `report.failed`, `2` on bad arguments or an exception (message to stderr), `0` otherwise.
  - The logic lives in `fun run(args, env: Map<String,String>, out: Appendable): Int`, which `main` calls, so it can be tested.

**4. `<kroot>/test-floors.properties`**:
- A header comment says the file holds the minimum tests each module must run, that CI fails below these numbers, and that you raise a floor in the same change that adds tests.
- Add one line per module that has tests, including `test-count-check` itself.
- To get the values, run `./gradlew check` on the branch with no planted test, then run `./gradlew :test-count-check:run --args="--root $PWD --floors $PWD/test-floors.properties"` with an empty floors file. Every module comes back as `Unfloored` with its count. Record each count exactly (R13). ui-compose should be about 1,809.

**5. `src/test/kotlin/.../testcount/`**: tests named by case.
- **`TestCountCheckTest`**:
  - `passes when every module meets its floor`: `{a=5,b=7}` against `{a=5,b=6}` gives no failing findings and two rows (AC1).
  - `fails a module that ran fewer than its floor`: `{ui-compose=138}` against `{ui-compose=1809}` gives `Short(ui-compose,138,1809)`, `failed`, and an annotation containing `ui-compose`, `138` and `1809` (AC2).
  - `fails a floored module with no results` (AC4).
  - `fails a module with results but no floor`, then `passes once the floor is added` (AC5).
  - `notices a floor more than 10 percent stale`: 111 against 100 gives `Stale` and does not fail. 110 against 100 gives no findings (AC6).
  - `skipped tests leave a module below its floor`: 95 against 100 gives `Short` (AC7).
- **`TestResultsTest`** writes JUnit XML into `@TempDir`.
  - `does not count skipped tests`: one suite with `tests=100 skipped=5` gives 95 (AC7).
  - `sums every suite and source set`: two files under `test/` and `desktopTest/`.
  - `reads suites nested in testsuites`.
  - `names nested modules with forward slashes`: `a/b/build/test-results/...` gives `a/b`.
  - `counts a results directory with no xml as zero`.
  - `skips gradle and node_modules directories`.
  - `rejects an unreadable result file`.
- **`FloorsTest`**: `reads floors and ignores comments and blanks`, `rejects a malformed line`, `rejects a floor below one`, `rejects a duplicate module`.
- **`MainTest`**:
  - `writes the summary and returns 1 when a module is short`: temp root plus a summary file passed in through `env` (AC8, AC9).
  - `returns 0 and writes the summary when all pass` (AC1, AC9).
  - `returns 2 on missing arguments`.

**6. `.github/workflows/ci.yml`, `kotlin` job, after the step that runs `check`**:
- Step `Kotlin test counts`: `if: always()`, `shell: bash`, `working-directory: <kroot>`, run `./gradlew :test-count-check:run --args="--root $PWD --floors $PWD/test-floors.properties --label ${{ matrix.os || runner.os }}"`. Because each OS's job runs its own step, AC10 holds without extra work.
- Step `actions/upload-artifact` with the same pinned SHA as the other upload steps:
  - `if: always()`
  - `name: kotlin-test-results-${{ matrix.os || runner.os }}`
  - `path: <kroot>/**/build/test-results/**`
  - `if-no-files-found: warn`
- If the job already has an upload of test results that runs only on failure, replace it with this one.
- The comment above the steps explains why: a run cut short can still report success (#274).

**7. Demo (not merged).**
- Make a branch `claude/test-count-demo` from the finished branch.
- Add `<kroot>/ui-compose/src/test/.../AaaHaltTest.kt` with one test that calls `Runtime.getRuntime().halt(0)`. Put it in whatever test source set ui-compose's tests run from.
- Push the branch, run `gh workflow run ci.yml --ref claude/test-count-demo`, and confirm the `Kotlin test counts` step fails with `::error … ui-compose ran N tests, floor 1809`.
- Link the run in a comment on #274 and in the merge commit, then delete the branch locally and on the remote.

## Verification
- `./gradlew :test-count-check:test` runs the unit tests:
  - AC1: `passes when every module meets its floor`, `returns 0 and writes the summary…`
  - AC2: `fails a module that ran fewer than its floor`
  - AC4: `fails a floored module with no results`
  - AC5: `fails a module with results but no floor` / `passes once the floor is added`
  - AC6: `notices a floor more than 10 percent stale`
  - AC7: `does not count skipped tests`, `skipped tests leave a module below its floor`
  - AC8: `writes the summary and returns 1…`
- Running `./gradlew check` and then the `:test-count-check:run` command locally on a healthy tree exits 0 and prints the table.
- On CI for the branch, check these:
  - The `kotlin` job passes, its run page shows the per-module table on each OS, and the `kotlin-test-results-*` artifact is present on a green run (AC1, AC9).
  - Each OS has its own table and its own pass or fail (AC10).
  - AC8: on the demo branch, also add a plain failing assertion in a temporary second commit. Confirm the job fails, the table still shows, and the artifact is uploaded. Remove that commit.
  - AC3: the demo run from Change 7 fails at the `Kotlin test counts` step. The link appears in #274 and in the merge commit, and `AaaHaltTest` does not exist on the target branch.

## Risks and open questions
- I couldn't read `claude/kotlin-rewrite` from here, so Change 0 turns `<kroot>`, the convention plugin, the test framework and the `kotlin` job's matrix into lookups the builder must do. If the `kotlin` job has no OS matrix, AC10 can't be shown beyond the per-job label. Say so in the merge commit.
- In the demo, `halt(0)` may also make Gradle fail the `check` step, because Gradle notices the test executor died. That's fine: the proof is that the `Kotlin test counts` step itself fails and names ui-compose. The step runs `if: always()`, so it reports either way.
- If compilation fails, the checker can't run either, and the job still fails, as it should. The summary is then missing for that run.
- The `checkCommand` needs Gradle and its dependencies. The sandbox has an empty HOME and no network, so it can't download them and may not be able to run it. Proof then depends on the CI `kotlin` job.

</details>

