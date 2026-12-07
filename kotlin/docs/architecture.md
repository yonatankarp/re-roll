# Re-roll in Kotlin: architecture

What the game is made of, drawn in the C4 style, and what is built against what is planned. It is the yardstick a
slice is checked against: a slice that adds or changes a module, package, port or dependency edge updates this file in
the same commit (`kotlin/CLAUDE.md`, "How a slice is done").

- **Built** means it is in the code: at the sha named beside a hand-drawn graph, and at this commit for what is
  generated (sections 3.7 and 5). **Planned** means a plan section says it will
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
[bb]: blackbox.md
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
    game -->|"scans for plugins and reads their manifests · built"| packs
    game -.->|"reads entries, adventures · planned"| packs
    game -.->|"writes and reads · planned"| saves

    classDef planned stroke-dasharray: 5 5
    class saves planned
```

| Element | Status | From |
|---|---|---|
| The game | partly built: the kernel, the story, a run of the game with its log, a test rule system, and the application's playing (starting, answering and replaying a run through use cases) and saves, and the scan of content packs for plugins; nothing a player can run yet, since no driver is built and no adventure is read | [section 14][s14] |
| Reading content packs | built in part: the scan of the plugin roots and each plugin's manifest (slice 24); entries, adventures and d6's files planned, slices 25 to 27 | [24][p24], [25][p25], [26][p26], [27][p27] |
| Save files | planned, slice 28; the application's saving and loading, through two ports, built (slice 23) | [23][p23], [28][p28]; what a save holds: [#242](https://github.com/yonatankarp/re-roll/issues/242) |
| The player's way in | planned: the desktop app | [#239](https://github.com/yonatankarp/re-roll/issues/239) |

Private content packs are read the same way as shipped ones and are never named in this repository.

## 2. Containers (C4 level 2)

```mermaid
flowchart TB
    player["Player<br/>person"]
    desktop["Desktop app<br/>Compose Multiplatform · planned<br/>shows the scene and the decision, takes the answer"]
    headless["Headless runner and bot<br/>JVM program · planned<br/>plays adventures with no screen, to test them"]
    blackbox["Black-box runner<br/>JVM test · planned<br/>replays the recorded cases, compares each screen"]
    cases["Black-box cases<br/>JSON in testing/blackbox · recorded<br/>commands and the screens the old game showed"]
    core["Game core<br/>Kotlin library in each app · partly built<br/>rules, story, the turn and the use cases (playing and saves built)"]
    content["Content folders<br/>rules/ and adventures/ under each root · scanned, read in part<br/>manifests read; entries, adventures as YAML planned"]
    store["Save store<br/>one file a save · planned<br/>keeps saved runs, replaced atomically"]

    player -.->|"plays"| desktop
    desktop -.->|"calls use cases"| core
    headless -.->|"calls use cases"| core
    blackbox -.->|"commands, through the black-box adapter's use cases"| core
    blackbox -.->|"reads"| cases
    core -.->|"ContentSource"| content
    core -.->|"SaveStore"| store

    classDef planned stroke-dasharray: 5 5
    class desktop,headless,blackbox,content,store planned
```

| Container | Status | From |
|---|---|---|
| Desktop app | planned, not yet sliced | [#239](https://github.com/yonatankarp/re-roll/issues/239), [Later][s145] |
| Headless runner and bot | planned, milestone A | [30][p30], [31][p31] |
| Black-box runner | planned: slice 31 runs the d6 cases as its acceptance test (milestone A), D30 the `goblin-ambush` ones (milestone B), the whole corpus gates deleting the old game | [blackbox.md][bb], [31][p31] |
| Black-box cases | recorded from the old game, `kotlin/testing/blackbox/cases/`; data only, no module | [blackbox.md][bb] |
| Game core | `domain/kernel`, `domain/story`, `testing/system-d6` and `domain/run` built (a run's state, the fold, the opening, settling, answering, the system's own turns, the log, replay and resume), and `application`'s playing (slice 22: `Table`, `Session`, `ContentSource`, `SeedSource`, `ListAdventures`, `StartRun`, `AnswerDecision`, `ReplayRun`) and saves (slice 23: `SaveFormat`, `SaveStore`, `SaveRun`, `LoadRun`); `plugins/dnd` built on `claude/kotlin-dnd` (D1 to D12) and on `claude/kotlin-dnd-rules` (D1 to D26b, D27, D28a and D28b), not on `main`; the rest planned | section 3 |
| Content folders | scanned for plugins and their manifests read (slice 24, `adapters/content-yaml`); entries and adventures planned | [24][p24] to [27][p27]; where tests read the d6 packs from: [#244](https://github.com/yonatankarp/re-roll/issues/244) |
| Save store | planned | [28][p28] |

## 3. Components (C4 level 3): the Gradle modules

Each layer is its own Gradle module, so the compiler enforces that dependencies point inward. `domain/` is a folder,
not a module. Every module sits in its layer's boundary: Domain, Application, Adapters, Plugins (rule systems),
Testing and Apps. Where the plan gives a module no domain name yet, its box says only its path.

```mermaid
flowchart BT
    subgraph layer_domain["Domain"]
        kernel["domain/kernel<br/>module · built<br/>the rule-system seam and the shared vocabulary: ids, versions, dice, plugins, content"]
        story["domain/story<br/>module · built<br/>adventures and scenes: the adventure, story state and events, story frames"]
        run["domain/run<br/>module · built<br/>a run of the game: its state, its opening, settling, answering, the system's own turns, and its log: fold, replay, what a save holds, resume"]
    end
    subgraph layer_application["Application"]
        app["application<br/>module · built in part<br/>use cases and the ports they need: playing and saves built"]
    end
    subgraph layer_adapters["Adapters"]
        yaml["adapters/content-yaml<br/>module · built in part<br/>scans plugin roots and reads manifests (built); entries and adventures (planned)"]
        json["adapters/save-json<br/>module · planned<br/>the save format and the file store"]
        bot["adapters/bot<br/>module · planned<br/>the random bot, a driver of use cases"]
        ui["adapters/ui-compose<br/>module · planned<br/>the Compose UI, a driver of use cases"]
        dndyaml["D&D file adapter<br/>module · planned, name open<br/>D&D entries and adventure parts from YAML"]
    end
    subgraph layer_plugins["Plugins (rule systems)"]
        dnd["plugins/dnd<br/>module · built on claude/kotlin-dnd<br/>the D&D 5.5e rule system"]
    end
    subgraph layer_testing["Testing"]
        d6["testing/system-d6<br/>module · built<br/>a small rule system for tests"]
        d6files["testing/system-d6-files<br/>module · planned<br/>d6 read from YAML and written to JSON"]
    end
    subgraph layer_apps["Apps"]
        headless["app/headless<br/>module · planned<br/>composition root for milestone A"]
        desktop["app/desktop<br/>module · planned<br/>composition root of the desktop app"]
    end

    story --> kernel
    d6 --> kernel
    dnd --> kernel
    run --> story
    run --> kernel
    story -.->|"tests only"| d6
    run -.->|"tests only"| d6
    app -.->|"tests only"| d6
    app --> run
    app --> story
    app --> kernel
    yaml --> kernel
    yaml -.->|"26"| app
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
    class json,bot,ui,dndyaml,d6files,headless,desktop planned
