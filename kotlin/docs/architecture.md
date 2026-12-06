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
| The game | partly built: the kernel, the story, a run's state and its opening, and a test rule system; nothing a player can run | [section 14][s14] |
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
| Game core | `domain/kernel`, `domain/story`, `testing/system-d6` built; `domain/run` built in part (a run's state, the fold and the opening); `plugins/dnd` built on `claude/kotlin-dnd` (D1 to D12), not on `main`; the rest planned | section 3 |
| Content folders | the folders exist; reading them is planned | [24][p24] to [27][p27]; where tests read the d6 packs from: [#244](https://github.com/yonatankarp/re-roll/issues/244) |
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
        run["domain/run<br/>module · built in part<br/>a run of the game: its state and its opening built; the turn and the log planned"]
    end
    subgraph layer_application["Application"]
        app["application<br/>module · planned<br/>use cases and the ports they need"]
    end
    subgraph layer_adapters["Adapters"]
        yaml["adapters/content-yaml<br/>module · planned<br/>reads manifests, entries and adventures"]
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
    class app,yaml,json,bot,ui,dndyaml,d6files,headless,desktop planned
```

The five solid arrows are the built module edges (section 3.7). The dashed `tests only` arrows are test dependencies
in `domain/story`'s and `domain/run`'s build files, not edges of main code, and are outside the derived graph.

| Module | Status | Plan |
|---|---|---|
| `domain/kernel`, `domain/story`, `testing/system-d6` | built at `e226e90` | slices 1 to 15, [sections 15 to 21](engine-slices.md#15-slice-9-in-detail) |
| `plugins/dnd` | built on `claude/kotlin-dnd-rules`, D1 to D17a; not on `main`; `DndSystem` implements `GameSystem` (D13) | [D&D slices][dslices]; [phase 3][dphase3] |
| `domain/run` | built in part at `d04d708`: `run.state` (slice 16) and `run.start` (slice 17); the turn and the log, slices 18 to 21, planned; `api` on `domain/story` | [16][p16], [17][p17]; [18][p18] to [21][p21] |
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

The built modules only, generated from the same import data as the baseline (section 3.7): each layer's boundary
holds its modules, each module's boundary its packages and the edges between them, and one arrow joins each pair of
modules that depend on each other. `kotlin/tools/architecture` names the layers and modules in its settings
(section 5).

<!-- generated: components -->
```mermaid
flowchart BT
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
            package_run_start["start"]
            package_run_state["state"]
            package_run_start --> package_run_state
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
            package_dnd_formula["formula"]
            package_dnd_grid["grid"]
            package_dnd_health["health"]
            package_dnd_monster["monster"]
            package_dnd_progression["progression"]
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
            package_dnd_character --> package_dnd_progression
            package_dnd_character --> package_dnd_spellcasting
            package_dnd_check --> package_dnd_ability
            package_dnd_creature --> package_dnd_ability
            package_dnd_creature --> package_dnd_action
            package_dnd_creature --> package_dnd_formula
            package_dnd_damage --> package_dnd_formula
            package_dnd_encounter --> package_dnd_grid
            package_dnd_encounter --> package_dnd_treasure
            package_dnd_equipment --> package_dnd_ability
            package_dnd_equipment --> package_dnd_damage
            package_dnd_equipment --> package_dnd_dice
            package_dnd_equipment --> package_dnd_formula
            package_dnd_feature --> package_dnd_dice
            package_dnd_formula --> package_dnd_ability
            package_dnd_formula --> package_dnd_dice
            package_dnd_health --> package_dnd_dice
            package_dnd_monster --> package_dnd_ability
            package_dnd_monster --> package_dnd_action
            package_dnd_monster --> package_dnd_creature
            package_dnd_monster --> package_dnd_damage
            package_dnd_monster --> package_dnd_dice
            package_dnd_spellcasting --> package_dnd_damage
            package_dnd_spellcasting --> package_dnd_dice
            package_dnd_spellcasting --> package_dnd_formula
            package_dnd_spellcasting --> package_dnd_progression
            package_dnd_state --> package_dnd_character
            package_dnd_state --> package_dnd_check
            package_dnd_state --> package_dnd_condition
            package_dnd_state --> package_dnd_dice
            package_dnd_state --> package_dnd_difficulty
            package_dnd_state --> package_dnd_encounter
            package_dnd_state --> package_dnd_grid
            package_dnd_state --> package_dnd_health
            package_dnd_state --> package_dnd_monster
            package_dnd_state --> package_dnd_treasure
            package_dnd_system --> package_dnd_ability
            package_dnd_system --> package_dnd_action
            package_dnd_system --> package_dnd_character
            package_dnd_system --> package_dnd_check
            package_dnd_system --> package_dnd_condition
            package_dnd_system --> package_dnd_damage
            package_dnd_system --> package_dnd_dice
            package_dnd_system --> package_dnd_difficulty
            package_dnd_system --> package_dnd_encounter
            package_dnd_system --> package_dnd_equipment
            package_dnd_system --> package_dnd_feature
            package_dnd_system --> package_dnd_formula
            package_dnd_system --> package_dnd_grid
            package_dnd_system --> package_dnd_health
            package_dnd_system --> package_dnd_monster
            package_dnd_system --> package_dnd_state
        end
    end
    subgraph layer_testing["Testing"]
        subgraph module_testing_system_d6["The d6 rule system for tests — testing/system-d6"]
            package_testing_d6["d6"]
        end
    end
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

The package diagrams of sections 3.2 to 3.6 are drawn by hand from that baseline, at the sha in their headings.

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

### 3.5 `plugins/dnd`: packages (built on `claude/kotlin-dnd-rules`, D17a)

```mermaid
flowchart BT
    dnd_ability["dnd.ability<br/>package · built<br/>abilities, scores, skills"]
    dnd_dice["dnd.dice<br/>package · built<br/>dice expressions, the d20 roll and its faces, advantage"]
    dnd_formula["dnd.formula<br/>package · built<br/>formulas and amounts"]
    dnd_damage["dnd.damage<br/>package · built<br/>damage, its types, what a creature does with it"]
    dnd_progression["dnd.progression<br/>package · built<br/>level and XP"]
    dnd_spellcasting["dnd.spellcasting<br/>package · built<br/>spells, slots, cantrip tiers"]
    dnd_action["dnd.action<br/>package · built<br/>attacks and known actions"]
    dnd_equipment["dnd.equipment<br/>package · built<br/>weapons, armour, shields, Armor Class"]
    dnd_feature["dnd.feature<br/>package · built<br/>features, feats, passives"]
    dnd_character["dnd.character<br/>package · built<br/>classes, subclasses, species, backgrounds, a build"]
    dnd_creature["dnd.creature<br/>package · built<br/>a creature's statistics"]
    dnd_monster["dnd.monster<br/>package · built<br/>monsters and multiattack"]
    dnd_grid["dnd.grid<br/>package · built<br/>squares, the battlemap, cover, areas"]
    dnd_condition["dnd.condition<br/>package · built<br/>conditions"]
    dnd_health["dnd.health<br/>package · built<br/>wounds and death saves"]
    dnd_treasure["dnd.treasure<br/>package · built<br/>coins"]
    dnd_difficulty["dnd.difficulty<br/>package · built<br/>the difficulty setting"]
    dnd_check["dnd.check<br/>package · built<br/>a scene's check and its DC"]
    dnd_encounter["dnd.encounter<br/>package · built<br/>an adventure's fight: its monsters, map and loot"]
    dnd_state["dnd.state<br/>package · built<br/>DndState, actors, DndEvent, active effects, attack outcomes"]
    dnd_system["dnd.system<br/>package · built<br/>DndSystem, its Rulebook, frames, effects, predicates, attacks and hits"]

    dnd_action --> dnd_damage
    dnd_action --> dnd_spellcasting
    dnd_character --> dnd_ability
    dnd_character --> dnd_action
    dnd_character --> dnd_dice
    dnd_character --> dnd_equipment
    dnd_character --> dnd_feature
    dnd_character --> dnd_progression
    dnd_character --> dnd_spellcasting
    dnd_check --> dnd_ability
    dnd_encounter --> dnd_grid
    dnd_encounter --> dnd_treasure
    dnd_creature --> dnd_ability
    dnd_creature --> dnd_action
    dnd_creature --> dnd_formula
    dnd_damage --> dnd_formula
    dnd_equipment --> dnd_ability
    dnd_equipment --> dnd_damage
    dnd_equipment --> dnd_dice
    dnd_equipment --> dnd_formula
    dnd_feature --> dnd_dice
    dnd_formula --> dnd_ability
    dnd_formula --> dnd_dice
    dnd_health --> dnd_dice
    dnd_monster --> dnd_ability
    dnd_monster --> dnd_action
    dnd_monster --> dnd_creature
    dnd_monster --> dnd_damage
    dnd_monster --> dnd_dice
    dnd_spellcasting --> dnd_damage
    dnd_spellcasting --> dnd_dice
    dnd_spellcasting --> dnd_formula
    dnd_spellcasting --> dnd_progression
    dnd_state --> dnd_character
    dnd_state --> dnd_check
    dnd_state --> dnd_condition
    dnd_state --> dnd_dice
    dnd_state --> dnd_difficulty
    dnd_state --> dnd_encounter
    dnd_state --> dnd_grid
    dnd_state --> dnd_health
    dnd_state --> dnd_monster
    dnd_state --> dnd_treasure
    dnd_system --> dnd_ability
    dnd_system --> dnd_action
    dnd_system --> dnd_character
    dnd_system --> dnd_check
    dnd_system --> dnd_condition
    dnd_system --> dnd_damage
    dnd_system --> dnd_dice
    dnd_system --> dnd_difficulty
    dnd_system --> dnd_encounter
    dnd_system --> dnd_equipment
    dnd_system --> dnd_feature
    dnd_system --> dnd_formula
    dnd_system --> dnd_grid
    dnd_system --> dnd_health
    dnd_system --> dnd_monster
    dnd_system --> dnd_state
```

What each D&D package imports from the kernel (built, D17a); packages not listed import nothing from it:

| Package | Kernel packages it imports |
|---|---|
| `dnd.action`, `dnd.character`, `dnd.creature`, `dnd.feature`, `dnd.monster`, `dnd.spellcasting` | `kernel.content` |
| `dnd.dice` | `kernel.dice` |
| `dnd.formula` | `kernel.content`, `kernel.dice` |
| `dnd.grid` | `kernel.actor` |
| `dnd.check` | `kernel.check` |
| `dnd.encounter` | `kernel.content`, `kernel.encounter` |
| `dnd.state` | `kernel.actor`, `kernel.content`, `kernel.encounter`, `kernel.event`, `kernel.system` |
| `dnd.system` | `kernel.actor`, `kernel.check`, `kernel.content`, `kernel.decision`, `kernel.dice`, `kernel.encounter`, `kernel.event`, `kernel.frame`, `kernel.plugin`, `kernel.system`, `kernel.version` |

`DndSystem` in `dnd.system` implements `GameSystem`, binding all eight of its own: `DndState`, `DndCheck`,
`DndEncounter`, `DndFrame`, `DndEffect`, `DndPredicate`, `DndEvent` and `DndResume`. It is built for one run from that
run's `Rulebook` (the S4 shape of the [D&D plan][dslices]). The plan's package list (`ability`, `dice`, `damage`,
`grid`, `content`, `character`, `creature`, `state`, `combat`, `system`) is a target: `content` and `combat` do not
exist yet (a fight in progress is `Combat` in `dnd.state`, part of the state aggregate), and thirteen packages that
it does not list do.

### 3.6 `domain/run`: packages (built, `d04d708`), and the planned packages

```mermaid
flowchart BT
    run_state["run.state<br/>package · built<br/>the game, its state, its events, the fold: Game, GameState, Stacked, RunEvent, Happened"]
    run_start["run.start<br/>package · built<br/>the opening of a run: Seed, Game.opening"]

    run_start --> run_state
```

What each run package imports from the story and the kernel (built, `d04d708`):

| Package | Story packages | Kernel packages |
|---|---|---|
| `run.start` | `story.frame` | `kernel.actor`, `kernel.check`, `kernel.decision`, `kernel.dice`, `kernel.encounter`, `kernel.event`, `kernel.frame`, `kernel.system` |
| `run.state` | `story.adventure`, `story.frame`, `story.state` | `kernel.check`, `kernel.decision`, `kernel.dice`, `kernel.encounter`, `kernel.event`, `kernel.frame`, `kernel.system` |

The plan names the packages below. It does not say how they depend on each other, so no edge is drawn: the slice
that builds a package records its edges here.

| Module | Package | Holds | Plan |
|---|---|---|---|
| `domain/run` | `run.turn` | settling, `SystemRules`, `Input`, `step`, `pending`, the system's own turns | [18][p18], [19][p19], [20][p20] |
| `domain/run` | `run.log` | `LogEntry`, fold and replay, `Save`, resume | [21][p21] |
| `application` | `play` | `Table`, `Session`, `BoundTable`, `BoundSession`, `SeedSource`, the play use cases | [22][p22] |
| `application` | `content` | `ContentSource` | [22][p22] |
| `application` | `save` | `SavedText`, `SaveName`, `SaveFormat`, `SaveStore`, the save use cases | [23][p23] |
| `adapters/content-yaml` | `yaml.plugin`, `yaml.content`, `yaml.adventure` | scanning and manifests; entries and `SystemFiles`; adventures and `ContentSource.open` | [24][p24], [25][p25], [26][p26] |
| `adapters/save-json` | `json.save` | `SystemJson`, `JsonSaveFormat`, `FileSaveStore` | [28][p28] |
| `adapters/bot` | `bot` | the random bot, `NumberedSeeds` | [30][p30] |

### 3.7 The derived edges, as a baseline

Generated from the main sources of every module in `kotlin/settings.gradle.kts` (section 3.1); the diagrams above
repeat it. Each package's line names the packages it refers to; the last line names those that refer to no other.

<!-- generated: baseline -->
```text
modules: domain/kernel, domain/run, domain/story, plugins/dnd, testing/system-d6
module: domain/run -> domain/kernel
module: domain/run -> domain/story
module: domain/story -> domain/kernel
module: plugins/dnd -> domain/kernel
module: testing/system-d6 -> domain/kernel
dnd.action -> dnd.damage, dnd.spellcasting, kernel.content
dnd.character -> dnd.ability, dnd.action, dnd.dice, dnd.equipment, dnd.feature, dnd.progression, dnd.spellcasting,
                 kernel.content
dnd.check -> dnd.ability, kernel.check
dnd.creature -> dnd.ability, dnd.action, dnd.formula, kernel.content
dnd.damage -> dnd.formula
dnd.dice -> kernel.dice
dnd.encounter -> dnd.grid, dnd.treasure, kernel.content, kernel.encounter
dnd.equipment -> dnd.ability, dnd.damage, dnd.dice, dnd.formula
dnd.feature -> dnd.dice, kernel.content
dnd.formula -> dnd.ability, dnd.dice, kernel.content, kernel.dice
dnd.grid -> kernel.actor
dnd.health -> dnd.dice
dnd.monster -> dnd.ability, dnd.action, dnd.creature, dnd.damage, dnd.dice, kernel.content
dnd.spellcasting -> dnd.damage, dnd.dice, dnd.formula, dnd.progression, kernel.content
dnd.state -> dnd.character, dnd.check, dnd.condition, dnd.dice, dnd.difficulty, dnd.encounter, dnd.grid, dnd.health,
             dnd.monster, dnd.treasure, kernel.actor, kernel.content, kernel.encounter, kernel.event, kernel.system
dnd.system -> dnd.ability, dnd.action, dnd.character, dnd.check, dnd.condition, dnd.damage, dnd.dice, dnd.difficulty,
              dnd.encounter, dnd.equipment, dnd.feature, dnd.formula, dnd.grid, dnd.health, dnd.monster, dnd.state,
              kernel.actor, kernel.check, kernel.content, kernel.decision, kernel.dice, kernel.encounter, kernel.event,
              kernel.frame, kernel.plugin, kernel.system, kernel.version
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
run.start -> kernel.actor, kernel.check, kernel.decision, kernel.dice, kernel.encounter, kernel.event, kernel.frame,
             kernel.system, run.state, story.frame
run.state -> kernel.check, kernel.decision, kernel.dice, kernel.encounter, kernel.event, kernel.frame, kernel.system,
             story.adventure, story.frame, story.state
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
dnd.ability, dnd.condition, dnd.difficulty, dnd.progression, dnd.treasure, kernel.actor, kernel.dice, kernel.frame,
kernel.version -> (none)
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
        game["Game<br/>domain/run · built in part<br/>one system with one adventure: the fold and the opening built; step and settle planned"]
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
    game --> seam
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
    class botd,uid,uc,tbl,bound,cs,ss,sf,st,sysrules,yaml,sysfiles,jsonf,sysjson,files,seeds,dndsys,d6io,root planned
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
| `DndSystem` (`plugins/dnd`) | the D&D rules bind all eight of their own | built (D13, the encounter D14a) |
| `Adventure` (story) | generic in effect, predicate, check and encounter | built |
| `Game<S, C, N, F, E, P, V, R>` (`domain/run`) | holds the system, a `GameSystem` in all eight, and the adventure, an `Adventure<E, P, C, N>`, so the adventure's four classes are the system's; every pure function of a run is a member or takes one: the fold, `apply`, is a member, the opening an extension in `run.start` | built, [16][p16], [17][p17] |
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
| `domain/kernel` | [`kernel.actor`](classes/domain/kernel/kernel.actor.md), [`kernel.check`](classes/domain/kernel/kernel.check.md), [`kernel.content`](classes/domain/kernel/kernel.content.md), [`kernel.decision`](classes/domain/kernel/kernel.decision.md), [`kernel.dice`](classes/domain/kernel/kernel.dice.md), [`kernel.encounter`](classes/domain/kernel/kernel.encounter.md), [`kernel.event`](classes/domain/kernel/kernel.event.md), [`kernel.frame`](classes/domain/kernel/kernel.frame.md), [`kernel.library`](classes/domain/kernel/kernel.library.md), [`kernel.plugin`](classes/domain/kernel/kernel.plugin.md), [`kernel.selection`](classes/domain/kernel/kernel.selection.md), [`kernel.system`](classes/domain/kernel/kernel.system.md), [`kernel.version`](classes/domain/kernel/kernel.version.md) |
| `domain/run` | [`run.start`](classes/domain/run/run.start.md), [`run.state`](classes/domain/run/run.state.md) |
| `domain/story` | [`story.adventure`](classes/domain/story/story.adventure.md), [`story.finding`](classes/domain/story/story.finding.md), [`story.frame`](classes/domain/story/story.frame.md), [`story.party`](classes/domain/story/story.party.md), [`story.scene`](classes/domain/story/story.scene.md), [`story.state`](classes/domain/story/story.state.md) |
| `plugins/dnd` | [`dnd.ability`](classes/plugins/dnd/dnd.ability.md), [`dnd.action`](classes/plugins/dnd/dnd.action.md), [`dnd.character`](classes/plugins/dnd/dnd.character.md), [`dnd.check`](classes/plugins/dnd/dnd.check.md), [`dnd.condition`](classes/plugins/dnd/dnd.condition.md), [`dnd.creature`](classes/plugins/dnd/dnd.creature.md), [`dnd.damage`](classes/plugins/dnd/dnd.damage.md), [`dnd.dice`](classes/plugins/dnd/dnd.dice.md), [`dnd.difficulty`](classes/plugins/dnd/dnd.difficulty.md), [`dnd.encounter`](classes/plugins/dnd/dnd.encounter.md), [`dnd.equipment`](classes/plugins/dnd/dnd.equipment.md), [`dnd.feature`](classes/plugins/dnd/dnd.feature.md), [`dnd.formula`](classes/plugins/dnd/dnd.formula.md), [`dnd.grid`](classes/plugins/dnd/dnd.grid.md), [`dnd.health`](classes/plugins/dnd/dnd.health.md), [`dnd.monster`](classes/plugins/dnd/dnd.monster.md), [`dnd.progression`](classes/plugins/dnd/dnd.progression.md), [`dnd.spellcasting`](classes/plugins/dnd/dnd.spellcasting.md), [`dnd.state`](classes/plugins/dnd/dnd.state.md), [`dnd.system`](classes/plugins/dnd/dnd.system.md), [`dnd.treasure`](classes/plugins/dnd/dnd.treasure.md) |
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
        ~scene(id: Scene.Id) Scene#lt;E, P, C#gt;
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
(`Happened`); and the `Seed` a run is opened from (slices [16][p16] and [17][p17]). The opening itself,
`Game.opening(seed, chosen)`, is an extension function in `run.start`, not a class, so it has no box.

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
        +event: RunEvent#lt;S, F, R, E#gt;
    }
    class `Happened.OfStory` {
        +event: StoryEvent
    }
    class `Happened.OfSystem`~out V : SystemEvent~ {
        +occurrence: Occurrence#lt;V#gt;
    }
    class `RunEvent`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        <<sealed interface>>
    }
    class `RunEvent.DiceRolled` {
        +dice: RngState
    }
    class `RunEvent.FramePopped` {
        <<data object>>
    }
    class `RunEvent.FramePushed`~out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        +frame: Stacked#lt;F, R, E#gt;
    }
    class `RunEvent.RunStarted`~out S : SystemState, out F : SystemFrame, out R : Resume#lt;F#gt;, out E : SystemEffect~ {
        +state: GameState#lt;S, F, R, E#gt;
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
    `Happened` <|.. `Happened.OfRun` : Happened#lt;S, F, R, E, Nothing#gt;
    `Happened` <|.. `Happened.OfStory` : Happened#lt;Nothing, Nothing, Nothing, Nothing, Nothing#gt;
    `Happened` <|.. `Happened.OfSystem` : Happened#lt;Nothing, Nothing, Nothing, Nothing, V#gt;
    `RunEvent` <|.. `RunEvent.DiceRolled` : RunEvent#lt;Nothing, Nothing, Nothing, Nothing#gt;
    `RunEvent` <|.. `RunEvent.FramePopped` : RunEvent#lt;Nothing, Nothing, Nothing, Nothing#gt;
    `RunEvent` <|.. `RunEvent.FramePushed` : RunEvent#lt;Nothing, F, R, E#gt;
    `RunEvent` <|.. `RunEvent.RunStarted` : RunEvent#lt;S, F, R, E#gt;
    `Stacked` <|.. `Stacked.Story` : Stacked#lt;Nothing, Nothing, E#gt;
    `Stacked` <|.. `Stacked.System` : Stacked#lt;F, Nothing, Nothing#gt;
    `Stacked` <|.. `Stacked.Waiting` : Stacked#lt;F, R, Nothing#gt;
    `GameState` --> `Stacked` : stack
    `Happened.OfRun` --> `RunEvent` : event
    `RunEvent.FramePushed` --> `Stacked` : frame
    `RunEvent.RunStarted` --> `GameState` : state
```
<!-- end generated: game state -->

## 6. One turn

From the player's answer to the next decision, as the plan's slices 16 to 23 describe it and as far as the built
story, seam and run fix it. In `domain/run` the fold (16) and the opening (17) are built; the rest of it and all of
`application` are planned. Notes marked **open** are where the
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
    participant Fold as Game.apply, the fold (built, 16)

    Note over Game,Fold: before the first turn (built, 17): Game.opening(seed, chosen) gives RunStarted, whose state has the play dice untouched, the start scene's entry at the bottom of the stack and each variant's frame above it. It settles nothing: start, the opening settled, is 19 (planned)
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
  `NarrativeEvent.PartyDefeated`, which the fold keeps as nothing changed; `StoryFrame.Director`; `Game`, holding
  the system and the adventure, `GameState`, `Stacked` (`Story`, `System`, `Waiting`), `RunEvent`, `Happened` and
  the fold, `Game.apply` ([16][p16]); `Seed` and the opening,
  `Game.opening`, which gives `RunStarted` with the start scene's entry at the bottom of the stack and each variant's
  frame above it, and settles nothing ([17][p17]).
- **Planned:** `settle`, `SystemRules`, the
  order of what a piece of work records, the work limit ([18][p18]); `Input`, `pending`, `step`, `start`
  ([19][p19]); `nextDecision`, the policy and the loop's reaction to `PartyDefeated` ([20][p20]); `LogEntry`, replay
  and `Save` ([21][p21]); `Session` and `AnswerDecision` ([22][p22]); `SaveRun` ([23][p23]).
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
- How the planned packages of `domain/run`, `application` and the adapters depend on each other.
- In one turn: how an option becomes an `Input` and what `BoundSession` holds (22); what an answer records (19);
  where a player's decision from `nextDecision` waits and whether the step stops there (20); folding piece by piece, stated only by implication (18).
