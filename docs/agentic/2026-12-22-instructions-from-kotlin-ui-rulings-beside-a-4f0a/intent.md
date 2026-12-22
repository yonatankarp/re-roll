# Intent: Instructions from: Kotlin UI: rulings beside a section, chapter title pages, sho

| | |
|---|---|
| Ticket | `t-mxy6eukr-4f0a` |
| Created | 2026-12-22 04:00:49 UTC |
| Branch | `agent/instructions-from-kotlin-ui-rulings-beside-a-4f0a` |
| Models | spec: strong (high), opus, plan: strong (high), opus, plancheck: strong (high), opus, build: balanced (medium), sonnet, review: strong (high), opus, security: strong (high), opus, retro: balanced (medium), sonnet |

### 1. CLAUDE.md (append)

A worktree based on main had no kotlin/, so the checks failed repeatedly and the branch had to be asked about.

Add:

```
## Kotlin worktrees

- Until Kotlin reaches `main`, a worktree based on `main` has no `kotlin/` and `./gradlew` fails with "does not contain a Gradle build". Before any Kotlin edit or check, confirm `kotlin/settings.gradle.kts` exists; if not, rebase onto `origin/claude/kotlin-rewrite` first.
```

Evidence:

- question: This ticket's worktree is based on main, which has no kotlin/ folder. The Kotlin UI lives on other branches... Which branch should this work build on?
- check (fix round 3): Directory '.../worktrees/t-mxx2pl66-a34c/kotlin' does not contain a Gradle build.

### 2. CLAUDE.md (append)

Hardcoded Esc constants bypassed the platform gating and drew a blocking review finding.

Add:

```
## Keyboard shortcut names in the UI

- Name a shortcut beside its control only through `KeyNames`/`LocalKeyNames` (`KeyHint`, `FrameShortcut`). Never hardcode key text such as "Esc" or "⌘S" in a composable: phones and tablets (null `LocalKeyNames`) must name no key. Test that nothing is named when `LocalKeyNames` is null.
```

Evidence:

- review round 1 finding 3: FirstSight and Letter keep their own `ESC = "Esc"` constants, and neither goes through KeyNames/LocalKeyNames. R19 and AC16 say a phone names no key, Esc included.
- review round 1 finding 19: Null KeyNames is tested for one button. The FirstSight and Letter Esc constants bypass LocalKeyNames

From ticket `t-mxx2pl66-a34c`: Kotlin UI: rulings beside a section, chapter title pages, shortcuts named beside controls
