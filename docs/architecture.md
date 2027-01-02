# Re-roll in Kotlin: architecture

What the game is made of, drawn in the C4 style, and what is built against what is planned. It is the yardstick a
slice is checked against: a slice that adds or changes a module, package, port or dependency edge updates this file in
the same commit (`CLAUDE.md`, "How a slice is done").

- **Built** means it is in the code: at the sha named beside a hand-drawn graph, and at this commit for what is
  generated (sections 3.7 and 5). **Planned** means a plan section says it will
  be; each planned thing links to that section. Where a plan leaves a choice open, this file points to the decision
  issue and does not choose.
- In the diagrams a planned box has a dashed border and the word *planned*; a planned arrow is dashed. Every box says
  its name, its kind and what it is for.
- The plans: [`engine-slices.md`](engine-slices.md) (the engine track; section 14 from slice 9 on) and
  [`dnd-slices.md`][dnd] (the D&D track). The rules every slice
  follows: [`CLAUDE.md`](../CLAUDE.md).

[dnd]: dnd-slices.md
[s14]: engine-slices.md#14-slices-9-onward-re-cut-by-layer-to-milestone-a
[s141]: engine-slices.md#141-where-the-type-parameters-are-bound
[s142]: engine-slices.md#142-seam-changes-s1-to-s12
[s143]: engine-slices.md#143-the-slices
[s144]: engine-slices.md#144-where-each-owed-note-went
[s145]: engine-slices.md#145-later-after-milestone-a-one-line-each
[s53]: engine-slices.md#53-s10-rests-scene-actions-and-sceneentered-in-detail
[s54]: engine-slices.md#54-s8-typed-text-answers-in-detail
[s147]: engine-slices.md#147-open-questions-for-the-owner
[p16]: engine-slices.md#16-runstate-the-game-its-state-its-events-the-fold
[p17]: engine-slices.md#17-runstart-the-opening-of-a-run
[p18]: engine-slices.md#18-runturn-settling
[p19]: engine-slices.md#19-runturn-answering-start
[p20]: engine-slices.md#20-runturn-the-systems-own-turns
[p21]: engine-slices.md#21-runlog-the-log-replay-what-a-save-holds
[p22]: engine-slices.md#22-application-playing
[p23]: engine-slices.md#23-application-saves
[p24]: engine-slices.md#24-adapterscontent-yaml-manifests-and-scanning
[p25]: engine-slices.md#25-adapterscontent-yaml-content-entries-and-the-systems-seam
[p26]: engine-slices.md#26-adapterscontent-yaml-adventures
[p27]: engine-slices.md#27-testingsystem-d6-files-d6-read-from-yaml
[p28]: engine-slices.md#28-adapterssave-json-the-save-format-and-the-file-store
[p29]: engine-slices.md#29-testingsystem-d6-files-d6-written-to-json
[p30]: engine-slices.md#30-adaptersbot-the-random-bot
[p31]: engine-slices.md#31-appheadless-wiring-milestone-a
[p32]: engine-slices.md#40-slice-32-in-detail
[p33]: engine-slices.md#41-slice-33-in-detail
[bb]: blackbox.md
[dseam]: dnd-slices.md#2-seam-fit
[dseam2]: dnd-slices.md#22-proposed-seam-changes-for-the-engine-track
[dslices]: dnd-slices.md#3-slices
[dphase3]: dnd-slices.md#phase-3-the-system-needs-seam-changes-s1-to-s5-s6-before-d20
[dyaml]: dnd-slices.md#52-what-the-later-yaml-adapter-must-provide-not-designed-here
[importer]: importer-slices.md
[ui]: ui-slices.md
[u0]: ui-slices.md#u0-in-detail
[u7]: engine-slices.md#42-u7-the-shown-seam-in-detail
[u1]: engine-slices.md#43-u1-the-shelfs-cards-settings-and-pictures-in-detail
[u2]: engine-slices.md#44-u2-the-game-screens-engine-side-in-detail
[u3]: ui-slices.md#u3-in-detail
[u6]: ui-slices.md#u6-in-detail
[u10b]: ui-slices.md#u10b-in-detail
[u11a]: ui-slices.md#u11a-in-detail
[u11store]: ui-slices.md#u11-store-in-detail
[u11b]: ui-slices.md#u11b-in-detail

## 1. Context (C4 level 1)

The game is played by one person. Everything a game needs to know about its rules and its adventures comes from
content packs on disk, and a run is kept in a save file.

```mermaid
flowchart TB
    player["Player<br/>person<br/>plays an adventure alone by choosing among the options put to them"]
    game["Re-roll<br/>software system · partly built<br/>runs a rule system and an adventure, one decision at a time"]
    packs["Content packs<br/>files on disk · exist<br/>shipped rule systems and adventures, and private content packs the owner adds"]
    saves["Save files<br/>files on disk · written and read<br/>one file a saved run"]

    player -->|"starts and answers, in a desktop window (d6, U2) · built"| game
    player -.->|"saves, loads · planned"| game
    game -->|"scans for plugins and reads their manifests, entries and adventures · built"| packs
    game -->|"writes and reads · built"| saves
```

