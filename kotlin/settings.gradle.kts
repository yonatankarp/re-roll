// Re-roll in Kotlin. Self-contained: this folder is to become the repo root.
//
// Each layer is a Gradle module, so the compiler enforces which way dependencies point (inwards only).
// domain/ is a folder that groups the domain's modules, not a module itself:
//   domain/kernel     Domain core: ids, versions, dice, content kinds, system requirements, issues and the GameSystem
//                     seam a rule system implements. Depends on nothing.
//   domain/story      Domain: an adventure's scenes, choices (direct or a check), factions and their clocks, secrets,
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
//                     Depends on domain/kernel only; its tests also use testing/system-d6.
//   domain/run        Domain: a run of one adventure under one rule system, its Game. GameState is where a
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
//                     Depends on domain/story (and so domain/kernel) only; its tests also use testing/system-d6.
//   testing/system-d6 A deliberately un-D&D-like GameSystem, for tests. Depends on domain/kernel only, as a plugin
//                     would.
//   plugins/dnd       The D&D 5.5e rules as a GameSystem: DndSystem, built for a run from its Rulebook, starts the
//                     run, offers the choice of a pregen, grants Heroic Inspiration, rolls the scenes' checks, and
//                     plays fights from their start to their end, creatures moving on the map, attacking on their
//                     turns and dealing their hits. One package for each part of the rules: ability, progression,
//                     dice, damage, difficulty, health, grid, formula, equipment, spellcasting, feature, character,
//                     action, creature, monster, condition, treasure, check, encounter, state, system. formula reads
//                     ability and dice; damage reads formula; equipment reads ability, dice, damage and formula;
//                     spellcasting reads damage, dice, formula and progression; feature and health read dice;
//                     condition and treasure read nothing; character reads ability, action, dice, equipment, feature,
//                     progression and spellcasting; action reads damage and spellcasting; creature reads ability,
//                     action and formula; monster reads ability, action, creature, damage and dice; check reads
//                     ability; encounter reads grid and treasure; state reads ability, action, character, check,
//                     condition, dice, difficulty, encounter, grid, health, monster and treasure; system reads
//                     ability, action, character, check, condition, damage, dice, difficulty, encounter, equipment,
//                     feature, formula, grid, health, monster and state.
//                     Depends on domain/kernel only.
// To come, in this order, each with the tests that prove it:
//   application       Use cases and the ports they need (PluginSource, SaveStore): the plugin registry and saves.
//                     The registry brings the plugin manifest model (kinds, requirements, precedence, distribution).
//   adapters/*        Driven adapters for application's ports: YAML content, JSON saves. The only place a file format
//                     appears.
//                     The YAML manifest adapter reports "only an adventure can set precedence": the manifest model
//                     cannot hold a rules plugin with one. The content adapter owes testing/system-d6 its Foe (menace 1 to 6) and Trick entries, and the
//                     foe-to-trick and encounter-to-foes references.
//   app/desktop       Compose Multiplatform UI, and the one place that wires adapters and plugins together.
// Outside the hexagon:
//   tools/architecture Generates docs/classes and the generated parts of docs/architecture.md from every other module,
//                     and its tests fail when they are out of date. Depends on every module; nothing depends on it.
pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}
dependencyResolutionManagement {
    repositories { mavenCentral() }
}
rootProject.name = "re-roll"
include(":domain:kernel")
include(":domain:story")
include(":domain:run")
include(":testing:system-d6")
include(":plugins:dnd")
include(":tools:architecture")
