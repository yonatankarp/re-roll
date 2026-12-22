# Plan: Kotlin: keep the story and manifest fields only the UI reads

| | |
|---|---|
| Ticket | `t-mxx2pxzc-f948` |
| State | approved |
| Checks | `npm run typecheck && npm run lint && npm run format:check && npm run check-pack && npm run check-pack:fixtures && npm run check-bundle && npm test` |
| Versions | 1 |

## Plan

## Goal
Have the Kotlin content readers keep secret `truth` and `spoilerTerms`, NPC `name`, `pronouns` and `motive`, faction `name` and `goal`, clock `label`, and manifest `distribution`. Each field gets reader tests and is listed as kept in `kotlin/docs/engine-slices.md` 14.5.

**This plan is blocked and has to be redone.** This ticket's branch was cut from `main`, which has no `kotlin/` folder: no `.kt` files and no `engine-slices.md`. The Kotlin code is on `origin/claude/kotlin-dnd`. The owner chose to re-cut this ticket's branch from that branch and run planning again, so that the plan names the real Kotlin files, types and tests. What follows is the provisional shape of that plan, from the spec and the TypeScript schema (`engine/story/adventure.ts` `NpcSchema`, `ClockSchema`, `FactionSchema`, `SecretSchema`; `engine/kernel/manifest.ts` `distribution`). Don't build it until the plan is redone.

## Changes
Provisional. The real paths and names come from the re-cut branch.
1. **Kotlin story model** (the module that holds `Secret`, `Npc`, `Faction`, `Clock`):
   - `Secret` gains `truth: String` and `spoilerTerms: List<String>` (defaults to an empty list).
   - `Npc` gains `name`, `pronouns` and `motive`, all `String`.
   - `Faction` gains `name` and `goal`, both `String`.
   - `Clock` gains `label: String`.
2. **Kotlin adventure reader** (YAML to the model): reads the new fields.
   - A missing, empty or wrongly typed required value is rejected through the existing content-error type, naming the adventure, the item id and the field (R5).
   - An empty string in `spoilerTerms` is rejected the same way.
   - Strings are kept exactly, and `spoilerTerms` keeps its order (R6).
3. **Kotlin manifest model and reader:** adds `enum class Distribution { SHIPPED, PRIVATE }` and a required `distribution` field. A missing value, or one other than `shipped`/`private`, is a content error that names the plugin and the field.
4. **Reader tests** in the existing story-reader and manifest-reader test classes, using shipped adventures or test fixtures and never book content:
   - **Kept values:** `haunted-house` spoiler terms (AC1); a missing `spoilerTerms` gives an empty list (AC2); NPC fields kept (AC3); faction and clock fields kept (AC5); `shipped` and `private` both load (AC8).
   - **Rejections:** NPC field missing or empty (AC4); faction or clock field missing (AC6); secret `truth` missing or an empty spoiler term (AC7); `distribution` missing or `public` (AC9).
5. **`kotlin/docs/engine-slices.md` 14.5:** each field is listed as kept, with the seam named in spec R8. None is listed as dropped (AC12).

## Verification
Provisional, until the plan is redone on the Kotlin branch:
- AC1–AC9 come from the reader tests in Changes 4.
- AC10 comes from the Kotlin pack load test over shipped adventures, plus a local run with `books/`.
- AC11 comes from the existing Kotlin golden/replay tests, which must stay unchanged.
- AC12 is checked by reading the doc diff.

The check command below runs this branch's TypeScript CI, which can't see Kotlin. The real check (the Gradle tests on the Kotlin branch) is chosen when the plan is redone.

## Risks and open questions
- **Blocker:** this branch has no Kotlin code. Re-cut it from `origin/claude/kotlin-dnd` (the owner chose this) and run planning again before building.
- Per the owner's rules, no TypeScript changes.

### CI only

- `npm run typecheck, lint, format:check, check-pack, check-pack:fixtures, check-bundle, npm test` (ci.yml / check (ubuntu-latest); push to main, pull request, manual): different OS, Linux matrix entry; macOS entry runs here
- `npm run typecheck, lint, format:check, check-pack, check-pack:fixtures, check-bundle, npm test` (ci.yml / check (windows-latest); push to main, pull request, manual): different OS, Windows matrix entry
- `npm run test:coverage` (ci.yml / coverage; push to main, pull request, manual): different OS, pinned to ubuntu-latest
- `npm run notices -- --check, npm run ui:build, cargo clippy, cargo test` (ci.yml / tauri (ubuntu-latest, windows-latest); push to main, pull request, manual): different OS, Linux and Windows matrix entries
- `npm run ui:build, cargo clippy --locked, cargo test --locked` (ci.yml / tauri (macos-latest); push to main, pull request, manual): network, cargo fetches crates from crates.io/static.crates.io, not on the allowed list
- `npm run test:ui -- --project=chromium|webkit` (ci.yml / ui (chromium, webkit); push to main, pull request, manual): different OS, pinned to ubuntu-latest with Linux baselines
- `npm run test:soak, npm run bot:check` (ci.yml / nightly; nightly, manual): different OS, pinned to ubuntu-latest
- `npx tauri build --debug` (ci.yml / bundle (ubuntu, windows, macos); weekly, manual): network, needs crates.io and bundler downloads; weekly only

