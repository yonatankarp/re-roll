# Re-roll in Kotlin: architecture

What the game is made of, drawn in the C4 style, and what is built against what is planned. It is the yardstick a
slice is checked against: a slice that adds or changes a module, package, port or dependency edge updates this file in
the same commit (`kotlin/CLAUDE.md`, "How a slice is done").

- **Built** means it is in the code at the sha named beside the graph. **Planned** means a plan section says it will
  be; each planned thing links to that section. Where a plan leaves a choice open, this file points to the decision
  issue and does not choose.
- In the diagrams a planned box has a dashed border and the word *planned*; a planned arrow is dashed. Every box says
  its name, its kind and what it is for.
- The plans: [`engine-slices.md`](engine-slices.md) (the engine track; section 14 from slice 9 on) and
  [`dnd-slices.md`][dnd] (the D&D track; on `claude/kotlin-dnd` until that track merges). The rules every slice
  follows: [`kotlin/CLAUDE.md`](../CLAUDE.md).

[dnd]: https://github.com/yonatankarp/re-roll/blob/claude/kotlin-dnd/kotlin/docs/dnd-slices.md
[s14]: engine-slices.md#14-slices-9-onward-re-cut-by-layer-to-milestone-a
[s141]: engine-slices.md#141-where-the-type-parameters-are-bound
[s142]: engine-slices.md#142-seam-changes-s1-to-s12
[s143]: engine-slices.md#143-the-slices
[s144]: engine-slices.md#144-where-each-owed-note-went
[s145]: engine-slices.md#145-later-after-milestone-a-one-line-each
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
[dseam]: https://github.com/yonatankarp/re-roll/blob/claude/kotlin-dnd/kotlin/docs/dnd-slices.md#2-seam-fit
[dseam2]: https://github.com/yonatankarp/re-roll/blob/claude/kotlin-dnd/kotlin/docs/dnd-slices.md#22-proposed-seam-changes-for-the-engine-track
[dslices]: https://github.com/yonatankarp/re-roll/blob/claude/kotlin-dnd/kotlin/docs/dnd-slices.md#3-slices
[dphase3]: https://github.com/yonatankarp/re-roll/blob/claude/kotlin-dnd/kotlin/docs/dnd-slices.md#phase-3-the-system-needs-seam-changes-s1-to-s5-s6-before-d20
[dyaml]: https://github.com/yonatankarp/re-roll/blob/claude/kotlin-dnd/kotlin/docs/dnd-slices.md#52-what-the-later-yaml-adapter-must-provide-not-designed-here

## 1. Context (C4 level 1)

The game is played by one person. Everything a game needs to know about its rules and its adventures comes from
content packs on disk, and a run is kept in a save file.

```mermaid
flowchart TB
    player["Player<br/>person<br/>plays an adventure alone by choosing among the options put to them"]
    game["Re-roll<br/>software system · partly built<br/>runs a rule system and an adventure, one decision at a time"]
    packs["Content packs<br/>files on disk · exist<br/>shipped rule systems and adventures, and private content packs the owner adds"]
    saves["Save files<br/>files on disk · planned<br/>one file a saved run"]

    player -.->|"starts, answers, saves, loads · planned"| game
    game -.->|"reads manifests, entries, adventures · planned"| packs
    game -.->|"writes and reads · planned"| saves

    classDef planned stroke-dasharray: 5 5
    class saves planned
```

