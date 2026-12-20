# Demos: a cut-short run fails CI, and a failed check still reports (#274, R12, AC3, AC8)

Both ran on throwaway branches (deleted, never merged; no `AaaHaltTest` or `AaaFailTest` is in the tree), dispatched
by the owner and linked from yonatankarp/re-roll#274. The counts below are the owner's report.

## Cut short (R12, AC3): JVM halted early

https://github.com/yonatankarp/re-roll/actions/runs/50551305314 (branch `claude/test-count-demo`, `AaaHaltTest`
calls `Runtime.getRuntime().halt(0)` in ui-compose)

- Linux passed `check`, then failed the `Kotlin test counts` step with ui-compose ran 0 tests, floor 1899. The
  failure is the count check, not an ordinary test failure (AC2, AC3).
- Windows failed `check`; the count step still ran and the artifact still uploaded.

## Ordinary failure (AC8): a failing test still reports

https://github.com/yonatankarp/re-roll/actions/runs/50553783806 (`AaaFailTest`, `assertEquals(1, 2)` in
reroll-domain:kernel, the only change)

- `check` failed on every OS on that test alone.
- `Kotlin test counts` still ran on every OS and passed.
- All three `kotlin-test-results-<os>` artifacts were uploaded.

The agent can't read runs of another branch, so it did not read these logs itself.
