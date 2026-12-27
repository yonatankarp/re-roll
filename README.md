# Re-roll

You play one hero at a Dungeons & Dragons table, with AI companions beside you and the game as your Dungeon Master. It plays the 2024 rules (SRD 5.2) and looks like a page of the Player's Handbook.

It runs on your computer, on macOS, Windows and Linux.

![A slideshow of seven screenshots: a scene with its painting, the story and numbered choices; choosing an adventure; picking a ready hero; a fight on the battle map, with the turn order on top and your actions beside the map; a fight in an adventure from the owner's own books, on that book's battle map; your hero's character sheet in the party drawer; and levelling up, with a spell to choose](docs/images/tour.webp)

## What you can do

- Read each scene and choose what your hero does. Checks and saves roll on the table.
- Make your own hero step by step, or pick a ready one.
- Fight turn by turn on a battle map: move, attack, cast spells and react.
- Open the party's character sheets, your journal of the story, your rolls and the clues you have found.
- Rest at camp, buy and sell gear, and level up.
- Undo your last choice, and pick the difficulty when you start.
- Hear the music, the sounds and a narrator reading the scenes.
- Read the rules in the book library.
- Play the adventures in your own books.

## Play it

There are no ready-made downloads yet, so you build the game from this repository. You need a **JDK 21**.

```sh
git clone https://github.com/yonatankarp/re-roll.git
cd re-roll
./gradlew :reroll-app:desktop:run
```

Two original adventures come with the game, built on the free SRD 5.2 rules:

- **Ambush on the Old Road** (`goblin-ambush`), a short first adventure with a fight.
- **The House on Mere Lane** (`haunted-house`), a short tale of dread and secrets.

## Your saves

The game saves after every choice. **Save** keeps a copy of the run you are in, and **Load a game** takes one up again. Each save is a file in the game's `saves` folder. Copy that folder to back them up:

- **macOS:** `~/Library/Application Support/Re-roll/saves`
- **Windows:** `%APPDATA%\Re-roll\saves`
- **Linux:** `~/.local/share/Re-roll/saves` (or under `$XDG_DATA_HOME`)

## Use your own books

Adventures and rules from books you own can play beside the shipped ones. They show in the adventure list under **Private, from your books**.

**Open content folder** on the main menu shows the folder the game reads them from. Copy a plugin into its `adventures`, `rules`, `worlds`, `assets` or `library` folder, or use **Install from a zip**. The folder is:

- **macOS:** `~/Library/Application Support/app.re-roll.desktop/plugins`
- **Windows:** `%APPDATA%\app.re-roll.desktop\plugins`
- **Linux:** `~/.local/share/app.re-roll.desktop/plugins` (or under `$XDG_DATA_HOME`)

Your books stay on your computer and stay yours. The game never uploads them.

## For developers

The game is written in Kotlin, with a Compose UI. `./gradlew check` builds it and runs every test. [CONTRIBUTING.md](CONTRIBUTING.md) explains how to change it, and covers the content tools, the importer and stores. [`CLAUDE.md`](CLAUDE.md) describes the modules, [docs/writing-an-adventure.md](docs/writing-an-adventure.md) how to write an adventure, [docs/release.md](docs/release.md) how a release is made, and [SECURITY.md](SECURITY.md) how to report a vulnerability.

## Credits

- **Fonts:** Bookinsanity, Mr Eaves Small Caps, Nodesto Caps Condensed, Scaly Sans and Scaly Sans Caps are Solbera's recreations of the fifth edition book fonts, with fixes by Ryrok, Ners and LUCASTUCIOUS, from [jonathonf/solbera-dnd-fonts](https://github.com/jonathonf/solbera-dnd-fonts). They are licensed under [CC BY-SA 4.0](reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/fonts/LICENSE). The game's copies of Bookinsanity, Nodesto Caps Condensed, Scaly Sans and Scaly Sans Caps set one OS/2 flag, USE_TYPO_METRICS, so Windows sets their lines as other systems do; their [README](reroll-adapters/input/ui-compose/src/commonMain/composeResources/files/fonts/README.md) says what changed.
- **SRD 5.2:** This work includes material from the System Reference Document 5.2 ("SRD 5.2") by Wizards of the Coast LLC, available at https://www.dndbeyond.com/srd. The SRD 5.2 is licensed under the Creative Commons Attribution 4.0 International License, available at https://creativecommons.org/licenses/by/4.0/legalcode.
- **Narration:** the shipped adventures' recorded narration was read by [Kokoro-82M](https://huggingface.co/hexgrad/Kokoro-82M), as the ONNX build [onnx-community/Kokoro-82M-v1.0-ONNX](https://huggingface.co/onnx-community/Kokoro-82M-v1.0-ONNX), through [kokoro-js](https://github.com/hexgrad/kokoro), all under the Apache 2.0 licence.
- **Screenshots:** the tour shows the two shipped adventures, and one fight from an adventure in the owner's own books (Trouble at Rat's Run). That frame's battle map and character art belong to their publisher, are not part of this program, and are not covered by its licence. Its book text is blurred. The shipped adventures' paintings, icons, music and sounds are credited in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).

The game shows every loaded plugin's attribution in About, in the Journal drawer, and the licence an adventure names in its manifest's `licence`, an SPDX expression such as `GPL-3.0-or-later`.

## Licence

Re-roll is licensed under the GNU General Public License, version 3 or later (`GPL-3.0-or-later`); see [`LICENSE`](LICENSE). Third-party work and its licences are listed in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md). The fonts and the SRD content keep their own licences, listed above. Your own book content is data you load locally, not part of this program, and stays yours.
