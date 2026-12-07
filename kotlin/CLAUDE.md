# Re-roll in Kotlin

A Kotlin Multiplatform rewrite of the game, self-contained in this folder so it can replace the TypeScript engine, plugins and Tauri app and let them be deleted. Compose Multiplatform is the UI. Saves are a clean break: nothing here loads TypeScript saves or keeps their event names.

The plans are in `docs/`: `engine-slices.md`, `dnd-slices.md`, `rename-map.md`, and `architecture.md`, which draws the modules, packages, ports and their edges, built and planned.

## Layout

- `domain/kernel`: ids, versions, dice, and the seam a rule system implements.
- `domain/story`: the adventure model, story state and events, findings, frames.
- `domain/run`: a run's game state, the fold of what happens in it, the opening of a run, settling it, a turn: the decision it waits on, answering it, the start, and the system's own turns, answered by its policy; and the log: replay, what a save holds, and resume.
- `application`: use cases and the ports they need, a folder of two modules: `application/port` holds the ports, `application/usecase` the use cases and the tests of both. The adapters depend on `application/port` only, so the compiler keeps them off the use cases; only the composition root depends on `application/usecase`. The bot and the UI call use cases and nothing below them.
  - `port/input`: what a driver may call, one interface per use case with its input and result types, by subdomain: `play` (`Table`, `Session`, `AnswerDecision`, `ReplayRun`), `content` (`ListAdventures`, `StartRun`), `save` (`SaveRun`, `LoadRun`).
  - `port/output`: what the application needs from outside: `ContentSource`, `SeedSource`, `SaveStore`, `SaveFormat`. It names `port/input`'s types, never the other way.
  - `usecase`: the implementations of `port/input`, each named for its interface with `Service` after it (`StartRun` is implemented by `StartRunService`), and `BoundTable` and `BoundSession`. Each use-case interface is read in main code by its implementation (rule 5); tests run against the implementation.
