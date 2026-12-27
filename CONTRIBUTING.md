# Contributing

Thanks for helping. The game is a Kotlin build at the repository root, whose [`CLAUDE.md`](CLAUDE.md) describes its modules and the rules its code keeps, and the README says how to build and run it. Changes go to the Kotlin modules, or to the data plugins in `plugins/`.

## Setting up

1. Install a JDK 21.
2. Run `git config core.hooksPath .githooks` once. The pre-commit hook rejects staged `books/` paths.

## Before you open a pull request

- `./gradlew check` passes from the repository root. CI runs it on Linux, Windows and macOS.
- New behavior has a test. A bug fix has a test that failed before it.

## Rules the code keeps

- **Rules live in the D&D plugin**, content in data plugins, and the modules' boundaries are checked by the build (`CLAUDE.md`).
- **No OS-only features.** The game runs on macOS, Windows and Linux.
- **The game plays the 2024 rules** (SRD 5.2).

## Book content

Content from books you own goes in `books/`, which this repository ignores. Never commit book text, art or data here, in issues or in pull requests. The shipped adventures use only the SRD 5.2 and original writing. Balance comes from the engine and the difficulty settings, never from editing what a book prints.

## Writing an adventure

See [docs/writing-an-adventure.md](docs/writing-an-adventure.md).
