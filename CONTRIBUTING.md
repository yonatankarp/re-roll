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

## Building a release

`./gradlew :reroll-app:desktop:createDistributable` makes the game's folder, with its Java runtime, on that OS: nothing is installed, you unpack it and start it. A `kotlin-v<version>` tag builds an archive for macOS, Windows and Linux on GitHub, tests that each starts, and drafts a release with them. [docs/release.md](docs/release.md) says what a build holds and how a release is made.

## Books in a checkout

Run from a checkout, the game reads a `books/` folder at the root of the checkout in place of the content folder, laid out the same way. It is git-ignored here. Keep it as its own private git repository if you want history, and never commit it to this one. Plugins there carry `distribution: private`, which means they aren't redistributable.

**Install from a zip** takes a zip that holds one plugin, or a whole book laid out like the content folder. It replaces older copies of what it installs, and refuses a zip that holds anything but game data.

## Tools

The tools run from the repository root with Gradle:

- `./gradlew :reroll-app:headless:checkPack` checks every plugin's content, `books/` included when it is there.
- The importer turns your saved book pages into plugins under `books/`: `./gradlew -q :reroll-tools:importer-dnd:import --args="<command> …"`, with `library`, `parse`, `extract`, `split`, `draft`, `approve`, `glossary`, `eval`, `world` and `webp`. Section 11 of [docs/technical-design.md](docs/technical-design.md) and [docs/importer-slices.md](docs/importer-slices.md) explain them.
- `./gradlew :reroll-tools:cli:narrate --args="<adventure>"` reads an adventure's scenes aloud once with Kokoro-82M, with `ffmpeg` and `espeak-ng` on your `PATH`, and keeps the clips beside it in `narration/`, where the game plays them.

## Making a store

A store is a GitHub repo laid out like `books/`, with a `store.yaml` that names each package and the folders it installs:

```yaml
packages:
  - id: phb
    title: Player's Handbook
    parts: [rules/phb, assets/phb, library/phb, library/glossary.json]
```

`./gradlew :reroll-tools:cli:storePack --args="<folder> --out <dir>"` from the repository root checks each package and writes one zip per package and a `store.json` index to `<dir>`. Adding `--publish owner/repo` to the arguments uploads them to that repo's `store` release with the `gh` CLI. It refuses to publish plugins marked `distribution: private` to a public repo. The game's Store, from the main menu, adds a store by its repo and installs its packages.

## History

The game was first written in TypeScript, now removed: the tag `ts-last` keeps the last tree that had it, and [docs/technical-design.md](docs/technical-design.md) describes that design. Saves from the TypeScript version don't load in this one.
