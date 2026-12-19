# Approvals: Kotlin CI: fail when a module runs fewer tests than expected

What the agent asked to do that needed a human, and the answer.

| Time | Tool | Request | Answer |
|---|---|---|---|
| 2026-12-18 20:20:59 UTC | AskUserQuestion | `Issue #274 offers two ways to catch a Kotlin test run that stops early: a per-module floor kept in the repo that fails CI, or always uploading the test-result summary. Which should the spec require? / How should the per-module floors be raised as tests are added? / The 'done when' asks for a planted` | answered ({"Issue #274 offers two ways to catch a Kotlin test run that stops early: a per-module floor kept in the repo that fails CI, or always uploading the test-result summary. Which should the spec require?":"Floor + always upload (Recommended)","How should the per-module floors be raised as tests are add) |
| 2026-12-18 20:48:44 UTC | Glob | `Glob: *` | approved |
| 2026-12-18 20:49:05 UTC | Glob | `Glob: */settings.gradle.kts` | approved |
| 2026-12-18 20:49:05 UTC | Glob | `Glob: */*/settings.gradle.kts` | approved |
| 2026-12-19 08:40:15 UTC | Glob | `Glob: .claude/worktrees/*/settings.gradle.kts` | expired |
| 2026-12-19 08:40:16 UTC | Glob | `Glob: .claude/worktrees/*/kotlin/settings.gradle.kts` | expired |
| 2026-12-19 08:41:00 UTC | AskUserQuestion | `This worktree is on main and has no Kotlin build and no `kotlin` CI job. Those are on claude/kotlin-rewrite, which I can't read from here. Where should the build put the count check? / What language should the checker script be written in? It has to run on the Linux, Windows and macOS runners. Your ` | answered ({"This worktree is on main and has no Kotlin build and no `kotlin` CI job. Those are on claude/kotlin-rewrite, which I can't read from here. Where should the build put the count check?":"Merge kotlin-rewrite in first (Recommended)","What language should the checker script be written in? It has to ru) |
| 2026-12-19 08:44:31 UTC | Grep | `Grep: kotlin-rewrite` | approved |