```

The nine solid arrows are the built module edges (section 3.7). The dashed `tests only` arrows are test dependencies
in `domain/story`'s, `domain/run`'s and `application`'s build files, not edges of main code, and are outside the
derived graph.

| Module | Status | Plan |
|---|---|---|
| `domain/kernel`, `domain/story`, `testing/system-d6` | built at `e226e90` | slices 1 to 15, [sections 15 to 21](engine-slices.md#15-slice-9-in-detail) |
| `plugins/dnd` | built on `claude/kotlin-dnd-rules`, D1 to D26b, D27, D28a and D28b; not on `main`; `DndSystem` implements `GameSystem` (D13) | [D&D slices][dslices]; [phase 3][dphase3] |
| `domain/run` | built: `run.state` (slice 16), `run.start` (slice 17), `run.turn`: settling (slice 18), answering and the start (slice 19), the system's own turns (slice 20), and `run.log` (slice 21); `api` on `domain/story` | [16][p16] to [21][p21] |
| `application` | built in part: `application.play` and `application.content` (slice 22), `application.save` (slice 23); `api` on `domain/run`. What later slices add to `Session` (30) and the session layer (Later) are not | [22][p22], [23][p23] |
| `adapters/content-yaml` | built in part: `yaml.plugin` (slice 24), the scan of plugin roots and the manifests read from YAML, with snakeyaml-engine-kmp; JVM file access. It depends on `domain/kernel` only until slice 26 implements `ContentSource`, `application`'s port; entries (25) and adventures (26) planned | [24][p24], [25][p25], [26][p26] |
| `adapters/save-json` | planned, slice 28; depends on `application` | [28][p28] |
| `adapters/bot` | planned, slice 30; depends on `application` | [30][p30] |
| `testing/system-d6-files` | planned, slices 27 and 29; depends on `testing/system-d6` and `adapters/content-yaml`. Slice 29 gives it a `SystemJson`, which is `adapters/save-json`'s, but names no dependency on that module | [27][p27], [29][p29] |
| `app/headless` | planned, slice 31: installs d6 with `D6Files` and `JsonSaveFormat(D6Json)` and runs the bot. The slice lists no Gradle dependencies; the arrows above are what it wires | [31][p31] |
| D&D file adapter | planned by the D&D plan, "e.g. `adapters/dnd-yaml`", depending on `plugins/dnd` and the YAML adapter. Its name, its owner and a D&D `SystemJson` are not planned anywhere yet | [D&D 5.2][dyaml] |
| `adapters/ui-compose`, `app/desktop` | planned, not sliced. The UI module's name is open: `adapters/ui-compose` in #239, `adapters/compose-ui` in the Later list | [#239](https://github.com/yonatankarp/re-roll/issues/239), [Later][s145] |

Where the plugin rules live (manifests, selection, replacements, the reference check) is
[#241](https://github.com/yonatankarp/re-roll/issues/241): built in `domain/kernel` on the recommendation; the other
choice is a `domain/library` module.

The built modules only, generated from the same import data as the baseline (section 3.7): each layer's boundary
holds its modules, each module's boundary its packages and the edges between them, and one arrow joins each pair of
modules that depend on each other. `kotlin/tools/architecture` names the layers and modules in its settings
(section 5).

<!-- generated: components -->
```mermaid
flowchart BT
    subgraph layer_adapters["Adapters"]
        subgraph module_adapters_content_yaml["Plugins read from YAML files — adapters/content-yaml"]
            package_yaml_plugin["plugin"]
        end
    end
    subgraph layer_application["Application"]
        subgraph module_application["Use cases and their ports — application"]
            package_application_content["content"]
            package_application_play["play"]
            package_application_save["save"]
            package_application_content --> package_application_play
            package_application_save --> package_application_content
            package_application_save --> package_application_play
        end
    end
    subgraph layer_domain["Domain"]
        subgraph module_domain_kernel["Rule-system seam and shared vocabulary — domain/kernel"]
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
        subgraph module_domain_run["A run of the game — domain/run"]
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
        subgraph module_domain_story["Adventures and scenes — domain/story"]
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
    subgraph layer_plugins["Plugins (rule systems)"]
        subgraph module_plugins_dnd["The D&D 5.5e rule system — plugins/dnd"]
            package_dnd_ability["ability"]
            package_dnd_action["action"]
            package_dnd_character["character"]
            package_dnd_check["check"]
            package_dnd_condition["condition"]
            package_dnd_creature["creature"]
            package_dnd_damage["damage"]
            package_dnd_dice["dice"]
            package_dnd_difficulty["difficulty"]
            package_dnd_encounter["encounter"]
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
            package_dnd_damage --> package_dnd_formula
            package_dnd_encounter --> package_dnd_grid_battlemap
            package_dnd_encounter --> package_dnd_treasure
            package_dnd_equipment --> package_dnd_ability
            package_dnd_equipment --> package_dnd_damage
            package_dnd_equipment --> package_dnd_dice
            package_dnd_equipment --> package_dnd_formula
            package_dnd_equipment --> package_dnd_treasure
            package_dnd_feature --> package_dnd_ability
            package_dnd_feature --> package_dnd_action
            package_dnd_feature --> package_dnd_damage
            package_dnd_feature --> package_dnd_dice
            package_dnd_feature --> package_dnd_equipment
            package_dnd_feature --> package_dnd_formula
            package_dnd_feature --> package_dnd_rest
            package_dnd_feature --> package_dnd_spellcasting
            package_dnd_fog --> package_dnd_grid
            package_dnd_fog --> package_dnd_grid_ground
            package_dnd_fog --> package_dnd_sight
            package_dnd_fog --> package_dnd_state
            package_dnd_formula --> package_dnd_ability
            package_dnd_formula --> package_dnd_dice
            package_dnd_grid_area --> package_dnd_grid
            package_dnd_grid_battlemap --> package_dnd_grid
            package_dnd_grid_battlemap --> package_dnd_grid_ground
            package_dnd_grid_ground --> package_dnd_grid
            package_dnd_health --> package_dnd_dice
            package_dnd_monster --> package_dnd_ability
            package_dnd_monster --> package_dnd_action
            package_dnd_monster --> package_dnd_creature
            package_dnd_monster --> package_dnd_damage
            package_dnd_monster --> package_dnd_dice
            package_dnd_shop --> package_dnd_equipment
            package_dnd_shop --> package_dnd_treasure
            package_dnd_sight --> package_dnd_condition
            package_dnd_sight --> package_dnd_creature
            package_dnd_sight --> package_dnd_grid
            package_dnd_sight --> package_dnd_grid_ground
            package_dnd_sight --> package_dnd_state
            package_dnd_spellcasting --> package_dnd_ability
            package_dnd_spellcasting --> package_dnd_condition
            package_dnd_spellcasting --> package_dnd_damage
            package_dnd_spellcasting --> package_dnd_dice
            package_dnd_spellcasting --> package_dnd_formula
            package_dnd_spellcasting --> package_dnd_progression
            package_dnd_state --> package_dnd_ability
            package_dnd_state --> package_dnd_action
            package_dnd_state --> package_dnd_character
            package_dnd_state --> package_dnd_check
            package_dnd_state --> package_dnd_condition
            package_dnd_state --> package_dnd_damage
            package_dnd_state --> package_dnd_dice
            package_dnd_state --> package_dnd_difficulty
            package_dnd_state --> package_dnd_encounter
            package_dnd_state --> package_dnd_feature
            package_dnd_state --> package_dnd_grid
            package_dnd_state --> package_dnd_grid_battlemap
            package_dnd_state --> package_dnd_grid_ground
            package_dnd_state --> package_dnd_health
            package_dnd_state --> package_dnd_monster
            package_dnd_state --> package_dnd_progression
            package_dnd_state --> package_dnd_rest
            package_dnd_state --> package_dnd_shop
            package_dnd_state --> package_dnd_treasure
            package_dnd_system --> package_dnd_ability
            package_dnd_system --> package_dnd_action
            package_dnd_system --> package_dnd_character
            package_dnd_system --> package_dnd_check
            package_dnd_system --> package_dnd_condition
            package_dnd_system --> package_dnd_creature
            package_dnd_system --> package_dnd_damage
            package_dnd_system --> package_dnd_dice
            package_dnd_system --> package_dnd_difficulty
            package_dnd_system --> package_dnd_encounter
            package_dnd_system --> package_dnd_equipment
            package_dnd_system --> package_dnd_feature
            package_dnd_system --> package_dnd_fog
            package_dnd_system --> package_dnd_formula
            package_dnd_system --> package_dnd_grid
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
    subgraph layer_testing["Testing"]
        subgraph module_testing_system_d6["The d6 rule system for tests — testing/system-d6"]
            package_testing_d6["d6"]
        end
    end
    module_adapters_content_yaml --> module_domain_kernel
    module_application --> module_domain_kernel
    module_application --> module_domain_run
    module_application --> module_domain_story
    module_domain_run --> module_domain_kernel
    module_domain_run --> module_domain_story
    module_domain_story --> module_domain_kernel
    module_plugins_dnd --> module_domain_kernel
    module_testing_system_d6 --> module_domain_kernel
