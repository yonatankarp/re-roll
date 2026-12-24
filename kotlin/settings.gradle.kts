// Re-roll in Kotlin. Self-contained: this folder is to become the repo root.
//
// Each layer is a Gradle module, so the compiler enforces which way dependencies point (inwards only).
// reroll-domain/ is a folder that groups the domain's modules, not a module itself:
//   reroll-domain/kernel
//                     Domain core: ids, versions, dice, content kinds, system requirements, issues and the GameSystem
//                     seam a rule system implements. Depends on nothing.
//   reroll-domain/story
//                     Domain: an adventure's scenes, choices (direct or a check), factions and their clocks, secrets,
//                     variants and beats, and what each may hold.
//                     Adventure.of is the one place an adventure is checked as a whole: it gives the adventure or
//                     every finding against it, as typed values, each check's in a fixed order.
//                     The findings: an id taken twice, a name used but never declared, a check whose results miss,
//                     repeat or invent one of the system's outcomes, a scene nothing leads to, no ending to come to.
//                     StoryState is where a run's story stands: Adventure.begin gives the first one, and it changes
//                     only by applying a StoryEvent, which holds what came of something (a clock's new value), never
//                     what was asked for. A Condition answers whether it holds in a StoryState.
//                     Running a StoryFrame (the effects still to happen, a scene to enter) gives the events and the
//                     frames that come next and changes nothing. The story asks the run's rule system through its own
//                     port, Rules, typed by that system's classes of effect, predicate, check and encounter, and
//                     names no system.
//                     Adventure.offer gives the decision the story's scene puts to the player, or the story's end.
//                     A choice may ask the rule system for a check, an effect may start an encounter whose end the
//                     story waits for, and after every scene entered the director may cut to a beat, each once.
//                     Party draws the companions who set out with the player's character.
//                     Depends on reroll-domain/kernel only; its tests also use reroll-fixtures/system-d6.
//   reroll-domain/run
//                     Domain: a run of one adventure under one rule system, its Game. GameState is where a
//                     run stands (the play dice, the stack of what it waits on, the story's state, the system's), and
//                     it changes only by applying what Happened: an event of the run's own (started, dice rolled, a
//                     frame pushed or popped), of the story's, or a system's occurrence. A system's own event is
//                     folded by the system; of what it tells, the story keeps how an encounter ended.
//                     The opening starts a run from a Seed: the world dice draw the companions, the system sets the
//                     run up with them and the chosen settings, and the adventure's variants are rolled for, each
//                     rolled option waiting on the stack above the start scene's entry.
//                     A turn settles the run one piece of work at a time until a decision for the player stops it or
//                     the story ends: a decision of the system's for another actor is answered by its policy, and a
//                     party the system tells is defeated ends the adventure in defeat. An answer to the decision the
//                     run waits on carries it on.
//                     The log keeps each input with what it brought about. A save holds the log, so a run is taken
//                     up again by folding it, never rolling again; a run is replayed from its seed and inputs.
//                     Depends on reroll-domain/story (and so reroll-domain/kernel) only; its tests also use reroll-fixtures/system-d6.
//   reroll-application
//                     Use cases and the ports they need, split by role, then by subdomain, in two modules: the
//                     ports in reroll-application/port, the use cases in reroll-application/usecase, so that an adapter, which
//                     depends on reroll-application/port alone, cannot reach a use case. A driver calls use cases and
//                     nothing below them.
//                     port/input: what a driver may call, one interface per use case with its input and result types.
//                     play: a Table is one adventure set out under its rule system, and starts a Session, which is
//                     all a driver sees of a run: the scene as it reads and its id, the scenes entered and the
//                     adventure's, the text of each scene the last input led into, the decision waiting, how the
//                     story ended, its seed and inputs. Answering gives the next
//                     session or a refusal in the words a player is told; a session replays itself from its seed and
//                     inputs; a table loads a session's SavedText, taking the run up where it stood, or refuses it.
//                     The use cases: AnswerDecision and ReplayRun (play), ListAdventures (a card each, by title),
//                     SettingsFor (a rule system's settings), ReadPicture, StartRun and RestartRun (content),
//                     SaveRun, LoadRun, Autosave, ListSaves and DeleteSave (save, with SaveName, Restored and the
//                     SaveCard written beside each save so the list needs no replay), and CheckForUpdate and
//                     InstallUpdate (update, U6: a newer release's installer for this machine, installed when asked).
//                     port/output: what the application needs from outside: ContentSource (the adventures there are,
//                     and opening one onto its table), PictureSource (a content picture's bytes), SeedSource, SaveStore (texts kept under an adventure and a
//                     name with their cards, listed and deleted), SaveFormat (a session written as text by its table),
//                     ReleaseSource (where the game's releases live) and ThisMachine (the version installed, what the
//                     machine installs, the hand-over to its installer). They name port/input's types,
//                     never the other way.
//                     usecase: each use case's implementation, named for its interface with Service after it, and
//                     BoundTable and its session, the one place the rule system's eight classes are bound; Table and
//                     Session have no type parameter.
//                     reroll-application/port depends on reroll-domain/run (and so the domain) only; reroll-application/usecase on
//                     reroll-application/port, and its tests, which are the tests of both, also use reroll-fixtures/system-d6.
//   reroll-adapters/output/content-yaml
//                     Driven adapter: plugins read from YAML files, the only place YAML appears.
//                     plugin: scanPlugins scans the roots of a storage, root by root, rules/ before adventures/, each
//                     folder in the order of its files' paths, for plugins, and reads each plugin.yaml into a Catalog:
//                     every manifest read, a later copy of an id too, which is what choosing a run's plugins takes;
//                     the adventures there are; and a typed finding, in words its author reads, for each file a plugin
//                     may not hold and each manifest that is not one of its folder. The file scan is JVM code.
//                     content: a run's content entries, read through the rule system's SystemFiles into its Library.
//                     adventure: each adventure plugin's story files, the system's parts read through its StoryFiles,
//                     and its card, read laxly from adventure.yaml. art: each plugin's cover from the art indexes,
//                     and FilePictureSource, the application's PictureSource, reading nothing outside the storage.
//                     run: YamlContentSource, the application's ContentSource for one rule system: a run's plugins
//                     chosen, a refused choice told in its author's words with what the scan found wrong with them,
//                     and an adventure that opens handed, with its id, to a function its wiring gives, which sets it
//                     out at its Table, once.
//                     Depends on reroll-domain/kernel, reroll-domain/story and reroll-application/port; its tests
//                     also use reroll-fixtures/system-d6.
//   reroll-adapters/output/save
//                     Driven adapter, shared by every save format: what a save stores, in no encoding, and the seam a
//                     rule system implements to have its own things stored. record: Stored, the closed set of stored
//                     values (text, whole, truth, a list, a record of named fields; none, and what a format read that
//                     is none of them), and Fields, the reader of a stored record, a required and an optional reader
//                     for each kind (record, whole, long whole, text, value, truth, list, map), whose refusals are the
//                     application's SaveFlaw at the field's place. system: SystemRecords, a rule system's state,
//                     frames, resumes, effects and events written as stored records and read back, each of its own
//                     things a Kinded name the save namespaces with the system's id. run: StoredSaves, a save laid
//                     out as records: whose run it is and its log, every run, story and told event, frame and effect
//                     under its own kind, the system's own through its SystemRecords; a record it cannot read is a
//                     SaveFlaw, the first found, never an exception. The stored shape is this adapter's own, not the
//                     domain's. Depends on reroll-application/port; no serialization library.
//   reroll-adapters/output/save-json
//                     Driven adapter: saves written as JSON and kept as files.
//                     save: JsonSaveFormat, the application's SaveFormat for one rule system: a save's format version,
//                     then the records reroll-adapters/output/save lays it out as, each stored value as JSON has it. Text
//                     that is not JSON, not an object or of a version it does not read is a SaveFlaw, and so is
//                     whatever leaves its records unreadable, the first found, never an exception.
//                     store: FileSaveStore, the application's SaveStore: a folder for each adventure, a file for each
//                     save, replaced whole, its card in a file beside it, listed and deleted there. JVM code.
//                     Depends on reroll-application/port and reroll-adapters/output/save; kotlinx-serialization-json is its own,
//                     part of no seam.
//   reroll-adapters/output/github-releases
//                     Driven adapter: the game's releases on GitHub (U6). GitHubReleases, the application's
//                     ReleaseSource: the newest release read from its latest.json once latest.json.sig shows the
//                     release key signed it (ReleaseKey, the JDK's own Ed25519; anything else a typed failure, never
//                     an exception), each installer downloaded within bounds and given only once its SHA-256 and
//                     size are the ones listed. JVM code. Depends on reroll-application/port;
//                     kotlinx-serialization-json is its own.
//   reroll-adapters/output/github-store
//                     Driven adapter: the stores on GitHub (U11). GitHubStore, the application's StoreShelves: a
//                     store's store.json from its "store" release, a private one's through GitHub's API with its
//                     token, within bounds and from GitHub's hosts only (anything else a StoreOffer.Unread, never an
//                     exception). StoreListFile, its StoreList; KeptTokens, its StoreTokens, over the system's
//                     keychain (java-keyring), or until the game closes. JVM code, but offerOf. Depends on
//                     reroll-application/port; kotlinx-serialization-json and java-keyring are its own.
//   reroll-adapters/output/dnd-files
//                     Driven adapter, the D&D track's: D&D's files and saves. dnd.save: DndRecords, D&D's
//                     SystemRecords, its state, frames, resumes, effects and events as stored values, content written
//                     by id and found again in the run's Rulebook. DndFiles, D&D read from YAML, comes with D29b.
//                     Depends on reroll-plugins/dnd and reroll-adapters/output/save, never on save-json; its tests write the golden
//                     save through save-json.
//   reroll-adapters/output/dnd-view
//                     Driven adapter, the D&D track's: what D&D shows of its runs. dnd.view: DndView, D&D's
//                     SystemView, made for a run from its Rulebook and the ContentWords its content names things in:
//                     the line for each event, each decision's options in words, the party's sheets, the hero's death.
//                     Depends on reroll-plugins/dnd and reroll-application/port only.
//   reroll-adapters/input/bot
//                     Driving adapter: the random bot. RandomBot plays runs of an adventure, each started through
//                     the StartRun its wiring gives for a prefix (the seeds bot-0, bot-1, ...), answers
//                     every decision through AnswerDecision with an option drawn by dice of its own, seeded from the
//                     run's seed, until the story ends or it has answered its limit, and plays each run that ended
//                     again through ReplayRun to see that it comes out the same. Its Report gives each run (BotRun,
//                     its Outcome), the failures, how many runs stopped in each scene, the defeats and the scenes no
//                     run entered; an adventure that cannot be opened is Tested.Refused. BotCommandLine is its
//                     command line, [runs] [adventure] [--seed-prefix=<prefix>], over ListAdventures, its report told
//                     in words; the D&D bot's flags are refused. Depends on reroll-application/port,
//                     the kernel's dice, and kotlinx-serialization-json, which writes the endings it counted.
//   reroll-adapters/input/blackbox
//                     Driving adapter: the black box. BlackBox plays a black-box case's commands one after another
//                     through StartRun, AnswerDecision, SaveRun, LoadRun, ListSaves and DeleteSave, autosaving each
//                     start and answer through Autosave, each Played as the Screen the player then sees with the
//                     Refusal met and, for a listing, the saves kept, or Stopped where the contract has no refusal for
//                     what went wrong. The contract as JSON: commandOf reads a command, Screen.json and KeptSave.json
//                     write a screen and a listed save. PlayCommandLine plays an adventure with no window, in words or,
//                     under --script, as JSON lines (T18). Depends on reroll-application/port; kotlinx-serialization-json
//                     is its own.
//   reroll-plugins/dnd
//                     The D&D 5.5e rules as a GameSystem: DndSystem, built for a run from its Rulebook, starts the
//                     run, offers the choice of a pregen, grants Heroic Inspiration, rolls the scenes' checks, and
//                     plays fights from their start to their end, creatures moving on the map, attacking on their
//                     turns and dealing their hits. One package for each part of the rules: ability, progression, dice,
//                     damage, difficulty, health, grid (with grid.ground, grid.area and grid.battlemap), formula,
//                     equipment, spellcasting, feature, character, action, creature, monster, condition, treasure,
//                     check, encounter, rest, shop, state, sight, fog, system. ability, condition, dice, difficulty,
//                     grid, progression, rest and treasure read nothing; grid.ground and grid.area read grid;
//                     grid.battlemap reads grid and grid.ground; formula reads ability and dice; damage reads formula;
//                     health reads dice; check reads ability; action reads damage and spellcasting; equipment reads
//                     ability, damage, dice, formula and treasure; spellcasting reads ability, condition, damage, dice,
//                     formula and progression; feature reads ability, action, damage, dice, equipment, formula, rest
//                     and spellcasting; character reads ability, action, dice, equipment, feature, formula, progression
//                     and spellcasting; creature reads ability, action, formula and grid.ground; monster reads ability,
//                     action, creature, damage and dice; encounter reads grid.battlemap and treasure; shop reads
//                     equipment and treasure; state reads ability, action, character, check, condition, damage, dice,
//                     difficulty, encounter, feature, grid, grid.battlemap, grid.ground, health, monster, progression,
//                     rest, shop and treasure; sight reads condition, creature, grid, grid.ground and state; fog reads
//                     grid, grid.ground, sight and state; system reads every other package but
//                     grid.area, which nothing in main code reads yet.
//                     Depends on reroll-domain/kernel only.
//   reroll-fixtures/system-d6
//                     A deliberately un-D&D-like GameSystem, for tests only; never shipped. Its content is foes and the
//                     tricks they play. Depends on reroll-domain/kernel only, as a plugin would.
//   reroll-fixtures/system-d6-files
//                     d6 read from YAML: D6Files reads its foes and tricks and its parts of an adventure through the
//                     YAML adapter's SystemFiles and StoryFiles, each refusal in the words its author is told, so the
//                     d6 fixture packs open through YamlContentSource and play. d6 stored in a save: D6Records, d6's
//                     SystemRecords, so its runs are saved and loaded in any format. Tests only; never shipped.
//                     Depends on reroll-fixtures/system-d6, reroll-adapters/output/content-yaml and reroll-adapters/output/save; its tests
//                     save as JSON through reroll-adapters/output/save-json.
//   reroll-fixtures/test-kit
//                     What several modules' tests share, kept once: the hand-built d6 adventures (the haunted house,
//                     the goblin ambush and the echoing hall) and the small fakes (SeedsAfter, Answering, Rolls).
//                     Tests only; never shipped. Depends on reroll-fixtures/system-d6 and reroll-application/port.
//   reroll-app/installed
//                     The rule systems the game is installed with, wired once for every composition root: installed
//                     binds a rule system's eight types once, into a YamlContentSource whose tables are BoundTables
//                     with a JsonSaveFormat and the system's view, each run's system, records and view made from the
//                     content it read (Bound); dndAdventures installs D&D over the shipped plugins. It names no test
//                     rule system, so the desktop game depends on it and never on the fixtures. Depends on
//                     reroll-application/usecase, the YAML and save adapters, save-json, dnd-files and dnd-view.
//   reroll-app/headless
//                     The composition root for milestone A: d6Adventures installs d6 through reroll-app/installed's
//                     installed; the bot's command line and the black box are handed the use cases, the bot's runs
//                     their seeds from NumberedSeeds (bot-0, bot-1, ...); main runs the bot
//                     (./gradlew :reroll-app:headless:bot), dndBot the bot over D&D, and play the D&D adventures with no window. Its tests are the black-box
//                     runner over the d6 and D&D cases. It wires d6, so it is a harness and never ships. Depends on
//                     reroll-app/installed, both drivers and reroll-fixtures/system-d6-files.
//   reroll-adapters/input/ui-compose
//                     Driving adapter: the Compose Multiplatform UI, all of it shared code in commonMain, built for the
//                     desktop (JVM) and compiled for Android as a check that nothing desktop-only creeps in.
//                     look: the Player's Handbook page over Material 3, its palette, the Solbera fonts (CC BY-SA 4.0,
//                     credited in About), its type, a button that darkens when pressed in place of Material's ripple.
//                     A second, night scheme follows the system's dark mode.
//                     frame: the leather bar with the text size, Sound and About, the screens moved between by the navigation
//                     library by typed routes, the platform's back going back a screen, the window's width class
//                     (phone, tablet, desktop), a drawer (a sheet from below on a phone) and a confirmation.
//                     shelf: the menu's shelf of adventure cards, listed by ListAdventures, with covers read by
//                     ReadPicture and a filter past a handful; the setup of a new run, its settings from SettingsFor.
//                     table: the game screen, a run started by StartRun and answered by AnswerDecision: the scene's
//                     lines, its painting or the adventure's cover, the choices numbered across their groups (pressed,
//                     tapped or picked by number key), a choice that ends the adventure early asked about first, the
//                     party's sheets in a drawer, and the ending, the hero's death or the party's fall; Save, Ctrl+S,
//                     the autosave after each answer and Restart, through SaveRun, Autosave and RestartRun.
//                     saves: the saved games listed by ListSaves, each loaded by LoadRun or deleted by DeleteSave
//                     after asking; the shelf's Continue and Load a game reach them.
//                     audio: the game heard (U5) through our own sound port: an Ogg demuxer, a mixer, the place's
//                     sound made as it plays, the music, the moments' sounds and the recorded readings (ReadSound);
//                     each platform decodes Opus and opens its speakers by expect/actual, the desktop's with Concentus
//                     and javax.sound in jvmMain, Android's not written yet. preferences: the text size, the sound
//                     and the window's size, kept as text by the composition root.
//                     update: an installed game's newer release offered over the shelf, never during a run, installed
//                     through InstallUpdate only when the player says so.
//                     Each screen's holder is a ViewModel kept by its navigation entry.
//                     Depends on reroll-application/port; kotlinx-serialization is its own, for the routes, and its
//                     desktop code on third-party/concentus.
//   reroll-app/desktop
//                     The composition root of the desktop game: a window of 1280 by 800 holding the UI, over the D&D
//                     adventures it ships (reroll-app/installed's dndAdventures) and their pictures, each run from a
//                     RandomSeeds seed, its saves kept as JSON files in the system's folder for an app's data, the
//                     player's preferences in a file beside them, and the sounds played on the desktop's speakers.
//                     Its installers are Compose's packaging (U6); an installed copy built with the release key looks
//                     for a newer release through GitHubReleases and ThisComputer, the application's ThisMachine.
//                     ./gradlew :reroll-app:desktop:run plays it. Depends on the UI, reroll-application/usecase, the YAML adapter,
//                     the JSON save adapter, the releases adapter and reroll-app/installed, never on the fixtures.
// "Only an adventure can set precedence" is Later, with precedence: the YAML adapter reads a manifest's precedence and
// drops it.
// Outside the hexagon:
//   reroll-tools/architecture
//                     Generates docs/classes and the generated parts of docs/architecture.md from every other module,
//                     and its tests fail when they are out of date. Depends on every module; nothing depends on it.
//   reroll-tools/importer
//                     The importer, which turns a book the owner bought into rules files, with no rule system named:
//                     the pattern flavour the book's parsers are written in (JsRegex), and the JSON and YAML writers
//                     its files are printed with, the library cut from a book's page, and the drafts written from
//                     what a rule system parses. Depends on the kernel. Nothing that ships depends on a tool.
//   reroll-tools/importer-dnd
//                     The importer for D&D, and its command line: ./gradlew -q :reroll-tools:importer-dnd:import
//                     --args="<command> …". Depends on reroll-tools/importer, D&D's files and reroll-app/installed,
//                     whose check of the plugins approve runs; nothing that ships depends on it.
//   reroll-tools/fidelity
//                     The books' fidelity tools: every library heading with its body and its entity, and every
//                     entity's library headings, as JSON for the text check (./gradlew -q :reroll-tools:fidelity:headings
//                     --args="<out.json>"), and a book's read-aloud boxes copied into an adventure's scenes.yaml in place
//                     (:reroll-tools:fidelity:readAloud). Depends on reroll-app/installed, for D&D's library coverage, and
//                     reroll-tools/importer, for its YAML rewriter and page patterns; nothing that ships depends on it.
//   reroll-tools/notices
//                     Writes THIRD_PARTY_NOTICES.md, the third-party work the game ships with its licence texts and
//                     each bundled file's credit, and checks it is current: ./gradlew :reroll-tools:notices:notices, and
//                     checkNotices, part of check. Depends on reroll-app/installed, for the YAML reader its credits are
//                     read with; nothing that ships depends on it.
//   third-party/concentus
//                     Concentus, the Java port of libopus, vendored unmodified from lostromb/concentus at the commit its
//                     README pins, under its BSD licence; the UI's desktop code decodes Opus with it.
pluginManagement {
    // The convention plugins every module applies: toolchain, targets and tests, set once.
    includeBuild("build-logic")
    repositories {
        gradlePluginPortal()
        mavenCentral()
        // The Android Gradle plugin, for the UI's Android compile check.
        google()
    }
}
dependencyResolutionManagement {
    repositories {
        mavenCentral()
        // The AndroidX libraries the UI's Android target compiles against.
        google()
    }
}
rootProject.name = "re-roll"
include(":reroll-domain:kernel")
include(":reroll-domain:story")
include(":reroll-domain:run")
include(":reroll-application:port")
include(":reroll-application:usecase")
include(":reroll-adapters:output:content-yaml")
include(":reroll-adapters:output:save")
include(":reroll-adapters:output:save-json")
include(":reroll-adapters:output:github-releases")
include(":reroll-adapters:output:github-store")
include(":reroll-adapters:output:dnd-files")
include(":reroll-adapters:output:dnd-view")
include(":reroll-adapters:input:bot")
include(":reroll-adapters:input:blackbox")
include(":reroll-adapters:input:ui-compose")
include(":reroll-plugins:dnd")
include(":reroll-fixtures:system-d6")
include(":reroll-fixtures:system-d6-files")
include(":reroll-fixtures:test-kit")
include(":reroll-app:installed")
include(":reroll-app:headless")
include(":reroll-app:desktop")
include(":reroll-tools:architecture")
include(":reroll-tools:importer")
include(":reroll-tools:importer-dnd")
include(":reroll-tools:fidelity")
include(":reroll-tools:notices")
include(":reroll-tools:cli")
include(":third-party:concentus")