| Element | Status | From |
|---|---|---|
| The game | partly built: the kernel, the story and a test rule system; nothing a player can run | [section 14][s14] |
| Reading content packs | planned, slices 24 to 27 | [24][p24], [25][p25], [26][p26], [27][p27] |
| Save files | planned, slices 23 and 28 | [23][p23], [28][p28]; what a save holds: [#242](https://github.com/yonatankarp/re-roll/issues/242) |
| The player's way in | planned: the desktop app | [#239](https://github.com/yonatankarp/re-roll/issues/239) |

Private content packs are read the same way as shipped ones and are never named in this repository.

## 2. Containers (C4 level 2)

```mermaid
flowchart TB
    player["Player<br/>person"]
    desktop["Desktop app<br/>Compose Multiplatform · planned<br/>shows the scene and the decision, takes the answer"]
    headless["Headless runner and bot<br/>JVM program · planned<br/>plays adventures with no screen, to test them"]
    core["Game core<br/>Kotlin library in each app · partly built<br/>rules, story, the turn and the use cases"]
    content["Content folders<br/>rules/ and adventures/ under each root · read planned<br/>manifests, entries, adventures as YAML"]
    store["Save store<br/>one file a save · planned<br/>keeps saved runs, replaced atomically"]

    player -.->|"plays"| desktop
    desktop -.->|"calls use cases"| core
    headless -.->|"calls use cases"| core
    core -.->|"ContentSource"| content
    core -.->|"SaveStore"| store

    classDef planned stroke-dasharray: 5 5
    class desktop,headless,content,store planned
```

| Container | Status | From |
|---|---|---|
| Desktop app | planned, not yet sliced | [#239](https://github.com/yonatankarp/re-roll/issues/239), [Later][s145] |
| Headless runner and bot | planned, milestone A | [30][p30], [31][p31] |
| Game core | `domain/kernel`, `domain/story`, `testing/system-d6` built; the rest planned | section 3 |
| Content folders | the folders exist; reading them is planned | [24][p24] to [27][p27]; where tests read the d6 packs from: [#244](https://github.com/yonatankarp/re-roll/issues/244) |
| Save store | planned | [28][p28] |

## 3. Components (C4 level 3): the Gradle modules

Each layer is its own Gradle module, so the compiler enforces that dependencies point inward. `domain/` is a folder,
not a module.

```mermaid
flowchart BT
    kernel["domain/kernel<br/>module · built<br/>ids, versions, dice, plugins, content, the rule-system seam"]
    story["domain/story<br/>module · built<br/>the adventure, story state and events, story frames"]
    run["domain/run<br/>module · planned<br/>a run's state, its opening, the turn, the log"]
    app["application<br/>module · planned<br/>use cases and the ports they need"]
    yaml["adapters/content-yaml<br/>module · planned<br/>reads manifests, entries and adventures"]
    json["adapters/save-json<br/>module · planned<br/>the save format and the file store"]
    bot["adapters/bot<br/>module · planned<br/>the random bot, a driver of use cases"]
    ui["adapters/ui-compose<br/>module · planned<br/>the Compose UI, a driver of use cases"]
    dnd["plugins/dnd<br/>module · built on claude/kotlin-dnd-rules<br/>the D&D 5.5e rule system"]
    dndyaml["D&D file adapter<br/>module · planned, name open<br/>D&D entries and adventure parts from YAML"]
    d6["testing/system-d6<br/>module · built<br/>a small rule system for tests"]
    d6files["testing/system-d6-files<br/>module · planned<br/>d6 read from YAML and written to JSON"]
    headless["app/headless<br/>module · planned<br/>composition root for milestone A"]
    desktop["app/desktop<br/>module · planned<br/>composition root of the desktop app"]

    story --> kernel
    d6 --> kernel
    dnd --> kernel
    story -.->|"tests only"| d6
    run -.-> story
    app -.-> run
    yaml -.-> app
    json -.-> app
    bot -.-> app
    ui -.-> app
    d6files -.-> d6
    d6files -.-> yaml
    d6files -.->|"not stated"| json
    dndyaml -.-> dnd
    dndyaml -.-> yaml
    headless -.->|"wires"| yaml
    headless -.->|"wires"| json
    headless -.->|"wires"| bot
    headless -.->|"wires"| d6files
    desktop -.->|"wires"| ui

    classDef planned stroke-dasharray: 5 5
    class run,app,yaml,json,bot,ui,dndyaml,d6files,headless,desktop planned
```

The three solid arrows are the built module edges (section 3.7). The dashed `tests only` arrow is a test dependency
in `domain/story`'s build file, not an edge of main code, and is outside the derived graph.

| Module | Status | Plan |
|---|---|---|
| `domain/kernel`, `domain/story`, `testing/system-d6` | built at `e226e90` | slices 1 to 15, [sections 15 to 21](engine-slices.md#15-slice-9-in-detail) |
| `plugins/dnd` | built on `claude/kotlin-dnd-rules` at `9070256`, D1 to D12; not on `main`; does not implement `GameSystem` yet | [D&D slices][dslices]; `DndSystem` is D13 ([phase 3][dphase3]) |
| `domain/run` | planned, slices 16 to 21; `api` on `domain/story` | [16][p16] to [21][p21] |
| `application` | planned, slices 22 and 23; `api` on `domain/run` | [22][p22], [23][p23] |
| `adapters/content-yaml` | planned, slices 24 to 26; depends on `application` | [24][p24], [25][p25], [26][p26] |
| `adapters/save-json` | planned, slice 28; depends on `application` | [28][p28] |
| `adapters/bot` | planned, slice 30; depends on `application` | [30][p30] |
| `testing/system-d6-files` | planned, slices 27 and 29; depends on `testing/system-d6` and `adapters/content-yaml`. Slice 29 gives it a `SystemJson`, which is `adapters/save-json`'s, but names no dependency on that module | [27][p27], [29][p29] |
| `app/headless` | planned, slice 31: installs d6 with `D6Files` and `JsonSaveFormat(D6Json)` and runs the bot. The slice lists no Gradle dependencies; the arrows above are what it wires | [31][p31] |
| D&D file adapter | planned by the D&D plan, "e.g. `adapters/dnd-yaml`", depending on `plugins/dnd` and the YAML adapter. Its name, its owner and a D&D `SystemJson` are not planned anywhere yet | [D&D 5.2][dyaml] |
| `adapters/ui-compose`, `app/desktop` | planned, not sliced. The UI module's name is open: `adapters/ui-compose` in #239, `adapters/compose-ui` in the Later list | [#239](https://github.com/yonatankarp/re-roll/issues/239), [Later][s145] |

Where the plugin rules live (manifests, selection, replacements, the reference check) is
[#241](https://github.com/yonatankarp/re-roll/issues/241): built in `domain/kernel` on the recommendation; the other
choice is a `domain/library` module.

### 3.1 How the built graph is derived

The built edges below are not drawn from memory. A script reads, at a given sha, every Kotlin file under a
`src/<target>Main/` source set of `kotlin/`, takes each file's `package` line and its `import` lines, and maps an
imported name to the longest package declared by any main file at that sha; that package's module is the target
module. Same-package references need no import and give no edge. The script also looks for fully qualified names in
code (none were found) and for cycles (none, section 3.7). Test source sets are not read.

| Graph | Modules read | sha |
|---|---|---|
| Kernel, story, d6 | `domain/kernel`, `domain/story`, `testing/system-d6` | `e226e909d352c9f6cb4e987351e3573345add2b4` (`main`) |
| D&D | `plugins/dnd` | `9070256560711323f424480751e7050676558c2e` (`claude/kotlin-dnd-rules`) |

The main sources of the kernel, the story and d6 are the same at both shas, and the script gives the same graph for
them at either.

### 3.2 `domain/kernel`: packages (built, `e226e90`)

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

### 3.3 `domain/story`: packages (built, `e226e90`)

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

### 3.4 `testing/system-d6`: packages (built, `e226e90`)

One package, `testing.d6` (the d6 rule system: its state, checks, frames, effect, predicate, event and resume). It
imports `kernel.actor`, `kernel.check`, `kernel.content`, `kernel.decision`, `kernel.dice`, `kernel.encounter`,
`kernel.event`, `kernel.frame`, `kernel.plugin`, `kernel.system`, `kernel.version`.

### 3.5 `plugins/dnd`: packages (built on `claude/kotlin-dnd-rules`, `9070256`)

```mermaid
flowchart BT
    dnd_ability["dnd.ability<br/>package · built<br/>abilities, scores, skills"]
    dnd_dice["dnd.dice<br/>package · built<br/>dice expressions, the d20 roll, advantage"]
    dnd_formula["dnd.formula<br/>package · built<br/>formulas and amounts"]
    dnd_damage["dnd.damage<br/>package · built<br/>damage, its types, what a creature does with it"]
    dnd_progression["dnd.progression<br/>package · built<br/>level and XP"]
    dnd_spellcasting["dnd.spellcasting<br/>package · built<br/>spells, slots, cantrip tiers"]
    dnd_action["dnd.action<br/>package · built<br/>attacks and known actions"]
    dnd_equipment["dnd.equipment<br/>package · built<br/>weapons, armour, shields, Armor Class"]
    dnd_feature["dnd.feature<br/>package · built<br/>features, feats, passives"]
    dnd_character["dnd.character<br/>package · built<br/>classes, species, backgrounds, a build"]
    dnd_creature["dnd.creature<br/>package · built<br/>a creature's statistics"]
    dnd_monster["dnd.monster<br/>package · built<br/>monsters and multiattack"]
    dnd_grid["dnd.grid<br/>package · built<br/>squares, the battlemap, cover, areas"]
    dnd_condition["dnd.condition<br/>package · built<br/>conditions"]
    dnd_health["dnd.health<br/>package · built<br/>wounds and death saves"]
    dnd_treasure["dnd.treasure<br/>package · built<br/>coins"]
    dnd_difficulty["dnd.difficulty<br/>package · built<br/>the difficulty setting"]
    dnd_state["dnd.state<br/>package · built<br/>DndState, actors, DndEvent, active effects"]

    dnd_action --> dnd_damage
    dnd_action --> dnd_spellcasting
    dnd_character --> dnd_ability
    dnd_character --> dnd_action
    dnd_character --> dnd_dice
    dnd_character --> dnd_equipment
    dnd_character --> dnd_feature
    dnd_character --> dnd_progression
    dnd_character --> dnd_spellcasting
    dnd_creature --> dnd_ability
    dnd_creature --> dnd_action
    dnd_creature --> dnd_formula
    dnd_damage --> dnd_formula
    dnd_equipment --> dnd_ability
    dnd_equipment --> dnd_damage
    dnd_equipment --> dnd_dice
    dnd_equipment --> dnd_formula
    dnd_formula --> dnd_ability
    dnd_formula --> dnd_dice
    dnd_monster --> dnd_ability
    dnd_monster --> dnd_action
    dnd_monster --> dnd_creature
    dnd_spellcasting --> dnd_damage
    dnd_spellcasting --> dnd_dice
    dnd_spellcasting --> dnd_formula
    dnd_spellcasting --> dnd_progression
    dnd_state --> dnd_condition
    dnd_state --> dnd_dice
    dnd_state --> dnd_health
    dnd_state --> dnd_treasure
```

What each D&D package imports from the kernel (built, `9070256`); packages not listed import nothing from it:

| Package | Kernel packages it imports |
|---|---|
| `dnd.action`, `dnd.character`, `dnd.creature`, `dnd.feature`, `dnd.spellcasting` | `kernel.content` |
| `dnd.dice` | `kernel.dice` |
| `dnd.formula` | `kernel.content`, `kernel.dice` |
| `dnd.grid` | `kernel.actor` |
| `dnd.state` | `kernel.actor`, `kernel.content`, `kernel.event`, `kernel.system` |

`DndState` implements `SystemState` and `DndEvent` implements `SystemEvent`; nothing in the module implements
`GameSystem` yet. The D&D plan's package list ([section 3][dslices]: `ability`, `dice`, `damage`, `grid`, `content`,
`character`, `creature`, `state`, `combat`, `system`) is a target: `content`, `combat` and `system` do not exist yet,
and eleven packages that it does not list do.

### 3.6 Planned packages

The plan names these packages. It does not say how they depend on each other, so no edge is drawn: the slice that
builds a package records its edges here.

| Module | Package | Holds | Plan |
|---|---|---|---|
| `domain/run` | `run.state` | `Game`, `GameState`, `Stacked`, `RunEvent`, `Happened`, the fold | [16][p16] |
| `domain/run` | `run.start` | `Seed`, the opening of a run | [17][p17] |
| `domain/run` | `run.turn` | settling, `SystemRules`, `Input`, `step`, `pending`, the system's own turns | [18][p18], [19][p19], [20][p20] |
| `domain/run` | `run.log` | `LogEntry`, fold and replay, `Save`, resume | [21][p21] |
| `application` | `play` | `Table`, `Session`, `BoundTable`, `BoundSession`, `SeedSource`, the play use cases | [22][p22] |
| `application` | `content` | `ContentSource` | [22][p22] |
| `application` | `save` | `SavedText`, `SaveName`, `SaveFormat`, `SaveStore`, the save use cases | [23][p23] |
| `adapters/content-yaml` | `yaml.plugin`, `yaml.content`, `yaml.adventure` | scanning and manifests; entries and `SystemFiles`; adventures and `ContentSource.open` | [24][p24], [25][p25], [26][p26] |
| `adapters/save-json` | `json.save` | `SystemJson`, `JsonSaveFormat`, `FileSaveStore` | [28][p28] |
| `adapters/bot` | `bot` | the random bot, `NumberedSeeds` | [30][p30] |

### 3.7 The derived edges, as a baseline

The script's output, which the diagrams above repeat. A later check derives the graph again and compares it with
this list.

```text
sha e226e909d352c9f6cb4e987351e3573345add2b4 (domain/kernel, domain/story, testing/system-d6)
module: domain/story -> domain/kernel
module: testing/system-d6 -> domain/kernel
kernel.check -> kernel.decision, kernel.event, kernel.frame
kernel.content -> kernel.plugin
kernel.decision -> kernel.actor, kernel.frame
kernel.encounter -> kernel.content
kernel.event -> kernel.actor, kernel.encounter
kernel.library -> kernel.content, kernel.plugin, kernel.selection
kernel.plugin -> kernel.version
kernel.selection -> kernel.plugin, kernel.system, kernel.version
kernel.system -> kernel.actor, kernel.check, kernel.content, kernel.decision, kernel.dice, kernel.encounter,
                 kernel.event, kernel.frame, kernel.plugin, kernel.version
kernel.actor, kernel.dice, kernel.frame, kernel.version -> (none)
story.adventure -> story.finding, story.party, story.scene, story.state,
                   kernel.check, kernel.content, kernel.encounter, kernel.system
story.finding -> story.scene, kernel.check, kernel.encounter
story.frame -> story.adventure, story.scene, story.state, kernel.actor, kernel.check, kernel.decision, kernel.dice,
               kernel.encounter, kernel.frame, kernel.system
story.party -> kernel.actor, kernel.dice
story.scene -> kernel.check, kernel.content, kernel.dice, kernel.encounter, kernel.system
story.state -> story.scene, kernel.check, kernel.encounter, kernel.event
testing.d6 -> kernel.actor, kernel.check, kernel.content, kernel.decision, kernel.dice, kernel.encounter,
              kernel.event, kernel.frame, kernel.plugin, kernel.system, kernel.version
cycles: none (packages), none (modules)

sha 9070256560711323f424480751e7050676558c2e (plugins/dnd)
module: plugins/dnd -> domain/kernel
dnd.action -> dnd.damage, dnd.spellcasting, kernel.content
dnd.character -> dnd.ability, dnd.action, dnd.dice, dnd.equipment, dnd.feature, dnd.progression, dnd.spellcasting,
                 kernel.content
dnd.creature -> dnd.ability, dnd.action, dnd.formula, kernel.content
dnd.damage -> dnd.formula
dnd.dice -> kernel.dice
dnd.equipment -> dnd.ability, dnd.damage, dnd.dice, dnd.formula
dnd.feature -> kernel.content
dnd.formula -> dnd.ability, dnd.dice, kernel.content, kernel.dice
dnd.grid -> kernel.actor
dnd.monster -> dnd.ability, dnd.action, dnd.creature
dnd.spellcasting -> dnd.damage, dnd.dice, dnd.formula, dnd.progression, kernel.content
dnd.state -> dnd.condition, dnd.dice, dnd.health, dnd.treasure, kernel.actor, kernel.content, kernel.event,
             kernel.system
dnd.ability, dnd.condition, dnd.difficulty, dnd.health, dnd.progression, dnd.treasure -> (none)
cycles: none (packages), none (modules)
```

## 4. Ports and adapters

A driver (the bot, the UI) calls use cases and nothing below them. The use cases depend on ports. A rule system
plugs in through the kernel's seam, `GameSystem`, and the story reaches it only through its own port, `Rules`, which
the run implements over the seam.

```mermaid
flowchart LR
    subgraph drivers["Driving adapters"]
        botd["adapters/bot<br/>driver · planned<br/>plays runs at random"]
        uid["adapters/ui-compose<br/>driver · planned<br/>the player's screens"]
    end
    subgraph appl["application · planned"]
        uc["Use cases · planned<br/>ListAdventures, StartRun, AnswerDecision, ReplayRun, SaveRun, LoadRun"]
        tbl["Table and Session<br/>interfaces, no type parameters · planned<br/>all a driver sees of a run"]
        bound["BoundTable and BoundSession<br/>generic classes · planned<br/>hold the Game and its SaveFormat"]
        cs["ContentSource<br/>driven port · planned"]
        ss["SeedSource<br/>driven port · planned"]
        sf["SaveFormat<br/>driven port, typed · planned"]
        st["SaveStore<br/>driven port · planned"]
    end
    subgraph dom["domain"]
        game["Game<br/>domain/run · planned<br/>one system with one adventure: start, step, settle, fold"]
        rules["Rules<br/>story port · built<br/>what the story asks of the rule system"]
        sysrules["SystemRules<br/>domain/run · planned<br/>Rules over a GameSystem, a state and the dice"]
        seam["GameSystem<br/>kernel seam · built<br/>the plugin port a rule system implements"]
    end
    subgraph driven["Driven adapters and rule systems"]
        yaml["content-yaml<br/>adapter · planned<br/>scans, selects, loads, builds the adventure"]
        sysfiles["SystemFiles<br/>typed adapter seam · planned<br/>a system's YAML decoders"]
        jsonf["JsonSaveFormat<br/>adapter · planned"]
        sysjson["SystemJson<br/>typed adapter seam · planned<br/>a system's JSON codecs"]
        files["FileSaveStore<br/>adapter · planned"]
        seeds["NumberedSeeds<br/>adapter · planned"]
        d6["D6System<br/>rule system · built"]
        dndsys["DndSystem<br/>rule system · planned, D13"]
        d6io["D6Files, D6Json<br/>d6's typed seams · planned"]
    end
    root["app/headless<br/>composition root · planned<br/>one line a system binds its eight types"]

    botd -.-> uc
    uid -.-> uc
    uc -.-> tbl
    uc -.-> cs
    uc -.-> ss
    uc -.-> st
    bound -.->|"implements"| tbl
    bound -.-> game
    bound -.-> sf
    game -.-> seam
    sysrules -.->|"implements"| rules
    sysrules -.-> seam
    d6 -->|"implements"| seam
    dndsys -.->|"implements"| seam
    yaml -.->|"implements"| cs
    yaml -.-> sysfiles
    seeds -.->|"implements"| ss
    jsonf -.->|"implements"| sf
    jsonf -.-> sysjson
    files -.->|"implements"| st
    d6io -.->|"implements"| sysfiles
    d6io -.->|"implements"| sysjson
    root -.->|"binds"| bound

    classDef planned stroke-dasharray: 5 5
    class botd,uid,uc,tbl,bound,cs,ss,sf,st,game,sysrules,yaml,sysfiles,jsonf,sysjson,files,seeds,dndsys,d6io,root planned
```

| Port or seam | Kind | Implemented by | Status | Plan |
|---|---|---|---|---|
| `ListAdventures`, `StartRun`, `AnswerDecision`, `ReplayRun` | driving ports (use cases) | `application.play` | planned | [22][p22] |
| `SaveRun`, `LoadRun` | driving ports (use cases) | `application.save` | planned | [23][p23] |
| `ContentSource` (`adventures`, `open`) | driven port | `adapters/content-yaml` | planned | [22][p22], [24][p24], [26][p26] |
| `SeedSource` | driven port | `NumberedSeeds` in `adapters/bot`; a random one is Later | planned | [22][p22], [30][p30], [Later][s145] |
| `SaveFormat` (typed) | driven port, held by the `BoundTable` | `JsonSaveFormat` with a system's `SystemJson` | planned | [23][p23], [28][p28] |
| `SaveStore` | driven port | `FileSaveStore` | planned | [23][p23], [28][p28] |
| `GameSystem` | plugin port (kernel seam) | `D6System` (built); `DndSystem` (D13) | built | [14.2][s142], [D&D 2][dseam] |
| `Rules` | the story's port to the rule system | `SystemRules` | port built, adapter planned | [18][p18] |
| `SystemFiles` | typed seam of the YAML adapter | `D6Files`; D&D's file adapter | planned | [25][p25], [27][p27], [D&D 5.2][dyaml] |
| `SystemJson` | typed seam of the JSON adapter | `D6Json`; D&D's is not planned | planned | [28][p28], [29][p29] |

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
| `Adventure` (story) | generic in effect, predicate, check and encounter | built |
| `Game` (`domain/run`) | one system with one adventure; every pure function of a run is a member or takes one | planned, [16][p16] |
| `BoundTable`, `BoundSession` (`application`) | the one generic pair in the application; they implement `Table` and `Session`, which have no type parameter | planned, [22][p22] |
| `SystemFiles`, `SystemJson` (adapters) | one typed seam in each file adapter, implemented once per system | planned, [25][p25], [28][p28] |
| the composition root (`app/headless`, later `app/desktop`) | one line per installed system, where the concrete classes are known and the compiler infers all eight | planned, [31][p31] |

No cast anywhere: a `Table` is made by generic code that still knows the types. **The UI sees only `Session`.** What
it shows of a system's state (a character sheet, the board) has to be a member of `Session` that the system fills
through a seam member added when its reader exists. That cost is open as
[#245](https://github.com/yonatankarp/re-roll/issues/245). A save passes through the application as text it does not
read, so saving is two ports: the typed `SaveFormat` and the `SaveStore` of named texts. Whether a save holds the
event log at all is [#242](https://github.com/yonatankarp/re-roll/issues/242).

## 5. Level 4: classes

The diagrams in this section are generated from the code, not drawn by hand, so they cannot drift from it. The tool
that generates them is still to be built, on this branch; until it runs, each heading below holds a placeholder.
Each generated diagram will say the sha it was generated from.

### 5.1 The rule-system seam

`GameSystem` and its eight type parameters, `SystemDefinition`, `RunSetup`, `Decision`, `Resume`, `Next`,
`Occurrence`, `SystemEvent`, `NarrativeEvent`, `SystemResult`, `CheckResult`, `Encounter`, `SystemEffect`.

*Placeholder: generated diagram to come.*

### 5.2 The story's frames and results

`StoryFrame` and its variants, `StoryResult`, `Rules`, `StoryDecision`.

*Placeholder: generated diagram to come.*

### 5.3 The adventure aggregate

`Adventure` and what it owns (`Scene`, `Choice`, `Clock`, `Npc`, `Secret`, `Faction`, `Variant`, `Beat`, `Party`),
and what refers to what by id.

*Placeholder: generated diagram to come.*

### 5.4 A run's game state

`domain/run`'s game state, once it is on `main` (planned, [16][p16]).

*Placeholder: generated diagram to come.*

## 6. One turn

From the player's answer to the next decision, as the plan's slices 16 to 23 describe it and as far as the built
story and seam fix it. Everything in `domain/run` and `application` is planned. Notes marked **open** are where the
plan does not say; they are left for the slice named, not decided here.

```mermaid
sequenceDiagram
    actor Player
    participant Driver as Driver: UI or bot (planned)
    participant UC as AnswerDecision use case (planned, 22)
    participant Sess as Session, BoundSession (planned, 22)
    participant Game as Game.step (planned, 19)
    participant Settle as Game.settle (planned, 18 and 20)
    participant Sys as GameSystem seam (built)
    participant Story as Adventure.run and offer (built)
    participant Fold as Game.apply, the fold (planned, 16)

    Player->>Driver: picks an option
    Driver->>UC: answer with the option
    UC->>Sess: answer(option)
    Note over UC,Sess: open (22): how the option becomes Input.Answer(decision id, option), and whether BoundSession keeps the state, the log or both
    Sess->>Game: step(state, answer)
    alt no decision waits, another one waits, or the option is not offered
        Game-->>Sess: Refused(reason), the state as it was
        Sess-->>UC: Refused(reason)
    else the answer fits the pending decision
        Game->>Game: the decision's answered(option) gives the frame its resume names
        Note over Game: open (19): which run events the answer itself records
        Game->>Settle: settle(state, events so far)
        loop one piece of work at a time, until a decision waits for the player or the story has ended, at most 10,000
            alt a system frame on top
                Settle->>Sys: runFrame(frame, state, dice)
                Sys-->>Settle: SystemResult: occurrences, then what comes next
            else no system frame on top
                Settle->>Sys: nextDecision(state), the system's own turns (20)
                alt a decision for an actor who is not the player
                    Settle->>Sys: decidePolicy(decision, state, dice)
                    Sys-->>Settle: an option, the step's dice recorded
                else a decision for the player
                    Note over Settle,Sys: open (20): where it is put to wait, and that the step stops there
                else no decision, a story frame on top
                    Settle->>Story: run(frame, story state, SystemRules, dice)
                    Story->>Sys: through SystemRules (18): applyEffect, resolveCheck, startEncounter, holds
                    Sys-->>Story: SystemResult, kept whole as what the system made
                    Story-->>Settle: StoryResult: what the system made, the story's events, its frames
                else no decision, the stack empty
                    Settle->>Story: offer(story state, rules)
                    Story-->>Settle: a decision for the player, or Ending or DeadEnd, which becomes AdventureEnded
                end
            end
            Settle->>Fold: in order: FramePopped, DiceRolled if it rolled, the system's events before the story's, the director after a GmOpportunity, frames pushed last first
            Fold->>Fold: OfRun to the run's state, OfStory and Told EncounterEnded to StoryState, Own to applyEvent
            opt Told PartyDefeated (20)
                Settle->>Fold: AdventureEnded(Defeat)
            end
        end
        Note over Settle,Fold: open (18): folding each piece before the next follows from one piece at a time, not stated in words
        Settle-->>Game: Turn(state, events, pending)
        Game-->>Sess: Stepped(turn)
        Sess->>Sess: keeps the input, the log gains LogEntry(input, events) (21)
        Sess-->>UC: Next(session)
        UC-->>Driver: the session: pending decision, scene, visited, ended
        Driver-->>Player: the next decision
    end
    opt the player saves: a use case of its own, SaveRun (23)
        Driver->>UC: SaveRun
        Note over UC: Session.saved() through the BoundTable's SaveFormat, then SaveStore.write(name, text). Autosave is Later.
    end
```

What the steps rest on:

- **Built:** `Decision.answered` and `accepts`; `GameSystem.runFrame`, `resolveCheck`, `applyEffect`,
  `startEncounter`, `holds`, `nextDecision`, `decidePolicy`, `applyEvent`; `SystemResult` and `CheckResult`, each a
  list of `Occurrence` (`Told` or `Own`) and a list of `Next` (`Run` or `Ask`); `Rules`; `Adventure.run`, which gives
  a `StoryResult(made, events, frames)` whose `made` comes first by contract; `Adventure.offer`, which gives
  `StoryDecision.Asked`, `Ending` or `DeadEnd`; `StoryState.apply`; `NarrativeEvent.GmOpportunity`;
  `StoryFrame.Director`.
- **Planned:** `Game`, `GameState`, `Stacked` (`Story`, `System`, `Waiting`), `RunEvent`, `Happened` and the fold
  ([16][p16]); the opening, which puts the start scene's entry on the stack ([17][p17]); `settle`, `SystemRules`, the
  order of what a piece of work records, the work limit ([18][p18]); `Input`, `pending`, `step`, `start`
  ([19][p19]); `nextDecision`, the policy and `PartyDefeated` ([20][p20]); `LogEntry`, replay and `Save`
  ([21][p21]); `Session` and `AnswerDecision` ([22][p22]); `SaveRun` ([23][p23]).
- **Later, and not in this picture:** asking in the middle of a step (S11), and the system's `sceneEntered` hook,
  whose events come after the story's own on entering a scene, the reverse of `made` coming first (S10; [14.4][s144],
  [Later][s145]).

## 7. Ownership and parallel work

Three tracks work on the rewrite at once, each on its own branch and often on its own machine.

| Track | Owns | Branch | Tracker |
|---|---|---|---|
| Engine | `domain/*`, `application`, `adapters/*`, `testing/*`, `app/*`; `adapters/ui-*` and `app/desktop` pass to the UI track when it starts | `claude/kotlin-rewrite` | [#236](https://github.com/yonatankarp/re-roll/issues/236) |
| D&D | `plugins/dnd` | `claude/kotlin-dnd`, with `claude/kotlin-dnd-rules` on a second machine | [#237](https://github.com/yonatankarp/re-roll/issues/237), [#238](https://github.com/yonatankarp/re-roll/issues/238) |
| UI, when it starts | `adapters/ui-*`, `app/desktop` | not yet | [#239](https://github.com/yonatankarp/re-roll/issues/239) |

Open: the D&D file adapter ([D&D 5.2][dyaml]) is a module under `adapters/` that names D&D classes, so neither
"the engine owns `adapters/*`" nor "D&D owns `plugins/dnd`" covers it. Which track builds it is not settled.

### 7.1 Shared hot spots

| What | Who may change it | How |
|---|---|---|
| The kernel seam (`kernel.system` and what `GameSystem` names) | the engine track only | the D&D track asks through the plan's seam changes (S1 to S12 in [14.2][s142], proposed in [D&D 2.2][dseam2]); a new one is added there first |
| `kotlin/settings.gradle.kts` | the track adding the module | one `include` line and its line in the header, in the slice that adds the module; merges keep both sides |
| `kotlin/gradle/libs.versions.toml` | any track | the slice that first uses a library adds it (the YAML library in 24, the JSON one in 28); no version literal in a build file |
| `engine-slices.md` | the engine track | each session writes under its own slice's section |
| `dnd-slices.md` | the D&D track | the same; on `claude/kotlin-dnd` until it merges |
| `kotlin/CLAUDE.md` | either track, with the owner's say for a new rule | its own commit, so a merge conflict is small |
| This document | the track whose slice changes a module, package, port or edge | in the same commit as that change, with the new sha of its graph; the validator re-derives the graph and compares |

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
    rulesb["claude/kotlin-dnd-rules<br/>branch · D&D on a second machine"]

    rewrite -->|"staged PRs, the owner approves"| main
    main -->|"merged in for engine changes"| dndb
    rewrite -->|"merged in for engine changes"| dndb
    rulesb -->|"reviewed, then merged"| dndb
    dndb -->|"PR 235, the owner approves"| main
```

- `claude/kotlin-rewrite` reaches `main` in staged pull requests, each with the owner's approval (#234 brought slices
  1 to 15).
- `claude/kotlin-dnd` merges `main` or `claude/kotlin-rewrite` to pick up engine changes, and never edits the kernel
  itself.
- The second machine's `claude/kotlin-dnd-rules` is reviewed and merged into `claude/kotlin-dnd`.
- `claude/kotlin-dnd` reaches `main` through its own pull request (#235).

## 8. Open points

Decisions the owner has open, each built or planned on its recommendation until decided:

| Issue | Question | Where it shows here |
|---|---|---|
| [#241](https://github.com/yonatankarp/re-roll/issues/241) | plugin rules in `domain/kernel` or a module of their own | section 3 |
| [#242](https://github.com/yonatankarp/re-roll/issues/242) | a save holds the event log, or only seed and inputs | sections 1, 4 |
| [#243](https://github.com/yonatankarp/re-roll/issues/243) | seam parameters whose only reader is a rule system | section 4 |
| [#244](https://github.com/yonatankarp/re-roll/issues/244) | where the tests read the d6 fixture packs from | section 2 |
| [#245](https://github.com/yonatankarp/re-roll/issues/245) | the application hides a rule system's state from the UI | section 4.1 |
| [#246](https://github.com/yonatankarp/re-roll/issues/246) | report an entry that replaces itself instead of losing it | `kernel.library` |

Gaps in the plans, with no issue yet:

- The UI module's name (`adapters/ui-compose` or `adapters/compose-ui`).
- The D&D file adapter's name and owner, and D&D's `SystemJson`.
- The module dependencies of `testing/system-d6-files` on `adapters/save-json` (slice 29) and of `app/headless`
  (slice 31).
- How the planned packages of `domain/run`, `application` and the adapters depend on each other.
- In one turn: how an option becomes an `Input` and what `BoundSession` holds (22); what an answer records (19);
  where a player's decision from `nextDecision` waits and whether the step stops there (20); folding piece by piece, stated only by implication (18).