```
<!-- end generated: components -->

### 3.1 How the built graph is derived

The built edges are not drawn from memory. `kotlin/tools/architecture` reads every Kotlin file under a
`src/<target>Main/` source set of each module in `kotlin/settings.gradle.kts`, takes each file's `package` line and
every name under `com.yonatankarp.reroll` it mentions outside a comment (its imports, and any fully qualified name in
code), and maps the name to the longest package declared by a main file; that package's module is the target
module. Same-package references need no import and give no edge. Test source sets are not read. A cycle between
packages or between modules fails the generator and `./gradlew check`. The result is the baseline in section 3.7,
which `check` compares with the code.

The package diagrams of sections 3.2 to 3.6 are drawn by hand from that baseline, at the sha or slice in their headings.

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

### 3.5 `plugins/dnd`: packages (built on `claude/kotlin-dnd-rules`, D19c, D21a, D21c, D21d, D22, D23, D24a and D28a)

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

### 3.6 `domain/run` and `application`: packages (built, slices 22 and 23), and the planned packages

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

What each run package imports from the story and the kernel (built, slice 22); `run.turn` also imports `run.start`, whose `opening` `start` settles, and `run.log` imports the other three, folding with `run.state`, replaying with `run.turn`'s `start` and `step`, telling of each scene entered with `run.turn`'s `sceneText`, and taking from `run.start` the `Seed` a run is replayed from and a save's header names; its `kernel.actor` is `resume`'s, which sees whether the decision waiting is the player's; `application.play` imports `run.log`, `run.start`, `run.state` and `run.turn`:

| Package | Story packages | Kernel packages |
|---|---|---|
| `run.start` | `story.frame` | `kernel.actor`, `kernel.check`, `kernel.decision`, `kernel.dice`, `kernel.encounter`, `kernel.event`, `kernel.frame`, `kernel.system` |
| `run.state` | `story.adventure`, `story.frame`, `story.state` | `kernel.check`, `kernel.decision`, `kernel.dice`, `kernel.encounter`, `kernel.event`, `kernel.frame`, `kernel.system` |
| `run.turn` | `story.frame`, `story.scene`, `story.state` | `kernel.actor`, `kernel.check`, `kernel.decision`, `kernel.dice`, `kernel.encounter`, `kernel.event`, `kernel.frame`, `kernel.system` |
| `run.log` | `story.state` | `kernel.actor`, `kernel.check`, `kernel.decision`, `kernel.encounter`, `kernel.event`, `kernel.frame`, `kernel.plugin`, `kernel.system` |

`application`'s packages (built, slices 22 and 23). `content` reads `play`, for the `Table` an adventure opens onto,
the `Session` a run starts at and the `SeedSource` it takes a seed from; `play` reads nothing of `content`. The plan
put `StartRun` in `play` and `ContentSource` in `content`, which would make the two read each other (engine-slices.md,
section 29). `save` reads both, for the `Session` it saves, the `ContentSource` that opens the adventure a save is of
and the `Table` that loads it; neither reads `save`. So what `Table.load` and `Session.saved` name, `SavedText`,
`SaveFormat` and `Loaded`, is in `play`, where the plan had it in `save` (section 30).

```mermaid
flowchart BT
    app_play["application.play<br/>package · built<br/>playing a run: Table, Session, Answered, BoundTable, BoundSession, SeedSource, AnswerDecision, ReplayRun; what a table loads and a session saves: SavedText, SaveFormat, Loaded"]
    app_content["application.content<br/>package · built<br/>what there is to play: ContentSource, Opened, ListAdventures, StartRun, Started"]
    app_save["application.save<br/>package · built<br/>keeping runs: SaveName, SaveStore, SaveRun, LoadRun, Restored"]

    app_content --> app_play
    app_save --> app_content
    app_save --> app_play
