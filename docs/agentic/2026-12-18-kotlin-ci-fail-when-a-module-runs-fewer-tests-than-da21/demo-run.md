# Demo: a cut-short run fails CI (#274, R12, AC3, AC8)

Run on the throwaway branch `claude/test-count-demo` (deleted, never merged; no `AaaHaltTest` is in the tree),
dispatched by the owner and linked from yonatankarp/re-roll#274:

https://github.com/yonatankarp/re-roll/actions/runs/50551305314

What it showed, as the owner reported it:

- Linux passed `check`, then failed the `Kotlin test counts` step with ui-compose ran 0 tests, floor 1899. The
  failure is the count check, not an ordinary test failure (AC2, AC3).
- Windows failed `check`; the `Kotlin test counts` step still ran and the `kotlin-test-results-<os>` artifact was
  still uploaded (AC8).

Not recorded here: the run's exact `::error` line was not read by the agent (it can't dispatch or read runs of
another branch); the counts above are the owner's report. The merge commit should repeat the run URL.
