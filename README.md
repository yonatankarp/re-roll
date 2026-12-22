# Re-roll

A single-player fantasy role-playing game on the fifth edition 2024 rules (SRD 5.2). You play one hero with a party of companions through an adventure: read the scene, pick what to do, roll your checks, and fight turn by turn on a battle map. It aims to feel like a night at the table, not a rules tool, and it looks like a page from the Player's Handbook.

It runs as a desktop app on macOS, Windows and Linux.

![A slideshow of five screenshots: a scene with art, the story and numbered choices, some with a skill check; the adventure library with the shipped adventures and adventures from your books; picking a ready hero; a fight on the battle map with your party at the bottom and the foes at the top; and the character sheet in a drawer beside the map](docs/images/tour.webp)

## Play it

There are no ready-made downloads yet, so you build it from this repository. You need a **JDK 21**.

```sh
git clone https://github.com/yonatankarp/re-roll.git
cd re-roll/kotlin
./gradlew :reroll-app:desktop:run
```

`./gradlew :reroll-app:desktop:createDistributable` makes the game's folder, with its Java runtime, on that OS: nothing is installed, you unpack it and start it. A `kotlin-v<version>` tag builds an archive for macOS, Windows and Linux on GitHub, tests that each starts, and drafts a release with them; [docs/release.md](docs/release.md) says what a build holds and how a release is made.

Two original adventures come with the game, built on the free SRD 5.2 rules:

- **Ambush on the Old Road** (`goblin-ambush`)
- **The House on Mere Lane** (`haunted-house`)

### Saves

The game saves after every choice, and keeps each save as a file in the `saves` folder of its data folder. Copy that folder to back up your saves:

- **macOS:** `~/Library/Application Support/Re-roll/saves`
- **Windows:** `%APPDATA%\Re-roll\saves`
- **Linux:** `~/.local/share/Re-roll/saves` (or under `$XDG_DATA_HOME`)

Saves from the earlier TypeScript version of the game don't load in this one.

## Add your own books

Adventures and rules from books you own load beside the shipped ones, and show in the library under **Private, from your books**.

The game reads your plugins from its content folder. **Open content folder** on the main menu shows it. Copy a plugin into its matching `adventures`, `rules`, `worlds`, `assets` or `library` folder and reopen the menu, or use **Install from a zip**. The zip holds one plugin, or a whole book laid out like the content folder. It replaces older copies of what it installs, and refuses a zip that holds anything but game data. The folder is `plugins` inside the app's data folder:

- **macOS:** `~/Library/Application Support/app.re-roll.desktop/plugins`
- **Windows:** `%APPDATA%\app.re-roll.desktop\plugins`
- **Linux:** `~/.local/share/app.re-roll.desktop/plugins` (or under `$XDG_DATA_HOME`)

Run from a checkout, the game reads a `books/` folder at the root of the checkout instead, laid out the same way. It is git-ignored here. Keep it as its own private git repository if you want history, and never commit it to this one. Plugins there carry `distribution: private`, which means they aren't redistributable.

## For developers

The game is in [`kotlin/`](kotlin), a Kotlin Multiplatform build with a Compose UI; [`kotlin/CLAUDE.md`](kotlin/CLAUDE.md) describes its modules and commands, and `./gradlew check` from that folder builds and tests everything. The rules come from the D&D plugin, and the content from data plugins (`plugins/adventures`, `plugins/rules`). [CONTRIBUTING.md](CONTRIBUTING.md) has the rules for changes, [docs/writing-an-adventure.md](docs/writing-an-adventure.md) a short guide to writing an adventure, and [SECURITY.md](SECURITY.md) how to report a vulnerability.

The game was first written in TypeScript. Its UI, Tauri app and game tests are gone; the tag `ts-final` keeps the last tree with all of it, and [docs/technical-design.md](docs/technical-design.md) describes that design. The TypeScript left serves the tools that have no Kotlin version yet, and runs on **Node** at the version in [`.nvmrc`](.nvmrc), after `npm ci`:

```sh
npm test
npm run lint
npm run typecheck   # four tsc projects, one per layer
npm run format:check
```

- `npm run check-pack` checks every plugin's content.
- The importer turns your saved book pages into plugins under `books/`: `./gradlew -q :reroll-tools:importer-dnd:import --args="<command> …"` from `kotlin/`, with `library`, `parse`, `extract`, `split`, `draft`, `approve`, `glossary`, `eval` and `webp`. Section 11 of the design doc explains them and names the steps that still run in the TypeScript (`parse` of the kinds slice 20 ports, `npm run import:world`).
- `npm run narrate -- <adventure>` reads an adventure's scenes aloud once with Kokoro-82M, with `ffmpeg` on your `PATH`, and keeps the clips beside it in `narration/`, where the game plays them.

### Making a store

A store is a GitHub repo laid out like `books/`, with a `store.yaml` that names each package and the folders it installs:

```yaml
packages:
  - id: phb
    title: Player's Handbook
    parts: [rules/phb, assets/phb, library/phb, library/glossary.json]
```

The game has no Store screen yet (the TypeScript app had one). `npm run store:pack -- <folder> --out <dir>` checks each package and writes one zip per package and a `store.json` index to `<dir>`. Adding `--publish owner/repo` uploads them to that repo's `store` release with the `gh` CLI. It refuses to publish plugins marked `distribution: private` to a public repo.

## Credits

- **Fonts:** Bookinsanity, Mr Eaves Small Caps, Nodesto Caps Condensed, Scaly Sans and Scaly Sans Caps are Solbera's recreations of the fifth edition book fonts, with fixes by Ryrok, Ners and LUCASTUCIOUS, from [jonathonf/solbera-dnd-fonts](https://github.com/jonathonf/solbera-dnd-fonts). They are licensed under [CC BY-SA 4.0](kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/fonts/LICENSE). The game's copies of Bookinsanity, Nodesto Caps Condensed, Scaly Sans and Scaly Sans Caps set one OS/2 flag, USE_TYPO_METRICS, so Windows sets their lines as other systems do; their [README](kotlin/reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/fonts/README.md) says what changed.
- **SRD 5.2:** This work includes material from the System Reference Document 5.2 ("SRD 5.2") by Wizards of the Coast LLC, available at https://www.dndbeyond.com/srd. The SRD 5.2 is licensed under the Creative Commons Attribution 4.0 International License, available at https://creativecommons.org/licenses/by/4.0/legalcode.
- **Narration:** the shipped adventures' recorded narration was read by [Kokoro-82M](https://huggingface.co/hexgrad/Kokoro-82M), as the ONNX build [onnx-community/Kokoro-82M-v1.0-ONNX](https://huggingface.co/onnx-community/Kokoro-82M-v1.0-ONNX), through [kokoro-js](https://github.com/hexgrad/kokoro), all under the Apache 2.0 licence.
- **Screenshots:** they show adventures loaded from the owner's own books. That art and text belong to their publisher, are not part of this program, and are not covered by its licence.

The game shows every loaded plugin's attribution in About, in the Journal drawer.

## Licence

Re-roll is licensed under the GNU General Public License, version 3 or later (`GPL-3.0-or-later`); see [`LICENSE`](LICENSE). Third-party work and its licences are listed in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md). The fonts and the SRD content keep their own licences, listed above. Your own book content is data you load locally, not part of this program, and stays yours.