```

| Package | Application packages | Run packages | Story packages | Kernel packages |
|---|---|---|---|---|
| `application.play` | none | `run.log`, `run.start`, `run.state`, `run.turn` | `story.state` | `kernel.check`, `kernel.decision`, `kernel.encounter`, `kernel.event`, `kernel.frame`, `kernel.plugin`, `kernel.system` |
| `application.content` | `play` | none | none | `kernel.content`, `kernel.decision`, `kernel.plugin`, `kernel.system` |
| `application.save` | `content`, `play` | none | none | `kernel.content`, `kernel.plugin` |

`adapters/content-yaml`'s package (built, slice 24), the first adapter's: `yaml.plugin` scans the roots of a storage
for plugins (`scanPlugins`, on the JVM) and reads each `plugin.yaml` with the YAML library, giving a `Catalog`: every
manifest read, in the order met, which `Selection.of` takes; the adventures; and a typed `Catalog.Finding` for each
problem, rendered as the old engine's `Issue`. The YAML library is named only in its `YamlDocument`, internal to the
package. It imports `kernel.content` (`Issue`), `kernel.plugin` and `kernel.version`, and nothing of the application
yet:

| Package | Kernel packages |
|---|---|
| `yaml.plugin` | `kernel.content`, `kernel.plugin`, `kernel.version` |

The plan names the packages below. It does not say how they depend on each other, so no edge is drawn: the slice
that builds a package records its edges here.

| Module | Package | Holds | Plan |
|---|---|---|---|
| `adapters/content-yaml` | `yaml.content`, `yaml.adventure` | entries and `SystemFiles`; adventures and `ContentSource` | [25][p25], [26][p26] |
| `adapters/save-json` | `json.save` | `SystemJson`, `JsonSaveFormat`, `FileSaveStore` | [28][p28] |
| `adapters/bot` | `bot` | the random bot, `NumberedSeeds` | [30][p30] |

### 3.7 The derived edges, as a baseline

Generated from the main sources of every module in `kotlin/settings.gradle.kts` (section 3.1); the diagrams above
repeat it. Each package's line names the packages it refers to; the last line names those that refer to no other.

<!-- generated: baseline -->
```text
modules: adapters/content-yaml, application, domain/kernel, domain/run, domain/story, plugins/dnd, testing/system-d6
module: adapters/content-yaml -> domain/kernel
module: application -> domain/kernel
module: application -> domain/run
module: application -> domain/story
module: domain/run -> domain/kernel
module: domain/run -> domain/story
module: domain/story -> domain/kernel
module: plugins/dnd -> domain/kernel
module: testing/system-d6 -> domain/kernel
application.content -> application.play, kernel.content, kernel.decision, kernel.plugin, kernel.system
application.play -> kernel.check, kernel.decision, kernel.encounter, kernel.event, kernel.frame, kernel.plugin,
                    kernel.system, run.log, run.start, run.state, run.turn, story.state
application.save -> application.content, application.play, kernel.content, kernel.plugin
dnd.action -> dnd.damage, dnd.spellcasting, kernel.content
dnd.character -> dnd.ability, dnd.action, dnd.dice, dnd.equipment, dnd.feature, dnd.formula, dnd.progression,
                 dnd.spellcasting, kernel.content
dnd.check -> dnd.ability, kernel.check
dnd.creature -> dnd.ability, dnd.action, dnd.formula, dnd.grid.ground, kernel.content
dnd.damage -> dnd.formula
dnd.dice -> kernel.dice
dnd.encounter -> dnd.grid.battlemap, dnd.treasure, kernel.content, kernel.encounter
dnd.equipment -> dnd.ability, dnd.damage, dnd.dice, dnd.formula, dnd.treasure
dnd.feature -> dnd.ability, dnd.action, dnd.damage, dnd.dice, dnd.equipment, dnd.formula, dnd.rest, dnd.spellcasting,
               kernel.content
dnd.fog -> dnd.grid, dnd.grid.ground, dnd.sight, dnd.state, kernel.actor
dnd.formula -> dnd.ability, dnd.dice, kernel.content, kernel.dice
dnd.grid.area -> dnd.grid
dnd.grid.battlemap -> dnd.grid, dnd.grid.ground, kernel.actor
dnd.grid.ground -> dnd.grid
dnd.health -> dnd.dice
dnd.monster -> dnd.ability, dnd.action, dnd.creature, dnd.damage, dnd.dice, kernel.content
dnd.shop -> dnd.equipment, dnd.treasure, kernel.content
dnd.sight -> dnd.condition, dnd.creature, dnd.grid, dnd.grid.ground, dnd.state, kernel.actor
dnd.spellcasting -> dnd.ability, dnd.condition, dnd.damage, dnd.dice, dnd.formula, dnd.progression, kernel.content
dnd.state -> dnd.ability, dnd.action, dnd.character, dnd.check, dnd.condition, dnd.damage, dnd.dice, dnd.difficulty,
             dnd.encounter, dnd.feature, dnd.grid, dnd.grid.battlemap, dnd.grid.ground, dnd.health, dnd.monster,
             dnd.progression, dnd.rest, dnd.shop, dnd.treasure, kernel.actor, kernel.content, kernel.encounter,
             kernel.event, kernel.system
dnd.system -> dnd.ability, dnd.action, dnd.character, dnd.check, dnd.condition, dnd.creature, dnd.damage, dnd.dice,
              dnd.difficulty, dnd.encounter, dnd.equipment, dnd.feature, dnd.fog, dnd.formula, dnd.grid,
              dnd.grid.battlemap, dnd.grid.ground, dnd.health, dnd.monster, dnd.progression, dnd.rest, dnd.shop,
              dnd.sight, dnd.spellcasting, dnd.state, dnd.treasure, kernel.actor, kernel.check, kernel.content,
              kernel.decision, kernel.dice, kernel.encounter, kernel.event, kernel.frame, kernel.plugin, kernel.system,
              kernel.version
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
run.log -> kernel.actor, kernel.check, kernel.decision, kernel.encounter, kernel.event, kernel.frame, kernel.plugin,
           kernel.system, run.start, run.state, run.turn, story.state
run.start -> kernel.actor, kernel.check, kernel.decision, kernel.dice, kernel.encounter, kernel.event, kernel.frame,
             kernel.system, run.state, story.frame
run.state -> kernel.check, kernel.decision, kernel.dice, kernel.encounter, kernel.event, kernel.frame, kernel.system,
             story.adventure, story.frame, story.state
run.turn -> kernel.actor, kernel.check, kernel.decision, kernel.dice, kernel.encounter, kernel.event, kernel.frame,
            kernel.system, run.start, run.state, story.frame, story.scene, story.state
story.adventure -> kernel.check, kernel.content, kernel.encounter, kernel.system, story.finding, story.party,
                   story.scene, story.state
story.finding -> kernel.check, kernel.encounter, story.scene
story.frame -> kernel.actor, kernel.check, kernel.decision, kernel.dice, kernel.encounter, kernel.frame, kernel.system,
               story.adventure, story.scene, story.state