| Element | Status | From |
|---|---|---|
| The game | partly built: the kernel, the story, a run of the game with its log, a test rule system, and the application's playing (starting, answering and replaying a run through use cases) and saves, and the reading of content packs: plugins, entries, adventures, and opening a run of one; the random bot, the first driver (slice 30); wired for d6 into a program with no screen, `reroll-app/headless`, whose bot and black-box runner play it (slice 31, milestone A); a desktop window a player plays an adventure in, from the shelf to its end (U2, `reroll-app/desktop`), the shipped D&D adventures since U10b | [section 14][s14] |
| Reading content packs | built: the scan of the plugin roots and each plugin's manifest (slice 24), a run's content entries (25), its adventures, from their story files (26a), and opening a run of an adventure, `ContentSource` (26b); d6's own files (27), with which the d6 packs open and play | [24][p24], [25][p25], [26][p26], [27][p27] |
| Save files | built: the application's saving and loading, through two ports (slice 23), and the JSON format and the file store that implement them (slice 28) | [23][p23], [28][p28]; what a save holds: [#242](https://github.com/yonatankarp/re-roll/issues/242) |
| The player's way in | built in part: the desktop app's window (U2, `reroll-app/desktop`), the menu's shelf, the setup of a run and the game screen (U0 to U2, `reroll-adapters/input/ui-compose`), over the shipped D&D adventures (U10b); saves, the journal and the rest are the UI plan's later slices | [#239](https://github.com/yonatankarp/re-roll/issues/239), [UI plan][ui] |

Private content packs are read the same way as shipped ones and are never named in this repository.

## 2. Containers (C4 level 2)

```mermaid
flowchart TB
    player["Player<br/>person"]
    desktop["Desktop app<br/>Compose Multiplatform · built in part (U0 to U2)<br/>shows the scene and the decision, takes the answer"]
    headless["Headless game and bot<br/>JVM program · built<br/>d6 and D&D wired; the bots' command lines play adventures with no screen, to test them"]
    blackbox["Black-box runner<br/>JVM test · built<br/>replays the recorded d6 cases, compares each screen"]
    cases["Black-box cases<br/>JSON in testing/blackbox · recorded<br/>commands and the screens recorded"]
    core["Game core<br/>Kotlin library in each app · partly built<br/>rules, story, the turn and the use cases (playing and saves built)"]
    content["Content folders<br/>rules/ and adventures/ under each root · read<br/>manifests, entries and adventures read; a run of an adventure opened"]
    store["Save store<br/>one file a save · built<br/>keeps saved runs as JSON, replaced atomically"]
    releases["Releases on GitHub<br/>latest.json and the archives · built (U6)<br/>the newest release, its latest.json signed with the release key"]

    player -->|"plays"| desktop
    desktop -->|"calls use cases"| core
    headless -.->|"calls use cases"| core
    blackbox -.->|"commands, through the black-box adapter's use cases"| core
    blackbox -.->|"reads"| cases
    core -->|"ContentSource"| content
    core -->|"SaveStore"| store
    core -->|"ReleaseSource"| releases

```

| Container | Status | From |
|---|---|---|
| Desktop app | built in part, sliced in the UI plan (U0 to U12). Built: its UI adapter, `reroll-adapters/input/ui-compose` (U0): the book's look, the frame (the leather bar, the navigation between screens, the width class, a drawer, a confirmation) and the menu's shelf, drawn from `ListAdventures`; its cards, filter and the setup of a new run (U1), from `ListAdventures`, `SettingsFor` and `ReadPicture`; the game screen (U2, `ui.table`): a run played from Begin to its end, the scene's painting, lines and numbered choices, an early ending asked first, the closing and the party's drawer, and U2b's polish (the painting cut to fill or shown whole above the scene's title, quiet fades, a two-line drop cap, the window's title); the saves (U3, `ui.saves`): Continue and Load a game on the shelf, the saved games with their cards, loaded or deleted after asking, Save and Ctrl+S, each run autosaved after each answer under its own name (the five newest kept), an autosave that fails told, and Restart, from `ListSaves`, `DeleteSave`, `SaveRun`, `LoadRun`, `Autosave` (called by the answer and undo use cases) and `RestartRun`; the journal (U4); D&D's sheets, with each row's answer, the journal's rolls and the player's figures in the bar (U8b, `ui.sheet`), drawn from recorded views; the game heard (U5, `ui.audio`): the place's sound, the music, the moments' sounds and the recorded readings, from `ReadSound`, through our own sound port, the Sound drawer, the player's preferences (`ui.preferences`) and the night scheme following the system; shared code, compiled for Android as a check. The window, `reroll-app/desktop` (U2), wires it over the shipped D&D adventures (U10b), each run from `RandomSeeds`, its saves kept by `FileSaveStore` in the system's folder for an app's data (`savesFolder`, U3), and asks before closing over a run not kept; it keeps the player's preferences beside the saves (`PreferencesKeeper` over `PreferencesFile`, U5), opens the window at their size within the screen's room (`ScreenRoom`), reads the content's sounds through `FileSoundSource` and plays the UI's sound on the desktop's speakers: `./gradlew :reroll-app:desktop:run`. U6: an archive for each system, with its Java runtime (`./gradlew :reroll-app:desktop:createDistributable`, zipped or tarred on each OS by `.github/workflows/kotlin-release.yml`), and an installed copy offered a newer release over the shelf (`ui.update`), its download page opened only when the player says so; U8c: making a character, drawn against the goblin ambush's recorded views (`ui.creation`); U9a: a fight's turn order and board, read-only, drawn against the recorded fight on the road (`ui.board`); U9c: the player's own d20s thrown on the table, a solid die drawn on a canvas (`ui.dice`) | [#239](https://github.com/yonatankarp/re-roll/issues/239), [UI plan][ui], [U0][u0] |
| Headless game and bot | built: the bot (slice 30, `reroll-adapters/input/bot`: `RandomBot`) and its command line (slice 31, `BotCommandLine`), wired for d6 by `reroll-app/headless` with its `NumberedSeeds`, whose `main` is `./gradlew :reroll-app:headless:bot`, and for D&D by its `dndBot`; a harness that never ships. Milestone A reached (slice 31) | [30][p30], [31][p31] |
| Black-box runner | built (slice 31): a JVM test of `reroll-app/headless` that plays each d6 case through `reroll-adapters/input/blackbox`'s `BlackBox` and compares every screen; D30 runs the D&D cases (milestone B), and U10b compares each D&D case's log, small print, party and death up to the step it waits at; the whole corpus is the #240 gate | [blackbox.md][bb], [31][p31] |
| Black-box cases | the recorded goldens, `testing/blackbox/cases/`; data only, no module | [blackbox.md][bb] |
| Game core | `reroll-domain/kernel`, `reroll-domain/story`, `reroll-fixtures/system-d6` and `reroll-domain/run` built (a run's state, the fold, the opening, settling, answering, the system's own turns, the log, replay and resume), and the application's playing (`reroll-application/port` and `reroll-application/usecase`, slice 22: `Table`, `Session`, `ContentSource`, `SeedSource`, `ListAdventures`, `StartRun`, `AnswerDecision`, `ReplayRun`, and D30's `SuggestAnswer`, the rule system's tactics asked with the asker's dice through the kernel's open `GameSystem.tactical`, never logged) and saves (slice 23: `SaveFormat`, `SaveStore`, `SaveRun`, `LoadRun`); `reroll-plugins/dnd` built, D1 to D12 (on `main` since `5765cab`, #235) and D13 to D26b, D27, D28a and D28b on `claude/kotlin-dnd-rules` | section 3 |
| Content folders | scanned for plugins and their manifests read (slice 24, `reroll-adapters/output/content-yaml`), each run's content entries read through the rule system's `SystemFiles` (slice 25), and each adventure plugin's story files read into its adventure through the system's `StoryFiles` (slice 26a); a run of an adventure opened, `YamlContentSource` implementing `ContentSource` (slice 26b); d6's own `SystemFiles` and `StoryFiles`, `D6Files` (slice 27), with which the d6 fixture packs open and play; what a system does not play yet told as `NotPlayedYet`, and a run's entries listed by precedence and handed to its table (slice 33); U11a: an installed game's `books` root is the player's content folder, kept elsewhere (`Folders`, a root placed in its own folder), and a zip installed in it (`yaml.install`) | [24][p24] to [27][p27], [33][p33]; where tests read the d6 packs from: [#244](https://github.com/yonatankarp/re-roll/issues/244) |
| Releases on GitHub | built (U6, `reroll-adapters/output/github-releases`): `GitHubReleases`, the application's `ReleaseSource`, reading the newest release's `latest.json` once its signature, `latest.json.sig`, is the release key's | [U6 in detail][u6] |
| Stores on GitHub | built (U11 Store, `reroll-adapters/output/github-store`): `GitHubStore`, the application's `StoreShelves`, reading a store's `store.json` from its `store` release, a private one's through GitHub's API with its token; `StoreListFile`, the stores added, a line each; `KeptTokens` over the desktop's keychain (`SystemKeychain`, java-keyring), a token kept only until the game closes where there is none | [U11 Store in detail][u11store] |
| Save store | built (slice 28, `reroll-adapters/output/save-json`): `FileSaveStore`, a folder for each adventure and a file for each save, written as JSON by `JsonSaveFormat`, the encoding of what a save stores in `reroll-adapters/output/save` (slice 32), with its card beside it (U3) | [28][p28], [32][p32] |

## 3. Components (C4 level 3): the Gradle modules

Each layer is its own Gradle module, so the compiler enforces that dependencies point inward. `reroll-domain/` is a folder,
not a module. Every module sits in its layer's boundary: Domain, Application, Adapters, Plugins (rule systems),
Fixtures (test-only rule systems), Apps and Tools, which no other layer may depend on, so nothing that ships does. Where the plan gives a module no domain name yet, its box says only its path.

```mermaid
flowchart BT
    subgraph layer_domain["Domain"]
        kernel["reroll-domain/kernel<br/>module · built<br/>the rule-system seam and the shared vocabulary: ids, versions, dice, plugins, content"]
        story["reroll-domain/story<br/>module · built<br/>adventures and scenes: the adventure, story state and events, story frames"]
        run["reroll-domain/run<br/>module · built<br/>a run of the game: its state, its opening, settling, answering, the system's own turns, and its log: fold, replay, what a save holds, resume"]
    end
    subgraph layer_application["Application"]
        port["reroll-application/port<br/>module · built in part<br/>the ports: what a driver may call, and what the application needs from outside"]
        usecase["reroll-application/usecase<br/>module · built in part<br/>the use cases behind the input ports: playing and saves built"]
    end
    subgraph layer_adapters["Adapters"]
        yaml["reroll-adapters/output/content-yaml<br/>module · built<br/>scans plugin roots, reads manifests, content entries and adventures, and opens a run of an adventure"]
        save["reroll-adapters/output/save<br/>module · built<br/>what a save stores in no encoding: stored values, the record reader, a save's records, a rule system's SystemRecords"]
        json["reroll-adapters/output/save-json<br/>module · built<br/>the save format, the JSON encoding of a save's records, and the file store"]
        releases["reroll-adapters/output/github-releases<br/>module · built<br/>the game's releases on GitHub: latest.json read once its signature checks"]
        stores["reroll-adapters/output/github-store<br/>module · built<br/>the stores on GitHub: store.json read, the stores added kept, their tokens in the keychain"]
        bot["reroll-adapters/input/bot<br/>module · built<br/>the random bot, a driver of use cases: plays runs at random, replays each, reports; its command line"]
        bbx["reroll-adapters/input/blackbox<br/>module · built<br/>the black box, a driver of use cases: plays a case's commands, gives each screen"]
        ui["reroll-adapters/input/ui-compose<br/>module · built in part<br/>the Compose UI, a driver of use cases: the look, the frame, the menu's shelf, the setup, the game screen and its sound"]
        dndfiles["reroll-adapters/output/dnd-files<br/>module · built in part, D&D track<br/>D&D entries and adventure parts from YAML, the rulebook from them, and D&D stored in a save"]
        dndview["reroll-adapters/output/dnd-view<br/>module · built in part, D&D track<br/>what D&D shows of its runs: a line for each event, the options in words, the party's sheets and their sections, the hero's death, the treasure card, the stall, the rolls, the ways in, the hero sheet and a level's picks, a clue found and the ending's tally"]
    end
    subgraph layer_plugins["Plugins (rule systems)"]
        dnd["reroll-plugins/dnd<br/>module · built<br/>the D&D 5.5e rule system"]
    end
    subgraph layer_fixtures["Fixtures (test-only rule systems)"]
        d6["reroll-fixtures/system-d6<br/>module · built<br/>a small rule system for tests"]
        d6files["reroll-fixtures/system-d6-files<br/>module · built<br/>d6 read from YAML and stored as records"]
        testkit["reroll-fixtures/test-kit<br/>module · built<br/>the d6 adventures and small fakes several modules' tests share"]
    end
    subgraph layer_apps["Apps"]
        installed["reroll-app/installed<br/>module · built<br/>the rule systems the game is installed with: the generic line and D&D's, shared by both roots (U10b)"]
        headless["reroll-app/headless<br/>module · built<br/>composition root for milestone A: d6 wired, the bots' mains, the black-box runner"]
        desktop["reroll-app/desktop<br/>module · built<br/>composition root of the desktop app: the window, the UI wired over the D&D adventures (U10b)"]
    end
    subgraph layer_tools["Tools (outside the game)"]
        importer["reroll-tools/importer<br/>module · built in part<br/>the importer, naming no rule system: the pattern flavour a book's parsers are written in, and the JSON and YAML writers"]
        importerdnd["reroll-tools/importer-dnd<br/>module · built in part<br/>the importer for D&D and its command line"]
        fidelity["reroll-tools/fidelity<br/>module · built in part<br/>the books' fidelity tools: the library headings for the text check, read-aloud copied into scenes"]
        notices["reroll-tools/notices<br/>module · built<br/>THIRD_PARTY_NOTICES.md written and checked"]
    end

    story --> kernel
    importerdnd --> importer
    importerdnd --> installed
    fidelity --> installed
    fidelity --> importer
    notices --> installed
    importer --> kernel
    importer --> yaml
    d6 --> kernel
    dnd --> kernel
    run --> story
    run --> kernel
    story -.->|"tests only"| d6
    run -.->|"tests only"| d6
    usecase -.->|"tests only"| d6
    port --> run
    port --> story
    port --> kernel
    usecase --> port
    usecase --> run
    usecase --> story
    usecase --> kernel
    yaml --> kernel
    yaml --> story
    yaml --> port
    yaml -.->|"tests only"| d6
    save --> port
    save --> run
    save --> story
    save --> kernel
    json --> save
    json --> port
    json --> run
    json --> kernel
    json -.->|"tests only"| usecase
    bot --> port
    bot --> run
    bot --> story
    bot --> kernel
    ui --> port
    ui --> kernel
    ui --> story
    ui -.->|"tests only"| usecase
    d6files --> d6
    d6files --> yaml
    d6files --> kernel
    d6files --> run
    d6files -.->|"tests only"| usecase
    d6files --> save
    d6files --> port
    d6files -.->|"tests only"| json
    d6files -.->|"tests only"| bot
    testkit --> d6
    testkit --> port
    run -.->|"tests only"| testkit
    usecase -.->|"tests only"| testkit
    yaml -.->|"tests only"| testkit
    bot -.->|"tests only"| testkit
    bbx -.->|"tests only"| testkit
    d6files -.->|"tests only"| testkit
    dndfiles --> dnd
    dndfiles --> yaml
    dndfiles --> save
    dndfiles -.->|"tests only"| json
    dndview --> dnd
    dndview --> port
    bbx --> port
    bbx --> run
    bbx --> story
    bbx --> kernel
    installed --> yaml
    installed --> json
    installed --> save
    installed --> dndfiles
    installed --> dndview
    installed --> dnd
    installed --> port
    installed --> usecase
    installed --> run
    installed --> story
    installed --> kernel
    headless --> installed
    headless --> json
    headless --> bot
    headless --> bbx
    headless --> d6files
    headless --> d6
    headless --> port
    headless --> usecase
    headless --> run
    headless --> yaml
    headless --> story
    headless --> kernel
    desktop --> ui
    desktop --> yaml
    desktop --> installed
    desktop --> port
    desktop --> usecase
    desktop --> run
    desktop --> kernel
    desktop --> releases
    desktop --> stores
    desktop --> json
    releases --> port
    stores --> port
    releases --> kernel

    classDef planned stroke-dasharray: 5 5
```

The seventy-four solid arrows are the built module edges (section 3.7), `reroll-plugins/dnd`'s among them. No
adapter has an arrow to `reroll-application/usecase`: only the composition root depends on it, so the compiler keeps the
adapters to the ports. The dashed `tests only` arrows are test
dependencies in `reroll-domain/story`'s, `reroll-domain/run`'s, `reroll-application/usecase`'s, `reroll-adapters/output/content-yaml`'s,
`reroll-adapters/output/dnd-files`' (its golden save written as JSON) and `reroll-fixtures/system-d6-files`' build files (the last plays the d6 packs at the application's `BoundTable`, saves and
loads them through its `SaveRun` and `LoadRun`, and has the random bot play them, its runs compared with those
recorded, and saves them as JSON; its main code reads no type of the application, which reaches it only through the
adapters' `api`, and no JSON), not
edges of main code, and are outside the derived graph.
`reroll-adapters/output/save-json`'s tests do the same with a rule system of their own, so it draws no arrow to a fixture; they
play through `reroll-application/usecase`, its one dashed arrow. `reroll-adapters/input/ui-compose`'s tests list adventures through
`reroll-application/usecase`'s `ListAdventuresService` over a fake `ContentSource`, its one dashed arrow; its main code reads
the driving ports and the kernel types they name.

| Module | Status | Plan |
|---|---|---|
| `reroll-domain/kernel`, `reroll-domain/story`, `reroll-fixtures/system-d6` | built at `e226e90` | slices 1 to 15, [sections 15 to 21](engine-slices.md#15-slice-9-in-detail) |
| `reroll-plugins/dnd` | built on `claude/kotlin-dnd-rules`, D1 to D26b, D27, D28a and D28b; not on `main`; `DndSystem` implements `GameSystem` (D13) | [D&D slices][dslices]; [phase 3][dphase3] |
| `reroll-domain/run` | built: `run.state` (slice 16), `run.start` (slice 17), `run.turn`: settling (slice 18), answering and the start (slice 19), the system's own turns (slice 20), and `run.log` (slice 21); `api` on `reroll-domain/story` | [16][p16] to [21][p21] |
| `reroll-application/port`, `reroll-application/usecase` | built in part: playing (slice 22) and saves (slice 23). `reroll-application/port` holds `application.port.input` (`play`, `content`, `save`, and `shown`, the views a session carries: U7) and `application.port.output`, `api` on `reroll-domain/run`; `reroll-application/usecase` holds `application.usecase`, `api` on `reroll-application/port`, and the tests of both. Two modules since slice 30's validator round, so that no adapter can depend on the use cases: the adapters depend on `reroll-application/port`, and only `reroll-app/` modules on `reroll-application/usecase`. `Session`'s `standsIn`, `visited` and `scenes` (slice 30) are built, for the bot's report, and its `lines`, `choices`, `party` and `playerDied` (U7), and `card`, `shop`, `creation` and `rolls` with the party's sheet sections (U8a, engine section 51), and `combat`, a fight's turn order and its board answering the decision waited on (U9a, #284 S0), filled through the driven port `SystemView`, and its `endsEarly`, `ending` and `picture` (U2) and `sceneTitle` (U2b), the last three through the driven port's `Presentation`, and `tally` (U10b), what the ending counts, through `SystemView`'s `tally` over everything the system said since the run began, none unless the system counts, and `credits` (U12b), the credit the run's content asks to be given, handed to the `BoundTable` by the composition root from the content read; a clue found is told among the `lines` in the words of `SystemView`'s `clue` (U10b), none unless the system tells it; `application.port.input.picture` (U2) holds `ReadPicture`, `PicturePath` and `Picture`, named by both `play` and `content`, and `Likeness`, a picture with the face in it, named by `shown`; `Session`'s `ambience` and `reading` (U5, engine section 49) through `Presentation` too, and `application.port.input.sound` (U5) holds `ReadSound`, `SoundPath`, `Sound` and `Ambience`, read through the driven port `SoundSource`; `application.port.input.update` (U6) holds `CheckForUpdate` and `InstallUpdate` with what they give, `application.port.input.library` (U11b) holds `ListBooks`, `ReadSection` and `Rulings` with the `LibraryBook`s, `ShelvedBook`s, `SectionText` and `RulingText` they give, read through the driven ports `LibrarySource` and `RulingsSource`, and the driven ports `ReleaseSource` and `ThisMachine` sit in `application.port.output`; the session layer (Later) is not | [22][p22], [23][p23], [31][p31], [U7][u7] |
| `reroll-adapters/output/content-yaml` | built: `yaml.plugin` (slice 24), the scan of plugin roots and the manifests read from YAML, with snakeyaml-engine-kmp; `yaml.content` (slice 25), a run's content entries read through the rule system's `SystemFiles` into the kernel's `Library`; `yaml.adventure` (slice 26a), an adventure's story files read into its parts, the system's own read through its `StoryFiles`, and put together by the story's `Adventure.of`; `yaml.run` (slice 26b), `YamlContentSource`, the application's `ContentSource`: a run's plugins chosen, a refused choice told, and each adventure that opens set out once at the table its wiring makes, handed all the content of its run and free to refuse it; JVM file access. Slice 33: `Decoded.Read`'s `NotPlayedYet` pieces of entries and of story parts whose rest plays as written, told in `Content.Read.notPlayed`, refusing nothing (a story part the system cannot play at all is refused, and the system's rulebook builder leaves unplayed entries out or refuses the run), and `Content.Read.entries`, by the run's precedence (a manifest's `precedence:` kept, `SystemFiles.rank`). U1: `yaml.adventure`'s cards, read laxly from each `adventure.yaml`, and `yaml.art`, the covers the plugins' `assets/index.json` tag and `FilePictureSource`, the application's `PictureSource`, which reads no file outside the content folder. U2: each scene's title and art kept beside its story as a `Presentation` (`Content.Read.presentations`), handed to the table. U5: the sound each scene's text is heard with (the one it names, else the one its words suggest, else its place's) and where each text's recorded reading is kept, named by its hash, in the `Presentation` too, and `yaml.sound`, `FileSoundSource`, the application's `SoundSource`, which reads no file outside the content folder. `yaml.system`: the reader kit a rule system's own files are read with (`Keys`, `Values`, `Found`, `Reads`), shared by `D6Files` and `DndFiles`. U12b: a manifest's `attribution` kept, and each plugin's `assets/credits.json` read by `yaml.art`'s `Credits`, shared by the check and the run, into `Content.Read.credits`; and `yaml.check` (T22), every plugin under the roots checked for one rule system: `checkPack` and its `PackReport` of typed `PackFinding`s, `Broken` or `NotPlayedYet`, and `yaml.library` (#281), each book's library coverage and manifest held to the entities of every plugin, world plugins' included. U11a: `yaml.plugin`'s `Folders`, the storage with a root placed in a folder of its own, never read outside it; and `yaml.install`, `ZipInstaller`, the application's `ContentInstaller`. U11b: `yaml.library`'s `FolderLibrary`, the application's `LibrarySource`, the shipped rules plugins' libraries and the player's books, and `FolderRulingsSource`, its `RulingsSource`; a rules plugin's `library` folder is not read for content. It depends on `reroll-domain/kernel`, `reroll-domain/story` and `reroll-application/port` | [24][p24], [25][p25], [26][p26], [33][p33] |
| `reroll-adapters/output/save-json` | built (slice 28; JSON only since slice 32): `json.save`, `JsonSaveFormat`, the application's `SaveFormat` for one rule system, the JSON encoding of the save's records (`StoredSaves`) with kotlinx-serialization-json's tree (no compiler plugin), its format version, and the refusals only a text meets; `json.store`, `FileSaveStore`, the application's `SaveStore` as files, on the JVM. `api` on `reroll-application/port` and `reroll-adapters/output/save`; the JSON library is `implementation`, part of no seam | [28][p28], [32][p32] |
| `reroll-adapters/output/github-releases` | built (U6): `github.release`, `GitHubReleases`, the application's `ReleaseSource` over HTTPS with the JDK's client, `latestOf`, the newest release read from its `latest.json` with kotlinx-serialization-json's tree (anything that is not one a `Latest.Failed`, never an exception), and `ReleaseKey`, the public half of the release key, checking `latest.json`'s Ed25519 signature with the JDK's own Ed25519; each fetch bounded in size and time and made only to GitHub's hosts over HTTPS, redirects followed by hand. `api` on `reroll-application/port`; the JSON library is `implementation` | [U6 in detail][u6] |
| `reroll-adapters/output/github-store` | built (U11 Store): `github.store`, `GitHubStore`, the application's `StoreShelves` over HTTPS with the JDK's client, each fetch bounded in size and time, made only to GitHub's hosts, redirects followed by hand and the token sent only to GitHub's API; `offerOf`, a `store.json` read with kotlinx-serialization-json's tree; `StoreListFile`, the application's `StoreList`; `KeptTokens`, its `StoreTokens`, over `SystemKeychain` (java-keyring: macOS's Keychain, Windows' Credential Manager, the Secret Service on Linux). `api` on `reroll-application/port`; the JSON and keychain libraries are `implementation` | [U11 Store in detail][u11store] |
| `reroll-adapters/output/save` | built (slice 32): `save.record`, `Stored`, the closed set of values a save stores in no encoding, and `Fields`, the reader of a stored record, a required and an optional reader for each kind, whose refusals are the application's `SaveFlaw`; `save.system`, `SystemRecords`, the seam a rule system implements to have its own things stored, and `Kinded`; `save.run`, `StoredSaves`, a save as its records lay it out: whose run it is and its log, every run, story and told event, frame and effect under its own kind, the system's own through its `SystemRecords`. Every save format and every rule system's save code depends on it; it depends on no serialization library. `api` on `reroll-application/port` | [32][p32] |
| `reroll-adapters/input/bot` | built (slice 30): `bot`, `RandomBot`, which plays runs through the application's `StartRun`, `AnswerDecision` and `ReplayRun` and reports them (`Report`, `BotRun`, `Outcome`, `Tested`); `api` on `reroll-application/port`; of the application it reads the driving ports alone, and of the domain beside them the kernel's dice for its own. Its `NumberedSeeds` moved to `reroll-app/headless` in slice 30's validator round | [30][p30] |
| `reroll-fixtures/system-d6-files` | built: `fixtures.d6.yaml` (slice 27), `D6Files`, d6's `SystemFiles` and `StoryFiles`; `fixtures.d6.save` (slice 28, which took slice 29 whole; on the save adapter's records since slice 32), `D6Records`, d6's `SystemRecords`; `fixtures.d6.view` (U7), `D6View`, d6's `SystemView`, which has no words, sheets or deaths and lists each decision's options plainly; `api` on `reroll-fixtures/system-d6`, `reroll-adapters/output/content-yaml`, `reroll-adapters/output/save` and `reroll-application/port`, and `reroll-adapters/output/save-json` in its tests only | [27][p27], [28][p28], [U7][u7] |
| `reroll-fixtures/test-kit` | built: what several modules' tests share, kept once: `fixtures.adventure`, the hand-built d6 adventures (`hauntedHouse`, `goblinAmbush`, `echoingHall`) of `reroll-domain/run`'s and `reroll-application/usecase`'s tests; `fixtures.seed`, `SeedsAfter`; `fixtures.play`, `Answering`; `fixtures.dice`, `Rolls`. `api` on `reroll-fixtures/system-d6` and `reroll-application/port`; only tests depend on it | |
| `reroll-adapters/input/blackbox` | built (slice 31): `blackbox`, `BlackBox`, which plays a black-box case's `Command`s through the application's `StartRun`, `AnswerDecision`, `SaveRun`, `LoadRun`, `ListSaves` and `DeleteSave`, each start and answer kept under its autosave by the start and answer use cases it is handed (the session layer, section 52), and gives each as `Played`: the `Screen` with the `Refusal` met and a listing's `KeptSave`s, or `Stopped`; the contract as JSON (`commandOf`, `Screen.json()`, `KeptSave.json()`) and `PlayCommandLine`, the game with no window in words or as `--script` JSON lines (T18, section 58); `api` on `reroll-application/port` and kotlinx-serialization-json | [31][p31] |
| `reroll-app/installed` | built (U10b): `installed`, the rule systems the game is installed with, shared by both composition roots. A rule system arrives as one value, an `InstalledSystem` (its definition, its files and story files, and `bound`), implemented once per system, so its parts cannot fall out of step. `installed` is the one generic line that binds a system's eight types, and the content entry `T` (a `YamlContentSource` whose tables are `BoundTable`s with a `JsonSaveFormat` and the system's `SystemView`), each run's system, records and view made by a function of the content it read (`Bound`: ready, or refused with issues), so a system put together from its content, as D&D's, is made anew for each run (D30); `InstalledDnd` is D&D's, which `dndAdventures` installs through it over the roots it is given (`CONTENT_ROOTS`, the shipped `plugins` (`DND_PLUGINS`) then `books`, or `contentRoots`, those written in their place), each run's rulebook assembled from the run's entries (`dnd-files`' `assembled`, refused through its `issues`) and given to `DndSystem`, `DndRecords` and `DndView`, whose `ContentWords` are the run's library's names and heroes (`LibraryWords`) (D30a); `DndView` itself tells a clue found as it reads and counts the ending's foes defeated and levels gained (U10a moved both in from U10b's `CompletedDndView`). It moved out of `reroll-app/headless` in U10b so the desktop could install D&D without depending on the harness, which wires d6, a test rule system, and so on the fixtures: the shipped game depends on this module, never on `reroll-fixtures/`. The architecture check refuses a composition root but the harness naming the harness or a test rule system | [U10b in detail][u10b] |
| `reroll-app/headless` | built (slice 31): `headless`, the harness. `InstalledD6` is d6's `InstalledSystem`, which `d6Adventures` installs through `reroll-app/installed`'s `installed` with the same three for every run, `blackBox` and `botCommandLine` hand the use cases to the drivers, `main` runs the bot's command line over the d6 packs (`./gradlew :reroll-app:headless:bot`) and `DndBot`'s over the D&D adventures (`dndBot`), and `CheckPack`'s `checkPack` over `reroll-app/installed`'s `dndCheck` (`./gradlew :reroll-app:headless:checkPack`, T22), and `soak` (`./gradlew :reroll-app:headless:soak`, T34, outside `check`), the bot's runs of every adventure each saved, taken up again and replayed through `ReloadedAndReplayed` (`headless.replay`, its one package that opts into `PlaysTheRun`), of the content roots or those `RE_ROLL_ROOTS` names, read there and nowhere below. Its jvmTest is the black-box runner, over the d6 cases and the D&D ones. It wires d6, a test rule system, so it is a harness that never ships | [31][p31], [U10b in detail][u10b] |
| `reroll-adapters/output/dnd-files` | built in part, the D&D track's: `DndRecords` built (D29c, package `dnd.save`), `DndFiles` built (D29b1a to D29b1d and D29b3, package `dnd.yaml`, read with the YAML adapter's reader kit `yaml.system`: classes, subclasses, backgrounds, equipment, features, feats, species, spells, monsters and pregens read into `DndEntry`s, each piece the rules do not play told through `Decoded.Read`, conditions and companions held to their shapes and kept by id, told whole as not played; an adventure's effects, predicates, checks and encounters read into D&D's own, a piece the rules do not play told where leaving it off changes nothing the rules work out, and refused at its place where it would, as a part they cannot play at all is); the `Rulebook` put together from a run's entries (D29b2a, package `dnd.rulebook`: `assembled`, giving `Assembled.Built` or `Assembled.Refused` with typed findings, and their `issues` for the table callback D30 wires); D&D's file and save adapter, `DndFiles` (D&D's `SystemFiles` and `StoryFiles`, D29) and `DndRecords` (D&D's `SystemRecords`) beside it, as d6's `D6Files` and `D6Records` sit in `reroll-fixtures/system-d6-files`. For tools that write D&D content (the importer, RQ4a), it makes public `DndWords`, the words of six closed sets exactly as the readers read them, and `DndFiles.folderKinds`, each folder read with its entries' id kind. It depends on `reroll-plugins/dnd`, `reroll-adapters/output/content-yaml` and `reroll-adapters/output/save`, never on `save-json`; no module under `reroll-plugins/` depends on an adapter, so `reroll-plugins/dnd` stays on the kernel alone ([32][p32]) | [D&D 5.2][dyaml], [32][p32] |
| `reroll-adapters/output/dnd-view` | built in part (D29d1), the D&D track's: `dnd.view`, `DndView`, D&D's `SystemView`, made for a run from its `Rulebook` and the `ContentWords` (`dnd.view.words`) its content names entries and pregens' heroes in, since the rules name nothing: `dnd.view.line`, the line for each shared and D&D event, from the state before it, a foe the party does not see left out; `dnd.view.choice`, each decision's options in words from the typed choices it offers, a full turn in a fight grouped under headings; `dnd.view.sheet`, the party's sheets and each one's sections, with each row's answer and its hint; `dnd.view.card`, the treasure found; `dnd.view.shop`, a merchant's stall; `dnd.view.roll`, the rolls the journal lists; `dnd.view.creation`, the ways into a run, the hero sheet as a step of making a hero and a level's picks (U10a); `dnd.view.ending`, what the ending counts, and a clue found told as it reads (U10b's, moved in by U10a); and whether the hero died. The small print of each option, and the words of the decisions not yet worded, are owed (D29d2). It depends on `reroll-plugins/dnd` and `reroll-application/port` only; the composition root (D30) builds it beside the `Rulebook` for each run | [D&D plan][dnd] |
| `reroll-adapters/input/ui-compose` | built in part (U0): `ui.look`, the book's theme over Material 3 (`Palette`, `Sizes`, `Faces` with the Solbera fonts as Compose resources, `bookType`, `BookTheme` with the ripple off, `BookButton` and its `ButtonLook`, `Heading`, `Subheading`, `paper`, and with R2 `Keycap`, `KeyHint` and the phone's `Pinned` strip); `ui.frame`, `Frame` with the leather `TopBar` and its `TextSize`, the screens' `Route`s for the navigation library, the `WidthClass` read from `material3-adaptive`, `Drawer`, `Confirmation` and `About`, `PictureCache`, the pictures decoded once for every screen, the 32 most recently asked for kept, made once by `ReRoll` and handed to the shelf's, the setup's, the saves' and the game screen's holders, and with R2 the `Letter` over the book, `NumberKeys` (moved from `ui.table`, 1 to 12) and the arrows' `movedByArrows`; `ui.shelf`, the menu's shelf and the setup of a run (U1: `ShelfScreen`, `ShelfHolder`, `Shelf`, `ShelfRoute`, `SetupScreen`, `SetupHolder`, `Setup`, `SetupRoute`); `ui.table`, the game screen (U2: `PlayScreen`, `PlayHolder`, `Play`, `PlayRoute`, `Page`, `Closing`, `Painting`, `ChoiceList`; U3: Save, the autosave after each answer and what came of it, Restart, a run loaded through `Opening.Load`); `ui.saves`, the saved games (U3: `SavesScreen`, `SavesHolder`, `Saves`, `SavesRoute`, `SaveEntry`), and Continue on the shelf (`ShelfScreen.Continuing`); `ui.audio`, the game's own sound (U5: `readOggOpus`, the Ogg demuxer, with `OpusHead`, `OggFlaw` and `OggOpus`; `OpusSource`, a sound decoded packet by packet through an `OpusDecoder`; the `Mixer` of its `Bus`es, with `Fade` and `Glide`; `toPcm16`; the `Speaker`; `Accompaniment`, what a run sounds like, told of each session through `Accompanist` and opened by `accompanied`: the place's `Soundscape` made as it plays from `Layer`s, `Biquad` filters, `Sway`s, `Swell`s and an `Echo`, the `Mood`'s music, each moment's `Sting`, the recorded reading through `ReadSound`, as the `SoundSettings` allow, and `gameSound`, the game's own sounds); `ui.preferences`, the player's `Preferences` as text (U5); `ui.look`'s `Scheme`, the day's and the night's, and `ui.frame`'s `SoundPanel` (U5); `ui.update`, an update offered over the shelf (U6: `UpdateCases`, `UpdateScreen`, `UpdateHolder`, `UpdateOffer`, `UpdateRoute`); `ui.sheet`, the party's sheets and the journal's rolls (U8b: `SheetDrawer`, `SheetSection`, `ListedRow`, `RollList`), and the player's figures in `ui.frame`'s `TopBar`; `ui.creation`, a step of making a character drawn in place of the game screen's choices (U8c: `CreationStep`, with the ways in, the question and the ready heroes, the steps along the top, the picks as cards and chips, the steppers, the review and the way on; `Making`, where the player looks among the ways in; `CreationIntents`, answered by `PlayHolder`; `HeroCard`; `ChoiceDetails`); `ui.moment`, a rule system's moments on the game screen (U8d: `MomentCard`, the treasure card above the choices, with its `Coin`; `Stall`, a merchant's stall in their place, and its `ShopTab`; `LevelUp`, a level's choice, a step that makes no hero, on `ui.creation`'s pick cards, and `PickDetails`), drawn by `ui.table`, which it never names; `ui.board`, a fight drawn from `Session.combat`, read-only, in the painting's place (U9a: `Fight`, its `TurnColumn` and `TurnTag`s (#416 slice 3), `FightBoard` drawing its `Squares` and each `Token`, its `ZoomButton`s and `Framing`, the zoom's arithmetic), drawn by `ui.table`, which it never names, and `ui.look`'s `Battle`; `ui.dice`, the player's own d20s thrown on the table for an answer (U9c: `ThrownDice`, each a `Die` drawn as a solid from its `DieShape` (d6, d8, d10, d12 or d20), turned by `Turn` in `Vector`s, `thrownBetween`, which rolls are thrown, and `skipsTheDice`, any press or key putting them away, and `Mark`, how a roll came out, which the journal's rows share), drawn by `ui.table` and heard as `ui.audio`'s `Sting.Dice`, and `ui.look`'s `Dice`; `ui`, `ReRoll`, following the system's dark mode. All of it in `commonMain`, for the JVM and, compiled as a check, Android, but for the `actual`s each platform answers for itself: the desktop's `Speaker` (javax.sound's `SourceDataLine`) and `OpusDecoder` (Concentus) in `jvmMain`, and Android's, not written yet and plainly unimplemented, in `androidMain`. `api` on `reroll-application/port`; Compose, the navigation library and kotlinx-serialization (its routes, in `ui.frame` alone) are its own, and `third-party/concentus` its desktop code's | [UI plan][ui], [U0][u0] |
| `reroll-tools/importer` | built in part (#282, slice 0, `docs/importer-slices.md`): the importer, which turns a book the owner bought into rules files and names no rule system. `importer.page`, `JsRegex`, a pattern in the flavour the book's parsers are written in, compiled to match what it matches there (its spaces, line ends, letters under `i`, braces and empty classes) and replacing the first match or every one as its `g` flag says, and (slice 2) `blocksOf`, a saved page read into its title and `Block`s by its tags alone, with `decodeEntities`, `tableMarkdown` and `render`; `importer.library` (slice 3), the page cut into its library (`buildLibrary`, `kindOf`, `wordCount`, `slugOf`, `writeLibrary`) and a page made again from a library (`libraryHtml`); `importer.draft` (slice 4), a draft's file, the `ImportSystem` seam a rule system fills, and `importParsed`, and (slice 24) `runJob`, a `ModelJob` asked of a model in up to three attempts, each answer checked and its `JobReview` asked; `importer.model` (slice 24), the `ModelClient` port, its `ModelRequest`, `ModelResponse` and `ModelFailure`, and `LlamaClient`, a llama-server on this machine (`isLoopbackUrl`) asked through its chat completions; `importer.approve` (slice 5), the three-way merge (`mergeEntry`, `same`) and (slice 6) `approveImport`, drafts and rules files read back through `importer.yaml`'s `readYamlValue` (snakeyaml-engine-kmp) and a merged entry written in place by `rewriteEntry`; `importer.picture` (slice 12), the pictures converted to WebP and battle maps cropped (`convertBooks`), its encoder behind `PictureCodec` (`CwebpCodec`); `importer.rulings` (slice 8), what each ruling names and rules on and the index of rulings beside the sections they rule on (`mentions`, `subjectsOf`, `rulingIndex`, `rulingsJson`), over `reroll-adapters/output/content-yaml`'s library coverage, which it depends on; `importer.world` (slice 11), the world entities a book's headings should have, drafted from coverage's verdicts (`draftWorld`, `WorldDraft`, `WorldEntry`, `isLore`); `importer.value`, `Value`, what a file holds, a mapping's names in the order its writers list them, and `numberText`; `importer.json`, `jsonText`, the JSON a library's index and the glossary are written as, `jsonLine`, a value on one line as a model's request sends it, and `jsonValue`, a model's answer read as strict JSON (kotlinx-serialization-json); `importer.yaml` (slice 1), `yamlText`, a value printed as the drafts and rules files are, with its `YamlContext`, the string styles and the folding. A tool: it never ships, and no other layer may depend on it. It may name a serialization library (the drafts it reads back, a model's replies) | [importer plan][importer] |
| `reroll-tools/importer-dnd` | built in part (#282, slice 0): `importer.dnd`, the importer's command line over D&D (`ImportCommandLine`, its `ImportCommand`s, its options and `--books`; `library` ported with D&D's `libraryKindOf`, `srd` (the SRD 5.2.1's book library from its text, `importer.dnd.srd`), `approve` (ending with `reroll-app/installed`'s `dndCheck`), `webp`, `extract` (D&D's `spellTextFromHtml`) and `split` (D&D's `splitSpells` and `parseDuration`), D&D's entry check `DndImportSystem` (`DndFiles.entry` over `content-yaml`'s `readYaml`), and (slice 11) `world`, the world step (`writeWorld` over `reroll-app/installed`'s D&D library coverage and `importer.world`'s `draftWorld`, D&D's text kinds `WORLD_TEXT_KINDS`); `./gradlew -q :reroll-tools:importer-dnd:import --args="<command> …"`). Depends on `reroll-tools/importer` | [importer plan][importer] |
| `reroll-tools/fidelity` | built in part: `fidelity`, the books' fidelity tools over `reroll-app/installed`'s D&D library coverage: `headingsJson`, every library heading with its body, its verdict and the entities it is linked to, and every entity's library headings, as one line of JSON for the text check (`HeadingsCommandLine`, `./gradlew -q :reroll-tools:fidelity:headings --args="<out.json>"`); `fidelity.readaloud`, a book's read-aloud boxes copied into an adventure's `scenes.yaml` in place (`readAloudText`, `fillScenes`, `ReadAloudCommandLine`, `./gradlew -q :reroll-tools:fidelity:readAloud --args="<book.html> <scenes.yaml> <map.json>"`). Depends on `reroll-app/installed` and `reroll-tools/importer` | #240 |
| `reroll-tools/notices` | built: `notices`, `THIRD_PARTY_NOTICES.md`, the third-party work the archives carry, its licence texts (each once, with every work that carries it) and every bundled file's credit from the `credits.json` beside it, and every narration clip of the shipped adventures (`narrationClips`, #321), read with `reroll-app/installed`'s YAML reader (`thirdPartyNotices`, `NoticesCommandLine`: `./gradlew :reroll-tools:notices:notices` writes it, `checkNotices`, part of `check`, fails when it is stale). Depends on `reroll-app/installed` | #240 |
| `third-party/concentus` | built (U5): Concentus, a BSD-licensed Java port of libopus, vendored unchanged from its upstream source at the commit its README pins, with its licence; a plain Java library the UI's desktop code decodes Opus with. Outside the hexagon: it names nothing of ours | [UI plan][ui] |
| `reroll-app/desktop` | built (U2): `desktop`, the window (`main`, 1280 by 800, titled Re-roll, asking before it closes over a run not kept, U3) and `Desktop`, the UI's use cases wired over the shipped D&D adventures and any books beside them (`shippedAdventures`, through `reroll-app/installed`'s `dndAdventures` over `CONTENT_ROOTS`, U10b; `./gradlew :reroll-app:desktop:run` hands it the checkout), `FilePictureSource` and `FileSaveStore` in `savesFolder` (U3), each run from `RandomSeeds`; `./gradlew :reroll-app:desktop:run`. U6: its archives (Compose's packaging, `plugins/adventures` and `plugins/rules/srd52` and `THIRD_PARTY_NOTICES.md` bundled as its resources since U10b, and `THIRD_PARTY_LIBRARIES.md`, the Maven libraries on its runtime classpath with their POMs' licences, written by its `notices` task and held current by `checkNotices`, part of `check`, never the d6 packs) and `updatesOf`, the update use cases over `GitHubReleases` and `ThisComputer`, the application's `ThisMachine`, for an installed copy whose launcher tells its version and a build with the release key. U11a: the player's content folder (`playersFolder`, made with its folders if missing) as an installed game's `books` root, and `DesktopFolder`, the application's `ContentFolder`. It depends on no fixture; the only module with desktop code | [UI plan][ui], [U2][u2], [U10b in detail][u10b] |

Where the plugin rules live (manifests, selection, replacements, the reference check) is
[#241](https://github.com/yonatankarp/re-roll/issues/241): built in `reroll-domain/kernel` on the recommendation; the other
choice is a `reroll-domain/library` module.

**Plugins are content only** (the owner, 2026-12-07). A rule system is written by us in Kotlin and built into the app:
the modules under `reroll-plugins/` (today `reroll-plugins/dnd`) and their adapters are part of the game, compiled with it, and the
layer keeps its name. What an outsider adds is content: adventures, rules data, art and narration, in the plugin folders
that `reroll-adapters/output/content-yaml` scans. Content may later be loaded at run time, for example from a server, through a
content adapter of its own (a package index, a signature check, an offline cache and a check of the SDK range), behind
the same `ContentSource` port. So the public, versioned surface for outsiders is the content format: the manifests, the
SDK version range and the content schemas. It is not a Kotlin API. The rule-system seams (`GameSystem`, `SystemFiles`,
`SystemRecords`, and the UI's views to come) stay internal, and may change with any slice.

The built modules only, generated from the same import data as the baseline (section 3.7): each layer's boundary
holds its modules, each module's boundary its packages and the edges between them, and one arrow joins each pair of
modules that depend on each other. `reroll-tools/architecture` names the layers and modules in its settings
(section 5).

<!-- generated: components -->
```mermaid
flowchart BT
    subgraph layer_reroll_adapters["reroll-adapters"]
        subgraph module_reroll_adapters_input_blackbox["The black box: a case's commands played, and play with no window — reroll-adapters/input/blackbox"]
            package_blackbox["blackbox"]
        end
        subgraph module_reroll_adapters_input_bot["The random bot — reroll-adapters/input/bot"]
            package_bot["bot"]
        end
        subgraph module_reroll_adapters_input_ui_compose["The Compose UI: the look, the frame and the screens — reroll-adapters/input/ui-compose"]
            package_ui["ui"]
            package_ui_audio["audio"]
            package_ui_board["board"]
            package_ui_creation["creation"]
            package_ui_dice["dice"]
            package_ui_frame["frame"]
            package_ui_library["library"]
            package_ui_look["look"]
            package_ui_moment["moment"]
            package_ui_preferences["preferences"]
            package_ui_print["print"]
            package_ui_saves["saves"]
            package_ui_sheet["sheet"]
            package_ui_shelf["shelf"]
            package_ui_store["store"]
            package_ui_table["table"]
            package_ui_update["update"]
            package_ui --> package_ui_audio
            package_ui --> package_ui_frame
            package_ui --> package_ui_library
            package_ui --> package_ui_look
            package_ui --> package_ui_preferences
            package_ui --> package_ui_print
            package_ui --> package_ui_saves
            package_ui --> package_ui_shelf
            package_ui --> package_ui_store
            package_ui --> package_ui_table
            package_ui --> package_ui_update
            package_ui_audio --> package_ui_dice
            package_ui_audio --> package_ui_look
            package_ui_board --> package_ui_dice
            package_ui_board --> package_ui_look
            package_ui_creation --> package_ui_frame
            package_ui_creation --> package_ui_look
            package_ui_creation --> package_ui_sheet
            package_ui_dice --> package_ui_look
            package_ui_frame --> package_ui_audio
            package_ui_frame --> package_ui_look
            package_ui_library --> package_ui_frame
            package_ui_library --> package_ui_look
            package_ui_moment --> package_ui_creation
            package_ui_moment --> package_ui_frame
            package_ui_moment --> package_ui_look
            package_ui_moment --> package_ui_sheet
            package_ui_preferences --> package_ui_audio
            package_ui_preferences --> package_ui_frame
            package_ui_print --> package_ui_frame
            package_ui_print --> package_ui_look
            package_ui_saves --> package_ui_frame
            package_ui_saves --> package_ui_look
            package_ui_sheet --> package_ui_dice
            package_ui_sheet --> package_ui_frame
            package_ui_sheet --> package_ui_look
            package_ui_shelf --> package_ui_frame
            package_ui_shelf --> package_ui_look
            package_ui_shelf --> package_ui_saves
            package_ui_store --> package_ui_creation
            package_ui_store --> package_ui_frame
            package_ui_store --> package_ui_look
            package_ui_table --> package_ui_audio
            package_ui_table --> package_ui_board
            package_ui_table --> package_ui_creation
            package_ui_table --> package_ui_dice
            package_ui_table --> package_ui_frame
            package_ui_table --> package_ui_library
            package_ui_table --> package_ui_look
            package_ui_table --> package_ui_moment
            package_ui_table --> package_ui_print
            package_ui_table --> package_ui_sheet
            package_ui_update --> package_ui_frame
            package_ui_update --> package_ui_look
        end
        subgraph module_reroll_adapters_output_content_yaml["Plugins read from YAML files — reroll-adapters/output/content-yaml"]
            package_yaml_adventure["adventure"]
            package_yaml_art["art"]
            package_yaml_check["check"]
            package_yaml_content["content"]
            package_yaml_document["document"]
            package_yaml_install["install"]
            package_yaml_library["library"]
            package_yaml_plugin["plugin"]
            package_yaml_run["run"]
            package_yaml_sound["sound"]
            package_yaml_system["system"]
            package_yaml_adventure --> package_yaml_library
            package_yaml_adventure --> package_yaml_plugin
            package_yaml_art --> package_yaml_plugin
            package_yaml_check --> package_yaml_adventure
            package_yaml_check --> package_yaml_art
            package_yaml_check --> package_yaml_content
            package_yaml_check --> package_yaml_library
            package_yaml_check --> package_yaml_plugin
            package_yaml_check --> package_yaml_run
            package_yaml_check --> package_yaml_system
            package_yaml_content --> package_yaml_adventure
            package_yaml_content --> package_yaml_art
            package_yaml_content --> package_yaml_library
            package_yaml_content --> package_yaml_plugin
            package_yaml_install --> package_yaml_plugin
            package_yaml_library --> package_yaml_plugin
            package_yaml_library --> package_yaml_system
            package_yaml_run --> package_yaml_adventure
            package_yaml_run --> package_yaml_art
            package_yaml_run --> package_yaml_content
            package_yaml_run --> package_yaml_plugin
            package_yaml_sound --> package_yaml_plugin
            package_yaml_system --> package_yaml_plugin
        end
        subgraph module_reroll_adapters_output_dnd_files["The D&D rule system's files and saves — reroll-adapters/output/dnd-files"]
            package_dnd_rulebook["rulebook"]
            package_dnd_save["save"]
            package_dnd_yaml["yaml"]
            package_dnd_rulebook --> package_dnd_yaml
        end
        subgraph module_reroll_adapters_output_dnd_view["What the D&D rule system shows of its runs — reroll-adapters/output/dnd-view"]
            package_dnd_view["view"]
            package_dnd_view_board["view.board"]
            package_dnd_view_card["view.card"]
            package_dnd_view_choice["view.choice"]
            package_dnd_view_creation["view.creation"]
            package_dnd_view_cue["view.cue"]
            package_dnd_view_ending["view.ending"]
            package_dnd_view_line["view.line"]
            package_dnd_view_rest["view.rest"]
            package_dnd_view_roll["view.roll"]
            package_dnd_view_sheet["view.sheet"]
            package_dnd_view_shop["view.shop"]
            package_dnd_view_words["view.words"]
            package_dnd_view --> package_dnd_view_board
            package_dnd_view --> package_dnd_view_card
            package_dnd_view --> package_dnd_view_choice
            package_dnd_view --> package_dnd_view_creation
            package_dnd_view --> package_dnd_view_cue
            package_dnd_view --> package_dnd_view_ending
            package_dnd_view --> package_dnd_view_line
            package_dnd_view --> package_dnd_view_rest
            package_dnd_view --> package_dnd_view_roll
            package_dnd_view --> package_dnd_view_sheet
            package_dnd_view --> package_dnd_view_shop
            package_dnd_view --> package_dnd_view_words
            package_dnd_view_board --> package_dnd_view_choice
            package_dnd_view_board --> package_dnd_view_sheet
            package_dnd_view_board --> package_dnd_view_words
            package_dnd_view_card --> package_dnd_view_creation
            package_dnd_view_card --> package_dnd_view_words
            package_dnd_view_choice --> package_dnd_view_words
            package_dnd_view_creation --> package_dnd_view_choice
            package_dnd_view_creation --> package_dnd_view_sheet
            package_dnd_view_creation --> package_dnd_view_words
            package_dnd_view_cue --> package_dnd_view_line
            package_dnd_view_cue --> package_dnd_view_words
            package_dnd_view_line --> package_dnd_view_roll
            package_dnd_view_line --> package_dnd_view_words
            package_dnd_view_rest --> package_dnd_view_words
            package_dnd_view_roll --> package_dnd_view_words
            package_dnd_view_sheet --> package_dnd_view_choice
            package_dnd_view_sheet --> package_dnd_view_words
            package_dnd_view_shop --> package_dnd_view_words
        end
        subgraph module_reroll_adapters_output_github_releases["The game's releases on GitHub, for updates — reroll-adapters/output/github-releases"]
            package_github_release["release"]
        end
        subgraph module_reroll_adapters_output_github_store["The stores on GitHub: what they offer, and their tokens kept — reroll-adapters/output/github-store"]
            package_github_store["store"]
        end
        subgraph module_reroll_adapters_output_save["What a save stores, in no encoding — reroll-adapters/output/save"]
            package_save_record["record"]
            package_save_run["run"]
            package_save_system["system"]
            package_save_run --> package_save_record
            package_save_run --> package_save_system
            package_save_system --> package_save_record
        end
        subgraph module_reroll_adapters_output_save_json["Saves written as JSON files — reroll-adapters/output/save-json"]
            package_json_save["save"]
            package_json_store["store"]
        end
    end
    subgraph layer_reroll_app["reroll-app"]
        subgraph module_reroll_app_desktop["The desktop game: the window and the UI wired — reroll-app/desktop"]
            package_desktop["desktop"]
        end
        subgraph module_reroll_app_headless["The headless harness: d6 wired, the bots' command lines, the black box, play — reroll-app/headless"]
            package_headless["headless"]
            package_headless_replay["replay"]
            package_headless --> package_headless_replay
        end
        subgraph module_reroll_app_installed["The rule systems the game is installed with: the generic line and D&D's — reroll-app/installed"]
            package_installed["installed"]
        end
    end
    subgraph layer_reroll_application["reroll-application"]
        subgraph module_reroll_application_port["The application's ports — reroll-application/port"]
            package_application_port_input_content["port.input.content"]
            package_application_port_input_library["port.input.library"]
            package_application_port_input_picture["port.input.picture"]
            package_application_port_input_play["port.input.play"]
            package_application_port_input_print["port.input.print"]
            package_application_port_input_save["port.input.save"]
            package_application_port_input_shown["port.input.shown"]
            package_application_port_input_sound["port.input.sound"]
            package_application_port_input_store["port.input.store"]
            package_application_port_input_update["port.input.update"]
            package_application_port_output["port.output"]
            package_application_port_input_content --> package_application_port_input_picture
            package_application_port_input_content --> package_application_port_input_play
            package_application_port_input_play --> package_application_port_input_library
            package_application_port_input_play --> package_application_port_input_picture
            package_application_port_input_play --> package_application_port_input_shown
            package_application_port_input_play --> package_application_port_input_sound
            package_application_port_input_print --> package_application_port_input_shown
            package_application_port_input_save --> package_application_port_input_content
            package_application_port_input_save --> package_application_port_input_picture
            package_application_port_input_save --> package_application_port_input_play
            package_application_port_input_shown --> package_application_port_input_picture
            package_application_port_output --> package_application_port_input_content
            package_application_port_output --> package_application_port_input_library
            package_application_port_output --> package_application_port_input_picture
            package_application_port_output --> package_application_port_input_play
            package_application_port_output --> package_application_port_input_save
            package_application_port_output --> package_application_port_input_shown
            package_application_port_output --> package_application_port_input_sound
            package_application_port_output --> package_application_port_input_store
            package_application_port_output --> package_application_port_input_update
        end
        subgraph module_reroll_application_usecase["The use cases — reroll-application/usecase"]
            package_application_usecase["usecase"]
        end
    end
    subgraph layer_reroll_domain["reroll-domain"]
        subgraph module_reroll_domain_kernel["Rule-system seam and shared vocabulary — reroll-domain/kernel"]
            package_kernel_actor["actor"]
            package_kernel_check["check"]
            package_kernel_content["content"]
            package_kernel_decision["decision"]
            package_kernel_dice["dice"]
            package_kernel_encounter["encounter"]
            package_kernel_event["event"]
            package_kernel_frame["frame"]
            package_kernel_library["library"]
            package_kernel_plugin["plugin"]
            package_kernel_selection["selection"]
            package_kernel_system["system"]
            package_kernel_version["version"]
            package_kernel_check --> package_kernel_content
            package_kernel_check --> package_kernel_decision
            package_kernel_check --> package_kernel_event
            package_kernel_check --> package_kernel_frame
            package_kernel_content --> package_kernel_plugin
            package_kernel_decision --> package_kernel_actor
            package_kernel_decision --> package_kernel_frame
            package_kernel_encounter --> package_kernel_content
            package_kernel_event --> package_kernel_actor
            package_kernel_event --> package_kernel_encounter
            package_kernel_library --> package_kernel_content
            package_kernel_library --> package_kernel_plugin
            package_kernel_library --> package_kernel_selection
            package_kernel_plugin --> package_kernel_version
            package_kernel_selection --> package_kernel_plugin
            package_kernel_selection --> package_kernel_system
            package_kernel_selection --> package_kernel_version
            package_kernel_system --> package_kernel_actor
            package_kernel_system --> package_kernel_check
            package_kernel_system --> package_kernel_content
            package_kernel_system --> package_kernel_decision
            package_kernel_system --> package_kernel_dice
            package_kernel_system --> package_kernel_encounter
            package_kernel_system --> package_kernel_event
            package_kernel_system --> package_kernel_frame
            package_kernel_system --> package_kernel_plugin
            package_kernel_system --> package_kernel_version
        end
        subgraph module_reroll_domain_run["A run of the game — reroll-domain/run"]
            package_run_log["log"]
            package_run_start["start"]
            package_run_state["state"]
            package_run_turn["turn"]
            package_run_log --> package_run_start
            package_run_log --> package_run_state
            package_run_log --> package_run_turn
            package_run_start --> package_run_state
            package_run_turn --> package_run_start
            package_run_turn --> package_run_state
        end
        subgraph module_reroll_domain_story["Adventures and scenes — reroll-domain/story"]
            package_story_adventure["adventure"]
            package_story_finding["finding"]
            package_story_frame["frame"]
            package_story_party["party"]
            package_story_scene["scene"]
            package_story_state["state"]
            package_story_adventure --> package_story_finding
            package_story_adventure --> package_story_party
            package_story_adventure --> package_story_scene
            package_story_adventure --> package_story_state
            package_story_finding --> package_story_scene
            package_story_frame --> package_story_adventure
            package_story_frame --> package_story_scene
            package_story_frame --> package_story_state
            package_story_state --> package_story_scene
        end
    end
    subgraph layer_reroll_fixtures["reroll-fixtures"]
        subgraph module_reroll_fixtures_system_d6["The d6 rule system for tests — reroll-fixtures/system-d6"]
            package_fixtures_d6["d6"]
        end
        subgraph module_reroll_fixtures_system_d6_files["The d6 rule system read from YAML, for tests — reroll-fixtures/system-d6-files"]
            package_fixtures_d6_save["d6.save"]
            package_fixtures_d6_view["d6.view"]
            package_fixtures_d6_yaml["d6.yaml"]
        end
        subgraph module_reroll_fixtures_test_kit["The d6 adventures and small fakes several modules' tests share — reroll-fixtures/test-kit"]
            package_fixtures_adventure["adventure"]
            package_fixtures_dice["dice"]
            package_fixtures_play["play"]
            package_fixtures_seed["seed"]
        end
    end
    subgraph layer_reroll_plugins["reroll-plugins"]
        subgraph module_reroll_plugins_dnd["The D&D 5.5e rule system — reroll-plugins/dnd"]
            package_dnd_ability["ability"]
            package_dnd_action["action"]
            package_dnd_character["character"]
            package_dnd_check["check"]
            package_dnd_condition["condition"]
            package_dnd_creature["creature"]
            package_dnd_creature_form["creature.form"]
            package_dnd_creature_size["creature.size"]
            package_dnd_creature_type["creature.type"]
            package_dnd_damage["damage"]
            package_dnd_dice["dice"]
            package_dnd_difficulty["difficulty"]
            package_dnd_disease["disease"]
            package_dnd_encounter["encounter"]
            package_dnd_environment["environment"]
            package_dnd_equipment["equipment"]
            package_dnd_feature["feature"]
            package_dnd_fog["fog"]
            package_dnd_formula["formula"]
            package_dnd_grid["grid"]
            package_dnd_grid_area["grid.area"]
            package_dnd_grid_battlemap["grid.battlemap"]
            package_dnd_grid_ground["grid.ground"]
            package_dnd_health["health"]
            package_dnd_monster["monster"]
            package_dnd_progression["progression"]
            package_dnd_rest["rest"]
            package_dnd_shop["shop"]
            package_dnd_sight["sight"]
            package_dnd_spellcasting["spellcasting"]
            package_dnd_state["state"]
            package_dnd_system["system"]
            package_dnd_treasure["treasure"]
            package_dnd_action --> package_dnd_damage
            package_dnd_action --> package_dnd_spellcasting
            package_dnd_character --> package_dnd_ability
            package_dnd_character --> package_dnd_action
            package_dnd_character --> package_dnd_creature_size
            package_dnd_character --> package_dnd_creature_type
            package_dnd_character --> package_dnd_damage
            package_dnd_character --> package_dnd_dice
            package_dnd_character --> package_dnd_equipment
            package_dnd_character --> package_dnd_feature
            package_dnd_character --> package_dnd_formula
            package_dnd_character --> package_dnd_progression
            package_dnd_character --> package_dnd_spellcasting
            package_dnd_check --> package_dnd_ability
            package_dnd_creature --> package_dnd_ability
            package_dnd_creature --> package_dnd_action
            package_dnd_creature --> package_dnd_formula
            package_dnd_creature --> package_dnd_grid_ground
            package_dnd_creature_type --> package_dnd_ability
            package_dnd_damage --> package_dnd_formula
            package_dnd_disease --> package_dnd_ability
            package_dnd_disease --> package_dnd_check
            package_dnd_disease --> package_dnd_creature_type
            package_dnd_disease --> package_dnd_damage
            package_dnd_disease --> package_dnd_dice
            package_dnd_encounter --> package_dnd_grid_battlemap
            package_dnd_encounter --> package_dnd_treasure
            package_dnd_environment --> package_dnd_ability
            package_dnd_environment --> package_dnd_check
            package_dnd_environment --> package_dnd_damage
            package_dnd_equipment --> package_dnd_ability
            package_dnd_equipment --> package_dnd_damage
            package_dnd_equipment --> package_dnd_dice
            package_dnd_equipment --> package_dnd_formula
            package_dnd_equipment --> package_dnd_grid_ground
            package_dnd_equipment --> package_dnd_spellcasting
            package_dnd_equipment --> package_dnd_treasure
            package_dnd_feature --> package_dnd_ability
            package_dnd_feature --> package_dnd_action
            package_dnd_feature --> package_dnd_condition
            package_dnd_feature --> package_dnd_creature_size
            package_dnd_feature --> package_dnd_damage
            package_dnd_feature --> package_dnd_dice
            package_dnd_feature --> package_dnd_equipment
            package_dnd_feature --> package_dnd_formula
            package_dnd_feature --> package_dnd_grid_ground
            package_dnd_feature --> package_dnd_progression
            package_dnd_feature --> package_dnd_rest
            package_dnd_feature --> package_dnd_spellcasting
            package_dnd_fog --> package_dnd_grid
            package_dnd_fog --> package_dnd_grid_ground
            package_dnd_fog --> package_dnd_sight
            package_dnd_fog --> package_dnd_state
            package_dnd_formula --> package_dnd_ability
            package_dnd_formula --> package_dnd_dice
            package_dnd_formula --> package_dnd_progression
            package_dnd_grid_area --> package_dnd_grid
            package_dnd_grid_battlemap --> package_dnd_ability
            package_dnd_grid_battlemap --> package_dnd_check
            package_dnd_grid_battlemap --> package_dnd_damage
            package_dnd_grid_battlemap --> package_dnd_dice
            package_dnd_grid_battlemap --> package_dnd_grid
            package_dnd_grid_battlemap --> package_dnd_grid_ground
            package_dnd_grid_ground --> package_dnd_creature_size
            package_dnd_grid_ground --> package_dnd_grid
            package_dnd_health --> package_dnd_dice
            package_dnd_monster --> package_dnd_ability
            package_dnd_monster --> package_dnd_action
            package_dnd_monster --> package_dnd_check
            package_dnd_monster --> package_dnd_condition
            package_dnd_monster --> package_dnd_creature
            package_dnd_monster --> package_dnd_creature_size
            package_dnd_monster --> package_dnd_creature_type
            package_dnd_monster --> package_dnd_damage
            package_dnd_monster --> package_dnd_dice
            package_dnd_monster --> package_dnd_feature
            package_dnd_monster --> package_dnd_formula
            package_dnd_monster --> package_dnd_grid_area
            package_dnd_monster --> package_dnd_grid_ground
            package_dnd_monster --> package_dnd_health
            package_dnd_monster --> package_dnd_rest
            package_dnd_monster --> package_dnd_spellcasting
            package_dnd_shop --> package_dnd_equipment
            package_dnd_shop --> package_dnd_treasure
            package_dnd_sight --> package_dnd_condition
            package_dnd_sight --> package_dnd_creature
            package_dnd_sight --> package_dnd_grid
            package_dnd_sight --> package_dnd_grid_ground
            package_dnd_sight --> package_dnd_state
            package_dnd_spellcasting --> package_dnd_ability
            package_dnd_spellcasting --> package_dnd_condition
            package_dnd_spellcasting --> package_dnd_creature_form
            package_dnd_spellcasting --> package_dnd_creature_size
            package_dnd_spellcasting --> package_dnd_creature_type
            package_dnd_spellcasting --> package_dnd_damage
            package_dnd_spellcasting --> package_dnd_dice
            package_dnd_spellcasting --> package_dnd_formula
            package_dnd_spellcasting --> package_dnd_grid_ground
            package_dnd_spellcasting --> package_dnd_progression
            package_dnd_spellcasting --> package_dnd_treasure
            package_dnd_state --> package_dnd_ability
            package_dnd_state --> package_dnd_action
            package_dnd_state --> package_dnd_character
            package_dnd_state --> package_dnd_check
            package_dnd_state --> package_dnd_condition
            package_dnd_state --> package_dnd_creature_form
            package_dnd_state --> package_dnd_damage
            package_dnd_state --> package_dnd_dice
            package_dnd_state --> package_dnd_difficulty
            package_dnd_state --> package_dnd_encounter
            package_dnd_state --> package_dnd_equipment
            package_dnd_state --> package_dnd_feature
            package_dnd_state --> package_dnd_grid
            package_dnd_state --> package_dnd_grid_battlemap
            package_dnd_state --> package_dnd_grid_ground
            package_dnd_state --> package_dnd_health
            package_dnd_state --> package_dnd_monster
            package_dnd_state --> package_dnd_progression
            package_dnd_state --> package_dnd_rest
            package_dnd_state --> package_dnd_shop
            package_dnd_state --> package_dnd_spellcasting
            package_dnd_state --> package_dnd_treasure
            package_dnd_system --> package_dnd_ability
            package_dnd_system --> package_dnd_action
            package_dnd_system --> package_dnd_character
            package_dnd_system --> package_dnd_check
            package_dnd_system --> package_dnd_condition
            package_dnd_system --> package_dnd_creature
            package_dnd_system --> package_dnd_creature_form
            package_dnd_system --> package_dnd_creature_size
            package_dnd_system --> package_dnd_creature_type
            package_dnd_system --> package_dnd_damage
            package_dnd_system --> package_dnd_dice
            package_dnd_system --> package_dnd_difficulty
            package_dnd_system --> package_dnd_disease
            package_dnd_system --> package_dnd_encounter
            package_dnd_system --> package_dnd_environment
            package_dnd_system --> package_dnd_equipment
            package_dnd_system --> package_dnd_feature
            package_dnd_system --> package_dnd_fog
            package_dnd_system --> package_dnd_formula
            package_dnd_system --> package_dnd_grid
            package_dnd_system --> package_dnd_grid_area
            package_dnd_system --> package_dnd_grid_battlemap
            package_dnd_system --> package_dnd_grid_ground
            package_dnd_system --> package_dnd_health
            package_dnd_system --> package_dnd_monster
            package_dnd_system --> package_dnd_progression
            package_dnd_system --> package_dnd_rest
            package_dnd_system --> package_dnd_shop
            package_dnd_system --> package_dnd_sight
            package_dnd_system --> package_dnd_spellcasting
            package_dnd_system --> package_dnd_state
            package_dnd_system --> package_dnd_treasure
        end
    end
    subgraph layer_reroll_tools["reroll-tools"]
        subgraph module_reroll_tools_cli["reroll-tools/cli"]
            package_tools["tools"]
            package_tools_narration["narration"]
            package_tools_store["store"]
            package_tools_narration --> package_tools
            package_tools_narration --> package_tools_store
            package_tools_store --> package_tools
        end
        subgraph module_reroll_tools_fidelity["The books' tools: the library headings for the text check, read-aloud copied into scenes — reroll-tools/fidelity"]
            package_fidelity["fidelity"]
            package_fidelity_readaloud["readaloud"]
        end
        subgraph module_reroll_tools_importer["The importer, naming no rule system: its pattern flavour and its writers — reroll-tools/importer"]
            package_importer_approve["approve"]
            package_importer_draft["draft"]
            package_importer_glossary["glossary"]
            package_importer_json["json"]
            package_importer_library["library"]
            package_importer_model["model"]
            package_importer_page["page"]
            package_importer_picture["picture"]
            package_importer_rulings["rulings"]
            package_importer_value["value"]
            package_importer_world["world"]
            package_importer_yaml["yaml"]
            package_importer_approve --> package_importer_draft
            package_importer_approve --> package_importer_page
            package_importer_approve --> package_importer_value
            package_importer_approve --> package_importer_yaml
            package_importer_draft --> package_importer_json
            package_importer_draft --> package_importer_model
            package_importer_draft --> package_importer_page
            package_importer_draft --> package_importer_value
            package_importer_draft --> package_importer_yaml
            package_importer_glossary --> package_importer_json
            package_importer_glossary --> package_importer_page
            package_importer_glossary --> package_importer_value
            package_importer_glossary --> package_importer_yaml
            package_importer_json --> package_importer_page
            package_importer_json --> package_importer_value
            package_importer_library --> package_importer_json
            package_importer_library --> package_importer_page
            package_importer_library --> package_importer_value
            package_importer_model --> package_importer_json
            package_importer_model --> package_importer_value
            package_importer_picture --> package_importer_page
            package_importer_picture --> package_importer_value
            package_importer_picture --> package_importer_yaml
            package_importer_rulings --> package_importer_json
            package_importer_rulings --> package_importer_page
            package_importer_rulings --> package_importer_value
            package_importer_world --> package_importer_page
            package_importer_world --> package_importer_value
            package_importer_yaml --> package_importer_json
            package_importer_yaml --> package_importer_page
            package_importer_yaml --> package_importer_value
        end
        subgraph module_reroll_tools_importer_dnd["The importer for D&D and its command line — reroll-tools/importer-dnd"]
            package_importer_dnd["dnd"]
            package_importer_dnd_srd["dnd.srd"]
            package_importer_dnd --> package_importer_dnd_srd
        end
        subgraph module_reroll_tools_notices["The third-party notices the installers carry, written and checked — reroll-tools/notices"]
            package_notices["notices"]
        end
    end
    subgraph layer_third_party["third-party"]
        subgraph module_third_party_concentus["third-party/concentus"]
        end
    end
    module_reroll_adapters_input_blackbox --> module_reroll_application_port
    module_reroll_adapters_input_blackbox --> module_reroll_domain_kernel
    module_reroll_adapters_input_blackbox --> module_reroll_domain_run
    module_reroll_adapters_input_blackbox --> module_reroll_domain_story
    module_reroll_adapters_input_bot --> module_reroll_application_port
    module_reroll_adapters_input_bot --> module_reroll_domain_kernel
    module_reroll_adapters_input_bot --> module_reroll_domain_run
    module_reroll_adapters_input_bot --> module_reroll_domain_story
    module_reroll_adapters_input_ui_compose --> module_reroll_application_port
    module_reroll_adapters_input_ui_compose --> module_reroll_domain_kernel
    module_reroll_adapters_input_ui_compose --> module_reroll_domain_run
    module_reroll_adapters_input_ui_compose --> module_reroll_domain_story
    module_reroll_adapters_output_content_yaml --> module_reroll_application_port
    module_reroll_adapters_output_content_yaml --> module_reroll_domain_kernel
    module_reroll_adapters_output_content_yaml --> module_reroll_domain_story
    module_reroll_adapters_output_dnd_files --> module_reroll_adapters_output_content_yaml
    module_reroll_adapters_output_dnd_files --> module_reroll_adapters_output_save
    module_reroll_adapters_output_dnd_files --> module_reroll_domain_kernel
    module_reroll_adapters_output_dnd_files --> module_reroll_domain_story
    module_reroll_adapters_output_dnd_files --> module_reroll_plugins_dnd
    module_reroll_adapters_output_dnd_view --> module_reroll_application_port
    module_reroll_adapters_output_dnd_view --> module_reroll_domain_kernel
    module_reroll_adapters_output_dnd_view --> module_reroll_domain_run
    module_reroll_adapters_output_dnd_view --> module_reroll_plugins_dnd
    module_reroll_adapters_output_github_releases --> module_reroll_application_port
    module_reroll_adapters_output_github_releases --> module_reroll_domain_kernel
    module_reroll_adapters_output_github_store --> module_reroll_application_port
    module_reroll_adapters_output_github_store --> module_reroll_domain_kernel
    module_reroll_adapters_output_save --> module_reroll_application_port
    module_reroll_adapters_output_save --> module_reroll_domain_kernel
    module_reroll_adapters_output_save --> module_reroll_domain_run
    module_reroll_adapters_output_save --> module_reroll_domain_story
    module_reroll_adapters_output_save_json --> module_reroll_adapters_output_save
    module_reroll_adapters_output_save_json --> module_reroll_application_port
    module_reroll_adapters_output_save_json --> module_reroll_domain_kernel
    module_reroll_adapters_output_save_json --> module_reroll_domain_run
    module_reroll_app_desktop --> module_reroll_adapters_input_ui_compose
    module_reroll_app_desktop --> module_reroll_adapters_output_content_yaml
    module_reroll_app_desktop --> module_reroll_adapters_output_github_releases
    module_reroll_app_desktop --> module_reroll_adapters_output_github_store
    module_reroll_app_desktop --> module_reroll_adapters_output_save_json
    module_reroll_app_desktop --> module_reroll_app_installed
    module_reroll_app_desktop --> module_reroll_application_port
    module_reroll_app_desktop --> module_reroll_application_usecase
    module_reroll_app_desktop --> module_reroll_domain_kernel
    module_reroll_app_desktop --> module_reroll_domain_run
    module_reroll_app_headless --> module_reroll_adapters_input_blackbox
    module_reroll_app_headless --> module_reroll_adapters_input_bot
    module_reroll_app_headless --> module_reroll_adapters_output_content_yaml
    module_reroll_app_headless --> module_reroll_adapters_output_save_json
    module_reroll_app_headless --> module_reroll_app_installed
    module_reroll_app_headless --> module_reroll_application_port
    module_reroll_app_headless --> module_reroll_application_usecase
    module_reroll_app_headless --> module_reroll_domain_kernel
    module_reroll_app_headless --> module_reroll_domain_run
    module_reroll_app_headless --> module_reroll_domain_story
    module_reroll_app_headless --> module_reroll_fixtures_system_d6
    module_reroll_app_headless --> module_reroll_fixtures_system_d6_files
    module_reroll_app_installed --> module_reroll_adapters_output_content_yaml
    module_reroll_app_installed --> module_reroll_adapters_output_dnd_files
    module_reroll_app_installed --> module_reroll_adapters_output_dnd_view
    module_reroll_app_installed --> module_reroll_adapters_output_save
    module_reroll_app_installed --> module_reroll_adapters_output_save_json
    module_reroll_app_installed --> module_reroll_application_port
    module_reroll_app_installed --> module_reroll_application_usecase
    module_reroll_app_installed --> module_reroll_domain_kernel
    module_reroll_app_installed --> module_reroll_domain_story
    module_reroll_app_installed --> module_reroll_plugins_dnd
    module_reroll_application_port --> module_reroll_domain_kernel
    module_reroll_application_port --> module_reroll_domain_run
    module_reroll_application_port --> module_reroll_domain_story
    module_reroll_application_usecase --> module_reroll_application_port
    module_reroll_application_usecase --> module_reroll_domain_kernel
    module_reroll_application_usecase --> module_reroll_domain_run
    module_reroll_application_usecase --> module_reroll_domain_story
    module_reroll_domain_run --> module_reroll_domain_kernel
    module_reroll_domain_run --> module_reroll_domain_story
    module_reroll_domain_story --> module_reroll_domain_kernel
    module_reroll_fixtures_system_d6 --> module_reroll_domain_kernel
    module_reroll_fixtures_system_d6_files --> module_reroll_adapters_output_content_yaml
    module_reroll_fixtures_system_d6_files --> module_reroll_adapters_output_save
    module_reroll_fixtures_system_d6_files --> module_reroll_application_port
    module_reroll_fixtures_system_d6_files --> module_reroll_domain_kernel
    module_reroll_fixtures_system_d6_files --> module_reroll_domain_run
    module_reroll_fixtures_system_d6_files --> module_reroll_fixtures_system_d6
    module_reroll_fixtures_test_kit --> module_reroll_application_port
    module_reroll_fixtures_test_kit --> module_reroll_domain_kernel
    module_reroll_fixtures_test_kit --> module_reroll_domain_run
    module_reroll_fixtures_test_kit --> module_reroll_domain_story
    module_reroll_fixtures_test_kit --> module_reroll_fixtures_system_d6
    module_reroll_plugins_dnd --> module_reroll_domain_kernel
    module_reroll_tools_cli --> module_reroll_adapters_output_content_yaml
    module_reroll_tools_fidelity --> module_reroll_adapters_output_content_yaml
    module_reroll_tools_fidelity --> module_reroll_app_installed
    module_reroll_tools_fidelity --> module_reroll_tools_importer
    module_reroll_tools_importer --> module_reroll_adapters_output_content_yaml
    module_reroll_tools_importer --> module_reroll_application_port
    module_reroll_tools_importer --> module_reroll_domain_kernel
    module_reroll_tools_importer_dnd --> module_reroll_adapters_output_content_yaml
    module_reroll_tools_importer_dnd --> module_reroll_adapters_output_dnd_files
    module_reroll_tools_importer_dnd --> module_reroll_app_installed
    module_reroll_tools_importer_dnd --> module_reroll_domain_kernel
    module_reroll_tools_importer_dnd --> module_reroll_plugins_dnd
    module_reroll_tools_importer_dnd --> module_reroll_tools_importer
    module_reroll_tools_notices --> module_reroll_adapters_output_content_yaml
```
<!-- end generated: components -->

### 3.1 How the built graph is derived

The built edges are not drawn from memory. `reroll-tools/architecture` reads every Kotlin file under a
`src/<target>Main/` source set of each module in `settings.gradle.kts`, takes each file's `package` line and
every name under `com.yonatankarp.reroll` it mentions outside a comment (its imports, and any fully qualified name in
code), and maps the name to the longest package declared by a main file; that package's module is the target
module. Same-package references need no import and give no edge. Test source sets are not read. A cycle between
packages or between modules fails the generator and `./gradlew check`. The use cases are a module of their own,
`reroll-application/usecase`, on which no adapter's build file depends, so the compiler keeps an adapter to the ports; the
generator checks it again from the code, a second check that fails when a package of an adapter (a module under
`reroll-adapters/`) refers to a package of the `reroll-application/usecase` module. A third fails when the main code of any module
but `reroll-adapters/output/content-yaml`, `reroll-adapters/output/save-json`, `reroll-adapters/input/bot` (whose command line writes
its report as JSON) and `reroll-adapters/input/ui-compose` (whose navigation library knows each screen by a `@Serializable`
route, since U0) names a serialization library, kotlinx-serialization or snakeyaml: the build files keep it off
`reroll-adapters/output/save` and every rule system's save code, and this says so again of the code as written (slice 32's
validator round). Two more refuse an edge by where its modules sit: a package of a rule system (a module under
`reroll-plugins/`) that refers to a package of any module but its own and `reroll-domain/kernel`, and a package of any module but
`reroll-adapters/output/save-json` itself and a composition root (a module under `reroll-app/`) that refers to a package of
`reroll-adapters/output/save-json`, which only a root wires (the D&D track's review, in U0's fix round). Three more keep the UI, `reroll-adapters/input/ui-compose`, to its place (U0's fix round): it may name
kotlinx-serialization only in `ui.frame`, where its routes are declared; a package of it may refer to no package of
ours but its own, the application's driving ports (`application.port.input`) and the packages those refer to, since
`reroll-application/port` hands `reroll-domain/run` on as an `api` and the compiler would let it name a run's state; and it may not
name the desktop's Java (`java.awt`, `java.applet`, `java.desktop`, `javax.swing`, `javax.sound`, `javax.imageio`,
`javax.print`) or `java.io.File` and `java.util.prefs`, which Android has and iOS has not. The result is the
baseline in section 3.7,
which `check` compares with the code.

The package diagrams of sections 3.2 to 3.6 are drawn by hand from that baseline, at the sha or slice in their headings.

### 3.2 `reroll-domain/kernel`: packages (built, `e226e90`)

```mermaid
flowchart BT
    kernel_actor["kernel.actor<br/>package · built<br/>who acts: ActorId"]
    kernel_version["kernel.version<br/>package · built<br/>versions and caret ranges"]
    kernel_dice["kernel.dice<br/>package · built<br/>seeded dice and their state"]
    kernel_frame["kernel.frame<br/>package · built<br/>work waiting on the stack: Frame, SystemFrame"]
    kernel_plugin["kernel.plugin<br/>package · built<br/>plugin ids, manifests, requirements"]
    kernel_content["kernel.content<br/>package · built<br/>content ids, entries, kinds, issues"]
    kernel_encounter["kernel.encounter<br/>package · built<br/>an encounter, its options and outcomes"]
    kernel_event["kernel.event<br/>package · built<br/>narrative events, a system's events, occurrences"]
    kernel_decision["kernel.decision<br/>package · built<br/>decisions, options, resumes, what comes next"]
    kernel_check["kernel.check<br/>package · built<br/>checks, outcomes, a check's result"]
    kernel_system["kernel.system<br/>package · built<br/>the seam: GameSystem, its definition, setup, settings"]
    kernel_selection["kernel.selection<br/>package · built<br/>choosing a run's plugins"]
    kernel_library["kernel.library<br/>package · built<br/>a run's content after replacements and references"]

    kernel_check --> kernel_decision
    kernel_check --> kernel_event
    kernel_check --> kernel_frame
    kernel_content --> kernel_plugin
    kernel_decision --> kernel_actor
    kernel_decision --> kernel_frame
    kernel_encounter --> kernel_content
    kernel_event --> kernel_actor
    kernel_event --> kernel_encounter
    kernel_library --> kernel_content
    kernel_library --> kernel_plugin
    kernel_library --> kernel_selection
    kernel_plugin --> kernel_version
    kernel_selection --> kernel_plugin
    kernel_selection --> kernel_system
    kernel_selection --> kernel_version
    kernel_system --> kernel_actor
    kernel_system --> kernel_check
    kernel_system --> kernel_content
    kernel_system --> kernel_decision
    kernel_system --> kernel_dice
    kernel_system --> kernel_encounter
    kernel_system --> kernel_event
    kernel_system --> kernel_frame
    kernel_system --> kernel_plugin
    kernel_system --> kernel_version
```

### 3.3 `reroll-domain/story`: packages (built, `e226e90`)

```mermaid
flowchart BT
    story_scene["story.scene<br/>package · built<br/>what an adventure is written in: scenes, choices, clocks, effects, the Rules port"]
    story_state["story.state<br/>package · built<br/>StoryState, StoryEvent, how a story ends"]
    story_finding["story.finding<br/>package · built<br/>what is wrong with an adventure, typed"]
    story_party["story.party<br/>package · built<br/>the companions who set out with the player"]
    story_adventure["story.adventure<br/>package · built<br/>the Adventure aggregate and the checks Adventure.of runs"]
    story_frame["story.frame<br/>package · built<br/>story frames, running one, the offer, the opening"]

    story_adventure --> story_finding
    story_adventure --> story_party
    story_adventure --> story_scene
    story_adventure --> story_state
    story_finding --> story_scene
    story_frame --> story_adventure
    story_frame --> story_scene
    story_frame --> story_state
    story_state --> story_scene
```

What each story package imports from the kernel (built, `e226e90`):

| Package | Kernel packages it imports |
|---|---|
| `story.adventure` | `kernel.check`, `kernel.content`, `kernel.encounter`, `kernel.system` |
| `story.finding` | `kernel.check`, `kernel.encounter` |
| `story.frame` | `kernel.actor`, `kernel.check`, `kernel.decision`, `kernel.dice`, `kernel.encounter`, `kernel.frame`, `kernel.system` |
| `story.party` | `kernel.actor`, `kernel.dice` |
| `story.scene` | `kernel.check`, `kernel.content`, `kernel.dice`, `kernel.encounter`, `kernel.system` |
| `story.state` | `kernel.check`, `kernel.encounter`, `kernel.event` |

### 3.4 `reroll-fixtures/system-d6`: packages (built, `e226e90`)

One package, `fixtures.d6` (the d6 rule system: its state, checks, frames, effect, predicate, event and resume). It
imports `kernel.actor`, `kernel.check`, `kernel.content`, `kernel.decision`, `kernel.dice`, `kernel.encounter`,
`kernel.event`, `kernel.frame`, `kernel.plugin`, `kernel.system`, `kernel.version`.

### 3.4.1 `reroll-fixtures/system-d6-files`: packages (built, slices 27 and 28)

Two packages, neither reading the other. `fixtures.d6.yaml`: `D6Files`, the one object that is d6's `SystemFiles` and
`StoryFiles`, which reads d6's maps with the YAML adapter's reader kit (`yaml.system`). It imports `fixtures.d6`,
`kernel.content`, `kernel.encounter`, `yaml.plugin`, `yaml.system`, `yaml.content` and `yaml.adventure`. `fixtures.d6.save`
(slice 28, slice 32): `D6Records`, d6's `SystemRecords`. It imports `fixtures.d6`, `save.record`, `save.system`,
`kernel.actor`, `kernel.content`, `kernel.encounter` and `kernel.plugin`, and no JSON.

### 3.4.2 `reroll-fixtures/test-kit`: packages (built)

Four packages, none reading another. `fixtures.adventure`: the haunted house, the goblin ambush and the echoing hall,
built through story's `Adventure.of`; it imports `fixtures.d6`, `kernel.check`, `kernel.content`, `kernel.encounter`,
`kernel.system`, `story.adventure`, `story.party` and `story.scene`. `fixtures.seed`: `SeedsAfter`, numbered seeds,
a `SeedSource`. `fixtures.play`: `Answering`, an `AnswerDecision` that answers by the session itself, opting in to `PlaysTheRun` as a fake for tests may. `fixtures.dice`:
`Rolls`, dice that always give one roll and record what they are asked.

### 3.5 `reroll-plugins/dnd`: packages (built on `claude/kotlin-dnd-rules`, D19c, D21a, D21c, D21d, D22, D23, D24a and D28a)

```mermaid
flowchart BT
    dnd_ability["dnd.ability<br/>package · built<br/>abilities, scores, skills"]
    dnd_dice["dnd.dice<br/>package · built<br/>dice expressions, the d20 roll and its faces, advantage"]
    dnd_formula["dnd.formula<br/>package · built<br/>formulas and amounts"]
    dnd_damage["dnd.damage<br/>package · built<br/>damage, its types, what a creature does with it"]
    dnd_progression["dnd.progression<br/>package · built<br/>level and XP"]
    dnd_spellcasting["dnd.spellcasting<br/>package · built<br/>spells, slots, cantrip tiers"]
    dnd_action["dnd.action<br/>package · built<br/>attacks and known actions"]
    dnd_equipment["dnd.equipment<br/>package · built<br/>weapons, armour, shields, Armor Class, items"]
    dnd_feature["dnd.feature<br/>package · built<br/>features, feats, passives, uses"]
    dnd_character["dnd.character<br/>package · built<br/>classes, subclasses, species, backgrounds, a build"]
    dnd_creature["dnd.creature<br/>package · built<br/>a creature's statistics and senses"]
    dnd_monster["dnd.monster<br/>package · built<br/>monsters and multiattack"]
    dnd_grid["dnd.grid<br/>package · built<br/>squares, the grid's size, directions"]
    dnd_grid_ground["dnd.grid.ground<br/>package · built<br/>walls, terrain, reach, cover, light, the long jump"]
    dnd_grid_area["dnd.grid.area<br/>package · built<br/>areas of effect"]
    dnd_grid_battlemap["dnd.grid.battlemap<br/>package · built<br/>the battle map, its picture, placement"]
    dnd_sight["dnd.sight<br/>package · built<br/>what stands between creatures, light, who sees whom; SensesOf"]
    dnd_fog["dnd.fog<br/>package · built<br/>the fog of war: what the party sees, the foes it knows of"]
    dnd_condition["dnd.condition<br/>package · built<br/>conditions"]
    dnd_health["dnd.health<br/>package · built<br/>wounds and death saves"]
    dnd_treasure["dnd.treasure<br/>package · built<br/>coins"]
    dnd_shop["dnd.shop<br/>package · built<br/>a merchant's stock and prices"]
    dnd_rest["dnd.rest<br/>package · built<br/>short and long rests"]
    dnd_difficulty["dnd.difficulty<br/>package · built<br/>the difficulty setting"]
    dnd_check["dnd.check<br/>package · built<br/>a scene's check and its DC"]
    dnd_encounter["dnd.encounter<br/>package · built<br/>an adventure's fight: its monsters, map and loot"]
    dnd_state["dnd.state<br/>package · built<br/>DndState, actors, DndEvent, active effects, attack outcomes"]
    dnd_system["dnd.system<br/>package · built<br/>DndSystem, its Rulebook, frames, effects, predicates, attacks and hits, treasure, potions, shops, rests"]

    dnd_action --> dnd_damage
    dnd_action --> dnd_spellcasting
    dnd_character --> dnd_ability
    dnd_character --> dnd_action
    dnd_character --> dnd_dice
    dnd_character --> dnd_equipment
    dnd_character --> dnd_feature
    dnd_character --> dnd_formula
    dnd_character --> dnd_progression
    dnd_character --> dnd_spellcasting
    dnd_check --> dnd_ability
    dnd_encounter --> dnd_grid_battlemap
    dnd_encounter --> dnd_treasure
    dnd_creature --> dnd_ability
    dnd_creature --> dnd_action
    dnd_creature --> dnd_formula
    dnd_creature --> dnd_grid_ground
    dnd_damage --> dnd_formula
    dnd_equipment --> dnd_ability
    dnd_equipment --> dnd_damage
    dnd_equipment --> dnd_dice
    dnd_equipment --> dnd_formula
    dnd_equipment --> dnd_treasure
    dnd_feature --> dnd_ability
    dnd_feature --> dnd_action
    dnd_feature --> dnd_dice
    dnd_feature --> dnd_equipment
    dnd_feature --> dnd_formula
    dnd_feature --> dnd_rest
    dnd_feature --> dnd_spellcasting
    dnd_formula --> dnd_ability
    dnd_formula --> dnd_dice
    dnd_fog --> dnd_grid
    dnd_fog --> dnd_grid_ground
    dnd_fog --> dnd_sight
    dnd_fog --> dnd_state
    dnd_grid_area --> dnd_grid
    dnd_grid_battlemap --> dnd_grid
    dnd_grid_battlemap --> dnd_grid_ground
    dnd_grid_ground --> dnd_grid
    dnd_health --> dnd_dice
    dnd_monster --> dnd_ability
    dnd_monster --> dnd_action
    dnd_monster --> dnd_creature
    dnd_monster --> dnd_damage
    dnd_monster --> dnd_dice
    dnd_shop --> dnd_equipment
    dnd_shop --> dnd_treasure
    dnd_sight --> dnd_condition
    dnd_sight --> dnd_creature
    dnd_sight --> dnd_grid
    dnd_sight --> dnd_grid_ground
    dnd_sight --> dnd_state
    dnd_spellcasting --> dnd_ability
    dnd_spellcasting --> dnd_condition
    dnd_spellcasting --> dnd_damage
    dnd_spellcasting --> dnd_dice
    dnd_spellcasting --> dnd_formula
    dnd_spellcasting --> dnd_progression
    dnd_state --> dnd_ability
    dnd_state --> dnd_action
    dnd_state --> dnd_character
    dnd_state --> dnd_check
    dnd_state --> dnd_condition
    dnd_state --> dnd_dice
    dnd_state --> dnd_difficulty
    dnd_state --> dnd_encounter
    dnd_state --> dnd_feature
    dnd_state --> dnd_grid
    dnd_state --> dnd_grid_battlemap
    dnd_state --> dnd_grid_ground
    dnd_state --> dnd_health
    dnd_state --> dnd_monster
    dnd_state --> dnd_rest
    dnd_state --> dnd_shop
    dnd_state --> dnd_treasure
    dnd_system --> dnd_ability
    dnd_system --> dnd_action
    dnd_system --> dnd_character
    dnd_system --> dnd_check
    dnd_system --> dnd_condition
    dnd_system --> dnd_creature
    dnd_system --> dnd_damage
    dnd_system --> dnd_dice
    dnd_system --> dnd_difficulty
    dnd_system --> dnd_encounter
    dnd_system --> dnd_equipment
    dnd_system --> dnd_feature
    dnd_system --> dnd_formula
    dnd_system --> dnd_fog
    dnd_system --> dnd_grid
    dnd_system --> dnd_grid_battlemap
    dnd_system --> dnd_grid_ground
    dnd_system --> dnd_health
    dnd_system --> dnd_monster
    dnd_system --> dnd_rest
    dnd_system --> dnd_shop
    dnd_system --> dnd_sight
    dnd_system --> dnd_spellcasting
    dnd_system --> dnd_state
    dnd_system --> dnd_treasure
```

What each D&D package imports from the kernel (built, D19c, D22 and D23); packages not listed import nothing from it:

| Package | Kernel packages it imports |
|---|---|
| `dnd.action`, `dnd.character`, `dnd.creature`, `dnd.feature`, `dnd.monster`, `dnd.spellcasting` | `kernel.content` |
| `dnd.dice` | `kernel.dice` |
| `dnd.formula` | `kernel.content`, `kernel.dice` |
| `dnd.fog`, `dnd.grid.battlemap`, `dnd.sight` | `kernel.actor` |
| `dnd.check` | `kernel.check` |
| `dnd.encounter` | `kernel.content`, `kernel.encounter` |
| `dnd.shop` | `kernel.content` |
| `dnd.state` | `kernel.actor`, `kernel.content`, `kernel.encounter`, `kernel.event`, `kernel.system` |
| `dnd.system` | `kernel.actor`, `kernel.check`, `kernel.content`, `kernel.decision`, `kernel.dice`, `kernel.encounter`, `kernel.event`, `kernel.frame`, `kernel.plugin`, `kernel.system`, `kernel.version` |

`DndSystem` in `dnd.system` implements `GameSystem`, binding all eight of its own: `DndState`, `DndCheck`,
`DndEncounter`, `DndFrame`, `DndEffect`, `DndPredicate`, `DndEvent` and `DndResume`. It is built for one run from that
run's `Rulebook` (the S4 shape of the [D&D plan][dslices]). The plan's package list (`ability`, `dice`, `damage`,
`grid`, `content`, `character`, `creature`, `state`, `combat`, `system`) is a target: `content` and `combat` do not
exist yet (a fight in progress is `Combat` in `dnd.state`, part of the state aggregate), and seventeen packages and
three subpackages of `grid` that it does not list do.

### 3.6 `reroll-domain/run`, `reroll-application/port` and `reroll-application/usecase`: packages (built, slices 22 and 23), and the planned packages

```mermaid
flowchart BT
    run_state["run.state<br/>package · built<br/>the game, its state, its events, the fold: Game, GameState, Stacked, RunEvent, Happened"]
    run_start["run.start<br/>package · built<br/>the opening of a run: Seed, Game.opening"]
    run_turn["run.turn<br/>package · built<br/>a turn: Game.settle, Turn, Pending, SystemRules; Input, Game.pending, Game.step, Step, Game.start; the policy's answers for the system's own turns"]
    run_log["run.log<br/>package · built<br/>the log: LogEntry, Game.fold, Game.replay, Replayed, Save, Game.save, Game.resume, Resumption"]

    run_start --> run_state
    run_turn --> run_start
    run_turn --> run_state
    run_log --> run_start
    run_log --> run_state
    run_log --> run_turn
```

What each run package imports from the story and the kernel (built, slice 22); `run.turn` also imports `run.start`, whose `opening` `start` settles, and `run.log` imports the other three, folding with `run.state`, replaying with `run.turn`'s `start` and `step`, telling of each scene entered with `run.turn`'s `sceneText`, and taking from `run.start` the `Seed` a run is replayed from and a save's header names; its `kernel.actor` is `resume`'s, which sees whether the decision waiting is the player's; `application.usecase` imports `run.log`, `run.start`, `run.state` and `run.turn`:

| Package | Story packages | Kernel packages |
|---|---|---|
| `run.start` | `story.frame` | `kernel.actor`, `kernel.check`, `kernel.decision`, `kernel.dice`, `kernel.encounter`, `kernel.event`, `kernel.frame`, `kernel.system` |
| `run.state` | `story.adventure`, `story.frame`, `story.scene`, `story.state` | `kernel.check`, `kernel.decision`, `kernel.dice`, `kernel.encounter`, `kernel.event`, `kernel.frame`, `kernel.system` |
| `run.turn` | `story.frame`, `story.scene`, `story.state` | `kernel.actor`, `kernel.check`, `kernel.decision`, `kernel.dice`, `kernel.encounter`, `kernel.event`, `kernel.frame`, `kernel.system` |
| `run.log` | `story.state` | `kernel.actor`, `kernel.check`, `kernel.decision`, `kernel.encounter`, `kernel.event`, `kernel.frame`, `kernel.plugin`, `kernel.system` |

The application's packages (built, slices 22 and 23; split by role in the restructure by role,
[rename-map.md](rename-map.md#restructure-by-role), and into two modules in slice 30's validator round: the ports in
`reroll-application/port`, the use cases in `reroll-application/usecase`). The application splits by role first, then by subdomain:
`port.input` is what a driver may call, one interface per use case with its input and result types, in `play`,
`content`, `picture`, `sound` and `save`, and `shown`, the views a session carries; `port.output` is what the application needs from outside; `usecase` implements `port.input`,
each implementation named for its interface with `Service` after it, and holds `BoundTable` and `BoundSession`.
`port.input.content` reads `port.input.play`, for the `Session` a run starts at, and `port.input.save` reads it for the
`Session` it saves and the `Loaded.Finding`s a refused save gives. `port.output` reads both: `ContentSource` opens an
adventure onto a `Table`, `SaveStore` keeps a `SavedText` under a `SaveName` with its `SaveCard`, tells it `Saved`, reads it back as a `SaveStore.Read`, lists what it keeps as `SaveStore.Listed` and throws one away, telling it `Deleted` (U3). Nothing in `port.input` reads
`port.output`, so the `SavedText` that `Table.load` takes and `Session.saved` gives is in `port.input.play` with them;
were it in `port.output`, `port.input.play` and `port.output` would read each other. `Saved`, what came of keeping a run,
is there too, since an answer and an answer taken back tell what came of keeping the run under its autosave
(`Answered.Next.autosaved`, `Undone.Back.autosaved`), and `port.input.save`, which reads `port.input.play`, could not
hold it without a cycle. A session's five actions (`answer`, `undone`, `suggested`, `replayed`, `saved`) are marked
`@PlaysTheRun`, an opt-in at error level that only `application.usecase` takes: a driver reads a session and plays it on
through the use cases, which the compiler holds it to, and the architecture check refuses a suppressed opt-in error or a build script but the use cases' taking the opt-in. `port.input.picture` (U2) holds
`ReadPicture`, `PicturePath` and `Picture`, which were in `port.input.content`: `Session` names the scene's painting,
so `port.input.play` reads `PicturePath`, and `port.input.content`, which reads `port.input.play`, could not hold it
without a cycle; it reads nothing of ours. `Likeness`, a picture with the face in it, is there too, for `shown`'s
fighters and the rule systems' views. `port.input.sound` (U5) holds `ReadSound`, `SoundPath`, `Sound` and
`Ambience` beside it for the same reason: `Session` names the scene's sound and where its reading is recorded; it reads
nothing of ours. `usecase` reads them all.

```mermaid
flowchart BT
    app_in_play["application.port.input.play<br/>package · built<br/>playing a run: Table, Session, PlaysTheRun, Answered, Replayed, Loaded, SavedText, Saved, Undone; the use cases AnswerDecision, UndoAnswer, ReplayRun"]
    app_in_picture["application.port.input.picture<br/>package · built (U2)<br/>a content picture: PicturePath, Picture, Likeness; the use case ReadPicture"]
    app_in_content["application.port.input.content<br/>package · built<br/>what there is to play: AdventureCard, Offered, Started; the use cases ListAdventures, SettingsFor, StartRun"]
    app_in_save["application.port.input.save<br/>package · built<br/>keeping runs: SaveName, Restored, SaveCard, ListedSave, Deleted; the use cases SaveRun, LoadRun, Autosave, ListSaves, DeleteSave"]
    app_in_sound["application.port.input.sound<br/>package · built (U5)<br/>a content sound and a scene's: SoundPath, Sound, Ambience; the use case ReadSound"]
    app_in_shown["application.port.input.shown<br/>package · built (U7, U8a, U9a)<br/>what a session shows: Line, ChoiceGroup, Sheet, Card, Shop, Creation, Roll, Combat"]
    app_out["application.port.output<br/>package · built<br/>what the application needs: ContentSource, PictureSource, SoundSource, Opened, SeedSource, SaveStore, SaveFormat, SystemView, Presentation"]
    app_uc["application.usecase<br/>package · built<br/>the use cases' implementations, …Service; BoundTable, BoundSession"]

    app_in_content --> app_in_play
    app_in_content --> app_in_picture
    app_in_save --> app_in_play
    app_in_play --> app_in_shown
    app_in_play --> app_in_picture
    app_in_play --> app_in_sound
    app_out --> app_in_content
    app_out --> app_in_picture
    app_out --> app_in_play
    app_out --> app_in_save
    app_out --> app_in_shown
    app_out --> app_in_sound
    app_uc --> app_in_content
    app_uc --> app_in_picture
    app_uc --> app_in_play
    app_uc --> app_in_save
    app_uc --> app_in_shown
    app_uc --> app_in_sound
    app_uc --> app_out
```

| Package | Application packages | Run packages | Story packages | Kernel packages |
|---|---|---|---|---|
| `application.port.input.play` | `port.input.picture`, `port.input.shown`, `port.input.sound` | `run.log`, `run.start`, `run.turn` | `story.scene`, `story.state` | `kernel.decision`, `kernel.plugin`, `kernel.system` |
| `application.port.input.content` | `port.input.picture`, `port.input.play` | none | none | `kernel.content`, `kernel.decision`, `kernel.plugin`, `kernel.system` |
| `application.port.input.picture` | none | none | none | none |
| `application.port.input.save` | `port.input.play` | none | none | `kernel.content`, `kernel.plugin` |
| `application.port.input.shown` | none | none | none | `kernel.actor`, `kernel.decision` |
| `application.port.input.sound` | none | none | none | none |
| `application.port.output` | `port.input.content`, `port.input.picture`, `port.input.play`, `port.input.save`, `port.input.shown`, `port.input.sound` | `run.log`, `run.start`, `run.turn` | `story.scene` | `kernel.content`, `kernel.decision`, `kernel.event`, `kernel.frame`, `kernel.plugin`, `kernel.system` |
| `application.usecase` | `port.input.content`, `port.input.picture`, `port.input.play`, `port.input.save`, `port.input.shown`, `port.input.sound`, `port.output` | `run.log`, `run.start`, `run.state`, `run.turn` | `story.scene`, `story.state` | `kernel.check`, `kernel.decision`, `kernel.encounter`, `kernel.event`, `kernel.frame`, `kernel.plugin`, `kernel.system` |

`reroll-adapters/output/content-yaml`'s package (built, slice 24), the first adapter's: `yaml.plugin` scans the roots of a storage
for plugins (`scanPlugins`, on the JVM) and reads each `plugin.yaml` with the YAML library, giving a `Catalog`: every
manifest read, in the order met, which `Selection.of` takes; the adventures; and a typed `Catalog.Finding` for each
problem, rendered as an `Issue`. The YAML library is named only in its `YamlDocument`, internal to the
package. It imports `kernel.content` (`Issue`), `kernel.plugin` and `kernel.version`, and nothing of the application
yet. `yaml.content` (built, slice 25) reads the content of a run chosen from that catalog (`readContent`, on the JVM):
each plugin's entries, file by file, through the rule system's `SystemFiles`, which decodes an item of a file from
the package's `Yaml` tree and never sees the YAML library; then the kernel's `Library.of`, and each finding, of
reading or of the library, as an `Issue` in the file it names. It reads `yaml.plugin` (the catalog, the
tree, `Flaw`), `kernel.library`, `kernel.selection`, and `kernel.system` (`SystemDefinition.contentKinds`, the
folders a system reads). Since slice 26a it also reads each adventure plugin's story files, as they are listed among
its content, and hands them to `yaml.adventure`, then hands what each adventure names to `Library.of`. `yaml.adventure`
(built, slice 26a) reads the story files into drafts that hold the rule
system's parts unread; asks the system's `StoryFiles` for each of those once; and puts the adventure together with
the story's `Adventure.of`, each finding, of reading or of the story, told in the file it is in.
It reads `yaml.plugin` (the tree, `Flaw`, `Problem`, `Decoded`), the story's `story.adventure`, `story.finding`,
`story.party` and `story.scene`, and the kernel's seam types. `yaml.run` (built, slice 26b) opens a run: its
`YamlContentSource` implements `ContentSource` for one rule system, scanning with `yaml.plugin`, choosing the run's
plugins with `kernel.selection`, telling a refused choice, with what the scan found wrong with the plugins that load,
reading the content with `yaml.content`, and handing the adventure that opens,
with its id, to a function its wiring gives, which sets it out at a `Table`. It reads the application's
`port.output` and `port.input.play` only: a driven adapter never reads `application.usecase`, so it never builds a
`BoundTable`. `yaml.system` is the reader kit a rule system's own files are read with, public to the systems' file
adapters (`D6Files`, `DndFiles`), so each reads its entries and story parts alike: `Keys`, the keys of one map read
one after another with every flaw kept and the keys nobody reads told; `Values`, the ways one value is read; `Found`,
what reading has found besides the values; and `Reads`. It reads `yaml.plugin` (the tree, `Flaw`, `Problem`,
`Decoded`, `NotPlayedYet`) and `kernel.content` alone; the story files' own reader in `yaml.adventure` and the manifest reader in
`yaml.plugin` keep theirs, since they tell their authors differently:

| Package | Adapter packages | Kernel packages |
|---|---|---|
| `yaml.plugin` | none | `kernel.content`, `kernel.plugin`, `kernel.version` |
| `yaml.content` | `yaml.adventure`, `yaml.plugin` | `kernel.check`, `kernel.content`, `kernel.encounter`, `kernel.library`, `kernel.plugin`, `kernel.selection`, `kernel.system`; `story.adventure` |
| `yaml.adventure` | `yaml.library` (a link's form), `yaml.plugin` | `kernel.check`, `kernel.content`, `kernel.encounter`, `kernel.plugin`, `kernel.system`; `story.adventure`, `story.finding`, `story.party`, `story.scene` |
| `yaml.system` | `yaml.plugin` | `kernel.content` |
| `yaml.run` | `yaml.adventure`, `yaml.content`, `yaml.plugin`; `application.port.input.play`, `application.port.output` | `kernel.check`, `kernel.content`, `kernel.encounter`, `kernel.plugin`, `kernel.selection`, `kernel.system`; `story.adventure` |

`reroll-adapters/output/save-json`'s packages (built, slice 28; JSON only since slice 32), neither reading the other.
`json.save` writes a save as JSON and reads it back (`JsonSaveFormat`, the application's `SaveFormat`), with
kotlinx-serialization-json's tree and no compiler plugin: the save adapter's records (`StoredSaves`) as a JSON object
after the format's version, each stored value as JSON has it (`JsonValues`), and the refusals only a text meets (not
JSON, not an object, a version it does not read). A text that cannot be read is a `SaveFlaw` of the application's,
never an exception. `json.store` keeps saves as files (`FileSaveStore`, the application's `SaveStore`,
on the JVM). Both read the application's ports alone:

| Package | Adapter packages | Run, story and kernel packages |
|---|---|---|
| `json.save` | `save.record`, `save.run`, `save.system`; `application.port.input.play`, `application.port.output` | `run.log`; `kernel.decision`, `kernel.event`, `kernel.frame`, `kernel.system` |
| `json.store` | `application.port.input.play`, `application.port.input.save`, `application.port.output` | none |

`reroll-adapters/output/save`'s packages (built, slice 32). `save.record` is what a save stores, in no encoding (`Stored`),
and the reader of a stored record (`Fields`), whose refusals are the application's `SaveFlaw`; `save.system` is the
seam a rule system implements to have its own state, frames, resumes, effects and events stored (`SystemRecords`,
`Kinded`), and reads `save.record`; `save.run` lays a save out as records (`StoredSaves`): the header, the log, every
input, the run's, the story's and what was told, each under its kind, the system's own through `save.system`:

| Package | Adapter packages | Kernel packages |
|---|---|---|
| `save.record` | `application.port.input.play` | none |
| `save.system` | `save.record` | `kernel.decision`, `kernel.event`, `kernel.frame`, `kernel.plugin`, `kernel.system` |
| `save.run` | `save.record`, `save.system`; `application.port.input.play`, `application.port.output` | `run.log`, `run.start`, `run.state`, `run.turn`; `story.frame`, `story.scene`, `story.state`; `kernel.actor`, `kernel.check`, `kernel.decision`, `kernel.dice`, `kernel.encounter`, `kernel.event`, `kernel.frame`, `kernel.plugin`, `kernel.system` |

`reroll-adapters/input/bot`'s package (built, slice 30), the first driving adapter's. `bot` plays runs of an adventure at
random and reports them: `RandomBot` starts each run through `StartRun`, answers through `AnswerDecision` and plays
an ended run again through `ReplayRun`, which tells whether it is the same run, reading the session's `standsIn`, `visited` and `scenes` for its `Report`;
It is handed a `StartRun` for each prefix by its wiring, which gives the seeds, so it reads no driven port, and its
module cannot read `application.usecase`. Of the domain it reads the vocabulary the ports
are written in, and one thing more: the kernel's `SeededDice` and `RngState`, the bot's own dice, seeded from the
run's seed, which no port gives (a recorded exception to "a driver reads the ports alone", section 38 of the plan):

| Package | Application packages | Run, story and kernel packages |
|---|---|---|
| `bot` | `application.port.input.content`, `application.port.input.play` | `run.start`, `run.turn`; `story.scene`, `story.state`; `kernel.content`, `kernel.dice`, `kernel.plugin` |

`bot` also holds `BotCommandLine` (slice 31), the old command line's `[runs] [adventure] [--seed-prefix=<prefix>]`
over `ListAdventures` and the bot, its report written with kotlinx-serialization-json's tree for the endings.

`reroll-adapters/input/blackbox`'s package (built, slice 31), the second driving adapter's. `blackbox` speaks the black-box
contract: `BlackBox` plays a case's `Command`s through `StartRun`, `AnswerDecision`, `SaveRun`, `LoadRun`, `ListSaves`
and `DeleteSave`, each start and answer kept under its autosave by the use cases it is handed, and gives each as `Played`, a `Screen` the
player can observe, the `Refusal` met and a listing's `KeptSave`s; `PlayCommandLine` plays a run with no window over
`ListAdventures` and a `BlackBox`, in words or as the contract's JSON lines (T18). It reads the application's ports alone,
and of the domain only the vocabulary they are written in:

| Package | Application packages | Run, story and kernel packages |
|---|---|---|
| `blackbox` | `application.port.input.content`, `application.port.input.play`, `application.port.input.save` | `run.start`; `story.state`; `kernel.actor`, `kernel.decision`, `kernel.plugin`, `kernel.system` |

`reroll-adapters/input/ui-compose`'s packages (built in part, U0 to U5), the third driving adapter's, by what the player sees.
`ui.look` is the book's theme and reads nothing of ours; `ui.frame` is the frame every screen is shown in, on the look;
`ui.shelf` is the menu's shelf, its state held by `ShelfHolder` over `ListAdventures` and `ReadPicture`, and the setup of a new run, held by `SetupHolder` over `SettingsFor` and `ReadPicture`; `ui.table` is the game screen (U2), held by `PlayHolder` over `StartRun`, `AnswerDecision` and `ReadPicture`, the answer and undo use cases keeping the run under its autosave and the holder showing what came of it, drawing what the `Session` shows; `ui.sheet` draws D&D's sheets and the journal's rolls from the `shown` types alone (U8b), for `ui.table`; `ui.creation` is a step of making a character, which the game screen draws in place of the choices and whose presses its holder answers (U8c); `ui.board` is a fight's turn order and board, which the game screen draws in place of the painting (U9a); `ui.dice` is the player's own d20s thrown on the table for an answer, which the game screen draws over the board or the page (U9c); `ui` holds `ReRoll`, the
screens in the frame. It reads the application's driving ports alone, and of the domain only what they name: the plugin id they list
adventures by, a system's settings, a decision's options and how a story ended; the generator refuses it any package beyond its own, the driving ports and what they name. The Compose resources' generated accessors sit in `ui.look.resources`, which no main file declares, so
they give no edge:

| Package | UI packages | Application packages | Domain packages |
|---|---|---|---|
| `ui.look` | none | none | none |
| `ui.audio` | `ui.look` | `application.port.input.play`, `application.port.input.sound` | `story.state` |
| `ui.preferences` | `ui.audio`, `ui.frame` | none | none |
| `ui.frame` | `ui.audio`, `ui.look` | `application.port.input.content`, `application.port.input.picture`, `application.port.input.save`, `application.port.input.shown` | `kernel.decision`, `kernel.plugin`, `kernel.system` |
| `ui.saves` | `ui.frame`, `ui.look` | `application.port.input.content`, `application.port.input.picture`, `application.port.input.save` | none |
| `ui.shelf` | `ui.frame`, `ui.look`, `ui.saves` | `application.port.input.content`, `application.port.input.picture`, `application.port.input.save` | `kernel.content`, `kernel.decision`, `kernel.plugin`, `kernel.system` |
| `ui.creation` | `ui.frame`, `ui.look` | `application.port.input.shown` | `kernel.decision` |
| `ui.sheet` | `ui.frame`, `ui.look` | `application.port.input.shown` | `kernel.actor` |
| `ui.table` | `ui.audio`, `ui.creation`, `ui.frame`, `ui.look`, `ui.sheet` | `application.port.input.content`, `application.port.input.picture`, `application.port.input.play`, `application.port.input.save`, `application.port.input.shown`, `application.port.input.sound` | `kernel.actor`, `kernel.content`, `kernel.decision`, `kernel.system`; `story.state` |
| `ui` | `ui.audio`, `ui.frame`, `ui.look`, `ui.preferences`, `ui.saves`, `ui.shelf`, `ui.table` | `application.port.input.content`, `application.port.input.save`, `application.port.input.shown` | none |

`reroll-app/headless`'s package (built, slice 31), the composition root. `headless` is the one package that reads
`application.usecase`, the adapters and a rule system together: it names each `…Service`, `YamlContentSource`,
`BoundTable`, `JsonSaveFormat`, `FileSaveStore`, `D6System`, `D6Files` and `D6Records`, and hands the drivers the use
cases. It holds `NumberedSeeds`, the application's `SeedSource` the bot's runs start from (`<prefix>-0`, `<prefix>-1`,
…), since slice 30's validator round.

`reroll-app/desktop`'s package (built, U2), the composition root of the desktop window. `desktop` holds `main`, the window,
`Desktop`, which hands the UI its use cases (each `…Service` over `reroll-app/headless`'s `d6Adventures` and `FilePictureSource`;
no save store, since U2 saves nothing), and `RandomSeeds`, the application's `SeedSource` a
player's runs start from. It reads `application.port.output`, `application.usecase`, `headless`, `run.start`, `ui`
and `yaml.art`.

### 3.7 The derived edges, as a baseline

Generated from the main sources of every module in `settings.gradle.kts` (section 3.1); the diagrams above
repeat it. Each package's line names the packages it refers to; the last line names those that refer to no other.

<!-- generated: baseline -->
```text
modules: reroll-adapters/input/blackbox, reroll-adapters/input/bot, reroll-adapters/input/ui-compose, reroll-adapters/output/content-yaml, reroll-adapters/output/dnd-files, reroll-adapters/output/dnd-view, reroll-adapters/output/github-releases, reroll-adapters/output/github-store, reroll-adapters/output/save, reroll-adapters/output/save-json, reroll-app/desktop, reroll-app/headless, reroll-app/installed, reroll-application/port, reroll-application/usecase, reroll-domain/kernel, reroll-domain/run, reroll-domain/story, reroll-fixtures/system-d6, reroll-fixtures/system-d6-files, reroll-fixtures/test-kit, reroll-plugins/dnd, reroll-tools/cli, reroll-tools/fidelity, reroll-tools/importer, reroll-tools/importer-dnd, reroll-tools/notices, third-party/concentus
module: reroll-adapters/input/blackbox -> reroll-application/port
module: reroll-adapters/input/blackbox -> reroll-domain/kernel
module: reroll-adapters/input/blackbox -> reroll-domain/run
module: reroll-adapters/input/blackbox -> reroll-domain/story
module: reroll-adapters/input/bot -> reroll-application/port
module: reroll-adapters/input/bot -> reroll-domain/kernel
module: reroll-adapters/input/bot -> reroll-domain/run
module: reroll-adapters/input/bot -> reroll-domain/story
module: reroll-adapters/input/ui-compose -> reroll-application/port
module: reroll-adapters/input/ui-compose -> reroll-domain/kernel
module: reroll-adapters/input/ui-compose -> reroll-domain/run
module: reroll-adapters/input/ui-compose -> reroll-domain/story
module: reroll-adapters/output/content-yaml -> reroll-application/port
module: reroll-adapters/output/content-yaml -> reroll-domain/kernel
module: reroll-adapters/output/content-yaml -> reroll-domain/story
module: reroll-adapters/output/dnd-files -> reroll-adapters/output/content-yaml
module: reroll-adapters/output/dnd-files -> reroll-adapters/output/save
module: reroll-adapters/output/dnd-files -> reroll-domain/kernel
module: reroll-adapters/output/dnd-files -> reroll-domain/story
module: reroll-adapters/output/dnd-files -> reroll-plugins/dnd
module: reroll-adapters/output/dnd-view -> reroll-application/port
module: reroll-adapters/output/dnd-view -> reroll-domain/kernel
module: reroll-adapters/output/dnd-view -> reroll-domain/run
module: reroll-adapters/output/dnd-view -> reroll-plugins/dnd
module: reroll-adapters/output/github-releases -> reroll-application/port
module: reroll-adapters/output/github-releases -> reroll-domain/kernel
module: reroll-adapters/output/github-store -> reroll-application/port
module: reroll-adapters/output/github-store -> reroll-domain/kernel
module: reroll-adapters/output/save -> reroll-application/port
module: reroll-adapters/output/save -> reroll-domain/kernel
module: reroll-adapters/output/save -> reroll-domain/run
module: reroll-adapters/output/save -> reroll-domain/story
module: reroll-adapters/output/save-json -> reroll-adapters/output/save
module: reroll-adapters/output/save-json -> reroll-application/port
module: reroll-adapters/output/save-json -> reroll-domain/kernel
module: reroll-adapters/output/save-json -> reroll-domain/run
module: reroll-app/desktop -> reroll-adapters/input/ui-compose
module: reroll-app/desktop -> reroll-adapters/output/content-yaml
module: reroll-app/desktop -> reroll-adapters/output/github-releases
module: reroll-app/desktop -> reroll-adapters/output/github-store
module: reroll-app/desktop -> reroll-adapters/output/save-json
module: reroll-app/desktop -> reroll-app/installed
module: reroll-app/desktop -> reroll-application/port
module: reroll-app/desktop -> reroll-application/usecase
module: reroll-app/desktop -> reroll-domain/kernel
module: reroll-app/desktop -> reroll-domain/run
module: reroll-app/headless -> reroll-adapters/input/blackbox
module: reroll-app/headless -> reroll-adapters/input/bot
module: reroll-app/headless -> reroll-adapters/output/content-yaml
module: reroll-app/headless -> reroll-adapters/output/save-json
module: reroll-app/headless -> reroll-app/installed
module: reroll-app/headless -> reroll-application/port
module: reroll-app/headless -> reroll-application/usecase
module: reroll-app/headless -> reroll-domain/kernel
module: reroll-app/headless -> reroll-domain/run
module: reroll-app/headless -> reroll-domain/story
module: reroll-app/headless -> reroll-fixtures/system-d6
module: reroll-app/headless -> reroll-fixtures/system-d6-files
module: reroll-app/installed -> reroll-adapters/output/content-yaml
module: reroll-app/installed -> reroll-adapters/output/dnd-files
module: reroll-app/installed -> reroll-adapters/output/dnd-view
module: reroll-app/installed -> reroll-adapters/output/save
module: reroll-app/installed -> reroll-adapters/output/save-json
module: reroll-app/installed -> reroll-application/port
module: reroll-app/installed -> reroll-application/usecase
module: reroll-app/installed -> reroll-domain/kernel
module: reroll-app/installed -> reroll-domain/story
module: reroll-app/installed -> reroll-plugins/dnd
module: reroll-application/port -> reroll-domain/kernel
module: reroll-application/port -> reroll-domain/run
module: reroll-application/port -> reroll-domain/story
module: reroll-application/usecase -> reroll-application/port
module: reroll-application/usecase -> reroll-domain/kernel
module: reroll-application/usecase -> reroll-domain/run
module: reroll-application/usecase -> reroll-domain/story
module: reroll-domain/run -> reroll-domain/kernel
module: reroll-domain/run -> reroll-domain/story
module: reroll-domain/story -> reroll-domain/kernel
module: reroll-fixtures/system-d6 -> reroll-domain/kernel
module: reroll-fixtures/system-d6-files -> reroll-adapters/output/content-yaml
module: reroll-fixtures/system-d6-files -> reroll-adapters/output/save
module: reroll-fixtures/system-d6-files -> reroll-application/port
module: reroll-fixtures/system-d6-files -> reroll-domain/kernel
module: reroll-fixtures/system-d6-files -> reroll-domain/run
module: reroll-fixtures/system-d6-files -> reroll-fixtures/system-d6
module: reroll-fixtures/test-kit -> reroll-application/port
module: reroll-fixtures/test-kit -> reroll-domain/kernel
module: reroll-fixtures/test-kit -> reroll-domain/run
module: reroll-fixtures/test-kit -> reroll-domain/story
module: reroll-fixtures/test-kit -> reroll-fixtures/system-d6
module: reroll-plugins/dnd -> reroll-domain/kernel
module: reroll-tools/cli -> reroll-adapters/output/content-yaml
module: reroll-tools/fidelity -> reroll-adapters/output/content-yaml
module: reroll-tools/fidelity -> reroll-app/installed
module: reroll-tools/fidelity -> reroll-tools/importer
module: reroll-tools/importer -> reroll-adapters/output/content-yaml
module: reroll-tools/importer -> reroll-application/port
module: reroll-tools/importer -> reroll-domain/kernel
module: reroll-tools/importer-dnd -> reroll-adapters/output/content-yaml
module: reroll-tools/importer-dnd -> reroll-adapters/output/dnd-files
module: reroll-tools/importer-dnd -> reroll-app/installed
module: reroll-tools/importer-dnd -> reroll-domain/kernel
module: reroll-tools/importer-dnd -> reroll-plugins/dnd
module: reroll-tools/importer-dnd -> reroll-tools/importer
module: reroll-tools/notices -> reroll-adapters/output/content-yaml
application.port.input.content -> application.port.input.picture, application.port.input.play, kernel.content,
                                  kernel.decision, kernel.plugin, kernel.system
application.port.input.play -> application.port.input.library, application.port.input.picture,
                               application.port.input.shown, application.port.input.sound, kernel.decision, kernel.dice,
                               kernel.plugin, kernel.system, run.log, run.start, run.turn, story.scene, story.state
application.port.input.print -> application.port.input.shown
application.port.input.save -> application.port.input.content, application.port.input.picture,
                               application.port.input.play, kernel.content, kernel.plugin
application.port.input.shown -> application.port.input.picture, kernel.actor, kernel.decision
application.port.input.update -> kernel.version
application.port.output -> application.port.input.content, application.port.input.library,
                           application.port.input.picture, application.port.input.play, application.port.input.save,
                           application.port.input.shown, application.port.input.sound, application.port.input.store,
                           application.port.input.update, kernel.content, kernel.decision, kernel.event, kernel.frame,
                           kernel.plugin, kernel.system, kernel.version, run.log, run.start, run.turn, story.scene
application.usecase -> application.port.input.content, application.port.input.library, application.port.input.picture,
                       application.port.input.play, application.port.input.print, application.port.input.save,
                       application.port.input.shown, application.port.input.sound, application.port.input.store,
                       application.port.input.update, application.port.output, kernel.check, kernel.decision,
                       kernel.dice, kernel.encounter, kernel.event, kernel.frame, kernel.plugin, kernel.system, run.log,
                       run.start, run.state, run.turn, story.adventure, story.scene, story.state
blackbox -> application.port.input.content, application.port.input.play, application.port.input.save,
            application.port.input.shown, kernel.actor, kernel.decision, kernel.plugin, kernel.system, run.start,
            run.turn, story.state
bot -> application.port.input.content, application.port.input.play, kernel.content, kernel.decision, kernel.dice,
       kernel.plugin, kernel.system, run.start, run.turn, story.scene, story.state
desktop -> application.port.input.shown, application.port.input.update, application.port.output, application.usecase,
           github.release, github.store, installed, json.store, kernel.version, run.start, ui, ui.audio, ui.frame,
           ui.library, ui.look, ui.preferences, ui.print, ui.shelf, ui.store, ui.table, ui.update, yaml.art,
           yaml.install, yaml.library, yaml.plugin, yaml.sound
dnd.action -> dnd.damage, dnd.spellcasting, kernel.content
dnd.character -> dnd.ability, dnd.action, dnd.creature.size, dnd.creature.type, dnd.damage, dnd.dice, dnd.equipment,
                 dnd.feature, dnd.formula, dnd.progression, dnd.spellcasting, kernel.content
dnd.check -> dnd.ability, kernel.check, kernel.content
dnd.creature -> dnd.ability, dnd.action, dnd.formula, dnd.grid.ground, kernel.content
dnd.creature.type -> dnd.ability
dnd.damage -> dnd.formula
dnd.dice -> kernel.dice
dnd.disease -> dnd.ability, dnd.check, dnd.creature.type, dnd.damage, dnd.dice, kernel.content
dnd.encounter -> dnd.grid.battlemap, dnd.treasure, kernel.content, kernel.encounter
dnd.environment -> dnd.ability, dnd.check, dnd.damage
dnd.equipment -> dnd.ability, dnd.damage, dnd.dice, dnd.formula, dnd.grid.ground, dnd.spellcasting, dnd.treasure,
                 kernel.content
dnd.feature -> dnd.ability, dnd.action, dnd.condition, dnd.creature.size, dnd.damage, dnd.dice, dnd.equipment,
               dnd.formula, dnd.grid.ground, dnd.progression, dnd.rest, dnd.spellcasting, kernel.content
dnd.fog -> dnd.grid, dnd.grid.ground, dnd.sight, dnd.state, kernel.actor
dnd.formula -> dnd.ability, dnd.dice, dnd.progression, kernel.content, kernel.dice
dnd.grid.area -> dnd.grid
dnd.grid.battlemap -> dnd.ability, dnd.check, dnd.damage, dnd.dice, dnd.grid, dnd.grid.ground, kernel.actor
dnd.grid.ground -> dnd.creature.size, dnd.grid
dnd.health -> dnd.dice
dnd.monster -> dnd.ability, dnd.action, dnd.check, dnd.condition, dnd.creature, dnd.creature.size, dnd.creature.type,
               dnd.damage, dnd.dice, dnd.feature, dnd.formula, dnd.grid.area, dnd.grid.ground, dnd.health, dnd.rest,
               dnd.spellcasting, kernel.content
dnd.rest -> kernel.actor
dnd.rulebook -> dnd.ability, dnd.character, dnd.check, dnd.disease, dnd.encounter, dnd.environment, dnd.equipment,
                dnd.feature, dnd.formula, dnd.monster, dnd.progression, dnd.spellcasting, dnd.system, dnd.yaml,
                kernel.content, kernel.encounter, kernel.plugin, story.adventure
dnd.save -> dnd.ability, dnd.action, dnd.character, dnd.check, dnd.condition, dnd.creature.form, dnd.damage, dnd.dice,
            dnd.difficulty, dnd.disease, dnd.encounter, dnd.feature, dnd.grid, dnd.grid.battlemap, dnd.grid.ground,
            dnd.health, dnd.monster, dnd.progression, dnd.rest, dnd.shop, dnd.spellcasting, dnd.state, dnd.system,
            dnd.treasure, kernel.actor, kernel.content, kernel.encounter, kernel.plugin, save.record, save.system
dnd.shop -> dnd.equipment, dnd.treasure, kernel.content
dnd.sight -> dnd.condition, dnd.creature, dnd.grid, dnd.grid.ground, dnd.state, kernel.actor
dnd.spellcasting -> dnd.ability, dnd.condition, dnd.creature.form, dnd.creature.size, dnd.creature.type, dnd.damage,
                    dnd.dice, dnd.formula, dnd.grid.ground, dnd.progression, dnd.treasure, kernel.content
dnd.state -> dnd.ability, dnd.action, dnd.character, dnd.check, dnd.condition, dnd.creature.form, dnd.damage, dnd.dice,
             dnd.difficulty, dnd.encounter, dnd.equipment, dnd.feature, dnd.grid, dnd.grid.battlemap, dnd.grid.ground,
             dnd.health, dnd.monster, dnd.progression, dnd.rest, dnd.shop, dnd.spellcasting, dnd.treasure, kernel.actor,
             kernel.content, kernel.encounter, kernel.event, kernel.system
dnd.system -> dnd.ability, dnd.action, dnd.character, dnd.check, dnd.condition, dnd.creature, dnd.creature.form,
              dnd.creature.size, dnd.creature.type, dnd.damage, dnd.dice, dnd.difficulty, dnd.disease, dnd.encounter,
              dnd.environment, dnd.equipment, dnd.feature, dnd.fog, dnd.formula, dnd.grid, dnd.grid.area,
              dnd.grid.battlemap, dnd.grid.ground, dnd.health, dnd.monster, dnd.progression, dnd.rest, dnd.shop,
              dnd.sight, dnd.spellcasting, dnd.state, dnd.treasure, kernel.actor, kernel.check, kernel.content,
              kernel.decision, kernel.dice, kernel.encounter, kernel.event, kernel.frame, kernel.plugin, kernel.system,
              kernel.version
dnd.view -> application.port.input.shown, application.port.output, dnd.state, dnd.system, dnd.view.board, dnd.view.card,
            dnd.view.choice, dnd.view.creation, dnd.view.cue, dnd.view.ending, dnd.view.line, dnd.view.rest,
            dnd.view.roll, dnd.view.sheet, dnd.view.shop, dnd.view.words, kernel.actor, kernel.decision, kernel.event,
            run.log, run.turn
dnd.view.board -> application.port.input.shown, dnd.condition, dnd.grid, dnd.grid.battlemap, dnd.grid.ground, dnd.health,
                  dnd.sight, dnd.state, dnd.system, dnd.view.choice, dnd.view.sheet, dnd.view.words, kernel.actor,
                  kernel.decision, run.turn
dnd.view.card -> application.port.input.shown, dnd.character, dnd.rest, dnd.state, dnd.system, dnd.treasure,
                 dnd.view.creation, dnd.view.words, kernel.actor, kernel.event, run.log, run.turn
dnd.view.choice -> application.port.input.shown, dnd.ability, dnd.action, dnd.character, dnd.condition, dnd.damage,
                   dnd.dice, dnd.feature, dnd.formula, dnd.grid, dnd.grid.battlemap, dnd.health, dnd.spellcasting,
                   dnd.state, dnd.system, dnd.view.words, kernel.actor, kernel.content, kernel.decision, run.turn
dnd.view.creation -> application.port.input.picture, application.port.input.shown, dnd.ability, dnd.character,
                     dnd.equipment, dnd.feature, dnd.progression, dnd.spellcasting, dnd.state, dnd.system,
                     dnd.view.choice, dnd.view.sheet, dnd.view.words, kernel.actor, kernel.content, kernel.decision,
                     run.turn
dnd.view.cue -> application.port.input.shown, dnd.action, dnd.state, dnd.system, dnd.view.line, dnd.view.words,
                kernel.actor, kernel.encounter, kernel.event
dnd.view.ending -> dnd.state, kernel.actor, kernel.event, run.log
dnd.view.line -> application.port.input.shown, dnd.feature, dnd.grid.battlemap, dnd.state, dnd.system, dnd.treasure,
                 dnd.view.roll, dnd.view.words, kernel.actor, kernel.content, kernel.encounter, kernel.event
dnd.view.rest -> application.port.input.shown, dnd.rest, dnd.state, dnd.system, dnd.view.words, kernel.decision
dnd.view.roll -> application.port.input.shown, dnd.dice, dnd.state, dnd.view.words, kernel.actor
dnd.view.sheet -> application.port.input.shown, dnd.ability, dnd.action, dnd.character, dnd.feature, dnd.spellcasting,
                  dnd.state, dnd.system, dnd.view.choice, dnd.view.words, kernel.actor, kernel.content
dnd.view.shop -> application.port.input.shown, dnd.formula, dnd.state, dnd.system, dnd.view.words, kernel.actor,
                 kernel.content, kernel.decision, run.turn
dnd.view.words -> application.port.input.picture, dnd.ability, dnd.action, dnd.character, dnd.condition, dnd.damage,
                  dnd.equipment, dnd.feature, dnd.fog, dnd.formula, dnd.grid.battlemap, dnd.state, dnd.system,
                  dnd.treasure, kernel.actor, kernel.content
dnd.yaml -> dnd.ability, dnd.action, dnd.character, dnd.check, dnd.condition, dnd.creature.form, dnd.creature.size,
            dnd.creature.type, dnd.damage, dnd.dice, dnd.disease, dnd.encounter, dnd.environment, dnd.equipment,
            dnd.feature, dnd.formula, dnd.grid, dnd.grid.battlemap, dnd.grid.ground, dnd.monster, dnd.progression,
            dnd.rest, dnd.shop, dnd.spellcasting, dnd.state, dnd.system, dnd.treasure, kernel.actor, kernel.content,
            kernel.encounter, kernel.library, kernel.plugin, kernel.selection, kernel.system, kernel.version,
            yaml.adventure, yaml.content, yaml.plugin, yaml.run, yaml.system
fidelity -> installed, yaml.library, yaml.plugin
fidelity.readaloud -> importer.page, importer.value, importer.yaml
fixtures.adventure -> fixtures.d6, kernel.check, kernel.content, kernel.encounter, kernel.system, story.adventure,
                      story.party, story.scene
fixtures.d6 -> kernel.actor, kernel.check, kernel.content, kernel.decision, kernel.dice, kernel.encounter, kernel.event,
               kernel.frame, kernel.plugin, kernel.system, kernel.version
fixtures.d6.save -> fixtures.d6, kernel.actor, kernel.content, kernel.encounter, kernel.plugin, save.record, save.system
fixtures.d6.view -> application.port.input.shown, application.port.output, fixtures.d6, kernel.decision, kernel.event,
                    run.turn
fixtures.d6.yaml -> fixtures.d6, kernel.content, kernel.encounter, yaml.adventure, yaml.content, yaml.plugin,
                    yaml.system
fixtures.dice -> kernel.dice
fixtures.play -> application.port.input.play, kernel.decision
fixtures.seed -> application.port.output, run.start
github.release -> application.port.input.update, application.port.output, kernel.version
github.store -> application.port.input.store, application.port.output, kernel.plugin
headless -> application.port.input.play, application.port.output, application.usecase, blackbox, bot, fixtures.d6,
            fixtures.d6.save, fixtures.d6.view, fixtures.d6.yaml, headless.replay, installed, json.store,
            kernel.decision, kernel.plugin, kernel.system, run.start, run.turn, story.adventure, yaml.adventure,
            yaml.check, yaml.content, yaml.library, yaml.plugin
headless.replay -> application.port.input.play, application.port.input.save, run.turn
importer.approve -> importer.draft, importer.page, importer.value, importer.yaml
importer.dnd -> dnd.ability, dnd.progression, dnd.spellcasting, dnd.system, dnd.yaml, importer.approve, importer.dnd.srd,
                importer.draft, importer.glossary, importer.json, importer.library, importer.model, importer.page,
                importer.picture, importer.rulings, importer.value, importer.world, importer.yaml, installed,
                kernel.content, kernel.dice, kernel.plugin, kernel.selection, yaml.check, yaml.library, yaml.plugin
importer.dnd.srd -> importer.library
importer.draft -> importer.json, importer.model, importer.page, importer.value, importer.yaml, kernel.dice
importer.glossary -> importer.json, importer.page, importer.value, importer.yaml
importer.json -> importer.page, importer.value
importer.library -> application.port.input.library, importer.json, importer.page, importer.value, yaml.library
importer.model -> importer.json, importer.value
importer.page -> application.port.input.library
importer.picture -> importer.page, importer.value, importer.yaml
importer.rulings -> application.port.input.library, importer.json, importer.page, importer.value, yaml.library
importer.world -> importer.page, importer.value, yaml.library
importer.yaml -> importer.json, importer.page, importer.value
installed -> application.port.input.library, application.port.input.picture, application.port.output,
             application.usecase, dnd.ability, dnd.check, dnd.condition, dnd.creature.type, dnd.encounter, dnd.equipment,
             dnd.rulebook, dnd.save, dnd.state, dnd.system, dnd.view, dnd.view.words, dnd.yaml, json.save, kernel.actor,
             kernel.check, kernel.content, kernel.decision, kernel.encounter, kernel.event, kernel.frame, kernel.library,
             kernel.plugin, kernel.system, save.system, story.adventure, story.scene, yaml.adventure, yaml.art,
             yaml.check, yaml.content, yaml.library, yaml.plugin, yaml.run
json.save -> application.port.input.play, application.port.output, kernel.decision, kernel.event, kernel.frame,
             kernel.system, run.log, save.record, save.run, save.system
json.store -> application.port.input.picture, application.port.input.play, application.port.input.save,
              application.port.output, kernel.plugin
kernel.check -> kernel.content, kernel.decision, kernel.event, kernel.frame
kernel.content -> kernel.plugin
kernel.decision -> kernel.actor, kernel.frame
kernel.encounter -> kernel.content
kernel.event -> kernel.actor, kernel.encounter
kernel.library -> kernel.content, kernel.plugin, kernel.selection
kernel.plugin -> kernel.version
kernel.selection -> kernel.plugin, kernel.system, kernel.version
kernel.system -> kernel.actor, kernel.check, kernel.content, kernel.decision, kernel.dice, kernel.encounter,
                 kernel.event, kernel.frame, kernel.plugin, kernel.version
notices -> yaml.plugin
run.log -> kernel.actor, kernel.check, kernel.decision, kernel.encounter, kernel.event, kernel.frame, kernel.plugin,
           kernel.system, run.start, run.state, run.turn, story.state
run.start -> kernel.actor, kernel.check, kernel.decision, kernel.dice, kernel.encounter, kernel.event, kernel.frame,
             kernel.system, run.state, story.frame
run.state -> kernel.check, kernel.decision, kernel.dice, kernel.encounter, kernel.event, kernel.frame, kernel.system,
             story.adventure, story.frame, story.scene, story.state
run.turn -> kernel.actor, kernel.check, kernel.decision, kernel.dice, kernel.encounter, kernel.event, kernel.frame,
            kernel.system, run.start, run.state, story.frame, story.scene, story.state
save.record -> application.port.input.play
save.run -> application.port.input.play, application.port.output, kernel.actor, kernel.check, kernel.decision,
            kernel.dice, kernel.encounter, kernel.event, kernel.frame, kernel.plugin, kernel.system, kernel.version,
            run.log, run.start, run.state, run.turn, save.record, save.system, story.frame, story.scene, story.state
save.system -> kernel.decision, kernel.event, kernel.frame, kernel.plugin, kernel.system, save.record
story.adventure -> kernel.check, kernel.content, kernel.encounter, kernel.system, story.finding, story.party,
                   story.scene, story.state
story.finding -> kernel.check, kernel.encounter, story.scene
story.frame -> kernel.actor, kernel.check, kernel.decision, kernel.dice, kernel.encounter, kernel.frame, kernel.system,
               story.adventure, story.scene, story.state
story.party -> kernel.actor, kernel.dice
story.scene -> kernel.check, kernel.content, kernel.dice, kernel.encounter, kernel.system
story.state -> kernel.check, kernel.encounter, kernel.event, story.scene
tools -> yaml.document
tools.narration -> tools, tools.store, yaml.adventure
tools.store -> tools, yaml.document, yaml.install
ui -> application.port.input.content, application.port.input.play, application.port.input.save, ui.audio, ui.frame,
      ui.library, ui.look, ui.preferences, ui.print, ui.saves, ui.shelf, ui.store, ui.table, ui.update
ui.audio -> application.port.input.play, application.port.input.shown, application.port.input.sound, run.turn,
            story.state, ui.dice, ui.look
ui.board -> application.port.input.picture, application.port.input.shown, kernel.actor, ui.dice, ui.look
ui.creation -> application.port.input.picture, application.port.input.shown, kernel.decision, ui.frame, ui.look,
               ui.sheet
ui.dice -> application.port.input.play, application.port.input.shown, ui.look
ui.frame -> application.port.input.content, application.port.input.picture, application.port.input.save,
            application.port.input.shown, kernel.decision, kernel.plugin, kernel.system, ui.audio, ui.look
ui.library -> application.port.input.library, ui.frame, ui.look
ui.moment -> application.port.input.shown, kernel.decision, ui.creation, ui.frame, ui.look, ui.sheet
ui.preferences -> ui.audio, ui.frame
ui.print -> application.port.input.print, application.port.input.shown, ui.frame, ui.look
ui.saves -> application.port.input.content, application.port.input.picture, application.port.input.play,
            application.port.input.save, ui.frame, ui.look
ui.sheet -> application.port.input.shown, kernel.actor, ui.dice, ui.frame, ui.look
ui.shelf -> application.port.input.content, application.port.input.save, kernel.content, kernel.decision, kernel.plugin,
            kernel.system, ui.frame, ui.look, ui.saves
ui.store -> application.port.input.store, ui.creation, ui.frame, ui.look
ui.table -> application.port.input.content, application.port.input.library, application.port.input.picture,
            application.port.input.play, application.port.input.save, application.port.input.shown,
            application.port.input.sound, kernel.actor, kernel.content, kernel.decision, kernel.system, story.state,
            ui.audio, ui.board, ui.creation, ui.dice, ui.frame, ui.library, ui.look, ui.moment, ui.print, ui.sheet
ui.update -> application.port.input.update, ui.frame, ui.look
yaml.adventure -> application.port.input.content, application.port.input.picture, application.port.input.sound,
                  application.port.output, kernel.check, kernel.content, kernel.encounter, kernel.plugin, kernel.system,
                  story.adventure, story.finding, story.party, story.scene, yaml.library, yaml.plugin
yaml.art -> application.port.input.picture, application.port.output, kernel.content, yaml.plugin
yaml.check -> application.port.input.library, kernel.check, kernel.content, kernel.encounter, kernel.plugin,
              kernel.selection, kernel.system, story.adventure, story.scene, yaml.adventure, yaml.art, yaml.content,
              yaml.library, yaml.plugin, yaml.run, yaml.system
yaml.content -> application.port.input.picture, application.port.output, kernel.check, kernel.content, kernel.encounter,
                kernel.library, kernel.plugin, kernel.selection, kernel.system, story.adventure, story.scene,
                yaml.adventure, yaml.art, yaml.library, yaml.plugin
yaml.install -> application.port.input.content, application.port.output, kernel.plugin, yaml.plugin
yaml.library -> application.port.input.library, application.port.output, kernel.content, yaml.plugin, yaml.system
yaml.plugin -> kernel.content, kernel.plugin, kernel.version
yaml.run -> application.port.input.content, application.port.input.play, application.port.output, kernel.check,
            kernel.content, kernel.encounter, kernel.plugin, kernel.selection, kernel.system, story.adventure,
            yaml.adventure, yaml.art, yaml.content, yaml.plugin
yaml.sound -> application.port.input.sound, application.port.output, yaml.plugin
yaml.system -> kernel.content, yaml.plugin
application.port.input.library, application.port.input.picture, application.port.input.sound,
application.port.input.store, dnd.ability, dnd.condition, dnd.creature.form, dnd.creature.size, dnd.difficulty, dnd.grid,
dnd.progression, dnd.treasure, importer.value, kernel.actor, kernel.dice, kernel.frame, kernel.version, ui.look,
yaml.document -> (none)
```
<!-- end generated: baseline -->

## 4. Ports and adapters

Two sides. On the left, the driving side: the adapters that drive the game (`reroll-adapters/input`: the random bot built,
slice 30, the black box, slice 31, and the Compose UI begun, U0, whose shelf lists the adventures) call the driving ports, `application.port.input`, one interface per use case, and nothing below them: their modules depend on `reroll-application/port` alone, never on `reroll-application/usecase`. On the right, the driven
side: the use cases (`application.usecase`) need the driven ports, `application.port.output`, which the driven
adapters (`reroll-adapters/output`) implement. A rule system plugs in through the kernel's seam, `GameSystem`, and the story
reaches it only through its own port, `Rules`, which the run implements over the seam.

```mermaid
flowchart LR
    subgraph drivers["Driving adapters · reroll-adapters/input"]
        botd["RandomBot and BotCommandLine<br/>reroll-adapters/input/bot · built<br/>plays runs at random, plays each again, reports"]
        uid["ReRoll and its screens<br/>reroll-adapters/input/ui-compose · built in part<br/>the player's screens: the menu's shelf so far"]
        bbd["BlackBox<br/>reroll-adapters/input/blackbox · built<br/>speaks the black-box contract: commands in, observable screens out"]
        bbr["black-box runner<br/>reroll-app/headless test · built<br/>replays each recorded d6 case through the adapter"]
        root["reroll-app/headless<br/>composition root · built<br/>supplies InstalledD6, bound through reroll-app/installed's installed(...), the one line binding a system's eight types and the content entry"]
        seeds["NumberedSeeds<br/>reroll-app/headless · built<br/>bot-0, bot-1, …"]
    end
    subgraph inports["Driving ports · application.port.input (reroll-application/port) · built"]
        ucplay["play<br/>AnswerDecision, UndoAnswer, ReplayRun<br/>Table and Session: all a driver sees of a run, no type parameters; its actions @PlaysTheRun, the use cases' alone"]
        uccontent["content<br/>ListAdventures, SettingsFor, ReadPicture, StartRun"]
        ucsave["save<br/>SaveRun, LoadRun, Autosave, ListSaves, DeleteSave"]
        ucupdate["update<br/>CheckForUpdate, InstallUpdate · U6"]
        ucstore["store<br/>ListStores, AddStore, ForgetToken, RemoveStore · U11"]
    end
    subgraph core["application.usecase (reroll-application/usecase) and the domain"]
        svc["…Service<br/>usecase · built<br/>one implementation per use case"]
        bound["BoundTable and BoundSession<br/>usecase, generic classes · built<br/>hold the adventure's id, the Game, the SaveFormat and the SystemView"]
        game["Game<br/>reroll-domain/run · built<br/>one system with one adventure: the fold, the opening, settle with the policy, pending, step, start, and the log's fold, replay and resume"]
        sysrules["SystemRules<br/>reroll-domain/run · built<br/>Rules over a GameSystem, a state and the dice"]
        rules["Rules<br/>story port · built<br/>what the story asks of the rule system"]
        seam["GameSystem<br/>kernel seam · built<br/>the plugin port a rule system implements"]
    end
    subgraph outports["Driven ports · application.port.output (reroll-application/port) · built"]
        cs["ContentSource"]
        ps["PictureSource<br/>U1"]
        ss["SeedSource"]
        sf["SaveFormat<br/>typed"]
        sv["SystemView<br/>typed · U7"]
        st["SaveStore"]
        rs["ReleaseSource<br/>U6"]
        tm["ThisMachine<br/>U6"]
        cf["ContentFolder<br/>U11a"]
        sl["StoreList, StoreTokens, StoreShelves, StoreInstalls<br/>U11"]
        ci["ContentInstaller<br/>U11a"]
        ls["LibrarySource<br/>U11b"]
        rls["RulingsSource<br/>U11b"]
    end
    subgraph adapters["Driven adapters · reroll-adapters/output, and rule systems"]
        yaml["YamlContentSource<br/>reroll-adapters/output/content-yaml · built<br/>scans plugin roots, chooses a run's plugins, reads its content entries and its adventure, and hands the adventure to the table its wiring makes"]
        pics["FilePictureSource<br/>reroll-adapters/output/content-yaml · built (U1)<br/>a picture's bytes from the content folder"]
        sysfiles["SystemFiles<br/>typed adapter seam · built<br/>a system's YAML decoder: an item of a content folder's file to its entry"]
        storyfiles["StoryFiles<br/>typed adapter seam · built<br/>a system's YAML decoder of its adventure parts: effects, predicates, checks, encounters"]
        jsonf["JsonSaveFormat<br/>reroll-adapters/output/save-json · built<br/>a save as JSON: its format version, then its records"]
        stored["StoredSaves<br/>reroll-adapters/output/save · built<br/>a save as records, in no encoding: whose run it is, its log"]
        sysrec["SystemRecords<br/>typed adapter seam · built<br/>a system's own things to stored records and back"]
        files["FileSaveStore<br/>reroll-adapters/output/save-json · built<br/>a file for each save, replaced whole, its card beside it"]
        d6["D6System<br/>reroll-fixtures/system-d6, rule system · built"]
        dndsys["DndSystem<br/>rule system · planned, D13"]
        d6files["D6Files<br/>reroll-fixtures/system-d6-files · built<br/>d6's YAML seams"]
        d6rec["D6Records<br/>reroll-fixtures/system-d6-files · built<br/>d6's stored records"]
        d6view["D6View<br/>reroll-fixtures/system-d6-files · built (U7)<br/>d6 shown: no words, no sheets, options in a plain list"]
        gh["GitHubReleases<br/>reroll-adapters/output/github-releases · built (U6)<br/>latest.json read once signed"]
        ghs["GitHubStore, StoreListFile, KeptTokens<br/>reroll-adapters/output/github-store · built (U11)<br/>a store's store.json read; the stores added and their tokens kept"]
        pc["ThisComputer<br/>reroll-app/desktop · built (U6)<br/>this computer's version and platform; a release's page opened in the browser"]
        df["DesktopFolder<br/>reroll-app/desktop · built (U11a)<br/>the content folder shown in the file manager; a zip picked"]
        zi["ZipInstaller<br/>reroll-adapters/output/content-yaml · built (U11a)<br/>a zip planned, unpacked inside its part and put in place"]
        fl["FolderLibrary<br/>reroll-adapters/output/content-yaml · built (U11b)<br/>the rules' shipped libraries and the player's books, their index and sections"]
        frs["FolderRulingsSource<br/>reroll-adapters/output/content-yaml · built (U11b)<br/>the rulings each book's rulings.json makes on others' sections"]
    end

    bbr --> bbd
    botd --> ucplay
    botd --> uccontent
    uid -.-> ucplay
    uid --> uccontent
    uid -.-> ucsave
    uid -.-> ucupdate
    uid -.-> ucstore
    bbd --> ucplay
    bbd --> uccontent
    bbd --> ucsave
    root -->|"binds"| bound
    root -->|"gives the tables"| yaml
    root -->|"hands StartRun"| seeds
    ucplay ---|"implemented by"| svc
    uccontent ---|"implemented by"| svc
    ucsave ---|"implemented by"| svc
    ucupdate ---|"implemented by"| svc
    ucstore ---|"implemented by"| svc
    ucplay ---|"Table, Session implemented by"| bound
    bound --> game
    game --> seam
    sysrules -->|"implements"| rules
    sysrules --> seam
    svc --> cs
    svc --> ps
    svc --> ss
    svc --> st
    svc --> rs
    svc --> tm
    rs ---|"implemented by"| gh
    tm ---|"implemented by"| pc
    svc --> cf
    svc --> ci
    svc --> ls
    svc --> rls
    cf ---|"implemented by"| df
    ci ---|"implemented by"| zi
    ls ---|"implemented by"| fl
    rls ---|"implemented by"| frs
    svc --> sl
    sl ---|"implemented by"| ghs
    bound --> sf
    bound --> sv
    sv ---|"implemented by"| d6view
    cs ---|"implemented by"| yaml
    ps ---|"implemented by"| pics
    ss ---|"implemented by"| seeds
    sf ---|"implemented by"| jsonf
    st ---|"implemented by"| files
    yaml --> sysfiles
    yaml --> storyfiles
    jsonf --> stored
    stored --> sysrec
    seam ---|"implemented by"| d6
    seam -.-|"implemented by"| dndsys
    sysfiles ---|"implemented by"| d6files
    storyfiles ---|"implemented by"| d6files
    sysrec ---|"implemented by"| d6rec

    classDef planned stroke-dasharray: 5 5
    class dndsys planned
```

Driving side:

| Port | Kind | Implemented by | Status | Plan |
|---|---|---|---|---|
| `AnswerDecision`, `ReplayRun` (`port.input.play`) | driving ports (use cases) | `AnswerDecisionService`, the run it carries on to kept by the `Autosave` its root hands it, if any, and told in `Answered.Next.autosaved`; `ReplayRunService`, telling whether the run played again is the same (`Replayed.Again.same`) | built | [22][p22] |
| `UndoAnswer` (`port.input.play`) | driving port (use case) | `UndoAnswerService`, by `Session.undone()`: the last answer taken back where the start's settings forgive it (`SystemSetting.forgiving`) or both it and what waits now are `Decision.revisable`, kept by the `Autosave` its root hands it, if any, as after an answer | built (the session layer) | engine-slices 52 |
| `ListAdventures`, `StartRun` (`port.input.content`) | driving ports (use cases) | `ListAdventuresService`, `StartRunService`; since U1 `ListAdventures` gives an `AdventureCard` each, sorted by title | built | [22][p22], [U1][u1] |
| `SettingsFor`, `ReadPicture` (`port.input.content`) | driving ports (use cases) | `SettingsForService` (an adventure opened, its `Table.settings` offered or its issues refused), `ReadPictureService` | built | [U1][u1] |
| `SaveRun`, `LoadRun` (`port.input.save`) | driving ports (use cases) | `SaveRunService`, `LoadRunService` | built | [23][p23] |
| `Autosave`, `ListSaves`, `DeleteSave` (`port.input.save`), `RestartRun` (`port.input.content`) | driving ports (use cases) | `AutosaveService`, called by `StartRunService`, `AnswerDecisionService` and `UndoAnswerService` where a root hands it them, one per root, and by no driver; `ListSavesService`, `DeleteSaveService`, `RestartRunService` | built (U3) | [U3][u3] |
| `CheckForUpdate`, `InstallUpdate` (`port.input.update`) | driving ports (use cases) | `CheckForUpdateService` (the newest release offered only when it is after the version installed and has an archive for this machine's `Platform`), `InstallUpdateService` (the release's page opened for the player to download it from) | built (U6) | [U6 in detail][u6] |
| `Table`, `Session` (`port.input.play`) | what a driver holds of an adventure and a run | `BoundTable`, `BoundSession` (`usecase`); `Session`'s `standsIn`, `visited` and `scenes` read by the bot (30) | built | [22][p22], [30][p30] |
| the random bot | driving adapter, `reroll-adapters/input/bot` | `RandomBot`: `StartRun`, `AnswerDecision` and `ReplayRun`, and nothing else of the application; its own dice are the kernel's `SeededDice` | built | [30][p30] |
| the bot's command line | driving adapter, `reroll-adapters/input/bot` | `BotCommandLine`: `ListAdventures`, and the bot's `StartRun`, `AnswerDecision` and `ReplayRun`; run by `reroll-app/headless`'s `main` | built | [31][p31] |
| the Compose UI | driving adapter, `reroll-adapters/input/ui-compose` | `ReRoll`: the menu's shelf through `ListAdventures` (U0); its cards, covers and filter, and the setup of a new run through `SettingsFor` and `ReadPicture` (U1); the other use cases with their screens, from U2 | built in part | [U0][u0], [U1][u1] |
| black-box contract (`blackbox/1`) | driving adapter beside the bot, `reroll-adapters/input/blackbox`, calling only the use cases above | `BlackBox`: `StartRun` for `start` and `restart`, `AnswerDecision` for `choose` and `act`, `SaveRun` and `LoadRun` for `save`, `load` and `noSuchSave`, `ListSaves` for `saves`, `DeleteSave` for `delete` (a save it does not list refused as `noSuchSave`), and each start and answer kept under its autosave by the `StartRun` and `AnswerDecision` its root hands it, over one `Autosave` (the session layer, engine-slices 52). Its runner, `reroll-app/headless`'s jvmTest, replays the d6 and D&D cases of `testing/blackbox/cases` | built, d6 cases (milestone A); the D&D ones D30's, compared in part since U10b | [blackbox.md][bb], [31][p31] |

Driven side:

| Port or seam | Kind | Implemented by | Status | Plan |
|---|---|---|---|---|
| `ContentSource` (`adventures`, `plugins`, `open`, `forget`) | driven port, `port.output` | `YamlContentSource` in `reroll-adapters/output/content-yaml` (built, 26b): the adventures it lists are the scan's `Catalog.adventures`, each as an `AdventureCard` since U1; `open` chooses the run's plugins, tells a refused choice, reads the content, and hands the adventure, with its id and the run's `Content.Read`, to the function its wiring gives, which makes the `Table` or refuses the run (`Opened`); one table an adventure, until `forget` (U11a) lets go of them after an install | built | [22][p22], [24][p24], [26][p26], [33][p33] |
| `PictureSource` (`read`) | driven port, `port.output` | `FilePictureSource` in `reroll-adapters/output/content-yaml` (built, U1): a picture's bytes at a `PicturePath` under the content folder, or `Missing` for a file that is not there, is a folder, or lies outside the folder through a link | built | [U1][u1] |
| `SeedSource` | driven port, `port.output` | `NumberedSeeds` in `reroll-app/headless` (built, 30; moved from `reroll-adapters/input/bot` in its validator round): `<prefix>-0`, `<prefix>-1`, …, handed to `StartRunService` by the composition root, a fresh one for each adventure the bot plays; a random one is Later | built | [22][p22], [30][p30], [Later][s145] |
| `SaveFormat` (typed) | driven port, `port.output`, held by the `BoundTable` | `JsonSaveFormat` in `reroll-adapters/output/save-json` (built, 28; JSON only since 32), encoding the records `StoredSaves` lays out with the rule system's `SystemRecords`; reading gives the save or the `SaveFlaw` that leaves the text unreadable | built | [23][p23], [28][p28] |
| `SystemView` (typed: `line`, `choices`, `party`, `playerDied`) | driven port, `port.output`, held by the `BoundTable` | `D6View` in `reroll-fixtures/system-d6-files` (built, U7), which shows nothing of d6's own; D&D's `DndView` in `reroll-adapters/output/dnd-view` (built in part, D29d1). What it gives is plain data of `port.input.shown`, which `Session` carries to the UI and the black box | built | [U7][u7] |
| `SaveStore` | driven port, `port.output` | `FileSaveStore` in `reroll-adapters/output/save-json` (built, 28, JVM): a folder for each adventure, a file for each save, replaced whole, its card beside it in a `.card` file, listed and deleted (U3) | built | [23][p23], [28][p28] |
| `ReleaseSource` (`latest`) | driven port, `port.output` | `GitHubReleases` in `reroll-adapters/output/github-releases` (built, U6): the newest release's `latest.json`, `Latest.Found` only once its Ed25519 signature is the release key's, else `Latest.Failed` | built | [U6 in detail][u6] |
| `StoreList` (`repos`, `keep`) | driven port, `port.output` | `StoreListFile` in `reroll-adapters/output/github-store` (built, U11 Store): the stores added, a repository a line, replaced whole beside the saves | built | [U11 Store in detail][u11store] |
| `StoreTokens` (`keep`, `forget`, `kept`, `token`) | driven port, `port.output` | `KeptTokens` in `reroll-adapters/output/github-store` (built, U11 Store): a store's token in the system's keychain (`SystemKeychain`, java-keyring), or kept only until the game closes where the keychain refuses it | built | [U11 Store in detail][u11store] |
| `StoreShelves` (`index`, `download`) | driven port, `port.output` | `GitHubStore` in `reroll-adapters/output/github-store` (built, U11 Store): a store's `store.json` from its `store` release, through GitHub's API with a token, anything else a `StoreIndex.Unread` in the player's words; a package's zip downloaded within its listed size and held to its SHA-256, a `Downloaded.Failed` otherwise; never an exception | built | [U11 Store in detail][u11store] |
| `StoreInstalls` (`installed`, `keep`) | driven port, `port.output` | `StoreInstallsFile` in `reroll-adapters/output/github-store` (built, U11 Store install): each package installed from a store, its store and its zip's SHA-256, a line each beside the saves | built | [U11 Store in detail][u11store] |
| `ContentFolder` (`open`, `pickZip`) | driven port, `port.output` | `DesktopFolder` in `reroll-app/desktop` (built, U11a): the player's content folder opened with `open`, `explorer` or `xdg-open`, and a zip picked with the system's file dialog; a phone answers with its file picker or share sheet | built | [U11a in detail][u11a] |
| `LibrarySource` (`books`, `section`) | driven port, `port.output` | `FolderLibrary` in `reroll-adapters/output/content-yaml` (built, U11b): each root's rules plugins' `library` folder, shipped, its `index.json`'s licence told, then the player's `library/<book>` folders, a book whose index cannot be read told with why; a section read only by a plain file name inside its book's folder | built | [U11b in detail][u11b] |
| `RulingsSource` (`rulings`, `section`) | driven port, `port.output` | `FolderRulingsSource` in `reroll-adapters/output/content-yaml` (built, U11b): each book's `rulings.json`, over the folders `FolderLibrary` finds | built | [U11b in detail][u11b] |
| `ContentInstaller` (`install`) | driven port, `port.output` | `ZipInstaller` in `reroll-adapters/output/content-yaml` (built, U11a): a zip read once, planned as one plugin or a book laid out as the content folder, refused in the player's words, unpacked under `.installing` with each path checked inside its part, and put in place | built | [U11a in detail][u11a] |
| `ThisMachine` (`version`, `platform`, `showRelease`) | driven port, `port.output` | `ThisComputer` in `reroll-app/desktop` (built, U6): the version the launcher tells, the `Platform` from the system's name and processor, and a release's page opened by the system's opener | built | [U6 in detail][u6] |
| `GameSystem` | plugin port (kernel seam) | `D6System` (built); `DndSystem` (D13) | built | [14.2][s142], [D&D 2][dseam] |
| `Rules` | the story's port to the rule system | `SystemRules` (internal to `run.turn`) | built | [18][p18] |
| `SystemFiles` (`entry(folder, item)`) | typed seam of the YAML adapter, `yaml.content`; the folders and the kind of id each holds are `SystemDefinition.contentKinds` | `D6Files` (built, 27); D&D's `DndFiles` in `reroll-adapters/output/dnd-files` (D29); the adapter tests' `CardFiles`, `D6Entries` | built (25) | [25][p25], [27][p27], [D&D 5.2][dyaml] |
| `StoryFiles` (`effect(name, args)`, `predicate(name, args)`, `check`, `encounter`) | typed seam of the YAML adapter, `yaml.adventure`: a system's own parts of an adventure | `D6Files` (built, 27); D&D's `DndFiles` in `reroll-adapters/output/dnd-files` (built, D29b3); the adapter tests' `D6Story`, which records what it is asked | built (26a) | [26][p26], [27][p27] |
| `SystemRecords` (`writeState`, `readState`, and a write and a read of each of a system's frames, resumes, effects and events) | typed seam of the save adapter, `save.system`, shared by every save format: each of a system's things stored as a `Kinded` name and fields, which the save namespaces with the system's id, and read back from the `Fields` of the record it was stored as; it was `SystemJson` of `json.save` before slice 32 | `D6Records` (built, 28 and 32); the JSON adapter's tests' `BoutRecords`; D&D's `DndRecords` in `reroll-adapters/output/dnd-files`, beside its `DndFiles` | built (32) | [28][p28], [32][p32] |

Changes to the seam are the plan's S1 to S12 ([14.2][s142]). S1, S2, S3 (the outcomes of an encounter), S5, S6 and
the kernel half of S9 are built; the others are planned or Later. Seam parameters whose only reader is a rule system
are a recorded exception to rule 5: [#243](https://github.com/yonatankarp/re-roll/issues/243).

### 4.1 Where the type parameters are bound

A rule system brings eight classes of its own: state, check, encounter, frame, effect, predicate, event and resume.
They are bound in as few places as the language allows ([14.1][s141]), so the application and the UI are free of
them:

| Where | What | Status |
|---|---|---|
| `GameSystem` (kernel) | the seam, generic in all eight | built |
| `DndSystem` (`reroll-plugins/dnd`) | the D&D rules bind all eight of their own | built (D13, the encounter D14a) |
| `Adventure` (story) | generic in effect, predicate, check and encounter | built |
| `Game<S, C, N, F, E, P, V, R>` (`reroll-domain/run`) | holds the system, a `GameSystem` in all eight, and the adventure, an `Adventure<E, P, C, N>`, so the adventure's four classes are the system's; every pure function of a run is a member or takes one: the fold, `apply`, is a member, the opening an extension in `run.start`, settling (with the policy's answers), `pending`, `step` and `start` extensions in `run.turn`, and a log's `fold`, `replay` and `resume` extensions in `run.log` | built, [16][p16] to [21][p21] |
| `BoundTable`, `BoundSession` (`application.usecase`, in `reroll-application/usecase`) | the one generic pair in the application; they implement `Table` and `Session`, which have no type parameter. `BoundSession` is internal: only its table and itself make one. The table holds its saves' format, a `SaveFormat` in the system's state, frame, resume, effect and event, and its view, a `SystemView` in the system's state, frame, resume and event (U7) | built, [22][p22], [23][p23], [U7][u7] |
| `SystemFiles`, `StoryFiles` (`reroll-adapters/output/content-yaml`), `SystemRecords` (`reroll-adapters/output/save`) | the typed seams of the adapters, implemented once per system: `SystemFiles<T>` is generic in the system's content entry, `StoryFiles<E, P, C, N>` in its effect, predicate, check and encounter, `SystemRecords<S, F, R, E, V>` in its state, frame, resume, effect and event | `SystemFiles` built, [25][p25]; `StoryFiles` built, [26][p26]; `SystemRecords` built, [32][p32] |
| `StoredSaves<S, F, R, E, V>` (`reroll-adapters/output/save`), `JsonSaveFormat<S, F, R, E, V>` (`reroll-adapters/output/save-json`) | generic in the five classes a save holds, taken from the `SystemRecords` each is handed | built, [28][p28], [32][p32] |
| `YamlContentSource<T, E, P, C, N>` (`reroll-adapters/output/content-yaml`) | generic in the system's content entry and its four adventure parts; handed a function from an adventure's id, its `Adventure<E, P, C, N>` and the run's `Content.Read<T, E, P, C, N>` to an `Opened`, so it reads no use case and builds no `Game` | built, [26][p26] (section 35), [33][p33] |
| the composition roots (`reroll-app/headless` and `reroll-app/desktop`, through `reroll-app/installed`) | one line per installed system, where the concrete classes are known and the compiler infers all eight: `installed(storage, roots, definition, files, story) { id, adventure, content -> Bound.Ready(system, records, view) }`, the system's `YamlContentSource`, whose function builds `BoundTable(id, Game(system, adventure), JsonSaveFormat(records), view, presentation)` from what the run's content binds, or refuses the adventure for a `Bound.Refused`'s issues (D30); d6's is `d6Adventures`, with `D6View` | built in `reroll-app/installed` (moved from `reroll-app/headless` in U10b), [31][p31]; read by `reroll-app/headless` and, for D&D, `reroll-app/desktop` |

No cast anywhere: a `Table` is made by generic code that still knows the types. **The UI sees only `Session`.** What
it shows of a system's state (a character sheet, the board) has to be a member of `Session` that the system fills
through a seam member added when its reader exists: the driven port `SystemView` since U7, whose plain data in
`port.input.shown` is all the UI reads of a rule system. That cost is open as
[#245](https://github.com/yonatankarp/re-roll/issues/245). A save passes through the application as text it does not
read, so saving is two ports: the typed `SaveFormat` and the `SaveStore` of named texts. Whether a save holds the
event log at all is [#242](https://github.com/yonatankarp/re-roll/issues/242).

## 5. Level 4: classes

The class diagrams are generated from the compiled classes by `reroll-tools/architecture`, not drawn by hand: one page
per main package of every module, and the views below. `./gradlew check` fails when a page or a region of this
file marked `generated` differs from what the code gives, so they are always of the commit they are in; regenerate
with `./gradlew :reroll-tools:architecture:generate` and commit. What they leave out or fold (the members the compiler
writes, private members, a nested value class folded into its owner's box) and which types each view names are set in
`reroll-tools/architecture/src/main/kotlin/.../ArchitectureSettings.kt`, never in the output.

How to read them: a box is a class with its public (`+`), internal (`~`) and protected (`#`) members; underlined ones
are its companion's, italic ones abstract. `value Id(slug: Slug)` in a box is a value class nested in it. A solid
triangle arrow points to the class extended, a dashed one to the interface implemented, labelled with the type
arguments. A diamond arrow is a property whose type is nested in its class, a plain arrow any other property whose
type is a box; a dotted arrow is a property that refers to another box by its nested id. A box with no members drawn
only as the end of a triangle arrow belongs to another package. Arrows come from every property, private ones
included, so a box can hold more than its members show: what a class holds is its structure.

<!-- generated: index -->
| Module | Packages |
|---|---|
| `reroll-app/desktop` | [`desktop`](classes/reroll-app/desktop/desktop.md) |
| `reroll-app/headless` | [`headless`](classes/reroll-app/headless/headless.md), [`headless.replay`](classes/reroll-app/headless/headless.replay.md) |
| `reroll-app/installed` | [`installed`](classes/reroll-app/installed/installed.md) |
| `reroll-application/port` | [`application.port.input.content`](classes/reroll-application/port/application.port.input.content.md), [`application.port.input.library`](classes/reroll-application/port/application.port.input.library.md), [`application.port.input.picture`](classes/reroll-application/port/application.port.input.picture.md), [`application.port.input.play`](classes/reroll-application/port/application.port.input.play.md), [`application.port.input.print`](classes/reroll-application/port/application.port.input.print.md), [`application.port.input.save`](classes/reroll-application/port/application.port.input.save.md), [`application.port.input.shown`](classes/reroll-application/port/application.port.input.shown.md), [`application.port.input.sound`](classes/reroll-application/port/application.port.input.sound.md), [`application.port.input.store`](classes/reroll-application/port/application.port.input.store.md), [`application.port.input.update`](classes/reroll-application/port/application.port.input.update.md), [`application.port.output`](classes/reroll-application/port/application.port.output.md) |
| `reroll-application/usecase` | [`application.usecase`](classes/reroll-application/usecase/application.usecase.md) |
| `reroll-domain/kernel` | [`kernel.actor`](classes/reroll-domain/kernel/kernel.actor.md), [`kernel.check`](classes/reroll-domain/kernel/kernel.check.md), [`kernel.content`](classes/reroll-domain/kernel/kernel.content.md), [`kernel.decision`](classes/reroll-domain/kernel/kernel.decision.md), [`kernel.dice`](classes/reroll-domain/kernel/kernel.dice.md), [`kernel.encounter`](classes/reroll-domain/kernel/kernel.encounter.md), [`kernel.event`](classes/reroll-domain/kernel/kernel.event.md), [`kernel.frame`](classes/reroll-domain/kernel/kernel.frame.md), [`kernel.library`](classes/reroll-domain/kernel/kernel.library.md), [`kernel.plugin`](classes/reroll-domain/kernel/kernel.plugin.md), [`kernel.selection`](classes/reroll-domain/kernel/kernel.selection.md), [`kernel.system`](classes/reroll-domain/kernel/kernel.system.md), [`kernel.version`](classes/reroll-domain/kernel/kernel.version.md) |
| `reroll-domain/run` | [`run.log`](classes/reroll-domain/run/run.log.md), [`run.start`](classes/reroll-domain/run/run.start.md), [`run.state`](classes/reroll-domain/run/run.state.md), [`run.turn`](classes/reroll-domain/run/run.turn.md) |
| `reroll-domain/story` | [`story.adventure`](classes/reroll-domain/story/story.adventure.md), [`story.finding`](classes/reroll-domain/story/story.finding.md), [`story.frame`](classes/reroll-domain/story/story.frame.md), [`story.party`](classes/reroll-domain/story/story.party.md), [`story.scene`](classes/reroll-domain/story/story.scene.md), [`story.state`](classes/reroll-domain/story/story.state.md) |
| `reroll-fixtures/system-d6` | [`fixtures.d6`](classes/reroll-fixtures/system-d6/fixtures.d6.md) |
| `reroll-fixtures/system-d6-files` | [`fixtures.d6.save`](classes/reroll-fixtures/system-d6-files/fixtures.d6.save.md), [`fixtures.d6.view`](classes/reroll-fixtures/system-d6-files/fixtures.d6.view.md), [`fixtures.d6.yaml`](classes/reroll-fixtures/system-d6-files/fixtures.d6.yaml.md) |
| `reroll-fixtures/test-kit` | [`fixtures.adventure`](classes/reroll-fixtures/test-kit/fixtures.adventure.md), [`fixtures.dice`](classes/reroll-fixtures/test-kit/fixtures.dice.md), [`fixtures.play`](classes/reroll-fixtures/test-kit/fixtures.play.md), [`fixtures.seed`](classes/reroll-fixtures/test-kit/fixtures.seed.md) |
| `reroll-plugins/dnd` | [`dnd.ability`](classes/reroll-plugins/dnd/dnd.ability.md), [`dnd.action`](classes/reroll-plugins/dnd/dnd.action.md), [`dnd.character`](classes/reroll-plugins/dnd/dnd.character.md), [`dnd.check`](classes/reroll-plugins/dnd/dnd.check.md), [`dnd.condition`](classes/reroll-plugins/dnd/dnd.condition.md), [`dnd.creature`](classes/reroll-plugins/dnd/dnd.creature.md), [`dnd.creature.form`](classes/reroll-plugins/dnd/dnd.creature.form.md), [`dnd.creature.size`](classes/reroll-plugins/dnd/dnd.creature.size.md), [`dnd.creature.type`](classes/reroll-plugins/dnd/dnd.creature.type.md), [`dnd.damage`](classes/reroll-plugins/dnd/dnd.damage.md), [`dnd.dice`](classes/reroll-plugins/dnd/dnd.dice.md), [`dnd.difficulty`](classes/reroll-plugins/dnd/dnd.difficulty.md), [`dnd.disease`](classes/reroll-plugins/dnd/dnd.disease.md), [`dnd.encounter`](classes/reroll-plugins/dnd/dnd.encounter.md), [`dnd.environment`](classes/reroll-plugins/dnd/dnd.environment.md), [`dnd.equipment`](classes/reroll-plugins/dnd/dnd.equipment.md), [`dnd.feature`](classes/reroll-plugins/dnd/dnd.feature.md), [`dnd.fog`](classes/reroll-plugins/dnd/dnd.fog.md), [`dnd.formula`](classes/reroll-plugins/dnd/dnd.formula.md), [`dnd.grid`](classes/reroll-plugins/dnd/dnd.grid.md), [`dnd.grid.area`](classes/reroll-plugins/dnd/dnd.grid.area.md), [`dnd.grid.battlemap`](classes/reroll-plugins/dnd/dnd.grid.battlemap.md), [`dnd.grid.ground`](classes/reroll-plugins/dnd/dnd.grid.ground.md), [`dnd.health`](classes/reroll-plugins/dnd/dnd.health.md), [`dnd.monster`](classes/reroll-plugins/dnd/dnd.monster.md), [`dnd.progression`](classes/reroll-plugins/dnd/dnd.progression.md), [`dnd.rest`](classes/reroll-plugins/dnd/dnd.rest.md), [`dnd.shop`](classes/reroll-plugins/dnd/dnd.shop.md), [`dnd.sight`](classes/reroll-plugins/dnd/dnd.sight.md), [`dnd.spellcasting`](classes/reroll-plugins/dnd/dnd.spellcasting.md), [`dnd.state`](classes/reroll-plugins/dnd/dnd.state.md), [`dnd.system`](classes/reroll-plugins/dnd/dnd.system.md), [`dnd.treasure`](classes/reroll-plugins/dnd/dnd.treasure.md) |
| `reroll-tools/cli` | [`tools`](classes/reroll-tools/cli/tools.md), [`tools.narration`](classes/reroll-tools/cli/tools.narration.md), [`tools.store`](classes/reroll-tools/cli/tools.store.md) |
| `reroll-tools/fidelity` | [`fidelity`](classes/reroll-tools/fidelity/fidelity.md), [`fidelity.readaloud`](classes/reroll-tools/fidelity/fidelity.readaloud.md) |
| `reroll-tools/importer` | [`importer.approve`](classes/reroll-tools/importer/importer.approve.md), [`importer.draft`](classes/reroll-tools/importer/importer.draft.md), [`importer.glossary`](classes/reroll-tools/importer/importer.glossary.md), [`importer.json`](classes/reroll-tools/importer/importer.json.md), [`importer.library`](classes/reroll-tools/importer/importer.library.md), [`importer.model`](classes/reroll-tools/importer/importer.model.md), [`importer.page`](classes/reroll-tools/importer/importer.page.md), [`importer.picture`](classes/reroll-tools/importer/importer.picture.md), [`importer.rulings`](classes/reroll-tools/importer/importer.rulings.md), [`importer.value`](classes/reroll-tools/importer/importer.value.md), [`importer.world`](classes/reroll-tools/importer/importer.world.md), [`importer.yaml`](classes/reroll-tools/importer/importer.yaml.md) |
| `reroll-tools/importer-dnd` | [`importer.dnd`](classes/reroll-tools/importer-dnd/importer.dnd.md), [`importer.dnd.srd`](classes/reroll-tools/importer-dnd/importer.dnd.srd.md) |
| `reroll-tools/notices` | [`notices`](classes/reroll-tools/notices/notices.md) |
| `third-party/concentus` |  |
| `reroll-adapters/input/blackbox` | [`blackbox`](classes/reroll-adapters/input/blackbox/blackbox.md) |
| `reroll-adapters/input/bot` | [`bot`](classes/reroll-adapters/input/bot/bot.md) |
| `reroll-adapters/input/ui-compose` | [`ui`](classes/reroll-adapters/input/ui-compose/ui.md), [`ui.audio`](classes/reroll-adapters/input/ui-compose/ui.audio.md), [`ui.board`](classes/reroll-adapters/input/ui-compose/ui.board.md), [`ui.creation`](classes/reroll-adapters/input/ui-compose/ui.creation.md), [`ui.dice`](classes/reroll-adapters/input/ui-compose/ui.dice.md), [`ui.frame`](classes/reroll-adapters/input/ui-compose/ui.frame.md), [`ui.library`](classes/reroll-adapters/input/ui-compose/ui.library.md), [`ui.look`](classes/reroll-adapters/input/ui-compose/ui.look.md), [`ui.moment`](classes/reroll-adapters/input/ui-compose/ui.moment.md), [`ui.preferences`](classes/reroll-adapters/input/ui-compose/ui.preferences.md), [`ui.print`](classes/reroll-adapters/input/ui-compose/ui.print.md), [`ui.saves`](classes/reroll-adapters/input/ui-compose/ui.saves.md), [`ui.sheet`](classes/reroll-adapters/input/ui-compose/ui.sheet.md), [`ui.shelf`](classes/reroll-adapters/input/ui-compose/ui.shelf.md), [`ui.store`](classes/reroll-adapters/input/ui-compose/ui.store.md), [`ui.table`](classes/reroll-adapters/input/ui-compose/ui.table.md), [`ui.update`](classes/reroll-adapters/input/ui-compose/ui.update.md) |
| `reroll-adapters/output/content-yaml` | [`yaml.adventure`](classes/reroll-adapters/output/content-yaml/yaml.adventure.md), [`yaml.art`](classes/reroll-adapters/output/content-yaml/yaml.art.md), [`yaml.check`](classes/reroll-adapters/output/content-yaml/yaml.check.md), [`yaml.content`](classes/reroll-adapters/output/content-yaml/yaml.content.md), [`yaml.document`](classes/reroll-adapters/output/content-yaml/yaml.document.md), [`yaml.install`](classes/reroll-adapters/output/content-yaml/yaml.install.md), [`yaml.library`](classes/reroll-adapters/output/content-yaml/yaml.library.md), [`yaml.plugin`](classes/reroll-adapters/output/content-yaml/yaml.plugin.md), [`yaml.run`](classes/reroll-adapters/output/content-yaml/yaml.run.md), [`yaml.sound`](classes/reroll-adapters/output/content-yaml/yaml.sound.md), [`yaml.system`](classes/reroll-adapters/output/content-yaml/yaml.system.md) |
| `reroll-adapters/output/dnd-files` | [`dnd.rulebook`](classes/reroll-adapters/output/dnd-files/dnd.rulebook.md), [`dnd.save`](classes/reroll-adapters/output/dnd-files/dnd.save.md), [`dnd.yaml`](classes/reroll-adapters/output/dnd-files/dnd.yaml.md) |
| `reroll-adapters/output/dnd-view` | [`dnd.view`](classes/reroll-adapters/output/dnd-view/dnd.view.md), [`dnd.view.board`](classes/reroll-adapters/output/dnd-view/dnd.view.board.md), [`dnd.view.card`](classes/reroll-adapters/output/dnd-view/dnd.view.card.md), [`dnd.view.choice`](classes/reroll-adapters/output/dnd-view/dnd.view.choice.md), [`dnd.view.creation`](classes/reroll-adapters/output/dnd-view/dnd.view.creation.md), [`dnd.view.cue`](classes/reroll-adapters/output/dnd-view/dnd.view.cue.md), [`dnd.view.ending`](classes/reroll-adapters/output/dnd-view/dnd.view.ending.md), [`dnd.view.line`](classes/reroll-adapters/output/dnd-view/dnd.view.line.md), [`dnd.view.rest`](classes/reroll-adapters/output/dnd-view/dnd.view.rest.md), [`dnd.view.roll`](classes/reroll-adapters/output/dnd-view/dnd.view.roll.md), [`dnd.view.sheet`](classes/reroll-adapters/output/dnd-view/dnd.view.sheet.md), [`dnd.view.shop`](classes/reroll-adapters/output/dnd-view/dnd.view.shop.md), [`dnd.view.words`](classes/reroll-adapters/output/dnd-view/dnd.view.words.md) |
| `reroll-adapters/output/github-releases` | [`github.release`](classes/reroll-adapters/output/github-releases/github.release.md) |
| `reroll-adapters/output/github-store` | [`github.store`](classes/reroll-adapters/output/github-store/github.store.md) |
| `reroll-adapters/output/save` | [`save.record`](classes/reroll-adapters/output/save/save.record.md), [`save.run`](classes/reroll-adapters/output/save/save.run.md), [`save.system`](classes/reroll-adapters/output/save/save.system.md) |
| `reroll-adapters/output/save-json` | [`json.save`](classes/reroll-adapters/output/save-json/json.save.md), [`json.store`](classes/reroll-adapters/output/save-json/json.store.md) |
<!-- end generated: index -->

### 5.1 The rule-system seam

`GameSystem`, the bounds of its eight type parameters, and what its functions take and give.

<!-- generated: seam -->
```mermaid
classDiagram
    class `Check` {
        <<interface>>
        +references: List#lt;ContentId#gt;
    }
    class `CheckResult`~out V : SystemEvent, out F : SystemFrame, out R : Resume#lt;F#gt;~ {
        +events: List#lt;Occurrence#lt;V#gt;#gt;
        +next: List#lt;Next#lt;F, R#gt;#gt;
        +outcome: Outcomes.Key
    }
    class `Decision`~out F : Frame, out R : Resume#lt;F#gt;~ {
        <<data>>
        +accepts(answer: Option.Id) Boolean
        +actor: ActorId
        +answered(answer: Option.Id) F
        +id: String
        +invoke(id: String, actor: ActorId, prompt: String, options: List#lt;Option#gt;, resume: R, revisable: Boolean, text: TextAnswer?)$ Decision#lt;F, R#gt;
        +options: List#lt;Option#gt;
        +prompt: String
        +resume: R
        +revisable: Boolean
        +takes(answer: Option.Id) Boolean
        +text: TextAnswer?
    }
    class `Encounter` {
        <<interface>>
        value Id(value: String)
        +id: Encounter.Id
        +references: List#lt;ContentId#gt;
    }
    class `Encounter.Options` {
        <<data>>
        +canFlee: Boolean
        +defeatContinues: Boolean
        +standOffWins: Boolean
    }
    class `Encounter.Outcome` {
        <<enum>>
        Victory
        Defeat
        Flee
    }
    class `GameSystem`~State : SystemState, AnyCheck : Check, AnyEncounter : Encounter, OwnFrame : SystemFrame, Effect : SystemEffect, Predicate : SystemPredicate, OwnEvent : SystemEvent, OwnResume : Resume#lt;OwnFrame#gt;~ {
        <<abstract>>
        +applyEffect(effect: Effect, state: State, dice: Dice)* SystemResult#lt;OwnEvent, OwnFrame, OwnResume#gt;
        +applyEvent(state: State, event: OwnEvent)* State
        +createRun(setup: RunSetup)* State
        #decideCheck(asked: AnyCheck, state: State, dice: Dice)* CheckResult#lt;OwnEvent, OwnFrame, OwnResume#gt;
        #decidePolicy(decision: Decision#lt;OwnFrame, OwnResume#gt;, state: State, dice: Dice)* Option.Id
        +definition: SystemDefinition
        +holds(predicate: Predicate, state: State)* Boolean
        +nextDecision(state: State) Decision#lt;OwnFrame, OwnResume#gt;?
        +policy(decision: Decision#lt;OwnFrame, OwnResume#gt;, state: State, dice: Dice) Option.Id
        +resolveCheck(asked: AnyCheck, state: State, dice: Dice) CheckResult#lt;OwnEvent, OwnFrame, OwnResume#gt;
        +rests(state: State) List#lt;RestOption#lt;Effect#gt;#gt;
        +runFrame(frame: OwnFrame, state: State, dice: Dice)* SystemResult#lt;OwnEvent, OwnFrame, OwnResume#gt;
        +sceneActions(state: State) List#lt;SceneAction#lt;Effect#gt;#gt;
        +sceneEntered(state: State) List#lt;OwnEvent#gt;
        +stands(frame: OwnFrame, state: State) Boolean
        +startEncounter(encounter: AnyEncounter, options: Encounter.Options, state: State, dice: Dice)* SystemResult#lt;OwnEvent, OwnFrame, OwnResume#gt;
        +tactical(decision: Decision#lt;OwnFrame, OwnResume#gt;, state: State, dice: Dice) Option.Id?
    }
    class `NarrativeEvent` {
        <<sealed interface>>
    }
    class `NarrativeEvent.ActorDefeated` {
        <<data>>
        +actor: ActorId
    }
    class `NarrativeEvent.ActorDowned` {
        <<data>>
        +actor: ActorId
    }
    class `NarrativeEvent.EncounterEnded` {
        <<data>>
        +encounter: Encounter.Id
        +outcome: Encounter.Outcome
    }
    class `NarrativeEvent.EncounterStarted` {
        <<data>>
        +encounter: Encounter.Id
    }
    class `NarrativeEvent.GmOpportunity` {
        <<data object>>
    }
    class `NarrativeEvent.LevelGained` {
        <<data>>
        +actor: ActorId
    }
    class `NarrativeEvent.PartyDefeated` {
        <<data object>>
    }
    class `Next`~out F : Frame, out R : Resume#lt;F#gt;~ {
        <<sealed interface>>
    }
    class `Next.Ask`~out F : Frame, out R : Resume#lt;F#gt;~ {
        <<data>>
        +decision: Decision#lt;F, R#gt;
    }
    class `Next.Run`~out F : Frame~ {
        <<data>>
        +frame: F
    }
    class `Occurrence`~out V : SystemEvent~ {
        <<sealed interface>>
    }
    class `Occurrence.Own`~out V : SystemEvent~ {
        <<data>>
        +event: V
    }
    class `Occurrence.Told` {
        <<data>>
        +event: NarrativeEvent
    }
    class `Resume`~out F : Frame~ {
        <<interface>>
        +answered(answer: Option.Id)* F
    }
    class `RunSetup` {
        +dice: Dice
        +party: List#lt;RunSetup.Member#gt;
        +settings: Map#lt;SystemSetting.Id, Option.Id#gt;
    }
    class `RunSetup.Member` {
        <<data>>
        +id: ActorId
        +name: String
        +role: RunSetup.Member.Role
    }
    class `RunSetup.Member.Role` {
        <<enum>>
        Player
        Companion
    }
    class `SystemDefinition` {
        +contentKinds: Map#lt;String, ContentKind#gt;
        +id: PluginId
        +outcomes: Outcomes
        +settings: List#lt;SystemSetting#gt;
        +version: Version
    }
    class `SystemEffect` {
        <<interface>>
        +references: List#lt;ContentId#gt;
    }
    class `SystemEvent` {
        <<interface>>
    }
    class `SystemFrame` {
        <<interface>>
    }
    class `SystemPredicate` {
        <<interface>>
    }
    class `SystemResult`~out V : SystemEvent, out F : SystemFrame, out R : Resume#lt;F#gt;~ {
        +events: List#lt;Occurrence#lt;V#gt;#gt;
        +next: List#lt;Next#lt;F, R#gt;#gt;
    }
    class `SystemState` {
        <<interface>>
    }
    `Frame` <|.. `SystemFrame`
    `NarrativeEvent` <|.. `NarrativeEvent.ActorDefeated`
    `NarrativeEvent` <|.. `NarrativeEvent.ActorDowned`
    `NarrativeEvent` <|.. `NarrativeEvent.EncounterEnded`
    `NarrativeEvent` <|.. `NarrativeEvent.EncounterStarted`
    `NarrativeEvent` <|.. `NarrativeEvent.GmOpportunity`
    `NarrativeEvent` <|.. `NarrativeEvent.LevelGained`
    `NarrativeEvent` <|.. `NarrativeEvent.PartyDefeated`
    `Next` <|.. `Next.Ask` : Next#lt;F, R#gt;
    `Next` <|.. `Next.Run` : Next#lt;F, Nothing#gt;
    `Occurrence` <|.. `Occurrence.Own` : Occurrence#lt;V#gt;
    `Occurrence` <|.. `Occurrence.Told` : Occurrence#lt;Nothing#gt;
    `CheckResult` --> `Next` : next
    `CheckResult` --> `Occurrence` : events
    `GameSystem` --> `SystemDefinition` : definition
    `NarrativeEvent.EncounterEnded` --> `Encounter.Outcome` : outcome
    `NarrativeEvent.EncounterEnded` ..> `Encounter` : encounter
    `NarrativeEvent.EncounterStarted` ..> `Encounter` : encounter
    `Next.Ask` --> `Decision` : decision
    `Occurrence.Told` --> `NarrativeEvent` : event
    `RunSetup.Member` *-- `RunSetup.Member.Role` : role
    `RunSetup` *-- `RunSetup.Member` : party
    `SystemResult` --> `Next` : next
    `SystemResult` --> `Occurrence` : events
```
<!-- end generated: seam -->

### 5.2 The story's frames and results

`StoryFrame` and its variants, `StoryResult`, `Rules`, `StoryDecision`.

<!-- generated: story frames -->
```mermaid
classDiagram
    class `Rules`~E : SystemEffect, in P : SystemPredicate, in C : Check, in N : Encounter, out X : Any~ {
        <<interface>>
        +apply(effect: E)* X
        +entered() X?
        +holds(predicate: P)* Boolean
        +resolve(check: C, dice: Dice)* Rules.Resolved#lt;X#gt;
        +rests() List#lt;RestOption#lt;E#gt;#gt;
        +sceneActions() List#lt;SceneAction#lt;E#gt;#gt;
        +start(encounter: N, options: Encounter.Options)* X
    }
    class `Rules.Resolved`~out X : Any~ {
        +made: X
        +outcome: Outcomes.Key
    }
    class `StoryDecision` {
        <<sealed interface>>
    }
    class `StoryDecision.Asked` {
        +actions: Set#lt;Option.Id#gt;
        +decision: Decision#lt;StoryFrame.ResolveChoice, Resume#lt;StoryFrame.ResolveChoice#gt;#gt;
        +rests: Set#lt;Option.Id#gt;
    }
    class `StoryDecision.Asked.OnOffer` {
        <<data>>
        +answered(answer: Option.Id) StoryFrame.ResolveChoice
        +options: List#lt;Option.Id#gt;
        +scene: Scene.Id
    }
    class `StoryDecision.DeadEnd` {
        <<data object>>
    }
    class `StoryDecision.Ending` {
        <<data object>>
    }
    class `StoryFrame`~out E : SystemEffect~ {
        <<sealed interface>>
    }
    class `StoryFrame.AfterEncounter`~out E : SystemEffect~ {
        <<data>>
        +effects: List#lt;StoryEffect#lt;E#gt;#gt;
        +encounter: Encounter.Id
        +invoke(encounter: Encounter.Id, effects: List#lt;StoryEffect#lt;E#gt;#gt;)$ StoryFrame.AfterEncounter#lt;E#gt;
    }
    class `StoryFrame.ApplyEffects`~out E : SystemEffect~ {
        <<data>>
        +effects: Effects#lt;E#gt;
        +invoke(effects: Effects#lt;E#gt;)$ StoryFrame.ApplyEffects#lt;E#gt;
    }
    class `StoryFrame.Director` {
        <<data object>>
    }
    class `StoryFrame.EnterScene` {
        <<data>>
        +scene: Scene.Id
    }
    class `StoryFrame.ResolveChoice` {
        <<data>>
        +answer: Option.Id
        +scene: Scene.Id
    }
    class `StoryResult`~out E : SystemEffect, out X : Any~ {
        +events: List#lt;StoryEvent#gt;
        +follows: X?
        +frames: List#lt;StoryFrame#lt;E#gt;#gt;
        +made: X?
    }
    `Frame` <|.. `StoryFrame`
    `Resume` <|.. `StoryDecision.Asked.OnOffer` : Resume#lt;StoryFrame.ResolveChoice#gt;
    `StoryDecision` <|.. `StoryDecision.Asked`
    `StoryDecision` <|.. `StoryDecision.DeadEnd`
    `StoryDecision` <|.. `StoryDecision.Ending`
    `StoryFrame` <|.. `StoryFrame.AfterEncounter` : StoryFrame#lt;E#gt;
    `StoryFrame` <|.. `StoryFrame.ApplyEffects` : StoryFrame#lt;E#gt;
    `StoryFrame` <|.. `StoryFrame.Director` : StoryFrame#lt;Nothing#gt;
    `StoryFrame` <|.. `StoryFrame.EnterScene` : StoryFrame#lt;Nothing#gt;
    `StoryFrame` <|.. `StoryFrame.ResolveChoice` : StoryFrame#lt;Nothing#gt;
    `StoryDecision.Asked` --> `StoryFrame.ResolveChoice` : decision
    `StoryResult` --> `StoryFrame` : frames
```
<!-- end generated: story frames -->

### 5.3 The adventure aggregate

`Adventure` and what it owns (`Scene`, `Choice`, `Clock`, `Npc`, `Secret`, `Faction`, `Variant`, `Beat`, `Party`),
and what refers to what by id.

<!-- generated: adventure -->
```mermaid
classDiagram
    class `Adventure`~out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter~ {
        ~beats: List#lt;Beat#lt;P#gt;#gt;
        +begin() StoryState
        ~clock(id: Clock.Id) Clock#lt;E#gt;
        ~encounter(id: Encounter.Id) EncounterOutcomes#lt;E, N#gt;?
        +encounters: List#lt;EncounterOutcomes#lt;E, N#gt;#gt;
        +of(outcomes: Outcomes, startScene: Scene.Id, resources: Map#lt;ResourceId, Int#gt;, scenes: List#lt;Scene#lt;E, P, C#gt;#gt;, npcs: List#lt;Npc#gt;, factions: List#lt;Faction#lt;E#gt;#gt;, secrets: List#lt;Secret#gt;, variants: List#lt;Variant#lt;E#gt;#gt;, beats: List#lt;Beat#lt;P#gt;#gt;, encounters: List#lt;EncounterOutcomes#lt;E, N#gt;#gt;, party: Party)$ AdventureResult#lt;E, P, C, N#gt;
        ~outcomes: Outcomes
        +party: Party
        +references: List#lt;ContentId#gt;
        +scene(id: Scene.Id) Scene#lt;E, P, C#gt;
        +sceneIds: List#lt;Scene.Id#gt;
        ~secret(id: Secret.Id) Secret
        ~startScene: Scene.Id
        ~variants: List#lt;Variant#lt;E#gt;#gt;
    }
    class `Beat`~out P : SystemPredicate~ {
        value Id(slug: Slug)
        +condition: Condition#lt;P#gt;?
        +id: Beat.Id
        +scene: Scene.Id
        +weight: Int
    }
    class `Choice`~out E : SystemEffect, out P : SystemPredicate, out C : Check~ {
        <<sealed interface>>
        value Id(slug: Slug)
        +branches: List#lt;Effects#lt;E#gt;#gt;
        +condition: Condition#lt;P#gt;?
        +id: Choice.Id?
        +isOpen(story: Story, rules: Rules#lt;*, P, *, *, *#gt;) Boolean
        +label: String
    }
    class `Choice.Check`~out E : SystemEffect, out P : SystemPredicate, out C : Check~ {
        +branches: List#lt;Effects#lt;E#gt;#gt;
        ~check: C
        +condition: Condition#lt;P#gt;?
        +id: Choice.Id?
        +label: String
        ~result(outcome: Outcomes.Key, outcomes: Outcomes) Effects#lt;E#gt;
        ~resultNames: Set#lt;Outcomes.Name#gt;
    }
    class `Choice.Direct`~out E : SystemEffect, out P : SystemPredicate~ {
        +branches: List#lt;Effects#lt;E#gt;#gt;
        +condition: Condition#lt;P#gt;?
        ~effects: Effects#lt;E#gt;
        +id: Choice.Id?
        +label: String
    }
    class `Clock`~out E : SystemEffect~ {
        value Id(slug: Slug)
        +advanced(value: Int, by: Int) Int
        +crossed(before: Int, after: Int) List#lt;StoryEffect#lt;E#gt;#gt;
        +id: Clock.Id
        +label: String
        +max: Int
        +thresholds: List#lt;Clock.Threshold#lt;E#gt;#gt;
    }
    class `Clock.Threshold`~out E : SystemEffect~ {
        +effects: Effects#lt;E#gt;
        +value: Int
    }
    class `Faction`~out E : SystemEffect~ {
        value Id(slug: Slug)
        +clocks: List#lt;Clock#lt;E#gt;#gt;
        +goal: String
        +id: Faction.Id
        +name: String
    }
    class `Npc` {
        value Id(slug: Slug)
        +attitude: Int
        +id: Npc.Id
        +knows: List#lt;Secret.Id#gt;
        +motive: String
        +name: String
        +pronouns: String
        +statsId: ContentId?
    }
    class `Party` {
        +companions(dice: Dice) Map#lt;ActorId, Companion#gt;
    }
    class `Scene`~out E : SystemEffect, out P : SystemPredicate, out C : Check~ {
        value Id(slug: Slug)
        +choices: List#lt;Choice#lt;E, P, C#gt;#gt;
        +id: Scene.Id
        +isEnding: Boolean
        +rest: Boolean
        +text(story: Story, rules: Rules#lt;*, P, *, *, *#gt;) String
        ~textVariants: List#lt;Scene.TextVariant#lt;P#gt;#gt;
    }
    class `Scene.TextVariant`~out P : SystemPredicate~ {
        +condition: Condition#lt;P#gt;
        +text: String
    }
    class `Secret` {
        value Id(slug: Slug)
        +clueIn(scene: Scene.Id?) Clue
        +clues: List#lt;Clue#gt;
        +id: Secret.Id
        +spoilerTerms: List#lt;String#gt;
        +truth: String
    }
    class `Variant`~out E : SystemEffect~ {
        value Id(slug: Slug)
        +id: Variant.Id
        +options: List#lt;Variant.Option#lt;E#gt;#gt;
        +rolled(dice: Dice) Variant.Option#lt;E#gt;
    }
    class `Variant.Option`~out E : SystemEffect~ {
        +effects: Effects#lt;E#gt;
        +weight: Int
    }
    `Choice` <|.. `Choice.Check` : Choice#lt;E, P, C#gt;
    `Choice` <|.. `Choice.Direct` : Choice#lt;E, P, Nothing#gt;
    `Adventure` --> `Beat` : beats
    `Adventure` --> `Clock` : clocks
    `Adventure` --> `Npc` : npcs
    `Adventure` --> `Party` : party
    `Adventure` --> `Scene` : scenes
    `Adventure` --> `Secret` : secrets
    `Adventure` --> `Variant` : variants
    `Adventure` ..> `Faction` : factionIds
    `Adventure` ..> `Scene` : sceneIds, startScene
    `Beat` ..> `Scene` : scene
    `Clock` *-- `Clock.Threshold` : thresholds
    `Faction` --> `Clock` : clocks
    `Npc` ..> `Secret` : knows
    `Scene` *-- `Scene.TextVariant` : textVariants
    `Scene` --> `Choice` : choices
    `Variant` *-- `Variant.Option` : options
```
<!-- end generated: adventure -->

### 5.4 A run's game state

`reroll-domain/run`'s game state, built: `Game`, which holds the system and the adventure and folds what happens; `GameState`;
what waits on its stack (`Stacked`); the run's own events (`RunEvent`); the three families the fold takes
(`Happened`); the `Seed` a run is opened from; where a run stands once settled (`Turn`) with the decision it
stopped on (`Pending`); what a player puts in (`Input`: its `Start`, then each `Answer`); and what an answer did
(`Step`: `Taken` with its turn, or `Refused` for a reason) (slices [16][p16], [17][p17], [18][p18] and [19][p19]);
and the log (slice [21][p21]): each input with what it brought about (`LogEntry`), a run played again from its inputs
(`Replayed`), a run kept to be taken up again with its header and its log (`Save`), and what came of taking one up
(`Resumption`: `Resumed` where it stood, or `Refused` for its findings). The opening, `Game.opening(seed, chosen)`,
settling, `Game.settle(state, events)`, `Game.pending(state)`, `Game.step(state, answer)`, `Game.start(seed,
start)`, `Game.fold(log)`, `Game.replay(seed, inputs)` and `Game.resume(save)` are extension functions in
`run.start`, `run.turn` and `run.log`, not classes, so they have no box; `SystemRules` is internal to `run.turn` and
is drawn on its package's page.

<!-- generated: game state -->
```mermaid
classDiagram
    class `Game`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        ~adventure: Adventure#lt;E, P, C, N#gt;
        +apply(state: GameState#lt;S, F, R, E#gt;, happened: Happened#lt;S, F, R, E, V#gt;) GameState#lt;S, F, R, E#gt;
        +sceneIds: List#lt;Scene.Id#gt;
        +settings: List#lt;SystemSetting#gt;
        ~system: GameSystem#lt;S, C, N, F, E, P, V, R#gt;
    }
    class `GameState`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<data>>
        +dice: RngState
        +invoke(dice: RngState, stack: List#lt;Stacked#lt;F, R, E#gt;#gt;, story: StoryState, system: S)$ GameState#lt;S, F, R, E#gt;
        +stack: List#lt;Stacked#lt;F, R, E#gt;#gt;
        +story: StoryState
        +system: S
    }
    class `Happened`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<sealed interface>>
    }
    class `Happened.OfRun`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<data>>
        +event: RunEvent#lt;S, F, R, E#gt;
    }
    class `Happened.OfStory` {
        <<data>>
        +event: StoryEvent
    }
    class `Happened.OfSystem`~out V : SystemEvent~ {
        <<data>>
        +occurrence: Occurrence#lt;V#gt;
    }
    class `Input` {
        <<sealed interface>>
    }
    class `Input.Answer` {
        <<data>>
        +decision: String
        +option: Option.Id
    }
    class `Input.Start` {
        <<data>>
        +invoke(settings: Map#lt;SystemSetting.Id, Option.Id#gt;)$ Input.Start
        +settings: Map#lt;SystemSetting.Id, Option.Id#gt;
    }
    class `LogEntry`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<data>>
        +events: List#lt;Happened#lt;S, F, R, E, V#gt;#gt;
        +input: Input
        +invoke(input: Input, events: List#lt;Happened#lt;S, F, R, E, V#gt;#gt;)$ LogEntry#lt;S, F, R, E, V#gt;
    }
    class `Pending`~out F : SystemFrame, out R : Resume#lt;F#gt;~ {
        <<sealed interface>>
    }
    class `Pending.OfStory` {
        <<data>>
        +actions: Set#lt;Option.Id#gt;
        +decision: Decision#lt;StoryFrame.ResolveChoice, Resume#lt;StoryFrame.ResolveChoice#gt;#gt;
        +rests: Set#lt;Option.Id#gt;
    }
    class `Pending.OfSystem`~out F : SystemFrame, out R : Resume#lt;F#gt;~ {
        <<data>>
        +decision: Decision#lt;F, R#gt;
    }
    class `Replayed`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<sealed interface>>
    }
    class `Replayed.Played`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<data>>
        +invoke(state: GameState#lt;S, F, R, E#gt;, log: List#lt;LogEntry#lt;S, F, R, E, V#gt;#gt;)$ Replayed.Played#lt;S, F, R, E, V#gt;
        +log: List#lt;LogEntry#lt;S, F, R, E, V#gt;#gt;
        +state: GameState#lt;S, F, R, E#gt;
    }
    class `Replayed.Refused` {
        <<data>>
        +reason: Step.Refused
    }
    class `Resumption`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<sealed interface>>
    }
    class `Resumption.Finding` {
        <<sealed interface>>
    }
    class `Resumption.Finding.AnotherSeed` {
        <<data object>>
    }
    class `Resumption.Finding.AnotherSystem` {
        <<data>>
        +playing: PluginId
        +saved: PluginId
    }
    class `Resumption.Finding.AnsweredUnasked` {
        <<data object>>
    }
    class `Resumption.Finding.Damaged` {
        <<data object>>
    }
    class `Resumption.Finding.NoRunStart` {
        <<data object>>
    }
    class `Resumption.Finding.StartedTwice` {
        <<data object>>
    }
    class `Resumption.Finding.Unsettled` {
        <<data object>>
    }
    class `Resumption.Refused` {
        <<data>>
        +findings: List#lt;Resumption.Finding#gt;
        +invoke(findings: List#lt;Resumption.Finding#gt;)$ Resumption.Refused
    }
    class `Resumption.Resumed`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<data>>
        +state: GameState#lt;S, F, R, E#gt;
    }
    class `RunEvent`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<sealed interface>>
    }
    class `RunEvent.DiceRolled` {
        <<data>>
        +dice: RngState
        +invoke(rolls: List#lt;Dice.Roll#gt;, dice: RngState)$ RunEvent.DiceRolled
        +rolls: List#lt;Dice.Roll#gt;
    }
    class `RunEvent.FramePopped` {
        <<data object>>
    }
    class `RunEvent.FramePushed`~out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<data>>
        +frame: Stacked#lt;F, R, E#gt;
    }
    class `RunEvent.RunStarted`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<data>>
        +state: GameState#lt;S, F, R, E#gt;
    }
    class `Save`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<data>>
        +header: Save.Header
        +invoke(header: Save.Header, log: List#lt;LogEntry#lt;S, F, R, E, V#gt;#gt;)$ Save#lt;S, F, R, E, V#gt;
        +log: List#lt;LogEntry#lt;S, F, R, E, V#gt;#gt;
    }
    class `Save.Header` {
        <<data>>
        +adventure: PluginId
        +seed: Seed
        +system: PluginId
    }
    class `Seed` {
        <<value>>
        +parse(text: String)$ Seed?
    }
    class `Stacked`~out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<sealed interface>>
    }
    class `Stacked.Story`~out E : SystemEffect~ {
        <<data>>
        +frame: StoryFrame#lt;E#gt;
    }
    class `Stacked.System`~out F : SystemFrame~ {
        <<data>>
        +frame: F
    }
    class `Stacked.Waiting`~out F : SystemFrame, out R : Resume#lt;F#gt;~ {
        <<data>>
        +decision: Decision#lt;F, R#gt;
    }
    class `Step`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<sealed interface>>
    }
    class `Step.Refused` {
        <<sealed interface>>
        +said: String
    }
    class `Step.Refused.AnotherWaiting` {
        <<data>>
        +answered: String
        +said: String
        +waiting: String
    }
    class `Step.Refused.NotOffered` {
        <<data>>
        +option: Option.Id
        +said: String
    }
    class `Step.Refused.NothingWaiting` {
        <<data object>>
        +said: String
    }
    class `Step.Refused.Unplayable` {
        <<data>>
        +said: String
    }
    class `Step.Taken`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        +turn: Turn#lt;S, F, R, E, V#gt;
    }
    class `Telling`~out S : SystemState, out V : SystemEvent~ {
        <<sealed interface>>
    }
    class `Telling.Clue` {
        <<data>>
        +text: String
    }
    class `Telling.Said`~out S : SystemState, out V : SystemEvent~ {
        <<data>>
        +before: S
        +occurrence: Occurrence#lt;V#gt;
    }
    class `Telling.Scene` {
        <<data>>
        +text: String
    }
    class `Turn`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        +events: List#lt;Happened#lt;S, F, R, E, V#gt;#gt;
        +pending: Pending#lt;F, R#gt;?
        +state: GameState#lt;S, F, R, E#gt;
    }
    `Happened` <|.. `Happened.OfRun` : Happened#lt;S, F, R, E, Nothing#gt;
    `Happened` <|.. `Happened.OfStory` : Happened#lt;Nothing, Nothing, Nothing, Nothing, Nothing#gt;
    `Happened` <|.. `Happened.OfSystem` : Happened#lt;Nothing, Nothing, Nothing, Nothing, V#gt;
    `Input` <|.. `Input.Answer`
    `Input` <|.. `Input.Start`
    `Pending` <|.. `Pending.OfStory` : Pending#lt;Nothing, Nothing#gt;
    `Pending` <|.. `Pending.OfSystem` : Pending#lt;F, R#gt;
    `Replayed` <|.. `Replayed.Played` : Replayed#lt;S, F, R, E, V#gt;
    `Replayed` <|.. `Replayed.Refused` : Replayed#lt;Nothing, Nothing, Nothing, Nothing, Nothing#gt;
    `Resumption.Finding` <|.. `Resumption.Finding.AnotherSeed`
    `Resumption.Finding` <|.. `Resumption.Finding.AnotherSystem`
    `Resumption.Finding` <|.. `Resumption.Finding.AnsweredUnasked`
    `Resumption.Finding` <|.. `Resumption.Finding.Damaged`
    `Resumption.Finding` <|.. `Resumption.Finding.NoRunStart`
    `Resumption.Finding` <|.. `Resumption.Finding.StartedTwice`
    `Resumption.Finding` <|.. `Resumption.Finding.Unsettled`
    `Resumption` <|.. `Resumption.Refused` : Resumption#lt;Nothing, Nothing, Nothing, Nothing#gt;
    `Resumption` <|.. `Resumption.Resumed` : Resumption#lt;S, F, R, E#gt;
    `RunEvent` <|.. `RunEvent.DiceRolled` : RunEvent#lt;Nothing, Nothing, Nothing, Nothing#gt;
    `RunEvent` <|.. `RunEvent.FramePopped` : RunEvent#lt;Nothing, Nothing, Nothing, Nothing#gt;
    `RunEvent` <|.. `RunEvent.FramePushed` : RunEvent#lt;Nothing, F, R, E#gt;
    `RunEvent` <|.. `RunEvent.RunStarted` : RunEvent#lt;S, F, R, E#gt;
    `Stacked` <|.. `Stacked.Story` : Stacked#lt;Nothing, Nothing, E#gt;
    `Stacked` <|.. `Stacked.System` : Stacked#lt;F, Nothing, Nothing#gt;
    `Stacked` <|.. `Stacked.Waiting` : Stacked#lt;F, R, Nothing#gt;
    `Step.Refused` <|.. `Step.Refused.AnotherWaiting`
    `Step.Refused` <|.. `Step.Refused.NotOffered`
    `Step.Refused` <|.. `Step.Refused.NothingWaiting`
    `Step.Refused` <|.. `Step.Refused.Unplayable`
    `Step` <|.. `Step.Refused` : Step#lt;Nothing, Nothing, Nothing, Nothing, Nothing#gt;
    `Step` <|.. `Step.Taken` : Step#lt;S, F, R, E, V#gt;
    `Telling` <|.. `Telling.Clue` : Telling#lt;Nothing, Nothing#gt;
    `Telling` <|.. `Telling.Said` : Telling#lt;S, V#gt;
    `Telling` <|.. `Telling.Scene` : Telling#lt;Nothing, Nothing#gt;
    `GameState` --> `Stacked` : stack
    `Happened.OfRun` --> `RunEvent` : event
    `LogEntry` --> `Happened` : events
    `LogEntry` --> `Input` : input
    `Replayed.Played` --> `GameState` : state
    `Replayed.Played` --> `LogEntry` : log
    `Replayed.Refused` --> `Step.Refused` : reason
    `Resumption.Refused` --> `Resumption.Finding` : findings
    `Resumption.Resumed` --> `GameState` : state
    `RunEvent.FramePushed` --> `Stacked` : frame
    `RunEvent.RunStarted` --> `GameState` : state
    `Save.Header` --> `Seed` : seed
    `Save` *-- `Save.Header` : header
    `Save` --> `LogEntry` : log
    `Step.Taken` --> `Turn` : turn
    `Turn` --> `GameState` : state
    `Turn` --> `Happened` : events
    `Turn` --> `Pending` : pending
```
<!-- end generated: game state -->

### 5.5 Playing: the application's tables, sessions, ports and use cases

`application`'s playing, built (slice [22][p22]): the `Table` an adventure is set out on and the `Session` a run is
played through, neither with a type parameter, and what answering one gives (`Answered`); `BoundTable`, the one
generic class, typed by a rule system's eight classes, which makes each session from its `Game` (its session,
`BoundSession`, is internal to `application.usecase` and drawn on that package's page); the two driven ports,
`ContentSource` with what opening an adventure gives (`Opened`) and `SeedSource`; and the four use cases,
`ListAdventures`, `StartRun` with what starting gives (`Started`), `AnswerDecision` and `ReplayRun`. Its saves, built
(slice [23][p23]): a session written as `SavedText` through the table's typed `SaveFormat`, and a table loading one
(`Loaded`, with its findings); the `SaveStore` of texts under a `SaveName`; and the two use cases, `SaveRun` and
`LoadRun` with what loading gives (`Restored`). Each use case is an interface in `port.input`, implemented by its
`…Service` in `usecase`.

<!-- generated: playing -->
```mermaid
classDiagram
    class `AnswerDecision` {
        <<interface>>
        +invoke(session: Session, option: Option.Id)* Answered
    }
    class `AnswerDecisionService` {
        +invoke(session: Session, option: Option.Id) Answered
    }
    class `Answered` {
        <<sealed interface>>
    }
    class `Answered.Next` {
        +autosaved: Saved?
        +session: Session
    }
    class `Answered.Refused` {
        +reason: Step.Refused
    }
    class `BoundTable`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        ~adventure: PluginId
        ~credits: List#lt;String#gt;
        ~cues(tellings: List#lt;Telling#lt;S, V#gt;#gt;) List#lt;Cue#gt;
        ~game: Game#lt;S, C, N, F, E, P, V, R#gt;
        ~lines(tellings: List#lt;Telling#lt;S, V#gt;#gt;) List#lt;Line#gt;
        +load(text: SavedText) Loaded
        ~plugins: List#lt;PluginStamp#gt;
        ~presentation: Presentation
        ~rolls(tellings: List#lt;Telling#lt;S, V#gt;#gt;) List#lt;Roll#gt;
        ~saves: SaveFormat#lt;S, F, R, E, V#gt;
        +settings: List#lt;SystemSetting#gt;
        +start(seed: Seed, settings: Map#lt;SystemSetting.Id, Option.Id#gt;) Session
        ~tactics: GameSystem#lt;S, C, N, F, E, P, V, R#gt;?
        ~view: SystemView#lt;S, F, R, V#gt;
    }
    class `ChoiceGroup` {
        <<data>>
        +choices: List#lt;ChoiceGroup.Choice#gt;
        +invoke(title: String?, choices: List#lt;ChoiceGroup.Choice#gt;, note: String?)$ ChoiceGroup
        +note: String?
        +title: String?
    }
    class `ChoiceGroup.Choice` {
        <<data>>
        +band: ChoiceGroup.Choice.Band?
        +detail: String?
        +figures: ChoiceGroup.Choice.Figures?
        +label: String
        +option: Option.Id
    }
    class `ChoiceGroup.Choice.Band` {
        <<enum>>
        Likely
        EvenOdds
        LongShot
    }
    class `ChoiceGroup.Choice.Figures` {
        <<data>>
        +aim: String?
        +effect: String?
        +name: String
        +odds: ChoiceGroup.Choice.Odds?
        +reach: String?
    }
    class `ChoiceGroup.Choice.Odds` {
        <<sealed interface>>
    }
    class `ChoiceGroup.Choice.Odds.Bonus` {
        <<data>>
        +value: Int
    }
    class `ChoiceGroup.Choice.Odds.Save` {
        <<data>>
        +ability: String
        +dc: Int
    }
    class `ContentSource` {
        <<interface>>
        +adventures()* List#lt;AdventureCard#gt;
        +forget() Unit
        +open(adventure: PluginId)* Opened
        +plugins()* Set#lt;PluginId#gt;
        +rootsOutside()* List#lt;String#gt;
    }
    class `Line` {
        <<data>>
        +icon: Icon?
        +kind: Line.Kind
        +round: Int?
        +text: String
    }
    class `Line.Kind` {
        <<enum>>
        Scene
        Event
    }
    class `ListAdventures` {
        <<interface>>
        +invoke()* List#lt;AdventureCard#gt;
        +rootsOutside()* List#lt;String#gt;
    }
    class `ListAdventuresService` {
        +invoke() List#lt;AdventureCard#gt;
        +rootsOutside() List#lt;String#gt;
    }
    class `LoadRun` {
        <<interface>>
        +invoke(name: SaveName)* Restored
    }
    class `LoadRunService` {
        +invoke(name: SaveName) Restored
    }
    class `Loaded` {
        <<sealed interface>>
    }
    class `Loaded.Changed` {
        <<data>>
        +plugin: PluginId
        +said: String
    }
    class `Loaded.Finding` {
        <<sealed interface>>
        +said: String
    }
    class `Loaded.Finding.AnotherAdventure` {
        <<data>>
        +playing: PluginId
        +said: String
        +saved: PluginId
    }
    class `Loaded.Finding.MissingPlugin` {
        <<data>>
        +plugin: PluginId
        +said: String
    }
    class `Loaded.Finding.Unreadable` {
        <<data>>
        +flaw: SaveFlaw
        +said: String
    }
    class `Loaded.Finding.Unresumable` {
        <<data>>
        +finding: Resumption.Finding
        +said: String
    }
    class `Loaded.Playing` {
        +changed: List#lt;Loaded.Changed#gt;
        +session: Session
    }
    class `Loaded.Refused` {
        +findings: List#lt;Loaded.Finding#gt;
    }
    class `Opened` {
        <<sealed interface>>
    }
    class `Opened.Ready` {
        +table: Table
    }
    class `Opened.Refused` {
        +issues: List#lt;Issue#gt;
    }
    class `Presentation` {
        +ambience(scene: Scene.Id, text: String) Ambience
        +chapterPicture(scene: Scene.Id) PicturePath?
        +linking(sections: Function1#lt;Scene.Id, List#lt;BookSection#gt;#gt;) Presentation
        +picture(scene: Scene.Id) PicturePath?
        +reading(text: String) SoundPath?
        +sections(scene: Scene.Id) List#lt;BookSection#gt;
        +title(scene: Scene.Id) String
    }
    class `RandomSeeds` {
        <<object>>
        +next() Seed
    }
    class `ReplayRun` {
        <<interface>>
        +invoke(session: Session)* Replayed
    }
    class `ReplayRunService` {
        <<object>>
        +invoke(session: Session) Replayed
    }
    class `Replayed` {
        <<sealed interface>>
    }
    class `Replayed.Again` {
        +same: Boolean
        +session: Session
    }
    class `Replayed.Refused` {
        +reason: Step.Refused
    }
    class `Restored` {
        <<sealed interface>>
    }
    class `Restored.NoSuchSave` {
        <<data object>>
    }
    class `Restored.NotRead` {
        <<data>>
        +said: String
    }
    class `Restored.Playing` {
        +changed: List#lt;Loaded.Changed#gt;
        +session: Session
    }
    class `Restored.Refused` {
        +findings: List#lt;Loaded.Finding#gt;
    }
    class `Restored.Unplayable` {
        +issues: List#lt;Issue#gt;
    }
    class `SaveFormat`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, E : SystemEffect, V : SystemEvent~ {
        <<interface>>
        +read(text: SavedText)* SaveFormat.Read#lt;S, F, R, E, V#gt;
        +write(save: Save#lt;S, F, R, E, V#gt;, plugins: List#lt;PluginStamp#gt;)* SavedText
    }
    class `SaveFormat.Read`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<sealed interface>>
    }
    class `SaveFormat.Read.Saved`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<data>>
        +plugins: List#lt;PluginStamp#gt;
        +save: Save#lt;S, F, R, E, V#gt;
    }
    class `SaveFormat.Read.Unreadable` {
        <<data>>
        +flaw: SaveFlaw
    }
    class `SaveName` {
        <<data>>
        +adventure: PluginId
        +name: String
    }
    class `SaveRun` {
        <<interface>>
        +invoke(session: Session, name: String)* Saved
    }
    class `SaveRunService` {
        +invoke(session: Session, name: String) Saved
    }
    class `SaveStore` {
        <<interface>>
        +delete(name: SaveName)* Deleted
        +list()* List#lt;SaveStore.Listed#gt;
        +read(name: SaveName)* SaveStore.Read
        +write(name: SaveName, text: SavedText, card: SaveCard)* Saved
    }
    class `SaveStore.Listed` {
        <<sealed interface>>
        +name: SaveName
    }
    class `SaveStore.Listed.Bare` {
        <<data>>
        +name: SaveName
    }
    class `SaveStore.Listed.Carded` {
        <<data>>
        +card: SaveCard
        +name: SaveName
    }
    class `SaveStore.Listed.Unreadable` {
        <<data>>
        +name: SaveName
        +said: String
    }
    class `SaveStore.Read` {
        <<sealed interface>>
    }
    class `SaveStore.Read.Found` {
        <<data>>
        +text: SavedText
    }
    class `SaveStore.Read.Missing` {
        <<data object>>
    }
    class `SaveStore.Read.NotRead` {
        <<data>>
        +said: String
    }
    class `Saved` {
        <<sealed interface>>
    }
    class `Saved.Kept` {
        <<data object>>
    }
    class `Saved.NameTooLong` {
        <<data object>>
    }
    class `Saved.NotKept` {
        <<data>>
        +said: String
    }
    class `SavedText` {
        <<value>>
        +text: String
    }
    class `SeedSource` {
        <<interface>>
        +next()* Seed
    }
    class `Session` {
        <<interface>>
        +actions: List#lt;ChoiceGroup.Choice#gt;
        +adventure: PluginId
        +ambience: Ambience
        +answer(option: Option.Id)* Answered
        +camp: Map#lt;Option.Id, Rest#gt;
        +card: Card?
        +chapter: ChapterArt?
        +choices: List#lt;ChoiceGroup#gt;
        +combat: Combat?
        +creation: Creation?
        +credits: List#lt;String#gt;
        +cues: List#lt;Cue#gt;
        +ended: EndReason?
        +ending: String?
        +endsEarly: Set#lt;Option.Id#gt;
        +inputs: List#lt;Input#gt;
        +leads: List#lt;Lead#gt;
        +lines: List#lt;Line#gt;
        +party: List#lt;Sheet#gt;
        +pending: Decision#lt;*, *#gt;?
        +picture: PicturePath?
        +playerDied: Boolean
        +prompt: String?
        +reading: SoundPath?
        +replayed()* Replayed
        +rests: List#lt;ChoiceGroup.Choice#gt;
        +rolls: List#lt;List#lt;Roll#gt;#gt;
        +saved()* SavedText
        +scene: String?
        +sceneTitle: String?
        +scenes: List#lt;Scene.Id#gt;
        +sections: List#lt;BookSection#gt;
        +seed: Seed
        +shop: Shop?
        +standsIn: Scene.Id?
        +story: List#lt;Line#gt;
        +suggested(dice: Dice)* Option.Id?
        +tally: List#lt;String#gt;
        +told: List#lt;String#gt;
        +tried(option: Option.Id) Trial?
        +undoable: Boolean
        +undone() Undone
        +unforgiving: Boolean
        +visited: Set#lt;Scene.Id#gt;
    }
    class `Sheet` {
        <<data>>
        +actor: ActorId
        +health: Sheet.Health?
        +invoke(actor: ActorId, title: String, subtitle: String?, summary: List#lt;Sheet.Row#gt;, tags: List#lt;String#gt;, sections: List#lt;Sheet.Section#gt;, nextFight: List#lt;String#gt;, picture: PicturePath?, health: Sheet.Health?)$ Sheet
        +nextFight: List#lt;String#gt;
        +picture: PicturePath?
        +sections: List#lt;Sheet.Section#gt;
        +subtitle: String?
        +summary: List#lt;Sheet.Row#gt;
        +tags: List#lt;String#gt;
        +title: String
    }
    class `Sheet.Answer` {
        <<data>>
        +hint: String?
        +label: String
        +offered: Boolean
        +option: Option.Id
    }
    class `Sheet.Health` {
        <<data>>
        +current: Int
        +max: Int
        +share: Float
    }
    class `Sheet.Row` {
        <<data>>
        +answer: Sheet.Answer?
        +barred: String?
        +detail: String?
        +icon: Icon?
        +label: String
        +marked: Boolean
        +note: String?
        +value: String
    }
    class `Sheet.Section` {
        <<data>>
        +invoke(title: String, layout: Sheet.Section.Layout, mark: String?, rows: List#lt;Sheet.Row#gt;)$ Sheet.Section
        +layout: Sheet.Section.Layout
        +mark: String?
        +rows: List#lt;Sheet.Row#gt;
        +title: String
    }
    class `Sheet.Section.Layout` {
        <<enum>>
        List
        Boxes
        Marks
        Shields
    }
    class `StartRun` {
        <<interface>>
        +invoke(adventure: PluginId, settings: Map#lt;SystemSetting.Id, Option.Id#gt;)* Started
    }
    class `StartRunService` {
        +invoke(adventure: PluginId, settings: Map#lt;SystemSetting.Id, Option.Id#gt;) Started
    }
    class `Started` {
        <<sealed interface>>
    }
    class `Started.Playing` {
        +session: Session
    }
    class `Started.Refused` {
        +issues: List#lt;Issue#gt;
    }
    class `SystemView`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, V : SystemEvent~ {
        <<interface>>
        +card(pending: Pending#lt;F, R#gt;, state: S) Card?
        +choices(pending: Pending#lt;F, R#gt;, state: S)* List#lt;ChoiceGroup#gt;
        +clue(text: String) String?
        +combat(pending: Pending#lt;F, R#gt;, state: S) Combat?
        +creation(pending: Pending#lt;F, R#gt;, state: S) Creation?
        +cue(occurrence: Occurrence#lt;V#gt;, before: S) Cue?
        +icon(occurrence: Occurrence#lt;V#gt;, before: S) Icon?
        +line(occurrence: Occurrence#lt;V#gt;, before: S)* String?
        +moment(said: List#lt;Telling.Said#lt;S, V#gt;#gt;, pending: Pending#lt;F, R#gt;, state: S) Card?
        +moment(said: List#lt;Telling.Said#lt;S, V#gt;#gt;, state: S) Card?
        +party(state: S)* List#lt;Sheet#gt;
        +playerDied(state: S)* Boolean
        +prompt(pending: Pending#lt;F, R#gt;, state: S) String?
        +rest(option: Option.Id, state: S) Rest?
        +roll(event: V, before: S) Roll?
        +round(state: S) Int?
        +shop(pending: Pending#lt;F, R#gt;, state: S) Shop?
        +tally(said: List#lt;Telling.Said#lt;S, V#gt;#gt;) List#lt;String#gt;
    }
    class `Table` {
        <<interface>>
        +load(text: SavedText)* Loaded
        +settings: List#lt;SystemSetting#gt;
        +start(seed: Seed, settings: Map#lt;SystemSetting.Id, Option.Id#gt;)* Session
    }
    `AnswerDecision` <|.. `AnswerDecisionService`
    `Answered` <|.. `Answered.Next`
    `Answered` <|.. `Answered.Refused`
    `ChoiceGroup.Choice.Odds` <|.. `ChoiceGroup.Choice.Odds.Bonus`
    `ChoiceGroup.Choice.Odds` <|.. `ChoiceGroup.Choice.Odds.Save`
    `ListAdventures` <|.. `ListAdventuresService`
    `LoadRun` <|.. `LoadRunService`
    `Loaded.Finding` <|.. `Loaded.Finding.AnotherAdventure`
    `Loaded.Finding` <|.. `Loaded.Finding.MissingPlugin`
    `Loaded.Finding` <|.. `Loaded.Finding.Unreadable`
    `Loaded.Finding` <|.. `Loaded.Finding.Unresumable`
    `Loaded` <|.. `Loaded.Playing`
    `Loaded` <|.. `Loaded.Refused`
    `Opened` <|.. `Opened.Ready`
    `Opened` <|.. `Opened.Refused`
    `ReplayRun` <|.. `ReplayRunService`
    `Replayed` <|.. `Replayed.Again`
    `Replayed` <|.. `Replayed.Refused`
    `Restored` <|.. `Restored.NoSuchSave`
    `Restored` <|.. `Restored.NotRead`
    `Restored` <|.. `Restored.Playing`
    `Restored` <|.. `Restored.Refused`
    `Restored` <|.. `Restored.Unplayable`
    `SaveFormat.Read` <|.. `SaveFormat.Read.Saved` : SaveFormat.Read#lt;S, F, R, E, V#gt;
    `SaveFormat.Read` <|.. `SaveFormat.Read.Unreadable` : SaveFormat.Read#lt;Nothing, Nothing, Nothing, Nothing, Nothing#gt;
    `SaveRun` <|.. `SaveRunService`
    `SaveStore.Listed` <|.. `SaveStore.Listed.Bare`
    `SaveStore.Listed` <|.. `SaveStore.Listed.Carded`
    `SaveStore.Listed` <|.. `SaveStore.Listed.Unreadable`
    `SaveStore.Read` <|.. `SaveStore.Read.Found`
    `SaveStore.Read` <|.. `SaveStore.Read.Missing`
    `SaveStore.Read` <|.. `SaveStore.Read.NotRead`
    `Saved` <|.. `Saved.Kept`
    `Saved` <|.. `Saved.NameTooLong`
    `Saved` <|.. `Saved.NotKept`
    `SeedSource` <|.. `RandomSeeds`
    `StartRun` <|.. `StartRunService`
    `Started` <|.. `Started.Playing`
    `Started` <|.. `Started.Refused`
    `Table` <|.. `BoundTable`
    `Answered.Next` --> `Saved` : autosaved
    `Answered.Next` --> `Session` : session
    `BoundTable` --> `Presentation` : presentation
    `BoundTable` --> `SaveFormat` : saves
    `BoundTable` --> `SystemView` : view
    `ChoiceGroup.Choice.Figures` --> `ChoiceGroup.Choice.Odds` : odds
    `ChoiceGroup.Choice` *-- `ChoiceGroup.Choice.Band` : band
    `ChoiceGroup.Choice` *-- `ChoiceGroup.Choice.Figures` : figures
    `ChoiceGroup` *-- `ChoiceGroup.Choice` : choices
    `Line` *-- `Line.Kind` : kind
    `ListAdventuresService` --> `ContentSource` : content
    `LoadRunService` --> `ContentSource` : content
    `LoadRunService` --> `SaveStore` : saves
    `Loaded.Playing` --> `Loaded.Changed` : changed
    `Loaded.Playing` --> `Session` : session
    `Loaded.Refused` --> `Loaded.Finding` : findings
    `Opened.Ready` --> `Table` : table
    `Replayed.Again` --> `Session` : session
    `Restored.Playing` --> `Loaded.Changed` : changed
    `Restored.Playing` --> `Session` : session
    `Restored.Refused` --> `Loaded.Finding` : findings
    `SaveRunService` --> `SaveStore` : saves
    `SaveStore.Listed.Bare` --> `SaveName` : name
    `SaveStore.Listed.Carded` --> `SaveName` : name
    `SaveStore.Listed.Unreadable` --> `SaveName` : name
    `SaveStore.Listed` --> `SaveName` : name
    `SaveStore.Read.Found` --> `SavedText` : text
    `Session` --> `ChoiceGroup.Choice` : actions, rests
    `Session` --> `ChoiceGroup` : choices
    `Session` --> `Line` : lines, story
    `Session` --> `Sheet` : party
    `Sheet.Row` --> `Sheet.Answer` : answer
    `Sheet.Section` *-- `Sheet.Section.Layout` : layout
    `Sheet.Section` --> `Sheet.Row` : rows
    `Sheet` *-- `Sheet.Health` : health
    `Sheet` *-- `Sheet.Row` : summary
    `Sheet` *-- `Sheet.Section` : sections
    `StartRunService` --> `ContentSource` : content
    `StartRunService` --> `SeedSource` : seeds
    `Started.Playing` --> `Session` : session
```
<!-- end generated: playing -->

### 5.6 Saves: the format and the store

`reroll-adapters/output/save`, built (slice [32][p32]): `StoredSaves` lays a save out as records in no encoding (whose run
it is, and its log), `Stored` the values they hold and `Fields` their reader; the rule system's own state, frames,
resumes, effects and events go through the `SystemRecords` it implements, each of its things a `Kinded` name and
fields, namespaced with its id, and read back from the `Fields` of the record it was stored as.
`reroll-adapters/output/save-json`, built (slice [28][p28]): `JsonSaveFormat`, the application's `SaveFormat` for one rule
system, writes those records as JSON after its format version and reads one back or gives the `SaveFlaw` that leaves
the text unreadable. `FileSaveStore`, the application's `SaveStore` on the
JVM, keeps each save as a file in its adventure's folder and replaces it whole.

<!-- generated: saves -->
```mermaid
classDiagram
    class `Fields` {
        +list(key: String, item: Fields.Item#lt;T#gt;) List#lt;T#gt;
        +listOrNull(key: String, item: Fields.Item#lt;T#gt;) List#lt;T#gt;?
        +longWhole(key: String) Long
        +longWholeOrNull(key: String) Long?
        +map(key: String, name: Function1#lt;String, K?#gt;, item: Fields.Item#lt;T#gt;) Map#lt;K, T#gt;
        +mapOrNull(key: String, name: Function1#lt;String, K?#gt;, item: Fields.Item#lt;T#gt;) Map#lt;K, T#gt;?
        ~ofKind(read: Function1#lt;String, T?#gt;) T
        +read(record: Stored.Record, read: Function1#lt;Fields, T#gt;)$ Fields.Read#lt;T#gt;
        +record(key: String, read: Function1#lt;Fields, T#gt;) T
        +recordOrNull(key: String, read: Function1#lt;Fields, T#gt;) T?
        +text(key: String) String
        +textOrNull(key: String) String?
        +truth(key: String) Boolean
        +truthOrNull(key: String) Boolean?
        +value(key: String, read: Function1#lt;String, T?#gt;) T
        +valueOrNull(key: String, read: Function1#lt;String, T?#gt;) T?
        +whole(key: String) Int
        +wholeOrNull(key: String) Int?
    }
    class `Fields.Item`~out T~ {
        +list(item: Fields.Item#lt;T#gt;)$ Fields.Item#lt;List#lt;T#gt;#gt;
        +longWhole: Fields.Item#lt;Long#gt;$
        +map(name: Function1#lt;String, K?#gt;, item: Fields.Item#lt;T#gt;)$ Fields.Item#lt;Map#lt;K, T#gt;#gt;
        ~read(stored: Stored?, at: String) T
        +record(read: Function1#lt;Fields, T#gt;)$ Fields.Item#lt;T#gt;
        +text: Fields.Item#lt;String#gt;$
        +truth: Fields.Item#lt;Boolean#gt;$
        +value(read: Function1#lt;String, T?#gt;)$ Fields.Item#lt;T#gt;
        +whole: Fields.Item#lt;Int#gt;$
    }
    class `Fields.Read`~out T~ {
        <<sealed interface>>
    }
    class `Fields.Read.Refused` {
        <<data>>
        +flaw: SaveFlaw
    }
    class `Fields.Read.Value`~out T~ {
        <<data>>
        +value: T
    }
    class `FileSaveStore` {
        +delete(name: SaveName) Deleted
        +list() List#lt;SaveStore.Listed#gt;
        +read(name: SaveName) SaveStore.Read
        +write(name: SaveName, text: SavedText, card: SaveCard) Saved
    }
    class `JsonSaveFormat`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, E : SystemEffect, V : SystemEvent~ {
        +read(text: SavedText) SaveFormat.Read#lt;S, F, R, E, V#gt;
        +write(save: Save#lt;S, F, R, E, V#gt;, plugins: List#lt;PluginStamp#gt;) SavedText
    }
    class `Kinded` {
        <<data>>
        +fields: Stored.Record
        +invoke(name: String, fields: Map#lt;String, Stored#gt;)$ Kinded
        +name: String
    }
    class `SaveFlaw` {
        <<sealed interface>>
        +said: String
    }
    class `SaveFlaw.AnotherSystem` {
        <<data>>
        +reading: PluginId
        +said: String
        +saved: String
    }
    class `SaveFlaw.Garbled` {
        <<data object>>
        +said: String
    }
    class `SaveFlaw.Malformed` {
        <<data>>
        +at: String
        +said: String
    }
    class `SaveFlaw.NewerFormat` {
        <<data>>
        +said: String
        +version: String
    }
    class `SaveFlaw.UnknownFormat` {
        <<data>>
        +said: String
        +version: String
    }
    class `SaveFlaw.UnknownKind` {
        <<data>>
        +at: String
        +kind: String
        +said: String
    }
    class `SaveFormat`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, E : SystemEffect, V : SystemEvent~ {
        <<interface>>
        +read(text: SavedText)* SaveFormat.Read#lt;S, F, R, E, V#gt;
        +write(save: Save#lt;S, F, R, E, V#gt;, plugins: List#lt;PluginStamp#gt;)* SavedText
    }
    class `SaveFormat.Read`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<sealed interface>>
    }
    class `SaveFormat.Read.Saved`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<data>>
        +plugins: List#lt;PluginStamp#gt;
        +save: Save#lt;S, F, R, E, V#gt;
    }
    class `SaveFormat.Read.Unreadable` {
        <<data>>
        +flaw: SaveFlaw
    }
    class `SaveStore` {
        <<interface>>
        +delete(name: SaveName)* Deleted
        +list()* List#lt;SaveStore.Listed#gt;
        +read(name: SaveName)* SaveStore.Read
        +write(name: SaveName, text: SavedText, card: SaveCard)* Saved
    }
    class `SaveStore.Listed` {
        <<sealed interface>>
        +name: SaveName
    }
    class `SaveStore.Listed.Bare` {
        <<data>>
        +name: SaveName
    }
    class `SaveStore.Listed.Carded` {
        <<data>>
        +card: SaveCard
        +name: SaveName
    }
    class `SaveStore.Listed.Unreadable` {
        <<data>>
        +name: SaveName
        +said: String
    }
    class `SaveStore.Read` {
        <<sealed interface>>
    }
    class `SaveStore.Read.Found` {
        <<data>>
        +text: SavedText
    }
    class `SaveStore.Read.Missing` {
        <<data object>>
    }
    class `SaveStore.Read.NotRead` {
        <<data>>
        +said: String
    }
    class `Saved` {
        <<sealed interface>>
    }
    class `Saved.Kept` {
        <<data object>>
    }
    class `Saved.NameTooLong` {
        <<data object>>
    }
    class `Saved.NotKept` {
        <<data>>
        +said: String
    }
    class `SavedText` {
        <<value>>
        +text: String
    }
    class `Stored` {
        <<sealed interface>>
    }
    class `Stored.Listed` {
        +items: List#lt;Stored#gt;
    }
    class `Stored.None` {
        <<data object>>
    }
    class `Stored.Record` {
        +fields: Map#lt;String, Stored#gt;
    }
    class `Stored.Text` {
        <<data>>
        +text: String
    }
    class `Stored.Truth` {
        <<data>>
        +truth: Boolean
    }
    class `Stored.Unreadable` {
        <<data object>>
    }
    class `Stored.Whole` {
        <<data>>
        +whole: Long
    }
    class `StoredSaves`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, E : SystemEffect, V : SystemEvent~ {
        +read(record: Stored.Record) SaveFormat.Read#lt;S, F, R, E, V#gt;
        +write(save: Save#lt;S, F, R, E, V#gt;, plugins: List#lt;PluginStamp#gt;) Stored.Record
    }
    class `SystemRecords`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, E : SystemEffect, V : SystemEvent~ {
        <<interface>>
        +readEffect(name: String, fields: Fields)* E?
        +readEvent(name: String, fields: Fields)* V?
        +readFrame(name: String, fields: Fields)* F?
        +readResume(name: String, fields: Fields)* R?
        +readState(fields: Fields)* S
        +system: PluginId
        +writeEffect(effect: E)* Kinded
        +writeEvent(event: V)* Kinded
        +writeFrame(frame: F)* Kinded
        +writeResume(resume: R)* Kinded
        +writeState(state: S)* Stored.Record
    }
    `Fields.Read` <|.. `Fields.Read.Refused` : Fields.Read#lt;Nothing#gt;
    `Fields.Read` <|.. `Fields.Read.Value` : Fields.Read#lt;T#gt;
    `SaveFlaw` <|.. `SaveFlaw.AnotherSystem`
    `SaveFlaw` <|.. `SaveFlaw.Garbled`
    `SaveFlaw` <|.. `SaveFlaw.Malformed`
    `SaveFlaw` <|.. `SaveFlaw.NewerFormat`
    `SaveFlaw` <|.. `SaveFlaw.UnknownFormat`
    `SaveFlaw` <|.. `SaveFlaw.UnknownKind`
    `SaveFormat.Read` <|.. `SaveFormat.Read.Saved` : SaveFormat.Read#lt;S, F, R, E, V#gt;
    `SaveFormat.Read` <|.. `SaveFormat.Read.Unreadable` : SaveFormat.Read#lt;Nothing, Nothing, Nothing, Nothing, Nothing#gt;
    `SaveFormat` <|.. `JsonSaveFormat` : SaveFormat#lt;S, F, R, E, V#gt;
    `SaveStore.Listed` <|.. `SaveStore.Listed.Bare`
    `SaveStore.Listed` <|.. `SaveStore.Listed.Carded`
    `SaveStore.Listed` <|.. `SaveStore.Listed.Unreadable`
    `SaveStore.Read` <|.. `SaveStore.Read.Found`
    `SaveStore.Read` <|.. `SaveStore.Read.Missing`
    `SaveStore.Read` <|.. `SaveStore.Read.NotRead`
    `SaveStore` <|.. `FileSaveStore`
    `Saved` <|.. `Saved.Kept`
    `Saved` <|.. `Saved.NameTooLong`
    `Saved` <|.. `Saved.NotKept`
    `Stored` <|.. `Stored.Listed`
    `Stored` <|.. `Stored.None`
    `Stored` <|.. `Stored.Record`
    `Stored` <|.. `Stored.Text`
    `Stored` <|.. `Stored.Truth`
    `Stored` <|.. `Stored.Unreadable`
    `Stored` <|.. `Stored.Whole`
    `Fields.Item` --> `Stored` : reading
    `Fields.Read.Refused` --> `SaveFlaw` : flaw
    `Fields` --> `Stored.Record` : record
    `JsonSaveFormat` --> `StoredSaves` : saves
    `Kinded` --> `Stored.Record` : fields
    `SaveFormat.Read.Unreadable` --> `SaveFlaw` : flaw
    `SaveStore.Read.Found` --> `SavedText` : text
    `Stored.Listed` --> `Stored` : items
    `Stored.Record` --> `Stored` : fields
    `StoredSaves` --> `SystemRecords` : system
```
<!-- end generated: saves -->

### 5.7 The random bot

`reroll-adapters/input/bot`, built (slice [30][p30], section 38 of the plan): `RandomBot`, a driver of the application's use
cases, starts each run through `StartRun`, whose seeds the composition root's `NumberedSeeds` gives (`bot-0`, `bot-1`, …), answers every
decision through `AnswerDecision` with an option its own dice draw, and plays each run that ended again through
`ReplayRun`, which tells whether the run it plays to would save as the run played does. Each run is a `BotRun` with its `Outcome`; the `Report`
counts failures, endings by scene, defeats and the scenes no run entered, from the sessions' `standsIn`, `visited` and
`scenes`. `Tested` is the report, or the issues an adventure that cannot be opened is refused for. `BotCommandLine`
(slice [31][p31]) is the old command line's `[runs] [adventure] [--seed-prefix=<prefix>]`: a `RandomBot` for each
adventure `ListAdventures` lists, or the one named, with fresh `NumberedSeeds`, its report told in the old words.

<!-- generated: bot -->
```mermaid
classDiagram
    class `AnswerDecision` {
        <<interface>>
        +invoke(session: Session, option: Option.Id)* Answered
    }
    class `BotCommandLine` {
        +run(args: List#lt;String#gt;, out: Function1#lt;String, Unit#gt;, err: Function1#lt;String, Unit#gt;) Int
    }
    class `BotRun` {
        <<data>>
        +inputs: List#lt;Input#gt;
        +outcome: Outcome
        +seed: Seed
    }
    class `ListAdventures` {
        <<interface>>
        +invoke()* List#lt;AdventureCard#gt;
        +rootsOutside()* List#lt;String#gt;
    }
    class `NumberedSeeds` {
        +next() Seed
    }
    class `Outcome` {
        <<sealed interface>>
        +failed: Boolean
    }
    class `Outcome.Broke` {
        <<data>>
        +failed: Boolean
        +said: String
    }
    class `Outcome.DeadEnd` {
        <<data>>
        +failed: Boolean
        +scene: Scene.Id?
        +visited: Set#lt;Scene.Id#gt;
    }
    class `Outcome.Ended` {
        <<data>>
        +failed: Boolean
        +reason: EndReason
        +replay: Outcome.Ended.Replay
        +scene: Scene.Id?
        +visited: Set#lt;Scene.Id#gt;
    }
    class `Outcome.Ended.Replay` {
        <<sealed interface>>
    }
    class `Outcome.Ended.Replay.Diverged` {
        <<data object>>
    }
    class `Outcome.Ended.Replay.Refused` {
        <<data>>
        +said: String
    }
    class `Outcome.Ended.Replay.Same` {
        <<data object>>
    }
    class `Outcome.Played` {
        <<sealed interface>>
        +scene: Scene.Id?
        +visited: Set#lt;Scene.Id#gt;
    }
    class `Outcome.TooLong` {
        <<data>>
        +failed: Boolean
        +scene: Scene.Id?
        +visited: Set#lt;Scene.Id#gt;
    }
    class `RandomBot` {
        +test(adventure: PluginId, runs: Int) Tested
    }
    class `ReplayRun` {
        <<interface>>
        +invoke(session: Session)* Replayed
    }
    class `Replayed` {
        <<sealed interface>>
    }
    class `Replayed.Again` {
        +same: Boolean
        +session: Session
    }
    class `Replayed.Refused` {
        +reason: Step.Refused
    }
    class `Report` {
        +defeats: Int
        +defeatsByScene: Map#lt;Scene.Id?, Int#gt;
        +endings: Map#lt;Scene.Id?, Int#gt;
        +failures: List#lt;BotRun#gt;
        +runs: List#lt;BotRun#gt;
        +unvisited: List#lt;Scene.Id#gt;
    }
    class `SeedSource` {
        <<interface>>
        +next()* Seed
    }
    class `Session` {
        <<interface>>
        +actions: List#lt;ChoiceGroup.Choice#gt;
        +adventure: PluginId
        +ambience: Ambience
        +answer(option: Option.Id)* Answered
        +camp: Map#lt;Option.Id, Rest#gt;
        +card: Card?
        +chapter: ChapterArt?
        +choices: List#lt;ChoiceGroup#gt;
        +combat: Combat?
        +creation: Creation?
        +credits: List#lt;String#gt;
        +cues: List#lt;Cue#gt;
        +ended: EndReason?
        +ending: String?
        +endsEarly: Set#lt;Option.Id#gt;
        +inputs: List#lt;Input#gt;
        +leads: List#lt;Lead#gt;
        +lines: List#lt;Line#gt;
        +party: List#lt;Sheet#gt;
        +pending: Decision#lt;*, *#gt;?
        +picture: PicturePath?
        +playerDied: Boolean
        +prompt: String?
        +reading: SoundPath?
        +replayed()* Replayed
        +rests: List#lt;ChoiceGroup.Choice#gt;
        +rolls: List#lt;List#lt;Roll#gt;#gt;
        +saved()* SavedText
        +scene: String?
        +sceneTitle: String?
        +scenes: List#lt;Scene.Id#gt;
        +sections: List#lt;BookSection#gt;
        +seed: Seed
        +shop: Shop?
        +standsIn: Scene.Id?
        +story: List#lt;Line#gt;
        +suggested(dice: Dice)* Option.Id?
        +tally: List#lt;String#gt;
        +told: List#lt;String#gt;
        +tried(option: Option.Id) Trial?
        +undoable: Boolean
        +undone() Undone
        +unforgiving: Boolean
        +visited: Set#lt;Scene.Id#gt;
    }
    class `StartRun` {
        <<interface>>
        +invoke(adventure: PluginId, settings: Map#lt;SystemSetting.Id, Option.Id#gt;)* Started
    }
    class `Tested` {
        <<sealed interface>>
    }
    class `Tested.Refused` {
        +issues: List#lt;Issue#gt;
    }
    class `Tested.Reported` {
        +report: Report
    }
    `Outcome.Ended.Replay` <|.. `Outcome.Ended.Replay.Diverged`
    `Outcome.Ended.Replay` <|.. `Outcome.Ended.Replay.Refused`
    `Outcome.Ended.Replay` <|.. `Outcome.Ended.Replay.Same`
    `Outcome.Played` <|.. `Outcome.DeadEnd`
    `Outcome.Played` <|.. `Outcome.Ended`
    `Outcome.Played` <|.. `Outcome.TooLong`
    `Outcome` <|.. `Outcome.Broke`
    `Outcome` <|.. `Outcome.Played`
    `Replayed` <|.. `Replayed.Again`
    `Replayed` <|.. `Replayed.Refused`
    `SeedSource` <|.. `NumberedSeeds`
    `Tested` <|.. `Tested.Refused`
    `Tested` <|.. `Tested.Reported`
    `BotCommandLine` --> `AnswerDecision` : answerDecision
    `BotCommandLine` --> `ListAdventures` : listAdventures
    `BotCommandLine` --> `ReplayRun` : replayRun
    `BotCommandLine` --> `StartRun` : startRun
    `BotRun` --> `Outcome` : outcome
    `Outcome.Ended` *-- `Outcome.Ended.Replay` : replay
    `RandomBot` --> `AnswerDecision` : answerDecision
    `RandomBot` --> `ReplayRun` : replayRun
    `RandomBot` --> `StartRun` : startRun
    `Replayed.Again` --> `Session` : session
    `Report` --> `BotRun` : failures, runs
    `Report` --> `Outcome.Played` : played
    `Tested.Reported` --> `Report` : report
```
<!-- end generated: bot -->

### 5.8 The black box

`reroll-adapters/input/blackbox`, built (slice [31][p31], section 39 of the plan): `BlackBox`, a driver of the application's
use cases, plays a black-box case's `Command`s one after another: a `Start` through the `StartRun` its wiring gives for
the case's seed, a `Choose` by the `Pick` of a place or a text, an `Act` of several ids, `Save` and `Load` through
`SaveRun` and `LoadRun`, a `Restart` as a start from another seed. Each is `Played`: the `Screen` the player can then
observe with the `Refusal` met, if any, and for `ListSaves` the `KeptSave`s listed; or `Stopped` where the contract has
no refusal for what went wrong. `Delete` goes through `DeleteSave` once the save is listed, and each start and answer
is kept under its autosave by the start and answer use cases it is handed (the session layer, engine-slices 52).

<!-- generated: black box -->
```mermaid
classDiagram
    class `AnswerDecision` {
        <<interface>>
        +invoke(session: Session, option: Option.Id)* Answered
    }
    class `BlackBox` {
        +play(command: Command) Played
        +resume(adventure: PluginId, name: String, settings: Map#lt;String, String#gt;) Played
    }
    class `Command` {
        <<sealed interface>>
    }
    class `Command.Act` {
        +ids: List#lt;String#gt;
    }
    class `Command.Choose` {
        <<data>>
        +pick: Pick
    }
    class `Command.Delete` {
        <<data>>
        +name: String
    }
    class `Command.ListSaves` {
        <<data object>>
    }
    class `Command.Load` {
        <<data>>
        +name: String
    }
    class `Command.Restart` {
        <<data>>
        +seed: String
    }
    class `Command.Save` {
        <<data>>
        +name: String
    }
    class `Command.Start` {
        +adventure: PluginId
        +seed: String
        +settings: Map#lt;String, String#gt;
    }
    class `LoadRun` {
        <<interface>>
        +invoke(name: SaveName)* Restored
    }
    class `Pick` {
        <<sealed interface>>
    }
    class `Pick.Place` {
        <<data>>
        +number: Double
    }
    class `Pick.Text` {
        <<data>>
        +text: String
    }
    class `PlayCommandLine` {
        +run(args: List#lt;String#gt;, input: Sequence#lt;String#gt;, write: Function1#lt;String, Unit#gt;, err: Function1#lt;String, Unit#gt;) Int
    }
    class `Played` {
        <<sealed interface>>
    }
    class `Played.Shown` {
        <<data>>
        +refused: Refusal?
        +saves: List#lt;KeptSave#gt;?
        +screen: Screen
    }
    class `Played.Stopped` {
        <<data>>
        +said: String
    }
    class `Refusal` {
        <<enum>>
        NotAChoice
        Ambiguous
        NoSuchSave
    }
    class `SaveRun` {
        <<interface>>
        +invoke(session: Session, name: String)* Saved
    }
    class `Screen` {
        <<data>>
        +actor: ActorId?
        +card: Screen.Card?
        +choices: List#lt;Option#gt;
        +combat: Screen.Fight?
        +decision: String?
        +details: Map#lt;Option.Id, String#gt;
        +ended: EndReason?
        +ending: String?
        +endsEarly: Set#lt;Option.Id#gt;
        +log: List#lt;Line#gt;
        +party: List#lt;Sheet#gt;
        +playerDied: Boolean
        +prompt: String?
        +scene: String?
        +told: List#lt;String#gt;
    }
    class `Screen.Card` {
        <<data>>
        +footer: String?
        +lines: List#lt;String#gt;
        +title: String
    }
    class `Screen.Combatant` {
        <<data>>
        +active: Boolean
        +details: List#lt;String#gt;
        +name: String
        +side: Combat.Side
        +status: Screen.Status?
    }
    class `Screen.Fight` {
        <<data>>
        +combatants: List#lt;Screen.Combatant#gt;
        +title: String
    }
    class `Screen.Status` {
        <<enum>>
        Dying
        Stable
        Dead
    }
    class `Session` {
        <<interface>>
        +actions: List#lt;ChoiceGroup.Choice#gt;
        +adventure: PluginId
        +ambience: Ambience
        +answer(option: Option.Id)* Answered
        +camp: Map#lt;Option.Id, Rest#gt;
        +card: Card?
        +chapter: ChapterArt?
        +choices: List#lt;ChoiceGroup#gt;
        +combat: Combat?
        +creation: Creation?
        +credits: List#lt;String#gt;
        +cues: List#lt;Cue#gt;
        +ended: EndReason?
        +ending: String?
        +endsEarly: Set#lt;Option.Id#gt;
        +inputs: List#lt;Input#gt;
        +leads: List#lt;Lead#gt;
        +lines: List#lt;Line#gt;
        +party: List#lt;Sheet#gt;
        +pending: Decision#lt;*, *#gt;?
        +picture: PicturePath?
        +playerDied: Boolean
        +prompt: String?
        +reading: SoundPath?
        +replayed()* Replayed
        +rests: List#lt;ChoiceGroup.Choice#gt;
        +rolls: List#lt;List#lt;Roll#gt;#gt;
        +saved()* SavedText
        +scene: String?
        +sceneTitle: String?
        +scenes: List#lt;Scene.Id#gt;
        +sections: List#lt;BookSection#gt;
        +seed: Seed
        +shop: Shop?
        +standsIn: Scene.Id?
        +story: List#lt;Line#gt;
        +suggested(dice: Dice)* Option.Id?
        +tally: List#lt;String#gt;
        +told: List#lt;String#gt;
        +tried(option: Option.Id) Trial?
        +undoable: Boolean
        +undone() Undone
        +unforgiving: Boolean
        +visited: Set#lt;Scene.Id#gt;
    }
    class `StartRun` {
        <<interface>>
        +invoke(adventure: PluginId, settings: Map#lt;SystemSetting.Id, Option.Id#gt;)* Started
    }
    `Command` <|.. `Command.Act`
    `Command` <|.. `Command.Choose`
    `Command` <|.. `Command.Delete`
    `Command` <|.. `Command.ListSaves`
    `Command` <|.. `Command.Load`
    `Command` <|.. `Command.Restart`
    `Command` <|.. `Command.Save`
    `Command` <|.. `Command.Start`
    `Pick` <|.. `Pick.Place`
    `Pick` <|.. `Pick.Text`
    `Played` <|.. `Played.Shown`
    `Played` <|.. `Played.Stopped`
    `BlackBox` --> `AnswerDecision` : answerDecision
    `BlackBox` --> `LoadRun` : loadRun
    `BlackBox` --> `SaveRun` : saveRun
    `BlackBox` --> `StartRun` : startRun
    `Command.Choose` --> `Pick` : pick
    `PlayCommandLine` --> `BlackBox` : blackBox
    `Played.Shown` --> `Refusal` : refused
    `Played.Shown` --> `Screen` : screen
    `Screen.Combatant` --> `Screen.Status` : status
    `Screen.Fight` --> `Screen.Combatant` : combatants
    `Screen` *-- `Screen.Card` : card
    `Screen` *-- `Screen.Fight` : combat
```
<!-- end generated: black box -->

### 5.9 The shelf: cards, settings and pictures

`reroll-application/port` and `reroll-application/usecase`, built (U1, section 43 of the engine plan): what the menu needs before a
run starts. `ListAdventures` gives an `AdventureCard` for each adventure the `ContentSource` holds (its id, title,
blurb, levels and the `PicturePath` of its cover), sorted by title. `SettingsFor` opens an adventure as `OpenTable`
does and gives its rule system's settings as `Offered.Settings`, read from the opened `Table`, or `Offered.Refused`
with the issues that kept it closed. `ReadPicture` reads a picture's bytes through the driven `PictureSource` as a
`Picture`: `Found` or `Missing`. `reroll-adapters/output/content-yaml` implements both driven ports: `YamlContentSource`
reads each adventure's card from its `adventure.yaml` and the covers its plugins' `assets/index.json` tag, and
`FilePictureSource` reads a picture from the content folder, never outside it.

<!-- generated: content -->
```mermaid
classDiagram
    class `AdventureCard` {
        <<data>>
        +blurb: String?
        +cover: PicturePath?
        +id: PluginId
        +levels: String?
        +title: String
    }
    class `ContentSource` {
        <<interface>>
        +adventures()* List#lt;AdventureCard#gt;
        +forget() Unit
        +open(adventure: PluginId)* Opened
        +plugins()* Set#lt;PluginId#gt;
        +rootsOutside()* List#lt;String#gt;
    }
    class `FilePictureSource` {
        +read(path: PicturePath) Picture
    }
    class `ListAdventures` {
        <<interface>>
        +invoke()* List#lt;AdventureCard#gt;
        +rootsOutside()* List#lt;String#gt;
    }
    class `ListAdventuresService` {
        +invoke() List#lt;AdventureCard#gt;
        +rootsOutside() List#lt;String#gt;
    }
    class `Offered` {
        <<sealed interface>>
    }
    class `Offered.Refused` {
        +issues: List#lt;Issue#gt;
    }
    class `Offered.Settings` {
        +settings: List#lt;SystemSetting#gt;
    }
    class `Picture` {
        <<sealed interface>>
    }
    class `Picture.Found` {
        +bytes: ByteArray
    }
    class `Picture.Missing` {
        <<data object>>
    }
    class `PicturePath` {
        <<value>>
        +of(value: String)$ PicturePath
        +parse(value: String)$ PicturePath?
        +value: String
    }
    class `PictureSource` {
        <<interface>>
        +read(path: PicturePath)* Picture
    }
    class `ReadPicture` {
        <<interface>>
        +invoke(path: PicturePath)* Picture
    }
    class `ReadPictureService` {
        +invoke(path: PicturePath) Picture
    }
    class `SettingsFor` {
        <<interface>>
        +invoke(adventure: PluginId)* Offered
    }
    class `SettingsForService` {
        +invoke(adventure: PluginId) Offered
    }
    class `Table` {
        <<interface>>
        +load(text: SavedText)* Loaded
        +settings: List#lt;SystemSetting#gt;
        +start(seed: Seed, settings: Map#lt;SystemSetting.Id, Option.Id#gt;)* Session
    }
    class `YamlContentSource`~T : ContentEntry, E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter~ {
        +adventures() List#lt;AdventureCard#gt;
        +forget() Unit
        +open(adventure: PluginId) Opened
        +plugins() Set#lt;PluginId#gt;
        +rootsOutside() List#lt;String#gt;
    }
    `ContentSource` <|.. `YamlContentSource`
    `ListAdventures` <|.. `ListAdventuresService`
    `Offered` <|.. `Offered.Refused`
    `Offered` <|.. `Offered.Settings`
    `PictureSource` <|.. `FilePictureSource`
    `Picture` <|.. `Picture.Found`
    `Picture` <|.. `Picture.Missing`
    `ReadPicture` <|.. `ReadPictureService`
    `SettingsFor` <|.. `SettingsForService`
    `AdventureCard` --> `PicturePath` : cover
    `ListAdventuresService` --> `ContentSource` : content
    `ReadPictureService` --> `PictureSource` : pictures
    `SettingsForService` --> `ContentSource` : content
    `YamlContentSource` --> `Table` : tables
```
<!-- end generated: content -->

## 6. One turn

From the player's answer to the next decision, as the plan's slices 16 to 23 describe it and as far as the built
story, seam and run fix it. In `reroll-domain/run` the fold (16), the opening (17), settling (18), answering and the start
(19), the policy's answers and the party's defeat (20), and the log, replay and resume (21) are built; in
`application` the session, answering and replaying (22), and saving and loading (23) are built. Notes
marked **open**
are where the plan does not say; they are left for the slice named, not decided here.

```mermaid
sequenceDiagram
    actor Player
    participant Driver as Driver: UI (planned) or the random bot (built, 30)
    participant UC as Use cases: AnswerDecision (built, 22), SaveRun and LoadRun (built, 23)
    participant Sess as Session, BoundSession, BoundTable (built, 22 and 23)
    participant Game as Game.step (built, 19)
    participant Settle as Game.settle (built, 18#59; the policy, 20)
    participant Sys as GameSystem seam (built)
    participant Story as Adventure.run and offer (built)
    participant Fold as Game.apply, the fold (built, 16)

    Note over Game,Fold: before the first turn (built, 17 and 19): Game.start(seed, Input.Start(settings)) is Game.opening(seed, settings), which gives RunStarted, whose state has the play dice untouched, the start scene's entry at the bottom of the stack and each variant's frame above it, then settle(state, [RunStarted])
    Player->>Driver: picks an option
    Driver->>UC: answer with the option
    UC->>Sess: answer(option)
    alt the session waits on no decision: its story has ended
        Sess-->>UC: Refused(NothingWaiting), "No decision is waiting"
    end
    Note over UC,Sess: built (22): the answer is Input.Answer(the pending decision's id, option)#59; BoundSession keeps the log, the state, the decision the turn stopped on and what the last input told
    Sess->>Game: step(state, Input.Answer(decision id, option))
    Game->>Game: pending(state), read off the state alone: none once ended#59; a decision waiting on top#59; none under the system's own frame#59; else nextDecision(state)#59; else, with nothing on top, what the scene offers (each asks the system as settling does)
    alt no decision waits, another one waits, or the option is not offered, checked in that order
        Game-->>Sess: Step.Refused: NothingWaiting, AnotherWaiting(waiting, answered) or NotOffered(option)#59; nothing happens
        Sess-->>UC: Refused(reason), said as the player is told it ("Unknown option ...")
    else the answer fits the pending decision
        Game->>Game: the decision's answered(option) gives the frame its resume names
        Note over Game: the answer records FramePopped when the decision waited on top, then FramePushed of its frame (Stacked.Story for the scene's, Stacked.System for the system's), folded. No event names the answer: the log keeps the input (21)
        Game->>Settle: settle(state, the answer's events)
        loop one piece of work at a time, each folded before the next, until a decision stops it or the story has ended, at most 10,000
            alt a system frame on top
                Settle->>Sys: runFrame(frame, state, dice)
                Sys-->>Settle: SystemResult: occurrences, then what comes next
            else a system's decision waiting on top, or, with a story frame on top or nothing, one nextDecision(state) gives
                alt the player's
                    Note over Settle: the run stops on it: Pending.OfSystem (18)
                else another actor's (built, 20)
                    Settle->>Sys: policy(decision, state, dice)
                    Sys-->>Settle: an option#59; policy refuses one the decision does not offer, which stops the run ("Policy chose unknown option")
                    Note over Settle: the piece records DiceRolled(rolls, dice) if the policy rolled, FramePopped when the decision waited on top, then FramePushed of the decision's frame for the answer
                end
            else no decision, a story frame on top
                Settle->>Story: run(frame, story state, SystemRules, dice)
                Story->>Sys: through SystemRules (18): applyEffect, resolveCheck, startEncounter, holds, with the state and the piece's dice
                Sys-->>Story: SystemResult, kept whole as what the system made
                Story-->>Settle: StoryResult: what the system made, the story's events, its frames
            else no decision, the stack empty
                Settle->>Story: offer(story state, SystemRules)
                Story-->>Settle: a decision for the player, which stops the run (Pending.OfStory), or Ending or DeadEnd, which becomes AdventureEnded
            end
            Settle->>Fold: in order: FramePopped, DiceRolled(rolls, dice) if it rolled, the system's events before the story's, the director after a GmOpportunity, then the system's next above the story's frames, pushed last first
            Fold->>Fold: OfRun to the run's state, OfStory and Told EncounterEnded to StoryState, Own to applyEvent
            opt the system told PartyDefeated (built, 20)
                Settle->>Fold: last of that piece, after its pushes, AdventureEnded(Defeat): the next piece finds the story ended and stops with the rest still stacked
            end
        end
        Settle-->>Game: Turn(state, events, pending), the answer's events first
        Game-->>Sess: Step.Taken(turn)
        Sess->>Sess: a new session: the log gains LogEntry(input, the turn's events), and told(state, events) gives the text of each scene entered, as it read the moment it was entered (22)
        Sess-->>UC: Next(session)
        UC-->>Driver: the session: the scene as it reads, what was told, the pending decision, how it ended
        Driver-->>Player: the next decision
    end
    opt the player saves: a use case of its own, SaveRun (built, 23)
        Driver->>UC: SaveRun(session, name)
        UC->>Sess: saved()
        Note over Sess: Game.save(adventure, seed, log) is Save(Save.Header(system, adventure, seed), log) (21, 23), written as SavedText by the BoundTable's SaveFormat, JsonSaveFormat (28)
        Sess-->>UC: the text, which UC keeps with SaveStore.write(SaveName(the session's adventure, name), text, card). Autosave (U3) keeps it the same way after each answer, under the run's own seed-autosave name, the five newest kept
        UC-->>Driver: Saved: Kept, NameTooLong, or NotKept(said) (28's validator round)
    end
    opt the player loads: LoadRun(SaveName(adventure, name)) (built, 23)
        Driver->>UC: LoadRun
        alt SaveStore.read(name) is Missing
            UC-->>Driver: NoSuchSave, and no adventure is opened
        else it is NotRead(said) (28's validator round)
            UC-->>Driver: NotRead(said), and no adventure is opened
        end
        Note over UC: ContentSource.open(the name's adventure) (YamlContentSource, built, 26b: the one table of that adventure): refused, Unplayable(issues)#59; ready, its Table.load(text)
        UC->>Sess: Table.load(text), at the BoundTable
        Note over Sess: the SaveFormat reads the text (JsonSaveFormat, 28): a SaveFlaw (no JSON, a newer or unknown format, another system, malformed at a place, an unknown kind) is Refused(Unreadable(flaw))#59; a save of another adventure is refused as AnotherAdventure(saved, playing) and never folded
        Sess->>Game: resume(save) (built, 21)
        Note over Game: findings, every one: AnotherSystem(saved, playing), NoRunStart (the log does not begin with a start whose first event is RunStarted), StartedTwice (a second RunStarted, or a later start), AnotherSeed (the run starts at other play dice than the seed gives)#59; then, folding entry by entry, AnsweredUnasked (an answer names another decision than the one waiting)
        Game->>Fold: fold(log): every event of every entry folded in order from RunStarted, so nothing rolls again and the rules are asked only to fold their own events
        Game->>Game: the log being sound, the run must be settled, read as pending reads it with nothing run: ended, or a decision for the player waiting#59; otherwise, or with nothing stacked and no scene, the save is refused as Unsettled
        Game-->>Sess: Resumption.Resumed(state) or Refused(findings)
        Sess-->>UC: Loaded.Playing(a session of the save's seed and log at that state, waiting on pending(state), having told nothing) or Refused(each finding as Unresumable)
        UC-->>Driver: Restored: Playing(session), NoSuchSave, NotRead(said), Unplayable(issues) or Refused(findings)
    end
    opt the bot checks that a run replays: ReplayRun (built, 22), session.replayed(), called by RandomBot (built, 30)
        UC->>Game: replay(seed, inputs) (built, 21): start, then step for each answer, each logged
        Note over Game: an answer refused ends the replay, Replayed.Refused(the Step.Refused, in the words a player is told), while inputs with no start first or a second start are a caller's mistake and throw
        Game-->>UC: Replayed.Played(state, log), made a session with pending(state) and what the last entry told, Replayed.Again(session), compared whole with the session (30), or Replayed.Refused(reason)
    end
```

What the steps rest on:

- **Built:** `Decision.answered` and `accepts`; `GameSystem.runFrame`, `resolveCheck`, `applyEffect`,
  `startEncounter`, `holds`, `nextDecision`, `policy`, `applyEvent`; `SystemResult` and `CheckResult`, each a
  list of `Occurrence` (`Told` or `Own`) and a list of `Next` (`Run` or `Ask`); `Rules`; `Adventure.run`, which gives
  a `StoryResult(made, events, frames)` whose `made` comes first by contract; `Adventure.offer`, which gives
  `StoryDecision.Asked`, `Ending` or `DeadEnd`; `StoryState.apply`; `NarrativeEvent.GmOpportunity`;
  `NarrativeEvent.PartyDefeated`, which the fold keeps as nothing changed and settling follows with the adventure's
  end in defeat; `StoryFrame.Director`; `Game`, holding
  the system and the adventure, `GameState`, `Stacked` (`Story`, `System`, `Waiting`), `RunEvent`, `Happened` and
  the fold, `Game.apply` ([16][p16]); `Seed` and the opening,
  `Game.opening`, which gives `RunStarted` with the start scene's entry at the bottom of the stack and each variant's
  frame above it, and settles nothing ([17][p17]); `Game.settle`, `Turn`, `Pending` and `SystemRules`: one piece of
  work at a time, each folded before the next, the order of what a piece records, a decision of the system's asked
  for whenever its own frame is not on top, the endings and the work limit ([18][p18]); `Input`, `Game.pending`,
  `Game.step`, `Step` and `Game.start`: the decision read off the state, the three refusals, the answer's events and
  the opening settled ([19][p19]); the policy's answer for an actor who is not the player, with its rolls recorded
  and an answer that is no option refused, and `AdventureEnded(Defeat)` after a piece that told `PartyDefeated`
  ([20][p20]); `LogEntry`, `Game.fold`, `Game.replay` and `Replayed`, `Save` and `Save.Header`, `Game.resume` and
  `Resumption` with its four findings ([21][p21]); `Table`, `BoundTable`, `Session`, `BoundSession`, `AnswerDecision` and `ReplayRun`, with `Game.sceneText` and `Game.told` and the refusal's
  words, `Step.Refused.said` ([22][p22]); `Game.save`, `SaveFormat`, `Table.load` and `Loaded`, `SaveStore`,
  `SaveRun` and `LoadRun`, which opens the adventure a save's name gives and refuses one of another adventure
  ([23][p23]); opening a run from content folders, `YamlContentSource` ([26][p26], 26b); the JSON format and the file
  store, `JsonSaveFormat` with a system's `SystemRecords` (`SystemJson` before [32][p32]) and `FileSaveStore` ([28][p28]); the random bot, `RandomBot`,
  which answers with an option its own dice draw and compares `ReplayRun`'s session with its own ([30][p30]).
- **Built since this picture (S10, [section 53][s53]):** the rule system's rests and scene actions offered between a
  scene's choices (`RestOption`, `SceneAction`), and its `sceneEntered` hook, whose events `settle` records after the
  story's own on entering a scene (`StoryResult.follows`), the reverse of `made` coming first.
- **Built since this picture (S8, [section 54][s54]):** a decision the player may answer by typing (`Decision.text`,
  a `TextAnswer`, `Decision.takes`), the text sent as the answer's option id, and the name part's field a creation
  carries (`Creation.name`).
- **Later, and not in this picture:** asking in the middle of a step (S11) ([Later][s145]).

## 7. Ownership and parallel work

Three tracks work on the rewrite at once, each on its own branch and often on its own machine. Two Macs share the
work: this one, which runs the engine track and reviews, validates and merges the D&D track, and the other Mac, the
only writer of D&D slices D13 to D28.

| Track | Owns | Branch | Tracker |
|---|---|---|---|
| Engine, on this Mac | `reroll-domain/*`, `application`, `reroll-adapters/*` but `reroll-adapters/output/dnd-files` and `reroll-adapters/output/dnd-view`, `reroll-fixtures/*`, `testing/blackbox`, `reroll-app/*`; `reroll-adapters/input/ui-*` and `reroll-app/desktop` pass to the UI track when it starts | `claude/kotlin-rewrite` | [#236](https://github.com/yonatankarp/re-roll/issues/236) |
| D&D | `reroll-plugins/dnd`, and `reroll-adapters/output/dnd-files`, D&D's file and save adapter, and `reroll-adapters/output/dnd-view`, what D&D shows of its runs (D29d). The other Mac alone writes slices D13 to D28 on `claude/kotlin-dnd-rules` and stops before D29 and D30, which need the engine's run loop; this Mac reviews and validates each of its slices, merges them into `claude/kotlin-dnd` and reconciles conflicts | `claude/kotlin-dnd-rules` (written), `claude/kotlin-dnd` (merged) | [#237](https://github.com/yonatankarp/re-roll/issues/237), which marks D13 to D28 claimed by the other Mac (section 7.2); [#238](https://github.com/yonatankarp/re-roll/issues/238) |
| UI | `reroll-adapters/input/ui-*`, `reroll-app/desktop`; started with U0 on this Mac | `claude/kotlin-rewrite` | [#239](https://github.com/yonatankarp/re-roll/issues/239) |

Settled by slice 32's validator round: the D&D file adapter ([D&D 5.2][dyaml]) is `reroll-adapters/output/dnd-files`, a
module under `reroll-adapters/` that names D&D classes, and the D&D track builds it. It holds `DndFiles` and, beside it,
`DndRecords`, D&D's save mapping, which is an adapter too. It depends on `reroll-plugins/dnd`, `reroll-adapters/output/content-yaml`
and `reroll-adapters/output/save`, never on `save-json`. A module under `reroll-plugins/` never depends on an adapter.

### 7.1 Shared hot spots

| What | Who may change it | How |
|---|---|---|
| The kernel seam (`kernel.system` and what `GameSystem` names) | the engine track only | the D&D track asks through the plan's seam changes (S1 to S12 in [14.2][s142], proposed in [D&D 2.2][dseam2]); a new one is added there first |
| The YAML adapter's seams (`SystemFiles`, `StoryFiles`, `Yaml`, `Flaw`, `Problem`, `Decoded`, `NotPlayedYet`, `Content`) | the engine track only | the D&D track implements it (D29) and asks for what it lacks, such as a zod message `Problem` does not have yet, as for the kernel seam |
| `settings.gradle.kts` | the track adding the module | one `include` line and its line in the header, in the slice that adds the module; merges keep both sides |
| `gradle/libs.versions.toml` | any track | the slice that first uses a library adds it (the YAML library in 24, the JSON one in 28); no version literal in a build file |
| `engine-slices.md` | the engine track | each session writes under its own slice's section |
| `dnd-slices.md` | the D&D track | the same |
| `CLAUDE.md` | either track, with the owner's say for a new rule | its own commit, so a merge conflict is small |
| `Session`, `BoundTable` and the composition root's `installed(...)` | the UI track for the members its screens read (U7 to U9), the D&D track for D&D's root line | claimed as 7.2 says before the change, and the change announced to the other track. U7's change (claimed by the U7 session, `claude/kotlin-u7`): `Session` gained `lines`, `choices`, `party` and `playerDied`, `told` being the scene lines of `lines`; `BoundTable` takes a `SystemView<S, F, R, V>` as its fourth argument; `installed(...)` takes the view as its last parameter ([U7][u7]). D30 (D&D track): `installed(...)` takes the system's definition and a function of each run's content giving its system, records and view, or its refusal (`Bound`), since D&D's are built from the run's rulebook |
| The shared narrative events (`kernel.event.NarrativeEvent`) and every exhaustive `when` over them | the engine track; the D&D track added `ActorDowned` and `LevelGained` with the owner's approval, in the slices that first emit them (D17a, D25) | both D&D branches (`claude/kotlin-dnd`, `claude/kotlin-dnd-rules`) add `ActorDowned` and `LevelGained`, and already give them their arms in `reroll-domain/run`'s `Game` and story's test `Fixtures.kt`. Merging the engine branch into either breaks the usecase tests' `Chronicle.kt`, which words every shared event and which neither branch has (the merge adds an arm for each), and `reroll-adapters/output/save`'s `save/run/ToldRecords.kt`, which stores every shared event: `claude/kotlin-dnd-rules` already stores both, so its side is kept; `claude/kotlin-dnd` has no such file yet and does not compile with it until `claude/kotlin-dnd-rules`' version arrives ([U7][u7]) |
| This document | the track whose slice changes a module, package, port or edge | in the same commit as that change: the hand-drawn parts by hand, the `generated` regions and `docs/classes` by `./gradlew :reroll-tools:architecture:generate`; `./gradlew check` fails when those differ from the code |

### 7.2 Claiming a slice

Before a machine or a session starts a slice, it claims it: it edits the body of the tracker issue (#236 for the
engine, #237 or #238 for D&D) and puts its name beside the slice, for example `- [ ] 16: the game, its state, its
events, the fold (claimed: <machine or session>)`. Nobody starts a slice that is claimed. A claim is removed when the
slice is ticked, or by the one who made it if the work stops. This exists because two machines once reworked the
same slice's tests independently: nothing marked who was on it.

### 7.3 How the branches meet

```mermaid
flowchart LR
    rewrite["claude/kotlin-rewrite<br/>branch · engine track"]
    main["main<br/>branch · what has been approved"]
    dndb["claude/kotlin-dnd<br/>branch · D&D track"]
    rulesb["claude/kotlin-dnd-rules<br/>branch · D13 to D28, written on the other Mac"]

    rewrite -->|"staged PRs, the owner approves"| main
    main -->|"merged in for engine changes"| dndb
    rewrite -->|"merged in for engine changes"| dndb
    rulesb -->|"reviewed, validated and merged on this Mac"| dndb
    dndb -->|"PR 235, the owner approves"| main
```

- `claude/kotlin-rewrite` reaches `main` in staged pull requests, each with the owner's approval (#234 brought slices
  1 to 15).
- `claude/kotlin-dnd` merges `main` or `claude/kotlin-rewrite` to pick up engine changes, and never edits the kernel
  itself.
- The other Mac writes D&D slices D13 to D28 on `claude/kotlin-dnd-rules`, and nobody else writes them; it stops
  before D29 and D30, which need the engine's run loop. This Mac reviews and validates each slice, merges it into
  `claude/kotlin-dnd` and reconciles any conflict there. Tracker #237 marks D13 to D28 as claimed by the other Mac.
- `claude/kotlin-dnd` reaches `main` through its own pull requests (#235 brought D1 to D12).

## 8. Open points

Decisions the owner has open, each built or planned on its recommendation until decided:

| Issue | Question | Where it shows here |
|---|---|---|
| [#241](https://github.com/yonatankarp/re-roll/issues/241) | plugin rules in `reroll-domain/kernel` or a module of their own | section 3 |
| [#242](https://github.com/yonatankarp/re-roll/issues/242) | a save holds the event log, or only seed and inputs | sections 1, 4 |
| [#243](https://github.com/yonatankarp/re-roll/issues/243) | seam parameters whose only reader is a rule system | section 4 |
| [#244](https://github.com/yonatankarp/re-roll/issues/244) | where the tests read the d6 fixture packs from | section 2 |
| [#245](https://github.com/yonatankarp/re-roll/issues/245) | the application hides a rule system's state from the UI | section 4.1 |
| [#246](https://github.com/yonatankarp/re-roll/issues/246) | report an entry that replaces itself instead of losing it | `kernel.library` |

Gaps in the plans, with no issue yet:

- Settled by U0: the UI module's name under `reroll-adapters/input/` is `ui-compose`.
- Settled by slice 31: the module dependencies of `reroll-app/headless`, the application, both file adapters, both drivers
  and `reroll-fixtures/system-d6-files` (section 3). Settled by slice 32: `reroll-fixtures/system-d6-files` has an `api`
  dependency on `reroll-adapters/output/save`, whose `SystemRecords` its `D6Records` implements, and on `save-json` in its
  tests only. Settled by slice 32's validator round: the D&D file adapter's name and owner, `reroll-adapters/output/dnd-files`
  of the D&D track, holding `DndFiles` and `DndRecords` (section 7).
- How the planned packages of the adapters depend on each other.
- Settled by slice 22: an option becomes `Input.Answer(the pending decision's id, option)`, and `BoundSession` holds
  the log, the state, the decision the turn stopped on and what the last input told. Settled by slice 20: a decision
  for an actor who is not the player, from `nextDecision` or waiting on top, is answered by `policy` in a piece
  of work of its own. Settled by slice 18: a player's decision from
  `nextDecision` stops the run without waiting on the stack, and each piece is folded before the next. Settled by
  slice 19: an answer records `FramePopped` when its decision waited on top and then `FramePushed` of the decision's
  frame, and no event of its own; the input is the log's (21). Settled by slice 21: a save holds the log, inputs and
  events, as #242 recommends; resuming folds it and checks the run settled, and never rolls.
