# Re-roll

A single-player D&D 5.5e game, written in Kotlin Multiplatform with a Compose UI in `kotlin/`. Its rules are in `kotlin/CLAUDE.md`; follow them for any work there. The game reads the adventure and rules plugins in `plugins/adventures` and `plugins/rules` as data.

The project is Kotlin only. The TypeScript game and tools it replaced are deleted: the tag `ts-last` keeps the last tree that had them (`ts-final` the older one that still had the TS UI and Tauri app), and `docs/technical-design.md` describes that design as history. Build features and fixes in `kotlin/`. Book data in `books/` may still change.

## Running things

- CI on GitHub runs `./gradlew check` on Linux, Windows and macOS.
  - Before you call work done, merge `origin/main` into your branch and push it.
  - Then run CI on the branch with `gh workflow run ci.yml --ref <branch>`. A branch push alone doesn't start CI.
  - Merge into `main` only when that run passes. Watch it with `gh run list --branch <branch>`.
- A change is checked with `cd kotlin && ./gradlew --no-daemon --offline check`. Agents may run `./gradlew --offline …` in `kotlin/` without asking.
- The private books repo's `Book tests` workflow runs Kotlin's `checkPack` over `books/` nightly on golem, the owner's self-hosted runner (results in that run's summary). Golem's runners are for private repositories only, so never point this public repository's workflows at them.
- CI's Kotlin `checkPack` reads only the shipped plugins, so the books need it run locally: `./gradlew :reroll-app:headless:checkPack` in `kotlin/`, which reads the plugins and `books/` beside them. A change merges on `./gradlew check` and `checkPack`, and its merge commit carries the checkPack counts. Before starting anything long, check that total CPU is under 700% (`ps -A -o %cpu | awk '{s+=$1} END {print s}'`).
- `./gradlew :reroll-tools:cli:narrate --args="<adventure> [--voice=…] [--root=<folder>] [--out=<folder>]"` in `kotlin/` reads a book or shipped adventure's scenes aloud once with Kokoro-82M into its `narration/` folder, as Ogg Opus. It needs `ffmpeg` and `espeak-ng` on `PATH`: espeak-ng is an outside install on every OS, accepted because this is a dev-only tool that ships with nothing. For a book adventure, run it from the main checkout, since a worktree's `books/` is only a copy.
- `./gradlew :reroll-tools:cli:storePack --args="<root> --out <dir> [--publish <owner/repo>]"` in `kotlin/` packs a store's zips and `store.json` from its `store.yaml`, and with `--publish` uploads them to the repository's `store` release (needs `gh`).

## Book content: `books/`

- `books/` holds content imported from the owner's own books. It is its own **private** git repository, ignored by this one. Commit book content only there, never to this public repository.
- Never change what the book says. Encounters keep the book's printed monsters and counts, and levels and level-ups stay where the book puts them. Never trim or retune book content for balance; balance belongs to the engine and the difficulty settings (Kotlin's bot measures it).
- Only write ids, names and numbers there: coordinates, counts, monster ids, `onFlee` targets. Never write book prose of your own, and never copy book text into this repository, its issues or its docs.
- Never log in to or download from D&D Beyond.
- A git worktree has no `books/`. To play-test, symlink `~/Projects/re-roll/books` into it, and only one session at a time may write to the same files there.
- The manifest field `distribution: private` means not redistributable; it has nothing to do with a folder.
- The game plays 2024 (5.5e) rules. A 2014 entry that has a 2024 version is reference text linked to that version, so don't encode it again or bend a 2024 schema to fit it. 2014 books include Basic Rules 2014, Xanathar's and Sword Coast Guide. Only 2014 entries with no 2024 version play.

## Git

- Commit or push only when asked. Never add Co-Authored-By or other attribution lines to commits or PRs.
- Merge session branches straight into `main` with `--no-ff`, naming them `refs/heads/claude/...`. There is no integration branch; never recreate `feat/foundations`.
- Run `git config core.hooksPath .githooks` once per clone. The pre-commit hook rejects staged `books/` paths.

## Sessions

Every side session is archived when its work is done, and leaves no worktree or branch behind, locally or on the remote.

- **A session that leaves nothing to merge** (a check, a review, a no-change result) archives itself as its last step.
- **A session that leaves a branch merges it into `main` itself**, then cleans up and archives itself:
  1. Merge `origin/main` into the branch, push it, and run CI on it (`gh workflow run ci.yml --ref <branch>`) until it passes. Run Kotlin's `checkPack` locally (`./gradlew :reroll-app:headless:checkPack` in `kotlin/`), besides `./gradlew check`. Put the counts in the merge commit.
  2. In its worktree: `git fetch origin && git checkout --detach origin/main && git merge --no-ff refs/heads/claude/<branch>`, then `git push origin HEAD:main`. If the push is rejected, another session got there first: fetch, redo the merge, and push again. CI on `main` checks the result.
  3. Fast-forward the main checkout (`git -C ~/Projects/re-roll pull --ff-only`), and watch the CI run on `main` until it passes. Fix anything it breaks.
  4. Delete the branch (`git branch -D`, plus `git push origin --delete` if it was pushed), and archive itself, which also removes its worktree.

## Platforms

The game must not depend on any one OS. Don't use macOS-only (or Windows-only) features such as system voices or native-only APIs unless there is an equivalent everywhere. Prefer bundled, cross-platform libraries. The Compose desktop game ships for macOS, Windows and Linux.

## UI direction

- The game should feel like playing D&D, not a rules tool. Show only what the moment needs, put the rest in drawers or tabs, use transitions, and let the player act on the map by click or drag. The option list stays for keyboard players.
- The look is a Player's Handbook page: parchment, Solbera CC BY-SA fonts in `kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/fonts/`, and a leather top bar. Keep it.

## Kotlin test fixtures

- A test `plugin.yaml` that goes through the Store install check (packing, installing) must declare `sdk` and `system` like a shipped plugin, or the check refuses it. Copy those values from a shipped `plugin.yaml` of the same kind.

## Kotlin worktrees

- Until Kotlin reaches `main`, a worktree based on `main` has no `kotlin/` and `./gradlew` fails with "does not contain a Gradle build". Before any Kotlin edit or check, confirm `kotlin/settings.gradle.kts` exists; if not, rebase onto `origin/claude/kotlin-rewrite` first.

## Keyboard shortcut names in the UI

- Name a shortcut beside its control only through `KeyNames`/`LocalKeyNames` (`KeyHint`, `FrameShortcut`). Never hardcode key text such as "Esc" or "⌘S" in a composable: phones and tablets (null `LocalKeyNames`) must name no key. Test that nothing is named when `LocalKeyNames` is null.