story.party -> kernel.actor, kernel.dice
story.scene -> kernel.check, kernel.content, kernel.dice, kernel.encounter, kernel.system
story.state -> kernel.check, kernel.encounter, kernel.event, story.scene
testing.d6 -> kernel.actor, kernel.check, kernel.content, kernel.decision, kernel.dice, kernel.encounter, kernel.event,
              kernel.frame, kernel.plugin, kernel.system, kernel.version
yaml.plugin -> kernel.content, kernel.plugin, kernel.version
dnd.ability, dnd.condition, dnd.difficulty, dnd.grid, dnd.progression, dnd.rest, dnd.treasure, kernel.actor, kernel.dice,
kernel.frame, kernel.version -> (none)
```
<!-- end generated: baseline -->

## 4. Ports and adapters

A driver (the bot, the UI) calls use cases and nothing below them. The use cases depend on ports. A rule system
plugs in through the kernel's seam, `GameSystem`, and the story reaches it only through its own port, `Rules`, which
the run implements over the seam.

```mermaid
flowchart LR
    subgraph drivers["Driving adapters"]
        botd["adapters/bot<br/>driver · planned<br/>plays runs at random"]
        uid["adapters/ui-compose<br/>driver · planned<br/>the player's screens"]
        bbd["black-box adapter<br/>driver · planned<br/>speaks the black-box contract: commands in, observable screens out"]
        bbr["black-box runner<br/>test · planned<br/>replays each recorded case through the adapter"]
    end
    subgraph appl["application · built in part"]
        uc["Use cases · built<br/>ListAdventures, StartRun, AnswerDecision, ReplayRun"]
        ucs["Use cases · built<br/>SaveRun, LoadRun"]
        tbl["Table and Session<br/>interfaces, no type parameters · built<br/>all a driver sees of a run"]
        bound["BoundTable and BoundSession<br/>generic classes · built<br/>hold the adventure's id, the Game and the SaveFormat"]
        cs["ContentSource<br/>driven port · built"]
        ss["SeedSource<br/>driven port · built"]
        sf["SaveFormat<br/>driven port, typed · built"]
        st["SaveStore<br/>driven port · built"]
    end
    subgraph dom["domain"]
        game["Game<br/>domain/run · built<br/>one system with one adventure: the fold, the opening, settle with the policy, pending, step, start, and the log's fold, replay and resume"]
        rules["Rules<br/>story port · built<br/>what the story asks of the rule system"]
        sysrules["SystemRules<br/>domain/run · built<br/>Rules over a GameSystem, a state and the dice"]
        seam["GameSystem<br/>kernel seam · built<br/>the plugin port a rule system implements"]
    end
    subgraph driven["Driven adapters and rule systems"]
        yaml["content-yaml<br/>adapter · built in part<br/>scans plugin roots and reads manifests (built); selects, loads, builds the adventure (planned)"]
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
    bbd -.-> uc
    bbr -.-> bbd
    uc --> tbl
    uc --> cs
    uc --> ss
    ucs --> tbl
    ucs --> cs
    ucs --> st
    bound -->|"implements"| tbl
    bound --> game
    bound --> sf
    game --> seam
    sysrules -->|"implements"| rules
    sysrules --> seam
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
    class botd,uid,bbd,bbr,sysfiles,jsonf,sysjson,files,seeds,dndsys,d6io,root planned
