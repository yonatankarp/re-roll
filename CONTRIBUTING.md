# Contributing

Thanks for helping. The game is in [`kotlin/`](kotlin), whose [`CLAUDE.md`](kotlin/CLAUDE.md) describes its modules and the rules its code keeps, and the README says how to build and run it. The TypeScript in the rest of the repository is frozen: it serves only the importer and the content tools until Kotlin replaces them, so changes go to `kotlin/`.

## Setting up

1. Install a JDK 21 for the game, and Node at the version in [`.nvmrc`](.nvmrc) with `npm ci` for the TypeScript tools and the hooks.
2. Run `git config core.hooksPath .githooks` once. The pre-commit hook runs `npm run typecheck` and `npm run lint`, and rejects staged `books/` paths.

## Before you open a pull request

- `./gradlew check` passes in `kotlin/`, and `npm run typecheck`, `npm run lint` and `npm run format:check` pass. CI runs both on Linux, Windows and macOS.
- New behavior has a test. A bug fix has a test that failed before it.

## Rules the code keeps

- **Rules live in the D&D plugin**, content in data plugins, and the modules' boundaries are checked by the build (`kotlin/CLAUDE.md`).
- **No OS-only features.** The game runs on macOS, Windows and Linux.
- **The game plays the 2024 rules** (SRD 5.2).

## Book content

Content from books you own goes in `books/`, which this repository ignores. Never commit book text, art or data here, in issues or in pull requests. The shipped adventures use only the SRD 5.2 and original writing. Balance comes from the engine and the difficulty settings, never from editing what a book prints.

## Writing an adventure

See [docs/writing-an-adventure.md](docs/writing-an-adventure.md).
