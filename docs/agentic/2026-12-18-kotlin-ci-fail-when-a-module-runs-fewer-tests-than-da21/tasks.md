# Tasks: Kotlin CI: fail when a module runs fewer tests than expected

Progress: 0 of 3 done

| # | Item | Status | Commit | Check |
|---|---|---|---|---|
| 1 | Add verifyTestCounts task and floors | in progress | - | - |
| 2 | Wire the task and results upload into CI | pending | - | - |
| 3 | Demo a cut-short run failing CI | pending | - | - |

## Notes

### Item 1: Add verifyTestCounts task and floors

I added the `verifyTestCounts` task, but I couldn't record the floors or run the task here, so item 1's check will fail until the floors are filled in.

Decided without you:
- Merged `origin/main` instead of `origin/claude/kotlin-rewrite`, because the Kotlin branch isn't on the remote and `main` already has the build.
- Left the floors empty instead of estimating counts from `@Test` annotations.
- Left the changes staged and uncommitted because the hook fails on an unrelated missing dependency.