```

| Port or seam | Kind | Implemented by | Status | Plan |
|---|---|---|---|---|
| `ListAdventures`, `StartRun`, `AnswerDecision`, `ReplayRun` | driving ports (use cases) | `application.content` (the first two), `application.play` (the others) | built | [22][p22] |
| `SaveRun`, `LoadRun` | driving ports (use cases) | `application.save` | built | [23][p23] |
| `ContentSource` (`adventures`, `open`) | driven port, `application.content` | `adapters/content-yaml` (planned, 26: the adventures it lists are the scan's `Catalog.adventures`, built in 24) | built | [22][p22], [24][p24], [26][p26] |
| `SeedSource` | driven port, `application.play` | `NumberedSeeds` in `adapters/bot` (planned); a random one is Later | built | [22][p22], [30][p30], [Later][s145] |
| `SaveFormat` (typed) | driven port, `application.play`, held by the `BoundTable` | `JsonSaveFormat` with a system's `SystemJson` (planned) | built | [23][p23], [28][p28] |
| `SaveStore` | driven port, `application.save` | `FileSaveStore` (planned) | built | [23][p23], [28][p28] |
| black-box contract (`blackbox/1`) | driving adapter beside the bot, calling only the use cases above | the black-box adapter; its runner replays `kotlin/testing/blackbox/cases`. `Session` gives every field of the core screen (engine-slices.md, section 29), `SaveRun` and `LoadRun` its `save`, `load` and `noSuchSave` (section 30) | planned, after slices 24 to 27 | [blackbox.md][bb], [31][p31] |
| `GameSystem` | plugin port (kernel seam) | `D6System` (built); `DndSystem` (D13) | built | [14.2][s142], [D&D 2][dseam] |
| `Rules` | the story's port to the rule system | `SystemRules` (internal to `run.turn`) | built | [18][p18] |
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
| `DndSystem` (`plugins/dnd`) | the D&D rules bind all eight of their own | built (D13, the encounter D14a) |
| `Adventure` (story) | generic in effect, predicate, check and encounter | built |
| `Game<S, C, N, F, E, P, V, R>` (`domain/run`) | holds the system, a `GameSystem` in all eight, and the adventure, an `Adventure<E, P, C, N>`, so the adventure's four classes are the system's; every pure function of a run is a member or takes one: the fold, `apply`, is a member, the opening an extension in `run.start`, settling (with the policy's answers), `pending`, `step` and `start` extensions in `run.turn`, and a log's `fold`, `replay` and `resume` extensions in `run.log` | built, [16][p16] to [21][p21] |
| `BoundTable`, `BoundSession` (`application.play`) | the one generic pair in the application; they implement `Table` and `Session`, which have no type parameter. `BoundSession` is internal: only its table and itself make one. The table holds its saves' format, a `SaveFormat` in the system's state, frame, resume, effect and event | built, [22][p22], [23][p23] |
| `SystemFiles`, `SystemJson` (adapters) | one typed seam in each file adapter, implemented once per system | planned, [25][p25], [28][p28] |
| the composition root (`app/headless`, later `app/desktop`) | one line per installed system, where the concrete classes are known and the compiler infers all eight | planned, [31][p31] |

No cast anywhere: a `Table` is made by generic code that still knows the types. **The UI sees only `Session`.** What
it shows of a system's state (a character sheet, the board) has to be a member of `Session` that the system fills
through a seam member added when its reader exists. That cost is open as
[#245](https://github.com/yonatankarp/re-roll/issues/245). A save passes through the application as text it does not
read, so saving is two ports: the typed `SaveFormat` and the `SaveStore` of named texts. Whether a save holds the
event log at all is [#242](https://github.com/yonatankarp/re-roll/issues/242).

## 5. Level 4: classes

The class diagrams are generated from the compiled classes by `kotlin/tools/architecture`, not drawn by hand: one page
per main package of every module, and the four views below. `./gradlew check` fails when a page or a region of this
file marked `generated` differs from what the code gives, so they are always of the commit they are in; regenerate
with `./gradlew :tools:architecture:generate` and commit. What they leave out or fold (the members the compiler
writes, private members, a nested value class folded into its owner's box) and which types each view names are set in
`tools/architecture/src/main/kotlin/.../ArchitectureSettings.kt`, never in the output.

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
| `application` | [`application.content`](classes/application/application.content.md), [`application.play`](classes/application/application.play.md), [`application.save`](classes/application/application.save.md) |
| `adapters/content-yaml` | [`yaml.plugin`](classes/adapters/content-yaml/yaml.plugin.md) |
| `domain/kernel` | [`kernel.actor`](classes/domain/kernel/kernel.actor.md), [`kernel.check`](classes/domain/kernel/kernel.check.md), [`kernel.content`](classes/domain/kernel/kernel.content.md), [`kernel.decision`](classes/domain/kernel/kernel.decision.md), [`kernel.dice`](classes/domain/kernel/kernel.dice.md), [`kernel.encounter`](classes/domain/kernel/kernel.encounter.md), [`kernel.event`](classes/domain/kernel/kernel.event.md), [`kernel.frame`](classes/domain/kernel/kernel.frame.md), [`kernel.library`](classes/domain/kernel/kernel.library.md), [`kernel.plugin`](classes/domain/kernel/kernel.plugin.md), [`kernel.selection`](classes/domain/kernel/kernel.selection.md), [`kernel.system`](classes/domain/kernel/kernel.system.md), [`kernel.version`](classes/domain/kernel/kernel.version.md) |
| `domain/run` | [`run.log`](classes/domain/run/run.log.md), [`run.start`](classes/domain/run/run.start.md), [`run.state`](classes/domain/run/run.state.md), [`run.turn`](classes/domain/run/run.turn.md) |
| `domain/story` | [`story.adventure`](classes/domain/story/story.adventure.md), [`story.finding`](classes/domain/story/story.finding.md), [`story.frame`](classes/domain/story/story.frame.md), [`story.party`](classes/domain/story/story.party.md), [`story.scene`](classes/domain/story/story.scene.md), [`story.state`](classes/domain/story/story.state.md) |
| `plugins/dnd` | [`dnd.ability`](classes/plugins/dnd/dnd.ability.md), [`dnd.action`](classes/plugins/dnd/dnd.action.md), [`dnd.character`](classes/plugins/dnd/dnd.character.md), [`dnd.check`](classes/plugins/dnd/dnd.check.md), [`dnd.condition`](classes/plugins/dnd/dnd.condition.md), [`dnd.creature`](classes/plugins/dnd/dnd.creature.md), [`dnd.damage`](classes/plugins/dnd/dnd.damage.md), [`dnd.dice`](classes/plugins/dnd/dnd.dice.md), [`dnd.difficulty`](classes/plugins/dnd/dnd.difficulty.md), [`dnd.encounter`](classes/plugins/dnd/dnd.encounter.md), [`dnd.equipment`](classes/plugins/dnd/dnd.equipment.md), [`dnd.feature`](classes/plugins/dnd/dnd.feature.md), [`dnd.fog`](classes/plugins/dnd/dnd.fog.md), [`dnd.formula`](classes/plugins/dnd/dnd.formula.md), [`dnd.grid`](classes/plugins/dnd/dnd.grid.md), [`dnd.grid.area`](classes/plugins/dnd/dnd.grid.area.md), [`dnd.grid.battlemap`](classes/plugins/dnd/dnd.grid.battlemap.md), [`dnd.grid.ground`](classes/plugins/dnd/dnd.grid.ground.md), [`dnd.health`](classes/plugins/dnd/dnd.health.md), [`dnd.monster`](classes/plugins/dnd/dnd.monster.md), [`dnd.progression`](classes/plugins/dnd/dnd.progression.md), [`dnd.rest`](classes/plugins/dnd/dnd.rest.md), [`dnd.shop`](classes/plugins/dnd/dnd.shop.md), [`dnd.sight`](classes/plugins/dnd/dnd.sight.md), [`dnd.spellcasting`](classes/plugins/dnd/dnd.spellcasting.md), [`dnd.state`](classes/plugins/dnd/dnd.state.md), [`dnd.system`](classes/plugins/dnd/dnd.system.md), [`dnd.treasure`](classes/plugins/dnd/dnd.treasure.md) |
| `testing/system-d6` | [`testing.d6`](classes/testing/system-d6/testing.d6.md) |
<!-- end generated: index -->

### 5.1 The rule-system seam

`GameSystem`, the bounds of its eight type parameters, and what its functions take and give.

<!-- generated: seam -->
```mermaid
classDiagram
    class `Check` {
        <<interface>>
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
        +invoke(id: String, actor: ActorId, prompt: String, options: List#lt;Option#gt;, resume: R)$ Decision#lt;F, R#gt;
        +options: List#lt;Option#gt;
        +prompt: String
        +resume: R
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
        +decidePolicy(decision: Decision#lt;OwnFrame, OwnResume#gt;, state: State, dice: Dice)* Option.Id
        +definition: SystemDefinition
        +holds(predicate: Predicate, state: State)* Boolean
        +nextDecision(state: State) Decision#lt;OwnFrame, OwnResume#gt;?
        +resolveCheck(asked: AnyCheck, state: State, dice: Dice) CheckResult#lt;OwnEvent, OwnFrame, OwnResume#gt;
        +runFrame(frame: OwnFrame, state: State, dice: Dice)* SystemResult#lt;OwnEvent, OwnFrame, OwnResume#gt;
        +startEncounter(encounter: AnyEncounter, options: Encounter.Options, state: State, dice: Dice)* SystemResult#lt;OwnEvent, OwnFrame, OwnResume#gt;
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
    class `Rules`~in E : SystemEffect, in P : SystemPredicate, in C : Check, in N : Encounter, out X : Any~ {
        <<interface>>
        +apply(effect: E)* X
        +holds(predicate: P)* Boolean
        +resolve(check: C, dice: Dice)* Rules.Resolved#lt;X#gt;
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
        +decision: Decision#lt;StoryFrame.ResolveChoice, Resume#lt;StoryFrame.ResolveChoice#gt;#gt;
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
        +of(outcomes: Outcomes, startScene: Scene.Id, resources: Map#lt;ResourceId, Int#gt;, scenes: List#lt;Scene#lt;E, P, C#gt;#gt;, npcs: List#lt;Npc#gt;, factions: List#lt;Faction#lt;E#gt;#gt;, secrets: List#lt;Secret#gt;, variants: List#lt;Variant#lt;E#gt;#gt;, beats: List#lt;Beat#lt;P#gt;#gt;, encounters: List#lt;EncounterOutcomes#lt;E, N#gt;#gt;, party: Party)$ AdventureResult#lt;E, P, C, N#gt;
        ~outcomes: Outcomes
        +party: Party
        +references: List#lt;ContentId#gt;
        +scene(id: Scene.Id) Scene#lt;E, P, C#gt;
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
        +id: Faction.Id
    }
    class `Npc` {
        value Id(slug: Slug)
        +attitude: Int
        +id: Npc.Id
        +knows: List#lt;Secret.Id#gt;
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
    `Adventure` ..> `Scene` : startScene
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

`domain/run`'s game state, built: `Game`, which holds the system and the adventure and folds what happens; `GameState`;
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
        +decision: Decision#lt;StoryFrame.ResolveChoice, Resume#lt;StoryFrame.ResolveChoice#gt;#gt;
    }
    class `Pending.OfSystem`~out F : SystemFrame, out R : Resume#lt;F#gt;~ {
        <<data>>
        +decision: Decision#lt;F, R#gt;
    }
    class `Replayed`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        <<data>>
        +invoke(state: GameState#lt;S, F, R, E#gt;, log: List#lt;LogEntry#lt;S, F, R, E, V#gt;#gt;)$ Replayed#lt;S, F, R, E, V#gt;
        +log: List#lt;LogEntry#lt;S, F, R, E, V#gt;#gt;
        +state: GameState#lt;S, F, R, E#gt;
    }
    class `Resumption`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<sealed interface>>
    }
    class `Resumption.Finding` {
        <<sealed interface>>
    }
    class `Resumption.Finding.AnotherSystem` {
        <<data>>
        +playing: PluginId
        +saved: PluginId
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
    class `Step.Taken`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect, out V : SystemEvent~ {
        +turn: Turn#lt;S, F, R, E, V#gt;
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
    `Resumption.Finding` <|.. `Resumption.Finding.AnotherSystem`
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
    `Step` <|.. `Step.Refused` : Step#lt;Nothing, Nothing, Nothing, Nothing, Nothing#gt;
    `Step` <|.. `Step.Taken` : Step#lt;S, F, R, E, V#gt;
    `GameState` --> `Stacked` : stack
    `Happened.OfRun` --> `RunEvent` : event
    `LogEntry` --> `Happened` : events
    `LogEntry` --> `Input` : input
    `Replayed` --> `GameState` : state
    `Replayed` --> `LogEntry` : log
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
`BoundSession`, is internal to `application.play` and drawn on that package's page); the two driven ports,
`ContentSource` with what opening an adventure gives (`Opened`) and `SeedSource`; and the four use cases,
`ListAdventures`, `StartRun` with what starting gives (`Started`), `AnswerDecision` and `ReplayRun`. Its saves, built
(slice [23][p23]): a session written as `SavedText` through the table's typed `SaveFormat`, and a table loading one
(`Loaded`, with its findings); the `SaveStore` of texts under a `SaveName`; and the two use cases, `SaveRun` and
`LoadRun` with what loading gives (`Restored`).

<!-- generated: playing -->
```mermaid
classDiagram
    class `AnswerDecision` {
        <<object>>
        +invoke(session: Session, option: Option.Id) Answered
    }
    class `Answered` {
        <<sealed interface>>
    }
    class `Answered.Next` {
        +session: Session
    }
    class `Answered.Refused` {
        +reason: Step.Refused
    }
    class `BoundTable`~S : SystemState, C : Check, N : Encounter, F : SystemFrame, E : SystemEffect, P : SystemPredicate, V : SystemEvent, R : Resume#lt;F#gt;~ {
        ~adventure: PluginId
        ~game: Game#lt;S, C, N, F, E, P, V, R#gt;
        +load(text: SavedText) Loaded
        ~saves: SaveFormat#lt;S, F, R, E, V#gt;
        +start(seed: Seed, settings: Map#lt;SystemSetting.Id, Option.Id#gt;) Session
    }
    class `ContentSource` {
        <<interface>>
        +adventures()* List#lt;PluginId#gt;
        +open(adventure: PluginId)* Opened
    }
    class `ListAdventures` {
        +invoke() List#lt;PluginId#gt;
    }
    class `LoadRun` {
        +invoke(name: SaveName) Restored
    }
    class `Loaded` {
        <<sealed interface>>
    }
    class `Loaded.Finding` {
        <<sealed interface>>
    }
    class `Loaded.Finding.AnotherAdventure` {
        <<data>>
        +playing: PluginId
        +saved: PluginId
    }
    class `Loaded.Finding.Unreadable` {
        <<data object>>
    }
    class `Loaded.Finding.Unresumable` {
        <<data>>
        +finding: Resumption.Finding
    }
    class `Loaded.Playing` {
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
    class `ReplayRun` {
        <<object>>
        +invoke(session: Session) Session
    }
    class `Restored` {
        <<sealed interface>>
    }
    class `Restored.NoSuchSave` {
        <<data object>>
    }
    class `Restored.Playing` {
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
        +read(text: SavedText)* Save#lt;S, F, R, E, V#gt;?
        +write(save: Save#lt;S, F, R, E, V#gt;)* SavedText
    }
    class `SaveName` {
        <<data>>
        +adventure: PluginId
        +name: String
    }
    class `SaveRun` {
        +invoke(session: Session, name: String) Unit
    }
    class `SaveStore` {
        <<interface>>
        +read(name: SaveName)* SavedText?
        +write(name: SaveName, text: SavedText)* Unit
    }
    class `SavedText` {
        <<value>>
    }
    class `SeedSource` {
        <<interface>>
        +next()* Seed
    }
    class `Session` {
        <<interface>>
        +adventure: PluginId
        +answer(option: Option.Id)* Answered
        +ended: EndReason?
        +inputs: List#lt;Input#gt;
        +pending: Decision#lt;*, *#gt;?
        +replayed()* Session
        +saved()* SavedText
        +scene: String?
        +seed: Seed
        +told: List#lt;String#gt;
    }
    class `StartRun` {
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
    class `Table` {
        <<interface>>
        +load(text: SavedText)* Loaded
        +start(seed: Seed, settings: Map#lt;SystemSetting.Id, Option.Id#gt;)* Session
    }
    `Answered` <|.. `Answered.Next`
    `Answered` <|.. `Answered.Refused`
    `Loaded.Finding` <|.. `Loaded.Finding.AnotherAdventure`
    `Loaded.Finding` <|.. `Loaded.Finding.Unreadable`
    `Loaded.Finding` <|.. `Loaded.Finding.Unresumable`
    `Loaded` <|.. `Loaded.Playing`
    `Loaded` <|.. `Loaded.Refused`
    `Opened` <|.. `Opened.Ready`
    `Opened` <|.. `Opened.Refused`
    `Restored` <|.. `Restored.NoSuchSave`
    `Restored` <|.. `Restored.Playing`
    `Restored` <|.. `Restored.Refused`
    `Restored` <|.. `Restored.Unplayable`
    `Started` <|.. `Started.Playing`
    `Started` <|.. `Started.Refused`
    `Table` <|.. `BoundTable`
    `Answered.Next` --> `Session` : session
    `BoundTable` --> `SaveFormat` : saves
    `ListAdventures` --> `ContentSource` : content
    `LoadRun` --> `ContentSource` : content
    `LoadRun` --> `SaveStore` : saves
    `Loaded.Playing` --> `Session` : session
    `Loaded.Refused` --> `Loaded.Finding` : findings
    `Opened.Ready` --> `Table` : table
    `Restored.Playing` --> `Session` : session
    `Restored.Refused` --> `Loaded.Finding` : findings
    `SaveRun` --> `SaveStore` : saves
    `StartRun` --> `ContentSource` : content
    `StartRun` --> `SeedSource` : seeds
    `Started.Playing` --> `Session` : session
```
<!-- end generated: playing -->

## 6. One turn

From the player's answer to the next decision, as the plan's slices 16 to 23 describe it and as far as the built
story, seam and run fix it. In `domain/run` the fold (16), the opening (17), settling (18), answering and the start
(19), the policy's answers and the party's defeat (20), and the log, replay and resume (21) are built; in
`application` the session, answering and replaying (22), and saving and loading (23) are built. Notes
marked **open**
are where the plan does not say; they are left for the slice named, not decided here.

```mermaid
sequenceDiagram
    actor Player
    participant Driver as Driver: UI or bot (planned)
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
                    Settle->>Sys: decidePolicy(decision, state, dice)
                    Sys-->>Settle: an option#59; one the decision does not offer stops the run ("Policy chose unknown option")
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
        Note over Sess: Game.save(adventure, seed, log) is Save(Save.Header(system, adventure, seed), log) (21, 23), written as SavedText by the BoundTable's SaveFormat
        Sess-->>UC: the text, which UC keeps with SaveStore.write(SaveName(the session's adventure, name), text). Autosave is Later
    end
    opt the player loads: LoadRun(SaveName(adventure, name)) (built, 23)
        Driver->>UC: LoadRun
        alt SaveStore.read(name) holds nothing
            UC-->>Driver: NoSuchSave, and no adventure is opened
        end
        Note over UC: ContentSource.open(the name's adventure): refused, Unplayable(issues)#59; ready, its Table.load(text)
        UC->>Sess: Table.load(text), at the BoundTable
        Note over Sess: the SaveFormat reads the text: none, Refused(Unreadable)#59; a save of another adventure is refused as AnotherAdventure(saved, playing) and never folded
        Sess->>Game: resume(save) (built, 21)
        Note over Game: findings, every one: AnotherSystem(saved, playing), NoRunStart (the log does not begin with a start whose first event is RunStarted), StartedTwice (a second RunStarted, or a later start)
        Game->>Fold: fold(log): every event of every entry folded in order from RunStarted, so nothing rolls again and the rules are asked only to fold their own events
        Game->>Game: the log being sound, the run must be settled, read as pending reads it with nothing run: ended, or a decision for the player waiting#59; otherwise, or with nothing stacked and no scene, the save is refused as Unsettled
        Game-->>Sess: Resumption.Resumed(state) or Refused(findings)
        Sess-->>UC: Loaded.Playing(a session of the save's seed and log at that state, waiting on pending(state), having told nothing) or Refused(each finding as Unresumable)
        UC-->>Driver: Restored: Playing(session), NoSuchSave, Unplayable(issues) or Refused(findings)
    end
    opt the bot checks that a run replays: ReplayRun (built, 22), session.replayed()
        UC->>Game: replay(seed, inputs) (built, 21): start, then step for each answer, each logged
        Note over Game: inputs that cannot be played throw: no start first, a second start, an answer refused (in the words a player is told)
        Game-->>UC: Replayed(state, log), made a session with pending(state) and what the last entry told, compared whole with the session (30)
    end
```

What the steps rest on:

- **Built:** `Decision.answered` and `accepts`; `GameSystem.runFrame`, `resolveCheck`, `applyEffect`,
  `startEncounter`, `holds`, `nextDecision`, `decidePolicy`, `applyEvent`; `SystemResult` and `CheckResult`, each a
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
  ([23][p23]).
- **Planned:** the JSON format and the file store ([28][p28]).
- **Later, and not in this picture:** asking in the middle of a step (S11), and the system's `sceneEntered` hook,
  whose events come after the story's own on entering a scene, the reverse of `made` coming first (S10; [14.4][s144],
  [Later][s145]).

## 7. Ownership and parallel work

Three tracks work on the rewrite at once, each on its own branch and often on its own machine. Two Macs share the
work: this one, which runs the engine track and reviews, validates and merges the D&D track, and the other Mac, the
only writer of D&D slices D13 to D28.

| Track | Owns | Branch | Tracker |
|---|---|---|---|
| Engine, on this Mac | `domain/*`, `application`, `adapters/*`, `testing/*`, `app/*`; `adapters/ui-*` and `app/desktop` pass to the UI track when it starts | `claude/kotlin-rewrite` | [#236](https://github.com/yonatankarp/re-roll/issues/236) |
| D&D | `plugins/dnd`. The other Mac alone writes slices D13 to D28 on `claude/kotlin-dnd-rules` and stops before D29 and D30, which need the engine's run loop; this Mac reviews and validates each of its slices, merges them into `claude/kotlin-dnd` and reconciles conflicts | `claude/kotlin-dnd-rules` (written), `claude/kotlin-dnd` (merged) | [#237](https://github.com/yonatankarp/re-roll/issues/237), which marks D13 to D28 claimed by the other Mac (section 7.2); [#238](https://github.com/yonatankarp/re-roll/issues/238) |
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
| This document | the track whose slice changes a module, package, port or edge | in the same commit as that change: the hand-drawn parts by hand, the `generated` regions and `docs/classes` by `./gradlew :tools:architecture:generate`; `./gradlew check` fails when those differ from the code |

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
- How the planned packages of the adapters depend on each other.
- Settled by slice 22: an option becomes `Input.Answer(the pending decision's id, option)`, and `BoundSession` holds
  the log, the state, the decision the turn stopped on and what the last input told. Settled by slice 20: a decision
  for an actor who is not the player, from `nextDecision` or waiting on top, is answered by `decidePolicy` in a piece
  of work of its own. Settled by slice 18: a player's decision from
  `nextDecision` stops the run without waiting on the stack, and each piece is folded before the next. Settled by
  slice 19: an answer records `FramePopped` when its decision waited on top and then `FramePushed` of the decision's
  frame, and no event of its own; the input is the log's (21). Settled by slice 21: a save holds the log, inputs and
  events, as #242 recommends; resuming folds it and checks the run settled, and never rolls.