- `adapters/output/content-yaml`: plugins read from YAML files. Built: scanning the roots of a storage for plugins and reading each one's manifest (`yaml.plugin`: `scanPlugins`, `Catalog`), a run's content entries, through the seam a rule system implements to be read from YAML (`yaml.content`: `readContent`, `SystemFiles`), each adventure plugin's story files into its adventure, the rule system's parts through `StoryFiles` (`yaml.adventure`), and opening a run of an adventure (`yaml.run`: `YamlContentSource`, the application's `ContentSource`, for one rule system, handed by whoever wires it a function that sets an adventure out at its `Table`), on the JVM. It reads the application's ports, never its use cases.
- `adapters/output/save`: what a save stores, in no encoding, shared by every save format and every rule system's save code. `save.record`: `Stored`, the closed set of stored values, and `Fields`, the reader of a stored record, a required and an optional reader for each kind, whose refusals are the application's `SaveFlaw`. `save.system`: `SystemRecords`, the seam a rule system implements to have its own state, frames, resumes, effects and events stored, each of its own things a `Kinded` name. `save.run`: `StoredSaves`, a save laid out as records, its header, log, inputs, and every run, story and told event, frame and effect under its kind, a record that cannot be read a `SaveFlaw`. It depends on `application/port` and on no serialization library.
- `adapters/output/save-json`: saves written as JSON and kept as files. `json.save`: `JsonSaveFormat`, the application's `SaveFormat` for one rule system, the JSON encoding of `StoredSaves`' records with kotlinx-serialization-json's tree, after its format version; a text that cannot be read is a `SaveFlaw`, never an exception. `json.store`: `FileSaveStore`, the application's `SaveStore`, a file for each save in its adventure's folder, on the JVM. It reads the application's ports, never its use cases.
- `adapters/input`: the driving adapters. Built: `adapters/input/bot`, the random bot (`bot`: `RandomBot`, which plays runs of an adventure through `StartRun`, answering each decision with an option its own dice draw through `AnswerDecision`, plays each that ended again through `ReplayRun`, and gives a `Report` of `BotRun`s and their `Outcome`s; `BotCommandLine`, its `[runs] [adventure] [--seed-prefix=<prefix>]` and its report in words). It reads the application's driving ports, never its use cases, and of the domain, beside the types the ports name, only the kernel's dice for its own. `adapters/input/blackbox`, the black box (`blackbox`: `BlackBox`, which plays a black-box case's `Command`s through `StartRun`, `AnswerDecision`, `SaveRun` and `LoadRun` and gives each as `Played`, the `Screen` the player sees and the `Refusal` met). To come: the Compose UI.
- `app/headless`: the composition root for milestone A (`headless`: `installed`, the one generic line that binds a rule system's types into a `YamlContentSource` whose tables are `BoundTable`s with a `JsonSaveFormat`; `d6Adventures`; `blackBox` and `botCommandLine`, the drivers handed their use cases; `NumberedSeeds`, the application's `SeedSource` the bot's runs start from; the bot's `main`). Its jvmTest is the black-box runner over the d6 cases. It wires d6, a test rule system, so it is a harness and never ships. Only `app/` modules depend on `application/usecase`.
- `plugins/dnd`: the D&D 5.5e rule system. It depends on `domain/kernel` only.
- Plugins are content only (the owner, 2026-12-07): rule systems are ours, written in Kotlin and built into the app; what an outsider adds is content (adventures, rules data, art, narration). The public, versioned surface is the content format (manifests, the SDK version range, the content schemas), never a Kotlin API; the rule-system seams (`GameSystem`, `SystemFiles`, `SystemRecords`, the UI's views) stay internal. `docs/architecture.md`, section 3, says more.
- `fixtures/system-d6`: a small rule system for tests. `fixtures/` holds test-only rule systems; nothing that ships depends on it.
- `fixtures/system-d6-files`: d6 read from YAML (`fixtures.d6.yaml`: `D6Files`, d6's `SystemFiles` and `StoryFiles`), so the d6 fixture packs open through `YamlContentSource` and play, and stored in a save (`fixtures.d6.save`: `D6Records`, d6's `SystemRecords`), so its runs are saved and loaded; only its tests use JSON. Tests only.
- `testing/blackbox`: the black-box cases recorded from the old game; data, no module.
- `tools/architecture`: generates the class diagrams and the package graph in `docs/` from every other module. Outside the hexagon; nothing depends on it.
- `domain/` is a folder, not a module. Each layer is its own Gradle module so the compiler enforces which way dependencies point.
- Packages live under `com.yonatankarp.reroll`.
- Dependencies and versions come from `gradle/libs.versions.toml`. No version literals in build files.

## Rules

1. **Hexagonal.** Dependencies point inward. The domain has no I/O and no serialization library. Use cases depend on ports only; no adapter is called from the domain. Domain classes carry no serialization and are not shaped for storage: an adapter owns what is stored and how, through persistence types of its own, which need not match the domain one to one. A save is the save adapter's records (`adapters/output/save`), and an encoding such as JSON is one adapter over them; a rule system's save code writes those records and never an encoding.
2. **DDD.** A value object cannot be built invalid: `parse` returns null for bad input, `of` is `requireNotNull(parse(…))`, constructors `require`, and `copy` cannot get round it. Validated collections are stored as copies. Closed alternatives are sealed. Aggregates are built by factories that return a sealed result with typed findings, not strings or exceptions. State changes only by folding events. Frames are pure: events out, nothing changed.
3. **Plugin pattern.** The kernel and story never name a rule system, in main code or in tests. A rule system plugs in through the kernel's generic seam. No casts, and no `else` branch over a sealed type or an enum.
4. **SRP and SOLID.** One concept per file.
5. **No over-engineering.** No type, member, parameter, type parameter or enum entry without a reader in main code or a behaviour test that can break. Nothing "for later". D&D rules data is modelled slice by slice: content the game can't play yet is reported by the loader as a typed `NotPlayedYet` finding.
6. **Meaningful tests.** No tautologies and no tests written to tick a box. Expected values come from running the TypeScript implementation as the oracle, never from logic that mirrors the code under test. Cover every table edge, a bad element first, in the middle and last, and several starting states. The order dice are drawn in is behaviour and must match the TypeScript.
7. **Port fidelity.** Behaviour equals the TypeScript unless a deliberate difference is recorded in the plan with its reason.
   The TypeScript is going to be deleted, so no Kotlin source refers to it: no file path, line number, oracle script name or "as the TypeScript does" in code, comments, KDoc, test names or messages. A comment says what the code does and why in the domain's own terms. Where a behaviour came from is recorded in the plans in `docs/`, not in the source.
8. **Idiomatic Kotlin.** Interfaces for seams, sealed hierarchies, enums for closed sets with behaviour as members, value classes, generics instead of casts, exhaustive `when`.
9. **Test layout.** Every test has three parts. `// Given` declares the inputs and a named `expected` value. `// When` runs the behaviour and binds the result to `actual`. `// Then` holds only assertions over those names, in kotlin.test's `(expected, actual)` order, with no literals, constructors or calls to the code under test inside an assert.

   ```kotlin
   // Given
   val expected = "bar"

   // When
   val actual = "foo"

   // Then
   assertNotEquals(expected, actual)
   ```

   A test's name is a sentence in backticks, lower case with spaces, not a camelCase identifier: ``fun `keeps its events and what comes next when the callers collections change`()``, never `fun keepsItsEventsAndWhatComesNextWhenTheCallersCollectionsChange()`.

   A test reads as a scenario in the domain's words. Its setup comes from fixtures named for what they are in the domain (`aBasePack()`, `anAdventureThatRequires(…)`), and the steps use the domain's verbs; no anonymous `a`, `b`, `x` standing in for things the domain names. A generated table of cases is not a substitute: a table is kept only where the rows are one behaviour over a range of values (a die's faces, a version's edges), each row is needed to catch a distinct defect, and the file stays readable. One behaviour per test, one subject's behaviours grouped into files of a few hundred lines at most.

   A throwing case binds `val actual = assertFailsWith<…> { … }.message` under `// When`. A table test keeps its table, with an expected column, under `// Given`. Shared setup comes from named fixtures with overridable defaults. Collaborators are hand-written fakes that implement the real interface, each in its own test file. No mocking library.
10. **Nesting.** A value object that obviously belongs to exactly one type is nested in it and loses the owner's prefix: `Encounter.Id`, `Clock.Threshold`, `Dice.Roll`, not `EncounterId`, `ClockThreshold`, `DiceRoll`. One shared by several types, or with no owning type, stays top-level.
11. **Packages by subdomain.** Inside a module, packages are named for subdomains in the domain's own vocabulary, never by building-block kind (`valueobjects`, `entities`), and never in a cycle. The one exception: the application and the adapters split by role first (`port/input`, `port/output`, `usecase`; `adapters/input`, `adapters/output`), then by subdomain. Never `in` or `out`: `in` is a Kotlin keyword. The parts of one aggregate stay in one package: the adventure's scenes, clocks, NPCs, secrets and effects refer to each other by id, so they live together, and run state lives apart from them.
12. **Closed sets are types.** Where the rules allow only certain values, use an enum or sealed type, not a number or a string: a die the rules name is one of d4, d6, d8, d10, d12, d20, d100 (`Die`), never an arbitrary `Int`. Picking one of N options is not a die and stays on the kernel's `Dice.roll(Int)`.

## How a slice is done

- One agent implements the slice from its section in the plan, runs its own mutation pass, commits and pushes.
- A separate validator agent gets the code and these rules, not the implementer's conclusions. It judges every test by name, plants its own defects, runs its own oracle against the TypeScript, and reports PASS or FAIL. It changes nothing.
- A slice runs `./gradlew :tools:architecture:generate` and commits what it writes: the class diagrams in `docs/classes`, and the package graph, the component view and the class views in `docs/architecture.md`. `./gradlew check` fails when they differ from the code, when packages or modules form a cycle, and when an adapter (a module under `adapters/`) refers to a package of the `application/usecase` module, which no adapter reads; no adapter's build file depends on that module, so the compiler refuses it first. It also fails when the main code of any module but `adapters/output/content-yaml`, `adapters/output/save-json` and `adapters/input/bot` names a serialization library, kotlinx-serialization or snakeyaml (slice 32): a save is the save adapter's records, and an encoding is one adapter over them. A slice that adds or changes a module, package, port or edge also updates the hand-drawn parts of `docs/architecture.md` in the same commit; a planned box it built moves to built. What the diagrams hide or fold, and which types each class view names, is set in the tool's `ArchitectureSettings.kt`, never in the output.
- Findings are fixed in a follow-up commit, and the slice is done when the validator passes and a fresh `./gradlew check --rerun-tasks` is green.
- A UI slice also sends screenshots of each screen it builds or changes.

## Running things

- `./gradlew check` from this folder builds everything and runs every test. JDK 21.
- The headless game, the bot over the d6 packs: `./gradlew :app:headless:bot --args="40 goblin-ambush --seed-prefix=night"` from this folder (the arguments are `[runs] [adventure] [--seed-prefix=<prefix>]`, 500 runs of every adventure by default; it exits 1 when a run fails). `--smart`, `--rests`, `--avoid-endings` and `--difficulty` are the D&D bot's and are refused.
- The black-box runner: `./gradlew :app:headless:jvmTest` plays every d6 case of `testing/blackbox/cases` and compares each screen.
- The TypeScript oracle needs Node 26: `node script.ts` imports the TypeScript source directly.
- Never read `books/` for this work; the oracle and the tests use shipped content only.