## Visual check

Skipped: The ticket changes no UI: it keeps data in the content model, and the spec leaves the screens that will show it out of scope.

## Task list

1. **Re-plan on the Kotlin branch**: Blocked: re-cut the ticket branch from origin/claude/kotlin-dnd and redo planning, then do Changes 1-5 (model fields, reader validation, manifest Distribution, reader tests, engine-slices.md 14.5). (AC1, AC2, AC3, AC4, AC5, AC6, AC7, AC8, AC9, AC10, AC11, AC12) Check: `npm run typecheck`

## Plan check: handed to you

No, this plan can't be built as is. It says itself that it is blocked and provisional. This worktree has no `kotlin/` folder, so there are no `.kt` files and no `kotlin/docs/engine-slices.md`. None of the files, types or test classes it names exist here, and its check command runs only the TypeScript suite, which can't test any of the Kotlin changes.

- ✗ **AC1**: Step 4 promises a haunted-house spoiler-terms test, but the Kotlin story model, reader and test class it would change aren't in this branch. The check command (npm test) wouldn't run a Kotlin test.
- ✗ **AC2**: The default to an empty spoilerTerms list is only provisional. There's no Kotlin reader or test here, and the check command has no Gradle step.
- ✗ **AC3**: The NPC fields are added to a provisional `Npc` type that doesn't exist in this branch. No runnable test is named.
- ✗ **AC4**: The NPC rejection test names no real file, and nothing in the check command would run it. The plan also never shows that the existing content-error channel names the adventure, item and field.
- ✗ **AC5**: The provisional `Faction` and `Clock` types aren't in this branch, and no runnable test is named.
- ✗ **AC6**: The faction and clock rejection tests are provisional and wouldn't be run by the check command.
- ✗ **AC7**: The secret truth and empty spoiler-term rejection tests are provisional and wouldn't be run by the check command.
- ✗ **AC8**: The Kotlin manifest reader and its `Distribution` enum aren't in this branch, and no runnable test is named.
- ✗ **AC9**: The rejection of a missing or `public` distribution is provisional and wouldn't be run by the check command.
- ✗ **AC10**: The plan relies on a 'Kotlin pack load test' that doesn't exist here. check-pack in the check command checks the TypeScript loader, not the Kotlin one.
- ✗ **AC11**: The plan relies on 'existing Kotlin golden/replay tests' that aren't in this branch. The check command runs only the TypeScript golden tests.
- ✗ **AC12**: `kotlin/docs/engine-slices.md` doesn't exist in this branch, so section 14.5 can't be edited. The only check offered is reading the diff.

### Problems

- The plan says it is blocked and must be redone on a branch cut from `origin/claude/kotlin-dnd`. In this worktree there is no `kotlin/` folder: no `.kt` files and no `kotlin/docs/engine-slices.md`. Every Change step (1–5) points at code and a doc that don't exist here.
- The check command (`npm run typecheck && ... && npm test`) runs only the TypeScript suite, which can't see Kotlin. No acceptance criterion would be checked by it. The real check, the Gradle tests on the Kotlin branch, is left 'to be chosen'.
- Verification for AC10 and AC11 relies on Kotlin pack-load and golden/replay tests that the plan doesn't name and that aren't in this branch.
- Step 2 relies on an 'existing content-error type' that names the adventure, item id and field (R5). The plan never shows that this type exists or carries those details.
- Re-cutting the branch from `origin/claude/kotlin-dnd` is a branch operation outside this worktree's current base. The person has to approve it, or the build stops there.
- 'CI only' reasons that don't hold: `npm run test:coverage` (ci.yml / coverage) and `npm run test:soak, npm run bot:check` (ci.yml / nightly) are pinned to ubuntu-latest, but nothing in them needs Linux, and both could run on macOS here. 'different OS' isn't a valid reason for leaving them out of the check command.
- check-pack in the check command needs `books/`, which this worktree doesn't have (CLAUDE.md says a worktree has no `books/`, and a symlinked `books/` is rejected). So the check command, and AC10's local book check, may fail or not be run as intended.
