# Kotlin rewrite: slices after slice 1

This is the engine track's plan, kept in the repository from the fix round after the restructuring pass on (section
10). Edit this copy. Every `oracle-*.ts`, `mutate*.py` and `*.out` it names, and the path
`/private/tmp/claude-501/s/881077021664/scratchpad/`, is the working folder of the sessions that built the slices: the
scripts are not in the repository, and each test's comment says which TypeScript function its expected values came
from. `rename-map.md` beside this file lists every name the restructuring pass changed.

What follows was written as a read-only design before slice 2. Oracle scripts used:
`/private/tmp/claude-501/s/881077021664/scratchpad/oracle.ts` and
`/private/tmp/claude-501/s/881077021664/scratchpad/oracle-d6.ts` (run with Node 26 against the main checkout).

TS read fully: `engine/kernel/{events,issues,manifest,own,semver,storage,world,system}.ts`, `engine/sdk/index.ts`,
`engine/run/turn.ts`, `engine/run/save.ts`, `tests/fixtures/system-d6/index.ts`, `tests/system.test.ts`,
design doc sections 3 to 7 (start). Skimmed: `engine/run/loader.ts` (lines 50-470 read, rest by declaration),
`engine/story/runtime.ts` (lines 28-120 and 280-625), `engine/story/adventure.ts` (schemas, lines 20-300),
`engine/story/companions.ts`, test case titles of `tests/engine.test.ts`, `loader.test.ts`, `precedence.test.ts`,
`save-kinds.test.ts`. Not read: `engine/kernel/dice.ts` body (slice 1 covers it), design doc sections 8-9,
anything under `plugins/systems/dnd5.5e/core` (77k lines; only grepped), `engine/story/{ambience,art,narration}.ts`.

---

## 0. Three decisions that shape everything below

### 0.1 Opaque payloads become typed objects, not data trees

In TS a frame is `{ kind: string, payload: JsonObject }`, an event is `{ kind, payload }`, system state is `unknown`,
and every handler starts with `schema.parse(payload)`. That shape exists because zod validates plain JSON. It is the
"accident of TypeScript/zod" the owner allows us to drop.

In Kotlin the engine holds these values behind marker interfaces (`Frame`, `SystemEvent`, `SystemState`, `Check`,
`Encounter`, `SystemEffect`, `SystemPredicate`), and the plugin implements them with its own (sealed) classes. The engine
never looks inside. Consequences:

- `frames: Record<string, FrameDef>`, `storyEffects`, `storyPredicates`, `eventSchemas`, `checkSchema`, `stateSchema`,
  `encounterKind` all disappear. The system gets one function per concept (`runFrame(frame, ctx)`,
  `applyEffect(effect, ctx)`, `holds(predicate, …)`) and dispatches with `when` over its own sealed hierarchy.
- "Unknown frame", "unknown effect", "payload no longer fits the rules", `assertOwnEvents` and `save.ts`'s
  `checkFrame`/`checkResume` have nothing left to check at run time: a value either decoded into a class or the load failed.
- "The answer is added to the resume frame's payload as `answer`" cannot be done to a typed object. `Decision.resume`
  becomes a `Resume`, a serializable value with `fun answered(answer: String): Frame`. The engine pushes what it returns.

### 0.2 Serialization annotations in the domain: OVERRULED, there are none

**Decided after this design was written:** no kotlinx-serialization and no `@Serializable` anywhere in the domain. The
kernel, story, run and plugins have no dependency at all. Reading YAML and JSON, and naming classes in a file, is the
adapters' work (slices 13 to 15), which map their own shapes to domain values. The text below is kept as the argument
that was rejected.

The argument for: saves must persist events, frames, decisions and system state, and content files must become typed
entries. With typed objects (0.1) something has to describe each class's shape. The alternatives are (a) a kernel-owned
data tree plus hand-written codecs, or (b) mirror DTOs for every persisted class in an adapter. The D&D plugin has about
220 persisted event/frame kinds and around 70 content kinds; either alternative is thousands of lines of the most
defect-prone code there is, and its tests would mostly restate it. `@Serializable` generates the description at compile
time, performs no I/O, and `kotlinx-serialization-core` contains no format. Deserialization runs constructors and `init`
blocks (documented behaviour), so "cannot be built invalid" holds for decoded values too.

The argument against, and how it is contained:
- The domain gains a dependency and a compiler plugin. Contained by Gradle: `kernel`, `story`, `run` and plugins may
  depend on `kotlinx-serialization-core` only. JSON and YAML artifacts appear only in `adapters/*` (and as a *test*
  dependency, to exercise serializers).
- Class and property names become the save format. Contained by an explicit `@SerialName` on every persisted kind
  (the `GameSystem` constructor rejects a system kind that is not `"<system id>:<name>"`, which a forgotten `@SerialName`
  never is), and by a locked-kinds fixture test that arrives with the save adapter (the Kotlin `tests/save-kinds.test.ts`).
- Where the file shape is not the domain shape, the domain is NOT annotated and the adapter maps a DTO: the plugin
  manifest (`system: d6@^1`, kind-dependent keys, per-field issue messages) and the save file header.

### 0.3 Module ownership changes

- `GameState`, the engine's own events and `Input` move out of the kernel. In TS they sat in `kernel/events.ts` because
  one zod schema had to describe a whole save. In Kotlin each aggregate owns its events (design doc, "Aggregates and the
  events that change them"): `story` owns `StoryState` and `StoryEvent`, `run` owns `GameState`, `RunEvent` and `Input`.
  The kernel keeps only a marker `GameEvent` so a log can hold all three families.
- The TS `Storage` interface is not ported into the kernel. The kernel does no I/O, and a port belongs to the layer that
  calls it. `run` gets two ports cut to what it needs: `PluginSource` (slice 9) and `SaveStore` (slice 12).
  Ports are plain blocking functions (no `suspend`): content is loaded once, saves are small, and the only target is JVM.
  `shortcut: blocking ports, switch to suspend when a browser target is added`.
  **Since re-cut (section 14):** the ports are the application's, not `run`'s: `ContentSource`, `SeedSource`,
  `SaveStore` and `SaveFormat`. `run` has none.
- Assumption (not a question): the clean break covers saves only. Data-plugin YAML (`plugins/`, `books/`) keeps its
  current shape, and the YAML adapter bridges any gap (for example `{kind: system, effect: "d6:gainLuck", args: {…}}`
  to the polymorphic `SystemEffect` whose serial name is `d6:gainLuck`).

---

## 1. Slice order

Every slice ends with `./gradlew check` green and no type that only a later slice can construct.
"Oracle" names where expected values come from.

Milestone A: headless run of the d6 fixture adventures from disk.

1. **kernel: ids, versions, dice.** Done.
2. **kernel, slice 2a: content model and the `GameSystem` seam; `:testing:system-d6`.** Section 2. Oracle:
   `tests/system.test.ts`, `oracle.ts`, `oracle-d6.ts`.
3. **kernel, slice 2b: `SystemRequirement` and `Issue`.** (The manifest model moved to slice 9.) Section 2. Oracle: `oracle.ts` (`SystemRequirementSchema`, `formatIssue`).
4. **story: adventure model.** `Slug`, `Condition`, `StoryEffect`, `Choice` (direct or check), `Scene`, `Npc`, `Clock`,
   `Faction`, `Secret`, `Variant`, `Beat`, `EncounterOutcomes`, `Adventure`; each rejects what its zod schema rejects
   (bound needed, numeric choice id, fewer than two clues). Oracle: `engine/story/adventure.ts` schemas run over a
   malformed-input table, and `tests/loader.test.ts` "adventures" `it.each` rows.
5. **story: `StoryState` and its events.** The aggregate, `StoryEvent` (sceneEntered … adventureEnded, clueRevealed),
   `StoryState.apply`, `Condition.holds`, `initialStory`. Oracle: `applyEvent` in `engine/run/turn.ts` run on each event,
   `tests/engine.test.ts` "clock conditions", "party resources".
   `Condition.Clock`/`Resource`/`Attitude` get their bound here as a REQUIRED constructor argument (TS refuses a
   missing bound). `StoryEffect`, `Condition` and `Effects` become data classes (value-equal) in the first slice that
   compares them, this one or 7; `copy` re-runs `init`, so no rule can be copied around.
6. **story: adventure validation.** Cross-entity checks returning `Issue`s: start scene, duplicates, reachability,
   reachable ending, outcome coverage through groups (adds `Outcomes.pick`), unknown slugs, content references collected.
   Oracle: `tests/loader.test.ts` "adventures" block, case by case.
   Slice 6 adds its checks to the factory slice 4 built, `Adventure.of`: it is the one place an adventure is checked
   as a whole, and `AdventureResult.Refused.findings` widens there from `UnknownReference` to a sealed finding type.
   It also brings the check choice (`Choice` becomes sealed `Direct`/`Check`) and `Faction`.
7. **story: effects and scenes.** SPLIT (section 9, "Slice 7 in detail").
   **7a, built: effects and the frames that run them.** The story becomes generic in the rule system's own classes
   of effect and predicate; the port `Rules`; `Condition.System` and `holds(story, rules)`; `SetFlag`, `System`,
   `by`; `StoryFrame` (`ApplyEffects`, `EnterScene`), goto-last, clock max and thresholds, resource floor, reveal
   and its events. Oracle: `oracle-story7.ts` (`runStoryFrame`, `effectsFrame`, `applyEvent`, `evaluateCondition`,
   `validateAdventure`).
   **7b, built (section 11): the scene's decision.** `storyDecision` (`runtime.ts` 246-282): choice `label`, scene `text`,
   `textVariants` (the first whose condition holds; their names join `Adventure.of`'s findings, `adventure.ts` 590),
   a missing condition holding, the option ids (the choice's own or its place), the decision id `scene:<id>`,
   ended as an ending (no choices) or a dead end (none on offer), and the frame the decision resumes into
   (`ResolveChoice`, for a direct choice only: a check choice is slice 8). Brings `Adventure`'s scene accessor and
   the scenes copy test. Oracle: `storyDecision` by script; `tests/engine.test.ts` "hides a choice whose condition
   fails", "reports a dead end when every choice is hidden", "scene text variants".
8. **story: checks, encounters, director, companions.** Built (section 13). `ResolveChoice`, `AfterEncounter`, `EncounterOptions` derivation,
   beats fire once by weight, `rollCompanions`. Oracle: `tests/engine.test.ts` "encounter outcomes" and beat cases, captured outputs.

Slices 9 to 16 as first cut here (registry, game state, the turn loop, saves, the two YAML slices, save JSON, the
headless bot) were written before the application layer existed and mixed domain, use-case and adapter work.
**Section 14 replaces them**: it has the slices from 9 to milestone A, one module each, and a table from the old
numbers to the new. In sections 0 to 13 a slice number from 9 to 26 is an OLD number; look it up in that table.

Milestone B (`goblin-ambush` under the D&D plugin) is the D&D plan's, `dnd-slices.md`. What this plan once listed
for it and after it is in section 14's "Later" list.

---

## 2. Slice 2 in detail

### As built (this replaces the file lists and test tables below wherever they differ)

Package root is `com.yonatankarp.reroll`, not `reroll`. No build change beyond `include(":testing:system-d6")`: no
serialization plugin, no dependency. Versions live in `kotlin/gradle/libs.versions.toml`. Rule applied throughout:
nothing is built without a reader in main or a behaviour a test can fail on.

**2a, built** (commit `592718a`, plus the leftovers in the 2b commit):
- `kernel`: `Sdk.kt` (`SDK_VERSION`).
- `kernel.content`: `ContentKind(idPrefix)` only, refusing a prefix no content id could carry.
- `kernel.system`: markers `SystemState`, `Check`, `Encounter` (`id: EncounterId`), `SystemEffect`, `SystemPredicate`,
  `Frame`, `SystemFrame` (a system's own frames, so no system is handed a kernel frame), `SystemEvent`, `Resume` (a
  `fun interface`); typed ids `ActorId`, `OptionId`, `OutcomeKey`, `EncounterId` (not blank); `Option(id, label)`;
  `Decision` (id, actor, prompt, options, resume; unique option ids; `accepts`, `answered`); `AwaitDecision`;
  `SystemResult`; `CheckResult`; `Outcomes` (typed keys); `Kind(name, type: KClass)`; `RunSetup(party, dice)`;
  `NarrativeEvent` with `ActorDefeated`, `EncounterStarted`, `EncounterEnded(encounter)`, `GmOpportunity`;
  `SystemDefinition(id, sdk, outcomes, contentKinds, kinds)` holding every construction check; and
  `GameSystem<State, AnyCheck, AnyEncounter, OwnFrame, Effect, Predicate>(definition)`, generic so a system is only
  handed its own classes and no handler casts. `resolveCheck` checks the outcome is one of the system's keys.
- `:testing:system-d6`: `D6System`, `D6State`, `D6Check`, `Risk`, `D6Encounter`, `D6Frame`, `Cost`, `ChooseCost`,
  `LuckChanged`, `GainLuck`, `HasLuck`.

**2a, designed below but not built or deleted, and the slice each returns in:**

| Not built | Returns in |
|---|---|
| `@Serializable`, `@SerialName`, `ContentIdSerializer`, `SystemSchema`, `KernelSchema`, `Kind.serializer`, `kind<T>()`, every JSON test | Never in the domain. Slice 14 (content YAML) and slice 15 (save JSON) map names to the classes `SystemDefinition.kinds` lists |
| `ContentEntry`, `Content`, `SystemContext`, `RunSetup.content` | Slice 9 (registry), where loaded content first exists |
| `Encounter.references`, `SystemEffect.references` | Slice 6 (story validation collects references), checked in slice 9 |
| d6 `Foe` (menace 1 to 6), `Trick`, the foe-to-trick and encounter-to-foes references | Built in slice 27 (section 36): `D6Entry.Foe`, `D6Entry.Trick`, read by `D6Files`; the encounter's foes since slice 15 |
| `GameEvent` marker | Slice 10 (the run's log holds three event families) |
| `EncounterOutcome`, `EncounterEnded.outcome`, `EncounterOptions` | Slice 8 (encounters in the story) |
| `NarrativeEvent.CheckResolved`, `ActorDowned`, `LevelGained`, `ItemGained`, `ItemLost` | With the first slice that emits or reads each (slice 8 for `CheckResolved`, D&D slices 23 and 25 for the rest) |
| `NarrativeEvent.PartyDefeated` | Slice 11 (defeat ends the run) |
| `Decision.text`, `TextAnswer`, typed answers, `Option.hidden` | Slice 21 (D&D creation names a character); `hidden` with the UI |
| `SystemSetting`, `RunSetup.settings`, `PartyMember` | Slice 10 (starting a run) |
| A system's `version` | Slice 9 ("needs system d6 ^1, found 2.0.0") |
| `ActorId.toString` | Deleted in the 2b commit: nothing read it. Returns with the first message that prints an actor |

**2b, built** (commits `f45946f` and the follow-up that removed the manifest): `kernel/Issue.kt` (plain class;
`toString` is the TS `formatIssue`, which also prints an empty file name as no file) and
`kernel.plugin.SystemRequirement(system, range)` with `parse`. Tests: `SystemRequirementTest`, `IssueTest`, every
expected value from `oracle-2b.ts`. No `SystemRequirement.toString` (slice 9, "needs system d6 ^1, found …").

**The manifest model moved to slice 9 (registry).** The validator refused it in 2b: nothing read it (rule 5).
`Distribution`, `PluginRequirement(plugin, version)`, sealed `PluginKind` (`Rules(system)`,
`Adventure(system, precedence)`, `World`) and `PluginManifest` are built there, with the registry as their reader.
Notes for whoever builds it:
- TS enforces nothing on one manifest beyond its field types (`oracle-2b.ts`): a plugin requiring itself, a plugin
  required twice, a precedence naming a plugin twice or itself, and empty `edition`/`attribution` are all accepted.
  The loader reports a self-requirement as a dependency cycle and an unloaded precedence name as an issue.
- The TS keeps order and duplicates in `requires` and `precedence`. Tests for that must use data a sort or a dedupe
  would change: precedence `srd52, phb, srd52`; a plugin repeated in `requires`.
- `Issue` becomes a `data class` when a slice first asserts on a list of issues.
- The TS schema accepts `kind: rules` WITH `precedence`, and `loader.ts` (`precedenceOrder`, about line 346) reports
  "only an adventure can set precedence". The sealed model cannot carry that, so **slice 13 (YAML manifests) owns
  reporting that issue**, same message.
- No default arguments: slice 13 supplies the TS schema's defaults (`requires: []`).

### Build changes (2a)

- `kotlin/build.gradle.kts`: add `kotlin("plugin.serialization") version "2.5.0" apply false`.
- `kotlin/kernel/build.gradle.kts`: apply `kotlin("plugin.serialization")`;
  `commonMain.dependencies { api("org.jetbrains.kotlinx:kotlinx-serialization-core:<V>") }`;
  `commonTest.dependencies { implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:<V>") }`.
  `<V>` is the kotlinx.serialization release built for Kotlin 2.5.0; check Maven Central, I could not verify the number.
- `kotlin/settings.gradle.kts`: `include(":testing:system-d6")`, and one line in the header comment.
- `kotlin/testing/system-d6/build.gradle.kts`: same shape as kernel's, `commonMain` depends on `api(project(":kernel"))`,
  tests add `kotlinx-serialization-json`.

### 2a files: `kernel/src/commonMain/kotlin/reroll/kernel/`

Slice 1 is a flat `reroll.kernel` package. New code goes in two subpackages so the kernel stays readable at 30 files:
`reroll.kernel.content` and `reroll.kernel.system`. One concept per file; several are one line.

**Changed slice-1 file**

- `ContentId.kt`: annotate `ContentId` with `@Serializable(with = ContentIdSerializer::class)`. `PluginId` stays
  unannotated: nothing in the domain serializes one on its own, and its generated serializer would skip `parse`.
- `ContentIdSerializer.kt` (`reroll.kernel`): `object ContentIdSerializer : KSerializer<ContentId>`, a string
  (`PrimitiveKind.STRING`, serial name `reroll.ContentId`). `deserialize` goes through `ContentId.parse` and throws
  `SerializationException("Not a content id: …")` on null.
- `Sdk.kt` (`reroll.kernel`): `val SDK_VERSION = Version(1, 0, 0)`.

**`reroll.kernel.content`**

- `ContentEntry.kt`
  ```kotlin
  interface ContentEntry {
      val id: ContentId
      val replaces: ContentId? get() = null
      /** Other entries this one names, so the loader can check they exist. */
      val references: List<ContentId> get() = emptyList()
  }
  ```
- `ContentKind.kt`
  ```kotlin
  class ContentKind<E : ContentEntry>(val idPrefix: String, val serializer: KSerializer<E>)
  ```
  Invariant: `idPrefix` matches the content id's kind pattern `[a-z][a-z-]*`, so an entry of this kind can have an id.
  (Move the `KIND` regex in `ContentId.kt` from `private` to `internal` rather than copying it.)
- `Content.kt`
  ```kotlin
  /** The run's loaded content, as a system reads it. */
  interface Content {
      /** Follows replacements. */
      fun entry(id: ContentId): ContentEntry?
      /** Highest-precedence plugin first, then by id. */
      val ids: List<ContentId>
  }
  ```

**`reroll.kernel.system`**

Markers (one file each, one line of body each). The engine holds these and never looks inside:
- `SystemState.kt`: `interface SystemState`
- `Check.kt`: `interface Check` (what a scene's check choice asks for)
- `Encounter.kt`: `interface Encounter { val id: String; val references: List<ContentId> get() = emptyList() }`.
  `id` is the adventure-local slug; not blank is the implementer's invariant.
- `SystemEffect.kt`: `interface SystemEffect { val references: List<ContentId> get() = emptyList() }`
- `SystemPredicate.kt`: `interface SystemPredicate`
- `Frame.kt`: `interface Frame` (a step the run is waiting on)
- `Resume.kt`: `interface Resume { fun answered(answer: String): Frame }`. What a decision turns into once answered.
  The engine only calls it with an answer `Decision.accepts`.
- `GameEvent.kt`: `interface GameEvent` (anything a save's log holds)
- `SystemEvent.kt`: `interface SystemEvent : GameEvent` (what a system's handlers may produce)

Values:
- `ActorId.kt`: `@Serializable @JvmInline value class ActorId(val value: String)`, `init { require(value.isNotEmpty()) }`,
  `companion { val PLAYER = ActorId("player") }`. Deliberately loose: d6 uses a foe's content id as its actor id.
- `EncounterOutcome.kt`: `@Serializable enum class EncounterOutcome { @SerialName("victory") Victory, @SerialName("defeat") Defeat, @SerialName("flee") Flee }`
- `NarrativeEvent.kt`: `@Serializable sealed interface NarrativeEvent : SystemEvent`, with nested `@Serializable @SerialName(...)` data classes:
  `CheckResolved(outcome: String)` "checkResolved", `ActorDowned(actor: ActorId)`, `ActorDefeated(actor: ActorId)`,
  `EncounterStarted(encounter: String)`, `EncounterEnded(encounter: String, outcome: EncounterOutcome = Victory)`,
  `LevelGained(actor)`, `ItemGained(actor, item: ContentId)`, `ItemLost(actor, item: ContentId)`,
  `data object GmOpportunity`, `data object PartyDefeated`. Serial names are the TS kinds, which already follow the doc's naming rule.
- `Decision.kt`
  ```kotlin
  @Serializable
  data class Decision(
      val id: String,
      val actor: ActorId,
      val prompt: String,
      val options: List<Option>,
      val resume: Resume,            // polymorphic
      val text: TextAnswer? = null,  // the player may type instead; options are suggestions
  ) {
      @Serializable data class Option(val id: String, val label: String, val hidden: Boolean = false)
      @Serializable data class TextAnswer(val label: String, val maxLength: Int)
      fun accepts(answer: String): Boolean
  }
  ```
  Invariants: `id` not empty; at least one option; option `id` and `label` not empty; option ids unique;
  `maxLength >= 1`. An empty `prompt` is allowed (TS allows it).
  `accepts(answer)`: true when an option has that id (hidden ones included), or when `text` is set and the answer is
  1..`maxLength` UTF-16 units long, equals its own `trim()`, and holds no character of Unicode category C
  (`Regex("\\p{C}")`). This is `step`'s option check plus `typedAnswer` from `turn.ts`.
- `AwaitDecision.kt`: `@Serializable @SerialName("kernel:await") data class AwaitDecision(val decision: Decision) : Frame`.
  Replaces `awaitDecision()` and `AWAIT_FRAME`.
- `SystemResult.kt`: `class SystemResult(val events: List<SystemEvent> = emptyList(), val frames: List<Frame> = emptyList())`. The first frame listed runs first.
- `CheckResult.kt`: `class CheckResult(val outcome: String, val events: List<SystemEvent> = emptyList(), val frames: List<Frame> = emptyList())`
- `EncounterOptions.kt`: `data class EncounterOptions(val canFlee: Boolean, val defeatContinues: Boolean, val standOffWins: Boolean = false)`;
  invariant `!standOffWins || canFlee` (the story only sets it when the default retreat is on offer).
- `Outcomes.kt`: `class Outcomes(val keys: List<String>, val groups: Map<String, List<String>> = emptyMap())`. Invariants,
  with the TS messages: at least one key ("must declare at least one outcome"), keys unique ("outcome keys must be unique"),
  no group named like a key, every group member is a key.
- `SystemSetting.kt`
  ```kotlin
  class SystemSetting(val id: String, val label: String, val options: List<Option>, val default: String) {
      class Option(val id: String, val label: String, val detail: String)
      /** The chosen option when it is one of this setting's, and the default otherwise. */
      fun resolve(chosen: String?): String
  }
  ```
  Invariants: at least one option, option ids unique, `default` is an option id.
- `PartyMember.kt`: `class PartyMember(val id: ActorId, val name: String, val role: Role) { enum class Role { Player, Companion } }`
- `RunSetup.kt`: `class RunSetup(val settings: Map<String, String>, val party: List<PartyMember>, val dice: Dice, val content: Content)`
- `SystemContext.kt`: `class SystemContext(val state: SystemState, val dice: Dice, val content: Content)`
- `Kind.kt`
  ```kotlin
  /** One class a system persists, with the name saves and content files know it by. */
  class Kind<T : Any>(val type: KClass<T>, val serializer: KSerializer<T>) {
      val name: String get() = serializer.descriptor.serialName
  }
  inline fun <reified T : Any> kind(): Kind<T> = Kind(T::class, serializer())
  ```
- `SystemSchema.kt`
  ```kotlin
  class SystemSchema(
      val state: Kind<out SystemState>,
      val check: Kind<out Check>,
      val encounter: Kind<out Encounter>,
      val frames: List<Kind<out Frame>> = emptyList(),
      val resumes: List<Kind<out Resume>> = emptyList(),
      val events: List<Kind<out SystemEvent>> = emptyList(),
      val effects: List<Kind<out SystemEffect>> = emptyList(),
      val predicates: List<Kind<out SystemPredicate>> = emptyList(),
  ) {
      /** Contextual serializers for state, check and encounter; polymorphic subclasses for the rest (events under GameEvent). */
      fun serializers(): SerializersModule
  }
  ```
  State, check and encounter are contextual because a run has exactly one system and content files carry no
  discriminator for them (`check: { risk: low }`). The unchecked casts live in this one function.
- `KernelSchema.kt`: `val kernelSerializers: SerializersModule`, registering `AwaitDecision` under `Frame` and each
  `NarrativeEvent` class under `GameEvent`.
- `GameSystem.kt`
  ```kotlin
  abstract class GameSystem(
      val id: PluginId,
      val version: Version,
      sdk: CaretRange,
      val outcomes: Outcomes,
      val contentKinds: Map<String, ContentKind<*>>,   // by the content folder that holds them
      val schema: SystemSchema,
      val settings: List<SystemSetting> = emptyList(),
  ) {
      abstract fun createRun(setup: RunSetup): SystemState
      abstract fun resolveCheck(check: Check, context: SystemContext): CheckResult
      abstract fun startEncounter(encounter: Encounter, context: SystemContext, options: EncounterOptions): SystemResult
      abstract fun runFrame(frame: Frame, context: SystemContext): SystemResult
      abstract fun applyEffect(effect: SystemEffect, context: SystemContext): SystemResult
      abstract fun holds(predicate: SystemPredicate, state: SystemState, content: Content): Boolean
      /** The only place system state changes. */
      abstract fun applyEvent(state: SystemState, event: SystemEvent): SystemState
      abstract fun nextDecision(state: SystemState, content: Content): Decision?
      abstract fun decidePolicy(decision: Decision, context: SystemContext): String
  }
  ```
  `init` throws `IllegalArgumentException("System $id: …")` (a broken system is a programming error, as in `defineSystem`) when:
  - `id` is `kernel` or `story` ("this id is reserved");
  - `sdk` does not accept `SDK_VERSION` ("needs SDK ^99, not 1.0.0");
  - a content folder is `assets` ("content folder \"assets\" is reserved");
  - a name in `schema.frames`, `resumes`, `events`, `effects` or `predicates` is not `"$id:" + [A-Za-z][A-Za-z0-9-]*`
    ("\"gainLuck\" must be namespaced as d6:name");
  - two different classes in the schema share a name.
  An abstract class rather than an interface plus a `defineSystem` function, so no invalid system instance can exist.
  Non-generic: a plugin casts `SystemState` to its own state in one private function. The engine only hands a system
  the state that system produced.

### 2a files: `testing/system-d6/src/commonMain/kotlin/reroll/testing/d6/`

The TS fixture ported behaviour for behaviour. Comment at the top kept: one d6, three outcomes, no turns, HP or grid.

- `Trick.kt`: `@Serializable data class Trick(override val id: ContentId, override val replaces: ContentId? = null, val name: String) : ContentEntry`
- `Foe.kt`: `… Foe(id, replaces, name: String, menace: Int, trick: ContentId? = null)`; `init { require(menace in 1..6) }`; `references = listOfNotNull(trick)`
- `D6Encounter.kt`: `@Serializable data class D6Encounter(override val id: String, val foes: List<ContentId>) : Encounter`; at least one foe; `references = foes`
- `D6Check.kt`: `@Serializable data class D6Check(val risk: Risk) : Check { enum class Risk { @SerialName("low") Low, @SerialName("high") High } }`
- `D6State.kt`: `@Serializable data class D6State(val luck: Map<ActorId, Int>) : SystemState`
- `LuckChanged.kt`: `@Serializable @SerialName("d6:luckChanged") data class LuckChanged(val actor: ActorId, val by: Int) : SystemEvent`
- `GainLuck.kt`: `@SerialName("d6:gainLuck") data class GainLuck(val amount: Int) : SystemEffect`; `init { require(amount >= 1) }`
- `HasLuck.kt`: `@SerialName("d6:hasLuck") data class HasLuck(val atLeast: Int) : SystemPredicate`; `require(atLeast >= 1)`
- `D6Frame.kt`: `sealed interface D6Frame : Frame` with
  `@SerialName("d6:round") data class Round(val encounter: String, val remaining: List<ContentId>)` and
  `@SerialName("d6:payCost") data class PayCost(val encounter: String, val remaining: List<ContentId>, val cost: Cost)`;
  `enum class Cost { @SerialName("spendLuck") SpendLuck, @SerialName("takeTime") TakeTime }`
- `ChooseCost.kt`: `@SerialName("d6:chooseCost") data class ChooseCost(val encounter: String, val remaining: List<ContentId>) : Resume`;
  `answered("spendLuck"|"takeTime")` returns the `PayCost`; anything else throws.
- `D6System.kt`: `object D6System : GameSystem(id = d6, version = 1.0.0, sdk = ^1, outcomes = Outcomes(listOf("hit","mixed","miss"), mapOf("notMiss" to listOf("hit","mixed"))), contentKinds = mapOf("tricks" to …, "foes" to …), schema = …)`
  with the nine functions exactly as `tests/fixtures/system-d6/index.ts` has them (`createRun`: `dice.below(3)` per party
  member in order; `resolveCheck`: `roll(6)` minus 1 on high risk, 5+ hit, 3+ mixed, else miss plus `GmOpportunity`;
  `Round`: no foe left ends the encounter, 5+ defeats the first foe, 3-4 awaits the cost decision
  `d6:cost:<encounter>:<foe>`, else `GmOpportunity` and the same round again; `PayCost`; `applyEvent` only reacts to
  `LuckChanged`; `nextDecision` null; `decidePolicy` first option).

### 2b files: `kernel/src/commonMain/kotlin/reroll/kernel/`

- `Issue.kt` (`reroll.kernel`): `data class Issue(val plugin: String, val file: String?, val message: String)`;
  `toString()` is `formatIssue`: `[plugin] file: message`, or `[plugin] message` with no file. `plugin` is a `String`,
  not a `PluginId`: a scan reports problems under a folder name that may not be a valid id.
- `plugin/Distribution.kt`: `enum class Distribution { Shipped, Private }`
- `plugin/PluginRequirement.kt`: `data class PluginRequirement(val plugin: PluginId, val version: CaretRange)`
- `plugin/SystemRequirement.kt`: `data class SystemRequirement(val system: PluginId, val version: CaretRange)`,
  `toString() = "$system@$version"`, `companion { fun parse(text: String): SystemRequirement? }` splitting at the last `@`.
- `plugin/PluginKind.kt`
  ```kotlin
  sealed interface PluginKind {
      data class Rules(val system: SystemRequirement) : PluginKind
      /** [precedence]: plugins whose entries win in this adventure's runs, highest first. */
      data class Adventure(val system: SystemRequirement, val precedence: List<PluginId> = emptyList()) : PluginKind
      data object World : PluginKind
  }
  ```
- `plugin/PluginManifest.kt`
  ```kotlin
  data class PluginManifest(
      val id: PluginId, val version: Version, val sdk: CaretRange, val kind: PluginKind,
      val distribution: Distribution, val requires: List<PluginRequirement> = emptyList(),
      val edition: String? = null, val attribution: String? = null,
  )
  ```
  No `init`: every field's type already refuses bad values, and what zod's strict objects refused (a world plugin with a
  `system`, a `precedence` outside an adventure) cannot be written down. No annotations (0.2).
- `CaretRange` (slice 1) gains `equals`/`hashCode` over its parts, so two manifests read from the same text are equal.

### Deliberately NOT ported from the TS kernel in slice 2

| TS | Why not |
|---|---|
| `own()` | Guards against `Object.prototype` keys. A Kotlin `Map` has no such keys. |
| `zodIssues` | Zod-specific. Adapters build `Issue`s from decoding failures. |
| `JsonObject`, `FrameSchema`, `DecisionSchema`, `GameEventSchema`, `NamespacedEvent`, `isNarrativeEvent`, `isNamespacedEvent` | Replaced by types (0.1). |
| `GameState`, `StoryState`, `CompanionProfile`, engine events, `Input` | Move to `story` and `run` (0.3), slices 5 and 10. `rng.world`, `personality`/`goal`/`secret`/`loyalty` and other "saves from before #…" fields are dropped for good (clean break). |
| `Storage`, `StorageEntry` | Not a kernel concern (0.3). |
| `checkSchema`, `stateSchema`, `eventSchemas`, `encounterKind`, `storyEffect`, `storyPredicate`, `frameHandler`, `contentKind` helper | Replaced by `SystemSchema` and the system's own classes. |
| `SystemContext.contentIds`/`RunSetup.contentIds` beside `content` | One `Content` value instead of two closures repeated in three types. |
| `Asked`, `Question`, `Answer`, `REPLAY_FRAME`, `SystemContext.ask` | Slice 17, with the loop that catches it. d6 never asks. |
| `Decision.revisable`, `Decision.policy`, `SystemSetting.undo`/`variant`, `tactical` | Each arrives with its first user (undo in the session layer, policy in slice 11 or a D&D slice, the bot). All are defaulted fields, so adding them breaks nothing. |
| `rests`, `sceneActions`, `sceneEntered`, `RestOption`, `SceneAction`, `SceneHere` | Slice 18. |
| `ContentEntry.playsAs`/`reprint`/`library`, `ContentKind.derive`/`lore`/`keys`, `setting` | D&D content concerns, slice 19 or later. The d6 fixtures use none. |
| `precedence`, `edition` hooks | Slice 9, where precedence is computed. |
| `world.ts` (`WORLD_KINDS`, `WorldEntry`, `Ruling`, `worldClashes`, `isLore`) | Not on the path to either milestone. Unsliced backlog. |
| `ImportKind`, `ImportSource`, `ParsedImport`, `ImportVerification`, `htmlParsers`, `libraryKind`, `lint` | Tooling, not play. They should never return to the game seam; a tools module can define its own. |
| `Object.freeze` | Kotlin values are immutable by construction (`val`, read-only collections). |

### TS concepts whose shape changed

| Concept | TS | Kotlin | Why |
|---|---|---|---|
| Frame | `{kind, payload}` | marker `Frame`, plugin classes | 0.1 |
| System event | `{kind: "id:name", payload}` | marker `SystemEvent`, plugin classes | 0.1 |
| Handlers | records of named handlers | one function per concept, `when` in the plugin | Dispatch by type; no unknown-name error path |
| Decision resume | a frame, `answer` spliced into its payload | `Resume.answered(answer): Frame` | A typed object can't have a field spliced in |
| `encounterEnded.outcome` | optional, absent means won | required, default `Victory` | The absence was save compatibility |
| `clueRevealed` | a narrative event | a `StoryEvent` (slice 5) | Only the story emits it; no system reads it (grep of D&D core finds none) |
| `itemGained.item` | string | `ContentId` | Reference by id |
| `references` | closure beside the schema | property on the entry, effect, encounter | Zod schemas can't carry methods; a class can |
| Manifest | one object with optional `system`/`precedence` | `PluginManifest` + sealed `PluginKind` | Illegal combinations unrepresentable. Note: TS accepts `precedence` on a rules manifest and the loader reports it later; the YAML adapter reports it instead, same message |
| Version strings | `string` + regex | `Version`, `CaretRange` | Slice 1 types |
| `defineSystem` | function returning a frozen object | `GameSystem` constructor | Cannot be built invalid |
| Option ids | may repeat | unique | An answer must name one option. A tightening: if the D&D port trips on it, that is a real ambiguity to fix there |
| Actor ids | `string` | `ActorId` | Not blank by construction |

---

## 3. Slice 2 tests

`commonTest`, `kotlin.test`, slice-1 style (tables of inputs, one behaviour per test). Json in tests is
`Json { serializersModule = kernelSerializers + system.schema.serializers(); classDiscriminator = "kind" }`.

### 2a, kernel

| Test | Pins down | Oracle |
|---|---|---|
| `ContentIdSerializerTest.readsAndWritesTheTextForm` | `"srd52:spell/fire-bolt"` decodes to the parsed id and encodes back to the same JSON string | `ContentIdSchema` regex; slice-1 parse table |
| `…rejectsWhatIsNotAContentId` | table: `"srd52:monster"`, `"SRD52:monster/goblin"`, `"srd52:monster/gob/lin"`, `""`, `5`, `null` each fail to decode | slice-1 malformed table (taken from the TS regex) |
| `ContentKindTest.refusesAPrefixNoContentIdCouldCarry` | `""`, `"Foe"`, `"1foe"`, `"foe/x"`, `"foe x"` throw; for `"monster-family"` an id with that kind builds | `ContentIdSchema` kind part |
| `ActorIdTest.anEmptyActorCannotBeDecoded` | `""` fails through JSON too, not only through the constructor | `DecisionSchema` `actor: min(1)`; `oracle.ts` "decision empty actor false" |
| `DecisionTest.refuses a decision nobody could answer` | table: no options, empty id, empty option id, empty option label, `maxLength` 0, duplicate option ids | `oracle.ts` decision rows (all `false`), except duplicates, which is the stated new rule |
| `…allowsAnEmptyPrompt` | builds | `oracle.ts` "decision empty prompt true" |
| `…acceptsAnyListedOptionEvenAHiddenOne` | `accepts("a")` true for a hidden option, `accepts("zzz")` false with no `text` | `step` in `turn.ts` (`options.some`), comment on `hidden` |
| `…acceptsTypedTextOnlyWhenItIsCleanAndShortEnough` | with `maxLength` 5: `"Ann"`, `"A n"`, `"Ünï"` true; `""`, `"Annabel"`, `" Ann"`, `"Ann "`, `"A\tn"`, `"A\u0000n"`, `"A​n"`, three emoji (6 UTF-16 units) false; with no `text`, `"Ann"` false | `oracle.ts` "typed" rows, output of TS `typedAnswer` |
| `EncounterOptionsTest.aStandOffNeedsAWayOut` | `(canFlee = false, standOffWins = true)` throws | `runApplyEffects` in `story/runtime.ts`: `standOffWins` only when `canFlee` |
| `OutcomesTest.refuses bad outcome sets` | table: no keys; `["a","a"]`; group `a` beside key `a`; group `g` of unknown `b` | `tests/system.test.ts` rows 4-7 |
| `SystemSettingTest.fallsBackToTheDefault` | `resolve("hard")` is `hard`; `resolve("nonsense")` and `resolve(null)` are the default | `resolveSettings` in `turn.ts` |
| `…refusesADefaultThatIsNotAnOption` | throws; also duplicate option ids, no options | stated invariant (TS trusts the plugin here) |
| `GameSystemTest.refusesABrokenSystem` | table over a stub system: sdk `^99` ("needs SDK"); folder `assets` ("reserved"); effect kind `gainLuck` ("namespaced"); predicate kind `hasLuck`; frame kind `round`; event kind `other:thing`; kind `d6:1x`, `d6:x:y`, `d6:luck_changed`; id `kernel` and `story` ("reserved"); two classes named `d6:round` | `tests/system.test.ts` rows 3, 8, 9, 10; `oracle.ts` "event" rows for the name pattern; `RESERVED_IDS` in `system.ts` |
| `…acceptsTheSameClassAsFrameAndResume` | one class listed in both lists is not a duplicate | stated rule (a plugin may make a frame its own resume) |

Rows 1 and 2 of `tests/system.test.ts` ("an invalid id", "a bad version") have no Kotlin test: `PluginId` and `Version`
make them uncompilable, and slice 1 tests those parsers.

### 2a, `:testing:system-d6`

Dice are `SeededDice(RngState.fromSeed(seed))`. Every expected value below is the TS fixture's output from
`oracle-d6.ts`; the Kotlin dice are the same generator, so the numbers must match.

| Test | Pins down | Oracle values |
|---|---|---|
| `D6SystemTest.isAValidSystem` | constructing `D6System` does not throw, so its schema names pass the kernel's rules | `tests/system.test.ts` "accepts a valid system" |
| `starts each party member with luck from the dice` | party `player, companion-1..3`: seed `oracle:world` gives luck 1, 1, 2, 0; seed `seed-2:world` gives 2, 1, 1, 1 | "createRun" lines |
| `resolves a checks outcome from one die` | seeds `check-0`..`check-11`, low risk: mixed, mixed, hit, hit, mixed, hit, mixed, mixed, miss, miss, hit, mixed; high risk: miss, miss, hit, hit, miss, hit, miss, mixed, miss, miss, mixed, miss; every miss carries `GmOpportunity` and nothing else does | "check low"/"check high" lines |
| `starts an encounter with a round against every foe` | `EncounterStarted("roadside")` and `Round("roadside", both foes)` | "start" line |
| `aRoundDefeatsAsksOrStalls` | seeds `round-0`..`round-11` against foes x, y: seeds 1, 2, 3, 5, 7, 11 give `ActorDefeated(x)` and `Round(e, [y])`; seeds 0, 9 give one `AwaitDecision` whose decision id is `d6:cost:e:a:foe/x`, actor the player, options `spendLuck`, `takeTime`; seeds 4, 6, 8, 10 give `GmOpportunity` and the same round | "round N" lines |
| `aRoundWithNoFoesEndsTheEncounterAsWon` | `EncounterEnded("e", Victory)` and no frames | "round empty" (TS: no outcome means won) |
| `paying with luck defeats the foe` | `LuckChanged(player, -1)`, `ActorDefeated(x)`, `Round(e, [y])` | "pay spend" |
| `taking time fights the same round again` | no events, `Round(e, [x, y])`; and spending luck with no foe left gives `Round(e, [])` with no events | "pay time", "pay spend none" |
| `the cost decision resumes into paying it` | the awaited decision's `resume.answered("spendLuck")` is `PayCost(e, [x, y], SpendLuck)`; `answered("nonsense")` throws | TS resume frame `d6:payCost` plus `CostSchema`'s enum |
| `onlyLuckChangesChangeState` | luck 1 and by -1 gives 0; an unknown actor starts from 0; `GmOpportunity` returns the same state | "apply" line |
| `gainingLuckIsAnEventNotAStateChange` | `GainLuck(2)` gives `LuckChanged(player, 2)`; `GainLuck(0)` cannot be built | "effect" lines |
| `has luck compares the players luck` | atLeast 1 with luck 1 true; atLeast 2 false; no luck entry false | "pred" line |
| `aFoesMenaceIsADieFace` | menace 0 and 7 throw; a foe's `references` is its trick, or empty | `FoeSchema` `min(1).max(6)`, `references` in the TS fixture |
| `an encounter needs a foe` | empty `foes` throws | `EncounterSchema` `min(1)` |
| `everythingTheSystemEmitsSurvivesItsOwnSchema` | every frame and event produced by the tests above (collected through one helper), plus a `D6State`, encodes to JSON and decodes to an equal value; the await frame's JSON has `"kind":"kernel:await"` and its resume `"kind":"d6:chooseCost"` | invariant from design doc 6.2: a game can be saved at any moment. Fails when a class is missing from `SystemSchema` or lacks `@SerialName` |
| `readsACheckAndAnEncounterWithoutADiscriminator` | `{"risk":"low"}` decodes as the run's `Check`; `{"id":"roadside","foes":["d6-base:foe/goblin","goblin-ambush:foe/chief"]}` as its `Encounter`; `{"risk":"medium"}` fails | the shapes in `tests/fixtures/adventures/goblin-ambush/{scenes,encounters}.yaml`; `CheckSchema`'s enum |

### 2b, kernel

| Test | Pins down | Oracle |
|---|---|---|
| `SystemRequirementTest.splitsSystemFromRange` | `"d6@^1"` is system `d6` whose range accepts 1.4.0 and not 2.0.0; `"dnd5.5e@^1.2.3"` prints back unchanged | `oracle.ts` "sysreq" OK rows; `satisfiesCaret` |
| `…rejectsMalformedRequirements` | `"d6@1"`, `"d6"`, `"@^1"`, `"D6@^1"`, `"d6@^1.2.3.4"`, `"d6@^"`, `"a@b@^1"`, `"d6 @^1"`, `"d6@^1 "` all null | `oracle.ts` "sysreq" REJECT rows |
| `IssueTest.printsPluginFileAndMessage` | `[p] f.yaml: m`, and `[p] m` without a file | `oracle.ts` last-but-two line, output of TS `formatIssue` |
| `CaretRangeTest.rangesReadFromTheSameTextAreEqual` | `parse("^1.2") == parse("^1.2")`, and differs from `^1.2.0` and `^1` | needed for manifest equality; slice 1 left `CaretRange` with identity equality |

`PluginManifest`, `PluginKind`, `PluginRequirement` and `Distribution` get no test of their own: they have no behaviour,
and a test would only read back constructor arguments. Their trust-boundary table belongs to the adapter that builds
them from untrusted YAML (slice 13); the oracle rows are in section 5 so that slice need not rediscover them.

---

## 4. Open questions

None that block. Defaults chosen, any of which the owner can overrule cheaply before the named slice:

1. **No `sdk` Gradle module for now.** In Kotlin a module cannot re-export selectively; `sdk` would be an empty module
   with `api(project(":kernel"))`. Plugins depend on `:kernel` directly, which already hides `story` and `run` from them.
   `settings.gradle.kts` lists `sdk`, so this is a deviation: add it only when there is something in the kernel a plugin
   must not see.
2. **`@Serializable` in the domain, core artifact only** (0.2). If the owner would rather keep the domain free of it,
   the cost is hand-written codecs for every persisted class, and 2a's `Kind`/`SystemSchema` become codec interfaces.
3. **Blocking ports** (0.3).
4. **Data-plugin YAML keeps its shape** (0.3).
5. **Option ids must be unique in a decision** (tightening over TS).

---

## 5. Appendix: manifest oracle rows for slice 13

Output of `PluginManifestSchema.safeParse` (`oracle.ts`), with base
`{id: srd52, kind: rules, version: 1.0.0, sdk: ^1, system: dnd5.5e@^1, distribution: shipped}`:

| Input | TS result |
|---|---|
| base | accepted, `requires` defaults to `[]` |
| adventure with `precedence`, `requires: [{plugin: srd52, version: ^1.2}]`, `edition`, `attribution` | accepted |
| rules with `precedence` | accepted by the schema; the loader reports "only an adventure can set precedence" |
| world without `system` | accepted |
| world with `system` | rejected: unrecognized key "system" |
| world with `precedence` | rejected: unrecognized key "precedence" |
| rules without `system` | rejected at `system` |
| `id: Srd` | rejected at `id` |
| `version: "1.0"` | rejected: "must be x.y.z" |
| `sdk: "1"` | rejected: "must be a caret range such as ^1" |
| `distribution: public` | rejected |
| `kind: system` | rejected |
| unknown key `extra` | rejected |
| `requires[0].version: 1.0.0` | rejected at `requires.0.version` |
| a plugin requiring itself; the same plugin required twice; a precedence naming one plugin twice; `edition: ""` | all accepted (the loader's cycle check catches the first) |

Not checked in this design: the kotlinx.serialization version number for Kotlin 2.5.0, whether a KMP YAML library fits
(slice 13 decides), and the D&D core, so slices 19-26 are an outline only.

---

## 6. Slice 4 in detail

Module `story` (`kotlin/story`, package `com.yonatankarp.reroll.story`), `api(project(":kernel"))` and nothing else.
Oracle for every verdict and message below: `/private/tmp/claude-501/s/881077021664/scratchpad/oracle-story.ts`,
which runs the exported `StoryEffectSchema`, `ConditionSchema` and `validateAdventure` of `engine/story/adventure.ts`
(with the d6 fixture system) over the same inputs the Kotlin tests use.

### The scoping rule, as applied

A type or field is in this slice only if (a) a construction rule on it can be broken by a test here, or (b) main code
in this slice reads it, or (c) a type kept under (a) or (b) cannot exist without it. Applied to the zod schemas alone,
that leaves ids and a handful of `require`s, with every reference field (`goto.scene`, `npc.knows`, …) unread. So the
slice pulls in ONE piece of slice 6, **the unknown-slug check** (`need(...)` in `validateAdventure`, lines 395-515 and
569-580, 629), because it is the smallest reader of the model's references, which are most of what the model is. It is
the check inside the factory `Adventure.of`. Everything else of slice 6 stays there (duplicate ids across the adventure,
reachability, a reachable ending, outcome coverage, content references, turning findings into `Issue`s with a file).

Two rules that the TS checks in `validateAdventure` but that concern ONE entity move into that entity's constructor,
since a value must not be buildable invalid: a clock threshold above the clock's max (lines 560-568) and two choices of
one scene sharing an id (lines 592-601). Same verdicts as TS, raised earlier.

Typed ids: a slug that names a scene is a `SceneId`, a clock a `ClockId`, and so on, each a one-line value class over
`Slug`. It is cheap, and it makes "looked the clock up among the scenes" a compile error in the unknown-slug check,
the one place where six kinds of slug meet.

### Files (`story/src/commonMain/kotlin/com/yonatankarp/reroll/story/`)

| File | Type and fields | Rules, with their TS source |
|---|---|---|
| `Slug.kt` | value class `Slug` (private constructor, `parse`, `toString`) | `[a-z0-9][a-z0-9-]*` (`SlugSchema`, line 8) |
| `SceneId.kt`, `ClockId.kt`, `NpcId.kt`, `SecretId.kt`, `ResourceId.kt` | value class over `Slug`, `toString` | none of their own; they keep kinds apart |
| `ChoiceId.kt` | value class `ChoiceId` (private constructor, `parse`, `toString` for the scene's refusal) | a slug that is not all digits (`ChoiceIdSchema`, line 108) |
| `Condition.kt` | sealed `Condition`; sealed `Condition.Leaf`; leaves `Clock(clock)`, `Resource(resource)`, `Attitude(npc)`, `Visited(scene, atLeast)`; `AllOf(leaves)`, `AnyOf(leaves)` | `Visited.atLeast >= 1` (line 51); `all`/`any` hold at least one leaf (lines 70-71) and only leaves (by type: `List<Leaf>`) |
| `StoryEffect.kt` | sealed `StoryEffect`: `Goto(scene)`, `AdvanceClock(clock, by)`, `AdjustAttitude(npc)`, `AdjustResource(resource)`, `StartEncounter(encounter: EncounterId)`, `Reveal(secret)` | `AdvanceClock.by >= 1` (line 85) |
| `Effects.kt` | `Effects(all: List<StoryEffect>)`, stored as a copy | not empty: every `z.array(StoryEffectSchema).min(1)` (lines 116, 146-148, 169, 198) |
| `Choice.kt` | `Choice(id: ChoiceId?, condition: Condition?, effects: Effects)` (the direct choice) | none of its own |
| `Scene.kt` | `Scene(id, choices)`, copy | choices that have ids have different ones; the refusal names the first id met again, `Scene hall: duplicate choice id "a"` (`validateAdventure` 592-601) |
| `Npc.kt` | `Npc(id, knows: List<SecretId>)`, copy | none of its own |
| `ClockThreshold.kt` | `ClockThreshold(value, effects)` | `value >= 1` (line 168) |
| `Clock.kt` | `Clock(id, max, thresholds)`, copy | `max >= 1` (line 164); no threshold above `max` (`validateAdventure` 560-568) |
| `Secret.kt` | `Secret(id, clueScenes: List<SceneId>)`, copy | at least two clues (line 188); two clues may share a scene |
| `VariantOption.kt` | `VariantOption(weight, effects)` | `weight >= 1` (line 197) |
| `Variant.kt` | `Variant(options)`, copy | at least two options (line 201) |
| `Beat.kt` | `Beat(scene, condition: Condition?, weight)` | `weight >= 1` (line 208) |
| `EncounterOutcomes.kt` | `EncounterOutcomes(encounter: EncounterId, onVictory, onDefeat, onFlee: Effects?)` | none of its own (each list's `min(1)` is `Effects`) |
| `Adventure.kt` | `Adventure`, private constructor, private copies of `startScene, resources: Map<ResourceId, Int>, scenes, npcs, clocks, secrets, variants, beats, encounters`; `companion fun of(the same nine): AdventureResult` | Referential integrity is the aggregate's own invariant: an `Adventure` exists only if every reference resolves. `of` returns ALL findings, once per use, in the order TS reports them: clock thresholds, variant options, encounter outcomes (victory, defeat, flee), what NPCs know, clue scenes, beats (scene, then condition), scenes (per choice: condition, then effects), start scene. No resource starts below 0 (line 217), which throws like any part's own rule |
| `AdventureResult.kt` | sealed: `Built(adventure)`, `Refused(findings: List<UnknownReference>)`, internal constructors | `Refused` is never empty |
| `UnknownReference.kt` | `data class UnknownReference(reference: Reference, from: ReferenceOrigin)` | typed, not text: the slice that reports issues renders it and attaches a file |
| `Reference.kt` | sealed data: `Scene(SceneId)`, `Clock(ClockId)`, `Npc(NpcId)`, `Resource(ResourceId)`, `Encounter(EncounterId)`, `Secret(SecretId)` | the kind of thing named and its typed id (TS `need(..., label)`) |
| `ReferenceOrigin.kt` | sealed data: `InClock(clock)`, `InVariant`, `AfterEncounter(encounter)`, `KnownBy(npc)`, `ClueOf(secret)`, `InBeat`, `InScene(scene)`, `StartScene` | where the name stands, as closely as the model can say (TS gives only the file); variants and beats have no ids yet |

No defaults anywhere (`by`, `atLeast`, `weight` default to 1 in zod): the content adapter (slice 14) supplies them,
as slice 13 does for the manifest.

### Deliberate differences from the TS

- `StartEncounter.encounter` is the kernel's `EncounterId` (not blank), not a slug: TS refuses `Road Side` in the
  effect (`SlugSchema`) while letting the system's encounter have that id. Looser; pinned by a test row.
- Clock threshold above max and duplicate choice ids are constructor failures, not reported issues. Slice 6/14 turn a
  failed construction into an `Issue`.
- Numbers are `Int`; zod's `int()` takes any safe integer. Tighter, the adapter's to report.
- An `all` inside an `all` cannot be written (TS refuses it at parse).
- Findings are typed (`UnknownReference`), not TS's text with a file name; rendering and the file are slice 6/13.
- `NpcId` has no `toString`: nothing prints one yet.

### Deferred, with the slice that reads it

| Not built | TS rule that goes with it | Slice |
|---|---|---|
| `Condition.Flag(flag, is)`, `FlagId`, `StoryEffect.SetFlag(flag, value)` | slugs; defaults `true` | 5 (`holds`) and 7 (effects): flags are never declared, so nothing here reads them |
| `Bounds` on `Clock`/`Resource`/`Attitude` conditions | "needs atLeast or atMost" (lines 22-24); best as sealed `AtLeast`/`AtMost`/`Between`, which makes the rule unwritable; a REQUIRED constructor argument of each of the three | 5 (`holds`, TS `inBounds`) |
| `Condition.System(predicate)`, `StoryEffect.System(effect)` | the kernel's `SystemPredicate`/`SystemEffect`; no rule in the story | 5 and 7 |
| `by` of `AdjustAttitude`/`AdjustResource` | an integer | 7 |
| The check choice (`check`, `results` by outcome or group name); `Choice` becomes sealed `Direct`/`Check` | each result's effects `min(1)` (already `Effects`); its results' references join `unknownReferences` | 6 (outcome coverage, with `Outcomes.pick`), `check` read in 8 |
| Choice `label`; scene `text`, `title`; `textVariants` (`when`, `text`) | `min(1)` each; a text variant's condition joins `unknownReferences` when it arrives | 7 (the scene decision) |
| Scene `art` and `AssetPath` | `assets/…`, no `\` or `:`, no `.`/`..` segment (lines 12-20) | 6 (missing asset) |
| Scene `ambience`, `rest` | enum `AMBIENCES`; default `true` | `rest`: 18 (rests); `ambience`: unsliced, after milestone B (§1) |
| `Npc.name`, `pronouns`, `motive` (`min(1)`), `attitude` (default 0), `statsId` | | 5 (`initialStory` reads attitude), 6 (`statsId` is a content reference), 8 (companions) |
| `Clock.label` | `min(1)` | unsliced, after milestone B (§1) |
| `Faction` (`id`, `name`, `goal`, `clocks`) | `min(1)` texts; the engine only ever reads its clocks, so `Adventure` holds the clocks | 6 (`id`, `clocks`: duplicate faction ids); `name`, `goal`: unsliced, after milestone B (§1) |
| `Secret.truth`, `spoilerTerms`, clue `text` | `min(1)` each | 7 (reveal, showing secrets) |
| Ids of `Variant`, its options, `Beat` | slugs | 6 (duplicates), 8 (a beat fires once), 10 (variants at run start) |
| Adventure `title`, `levels`, `blurb`, `setting` | `min(1)`; `setting` a slug | `title`: 10; `setting`: 19; `levels`, `blurb`: unsliced, after milestone B (§1) |
| Adventure `party` | size 1 to 8, at least one companion, companions >= size - 1 against `DEFAULT_PARTY_SIZE`/`DEFAULT_COMPANIONS` | 8 (`rollCompanions` owns those defaults) |
| The system's `Encounter` object beside its outcomes; `EncounterOutcome` | | 8 |

### Tests (`story/src/commonTest/…/story/`), each expected value from `oracle-story.ts` unless said otherwise

A verdict table maps each input to null (TS accepts, Kotlin builds) or to the exact text of Kotlin's refusal (TS
rejects). The verdict is the oracle's; the wording is Kotlin's own, pinned because an adapter will show it to
whoever wrote the content. `Fixtures.kt` holds the builders and `refusal { }`.

| Test | Pins down | Oracle rows |
|---|---|---|
| `SlugTest.reads lowercase words with dashes` / `refuses anything else` | 12 accepted texts print back unchanged (a, z, 0 and 9 each first and later); 18 refused | "slug" rows |
| `ChoiceIdTest.a choice id is a slug that is not a number` | verdict table of 19 texts (digits first only, last only, all; 0 and 9; 20 digits, too long for a `Long`, still a number) | "choiceId" rows |
| `ConditionTest.a scene is visited at least once` | atLeast -1, 0, 1, 2 | "visited" rows |
| `ConditionTest.all and any need a leaf`, `…KeepTheirLeavesWhenTheCallersListChanges` | empty refused, one leaf accepted; copies | "all/any" rows |
| `StoryEffectTest.a clock only runs forward` | by -1, 0, 1, 2 | "by" rows |
| `EffectsTest.needs an effect`, `keeps its effects in order when the callers list changes` | empty refused; copy, in the order given | "direct choice []", "clock threshold no effects", "variant option no effects", "on… []" rows |
| `SceneTest.two choices cannot share an id` | duplicate first/middle/last refused with the duplicated id in the message, and the first one met again when two repeat; distinct, and several id-less choices, accepted | "choices" rows |
| `SceneTest.keeps its choices when the callers list changes` | copy | |
| `ClockTest.a clock has at least one step`, `a threshold is a step the clock can reach`, `keepsItsThresholds…` | max -1..2; threshold -1, 0, 1, 3, 4 of max 3; an unreachable one first/middle/last; copy | "clock" rows |
| `SecretTest.needs two clues`, `keepsItsClueScenes…` | 0, 1 refused; 2 in one scene and 3 accepted; copy | "secret clues" rows |
| `VariantTest.needs two options`, `an options weight is positive`, `keepsItsOptions…` | 0, 1, 2, 3 options; weight -1..2; copy | "variant" rows |
| `BeatTest.a beats weight is positive` | weight -1..2 | "beat weight" rows |
| `NpcTest.keeps what it knows when the callers list changes` | copy | |
| `AdventureTest.no resource starts below nothing` | -1 first/middle/last refused; 0 accepted | "resources" rows |
| `AdventureTest.an adventure that names only what it declares is built` | every known name of every kind, first, middle and last of its list (one a resource that starts at 0), in an effect and in a condition: `Built` | "every known name …" rows |
| `AdventureUnknownNamesTest.a name of another kind is unknown` | each kind asked for a name only another kind knows, in effects, in `all`, in `any`, and as a bare leaf | "names of other kinds" rows |
| `AdventureTest.findsEveryUnknownNameInTheOrderTypeScriptDoes` | 35 findings with their origins, from every place a name can stand, first/middle/last in each list, three repeated; a beat whose scene is known and whose condition is not | "everywhere" row (kind, id, order); origins from the test data |
| `AdventureUnknownNamesTest.an encounter is known by its exact id` | `Rats` declared, `rats` started: unknown | "encounter ids differ by case" row |
| `AdventureTest.anEncounterIdNeedNotBeASlug` | the deliberate loosening | "encounter id not a slug" rows (TS refuses the effect) |

No test for `Adventure`'s copies: it exposes nothing yet, so a copy cannot be told from the caller's list. The first
slice that reads an adventure (5, `initialStory`) adds that test.

### Mutation pass

`/private/tmp/claude-501/s/881077021664/scratchpad/mutate-story.py`: every `require`, bound, regex part, copy, loop
and `none` in the module; result recorded in the commit report.

Result after the validator's round (factory, typed findings): 362 mutants, 351 killed by a failing test, none failed
to compile, 11 survivors, all equivalent today:
- 8: dropping one of `Adventure`'s copies (`.toList()`/`.toMap()`). The adventure exposes nothing yet, so nothing can
  observe whose list it holds; the first slice that reads an adventure adds the test.
- 3: comparing scene, clock or secret ids ignoring case. A `Slug` holds no uppercase letter, so the two compares
  agree. (The same mutant on encounter ids, which are free text, is killed.)

---

## 7. Slice 5 in detail

The story's state aggregate and its events, in module `story` (still `api(project(":kernel"))` and nothing else).
Oracle for every expected value: `/private/tmp/claude-501/s/881077021664/scratchpad/oracle-story5.ts` (output kept in
`oracle-story5.out`), which folds the same events through the TS `applyEvent` (`engine/run/turn.ts`), evaluates the
same conditions with `evaluateCondition` and builds the opening with `initialStory` (`engine/story/runtime.ts`), and
runs `validateAdventure` over flag conditions.

### Decisions

- **An event carries the new value, never the change.** `ClockAdvanced`, `AttitudeAdjusted` and `ResourceAdjusted`
  hold the value the thing now has, exactly what the TS reducer stores (`turn.ts` 107-130). The clock's max, the
  floor at 0 and the old value plus `by` are worked out by whoever emits the event (slice 7, `runApplyEffects`), so a
  rules change can never rewrite what a save says happened and the fold does no arithmetic on rules.
- **`apply` never refuses, as the TS reducer never does.** It writes what the event says: a clock, NPC or resource
  the adventure never declared gets the value; a clock "advanced" to less than it had is set to that; a second
  ending replaces the first; events after the ending still fold. The state holds no adventure to judge by, and a
  save's log is history, not a request. Pinned by rows from the oracle.
- **What an event alone can know to be wrong, it refuses to be built with** (deliberately tighter than the TS
  schema, which takes any integer): a resource adjusted to below 0 (the party can't owe: `AdventureInfoSchema`
  `min(0)` and `Math.max(0, …)` in `runApplyEffects`, `runtime.ts` 462-470) and a clock advanced to below 1 (it starts
  at 0 and `by` is `min(1)`, `runtime.ts` 398-399). So no fold can put a resource below 0 or a clock below 0, the two
  things the opening state guarantees.
- **The state answers questions; it shows no collection.** `visits(scene)`, `flag(flag)`, `clock(clock)`,
  `attitude(npc)`, `resource(resource)` give the TS reads of `evaluateLeaf` (`own(…) ?? 0`, `?? false`). So "a clock
  that never moved is at 0" lives in one place, and the opening need not list every clock at 0 as `initialStory`
  does: nothing can tell the difference.
- **`Adventure.begin()` instead of accessors.** The plan said "the first accessors on `Adventure`". The opening
  needs each NPC's attitude and the resources; giving them out would make two public lists whose only reader is one
  function. `begin()` builds the opening inside the adventure, which keeps everything private, and the
  defensive-copy test is restored through it. `StoryState`'s opening constructor is `internal`, its full one private.
- **Bounds are sealed** (`AtLeast`, `AtMost`, `Between`), a required constructor argument of the clock, resource and
  attitude conditions, so "needs atLeast or atMost" (`adventure.ts` 22-24) cannot be written. `Between(5, 3)` builds
  and never holds, as in TS (oracle row "5..3").
- **Not value-equal yet.** Nothing in this slice compares a `Condition`, `StoryEffect`, `Effects`, `Bounds` or
  `StoryEvent`, so they stay plain classes; slice 7 (frames hold effects) makes them data classes.

### Files (`story/src/commonMain/kotlin/com/yonatankarp/reroll/story/`)

| File | Type and fields | Rules and behaviour, with the TS source |
|---|---|---|
| `FlagId.kt` (new) | value class over `Slug` | keeps flags apart from other slugs (`flag: SlugSchema`) |
| `Bounds.kt` (new) | sealed `Bounds`: `AtLeast(least)`, `AtMost(most)`, `Between(least, most)`; `allows(value)` | both ends inclusive (`inBounds`, `runtime.ts` 119-131) |
| `Condition.kt` (changed) | `holds(story)` on every condition; new leaf `Flag(flag, expected)`; `Clock`, `Resource`, `Attitude` gain a required `bounds` | `evaluateLeaf`/`evaluateCondition` (`runtime.ts` 133-173): flag unset reads false; clock, resource, attitude unset read 0; visited is `>= atLeast`; `AllOf` every leaf, `AnyOf` some leaf |
| `Npc.kt` (changed) | gains `attitude: Int` | where the NPC's attitude starts (`NpcSchema.attitude`; the default 0 is the adapter's) |
| `EndReason.kt` (new) | enum `Ending`, `DeadEnd`, `Defeat` | `adventureEnded.reason` |
| `StoryEvent.kt` (new) | sealed: `SceneEntered(scene)`, `FlagSet(flag, value)`, `ClockAdvanced(clock, value)`, `AttitudeAdjusted(npc, value)`, `ResourceAdjusted(resource, value)`, `AdventureEnded(reason)` | `ENGINE_EVENTS` in `kernel/events.ts`; `ClockAdvanced.value >= 1`, `ResourceAdjusted.value >= 0` (above) |
| `StoryState.kt` (new) | `scene: SceneId?`, `ended: EndReason?`, private maps of visits, flags, clocks, attitudes, resources; the five queries; `apply(event): StoryState` | `applyEvent` (`turn.ts` 87-144): entering a scene makes it the current one and counts one more visit to it; the three value events and `FlagSet` write their value; `AdventureEnded` sets the reason. Always a new state |
| `Adventure.kt` (changed) | `begin(): StoryState`; a flag leaf names nothing | `initialStory` (`runtime.ts` 86-103): attitudes from the NPCs (an id listed twice: the last wins, as `Object.fromEntries`), resources as declared, nothing else. `checkCondition`'s `case "flag": break` (`adventure.ts` 474): flags are never declared |

### Deliberate differences from the TS

- `ClockAdvanced` below 1 and `ResourceAdjusted` below 0 cannot be built (TS schema: any integer; TS emitters never
  produce them).
- The opening holds no clock entries (TS writes each at 0); the answers are the same.
- `clueRevealed` stays out of the story's state events for now: in TS it folds into nothing.
- Kind names are the classes' (`ClockAdvanced` for `clockAdvanced`): same words, past tense kept.

### Deferred, with the slice that owns it

| Not built | Why not now | Slice |
|---|---|---|
| `BeatFired`, `firedBeats` | a beat has no id yet (slice 4 deferral) | 8 (beats fire once) |
| `restTaken`, `restedIn`, the scene visit | read only by `restsHere` | 18 (rests) |
| `encounterOutcome` from `EncounterEnded` | needs the kernel's `EncounterOutcome` | 8 (encounters in the story) |
| `SecretRevealed`, `revealed`, `ClueRevealed` | nothing reads `story.revealed` in the TS or in Kotlin (cut after validation); `clueRevealed` folds into nothing. Both are emitted by the reveal effect | 7 |
| `variants` (the option rolled per variant) | set by `runStarted`, variants have no ids yet | 10 |
| `Condition.System(predicate)` | `holds(story)` can't answer it: it needs the run's system and its state. Slice 7 MUST reshape `Condition.holds(story)` to add it; the signature built here cannot be implemented by a system predicate | 7 (with `StoryEffect.System`, when the story is first handed a system) |
| `StoryEffect.SetFlag`, `by` of `AdjustAttitude`/`AdjustResource` | nothing here reads an effect's payload | 7 |
| A missing condition (`when` absent) holding | no caller yet holds a `Condition?` to evaluate | 7 (the scene decision) |
| Clock max, thresholds crossed, resource floor, picking the clue | computed by the emitter, not the fold | 7 |
| Value equality of `Condition`, `StoryEffect`, `Effects`, `StoryEvent` | nothing compares them | 7 |
| Adventure's other five copies (scenes, secrets, variants, beats, encounters; clocks too) being observable | nothing reads them after `of` | their first reader (7, 8, 10) |

### Kept from the TS on purpose

- `Bounds.Between(5, 3)` builds and never holds, as the TS accepts `atLeast: 5, atMost: 3`; yet `AnyOf(empty)`,
  which would also never hold, is refused, because the TS refuses it (`min(1)`). Both follow the TS, not a
  rule of their own.

### Tests (`story/src/commonTest/…/story/`), expected values from `oracle-story5.out` unless said otherwise

Two states are shared (`Fixtures.kt`): `opening()` (NPCs hale 2, finch -1, crow 0; resources gold 0, food 2, oil 3)
and `busy()`, the opening after: enter hall, attic, hall; flag lit; dread to 2; crow to 5; oil to 1. `snapshot(state)` asks every query for a fixed set of names, including ones the adventure never
declared (clock storm, NPC stranger, resource favor), so a change anywhere shows.

| Test | Pins down | Oracle rows |
|---|---|---|
| `BoundsTest.both ends are let through` | 4 bounds × values -3..6, including `Between(5, 3)` never | "bounds" |
| `ConditionTest.a leaf asks its own part of the story` | 28 leaves on the opening and on busy: flag unset/set, expected true/false; clock, resource, attitude at, above and below their value, and undeclared ones at 0; visited 1, 2, 3 of 2 visits, another scene's visits not counted | "leaves on opening and busy" |
| `ConditionTest.all needs every leaf and any needs one` | T, f, TTT, fTT, TfT, TTf, fff, Tff, fTf, ffT | "all / any" |
| existing `ConditionTest` construction tests | unchanged | slice 4 |
| `StoryEventTest.a clock advances to at least one`, `a resource is never owed` | -1, 0, 1, 2 each; the deliberate tightening | emitter rules cited in the test |
| `StoryStateTest.begins where the adventure says` | the opening snapshot; an adventure with no NPCs or resources; an NPC listed twice takes the last attitude | "opening" |
| `StoryStateTest.the busy story is what its events made it` | the busy snapshot (every part away from its start) | "busy" |
| `StoryStateTest.each event changes its own part and nothing else` | 17 rows as a list of pairs, each folded onto busy AND onto the ended story (the ending kept): re-entering the current scene, a flag raised, lowered, set to what it is, and another lowered beside a raised one (kills "every flag takes the new value"), a clock set back, undeclared clock/NPC/resource, a resource at 0; then an ending (its reason carried), a second ending replacing the first; busy and the ended story unchanged afterwards | "one event on busy", "ended then …" |
| `AdventureUnknownNamesTest.a flag is never declared` | a flag leaf alone, first/middle/last in `all`, in `any`, in a beat: no finding of its own, the others still found in order | "flags are never declared" |
| `AdventureKeepsItsPartsTest.keeps its parts when the callers collections change` | NPC list and resource map changed after `of`: `begin()` is as before | restored from slice 4 |
| `AdventureUnknownNamesTest.an encounter is known by its exact id` | gains the `Road Side` row; `anEncounterIdNeedNotBeASlug` deleted | slice 4 rows |

### Mutation pass

`/private/tmp/claude-501/s/881077021664/scratchpad/mutate-story5.py` (the slice 4 list, updated, plus this slice's).
Run after the last code edit (output in `mutate-story5.out`).

Result after the validator's round (`revealed` cut, every row folded onto the ended story too, branch-effect
mutants added: each event clearing the ending, ignored once ended, or emptying another part): 594 mutants, 582
killed by a failing test, none failed to compile, 12 survivors, all equivalent:
- 6: dropping `Adventure`'s copy of scenes, clocks, secrets, variants, beats or encounters. Nothing reads them after
  `of`, so nothing can tell whose list it holds (the NPC and resource copies are now killed through `begin()`).
- 3: comparing scene, clock or secret ids ignoring case. A `Slug` holds no uppercase letter.
- 2: the fold writing `maxOf(0, event.value)` for a clock or a resource. The event cannot hold a value below 0.
- 1: `begin()` leaving out resources that start at 0. A resource the story has no entry for reads 0.
Swapping two branches of the fold does not compile: each branch reads its own event's fields.

---

## 8. Slice 6 in detail

The whole-adventure checks, all in the one factory `Adventure.of`, in module `story` (still `api(project(":kernel"))`
and nothing else). Oracle for every verdict and for the ORDER of findings:
`/private/tmp/claude-501/s/881077021664/scratchpad/oracle-story6.ts` (output kept in `oracle-story6.out`), which runs
the TS `validateAdventure` over the same adventures the Kotlin tests build, with the d6 fixture system and, for
overlapping groups, the same system with a wider `outcomes`. Seven rows are also cases of `tests/loader.test.ts`
"adventures" (named in the tests).

### Every check of `validateAdventure` (`engine/story/adventure.ts`), in the order TS runs it

| TS lines | Check | Here | Finding / where |
|---|---|---|---|
| 299-315 | a story file "must be a list"; each item against its zod schema | deferred: 14 (content adapter). What a schema refuses, the part's constructor refuses (slices 4, 5) | adapter `Issue` |
| 329-331 | `adventure.yaml` against `AdventureInfoSchema` | constructors (resource `min(0)` throws in `Adventure`); title, party etc.: slices 8, 10, 19 (slice 4 table) | |
| 332 | `scenes` "file is required" | deferred: 14 | |
| 345-381 | encounters: outcomes schema, `system.encounters.parse`, "must be a list" | deferred: 14 (typed `Encounter`s by 0.1; the system's object beside its outcomes: 8) | |
| 364 | content references of encounters collected | deferred: 9 (the registry is the first reader of a content reference; nothing here reads one) | |
| 383 | duplicate scene ids | **ported** | `Duplicate.Scene(id)` |
| 384 | duplicate NPC ids | **ported** | `Duplicate.Npc(id)` |
| 385 | duplicate clock ids, across all factions | **ported** | `Duplicate.Clock(id)` |
| 386 | duplicate faction ids | **ported**; brings `Faction(id, clocks)` and `FactionId` | `Duplicate.Faction(id)` |
| 387 | duplicate secret ids | **ported** | `Duplicate.Secret(id)` |
| 388 | duplicate encounter ids | **ported** | `Duplicate.Encounter(id)` |
| 392 | duplicate variant ids | **ported**; brings `Variant.id`, `VariantId` | `Duplicate.Variant(id)` |
| 393 | duplicate beat ids | **ported**; brings `Beat.id`, `BeatId` | `Duplicate.Beat(id)` |
| 395-429, 462-488 | unknown scene, clock, NPC, resource, encounter, secret in an effect or a condition | already in `Adventure.of` (slice 4); now also for each result of a check choice | `UnknownReference(reference, from)` |
| 430-455 | system effect: "no story effect", its args, its content references | deferred: 7 (`StoryEffect.System`, a typed kernel `SystemEffect`, so neither message can be written); its references: 9 | |
| 489-510 | system predicate: "no predicate", its args | deferred: 7 (`Condition.System`) | |
| 517-530 | a result named neither for an outcome key nor for a group | **ported** | `UndeclaredOutcome(scene, name)` |
| 531-534 | an outcome no result covers | **ported** | `UncoveredOutcome(scene, outcome)` |
| 535-539 | an outcome more than one result covers | **ported** | `OutcomeCoveredTwice(scene, outcome)` |
| 556-558 | names in clock, variant and encounter-outcome effects | already (slice 4) | `UnknownReference` from `InClock(clock)`, `InVariant(variant)`, `AfterEncounter(encounter)` |
| 560-568 | clock threshold above its max | already: `Clock` constructor (slice 4) | throws |
| 569-570 | what an NPC knows | already (slice 4) | `UnknownReference` from `KnownBy(npc)` |
| 571 | NPC `statsId` collected as a content reference | deferred: 9, with `Npc.statsId` (no reader here) | |
| 573-576 | clue scenes | already (slice 4) | from `ClueOf(secret)` |
| 577-580 | a beat's scene and condition | already (slice 4) | from `InBeat(beat)` |
| 587-589 | scene `art` missing from the plugin's assets | deferred: 14, with `AssetPath`. Its input is the plugin's file list, which no other check of this slice needs and only the content adapter has | |
| 590 | names in a text variant's condition | deferred: 7 (`textVariants`, slice 4 table) | |
| 592-601 | duplicate choice id in a scene | already: `Scene` constructor (slice 4) | throws |
| 602-606 | a direct choice's condition and effects | already (slice 4) | from `InScene(scene)` |
| 607-617 | the check against the system's schema | deferred: 14 (a kernel `Check` object cannot be malformed, 0.1); the `check` field itself: 8 (`ResolveChoice`, its first reader) | |
| 618 | `checkResults` | **ported** (the three rows above) | |
| 619-622 | names in each result's effects; each result's gotos are exits of the scene | **ported** | `UnknownReference` from `InScene(scene)` |
| 629 | unknown start scene | already (slice 4) | from `StartScene` |
| 631-644 | what is reachable: from the start scene, each beat's scene, and every goto of a clock threshold, a variant option or an encounter outcome; then by every goto of every choice, whatever its condition | **ported** | |
| 645-648 | a scene nothing leads to | **ported** | `UnreachableScene(scene)` |
| 649-658 | no scene without choices is reachable | **ported** | `NoReachableEnding` |
| 628 | reachability only when `adventure.yaml` parsed | no such state: an `Adventure` always has its start scene | |

Order of findings, as TS: duplicates (scenes, NPCs, clocks, factions, secrets, encounters, variants, beats); unknown
names in clock thresholds, variant options, encounter outcomes, what NPCs know, clue scenes, beats; then scene by
scene and choice by choice: the condition's names, a check's undeclared results (as written) and then each outcome
of the system in its order (uncovered or covered twice), each branch's names; the start scene; unreachable scenes
in scene order; no reachable ending.

### Files

Kernel (`kernel/.../system/`):

| File | Change |
|---|---|
| `OutcomeName.kt` (new) | value class: what a story calls the way a check came out, one outcome's key or a group. Not blank |
| `Outcomes.kt` | `groups` is keyed by `OutcomeName` (its "needs a name" rule is now the type's); `named(name): List<OutcomeKey>?`, the key of that name alone, or the group's members as listed, or null (`keys.includes(name) ? [name] : own(groups, name)`, line 524) |

Story (`story/.../story/`):

| File | Type | Why it is in this slice |
|---|---|---|
| `Choice.kt` (changed) | sealed `Choice` (`id`, `condition`, `branches: List<Effects>`): `Direct(id, condition, effects)`, `Check(id, condition, results: Map<OutcomeName, Effects>)`, the results kept as a copy in the order written. `Check.coverage(outcomes, scene)` gives the three outcome findings | coverage reads the results' names; reachability and the unknown-name check read every branch |
| `Faction.kt`, `FactionId.kt` (new) | `Faction(id, clocks)`, a copy | duplicate faction ids; `Adventure.of` takes factions and reads the clocks out of them |
| `VariantId.kt`, `BeatId.kt` (new), `Variant.kt`, `Beat.kt` (changed) | ids | duplicate variant and beat ids; `InVariant(variant)` and `InBeat(beat)` now say which |
| `Scene.kt` (changed) | `isEnding`: no choices | the reachable-ending check; the design doc's "a scene with no choices is an ending" |
| `Finding.kt` (new) | sealed `Finding` | what `AdventureResult.Refused` holds |
| `UnknownReference.kt` (changed) | now a `Finding` | |
| `Duplicate.kt` (new) | sealed `Duplicate : Finding`, one data class per kind with its typed id | |
| `UndeclaredOutcome.kt`, `UncoveredOutcome.kt`, `OutcomeCoveredTwice.kt` (new) | `(scene, name)` / `(scene, outcome)` | TS says the scene, not the choice |
| `UnreachableScene.kt`, `NoReachableEnding.kt` (new) | `(scene)`; a data object | |
| `Reachability.kt` (new) | `internal fun reachable(entries, exits): Set<SceneId>` | the graph walk, apart from what the adventure counts as an entry or an exit |
| `Adventure.kt` (changed) | `of(outcomes, startScene, resources, scenes, npcs, factions, secrets, variants, beats, encounters)` | below |
| `AdventureResult.kt`, `ReferenceOrigin.kt` (changed) | `Refused(findings: List<Finding>)`; `InVariant(variant)`, `InBeat(beat)` | |

No rendering: findings are typed values, and the adapter slice (14) turns each into an `Issue` with its file and
the TS wording.

### How `Adventure.of` is put together

`of` builds the private `Adventure` from copies and asks it for `findings(outcomes)`; no finding, `Built`. `findings`
only puts the checks in TS order. Each check is one small private function or one function elsewhere:
`duplicateIds()` (eight lines over the one generic `repeated(ids)`), `unknownOutsideScenes()` (over `offstage()`,
the clock, variant and encounter effects with their origins, which the entries of reachability read too),
`inChoice(scene, choice, outcomes)` (the one place the per-choice order lives: condition, `Choice.Check.coverage`,
branches), `unknown(from, references)`, `entries()`, `exits()`, and `reachable(entries, exits)` in `Reachability.kt`.
Coverage sits on the check choice because it reads nothing but the choice's results and the system's outcomes. A
list of check objects or a visitor was not built: the order is fixed by TS and two of the checks interleave per
choice, so a plain sum in one function says it best.

### Deliberate differences from the TS

- A check choice's results keep the order written. TS reports undeclared results in a JavaScript object's key
  order, which puts names that look like numbers first (`9`, `x`, `1` come out `1`, `9`, `x`). Pinned by
  `OutcomeCoverageTest.undeclared results are found in the order written`.
- (Kept from slice 4) an encounter listed twice has its outcomes checked for each listing, and both listings'
  gotos are entries; TS keeps outcomes by id. Such an adventure is refused for the duplicate either way. Pinned by
  `AdventureFindingsOrderTest.a part listed twice is checked twice`.
- A scene listed twice leads where its LAST listing does, and ends the story if either listing has no choices:
  the same as TS (`edges.set`, `scenes.some`), pinned so it stays so.
- An NPC listed twice is now refused, so "the last attitude wins" (slice 5) can no longer be seen; its test row
  is deleted.
- Clock threshold above max and duplicate choice ids still throw from their constructors (slice 4).

### Deferred, with the slice that owns it

| Not built | Why not now | Slice |
|---|---|---|
| `Choice.Check.check` (the kernel `Check`) | nothing reads it until the choice is resolved | 8 |
| `Outcomes.pick` (the result for an outcome that came out) | its reader is `ResolveChoice`; coverage needs only name to keys, which is `named` | 8 |
| Content references collected (encounters, `Npc.statsId`, system effects) | no reader until the registry resolves them | 9 |
| Scene `art`, `AssetPath`, "missing asset" | needs the plugin's file list | 14 |
| `Faction.name`, `goal`; `VariantOption.id` | no rule or reader here (TS checks no duplicate option ids) | unsliced / 10 |
| Findings rendered as `Issue`s with a file and TS's words | the adapter's | 14 |
| "file is required", "must be a list", zod issue paths | the adapter's | 14 |

`StoryState`'s fold: the brief names a `maxOf(0, value)` guard to delete. There is none in the code (`grep maxOf`
finds nothing under `kotlin/`); the two `maxOf` entries of slice 5 were MUTANTS that survived because the events
forbid negatives. They stay in the mutation list as argued-equivalent.

### Tests, each expected value from `oracle-story6.out` unless said otherwise

| Test | Pins down | Oracle rows |
|---|---|---|
| kernel `OutcomesTest.a name is a key or a group of them` | a key first, middle, last stands for itself; a group for its members as listed (unsorted, one empty, one naming a key twice); other case, a trailing space, two keys run together: null | TS line 524, cited |
| kernel `OutcomesNameTest.cannot be blank` (then `OutcomeNameTest`) | the rule moved from `Outcomes` ("needs a name") | |
| `DuplicateIdsTest.an id already taken is found each time it comes again` | 7 NPC lists: the pair first, split, last; three of one id; two ids by turns (`finch, crow, finch`); none | "npcs …" |
| `DuplicateIdsTest.every kind of thing is checked` | in each of the 8 kinds one id taken three times and then another twice (`x, z, y, z, z, y`, so a sort, a reversal and a dedupe each change the answer), clocks repeating across factions and a faction's two clocks in an order that matters; 24 findings in TS order | "every kind" |
| `DuplicateIdsTest.things of different kinds may share an id` | one id for a scene, NPC, faction, clock, secret, encounter, variant and beat: built | "one id for one of each kind" |
| `OutcomeCoverageTest.a check needs one result for each outcome of the system` | 16 result sets on d6: sound in two orders and through the group; each key uncovered (first, middle, last); twice through the group; undeclared first, middle, last, two unsorted, wrong case | "d6 …" (4 are `loader.test.ts` cases) |
| `OutcomeCoverageTest.a group covers each outcome it names` | 12 result sets on the wider system: overlapping groups, two groups with the same members, a key covered three times found once, a group naming a key twice, an empty group, another system's key | "wide …" |
| `OutcomeCoverageTest.outcomes are told apart by case` | keys `hit` and `Hit` are two outcomes | "cased …" |
| `OutcomeCoverageTest.undeclared results are found in the order written` | the deliberate difference | "d6 miss,9,x,1" |
| `OutcomeCoverageTest.every check of every scene is asked` | faulty checks first, last, alone in a scene, in the first, middle and last scene, each naming its scene | "every check of every scene" |
| `OutcomeCoverageTest.a checks results name things like any effects` | condition names, cover, then each result's names (an undeclared result's too) | "a check's condition, cover and results" |
| `OutcomeCoverageTest.a check keeps its results when the callers map changes` | the copy | |
| `ReachabilityTest.every scene can be come to and the story can end` | 15 graphs (a check with no results is still a choice): start alone, island, island by beat, loop, a cycle with and without a way out, an island pointing in, two islands in unsorted order, an ending behind the last choice and without it, the only ending an island, a conditional-only scene and a goes-nowhere scene are not endings, an unreachable scene listed twice | same names (4 are `loader.test.ts` cases) |
| `ReachabilityTest.a start scene that is unknown leads nowhere` | unknown start with and without a beat | "unknown start…" |
| `ReachabilityTest.a scene listed twice leads where its last listing does` | three duplicate-scene graphs | "a scene listed twice …" |
| `ReachabilityTest.every way into a scene counts` | 17 scenes each with one way in (direct choice, a goto first of two, a goto in the middle of effects, a conditional choice, each check result, each encounter outcome, first and last clock threshold, variant option, beat); all present: built; each removed in turn: exactly its scene stranded (and the two behind the beat's, the last-listed scene leading to the one before it) | "every way in", "without by-…" |
| `ReachabilityTest.a result the system never declared still leads somewhere` | with and without the undeclared result | last two rows |
| `AdventureFindingsOrderTest.finds everything wrong at once in the order it looks` | 56 findings of every type, order pinned | "everything wrong at once" |
| `AdventureFindingsOrderTest.a part listed twice is checked twice` | now with the 8 duplicates first, and one `Effects` under three results | "repeated parts" |
| `AdventureTest.theFixtureAdventuresAreBuilt` | goblin-ambush and haunted-house as far as the model writes them | `loader.test.ts` "loads both sample adventures" |
| `AdventureTest` others, `FactionTest.keepsItsClocks…` | slice 4 and 5 tests on the new world (`hallWith` adds the two exits) | "AdventureTest" section |

### Mutation pass

`/private/tmp/claude-501/s/881077021664/scratchpad/mutate-story6.py`: the slice 5 list (minus the mutants of lines
this slice rewrote) plus, for every check: dropped, inverted, cut to the first finding, walked without its first,
last or middle element, pointed at the wrong collection or origin, reordered with its neighbour, deduplicated;
reachability following only direct choices, only unconditional ones, only the first result, backwards, one step
deep, or from the start scene alone; any scene, a conditional-only scene or a goes-nowhere scene taken for an
ending; coverage counting distinct, counting only exactly two, sorting names. Result recorded below after the last
code edit.

Result, run after the last code edit (three shards on clones of the final tree, output in `mutate-story6.out`):
957 mutants, 941 killed by a failing test, none failed to compile, 16 survivors, all equivalent:
- 6: dropping `Adventure`'s copy of scenes, factions, secrets, variants, beats or encounters. Nothing reads them
  after `of` returns, so nothing can tell whose list it holds.
- 3: comparing scene, clock or secret ids ignoring case. A `Slug` holds no uppercase letter.
- 2: the fold writing `maxOf(0, event.value)` for a clock or a resource. The event cannot hold a value below 0.
- 1: `begin()` leaving out resources that start at 0. A resource the story has no entry for reads 0.
- 3: `begin()` reading the NPCs reversed, sorted or distinct by id. NPC ids are unique in every built adventure
  now, so the map is the same.
- 1: dropping a scene's exits to itself. A scene that leads to itself is reached already.
A first pass over the new mutants left 22 survivors; each was killed by a better test (the last scene holding a
faulty check and an exit, one scene instance listed twice, a check with no results, a goto first of two, an id
taken three times in an order no reversal keeps, two groups with the same members, keys differing by case, the
middle variant holding the unknown name), and one mutant of my own that changed nothing observable was dropped.
`OutcomeName`'s refusal wording is not pinned, as `OutcomeKey`'s is not.

### Slice 6, validator round

- **Blocking gap closed.** `SceneTest.a check choice shares its scenes ids with every other choice`: direct + check, check +
  direct and check + check sharing an id are refused; direct or check with different ids are built ("ids …" rows of
  `oracle-story6.ts`). `Fixtures.check` takes an id. Mutants added: the duplicate-choice-id rule reading only
  direct choices, only check choices, or skipping the first or last choice.
- **More deliberate differences from the TS**, all the same JavaScript accident (an object lists keys that look
  like numbers first), all kept in written order here:
  - encounters listed `b`, `1`: TS reports the unknown names of `1`'s outcomes first. Pinned by
    `AdventureFindingsOrderTest.encounters are checked in the order listed` ("encounters b, 1").
  - a check whose results are written `x`, `2`, `1`: TS looks through them as `1`, `2`, `x`. Pinned by
    `OutcomeCoverageTest.a checks results are looked through in the order written` ("keys x, 2, 1").
  - a blank result name is a finding in TS (`undeclared outcome " "`, row "blank result name") and cannot be
    built here: `OutcomeName` refuses it. **Slice 14 (YAML adventures) owns turning that refusal into an issue.**
- `Outcomes.groups` is private; only `named` reads it. `aGroupMayNameAnyKey` deleted; the copy test observes
  through `named`.
- `destinations`, `namedBy(effects)` live in `Effects.kt`, `namedBy(condition)` and `namedByLeaf` in
  `Condition.kt`, as `internal` functions: what an effect or a condition names is known where it is defined.
- `theFixtureAdventuresAreBuilt` is now `theStorySkeletonOfEachFixtureAdventureIsBuilt`.
- `Adventure`'s six unobservable copies stay (the invariant demands them). **Slice 7's first accessors on
  `Adventure` owe each copy its defensive-copy test.**

Mutation after the validator round's last edit: 960 mutants, 944 killed, none invalid, the same 16 equivalent survivors.

---

## 9. Slice 7 in detail

Split in two. **7a is built** and is everything below. **7b (the scene's decision) is built too: section 11.** Oracle for every expected value of 7a:
`/private/tmp/claude-501/s/881077021664/scratchpad/oracle-story7.ts` (output in `oracle-story7.out`), which runs the
TS `runStoryFrame`, `effectsFrame`, `evaluateCondition` (`engine/story/runtime.ts`), `applyEvent`
(`engine/run/turn.ts`) and `validateAdventure` (`engine/story/adventure.ts`) over the adventure and the stories
the Kotlin tests build (`Manor.kt`), with the d6 fixture system. Every frame is run with recording dice, and the
script prints `ROLLED` if one draws: none does.

### How the story reaches the rule system

- The kernel's `GameSystem` is generic in the system's own classes so that it is only handed what it made. A
  story that held a bare `SystemEffect` could only give it back through a cast. So the story's model is generic
  too: `StoryEffect<out E : SystemEffect>`, `Condition<out P : SystemPredicate>`, and every part that holds one
  (`Effects`, `Choice`, `Scene`, `ClockThreshold`, `Clock`, `Faction`, `VariantOption`, `Variant`, `Beat`,
  `EncounterOutcomes`, `Adventure`, `AdventureResult`, `StoryFrame`, `StoryResult`). All are covariant, and a part
  that holds nothing of the system's is typed `Nothing`, so an adventure with no system effect runs under any
  system. No cast anywhere, and no rule system named.
- The port is the story's own: `Rules<in E, in P>` with `holds(predicate): Boolean` and
  `apply(effect): SystemResult`. Not the kernel seam itself, because `GameSystem.holds(predicate, state)` wants
  the system's state, which the story must neither know nor carry (it would add a third type parameter to every
  story function). Whoever runs the story (slice 10/11) implements it in two lines over the system and its
  state; the tests do exactly that with the d6 fixture (`D6Rules`). Its parameter and result types are kernel
  seam types only.
- `Rules.apply` takes no dice and no state because the kernel's `applyEffect(effect)` takes none (slice 2a).
  The TS hands a system effect a context with dice; the slice whose effect needs them widens the kernel seam and
  this port together.

### Every owed item and every TS behaviour in scope

| Item (who owed it) | TS | 7a | Carried by | Test |
|---|---|---|---|---|
| `Condition.System`, reshaped `holds` (4, 5, 6) | `runtime.ts` 150-154 | **built** | `Condition.System(predicate)`; `holds(story, rules)` on every condition | `ConditionTest.what only the rule system knows is asked of it` |
| "Unknown predicate" (TS throw) | 151-152 | cannot be written: the predicate is the system's own class | types | |
| `StoryEffect.System` (4, 6) | 499-507 | **built** | `StoryEffect.System(effect)`; `applyFirst` hands it to `Rules.apply`, events as given, the system's frames before the story's | `RunFrameTest` rows "gain luck", `what the rule system makes of its own effect is handed on whole beside what was still to happen` |
| "Unknown effect"; `assertOwnEvents` | 500, 502 | cannot be written (typed effect; a system's events are its own classes, 0.1) | types | |
| `SetFlag` (4, 5) | 386-390 | **built** | `StoryEffect.SetFlag(flag, value)` gives `FlagSet` | rows "raise/lower" |
| `by` of the adjust effects (4, 5) | 411-421, 460-474 | **built** | `AdjustAttitude(npc, by)`, `AdjustResource(resource, by)` | rows |
| Resource floor at 0 (5) | 467-470 | **built** | `adjusted(AdjustResource)`: `maxOf(0, have + by)` | rows oil -1 … -4, gold -1, favor -1; trails "floor then gain", "gain then floor" |
| Clock max (5) | 399 | **built** | `Clock.advanced(value, by)` | rows dread/tide/dusk at, below and past the max |
| Thresholds crossed (5) | 400-402 | **built** | `Clock.crossed(before, after)`: `before < value <= after`, in written order | rows: exactly reached, skipped over, not again, several, two of one value, unsorted |
| Thresholds merged with the rest, goto replaced | 403-409 | **built** | `advance` in `ApplyEffects.kt` | "then after" rows; trails |
| Goto goes last, the last one wins | 106-113 (`effectsFrame`) | **built**, as the frame's own invariant | `StoryFrame.ApplyEffects` orders what it is given | `StoryFrameTest`; trails "goto first/middle/last", "two gotos", "only gotos" |
| The rest waits in its own frame | 372-376 | **built** | `following(rest)` | `what was still to happen waits in a frame behind the first effect` |
| `goto` | 391-392 | **built** | gives `EnterScene` | `a goto only asks for the scene to be entered` |
| `story:enterScene` | 606-618 | **built** without the two hand-overs below | `run`: `SceneEntered` | `enteringASceneSaysSoAndAsksForNothingMore` |
| …the director's turn after it (`DIRECTOR_FRAME`) | 617, 545-574 | deferred: **8** (beats) | | |
| …`system.sceneEntered` | 607-608 | deferred: **18** | | |
| Reveal picks this scene's clue, else the first (4, 5) | 475-498 | **built** | `Secret.clueIn(scene)`, `Clue(scene, text)` | rows "reveal …"; trail "reveal before the goto lands" |
| `SecretRevealed`, `revealed` (5) | `turn.ts` 131-135 | **built** | event; `StoryState.revealed(secret)` | `StoryStateTest` |
| `ClueRevealed` (2, 5) | `events.ts` narrative `clueRevealed` | **built** as a story event that folds into nothing | `StoryEvent.ClueRevealed(secret, text)` | `StoryStateTest`, reveal rows |
| "Unknown clock", "Unknown secret" (TS throws) | 397, 479 | **built**, same words | `Adventure.clock(id)`, `secret(id)` | `an effect can only move a clock or reveal a secret the adventure has` |
| First accessors on `Adventure` and their copy tests (5, 6) | | **built** for secrets; clocks are read out of the factions when the adventure is made, so the factions copy cannot be observed | `clock(id)`, `secret(id)` (internal) | `AdventureKeepsItsPartsTest.keeps its parts when the callers collections change` |
| New names in `Adventure.of`'s findings (6) | `adventure.ts` 395-455, 489-510 | **built**: a flag set, a system effect and a system predicate name nothing of the adventure's | `namedBy` in `Effects.kt`, `Condition.kt` | `AdventureUnknownNamesTest.a flag set and what only the rule system knows name nothing of the adventures`, `each fixture adventure is built` |
| "no story effect", "no predicate", bad args | `adventure.ts` 430-455, 489-510 | cannot be written (typed) | | |
| Value equality (5) | | **built** where compared: `StoryEffect` and `StoryEvent` are data classes | | every row compares them |
| `GameEvent` marker (2a, owed to 10) | | **built** now: `StoryResult.events` is the first list to hold story and system events | `kernel.system.GameEvent` | |
| `startEncounter` | 422-459 | deferred: **8**. `applyFirst` stops there with `TODO` | | |
| `story:resolveChoice`, `story:afterEncounter`, `story:director` | 299-361, 516-574 | deferred: **7b** (a direct choice), **8** | | |
| `storyDecision`, `sceneText`, labels, a missing condition holding, dead ends and endings | 181-191, 246-282 | deferred: **7b** | | |
| `restsHere`, `sceneHere`, `sceneActionsHere`, `restTaken` | 199-244 | deferred: **18** | | |
| `tests/scene.test.ts` | | D&D scene effects: **25** | | |

### Files

Kernel: `system/GameEvent.kt` (new marker), `system/SystemEvent.kt` (now a `GameEvent`).

Story main (`story/src/commonMain/.../story/`):

| File | What |
|---|---|
| `Rules.kt` (new) | the port |
| `StoryFrame.kt` (new) | sealed `StoryFrame<out E>`: `ApplyEffects(effects)`, whose effects are always in the order they happen (everything but gotos, then the last goto), and `EnterScene(scene)` |
| `StoryResult.kt` (new) | `events`, `systemFrames` (run first), `storyFrames`. Two lists of frames, not the TS's one, so the story's stay typed and whoever runs them needs no cast; every TS handler puts the system's frames first |
| `RunFrame.kt` (new) | `Adventure.run(frame, story, rules)`: one line a frame |
| `ApplyEffects.kt` (new) | `applyFirst`: the first effect happens, one small function an effect, and the rest follow in a frame |
| `Clue.kt` (new), `Secret.kt` | `Clue(scene, text)`, text not empty (`adventure.ts` 188); `Secret(id, clues)`, `clueIn(scene)` |
| `Clock.kt` | `advanced`, `crossed` |
| `StoryEffect.kt`, `Effects.kt`, `Condition.kt` | generic; `SetFlag`, `System`, `by`; data classes; what each names |
| `StoryEvent.kt`, `StoryState.kt` | data classes; `SecretRevealed`, `ClueRevealed`; `revealed(secret)` |
| `Adventure.kt` | generic; `clock(id)`, `secret(id)` |
| the other model files | type parameters only |

Story tests: `RunFrameTest`, `StoryFrameTest`, `ClueTest` (new); fixtures `Manor.kt`, `Playing.kt`, `D6Rules.kt`
(the real d6 system behind the port) and `TollRules.kt` (a hand-written rule system whose effect asks for frames,
which d6's never does). `story`'s tests now depend on `:testing:system-d6`; its main code still sees the kernel
only. Every test added or touched is laid out as Given / When / Then with the expected value named `expected…` under
Given, the result bound to `actual…` under When, and nothing but assertions over those names under Then (owner's
rule 9): `AdventureTest`,
`BeatTest`, `ConditionTest`, `EffectsTest`, `OutcomeCoverageTest`, `ReachabilityTest`, `SecretTest`,
`StoryStateTest` were touched because the model's types changed under them. Untouched test files are left for
the separate pass.

### Deliberate differences from the TS

- **Goto-last is the frame's invariant, not a helper callers must remember.** TS orders effects in `effectsFrame`
  and builds raw `story:applyEffects` frames for what is left. Kotlin's `ApplyEffects` orders whatever it is
  given. The same frames result, since what is left of an ordered list is ordered. It follows that nothing can
  come after a goto, so the goto branch gives only `EnterScene` (TS: `[enterScene, ...remaining]`, where
  `remaining` is always empty for the same reason).
- **No empty frame.** `ApplyEffects` holds `Effects`, which is never empty; TS runs an empty one to nothing.
  Slice 8 (`onDefeat ?? []`) decides how it says "nothing to do".
- **`revealed` answers whether a secret is out.** TS keeps a list that can hold a secret twice; nothing reads
  it. Pinned by `StoryStateTest.a secret once out stays out whatever is revealed next`.
- **`ClueRevealed` is a story event** (decided in slice 2: only the story emits it).
- **Entering a scene asks for nothing more** until slice 8 (director) and 18 (`sceneEntered`).
- **A system effect is not given dice** (kernel seam as built).
- **The story's frames and the system's are two lists** in `StoryResult` (above).
- `StoryFrame` does not implement the kernel's `Frame` yet: nothing holds the two together until the run's
  stack (slice 10).

### Still deferred, with the slice that owns it

| Not built | Slice |
|---|---|
| Value equality of `Condition`, `Effects`, `StoryFrame.ApplyEffects` | the first to compare one (8: `AfterEncounter` holds effects; 12: saves) |
| A missing condition (`when` absent) holding; choice `label`; scene `text`, `title`; `textVariants` and their names in the findings | 7b |
| `Adventure`'s copies of scenes (7b), variants (10), beats, encounters (8), factions (never observable while clocks are read out at construction) | as listed |
| `Secret.truth`, `spoilerTerms` | with the UI (no engine reader in TS either) |
| `StartEncounter` applied; the director; `ResolveChoice` for a check | 8 |
| Dice handed to a system effect; `Rules.apply` with a context | the first system whose effect rolls (D&D, 25) |

### Tests (expected values from `oracle-story7.out` unless said)

Stories shared by the rows (`manorStories()`): fresh, busy (in the hall, dread 2, crow 5, oil 1, flag lit, knock
revealed), ended, in attic, in cellar, dread 4, dread 5, tide 1, tide 2, dusk 1.

| Test | Pins down | Oracle rows |
|---|---|---|
| `StoryFrameTest.a goto waits for everything else and only the last one lands` | 11 effect lists: no goto, only one, first, middle, last, two (the later kept), two already last, three, only gotos, one scene twice, back to the first | "goto goes last" |
| `RunFrameTest.an effect says what came of it and what it sets off` | 61 rows, each effect from two or more stories (the ended one among them for every kind of effect): events and the effects set off | "one effect …" first lines |
| `ApplyEffectsTest.what was still to happen waits in a frame behind the first effect` | the same rows with one effect after: it comes before what was set off, a goto still last | "then after" lines |
| `ApplyEffectsTest.a goto only asks for the scene to be entered`, `enteringASceneSaysSoAndAsksForNothingMore` | no event from a goto; one event and no frame from an entry | "goto" |
| `RunFrameTest.what the rule system makes of its own effect is handed on whole beside what was still to happen` | the system's two frames, in its order, then the story's | "toll 3" |
| `RunFrameTest.effects happen in order each seeing what the ones before it did and the goto last` | 22 trails run to the end, every event in order | "trails" |
| `ApplyEffectsTest.an effect can only move a clock or reveal a secret the adventure has` | the two refusals | "unknown" |
| `ConditionTest.what only the rule system knows is asked of it` | `hasLuck` 1, 2, 3 alone, inside `all` and `any`, in five runs (no luck on record, 0 to 3) | "system predicate" |
| `StoryStateTest` (revealed rows, `aSecretOnceOutStaysOut…`) | folding the two reveal events onto busy and ended | "folding the reveal events" |
| `AdventureUnknownNamesTest.a flag set and what only the rule system knows name nothing of the adventures` | first, middle, last among unknown names, in effects, `all`, `any`, alone | "what a flag … name" |
| `AdventureTest.each fixture adventure is built` | the two fixture adventures in full, with `d6:gainLuck`, `d6:hasLuck` and their flags | `loader.test.ts` "loads both sample adventures" |
| `AdventureKeepsItsPartsTest.keeps its parts when the callers collections change` | now also the secrets | |
| `ClueTest.a clue says something` | "", " ", "Ash" | "clue text" |
| `SecretTest` | as slice 4, counted in clues | |

### Mutation pass

`mutate-story7.py`: the slice 6 list carried over the rewrite (`mutate-story7-fix.py` respells each target; none
lost) plus this slice's (`mutate-story7-new.py`): for every effect its event dropped, doubled, computed from the
wrong value or the wrong story; the rest dropped, doubled, reversed, cut; goto first, all gotos kept, the first
kept, none moved; every comparison and clamp of the clock and the resource; thresholds fired again, early, late,
sorted, deduplicated, one frame each; the clue first, last, last-in-scene; the system's events or frames dropped,
doubled, reversed; each fold clearing what is revealed. No dice are drawn by these frames, so there is no draw to
add, drop or reorder. Result recorded below after the last code edit.

Result, run after the last edit of main or test code (four shards on clones of the final tree, output in
`mutate-story7.out`): 1197 mutants, 1181 killed by a failing test, none failed to compile, none hung, 16 survivors,
all equivalent:
- 5: dropping `Adventure`'s copy of scenes, variants, beats, encounters or factions. Nothing reads the first four
  after `of` returns (7b, 8, 10 will), and the clocks are read out of the factions when the adventure is made.
  The secrets copy is now killed through the reveal.
- 3: comparing scene, clock or secret ids ignoring case. A `Slug` holds no uppercase letter.
- 2: the fold writing `maxOf(0, event.value)` for a clock or a resource. The event cannot hold a value below 0.
- 4: `begin()` reading the NPCs reversed, sorted or distinct by id (ids are unique in a built adventure), or
  leaving out resources that start at 0 (a resource with no entry reads 0).
- 1: dropping a scene's exits to itself. A scene that leads to itself is reached already.
- 1: handing a system effect to `Rules.apply` twice and keeping the first answer. The port changes nothing, so
  asking twice cannot be seen.
Earlier passes of this slice left real survivors, each killed by a better row: an attitude past the highest and
below the lowest the rows reached (crow +4, crow -5), a threshold that does one thing twice and then another
(dusk), a secret whose first two clues share a scene and whose last stands alone (knock), one clue object listed
twice in a secret, and a test driver that now stops a frame that keeps asking for itself (two mutants hung
before). Two mutants of my own that changed nothing were dropped from the list.

### Slice 7a, validator round

- **`Adventure.run` is `internal` until slice 8.** An effect that starts an encounter still stops the run with
  `TODO`, and an adventure `Adventure.of` accepts can hold one, so no outside caller may reach it yet.
  `RunFrameTest.startingAnEncounterStopsTheRunRatherThanSkippingIt` pins that it stops, from two stories and with
  an effect after it, so "skip the encounter" no longer survives. **Slice 8 builds the hand-over, deletes that
  test and makes `run` public again.**
- `applyFirst` takes the `StoryFrame.ApplyEffects` itself, the one type that keeps a goto last, not bare `Effects`.
- `Adventure` no longer keeps its factions: it takes their ids and their clocks when it is made, and nothing reads
  a faction afterwards, so the copy that could never be observed is gone. The copies of scenes, variants, beats
  and encounters stay for their readers in 7b, 8 and 10.
- `RunFrameTest`'s rows now run every effect from two or more stories and carry the oracle's "@ ended" rows for
  flag, attitude, resource, reveal, luck, goto and entering a scene; the toll runs from two stories.
- The kernel's tests name no rule system: `SystemRequirementTest` and `SystemDefinitionTest` use the id `rules`
  (and were laid out by rule 9, with whole refusal messages where they matched a part).
- **For the restructuring pass:** `FlagId` and `NpcId` have no `toString()`, so they print as `FlagId(slug=x)`
  where the other ids print the bare slug. Nothing in main reads either (only a failed assertion's message shows
  one), so none was added: add it with the first message that prints a flag or an NPC.
- **For slice 10 (the run's loop), two things `StoryResult` leaves untyped:**
  - `events: List<GameEvent>` holds the story's events and the system's behind one marker, and the test driver
    (`Playing.kt`) already needs `filterIsInstance<StoryEvent>()` to fold the story's. Slice 10 must type the two
    families (a sealed pair, or two lists with their order kept) so the loop folds each without a type test.
  - `systemFrames: List<Frame>` keeps the kernel's untyped `Frame`, which only moves the downcast to the
    system's `OwnFrame` to whoever runs them. Slice 10 must carry the system's frame type through (the kernel's
    `SystemResult.frames` included) so `GameSystem.runFrame(frame: OwnFrame)` is called without a cast.

Mutation after the validator round's last edit (`mutate-story7.out`): story, 1199 mutants, 1183 killed by a
failing test, 15 survivors, all equivalent (the 16 of the first pass less the factions copy, which no longer
exists), and 1 that no longer compiles and has nothing left to mutate (reading a clock out of the first faction:
the adventure keeps no factions). The three new mutants that skip an encounter instead of stopping are killed.
Kernel (`mutate3.py`, the slice 2 list, rerun because two kernel tests were rewritten): 47 mutants, 46 killed, 1
equivalent: taking the system from between the first and the last `@`. With one `@` it is the same text, and with
two the range, read from after the first, never parses.

## 10. Restructuring pass

A behaviour-preserving pass over everything built so far (slices 1 to 7a), in four commits on `claude/kotlin-rewrite`.
No rule, message, factory or event changed. `rename-map.md` (beside this file) lists every old name and its new one,
for the D&D branch.

| Step | Commit | What |
|---|---|---|
| 1 | `3211125` | `kotlin/kernel` and `kotlin/story` move under `kotlin/domain/` (a folder, no `build.gradle.kts`): `:domain:kernel`, `:domain:story`. `testing/system-d6` stays. `ci.yml` names no module, so it is unchanged. |
| 2 | `62efcd3` | Packages by subdomain (below). |
| 3 | `3c441d2` | Value objects nested in their owner (below). |
| 4 | `874c637` | Every test Given / When / Then; fakes in files of their own. |

### Packages and what depends on what

As they were after this pass. Section 12 (the package pass) has the packages as they are now.

Kernel (`com.yonatankarp.reroll.kernel`), no root-package file left:

| Package | Holds |
|---|---|
| `dice` | `Dice` (+ `Dice.Roll`), `SeededDice`, `RngState` |
| `version` | `Version`, `CaretRange` |
| `plugin` | `PluginId`, `SystemRequirement` |
| `content` | `ContentId`, `ContentKind`, `Issue` |
| `system` | the `GameSystem` seam and all it names, and `SDK_VERSION` |

```
dice    -> (nothing)
version -> (nothing)
plugin  -> version
content -> plugin
system  -> dice, version, plugin, content
```

Story (`com.yonatankarp.reroll.story`), no root-package file left:

| Package | Holds |
|---|---|
| `plot` | An adventure's parts and where a run's story stands among them: `Slug`, `FlagId`, `ResourceId`, `Scene`, `Choice`, `Condition`, `Bounds`, `StoryEffect`, `Effects`, `Clock`, `Faction`, `Npc`, `Secret`, `Clue`, `Variant`, `Beat`, `EncounterOutcomes`, `StoryState`, `StoryEvent`, `EndReason`, and the port `Rules` |
| `finding` | `Finding` and its family (`Duplicate`, `UnknownReference`, `UndeclaredOutcome`, `UncoveredOutcome`, `OutcomeCoveredTwice`, `UnreachableScene`, `NoReachableEnding`), `Reference`, `ReferenceOrigin` |
| `adventure` | `Adventure`, `AdventureResult`, and the checks `Adventure.of` runs: `reachable`, `destinations`, `namedBy`, `coverage` |
| `frame` | `StoryFrame`, `StoryResult`, `run`, `applyFirst` |

```
plot      -> kernel.system
finding   -> plot, kernel.system
adventure -> plot, finding, kernel.system
frame     -> plot, adventure, kernel.system
```

Why `plot` is one package and not `scene`, `clock`, `npc`, `secret`, `effect`, `state`: those six depend on each other in
a ring, and step 3 closes it tighter. An effect names a scene, a clock, an NPC and a secret (`Scene.Id`, `Clock.Id`,
`Npc.Id`, `Secret.Id`); a scene's choices and a clock's thresholds hold effects; a clue lies in a scene; a condition
is asked of a `StoryState`, which is keyed by those same ids. Any cut through that ring is a package cycle, so the
ring is one package and only what hangs off it is split away. `Slug`, `FlagId`, `ResourceId`, `Bounds`, `EndReason`
and `Rules` sit below the ring and could be cut out, but each would be a package of one to three files named for a
building block, so they stay with what uses them. `Faction`, `Variant`, `Beat` and `EncounterOutcomes` are in `plot`
because a `Duplicate` and a `ReferenceOrigin` name their ids, and `finding` must not look up at `adventure`.

Three things moved so that `plot` looks at neither `finding` nor `adventure`, none of them widened past `internal`:
- `Choice.Check.coverage` (internal, built `Finding`s) is now the internal extension `Choice.Check<*, *>.coverage` in
  `adventure/OutcomeCoverage.kt`. `results` stays private; the extension reads the new
  `internal val resultNames: Set<Outcomes.Name>`, the results' names in the order written.
- `namedBy(effects)` and `namedBy(condition)` (internal, built `Reference`s) are in `adventure/NamedBy.kt`.
- `destinations(effects)` (internal) is in `adventure/Reachability.kt`, beside `reachable`.
`Finding`'s KDoc names `Adventure.of` in code font, not as a link, so `finding` imports nothing from `adventure`.

`testing/system-d6` keeps its one flat package: eleven small files of one fixture system.

Tests mirror the main packages. The story's shared fixtures and fakes (`Fixtures.kt`, `Manor.kt`, `Playing.kt`,
`D6Rules.kt`, `TollRules.kt`) are in `story.fixtures` (test sources only), imported by name. `FactionTest` stays in
`plot` and still reads the faction's clocks through an adventure, as before.

### Nested value objects

| Was | Is | |
|---|---|---|
| `EncounterId` | `Encounter.Id` | |
| `OptionId` | `Option.Id` | |
| `OutcomeKey`, `OutcomeName` | `Outcomes.Key`, `Outcomes.Name` | a key and a name are only ever an `Outcomes`' own; `CheckResult` and a check choice hold one |
| `DiceRoll` | `Dice.Roll` | |
| `SceneId` | `Scene.Id` | |
| `ChoiceId` | `Choice.Id` | still only made by `Choice.Id.parse` |
| `ClockId`, `ClockThreshold` | `Clock.Id`, `Clock.Threshold` | |
| `NpcId` | `Npc.Id` | |
| `SecretId` | `Secret.Id` | |
| `FactionId` | `Faction.Id` | |
| `VariantId`, `VariantOption` | `Variant.Id`, `Variant.Option` | |
| `BeatId` | `Beat.Id` | |

Stays top-level, because:
- `FlagId`, `ResourceId`: there is no `Flag` or `Resource` type; an adventure never declares a flag, and a resource is
  an entry in a map.
- `ActorId`, `PluginId`, `ContentId`: there is no `Actor`, `Plugin` or `Content` type.
- `Slug`: shared by every id.
- `Clue`: it belongs to a `Secret` alone, but it has no owner's prefix to lose and is a thing a party finds, with its own
  rule and test; nesting it was not asked for.
- `Bounds`: shared by three kinds of `Condition`. `EndReason`: shared by `StoryState` and `StoryEvent`.
- `CaretRange`, `ContentKind`, `Kind`, `CheckResult`, `SystemResult`, `StoryResult`, `AdventureResult`,
  `EncounterOutcomes`, `Reference`, `ReferenceOrigin`: not one type's own value, or not a value object.

Every validation rule and factory is as it was; only the declaration moved. Inside its owner's file a nested name is
written bare (`Id`). In `Duplicate.kt`, `Reference.kt` and `Condition.kt` the file's own nested classes take the
owners' names (`Duplicate.Scene`, `Condition.Clock`), so the ids are imported under their old names there
(`import …plot.Scene.Id as SceneId`).

How ids print was left alone by the pass and settled in the fix round below: every id now prints as its bare slug.

### Tests

Every `@Test` in the three modules now has `// Given`, `// When`, `// Then`, once each and in that order; expected values
are named `expected…` under Given, results `actual…` under When, and Then holds only assertions over those names
(`actual.message`, `actual.events` of a result bound under When included). Converted in this pass: story
`BoundsTest`, `ChoiceIdTest`, `ClockTest`, `DuplicateIdsTest`, `FactionTest`, `NpcTest`, `SceneTest`, `SlugTest`,
`StoryEffectTest`, `StoryEventTest`, `VariantTest`; every kernel test file but `SystemRequirementTest` and
`SystemDefinitionTest` (already done); both d6 test files.

What a conversion changed about a test, each at least as strong as before:
- A loop of assertions became one comparison of a table of expected values with a table of actual ones, so a
  failure shows every row, not the first.
- Where a test only asked that something be refused (`assertFailsWith` alone, or `assertContains` on part of the
  message), it now compares the whole message (kernel ids, `Option`, `Decision`, `Outcomes`, `PluginId.of`,
  `CaretRange.of`, `ContentId`, `SeededDice`, `GameSystem.resolveCheck`; d6 `D6Encounter`, `GainLuck`, `HasLuck`,
  `ChooseCost`).
- `PluginIdTest.a plugin id written in code must be valid` still takes its expected value from `PluginId.parse`: the rule under
  test is "the same as parse".
- `D6SystemTest.a round of three or four asks the player for a cost` casts the frame to `AwaitDecision` under When where it
  asserted the type before; a wrong frame fails the test either way.

Fakes and fixtures: `CoinSystem` (with `Toss` and `Tossed`) and `Picked` left `GameSystemTest` and `DecisionTest` for
`kernel/system/CoinSystem.kt` and `Picked.kt`. `D6Rules` and `TollRules` already had files of their own. No mocking
library anywhere.

Test counts, before and after: kernel 42 and 42, system-d6 18 and 18, story 70 and 70. One test moved class:
`a plugin id written in code must be valid` from `ContentIdTest` to the new `kernel.plugin.PluginIdTest`, beside `PluginId`.

### Mutation pass

(Corrected in the fix round below: the story figures in the table are what the script reports now, not what its one
full run measured.)

`mutate-restructured.py` (scratchpad) reruns the earlier lists on the new tree. Each list was dumped at `f27057a`,
before anything moved (`rs/M-*.json`: old path, target text, mutant text), and the script carries every mutant to the
file its target now lives in and to the names it now has (`rs/step3.py` holds the rename rules). No mutant was lost.
Run on a clone of the final tree (`874c637`), one Gradle build at a time.

| List | Before (`f27057a`) | After (`874c637`) |
|---|---|---|
| Story (`mutate-story7.py`) | 1199 mutants, 1183 killed, 15 equivalent survivors, 1 that does not compile | the same: 1183 killed, the same 15 survivors, the same 1 that does not compile |
| Kernel (`mutate3.py`) | 47 mutants, 46 killed, 1 equivalent survivor | the same: 46 killed, the same survivor |
| Older kernel and d6 lists (`mutate.py`, `mutate2.py`; 202 mutants still have a target, 39 were stale before this pass) | never recorded | 185 killed, 15 survivors, 2 that do not compile |

Output: `mutate-restructured-story.out`, `-kernel.out`, `-old.out`.

- Story: the one full run (`mutate-restructured-story.out`) measured `killed 1174 survived 15 invalid 10`, not the
  table's figures. Nine of the ten invalid ones (444, 505 to 507, 894 to 898) had stopped compiling in the carrying,
  not through the tests: a mutant that names `UndeclaredOutcome`, `UncoveredOutcome`, `OutcomeCoveredTwice`, `Scene`,
  `Slug` or `results.keys` no longer compiled in a file that now imports differently. The script was then taught to
  spell such a name out in full (`qualify`) and to read `resultNames` (`MOVED`), but only those nine were run again,
  and the output file was never replaced. The validator ported the nine by hand (`v7/ported.py`) and found all nine
  killed. Fix round: the script as it stands carries the nine in those spellings by itself; run on indexes 444, 505
  to 507, 894 to 898 and 1162 it reports nine killed and one invalid (1162, the faction mutant with nothing left to
  mutate), which with the 1174 and 15 of the full run is 1183 / 15 / 1. The whole list is run again in one piece
  with slice 7b (section 11).
- Older lists: their 15 survivors all mutate `D6System`'s definition (its outcome order and group, content folders and
  kind names), which no test has read since the tests that did were replaced in later slices; the 2 that do not
  compile name things later slices removed. `rs/base-old-survivors.py` ran the same 17 on the tree as it was at
  `f27057a`: the same 15 survive and the same 2 do not compile there. So nothing the pass touched let one through.
  They are a gap the fixture system had before this pass, for whoever next works on `testing/system-d6`.

### Fix round (validator findings on the pass)

- **Every id prints as its slug.** `Npc.Id`, `Faction.Id`, `Variant.Id`, `Beat.Id` and `FlagId` have the
  `toString()` the other ids had. Read by `DuplicateIdsTest.a finding prints the id as it was written` (one duplicate of each
  of the eight kinds) and `StoryEffectTest.an effect prints a flag as it was written`.
- **The story's tests read the d6 outcomes from the d6 system.** `fixtures.D6` is `D6System.definition.outcomes`,
  not a second spelling of them, so the outcome order, the group's name and its members are checked by every
  coverage test (three of the fifteen old survivors).
  `D6SystemTest.says its id version outcomes and content kinds` pins the rest of the definition against the TypeScript
  fixture (`oracle-d6-definition.ts`: id, outcome keys, the `notMiss` group, content folders and their id prefixes,
  and each kind's name with its class). `d6:chooseCost` is the one name TypeScript has no word for: its decision
  resumes into a `d6:payCost` frame.
- **Two equal rolls are recorded twice.** `DiceTest.records each roll in order with the range it was rolled in` goes on to a
  second `Roll(6, 5)` (`oracle-dice-equal.ts`), so `rolls` as `recorded.distinct()` fails.
- **Test classes of nested types are named `<Owner><Nested>Test`:** `EncounterIdTest`, `OptionIdTest`,
  `ChoiceIdTest` already were; `OutcomeKeyTest` and `OutcomeNameTest` are now `OutcomesKeyTest` and
  `OutcomesNameTest`. A nested type tested inside its owner's test class (`Clock.Threshold` in `ClockTest`,
  `Variant.Option` in `VariantTest`, `Dice.Roll` in `DiceTest`) has no class of its own to name.
- **Why `plot` cannot be cut by nesting alone, said plainly.** With the ids nested in their owners, `scene`,
  `clock`, `people`, `knowledge`, `effect` and `state` cannot be separate packages: every edge that closes the ring
  goes through a nested id (`StoryEffect` names `Scene.Id`, `Clock.Id`, `Npc.Id`, `Secret.Id`; `Clue` names
  `Scene.Id`; `StoryState` is keyed by all of them; `Scene` and `Clock` hold effects). The two ways out are to
  un-nest the ids into a package below the ring, or to cut only `state` (`StoryState`, `StoryEvent`, `EndReason`,
  `Condition`, `Bounds`, `Rules`) from the parts. **The owner decides between them; nothing was moved.**
- Test counts after the fix round: kernel 42, system-d6 19, story 72.
- Mutation after the fix round, on a clone of its tree: the older kernel and d6 lists (`mutate-restructured.py old`,
  output `mutate-fix-old.out`) give 200 killed, no survivor and the same 2 that do not compile, so all fifteen d6
  definition survivors are gone. Six mutants of this round's own (`mut-a.json`: each new `toString()` printing as it
  did before, and a roll not recorded when an equal one already is) are all killed.

## 11. Slice 7b in detail

The scene's decision, in one sitting: not split again. Oracle for every expected value:
`oracle-story7b.ts` (output in `oracle-story7b.out`), which runs the TS `storyDecision` and `runStoryFrame`
(`engine/story/runtime.ts`), `applyEvent` (`engine/run/turn.ts`) and `validateAdventure`
(`engine/story/adventure.ts`) over the adventure and the stories the Kotlin tests build (`Gatehouse.kt`), with the d6
fixture system. The script stops if the d6 fixture ever grows `rests`, `sceneActions` or `sceneEntered`, which would
put slice 18's options into these rows.

### Design (written before the code)

What the model gains, each because the decision reads it:

| TS (`adventure.ts`) | Kotlin | Rule |
|---|---|---|
| choice `label`, `min(1)` | `Choice.label`, on both `Direct` and `Check` | not blank (a deliberate difference, below) |
| scene `text`, `min(1)` | `Scene`'s text, private; read through `Scene.text(story, rules)` | not empty |
| scene `textVariants`, each `{when, text}` with `text` `min(1)` and `when` required | `Scene.TextVariant(condition, text)`, nested in the one type it belongs to; `Scene.textVariants`, a copy | text not empty; the condition is not nullable |
| the direct choice's `effects` | `Choice.Direct.effects` (it was only reachable as `branches.single()`) | |

`Scene.text(story, rules)` is `sceneText` (`runtime.ts` 181-191): the text of the first variant whose condition
holds, else the scene's own. It sits on `Scene` because it reads nothing else.

`Adventure.of` reports what a text variant's condition names, before the scene's choices, scene by scene
(`adventure.ts` 590). The origin is the same `ReferenceOrigin.InScene` a choice has: TypeScript says no more than
the file either.

The decision, in package `frame`:

- `StoryDecision` (sealed): `Asked(decision)`, `Ending`, `DeadEnd`. TS has `{kind: "ended", reason}` with two
  reasons; two objects cannot hold `Defeat`, which `EndReason` could. Slice 11 turns each into
  `StoryEvent.AdventureEnded` with its `EndReason`.
- `Adventure.offer(story, rules): StoryDecision` is `storyDecision` (`runtime.ts` 246-282), less rests and scene
  actions (slice 18): no current scene (an `IllegalStateException`: the story is at fault, not an argument) and an
  unknown scene throw with TS's words; a scene with no choices is
  `Ending`; otherwise each choice whose condition holds (none is "holds") becomes an option, in the order written,
  with the choice's own id or else its place among ALL the scene's choices; none open is `DeadEnd`; else the kernel
  `Decision` with id `scene:<id>`, the player as actor and the scene's text as prompt.
- The decision resumes into `StoryFrame.ResolveChoice(scene, answer)`, so `StoryFrame` now is a kernel `Frame`:
  `Resume.answered` gives one. The resume is a lambda, not a named class as d6's `ChooseCost` is: the scene's
  decision is never kept on the stack or in a save, it is asked again from the story each time (TS
  `pendingDecision`).
- `Adventure.run` gains the frame: `resolve` (`runResolveChoice`, 299-361) finds the scene (TS's "Unknown scene"),
  then the choice by its id, else by its place when the answer is all ASCII digits (`/^\d+$/`; `Number` of twenty
  digits is past every index, as `toIntOrNull` giving null is), else "Unknown choice"; a direct choice gives one
  `ApplyEffects` of its effects (the frame keeps the goto last, as `effectsFrame` does). Like TS it does not ask
  again whether the choice is open: the `Decision` already refused an answer it did not offer.
- A check choice is on offer like any other, and resolving it stops the run with `TODO` (slice 8 hands it to the
  rule system). Pinned by a test, and unreachable from outside: `run` and `offer` are `internal` until slice 8.

Why `frame` and not a package of its own: the decision and the frame it resumes into are one hand-over, and a
`decision` package would hold two files that both need `frame` for `ResolveChoice`. `frame -> plot, adventure,
kernel.system` stays as it was; nothing new points back.

### Deliberate differences from the TS

- **A choice's label can't be blank.** TS takes `" "` (`min(1)`), and so does its option schema. The kernel's
  `Option` (slice 2) refuses a blank label, so a choice that could be built with one could not be offered; the
  choice refuses it instead.
- **`StoryDecision` has no reason field** (above).
- **No rests and no scene actions among the options, and none resolved** (slice 18). Scene `rest` is not modelled.
- **A check choice cannot be resolved yet** (slice 8).
- **Scene `title`, `art`, `ambience` are not modelled**: nothing in the engine reads them (UI, after B). This
  replaces the 7a table's "scene `title`: 7b".
- A text variant with no condition cannot be written (TS: a schema issue).

### Deferred, with the slice that owns it

| Not built | Slice |
|---|---|
| Resolving a check choice; `Choice.Check`'s check; `run` and `offer` public | 8 |
| `StoryDecision.Ending`/`DeadEnd` to `AdventureEnded`; not asking once the story has ended | 11 (the loop) |
| Rest options, scene actions, hidden options | 18 |
| `Adventure`'s copies of variants (10), beats, encounters (8) | as listed |

### As built

No difference from the design above. Files, story main:

| File | What |
|---|---|
| `plot/Choice.kt` | `label` on both kinds, not blank; `Direct.effects` |
| `plot/Scene.kt` | the text, not empty; `textVariants` (a copy); `text(story, rules)`; nested `Scene.TextVariant(condition, text)` |
| `adventure/Adventure.kt` | `scene(id)` (internal, "Unknown scene"); `inTexts`: what a scene's other texts name, before its choices |
| `finding/ReferenceOrigin.kt` | `InScene` is a scene's other texts or its choices (words only) |
| `frame/StoryFrame.kt` | a kernel `Frame`; `ResolveChoice(scene, answer)` |
| `frame/StoryDecision.kt` (new) | `Asked`, `Ending`, `DeadEnd` |
| `frame/Offer.kt` (new) | `Adventure.offer` |
| `frame/ResolveChoice.kt` (new) | `Adventure.resolve` |
| `frame/RunFrame.kt` | the new frame's line |

Story tests: `frame/OfferTest`, `frame/ResolveChoiceTest`, `plot/ChoiceTest` (new); `SceneTest`, `AdventureTest`
(added to). Fixtures: `Gatehouse.kt` (the adventure of `oracle-story7b.ts` and its 25 stories), and in `Playing.kt`
`Offered`/`offered` (a decision as a test compares it), `Turn` and `answering` (ask, answer, run, fold, ask again).
`choice`, `check` and `scene` in `Fixtures.kt` take a label and give a text by default.

| Test | Pins down | Oracle rows |
|---|---|---|
| `OfferTest.a scene offers each choice whose condition holds in the order written` | 23 stories: each kind of condition closing and opening its choice, a choice with none, ids and places (a place counted among all choices), the first other text that holds (none, one, two at once, a flag set and lowered), a dead end, an ending, and each of those in a story that has ended | "the decision a scene offers" |
| `OfferTest.what only the rule system knows opens a choice and picks a text` | luck absent and 0 to 3, in five stories | "... by the player's luck" |
| `OfferTest.a story that stands nowhere offers nothing`, `a story that stands in a scene the adventure lacks offers nothing` | the two throws, whole message | "nowhere", "lost" |
| `OfferTest.an answer comes back as the scene and the option chosen` | every option of two decisions resumes into `ResolveChoice(scene, that option)` | the `resolve(...)` each row ends in |
| `OfferTest.an answer runs its choice and the story asks again from where that left it` | five trails through `Decision.answered`, every frame and event, to the next decision | "asked, answered, asked again" |
| `ResolveChoiceTest.anAnswerNamesAChoiceByItsIdOrItsPlace` | 26 rows: by id, by place (also of a choice with an id, of a closed one, with zeros before it), from stories nowhere, elsewhere and ended; the goto last | "resolving a choice" |
| `ResolveChoiceTest.an answer that names no choice of the scene is refused` | 24 rows: past the end, twenty digits, 2^32, signs, a point, a space, an exponent, a non-ASCII digit, an unknown id, an id in capitals, an id with more around it or cut short, another scene's id, an ending, an unknown scene | the THROWS rows |
| `ResolveChoiceTest.resolvingACheckStopsTheRunRatherThanSkippingIt` | the `TODO`, from two stories. **Slice 8 deletes it.** | `gate "4"` (TS rolls) |
| `ChoiceTest.a choice of either kind needs a label to be read by` | "", " ", "Go" for both kinds | "direct label", "check label" (" " differs on purpose) |
| `SceneTest.a scene says something`, `what a scene reads as instead says something`, `keeps its other texts when the callers list changes` | the two text rules; the copy | "scene text", "other text" |
| `AdventureUnknownNamesTest.what a scene reads as instead names only what the adventure declares` | unknown first, middle, last; every kind; inside `all` and `any`; before the choices, scene by scene; one text twice | "what a scene's other texts name" |
| `AdventureKeepsItsPartsTest.keeps its parts when the callers collections change` | now also the scenes, read through `offer` | |

No trail takes the gatehouse's "pray" choice: luck is the rule system's state, which the run's loop folds (slice 10).

**For slice 10, a third thing left untyped** (with the two in the 7a validator round): `Decision.answered` gives the
kernel's `Frame`, so the test driver (`answering` in `Playing.kt`) needs a type test to get the `ResolveChoice` back
before it can run it. The loop must keep the story's frame typed through a decision.

**For slice 8:** build the check hand-over in `resolve`, delete `resolvingACheckStopsTheRunRatherThanSkippingIt`
and `startingAnEncounterStopsTheRunRatherThanSkippingIt`, and make `run` and `offer` public.

### Mutation pass

Run after the last edit of main or test code, on a clone of the final tree, one build at a time.

- **The carried story list** (`mutate-restructured.py story`, 1199 mutants, output `mutate-7b-story.out`): 1184
  killed, 14 survivors, 1 that does not compile (1162, as before), none lost. One more is killed than after the
  restructuring: dropping `Adventure`'s copy of its scenes, an equivalent survivor until something read the scenes
  after `of` returned. The other 14 are the same equivalent ones (section 9). The script was taught one new spelling
  (`RESPELT`): fifteen mutants aim at the line that now looks through a scene's other texts before its choices.
- **This slice's own** (`mut-7b-all.json`, run by `mut-hand.py`, output `mut-7b-all.out`): 72 mutants over
  `Choice`, `Scene`, `Adventure`, `Offer`, `ResolveChoice`, `RunFrame` and `StoryFrame`: each rule loosened, tightened
  and dropped; the first, last, only and every other text; texts looked through after the choices, all scenes'
  first, some skipped, reversed, deduplicated; a missing condition closed, a condition inverted or ignored; a place
  counted among the open choices, from 1, or used even where there is an id; the two ends swapped or dropped; each
  part of the decision; ids matched loosely; each guard of a place; the choice's effects dropped or split; the
  check skipped rather than stopped. 70 killed, 2 survivors, both equivalent:
  finding a scene by its id from the end (ids are one scene's alone in a built adventure), and lowering the case
  of the answer handed to the frame (a decision only passes on an answer it offered, and an option's id is a slug
  or digits).
- Earlier passes of this slice left two real survivors, each killed by a better row: an answer that only starts
  with, ends with or is the start of a choice's id (`prying`, `re-pry`, `pr`), and two open choices that read the
  same (the yard's).

Test counts after slice 7b: kernel 42, system-d6 19, story 86.

### Slice 7b, validator round

- **The order a choice's effects reach the frame in was pinned by nothing**: reversing them in `resolve` survived,
  since every gatehouse choice had at most one effect beside its goto. The yard gains a third choice, "Climb the
  wall" (closed by the flag `jammed`, which no story here sets, so no decision changes), written
  `[setFlag climbed, goto road, setFlag seen, goto gate, adjustAttitude crow]`. Oracle rows `yard "2" @ in the yard`
  and `@ at the gate`: `apply[setFlag(climbed,true) setFlag(seen,true) adjustAttitude(crow,1) goto(gate)]`. The row
  past the yard's end is now `yard "3"`. The reversing mutant fails `anAnswerNamesAChoiceByItsIdOrItsPlace`.
- `Scene.textVariants` and `Choice.Direct.effects` are `internal`, as `resultNames` is: nothing outside the module
  reads them.
- `StoryFrame.ResolveChoice` has an internal constructor, and `@ConsistentCopyVisibility` makes its `copy` internal
  with it: on Kotlin 2.5.0 a data class's `copy` stays public beside a non-public constructor (KT-11914, a warning
  only) unless the class says so. Outside the module only a decision's answer makes one, so no caller can resolve a
  choice that was closed. It is the only data class in `kotlin/` whose constructor is not public.
- The d6 tests and `DecisionTest` bind `events`, `frames` and `message` under `// When` (rule 9).

Owed to later slices:

| Slice | What |
|---|---|
| 8 | Add a check choice WITH its own id to the gatehouse and pin finding it by id: the mutant `it.id?.toString() == answer && it is Choice.Direct` survives today, since the only check choice is found by place. |
| 10 | `begin()` then `offer` throws "The run has no current scene", and a story that entered an undeclared scene throws "Unknown scene …": the loop must enter the start scene before it asks, or `offer` must return a sealed result. |
| 10 | `StoryResult.systemFrames: List<Frame>` also takes a `StoryFrame` now that `StoryFrame : Frame`: the loop's types must keep the two lists apart. |
| save | A `Decision` whose resume is a lambda (the scene's) must be refused when it is wrapped in `AwaitDecision`: it cannot be written to a save. |

## 12. Package pass

A behaviour-preserving pass over the packages, after slice 7b's validator round (`025a666`). No rule, message,
factory, event or simple name changed, and no test was added, dropped or rewritten: a test file changed only in its
`package` and `import` lines. `rename-map.md` has every old fully-qualified name and its new one.

| Step | Commit | What |
|---|---|---|
| 1 | `e599571` | Run state in a package of its own, behind a read interface |
| 2 | `4187ce1` | `story.plot` is `story.scene` |
| 3 | `d2b89d6` | `kernel.system` cut by what depends on what |

### Story (`com.yonatankarp.reroll.story`)

| Package | Holds |
|---|---|
| `scene` | What an adventure is written in: `Scene` (+ `Id`, `TextVariant`), `Choice`, `Condition`, `Bounds`, `StoryEffect`, `Effects`, `Clock`, `Faction`, `Npc`, `Secret`, `Clue`, `Variant`, `Beat`, `EncounterOutcomes`, `Slug`, `FlagId`, `ResourceId`, and the two things it asks of a run: `Rules` (the rule system) and `Story` (where the story stands) |
| `state` | `StoryState`, `StoryEvent`, `EndReason` |
| `finding` | `Finding` and its family, `Reference`, `ReferenceOrigin` |
| `adventure` | `Adventure`, `AdventureResult`, and the checks `Adventure.of` runs |
| `frame` | `StoryFrame`, `StoryResult`, `StoryDecision`, `run`, `applyFirst`, `offer`, `resolve` |

```
scene     -> kernel
state     -> scene, kernel
finding   -> scene, kernel
adventure -> scene, finding, state, kernel
frame     -> scene, state, adventure, kernel
```

**The read interface.** `scene.Story` has the five questions a `Condition` asks and nothing else: `visits(scene)`,
`flag(flag)`, `clock(clock)`, `attitude(npc)`, `resource(resource)`. `Condition.holds` and `Scene.text` take a
`Story`; `StoryState` implements it. `revealed`, `scene` and `ended` are not on it: no condition reads them. This
was the one edge from the adventure's parts into the state, so `scene` now looks at the kernel only.

**Why `scene`, and why it does not join `adventure`.** "Plot" is in neither `docs/technical-design.md` nor the
TypeScript engine. The design names this bounded context "Adventures and scenes" and says an adventure is written
as a "scene graph"; its language for the context is the list of what this package holds (scene, choice, flag,
clock, attitude, resource, secret, clue, beat, variant, NPC). So the root and its factory are `adventure`, and what
it is made of is `scene`: the scenes, and everything their choices, conditions and effects name by id. Merging the
two would be a cycle twice over: `finding` names the parts' ids and `Adventure.of` returns findings
(`adventure -> finding -> scene`), and `Adventure.begin` gives a `StoryState`, which is keyed by the parts' ids
(`adventure -> state -> scene`). Taking `finding` and `state` in as well would put 37 files of four subdomains in
one package, which is what step 3 undoes in the kernel.

### Kernel (`com.yonatankarp.reroll.kernel`)

`kernel.system` held 23 of the kernel's 33 files. Nothing in it was `internal`, so no cut widened anything.

| Package | Holds |
|---|---|
| `actor` | `ActorId` |
| `encounter` | `Encounter` (+ `Id`) |
| `frame` | `Frame`, `SystemFrame` |
| `event` | `GameEvent`, `SystemEvent`, `NarrativeEvent` |
| `decision` | `Decision`, `Option` (+ `Id`), `Resume`, `AwaitDecision` |
| `check` | `Check`, `CheckResult`, `Outcomes` (+ `Key`, `Name`) |
| `system` | The seam itself: `GameSystem`, `SystemDefinition`, `Kind`, `SDK_VERSION`, `RunSetup`, `SystemResult`, and the state, effect and predicate a system brings (`SystemState`, `SystemEffect`, `SystemPredicate`) |
| `dice`, `version`, `plugin`, `content` | as before |

```
actor, encounter, frame, dice, version -> (nothing)
event    -> actor, encounter
decision -> actor, frame
check    -> event, frame
plugin   -> version
content  -> plugin
system   -> actor, encounter, frame, event, decision, check, dice, version, plugin, content
```

How the cut was found: `GameSystem` names nearly everything, so whatever it names had to leave or stay as a
whole. `SystemEvent` and `SystemFrame` could not stay with the seam: a `CheckResult` and a `NarrativeEvent` are
made of them, and the seam names `CheckResult`, so they sit with `GameEvent` and `Frame`. `SystemResult` is what a
system's handler gives back and nothing below the seam reads it, so it stays. `actor` and `encounter` are one file
each: three packages read each of them (`event`, `decision`, `system`; `event`, `system`, the story), and putting
either in one of its readers would point the other readers at that package for an id.

### Tests

Test sources mirror the main packages, and the per-module counts are as before the pass: kernel 42, system-d6 19,
story 86.

- Kernel: `ActorIdTest` in `actor`; `EncounterIdTest` in `encounter`; `DecisionTest`, `OptionTest`, `OptionIdTest`
  and the fake `Picked` in `decision`; the three `Outcomes*Test` in `check`; `GameSystemTest`,
  `SystemDefinitionTest` and the fake `CoinSystem` in `system`.
- Story: `StoryStateTest` and `StoryEventTest` in `state`; the rest of `plot` in `scene`. `Playing.kt` (the driver
  that asks, answers, runs frames and folds events) left `fixtures` for the `frame` tests, whose subject it drives.
- What test code declares depends one way: every test package reads `fixtures`, the `adventure` tests read the
  `frame` tests' `offered`, and `fixtures` reads no test package. `fixtures` reads main `scene`, `state`, `finding`
  and `adventure`, and no longer `frame`.
- Three tests still read main code above their subject's package, as they did before: `FactionTest` (`scene`) pins
  a faction's clocks by the findings of `Adventure.of`; `ConditionTest` (`scene`) reaches `state` through the
  fixtures `opening()` and `busy()`, which build the `StoryState` a condition is asked of; and
  `AdventureKeepsItsPartsTest.keeps its parts when the callers collections change` reads the adventure's scenes through `frame.offer`
  and what it reveals through `frame.run` of a `StoryFrame.ApplyEffects`. Each needs that reader to see what it
  pins. A later slice that gives any of them a nearer reader should move it.
- `Scene.text` (`scene`) is pinned only from `OfferTest` (`frame`), as it was before the pass: the pass did not
  change that.

### Mutation pass

Run on a clone of `d2b89d6`, one build at a time, with the lists and scripts of the earlier passes. The scripts
find a mutant's file by its name wherever it now lies, so they needed three changes: `story: StoryState` in a
target is respelt `story: Story`; a mutant that spells a name out in full spells it by its new package
(`rs/fqn-package-pass.json`); and 7b's list has the reversing mutant of the validator round as its 73rd.

| List | Before the pass | After | Output |
|---|---|---|---|
| Story (`mutate-restructured.py story`, 1199) | 1184 killed, 14 equivalent, 1 does not compile | 1183 killed, the same 14, 2 do not compile | `mutate-pp-story.out` |
| Kernel (`mutate-restructured.py kernel`, 47) | 46 killed, 1 equivalent | the same | `mutate-pp-kernel.out` |
| Old kernel and d6 (`mutate-restructured.py old`, 202) | 200 killed, 2 do not compile | the same | `mutate-pp-old.out` |
| Slice 7b's own (`mut-7b-all.json`, 72, now 73) | 70 killed, 2 equivalent | 71 killed, the same 2: the new one is the reversing mutant | `mut-pp-7b-all.out` |

The one story mutant that moved from killed to not compiling is 265, `Condition.Visited` asking
`story.scene == scene` instead of counting visits: `Story` has no `scene` to ask, so the compiler now refuses what
a test used to catch. Mutant 926 names `Outcomes.Key` in full, did not compile under its old package in the first
run (that run's output shows it as invalid), and is killed once respelt. No test was touched to get these figures.


## 13. Slice 8 in detail

Checks, encounters, the director's beats and companions, in one sitting. Oracle for every expected value:
`/private/tmp/claude-501/s/881077021664/scratchpad/slice8/oracle-story8.ts` (output `oracle-story8.out`, 1125 lines),
which runs the TS `runStoryFrame` and `storyDecision` (`engine/story/runtime.ts`), `applyEvent`
(`engine/run/turn.ts`), `rollCompanions` (`engine/story/companions.ts`) and `validateAdventure`
(`engine/story/adventure.ts`) over the adventure and the stories the Kotlin tests build (`Ford.kt`), with the d6
fixture system, alone or with its `resolveCheck` and `startEncounter` scripted or watched. The script stops if the d6
fixture ever grows `rests`, `sceneActions` or `sceneEntered` (slice 18). Beside each row for people it prints the row
as the Kotlin table spells it (lines starting `KT`), and `gen-tests8.py` writes those into the test files between
`// <name>` markers, so no row of the five big tables or of the trails was typed by hand.

### What the plan left open, and what was decided

The plan's line for this slice names `ResolveChoice`, `AfterEncounter`, the derivation of `EncounterOptions`, beats
firing once by weight, and `rollCompanions`. Everything below it had to be designed here.

- **Two more type parameters.** A check and an encounter are the rule system's own classes, as an effect and a
  predicate are (section 9). A story that held a bare `Check` could only hand it to `GameSystem.resolveCheck(asked:
  AnyCheck, …)` through a cast. So `Choice`, `Scene`, `Adventure`, `AdventureResult` and `Rules` gain `C : Check`, and
  `EncounterOutcomes`, `Adventure`, `AdventureResult` and `Rules` gain `N : Encounter`. `Choice.Direct` is a
  `Choice<E, P, Nothing>`. `StoryFrame` and `StoryResult` hold neither and stay as they were.
- **The system's encounter sits beside its outcomes** (owed by slices 4 and 6). TS keeps two lists, `encounters` and
  `encounterOutcomes` ("only those that declare one"). `EncounterOutcomes<E, N>` now holds the encounter itself where
  it held its id, and one with no `onVictory`, `onDefeat` or `onFlee` is TS's encounter with no outcomes on record.
- **The port.** `Rules.resolve(check, dice): CheckResult` and `Rules.start(encounter, options): SystemResult`. Whoever
  runs the story (slice 10) implements them over the system (`resolveCheck`, `startEncounter`); the tests' `D6Rules`
  does. `Adventure.run` takes the dice, for the check and for the director, and rolls for nothing else.
- **Where the new kernel types went.** `Encounter.Outcome` and `Encounter.Options` are nested in `Encounter`
  (rule 10), in `kernel.encounter`, which still depends on nothing. `NarrativeEvent.EncounterEnded` carries the
  outcome.
- **`CheckResolved` is a story event.** The plan (section 2, "designed but not built") put it among the kernel's
  `NarrativeEvent`s. Since the package pass that would be a cycle: `kernel.check` reads `kernel.event` (a
  `CheckResult` is made of `SystemEvent`s), and the event would name `Outcomes.Key`. Only the story emits it
  (`runResolveChoice`), nothing in `engine/`, `plugins/` or `app/` reads it, and it folds into nothing: the same
  case as `ClueRevealed`. So it is `StoryEvent.CheckResolved(outcome)`.
- **How the story learns an encounter is over.** TS's `applyEvent` writes `story.encounterOutcome` when it folds the
  system's `encounterEnded`. Kotlin's `StoryState` folds only `StoryEvent`s, so it gains one overload:
  `apply(event: NarrativeEvent.EncounterEnded)`, the one thing of the rule system's that the story keeps. It is
  `StoryState.lastEncounter`, null while no encounter has ended. Nothing clears it, as in TS.
- **Nothing to do is no frame.** Section 9 left this to slice 8. Where TS pushes `effectsFrame([])` (a defeat with no
  `onDefeat`, a flight from nowhere, a win with nothing planned), `afterEncounter` asks for no frame at all.
  `ApplyEffects` still cannot be empty.
- **`Party`.** `rollCompanions(dice, count, candidates)` takes whatever it is given, and the rule that makes its
  arguments fit is in `AdventureInfoSchema` (`party.size` 1 to 8; `party.companions`, when given, at least one and at
  least `size - 1`), which slice 4 deferred to here. Both are now one value object, `story.party.Party(size,
  candidates)`, which cannot be built unless it can be filled, with `companions(dice)` drawing them. It is a package
  of its own (`party -> kernel`): nothing of the scene graph names it and it names nothing of the scene graph.

### Every TS behaviour in scope

| TS (`runtime.ts` unless said) | Kotlin | Test |
|---|---|---|
| `runResolveChoice` for a check, 340-360: `resolveCheck`, the system's events then `checkResolved`, the system's frames then the result's effects | `resolve` in `ResolveChoice.kt` | `ResolveCheckTest` |
| `resolveResults`, 284-297: the result named for the outcome, else for a group it is in; else `No result covers the outcome "x"` | `Choice.Check.result(outcome, outcomes)`; the adventure keeps the `Outcomes` it was checked against | `ResolveCheckTest` (wading names keys, leaping a group), `a check that comes out as nothing the system declares has no result` |
| a check choice found by its own id (owed by 7b) | unchanged code | the ford's `leap`, by id and by place, in `ResolveCheckTest` and the trails |
| `case "startEncounter"`, 422-459: unknown encounter; `canFlee`; `standOffWins`; `defeatContinues`; the system's events and frames; `story:afterEncounter` when outcomes are planned or the party can flee, else the rest as it was | `start` in `StartEncounter.kt` | `StartEncounterTest` |
| `runAfterEncounter`, 516-543 | `afterEncounter` in `AfterEncounter.kt` | `AfterEncounterTest` |
| `story:enterScene` asks for the director, 617 | `run` | `RunFrameTest.entering a scene says so and gives the director its turn` |
| `runDirector`, 545-574: nowhere or in an ending, nothing; beats not fired whose condition holds; no roll when none; one roll below the sum of weights; `beatFired`, enter its scene | `direct` in `Director.kt` | `DirectorTest` |
| `applyEvent`: `encounterEnded` (`turn.ts` 73), `beatFired` (136) | `StoryState.apply` (both overloads), `fired(beat)`, `lastEncounter` | `StoryStateTest` |
| `rollCompanions`, `DEFAULT_COMPANIONS`, `DEFAULT_PARTY_SIZE` (`companions.ts`); `party` (`adventure.ts` 218-237) | `Party`, `Companion` | `PartyTest`, `CompanionTest` |
| `EncounterOptions` (`kernel/system.ts` 345-354) | `Encounter.Options` | `EncounterOptionsTest`, `StartEncounterTest` |
| `assertOwnEvents` on a check's and an encounter's events | cannot be written: a system's events are its own classes (0.1) | types |
| rests and scene actions in `runResolveChoice`, 307-333; `system.sceneEntered`, 607 | deferred: 18 | |

`Adventure.run` and `Adventure.offer` are public now, and the two tests that pinned a `TODO`
(`startingAnEncounterStopsTheRunRatherThanSkippingIt`, `resolvingACheckStopsTheRunRatherThanSkippingIt`) are deleted.

### Files

Kernel: `encounter/Encounter.kt` (`Outcome`, `Options`), `event/NarrativeEvent.kt` (`EncounterEnded.outcome`).
`testing/system-d6`: `D6System` says an encounter with no foe left was won.

Story main:

| File | What |
|---|---|
| `scene/Rules.kt` | `Rules<E, P, C, N>`: `resolve`, `start` |
| `scene/Choice.kt` | `C`; `Choice.Check.check`; `result(outcome, outcomes)`; `isOpen(story, rules)` |
| `scene/Scene.kt`, `scene/Condition.kt` | type parameters only |
| `scene/EncounterOutcomes.kt` | holds the system's encounter |
| `state/StoryEvent.kt` | `BeatFired`, `CheckResolved` |
| `state/StoryState.kt` | `fired(beat)`, `lastEncounter`, `apply(NarrativeEvent.EncounterEnded)` |
| `adventure/Adventure.kt`, `AdventureResult.kt` | `C`, `N`; keeps `outcomes`; `encounter(id)` (internal, nullable: after an encounter TS takes an unknown one for one with nothing planned); `beats` internal |
| `frame/StoryFrame.kt` | `Director`; `AfterEncounter(encounter, effects)`, its list a copy |
| `frame/RunFrame.kt` | public, takes the dice; the three new lines |
| `frame/ResolveChoice.kt` | the check |
| `frame/ApplyEffects.kt` | hands a `StartEncounter` to `start`; `following` is internal |
| `frame/StartEncounter.kt`, `frame/AfterEncounter.kt`, `frame/Director.kt` (new) | one function each |
| `frame/Offer.kt` | public; asks `Choice.isOpen` |
| `party/Party.kt`, `party/Companion.kt` (new) | |

```
scene     -> kernel
party     -> kernel
state     -> scene, kernel
finding   -> scene, kernel
adventure -> scene, finding, state, kernel
frame     -> scene, state, adventure, kernel
```

Kernel packages are as section 12 has them: `encounter` still depends on nothing, and `event -> actor, encounter`.

### Deliberate differences from the TS

- **`CheckResolved` is the story's event, not a narrative one** (above).
- **The kernel's `GameSystem.startEncounter(encounter)` is not given the options yet.** The story's port carries
  them, and a test pins every combination the story derives. No system built so far reads them (TS's d6 ignores
  its third argument too), so a parameter on the kernel seam would have no reader. The first system that fights by
  them (D&D, slice 23) widens the seam, as slice 7a left the dice for a system effect.
- **`EncounterEnded` always says how it ended.** TS's `outcome` is optional and absent means won, which was save
  compatibility. `D6System` says `Victory`.
- **A stand-off cannot be said to win where the party cannot flee.** `Encounter.Options(canFlee = false,
  standOffWins = true, …)` throws. TS's interface would take it; `runApplyEffects` never makes it.
- **No empty frame** (above). A run's log of frames pushed would differ; saves are a clean break.
- **`fired` answers whether a beat has fired.** TS keeps a list that could hold a beat twice; nothing reads it but
  `includes`.
- **Which result covers an outcome is looked for in the order the results are written.** TS looks for the outcome's
  own key, then through the system's groups in the system's order. `Adventure.of` lets exactly one result cover
  each outcome, so in a built adventure the two cannot differ, and `result` is internal.
- **A party is checked when it is made.** TS's `rollCompanions` with fewer candidates than places draws
  `dice.below(0)`, which throws, and `startRun` has a second check ("Not enough companions to fill the party") for
  a party the schema already refused. Neither state can be built. `Party` reports the first thing wrong with it,
  in its own words, where the schema reports every issue.
- **A companion's id is the key it is drawn under**, an `ActorId` (`companion-1`, …), not a field: TS's
  `CompanionProfile` repeats the id that `state.companions` already keys it by.
- **The check choice with an id is the ford's, not the gatehouse's.** Slice 7b asked for one in the gatehouse;
  adding a choice there would move every place its 7b rows name. The ford's `leap` is found by its id and by its
  place (`1`) in `ResolveCheckTest`, and the mutant slice 7b named (`… && it is Choice.Direct`) is killed.
- **A check answered with a group's name has no result.** When a rule system answers a check with the name of a
  group (`notMiss`) and not a declared key, TS's `resolveResults` finds `results["notMiss"]` and carries on;
  `Choice.Check.result` throws `No result covers the outcome "notMiss"` (`scene/Choice.kt`), since a group's name
  is not a member of any group. A group's name is not an outcome: the kernel's `GameSystem.resolveCheck` refuses
  any outcome the system never declared, so this is reachable only through the bare `Rules` port, and the slice
  that implements `Rules` over a `GameSystem` (18) must call `resolveCheck`, never `decideCheck`.
- **`direct` throws on a dice answer at or above the total weight** (`NoSuchElementException` from `first`); TS's
  `runDirector` falls out of its loop and returns nothing. Real dice answer below what they are asked, so only a
  fake can give one.
- Still as built before: a system effect and `startEncounter` are given no dice and no state (section 9).

### Corrections to earlier sections

- Section 6's deferral table sends `Npc.name`, `pronouns` and `motive` to "8 (companions)". Companions are not NPCs
  in TS: they come from `party.companions` or the game's own six. Nothing in the engine reads an NPC's name,
  pronouns or motive, so they stay unmodelled with the rest of what only the UI shows.
- Section 2's table puts `NarrativeEvent.CheckResolved` in the kernel: see above.

### Tests

Story fixtures: `Ford.kt` (the adventure of `oracle-story8.ts` and its 17 stories), `LoadedDice` (answers what it is
loaded with and remembers each count asked; loaded with nothing it refuses, so it also shows that nothing was rolled),
`WatchedRules` (the d6 system, remembering each check and encounter handed over) and `ScriptedRules` (every check
comes out one way with two events of the system's, every encounter is over as it starts, and either may ask for
frames of the system's own). `Playing.kt`'s driver is the class `Playthrough`, which now
folds the end of an encounter into the story as well as the story's own events.

| Test | Pins down | Oracle rows |
|---|---|---|
| `ResolveCheckTest.a check is rolled by the rule system and the result named for its outcome waits` | 48 rows: both checks of the bank, the leap by id and by place, from four stories, eight seeds each: events, the result's effects (goto last), and the one roll below 6 | "a check resolved by the d6 system" |
| `ResolveCheckTest.what the rule system makes of a check is handed on whole beside the storys own event and frame` | 6 answers and outcomes: the system's two events in its order, then the story's; with no system frame and with two different ones | "a check as scripted" |
| `ResolveCheckTest.the rule system is handed the choices own check` | high risk for wading, low for leaping | the same rows' `asked` |
| `ResolveCheckTest.a check that comes out as nothing the system declares has no result` | the throw, whole message, for both checks | "=> fumble" |
| `StartEncounterTest.the rule system is told what the adventure has planned for the encounters end` | 37 rows: five encounters (nothing planned, a victory, a defeat, a flight, all three) from eight stories (nowhere, choices open, every choice closed with luck absent, 0 and 1, an ending, a scene the adventure lacks) | "starting an encounter" |
| `StartEncounterTest.the story waits for the end of an encounter it has a say in`, `what was still to happen waits for the end too` | the same rows, with nothing and with two effects still to happen: the system's event and frame first, then the wait or the rest, in the order written | each row's two lines |
| `StartEncounterTest.what the rule system makes of the start of an encounter is handed on whole beside the storys wait` | the rats and the mob, won and fled: two events and two different frames of the system's, in its order | "starting an encounter as scripted" |
| `StartEncounterTest.an effect can only start an encounter the adventure has`, `aStoryThatStandsInASceneTheAdventureLacks…` | the two throws | "bandits @", "@ lost" |
| `AfterEncounterTest.how the encounter ended decides what the story does next` (since section 22, sixteen scenarios in its place) | 240 rows: six encounters (one the adventure lacks; each end the adventure wrote does two things beside its goto, written first, in the middle or last) by five lists still to happen (none, one, two, one twice, a goto first) by eight stories (no encounter ended, won, beaten, fled, fled then won, fled from nowhere, fled in a scene the adventure lacks, nowhere) | "after an encounter" |
| `AfterEncounterTest.what the adventure planned is found by the encounters exact id`, `StartEncounterTest.an encounter is started by its exact id` | an id in capitals, with a space or a dash after it, or cut short names no encounter | "an encounter is known by its exact id" |
| `DirectorTest.the director cuts to one of the beats that can fire the heavier the likelier` | 46 rows: 16 stories and lucks, every answer the die can give in each; what the die was asked | "the director" |
| `DirectorTest.the director has no turn in a scene the adventure lacks` | the throw | "lost" |
| `PlaythroughTest.a story plays out through checks encounters and beats` | 8 trails, 32 turns, every event in order and every decision | "trails" |
| `PlaythroughTest.the die is rolled only for the director in the order the story comes to it` | each count the die was asked, in order | "the die was asked" |
| `PlaythroughTest.the rule system is handed each encounter and each check as the story comes to it` | options and checks along each trail | "options", "checks" |
| `RunFrameTest.entering a scene says so and gives the director its turn` | seven entries, one into a scene the adventure lacks | "entering a scene" |
| `StoryStateTest.a beat fired and an encounter ended are kept and a check resolved is not` | 13 folds onto the far bank, three of them a beat, an end and a check one after another | "folding the new events" |
| `StoryStateTest.the end of an encounter changes nothing else`, two rows more in `each event changes its own part and nothing else` | onto the busy story and the ended one | "... onto the busy story" |
| `StoryFrameTest.the wait for an encounter keeps what was still to happen when the callers list changes` | the copy, an effect written twice kept twice | |
| `AdventureKeepsItsPartsTest.keeps its beats and encounters when the callers lists change` | the two copies, each through its reader | "on the bank, luck null, die 2", "mob @ on the bank" |
| `PartyTest.a companion is drawn for every place beside the players and nobody twice` | 24 rows: three seeds by eight parties (default, sizes 1, 2, 7, own candidates at sizes 1 to 4): who, under which id, and every roll | "the companions drawn" |
| `PartyTest.a party is of one to eight and names enough companions to fill it` | 22 rows | "what a party may be" |
| `PartyTest.keeps its companions when the callers list changes`, `CompanionTest.a companion has a name and pronouns` | the copy; `""` refused and `" "` taken for each | "companion …" |
| `EncounterOptionsTest.a stand off is only won where there is a way out` | all eight ways to fill the three in | the six that "starting an encounter" shows |
| `D6SystemTest.a round with no foes ends the encounter` | the end is a victory | as before (TS: no outcome means won) |

The order dice are drawn in: a check draws once, inside the system; the director draws once, and only when a beat can
fire; nothing else draws. `ResolveCheckTest` and `PartyTest` compare the rolls of seeded dice with TS's, and
`DirectorTest` and `PlaythroughTest` compare every count the die was asked.

Test counts after slice 8: kernel 43, system-d6 19, story 110.

### Mutation pass

One mutant at a time on a clone of the tree, one build at a time, each list run whole after the last edit of main
code. Scripts, lists and outputs are in `scratchpad/slice8/`. Three tests were added after the lists ran, each for a
survivor (below); a test added can only kill more, and the mutants they aim at were run again.

- **This slice's own** (`mut8.py` writes `mut8.json`, run by `mut-hand.py`, output `mut8.out`; `mut8-rerun.json`,
  `mut8-d6.json`): 255 mutants over `Encounter.Options`, `D6System`, `Choice` (`isOpen`, `result`), `StoryState`,
  `start`, `afterEncounter`, `direct`, `resolve`, `run`, `StoryFrame.AfterEncounter`, `applyFirst`, `Adventure`
  (`encounter`, the two copies), `offer`, `Party` and `Companion`: each rule loosened, tightened and dropped; each
  term of `canFlee`, of the options and of the wait dropped, swapped for another outcome's, or made constant; the
  rest dropped, reversed, doubled, or run without waiting; each outcome's branch given another's effects, the
  choice's effects before, after or instead; the default retreat always or never; beats reversed, sorted, cut to one,
  fired ones kept, conditions ignored or inverted; the roll below the count, the heaviest weight, the sum plus one,
  made twice, or as `roll`; each comparison of the walk through the weights; the system's events and frames
  dropped, reversed, doubled, the story's event before them; the wrong result, every result, no result; a companion
  drawn without being taken out, from the front, from the back, by `roll`; every bound of a party; each default
  companion moved, dropped or changed. 251 killed, 4 survivors, all equivalent:
  - `result` finding the last result that covers the outcome: `Adventure.of` lets exactly one cover it.
  - `start` leaving `onFlee` out of "the adventure planned an end": where it wrote a flight the party can flee, and
    either is enough for the story to wait.
  - `Adventure.encounter` finding the last encounter of that id: ids are one encounter's alone in a built adventure.
  - `Party` drawing with `dice.roll(n) - 1`: that is `dice.below(n)`.
- The first run of that list (247 mutants) left nine real survivors, each closed: a beat fired or a check resolved
  wiping how the last encounter ended (three folds one after another in `StoryStateTest`); the rest reversed on its
  way into the wait, and where there is no wait (two effects still to happen in `StartEncounterTest`); the system's
  frames reversed at an encounter's start (`what the rule system makes of the start of an encounter is handed on whole beside the storys wait`, with a scripted start
  that asks for two frames); an outcome's effects reversed, and the choice's (each end the ford writes now does two
  things beside its goto, and `AfterEncounterTest` gained the lists "two" and "one twice"); the system's events
  reversed at a check (`ScriptedRules` gives two); the wait's effects deduplicated (the copy test writes one twice);
  an encounter found by its id whatever its case (`what the adventure planned is found by the encounters exact id`,
  `an encounter is started by its exact id`).
- **Slice 7b's list**, as its targets are spelt now (`mut-7b-carried.json`, 71 of the 73: one aimed at the `TODO` this
  slice deleted, and one is `Choice.isOpen`'s `?: false`, now in this slice's list; output `mut-7b-carried.out`): 68
  killed, the same 2 equivalent survivors, and 1 that no longer compiles (`ResolveChoice` as a plain class:
  `@ConsistentCopyVisibility`, added after that list was last run, is only allowed on a data class).
- **The carried story list** (`mutate-carried8.py story`, the 1199 of sections 9 to 12 less the 3 that aimed at the
  `TODO` in `applyFirst`; output `mutate-carried8-story.out`): 1182 killed, 12 survivors, 2 that do not compile (265
  and 1162, as before). The script was taught this slice's spellings (`RESPELT`); 14 mutants whose own text needed
  them too did not compile in the run, were written out by hand (`mut8-rerun.json`) and are all killed. The 12
  survivors are the 14 equivalent ones of section 12 less two: dropping `Adventure`'s copy of its beats and of its
  encounters is killed now that the director and an encounter's start read them. The copy of the variants is still
  unread (slice 10).
- **The kernel and d6 lists** (`mutate-carried8.py kernel`, `old`; outputs `mutate-carried8-kernel.out`,
  `mutate-carried8-old.out`), run because `D6System` and `D6SystemTest` changed: kernel, 47 mutants, 46 killed, the
  same 1 equivalent; old kernel and d6, 202 mutants, 200 killed and the same 2 that do not compile. Two of the 200 aim
  at the line of `D6System` that now says the encounter was won, and were written out by hand (`mut8-d6.json`, counted
  among this slice's own above).

### Owed to later slices

| Slice | What |
|---|---|
| 10 | `Adventure.of` takes the adventure's `Party` and `startRun` draws from it with the world dice: nothing reads a party until then, so the adventure does not hold one. |
| 10 | The loop folds every `NarrativeEvent.EncounterEnded` into the story (`StoryState.apply`) as well as into the system. The test driver (`afterAll` in `Fixtures.kt`) does it with a type test, like the two families of events section 9 left untyped. |
| 18 (new number, 14.6) | Whoever implements `Rules` over a `GameSystem` (`SystemRules`) must call `resolveCheck`, not `decideCheck`: it refuses an outcome the system never declared. Through the bare port such an outcome reaches `Choice.Check.result`, which throws "No result covers the outcome" as TS does, except for a group's name, where TS carries on (a deliberate difference, above). |
| 18 (new number) | `settle` hands `direct` the step's real dice, which cannot answer at or above the total weight; `direct` throws on such an answer where TS returns nothing (a deliberate difference, above). |
| every slice (standing) | Any new `StoryState` field joins the `Snapshot` of `StoryStateTest` in the slice that adds it, with a busy story that holds it, or a fold that wipes it goes unseen (slice 8's fix round, below). |
| 11 | `partyDefeated` and what `defeatContinues` means for it are the loop's: the story only says whether the adventure wrote a defeat. |
| 15 | `StoryFrame.AfterEncounter` and `StoryFrame.Director` wait on the stack and must be written to a save; `AfterEncounter`'s constructor is public for the load. `StoryState` now also keeps the beats fired and how the last encounter ended. |
| 18 | `sceneEntered` when a scene is entered; rests and scene actions in `resolve`. |
| 23 | `GameSystem.startEncounter` takes `Encounter.Options` (and whatever dice or state the fight needs) with the first system that reads them, and `Rules.start` implementations pass them on. `Encounter.Outcome.Defeat` and `Flee` have no emitter in main code until then. |
| UI | `Npc.name`, `pronouns`, `motive` (above). |

### Slice 8, validator round

The validator failed the slice on one gap. `StoryStateTest.each event changes its own part and nothing else` compared a
snapshot without the beats fired or the last encounter, over a busy story that held neither, so twelve mutants
lived: `fired = emptySet()` in the fold of `ClockAdvanced`, `SecretRevealed`, `AdventureEnded` and `ClueRevealed`,
and `lastEncounter = null` in the fold of those four and of `SceneEntered`, `FlagSet`, `AttitudeAdjusted` and
`ResourceAdjusted`. TS's `applyEvent` keeps both.

- The busy story (`busy()` in `Fixtures.kt`) has now fired the toll beat and fled the mob, and `Snapshot` holds
  `fired` (storm, toll, and luck, which never fires) and `lastEncounter`. `becomingBusy()` is still the eight
  events, as the manor's stories fold them.
- Expected rows: "one event on the busy story that has fired toll and fled the mob" of `oracle-story8b.mts` (the
  slice's oracle with one section added): `applyEvent` on that story and on it ended, printing every key of the
  story that changed. A row for `beatFired("toll")`, already fired, is new; `the end of an encounter changes nothing else`
  now expects the outcome kept and nothing else changed.
- No other test snapshots a `StoryState`: `Kept`, in the same file, already held both.
- All twelve mutants are killed by `each event changes its own part and nothing else`; `fired = emptySet()` in
  `AdventureEnded` also by `the end of an encounter changes nothing else`.
- No test was added: story 110, kernel 43, d6 19.

## 14. Slices 9 onward, re-cut by layer (to milestone A)

Written after slice 8 (`ca637c8`). It replaces the old slices 9 to 16 of section 1. Built so far: slice 9
(section 15), slice 10 (section 16), slice 11 (section 17), slice 12 (section 18), slice 13 (section 19),
slice 14 (section 20), slice 15 (section 21), slice 16 (section 23), slice 17 (section 24), slice 18 (section 25),
slice 19 (section 26), slice 20 (section 27), slice 21 (section 28), slice 22 (section 29), slice 23 (section 30),
slice 24 (section 31), slice 25 (section 32) and slice 26a (section 33). The application and adapters were then
split by role (section 34); the module paths below are as they are since. Then slice 26b (section 35), slice 27
(section 36), slice 28 with 29 (section 37), slice 30 (section 38) and slice 31 (section 39): **milestone A is
reached**.

The layout it is cut for (`kotlin/CLAUDE.md`):

```
domain/kernel   <- domain/story <- domain/run <- application <- adapters/input/*, adapters/output/* <- app/*
      ^-- plugins/dnd, fixtures/system-d6 (kernel only)
```

- `domain/run`: game state, the pure turn step, the start of a run, the log. No I/O, no file format.
- `application`: one use case a file, and the ports they need. A driver (the bot, later the UI) calls use cases and
  nothing below them.
- `adapters/output/*`: YAML content, JSON saves; `adapters/input/*`: the bot. `app/headless` wires them.

TS read for this cut: `engine/run/turn.ts` (531 lines) and `engine/run/save.ts` (315) in full; `engine/tools/bot.ts`
(222) and `engine/tools/headless.ts` (269) in full; `engine/run/loader.ts` (787) by its functions and every issue
message; `engine/shell/session.ts` only for the methods of `Game`; `app/cli/{bot,load-adventure}.ts`; the fixture
manifests; and the D&D plan's seam changes S1 to S12 (`dnd-slices.md` 2.2 on `claude/kotlin-dnd`).

**In sections 0 to 13 a slice number from 9 to 26 is an old number.** The table at 14.6 resolves it.

### 14.1 Where the type parameters are bound

A rule system brings its own classes: state `S`, check `C`, encounter `N`, frame `F`, effect `E`, predicate `P`,
and after slices 10 and 11 its event `V` and its resume `R`. `Adventure` has `E, P, C, N`. Kotlin has no way to
bundle them, so the plan keeps them in as few places as it can:

1. `GameSystem<S, C, N, F, E, P, V, R>` (kernel): the seam.
2. `Game<S, C, N, F, E, P, V, R>` (`domain/run`): one system with one adventure, the TS `RunContext`. Every pure
   function of a run is a member of it or takes it. `GameState`, the stack and the log are generic in what they hold.
3. `BoundTable<…>` and `BoundSession<…>` (`application`): the one generic pair in the application. They implement
   two interfaces with no type parameter, `Table` and `Session`. Every use case and every driver sees only those.
4. One typed seam in each file adapter (`SystemFiles<…>` for YAML, `SystemJson<…>` for JSON), implemented once per
   rule system.
5. One line per installed system in the composition root (`app/headless`), where the concrete classes are known and
   Kotlin infers all eight: it pairs that system's YAML seam with a function from an adventure's id and its
   `Adventure` to a `Table`, and the function builds the `Game` and the `BoundTable` with that system's JSON format
   (as built in 26b, section 35: the YAML adapter reads only the application's ports, so it never builds a
   `BoundTable`, and a `Game` needs the `GameSystem`, which the adapter has no reason to hold).

No cast anywhere: a `Table` is made by generic code that still knows the types, and from then on only its own
methods touch typed values. What it costs:

- The application and the UI cannot read a system's state. Whatever a driver needs of it (a character sheet, the
  board, a tactical answer for the bot) must be a member of `Session` that the system fills through a new seam
  member, added when its reader exists. The TS shell already works this way (`system-ui.ts`).
- A save passes through the application as text it does not read (`SavedText`). So saving is two ports: a typed
  `SaveFormat<…>` held by the `BoundTable`, and a `SaveStore` of named texts.
- `Session` compares by value (the bot's replay check), so `BoundSession` and everything in `GameState` are value
  classes or data classes.
- Three declarations carry eight type parameters (`GameSystem`, `Game`, `BoundTable`), and each adapter seam carries
  the ones it decodes.

### 14.2 Seam changes S1 to S12

| | What | Slice | Before D14? |
|---|---|---|---|
| S1 | handlers are handed the state and the dice, `decidePolicy` too (section 15) | 9, built | yes (D13) |
| S2 | `startEncounter` takes `Encounter.Options` | 9, built | yes (D14) |
| S3 | encounter outcomes: built in slice 8. `PartyDefeated`: in the kernel since a branch of its own merged into the engine branch (`2754e9b`), for D14 to emit; the fold pins it as changing nothing (`GameSystemEventsTest`), and the loop's reaction, `Told(PartyDefeated)` then `AdventureEnded(Defeat)`, is built in slice 20 (section 27; it was built in slice 10 and removed in its fix round, section 16). `ActorDowned`, `LevelGained`: added by D17 and D25, which emit them; the engine has no reader. `ItemGained`, `ItemLost`: never | built (kernel, fold, and the loop: 20) | yes (`PartyDefeated`, built) |
| S4 | content at construction. No kernel change: `class DndSystem(rulebook) : GameSystem<…>` compiles today. The factory is `SystemFiles.system(entries)`, in the Later list with D29, the first system that reads content | none / later | nothing to wait for |
| S5 | a system's own events: `OwnEvent`, `Occurrence`, `applyEvent(state, event: OwnEvent)` (section 16) | 10, built | yes (D13) |
| S6 | typed decisions: `Decision<F, R>`, `Resume<F>`, `OwnResume`, `Next` (section 17) | 11, built | yes: its shape is fixed, before D14 defines `DndResume` |
| S7 | `Decision.policy`. The old engine's settling answers a player's decision marked `policy: true` by the policy, as one for another actor; D&D marks the player's decisions so while the player's side is under control in combat (`controlledChoice`, `plugins/systems/dnd5.5e/core/actions/options.ts`). Until S7 such a decision stops the run as any player's does (slice 18's validator round); slice 20 answers by the policy only a decision for another actor, and adds no `policy` flag, which nothing would read (section 27) | later (D41) | no |
| S8 | typed text answers | later (D26) | no |
| S9 | `RunSetup` with settings and party members | 9 (kernel, built), 17 (run resolves and fills them, built) | yes (D13) |
| S10 | rests, scene actions, `sceneEntered` | later (D22, D23) | no |
| S11 | asking in the middle of a step | later (D31) | no |
| S12 | precedence hook | 33 (built, section 41): `SystemFiles.rank(plugin)`, the adapter's seam, not the kernel's | no |

Slices 9, 10 and 11 are kernel-only and come first, so the D&D track is unblocked through D14 after three sittings.
Each also edits `fixtures/system-d6` and `domain/story` so they still compile, as slice 8 did; nothing else changes
there.

A seam member's reader is by nature outside the kernel. Each of these slices names its reader: a later slice here,
or a D slice. See open question 3.

### 14.3 The slices

Every slice ends with `./gradlew check` green. "Oracle" is a script that runs the named TS over the inputs the
Kotlin tests use. A port's collaborator in a test is a hand-written fake in its own file; no mocking library.

| # | Module | Scope | Depends on |
|---|---|---|---|
| 9 | `domain/kernel` | handlers see state and dice; encounter options; run setup (S1, S2, S9) | 8 |
| 10 | `domain/kernel` | a system's own events (S5) | 9 |
| 11 | `domain/kernel` | typed decisions and typed next steps (S6) | 10 |
| 12 | `domain/kernel` | plugin manifests and choosing a run's plugins | 8 |
| 13 | `domain/kernel` | content entries, replacements, the library | 12 |
| 14 | `domain/story` | the rule system's answer stays typed | 11 |
| 15 | `domain/story` | what a run reads of an adventure at its start | 13, 14 |
| 16 | `domain/run` | `Game`, `GameState`, the run's events, the fold | 15 |
| 17 | `domain/run` | the opening of a run | 16 |
| 18 | `domain/run` | settling | 17 |
| 19 | `domain/run` | answering; `start` | 18 |
| 20 | `domain/run` | the system's own turns: its decisions, policy, defeat | 19 |
| 21 | `domain/run` | the log, replay, what a save holds | 19 |
| 22 | `application` | playing: `Table`, `Session`, two ports, four use cases | 21 |
| 23 | `application` | saves: two ports, two use cases | 22 |
| 24 | `adapters/output/content-yaml` | manifests and scanning | 12 |
| 25 | `adapters/output/content-yaml` | content entries and the system's seam | 13, 24 |
| 26a | `adapters/output/content-yaml` | adventures read from their story files, every issue of an adventure plugin | 15, 25 |
| 26b | `adapters/output/content-yaml` | implements `ContentSource`: selection and scan issues, one table per adventure | 22, 26a |
| 27 | `fixtures/system-d6-files` | d6 read from YAML | 25 |
| 28 | `adapters/output/save-json` | the save format and the file store (built, section 37, with 29) | 23 |
| 29 | `fixtures/system-d6-files` | d6 written to JSON (built in 28, section 37) | 27, 28 |
| 30 | `adapters/input/bot` | the random bot (built, section 38) | 23 |
| 31 | `app/headless` | wiring. **MILESTONE A** (built and reached, section 39; `application` split into `application/port` and `application/usecase` in slice 30's validator round) | 26, 27, 29, 30 |

12 and 13 can run beside 9 to 11. 24 can start after 12. 20 and 21 can run side by side. 30 needs only 23.

#### 9. kernel: what a handler is handed (S1, S2, S9)

**Built: section 15, which says where it differs from the lines below** (`decidePolicy` is handed the dice as
well; `SystemSetting.options`, `default` and `label` are private; two rules added; `PartyMember` is nested as
`RunSetup.Member` since the fix round).

- Module `domain/kernel`, packages `system`, `encounter`.
- `GameSystem`: `decideCheck(asked, state, dice)` and `resolveCheck(asked, state, dice)`;
  `startEncounter(encounter, options, state, dice)`; `runFrame(frame, state, dice)`;
  `applyEffect(effect, state, dice)`; `decidePolicy(decision, state)`.
- `RunSetup.Member(id: ActorId, name, role)` with `Role { Player, Companion }`; `SystemSetting(id, label, options,
  default)` with `resolve(chosen): Option.Id`, the chosen option when it is one of the setting's and the default
  otherwise; `SystemDefinition.settings`; `RunSetup(settings, party: List<RunSetup.Member>, dice)`.
- TS: `kernel/system.ts` (`SystemContext`, `RunSetup`, `SystemSetting`), `resolveSettings` (`turn.ts` 382-398).
- The story's `Rules` does not change: whoever implements it closes over the state and the dice (slice 18).
- Tests: `GameSystemTest` with the kernel's fake `CoinSystem` reading its state, so a check's outcome depends on
  the state handed in; `SystemSettingTest` from an oracle over `resolveSettings` (chosen, unknown, absent; a default
  that is no option, duplicate option ids and no options refused: tighter than TS, which trusts the plugin). The d6
  tests keep every expected value of `oracle-d6.ts`.
- Readers: the loop (18, 20), the opening (17), and D13/D14.
- Settles: section 9 "dice handed to a system effect" (kernel half); slice 8's "23: `startEncounter` takes
  `Encounter.Options`"; section 2's "`SystemSetting`, `RunSetup.settings`, `PartyMember`: slice 10".
- Not built, with no return planned: `SystemContext`, `Content`, `RunSetup.content` (section 2). State and dice are
  parameters, and a system gets its content when it is constructed (S4).

#### 10. kernel: a system's own events (S5, S3)

**Built: section 16, which says where it differs from the lines below** (`NarrativeEvent` is no longer a
`SystemEvent` nor `SystemEvent` a `GameEvent`; `Occurrence` is a `GameEvent` until slice 14; `Occurrence`'s
parameter is bounded by `SystemEvent`; the story's `Rules` returns `SystemResult<SystemEvent>`; `CoinSystem` gained
an event of its own; `PartyDefeated` was not built here: it joined the kernel later, on its own branch, for D14 to
emit; see slice 20).

- Module `domain/kernel`, packages `event`, `check`, `system`.
- `GameSystem` gains `OwnEvent : SystemEvent`; `applyEvent(state, event: OwnEvent)`.
- `Occurrence<out V>` (sealed): `Told(event: NarrativeEvent)`, `Own(event: V)`. `SystemResult<out V>` and
  `CheckResult<out V>` hold `List<Occurrence<V>>`, in the order they happened.
- `NarrativeEvent.PartyDefeated`: not built here (rule 5: no emitter, no reader, no test). It joined the kernel
  later, on its own branch, when D14 needed to emit it, with its fold pinned as changing nothing (slice 20).
- TS: `kernel/events.ts` (`NarrativeEvent`, `NamespacedEvent`), `applyEvent` (`turn.ts` 68-76).
- Deliberate difference: a narrative event is not folded into the system. TS hands the system both families;
  neither d6 nor the D&D reducer `applyOne` has a case for a narrative one (D&D plan, S5). D&D's settle passes do
  run on every event, narrative included: D13 decides how they run without one (section 16, fix round).
- Tests: `CoinSystem` and d6 keep their rows, with events wrapped; `D6System.applyEvent` loses its "anything else
  returns the same state" row, which can no longer be written.
- Readers: 14 (the story passes results on), 16 (the fold), D13.
- Settles: half of the 7a validator's "two families of events behind one marker"; section 2's "`PartyDefeated`:
  slice 11" is not settled here: the event went in for D14, and its reaction goes to slice 20.

#### 11. kernel: typed decisions and typed next steps (S6)

**Built: section 17, which says where it differs from the lines below** (`Next` is in `decision`, not `frame`; the
results' list is `next`; `SystemResult` and `CheckResult` bound their frame by `SystemFrame`; `Next.Ask` is not a
data class until slice 16; the scene's resume stays a lambda and refuses a choice that was not on offer).

- Module `domain/kernel`, packages `decision`, `frame`, `system`, `check`.
- `fun interface Resume<out F : Frame> { fun answered(answer: Option.Id): F }`.
- `class Decision<out F : Frame, out R : Resume<F>>(id, actor, prompt, options, val resume: R)`; `answered` gives `F`.
- `GameSystem` gains `OwnResume : Resume<OwnFrame>`; `decidePolicy(decision: Decision<OwnFrame, OwnResume>, state,
  dice)` (the dice are slice 9's, section 15);
  `nextDecision(state): Decision<OwnFrame, OwnResume>?`.
- `Next<out F, out R>` (sealed): `Run(frame: F)`, `Ask(decision: Decision<F, R>)`. `SystemResult` and `CheckResult`
  hold `List<Next<F, R>>` where they held `List<Frame>`.
- Deleted: `AwaitDecision` (a system asks with `Next.Ask`; the run keeps the wait on its own stack, slice 16),
  and `Kind` with `SystemDefinition.kinds` (no reader: each file adapter names a system's classes in its own
  typed seam, 0.2). Both go into `rename-map.md` when the slice lands.
- d6: `ChooseCost : Resume<D6Frame>`. Story: `offer` gives a `Decision<StoryFrame.ResolveChoice, …>`.
- TS: `DecisionSchema`, `awaitDecision`, `AWAIT_FRAME` (`kernel/system.ts`, `kernel/events.ts`).
- Tests: `DecisionTest` (an answer gives the resume's own frame, no type test in the test); d6's cost decision row,
  which loses its cast `result.frames.single() as AwaitDecision` (`D6SystemTest.kt` 222, rule 3): with `Next.Ask` the
  test opens the decision by an exhaustive `when`.
- Readers: 14, 16, 19, 20, D14 (`DndResume`), D20 (policy).
- Settles: 7b's "third thing left untyped"; the 7b validator's "a decision whose resume is a lambda must be refused
  in `AwaitDecision`" (only a `Decision<OwnFrame, OwnResume>` can be asked by a system, so the scene's decision
  cannot be put on the stack); the 7a validator's "`systemFrames: List<Frame>`" (kernel half).

#### 12. kernel.plugin: manifests and choosing a run's plugins

**Built: section 18, which says where it differs from the lines below** (`Selection` is in a package of its own,
`selection`, since `system` reads `plugin`; a manifest holds its `system` and no `kind`, which arrives with its
first reader in slice 24; `PluginRequirement` is nested as `PluginManifest.Requirement(plugin, range)`; the findings
are nested in `Selection`; of two installed plugins with one id the first loads and each later one is a finding,
`InstalledTwice`, when the run needs that plugin, since the validator round).

- Module `domain/kernel`, package `plugin`.
- `PluginManifest(id, version, sdk, kind, requires)`, `PluginRequirement(plugin, version)`, sealed `PluginKind`:
  `Rules(system)`, `Adventure(system)`. `SystemDefinition.version`.
- `Selection.of(installed: List<PluginManifest>, requested: PluginId, systems: List<SystemDefinition>)`: sealed
  `Selected(order, system)` or `Refused(findings)`. Findings, typed: a missing plugin, a dependency cycle, a
  required version not met, an SDK not met, an unknown system, a system version not met, more than one system.
  The order is the TS load order (requirements first, sorted as `resolveOrder` sorts them).
- TS: `resolveOrder`, `resolveSystem` (`loader.ts` 205-320), `kernel/manifest.ts`.
- Oracle: `loadRun` over an in-memory `Storage` holding only manifests; `tests/loader.test.ts` "plugin selection".
  Rows keep order and duplicates in `requires` (section 2's notes: a plugin requiring itself is a cycle; one
  required twice).
- Not here: `Distribution`, `PluginKind.World`, `precedence`, `edition`, `attribution` (Later).
- Settles: section 2's "manifest model moved to slice 9" and "a system's `version`: slice 9".
  `SystemRequirement.toString` is not needed: the TS message prints the id and the range apart.

#### 13. kernel.content: entries, replacements, the library

**Built: section 19, which says where it differs from the lines below** (`Library` is in a package of its own,
`library`, since `selection` reads `system` and `system` reads `content`; `Encounter.references` and
`SystemEffect.references` go to slice 15, their first reader; three more findings, which the TS has; the findings
are nested in `Library`, and those of a reference say which entry it is of; the half of "an id its plugin does not
own" that is the folder's kind is slice 25's).

- Module `domain/kernel`, packages `content`, `encounter`, `system`.
- `ContentEntry { id; replaces: ContentId?; references: List<ContentId> }`. `Encounter.references`,
  `SystemEffect.references`.
- `Library.of(selected, entries by plugin, named: what else names content, by plugin)`: sealed `Built(library)` or
  `Refused(findings)`. Findings: an id its plugin does not own, an id declared twice, a replacement of nothing, a
  replacement cycle, an unknown reference, a reference whose plugin is not in `requires`. `Library.entry(id)`
  follows replacements.
- TS: `loader.ts` 560-750 (`LoadedEntry`, ownership, replacements, references).
- Oracle: `loadRun` over in-memory files of the d6 fixture kinds; `tests/loader.test.ts` "content", "replacements".
- Tests use hand-written entries in the kernel's test sources. d6's own `Foe` and `Trick` come with slice 27.
- Needed for milestone A: `goblin-ambush` requires `d6-override`, which replaces entries of `d6-base`.
- Settles: section 2's "`ContentEntry`: slice 9" and "`Encounter.references`, `SystemEffect.references`"; section
  8's "content references: 9".

#### 14. story: the rule system's answer stays typed

**Built: section 20, which says where it differs from the lines below** (`X` is bounded by `Any`, so a null `made`
only ever means that nothing was asked; the tests are 113 and what they expect is respelt, since one list of events
became `made` and `events`; the order "the system's first" is the type's contract, pinned in main code by slice
18).

- Module `domain/story`, packages `scene`, `frame`. No behaviour changes; every oracle row stays.
- `Rules<E, P, C, N, out X>`: `apply(effect): X`, `start(encounter, options): X`,
  `resolve(check, dice): Rules.Resolved<X>` (`outcome`, `made: X`). `X` is what the system made of it; the story
  never looks inside.
- `StoryResult<E, X>(made: X?, events: List<StoryEvent>, frames: List<StoryFrame<E>>)`. One frame asks the system at
  most once, and what the system made of an effect, a check or the start of an encounter comes before the story's
  own events and frames (sections 9 and 13), so one optional `X` keeps the order. Not "always": on entering a scene
  TS gives the story's `sceneEntered` first and the system's events after it (section 20, validator round), which
  `made` cannot say; S10 owns that path.
- `offer` gives the typed decision of slice 11.
- The fakes (`D6Rules`, `TollRules`, `ScriptedRules`, `WatchedRules`) and `Playthrough` lose every
  `filterIsInstance` and type test.
- `GameEvent` is deleted if nothing holds the families together after this slice.
- Tests: the existing 110, unchanged in what they expect. The carried mutation lists are run again.
- Settles: the 7a validator's two notes "for slice 10" (story half); the 7b validator's "`systemFrames` also takes
  a `StoryFrame`"; slice 8's "the test driver folds the end of an encounter with a type test" (test half).

#### 15. story: what a run reads of an adventure at its start

**Built: section 21, which says where it differs from the lines below** (`opening` is an extension in `story.frame`
and lists its frames in the order they run, the last variant's first; `D6Encounter` names its foes now; `Condition`
gets no equality, since nothing that waits on a stack holds one; `Adventure.references` lists the ends of encounters
in the order the encounters are listed, also where TS does not).

- Module `domain/story`, packages `adventure`, `scene`, `frame`.
- `Adventure.of` takes the `Party`; `Adventure.party`.
- `Adventure.opening(dice): List<StoryFrame<E>>`: one roll below the sum of weights for each variant, in order, the
  option's effects as a frame; then the start scene's entry, to run after them (`turn.ts` 429-451).
- `Encounter.references` and `SystemEffect.references` (kernel, `List<ContentId>`): moved here from slice 13, which
  had no reader for them (section 19). d6's `D6Encounter` and `GainLuck` name nothing until slice 27 gives the
  encounter its foes.
- `Adventure.references: List<ContentId>`: each encounter's, each system effect's, and `Npc.statsId` (new, a
  `ContentId?`), in the order TS collects them (`adventure.ts` 364, 430-455, 571). Slice 26 hands them to
  `Library.of` as what the adventure's plugin names.
- Value equality of what waits on a stack: `Effects`, `Condition`, `StoryFrame.ApplyEffects`, `AfterEncounter`.
- TS: `startRun` (variants), `adventure.ts` as cited, `AdventureInfoSchema.party`.
- Oracle: the world-dice trace of TS `startRun` for the story test adventures; `validateAdventure`'s collected
  references.
- Tests: `OpeningTest` (each roll and each frame, several seeds, weights that a sort or a reversal would change);
  the variants copy test, now observable; `AdventureTest` references; an equality test per class.
- Not ported: `Variant.Option.id` and `story.variants`. Nothing in `engine/`, `app/` or the D&D core reads which
  option was rolled.
- Settles: slice 8's "10: `Adventure.of` takes the `Party`"; section 6's "variant option ids: 10" (dropped) and
  "`Npc.statsId`: 6"; sections 7 and 9 "the copy of the variants: 10"; section 9's "value equality: 8 or 12".

#### 16. run.state: the game, its state, its events, the fold

**Built: section 23, which says where it differs from the lines below** (`Game` holds the system only, the
adventure joins with its reader in slice 17; `DiceRolled` holds where the dice stopped and no `rolls` until slice
18; `Happened` is `OfRun`, `OfStory` and `OfSystem(occurrence)`; `RunEvent` and `Happened` compare by identity
until slice 18 compares a trace; `StoryState` and `Decision` became data classes, and the scene's resume one too).

- Module `domain/run` (new; `api(project(":domain:story"))`), package `run.state`.
- `Game<S, C, N, F, E, P, V, R>(system, adventure)`: the TS `RunContext`.
- `GameState<S, F, R, E>`: the play dice's `RngState`, the stack, the `StoryState`, the system's state.
- `Stacked<F, R, E>` (sealed): `Story(frame: StoryFrame<E>)`, `System(frame: F)`, `Waiting(decision: Decision<F, R>)`.
- `RunEvent` (sealed): `RunStarted(state)`, `DiceRolled(rolls, state)`, `FramePushed(frame)`, `FramePopped`.
- `Happened` (sealed): `OfRun`, `OfStory(StoryEvent)`, `Told(NarrativeEvent)`, `Own(V)`.
- `Game.apply(state, happened): GameState`: `when` over the four families. `Told(EncounterEnded)` also goes to
  `StoryState.apply`; `Own` goes to `system.applyEvent`.
- TS: `applyEvent` (`turn.ts` 62-148), `GameStateSchema` (`kernel/events.ts`).
- Oracle: `applyEvent` run on each event with the d6 system, from several states.
- The fold's first test includes a result that interleaves `Own` and `Told` (own, told, own, told and told, own,
  told), so an occurrence folded out of its place is seen, and a system whose `OwnEvent` is `Nothing`, whose every
  occurrence is a `Told` and whose `applyEvent` is never called.
- Not ported: `partyIds` and `companions` in the state (no reader before the UI's party view; Later).
- Settles: section 0.3's "`GameState`, `RunEvent`, `Input` move to `run`", but for `Input`, which is slice 19's;
  the 7a validator's two notes (run half);
  slice 8's "the loop folds every `EncounterEnded` into the story".

#### 17. run.start: the opening of a run

**Built: section 24, which says where it differs from the lines below** (`opening` is an extension in `run.start`
over a `Game` that now holds the adventure; it gives the `RunStarted` event and does not settle; the chosen settings
are a `Map<SystemSetting.Id, Option.Id>`; the test-only system is `HouseRules`, and d6 is watched for the rolls of
its setup).

- Module `domain/run`, package `run.start`.
- `Seed` (not empty). `Game.opening(seed, chosen settings): RunStarted`.
- Order of the world dice (`RngState.fromSeed("$seed:world")`), as TS: the companions (`Party.companions`), then
  `system.createRun(RunSetup(resolved settings, party, world dice))`, then `Adventure.opening`. The player is
  `RunSetup.Member(player, "You", Player)`; each companion is a `Companion` member under its drawn id. The play dice
  start at `"$seed:play"`. The story starts at `Adventure.begin()`.
- TS: `startRun` (`turn.ts` 400-456) without its last line, `resolveSettings`.
- Oracle: the `runStarted` state and the world-dice rolls of TS `startRun`, fixed seeds, the two fixture adventures
  and the story test adventures; `tests/engine.test.ts` "starting a run".
- Tests: `OpeningTest`; a test-only system with two settings in the run's test sources (d6 has none).
- Deliberate difference: TS's "Not enough companions to fill the party" cannot happen (`Party`, slice 8).
- Settles: the run half of S9 and of slice 8's party note.

#### 18. run.turn: settling

**Built: section 25, which says where it differs from the lines below** (not split; `settle` is an extension in
`run.turn`; the run stops on a `Pending`, the scene's or the system's; the system is asked for a decision of its own
wherever the old engine asks it, and any decision it gives stops the run until slice 20 answers one that is not the
player's; `runFrame`'s state is pinned here, not in 20; `DiceRolled` refuses no rolls).

- Module `domain/run`, package `run.turn`.
- `Game.settle(state, events so far): Turn`; `Turn(state, events, pending)`.
- One piece of work at a time, as TS: a system frame on top runs through `system.runFrame`; a story frame through
  `Adventure.run`; an empty stack asks `Adventure.offer`, and `Ending` or `DeadEnd` becomes
  `StoryEvent.AdventureEnded`; an ended story stops.
- What each piece of work records, in TS order: the frame popped, `DiceRolled` when it rolled, what it produced, the
  director's frame when the system told of a `GmOpportunity`, then its frames pushed last first.
- `SystemRules`: `Rules` over the system, the state and the step's dice. It calls `resolveCheck`.
- The work limit (10,000) and its message.
- TS: `settle`, `handle` (`turn.ts` 240-379).
- Oracle: every event of TS `startRun` and `step` for the fixture adventures and the story test adventures, by seed.
  The trace is compared after dropping TS's pushes and pops of empty effect frames (slice 8: Kotlin has no empty
  frame); every `diceRolled` must match exactly. `tests/engine.test.ts` "story rules", "stops a handler that never
  settles" (a test system whose frame asks for itself).
- Settles: 7b's "`Ending`/`DeadEnd` to `AdventureEnded`; not asking once the story has ended"; the 7b validator's
  "enter the start scene before asking" (the opening puts the entry on the stack); slice 8's "call `resolveCheck`";
  section 9's "dice for a system effect" (run half).
- If it runs long, split after the story frames: 18a without system frames, 18b with them.

#### 19. run.turn: answering; start

**Built: section 26, which says where it differs from the lines below** (`pending` asks the system's `nextDecision`
as the old engine's `pendingDecision` does; the result is `Step`, `Taken(turn)` or one of three `Refused` cases;
`start(seed, Input.Start)` takes the start input, so `Input.Start` has a reader; a blank decision id or option cannot be
built; `run.turn` imports `run.start`).

- Module `domain/run`, package `run.turn`.
- `Input` (sealed): `Start(settings)`, `Answer(decision id, option)`.
- `Game.pending(state)`: the decision on top of the stack, else the story's, none once ended.
- `Game.step(state, answer)`: sealed `Stepped(turn)` or `Refused(reason)`; reasons typed: no decision is waiting,
  another decision is waiting, the option is not one of its options. A refusal leaves the state as it was.
- `Game.start(seed, settings): Turn` is the opening, settled.
- TS: `pendingDecision`, `answerEvents`, `step` (`turn.ts` 156-195, 505-531).
- Oracle: `tests/engine.test.ts` "input handling", and the traces of slice 18 carried through answers.
- Not ported: `typedAnswer` (S8), the replay frame (S11).

#### 20. run.turn: the system's own turns

**Built: section 27, which says where it differs from the lines below** (a decision for another actor waiting on top
is answered too, as the old engine does; the policy's piece records its rolls, then the pop of a decision that waited
on top, then the push of its frame; `defeatContinues` is not a deliberate difference, since the old loop does not read
it either; the test system is the skirmish, ported from the old engine's inline turn-based system and changed so its
policy reads the decision, the state and the dice).

- Module `domain/run`, package `run.turn`.
- With no system frame on top, the loop asks `system.nextDecision(state)`. A decision whose actor is not the player
  is answered by `system.decidePolicy`, with the step's dice recorded; an answer that is none of its options throws
  TS's "Policy chose unknown option".
- `Told(PartyDefeated)` is followed by `AdventureEnded(Defeat)`. `NarrativeEvent.PartyDefeated` is in the kernel
  already: it went in on a branch of its own, merged into the engine branch (`2754e9b`), for D14 to emit. The fold keeps it as
  changing nothing, as the old engine's `applyEvent` does from every run its oracle tried (`oracle-party-defeated.ts`,
  5 rows: on the ferry, after losing to the rats with nothing stacked, at a run's start, after the adventure ended in
  defeat, told twice; it also hands the event to d6's `applyEvent`, which gives back the state it was handed: slice
  10's deliberate difference, section 16); `GameSystemEventsTest` `being told the party is defeated changes nothing in
  the run` pins four of them, and a fold that ends the story or clears the stack on it fails that test. The reaction
  is this slice's: the loop, not the fold, records `AdventureEnded(Defeat)` after it.
- TS: `waitingDecision`, the policy branch and `partyDefeated` in `settle`.
- Tests: a test-only turn-based system in the run's test sources, ported from the inline system of
  `tests/engine.test.ts` "a turn-based system with interrupts". Oracle: that block's first two cases and "party
  defeat", by event trace.
- Deliberate difference to record: `defeatContinues` is not read by the loop. The system is told it at the
  encounter's start and decides whether to tell of a defeated party.
- Settles: slice 8's "11: `partyDefeated` and `defeatContinues`"; section 2's "`PartyDefeated`: slice 11".

#### 21. run.log: the log, replay, what a save holds

**Built: section 28, which says where it differs from the lines below** (`resume` gives a `Resumption`, `Resumed` or
`Refused` with every finding; it does not check the adventure, which 23's `LoadRun` opens from the save's name; it
refuses a log that leaves the run unsettled; `replay` also throws for an answer the run refuses, in the words a player
is told).

- Module `domain/run`, package `run.log`.
- `LogEntry(input, events: List<Happened>)`. `Game.fold(log): GameState?`. `Game.replay(seed, inputs): Replayed`
  (state and log); it throws TS's two messages for inputs that do not begin with one start.
- `Save(header, log)`, `Save.Header(system: PluginId, adventure: PluginId, seed: Seed)`.
- `Game.resume(save)`: sealed `Resumed(state)` or `Refused(findings)`: another system's save, another adventure's,
  no run start, a run started twice.
- TS: `createSave`, `foldEvents`, `checkLog`, `replayInputs`, the system check of `loadSave` (`save.ts`).
- Oracle: `tests/engine.test.ts` "rebuilds the exact state from the log", "doesn't re-roll dice when loading",
  "rejects a save from another system"; `replayInputs` over the bot's inputs of slice 18's traces.
- Not ported, by 0.1: `checkFrame`, `checkResume`, `checkResumable`, the event and state schema checks. Not ported
  for now: "The save is damaged" (TS catches whatever the rules throw while folding).
- No format, no version number: those are the adapter's (28).

#### 22. application: playing

**Built: section 29, which says where it differs from the lines below** (`content` holds `ListAdventures`, `StartRun`
and `Started` beside its port, since `StartRun` in `play` and `Opened` in `content` would make the two packages read
each other; `Table` has only `start`, and a session replays itself, `ReplayRun` being `session.replayed()`;
`Session.scene` is the scene's text and `told` the text of each scene the last input entered, for the black-box
screen; `Table.scenes` and `Session.visited` go to 30, their reader; the refusal is the domain's `Step.Refused`,
said in the words a player is told).

- Module `application` (new; `api` on `domain/run`), packages `play`, `content`.
- `play.Table`: `scenes: Set<Scene.Id>`, `start(seed, settings): Session`, `replay(session): Session`.
- `play.Session`: `seed`, `inputs`, `pending: Decision<*, *>?`, `ended: EndReason?`, `scene: Scene.Id?`,
  `visited: Set<Scene.Id>`, `answer(option): Answered` (sealed `Next(session)` or `Refused(reason)`). Value-equal.
- `play.BoundTable<…>(game)` and `BoundSession<…>`: the generic implementations (14.1).
- Port `content.ContentSource`: `adventures(): List<PluginId>`, sorted; `open(adventure): Opened`, sealed
  `Ready(table)` or `Refused(issues: List<Issue>)`.
- Port `play.SeedSource`: `next(): Seed`.
- Use cases, one a file, named for what the TS `Game` and bot call: `ListAdventures` (`listAdventures`), `StartRun`
  (`start`: opens the adventure, takes the next seed, starts), `AnswerDecision` (`answer`), `ReplayRun`
  (`replayInputs`).
- Tests: a fake `ContentSource` holding a `BoundTable` over d6 and a small adventure built in code; a fake
  `SeedSource`. Expected sessions come from the oracle rows of slices 18 and 19 for that adventure.
- TS: `engine/shell/session.ts` (`listAdventures`, `start`, `answer`), `app/cli/load-adventure.ts`.

#### 23. application: saves

**Built: section 30, which says where it differs from the lines below** (`SavedText`, `SaveFormat` and the table's
`Loaded` are in `play`, since `play` names them and `save` reads `play`; `SaveFormat.read` gives a save or none;
`LoadRun` gives `Restored`: `Playing`, `NoSuchSave`, `Unplayable(issues)` or `Refused(findings)`; `Session` gains
`adventure`, which `SaveRun` names the save by; the domain builds the `Save`, `Game.save`).

- Module `application`, package `save`.
- `SavedText` (value class), `SaveName(adventure: PluginId, name)`.
- Port `save.SaveFormat<S, F, R, E, V>`: `write(save): SavedText`, `read(text)`: sealed `Read(save)` or
  `Unreadable(findings)`. Held by the `BoundTable`.
- Port `save.SaveStore`: `write(name, text)`, `read(name): SavedText?`.
- `Session.saved(): SavedText`; `Table.load(text): Loaded`, sealed `Resumed(session)` or `Refused(findings)`.
- Use cases: `SaveRun` (`save`), `LoadRun` (`load`: reads the text, opens the adventure the name gives, loads).
- Tests: an in-memory `SaveStore`; a fake `SaveFormat` that keeps each save under a token and hands it back, so no
  JSON is needed to pin "saved, loaded, the same session", "another adventure's save is refused", "nothing under
  that name".
- TS: `session.ts` (`save`, `load`), `kernel/storage.ts`.

#### 24. adapters/content-yaml: manifests and scanning

**Built: section 31, which says where it differs from the lines below** (the YAML library is snakeyaml-engine-kmp;
the module depends on `domain/kernel` only until 26 implements `ContentSource`; `kind` stays in the adapter, read by
the scan's folder check and `Catalog.adventures`, and the manifest model does not gain it; `ContentSource.adventures()`
is 26's, since `open` is, and it hands on `Catalog.adventures`; `Issue` is a data class).

- Module `adapters/output/content-yaml` (new; depends on `application`), package `yaml.plugin`. JVM file access.
  The YAML library is chosen here and enters `libs.versions.toml`.
- Roots, the kind folders (`rules/`, `adventures/`), folder equals id, kind equals folder, `plugin.yaml` to
  `PluginManifest` with the TS defaults (`requires: []`), a malformed file or manifest as an `Issue` with the TS
  words. Safety: the extension allowlist, symlinks, stray files, a missing `plugin.yaml`.
- Keys the model does not hold yet (`distribution`, `precedence`, `edition`, `attribution`) are read against the TS
  schema and dropped.
- Owed by slice 12 (section 18): the manifest's `kind` arrives here with its first reader, "kind … does not belong
  in …/" (a closed set of `Rules` and `Adventure`; `World` is Later); the scan hands on every manifest it reads in
  the order it meets them, the later copies of an id included, since `Selection.of` reads the first and gives
  `InstalledTwice` for the others (section 18, validator round); and the scan's issues stay with the catalog, for
  slice 26 to put in a refused selection where the TS puts them. Scan order (validator round of 12 and 13): the
  roots as given, in each root `rules` before `adventures`, in each of those the folders in listing order.
- Implements `ContentSource.adventures()`.
- TS: `scanPlugins` (`loader.ts` 122-203), `PluginManifestSchema`.
- Oracle: section 5's manifest table; `tests/loader.test.ts` "data plugin safety" and the file cases of "plugin
  selection". Tests write their files to a temporary folder.
- `Issue` becomes a data class here, the first slice to compare a list of them (a one-line kernel edit).
- Settles: section 2's notes for "slice 13" except the precedence issue (Later, with precedence).

#### 25. adapters/content-yaml: content entries and the system's seam

**Built: section 32, which says where it differs from the lines below** (`SystemFiles` has `entry(folder, item)`
only: which folders a system reads, and the kind of id each holds, stay `SystemDefinition.contentKinds`, and the
system's id comes with the selection; the decoder reads slice 24's `Yaml`, made public, and says each flaw's place
inside the item, the adapter adding the file and the item's place, so there is no `Node`; a refused run's content
gives `Issue`s, since `Opened.Refused` takes them; files in a plugin's own folder, "unknown file" among them, are
26's; world lore folders are of no kind).

- Module `adapters/output/content-yaml`, package `yaml.content`.
- `SystemFiles<…>`: what a rule system supplies to be read from YAML. In this slice: `system`, and `entry(folder,
  node)`: sealed decoded entry or findings. `Node` is the adapter's own small tree (map, list, scalar, with the file
  and place for an issue), so a system's decoders do not see the YAML library.
- Content files of the selected plugins, through the system's decoder, into `Library.of`; `Selection` and `Library`
  findings rendered as `Issue`s with the TS words; "unknown content folder", "content files must be .yaml".
- Owed by slice 13 (section 19): an entry whose id has another kind than its folder's is refused here, with the TS
  words of `Library.Finding.NotOwn` (`id "…" must start with "<plugin>:<kind>/"`), and is not handed to
  `Library.of`; a plugin's entries are handed over in the order of its files as the scan lists them and of the
  items in each; each `Library.Finding` is rendered with the file of the entry it names (the table in section 19);
  and what this slice finds while reading a file (a folder it does not know, an entry that does not parse) is put
  between the `NotOwn` and `DeclaredTwice` findings of the same plugin where the TS has them, file by file.
- TS: `loadRun` (`loader.ts` 468-760), the content half.
- Tests: a hand-written `SystemFiles` fake with one entry kind. Oracle: `tests/loader.test.ts` "content",
  "replacements", by message.
- Settles: the D&D plan's 5.2 "a system's entry decoders are supplied to the content adapter".

#### 26. adapters/content-yaml: adventures

**Split in two. 26a is built: section 33, which says where it differs from the lines below** (the system's parts of
an adventure are a seam of their own, `StoryFiles`, beside `SystemFiles`; `readContent` reads each adventure plugin's
story files and hands what its adventure names to `Library.of`; a refused adventure still names its content; "missing
asset" is reported). **26b is built: section 35** (`YamlContentSource` in a package of its own, `yaml.run`, for one
rule system, handed a function from an adventure to its table; a selection names the plugins that load when it is
refused too; a refused choice is not read further, a difference; a root outside the storage refused by the scan).
The line between them: 26a is everything one run's plugins give once its selection is chosen; 26b is choosing it and
what a refused choice tells.

- Module `adapters/output/content-yaml`, package `yaml.adventure`.
- `SystemFiles` gains `check(node)`, `encounter(node)`, `effect(name, args)`, `predicate(name, args)`.
- The story files (`adventure`, `scenes`, `npcs`, `factions`, `secrets`, `variants`, `beats`, `encounters`) to the
  story's parts, then `Adventure.of`. The adapter supplies every zod default (`by`, `atLeast`, `weight` 1; attitude
  0; flag `true`).
- Every way content can be refused becomes an `Issue` with its file and the TS words: a zod-shaped problem ("file is
  required", "must be a list", a number that is no `Int`), a constructor's refusal (a clock threshold above its max,
  two choices with one id, a blank result name, a party that cannot be filled), and each story `Finding`.
- Keys only the UI reads (`title`, `blurb`, `levels`, `art`, `ambience`, `rest`, an NPC's name, a clock's label) are
  read against the TS schema and dropped.
- Implements `ContentSource`: `adventures()` hands on the scan's `Catalog.adventures` (slice 24, section 31), and
  the module then depends on `application`. `open`: scan, select, load the library with the adventure's references, build the
  adventure, hand the `Game` to the binder the composition root gave for that system (14.1), return the `Table`.
- Owed by slice 12 (section 18): each `Selection.Finding` rendered as the TS issue (the table in section 18 has the
  words, the plugin each is reported under, `file` null, and `SdkNotMet`'s "found" as `SDK_VERSION`); a
  `Finding.Missing` for a plugin whose manifest the scan refused is replaced by the scan's issues for that plugin
  (`resolveOrder`, `loader.ts` 222-231); and the scan's issues for each selected plugin follow the load order's
  findings and come before the SDK's (`loadRun`, `loader.ts` 477).
- TS: `validateAdventure` (`adventure.ts` 299-381) and the adventure half of `loadRun`.
- Oracle: `tests/loader.test.ts` "adventures" by message, case by case.
- Settles: every "slice 14" note of sections 6, 7 and 8: defaults, failed constructions as issues, `Int`, "file is
  required", "must be a list", findings rendered, the blank result name.

#### 27. testing/system-d6-files: d6 read from YAML

**Built: section 36, which says where it differs from the lines below** (the module is `fixtures/system-d6-files`,
package `fixtures.d6.yaml`; `D6Files` is one object, both seams; d6's entries are `D6Entry.Foe` and `D6Entry.Trick`, and
a foe's name and menace are read and checked, not kept, for want of a reader; `{risk: low}` and the rest are read with
d6's own small readers, not the adapter's internal ones; a blank encounter id, an entry that plays as another and
numbers past `Int` are recorded differences; the shipped packs play to the d6 black-box goldens that answer by id,
number or label).

- Module `fixtures/system-d6-files` (new; depends on `fixtures/system-d6` and `adapters/output/content-yaml`). It also adds
  d6's two content classes to `fixtures/system-d6`: `Foe` (menace 1 to 6, an optional trick) and `Trick`, and
  `D6Encounter.references` (its foes).
- `D6Files : SystemFiles<…>`: `foes`, `tricks`, `{risk: low}`, an encounter, `d6:gainLuck`, `d6:hasLuck`.
- Oracle: the TS fixture's schemas over the same nodes; entry counts by kind from the TS registry for the d6 packs;
  `tests/loader.test.ts` "real fixture files".
- Settles: section 2's "d6 `Foe`, `Trick` and their references: slice 14" and the note in `settings.gradle.kts`.

#### 28. adapters/save-json: the save format and the file store

Built, with slice 29: section 37.

- Module `adapters/output/save-json` (new; depends on `application`), package `json.save`. The JSON library enters
  `libs.versions.toml` here.
- `SystemJson<…>`: what a rule system supplies to be written to JSON and read back: its state, frames, resumes and
  events, each an exhaustive `when` over its own sealed classes.
- `JsonSaveFormat<…>(system: SystemJson<…>) : SaveFormat<…>`: the header, a format version, the log. Every run,
  story and narrative event, every story frame (`AfterEncounter` and `Director` too), `StoryState` with the beats
  fired and how the last encounter ended, all under Kotlin's own names. Text that is not JSON, an unknown version
  and an unknown kind are findings.
- `FileSaveStore : SaveStore`: one file a save, replaced atomically.
- `SavedText` gains a text that can be read and a way to build one from text: its text is private since slice 23, so
  a format or a store in this module can neither read nor make one (slice 23's validator round, section 30).
- TS: `SaveFileSchema`, `migrate`, the JSON half of `loadSave`; `platform/node/storage.ts`.
- Tests: a hand-written `SystemJson` fake; round trips of logs that hold every kind; `tests/engine.test.ts` "rejects
  text that isn't a save", "rejects an unknown format version", "rejects an event from outside the known list",
  "stores saves through Storage".
- Settles: slice 8's "15: `AfterEncounter`, `Director`, beats fired, the last encounter"; section 2's "names to
  classes: slice 15".

#### 29. testing/system-d6-files: d6 written to JSON

Built in slice 28 (section 37): `D6Json` in `fixtures.d6.json`, and its tests.

- Module `fixtures/system-d6-files`. `D6Json : SystemJson<…>`: `D6State`, `D6Frame`, `ChooseCost`, `LuckChanged`.
- Tests: every frame and event d6 emits in its own tests survives a round trip; a save made while d6 waits on the
  cost decision loads and resumes into the same frame.

#### 30. adapters/bot: the random bot

**Built: section 38, which says where it differs from the lines below** (`RandomBot.test(adventure, runs)` over
`StartRun`, `AnswerDecision` and `ReplayRun`; `NumberedSeeds` is handed to `StartRunService` by whoever wires the bot;
the scenes for the report are `Session`'s, not `Table`'s; an adventure that cannot be opened is `Tested.Refused`).

- Module `adapters/input/bot` (new; depends on `application`), package `bot`.
- `playRun` and `testAdventure` over `StartRun`, `AnswerDecision` and `ReplayRun`: its own dice (`"$seed:bot"`), one
  option at random, a decision limit; the outcome (ending, dead end, defeat, too long); the report (runs, failures
  with seed and inputs, endings by last scene, defeats, scenes never visited); "Replay diverged" when the replayed
  session is not equal.
- `NumberedSeeds(prefix) : SeedSource`: `bot-0`, `bot-1`, …
- TS: `engine/tools/bot.ts`.
- Tests: fake `Table`s (one that ends, one that dead-ends, one that never ends, one whose replay differs). Oracle:
  `tests/engine.test.ts` "the test bot".
- Not ported: `smart`, `rests`, `avoidEndings` (Later).

#### 31. app/headless: wiring. MILESTONE A

**Built: section 39, which says where it differs from the lines below** (a second module, `adapters/input/blackbox`,
the driving adapter the runner plays through; the line is `installed(…)`, generic, and d6's `d6Adventures`; the runner
is `app/headless`'s jvmTest; `restart` played through `StartRun`, `saves` and `delete` owed to the session layer). All
17 d6 cases marked `A` pass: milestone A is reached.

- Module `app/headless` (new): the composition root. One line installs d6: `YamlContentSource(storage, roots,
  D6System.definition, D6Files, D6Files) { id, adventure -> BoundTable(id, Game(D6System, adventure),
  JsonSaveFormat(D6Json)) }` (section 35).
- Tests: the bot plays d6 `goblin-ambush` and `haunted-house` from the fixture packs to an ending, N seeds each;
  every `DiceRolled` equals the TS `diceRolled` for the same seed and inputs; a run saved in the middle, loaded and
  played on ends in the same session as the run that never stopped.
- **Acceptance test: the d6 black-box corpus** (`kotlin/docs/blackbox.md`): every case under
  `kotlin/testing/blackbox/cases/d6/` marked milestone `A`, replayed through the black-box adapter, shows the recorded
  core screens and refusals. Needs the adapter and the runner (14.4), so slices 22 to 27 first.
- The fixture packs are read from `kotlin/testing/d6`, the Kotlin side's own copy (open question 4, settled by #244).
- `settings.gradle.kts`'s header is brought up to date by each slice that adds a module.

### 14.4 Where each owed note went

| Note (section) | Slice |
|---|---|
| `@Serializable`, serializers, names to classes (2) | 25 to 29: each adapter's typed seam. 28 (built, 37): no serializer and no annotation; a system names each of its classes in its `SystemJson`'s writes (`Kinded`) and maps each name back in its reads, `D6Json` d6's; the save's own classes are named in `json.save` |
| `ContentEntry` (2) | 13 (built: `kernel.content.ContentEntry`, read by `Library.of`) |
| `Content`, `SystemContext`, `RunSetup.content` (2) | not built (9) |
| `Encounter.references`, `SystemEffect.references` (2, 8) | 15 (built, 21): read by `Adventure.references`; 26a (built, 33): `readContent` hands them to `Library.of` as what the adventure's plugin names |
| d6 `Foe`, `Trick` (2) | 27 (built, 36: `D6Entry.Foe`, `D6Entry.Trick`; their references, a foe's trick, `D6ContentTest`, `FoesTest`) |
| `GameEvent` marker (2) | built in 7a; deleted in 14 (20): nothing holds the families together |
| `Kind`, `SystemDefinition.kinds` (2) | deleted in 11 (17): each file adapter names a system's classes in its own typed seam, 25 to 29; its two rules are owed checks of 28 (below; built, 37) |
| `PartyDefeated` (2, 13) | built on its own branch for D14 to emit (kernel, and the fold, which it changes nothing in); 20 (built, 27: `Told(PartyDefeated)` then `AdventureEnded(Defeat)`, last of the piece; `PartyDefeatedTest`, `PartyDefeatedCasinoTest`) |
| `ActorDowned`, `LevelGained` (2) | D17, D25 |
| `ItemGained`, `ItemLost` (2) | never (S3) |
| `Decision.text`, `TextAnswer` (2) | Later (S8) |
| `Option.hidden` (2) | Later (UI) |
| `SystemSetting`, `RunSetup.settings`, `RunSetup.Member` (was `PartyMember`) (2) | 9, 17 (built, 24: the opening resolves the settings and fills the party) |
| a system's `version` (2) | 12 (built: `SystemDefinition.version`, read by `Selection.of`) |
| `ActorId.toString` (2) | with the first message that prints an actor; none planned |
| the manifest model and its notes (2) | 12 (built: `PluginManifest`, with `requires` kept as written), 24 (built, 31: the YAML and its defaults, `requires: []`; `kind` read by the scan and kept in the adapter) |
| "only an adventure can set precedence" (2) | 33 (built, 41: told by the run, of no file, as the TS loader does; `ContentPrecedenceTest`) |
| `Issue` a data class (2) | 24 (built, 31: the scan's issues are compared as lists) |
| manifest oracle rows (5) | 24 (built, 31: every row of section 5, and more, from `slice24/oracle-manifest.ts`; the precedence row is Later) |
| `Asked`, `ask`, the replay frame (2) | Later (S11), with the policy's answer to such a question (below) |
| `Decision.revisable`, `SystemSetting.undo`/`variant` (2) | Later (session layer) |
| `Decision.policy` (2) | Later (S7) |
| `tactical` (2) | Later (the smart bot) |
| rests, scene actions, `sceneEntered`, scene `rest`, `restTaken` (2, 6, 7, 9, 11, 13) | Later (S10) |
| `playsAs`, `reprint`, `library`, `derive`, `lore`, `keys`, `setting` (2, 6) | `playsAs`: 27's validator round (built, 36: the content reader puts an entry that plays as another aside until every plugin is read, fills it from that entry and tells the three refusals; `PlaysAsTest`). The rest: D&D plan (D29, D36) |
| `precedence`, `edition` hooks (2) | `precedence`: 33 (built, 41, `SystemFiles.rank`); `edition`: Later |
| `world.ts` (2) | Later |
| blocking ports (0.3, 4) | stays: `shortcut`, Later |
| data-plugin YAML keeps its shape (0.3) | 24 to 27 (24 built, 31: `plugin.yaml` as the old engine reads it; 26a built, 33: the story files; 27 built, 36: d6's foes, tricks and parts of an adventure, an entry that plays as another, and numbers in hex and octal, validator round) |
| zod defaults supplied by the adapter (6) | 26a (built, 33: `defaulted` in each draft's reader; `ShippedAdventuresTest`, `ConditionsTest`, `OpeningTest`) |
| failed constructions and `Int` as issues (6) | 26a (built, 33: what a part's constructor refuses is read first as the old schema reads it, or stands in for itself; a whole number past `Int` is refused, a recorded difference, `NumbersTest`) |
| scene `art`, `AssetPath`, "missing asset" (6, 8) | "missing asset": 26a (built, 33: `art` read against the old schema and looked for among the plugin's files; `SceneShapesTest`). Keeping the picture for the screen: Later (UI) |
| `Npc.statsId` (6, 8) | 15 (built, 21) |
| `Clock.label`, faction `name`/`goal`, `levels`, `blurb`, `ambience`, `title` (6, 11) | 26a (built, 33) reads each against the old schema and keeps none: the adventure's `title` and `blurb` and each scene's `title` and `ambience` were kept in its drafts until its validator round dropped them for want of a reader in main code (rule 5). The adventure's `title`, `blurb` and `levels` are kept by U1 (built, section 43) with their reader, the cards `ListAdventures` sorts by title, read from `adventure.yaml` alone as the old menu read it; a scene's `title` and `ambience` wait for their readers, U2 and U5. A scene's `art` is kept: the check for a missing asset reads it. The rest: Later (UI). Section 6 sent `title` to slice 10; nothing in `engine/run` reads it |
| variant option ids, `story.variants` (6, 7) | not ported (15, 21) |
| the party (6, 13) | 15 (built, 21: `Adventure.party`), 17 (built, 24: its first reader in main code) |
| "must be a list", "file is required", findings rendered (8) | 26a (built, 33: `StoryFilesTest`, `StoryFindingsTest`) |
| the check against the system's schema (8) | 26a (built, 33: `StoryFiles.check`, `start.check.…` at its place, `SystemPartsTest`), 27 (built, 36: d6's, `D6Files.check`, `StoryPartsTest`) |
| blank result name (8, validator) | 26a (built, 33: a stand-in name, told in the written words where the story finds it undeclared; `StoryFindingsTest`) |
| value equality of `Condition`, `Effects`, `ApplyEffects` (7, 9) | 15 (built, 21: `Effects`, `StoryFrame.ApplyEffects`, `AfterEncounter`). `Condition`: not built; no frame holds one and nothing compares one, so whoever first does adds it; none planned |
| the copy of the variants (7, 9, 11) | 15 (built, 21: seen through `opening`) |
| dice handed to a system effect (9) | 9, 18 (built, 25: `SystemRules` hands the piece's dice; `SystemRulesTest`) |
| first behaviour pin of `startEncounter`'s `options`, `state` and `dice` and of `applyEffect`'s `state` and `dice` (15) | 18 (built, 25: the croupier records what each is handed; `SystemRulesTest`, and the rolls in every trace) |
| first behaviour pin of `runFrame`'s `state` and of `decidePolicy`'s `state` and `dice` (15) | `runFrame`'s `state` and `dice`: 18 (built, 25: `the rule systems own frame is run with the run as it stands`, and the d6 rounds' rolls in the traces). `decidePolicy`'s: 20 (built, 27: the skirmish's policy answers by the state and rolls on the dice it is handed, and records both, `Policed`; every trace compares its rolls. Settled for every call site in slice 20's validator round, `PolicyCompanionTest`: a companion's turn, asked over the story's frame and with nothing stacked, and the monster's reaction to the companion's blow waiting on top, each come after work that rolled and changed the fight in the same settle, so a policy handed the settle's starting state or dice is seen) |
| the adventure's `setting` handed to the system (15) | D&D plan: joins `RunSetup` in the slice that first plays a feat with a `campaign` prerequisite (`meetsPrerequisite`, D44 today) |
| D&D reading a variant setting's "on" option (15) | D13: by its own option ids, not by position |
| two families of events; `systemFrames` untyped (9, validator) | 10 (built: the families share no supertype and meet only in an `Occurrence`), 11 (built: `systemFrames` is a list of `Next<SystemFrame, Resume<SystemFrame>>`), 14 (built: `StoryResult.events` holds only the story's and the system's whole answer is `made: X?`), 16 (built, 23: the run holds each in a `Happened` of its own family, as it came) |
| `tests/scene.test.ts` (9) | D&D plan |
| `Secret.truth`, `spoilerTerms`; `Npc.name`, `pronouns`, `motive` (9, 13) | Later (UI) |
| un-nest the ids or cut `state` (10, fix round) | settled by the package pass (12) |
| `Ending`/`DeadEnd` to `AdventureEnded`; not asking once ended (11) | 18 (built, 25: `SettleStopsTest`) |
| the story's frame typed through a decision (11) | 11 (built: `offer` gives a `Decision<StoryFrame.ResolveChoice, …>` and the test driver's type test is gone) |
| enter the start scene before asking (11, validator) | 17 (built, 24: entering the start scene waits at the bottom of the opening's stack), 18 (built, 25: settling runs it before the story is asked; `SettleOpeningTest`) |
| `systemFrames` also takes a `StoryFrame` (11, validator) | 11 (built: it takes only a system's frame or a system's decision); the field went in 14 (20) |
| a lambda resume refused in a wait (11, validator) | 11 (built: a system asks only with a `Decision<OwnFrame, OwnResume>`), 16 (built, 23: `Stacked.Waiting(decision: Decision<F, R>)`, the system's own) |
| `Adventure.of` takes the `Party` (13) | 15 (built, 21) |
| the loop folds `EncounterEnded` into the story (13) | 16 (built, 23: `Game.apply` hands `Told(EncounterEnded)` to `StoryState.apply`) |
| `Rules` over a system calls `resolveCheck`, never `decideCheck`; a group's name for an outcome (13, fix round) | 18 (built, 25: `decideCheck` is `protected`, so `SystemRules` cannot reach it, the compiler's pin; the goblins' `notMiss` and the casino's `notMiss` result are reached by a hit in the traces) |
| `direct` on a dice answer at or above the total weight (13, fix round) | 18 (settled, 25: the piece's `SeededDice` never gives one); stays a deliberate difference |
| a new `StoryState` field joins the `StoryStateTest` snapshot (13, fix round) | standing: every slice that adds one; none to milestone A is planned to |
| `AfterEncounter`, `Director`, beats fired, last encounter in a save (13) | 28 (built, 37: `afterEncounter`, `director`, the story's `fired` and `lastEncounter`; `EveryKindTest`) |
| `startEncounter` takes the options (13, "23") | 9 |
| `Encounter.Outcome.Defeat` and `Flee` have no emitter (13) | D14 |
| `NarrativeEvent.PartyDefeated` removed for want of an emitter, a reader and a test (16, fix round) | D14 (emits it) or 20 (`Told(PartyDefeated)` is followed by `AdventureEnded(Defeat)`), whichever lands first, adds it with its first behaviour test. Back in the kernel on its own branch, with the fold's test; the loop's reaction built in 20 (27) |
| D&D's settle passes (`settleForms`, `settleSummons`, `settleSides`) run on every event in TS, narrative included, and `settleSides` is not idempotent (16, fix round) | D13: decides and records, as a deliberate difference, whether each own event settles to a fixed point or settles once and lags until the next own event |
| the fold's first test: a result interleaving `Own` and `Told`, and a system whose `OwnEvent` is `Nothing` (16, fix round) | 16 (built, 23: `GameSystemEventsTest`; a fold of one event at a time cannot put one out of its place, so what the test pins is said there), 18 (built, 25: the d6 cost's own event then its telling, and the croupier's opening then its mark, in the traces; `told-reversed` dies) |
| the cast `as AwaitDecision` in `D6SystemTest.kt` 222 (16, fix round) | 11 (built: `stoppedOn` opens a `Next` by an exhaustive `when`) |
| first behaviour pin of what `applyEvent` is handed (16) | 16 (built, 23: `WatchedSystem` records each state and event the fold hands it; no `Told` reaches it) |
| `Occurrence` is a `GameEvent`; the story's `Rules` returns `…<SystemEvent>` (16) | 14 (built, 20): the system's answer left `StoryResult.events`, `GameEvent` went and the supertype with it |
| the story's test fold tells a `StoryEvent` from an `Occurrence` by a type test (13, 16) | 14 (built, test half: the driver folds `made.events` and `events` apart, and the tests' one stream is the sealed `Logged`), 16 (built, 23: the run's fold opens a `Happened` by an exhaustive `when`) |
| `Happened.Told`, `Happened.Own` of slice 16 repeat `Occurrence.Told`, `Occurrence.Own` (16) | 16 (built, 23: `Happened.OfSystem(occurrence: Occurrence<V>)`) |
| a saved occurrence says which family it is of (16) | 28 (built, 37, 29 taken with it): an event's kind says its family, the run's, the story's and what was told under names of the save's own, a system's own namespaced `system:name`; `EveryKindTest`, `D6JsonTest` |
| `Decision` has no equality, so `Next.Ask` is not a data class (17) | 16 (built, 23: both data classes; `Decision`'s constructor is private and its `invoke` copies the options) |
| answering goes through `Decision.answered`, never `decision.resume.answered` (17) | 19 (built, 26: `step` answers through `Decision.answered`, after its own `accepts` check) |
| first behaviour pin of `decidePolicy`'s typed decision and of `nextDecision`'s (17) | 20 (built, 27: the skirmish's `nextDecision` gives a `Decision<Move, Cue>` whose answer is the skirmish's own `Move`, and its policy opens `decision.resume`, a `Cue`, by an exhaustive `when`) |
| a `Next.Ask` on top of what a handler asked for stops the step; `next` is pushed last first (17) | 18 (built, 25: `[Ask, Run]` and `[Run, Ask]` in `SettleOrderTest`) |
| a saved wait: the decision's parts and the system's resume, written by the system's seam (17) | 28 (built, 37, 29 taken with it): `waiting` holds the decision's id, actor, prompt and options in order, and its resume through `SystemJson.writeResume`; `EveryKindTest`, `D6JsonTest`, `SavePointsTest` (saved while d6 waits on its cost) |
| the replay frame's resume is the kernel's own, neither `OwnResume` nor the story's (17) | Later (S11) |
| the policy answers a question asked in the middle of a step: TS hands `decidePolicy` a decision the engine built, resume `kernel:replay` (17, validator) | Later (S11): a typed question and a seam member of its own, since `decidePolicy` takes only a `Decision<OwnFrame, OwnResume>` |
| "a name is `system:name`" (TS `assertNamespaced`, `engine/kernel/system.ts` 455-504) and "two classes cannot share a name", deleted with `Kind` (17, validator) | 28 (built, 37): the first by construction: a system gives a `Kinded` name, one lower camel case word, and the save writes it as `system:name`, so it cannot write one of another namespace (`KindedTest`); a kind of another system or of none the system knows is `UnknownKind` when read (`DamagedLogTest`). The second per slot: each class of a system (frame, resume, effect, event) has its own write and read, so names are told apart within a slot only, and each system's golden save, read back as the save it was written from, fails when two classes of a slot share a name (`D6JsonTest`, `EveryKindTest`'s bout) |
| once `Decision` has value equality including its resume, the scene's lambda resume makes two `offer()` calls unequal (17, validator) | 16 (built, 23: `StoryDecision.Asked.OnOffer(scene, options)`, a data class; slice 19 compares only the pending decision's id (26)); 21 (built, 28: `ResumePlayOnTest` compares the decision a resumed fight waits on whole, a system's); 22 (built, 29: a session's `equals` compares the decision it waits on whole, the scene's `OnOffer` included) |
| a test pins that answering goes through `Decision.answered`, since the public `resume` skips its check (17, validator) | 19 (built, 26: `an option the rule systems decision does not offer is refused though the decision would take any`, over the croupier's resume, which takes any answer; with `accepts` checked first, `resume.answered` in place of `Decision.answered` alone is an equivalent mutant, recorded there) |
| TS asks `nextDecision` while a story frame is on top of the stack: only a system frame on top suppresses it (`engine/run/turn.ts` 157-164) (17, validator) | 18 (built, 25: asked with a story frame or nothing on top, and any decision stops the run; `SettleSystemDecisionTest`, with the old engine's counts), 20 (built, 27: a decision for an actor who is not the player is answered by the policy; `PolicyTest`, `PolicyNothingStackedTest`) |
| a decision's `options` and its resume's typed choices are tied by nothing (17, validator) | D&D plan (D14): derive the options from the resume's choices in one place |
| whether D&D ever emits duplicate option ids: Kotlin's `Decision` refuses them, TS allows them; unchecked (17, validator) | D&D plan: D14 checks |
| the place of a choice that has an id names nothing (17, validator) | built in the validator round of 11: no live TS path gives such an answer |
| a manifest's `kind` (`rules`, `adventure`) has no reader in the choice of a run's plugins (18) | 24 (built, 31: the scan's "kind … does not belong in …/" and `Catalog.adventures` read it; `world` too, read only to be refused); 26 (built, 33 and 35: `readContent` reads a story only of a plugin in `adventures/`, and `open` refuses a plugin that is no adventure, `Adventure "…" is not loaded`) |
| two installed plugins with one id (18, validator round) | built: `Selection.of` reads the first and gives `InstalledTwice` for each later one of a plugin the run needs. 24 (built, 31): the scan hands on every manifest it reads, in the order it meets them, the later copies of an id included, and keeps its own `InstalledTwice` finding with the folder of the first copy (`ScanOrderTest`, `ScanSelectionTest`). 26b (built, 35): the scan's own finding tells it, with the folder of the first copy (`duplicate plugin id, also at <root>`), under the later copy's `plugin.yaml`, among the scan's issues of the plugins that load; the selection's adds nothing (`RefusedChoiceTest`) |
| a version with zeros before a number is the number (`Version.parse("01.0.0")` is `1.0.0`, where TS keeps the text `01.0.0`), and a number too large for an `Int` is refused where the TS pattern accepts it (18, validator round) | 24 (settled, 31): the text is not kept; zeros before a number are dropped (`ManifestVersionTest`), a number past `Int` is refused with the old words for a bad value (`version: must be x.y.z`, and the range's and the system's), each a recorded difference; `ShippedPluginsTest` checks that every manifest under `plugins/` and `tests/fixtures` prints as written |
| TS puts a plugin's scan issues in place of "missing plugin" every time that plugin is visited, so one required twice, or by two plugins, repeats them (18, validator round) | 26b (built, 35: `what is in the way of a run is told in the order it is found`, the broken plugin required by the tale and by the zeta pack) |
| the scan's issues in a refused selection: in place of "missing plugin" for a plugin whose manifest did not load, and for each selected plugin between the load order's findings and the SDK's (18) | 26b (built, 35: in the scan's order, by the folder's name, so a later copy or an unreadable one of a plugin that loads is told; and in a run that is chosen, before what its content holds, `ChosenRunTest`. `Selection.order` names the plugins that load in a refused run too) |
| each `Selection.Finding` as an `Issue` with the TS words (18) | 26b (built, 35: `ChoiceIssues.kt`; every kind by the old engine's words, `RefusedChoiceTest`) |
| `Selection.Selected.order` is the order `Library.of` reads plugins in (18) | 13 (built: declaring and what is named go plugin by plugin in that order) |
| the folder half of "an id its plugin does not own": an id of another kind than its folder's (19) | 25 (built, 32: `Told.KindNotFolder`, in `NotOwn`'s words, and the entry not handed to `Library.of`; `ContentDeclaringTest`) |
| each `Library.Finding` as an `Issue` with the TS words and the file of the entry it names (19) | 25 (built, 32: `issuesOf`, every finding of an entry, `ContentFindingsTest`); 26a (built, 33: those of what an adventure names, with no file, `AdventurePluginTest`) |
| a plugin's declaring findings stand, in TS, among the issues of reading its files and before its adventure's (19) | 25 (built, 32: file by file and item by item, `ContentFindingsTest`); 26a (built, 33: before its adventure's, `AdventurePluginTest`) |
| `Library.entry` has no reader in main code (19) | 33 (built, 41): `readContent` lists the entries that play under their own id by asking the library for each; the system factory is the table callback's, handed `Content.Read` (D29b2) |
| twins (`playsAs`): read after every other entry, "plays as unknown entry", "without requiring its plugin", "a different kind" (19) | 27's validator round (built, 36), with `playsAs`: an entry that plays as another is read after every plugin's own, and the three refusals are told after every plugin's and the adventure's story's issues (`PlaysAsTest`, `PlaysAcrossPluginsTest`) |
| derived entries: once a kind can derive an entry, "unknown reference" asks whether what plays can be derived, not only whether it is declared (19) | D&D plan (D29), with `derive` |
| `Registry.contentIds`: the ids that play, by precedence then id (19) | 33 (built, 41: `Content.Read.entries`, the entries themselves) |
| `Selected` and `Refused` have no equality; a test compares their parts (18) | whoever first needs it; none planned |
| a range written with zeros before a number prints without them (`^01` as `^1`), since slice 1 (18) | 24 (settled, 31, as the row above: `^01` reads as `^1`, a range number past `Int` is refused; the shipped manifests print as written) |
| the SDK check of a plugin and of a system are two rules with one constant (18) | standing |
| the order `Selection.of` is handed the installed plugins in (18, 19, validator round) | 24 (built, 31): every copy, in scan order: root by root as the roots are given, in each root `rules` before `adventures`, in each of those the folders in the order of their files' paths, code unit by code unit (`a-b/` and `a.b/` before `a/`), as the storage lists them (`ScanOrderTest`) |
| a finding names its entry by id, which is not unique for `DeclaredTwice` and `NotOwn` (19, validator round) | 25 (built, 32): the k-th `DeclaredTwice` of an id under a plugin is that id's (k+1)-th declaration handed over in that plugin, the k-th `NotOwn` its k-th; an item refused for its shape or its kind is no declaration (`ContentDeclaringTest`). Entries are handed over in listing order, never sorted (`ContentOrderTest`) |
| a file in a plugin's own folder: "unknown file" for one that is not its manifest, or, in an adventure, not one of its story files (25) | 26a (built, 33: `readContent` reads the story files where they are listed, `AdventurePluginTest`) |
| a `Library.Finding` of what an adventure names (`from` null) told with no file: no caller of 25 hands `named` (25) | 26a (built, 33: `AdventurePluginTest`) |
| what every system's decoder needs of the adapter: zod's words for a number out of range, one not whole, a value not one of a list (`Problem` is sealed in the adapter), and a public way to make `Problem.UnknownKeys` (25) | the words: 26a (built, 33: `TooSmall`, `TooBig`, `NotPositive`, `NotWhole`, `AboveWhole`, `BelowWhole`, `NotOneOf`, `TooShort`, `TooFew`). `UnknownKeys`' public constructor: 27 (built, 36: public, of one key or more, its keys a copy; `UnknownKeysTest`). D29 asks for what D&D's kinds need beyond these. True and false: built in slice 25's validator round, `Yaml.TrueOrFalse(value)` (`ContentValuesTest`) |
| `named` is keyed by the adventure's own plugin; what a required adventure names is held to that adventure's requirements, not the requested one's, and comes first, in load order (19, validator round) | 26a (built, 33: every adventure plugin of the run is read; `a required adventure is checked first and held to what it requires itself`) |
| a ring of replacements nothing leads into loads and is found under no id (19, validator round) | decided (#246, the owner, 2026-12-09; open question 6 of 14.7): a deliberate difference, each entry of such a ring is found in itself, `ReplacementCycle(plugin, through = the entry, from = the entry)`, after all else `Library.of` finds, and told in that entry's file (`LibraryLoneRingTest`, `ContentFindingsTest`) |
| what the system made comes before the story's own: its events before `StoryResult.events`, what it wants next above `StoryResult.frames`. Since 14 that is the type's contract and no line of the story (20) | 18 (built, 25: `worked` in `Settle.kt`; `SettleOrderTest`'s three paths) |
| `StoryResult.made` has no reader in main code (20) | 18 (built, 25: `SystemRules` is the `Rules` whose `X` is `SystemResult<V, F, R>`; a check's is `SystemResult(result.events, result.next)`; `settle` reads it) |
| the director's turn after a `GmOpportunity` is read off what the system made, not off the story's events (20) | 18 (built, 25) |
| the tests' `Logged` (the story's event or a system's occurrence, in one stream) repeats slice 16's `Happened` (20) | stays in the story's test sources: `domain/run` is above `domain/story` |
| on entering a scene TS gives the story's `sceneEntered` first and then the system's events from its `sceneEntered` hook (`engine/story/runtime.ts` 606-618), and the D&D system implements the hook (`plugins/systems/dnd5.5e/core/index.ts`). `StoryResult.made` with "whatever it holds comes first" cannot express that path (20, validator round) | Later (S10; D22, D23): either the hook stays out of `StoryResult.made` (`settle` asks the system once it has the entry) or the contract of `StoryResult` is amended. TS calls the hook with the system's state as it is before the frame's events are folded |
| `settle` keeps "the system's first" on each path, with a test that fails when the two are swapped (20, validator round) | 18 (built, 25: `SettleOrderTest`: a check, an effect, the start of an encounter; the swaps `story-before-system` and `system-next-under-story` die by them) |
| the director's frame after a GM opportunity (20, validator round) | 18 (built, 25: `an opening for the game master gives the director a turn once all that follows is done`; on a d6 round's miss in the goblin traces) |
| the `Rules` adapter hands the step's dice (20, validator round) | 18 (built, 25: `each system effect rolls once on the play dice and the roll is recorded`) |
| `Playing.kt`'s `Came.frames: List<Any>`, `Turn.then: Any` and `offered(): Any` (20, validator round) | 15 (built, 21): `List<StoryFrame<*>>` and the tests' sealed `Put` |
| `Adventure.party` and `opening` have no reader in main code (21) | 17 (built, 24): `Game.opening` draws the companions from `Adventure.party`, hands the system its setup and then pushes `Adventure.opening(world dice)` last first, so the first frame listed runs first. Until then `AdventurePartyTest` and `OpeningTest` pin them |
| `Adventure.references` has no reader in main code (21) | 26a (built, 33): `readContent` hands it to `Library.of` as `named` under the adventure's plugin |
| equality of `Effects`, `StoryFrame.ApplyEffects` and `AfterEncounter` has no reader in main code (21) | 16 (built, 23: `Stacked.Story(frame)` and `GameState` compare by it); tests: 17 (built, 24: `OpeningStackTest`), 18 (built, 25), 21 (built, 28: the fold's stacks hold an `AfterEncounter`, a resumed defeat's an `ApplyEffects`). In main code: 22 (built, 29: `BoundSession` is a data class holding the `GameState`, so its `equals` reads them; `SessionEqualityTest`, `ReplayRunTest`) and 30 (built, 38: `RandomBot` compares `ReplayRun(session)` with the session whole; `FailingTest`, `RandomBotOnD6Test`) |
| a refused adventure names nothing: TS hands the loader an adventure's references also when the adventure has issues, so a broken adventure is told of its unknown content in the same go (21) | 26a (built, 33): kept. `AdventureResult.Refused` gains `references`, read off the same parts by the same `Adventure.references`; `an adventure that does not hold together names the rule systems content all the same` (story), `what an adventure that does not hold together names is checked all the same` (adapter) |
| the ends of encounters are listed, in `Adventure.references`, encounter by encounter as listed; TS lists first those whose id reads as a whole number, smallest first (21) | deliberate difference; 26 and `Library.of` see only another order of findings for such an adventure |
| every `Encounter` and `SystemEffect` of a rule system says what it names (21) | D&D plan: each of its implementers gains `references` when the track merges this; one that forgets does not compile |
| `filterIsInstance<StoryEffect.Goto>` and `it is StoryEffect.Goto` in `StoryFrame.kt` and `Reachability.kt`: a type test over a sealed type (20, validator round) | built in the validator round of 14: `StoryEffect.destination`, one exhaustive `when` |
| The world dice are drawn for the companions, then by the system's setup, then by the variants; and after a variant's goto enters a scene the director can fire a beat before the next variant's frame runs (21, validator round) | the dice: 17 (built, 24). The beat: 17 keeps each variant's frame a frame of its own on the stack (built, 24); that the director fires between them is settling, 18 (built, 25: `the variants run last listed first and a beat fires where one of them leads before the next runs`) |
| A part that throws at construction stops `Adventure.of` from reporting the other findings in the same go, which the old engine does; a default `Party()` would let it carry on (21, validator round) | 26a (built, 33): nothing throws. A refused party is a flaw of `adventure.yaml`, and the story is checked with a default `Party()`; what else a constructor refuses stands in for itself |
| Frame equality is only as good as each `SystemEffect`'s own `equals`: implementers need value equality (21, validator round) | D&D track |
| "Resources that start at 0 left out" is equivalent only until something lists a story's resources; `hashCode` of `Effects` and of the frames is untested because nothing hashes them yet (21, validator round) | whichever slice first lists a story's resources, or hashes a frame |
| `Game.adventure` (14.3, slice 16) (23) | 17 (built, 24): `Game.opening` reads it. Slice 16's fold reads only the system |
| `DiceRolled.rolls` (14.3, slice 16) (23) | 18 (built, 25: every trace compares each `DiceRolled` whole; the croupier's check rolls two) |
| equality of `RunEvent` and `Happened` (23) | 18 (built, 25: data classes; `RunEventEqualityTest`, `HappenedEqualityTest`) |
| `GameState` equality, and `StoryState`'s and `Decision`'s in it, have no reader in main code (23) | 21 (built, 28: `FoldTest`, `ResumeTest` and `ReplayTest` compare states whole, the fold's against the run played straight through); in main code 22 (built, 29: `BoundSession`'s `equals` reads the state, and `Pending`'s, so the decision's, through the decision it waits on) and 30 (built, 38: the bot's replay check, the session played again compared whole with its own; since slice 30's validator round, section 39, the check compares what each would save, since a loaded session tells nothing and its replay tells its last scene) |
| every class a system puts in a `GameState` compares by value: its state, frames, resumes and effects (23) | D&D track (D13, D14): `DndState`, `DndFrame`, `DndResume`; frame effects already noted (21) |
| a test compares the `RunStarted` the opening gives by its `state` only, since run events compare by identity (24) | 18 (built, 25: `a settled opening starts with the run as it was opened`) |
| an empty seed is refused where the old engine opens a run from it (24) | deliberate difference (Kotlin's saves are a clean break and its drivers new; the old engine's text-play script does make one, section 24). 22 (built, 29): `SeedSource.next()` gives a `Seed`, which cannot be empty, and `StartRun` takes no seed text; `Seed.parse` and the refusal of an empty seed go to the first code that reads a seed as text: the black-box adapter (built, 39: a case's `start` or `restart` from an empty seed starts no run, `StartingTest`), 28 (built, 37: `Seed.parse`; a save's empty seed is `Malformed("save.seed")`, `DamagedHeaderTest`); 30 (built, 38): the bot never makes one, since it reads no seed as text and `NumberedSeeds` (in `app/headless` since slice 30's validator round) gives `<prefix>-<n>`, two characters at least, an empty prefix too (`NumberedSeedsTest`) |
| a variant's weights are `Int`, so their sum overflows past 2^31 - 1, where the old engine sums them as doubles and its dice take a count up to 2^32 (21, slice 17's validator round) | deliberate difference: 26a (built, 33) refuses, as a finding of reading the file, a variant whose options' weights, or beats whose weights, sum past `Int.MAX_VALUE` (`DifferencesTest`). No shipped adventure comes near |
| the party a run draws (`partyIds`, `companions`), Later with the party view (24, slice 17's validator round) | Later: when the party view adds it to the state, the field is optional in a saved payload (28, 29), so a save written before it still loads |
| a decision for an actor who is not the player, from `nextDecision` or waiting on the stack, stops the run in 18 as the player's does (25) | 20 (built, 27: answered by `decidePolicy` with the piece's dice recorded, as the old engine does; the skirmish gives both, from `nextDecision` and waiting on top; a companion's decisions too since the validator round, so the check is for the player, not for the monster) |
| the old engine asks `nextDecision` once more before an answer, in `step`'s `pendingDecision` (25) | 19 (built, 26: `pending` asks it, and `step` asks through `pending`; the goblins' count is the old engine's 11, the floor's conditions are asked three times, `WaitingTest` counts each branch) |
| the test driver `answered` (`run/fixtures/Answering.kt`) pushes the answered decision's frame, over a wait taken off, as the old engine's `answerEvents` does (25) | 19 (built, 26: `step` does it in main code; the driver calls `step` and `start`, and every answered trace gains the answer's own events) |
| `Input.Answer`'s option is an `Option.Id`, so a blank option cannot be put to `step`; the old engine refuses `""` as `Unknown option ""` (26) | deliberate difference; 22 (built, 29): `Session.answer` takes an `Option.Id` and answers the pending decision by its id |
| `Step.Refused`'s three cases carry the parts of the old engine's words, not the words (26) | 21 (built, 28): `replay` throws a refused answer in those words, `ReplayRefusedTest`; 22 (built, 29): the words moved to `Step.Refused.said`, read by `replay` and by whoever shows a session's `Answered.Refused`; `SessionRefusedTest` |
| `Input` as a whole has no reader in main code; each case has one (`start`, `step`) (26) | 21 (built, 28): `LogEntry.input` holds either; `replay` and `resume` read it by an exhaustive `when` |
| `Step.Taken` compares by identity, since `Turn` does (26) | settled, 22 (29): no main code compares a step or a turn whole; a session keeps a turn's parts, never the turn, so neither gains equality |
| `Turn` has no equality; its tests compare its parts (25) | settled, 22 (29): a session keeps the turn's state, events and pending decision, never the turn, so `Turn` needs none |
| the story never gives two frames in one result, so `settle` reversing them cannot be seen (25, mutation pass) | standing: a story frame that gives two adds the test |
| `wouldEnd`'s second caller: the old shell asks the player to confirm a choice that surely ends the adventure (`wouldEnd(…, true)`) (26, validator round) | the UI (decided in 22, section 29): it feeds the black-box screen's `shown.endsEarly`, which is the UI layer's, not the core screen milestone A compares. The smart bot's use stays milestone B (D30). The UI calls only use cases, and neither `Session` nor `Table` gives it the `Game` `wouldEnd` needs, so the UI slice adds a `Session` member that names the choices that surely end the adventure, and the domain's reading behind it, since `wouldEnd` is not ported yet (section 26, decision 7; slice 22's validator round) |
| a typed text answer: `Input.Answer`'s option is an `Option.Id`, so text is refused as no option until S8 gives it a path of its own (26, validator round) | Later (S8, D26) |
| a saved log holding a blank answer, whose `Input.Answer` or `Option.Id` cannot be built (26, validator round) | 21 (built, 28): a domain `Save` cannot hold one, since neither can be built blank (`InputTest`); 28 (built, 37) turns the failed construction into a finding of an unreadable save, `Malformed` at the answer's option or at the input (`DamagedLogTest`) |
| the black-box driving adapter: speaks the contract of `blackbox.md` (commands in, observable screens out) and calls only use cases, beside the bot (black-box suite) | 31 (built, 39): `BlackBox` in `adapters/input/blackbox`, beside the bot, through `StartRun`, `AnswerDecision`, `SaveRun` and `LoadRun` alone: a number by place, a text by id then by label without case and the spaces around it, `choose`, an `act` of several ids, the three refusal codes, `save`, `load`, `restart`; `saves` and `delete` were `Played.Owed` to the session layer (14.5) until it built them (section 52), through `ListSaves`, `DeleteSave` and `Autosave`. 22 (built, 29) gave the screen's core fields through `Session`, 23 (built, 30) the saves |
| the black-box runner: replays each recorded case through that adapter and compares each screen, tolerating only `kotlin/testing/blackbox/differences.json` (black-box suite) | 31 (built, 39): `BlackBoxCorpusTest` in `app/headless`, every d6 case `A` passes on every screen (milestone A), `restart` whole, `saves-listing` whole but where `saves` and `delete` are owed (the validator round); `differences.json` tolerates nothing, so every step is compared whole. D30 (milestone B: `goblin-ambush`); the whole corpus and the book goldens before the old game is deleted (#240) |
| another adventure's save refused (14.3, slice 21) | 23 (built, 30): `LoadRun` opens the adventure the save's name gives, and `Table.load` refuses a save whose header names another as `AnotherAdventure(saved, playing)`, without folding it; `Save.Header` gained `adventure` for it. The domain's `Game` knows no adventure id, so the table holds it |
| `Save.Header.seed` (14.3, slice 21) | 23 (built, 30): a loaded session's `seed` is the header's, and `replayed` plays it again from there (`LoadRunPlayOnTest`) |
| a save's plugin versions and hashes: "needs the plugin … which isn't loaded", "has changed since this save" (21) | 28 decided (37): Later (14.5). A Kotlin save holds no plugin list; the run is taken up under the content as it is now, and what the log holds that the rules or the adventure cannot take is `Damaged` |
| "The save is damaged": rules that throw while a save is folded or its settling checked (21) | built in slice 23's validator round (30): `resume` refuses as `Damaged` a log the rules or the adventure refuse with an `IllegalArgumentException`; anything else thrown still escapes. Slice 28's validator round (37): the one check that threw otherwise, a run standing in no scene asked what it offers, now waits on none, so a log whose header is sound never throws out of `resume` |
| the resume from a save made in the middle of an attack (27, and slice 20's validator round) | 21 (built, 28: `ResumePlayOnTest`) |
| `Table.scenes`, `Session.visited` and the scene's id, in the plan's slice 22 (22) | 30 (built, 38), on `Session`: `standsIn` (the scene's id), `visited` and `scenes`, since the bot holds the sessions `StartRun` gives and never a `Table`; `Adventure.sceneIds` and `Game.sceneIds` give the scenes in the adventure's order (`SessionScenesTest`, `ReportTest`) |
| a run whose plugins the scan found something wrong with loads through `readContent` (a story file that is a symlink leading nowhere is no file there); an absolute root reads outside the storage (33, validator round) | 26b (built, 35: `a run whose content reads well is refused for what the scan found`; `a root outside the storage is refused before anything is scanned`) |
| the old engine reads the content of a refused choice's plugins whenever their one system is installed, and tells it after the choice's issues (35) | deliberate difference (35): a refused choice is not read further |
| the old shell reads an adventure again when its plugins' files change; a source here sets an adventure out once (35) | deliberate difference (35); the session layer (Later) decides whether an author's edits are picked up during play |
| a content source of several rule systems: the old `loadRun` takes every installed system (35) | Later: the shipped game has one; a source of several is a list of what each system's line wires, when a second ships |
| `D6Files` refuses a blank encounter id with a flaw: `Encounter.Id` refuses it where the old d6 schema takes it (33, validator round) | 27 (built, 36: `0.id: must not be blank`, a recorded difference, `blank-encounter-id`; `DifferencesTest`) |
| the wiring of a `YamlContentSource` (35, validator round): its `SystemDefinition` and the `Game`'s system from one object; its roots checked when it is built; its tables kept for good in a map that is not synchronized | 31 (built, 39): `installed` builds the source's `SystemDefinition` and the `Game`'s system from the one `GameSystem` it is handed; the roots are checked when the source is built (`checkRoots`, `SourceRootsTest`). The map of tables stays unsynchronized: the UI, which may open adventures from more than one thread and keeps a session long, decides |
| `Seed.parse`, and a blank setting choice read from outside as none (17, 22) | the first code that reads a seed or a setting as text: the black-box adapter (built, 39: a case's `start`, `Seed.parse`, and a setting or a choice left blank read as none, `StartingTest`), 28 (built, 37: `Seed.parse` reads a save's seed; a save's setting choice is an `Option.Id`, so a blank one is `Malformed`, as a blank answer is); 22 takes both typed (section 29) |

Could not place, because each waits on something no slice here brings:

- Section 12: three tests read main code above their subject's package (`FactionTest`, `ConditionTest`,
  `AdventureKeepsItsPartsTest.keeps its parts when the callers collections change`), and `Scene.text` is pinned only from `OfferTest`.
  "A later slice that gives any of them a nearer reader should move it": no slice to milestone A does.
- Section 2: `ActorId.toString`, until a message prints an actor.

### 14.5 Later (after milestone A), one line each

- **Precedence**: built, slice 33 (section 41).
- **The system factory (S4)**: built differently, slice 33 (section 41): `YamlContentSource`'s table is handed the run's `Content.Read` and returns `Opened`, so the wiring builds the system from it (D29b2).
- **World plugins**: `PluginKind.World`, world kinds, lore, "a world plugin can require only world plugins", a
  system's content kind that "belongs to a world kind" (`worldClashes`), and a run of world plugins only, which
  loads with no system.
- **Manifest fields nothing reads before milestone A**: `distribution`, `edition`, `attribution` (`precedence` is kept since slice 33).
- **A run of several requested plugins**: TS `loadRun` takes a list and every caller in `engine/` and `app/`
  passes one (`session.ts`, `load-adventure.ts`, `check-pack.ts`, `import.ts`); `tests/srd-twins.test.ts` 158
  passes two, an adventure and a book. `Selection.of` takes one.
- **The ids of a library in order**: built, slice 33 (section 41), as `Content.Read.entries`.
- **Content hash**: a plugin's hash, the save header's plugin list, "this save needs the plugin", "the plugin has
  changed since this save".
- **Saves that must keep loading**: a locked-kinds fixture, golden saves, migrations, "The save is damaged".
- **Asking in the middle of a step** (S11, old slice 17). D31. With it, the policy's answer to such a question: a
  typed question and a seam member of its own (section 17, validator round).
- **Rests, scene actions, `sceneEntered`** (S10, old slice 18). D22, D23. The hook's events follow the story's own
  `sceneEntered` in TS, the reverse of `StoryResult.made`'s order: S10 keeps the hook out of `made` or amends the
  contract (14.4; section 20, validator round).
- **`Decision.policy`** (S7). D41. **Typed text answers** (S8). D26.
- **The bot's `smart`, `rests`, `avoidEndings`** (`tactical`, `wouldEnd`) and the defeat bands. Milestone B (D30).
- **Playing in text**: the screen of `headless.ts`, `play.ts`, a random `SeedSource`.
- **The session layer**: built (section 52). `ListSaves`, `DeleteSave` and `Autosave` were U3's (section 46), and
  `SettingsFor` U1's (section 43), which is all the old `settingsFor` was: the system's settings for the setup screen,
  not UI preferences. Section 52 adds undo (`UndoAnswer`, `Session.undoable` and `undone()`, `Decision.revisable`,
  `SystemSetting.forgiving`), the steps played on a save's card, and the black box's `saves` and `delete`, so the d6
  gate case `saves-listing` passes whole. What the window still owes is in `ui-slices.md` ("The session layer: what
  the UI owes").
- **What only the UI reads**: `Distribution`, adventure `title`, `blurb`, `levels`, scene `art` with "missing
  asset", `ambience`, NPC names, clock labels, faction names, secrets' truths, `Option.hidden`, the companions in
  the game state.
- **Tooling**: check-pack, lint, coverage, the importer, narration.
- **`suspend` ports**, when a browser target is added.
- **`adapters/input/compose-ui`, `app/desktop`.**

### 14.6 Old slice numbers

| Old | Was | Now |
|---|---|---|
| 9 | run: registry | 12 (manifests, selection), 13 (entries, replacements, references); precedence: Later |
| 10 | run: game state and starting a run | 9 (settings, party members), 15 (party, variants), 16, 17 |
| 11 | run: the turn loop | 18, 19, 20 |
| 12 | run: saves and replay | 21 (domain), 23 (ports and use cases); plugin hashes: Later |
| 13 | content-yaml: manifests and scanning | 24 |
| 14 | content-yaml: entries and adventures | 25, 26, 27 |
| 15 | save-json | 28, 29; locked kinds: Later |
| 16 | app/headless: bot, milestone A | 30, 31 |
| 17 | asking mid-step | Later (S11) |
| 18 | rests, scene actions, `sceneEntered` | Later (S10) |
| 19 to 26 | the D&D outline | `dnd-slices.md`. Old 21's `Decision.text`: Later (S8). Old 23's `startEncounter` options: 9. Old 26: D30 |

The D&D plan writes old numbers as `E9` to `E16`: its "E9" (registry) is 12, 13 and the three Later items D29
needs (precedence, the factory, S12); "E10" is 17; "E11" is 18 to 20; "E14" is 25 and 26; "E15" is 28.

### 14.7 Open questions for the owner

1. **Where the plugin rules live.** Manifests, selection, replacements and the reference check are pure domain rules,
   and the layout names three domain modules. This plan puts them in `domain/kernel` (`plugin`, `content`), where
   `PluginId`, `SystemRequirement` and `ContentId` already are, and which the D&D plugin can see. The other way is a
   fourth module, `domain/library`. *Recommendation:* the kernel; a module for about ten files buys nothing yet.
2. **What a save holds.** TS saves the events, so a load never rolls again and a rules fix cannot change what
   happened. That needs a JSON codec for every class a system persists (about 220 kinds for D&D) and is the reason
   for `SaveFormat`, `SystemJson` and slice 29. Saving only the seed and the inputs would delete all of that, and
   every rules fix would then break or silently change old saves. *Recommendation:* keep the events, as the design
   doc says; the codecs are written once per kind and are exhaustive `when`s.
3. **Seam parameters whose reader is on the D&D branch.** Slice 9 adds state, dice, options and party names to the
   seam. d6 reads none of them; in this branch their first readers are the test system of the `Rules` adapter
   (slice 18) and the loop's test system (slice 20).
   Rule 5 asks for a reader in main code. *Recommendation:* allow it for the seam, since a seam's reader is a plugin
   by nature, and tell the validator; the alternative is to hold S1, S2 and S9 until slice 20, which blocks D13.
   **Decided for slice 9 (the owner's default, on the recommendation):** allowed, as a recorded exception to rule 5.
   Section 15 lists each such parameter. Those the kernel itself hands on (`resolveCheck`'s `state` and `dice`,
   `RunSetup`'s parts) have a behaviour test in slice 9. The rest (`startEncounter`'s `options`, `state` and `dice`,
   `runFrame`'s `state`, `applyEffect`'s `state` and `dice`, `decidePolicy`'s `state` and `dice`) are pinned only by
   the compiler until slices 18 and 20, because the kernel has no code that forwards them and a test that calls a
   fake's own handler tests the fake.
4. **Where the Kotlin tests read the d6 fixture packs from.** `kotlin/` is meant to be self-contained, but the
   oracle runs the TS over `tests/fixtures`. *Recommendation:* read `../tests/fixtures` until the TS is deleted, then
   move the packs under `kotlin/testing/`; two copies would drift. *Settled* (#244, the owner, 2026-12-08): the
   packs are copied byte for byte to `kotlin/testing/d6`, which every Kotlin test, the harness and the desktop game read,
   so either implementation can be deleted without touching the other; the TypeScript keeps its own copy until it goes.
5. **The application hides a system's state** (14.1). The UI will get sheets and the board through members of
   `Session` that the system fills, as the TS shell does, not by reading `DndState`. *Recommendation:* accept it;
   the other way is a Compose UI generic in eight types, or a cast.
6. **An entry that replaces itself, or any ring of replacements nothing leads into, loads and is then found under
   no id.** TS reports a ring only where something names one of its entries (a reference, something an adventure
   names, or an entry that would replace one of them). With nothing leading in, `loadRun` succeeds and
   `registry.content(id)` gives nothing for every id of the ring, their own included: a `replaces` mistyped as the
   entry's own id, or as an entry that replaces it back, makes content vanish with no issue. `Library.of` ports that
   as it is today (section 19; the first three tests of `LibraryRingTest`). Should Kotlin
   report it instead? *Recommendation:* yes, as a finding: `ReplacementCycle(plugin, through = the entry,
   from = the entry)` for each entry of a ring, whether or not anything leads in, recorded as a deliberate
   difference. No shipped pack under `plugins/` or `tests/fixtures` can depend on the silence, since an entry that
   plays under no id cannot be reached; the cost is three oracle rows that become hand-written expectations. Until
   the owner decides, the port stays faithful.
   **Decided** ([#246](https://github.com/yonatankarp/re-roll/issues/246), the owner, 2026-12-09: "we should not
   override without telling somewhere"): reported, as a deliberate difference from the old engine, so that nothing is
   replaced without a word. Narrower than the recommendation: only a ring *nothing leads into* gains a finding, one
   `ReplacementCycle(plugin = the entry's, through = the entry, from = the entry)` for each of its entries, in the
   order the entries are read, after every other finding of `Library.of`, since whether anything leads into a ring is
   known only once every reference and name is checked. A ring something leads into was already reported where it
   is led into, and stays reported there alone, so the old engine's rows for it keep pinning the port. The four tests
   that pinned the silence (`LibraryRingTest`'s first four) moved to `LibraryLoneRingTest` with hand-written expected
   values, which no oracle can give since the old engine is silent here. Section 19 has the rule (step 5).

## 15. Slice 9 in detail

What a handler is handed: seam changes S1, S2 and the kernel half of S9. `domain/kernel` only, with
`testing/system-d6` and the story's test fake `D6Rules` edited so they still compile. The story's port `Rules` does
not change. Oracles, in `/private/tmp/claude-501/s/881077021664/scratchpad/slice9/`:

- `oracle-coin.ts` (output `oracle-coin.out`, 180 lines). Its first part runs `resolveSettings`
  (`engine/run/turn.ts`) over the settings `SystemSettingTest` builds. Its second part is the kernel tests'
  `CoinSystem` written over the TS seam's own shapes (`RunSetup`, `SystemContext`, `EncounterOptions` of
  `engine/kernel/system.ts`) and rolled with the TS dice (`createDice(rngFromSeed(seed))`), so every number and
  every roll in `GameSystemTest` is the TS generator's. After the fix round `GameSystemTest` uses its "check" and
  "createRun" rows only (the purse of a "createRun" row is the sum of its rolls and is not kept); the "start",
  "flip", "windfall" and "policy" rows are for slices 18 and 20 to draw on.
- `oracle-d6-rolls.ts` (fix round, 10 lines of output): the d6 fixture's `createRun` with settings chosen, and the
  rolls its `startEncounter`, `d6:payCost`, `d6:gainLuck` and `decidePolicy` make, which is none.
- `oracle-d6.ts`, `oracle-d6-more.ts`, `oracle-d6-definition.ts` (25, 24 and 20 lines), the slice 2 scripts pointed
  at this worktree and run again: the d6 fixture gives what it gave, and every expected value of `D6SystemTest` is
  kept. The oracle hands each handler a player with one luck, and so do the tests now.

### The seam as it is

```kotlin
abstract class GameSystem<State, AnyCheck, AnyEncounter, OwnFrame, Effect, Predicate>(val definition: SystemDefinition) {
    abstract fun createRun(setup: RunSetup): State
    fun resolveCheck(asked: AnyCheck, state: State, dice: Dice): CheckResult
    protected abstract fun decideCheck(asked: AnyCheck, state: State, dice: Dice): CheckResult
    abstract fun startEncounter(encounter: AnyEncounter, options: Encounter.Options, state: State, dice: Dice): SystemResult
    abstract fun runFrame(frame: OwnFrame, state: State, dice: Dice): SystemResult
    abstract fun applyEffect(effect: Effect, state: State, dice: Dice): SystemResult
    abstract fun holds(predicate: Predicate, state: State): Boolean                      // unchanged
    abstract fun applyEvent(state: State, event: SystemEvent): State                     // unchanged
    abstract fun decidePolicy(decision: Decision, state: State, dice: Dice): Option.Id
    open fun nextDecision(state: State): Decision? = null                                // unchanged
}

class RunSetup(settings: Map<SystemSetting.Id, Option.Id>, party: List<Member>, val dice: Dice) {
    val settings: Map<SystemSetting.Id, Option.Id>   // a copy
    val party: List<Member>                          // a copy
    data class Member(val id: ActorId, val name: String, val role: Role) { enum class Role { Player, Companion } }
}

class SystemSetting(val id: Id, private val label: String, options: List<Option>, private val default: Option.Id) {
    fun resolve(chosen: Option.Id?): Option.Id
    @JvmInline value class Id(val value: String)
}

class SystemDefinition(id, sdk, outcomes, contentKinds, kinds = emptyList(), settings: List<SystemSetting> = emptyList())
```

Files, all in `kernel.system`: `GameSystem.kt`, `RunSetup.kt`, `SystemDefinition.kt` changed; `SystemSetting.kt` new.
A party member belongs to `RunSetup` only, so it is nested there (rule 10): `RunSetup.Member`, with
`RunSetup.Member.Role`. The slice first built it as a top-level `PartyMember`; the fix round nested it.
`kernel.encounter` did not change: `Encounter.Options` is slice 8's.

The kernel's packages, derived from the imports after the change, are what section 12 drew. `system` already read
`decision` (for `Decision` and `Option.Id`), so `SystemSetting` and `RunSetup` add no edge, and there is no cycle:

```
actor, encounter, frame, dice, version -> (nothing)
event    -> actor, encounter
decision -> actor, frame
check    -> event, frame
plugin   -> version
content  -> plugin
system   -> actor, check, content, decision, dice, encounter, event, frame, plugin, version
```

### Callers changed

| Caller | Change |
|---|---|
| `testing.d6.D6System` | every handler takes the new parameters and reads none of the new ones, as the TS fixture reads neither its context's state nor its third argument; `createRun` keys luck by `RunSetup.Member.id` |
| `D6SystemTest` | hands each handler a player with one luck, as `oracle-d6.ts` does, an `Encounter.Options` and dice; the party is four `RunSetup.Member`s. No expected value changed, 19 tests. The fix round compares the rolls of every handler that should make none, and starts two runs with settings chosen |
| the story's `D6Rules` (test fixture) | `resolve` hands the system its state and the dice of the check; `apply` and `start` hand it the state, the options and a `LoadedDice()` with nothing loaded, which refuses a roll: the d6 system rolls for neither, so a roll there would now fail the story's tests |
| `story.scene.Rules` | a comment only. The port is as slice 8 left it |
| `ScriptedRules`, `TollRules`, `WatchedRules` | none: they implement `Rules`, not the seam |
| kernel `CoinSystem`, `GameSystemTest` | rewritten (below) |

### Rule 5: the recorded exception

Decided by the owner's default on open question 3 (14.7). A seam parameter whose only main-code reader is the D&D
plugin on `claude/kotlin-dnd` is allowed here, because D13 cannot implement `GameSystem` without it. d6 reads none
of them, as its TS original does not. Nothing else in the slice is under the exception.

The slice first claimed a behaviour test for each, over a `CoinSystem` that read them all. The validator refused
four of those tests, rightly: they called `startEncounter`, `runFrame`, `applyEffect` and `decidePolicy` on the fake
itself, so no kernel code ran between the test and the fake and no change to main code could fail them. They are
deleted, and `CoinSystem` is cut to a check and a run's start. What is true now:

| Parameter | Reader to come | Pinned in slice 9 by | First behaviour pin |
|---|---|---|---|
| `decideCheck`/`resolveCheck` `state`, `dice` | D13 | `a check is decided from the state and the dice it is handed` (four coins by four seeds, with the rolls) and `a check comes out as one of the systems outcomes`: `resolveCheck` is kernel code that hands both on to `decideCheck` | slice 9 |
| `RunSetup.settings`, `RunSetup.Member.name`, `RunSetup.Member.role` | D13 | `a run starts from the settings the party and the dice it is handed` (no setting, the default, the other option, that option chosen for another setting; a renamed player, a companion first, two players, no player) shows a system can read them; `RunSetupTest` shows the setup keeps what it was given | slice 17, which fills the setup (built, section 24: `OpeningPartyTest`, `OpeningSettingsTest`) |
| `startEncounter` `options`, `state`, `dice` | D14 | the compiler only | slice 18 |
| `applyEffect` `state`, `dice` | D13 (treasure, scene damage) | the compiler only | slice 18 |
| `runFrame` `state` | D14 | the compiler only | slice 20 |
| `decidePolicy` `state`, `dice` | D20 (`state`), the build policy (`dice`) | the compiler only | slice 20 |

"The compiler only" means: the parameter is in the abstract signature, d6 and `CoinSystem` must declare it, and
nothing in this branch reads it or forwards it yet, because the kernel has no code between a caller and those
handlers. Two obligations follow, both in the owed table at 14.4:

- **Slice 18** tests the `Rules` adapter over a `GameSystem` with a system that reads its state and the
  `Encounter.Options`, so that an adapter handing over a stale state, another state or other options fails a test.
  d6 cannot be that system: it reads no state outside `d6:hasLuck` and no options.
- **Slice 20** gives the loop a test system whose frame and policy read the state and roll, and compares the rolls.

`SystemSetting.resolve`, `SystemSetting.id` and `SystemDefinition.settings` are not under the exception: each has a
behaviour test of its own, and slice 17 reads all three.

### Where the plan and the TS disagreed, and what was decided

1. **`decidePolicy` is handed the dice.** The plan (and S1 of the D&D plan) wrote `decidePolicy(decision, state)`.
   TS hands a policy the same context as every handler (`systemContext(dice, current)` in `settle`,
   `engine/run/turn.ts`), logs a roll it makes, and the D&D build policy rolls (`buildPolicy` ends in
   `pickStep(step, context.dice)`, `plugins/systems/dnd5.5e/core/character.ts`). The TS wins:
   `decidePolicy(decision, state, dice)`. Slice 11's line in 14.3 is corrected.
2. **`CoinSystem` reads its state for a check and its setup for a run's start**, as the plan had it. The slice
   first gave it an encounter, a frame and an effect of its own; the fix round took them out with the four tests
   that called them (above).
3. **A setting with no options has no rule of its own.** The plan lists "no options refused"; it is refused by the
   rule that the default is one of the options, with that rule's message.
4. **`SystemSetting.options`, `default` and `label` are private.** The plan lists them among its members.
   `resolve` is the only reader of the first two and the blank check of the third until the setup screen (Later),
   and a public member with no reader is rule 5's. The setup screen's slice opens the three.
5. **`resolve` takes the option chosen for that setting, or null**, not the whole record of choices that
   `resolveSettings` takes: finding a setting's choice in the record is slice 17's line.

### Deliberate differences from the TS

- **No `SystemContext`.** State and dice are parameters; `content` and `contentIds` are not built (a system gets
  its content when it is constructed, S4), and `ask` is Later (S11).
- **The adventure's `setting` has no path to the system yet.** TS hands it in `RunSetup.setting` and
  `SystemContext.setting`, and the D&D system reads it: `createRun` puts it in the access it builds characters with
  (`plugins/systems/dnd5.5e/core/index.ts:644`), and `meetsPrerequisite` refuses a feat whose `campaign` is not the
  adventure's (`core/character.ts:723`). It is the adventure's, not content, so S4 does not cover it. It joins
  `RunSetup` in the slice whose D&D reader first needs it: the one that first offers a feat with a `campaign`
  prerequisite (`meetsPrerequisite`; D44 as `dnd-slices.md` has it today). A handler after the start has no context
  to read it from, so the system keeps it in its own state from `createRun`. No shipped content uses it: no shipped
  feat has a `campaign` and no shipped adventure a `setting`.
- **`startEncounter(encounter, options, state, dice)`** where TS has `(encounter, context, options)`.
- **A setting cannot be built wrong.** A default that is no option, two options with one id and a blank label are
  refused; TS trusts the plugin. A setting's options are the kernel's `Option` (id and label): TS's `detail`, `undo`
  and `variant` are the setup screen's and the session layer's (Later).
- **Two settings of one system cannot share an id.** `RunSetup.settings` keeps one option for each id. In TS the
  later setting wins (`Object.fromEntries`).
- **A party member's name cannot be empty**, which is no difference in what plays: TS names the player's character
  "You" and each companion by a profile whose name the adventure schema holds to `z.string().min(1)`
  (`engine/story/adventure.ts:225`), and the story's `Companion` has the same rule. A name of spaces is a name, as
  in TS. The slice first refused a blank name, which TS admits; the fix round corrected it.
- **`RunSetup` keeps copies of the settings and the party** (rule 2), so a caller's later change does not reach a
  system; TS types both read-only and copies neither.
- **A blank choice cannot be written.** TS resolves `""` to the default like any unknown id; an `Option.Id` cannot
  be blank, so whoever reads a choice from outside gives null for it (slice 22).
- **`RunSetup` does not check that it holds one option for each declared setting**, as TS's does not; slice 17
  builds it from the definition, so it does.

### Tests

Kernel 54 (was 43; 57 before the fix round), story 110, d6 19.

- `GameSystemTest` (4, was 2; 8 before the fix round): `a check is decided from the state and the dice it is handed`,
  `a run starts from the settings the party and the dice it is handed`, `a check comes out as one of the systems outcomes` (its three
  keys and three strays now come from the state handed in) and `a system waits on no decision unless it says so`.
- `SystemSettingTest` (5): `plays with the chosen option when it is one of its own and its default otherwise` (the "resolve"
  rows: the default first, in the middle and last, a setting of one option, by eight choices: each option, another
  setting's option, a wrong case, a trailing space, an unknown id and none);
  `refuses a default that is not one of its options`; `refuses two options with one id` (first and second, first and last, the
  last two; one label twice is accepted); `needs a label the player can read`; `keeps its options when the callers list changes`.
- `SystemSettingIdTest` (1).
- `RunSetupTest` (2, was `PartyMemberTest` with 1): `a member needs a name of at least one character` (the empty name
  refused; a space, a tab and a newline, and one letter accepted) and
  `keeps its settings and party when the callers collections change`.
- `SystemDefinitionTest` (7, was 6): `two settings cannot share an id` (the repeat first, between and last; one label
  twice and no settings accepted); `keeps its content kinds and settings when the callers collections change` (was
  `keepsItsContentAndKindsWhenTheCallersCollectionsChange`) also holds the settings.
- `D6SystemTest` (19): the fix round compares the rolls made on the dice handed to `startEncounter`, `d6:payCost`
  (each of its three rows), `d6:gainLuck` and `decidePolicy`, which are none, and
  `starts each party member with luck from the dice` compares its four rolls and has two rows with settings chosen
  (`oracle-d6-rolls.ts`).

Rows of `oracle-coin.out` not used by a test here, kept for slice 17: "resolve two" (each declared setting is
resolved by itself and a choice for an undeclared one is dropped) and "resolve none declared".

### Mutation pass

One mutant at a time on a clone of the tree (`scratchpad/slice9/clone`), one build at a time, `gtimeout 10m` each.
List and runner `mut9.py`, output `mut9.out`; `mut9-rerun.out` for the two run again after their tests were fixed.

72 mutants. The first run killed 69; with the two tests fixed, 71 are killed and 1 is equivalent.

- **Main code, 36**: `SystemSetting` (21: each rule dropped, loosened and pointed at another field; `resolve` as
  the choice unchecked, the default always, the first option, any other option, the first or the last option for
  the default; the list not copied; the id's rule and its `toString`; a message), `PartyMember` (2),
  `SystemDefinition` (8: the copy, the rule dropped, loosened and inverted, grouped by label, the first or the last
  setting left out, the message), `GameSystem.resolveCheck` (1), `D6System.createRun` (4: the party reversed, cut,
  a constant for the roll, keyed by name).
- **The kernel's fake, 36** (as first built; the fix round deleted the handlers and the four tests these mutants
  were killed by): every handler of `CoinSystem` made to stop reading one thing it is handed (the state's
  coin, the dice, a roll too many; the setting ignored, always on, read from any setting; a roll for every member,
  for players, for all but the first, by id and not by role, a constant; the holder by position, by id, by a
  constant name, everyone; each of the three plans dropped or swapped for another; the purse or the roll dropped
  from the effect and from the policy). All killed by the test the exception table names for that parameter. These
  are mutants of a test fake: they show the tests tell one handed value from another, not that main code is right.
- **Two survivors were real gaps, closed**: `require(sameId.size != 2)` in `SystemDefinition` lived because no row
  took a setting's id three times (`two settings cannot share an id` has that row now); luck keyed by
  `ActorId(it.name)` in `D6System.createRun` lived because the test named each member by its id
  (`starts each party member with luck from the dice` names them "You", "Ana", "Bo", "Cy" now, and so does `oracle-d6.ts`,
  whose output did not change). Both are killed in `mut9-rerun.out`.
- **Equivalent, 1**: `options.findLast { it.id == chosen }` for `find` in `SystemSetting.resolve`. No two options
  share an id, so the first and the last match are the same one.

Not mutated in this pass: `RunSetup` (then three fields and no logic; its copies are mutated in the fix round) and the
signatures of `GameSystem`, where a dropped or swapped parameter does not compile. The lists carried from earlier
slices were not run again: no line they mutate changed except `D6System`'s signatures.

### Fix round

The validator failed the slice; one commit answers it. Rule 6: the four tests of the fake deleted and `CoinSystem`
cut down (above). Rule 7: an empty name refused, not a blank one. Rule 10: `PartyMember` is `RunSetup.Member`.
Rule 2: `RunSetup` copies its settings and party. Rule 5: `SystemSetting.label` private. d6: the rolls compared.

Mutants, one at a time in the worktree, `gtimeout 10m` each (`mut9fix.py`, output `mut9fix.out`). All eight killed:

| Mutant | Killed by |
|---|---|
| `RunSetup.settings` not copied | `RunSetupTest.keeps its settings and party when the callers collections change` |
| `RunSetup.party` not copied | the same |
| `RunSetup.Member` refuses a blank name | `RunSetupTest.a member needs a name of at least one character` |
| `D6System.decidePolicy` rolls | `D6SystemTest.an actor without a player takes the first option` |
| the `PayCost` frame rolls | `D6SystemTest.paying with luck defeats the foe`, `taking time fights the same round again` |
| `D6System.createRun` rolls once more when a setting is chosen | `D6SystemTest.starts each party member with luck from the dice` |
| `D6System.applyEffect` rolls | `D6SystemTest.gaining luck is an event for the player`; three of the story's `RunFrameTest` too |
| `D6System.startEncounter` rolls | `D6SystemTest.starts an encounter with a round against every foe`; four of the story's `StartEncounterTest` and one of `AdventureTest` too |

The story's tests see the last two because `D6Rules` hands those handlers dice that refuse a roll.

The 36 mutants of the kernel's fake in the pass above went with the code they mutated.

### Owed to later slices

| Slice | What |
|---|---|
| 11 | `decidePolicy` keeps the dice when its decision becomes typed. |
| 17 (built, 24) | The opening fills `RunSetup`: `definition.settings.associate { it.id to it.resolve(chosen[it.id]) }` ("resolve two" and "resolve none declared" of `oracle-coin.out`), and the party as `startRun` builds it: the player's character first, `ActorId.PLAYER`, named "You", `Role.Player`; then each companion drawn, by its profile's name, `Role.Companion`. `createRun` is handed the world dice, after the companions are drawn and before the variants are rolled. |
| 18 | `Rules` over a `GameSystem` closes over the state and the step's dice and hands both to `applyEffect`, `resolveCheck` and `startEncounter`, so a roll in any of them is logged with the step's (`handle` in `settle`). Its test is the first behaviour pin of `startEncounter`'s `options`, `state` and `dice` and of `applyEffect`'s `state` and `dice`: it uses a system that reads its state and the options, so the adapter handing over a wrong state or wrong options fails it. d6 cannot show either. |
| 20 | `decidePolicy` is handed the state and the step's dice; a roll it makes is logged (`handle(false, …)`), and an answer that is no option is refused ("Policy chose unknown option"). The loop's test system reads the state and the dice in a frame and in its policy, and the test compares the rolls: the first behaviour pin of `runFrame`'s `state` and of `decidePolicy`'s `state` and `dice`. |
| D13 | D&D's variant settings are read by D&D's own option ids. TS `chosenVariants` (`core/variant-rules.ts`) takes a setting's second option by position (`setting.options[1]?.id`); `SystemSetting.options` is private, so the Kotlin system names the "on" option id itself. |
| D&D, with the first feat that has a `campaign` prerequisite (D44 today) | The adventure's `setting` joins `RunSetup` (above, "Deliberate differences"). |
| 22 (29) | A blank choice for a setting from outside is no choice (null): `StartRun` takes the typed map, so this goes to the first code that reads settings as text (the black-box adapter's `start`, the UI's setup screen). |
| Later (UI, session) | A setting option's `detail`, `undo` and `variant`; `SystemSetting.options`, `default` and `label` become readable when the setup screen reads them. |

### For the D&D track, when it merges this

- `plugins/dnd` names nothing of the seam yet (checked on `origin/claude/kotlin-dnd` at `9f51e14`), so the merge
  changes nothing under it.
- D13 implements the signatures above. S1 of `dnd-slices.md` is built as written except that `decidePolicy` is
  `(decision, state, dice)`: the build policy rolls, so D20's "assert the dice state is unchanged" holds for the
  tactical and gear policies only.
- S2: `Encounter.Options` arrives as the second argument of `startEncounter`.
- S9: `createRun(setup)` reads `setup.settings[SystemSetting.Id]` (an `Option.Id`, always one of that setting's
  once slice 17 fills it), `setup.party` (`RunSetup.Member.id`, `name`, `role`) and `setup.dice`. The system declares
  its settings in `SystemDefinition(settings = …)`; an option is `Option(id, label)` with no detail text yet.
- S9's `PartyMember` is `RunSetup.Member`, and its role `RunSetup.Member.Role` (`Player`, `Companion`).
- A setting's options cannot be read back, so D&D keeps the option ids of its variant settings itself (TS
  `chosenVariants` reads the second option by position).
- The adventure's `setting` is not in `RunSetup` yet; it joins with the first feat that has a `campaign`
  prerequisite.
- Still to come before D13: S5 (slice 10). Before D14 defines `DndResume`: S6 (slice 11).

## 16. Slice 10 in detail

A system's own events: seam changes S5 and the kernel half of S3. `domain/kernel` only, with `testing/system-d6`,
the story's port `Rules` and the story's test fixtures edited so they still compile. No behaviour of the story
changes and every oracle row of sections 6 to 15 stays; what a result lists is the same events in the same order,
each now said to be one every system shares or one of the system's own. Oracles, in
`/private/tmp/claude-501/s/881077021664/scratchpad/slice10/`:

- `oracle-events.ts` (output `oracle-events.out`, 30 lines). The TS d6 fixture's `applyEvent` over its own event
  from five states ("own" rows: `D6SystemTest.a luck change changes that actors luck and no other actors`), and over every
  narrative event kind of `engine/kernel/events.ts`, `partyDefeated` included, from two states ("narrative" rows):
  each gives back the very object it was handed, and `isNarrativeEvent`/`isNamespacedEvent` put each event in one
  family and not the other. That is the evidence for the deliberate difference below.
- `oracle-coin-events.ts` (`oracle-coin-events.out`, 16 lines): the kernel tests' `CoinSystem` over the TS seam's
  shapes (`SystemContext`, `CheckResult`) and the TS dice, its check listing an event of its own and then a
  narrative one. Four coins by four seeds, the rows of `GameSystemTest.a check hands on what happened in the order it happened`.
- `oracle-d6.ts`, `oracle-d6-more.ts`, `oracle-d6-rolls.ts` (25, 24 and 10 lines), slice 9's scripts run again:
  their output is byte for byte what slice 9 kept (`diff` against `slice9/*.out`), so every expected value of
  `D6SystemTest` stands, wrapped.
- `oracle-toll.ts` (`oracle-toll.out`, 276 lines, of which the four "toll 3" rows are read): slice 7's
  `oracle-story7.ts` with its toll effect listing two events, its own and then `gmOpportunity`. Every other row is
  what `oracle-story7.out` has (`diff`).
- The story's other oracles (`oracle-story7.out`, `oracle-story8.out`, `oracle-story8b.out`) were not run again: no line
  of the story's main code changed but the three return types of `Rules`, and the story's tests expect the events
  they expected, wrapped.

### The seam as it is

```kotlin
// kernel.event
interface GameEvent                                        // unchanged; StoryEvent and Occurrence are its two kinds
interface SystemEvent                                      // was `: GameEvent`; an event of one system's own
sealed interface NarrativeEvent {                          // was `: SystemEvent`
    ActorDefeated, EncounterStarted, EncounterEnded, GmOpportunity   // unchanged
    // PartyDefeated: built here and removed in the fix round (below); it arrives with D14 or slice 20
}
sealed interface Occurrence<out V : SystemEvent> : GameEvent {       // new
    data class Told(val event: NarrativeEvent) : Occurrence<Nothing>
    data class Own<out V : SystemEvent>(val event: V) : Occurrence<V>
}

// kernel.check
class CheckResult<out V : SystemEvent>(val outcome: Outcomes.Key, val events: List<Occurrence<V>> = emptyList(), val frames: List<Frame> = emptyList())

// kernel.system
class SystemResult<out V : SystemEvent>(val events: List<Occurrence<V>> = emptyList(), val frames: List<Frame> = emptyList())

abstract class GameSystem<State, AnyCheck, AnyEncounter, OwnFrame, Effect, Predicate, OwnEvent : SystemEvent>(val definition: SystemDefinition) {
    fun resolveCheck(asked, state, dice): CheckResult<OwnEvent>
    protected abstract fun decideCheck(asked, state, dice): CheckResult<OwnEvent>
    abstract fun startEncounter(encounter, options, state, dice): SystemResult<OwnEvent>
    abstract fun runFrame(frame, state, dice): SystemResult<OwnEvent>
    abstract fun applyEffect(effect, state, dice): SystemResult<OwnEvent>
    abstract fun applyEvent(state: State, event: OwnEvent): State     // was `event: SystemEvent`
    // createRun, holds, decidePolicy, nextDecision: unchanged
}

// story.scene
interface Rules<in E, in P, in C, in N> {
    fun apply(effect: E): SystemResult<SystemEvent>
    fun resolve(check: C, dice: Dice): CheckResult<SystemEvent>
    fun start(encounter: N, options: Encounter.Options): SystemResult<SystemEvent>
}
```

Files: `kernel.event.Occurrence` is new; `SystemEvent`, `NarrativeEvent`, `kernel.check.CheckResult`,
`kernel.system.SystemResult` and `GameSystem` changed. `Told` and `Own` belong to `Occurrence` alone and are nested
in it (rule 10). A system with no event of its own passes `Nothing` for `OwnEvent`, as for a frame or an effect, and
the compiler lets nobody hand its `applyEvent` anything.

The kernel's packages, derived from the imports after the change, are what section 15 drew: `Occurrence` sits in
`event` beside the two families it tells apart, `check` already read `event`, and `system` already read both.

```
actor, encounter, frame, dice, version -> (nothing)
event    -> actor, encounter
decision -> actor, frame
check    -> event, frame
plugin   -> version
content  -> plugin
system   -> actor, check, content, decision, dice, encounter, event, frame, plugin, version
```

The story's, unchanged too (`scene` reads only the kernel, `SystemEvent` now among what it reads):

```
scene, party -> (nothing)
state     -> scene
finding   -> scene
adventure -> finding, scene, state
frame     -> adventure, scene, state
```

### Callers changed

| Caller | Change |
|---|---|
| `testing.d6.D6System` | `GameSystem<…, LuckChanged>`; every narrative event it tells is `Occurrence.Told(…)` and every `LuckChanged` is `Occurrence.Own(…)`, in the order the TS fixture lists them; `applyEvent(state, event: LuckChanged)` has no "anything else" branch |
| `D6SystemTest` | expected events wrapped, 19 tests. `onlyLuckChangesChangeState` is `a luck change changes that actors luck and no other actors`: a table of the five "own" rows; its row "a narrative event leaves the state alone" cannot be written any more |
| `story.scene.Rules` | the three results are `SystemResult<SystemEvent>` and `CheckResult<SystemEvent>`: any system's, by covariance. No type parameter is added before slice 14 |
| the story's frames (`ResolveChoice`, `StartEncounter`, `ApplyEffects`), `StoryResult` | no line changed: `StoryResult.events` is a `List<GameEvent>`, and an `Occurrence` is a `GameEvent` |
| `D6Rules`, `WatchedRules`, `ScriptedRules` (test fixtures) | return `…<LuckChanged>`; `ScriptedRules` wraps what it scripts |
| `TollRules` (test fixture) | returns `…<TollPaid>`; paying the toll lists `Own(TollPaid)` and then a GM opportunity (it listed the one event), so the order of an effect's events is seen |
| the story's `Fixtures` | `GM_OPPORTUNITY`, `encounterStarted(…)` and the new `toldEnded(…)` are occurrences, for expected lists; `encounterEnded(…)` stays the bare narrative event that `StoryState.apply` takes. `afterAll` opens a `Told` and matches the narrative event inside with an exhaustive `when` |
| `ResolveCheckTest`, `PlaythroughTest`, `RunFrameTest`, `StartEncounterTest`, `StoryStateTest` | expected events wrapped, 110 tests. One expected value changed: `RunFrameTest.what the rule system makes of its own effect is handed on whole beside what was still to happen` expects the toll's two events (`oracle-toll.out`) |
| kernel `CoinSystem`, `GameSystemTest` | `CoinSystem` has an event of its own (`Landed`); one test added (below) |

### Where the plan and the TS disagreed or the plan was open, and what was decided

1. **`NarrativeEvent` is no longer a `SystemEvent`, and `SystemEvent` no longer a `GameEvent`.** The plan says only
   "`OwnEvent : SystemEvent`". Left as they were, a system could declare `OwnEvent = SystemEvent` and be handed a
   narrative event after all, and a bare narrative event could be put in the story's list beside a wrapped one.
   Cut apart, the two families share no supertype and meet only inside an `Occurrence`. `SystemEvent` is the bound
   of `OwnEvent`: an event of one system's own. This is the kernel half of the 7a validator's "two families behind
   one marker".
2. **`Occurrence` is a `GameEvent`.** The plan does not say how the story holds what the system said before slice
   14 gives it a type parameter for it. `StoryResult.events` is a `List<GameEvent>`; with `Occurrence : GameEvent`
   the story passes each occurrence on as it came, in order, and no line of the frames changes. The alternative, a
   story that unwraps each occurrence to keep its old list, would throw the typing away one slice before slice 14
   wants it. Slice 14 takes the system's answer out of that list and deletes `GameEvent`, and with it this
   supertype.
3. **`Occurrence`'s parameter is bounded** (`out V : SystemEvent`), as are `SystemResult`'s and `CheckResult`'s; the
   plan writes them unbounded. The bound costs nothing (`OwnEvent` has it) and keeps a `Told` out of an `Own`.
4. **The story's `Rules` returns `SystemResult<SystemEvent>`**, not a result typed by a new parameter: slice 14
   replaces the three return types with its `X`, so a parameter added now would be removed there.
5. **`CoinSystem` gained an event, against the plan's "keeps its rows".** After slice 9's fix round it had none.
   The first mutation run showed nothing pinned the order of a check's events through the kernel's `resolveCheck`
   (d6's check lists one at most), so its check now lists `Own(Landed(face))` and then `Told(GmOpportunity)`.
6. **The story's `TollRules` lists two events for the same reason**: nothing pinned the order of a system effect's
   events through `ApplyEffects` (every effect of the fixtures listed one).

### Deliberate differences from the TS

- **A narrative event is not folded into the system** (the plan's, from S5). TS hands `system.applyEvent` both
  families (`applyEvent`, `engine/run/turn.ts` 68-76). The d6 fixture returns the state it was handed for every
  narrative kind ("narrative" rows of `oracle-events.out`), and the D&D reducer has no case for one: no narrative
  kind is matched anywhere under `plugins/systems/dnd5.5e/core` (grep for each `case "<kind>"` and
  `kind === "<kind>"`). So no reducer case reads one there, and a system that wants to react to its own defeat or
  to the end of its encounter says so with an event of its own beside the narrative one. **Corrected in the fix
  round (below): D&D's settle passes do run on a narrative event in TS, and D13 owes a decision about them.**
- **An event says which family it is of where it is made**, in the wrapper, not by its kind's spelling
  (`isNamespacedEvent` tests for a colon).
- `PartyDefeated` is not built (fix round, below).
- Not in this slice and not differences yet: `checkResolved` and `clueRevealed` are story events here (sections 7
  and 13); `actorDowned` and `levelGained` come with D17 and D25; `itemGained` and `itemLost` never (S3).

### Rule 5: what is pinned by the compiler only

Under the exception recorded in section 15 (a seam member whose only main-code reader is the D&D plugin).

| Member | Reader to come | Pinned in slice 10 by | First behaviour pin |
|---|---|---|---|
| `GameSystem.applyEvent(state, event: OwnEvent)` | slice 16 (the fold), D13 | `D6SystemTest.a luck change changes that actors luck and no other actors` pins d6's reducer; that the kernel hands a system only its own events is the compiler's, there being no kernel code that hands it any | slice 16: `Own` goes to `system.applyEvent`, `Told` does not |
| `Occurrence.Told`, `Occurrence.Own` | slice 16 | every d6 and story test that compares events: the d6 system makes them and the story passes them on in order | slice 10 |
| `CheckResult.events` through `resolveCheck` | slice 18 | `GameSystemTest.a check hands on what happened in the order it happened` | slice 10 |
| `CheckResult.frames` through `resolveCheck` | slice 18 | `GameSystemTest.aCheckHandsOnTheFramesItAsksForInTheOrderItAskedForThem` (fix round) | slice 10 |

No test could be written for `PartyDefeated` (one would build the object and compare it with itself), which is
why the fix round removed it: rule 5 allows a member no reader and no test only under the exception of section 15,
and the engine, not the D&D plugin, is its reader.

### Tests

Kernel 55 (was 54), story 110, d6 19.

- `GameSystemTest` (5, was 4): `a check hands on what happened in the order it happened`, the sixteen rows of
  `oracle-coin-events.out`: four coins by four seeds, each check's events as the kernel's `resolveCheck` gives them,
  the system's own `Landed(face)` first and the GM opportunity after it.
- `D6SystemTest` (19): `a luck change changes that actors luck and no other actors` replaces `onlyLuckChangesChangeState`
  (the "own" rows: the player's luck spent, a newcomer, a second actor beside the player, one of two changed to
  nothing, luck from nothing). Every other test expects what it expected, wrapped.
- Story (110): no test added or removed. `RunFrameTest.what the rule system makes of its own effect is handed on whole beside what was still to happen` expects
  the toll's own event and then the GM opportunity ("toll 3" rows of `oracle-toll.out`). The owed note stays: `afterAll` still tells a `StoryEvent` from an
  `Occurrence` by a type test, because `StoryResult.events` is still one list of `GameEvent`; inside a `Told` the
  match is now exhaustive. Slices 14 and 16 remove the type test.

### Mutation pass

One mutant at a time in the worktree, each file restored after its build, one build at a time, `gtimeout 10m` each.
List and runner `mut10.py`, output `mut10.out`; `mut10-rerun.out` for the one run again after its test was added.

32 mutants. The first run killed 30; with one test added and one fixture widened, all 32 are killed.

- **Kernel, 4**: `resolveCheck` dropping the events and reversing them; `Occurrence.Told` and `Occurrence.Own` as
  plain classes, so two occurrences of one event are no longer equal.
- **d6, 20**: the GM opportunity of a missed check dropped, swapped for `PartyDefeated`, and told on a mixed check
  too; the encounter's start not told; the end of a round with no foe not told and told as `PartyDefeated`; the
  stalled round's opportunity dropped; paying with luck with its two events swapped, and with each one dropped; a
  defeated foe told as an opportunity; the luck gained off by one and not listed; `applyEvent` subtracting, reading
  the player's luck for any actor, forgetting the luck there was, starting a newcomer from one, keyed to the player,
  dropping every other actor, and changing nothing.
- **Story, 8** (the three lines that pass a system's events on, unchanged in text): a check's events after the
  story's own, dropped and reversed; an encounter's dropped, reversed and without its first; an effect's dropped
  and reversed.
- **Two survivors were real gaps, closed**: `result.events.reversed()` in `GameSystem.resolveCheck` lived because
  no check under test listed two events (`a check hands on what happened in the order it happened` over `CoinSystem`'s
  `Landed` now); `it.events.reversed()` for a system effect in `ApplyEffects` lived because the toll listed one
  event (it lists two now). Both are killed in `mut10-rerun.out`.
- No equivalent mutant.

Not mutated: the signatures of `GameSystem`, `SystemResult` and `CheckResult` and the supertypes of `SystemEvent`
and `NarrativeEvent`, where a change does not compile; `PartyDefeated`, which has no line to change. The lists
carried from earlier slices were not run again beyond the story's three pass-through lines, which are in this list.

### Owed to later slices

| Slice | What |
|---|---|
| 11 | `SystemResult` and `CheckResult` gain `Next<F, R>` beside `V`: `SystemResult<out V, out F, out R>`. |
| 14 | The story's `Rules` stops returning `…<SystemEvent>`: its `X` is the system's whole answer, occurrences typed by the system's own event. The system's answer leaves `StoryResult.events`, `GameEvent` is deleted and `Occurrence` loses that supertype. `Playthrough` and `afterAll` lose their type tests. |
| 16 | The fold: `Own(event)` goes to `system.applyEvent`, `Told(event)` does not; `Told(EncounterEnded)` also goes to `StoryState.apply`. The plan's `Happened.Told` and `Happened.Own` are `Occurrence.Told` and `Occurrence.Own`: `Happened` holds an `Occurrence<V>` where it listed the two, so the run does not copy the kernel's pair. First behaviour pin of what `applyEvent` is handed. |
| 18 | `Rules` over a `GameSystem` hands on `resolveCheck`'s events in order (pinned in the kernel by `a check hands on what happened in the order it happened`). |
| 11 | Remove the cast `(result.frames.single() as AwaitDecision)` at `testing/system-d6/…/D6SystemTest.kt` 222 (rule 3): `Next.Ask` lets the test open the decision by an exhaustive `when`. |
| 16, also | The fold's first test includes a result interleaving `Own` and `Told`, and a system whose `OwnEvent` is `Nothing`. |
| 20 or D14 | `NarrativeEvent.PartyDefeated` is added by whichever lands first, with its first emitter (D14) or reader (20: `Told(PartyDefeated)` is followed by `AdventureEnded(Defeat)`, `settle`, `engine/run/turn.ts` 293). |
| D13 | How D&D's settle passes run without narrative events, recorded as a deliberate difference (fix round, below). |
| 28, 29 | A saved occurrence says which family it is of; a system's own event is written by that system's seam. |

### For the D&D track, when it merges this

- `plugins/dnd` names nothing of the seam yet (checked on `origin/claude/kotlin-dnd`: no `SystemEvent`,
  `NarrativeEvent`, `GameEvent`, `SystemResult` or `CheckResult` under `kotlin/plugins`), so the merge changes
  nothing under it.
- S5 is built as proposed: `sealed interface DndEvent : SystemEvent`, `GameSystem<…, DndEvent>`, and
  `applyEvent(state, event: DndEvent)` is a `when` with no `else`. A handler returns `SystemResult<DndEvent>`
  whose events are `Occurrence.Told(narrative)` or `Occurrence.Own(dndEvent)`, in the order they happened.
- `NarrativeEvent` is not a `SystemEvent`: a narrative event cannot be an `OwnEvent`, and the reducer is never
  handed one. Where the TS system both tells of something and changes its own state for it, the Kotlin system lists
  an event of its own beside the narrative one.
- S3: `NarrativeEvent.PartyDefeated` does not exist yet. It arrives with its first emitter or reader, D14 on the
  D&D track or engine slice 20, whichever lands first: if D14 lands first, D14 adds it to the kernel with the test
  of the defeat that tells of it. `EncounterEnded(encounter, outcome)` has been there since slice 8. `ActorDowned`
  and `LevelGained` are added by D17 and D25.
- D13 decides how the settle passes run. TS `applyDndEvent` (`core/state.ts` 1960-1961) is
  `settleSides(settleSummons(settleForms(state, applyOne(state, event))))`, so the three passes run after every
  event, a narrative one included, though `applyOne` has no case for a narrative kind. `settleSides` (1713-1733) is
  one pass over the actors reading the sides of the state it was handed, so it is not idempotent: where control is
  chained (A controls B, B controls C) a second pass can change a side again, and in TS a later narrative event is
  such a second pass. The Kotlin reducer is never handed a narrative event, so D13 picks one and records it as a
  deliberate difference: settle to a fixed point on each own event (Kotlin is then ahead of TS by up to one event
  in a chained-control state), or settle once per own event and lag until the next own event. "An own event beside
  the narrative one" is for a real reaction to the thing told; it is not the answer to this lagging pass. It never
  happens in shipped play (the validator probed 5,772 states from the golden saves and bot runs).
- Still to come before D14 defines `DndResume`: S6 (slice 11), which adds the frames' typing to `SystemResult` and
  `CheckResult`.

### Fix round

The validator failed the slice; one commit answers it. Oracles and the mutant run are in the same scratchpad
folder: `oracle-start-own.ts` (`.out`, 24 rows), `oracle-coin-frames.ts` (`.out`, 8 rows), `mutfix.py`,
`mutfix.out`.

1. **A system's own event through an encounter's start was unpinned.** Every fixture that starts an encounter
   listed only `Told`, so `StartEncounter` could drop every `Own` or sort them first and no test failed. The
   story's `ScriptedRules` takes a `blow`: the player's luck changed between the encounter's start and its end,
   an `Own(LuckChanged)` between the two `Told`. `StartEncounterTest.what the rule system makes of the start of an encounter is handed on whole beside the storys wait`
   runs the rats and the mob, won and fled, with no blow, a blow of -1 and one of 2, each with no frames and with
   two: the 24 rows of `oracle-start-own.out`, which is `runStoryFrame` over slice 8's ford with a rule system
   whose `startEncounter` lists the same three events. `PlaythroughTest` keeps its rows: its scripted rules have
   no blow.
2. **Rule 2: `SystemResult` and `CheckResult` store copies** of their events and frames; a caller that adds to
   its list afterwards no longer changes the result. `SystemResultTest` and `CheckResultTest`, one test each
   (`keepsItsEventsAndFramesWhenTheCallersCollectionsChange`), after `RunSetupTest`'s.
3. **Frames through `GameSystem.resolveCheck` were unpinned**: no kernel check listed a frame. `CoinSystem` has a
   frame of its own, `Spin(turns)`, and its check asks for `Spin(1)` and then `Spin(2)`;
   `GameSystemTest.aCheckHandsOnTheFramesItAsksForInTheOrderItAskedForThem` reads them through the kernel's
   `resolveCheck` for four coins by two seeds (`oracle-coin-frames.out`). `CoinSystem.runFrame` answers a `Spin`
   with nothing and no test calls it: the kernel has no code that runs a frame (slice 20's test system pins that).
4. **Rule 5: `NarrativeEvent.PartyDefeated` is removed**, with its branch in the story's test fold. It had no
   emitter, no main-code reader and no test, and its reader is the engine's loop, not the D&D plugin, so section
   15's exception does not cover it. Like `ActorDowned` and `LevelGained` it arrives with its first emitter or
   reader: D14 on the D&D track or engine slice 20, whichever lands first. `rename-map.md` keeps its row for that
   day. The two mutants of the pass above that swapped an event for `PartyDefeated` cannot be written any more;
   the tests that killed them stand.
5. **The record of "a narrative event is not folded into the system" was incomplete.** True as written: the D&D
   reducer `applyOne` (`plugins/systems/dnd5.5e/core/state.ts`) has no case for a narrative kind. Missed:
   `applyDndEvent` (1960-1961) wraps it as `settleSides(settleSummons(settleForms(state, applyOne(state, event))))`,
   so the settle pass runs on every event, narrative ones included, and `settleSides` (1713-1733) is a single pass
   that is not idempotent: in a chained-control state a later narrative event can change a side. It never happens
   in shipped play (the validator probed 5,772 states from the golden saves and bot runs). The design still
   carries D&D, and no kernel code changes for it; D13 decides how the settle passes run without narrative events
   (to a fixed point on each own event, Kotlin then ahead of TS by up to one event, or once per own event, lagging
   until the next) and records the choice as a deliberate difference. Listing an own event beside the narrative
   one covers a real reaction, not this lagging pass. The D&D-track notes above and the owed table at 14.4 carry
   it against D13.

Also recorded for later slices (the owed table above and 14.4): slice 16's first test of the fold includes a
result interleaving `Own` and `Told` and a system whose `OwnEvent` is `Nothing`; slice 11 removes the cast at
`D6SystemTest.kt` 222.

Mutants, one at a time in the worktree, `gtimeout 10m` each. All eight killed:

| Mutant | Killed by |
|---|---|
| `StartEncounter`: `result.events.filterNot { it is Occurrence.Own }` | `StartEncounterTest.what the rule system makes of the start of an encounter is handed on whole beside the storys wait` |
| `StartEncounter`: `result.events.sortedBy { it is Occurrence.Told }` | the same |
| `SystemResult.events` not copied | `SystemResultTest.keepsItsEventsAndFramesWhenTheCallersCollectionsChange` |
| `SystemResult.frames` not copied | the same |
| `CheckResult.events` not copied | `CheckResultTest.keepsItsEventsAndFramesWhenTheCallersCollectionsChange` |
| `CheckResult.frames` not copied | the same |
| `resolveCheck` drops the frames | `GameSystemTest.aCheckHandsOnTheFramesItAsksForInTheOrderItAskedForThem` |
| `resolveCheck` reverses the frames | the same |

Tests after the round: kernel 58 (was 55), story 110, d6 19.

## 17. Slice 11 in detail

Typed decisions and typed next steps: seam change S6. `domain/kernel` only, with `testing/system-d6`, the story's
port `Rules`, its `StoryResult`, `StoryDecision` and `offer`, and the story's test fixtures edited so they still
compile. One behaviour of the story is new (the resume of a scene's decision refuses what was not on offer, below);
every oracle row of sections 6 to 16 stays. Oracles, in
`/private/tmp/claude-501/s/881077021664/scratchpad/slice11/`:

- `oracle-coin-next.ts` (output `oracle-coin-next.out`, 8 lines). The kernel tests' `CoinSystem` over the TS seam's
  shapes and the TS dice: its check asks for a spin, then a wait on a decision of its own (`awaitDecision`,
  `engine/kernel/system.ts`), then another spin. The decision is parsed by `DecisionSchema`
  (`engine/kernel/events.ts`), and each row prints the frame TS pushes for each option: the resume frame with the
  answer added (`answerEvents`, `engine/run/turn.ts`). Four coins by two seeds, the rows of
  `GameSystemTest.a check hands on what it wants next in the order it asked for it`.
- `oracle-ford-next.ts` (`oracle-ford-next.out`, 38 lines: 12 "a check as scripted" rows and 24 "starting an
  encounter as scripted, with a blow" rows). The preamble of slice 8's `oracle-story8.ts`, then `runStoryFrame` over
  the ford with a rule system whose check and whose encounter ask for a round, a wait on the d6 fixture's own cost
  decision and another round. Its "0 next" rows are slice 8's and slice 10's "0 frames" rows, word for word.
- `oracle-toll.ts` (`oracle-toll.out`, 276 lines, of which the four "toll 3" rows are read): slice 10's script with
  the toll effect asking for a frame, a wait on a decision and another frame. Every other row is what slice 10's
  output has (`diff`: only those four lines differ).
- `oracle-d6.ts`, `oracle-d6-more.ts`, `oracle-d6-rolls.ts` (25, 24 and 10 lines), slice 10's scripts run again:
  byte for byte what slice 10 kept, so every expected value of `D6SystemTest` stands. The `round 0` and `round 9`
  rows are the cost decision with its resume (`d6:payCost` holding the encounter and the foes still standing),
  which `a round of three or four asks the player for a cost` now compares as `ChooseCost(encounter, remaining)`.
- The story's other oracles were not run again: the three lines of the story's frames that pass a system's answer
  on changed by one word (`frames` to `next`), and the tests over them expect what they expected.

### The seam as it is

```kotlin
// kernel.decision
fun interface Resume<out F : Frame> { fun answered(answer: Option.Id): F }
class Decision<out F : Frame, out R : Resume<F>>(val id: String, val actor: ActorId, val prompt: String, options: List<Option>, val resume: R) {
    val options: List<Option>                      // a copy
    fun accepts(answer: Option.Id): Boolean
    fun answered(answer: Option.Id): F             // refuses an answer that is no option, then asks the resume
}
sealed interface Next<out F : Frame, out R : Resume<F>> {               // new
    data class Run<out F : Frame>(val frame: F) : Next<F, Nothing>
    class Ask<out F : Frame, out R : Resume<F>>(val decision: Decision<F, R>) : Next<F, R>
}
// AwaitDecision: deleted

// kernel.check
class CheckResult<out V : SystemEvent, out F : SystemFrame, out R : Resume<F>>(val outcome: Outcomes.Key, events: List<Occurrence<V>> = emptyList(), next: List<Next<F, R>> = emptyList())

// kernel.system
class SystemResult<out V : SystemEvent, out F : SystemFrame, out R : Resume<F>>(events: List<Occurrence<V>> = emptyList(), next: List<Next<F, R>> = emptyList())

abstract class GameSystem<State, AnyCheck, AnyEncounter, OwnFrame : SystemFrame, Effect, Predicate, OwnEvent : SystemEvent, OwnResume : Resume<OwnFrame>>(val definition: SystemDefinition) {
    fun resolveCheck(asked, state, dice): CheckResult<OwnEvent, OwnFrame, OwnResume>
    protected abstract fun decideCheck(asked, state, dice): CheckResult<OwnEvent, OwnFrame, OwnResume>
    abstract fun startEncounter(encounter, options, state, dice): SystemResult<OwnEvent, OwnFrame, OwnResume>
    abstract fun runFrame(frame, state, dice): SystemResult<OwnEvent, OwnFrame, OwnResume>
    abstract fun applyEffect(effect, state, dice): SystemResult<OwnEvent, OwnFrame, OwnResume>
    abstract fun decidePolicy(decision: Decision<OwnFrame, OwnResume>, state: State, dice: Dice): Option.Id
    open fun nextDecision(state: State): Decision<OwnFrame, OwnResume>? = null
    // createRun, holds, applyEvent: unchanged
}
class SystemDefinition(id, sdk, outcomes, contentKinds, settings = emptyList())   // `kinds` and `Kind`: deleted

// story.scene
interface Rules<in E, in P, in C, in N> {
    fun apply(effect: E): SystemResult<SystemEvent, SystemFrame, Resume<SystemFrame>>
    fun resolve(check: C, dice: Dice): CheckResult<SystemEvent, SystemFrame, Resume<SystemFrame>>
    fun start(encounter: N, options: Encounter.Options): SystemResult<SystemEvent, SystemFrame, Resume<SystemFrame>>
}

// story.frame
class StoryResult<out E>(events: List<GameEvent>, systemFrames: List<Next<SystemFrame, Resume<SystemFrame>>>, storyFrames: List<StoryFrame<E>>)
sealed interface StoryDecision { class Asked(val decision: Decision<StoryFrame.ResolveChoice, Resume<StoryFrame.ResolveChoice>>); Ending; DeadEnd }
```

Files: `kernel.decision.Next` is new; `Decision`, `Resume`, `kernel.check.CheckResult`, `kernel.system.SystemResult`,
`GameSystem`, `SystemDefinition` and the comment of `kernel.frame.SystemFrame` changed;
`kernel.decision.AwaitDecision` and `kernel.system.Kind` are deleted. `Run` and `Ask` belong to `Next` alone and are
nested in it (rule 10). A system that asks nothing passes `Nothing` for `OwnResume`, as for a frame or an effect,
and can then build no `Next.Ask` and is handed no decision.

What the typing buys, each by the compiler and with no cast: a system can ask only with a decision whose resume is
its own class and gives its own frame; the scene's decision (`Decision<StoryFrame.ResolveChoice, …>`) cannot be put
in a system's result or handed to a system's policy; `Decision.answered` gives the asker's frame, so the story's
test driver and d6's tests need no type test to carry on; a policy reads what was asked from `decision.resume` with
an exhaustive `when` over the system's sealed resume (S6).

The kernel's packages, derived from the imports after the change. `Next` sits in `decision`, beside the `Decision`
it holds; `check` now reads `decision` (for `Next` and `Resume`), which reads neither `check` nor `system`, so there
is no cycle:

```
actor, encounter, frame, dice, version -> (nothing)
event    -> actor, encounter
decision -> actor, frame
check    -> decision, event, frame
plugin   -> version
content  -> plugin
system   -> actor, check, content, decision, dice, encounter, event, frame, plugin, version
```

The story's, unchanged (`scene` and `frame` read `kernel.decision` and `kernel.frame` of the kernel, no new edge
inside the module):

```
scene, party -> (nothing)
state     -> scene
finding   -> scene
adventure -> finding, scene, state
frame     -> adventure, scene, state
```

### Callers changed

| Caller | Change |
|---|---|
| `testing.d6.D6System` | `GameSystem<…, LuckChanged, ChooseCost>`; every frame it asks for is `Next.Run(frame)` and the cost decision is `Next.Ask(Decision(…, resume = ChooseCost(encounter, remaining)))`; `decidePolicy` takes a `Decision<D6Frame, ChooseCost>`; its definition lists no `kinds` |
| `testing.d6.ChooseCost` | `Resume<D6Frame>`; `answered` gives a `D6Frame` |
| `D6SystemTest` | 19 tests. The cast at line 222 is gone: `stoppedOn` opens the one thing a round asks for by an exhaustive `when` and fails the test when the round ran on. `a round of three or four asks the player for a cost` also compares the decision's resume. Expected frames are wrapped in `Next.Run`. `says its id version outcomes and content kinds` loses its `kinds` |
| `story.scene.Rules` | the three results are `…<SystemEvent, SystemFrame, Resume<SystemFrame>>`: any system's, by covariance |
| `story.frame.StoryResult` | `systemFrames` is a `List<Next<SystemFrame, Resume<SystemFrame>>>`: a story frame can no longer be put there, nor a frame that is no system's |
| `story.frame.StoryDecision.Asked`, `offer` | the decision is a `Decision<StoryFrame.ResolveChoice, Resume<StoryFrame.ResolveChoice>>`; its resume refuses a choice that was not on offer (below) |
| `story.frame` `resolve`, `start`, `applyFirst` | `result.frames` is `result.next`; nothing else |
| `D6Rules`, `WatchedRules`, `ScriptedRules` (test fixtures) | return `…<LuckChanged, D6Frame, ChooseCost>`; `ScriptedRules` takes `next` where it took `frames` |
| `TollRules` (test fixture) | returns `…<TollPaid, Gate, Winch>`; paying the toll has the gate raised, asks which way to work the winch (a decision of its own, resume `Winch`) and has the gate lowered |
| the story's `Playing.kt` | `Came.systemFrames` is spelt for comparison: a `Next.Run` as its frame, a `Next.Ask` as `Waiting(what it asks, its resume)`. `ROUND_ASK_ROUND` is what the scripted rules ask for and `ROUND_ASK_ROUND_CAME` the same as `came` spells it. `Playthrough.answer` hands `asked.answered(…)` straight to `turn`: the type test and its `else` are gone |
| `ResolveCheckTest`, `StartEncounterTest`, `RunFrameTest`, `OfferTest` | the three pass-through tests expect a frame, a wait and a frame; `OfferTest` expects `StoryFrame.ResolveChoice` by type and has one new test |
| kernel `CoinSystem`, `GameSystemTest`, `DecisionTest`, `SystemResultTest`, `CheckResultTest`, `SystemDefinitionTest` | below |

### Where the plan and the TS disagreed or the plan was open, and what was decided

1. **`Next` is in `kernel.decision`.** The plan lists `frame` among the packages; `Next.Ask` holds a `Decision` and
   `decision` already reads `frame`, so `Next` in `frame` would close a cycle.
2. **The results' list is called `next`**, not `frames`: it holds waits as well as frames. The story's
   `StoryResult.systemFrames` keeps its name for now; slice 14 replaces it with the system's whole answer.
3. **`SystemResult` and `CheckResult` bound their frame by `SystemFrame`** (the plan writes `Next<F, R>` unbounded).
   Only a system makes one, `OwnFrame` has the bound, and it settles early the 7b validator's "`systemFrames` also
   takes a `StoryFrame`": it no longer can. `Decision`, `Resume` and `Next` stay bounded by `Frame`, because the
   scene's decision resumes into a story frame.
4. **The story's `Rules` returns `…<SystemEvent, SystemFrame, Resume<SystemFrame>>`**, not a result typed by new
   parameters: slice 14 replaces the three return types with its `X`.
5. **The scene's resume stays a lambda** (`Resume<StoryFrame.ResolveChoice>`). The plan writes
   `Decision<StoryFrame.ResolveChoice, …>` and leaves the second parameter open. A named class would have no reader:
   the story's decision is never stacked or saved (it is asked again from the story's state) and never handed to a
   policy. The 7b validator's "a lambda resume must be refused in a wait" is settled by the types: `Next.Ask` of a
   system takes a `Decision<OwnFrame, OwnResume>`.
6. **`Next.Run` is a data class and `Next.Ask` is not.** A `Decision` has no equality of its own, so an `Ask` that
   claimed value equality would compare by identity underneath. Slice 16, which stacks a waiting decision in a
   state that must compare by value (14.1), gives `Decision` its equality and `Ask` with it.
7. **`decidePolicy` keeps its dice** (section 15); only its decision changed.
8. **`CoinSystem` gained a resume (`Again`) and a decision**, and the story's `TollRules` a resume (`Winch`) and a
   decision, and `ScriptedRules` is handed a wait between two frames. Without them every list on the three story
   paths and through the kernel's `resolveCheck` held only frames, and a pass-through that lost every `Ask`, or
   every `Run`, would have passed.
9. **TS hands a policy any decision whose actor is not the player** (`settle`, `engine/run/turn.ts`): one waiting
   in a `kernel:await` frame or the system's `nextDecision`. The scene's decision is always the player's and never
   reaches a policy. Not every waiting decision has the system's own resume, though (corrected in the validator
   round, below): a question asked in the middle of a step (`asking`, `engine/run/turn.ts` 212-231) waits in a
   `kernel:await` frame whose resume is the engine's `kernel:replay`, and the smart bot hands it to `decidePolicy`.
   So `decidePolicy(decision: Decision<OwnFrame, OwnResume>, …)` loses that one path, which is Later with S11.
10. **A TS resume is any frame** (`resume: FrameSchema`); here a system's resume gives only that system's frame.
    Every resume under `plugins/systems/dnd5.5e/core` is built by the system's own `frame("…")`, and d6's is
    `d6:payCost`, so nothing shipped is refused. The one resume in TS that is not the asker's own is the kernel's
    replay frame for a question asked in the middle of a step (`asking`, `engine/run/turn.ts`): Later, with S11.

### Deliberate differences from the TS

- **A decision is typed by who asked it.** TS has one `Decision` whose `resume` is a frame of any kind; a policy
  finds out what is asked by parsing the decision's id and its option ids (S6).
- **The answer is handed to the resume, which makes the frame** (slice 2's, kept): TS copies the resume frame and
  writes `answer` into its payload (`answerEvents`).
- **No `kernel:await` frame.** A handler asks with `Next.Ask(decision)` in the list where TS puts
  `awaitDecision(decision)`, at the same place among the frames; how the run keeps the wait is slice 16's
  (`Stacked.Waiting`).
- **The resume of a scene's decision refuses a choice that was not on offer** (`Scene gate does not offer "pray"`).
  A rule the Kotlin design adds. `Decision.resume` is readable now, so `resume.answered(…)` can be called without
  `Decision.answered`'s check; `StoryFrame.ResolveChoice` promises that "no answer reaches a choice that was not on
  offer", and its constructor is internal for that reason, so the resume keeps the promise itself. In TS the resume
  is a frame anyone may push and `step()` is what refuses an answer (`Unknown option`). It refuses nothing a run
  produces: the loop answers through `Decision.answered`, which has already refused the same answers. d6's
  `ChooseCost` refuses an answer that is no cost in the same way (slice 2), and S6 has D&D's resumes find the
  choice by the id they generated themselves.
- **A system does not list names for its classes.** `Kind` and `SystemDefinition.kinds` are deleted with the two
  rules about them (a name is `system:name`; two classes cannot share one) and their three tests. TS needs the
  names because a frame, an event and an effect are a `kind` string and a payload; here they are classes, and each
  file adapter names a system's classes in its own typed seam (0.2; `SystemFiles`, `SystemJson`, slices 25 to 29).
  `assertOwnEvents` (TS, "an event of another system") cannot be written: a handler's events are typed.
- Not in this slice and not differences yet: `Decision.text`, `revisable`, `policy` and `Option.hidden` (Later: S8,
  the session layer, S7, the UI).

### Rule 5: what is pinned by the compiler only

Under the exception recorded in section 15 (a seam member whose only main-code reader is the D&D plugin).

| Member | Reader to come | Pinned in slice 11 by | First behaviour pin |
|---|---|---|---|
| `GameSystem.decidePolicy`'s typed `decision` | D20 (the policies read `decision.resume`) | the compiler: no kernel code hands a policy anything. `D6SystemTest.an actor without a player takes the first option` pins d6's own policy over the decision its round asks | slice 20: the loop hands a system's waiting decision to its policy |
| `GameSystem.nextDecision`'s typed result | D14 | the compiler; `GameSystemTest.a system waits on no decision unless it says so` pins the default | slice 20 |
| `Decision.resume` readable | D20; slice 16 (the stack), slice 29 (`D6Json` writes `ChooseCost`) | `Decision.answered` reads it (`DecisionTest`); d6's round is seen to ask with `ChooseCost(encounter, remaining)` (`a round of three or four asks the player for a cost`); the scene's resume is called directly in `OfferTest.the resume of a scenes decision makes a frame only for a choice on offer` | slice 11 |
| `Next.Run`, `Next.Ask` | slice 16 (stacked), slice 18 (`Rules` over a system), slice 20 | every d6 test that compares what a handler asks for; `GameSystemTest.a check hands on what it wants next in the order it asked for it` through the kernel's `resolveCheck`; the story's three pass-through tests | slice 11 |
| the type parameter `OwnResume` | D14 (`DndResume`) | the compiler; `GameSystemTest` reads a check's decision's resume as `Again` and its answers as `Spin` with no type test | slice 11 |

No fake-only test was written: every test above runs main code between the test and the fake (`resolveCheck`,
`Decision.answered`, d6's handlers, the story's frames).

### Tests

Kernel 55 (was 58), story 111 (was 110), d6 19.

- `SystemDefinitionTest` (5, was 8): `aKindIsNamedSystemColonName`, `everyKindIsCheckedWhereverItIsListed` and
  `twoClassesCannotShareAName` are deleted with `Kind`; `keeps its content kinds and settings when the callers collections change`
  no longer lists kinds.
- `GameSystemTest` (6): `a check hands on what it wants next in the order it asked for it` replaces
  `aCheckHandsOnTheFramesItAsksForInTheOrderItAskedForThem`: the eight rows of `oracle-coin-next.out`, each a spin
  of one turn, the decision (its id, which carries the face landed on, its actor, prompt and options, its resume,
  and the frame each option answers into) and a spin of two.
- `DecisionTest` (6): `an accepted answer becomes the resumes frame` expects a `List<Picked>`, the resume's own frame.
- `SystemResultTest`, `CheckResultTest` (1 each): `keeps its events and what comes next when the callers collections change`
  (was `…EventsAndFrames…`).
- `D6SystemTest` (19): as in the callers table.
- Story: `OfferTest.the resume of a scenes decision makes a frame only for a choice on offer` is new: at the gate with all its
  oil and with one flask, and in the yard with gold and with light, each open choice gives its frame (the rows of
  `a scene offers each choice whose condition holds in the order written`), and a closed choice by its id or by its place
  (first, between and last among the scene's choices), a place past the last, another case and a stranger are
  refused. `ResolveCheckTest.what the rule system makes of a check is handed on whole beside the storys own event and frame`,
  `StartEncounterTest.what the rule system makes of the start of an encounter is handed on whole beside the storys wait` and
  `RunFrameTest.what the rule system makes of its own effect is handed on whole beside what was still to happen` expect a frame, a wait and a frame
  (`oracle-ford-next.out`, `oracle-toll.out`).
- No `StoryState` field was added.

### Mutation pass

One mutant at a time in the worktree, each file restored after its build, one build at a time, `gtimeout 10m` each.
Lists and runner `mut11.py`; output `mut11-new.out` (this slice's list), `mut11-carried.out` (the lists carried from
slices 7b and 8) and `mut11-rerun.out` (two that did not compile as first spelt).

**This slice's list: 61 mutants, all killed** (60 at first; one did not compile as spelt and is killed respelt).

- **Kernel, 14**: `Decision.answered` without its check and answering with the first option whatever was said; the
  options not copied; `Next.Run` as a plain class; each copy of `SystemResult` and `CheckResult` dropped (events and
  `next`); `resolveCheck` dropping `next`, reversing it, losing its asks, losing its runs, sorting the ask first,
  and reversing the events.
- **d6, 23**: the cost decision resuming with a foe fewer and with another encounter, its id's parts swapped, its
  actor, its prompt, its options swapped and one dropped, a frame listed before the wait; the encounter's start
  asking for nothing and for a round with a foe fewer; a won round fought again and asking for nothing; a stalled
  round asking for nothing; taking time dropping a foe and asking for nothing; paying with luck keeping the foe;
  the policy taking the last option and rolling; `ChooseCost` always the first cost, the other cost, taking time for
  an answer that is no cost, a foe fewer, and as a plain class.
- **Story, 24**: the scene's resume without its check, accepting anything while something is on offer, only the
  first and the last option, everything but what is on offer, any choice of the scene open or shut, an id in
  another case, another message, a resume that checks nothing (respelt), the decision offering only its first
  option; and for each of the three lines that pass a system's `next` on (a check, an encounter's start, a system
  effect): dropped, reversed, its asks lost, its runs lost, the ask sorted first.

**The carried lists for `offer`, `resolve` and `StoryFrame.ResolveChoice`: 58 mutants** (every entry for `Offer.kt`
and `ResolveChoice.kt`, and those for `ResolveChoice` in `StoryFrame.kt`, of `slice8/mut-7b-carried.json` and
`slice8/mut8.json`, with `result.frames` respelt `result.next` and the decision's argument list as it is now).
57 killed (56 at first; `ResolveChoice` as a plain class did not compile under `@ConsistentCopyVisibility` and is
killed with the annotation removed too), **1 equivalent**:

- `StoryFrame.ResolveChoice(scene.id, Option.Id(answer.value.lowercase()))` in the scene's resume. The resume now
  makes a frame only for an option on offer, and an option's id is a choice's own id, a `Slug` of
  `[a-z0-9][a-z0-9-]*`, or its place in digits: lowercasing either gives the same text.

No survivor was a gap. Not mutated: the signatures of `GameSystem`, `SystemResult`, `CheckResult`, `Resume`,
`Decision` and `Next`, where a dropped bound or a swapped parameter does not compile or changes nothing a test in
this branch can run (the bounds are the slice's point and are the compiler's to hold); `SystemDefinition`, which
only lost lines. The other lists carried from earlier slices were not run again: no line they mutate changed.

### Owed to later slices

| Slice | What |
|---|---|
| 14 | `StoryResult.systemFrames` goes with the system's whole answer (`made: X?`); `offer` already gives the typed decision. The carried mutation lists for `offer` and `resolve` are in `slice11/mut11.py`, respelt. |
| 16 | `Stacked.Waiting(decision: Decision<F, R>)` must compare by value (14.1): `Decision` gets its equality there (its id, actor, prompt, options and resume), and `Next.Ask` becomes a data class with it. A system's resume is then a data class or object, as `ChooseCost` is. |
| 16, 19 | Answering goes through `Decision.answered`, never `decision.resume.answered`: the first refuses an answer that is no option for every asker. |
| 18 | `Rules` over a `GameSystem` hands on `next` as it came (pinned in the kernel by `a check hands on what it wants next in the order it asked for it`); the loop pushes it last first, so the first listed runs first, and a `Next.Ask` on top stops the step. |
| 20 | First behaviour pin of `decidePolicy`'s typed decision and of `nextDecision`: the loop's test system asks through `nextDecision` and through a `Next.Ask`, for the player and for another actor, and its policy reads `decision.resume`. |
| 28, 29 | A saved wait holds the decision's id, actor, prompt and options and the system's resume, written by that system's seam (`SystemJson`); no class of a system has a name in the kernel. |
| Later (S11) | The replay frame's resume is the kernel's, not the asker's: asking in the middle of a step needs a resume that is neither `OwnResume` nor the story's. The policy must also be able to answer a question asked in the middle of a step, through a typed question and a member of its own (validator round, below). |

### For the D&D track, when it merges this

- `plugins/dnd` names nothing of the seam yet, so the merge changes nothing under it.
- S6 is built with two parameters where the D&D plan proposed one: `Decision<out F : Frame, out R : Resume<F>>`, so
  `answered` gives the system's own frame. `GameSystem` has an eighth parameter, `OwnResume : Resume<OwnFrame>`.
- D13 implements `GameSystem<DndState, …, DndFrame, …, DndEvent, DndResume>`. Until D14 defines `DndResume` it can
  pass `Nothing` for the eighth parameter: such a system can build no `Next.Ask`, and its `decidePolicy` cannot be
  called.
- D14 defines `sealed interface DndResume : Resume<DndFrame>`, each member a data class or object holding the typed
  choices; `answered(answer)` finds the choice by the id the resume itself generated and refuses any other.
- A handler returns `SystemResult<DndEvent, DndFrame, DndResume>(events, next)`: `next` lists `Next.Run(frame)` and
  `Next.Ask(Decision(id, actor, prompt, options, resume))` in the order TS lists frames and `awaitDecision(…)`.
  There is no `AwaitDecision` frame.
- `decidePolicy(decision: Decision<DndFrame, DndResume>, state, dice)` is a `when (val asked = decision.resume)`
  with no `else`; `nextDecision(state): Decision<DndFrame, DndResume>?`.
- `SystemDefinition` takes no `kinds`: a system lists no names for its classes.
- `Decision` has no equality yet (slice 16 adds it); a D&D test compares a decision by its parts, as d6's do.

### Slice 11, validator round

The validator passed slice 11 with nothing that had to be fixed. What it found, and what was done:

1. **Point 9 above was wrong** and is corrected in place. TS does hand a policy a decision the engine built:
   `asking` (`engine/run/turn.ts` 212-231) wraps a question asked in the middle of a step in a `kernel:await` frame
   whose resume is `kernel:replay`; `plugins/systems/dnd5.5e/core/combat/reactions.ts` 556-575 asks with the id
   `dnd5.5e:reaction:player:<key>`; `tactical` (`core/index.ts` 757-760) matches `reaction`, so the smart bot
   (`engine/tools/bot.ts` 79, 103-105) passes it to `decidePolicy`, which answers it at `core/policy.ts` 631, and
   `policy.ts` 635 (`choose:`) answers an id only an `ask` site produces. Owed with S11 (Later): the policy must
   also be able to answer a question asked in the middle of a step, through a typed question and a member of its
   own. The row is in 14.4 and in the owed table above.
2. **The two rules deleted with `Kind` were owed to no one**: "a name is `system:name`" (TS `assertNamespaced`,
   `engine/kernel/system.ts` 455-504) and "two classes cannot share a name". Both are now owed checks of slice 28's
   `SystemJson` contract, beside the TS load checks it replaces (`engine/run/save.ts` 233-270).
3. **Notes placed against their slices** (14.4): slice 16, the scene's lambda resume under `Decision`'s value
   equality; slice 19, a test that answering goes through `Decision.answered`; slices 18 and 20, `nextDecision` is
   asked while a story frame is on top of the stack and only a system frame on top suppresses it; the D&D track, a
   decision's options derived from its resume's typed choices in one place, and D14 checking whether D&D ever
   emits duplicate option ids.
4. **The place of a choice that has an id no longer names it** (`story/frame/ResolveChoice.kt`): a deliberate
   difference. TS finds a choice by its id and else by its place whether or not it has an id, and its comment says
   why: "how saves from before ids name them" (`engine/story/runtime.ts` 333). No live run gives such an answer:
   `storyDecision` offers `choice.id ?? String(index)` (`runtime.ts` 257), `step` refuses an answer that is no
   option (`Unknown option`, `turn.ts` 522), and nothing else in `engine/`, `plugins/` or `app/` builds a
   `story:resolveChoice` frame. Kotlin saves are a clean break, and here only the scene's resume makes a
   `ResolveChoice`, for an option on offer. The place still names a choice without an id. Tests:
   `ResolveChoiceTest.an answer names a choice by its id or else by its place` (was `…ByItsIdOrItsPlace`) lost its eight rows
   that named a choice with an id by its place, and `an answer that names no choice of the scene is refused` gained them as
   refusals (the first, a middle and the last choice with an id at the gate, with and without zeros before, and the
   yard's); those eight expected values are the rule's own, not the oracle's. `ResolveCheckTest`'s eight rows
   `"1" @ on the bank` repeated `"leap" @ on the bank` and are gone, and its eight `"1" @ on the road` are answered
   `"leap"` (`slice12/job1/oracle-leap-road.ts`, 33 lines: TS gives the same for both). Three mutants, all killed
   (`slice12/job1/mut-job1.out`): the new condition dropped (1 test fails), inverted, and the lookup by id dropped
   (9 fail). Story stays at 111 tests.
5. **Nits.** `TollRules` names its decision `toll:winch` (was `d6:winch`; `slice12/job1/oracle-toll.ts` is slice
   11's script with that id, 276 lines, the four "toll 3" rows differing only by it). `Came.systemFrames` in the
   story's `Playing.kt` stays a `List<Any>`: it lists a system's frame as itself and a wait as the test's own
   `Waiting`, which share no supertype, so a precise type would be a sealed wrapper repeating `Next` in every
   expected table; the field it spells, `StoryResult.systemFrames`, goes in slice 14.

**Second pass (with slice 12's validator round).** The mutant `?.takeIf { it.id == null || it is Choice.Check }`
in `ResolveChoice.kt` lived: no test refused the place of a *check* that has an id.
`ResolveCheckTest.the place of a check that has an id is refused before any die is drawn` does: the leap is the bank's second
choice, and `"1"` (from two stories) and `"01"` give `Unknown choice …` with the d6 rules over dice loaded with
nothing, which were asked for no roll. The expected values are the rule's own, as point 4's. The mutant is killed by
that test alone (`slice13/job1/verdicts.out`). Story 112 tests.

## 18. Slice 12 in detail

Plugin manifests and choosing a run's plugins. `domain/kernel` only (open question 1 of 14.7 is decided: the plugin
rules live in the kernel), with `testing/system-d6` and the kernel's tests edited for a system's version. No I/O and
no file format: a manifest and a selection are built from values, and reading `plugin.yaml` is slice 24's. Oracles,
in `/private/tmp/claude-501/s/881077021664/scratchpad/slice12/`:

- `oracle-selection.ts` (output `oracle-selection.out`, 1249 lines: 93 cases in 7 groups, each a line of what TS
  gave, and under each group the same cases as the Kotlin table holds them, which `gen-tests12.py` puts into
  `SelectionTest.kt`). Each case is `scanPlugins` and `loadRun` (`engine/run/loader.ts`) over the in-memory
  `Storage` of `tests/memory-storage.ts` holding only manifests, with rule systems that are the d6 fixture under
  another id and version. The script stops if the scan refuses a manifest, if an issue has a file, or if TS gives an
  issue it has no finding for, so no row is a guess. The two "an adventure over…" rows are manifests of kind
  `adventure` with the two files TS asks of one, in the shape of `tests/fixtures` (an adventure over an override of
  a base); every other plugin is of kind `rules`.
- `oracle-d6-version.ts` (`oracle-d6-version.out`, 1 line): the d6 fixture's version, `1.0.0`.

### What was built

```kotlin
// kernel.plugin
class PluginManifest(val id: PluginId, val version: Version, val sdk: CaretRange, val system: SystemRequirement, requires: List<Requirement>) {
    val requires: List<Requirement>                      // a copy, as written: order and repeats kept
    class Requirement(val plugin: PluginId, val range: CaretRange)
}

// kernel.selection (new package)
sealed interface Selection {
    class Selected internal constructor(val order: List<PluginManifest>, val system: SystemDefinition) : Selection
    class Refused internal constructor(val findings: List<Finding>) : Selection      // never empty
    sealed interface Finding {
        data class Missing(val plugin: PluginId, val missing: PluginId)
        data class Cycle(val plugin: PluginId, val through: PluginId)
        data class RequirementNotMet(val plugin: PluginId, val required: PluginId, val range: CaretRange, val found: Version)
        data class SdkNotMet(val plugin: PluginId, val range: CaretRange)
        data class InstalledTwice(val plugin: PluginId)                                  // validator round
        data class SeveralSystems internal constructor(val plugin: PluginId, val systems: List<PluginId>)   // validator round: was of(…), a copy
        data class UnknownSystem(val plugin: PluginId, val system: PluginId)
        data class SystemNotMet(val plugin: PluginId, val system: PluginId, val range: CaretRange, val found: Version)
    }
    companion object { fun of(installed: List<PluginManifest>, requested: PluginId, systems: List<SystemDefinition>): Selection }
}

// kernel.system
class SystemDefinition(val id: PluginId, val version: Version, sdk: CaretRange, outcomes, contentKinds, settings = emptyList())

// kernel.version
@ConsistentCopyVisibility data class CaretRange private constructor(private val parts: List<Int>)     // was a plain class
```

`Selection.of` is `resolveOrder` and `resolveSystem` as `loadRun` calls them, finding by finding and in the TS
order:

| TS issue (`file` null), reported under | Finding |
|---|---|
| `[from] missing plugin "<id>"`: `from` is the plugin that requires it, or itself when it is the one asked for | `Missing(plugin = from, missing = id)` |
| `[id] dependency cycle through "<from>"` | `Cycle(plugin = id, through = from)` |
| `[id] needs "<plugin>" <range>, found <version>` | `RequirementNotMet(plugin = id, required, range, found)` |
| `[id] needs SDK <range>, found 1.0.0` | `SdkNotMet(plugin = id, range)`; "found" is `SDK_VERSION` |
| `[id] duplicate plugin id, also at <root>` (`file` the later copy's `plugin.yaml`), from the scan | `InstalledTwice(plugin = id)` (validator round) |
| `[first loaded] a run uses one system, found: <ids in order>` | `SeveralSystems(plugin, systems)` |
| `[id] unknown system "<system>"` | `UnknownSystem(plugin = id, system)` |
| `[id] needs system <system> <range>, found <version>` | `SystemNotMet(plugin = id, system, range, found)` |

1. The load order: the plugin asked for and what it requires, depth first, a plugin's requirements in order of
   their ids by code unit (a stable sort, so one required twice keeps the order written), each plugin after what it
   requires and once. Met on the way: a required plugin whose installed version its range refuses (before that
   plugin is followed, once for each time it is required), a plugin not installed, and a plugin met again while its
   own requirements are being followed. A plugin in a cycle still loads.
2. Each plugin of the order against `SDK_VERSION`, in the order they load.
3. The system: more than one id named is one finding under the first plugin loaded and ends it; otherwise the first
   installed system with that id, and for each plugin in the order, the system unknown or its version refused.
4. `Selected` when nothing was found, else `Refused`. No system is looked for when no plugin loaded.

The kernel's packages, derived from the imports after the change. `selection` is new and nothing reads it:

```
actor, encounter, frame, dice, version -> (nothing)
event     -> actor, encounter
decision  -> actor, frame
check     -> decision, event, frame
plugin    -> version
content   -> plugin
system    -> actor, check, content, decision, dice, encounter, event, frame, plugin, version
selection -> plugin, system, version
```

### Where the plan and the TS disagreed or the plan was open, and what was decided

1. **`Selection` is in `kernel.selection`, not `plugin`.** It takes `SystemDefinition`s and reads `SDK_VERSION`,
   both of `system`, and `system` reads `plugin` for `PluginId`: `Selection` in `plugin` would close a cycle (rule
   11). The manifest stays in `plugin`.
2. **A manifest has no `kind`.** The plan has a sealed `PluginKind` of `Rules(system)` and `Adventure(system)`.
   Choosing a run's plugins treats the two alike (`resolveSystem` asks only whether a plugin is a world plugin), so
   nothing in this slice could read the difference and no test could break on it (rule 5; the 2b validator refused
   the manifest for the same reason). The manifest holds its `system` directly. `kind` arrives in slice 24 with its
   first reader, the scan's "kind … does not belong in …/", and the sealed shape that holds the system arrives
   with world plugins (Later), the one kind that names none.
3. **`PluginRequirement` is `PluginManifest.Requirement(plugin, range)`**: it belongs to the manifest alone (rule
   10), and its second part is a range, called what `SystemRequirement` calls its own.
4. **The findings are nested in `Selection`** (`Selection.Finding.Missing`, …): they belong to it alone. The
   story's findings are top-level in a package of their own because several checks share them.
5. **`requested` is one plugin**, as the plan has it. TS takes a list and sorts it; every caller in `engine/` and
   `app/` passes one, and one test passes two (`tests/srd-twins.test.ts` 158). Later, if a run of several is ever
   asked for.
6. **Two installed plugins with one id** were refused by `require` when the slice was built. Corrected in the
   validator round below: the first loads and each later one is a finding when the run needs that plugin.
7. **The scan's issues are not in a selection.** TS reports a plugin whose manifest did not load by its own scan
   issues instead of "missing plugin", and adds the scan's issues for each selected plugin after the load order's.
   The domain knows only manifests that loaded; slice 26, which has both, puts them together (14.4).
8. **`Selected.order` and `Refused.findings` are not copied.** Their constructors are internal and `Selection.of`
   hands each a list nobody else holds, as `AdventureResult.Refused` does. `PluginManifest.requires` and
   `SeveralSystems.systems` are built from a caller's list and are copies, each with a test and a mutant.
9. **`CaretRange` is a data class.** A finding holds a range and is compared, and section 2 already asked for it.
   Two ranges are equal when written with the same numbers: `^1.2` is not `^1.2.0`, as in TS where a range is its
   text.
10. **`SystemRequirement.toString` is not added** (the plan: not needed), and `SystemRequirement` has no equality:
    a finding holds the system's id and the range apart.

### Deliberate differences from the TS

- **A selection is typed.** TS returns issues as text; here each is a finding with its parts, rendered by slice 26.
- **A world plugin, and a run with no system, cannot be written**: Later, with world plugins. So
  `resolveSystem`'s "a world plugin can require only world plugins" and "belongs to a world kind" are not here, and
  every manifest names a system.
- **A version with zeros before a number is the number, and a number too large for an `Int` is no version**
  (validator round, point 4).
- **A range written with zeros before a number is the range without them**, since slice 1: `^01` equals `^1` and
  prints as `^1`, where TS prints the text. No manifest under `plugins/` or `tests/fixtures` has one
  (`VersionTest.ranges are equal when written with the same numbers` pins it; slice 24 is owed the check, 14.4).
- Nothing else: the manifests under `plugins/` (`goblin-ambush`, `haunted-house`, `srd52`) and under
  `tests/fixtures` (`goblin-ambush`, `haunted-house`, `d6-base`, `d6-override`) were read, and every one is a
  `PluginManifest` as built: an id, `x.y.z`, a caret range, `system@^n`, and `requires` of ids and caret ranges.
  Their `kind`, `distribution` and `attribution` are the fields left out.

### Left for Later (14.5)

`distribution`, `edition`, `attribution`, `precedence`; world plugins with their checks and the run with no system;
a run of several requested plugins. `kind` is not Later: slice 24.

### Tests

Kernel 66 (was 55), story 111, d6 19.

- As written then; section 22 has the tests as they are now. `SelectionTest` (9), seven of them tables printed by
  the oracle, one per group:
  `a plugin loads after all it requires which load in order of their ids` (14 rows),
  `a plugin that is not installed is found for whoever needs it` (13: the first, middle and last of three requirements, two
  and three at once, required twice, missed by two plugins, nothing installed),
  `plugins that need each other are found where the cycle closes` (9),
  `a required plugin must be of a version its range accepts` (18: first, middle, last, all three, twice with one range met
  and with neither, before what the requirement lacks),
  `every plugin of the run must be written for this sdk` (11),
  `the plugins of a run name one installed system of a version each accepts` (22) and
  `everything in the way is found in the order it is looked for` (6: every kind of finding at once, three ways).
  `noTwoInstalledPluginsShareAnId` (point 6) and `aFindingOfSeveralSystemsKeepsThemWhenTheCallersListChanges`.
  A selection is compared as `Seen`: the ids in load order and the system's id and version, or the findings.
- `PluginManifestTest.keeps its requirements as written when the callers list changes` (1).
- `VersionTest.ranges are equal when written with the same numbers` (1).
- `D6SystemTest.says its id version outcomes and content kinds` also compares the version.
- The kernel's tests name no rule system: the systems of the selection's tests are `coins`, `tiles`, `cards`, `runes` and
  `zones`.

### Mutation pass

One mutant at a time in the worktree, the file restored after its build, one build at a time, `gtimeout 10m` each.
List and runner `slice12/mut12.py`; verdicts `mut12.out` and `mut12-rerun.out`, each build's output under
`slice12/mut/`.

**61 mutants, all killed** (60 as first spelt, of which one did not compile, `false && …` breaking a smart cast,
and is killed respelt as a condition that never holds).

- **`Selection.of`, 13**: the first of two plugins with one id kept, the refusal's count and id; the SDK check
  dropped, inverted, reported under the plugin asked for, in reverse, over every installed plugin, and after the
  system's; selected despite findings and only with them; the order reversed; the first installed system given.
- **The load order, 23**: a plugin visited twice; a cycle not reported, its parts swapped, through the plugin asked
  for; a missing plugin not reported, its parts swapped, under the plugin asked for; requirements as written,
  descending, by length, once each, reversed before the sort, by range too; the version check inverted, dropped
  (twice), under the plugin asked for, with the requirer's own version (twice), after the requirement is followed;
  a requirement followed from the plugin asked for, not followed; a plugin loaded before its requirements.
- **The system, 20**: the systems named not made distinct; several needing three, never found, as loaded,
  descending, under the last plugin, carrying on to the system's checks, not copied; the last system with the id,
  the first installed; an unknown system under the first plugin and once only; the system's version check
  inverted, dropped, under the first plugin, with the first plugin's range, with the plugin's own version; the
  checks in reverse and for the first plugin only; the system of the last plugin loaded.
- **`PluginManifest`, 3**: `requires` not copied, once each, sorted. **`CaretRange`, 1**: a plain class. **d6, 1**:
  another version.

No survivor. Not mutated: the fields of the findings and of `Selected` and `Refused`, and `SystemDefinition.version`,
which are plain values a row of the tables compares; `UnknownSystem`'s system and `SystemNotMet`'s id read from the
first plugin, which are the same value by then (every plugin names one system).

### Owed to later slices

| Slice | What |
|---|---|
| 13 | `Library.of` reads plugins in `Selection.Selected.order`. |
| 24 | The manifest's `kind` with the scan's check of it; the scan hands on every manifest in the order met, the later copies of an id included; a range or a version written with zeros before a number, and a number too large for an `Int`. |
| 26 | Each finding as the TS issue (the table above; `InstalledTwice` with the first copy's folder); the scan's issues in place of `Missing` for a plugin whose manifest did not load, each time it is visited, and for each selected plugin after the load order's findings and before the SDK's. |
| Later | `distribution`, `edition`, `attribution`, `precedence`; world plugins; several requested plugins. |

### For the D&D track, when it merges this

- `SystemDefinition` takes the system's version second: `SystemDefinition(id, version, sdk, outcomes, contentKinds,
  settings)`. The TS D&D system's is `1.0.0` (`plugins/systems/dnd5.5e`); D13 reads it from the oracle.
- Nothing else of the seam changed.

### Slice 12, validator round

Oracles in `/private/tmp/claude-501/s/881077021664/scratchpad/slice13/job1/`.

1. **Two installed plugins with one id no longer throw.** `oracle-duplicates.ts` (30 cases: `scanPlugins` over
   three roots, then `loadRun`) shows what TS does: the scan keeps the first plugin it meets of an id and reports
   each later one under that id (`duplicate plugin id, also at <root of the first>`), and `loadRun` adds the scan
   issues of every *selected* plugin after what the load order found and before the SDK's. So a plugin installed
   twice refuses a run that needs it, once for each copy past the first and in the order the scan met the copies
   (not the order they load in), and a run that does not need it loads. Only the first copy is read: its version,
   its requirements, its SDK and its system. `Selection.of` follows it: `installed` is in the order met, the first
   of an id is the one that loads, and `Selection.Finding.InstalledTwice(plugin)` is given at the TS's place. The
   folder in the TS message is the scan's to know (slice 26 renders it, 14.4).
   `SelectionTest.a plugin installed twice stops only a run that needs it` (since section 22,
   `SelectionInstalledTwiceTest`) held the 30 rows as the oracle prints them (the
   plugin asked for twice and three times; not part of the run, alone and required only by a plugin left out; a
   requirement whose second copy is first, in the middle and last of what is installed; which copy is read, eight
   ways; several plugins twice, with and against the load order; and among each other kind of finding) and
   replaces `noTwoInstalledPluginsShareAnId`.
2. **`SeveralSystems.of` is gone.** Its constructor is internal, as `Selected`'s and `Refused`'s are: only
   `Selection.of` builds one, with a list nobody else holds, so there is nothing to copy, and
   `aFindingOfSeveralSystemsKeepsThemWhenTheCallersListChanges` went with the factory it tested.
3. **A `Version` cannot be built invalid.** Its constructor is private and `@ConsistentCopyVisibility` makes `copy`
   private with it; `Version.parse` gives null and `Version.of(text)` is `requireNotNull(parse(text))`, for a
   version written in code. Every `Version(1, 0, 0)` is `Version.of("1.0.0")`.
4. **What a version may be** (`oracle-version.ts`, 22 texts through `VERSION_PATTERN` and `satisfiesCaret`): three
   runs of digits with dots between, as in TS. Two deliberate differences, neither in any manifest under `plugins/`
   or `tests/fixtures`: zeros before a number are not kept (`01.002.0003` is `1.2.3`; TS keeps the text and
   compares the same numbers), and a number above 2147483647 is refused where the TS pattern accepts any length.
   Slice 24 is owed the check (14.4). `VersionTest.a version is exactly three whole numbers` has the 22 rows less one,
   and `a version written in code must be valid` the refusals of `of`.
5. **Recorded** (14.4, 14.5): the two differences of point 4 (24); TS repeats a plugin's scan issues each time it
   is visited (26); `tests/srd-twins.test.ts` 158 passes two requested plugins (Later; point 5 above is reworded).

Mutants, one at a time (`mut.py` with `job1/spec-choice.py` and `job1/spec-kernel.py`; verdicts with the killing
tests, read from the JUnit XML, in `job1/verdicts.out`; each build under `job1/builds/`). **16, all killed.**

- `ResolveChoice`, 1: the place of a check with an id accepted.
- `Selection.of`, 10, each killed by `a plugin installed twice stops only a run that needs it` alone: the last copy loads;
  never found; found though not part of the run; the first copy found too; once however many copies; in load
  order; in reverse; under the plugin asked for; after the SDK's; before the load order's.
- `Version`, 5: `of` giving `0.0.0` for bad text, its message, two numbers accepted, a minus sign accepted, minor
  and patch swapped.

`check`: kernel 66 tests (two tests replaced by one, one added), story 112, d6 19, none failed.

## 19. Slice 13 in detail

Content entries, replacements and the library a run reads. `domain/kernel` only. No I/O and no file format: a
library is built from values, and reading content files is slice 25's. Oracles, in
`/private/tmp/claude-501/s/881077021664/scratchpad/slice13/`:

- `oracle-library.ts` (output `oracle-library.out`: 110 cases in 8 groups, each a line of what TS gave, and under
  each group the same cases as the Kotlin table holds them, which `gen-tests13.py` puts into `LibraryTest.kt`).
  Each case is `scanPlugins` and `loadRun` (`engine/run/loader.ts`) over the in-memory `Storage` of
  `tests/memory-storage.ts`. The rule system is the d6 fixture under another id with two content kinds of its own,
  `card` and `token`, whose entries have a name and a list of links, their references, and an encounter that lists
  links, which is what an adventure names. Each entry is a file of its own, in the folder of its id's kind and named
  for its place among its plugin's entries, so an issue's file says which entry it was found in. The script stops
  at an issue it has no finding for, at one whose file is no entry's, and at a message that names another entry
  than its file's, so no row is a guess.
- `oracle-fixtures.ts` (`oracle-fixtures.out`): the shipped packs under `tests/fixtures` (`d6-base`,
  `d6-override`, `goblin-ambush`, `haunted-house`) loaded with the real d6 fixture, and what `registry.content`
  gives for every id they mention, for a run of each adventure. The rows "an adventure over an override of a base"
  and "an adventure over the base alone" have that shape under ids that name no rule system, and give the same
  answers id for id (the replaced trick finds the override's under `goblin-ambush` and its own under
  `haunted-house`, where the override and the ambush's own foe are found under nothing).

### What was built

```kotlin
// kernel.content
interface ContentEntry { val id: ContentId; val replaces: ContentId?; val references: List<ContentId> }

// kernel.library (new package)
class Library<out T : ContentEntry> private constructor(…) {
    fun entry(id: ContentId): T?                          // follows replacements
    sealed interface Result<out T : ContentEntry> {
        class Built<out T : ContentEntry> internal constructor(val library: Library<T>) : Result<T>
        class Refused internal constructor(val findings: List<Finding>) : Result<Nothing>      // never empty
    }
    sealed interface Finding {
        data class NotOwn(val plugin: PluginId, val entry: ContentId)
        data class DeclaredTwice(val plugin: PluginId, val entry: ContentId)
        data class ReplacesUnknown(val plugin: PluginId, val entry: ContentId, val replaced: ContentId)
        data class ReplacesUnrequired(val plugin: PluginId, val entry: ContentId, val replaced: ContentId)
        data class ReplacesAnotherKind(val plugin: PluginId, val entry: ContentId)
        data class AlreadyReplaced(val plugin: PluginId, val entry: ContentId, val replaced: ContentId, val by: ContentId)
        data class ReplacementCycle(val plugin: PluginId, val through: ContentId, val from: ContentId?)
        data class UnknownReference(val plugin: PluginId, val reference: ContentId, val from: ContentId?)
        data class ReferenceUnrequired(val plugin: PluginId, val reference: ContentId, val from: ContentId?)
    }
    companion object {
        fun <T : ContentEntry> of(
            selected: Selection.Selected,
            declared: Map<PluginId, List<T>>,
            named: Map<PluginId, List<ContentId>>,
        ): Result<T>
    }
}
```

`Library.of` is the content half of `loadRun` (`loader.ts` 425-458 and 608-712), finding by finding and in the TS
order:

| TS issue, reported under | Finding |
|---|---|
| `[plugin] id "<id>" must start with "<plugin>:<kind>/"`, in the entry's file | `NotOwn(plugin, entry = id)`: the half that is the plugin's |
| `[plugin] duplicate id "<id>"`, in the later entry's file | `DeclaredTwice(plugin, entry = id)` |
| `[owner] <id>: replaces unknown entry "<target>"` | `ReplacesUnknown(plugin = owner, entry = id, replaced = target)` |
| `[owner] <id>: replaces "<target>" without requiring its plugin` | `ReplacesUnrequired(plugin, entry, replaced)` |
| `[owner] <id>: replaces a different kind` | `ReplacesAnotherKind(plugin, entry)` |
| `[owner] <id>: "<target>" is already replaced by "<other>"` | `AlreadyReplaced(plugin, entry, replaced, by = other)` |
| `[owner] replacement cycle through "<id>"`, in the file of an entry | `ReplacementCycle(plugin, through = id, from)`: `from` is the entry of that file, which is `through` itself when the entry would replace one of a ring |
| `[owner] unknown reference "<id>"` | `UnknownReference(plugin, reference = id, from)` |
| `[owner] reference "<id>" needs its plugin in requires` | `ReferenceUnrequired(plugin, reference = id, from)` |
| the last three with `file` null, for what an adventure names | the same, `from` null |

1. **Declaring**, for each plugin in `Selected.order` and each of its entries as listed: an id of another plugin is
   found and the entry not read; an id already declared is found and the later entry not read. Plugins outside the
   run are not read, and a plugin with nothing listed has nothing.
2. **Replacing**, for each entry read, in the order read, the first of four that fails: what it replaces is
   declared; by a plugin its own requires, directly or through another, or by its own; is of its kind; and nothing
   replaced it before. Only a replacement that passes all four holds.
3. **Each entry that was not replaced**, in the order read: when what it would have replaced (and could not,
   another entry having done so first) leads into a ring of replacements, a cycle through the entry itself; then
   each of its references as written: a ring, what plays for it not declared, or the plugin of the id written not
   required. A replaced entry's references are not followed.
4. **What each plugin names besides**, plugin by plugin in `Selected.order` and as listed, held to the same three.
5. **Each entry of a ring nothing leads into**, in the order read: a cycle through the entry itself, `from` the
   entry (decided by the owner on open question 6 of 14.7, #246). A ring is led into when a reference of an entry
   that plays, what such an entry would replace, or what a plugin names is one of its entries; such a ring is found
   there only, by steps 3 and 4. This step comes last because only then is it known which rings were led into.
6. `Built` when nothing was found, else `Refused`. In a built library an id finds the entry at the end of its
   chain of replacements, and no entry is in a ring.

The kernel's packages, derived from the imports after the change. `library` is new and nothing reads it:

```
actor, encounter, frame, dice, version -> (nothing)
event     -> actor, encounter
decision  -> actor, frame
check     -> decision, event, frame
plugin    -> version
content   -> plugin
system    -> actor, check, content, decision, dice, encounter, event, frame, plugin, version
selection -> plugin, system, version
library   -> content, plugin, selection
```

### Where the plan and the TS disagreed or the plan was open, and what was decided

1. **`Library` is in `kernel.library`, not `content`.** It takes a `Selection.Selected`; `selection` reads `system`
   and `system` reads `content` (`ContentKind`), so `Library` in `content` would close a cycle (rule 11), as
   `Selection` in `plugin` would have. `ContentEntry` stays in `content`. The other way, `Library.of` taking a bare
   list of manifests, would let a caller hand it plugins no selection chose.
2. **`Encounter.references` and `SystemEffect.references` are not built here.** The plan put them in this slice,
   but nothing here reads them and no test could break on them (rule 5): `Library.of` is handed what a plugin
   names as a list of ids. Their first reader is `Adventure.references`, so they go to slice 15 (14.3, 14.4).
3. **Three findings the plan did not list**, which the TS reports: a replacement of an entry whose plugin is not
   required, of another kind, and of an entry already replaced.
4. **"An id its plugin does not own" is half of the TS check.** TS asks that an id start with
   `<plugin>:<the kind of its folder>/`. The folder is the adapter's to know, so `NotOwn` is the plugin half and
   the kind half is slice 25's, which refuses such an entry before `Library.of` sees it; either way one entry gives
   one issue, in the same place. The oracle keeps every entry in the folder of its id's kind.
5. **The findings of a reference say which entry it is of** (`from`), which the TS message does not: the TS issue
   carries the entry's file, and slice 25 needs the entry to find it. The oracle reads it back from the file.
6. **The findings are nested in `Library`**, as `Selection`'s are, and `Result` with them (rule 10).
7. **`Library` has a type parameter**, the system's own class of entry, so that `entry(id)` gives it without a
   cast (14.1 point 4, S4). `LibraryTest` reads each entry's `name`, which `ContentEntry` does not have.
8. **`declared` and `named` are maps by plugin.** A plugin of the run that is no key has nothing, and a key that is
   no plugin of the run is not read, as TS reads only the files of the selected plugins. The test fixture leaves
   out every plugin with nothing to list, so both are rows of the oracle.
9. **Nothing of the caller's is held.** The library's one map is built by `of`, and `Built` and `Refused` have
   internal constructors and are handed lists nobody else holds. So there is no copy to test.
10. **`Library.entry` has no reader in main code yet.** Its reader is the system factory of S4 (Later, D29). It is
    the plan's member and the one way a built library can be observed, and the 31 rows that build pin it.

### Deliberate differences from the TS

- **A library is typed.** TS returns issues as text; here each is a finding with its parts, rendered by slices 25
  and 26.
- **The kind half of `NotOwn` is the adapter's** (point 4).
- **A ring of replacements nothing leads into is found** (step 5), an entry that replaces itself included, where the
  old engine loads it and the ring's entries are then found under no id, their own included. Decided by the owner
  (#246, 2026-12-09, open question 6 of 14.7) so that nothing is replaced without telling. Its tests' expected values
  are hand-written, since the old engine is silent here. No pack under `plugins/` or `kotlin/testing/d6` has a ring:
  the one `replaces` among them is `d6-override`'s chain of one.
- Nothing else. Kept on purpose, each a row of the oracle: a ring something leads into is found only where it is
  led into; a reference is held to the plugin of the id written, not of what plays for it; a replaced entry's
  references are never checked; a failed replacement does not stop a later one of the same entry.
- Not checked against shipped content beyond `tests/fixtures`: `plugins/` holds D&D content, whose entries use
  `playsAs` and derived ids, which are the D&D track's (below). The four fixture packs load (`oracle-fixtures.ts`).

### Left for Later (14.5) and for the D&D track

- Later: `Registry.contentIds` and precedence; the content hash; world kinds and lore.
- D&D plan (14.4): twins (`playsAs`, read after every other entry, with three issues of their own), derived entries
  (`derive`, which also changes what "unknown reference" asks), `reprint`, `library`, `keys`.

### Tests

Kernel 74 (was 66), story 112, d6 19.

- As written then; section 22 has the tests as they are now. `LibraryTest` (8), each a table printed by the oracle,
  one per group:
  `a plugin declares entries only under its own id` (15 rows: alone, first, in the middle, last, every entry, in each
  plugin in load order, a plugin left out of the run),
  `an id is declared once` (13: the first and the second, the first and the last, the two in the middle, three times,
  two ids, in each plugin, which copy is read),
  `an id finds the entry that replaced its own` (17: chains, rings nobody leads into, the fixture packs' shape),
  `an entry replaces a declared entry of its kind that its plugin requires and nobody replaced before` (20: each check first, in
  the middle and last, each pair of checks that could fail together, one of each),
  `an entry names only entries of plugins its own requires` (17: the first, the middle and the last of three and of five
  references, of the first, a middle and the last entry, one twice),
  `replacements that come back on themselves are found where something leads into them` (10),
  `what a plugin names outside its entries is held to the same rules` (14) and
  `everything in the way is found in the order it is looked for` (4: one of every finding, and the order of plugins and of
  entries against their ids).
  A result is compared as `Seen`: the name of the entry that plays for every id the row mentions and for one it
  does not, or the findings.
- Test sources: `Card` (an entry with a name and links, in a file of its own) and `Packs.kt` (`pack`, `Case`,
  `Seen`, `built`, `refused`, `selected`, `library`, `made`). The run is chosen by `Selection.of`, with the
  fixtures of `SelectionTest`. No rule system is named: the plugins are letters and the kinds `card` and `token`.

### Mutation pass

One mutant at a time in the worktree, the file restored after its build, one build at a time, `gtimeout 10m` each.
Runner `slice13/mut.py`, list `spec13.py`; verdicts, each with the tests that kill it as the JUnit XML names them,
in `mut/verdicts.out`, and each build's output under `mut/builds/`. All are of `Library.kt`, the one main file
with logic (`ContentEntry` is an interface).

**80 mutants, 78 killed, 2 equivalent.**

- **Declaring, 16**: the plugin check dropped, inverted, reported under the id's plugin, the entry read all the
  same; the second declaration not found (twice), the last copy read, the checks swapped, reported under the first
  plugin loaded; the plugins in reverse and by id, the entries in reverse, by id, the first only; every listed
  plugin read, and a plugin that must be listed.
- **What a plugin requires, 4**: without itself, its direct requirements only, every plugin of the run, every
  plugin loaded before it.
- **Replacing, 19**: each of the four checks dropped; each finding's parts swapped or under the replaced entry's
  plugin; each neighbouring pair of checks swapped; the kind check inverted and naming the replaced entry; a
  replacement of another kind holding all the same; the last to replace winning, with and without the finding;
  `by` the entry itself; the entries in reverse; the owner the first plugin loaded.
- **What plays, 3**: a ring giving an entry, one step only, not followed.
- **References, 24**: a ring taken for unknown, or not seen; unknown dropped; unrequired dropped, asked of what
  plays, before unknown, before a ring, under the reference's plugin; `from` never given; a replaced entry's
  references followed; entries that replace skipped; the entry's own ring dropped, after its references, through
  the replaced entry, from nothing, whenever it replaces; the references in reverse, by id, once each, the first
  only, dropped; the entries in reverse. The two equivalent ones are here.
- **What is named, 9**: dropped, before the entries, the plugins in reverse, the ids in reverse, once each, by id,
  under the last plugin loaded, a plugin that must be listed, every listed plugin read.
- **The result, 5**: built despite findings, refused with none, the library not following replacements, holding
  only what plays, finding nothing.

Every one of the 78 is killed by `LibraryTest`; the test of the group the mutant belongs to is among its killers,
and `everything in the way is found in the order it is looked for` kills 58.

The two that live are equivalent, for one reason: only a declared entry can be replaced (`ReplacesUnknown` comes
first), so an id nobody declared plays for itself and what plays for a declared id is declared.

- `unknown-by-the-id-written` (`reference !in entries` for `plays !in entries`): the two are the same question.
- `unknown-names-what-plays` (`UnknownReference(plugin, plays, from)`): when the reference is unknown, what plays
  is the reference.

Both stop being equivalent when a kind can derive an entry (D&D track, 14.4): TS asks `content(resolved)`, and the
code keeps that shape.

Not mutated: the fields of the findings and of `Built` and `Refused`, plain values a row of the tables compares.

### Owed to later slices

| Slice | What |
|---|---|
| 15 | `Encounter.references` and `SystemEffect.references`, with `Adventure.references`. |
| 25 | The kind half of `NotOwn`; entries handed over in the order of the files and of their items; each finding as the TS issue with the entry's file (the table above); the adapter's own issues of reading a file placed among a plugin's `NotOwn` and `DeclaredTwice` where TS has them. |
| 26 | What an adventure names handed to `Library.of` under the adventure's plugin; a plugin's declaring findings before its adventure's issues, and those before the next plugin's. |
| Later | `contentIds` with precedence; the system factory that reads `Library.entry` (S4). |

### For the D&D track, when it merges this

- A D&D entry implements `kernel.content.ContentEntry`: `id`, `replaces`, and `references` as a property (TS: the
  closure beside the kind's schema). One sealed class of entry for the system is the `T` of its `Library<T>`.
- Not modelled yet and the D&D track's to bring, each with its TS checks: `playsAs` (twins are read after every
  other entry and are refused when the entry they play as is unknown, not required or of another kind), `derive`
  (an entry no file lists; "unknown reference" must then ask whether what plays can be derived), `reprint`,
  `library`, `keys`, `lore`.
- The seam did not change: `SystemDefinition`, `GameSystem` and `ContentKind` are as slice 12 left them.
- **An entry class is immutable.** `Library` hands out the very objects it was given and copies none of them, so a
  class that implements `ContentEntry` has only `val`s and holds its lists as copies (validator round).
- What the D&D track adds to `Library.of`, each additive (a new parameter or a new member, no change to what a
  call of today gives):
  - a derive function, for an entry no file lists. From then on the two mutants called equivalent above,
    `unknown-by-the-id-written` and `unknown-names-what-plays`, are not: "unknown reference" asks whether what
    plays can be derived, and each needs a row that tells the id written from what plays.
  - twins (`playsAs`) as an input of their own, read after every plugin's entries, with a typed merge of a twin
    and the entry it plays as, and their three findings.
  - a typed lookup by kind (the entry of an id as the class of its kind) that is not a cast: a member per kind on
    the system's sealed entry class, or a library per kind.

### Slices 12 and 13, validator round

Oracles and mutants in `/private/tmp/claude-501/s/881077021664/scratchpad/validator13-fix/`; the library's rows
are printed by `slice13/oracle-library.ts`, which gained a ninth group (115 cases, was 110).

1. **A plugin's second and third requirement were read by no row** (must-fix). Group `reach`, five rows of
   `loadRun`: an adventure that replaces an entry, links to another and names it, where both belong to the second
   of its two requirements, to what that second one requires, to the third of three, to what the third requires,
   and, for contrast, to what the first requires. `LibraryReachTest` (then one table,
   `LibraryTest.a plugin requires all that each of its requirements requires`) holds them and kills the three mutants of the `reach` line that lived: only the first requirement read
   (`take(1)`), a third not read (`take(2)`), and the reach of every requirement after the first not followed.
2. **Digits of other scripts.** `Regex("\\p{Nd}+")` for `\\d+` in `Version.kt` lived. Three texts through
   `VERSION_PATTERN` (`oracle-version2.ts`, all refused) joined
   `VersionTest.a version is exactly three whole numbers`: Arabic-Indic digits, full-width digits, and a line end after
   the last number. The first two kill the mutant.
3. **`Refused.findings` (of `Selection` and of `Library.Result`) and `Selected.order` are copies** (`.toList()`
   where each is built), no longer the list the builder appends to. No test sees it: the builder's list is local
   to `of` and nothing else holds it, so only a cast of the result to a `MutableList` would tell the two apart.
   Dropping a `.toList()` is an equivalent mutant today; it is there so that a later edit of `of` cannot leak.
4. **Expected messages written out.** `a version written in code must be valid` and `a range written in code must be valid` no
   longer build what they expect with the format under test.
5. **Recorded**: open question 6 of 14.7 (a ring nothing leads into); in 14.4, the scan order (24), which entry a
   `DeclaredTwice` or `NotOwn` names (25) and whose plugin `named` is keyed by (26); above, for the D&D track,
   immutable entries, derive, twins and the lookup by kind.

Mutants (`slice13/mut.py` with `validator13-fix/spec.py`, verdicts in `validator13-fix/verdicts.out`): **4, all
killed**, the three of `reach` by `a plugin requires all that each of its requirements requires` alone and the digits by
`a version is exactly three whole numbers` alone.

`check`: kernel 75 tests (one added), story 112, d6 19, none failed.

## 20. Slice 14 in detail

The rule system's answer stays typed. `domain/story`, with two lines of the kernel (`GameEvent` deleted,
`Occurrence` without a supertype) and the story's test sources. No behaviour changed. One oracle was written, for
a gap in an older test that the carried mutants found (`oracle-places.ts`, 85 lines), and every story oracle of
sections 11 to 17 was run again and gave, byte for byte, what it gave (below).
Scratchpad: `/private/tmp/claude-501/s/881077021664/scratchpad/slice14/`.

### What was built

```kotlin
// kernel.event
// GameEvent: deleted
sealed interface Occurrence<out V : SystemEvent>                     // was `: GameEvent`

// story.state
sealed interface StoryEvent                                          // was `: GameEvent`

// story.scene
interface Rules<in E : SystemEffect, in P : SystemPredicate, in C : Check, in N : Encounter, out X : Any> {
    fun holds(predicate: P): Boolean
    fun apply(effect: E): X
    fun resolve(check: C, dice: Dice): Resolved<X>
    fun start(encounter: N, options: Encounter.Options): X
    class Resolved<out X : Any>(val outcome: Outcomes.Key, val made: X)
}

// story.frame
class StoryResult<out E : SystemEffect, out X : Any>(
    val made: X? = null, events: List<StoryEvent> = emptyList(), frames: List<StoryFrame<E>> = emptyList(),
)                                                                    // events and frames kept as copies
fun <E, P, C, N, X : Any> Adventure<E, P, C, N>.run(frame, story, rules: Rules<E, P, C, N, X>, dice): StoryResult<E, X>
fun <P> Adventure<*, P, *, *>.offer(story, rules: Rules<*, P, *, *, *>): StoryDecision
```

`X` is what the system made of an effect, a check or the start of an encounter. The story hands it on and has no
way to look inside: `X` has no member the story could call. A frame asks the system at most once (`resolve` for a
check; `apply` or `start` for the first effect of a frame), so one optional `made` holds all of it. On those three
paths, and they are the only ones that fill `made`, what the system made comes first (entering a scene is the
other way round in TS and is not a `made`: validator round below): its events before `StoryResult.events`, what it wants next above `StoryResult.frames`. Until this
slice three lines of the story put them in that order (`result.events + CheckResolved`, `StoryResult(it.events,
it.next, following(rest))`, `StoryResult(result.events, result.next, after)`); now it is what the type says and
what its reader does (slice 18).

The story's main code no longer names `Occurrence`, `SystemEvent`, `SystemFrame`, `Next`, `SystemResult` or
`CheckResult`. `Rules.Resolved` is nested (rule 10): only `Rules.resolve` gives one. It is a plain class: nothing
compares one.

Packages, derived from the imports after the change (`slice14/packages.out`). The kernel's, with no new edge and no
cycle:

```
actor, dice, encounter, frame, version -> (nothing)
event     -> actor, encounter
decision  -> actor, frame
check     -> decision, event, frame
plugin    -> version
content   -> plugin
system    -> actor, check, content, decision, dice, encounter, event, frame, plugin, version
selection -> plugin, system, version
library   -> content, plugin, selection
```

The story's, unchanged:

```
scene, party -> (nothing)
state     -> scene
finding   -> scene
adventure -> finding, scene, state
frame     -> adventure, scene, state
```

Of the kernel, `story.frame` now reads `actor`, `check`, `decision`, `dice`, `encounter`, `frame` and `system`, and
no longer `event`; `story.state` reads `event` for `NarrativeEvent.EncounterEnded`, as before.

### Callers changed

| Caller | Change |
|---|---|
| `resolve` (`ResolveChoice.kt`) | gains `X`; `StoryResult(resolved.made, listOf(CheckResolved(resolved.outcome)), listOf(ApplyEffects(…)))` |
| `start` (`StartEncounter.kt`) | gains `X`; `StoryResult(rules.start(planned.encounter, options), frames = after)` |
| `applyFirst` (`ApplyEffects.kt`) | gains `X`; a system effect is `StoryResult(rules.apply(effect.effect), frames = following(rest))`; the story's own effects give a `StoryResult<E, Nothing>` |
| `direct`, `afterEncounter` | give `StoryResult<Nothing, Nothing>` and `StoryResult<E, Nothing>`: they ask the system nothing |
| `run` (`RunFrame.kt`) | gains `X` |
| `Condition.holds`, `Choice.isOpen`, `Scene.text`, `offer` | `Rules<*, P, *, *, *>` |
| `testing/system-d6`, the kernel's own code | none |
| the story's fakes | `D6Rules`, `ScriptedRules`, `WatchedRules`: `X` is `D6Made`, the d6 system's `SystemResult<LuckChanged, D6Frame, ChooseCost>`, and a check's is `SystemResult(result.events, result.next)` beside its outcome; `TollRules`: `SystemResult<TollPaid, Gate, Winch>` |
| the story's test drivers | `Playthrough`, `answering`, `play` take `Rules<E, P, C, N, SystemResult<*, *, *>>` and fold `made.events` and then `events`, each list by its own type; `afterAll` folds a `List<Logged>` by exhaustive `when`s. No type test and no `else` is left in either. `Came` is `Came(made: Made?, events: List<StoryEvent>, frames)` and what the system wants next is a `List<Wanted>` (`Run(frame: SystemFrame)`, `Waiting(asked, resume: Resume<SystemFrame>)`) where it was a `List<Any>` |

### Where the plan and the TS disagreed or the plan was open, and what was decided

1. **`X` is bounded by `Any`.** The plan writes `out X`. With a nullable `X` a null `made` could be the system's
   own answer or "nothing was asked"; the bound leaves only the second.
2. **The tests are not "the existing 110, unchanged in what they expect".** They were 112 and are 113
   (`StoryResultTest`, for the two copies). What each expects is the same events and frames, respelt: where a test
   compared one list of the system's occurrences followed by the story's events, it compares `Made(events, next)`
   and the story's events apart; a playthrough's one stream is a `List<Logged>` written `log(…) + log(…)`
   (`slice14/relog.py` did the respelling, keeping every element in its place). The rows of `ResolveCheckTest`'s
   `CHECKED`, printed by `slice8/gen-tests8.py`, now give what the system told and the outcome as two arguments.
3. **The order of the two halves left the story.** TS `StoryResult` is flat, `{ events, frames }`, and
   `runResolveChoice` and `runApplyEffects` concatenate. Here the story cannot concatenate what it cannot open, so
   "the system's first" is the contract of `StoryResult` and is kept by whoever reads it. In this slice that is
   the tests' `came` (which keeps the halves apart) and `Playthrough.settle` (which folds `made.events` first). So
   the tests named `…ComesBeforeTheStorysOwn` and `…ComeBeforeTheStorysOwn` now pin that the system's answer is
   handed on whole and that the story's own events and frames are exactly its own; the order itself gets its first
   pin in main code in slice 18 (14.4). 26 carried mutants of that order can no longer be written (below).
4. **`GameEvent` is deleted.** Nothing holds a `StoryEvent` and an `Occurrence` together after this slice; slice
   16's `Happened` will, as a sealed type of the run's own.
5. **`Came.frames` stays a `List<Any>`.** The owed note was `Came.systemFrames`, which is typed now. `frames` is the
   story's frames spelt so a test can compare them (a frame of effects by its effects, the wait by its encounter
   and what was still to happen): `StoryFrame.ApplyEffects` and `AfterEncounter` have no equality, and slice 15
   owes it (14.4, "value equality of `Condition`, `Effects`, `ApplyEffects`").
6. **`StoryResult.storyFrames` is `frames`**, as the plan names it.
7. **A handler called twice is not mutated for `apply`.** `resolve` and `start` called twice are seen by the fakes
   that remember what they were handed; `apply` is pure and no fake counts its calls, as before this slice.

### Deliberate differences from the TS

None new. The shape differs (point 3); what a run does with it does not, once slice 18 keeps the order.

### Rule 5: what is pinned by the compiler only

| Member | Reader to come | Pinned in slice 14 by | First behaviour pin |
|---|---|---|---|
| `StoryResult.made` | 18 (`settle` folds its events and pushes what it wants next) | every story test that compares a `Came` or plays a trail: the story's `run` is between the test and the fake, and a `made` dropped on any of the three paths is killed (below) | slice 14 |
| the type parameter `X` | 18 (`SystemRules`, whose `X` is the system's `SystemResult<V, F, R>`) | the compiler; the fakes bind it to the d6 system's and the toll's results, read back with their own types and no type test | slice 14 |
| "the system's first" | 18 | nothing in main code: the contract of `StoryResult` | slice 18 |

No fake-only test was written. `StoryResultTest` constructs the main class itself.

### Oracle reruns

Each script run again from its own folder, its output compared with the output the tests were written from
(`cmp`; the new outputs are in `slice14/reruns/`). All equal:

| Slice | Script | Lines |
|---|---|---|
| 7a | `oracle-story7.ts` | 276 |
| 7b | `oracle-story7b.ts` | 162 |
| 8 | `slice8/oracle-story8.ts`, `slice8/oracle-story8b.mts` | 1125, 1184 |
| 10 | `slice10/oracle-toll.ts`, `oracle-start-own.ts`, `oracle-events.ts`, `oracle-coin-events.ts`, `oracle-coin-frames.ts`, `oracle-d6.ts`, `oracle-d6-more.ts`, `oracle-d6-rolls.ts` | 276, 25, 30, 16, 8, 25, 24, 10 |
| 11 | `slice11/oracle-ford-next.ts`, `oracle-toll.ts`, `oracle-coin-next.ts`, `oracle-d6.ts`, `oracle-d6-more.ts`, `oracle-d6-rolls.ts` | 38, 276, 8, 25, 24, 10 |
| 11, validator round | `slice12/job1/oracle-toll.ts`, `oracle-leap-road.ts` | 276, 33 |

The TS did not change, so equal outputs say only that the oracles still run; that the tests still expect them is
the respelling of point 2, which moved no element, and the mutation pass below.

### Tests

Kernel 75, story 113 (was 112), d6 19.

- `StoryResultTest.keeps its events and frames when the callers lists change` (new): both lists are copies.
- `ResolveChoiceTest.an answer that names no choice of the scene is refused` gained 22 rows (`oracle-places.ts`, the gap of
  the mutation pass below).
- Every other test is the one it was. Where the system's answer is compared it is now seen whole and apart from
  the story's: `RunFrameTest.what the rule system makes of its own effect is handed on whole beside what was still to happen` (an effect: two events, one the
  system's own, and a frame, a wait and a frame),
  `ResolveCheckTest.what the rule system makes of a check is handed on whole beside the storys own event and frame` (a check: two events and a round, a
  wait, a round) and `StartEncounterTest.what the rule system makes of the start of an encounter is handed on whole beside the storys wait` (the start of an encounter: two or three events and the same three). So each path has at least two distinct
  items of each kind. The story cannot drop, reverse or reorder them any more, only drop the whole answer, which
  each of the three sees.
- A frame that asks the system nothing gives `made == null`, which `Came` keeps apart from a system that answered
  with nothing (`Made(emptyList(), emptyList())`, the d6 system for a check that hits: 16 rows of
  `a check is rolled by the rule system and the result named for its outcome waits`).

### Mutation pass

One mutant at a time in the worktree, the file restored after its build, one build at a time, `gtimeout 10m` each,
`:reroll-domain:story:jvmTest` (nothing outside the story reads it). Lists `slice14/lists14.py`, runner `mut14.py`;
verdicts, each with the tests that kill it as the JUnit XML names them, in `mut14-own.out` and `mut14-carried.out`
(the first pass of the latter kept as `mut14-carried.first.out`), each build's output under `builds/`.

**Own: 36 mutants, 35 killed, 1 equivalent.**

- `StoryResult`, 2: each list not copied (`StoryResultTest`).
- A check, 8: `made` dropped; `CheckResolved` dropped, twice, for the first and for the last outcome; the result's
  frame dropped and twice; a direct choice saying a check was resolved.
- The start of an encounter, 7: `made` dropped with and without the system asked; the story's frames dropped and
  twice; the system asked twice; the wait where none is planned, and none where one is.
- A system effect, 6: `made` dropped with and without the system asked; what was still to happen dropped, short
  by one, reversed, twice.
- The story's own effects, 6: events dropped, reversed, the first only; the frame dropped; a goto entering no
  scene; and the equivalent one.
- The director, an entry, the end of an encounter, 7: the event or the frame dropped, an event too many, the
  effects reversed.

The one that lives: `is StoryEffect.Goto -> StoryResult(frames = listOf(EnterScene(…)) + following(rest))`. A frame
of effects keeps its goto last (`StoryFrame.ApplyEffects`), so when the first effect is a goto nothing is left.

**Carried: 194 mutants, 190 killed, 2 equivalent, 2 that do not compile.** Every entry for `Offer.kt`,
`ResolveChoice.kt`, `StartEncounter.kt`, `AfterEncounter.kt`, `Director.kt`, `RunFrame.kt`, `ApplyEffects.kt` and
`StoryFrame.kt` of `slice11/mut11.py` (its carried, new and rerun lists) and of `slice8/mut-7b-carried.json`,
`mut8.json` and `mut8-rerun.json`, respelt (`storyFrames` to `frames`, `result` to `resolved`, `events =` named)
and with doubles removed. That is every story file this slice changed, and more than the lists of `offer` and
`resolve` that slice 11 carried (58).

- By file: `StartEncounter` 46, `Director` 41, `Offer` 32, `AfterEncounter` 31, `ResolveChoice` 28, `RunFrame` 8,
  `StoryFrame` 5, `ApplyEffects` 3.
- **A gap, found and closed.** Three of `ResolveChoice` lived at first: `answer.toIntOrNull()` for the run of ASCII
  digits, `isDigit()` for `in '0'..'9'`, and `any` for `all`. Slice 11 killed all three with
  `an answer that names no choice of the scene is refused`; its validator round then made the place of a choice that has an
  id name nothing, and the rows that told them apart (`+1`, `١`) aim at place 1, the gate's `pry`, which is now
  refused whatever the answer is read as. `oracle-places.ts` (85 lines, the last 32 its own: `runStoryFrame` over
  the gatehouse of `oracle-story7b.ts`) gives eleven answers aimed at places 0 and 2, which have no id, from two
  stories: `+2`, `-0`, `+0`, the Arabic-Indic 2 and 0, a full-width 2, a space before and after, `2.0`, `2e0`,
  `0x2`, each `Unknown choice …` in TS. The 22 rows joined the test and kill the three.
- Seven of `Director` and `RunFrame` did not compile as first respelt (the events were passed in the place `made`
  now has); named `events =`, all seven are killed.
- The two that do not compile, as in slice 11: `ResolveChoice` as a plain class under `@ConsistentCopyVisibility`
  (killed with the annotation removed too, in the list), and the scene's resume as a bare lambda, whose type
  Kotlin cannot infer (killed as `Resume { … }`, in the list).
- The two equivalent ones, as before: the resume lowercasing an answer that is a slug or digits (section 17); and
  `plansAnEnd` without `onFlee` (section 13): an encounter with a flight planned can be fled, and the story waits
  whenever it can be fled.

**No longer written: 26.** Each reorders, drops or doubles a part of what the system made (`result.events`,
`result.next`): 22 of slice 11's and 4 of slice 8's for `StartEncounter`. The story holds an `X` it cannot open, so
the compiler refuses every one. What is left of them is "the whole answer dropped", in the own list for each of the
three paths.

Not mutated: `Rules` and `Rules.Resolved` (an interface and two plain values); the type parameters and bounds,
which are the compiler's; `Occurrence` and `StoryEvent`, which only lost a supertype; `apply` called twice (point
7 above). The lists carried for files this slice did not change (`Choice`, `Scene`, `Adventure`, `StoryState`,
`Party`, `Companion`, the kernel, d6) were not run again.


### Owed to later slices

| Slice | What |
|---|---|
| 15 | Equality of `StoryFrame.ApplyEffects` and `AfterEncounter` (14.4), which lets `Came.frames` hold the frames themselves. |
| 16 | `Happened` holds the story's event or an `Occurrence<V>`; nothing else joins the families. |
| 18 | `SystemRules : Rules<E, P, C, N, SystemResult<V, F, R>>`; a check's `Rules.Resolved(result.outcome, SystemResult(result.events, result.next))`. `settle` folds `made.events` before `StoryResult.events` and pushes `made.next` above `StoryResult.frames`: the first pin of that order in main code, with a test that sees the two swapped on each of the three paths. The director's frame after a `GmOpportunity` is read off `made.events`. |

### For the D&D track, when it merges this

- `kernel.event.GameEvent` is gone and `Occurrence` has no supertype. `plugins/dnd` on `claude/kotlin-dnd` names
  neither, nor the story's `Rules` or `StoryResult` (`git grep` over `kotlin/plugins`), so the merge changes
  nothing under it.
- The seam (`GameSystem`, `SystemResult`, `CheckResult`, `Next`, `Decision`, `Resume`) did not change.
- A system never implements the story's `Rules`: slice 18's `SystemRules` does, over any `GameSystem`.

### Slice 14, validator round

FAIL, one must-fix, two findings and notes; all taken.

1. **A system effect applied twice lived.** `{ rules.apply(effect.effect); StoryResult(rules.apply(effect.effect), …) }`
   passed every test: no fake recorded what `apply` was handed (point 7 above was wrong to leave it). `WatchedRules`
   now remembers each effect it is handed (`applied`), as it does checks and encounters.
   `RunFrameTest.the rule system is handed its own effect once wherever it stands among the others` plays a frame of
   effects to its end with the system's effect alone, first, in the middle, last, and first and last, and expects
   the system to have been handed exactly those, once each. Applied twice: killed by that test alone. Never
   applied: killed by it and by five others (`slice15/job1/mut.out`).
2. **Three test names claimed an order no assertion sees.** Each compares the system's answer whole and apart from
   the story's events and frames. Renamed, with the comment above each rewritten:
   - `RunFrameTest.what the rule system makes of its own effect is handed on whole beside what was still to happen`
   - `ResolveCheckTest.what the rule system makes of a check is handed on whole beside the storys own event and frame`
   - `StartEncounterTest.what the rule system makes of the start of an encounter is handed on whole beside the storys wait`

   This document names them so throughout, also where an older section describes what they pinned when the story
   still concatenated.
3. **"Always" was wrong.** On entering a scene TS gives the story's `sceneEntered` and then the events of the
   system's `sceneEntered` hook (`engine/story/runtime.ts` 606-618), and the D&D system implements the hook. A
   `made` that "comes first" cannot hold them. Nothing is built for it: 14.3 (slice 14), the text above and the
   KDoc of `StoryResult` now say the order is that of an effect, a check and the start of an encounter, and that an
   entry asks the system nothing; S10 decides (14.4, 14.5).
4. **Owed tests made concrete** for slice 18 and the `Any`-typed members of `Playing.kt` for slice 15 (14.4).
5. **`filterIsInstance<StoryEffect.Goto>`** (`StoryFrame.kt`, `Reachability.kt`) was a type test over a sealed type.
   Replaced: `StoryEffect.destination` (internal, `scene`) is one exhaustive `when` giving the scene a goto leads to
   and null for the other seven; a frame of effects keeps those without one and the last with one, and
   `destinations` is `mapNotNull { it.destination }`. No behaviour changed. Nine mutants over the three files, all
   killed by carried tests (`StoryFrameTest`, `ReachabilityTest`, `RunFrameTest`, `PlaythroughTest` and others): a
   goto leading nowhere; the first goto kept, every goto kept, the goto dropped, put first, left where written; no
   destinations, the first only, the last only.

Story 114 tests (was 113); kernel 75, d6 19.

## 21. Slice 15 in detail

What a run reads of an adventure at its start: the party, the opening frames, the content it names; and value
equality for what waits on a stack. `domain/story`, with one member each on the kernel's `Encounter` and
`SystemEffect` and on d6's implementers. One oracle, `slice15/oracle-caravan.ts` (156 lines; output
`oracle-caravan.out`, 163 lines), over an adventure of its own, the caravan.
Scratchpad: `/private/tmp/claude-501/s/881077021664/scratchpad/slice15/`.

### What was built

```kotlin
// kernel.encounter, kernel.system
interface Encounter { val id: Id; val references: List<ContentId> }
interface SystemEffect { val references: List<ContentId> }

// testing.d6
class D6Encounter            // references = foes
data class GainLuck          // references = emptyList()

// story.scene
class Npc(id, attitude, knows, val statsId: ContentId?)
class Variant<E> { fun rolled(dice: Dice): Option<E> }
@ConsistentCopyVisibility data class Effects<out E> private constructor(val all: List<StoryEffect<E>>)
                             // Effects(list) is the companion's invoke, which copies

// story.frame
sealed interface StoryFrame<out E> {
    @ConsistentCopyVisibility data class ApplyEffects<out E> private constructor(val effects: Effects<E>)
    @ConsistentCopyVisibility data class AfterEncounter<out E> private constructor(val encounter: Encounter.Id, val effects: List<StoryEffect<E>>)
}                            // ApplyEffects(effects) and AfterEncounter(encounter, effects) are each companion's invoke
fun <E : SystemEffect> Adventure<E, *, *, *>.opening(dice: Dice): List<StoryFrame<E>>

// story.adventure
class Adventure<E, P, C, N> {
    val party: Party
    val references: List<ContentId>
    companion { fun of(outcomes, startScene, resources, scenes, npcs, factions, secrets, variants, beats, encounters, party: Party) }
}
internal fun contentNamedBy(effects: Effects<*>): List<ContentId>      // NamedBy.kt
```

- **The party.** `Adventure.of` takes a `Party` and the adventure keeps it. There is nothing to find against one:
  a `Party` cannot be built wrong (slice 8), so TS's three complaints about `party` are refusals of its
  constructor, which slice 26 turns into issues like any failed construction (14.4).
- **The opening.** `opening(dice)` rolls once for each variant, in the order the adventure lists them, below the
  sum of that variant's weights (`Variant.rolled`), and gives a frame of the rolled option's effects for each, then
  the entry of the start scene. The list is in the order the frames run, the first one listed first, as
  `StoryResult.frames` is: the last variant's frame, back to the first's, then the entry. TS builds the stack
  `[enterScene, ...variantFrames]` and runs it from the end.
- **What it names.** `Adventure.references` is `validateAdventure`'s `contentReferences`: each encounter's (as
  listed, each as the system orders its own); the system's effects where a clock's threshold, a variant's option or
  an encounter's end sets them off (clocks faction by faction, variants as listed, encounters as listed and each
  won, lost, fled); each NPC's `statsId`; the system's effects in each choice of each scene, a check's results in
  the order written. As often as named: nothing is dropped as a duplicate. It reuses `offstage()` and `branches`,
  which the findings already walk in that order.
- **Equality.** `Effects`, `StoryFrame.ApplyEffects` and `AfterEncounter` are data classes. Their constructors are
  private and the companion's `invoke` does what the constructor did (the copy; for a frame of effects, the goto
  last and only the last one), so `copy` cannot get round it and no call site changed. A frame of effects is equal
  to another after that reordering: where a goto was written makes no other frame.

Packages, derived from the imports after the change (`slice15/job2/packages.out`). The kernel's, with one new edge,
`encounter -> content`, and no cycle:

```
actor, dice, frame, version -> (nothing)
plugin    -> version
content   -> plugin
encounter -> content
decision  -> actor, frame
event     -> actor, encounter
check     -> decision, event, frame
system    -> actor, check, content, decision, dice, encounter, event, frame, plugin, version
selection -> plugin, system, version
library   -> content, plugin, selection
```

The story's, with one new edge, `adventure -> party`, and no cycle:

```
scene, party -> (nothing)
state     -> scene
finding   -> scene
adventure -> finding, party, scene, state
frame     -> adventure, scene, state
```

Of the kernel, `story.scene` now also reads `content` and `dice`, and `story.adventure` reads `content`.

### Callers changed

| Caller | Change |
|---|---|
| `Adventure.of`'s callers (the story's fixtures `adventure`, `storyOf`, `manor`, `ford`, `gatehouse`; five places in `AdventureTest`, one in `ReachabilityTest`) | pass a `Party()` last; `adventure(…)` takes one |
| `Npc(…)`'s callers (`npc`, `npcAt`, `NpcTest`, `AdventureTest`) | pass `null` for `statsId` |
| `Effects(…)`, `StoryFrame.ApplyEffects(…)`, `StoryFrame.AfterEncounter(…)` | none: the call is the companion's `invoke` |
| `Adventure.kt` | `startScene` and `variants` are internal, for `opening` |
| `D6Encounter`, `GainLuck`; the story's test effect `Toll` | say what they name |
| `plugins/dnd` (other branch) | every `Encounter` and `SystemEffect` there must add `references` (below) |

### Where the plan and the TS disagreed or the plan was open, and what was decided

1. **The order of the opening frames.** The plan reads as the variants' frames in order and then the entry. TS
   runs the last variant's frame first (the stack runs from its end): for the caravan from seed `wind` its events
   are the cargo's, the guard's, the weather's, then the entry. That is seen when two variants move one resource
   (the salt takes 5 water of 2 and the rain then adds 1: water 1; the other way round it would be 0). `opening`
   lists the frames in the order they run, so slice 17 pushes them last first like any result's frames.
2. **`opening` is not a member of `Adventure`.** `story.frame` reads `story.adventure`, so a member returning
   `StoryFrame` would close a cycle. It is an extension in `story.frame`, beside `run` and `offer`. The roll itself
   is `Variant.rolled(dice)`, a member of the variant (rule 8).
3. **`D6Encounter` names its foes now**, not "nothing until slice 27": it already holds them, and TS d6 has
   `references: (encounter) => encounter.foes`. `GainLuck` names nothing, as in TS.
4. **`Condition` gets no equality.** The plan lists it under "what waits on a stack", but no frame holds a
   condition and nothing compares one; rule 5. (14.4.)
5. **The ends of encounters whose ids read as numbers.** TS keeps them in an object keyed by id, and JavaScript
   lists such keys first, smallest first: encounters listed `10`, `b`, `2` give their ends' references as `2`, `10`,
   `b` (oracle). Kotlin lists them as the encounters are listed. A deliberate difference: only the order of the
   list differs, so only the order of the findings `Library.of` gives for such an adventure. No encounter under
   `plugins/adventures` or `tests/fixtures` has such an id.
6. **A refused adventure names nothing.** TS returns `contentReferences` beside the issues; Kotlin has them on the
   built adventure only. Slice 26 decides (14.4).
7. **`Npc.statsId` keeps its TS name**, as the plan writes it.
8. **Equality is the data class's**, with the constructor private and `invoke` in its place, not a hand-written
   `equals`: no type test in main code, and `copy` is as private as the constructor.
9. **`Turn.then` and `offered(StoryDecision)`** (test sources) are a sealed `Put`: `Offered`, `TheEnd`, `NoWayOn`.
   `Came.frames` holds the frames themselves; a test spells a frame of effects `frameOf(effects)`.

### Deliberate differences from the TS

- Point 5: the order of the references of encounter ends for ids that read as numbers.
- Point 6: no references from a refused adventure.
- Not ported, as planned: a variant option's `id` and `story.variants`.

### Rule 5: readers

Nothing here is pinned by the compiler alone; each has a behaviour test through main code, and three wait for
their reader in main code (14.4):

| Member | Reader in main code | Behaviour test now |
|---|---|---|
| `Encounter.references`, `SystemEffect.references`, `Npc.statsId`, `contentNamedBy` | `Adventure.references` | `AdventureContentTest`; d6's `D6ContentTest` |
| `Adventure.references` | 26 | `AdventureContentTest` |
| `Adventure.party` | 17 | `AdventurePartyTest` |
| `opening`, `Variant.rolled` | 17 | `OpeningTest`, `VariantTest` |
| equality of `Effects`, `ApplyEffects`, `AfterEncounter` | 16 | `EffectsTest`, `StoryFrameTest`, and every test that compares a `Came` |

### Oracle

`oracle-caravan.ts` builds the caravan as documents, runs `validateAdventure` over them and `startRun` over the
adventure that gives. The system is the d6 fixture with one story effect more (`d6:lure`, which names the foes it
lures) and a `createRun` that rolls nothing and hands back the world dice, so every roll recorded is a variant's.

| Rows | What |
|---|---|
| 1 | the 24 references of the caravan, in order |
| 1 | an adventure that names nothing: none |
| 1 | encounters `10`, `b`, `2` (point 5) |
| 10 | the opening by seed: the world dice's rolls, the option of each variant, the stack of `runStarted`, the events of settling it. Seeds `gate`, `oasis`, `mirage`, `well`, `wind`, `dune` give the weather's die each of its six faces |
| 3 | the variants listed cargo, weather, guard |
| 2 | no variants: only the entry, nothing rolled |
| 3 | the weather alone |
| 2 | a party of two that names one companion; the game's own party |

The tests use the references row, seeds `wind`, `gate` and `mirage`, `oasis` with the cargo first, `oasis` with no
variant, the six faces of the weather, and the party of two.

### Tests

Kernel 75, story 128 (was 114), d6 21 (was 19). Each new test is one scenario in the caravan's words; the two
tables are a die's faces and the ways two values can differ.

| File (lines) | Tests |
|---|---|
| `frame/OpeningTest.kt` (124) | `a run opens with what each variant rolled and then enters the start scene`; `another seed opens on another world`; `the variants are rolled for in the order the adventure lists them`; `an adventure whose world never differs only enters its start scene and rolls nothing`; `an adventure keeps its variants when the callers list changes`. Each compares the frames and the rolls made |
| `adventure/AdventureContentTest.kt` (32) | `an adventure names the rule systems content in the order it comes to it` |
| `adventure/AdventurePartyTest.kt` (32) | `an adventure sets out with the party it was given` |
| `scene/VariantTest.kt` | `a roll below the sum of the weights picks the option it lands in`: the weather's six faces, and the die asked once below 6 |
| `scene/EffectsTest.kt` | `effects are the same when the same things happen in the same order`; `effects differ when something else happens or in another order` |
| `frame/StoryFrameTest.kt` | `two frames of the same effects are the same frame`; `a frame of effects is told apart by what happens and not by where its goto was written`; `two waits for the same encounter with the same still to do are the same frame`; `a wait differs from one for another encounter or with something else still to do` |
| d6 `D6ContentTest.kt` | `an encounter names its foes`; `gaining luck names no content` |

Fixtures: `Caravan.kt` (135 lines: the caravan, its three variants and their options by name, `foe`, `lure`,
`worldDice`) and `Lure.kt`. Every carried story test that compares a `Came` now compares the frames themselves.

### Mutation pass

One mutant at a time in the worktree, the file restored after its build, one build at a time, `gtimeout 10m` each,
`:reroll-domain:story:jvmTest` (and `:testing:system-d6:jvmTest` for the own list). Runner `slice15/mut.py`; lists
`job2/own.py` and `job2/carried.py`; verdicts, each with the tests that kill it as the JUnit XML names them, in
`job2/own.out`, `job2/carried.out` and `job2/carried-survivors.out` (earlier passes kept as `own.first.out` and
`own.second.out`). The validator round of slice 14 is `job1/list.json` and `job1/mut.out`: 11 of 11 killed.

**Own: 93 mutants, 93 killed.**

- `Adventure.references`, 33: each of its four parts dropped; three pairs of parts swapped and the scenes put
  first; the whole list reversed, sorted, each name once; each part reversed, its first only, without its first,
  each name once; the encounters reversed with their foes kept, the foes reversed in each, one foe of each, the
  first encounter only; the NPCs, the scenes, the choices, the branches reversed; the first choice of each scene,
  the first branch of each choice. The party replaced by the game's own; the variants not copied, and dropped.
- `contentNamedBy`, 6: a system effect naming nothing; the effects reversed, the first only, the last only; one
  name of each effect; each name twice.
- `opening`, 14: the frames in the order rolled; the last variant rolled first; the entry first, missing, twice;
  no variant, the first only, without the first, without one frame; each variant rolled twice, never rolled, the
  first option whatever the roll; another scene entered.
- `Variant.rolled`, 12: below one more than the weights, below the number of options, below the heaviest; rolled
  twice; `<= 0`, `< -1`; the last that fits; the options sorted lightest first, heaviest first, read backwards;
  every weight one; always the first.
- `Effects`, 5 and `StoryFrame`, 12: no value equality (each of the three classes); the list not copied, reversed,
  each once, emptied; `Effects` allowed empty; the six ways to get a frame's goto wrong.
- d6, 4: an encounter naming nothing, its foes backwards, each foe once; `GainLuck` naming something.

**Three gaps, found by the first two passes and closed in the fixture** (the oracle was run again each time):
"each name once" lived for the offstage effects and for the NPCs, and "one name of each effect" lived, since no
name came twice in those two places and no effect named two foes. The ambush's flight now lures the scout a second
time, the porter is one more of what the guide is, and reading the sky lures two foes with one effect. The second
pass then let "the NPCs reversed" live, because guide, rival, guide reads the same backwards; the porter now stands
before the rival.

**Carried: 524 mutants, 509 killed, 12 equivalent, 3 that do not compile.** Every entry of
`slice8/mut-7b-carried.json`, `slice8/mut8.json`, `slice8/mut8-rerun.json`, `rs/M-story.json` (the restructuring
pass) and slice 14's carried list for `Adventure.kt` (478), `Reachability.kt` (16), `Variant.kt` (13),
`StoryFrame.kt` (7), `StoryEffect.kt` (7), `Effects.kt` (2) and `Npc.kt` (1) whose text still stands exactly once in
the file. `NamedBy.kt` has no entry in those lists.

- **Two more gaps, found and closed.** Five entries whose text now also matches the new `references` line lived at
  first. Three were real: the scenes without the first, without the last, and each scene's choices without the
  first. The caravan's first scene, its first choices and its last scene named nothing. The inn and "Set out" now
  lure something and the well is no longer listed last; all three are killed (`carried-survivors.out`).
- The 11 equivalent (12 as first recorded; `choices.distinct()` in `references` is not one, see the validator
  round below): `scenes.distinct()` in `references` (no scene object is listed twice by a built adventure, and two
  equal by identity are one); `findLast` for `find` over
  scenes and over encounters (a built adventure has each id once); three comparisons of ids ignoring case (a slug
  has no upper case); the NPCs reversed, sorted by attitude, and distinct by id before `associate` in `begin` (a
  map, each id once); the resources that start at 0 left out of the story (a resource the story has not heard of
  reads 0); a scene's exits without the scene itself (a loop reaches nothing new).
- The 3 that do not compile: `ResolveChoice` as a plain class under `@ConsistentCopyVisibility` (as in slices 11
  and 14), and two of the restructuring pass that name `factions` and a two-parameter `Choice.Check`, which the
  class no longer has.
- **Not run: 77** (`job2/carried-gone.json`): entries whose text no longer stands in the file as spelt. 44 of
  `Adventure.kt` are of lines later slices rewrote (the findings are now one function for each check); 18 of
  `StoryFrame.kt` and 15 of `Effects.kt` are of the public constructors this slice replaced, and their mutants are
  in the own list respelt (not copied, reversed, each once, the goto's six).
- The full carried list ran before the last change to the caravan; after it only the 15 that had lived were run
  again. That change adds names to a test fixture and touches no main code.

Not mutated: the kernel's two interface members and `Npc.statsId` (declarations; their reader `references` is);
the generated `equals` beyond removing `data`; the lists carried for files this slice did not change.

### Owed to later slices

| Slice | What |
|---|---|
| 16 | `Stacked.Story(frame)` compares by the frames' equality built here. |
| 17 (built, 24) | `Game.opening`: the companions from `Adventure.party`, then the system's setup, then `Adventure.opening(world dice)`, pushed last first. |
| 26 | `Adventure.references` to `Library.of` as `named`; whether a refused adventure's references are still checked; `Party`'s refusals as issues. |

### For the D&D track, when it merges this

- `Encounter` and `SystemEffect` each have `val references: List<ContentId>`: every implementer under `plugins/dnd`
  must say what content it names (an encounter its monsters; an effect what its arguments name), or an empty list.
  The compiler finds each one.
- `kernel.encounter` now reads `kernel.content`.
- An NPC's `statsId` is a `ContentId` of the system's content, held to the adventure plugin's requirements like any
  reference.
- Nothing else of the seam changed.

### Slice 15, validator round

Behaviour matched the old engine everywhere; two mutants lived for want of a fixture that says a thing twice. Test
sources and this plan only.

1. `references.distinct()` on a system effect's names (`NamedBy.kt`) lived: no lure of the caravan named a foe
   twice. The check "Read the sky" now lures the hawk, the jackal and the hawk again. The old engine lists a name
   as often as it is written (`oracle-caravan.ts`, rerun).
2. `offstage().distinct()` in `Adventure.references` lived: since `Effects` has value equality, two ends of one
   encounter that do the same thing are equal pairs. The wolves now lure the same pup when beaten and when fled,
   and the old engine lists it twice.
3. d6's own `an encounter names its foes` read wolf, bandit, wolf, the same backwards. It is wolf, bandit, bandit,
   and `foes.reversed()` in `D6Encounter` dies in the d6 module.
4. `scene.choices.distinct()` in `references` was recorded as equivalent and is not: a scene may list the same
   choice twice with no id, and the old engine then names what it names twice. The caravan's inn now lists its
   one way on twice, and the mutant dies.
5. The caravan's names, from the old engine, 28 where there were 24: `pup`, `pup` after the bandits' two; `cat`
   twice; `hawk` once more after the jackal. No opening changed: the ten seeds, the three orders and the parties
   give the rolls and frames they gave.
6. Rule 9 and rule 7: `OpeningTest.another seed opens on another world` and
   `VariantTest.a roll below the sum of the weights picks the option it lands in` declare their dice under Given;
   six lines over 120 characters are wrapped; a comment in `ResolveCheckTest` and two in `settings.gradle.kts` no
   longer speak of the port.

Recorded for later, and in 14.4:

- Slice 17: the world dice are drawn for the companions, then by the system's setup, then by the variants. After
  a variant's goto enters a scene the director can fire a beat before the next variant's frame runs.
- Slice 26: a part that throws at construction stops `Adventure.of` from reporting the other findings in the same
  go, which the old engine does. A default `Party()` would let it carry on.
- D&D track: frame equality is only as good as each `SystemEffect`'s own `equals`, so implementers need value
  equality.
- "Resources that start at 0 left out of the story" is equivalent only until something lists a story's resources.
- `hashCode` of `Effects` and of the frames is untested because nothing hashes them yet.

## 22. Test rework (rule 9)

Rule 9 asks that a test read as a scenario in the domain's words and that a generated table of cases is no
substitute. The tables of the library and of the selection were rewritten by hand as scenarios, one behaviour each,
in files by behaviour. Test sources only: no main code and no behaviour changed.

The world the kernel's tests play in is invented, since the kernel names no rule system: the `bestiary` is the base
rules pack, with monsters (`bestiary:monster/goblin`, a wolf, a bear) and the items they carry (a club); the
`expansion`, the `armoury`, the `homebrew` and the `wilderness` are further rules packs; `the-mill` and `the-ford`
are adventures. The rule systems are still `coins`, `tiles`, `cards` and `runes`.

Every expected value is the old engine's: each scenario was run through `scanPlugins` and `loadRun` with the names
it has now (`rework/oracle-library.ts` and `rework/oracle-selection.ts` in the session's scratchpad, made from the
slices' oracles), and the Kotlin tests passed against those answers unchanged.

The acceptance test was the planted defects: every mutant the slices and their validators recorded as killed is
still killed, one at a time in a clone.

### The library

| | Before | After |
|---|---|---|
| Files | `LibraryTest.kt` 2,349 lines, `Card.kt` 17, `Packs.kt` 56 | nine test files of 88 to 345 lines (1,711 in all), `Entry.kt` 16, `Packs.kt` 101 |
| Tests | 9, holding 115 generated cases | 87, holding 97 scenarios (five tests hold one behaviour first, in the middle and last) |
| Implementer's 80 mutants (section 19) | 78 killed, 2 equivalent | 78 killed, 2 equivalent |
| Validator's 63 of `Library.kt`, first round | 59 killed, 3 lived, 1 does not compile | 60 killed, 2 lived (the implementer's two equivalents again), 1 does not compile |
| Validator's 8, second round | 6 killed, 2 lived | 8 killed |
| The three `reach` mutants of the fix round | 3 killed | 3 killed |

- `LibraryTest` (5): what a library holds, a pack left out of the run, and the two shaped like the fixture packs
  (`an adventure on expanded rules plays the expansions entries in place of the ones they replace`,
  `an adventure on the base rules alone plays them as they are`).
- `LibraryDeclaredEntriesTest` (15): `NotOwn` and `DeclaredTwice`, each alone, wherever listed, several in order,
  pack by pack as they load, and which copy is read.
- `LibraryReplacementTest` (7): what plays under an id; a replaced entry's references unchecked
  (`what a replaced entry refers to is not held to anything`); a reference held to the pack of the id as written
  (`a pack may refer to an entry that a pack it does not require replaced`).
- `LibraryReplacementRulesTest` (17): `ReplacesUnknown`, `ReplacesUnrequired`, `ReplacesAnotherKind` and
  `AlreadyReplaced`, each alone and by position, and which is asked before which.
- `LibraryReferencesTest` (12) and `LibraryAdventureNamesTest` (9): `UnknownReference` and `ReferenceUnrequired`,
  from an entry and from what a pack names besides.
- `LibraryRingTest` (10): `ReplacementCycle` where something leads into a ring, and only there
  (`an entry that would replace one of a ring is the only place the ring is found`, added with #246).
- `LibraryLoneRingTest` (10, #246): rings nothing leads into, each entry found in itself after all else: an entry
  that replaces itself, rings of two and three in the order listed, what a ring's entries refer to unchecked, the
  pack that declares it, beside a chain that holds, a replaced entry's reference into a ring and its would-be
  replacement of one of a ring leading nowhere, since only an entry that plays leads into a ring, beside a ring led
  into, and after what is referred to and named.
  Expected values hand-written (open question 6 of 14.7). Its first four were `LibraryRingTest`'s, which pinned the
  old silence.

  Mutants of #246's change (`rings/mut.py` in the session's scratchpad, verdicts in `rings/verdicts*.out`): **14, all
  killed**. Dropping the last step, finding every ring whether led into or not, not marking a ring led into by a
  reference, by what an entry would replace, or by what a plugin names, marking only the entry touched and not its
  whole ring (by a reference, and by what an entry would replace), a ring walked without the entry it starts from,
  `from` null, the plugin of the run's first pack, the ring's entries in its own order rather than as read, and the
  step before what plugins name. What would replace one of a ring lived until
  `an entry that would replace one of a ring is the only place the ring is found` was added, since every earlier test
  of it also referred into the ring. The validator's round added the two routes through a replaced entry, which
  none of the first twelve touched and which lived: a replaced entry's references marking a ring led into (M19), which
  lets a ring vanish without a word, and what a replaced entry would replace doing so (M18), under which
  `AlreadyReplaced` still names the ring's member, so only the findings for each of its entries are lost. They are
  killed by
  `a replaced entry that refers into a ring does not lead into it` and
  `a replaced entry that would replace one of a ring does not lead into it` alone. The `mapNotNull` that builds a
  library now never drops an id, since a ring is always found; a plain `map` is an equivalent mutant, kept so a later
  edit cannot build a library with a ring in it.
- `LibraryReachTest` (5): the second and third requirement and what each requires.
- `LibrarySeveralFindingsTest` (4): one of every finding at once, and the order of packs and of entries.

Left out on purpose, with what still pins the behaviour: an entry replacing one of its own pack declared before it
(the chain in one pack); a requirement two levels down for a replacement, a reference and a name (the reach tests);
the reference and the name to an entry declared under another's id (the replacement of one); a name of an adventure
that names nothing; an entry of a ring replaced again without references (the one with references).

Three scenarios had to be respelt after the first mutation run: with packs named for what they are, three orders
"as the packs load" fell together with the order of their ids, and the declaring pass sorted by id lived. The mill
now requires the wilderness, which loads first and sorts last, and the ford requires the mill
(`entries under the id of another pack are found pack by pack in the order they load`,
`ids declared twice are found pack by pack in the order they load`,
`what adventures name is found pack by pack in the order they load`). Three recorded mutants no longer matched the
source as spelt (`Result.Refused(findings)` is now `Result.Refused(findings.toList())`) and were run respelt.
The two reach mutants that had lived in the validator's second round are killed by `LibraryReachTest`, as they have
been since slice 14.

A library is no longer compared as `Seen` by an entry's name: `Entry` has no name, and a test compares the entry
that plays (`playing(ids)`) or the findings (`findings()`).

### The selection

| | Before | After |
|---|---|---|
| Files | `SelectionTest.kt` 1,743 lines, `Plugins.kt` 66 | eight test files of 81 to 283 lines (1,311 in all), `Plugins.kt` 62 |
| Tests | 8, holding 123 generated cases | 69, holding 96 scenarios (ten tests hold one behaviour over a range: a version's or an SDK's edges, or a position) |
| Implementer's 61 mutants (section 18) | 61 killed | 55 killed; 4 are of code that is gone (the refusal of two plugins with one id, which `InstalledTwice` replaced, and the copy of `SeveralSystems`' list); 1 does not compile as spelt and its respelling in the same list is killed; 1 is of d6's own module and was not run |
| Validator's 70, first round | 67 killed, 3 lived | 64 killed, 3 of code that is gone, the same 3 lived |
| Validator's 5, second round | 4 killed, 1 lived | 4 killed, the same 1 lived |
| The 15 of the fix round in the kernel (`InstalledTwice`, `Version`) | 15 killed | 15 killed |

- `SelectionOrderTest` (8): the load order, with the two shaped like the fixture packs
  (`an adventure on expanded rules loads the base rules then the expansion then itself`,
  `a run loads nothing that the plugin asked for does not require`).
- `SelectionMissingTest` (8), `SelectionCycleTest` (8): `Missing` and `Cycle`.
- `SelectionVersionTest` (10): `RequirementNotMet`. The edges of a range are one table
  (`a required plugin is refused in a version outside the range and taken in one inside it`), as are an SDK's
  (`SelectionSdkTest`, 4) and a rule system's version (`SelectionSystemTest`, 12, with `SeveralSystems`,
  `UnknownSystem` and `SystemNotMet`).
- `SelectionSeveralFindingsTest` (5): every kind of finding at once, three ways.
- `SelectionInstalledTwiceTest` (14): `InstalledTwice`.

Left out on purpose, with what still pins the behaviour: a chain installed the other way round and its last
plugin run alone (the order tests install every plugin before or after what requires it); a later requirement that
needs an earlier one (the diamond); a plugin missed by two others side by side (below and beside); rule systems
named in order of load (the three listed by id); which of two copies loads, five further ways (the range, and one
second copy that differs in everything else).

One scenario came back after the mutation run: a ring between the first and the last of three requirements
(`a ring between the first and the last of three requirements is found once`), without which "a plugin that has
loaded is not visited again" held only for plugins that require nothing. Six recorded mutants no longer matched the
source as spelt (`Refused(findings)` and `Selected(order, system)` now copy their lists; `SeveralSystems.of` is the
constructor) and were run respelt. The validator's lists name its own clone, and were pointed at the clone used
here.

A selection is no longer compared as `Seen`: a test reads `loaded()`, `ruleSystem()` or `findings()` of
`runOf(requested, installed, systems)`.

### The other test files, audited

Every other test file under `domain` and `testing` was held to rule 9. One was reworked; the rest wait, largest
first, with the verdict each got. Files not listed are under 150 lines of scenario tests with no table.

| File | Lines | Verdict | Why |
|---|---|---|---|
| story `AfterEncounterTest` | 387, now 291 | reworked | One test held 240 generated rows, every encounter by every rest by every story. Now 17 scenarios from the ford: a win, a defeat, a flight, each with and without a plan of the adventure's. |
| story `AdventureTest` | 727, now four files of 132 to 255 | reworked (split) | Thirteen scenario tests that read well, in one file twice too long, and `finds everything wrong at once in the order it looks` is 120 lines. Split by behaviour: unknown names, flags and what only the rule system knows, the order of listing, what is kept from the caller. |
| story `RunFrameTest` | 443, now four files of 113 to 304 | reworked | `ROWS` (every effect by three stories) and `TRAILS` are generated tables under two tests. The other six are scenarios. |
| story `PlaythroughTest` | 366, now two files of 146 and 249 | reworked | Three tests over five maps of turns, 160 lines of them generated. A playthrough is a script, so its turns may stay a list, but each trail should be a test of its own with the trail beside it. |
| story `ResolveCheckTest` | 366, now 256 | reworked | `CHECKED`: 41 generated rows of answer by story by seed under one test. The other four are scenarios. |
| story `StartEncounterTest` | 284, now two files of 135 and 224 | reworked | `STARTED`: rows of encounter by story by luck with four flags, read by three tests. |
| story `PartyTest` | 235 | table justified, to trim | `DRAWN` is one behaviour over seeds and party sizes, and a seed's rolls can only be pinned by rows. 110 lines of it is more than the defects need. |
| story `ResolveChoiceTest` | 154 | table justified | An answer by id or by place over the gatehouse's choices, with named results, but each is tried in three stories, which could be one. |
| story `StoryStateTest` | 307 | fine | Six scenarios. One list of events folded onto two stories is one behaviour over the kinds of event. |
| story `ReachabilityTest` | 303 | table justified | Seventeen ways into a scene is one behaviour over the kinds of way. |
| story `OfferTest` | 294 | fine | Scenarios at the gatehouse with named options. |
| story `OutcomeCoverageTest`, `ConditionTest`, `DuplicateIdsTest`, `StoryFrameTest`, `SceneTest`, `OpeningTest` | 124 to 234 | fine | Scenarios. (Judged from their outlines, not read line by line.) |
| story `DirectorTest` | 126 | table justified | One behaviour over a die's faces and the beats' weights. |
| kernel `GameSystemTest` | 261 | fine | Six scenarios on a coin. |
| kernel `VersionTest` | 153 | table justified | A version's and a range's edges. |
| kernel `SystemSettingTest`, `SystemDefinitionTest`, `DiceTest`, `DecisionTest`, `OutcomesTest` | 102 to 142 | fine | Scenarios; `DiceTest` holds a seed's sequence, which is a table by nature. (Outlines only.) |
| d6 `D6SystemTest` | 436 | fine, long | Sixteen scenarios. Over a few hundred lines; split when next touched. |

`AfterEncounterTest`: every expected value is a row of the table it replaces, carried over. Mutation: the 30
recorded mutants of `AfterEncounter.kt` that still stand in the file as spelt (slice 8's and slice 14's lists) and
the four the records show killed by this test alone, respelt in full, are all killed, 33 of the 34 by
`AfterEncounterTest` itself.


### The story's five

The five story files the audit left were reworked one commit each, in the audit's order. Test sources only.

The planted defects, for all five: every list the slices and their validators recorded (slices 7 to 15 and
validators 8, 10, 11, 14 and 15) was carried to the source as it stands, 1,850 mutants that still apply as spelt
once doubles are dropped, 1,095 of them of the story's `adventure` and `frame` packages. Each is run one at a time
in a clone at the commit before these reworks (`:reroll-domain:story:jvmTest`, the killing tests read from the JUnit XML).
A mutant that a test no rework touched kills is killed still, so the ones run again are those killed before only by
tests of the five files, each one at a time in a second clone on the tree with all five reworked. Lists, runner
and verdicts are in the session's scratchpad under `rework2/` (`collect.py`, `run.py`, `before.jsonl`,
`after.jsonl`).

#### `AdventureTest`

| | Before | After |
|---|---|---|
| Files | `AdventureTest.kt` 727 lines | `AdventureTest.kt` 185, `AdventureUnknownNamesTest.kt` 247, `AdventureFindingsOrderTest.kt` 255, `AdventureKeepsItsPartsTest.kt` 132, `UnknownNames.kt` 29 |
| Tests | 13 | 13, each as it was |
| The 643 mutants of `Adventure.kt`, `NamedBy.kt`, `Reachability.kt` and `OutcomeCoverage.kt` | 626 killed, 14 alive, 3 do not compile; 453 killed by a test of `AdventureTest`, 157 by it alone | the 175 killed only by tests of the five files: 175 killed |

A split and nothing else: no test changed but for four comments that spoke of rows.

- `AdventureTest` (3): what is built (`no resource starts below nothing`,
  `an adventure that names only what it declares is built`, `each fixture adventure is built`).
- `AdventureUnknownNamesTest` (5): a name looked up among its own kind, and what is looked up nowhere
  (`a name of another kind is unknown`, `a flag is never declared`).
- `AdventureFindingsOrderTest` (3): several findings and their order
  (`finds everything wrong at once in the order it looks`, `a part listed twice is checked twice`).
- `AdventureKeepsItsPartsTest` (2): the adventure's own copies.
- `UnknownNames.kt`: `aScene("x1") from HALL`, the helpers the three files of findings share.

The 14 alive before were alive before this work; they were not run again.

#### `RunFrameTest`

| | Before | After |
|---|---|---|
| Files | `RunFrameTest.kt` 443 lines | `RunFrameTest.kt` 113, `ApplyEffectsTest.kt` 282, `ApplyEffectsClockTest.kt` 167, `ApplyEffectsInOrderTest.kt` 304, `AtTheManor.kt` 35, `fixtures/Luck.kt` 12 |
| Tests | 8, two of them over 61 generated rows (`ROWS`) and one over 21 trails (`TRAILS`) | 47: 15 of one effect and 10 of a clock advanced, where the rows were; 19 of the trails, one each (one holds two, the same clocks moved in either order); 3 as they were |
| | The 173 mutants of `RunFrame.kt`, `ApplyEffects.kt`, `StoryFrame.kt` and `StoryResult.kt` | 165 killed, 3 alive, 5 do not compile; 143 killed by a test of `RunFrameTest`, 50 by it alone | the 82 killed only by tests of the five files: 82 killed | |

- `ApplyEffectsTest` (15): one effect at the manor, by kind: a flag, an attitude, a resource, a secret, the rule
  system's own, a goto, and what waits behind it (`a resource cannot fall below nothing`,
  `a secret with no clue in the scene is revealed by its first clue`, `the story being over stops no effect`).
- `ApplyEffectsClockTest` (10): a clock advanced and the thresholds it sets off
  (`a clock sets off only the thresholds past where it stood`,
  `what a threshold sets off waits behind what was still to happen`).
- `ApplyEffectsInOrderTest` (19): the 21 trails, each a test of its own
  (`the goto of a threshold overrules the one still waiting`,
  `a threshold that moves another clock sets off that clocks thresholds in turn`).
- `RunFrameTest` (3): an entry, and what the story hands the rule system, as they were.
- `AtTheManor.kt`: `atTheManor(story, effects)` for the first effect and `playedAtTheManor(story, effects)` until
  nothing waits; `happened(…)`, `theSystemSaid(…)` and `leaving` spell an expected result. `Luck.kt`: `gainLuck`
  and `luckChanged`, which three test files each had a copy of.

Every expected value is a row of `ROWS` or `TRAILS`, carried over. Of the 61 rows 55 are kept, the 6 at the ended
story as one table (`the story being over stops no effect`); the 6 left out repeat a kept row's effect from another
story or by another amount, and three of them are kept with an effect after them. Of the 61 rows run again with an
effect after them, 7 are kept: one of each kind of effect, and one whose clock sets off a threshold. All 21 trails
are kept. The tables that remain are a range of one behaviour: the
amounts an attitude or a resource moves by, the steps of a clock, the scene a clue is for, the kinds of effect.

#### `PlaythroughTest`

| | Before | After |
|---|---|---|
| Files | `PlaythroughTest.kt` 366 lines | `PlaythroughTest.kt` 146, `PlaythroughFightsTest.kt` 249, `AtTheFord.kt` 74 |
| Tests | 3, each over all eight trails through five maps (`TRAILS`, `TURNS`, `ASKED`, `STARTED`, `CHECKS`) | 8, one for each trail, with its turns, what the die was asked, and each encounter and check handed over beside it |
| | The 452 mutants of the `frame` package | 439 killed, 5 alive, 8 do not compile; 291 killed by a test of `PlaythroughTest`, 1 by it alone | the 177 killed only by tests of the five files: 177 killed | |

- `PlaythroughTest` (3): checks, beats and the road
  (`a story cut to two beats on the way in goes on through a won fight and a wade to the road`,
  `two missed wades bring the flood up until the late beat can fire`).
- `PlaythroughFightsTest` (5): fights won, lost and fled
  (`a party beaten by the wolves and then by the keeper is left with no way on`,
  `a flight with nothing planned comes back into the scene where the director has its turn again`).
- `AtTheFord.kt`: a `Trail` (where it starts, the player's luck, how checks come out and fights end, the dice, the
  answers), `played(trail)`, and `Played`, which a test compares whole.

Every turn, count, option and check is the one the maps held for the trail, carried over; nothing was left out.

#### `ResolveCheckTest`

| | Before | After |
|---|---|---|
| Files | `ResolveCheckTest.kt` 366 lines | `ResolveCheckTest.kt` 256 |
| Tests | 5, one of them over 41 generated rows (`CHECKED`: answer by story by seed) | 8: the one is four, each a table of three or four rows; the other four as they were |
| | The 45 mutants of `ResolveChoice.kt` | 45 killed; 27 by a test of `ResolveCheckTest`, none by it alone | the 22 killed only by tests of the five files: 22 killed | |

The four: `a check is rolled by the rule system and the result named for its outcome waits` (the wade hit, mixed
and missed), `a result named for a group waits for every outcome in the group with its goto last` (the leap),
`the same roll comes out by the risk of the check each choice holds` and
`where the story stands changes nothing of how a check is resolved`. Each expected value is a row of `CHECKED`,
carried over: 11 of the 40 rows are kept (the audit counted 41), two of them in two tests. The 29 left out are the
seeds that roll what a kept seed rolls (`ford-1`, `ford-2`, `ford-5` and `ford-7`, which miss or come out mixed as
`ford-0` and `ford-3` do) and every seed but one from each story that is not the bank.

#### `StartEncounterTest`

| | Before | After |
|---|---|---|
| Files | `StartEncounterTest.kt` 284 lines | `StartEncounterTest.kt` 224, `StartEncounterOptionsTest.kt` 135 |
| Tests | 7, three of them over 37 generated rows (`STARTED`: encounter by story by luck, with four flags) | 15: the three are eleven; the other four as they were |
| | The 73 mutants of `StartEncounter.kt` | 72 killed, 1 alive; all 72 by a test of `StartEncounterTest`, 17 by it alone | the 72: 72 killed | |

- `StartEncounterOptionsTest` (6): what the rule system is told
  (`the party cannot flee an encounter with no flight planned where no choice is left to come back to`,
  `a choice only the players luck opens is a way back`,
  `a flight the adventure planned can be taken wherever the story stands and wins no stand-off`).
- `StartEncounterTest` (9): whether the story waits for the end, and what the choice still had to do
  (`the story waits for an end the adventure planned`,
  `what the choice still had to do waits for nothing where the story has no say in the end`), then the four kept.

Every expected value is a row of `STARTED`, carried over: what the system is told from 19 of the 37 rows, the wait
from 8, and what was still to happen from 4.

#### `AfterEncounterTest`, the goto that wins

`of the gotos of the choice and of the victory one is made` had both gotos lead to the camp, so nothing in it said
which one is made. The choice now still had to go on to the road, and the keeper beaten leads to the camp
(`of the gotos of the choice and of the victory the victorys is made`). The expected value is the old engine's: the
ford's `story:afterEncounter` for the keeper from the story that has won, with a goto to the road and one flag
still to do, gives one frame of the flag, the victory's flag and gold, and the goto to the camp
(`rework2/oracle/oracle-goto.ts`, slice 8's oracle with that row added). The mutant that lets the choice's goto
land last (`frame.effects` without its gotos, then the victory's effects, then the choice's gotos) was killed
before only by three playthroughs and is now killed by this test too.

#### All five together

Of the 1,850 mutants, the story's tests killed 1,687 before; 135 were alive (110 of them of the kernel and of d6,
whose own modules' tests were not run here) and 28 do not compile. 417 were killed only
by tests of the five files: 175 of the adventure's files, 177 of the frames' and 65 of what the frames read
(`Clock.kt` 24, `Choice.kt` 10, d6's `D6System.kt` 10, `Secret.kt` 9, the kernel's `SystemResult.kt`,
`Encounter.kt` and `Occurrence.kt` 11, `ChooseCost.kt` 1). All 417 are killed on the tree with the five reworked,
and no scenario had to be added after a run. The second run was made once, on that last tree, not on each commit's
own.

Not done: `PartyTest`'s seed table is not trimmed and `D6SystemTest` is not split.

## 23. Slice 16 in detail

The game, its state, its events and the fold: a new module, `domain/run`, package `run.state`, with value equality
for `Decision`, `Next.Ask`, `StoryState` and the scene's resume, so a run's state compares by value (14.1). One
oracle, `slice16/oracle-fold.ts` (output `oracle-fold.out`, 21 cases; the first commit said 22, which was wrong: it
had 18), which runs the old engine's `applyEvent` with
the d6 fixture system, one event or a sequence at a time, from a run on the ferry, and prints the state after and
every state and event the fold hands the system's `applyEvent`. Scratchpad:
`/private/tmp/claude-501/s/054136619899/scratchpad/slice16/`.

### What was built

```kotlin
// run.state
class Game<S, C, N, F, E, P, V, R>(private val system: GameSystem<S, C, N, F, E, P, V, R>) {
    fun apply(state: GameState<S, F, R, E>, happened: Happened<S, F, R, E, V>): GameState<S, F, R, E>
}
@ConsistentCopyVisibility data class GameState<out S, out F, out R, out E> private constructor(
    val dice: RngState, val stack: List<Stacked<F, R, E>>, val story: StoryState, val system: S)
                             // GameState(dice, stack, story, system) is the companion's invoke, which copies the stack
sealed interface Stacked<out F, out R, out E> { Story(frame: StoryFrame<E>); System(frame: F); Waiting(decision: Decision<F, R>) }
sealed interface RunEvent<out S, out F, out R, out E> { RunStarted(state); DiceRolled(dice: RngState); FramePushed(frame: Stacked<F, R, E>); FramePopped }
sealed interface Happened<out S, out F, out R, out E, out V> { OfRun(event: RunEvent); OfStory(event: StoryEvent); OfSystem(occurrence: Occurrence<V>) }

// kernel.decision
@ConsistentCopyVisibility data class Decision<out F, out R> private constructor(id, actor, prompt, options, resume)
                             // Decision(…) is the companion's invoke, which copies the options
data class Next.Ask<out F, out R>(val decision: Decision<F, R>)

// story
@ConsistentCopyVisibility data class StoryState private constructor(…)   // the hand-written private copy is gone
internal data class StoryDecision.Asked.OnOffer(scene: Scene.Id, options: List<Option.Id>) : Resume<StoryFrame.ResolveChoice>
```

- **The fold.** `Game.apply` is one exhaustive `when` over the three families, with no `else`:
  - the run's own: `RunStarted` gives the state it holds, whatever stood before; `DiceRolled` moves the play dice to
    where they stopped; `FramePushed` puts the frame on top (the stack's last); `FramePopped` takes the top one off,
    and leaves an empty stack empty, as the old engine does;
  - the story's: `StoryState.apply`;
  - the system's: `Own` goes to `system.applyEvent` with the system's state; `Told(EncounterEnded)` goes to the
    story's `apply(EncounterEnded)`; `Told(ActorDefeated)`, `Told(EncounterStarted)` and `Told(GmOpportunity)`
    change nothing.
- **Equality.** `GameState` and `Stacked` are data classes. What they hold compares by value too: `StoryState` (now
  a data class; its private constructor makes the generated `copy` private, which replaces the hand-written one),
  `Decision` (a data class whose constructor is private and whose companion's `invoke` copies the options, so no
  call site changed and `copy` cannot skip the checks), the story's frames (slice 15), and d6's state, frames and
  resume (already data classes).
- **The scene's resume** is `StoryDecision.Asked.OnOffer(scene, options)`, an internal data class, where it was a
  lambda: the story is asked again from where it stands, and slices 19 and 22 compare the decision pending, which is
  most often the scene's. Its refusal is the lambda's, word for word. It keeps the list it is handed without a copy:
  it is internal and `offer` is its only maker, which hands it a list made for it there.

Packages: `run.state` reads the kernel's `check`, `decision`, `dice`, `encounter`, `event`, `frame` and `system`, and
the story's `frame` and `state`. It is the module's only package.

### Where the plan and the TS disagreed or the plan was open, and what was decided

1. **`Game` holds the system only.** The plan writes `Game(system, adventure)`; nothing in this slice reads the
   adventure (rule 5). It joins in slice 17, whose opening reads it (14.4).
2. **`DiceRolled(dice)` has no `rolls`.** The fold reads only where the dice stopped; the rolls are read first by
   slice 18's trace (14.4).
3. **`Happened` is `OfRun`, `OfStory` and `OfSystem(occurrence)`**, three families where the plan listed four: the
   system's `Told` and `Own` are the kernel's `Occurrence`, held as it came (slice 10's note).
4. **`RunEvent` and `Happened` compare by identity.** Nothing compares an event in this slice. Slice 18's trace test
   is the first, and makes them data classes (14.4). `FramePopped` is a `data object`, as the kernel's
   `GmOpportunity` is.
5. **`StoryState` gets value equality here.** The plan has `GameState` compare by value (14.1) and does not say where
   the story's equality comes from; without it two runs that stand in the same place would differ by the identity
   of their stories.
6. **The scene's resume becomes a data class** (17's validator note), not "scene decisions are never compared":
   slices 19 and 22 do compare them.
7. **A fold of one event cannot fold one out of its place.** The plan's first test of the fold folds a result
   interleaving `Own` and `Told` (own, told, own, told and told, own, told). With `apply` taking one event, the order
   is the caller's; what the test pins is that each `Own` reaches the system with the state the one before it left
   (the fake records `{player: 1}`, `{player: 3}`, `{player: 3, ash: -1}`), that `Told(EncounterEnded)` reaches the
   story (the flight told last is kept, not the victory told first), and that the other tellings change nothing.
   Luck adds, so the system's state alone could not show an order. The order of a result's events is pinned by
   slice 18, whose `settle` folds them (14.4).
8. **The package is `run.state` and holds `Game` too**, as the plan says; `Game` will gain the opening (17) and the
   turn (18 to 20), each in a package of its own that reads this one.

### Deliberate differences from the TS

- **A narrative event is not handed to the system's `applyEvent`** (slice 10, section 16). The old engine hands
  every narrative event to the system too (`oracle-fold.out`: `encounterEnded`, `gmOpportunity`, `actorDefeated`
  each reach d6's `applyEvent`, which gives back the state it was handed).
- **An encounter's end always says how it ended.** The old engine reads an end with no outcome as a victory; the
  kernel's `EncounterEnded` has no such end (slice 8).
- Not ported: `rng.world` (only in saves from before the old engine's #220), `partyIds` and `companions` (no reader
  before the UI's party view; Later), `restTaken` (S10).

### Rule 5: readers

| Member | Reader in main code | Behaviour test now |
|---|---|---|
| `Game.apply`, `GameState`, `Stacked`, `RunEvent`, `Happened` | 17 (the opening's `RunStarted`), 18 (`settle`), 21 (`fold`) | `GameRunEventsTest`, `GameStoryEventsTest`, `GameSystemEventsTest`, `GameStateTest` |
| equality of `GameState`, `Stacked`, `StoryState`, `Decision` | 22, 30 (21 compares them in tests only, section 28) | `a run differs from one that stands anywhere else` (`GameStateTest`, since the validator round: the fold's tests only ever assert equal states, so an equality that ignored a part passed them); `a run waiting on a decision is the same as one waiting on the same question`; `DecisionEqualityTest`; `StoryStateEqualityTest` |
| equality of `Next.Ask` | 18 (`settle` reads `next`) | `asking for the same decision twice is the same ask` |
| `StoryDecision.Asked.OnOffer` | `offer` | `OfferTest` (its refusal), `OfferAgainTest` (its equality) |

### Oracle

`oracle-fold.ts` builds a run on the ferry the way the old engine holds one (the play dice at `crossing:play`, the
ferry's entry under a round against two rats, the story at the ferry with the ferryman at 1 and two coins, the
player's luck 1) and folds into it: a start, a roll, two pushes onto one frame and onto two (one pushed the same as
the round already waiting), a pop of four where the ferry's entry and the round each wait twice, of three and of
none, a scene entered and the ferry entered again, a flag set, the player's luck and a companion's from none, each
end of an encounter (and one after another), each other telling, the interleaved result, and the tellings of a system
with no events of its own. Each expected value of the run's tests is a row of it, in the Kotlin crossing's words.
Rows no test reads: the first push and the pop of three (their stacks hold no frame twice), the shore entered, the
flag set, luck from none, an end after another. The expected stories are built with `StoryState.apply`, the call the
fold hands a story's event and an encounter's end to: a story can be built no other way, its `apply` is held to the
old engine by the story's own tests, and what the run's tests pin is that the fold hands each event on, once, and
keeps the rest of the run as it was.

### Tests

Kernel 217 (was 214), story 201 (was 198), run 14 (new), d6 21.

| File (lines) | Tests |
|---|---|
| run `state/GameRunEventsTest.kt` (120) | `a run that starts stands where it started`; `rolled dice leave the play dice where the roll stopped and nothing else changed`; `frames pushed wait on top of what was waiting in the order they were pushed`; `a frame popped takes off only what was waiting on top`; `a frame popped when nothing waits leaves nothing waiting`; `a run waiting on a decision is the same as one waiting on the same question` |
| run `state/GameStoryEventsTest.kt` (40) | `what happens to the story moves the story on and nothing else`; `what happens to the story is not handed to the rule system` (deleted in the validator round) |
| run `state/GameSystemEventsTest.kt` (143) | `the rule systems own event is folded by the rule system into its own state`; `the story keeps how an encounter ended` (each of the three ends); `nothing else the rule system tells of changes the run`; `what the rule system tells of and its own events are each folded where they come`; `a rule system with no events of its own is never handed one to fold` (renamed in the validator round, its fold count dropped) |
| run `state/GameStateTest.kt` (26) | `a run keeps what it waits on when the callers list changes` |
| kernel `decision/DecisionEqualityTest.kt` (65) | `two decisions that ask the same of the same actor are the same decision`; `a decision differs from one that asks anything else or of anyone else` (id, actor, prompt, options reversed, one fewer, resume); `asking for the same decision twice is the same ask` |
| story `state/StoryStateEqualityTest.kt` (50) | `two stories the same things happened to are the same story`; `a story differs from one where anything else happened` |
| story `frame/OfferAgainTest.kt` (28) | `a story asked twice from where it stands offers the same decision` |

Fixtures: `run/fixtures/Crossing.kt` (the crossing, a ferry to the shore; `aRunOnTheFerry` with each part
overridable; `theRatsCost`, d6's cost decision built anew each call), `WatchedSystem.kt` (the d6 system recording
each state and event handed to `applyEvent`), `Narrator.kt` (a system whose every class but its state is `Nothing`,
counting the folds it is asked for); kernel `decision/Turn.kt` (a resume with value equality). Every stack in a test
holds at least two frames of two kinds, so a stack reversed, cut short or deduplicated is seen.

### Mutation pass

One mutant at a time in a copy of `kotlin/` under the scratchpad (`slice16/clone`), never in the worktree, one build
at a time, `nice -n 15 gtimeout 10m` each, the tests of the mutated module and of every module above it. Runner
`slice16/mut.py`, list `muts.py` (`muts.json`), verdicts with the tests that kill each as the JUnit XML names them in
`mut.out` and `mut-rerun.out`.

**46 mutants, 46 killed, none equivalent, none that do not compile.** 34 are of the new module, 12 of the kernel's
and the story's code this slice changed.

- `Game.apply`, 27: a start that keeps the old state; a roll ignored, or one that also pops; a push at the bottom,
  twice, or not at all; a pop of the first, of all, of none, of two, and one that throws on an empty stack; the
  story's event dropped, folded twice, or clearing the stack; the system's own event dropped, folded twice, or
  clearing the stack; an encounter's end ignored, always a victory, or clearing the stack; another telling that
  clears the stack or moves the story; a push that keeps each frame once, or drops what equals the frame pushed; a
  pop that keeps each frame once, after or before, or takes every frame equal to the top. Each is killed by the test
  of its family (`GameRunEventsTest`, `GameStoryEventsTest`, `GameSystemEventsTest`).
- `GameState`, 4: the stack not copied, reversed, each once; not a data class. `Stacked`, 3: each case not a data
  class (`Waiting` only by `a run waiting on a decision is the same as one waiting on the same question`).
- `Decision`, 5 and `Next`, 1: not a data class; the options not copied, reversed; the duplicate check gone; any
  answer accepted; `Ask` not a data class.
- `StoryState`, 2: equal only to itself; equal to any story.
- The scene's resume, 4: not a data class (killed only by `OfferAgainTest`); refusing nothing; holding one choice
  fewer; holding every choice of the scene.

**Two gaps, found and closed.** "The stack kept each once" lived, since no stack in a test held a frame twice.
`GameStateTest` now hands over two rounds against a rat between the ferry's entry and the shore's; the three
mutants of the copy were run again and are killed (`mut-rerun.out`). The same held for the fold (found in a review
probe before hand-back): the push test now pushes a round the same as the one waiting, and the pop test pops from
four where the ferry's entry and the round each wait twice, the round on top (both new oracle rows). The five
mutants of `muts2.json` and the eight earlier ones of push and pop were run on that tree and are killed
(`mut2.out`, `mut-rerun2.out`, `mut-rerun3.out`; "takes every frame equal to the top" lived on the first try, with
the shore's entry on top, and dies with the round on top).

Not mutated: the declarations of `RunEvent` and `Happened` (classes with no behaviour, compared by nobody yet, 14.4);
`FramePopped` as a `data object` (an object is equal only to itself either way).

### Owed to later slices

| Slice | What |
|---|---|
| 17 (built, 24) | `Game` takes the adventure; `Game.opening` gives `RunStarted(GameState(play dice, the opening's frames pushed last first, adventure.begin(), system.createRun(setup)))`. |
| 18 | `DiceRolled.rolls`; `RunEvent` and `Happened` data classes with the first trace test; `settle` folds a result's events in order through `Game.apply`, with a test that sees two swapped. |
| 19 | Answering goes through `Decision.answered`, never `decision.resume.answered`. |
| 21, 22 | 21: built (section 28), but with tests only: `FoldTest`, `ResumeTest` and `ReplayTest` compare the folded and replayed state whole; 21's main code compares no state. The first readers in main code are 22 (`Session` compared by value) and 30 (the bot's replay check; built, section 38). |

### For the D&D track, when it merges this

- `Decision` is a data class with a private constructor. `Decision(id, actor, prompt, options, resume)` still
  compiles, named arguments included; `copy` is private. A D&D test may now compare a decision whole.
- `Next.Ask` is a data class.
- A run's state compares by value, so `DndState`, every `DndFrame` and every `DndResume` must be data classes or
  objects (or hold their own value equality), as `ChooseCost`, `D6Frame` and `D6State` are. Frame effects were noted
  in section 21.
- `GameSystem` did not change.

### Slice 16, validator round

Behaviour matched the old engine on every folded state the validator ran (1,236); what it failed were tests that could
not break. Test sources and this plan only. Mutants, one at a time in a clone of `kotlin/`, `nice -n 15 gtimeout 10m`
each: `slice17/v16.json`, verdicts with the killing test in `slice17/v16.out` (scratchpad
`/private/tmp/claude-501/s/881077021664/scratchpad/`), runner `slice17/mut.py`.

1. **`StoryState`'s equality was pinned for four of its ten parts.** `a story differs from one where anything else
   happened` changed only the visits, the flags, the last encounter's end and the ending; an equality that ignored the
   scene, the clocks, the attitudes, the resources, the secrets out or the beats fired passed it. It has a row for each
   now, each changing that part alone: the dread further on, the crow otherwise disposed, more oil, another secret
   out, another beat fired, and a story that left the hall last where the busy one left the attic last, after the
   same visits (hall, hall, attic against hall, attic, hall).
2. **`GameState`'s equality had no test that it differs.** Every fold test asserts two runs equal, so an equality that
   ignored the dice, the stack, the story or the system passed them all; the rule-5 table above credited the fold's
   tests and is corrected. `GameStateTest` has `a run differs from one that stands anywhere else`, a row for each part
   of the run on the ferry: the play dice stopped elsewhere, the rats waiting under the ferry, the ferry visited once
   more, the player luckier.
3. **`what happens to the story is not handed to the rule system` is deleted.** Its one assertion, that the watched
   system folded nothing, could not fail: the system's `applyEvent` takes only its own `LuckChanged`, so the compiler
   (with rule 3's "no casts") is what keeps a story's event from it.
4. **The same dead assertion in three tests**: `the story keeps how an encounter ended` and `nothing else the rule
   system tells of changes the run` no longer compare what the watched system folded, and the narrator's test no
   longer counts its folds (its `applyEvent` takes `Nothing` and cannot be called; `Narrator.folds` is gone). That
   test keeps what it asserted of the run and is renamed `a rule system with no events of its own only tells and the
   story keeps the last end`.
5. **Recorded:**
   - `Game`'s type parameters `C`, `N` and `P` have no reader in slice 16; they are there because 14.1 binds a
     system's eight classes in `Game`. They gain one in slice 17, where `Game` holds the adventure, an
     `Adventure<E, P, C, N>`, and so ties the adventure's classes to the system's.
   - The `Settles:` line of slice 16 in 14.3 credited it with "`Input` moves to `run`"; `Input` is slice 19's.
   - No test of slice 16 puts an `ApplyEffects` or an `AfterEncounter` on a stack, so their equality is not read
     through `Stacked.Story` yet. The 14.4 row says so and owes the first to slice 17 (the variants' frames) and
     the second to slice 18.
6. **Mutants: 10, 10 killed.** Equality ignoring each of the six `StoryState` parts above, by
   `StoryStateEqualityTest.a story differs from one where anything else happened`; ignoring each of the four parts
   of a `GameState`, by `GameStateTest.a run differs from one that stands anywhere else`.

Tests: story 201 (one table grew), run 14 (one deleted, one added).

## 24. Slice 17 in detail

The opening of a run: `domain/run`, a new package `run.start`, and `Game` holding the adventure. One oracle,
`slice17/oracle-opening.ts` (output `oracle-opening.out`, 37 openings), which runs the old engine's `startRun` over
a caravan of the run's own with two systems: the d6 fixture, whose setup rolls below 3 for each of the party, and
"house rules", a system with two settings whose setup keeps what it is handed and rolls nothing. It prints, for each
opening, the world dice's rolls split into the companions', the setup's and the variants', how many times the system
was set up, the party and settings it was handed, its state, the play dice, the story and the stack of `runStarted`.
Scratchpad: `/private/tmp/claude-501/s/881077021664/scratchpad/slice17/`.

### What was built

```kotlin
// run.state
class Game<S, C, N, F, E, P, V, R>(
    internal val system: GameSystem<S, C, N, F, E, P, V, R>,
    internal val adventure: Adventure<E, P, C, N>,
) { fun apply(state, happened): GameState<S, F, R, E> }          // unchanged

// run.start
@JvmInline value class Seed(private val text: String)              // not empty; toString is the text
fun <S, C, N, F, E, P, V, R> Game<S, C, N, F, E, P, V, R>.opening(
    seed: Seed,
    chosen: Map<SystemSetting.Id, Option.Id>,
): RunEvent.RunStarted<S, F, R, E>
```

- **The world dice** are `SeededDice(RngState.fromSeed("$seed:world"))`, one set for the whole opening, drawn in the
  old engine's order: the companions (`Party.companions`), then the rule system's setup (`createRun`, handed the same
  dice), then the variants (`Adventure.opening`).
- **The party** handed to the setup is the player's character first, `RunSetup.Member(ActorId.PLAYER, "You",
  Player)`, then each companion drawn, in the order of their places, under the id they were drawn for and by their
  name, as a `Companion`.
- **The settings**: each setting the system declares, with the option chosen for it when that is one of its own and
  its default otherwise (`SystemSetting.resolve`); a choice for a setting the system does not have is dropped.
- **The state** of `RunStarted`: the play dice at `RngState.fromSeed("$seed:play")`, untouched; the opening's frames
  pushed last first, so the stack reads, from the bottom, the start scene's entry, then the first variant's frame up
  to the last's, which runs first; the story at `adventure.begin()`; the system's state as `createRun` gave it.
- **`Game` holds the adventure**, an `Adventure<E, P, C, N>`: the adventure's classes are tied to the system's, which
  gives `Game`'s `C`, `N` and `P` their first reader (slice 16's validator round). `system` and `adventure` are
  `internal`, read by the opening in `run.start`.

Packages, derived from the imports after the change (every main `.kt` of the five modules, an import mapped to the
longest package declared): no cycle. `domain/run`:

```
run.state -> story.adventure, story.frame, story.state,
             kernel.check, kernel.decision, kernel.dice, kernel.encounter, kernel.event, kernel.frame, kernel.system
run.start -> run.state, story.frame,
             kernel.actor, kernel.check, kernel.decision, kernel.dice, kernel.encounter, kernel.event, kernel.frame,
             kernel.system
```

The story's graph did not change (no story main file changed):

```
scene, party -> (story: nothing)
state     -> scene
finding   -> scene
adventure -> finding, party, scene, state
frame     -> adventure, scene, state
```

### Architecture changes

Made in `architecture.md` by the merge of the architecture branch (`69a7853`, `aff3b0c`); slice 17's validator round
checked them against the baseline:

- Section 3.6: `run.start` is built and holds `Seed` and the opening, an extension over `Game`. The two packages'
  edges, as the generated baseline (section 3.7) gives them:

  ```
  run.start -> kernel.actor, kernel.check, kernel.decision, kernel.dice, kernel.encounter, kernel.event, kernel.frame,
               kernel.system, run.state, story.frame
  run.state -> kernel.check, kernel.decision, kernel.dice, kernel.encounter, kernel.event, kernel.frame, kernel.system,
               story.adventure, story.frame, story.state
  ```
- `run.state` gained `run.state -> story.adventure`, since `Game` holds the adventure.
- Section 4.1 and 14.1: `Game(system, adventure)` binds the adventure's four classes to the system's, as planned.
- Section 6: the opening puts the start scene's entry at the bottom of the stack and each variant's frame above it;
  it gives `RunStarted` and settles nothing (settling is slice 18; `start`, the opening settled, slice 19).

### Where the plan and the old engine disagreed or the plan was open, and what was decided

1. **`opening` is an extension in `run.start`, not a member of `Game`.** Slice 16 put `Game` in `run.state` and meant
   each later step to live in a package of its own that reads it (section 23, point 8). As a member, `Game` would
   take a `Seed` and `run.state` would read `run.start`; as an extension, only `run.start` reads `run.state`. `Game`'s `system` and `adventure` are `internal` for it,
   as slice 15 made `startScene` and `variants` internal for the story's `opening`.
2. **It gives the `RunStarted` event and settles nothing.** The old engine's `startRun` ends by settling; that last
   line is slice 18's, and `start` (slice 19) is the opening settled, as the plan has it.
3. **The chosen settings are a `Map<SystemSetting.Id, Option.Id>`**, typed, where the old engine takes a record of
   strings; no default argument, since every caller says what was chosen.
4. **`Seed` is built by its constructor**, which refuses the empty text, as `ActorId` and `SystemSetting.Id` are.
   Nothing reads a seed from outside yet, so there is no `parse`: slice 22 (`SeedSource`) or 28 (a save) adds it with
   its first reader. Its `toString` is its text, which the opening reads: a value class's own `toString` would print
   `Seed(text=…)`.
5. **The test-only system with two settings is `HouseRules`** (the pace: slow, steady or swift, steady by default;
   the omens: none or some, none by default). Its state, `Agreed`, is the settings and party it was handed; it counts
   its setups and rolls nothing. Like the narrator, every other class of it is `Nothing`.
6. **What the world dice roll is pinned through what comes of it**, not by a log of the world's rolls: the setup's
   rolls are recorded by the system's own dice (`WatchedSystem` wraps them in `WatchedDice`), the companions' by who
   is drawn, the variants' by which frame each gives. Nothing in main code reads the world's rolls (the old engine
   does not log them either: `diceRolled` is the play dice's), so a member to expose them would be rule 5's. The
   order of the three draws is seen by contrast: from one seed, the d6 setup's four rolls give the variants other
   options than the house rules' none, and a party of one gives other options than a party of four.
7. **The crossing names nothing of a rule system's own**, so it is an `Adventure<Nothing, Nothing, Nothing, Nothing>`
   and every fold test hands it to `Game` beside its system, the narrator's included.
8. **The director's beat between two variants' frames is settling's.** The opening's part of it is that each variant
   has a frame of its own, so a goto in one is followed before the next runs; `OpeningStackTest` compares the frames
   one by one. Running them is slice 18's, and the oracle has the row for it: the caravan with its cargo first and a
   beat when the storm has come (seed `oasis`: alert, then storm, its goto to the inn, the director firing the riders'
   beat at the ambush, and only then the salt and coming to the gate).
9. **The order of the settings map is read by nobody.** `RunSetup.settings` is a map and compares as one; the
   setting list reversed before it is made into one is equivalent (below).

### Deliberate differences from the old engine

- **An empty seed is refused.** The old engine opens a run from `""` (oracle row "an empty seed"), and one of its
  paths makes one: the text-play script takes `{"restart": ""}` and passes the empty seed on, since the headless driver
  defaults only a missing seed. Kotlin refuses it because nothing old has to keep working: its saves are a clean break
  and its drivers are new, and a run's seed is what replays it, which an empty one does poorly. The drivers owe the
  refusal at their edge: slice 22 (`SeedSource`, and `Seed`'s `parse`) and slice 30 (the bot's seeds), beside the
  `parse` owed to 22 and 28 (section 24, slice 17's validator round). A seed of spaces, a tab or one letter opens as in
  the old engine (oracle rows).
- **What the old engine's "Not enough companions to fill the party" guards cannot happen**: `Party` cannot be built with too few
  (slice 8), so there is no such error.
- Not ported, as planned: `partyIds` and `companions` in the state (the party view, Later), `story.variants` (slice
  15), the setup's `content`, `contentIds` and `setting` (slice 9).

### Rule 5: readers

| Member | Reader in main code | Behaviour test |
|---|---|---|
| `Seed`, its `toString` | the opening; `Session.seed` (22, built) | `SeedTest`; `a run plays the dice of its own seed untouched by its opening` |
| `opening` | 19 (`start`) | `OpeningTest`, `OpeningStackTest`, `OpeningWorldTest`, `OpeningPartyTest`, `OpeningSettingsTest` |
| `Game.adventure` | the opening | every opening test |
| `Adventure.party`, the story's `opening`, `SystemSetting.resolve`, `SystemDefinition.settings`, `RunSetup` | the opening (their first reader in main code) | as above |

### Oracle

`oracle-opening.ts`, 37 openings:

| Openings | What |
|---|---|
| 6 | the caravan, the game's own party, d6, seeds `gate`, `oasis`, `mirage`, `well`, `wind`, `dune` |
| 2 | the variants listed cargo, weather, guard |
| 2, 2 | the weather alone; no variant |
| 2, 3, 2 | a party of one; of two drawn from Mira, Nell and Pim; of three from them |
| 4 | seeds of a space, a tab, one letter and `Oasis` |
| 8, 1 | house rules, by eight choices (none, each setting, both, an unknown option, another setting's option, an undeclared setting alone and beside both); house rules with a party of two |
| 1 | a system with no settings, a choice made |
| 2 | the guard and a night watch with the same options, so two variants can roll the same |
| 1 | an empty seed |
| 1 | for slice 18: cargo first with a beat at an ambush when the storm has come, and the events of settling it |

The plan's other oracle, the old engine's tests of starting a run: "the same start for the same seed" and "varies the
party and the variants between seeds" are the tests here that open several seeds on one `Game` (a state carried from
one opening to the next would fail them); "a party of four" is `OpeningPartyTest`; "applies the chosen variant's
effects before the first scene" and "records the whole start in the first event" are settling's and `start`'s, slices
18 and 19.

Every expected value of the opening tests is a row of it: play dice as four signed words, stacks, parties, settings,
d6's luck and its setup's rolls. The expected story is `caravan.begin()`: a story can be built no other way, its
`begin` is held to the old engine by the story's tests, and the oracle prints the same (no scene, two water, the
guide at 1, the cook at 0, the rival at -1).

### Tests

Kernel 217, story 201, run 36 (was 14), d6 21.

| File (lines) | Tests |
|---|---|
| `start/SeedTest.kt` (26) | `a seed needs at least one character` (the empty seed refused; a space, a tab and one letter accepted) |
| `start/OpeningTest.kt` (47) | `a run plays the dice of its own seed untouched by its opening` (`oasis`, `Oasis`, `wind`, a space, a tab); `a runs story starts where the adventure begins` |
| `start/OpeningStackTest.kt` (100) | `a run waits on what each variant rolled with the last listed on top and coming to the start scene below` (`gate`, `oasis`, `dune`); `variants listed in another order are rolled for and waited on in that order`; `two variants that roll the same both wait on what they rolled`; `an adventure with one variant waits on what it rolled and then on coming to the start scene`; `an adventure whose world never differs only waits to come to the start scene` |
| `start/OpeningWorldTest.kt` (101) | `the rule system sets the run up once with the world dice after the companions are drawn` (d6's rolls by three seeds); `a run stands in the rule systems state as it set the run up`; `the variants are rolled for after the rule system has set the run up` (d6 against the house rules from one seed); `a party of one draws no companion before the rule system sets the run up` |
| `start/OpeningPartyTest.kt` (88) | `the rule system is told of the player first and then each companion in the order they were drawn`; `a party of one is the player alone`; `a party of two draws its one companion from those the adventure names`; `a party of three draws two of the three the adventure names`; `the rule system is set up once a run` |
| `start/OpeningSettingsTest.kt` (92) | `each setting is played at its default when nothing is chosen`; `a setting is played with the option chosen for it`; `an option that is not the settings own is played as its default`; `a choice for a setting the rule system does not have is dropped`; `a rule system with no settings is set up with none whatever is chosen` |

Fixtures: `Caravan.kt` (the caravan and its variants, the night watch, Mira, Nell and Pim, the stack's frames and the
party's members by name), `HouseRules.kt`, `WatchedDice.kt`; `WatchedSystem` remembers the rolls of each setup. Each
party list compared holds the player and three companions or the player alone; each stack compared holds the entry
and up to three frames, so a list reversed, cut short, rotated or deduplicated is seen.

### Mutation pass

One mutant at a time in a copy of `kotlin/` (`slice17/clone`), never in the worktree, one build at a time,
`nice -n 15 gtimeout 10m` each, `:reroll-domain:run:jvmTest` and the modules below as each entry says. Runner `slice17/mut.py`;
lists `muts17.json` (own), `carried16.json` (slice 16's two lists); verdicts with every killing test as the JUnit XML
names it in `muts17.out`, `rerun17.out` and `carried16.out`.

**Own: 44 mutants, 43 killed, 1 equivalent.**

- The dice, 5: the world dice from the play seed or the bare seed; the play dice from the world seed, the bare seed,
  or where the world dice stopped.
- The party, 12: the companions before the player; no player; the companions drawn but none told; reversed; without
  the first; rotated; named by their pronouns; under their name as id; as players; the player as a companion, under
  another id, named otherwise.
- The order of the draws, 7: the companions, the setup and the variants each on dice of their own; the variants
  rolled before the setup, before the companions; the setup before the companions are drawn; the setup made twice.
- The settings, 8: the choices handed on as they are; every setting at its default; only the settings chosen; choices
  for other settings kept; every setting with the first choice; none; the first only; the declared list reversed.
- The stack, 6: in the order the frames run; without the entry; without the first variant; the entry on top; the
  variants in the order rolled; each frame once. The story, 1: already over.
- The seed, 5: spaces refused; the empty seed accepted; read without its spaces; read in lower case; another message.

Each is killed by the test of its part (`muts17.out`). Two did not die on the first run and one did not compile:

- **A gap, closed: "the stack each frame once"** lived, since no two variants of a test rolled options that do the
  same. The caravan may now have a night watch beside its guard, with the guard's options; from `wind` both sleep, and
  the old engine has both frames on the stack (oracle rows "the guard and the night watch").
  `two variants that roll the same both wait on what they rolled` kills it (`rerun17.out`).
- "The story already at its start" named a scene through a constructor the run cannot reach and did not compile; it
  is respelt "the story already over" and dies (`rerun17.out`).
- **Equivalent: the settings in the other order.** The settings handed to the setup are a map keyed by setting, and a
  map compares by its pairs, whatever order they were put in; nothing reads their order.

**Carried: slice 16's 46 mutants (`muts.json`, `muts2.json` of `slice16/`), 46 killed** on this tree, after its
tests were edited here and in slice 16's validator round (`carried16.out`): the edits weakened no test of the fold.
`Game`'s change is its constructor's, a declaration; not mutated beyond that.

Slice 16's validator round's ten (section 23) were run on this tree before slice 17's main code joined it: ten
killed (`v16.out`).

### Owed to later slices

| Slice | What |
|---|---|
| 18 | Settling the opening: the variants' frames run last listed first, a goto in one enters its scene and the director may fire a beat before the next variant's frame runs (the oracle row above). The trace test compares the opening's `RunStarted` whole once run events are data classes. |
| 19 | `start(seed, settings)` is the opening settled. |
| 21 | Built (section 28): `Save.Header.seed` was a `Seed`; removed in 21's validator round, owed to 23 or 30. |
| 22, 28, 30 | Whoever first reads a seed from outside gives `Seed` a `parse`; an empty one is refused (a save holding one is refused when read), and no driver makes one (validator round). Settled for 28 (section 37) and 30 (section 38: the bot reads no seed as text, and its seeds are never empty). |

### For the D&D track, when it merges this

- `createRun(setup)` is now called: the player first (`ActorId.PLAYER`, "You", `Player`), then each companion drawn
  (`companion-1`, … by name, `Companion`), the settings resolved against the system's own, and the world dice after
  the companions' draws and before the variants'. A D&D setup that rolls changes which variant options come out.
- Nothing of the seam changed.

### Slice 17, validator round

The opening matched the old engine on every one of the validator's 123 openings, roll by roll; what it failed were
gaps in the tests. Tests, this plan and its oracle only (`slice17v/oracle-v.ts`, `oracle-v.out`, scratchpad
`/private/tmp/claude-501/s/881077021664/scratchpad/`). Made before slice 18's work.

1. **Two companions of one name were both kept by nothing a test saw**: the companions de-duplicated by name lived.
   `OpeningPartyTest.two companions of one name both join the party` draws a party of five from Ann, Ann, Bo and Cy
   (`ANN_ANN_BO_AND_CY`): from `oasis` Ann, Ann, Cy, Bo, and from `gate` Ann, Ann, Bo, Cy, as the old engine gives.
   The mutant `.distinctBy { it.name }` on the companions dies by it (`slice17v/v17.out`).
2. **`SeedTest` caught a refusal by hand and held two behaviours.** It is `an empty seed is refused`
   (`assertFailsWith`) and `a seed of one character is accepted` (a space, a tab, one letter, each reading as itself).
3. **The reason for refusing an empty seed was wrong**: the old engine's text-play script does make one. Corrected
   under the deliberate differences above, with the refusal owed to the drivers, 22 and 30 (14.4).
4. **`OpeningStackTest`'s comment had the running order backwards** (the cargo's frame runs first, then the guard's,
   then the weather's) and named a storm no seed there rolls. Corrected.
5. **Architecture**: `architecture.md` lists the opening as built everywhere (sections 3, 3.6, 4, 4.1, 5.4, 6); the
   architecture changes above now give `run.state`'s and `run.start`'s edges in full, as the baseline has them.
6. **The story's opening was pinned only as `caravan.begin()`.** `OpeningTest.a runs story opens at no scene with
   what the party carries and how each npc is disposed` reads the story's own readers against the oracle: no scene,
   two water, the guide at 1, the cook at 0, the rival at -1.
7. **Tidied**: `OpeningPartyTest`'s `the rule system is set up once a run` repeated `OpeningWorldTest`'s first test and
   is gone, and with it `HouseRules.setups`, which nothing else read; a stray blank line in `OpeningTest`.
8. **Recorded in 14.4**: a variant's weights sum as an `Int` (26 refuses a sum past `Int.MAX_VALUE`, a deliberate
   difference); the party view's field is optional in a saved payload when it comes.

Tests: run 38 (was 36: the party of one name and the story's readers added, the seed's test split in two, the
repeated setup test deleted).

## 25. Slice 18 in detail

Settling: a new package, `run.turn`, in `domain/run`. Not split. One oracle, `slice18/oracle-settle.ts` (output
`oracle-settle.out`, 106 cases, 1,183 trace lines), which runs the old engine's `startRun` and `step` (both end in its
`settle`, which is not exported) over the caravan of slice 17 (cargo first with the riders' beat; the default
variants, three seeds), the fixture adventures `goblin-ambush` and `haunted-house` loaded from `tests/fixtures` (six and
seven seeds, answered through to their ends), the casino (an adventure of the run's own) under the croupier (a
scripted rule system whose twin is `run/fixtures/Croupier.kt`), and a count down that finds the work limit's edge. It
prints each trace as the Kotlin tests spell it, how many times the system was asked for a decision of its own, the
decision the run stopped on, and what each croupier handler was handed. The old engine pushes an empty
`story:applyEffects` frame where Kotlin pushes nothing (slice 8): the trace keeps a copy of the stack and drops such a
push and the pop that takes it off (one case, the lost brawl, drops two events). Scratchpad:
`/private/tmp/claude-501/s/881077021664/scratchpad/slice18/`; the Kotlin expected values are filled from the output by
`gen.py` over the templates in `tpl/`.

### What was built

```kotlin
// run.turn
fun <S, C, N, F, E, P, V, R> Game<S, C, N, F, E, P, V, R>.settle(
    state: GameState<S, F, R, E>,
    events: List<Happened<S, F, R, E, V>>,           // what brought the run to state, already folded
): Turn<S, F, R, E, V>
class Turn<out S, out F, out R, out E, out V> internal constructor(
    val state: GameState<S, F, R, E>, events: List<Happened<S, F, R, E, V>>, val pending: Pending<F, R>?)
sealed interface Pending<out F, out R> {
    data class OfStory(val decision: Decision<StoryFrame.ResolveChoice, Resume<StoryFrame.ResolveChoice>>)
    data class OfSystem<out F, out R>(val decision: Decision<F, R>)
}
internal class SystemRules<S, C, N, F, E, P, V, R>(system, state: S, dice: Dice) : Rules<E, P, C, N, SystemResult<V, F, R>>

// run.state
data class RunEvent.DiceRolled private constructor(val rolls: List<Dice.Roll>, val dice: RngState)   // invoke copies; no rolls refused
data class RunEvent.RunStarted, data class RunEvent.FramePushed, data class Happened.OfRun / OfStory / OfSystem
```

- **The loop.** At most 10,000 pieces of work, each folded through `Game.apply` before the next. Each piece has its
  own `SeededDice` from where the play dice stand, handed to the story, to `SystemRules` and to `runFrame` alike, and
  `SystemRules` is made with the system's state as the run stands. In order: an ended story stops the run with
  nothing pending; a system frame on top runs through `runFrame`; a system's decision waiting on top stops the run on
  it; with a story frame or nothing on top the system is asked `nextDecision`, and a decision stops the run on it;
  else a story frame on top runs through `Adventure.run`; else the scene is asked, and a decision stops the run on it
  while `Ending` and `DeadEnd` are recorded as `AdventureEnded`. Past the limit: "The game did not settle within 10000
  steps. A handler is probably looping."
- **What a piece records**, in this order: `FramePopped`; `DiceRolled(rolls, dice)` when the piece rolled; the
  system's occurrences as it gave them; the story's events; the director pushed when the system told of a
  `GmOpportunity`; then what the system wants next (`Next.Run` as `Stacked.System`, `Next.Ask` as `Stacked.Waiting`)
  and the story's frames after it, pushed last first. A system frame's piece is recorded the same way, with no
  story part.
- **`SystemRules`**: `holds` asks `system.holds(predicate, state)`; `apply` and `start` hand the state and the piece's
  dice to `applyEffect` and `startEncounter`; `resolve` calls `resolveCheck` with the state and the dice the story
  hands on, and makes the check's `made` of the `CheckResult`'s events and `next`.

### Architecture changes

Made in `architecture.md` in this slice: `run.turn` is built (sections 3, 3.6, the module table), with the edges

```
run.turn -> kernel.check, kernel.decision, kernel.dice, kernel.encounter, kernel.event, kernel.frame, kernel.system,
            run.state, story.frame, story.scene, story.state
```

`SystemRules` is built and implements the story's `Rules` (section 4); `Game`'s settling is an extension in `run.turn`
(4.1); `Turn` and `Pending` join the game state view (5.4, `ArchitectureSettings.kt`); section 6's settle is drawn as
built, with the policy left planned for 20, and two of section 8's open points are settled. `kotlin/CLAUDE.md`'s
layout line for `domain/run` names settling.

### Where the plan and the old engine disagreed or the plan was open, and what was decided

1. **Not split.** The plan's cut ("18a without system frames") would leave a branch of the stack's `when` with no
   behaviour, and the work limit, the system's decisions and the goblins' traces all need system frames.
2. **The run stops on a `Pending`**, the scene's decision or the system's, a sealed pair where the old engine has one
   `Decision`: the two are of two families of frames, and slice 19 answers each with its own frame without a type test.
   The scene's is held as its `Decision`, not as `StoryDecision.Asked`, which compares by identity.
3. **The system's own decisions are asked for here.** The old engine asks `nextDecision` whenever its own frame is not
   on top, a story frame included (17's validator note). `settle` does the same, and any decision stops the run, as a
   decision waiting on top does. The old engine answers one for an actor who is not the player with the policy; that
   is slice 20's, and until then such a decision stops the run too (14.4). No system on this branch gives one: d6
   asks for none and its cost is the player's. The counts are compared: the old engine asks 12 times settling the
   caravan's opening with the riders, 10 times settling the goblins' first fight (11 in the oracle: `step` asks once
   more before the answer, 19's).
4. **`settle` takes the events that brought the run to the state it is handed** and keeps them first, as the old
   engine's `startEvents`; it does not fold them again.
5. **The director is read off what the system made**, `Told(GmOpportunity)` among `made.events`, where the old engine
   reads it off all the piece produced; the story never tells one, so the two agree.
6. **`resolve` rolls on the dice the story hands it**, which are the piece's: `Rules.resolve` takes the dice, and the
   story hands on the dice `settle` gave it. Rolling on the dice `SystemRules` holds is the same object (an
   equivalent mutant, below).
7. **`resolveCheck`, never `decideCheck`**: `decideCheck` is `protected`, so `SystemRules` cannot call it; the compiler
   is the pin. The oracle's croupier, a plain object, gives an outcome none of its own ("bust") and the old engine
   fails later, on "No result covers the outcome"; Kotlin's `resolveCheck` refuses it first (slice 9), so no test was
   written for it.
8. **`DiceRolled` refuses no rolls.** The old engine records one only when something rolled.
9. **`runFrame`'s state is pinned here**, not in 20 (14.4): the mutant handing it the state the settle began with
   lived until the croupier recorded the marks each deal is run with.
10. **The scene is asked through a `SystemRules` with the piece's dice**, though asking rolls nothing.
11. **Answering is the test driver's** (`Answering.kt`): it pushes the decision's frame, over the wait taken off where
    one waited, as the old engine's `answerEvents`, and settles from there with no events handed in. The oracle's
    traces of an answer drop the answer's own events to match. Slice 19's `step` is the main code for it.
12. **The plan's other oracle sources.** "The story test adventures" (the ford, the manor, the gatehouse and the rest)
    live in the story's test sources, which `domain/run`'s tests cannot see; the casino, the goblin ambush, the haunted
    house and the caravan stand in for them here. Of the old engine's "story rules" tests, settling holds the encounter
    finished before the choice's remaining effects (the goblins' traces), the outcome matched through a group (a hit
    reaching `notMiss`), the dead end (the vault), the beat that fires once (the riders, the footsteps, the pit boss), the
    director's turn on a game master's opening (a d6 miss, the croupier's lost roll), and the system's story effect and
    predicate (the luck gained, the back room, the footsteps' luck). The goto that lands last, the clock's threshold
    that fires once and overrules the choice's goto, the threshold with nothing left to do and the clock's cap are the
    story's own frames' and are held by the story's tests (`ApplyEffectsTest`, `ApplyEffectsClockTest`,
    `PlaythroughTest`); no trace here crosses a threshold (no haunted seed brings the dread to three). An encounter fled
    with nothing planned for it is traced (the casino's brawl). "Stops a handler that never settles" is the work limit's
    two tests, at its edge.
13. **`Told(PartyDefeated)` changes nothing in settling**, as in the fold (merged at `2754e9b`); following it with
    `AdventureEnded(Defeat)` is slice 20's.

### Deliberate differences from the old engine

- **No empty effect frame** (slice 8): compared after dropping them (above).
- **A narrative event is not handed to the system's `applyEvent`** (slice 10); the croupier's twin folds only its own.
- **The work limit is thrown as an `IllegalStateException`** with the old engine's words.

### Rule 5: readers

| Member | Reader in main code | Behaviour test |
|---|---|---|
| `settle`, `Turn`, `Pending` | 19 (`start`, `step`), 22 (`Session`) | every `turn` test |
| `SystemRules` | `settle` | `SystemRulesTest` and the traces |
| `DiceRolled.rolls` | the log (21, built: kept in `LogEntry`), 28 (saves) | every trace; `RunEventEqualityTest` |
| equality of `RunEvent`, `Happened`, `Pending` | 22, 30 (slice 19's `step` compares only the pending decision's id, section 26; 21 compares logs and a resumed run's pending whole in tests only, section 28) | `RunEventEqualityTest`, `HappenedEqualityTest`, `PendingTest`, and every trace |
| the seam parameters pinned by the compiler only until now: `applyEffect`'s and `startEncounter`'s state and dice, `startEncounter`'s options, `runFrame`'s state and dice | `SystemRules`, `settle` | `SystemRulesTest` |

### Oracle

| Cases | What |
|---|---|
| 2 + 6 | the caravan with the riders, `oasis`, opened and answered; the default caravan from `gate`, `oasis`, `dune`, through to the well |
| 20 + 2 | the goblin ambush from `road`, `ambush`, `crows`, `pines`, `elder` through each cost to the end; from `home` to the village |
| 26 | the haunted house from `hallway`, `cellar`, `dread`, `rose`, `ash` by the cellar door; from `hallway` and `letter` by the caretaker |
| 46 | the casino under the croupier: bets marked or not, marked and dealt, a bet that wants two counts, asks then counts and counts then asks; rolls for the house marked and counting, after the bets, lost with an opening and without; a brawl won, lost, fled and after the bets; the back room, the vault, the street; cash in between the bets, after a count, before the floor and with nothing stacked |
| 1 + 3 | a roll that comes out none of the croupier's outcomes; the work limit's edge (a count from 9,996 and 9,997 settles, from 9,998 is stopped) |

The Kotlin tests compare 434 trace lines of 29 traces against it, every `DiceRolled` whole, and the decision each
turn stopped on. The expected story at the opening is `caravan.begin()`, held to the old engine by the story's tests.

### Tests

Kernel 217, story 201, run 94 (was 38 after slice 17's validator round, 39 with the merged `PartyDefeated` test), d6
21, tools/architecture 29.

| File | Tests |
|---|---|
| `turn/SettleOpeningTest.kt` | `a settled opening starts with the run as it was opened`; `the variants run last listed first and a beat fires where one of them leads before the next runs`; `an opening with no beat to fire does what each variant rolled and comes to the start scene`; `a settled opening stops on what the start scene offers` |
| `turn/SettleGoblinAmbushTest.kt` | `a missed look at the treeline is fought out before the party comes to the fight`; `driving the goblins off gains luck and ends the adventure on the safe road`; `a round won through stops the fight on what it costs`; `a cost paid in luck beats the foe and the fight goes on to the next cost`; `a cost paid in time fights the foe again until the encounter ends`; `a look at the treeline that spots the ambush goes straight to the fight`; `turning back to warn the village ends the adventure there`; `each turn of the ambush stops on the decision that comes next` |
| `turn/SettleHauntedHouseTest.kt` | `a settled opening sets the ghosts mood before the party enters the hallway`; `rising dread with luck to spare cuts the story to the footsteps above`; `rising dread with no luck to spare cuts to nothing`; `talking the caretaker round reveals her letter on the way to the cellar door`; `a lock forced cleanly gets the party out onto the lane`; `a lock forced at a cost raises the dread on the way out`; `a lock that will not give seals the doors`; `each turn in the house stops on the decision that comes next` |
| `turn/SystemRulesTest.kt` | `each system effect is handed the run as the effects before it left it`; `the rule systems own frame is run with the run as it stands`; `each system effect rolls once on the play dice and the roll is recorded`; `an encounter starts with what the adventure planned for its end and the run as it stands`; `a check is resolved with the run as it stands and the play dice`; `a condition is answered by the run as it stands`; `the scene asks the rule system each condition once with the run as it stands` |
| `turn/SettleOrderTest.kt` | `what the rule system made of a check comes before what the story made of it`; `what the rule system wants after an effect runs before the effects still to come`; `what the rule system wants at the start of an encounter runs before the story waits for its end`; `an opening for the game master gives the director a turn once all that follows is done`; `an encounter lost that the adventure planned nothing for does nothing once it ends`; `an encounter fled that the adventure planned nothing for goes back into the scene it began in`; `a decision the rule system asks first stops the run before anything it wants after it`; `a decision the rule system asks after a frame stops the run once that frame has run` |
| `turn/SettleSystemDecisionTest.kt` | `the rule system is asked for a decision of its own before the story does anything more`; `the rule systems own frames run before it is asked for a decision of its own`; `a decision the rule system asks for stops an opening before its first piece of work`; `a decision the rule system asks for stops the run before the scene is asked what it offers`; `the rule system is asked for a decision of its own once before each piece of the storys work`; `the rule system is never asked for a decision of its own while its own frame is on top` |
| `turn/SettleStopsTest.kt` | `a scene with no choices ends the adventure`; `a scene whose every choice is closed ends the adventure at a dead end`; `a run whose story has ended settles to nothing more than what brought it there`; `a run settles in as many pieces of work as the limit allows`; `a run that needs one piece of work more than the limit is stopped as looping` |
| `turn/TurnTest.kt`, `turn/PendingTest.kt` | `a turn keeps what happened when the callers list changes`; `two decisions a run stopped on that ask the same are equal`; `a decision a run stopped on differs from one that asks anything else` |
| `state/RunEventEqualityTest.kt`, `state/HappenedEqualityTest.kt` | `two run events that say the same are equal`; `a run event differs from one that says anything else` (a run started elsewhere, the rolls the other way round, one roll fewer, the dice stopped elsewhere, another frame); `rolled dice keep their rolls when the callers list changes`; `dice that rolled nothing are refused`; `two things that happened alike are equal`; `something that happened differs from anything else that happened` |

Fixtures: the croupier (`Croupier.kt`: a scripted rule system with d6's checks, encounters, effects and predicates,
rolling one d6 for an effect or an encounter and two for a check, recording what each handler was handed and the marks
each deal runs with, and asking the player to cash in from a number of marks), the casino, the goblin ambush and the
haunted house by hand (`Casino.kt`, `GoblinAmbush.kt`, `HauntedHouse.kt`), the caravan's riders, `Story.kt`,
`Trace.kt`, `Fights.kt`, `Shown.kt`, `Answering.kt`; `WatchedSystem` counts the decisions it is asked for.

### Mutation pass

One mutant at a time in two copies of `kotlin/` under the scratchpad (`slice18/clone`, `clone2`), never in the
worktree, `nice -n 15 gtimeout 10m` each, `:reroll-domain:run:jvmTest`. Runner `mut.py`, `mut2.py`; list `muts.py`
(`muts18.json`, split `muts18a.json`, `muts18b.json`); verdicts with every killing test in `muts18a.out`,
`muts18b.out`, `rerun18.out` and `twice18.out`.

**Own: 86 mutants, 84 killed, 2 equivalent.**

- The loop, 28: the ended check gone; the dice from the settle's start or one set for the whole settle; the rules, the
  frame, the story and the system's decision on the settle's start state, the rules, the frame and the story on dice
  of their own; a waiting decision lost or run on; no decision asked over a story frame or on an empty stack, or one
  asked over the system's frame; the offer on the settle's start, its decision lost; an ending as a dead end and back,
  an ending told nothing; the limit one less and one more, another message; the fold skipped; the events handed in
  dropped, reversed, their last dropped; each event put first.
- What a piece records, 26: nothing popped, popped last; the rolls not recorded, recorded when there are none,
  reversed, only the first, only the last; the story's events before the system's; the system's reversed, its first
  dropped, all dropped; the story's reversed, its last dropped; the director never, always, for any telling, above
  what comes next; the system's next under the story's frames, reversed, its first and its last dropped; nothing
  reversed; the story's frames reversed, their first and their last dropped; each push once.
- `SystemRules`, 11: `holds` negated; `resolve` on the dice it holds, on other dice; its events or its next dropped or
  reversed; `apply` and `start` on other dice; the options with the stand-off flipped, with no flight.
- Each collaborator called twice, 10 (`twice18.json`): `applyEffect`, `startEncounter`, `resolveCheck`, `holds`,
  `runFrame`, `nextDecision` over a story frame and on an empty stack, `Adventure.run`, `offer`, and each event folded
  twice. All killed; `holds` and `offer` twice only by `the scene asks the rule system each condition once with the run
  as it stands`, added for them.
- The types, 11: `Turn`'s events not copied; `Pending`'s two cases not data classes; the rolls not copied; no roll
  accepted; `DiceRolled`, `RunStarted`, `FramePushed` and the three `Happened` cases not data classes.

Survivors on the first run, and what came of each (`rerun18.out`):

- **Closed: the frame run on the settle's start state.** No test system read the state a frame is run with. The
  croupier now records the marks each deal is run with (`the rule systems own frame is run with the run as it stands`).
- **Closed: the events handed in, reversed or their last dropped.** Every test handed in one event or none. The ended
  story's test hands in two.
- **Closed: each push once.** No piece pushed two equal frames; a bet now wants two counts alike.
- **Closed: the check's events and next reversed in `SystemRules`.** No check gave two of either; the croupier's lost
  roll now tells of an opening and then marks, and its counted roll wants a count from one and then another.
- **Equivalent: the story's frames reversed.** No story frame gives two frames in one result (an effect leaves what is
  still to happen in one frame; a check, an encounter, an entry, the director and the end of an encounter give one),
  so there is no order to reverse (14.4).
- **Equivalent: `resolve` rolling on the dice `SystemRules` holds.** The story hands on the dice `settle` gave it,
  which are those `SystemRules` holds.

**Carried:** slice 16's 46 (`carried16.json`, two of them respelt for the branch `PartyDefeated` joined in
`Game.apply`): 46 killed. Slice 17's 44 (`carried17.json`): 43 killed and the one equivalent of section 24, the
settings in the other order. Both were run again on this tree because their tests and fixtures changed here (the
caravan's builders, `WatchedSystem`, `DiceRolled` in the fold's test); verdicts in `carried16.out` and
`carried17.out`.

### Owed to later slices

| Slice | What |
|---|---|
| 19 | `step` builds the answer's events (the test driver's today) and settles from them; `pending` asks `nextDecision` as the old engine's `pendingDecision` does; `start` is the opening settled, which `started` in the test fixtures does today. |
| 20 | Built (section 27): a decision for an actor who is not the player, waiting on top or from `nextDecision`, is answered by `decidePolicy` with the piece's dice recorded; `PartyDefeated` ends the adventure in defeat. |
| 21 | Built (section 28): `LogEntry` keeps each turn's events, `DiceRolled.rolls` among them; `replay` gives them again, and `ReplayTest` compares them whole. |

### For the D&D track, when it merges this

- `settle` asks `nextDecision` whenever the system's own frame is not on top, a story frame included. Since slice 20
  (section 27) it stops only on the player's decision and answers another actor's by `decidePolicy`.
- `applyEffect`, `startEncounter` and `runFrame` are handed the state as the run stands before that piece and the
  piece's own dice, whose rolls are recorded; a D&D effect that rolls is replayed by them.
- A `CheckResult`'s events and `next` reach the run in the order the system gives them, before the story's own.
- Nothing of the seam changed.

### Slice 18, validator round

The validator (`/private/tmp/claude-501/s/881077021664/scratchpad/validator18/`) matched settling with the old engine
on 2,490 trace lines of its own and failed the slice on test gaps. Fixed after slice 19 (section 26), so the new tests
go through `step`; expected values from `slice19/oracle-validator18.ts` (`base.ts` and `cases18v.ts`, output
`oracle-validator18.out`, 9 cases, 36 trace lines).

- **Rule 7**: `SystemRulesTest`'s comment on the extra ask before an answer named the old engine; slice 19 had already
  reworded it in the domain's terms.
- **The state `nextDecision` is asked with on an empty stack** (`nd-stale-state-empty`, survived):
  `the rule system is asked for a decision of its own with the run as the work before left it`: the croupier asks
  from one mark on, a cash-in whose deal marks is answered from no marks with nothing else stacked, and it is asked
  again.
- **The director after an opening told anywhere** (`director-on-first-only`, survived):
  `an opening for the game master told after another event still gives the director a turn`, the check telling of a
  mark and then of the opening.
- **The work limit's edge with an ending** (`ended-also-after-piece`, survived): `a run whose end is the last piece of
  work the limit allows is stopped as looping`. On the street a countdown from 9,997 makes the end the 10,000th piece
  of work, and the old engine throws, since it looks for the end only before a piece (from 9,996 it settles; on the
  floor 9,997 settles and 9,998 throws).
- **Lines over 120 characters** wrapped in the run's main and test sources and `ArchitectureSettings.kt`; `pending`'s
  scene question moved into a private `offered(state)` to fit, behaviour unchanged.
- **Recorded**: `PartyDefeated` under this section's deliberate differences until slice 20 (removed there, section 27); the KDoc of
  `NarrativeEvent.PartyDefeated` says the run keeps it as changing nothing and that the run loop is to end the
  adventure on it; `settings.gradle.kts`'s "To come" for `domain/run` names the system's own turns and the log, not
  the turn loop; the S7 row of 14.2 notes D&D's `policy: true` player decisions.

Mutants: the validator's 86 (`v18a.json`, `v18b.json`, from its `muts.json`) run on this tree: 84 killed, the three above each by its new test alone (`v18a.out`), and the two equivalents of the slice's own pass (the story's frames reversed; `resolve` on the dice `SystemRules` holds). Slice 19's
mutants of `pending`'s scene question, respelt for `offered` (`wait19.json`): 6, all killed (`wait19.out`).

Tests: run 130 (127 after slice 19); 131 with `starting a run sets it up with the rule system once`, added after it.

## 26. Slice 19 in detail

Answering and the start: `Input`, `Game.pending`, `Game.step`, `Step` and `Game.start`, in `run.turn`. Two oracles,
in `/private/tmp/claude-501/s/881077021664/scratchpad/slice19/`: slice 18's `oracle-settle.ts` run again on this tree
(`oracle-settle.out`, identical to slice 18's: 106 cases, 1,183 trace lines, whose traces of an answer already hold the
answer's own events), and `oracle-answer.ts` (`base.ts`, slice 18's printing and the croupier, then `cases.ts`;
output `oracle-answer.out`, 40 cases, 83 trace lines): the old engine's `pendingDecision` over thirteen states of the
casino (each top of the stack, with the croupier asking and not, ended), `step`'s refusals (17 cases: nothing waiting
in four ways, another decision in six, an option not offered in six, of the scene's and of the system's), and ten
answers taken (the croupier's cash-in from a wait on top, from `nextDecision` over the story's frame, before the floor
and with nothing stacked; the floor's bet by id and the bar's three choices by place; the goblins' first cost; turning
back to the village). Each prints the refusal's words or the whole trace, how many times the system was asked for a
decision of its own, what the croupier was handed, and what the run waits on after a refusal. The Kotlin expected
traces of the settle tests are regenerated from `oracle-settle.out` by `gen19.py`, slice 18's `gen.py` without the line
that dropped an answer's own events, over slice 18's templates (`tpl/`).

### What was built

```kotlin
// run.turn
sealed interface Input {
    data class Start private constructor(val settings: Map<SystemSetting.Id, Option.Id>)  // invoke copies
    data class Answer(val decision: String, val option: Option.Id)                          // a blank decision refused
}
fun <S, C, N, F, E, P, V, R> Game<S, C, N, F, E, P, V, R>.pending(state: GameState<S, F, R, E>): Pending<F, R>?
fun <S, C, N, F, E, P, V, R> Game<S, C, N, F, E, P, V, R>.step(
    state: GameState<S, F, R, E>, answer: Input.Answer): Step<S, F, R, E, V>
fun <S, C, N, F, E, P, V, R> Game<S, C, N, F, E, P, V, R>.start(seed: Seed, start: Input.Start): Turn<S, F, R, E, V>
sealed interface Step<out S, out F, out R, out E, out V> {
    class Taken<…>(val turn: Turn<S, F, R, E, V>)
    sealed interface Refused : Step<Nothing, Nothing, Nothing, Nothing, Nothing> {
        data object NothingWaiting
        data class AnotherWaiting(val waiting: String, val answered: String)
        data class NotOffered(val option: Option.Id)
    }
}
```

- **`pending(state)`**, read off the state alone: none once the story has ended, asking nothing; the system's decision
  waiting on top, asking nothing; none under the system's own frame, asking nothing; with the story's frame on top,
  what `nextDecision` gives, or none; with nothing on top, what `nextDecision` gives, else what the scene offers
  (`Ending` and `DeadEnd` are none: only settling records the end). The scene is asked through a `SystemRules` over
  the state's system and play dice, as settling asks it; asking rolls nothing.
- **`step(state, answer)`**: refused, in this order, when nothing waits (`NothingWaiting`), when the decision waiting
  has another id (`AnotherWaiting(waiting, answered)`), when the decision does not offer the option (`NotOffered`).
  Otherwise the answer's events are `FramePopped` when a `Stacked.Waiting` is on top, then `FramePushed` of the
  decision's frame for the answer (`Decision.answered`): `Stacked.Story` for the scene's, `Stacked.System` for the
  system's. They are folded and handed to `settle` as what brought the run there, so the turn's events begin with
  them: `Taken(turn)`. A refused answer changes nothing: the state is a value, and nothing of the decision runs.
- **`start(seed, start)`**: `settle(opening.state, [RunStarted])`, the opening with `start.settings`.
- **The test driver** (`fixtures/Answering.kt`): `started` calls `start` with nothing chosen, `answered` calls `step`
  with the id of the decision the turn stopped on and fails the test on a refusal. `fixtures/Choices.kt` builds the
  frame a scene's decision gives for an answer through a one-scene adventure, since `StoryFrame.ResolveChoice`'s
  constructor is the story's own.

### Architecture changes

Made in `architecture.md`: `run.turn` gains the edge `run.turn -> run.start` (`start` settles `opening`), drawn in
3.6's flowchart and import note and in the generated graph; 3.6's planned table keeps only the system's own turns for
`run.turn`; section 4's `Game` box, 4.1's `Game` row and 5.4's prose name `pending`, `step` and `start`; `Input` and
`Step` join the game state view (`ArchitectureSettings.kt`); section 6 draws `step` as built, with `pending`'s branches,
the three refusals in their order and the answer's events, and settles the open point of what an answer records
(section 8). `kotlin/CLAUDE.md`'s layout line for `domain/run` names the turn.

### Where the plan and the old engine disagreed or the plan was open, and what was decided

1. **`pending` asks the system's `nextDecision`**, which the plan's line ("the decision on top of the stack, else the
   story's") leaves out and the old engine's `pendingDecision` does (14.4, from 25). `step` asks through `pending`, so
   an answer asks the system once more before it settles: the goblins' first answer asks 11 times (10 in settling), the
   floor's condition is asked three times over a bet and a return from the bar (once more when the bet is checked).
   Both counts are the old engine's.
2. **`step` refuses for the first thing wrong**, the id before the option: an answer to another decision with an option
   that is none either is `AnotherWaiting`, as the old engine says "Expected an answer to …".
3. **The result is `Step`**: `Taken(turn)`, and `Refused` a sealed interface of the three reasons, where the plan has
   `Stepped(turn)` or `Refused(reason)`. A refusal holds no state: the state handed in is a value and is the state as
   it was. The reasons hold the parts of the old engine's words, not the words (14.4).
4. **`start(seed, Input.Start)`**, where the plan has `start(seed, settings)`: the start input is then read in main code
   (rule 5); the seed is not an input, as in the old engine, whose start input holds only the settings (it is the
   save's header, 21).
5. **What an answer records**, open in the architecture's section 6: the old engine's `answerEvents`, the pop of a
   decision that waited on top and the push of its frame. No event names the answer; the log keeps the input (21).
   The pop is decided by an exhaustive `when` over the top of the stack, not by comparing it to the decision.
6. **`Input` moves to `run`** (section 0.3): `run.turn.Input`, with both cases.
7. **`wouldEnd` and `typedAnswer`** are not ported: the first is the smart bot's (milestone B, D30), the second S8.

### Deliberate differences from the old engine

- **A blank answer cannot be built.** `Input.Answer`'s option is an `Option.Id`, which refuses a blank id, and its
  decision id refuses a blank one: the old engine refuses `""` as `Unknown option ""` or another decision. The driver
  that builds an answer takes the option from the decision (22).
- **The refusal's words are not held** (above); whoever shows one renders them (14.4).

### Rule 5: readers

| Member | Reader in main code | Behaviour test |
|---|---|---|
| `Input.Start`, `Input.Answer` | `start`, `step` | `StartTest`, every `turn` test through the driver, `InputTest` |
| `Input` | `LogEntry`, `replay`, `resume` (21, built) | `InputTest`, `ReplayTest`, `ResumeRefusedTest` |
| `pending` | `step`; 22 (`Session.pending`) | `WaitingTest` |
| `step`, `Step` | 22 (`Session.answer`) | `StepTest`, `StepRefusedTest`, `StepRefusedEqualityTest`, the driver |
| `start` | 22 (`StartRun`) | `StartTest`, `SettleOpeningTest`, the driver |
| `Croupier.decided` (test) | | `WaitingTest` |

### Oracle

| Cases | What |
|---|---|
| 106 | slice 18's, run again: the same output, now compared whole (the answers' own events kept) |
| 13 | `pendingDecision`: a wait on top, alone and over the system's frame with the croupier asking; the system's frame on top, asking and not; the story's frame on top, asking and not; nothing on top, asking, not (the floor, with no marks and with two), a scene with no choices, every choice closed; ended, with nothing and with a wait on top |
| 17 | refusals: another decision than the floor's, with an option that is none too, the cash-in's while the floor waits, the floor's while the cash-in waits, the road's while a cost waits, another than the road's; options `99`, `vip` (closed), `0` (by place, every choice having an id), `fold` (to the cash-in), `giveUp` (to a cost), `99` to the road; nothing waiting with the system's frame on top, with the story's frame on top, once the casino and the goblins have ended |
| 10 | answers taken: the cash-in between the bets (over the story's frame), before the floor (over its entry), with nothing stacked, waiting on top; the floor's bet; the bar's `0`, `1`, `2`; the goblins' first cost; the village |

The Kotlin tests compare 33 traces whole (the 29 of slice 18, each answered one now with the answer's events first,
and four of `StepTest`) and every `DiceRolled` in them, and the refusals and pending decisions of the cases above.
The settle traces are unchanged but for those first lines: generating every template with slice 18's `gen.py` and with
`gen19.py` from the same output differs only by them, and by the test of a cash-in with nothing stacked, whose
expected trace was written by hand as the settle's alone (`[popped]`) and is now the oracle's.

### Tests

Kernel 217, story 201, run 127 (was 94), d6 21, tools/architecture 29.

| File | Tests |
|---|---|
| `turn/WaitingTest.kt` | `a run whose story has ended waits on nothing and asks the rule system nothing`; `a run waits on the rule systems decision on top and does not ask it for another`; `a run with the rule systems own frame on top waits on nothing and asks the rule system nothing`; `a run with the storys frame on top waits on a decision the rule system asks for once`; `a run with the storys frame on top and nothing asked for waits on nothing`; `a run with nothing on top waits on a decision the rule system asks for and the scene is not asked`; `a run with nothing on top and nothing asked for waits on what the scene offers`; `the scene asks the rule system about its choices with the run as it stands`; `a run in a scene that offers nothing waits on nothing` |
| `turn/StepRefusedTest.kt` | `an answer to a run whose story has ended is refused as nothing waits`; `an answer to a run with the rule systems own frame on top is refused as nothing waits`; `an answer to a run with the storys frame on top and nothing asked for is refused as nothing waits`; `an answer to another decision than the scenes is refused naming both`; `an answer to the rule systems decision while the scenes waits is refused`; `an answer to the scenes decision while the rule systems waits is refused`; `an answer to the scene left behind while a cost waits is refused`; `an answer to another decision is refused for that though its option is none either`; `an option the scene does not offer is refused`; `a choice closed to the party is refused as not offered`; `a choice with an id is not answered by its place`; `an option the rule systems decision does not offer is refused though the decision would take any`; `a cost that is none of the costs is refused` |
| `turn/StepTest.kt` | `a choice without an id is answered by its place`; `the rule systems decision waiting on top is taken off and its frame put on`; `a decision the rule system asks for by its own rules is answered over the storys frame`; `a decision the rule system asks for by its own rules is answered onto an empty stack` |
| `turn/StartTest.kt`, `turn/InputTest.kt`, `turn/StepRefusedEqualityTest.kt` | `a run is started with the settings chosen for it`; `starting a run sets it up with the rule system once`; `two inputs that say the same are equal`; `an input differs from one that says anything else`; `a start keeps its settings when the callers map changes`; `an answer to no decision is refused`; `two refusals for the same reason are equal`; `a refusal differs from one for anything else` |

Changed: every answered trace of `SettleGoblinAmbushTest`, `SettleHauntedHouseTest`, `SettleOrderTest`,
`SettleStopsTest`, `SettleSystemDecisionTest` and `SystemRulesTest` begins with the answer's own events;
`SettleSystemDecisionTest`'s goblins count 11 (the answer's check, then settling's 10); `SystemRulesTest`'s
`the scene asks the rule system each condition once each time it is asked what it offers` (renamed) has three asks;
`SettleStopsTest`'s limit run has 19,999 events.

### Mutation pass

One mutant at a time in two copies of `kotlin/` under the scratchpad (`slice19/clone`, `clone2`), never in the
worktree, `nice -n 15 gtimeout 10m` each, `:reroll-domain:run:jvmTest`. Runner `mut19.py` (slice 18's, with a second
replacement where a mutant needs one); list `muts.py` (`muts19.json`); verdicts with every killing test in
`muts19.out` and `fix19.out`.

**Own: 49 mutants, 47 killed, 2 equivalent.** One (`Input.Start` not a data class) did not compile as first spelt,
the `@ConsistentCopyVisibility` left on it, and was respelt without it (killed).

- `Input`, 5: the settings not copied; `Start`, `Answer` not data classes; a blank decision accepted; another message.
- `Step`, 2: `AnotherWaiting`, `NotOffered` not data classes.
- `pending`, 14: the end not checked; the wait on top as none, or the system asked first; the system asked under its
  own frame; not asked over the story's frame, the scene offered there too; asked twice over the story's frame and on
  an empty stack; not asked on an empty stack; the scene asked first; the scene asked twice; the scene's decision lost;
  the scene asked with another state's marks; the system asked with another state.
- `step`, 21: nothing waiting taken; no refusal for the scene's or the system's decision; the id not checked; the
  option checked first; the ids swapped; `resume.answered` for the scene's and for the system's decision; that with
  no `accepts` check; never popping; popping over the story's frame and over anything; the pop after the push; the
  push twice, for each; not folded; the events not handed to `settle`; folded twice; `pending` asked twice; the
  events reversed.
- `start`, 4: the settings dropped; not settled; the opening not recorded; recorded twice.
- Called twice (`twice19.json`, `twice19.out`), 3: `settle` twice in `step` and in `start`, killed by the counts of
  asks; `opening` twice in `start` survived (the world dice are reseeded, so the run comes out the same) and is killed
  by `starting a run sets it up with the rule system once`, added for it (the old engine asks `createRun` once:
  `oracle-setup.ts`).

Survivors on the first run, and what came of each (`fix19.out`):

- **Closed: the scene asked with another state's marks.** Every pending test stood at no marks; `the scene asks the
  rule system about its choices with the run as it stands` stands at two (oracle row added: 40 cases).
- **Equivalent: `resume.answered` in place of `Decision.answered`, for the scene's decision and for the system's.**
  `step` checks `accepts` before answering, so the check `Decision.answered` adds never refuses. The mutant that also
  drops the `accepts` check dies by `an option the rule systems decision does not offer is refused though the decision
  would take any` and the other `NotOffered` tests: that is the pin of 14.4.

**Carried:** slice 18's 86 (`carried18.json`: `muts18a`, `muts18b`, `rerun18`, `twice18`), run again because every
one of their killing tests now goes through `step` and `start`: 84 killed, and the same two equivalents as section 25
(the story's frames reversed; `resolve` on the dice `SystemRules` holds); verdicts in `carried18.out`. Slices 16's and
17's lists were not run again: no file they mutate, and no test that killed them, changed here.

### Owed to later slices

| Slice | What |
|---|---|
| 20 | Built (section 27): `settle` answers a decision for an actor who is not the player by the policy; `pending` stays as it is. |
| 21 | Built (section 28): `LogEntry(input, events)` holds an `Input`; `replay` logs each `Step.Taken`'s turn's events. |
| 22 | `Session.answer` builds `Input.Answer` from the pending decision's id and an option of it, and renders a refusal. The session's confirmation of a choice that surely ends the adventure (the old engine's `wouldEnd(…, true)` in its shell) is 22's, or the UI's (validator round). |
| 21, 28 | 21: built (section 28), by construction: a domain `Save` cannot hold a blank answer or option. 28: reading one from a file is a finding of an unreadable save, not a crash (validator round). |

### For the D&D track, when it merges this

- An answer to a D&D decision is checked against its options before its resume is asked, so a resume never sees an
  option the decision does not offer.
- `pending` asks `nextDecision` before every answer, as settling does: a D&D system's `nextDecision` must give the
  same decision for the same state each time it is asked.
- Nothing of the seam changed.

### Slice 19, validator round

The validator (`/private/tmp/claude-501/s/881077021664/scratchpad/validator19/`: `oracle.ts`, `oracle.out`, `muts2.json`,
`muts3.json`) matched answering with the old engine on 969 trace lines and 74 refusals of its own and failed the slice
on one test gap. Fixed after slice 20 (section 27), in a commit of its own; expected values from
`slice19v/oracle-near.ts` (slice 19's `base.ts`, then `cases.ts`; output `oracle-near.out`, 14 answers).

- **An answer names its decision and its option exactly**: no test saw that. Six mutants loosening `refusal` lived
  (the decision id compared ignoring case, trimmed, or matched by its start; an option by place with its leading zeros
  dropped; the option compared ignoring case or trimmed). `StepNearMissTest`: `an option that only comes near one
  offered is refused as not offered` (`01` on the bar, `BET`, `bet `, ` bet` on the floor) and `an answer to a decision
  id that only comes near the one waiting is refused as another` (`SCENE:FLOOR`, `scene:`, `scene:floo`,
  `scene:floor `, ` scene:floor`), two tables of one behaviour each, every row the old engine's refusal. All six die
  (`slice20/round.out`).
- **`Step.Refused.AnotherWaiting` cannot be built invalid**: both ids non-blank and different, each with a message of
  its own (`AnotherWaitingTest`: `a refusal for another decision cannot be made without two decisions`). Its three
  `require`s, each dropped, die by that test.
- **Renamed**: `InputTest`'s `an answer to no decision is refused`, which tests a constructor, is `an answer naming no
  decision cannot be made`.
- **Recorded** (14.4 and the table above): the old shell's confirmation of a choice that surely ends the adventure
  (`wouldEnd(…, true)`) is owed to 22 or the UI; a typed text answer is refused as no option until S8 (D26); a saved
  log holding a blank answer loads as a damaged save in 21 and 28.

Slice 19's mutants of `Step.kt`, run again since `AnotherWaiting` changed (`step19.json`): 2, both killed
(`slice20/step19.out`).

Tests: run 160 (157 after slice 20).

## 27. Slice 20 in detail

The system's own turns: the policy's answer for an actor the player does not control, and the adventure's end on a
defeated party, in `run.turn`. One oracle, in `/private/tmp/claude-501/s/881077021664/scratchpad/slice20/`:
`oracle-policy.ts` (`base.ts`, slice 19's printing and the croupier with the skirmish's names and `PartyDefeated`
added, then `cases.ts`; output `oracle-policy.out`, 55 cases, 491 trace lines; `kt.py` prints a case's trace as the
Kotlin tests spell it). It runs the old engine's `startRun` and `step` over the arena under the skirmish (five seeds
fought through, one waited through, a fight under way with nothing stacked at no hits and at three, a monster that
cheats on its reaction and on its turn, a skirmish that routs the party with no defeat planned and with one) and over
the casino under a croupier that tells of the party's defeat (by the first bet, after a mark, before a mark, twice,
with an opening for the game master, with a deal wanted, in a deal, on a roll for the house, as a brawl starts). Each
prints the whole trace, the decision the run stopped on, what is left on the stack, how many times `nextDecision` and
`decidePolicy` were asked, and what the skirmish's policy was handed; or the words thrown.

### What was built

```kotlin
// run.turn, Policy.kt
internal fun <S, C, N, F, E, P, V, R> Game<S, C, N, F, E, P, V, R>.byPolicy(
    decision: Decision<F, R>, state: GameState<S, F, R, E>, dice: SeededDice): List<Happened<S, F, R, E, V>>?
```

- **The policy.** Wherever settling would stop on a decision of the rule system's (one waiting on top, or one
  `nextDecision` gives with the story's frame or nothing on top), it stops only when the decision's actor is the
  player. Another actor's decision is answered by `decidePolicy(decision, state, dice)`, with the run as it stands and
  the piece's dice, in a piece of work of its own that records, in this order: `DiceRolled` when the policy rolled,
  `FramePopped` when the decision waited on top, then `FramePushed` of the decision's frame for the answer. The piece
  pops nothing of its own. An answer that is none of the decision's options is thrown as an `IllegalStateException`
  with the old engine's words, `Policy chose unknown option "<answer>" for <decision id>`, before the decision is
  answered.
- **The party's defeat.** A piece of work whose system told `PartyDefeated` records `AdventureEnded(Defeat)` last of
  all, after its pushes (the director's included), once however many times it was told. The next piece finds the story
  ended and the run stops with what was still to do on the stack, waiting on nothing. Every piece that runs the
  system's handlers is one: its own frame, an effect, a check, the start of an encounter.
- **No new public type.** `takenOff` and `pushed` (`Stepping.kt`) and `rolled` (`Settle.kt`) are internal now, shared
  with `byPolicy`; nothing else of slice 19's main code changed.

### Architecture changes

`run.turn` gains the edge to `kernel.actor` (`ActorId.PLAYER`), in the generated baseline and 3.6's import table. In
`architecture.md`: `run.turn` is built, not built in part (3, 3.6), and 3.6's planned table loses its `run.turn` row;
the module table, section 4's `Game` box and 4.1's `Game` row name the policy; section 6 draws the policy's piece and
the party's defeat as built and lists them among what the steps rest on; section 8 settles where a decision of another
actor is answered. No class view changes (`byPolicy` is internal), so `ArchitectureSettings.kt` is unchanged.
`kotlin/CLAUDE.md`'s layout line and `settings.gradle.kts`'s module comments name the system's own turns as built.

### Where the plan and the old engine disagreed or the plan was open, and what was decided

1. **A decision for another actor waiting on top is answered too.** The plan names only `nextDecision`; the old
   engine's `waitingDecision` gives the decision waiting on top first, and the policy answers either. The skirmish
   asks the monster how it meets the player's blow by a `Next.Ask`, so its policy answers a decision waiting on top.
2. **What the policy's piece records** is the old engine's `handle(false, …)` over `answerEvents`: its rolls come
   before the pop of the decision that waited on top, the reverse of a frame's piece, whose pop comes first. It is
   not routed through `worked`.
3. **The unknown option is checked before answering**, with the old words, so `Decision.answered`'s own refusal never
   speaks.
4. **`pending` is unchanged.** The old engine's `pendingDecision` does not look at the actor, and `pending` does not
   either: a settled run never stands where another actor's decision comes next, since settling answers it, so
   `pending` gives one only for a run handed in unsettled.
5. **`PartyDefeated` is read off what the system made** (`made.events`), as the director is; the story never tells
   it, and the policy's piece holds only the answer's own events, so the two agree with the old engine, which reads
   all a piece produced.
6. **`defeatContinues` is no deliberate difference.** The plan recorded the loop not reading it as one; the old loop
   does not read it either. The system is told it at an encounter's start and decides whether to tell of a defeated
   party or end the encounter in defeat (the routed skirmish does both, `PartyDefeatedTest`).
7. **S7 stays Later (D41).** A player's decision marked to be answered by the policy has no reader on this branch, so
   no `policy` flag is added; every decision for the player stops the run.
8. **The test system is the skirmish** (`fixtures/Skirmish.kt`, the arena in `fixtures/Arena.kt`), ported from the
   old engine's inline turn-based system of "a turn-based system with interrupts", d6-typed like the croupier, with its
   twin in the oracle. Changed from that system so each part of the policy's seam is read: every turn offers `act` and
   `wait`; an attack by either side asks the other how they meet it, so the monster's reaction waits on top; the
   monster's policy opens `decision.resume` (a `Cue`) by an exhaustive `when`, attacks on its turn until two blows have
   been blocked, rolling nothing, and rolls a d6 to meet a blow, blocking when it rolls above the blows that hit; it
   records what it was handed (`Policed`). A skirmish that routs tells of the party's defeat as an encounter starts, or
   ends the encounter in defeat where the adventure plans one; a monster that cheats answers `flee`. The old test's
   first two cases are `a decision for an actor the player does not control is answered by the rule systems policy`
   and `a fight run through to its last round goes on with the rest of the choice`; "party defeat" is
   `PartyDefeatedTest`; the third case (a save made mid-attack) is slice 21's.
9. **The croupier is unchanged**: its `Call` already tells any narrative event, so the casino's defeats need nothing
   new.

### Deliberate differences from the old engine

None new. Section 25's "`Told(PartyDefeated)` does not end the adventure, until slice 20" is removed: the loop now
ends it as the old engine does.

### Rule 5: readers

| Member | Reader in main code | Behaviour test |
|---|---|---|
| `byPolicy` | `settle` | `PolicyTest`, `PolicyNothingStackedTest`, `PolicyRefusedTest` |
| `takenOff`, `pushed`, `rolled` (now internal) | `step`, `byPolicy`; `settle`, `byPolicy` | as before, and the policy's traces |
| `decidePolicy`'s `decision`, `state` and `dice`, `nextDecision`'s typed decision | `byPolicy`, `settle` | the skirmish's `Policed` and the rolls in every policy trace |
| `Skirmish.policed`, `Policed` (test) | | `PolicyTest`, `PolicyNothingStackedTest` |

### Oracle

| Cases | What |
|---|---|
| 5 × 5 | the arena under the skirmish from `t`, `mid`, `arena`, `u`, `v`: started, the fight chosen, then act, block, act |
| 6 | the same from `t`, the player waiting each turn and taking each blow |
| 5 | a fight under way with nothing stacked, the player's turn due: no hits (act, block) and three (act, take, act) |
| 6 | the cheating monster, on its reaction and on its turn: each started, the fight chosen, and the answer that makes it cheat |
| 4 | the routed skirmish, with no defeat planned and with one, each started and the fight chosen |
| 9 | the casino's defeats, each from `chips`, one answer |

The Kotlin tests compare 16 traces whole (171 trace lines, every `DiceRolled` in them), what the skirmish's policy was
handed in two runs, the decisions a fight stops on in turn, the stack, the decision and the scene a routed run is left
with, and the two words thrown.

### Tests

Kernel 217, story 201, run 157 (was 131; 156 at the slice's commit, with `each turn of a fight the player attacks
through stops on the decision that comes next` added after), d6 21, tools/architecture 29.

| File | Tests |
|---|---|
| `turn/PolicyTest.kt` | `a decision for an actor the player does not control is answered by the rule systems policy`; `the rule systems policy is handed each decision with the fight as the work before left it`; `the rule systems policy answers nothing for the player`; `a fight run through to its last round goes on with the rest of the choice`; `a player who waits lets the monster take its turn by its policy`; `each turn of a fight the player attacks through stops on the decision that comes next`; `each turn of a fight the player waits through stops on the decision that comes next` |
| `turn/PolicyNothingStackedTest.kt` | `a decision the rule system asks for with nothing stacked is answered by its policy with nothing taken off`; `the rule systems policy is handed the fight as it stands with nothing stacked`; `the policys answer puts on the frame the decision gives for that answer` |
| `turn/PolicyRefusedTest.kt` | `an answer the policy gives to the monsters reaction that is none of its options stops the run`; `an answer the policy gives on the monsters turn that is none of its options stops the run` |
| `turn/PartyDefeatedTest.kt` | `a party defeated as the fight starts ends the adventure in defeat once what comes next is put off`; `a party defeated stops the run with the rest of the choice still stacked`; `a party defeated leaves the run waiting on nothing`; `a party defeated leaves the story in the scene the fight began in`; `an encounter lost without the party defeated goes on into what the adventure planned for the loss` |
| `turn/PartyDefeatedCasinoTest.kt` | `a party defeated by an effect ends the adventure once the rest of the effects are put off`; `a party defeated after another event ends the adventure all the same`; `a party defeated before another event ends the adventure all the same`; `a party told defeated twice ends the adventure once`; `a party defeated with an opening for the game master ends the adventure after the director is put off`; `a party defeated where the rule system wants a deal next ends the adventure with the deal never run`; `a party defeated in the rule systems own frame ends the adventure`; `a party defeated on a roll for the house ends the adventure after the check is resolved`; `a party defeated as a brawl starts ends the adventure with its end still awaited` |

Fixtures: `Skirmish.kt` (`Bout`, `Fought`, `Move`, `Cue`, `turnOf`, `reactionOf`, `MONSTER`, `ACT`, `WAIT`, `BLOCK`,
`TAKE`, `Policed`, `Skirmish(routs, cheats)`), `Arena.kt` (`anArena(onDefeat)`, `anArenaFight`, `aRunInTheArena`).

### Mutation pass

One mutant at a time in two copies of `kotlin/` under the scratchpad (`slice20/clone`, `clone2`), never in the
worktree, `nice -n 15 gtimeout 10m` each, `:reroll-domain:run:jvmTest`. Runner `mut20.py` (slice 19's, taking several
replacements a mutant); list `muts20.py` (`muts20.json`); verdicts with every killing test in `muts20.out` and
`round.out`.

**Own: 41 mutants, 38 killed, 3 equivalent.**

- `byPolicy`, 17: the player's check negated, gone, always true; the policy on dice of its own, asked twice; the answer
  not checked, the check negated, another message; the first option answered whatever the policy said; the rolls
  dropped, recorded when there are none; nothing taken off, always something taken off; the pop before the rolls, the
  push before the pop, all of it reversed; the push twice.
- The policy's three call sites in `settle` (a decision waiting on top, one asked over the story's frame, one asked
  with nothing stacked), 13: each on the settle's start state, each on dice of its own, each never answered by the
  policy; with nothing stacked, the scene asked in the same piece after the policy; over the story's frame, the frame
  run after the policy; the policy asked twice; `nextDecision` asked twice with nothing stacked.
- The party's defeat, 11: never; always; on a game master's opening; once for each telling; only when told first;
  only when told last; as an ending; before the pushes; between the director and what comes next; before the story's
  events; with the stack cleared.

Survivors on the first run, and what came of each (`round.out`):

- **Closed: the defeat only when told last.** Every defeat was told last of what its piece told; `a party defeated
  before another event ends the adventure all the same` tells it before a mark (oracle row added: 55 cases).
- **Equivalent: the policy on dice of its own, at each of the three call sites.** The piece's dice are made from where
  the play dice stand at the top of the piece, and nothing rolls on them before the policy; dice of its own made there
  roll the same and are the ones recorded. (Inside `byPolicy`, dice of its own that are not recorded die by every
  policy trace.)

**Carried:** every mutant of slices 18's and 19's lists, and of slice 18's validator round, on `Settle.kt` and
`Stepping.kt` (`carried.json` from `carried18`, `muts19`, `twice19`, `wait19`, `fix19`, `v18a`, `v18b`, `twice19b`):
113, of which 12 were respelt for the lines this slice changed (`respelt.json`, and `popped-last`, whose second
replacement now lands after the defeat): 110 killed, and the three equivalents of sections 25 and 26 (the story's
frames reversed; `resolve.answered` for the scene's and for the system's decision). Verdicts in `carried20.out` and
`carried20b2.out`. Slices 16's and 17's lists, and slice 18's mutants of `SystemRules.kt`, were not run again: no file
they mutate changed here.

### Owed to later slices

| Slice | What |
|---|---|
| 21 | Built (section 28): the policy's piece is logged like any other, its rolls compared by `ReplayTest` (`a replay of a fight logs the policys rolls where the run rolled them`); the save made in the middle of an attack is `ResumePlayOnTest`'s. |
| D41 | S7: a player's decision marked to be answered by the policy. |

### For the D&D track, when it merges this

- `settle` stops only on a decision whose actor is `ActorId.PLAYER`; a D&D decision for a monster or a companion,
  from `nextDecision` or asked by a `Next.Ask`, is answered by `decidePolicy` with the run as it stands and the piece's
  dice, whose rolls are recorded. An answer that is none of the decision's options stops the run.
- Telling `PartyDefeated` ends the adventure in defeat once the piece's pushes are recorded; whether a defeat ends the
  run or the encounter (`defeatContinues`) is the system's to decide, as before.
- Nothing of the seam changed.

### Slice 20, validator round

The validator (`/private/tmp/claude-501/s/881077021664/scratchpad/validator20/`: `oracle.ts`, `m/A.jsonl`, `m/B.jsonl`,
`mut-oracle.py`) matched the policy with the old engine on 8,197 trace lines of its own (655 cases, 911 policy calls)
and failed the slice on a gap in the fixture and the section 6 diagram. Fixed in a commit of its own, after the merge of
the black-box branch and before slice 21; expected values from `slice20v/oracle-v.ts` (slice 20's oracle, its
skirmish given companions; output `oracle-v.out`, 87 cases, 967 trace lines; slice 20's 55 cases come out as before,
but for the state's empty `companions`).

- **The policy's state and dice were seen only in the first piece of a settle.** Five mutants lived: the policy asked
  only for the monster (`P03`); a decision waiting on top handed the settle's starting state (`S07`) or dice (`S10`);
  one `nextDecision` gives over the story's frame (`S11`) or with nothing stacked (`S12`) handed the settle's starting
  dice. The skirmish's turn policy rolled nothing, and the only other actor's decision waiting on top came first in
  its settle. The skirmish now draws the player's companions from `RunSetup.party` (`Bout.companions`) and puts them
  between the player and the monster; a companion's turn policy rolls a d6 and attacks above 3, and its blow asks for
  the monster's reaction. The arena's party is the player alone unless given (`Party(1)`), so every earlier trace is
  unchanged; `anArenaFightWithACompanion` gives one companion. `PolicyCompanionTest`: `a companions turn is answered by
  the rule systems policy with the dice the work before left`, `the rule systems policy is handed each decision with
  the fight as the work before it left it`, `a companions turn asked for with nothing stacked is answered with the dice
  the work before left`. All five die, each only by these (`slice20v/five.out`). The monster's turn policy still rolls
  nothing: the companion's turn reads each call site's dice, so a second rolling turn would add nothing a test sees.
- **The section 6 diagram never rendered**: a bare `;` ends a Mermaid sequence statement. Written as `#59;` in the
  merge of the black-box branch (`bc0869e`); every block of `architecture.md` renders.
- **The resume from a save made mid-attack** is slice 21's, built there (section 28).
- **Rule 9**: `StepNearMissTest`'s two tables have an expected column of their own. Renamed for what the engine does:
  `the monster takes a blow when its roll comes no higher than the blows that have hit` is `the policys answer puts on
  the frame the decision gives for that answer`; `a defeat the adventure planned for carries on into what it planned`
  is `an encounter lost without the party defeated goes on into what the adventure planned for the loss`.

Tests: run 163 (was 160).

## 28. Slice 21 in detail

The log, its fold, replay, what a save holds, and resume, in `run.log`. What a save holds follows the owner's open
decision [#242](https://github.com/yonatankarp/re-roll/issues/242)'s recommendation, built on until it is overruled: a
save holds the log, each input with the events it brought about, so a run taken up again never rolls again and a fix to
the rules cannot change what already happened in it. Domain only: no JSON and no files (23, 28), and Kotlin saves are
a clean break, so nothing of the old format, its version or its migrations is ported.

One oracle, in `/private/tmp/claude-501/s/881077021664/scratchpad/slice21/`: `oracle-log.ts` (slice 20's `base.ts`, its
skirmish as it was before slice 20's validator round in `skirmish.ts`, then `cases21.ts`; output `oracle-log.out`, 44
cases). It runs the old engine's `startRun`, `step`, `replayInputs`, `foldEvents`, `createSave` and `loadSave`
(`engine/run/save.ts`) over: the goblins from five seeds (two answers, or four with a cost paid each way from
`ambush`), the house from `hallway` and `letter`, the arena under the skirmish from `mid` and `t` (four answers), the
routed skirmish and the casino defeated by its first bet. For each play it prints the inputs, each entry's trace (445
trace lines in all), whether the replay gives the play's log and state (11 replays, all yes), and at each of 38 fold
points whether the fold of the log so far is the state played to, what it waits on, whether playing on from it gives
the next entry (all yes), and its play dice, scene, stack and system state. Then: the old test's resume from a save
made in the middle of an attack (the block from the save is the live run's, its trace); the words `replayInputs`
throws for seven inputs it cannot play; `loadSave` over twenty saves of the house (each prefix, another system, five
logs with no run start, four started twice, two with both problems, another adventure and seed, entries reversed, the
last dropped) and what it asks the rules while loading; what a replay of the house asks (`createRun` once,
`nextDecision` 26 times); what loading a save made mid-run asks (`nextDecision` once); and a fight cut short with the
monster's reaction waiting on top, which the old engine loads and hands the monster's decision to the player as
pending.

### What was built

```kotlin
// run.log
data class LogEntry<S, F, R, E, V> private constructor(val input: Input, val events: List<Happened<S, F, R, E, V>>)
data class Save<S, F, R, E, V> private constructor(val header: Header, val log: List<LogEntry<S, F, R, E, V>>) {
    data class Header(val system: PluginId)        // validator round: adventure and seed owed to 23 and 30
}
data class Replayed<S, F, R, E, V> private constructor(val state: GameState<S, F, R, E>, val log: List<LogEntry<…>>)
sealed interface Resumption<S, F, R, E> {
    data class Resumed(val state: GameState<S, F, R, E>)
    data class Refused private constructor(val findings: List<Finding>)       // never none
    sealed interface Finding {
        data class AnotherSystem(val saved: PluginId, val playing: PluginId)  // never the same
        data object NoRunStart
        data object StartedTwice
        data object Unsettled
    }
}
fun Game<…>.fold(log: List<LogEntry<S, F, R, E, V>>): GameState<S, F, R, E>?
fun Game<…>.replay(seed: Seed, inputs: List<Input>): Replayed<S, F, R, E, V>
fun Game<…>.resume(save: Save<S, F, R, E, V>): Resumption<S, F, R, E>
```

- **`fold(log)`**: every event of every entry, in order, folded by `Game.apply` from the first, which must be the
  run's start; none when it is not. A later start folds from there, as the old engine's `foldEvents` does. The rule
  system is asked only to fold its own events (`applyEvent`), each once.
- **`replay(seed, inputs)`**: `start(seed, first)`, then `step` for each answer, each logged with its turn's events.
  It throws, with the old engine's words, for inputs that do not begin with a start ("A replay must begin with start"),
  a second start ("A run can only start once"), and an answer the run refuses, said as a player is told it ("No
  decision is waiting", "Expected an answer to … , not …", `Unknown option "…"`).
- **`resume(save)`**: refused for every finding: `AnotherSystem(saved, playing)` when the header's system is not the
  game's; `NoRunStart` when the log is empty, its first input is not the start, or its first entry does not begin with
  the run's start; `StartedTwice` when the log holds two run starts or a start after its first entry. The log being
  sound, the folded state must be settled, or the save is refused as `Unsettled`; otherwise `Resumed(state)`. As
  first built, settled meant that settling it once more would record nothing; since the validator round (below) it is
  read without settling: the story has ended, or a decision for the player waits, and nothing stacked with no scene
  is not settled. Nothing rolls.
- **`Save`** is a domain value: built by whoever keeps a run (23's `Session.saved()`), read by `resume`. Its header was
  first built with the `adventure` and the `seed` beside the system; the validator round removed them (below).

### Architecture changes

`run.log` is a new package of `domain/run`, importing `run.start`, `run.state` and `run.turn`, and nothing imports it.
Generated: its class page, the package graph's three edges, its line in the derived baseline. `LogEntry`, `Save`,
`Replayed` and `Resumption` join the game state view (`ArchitectureSettings.kt`). In `architecture.md`: `domain/run` is
built (section 2's table, section 3's module box and table, the ports box), 3.6 draws `run.log` with its edges and
imports and loses it from the planned table, 4.1's `Game` row and 5.4's prose name the log, and section 6 draws the
save, the load (`resume`: findings, the fold, the settled check) and the replay, and lists them among what the steps
rest on; section 8's turn note records that a save holds the log. `kotlin/CLAUDE.md`'s layout line and
`settings.gradle.kts`'s module comments name the log as built.

### Where the plan and the old engine disagreed or the plan was open, and what was decided

1. **Another adventure's save is not refused here.** The plan lists it among `resume`'s findings, but neither `Game`
   nor `Adventure` knows the adventure's plugin id, and the old engine's `loadSave` checks only the system: its session
   reads the adventure from the save and opens that one. So 23's `LoadRun`, which opens the adventure the save's name
   gives, refuses another adventure's save (14.4). Giving `Game` an id would change every `Game(…)` of slices 16 to 20
   for a check the domain does not need.
2. **The result is `Resumption`**, `Resumed(state)` or `Refused(findings)`, as the plan has it; the findings are nested
   in it, as `Library`'s are.
3. **Every finding is reported**, where the old engine stops at the first: a save of another system with no run start
   is refused for both, and one that begins with an answer and starts later is refused as `NoRunStart` and
   `StartedTwice` (the old engine says only "no run start"). Each alone is the old engine's refusal; `ResumeTest` pins
   both combined cases and their order: the system first, then the log's, as the old engine checks them.
4. **`Unsettled`** (validator note on slice 20): `pending` reads no actor, so it is right only on a settled run; a log
   cut short in the middle of an answer's work would hand the player the rule system's work, or a decision for the
   monster or a companion. The old engine loads such a log and does exactly that (oracle). `resume` refuses the save
   when the folded state is not settled (as first built, when settling it once more would record anything; since the
   validator round, read without settling). A run saved by playing always stands where it
   settled, so every save a session makes passes; checking asks the rules what the run waits on, as the old engine's
   `checkResumable` asks `pendingDecision`, and rolls nothing (`nextDecision` once for the house saved mid-run, the
   old engine's count).
5. **Not checked on load**, by 0.1: `checkFrame`, `checkResume`, `checkResumable`'s frame checks and the schema
   checks. A Kotlin save is typed: whatever 28 reads is already a frame of the system's own classes.
6. **The blank answer** (14.4, from 26's validator round): a domain `Save` cannot hold one, since neither
   `Input.Answer`'s decision id nor `Option.Id` can be built blank (`InputTest`); 28 turns the failed construction
   into a finding of an unreadable save.
7. **`replay` renders a refusal** in the old engine's words: it is the first main code to say one (14.4). The words
   are the bot's failure message (30).
8. **`fold` is public**, as the plan names it; its reader in main code is `resume`.
9. **No equality for `Turn` or `Step.Taken`**: replay compares `Replayed` whole and the tests compare a turn's parts.

### Deliberate differences from the old engine

- **Every finding** is reported, not only the first (above).
- **`Unsettled`**: a log that leaves the run unsettled is refused, where the old engine loads it.
- **Not ported**: the save's format version and migrations, its system version and plugin list with hashes and their
  warnings (28 decides), "The save is damaged" (rules that throw while folding; 14.4), and the check of another
  adventure (23).

### Rule 5: readers

| Member | Reader in main code | Behaviour test |
|---|---|---|
| `LogEntry`, `input`, `events` | `fold`, `resume`, `replay`; 22 (`Session`'s log) | `FoldTest`, `ReplayTest`, `LogEntryTest` |
| `Save`, `header`, `log`, `Header.system` | `resume` | `ResumeTest`, `ResumeRefusedTest`, `SaveTest` |
| `Header.adventure`, `Header.seed` | removed in the validator round (below), owed to 23 and 30; first written as none in 21: a recorded exception to rule 5, since the plan fixes the header's shape here and its readers are 23 (`LoadRun` opens the adventure and refuses another's save; the session plays on from the seed) and 30 | `SaveTest` (equality only) |
| `fold` | `resume` | `FoldTest` |
| `replay`, `Replayed` | 22 (`ReplayRun`), 30 (the bot's check) | `ReplayTest`, `ReplayRefusedTest`, `ReplayedTest` |
| `resume`, `Resumption`, its findings | 23 (`Table.load`) | `ResumeTest`, `ResumeRefusedTest`, `ResumeUnsettledTest`, `ResumePlayOnTest`, `ResumeDefeatTest`, `ResumptionTest` |

### Tests

Kernel 217, story 201, run 225 (163 after slice 20's validator round), d6 21, tools/architecture 29.

| File | Tests |
|---|---|
| `log/FoldTest.kt` | `a log folded up to each entry stands where the run stood after it`; `a log folded up to each entry leaves the play dice and the scene where the run left them`; `a fight folded up to each entry stands at the same blow with the same stack`; `a log folded up to each entry keeps the rule systems own state as its events left it`; `a log is folded asking the rule system only to fold its own events each once in order`; `a log that holds nothing folds to no run`; `a log whose first event is not the runs start folds to no run`; `a log whose start is held by a later entry folds from there`; `a log that starts its run again folds from the later start` |
| `log/ResumeTest.kt` | `a save taken up again stands where the run stood when it was saved`; `a save made under another rule system is refused naming that system and the one played`; `taking up a save of an ended run asks the rule system only to fold its own events each once in order`; `a save is taken up whatever adventure and seed it names`; `a save under another rule system with no run start is refused for both`; `a save that begins with an answer and starts its run later is refused for both` |
| `log/ResumeRefusedTest.kt` | `a save whose log holds nothing is refused as having no run start`; `a save whose log begins with an answer is refused as having no run start`; `a save whose first event is not the runs start is refused as having no run start`; `a save whose start holds nothing is refused though its next entry starts the run`; `a save whose first entry is an answer holding the runs start is refused as having no run start`; `a save that starts its run again in an answer is refused as started twice`; `a save that starts its run twice in its start is refused as started twice`; `a save with a second start after its answers is refused as started twice though it holds nothing`; `a save with a second start between its start and its answers is refused as started twice` |
| `log/ResumeUnsettledTest.kt` | `a save that stops with the rule systems own work on top is refused as unsettled`; `a save that stops with a decision for the monster waiting on top is refused as unsettled`; `a save that stops where the rule system asks for a companions turn is refused as unsettled`; `taking up a save of a run waiting on the player asks the rule system once what it waits on` |
| `log/ResumePlayOnTest.kt` | `a fight saved in the middle of an attack waits on the same blow when taken up`; `a fight saved in the middle of an attack blocks the blow as the run that never stopped does`; `a fight saved after any entry plays on to the same end as the run that never stopped`; `a run of the goblins saved after any entry plays on to the same end as the run that never stopped` |
| `log/ResumeDefeatTest.kt` | `a run saved after its partys defeat is taken up ended in defeat with the rest of the choice stacked`; `a run taken up after its partys defeat waits on nothing`; `an answer to a run taken up after its partys defeat is refused as nothing waits`; `a run taken up after its party was defeated by an effect keeps the rest of the effects stacked` |
| `log/ReplayTest.kt` | `a replay logs the start and each answer with what each brought about`; `a replay of a fight logs the policys rolls where the run rolled them`; `a replay of the goblins comes out as the run that was played`; `a replay sets the run up once`; `a replay asks the rule system for decisions of its own as often as the run that was played` |
| `log/ReplayRefusedTest.kt` | `a replay of no inputs is refused as not beginning with the start`; `a replay that begins with an answer is refused as not beginning with the start`; `a replay that starts twice is refused as starting the run again`; `a replay with a start after its answers is refused as starting the run again`; `a replay that answers another decision than the one waiting is refused naming both`; `a replay that answers with an option not offered is refused naming the option`; `a replay that answers after the adventure has ended is refused as nothing waits` |
| `log/LogEntryTest.kt`, `log/SaveTest.kt`, `log/ReplayedTest.kt`, `log/ResumptionTest.kt` | equal, differs on each part, keeps its list when the caller's changes; a refusal for nothing and another system that is the same cannot be made |

Fixtures: `Logged.kt` (`NOTHING_CHOSEN`, `turnsOf`, `logOf`, `D6`, `aSaveOf`, `taken`, `playedOn`), `Archivist.kt`.

The replay points: the goblins from three seeds and the house replayed whole and compared with the play; each prefix
of the house, the fight from `mid` and the goblins from `crows` folded and pinned by the oracle's dice, scene, stack and
system state; the fight from `mid` and the goblins from `ambush` saved after every entry, resumed and played on to the
end (nine points); mid-attack, with the player's blow to meet; after the routed party's defeat and the casino's.

### Mutation pass

One mutant at a time in a copy of `kotlin/` under the scratchpad (`slice21/clone`), never in the worktree, `nice -n 15
gtimeout 10m` each, `:reroll-domain:run:jvmTest`. Runner `mut.py` (slice 20's); list `muts21.json`; verdicts with every
killing test in `muts21.out`.

**Own: 56 mutants, 55 killed, 1 equivalent.**

- `LogEntry`, `Save`, `Header`, `Replayed`, `Resumption`, 13: each list not copied; each not a data class; a refusal
  for nothing and another system that is the same allowed.
- `fold`, 9: from the last event; the last entry dropped; the entries reversed; each entry's events reversed; repeated
  events folded once; the first entry only; no event a start; each entry's last event dropped; and the start folded
  again, equivalent (folding `RunStarted` gives its own state).
- `resume`, 17: the system not checked, the two swapped; each of the three parts of `NoRunStart` dropped; `StartedTwice`
  at three starts or at one, without the later start input, from the third entry, counting the first; a start read as
  none; the settled check dropped, done twice, always failing; the findings reversed; one finding taken as none; the
  run resumed where a second settle leaves it (killed by the count of asks).
- `replay`, 17: from the last input; the start replayed as an answer; an answer skipped; the start logged without its
  first event; the answers not logged, logged twice, logged with the start's input, logged before they are stepped;
  the log reversed; started twice; each answer stepped twice (killed by the count of asks); the state where it
  started; each of the five messages.

Slices 16 to 20's lists were not run again: no main file they mutate changed. Slice 20's validator round changed its
fixtures only, and the five mutants it found alive all die (`slice20v/five.out`).

### Owed to later slices

| Slice | What |
|---|---|
| 22 | `Session` keeps the log (`LogEntry` per input) and compares by value; `ReplayRun` is `replay`; the session renders a refusal (`replay`'s words are the old engine's). |
| 23 | `Session.saved()` builds the `Save`; `LoadRun` opens the adventure the save's name gives and refuses another adventure's save; `Table.load` is `resume`, its findings with the `SaveFormat`'s. Built (section 30). |
| 28 | The JSON of `Save`: what the old format held beyond the domain's header (versions, plugins and hashes) is 28's to decide; a blank answer or option read from a file is a finding of an unreadable save. |
| 30 | The bot's check: `replay` of the session's inputs equals the session (`Replayed` compared whole); a thrown replay is the run's failure, in its words. Built (section 38): `Outcome.Ended.Replay`, `Same`, `Diverged` or `Refused(said)`; compared by what each would save since slice 30's validator round (section 39). |

### For the D&D track, when it merges this

- A save holds every event a D&D run records, so each D&D event, frame, resume and its state need value equality and,
  in 28's adapter, a JSON form (`SystemJson`).
- Taking a run up again asks `nextDecision` (and `holds`, for the scene's choices) once, as `pending` does, whether
  the save is settled or not (since the validator round; the first build ran `settle` to completion on throwaway dice
  for an unsettled save, so a stateful system saw its frames run and its policy asked at load): a D&D system must
  answer them from the state alone, and rolls nothing there.
- Nothing of the seam changed.

### Slice 21, validator round

The validator ran its own oracle over 619 save points and 10,062 cuts of its own adventure (`validator21/`) and
reported FAIL on two cheap fixes; this round makes them, with what it asked recorded. Built after slice 22, on top of
its commit, since slice 22 was in the tree when the report came.

1. **`resume` is total.** Two paths threw where they should refuse:
   - A start cut once the opening's frame is taken off and before the start scene is entered (nothing stacked, no
     scene, no ending) threw "The run has no current scene" from the story's `offer`; the old engine refuses it ("The
     save can't find what it was waiting on: The run has no current scene"; `slice21v/oracle-cut.ts` over the goblins
     from road, cut after `runStarted, framePopped`). Kotlin refuses it as `Unsettled`
     (`ResumeUnsettledTest`, `a save cut before its first scene is entered is refused as unsettled`). The validator's
     120 such cuts now all refuse, and its other 9,942 cuts give what they gave (`slice21v/out/kt-cuts.out` against
     `validator21/out-final/kt-cuts.out`: 120 lines changed, each from "threw" to "refused unsettled").
   - A log cut with the monster's reaction waiting on top, taken up under a monster whose policy answers with no
     option of its own, threw "Policy chose unknown option" while the settled check ran the policy; the old engine
     loads it and hands the monster's decision to the player. Kotlin refuses it as `Unsettled` (the deliberate
     difference already recorded), now without asking the policy (`a save waiting on a decision for a monster that
     would cheat is refused as unsettled without asking it`). No test name or comment names the old engine: its values
     are cited here only.
   The settled check no longer settles: a run is settled when its story has ended, or a decision for the player waits,
   read as `pending` reads it (a story's decision is always the player's), and a run with nothing stacked and no
   scene is not. That is the old check's meaning (settling records nothing exactly then), with no work run, no policy
   asked and nothing rolled. A run the rule system stops before its first scene, waiting on the player, is settled:
   the croupier asking to cash in at the start is taken up where it stood, as the old engine loads it
   (`slice21v/oracle-asked.ts`; `ResumeTest`, `a save of a run the rule system stopped before its first scene is taken
   up where it stood`). `nextDecision` is still asked once for a save waiting on the player.
2. **`Save.Header` is `Header(system)`** (rule 5): `adventure` and `seed` had no reader. 23 adds `adventure` with
   `LoadRun`'s check of another adventure's save, and 23 or 30 the seed with its reader (14.4). `ResumeTest`'s `a save
   is taken up whatever adventure and seed it names` went with them; `SaveTest` lost its two rows.
3. **Rule 9.** `LogEntryTest`, `SaveTest`, `ReplayedTest` and `ResumptionTest` write each table's expected column out
   row by row. `ResumeDefeatTest` takes the run up in each test's `// When`.
4. **Rule 6.** Beside each test whose expected value is the engine's own play, one pinned to the old engine's values
   (`slice21/oracle-log.out`): `ReplayTest`, `a replay of the goblins ends on the safe road on the dice each seed last
   rolled`; `ResumeTest`, `a save of the house taken up again waits on the choices of the scene the run had come to`;
   `ResumePlayOnTest`, `a fight saved after any entry and played on ends at the end scene on the dice it last rolled`
   and `the goblins saved after any entry and played on end on the safe road on the dice they last rolled`. `FoldTest`'s first already has its pinned twin, `a log folded up to each entry leaves the play dice and the
   scene where the run left them`.
5. **Recorded for later.**
   - (28) A log cut in the middle of a piece of work that lands on a state that looks settled resumes in both engines
     and loses the rest of the piece. A cheap check that rolls nothing, for 23 or 28: each answer's decision id equals
     the id `pending` gives on the fold before it.
   - (23) A public `Resumed` is no proof that a save was checked: `Table.load` must make sessions only from `resume`.
   - `kotlin/testing/blackbox/differences.json` lists "every finding reported" and `Unsettled`, each `visible: no`.

Tests: run 231 (was 225): two cuts and the croupier's start in, the adventure-and-seed test out, four pinned twins
in (the goblins' replay, the house's pending, the fight's end and the goblins' end). Mutation pass over the
changed main code (`slice22/muts21v.json`, `muts21v.out`, `rerun21v.out`): 15 mutants of the settled check and the
header; 13 killed at once; a guard that read the scene alone survived and died to the croupier's start; and the
story's decision read by its actor was equivalent, since the story asks only the player, so the code now says so and
its two mutants die.

## 29. Slice 22 in detail

The first slice of the `application` module: playing. A driver lists the adventures, starts a run of one, answers the
decision it waits on and replays it, through four use cases over two ports, and sees a run only as a `Session`, which
has no type parameter. Nothing of saves (23) or of any adapter (24 on). Decision
[#245](https://github.com/yonatankarp/re-roll/issues/245)'s recommendation is built on: the application hides a rule
system's state, and a session shows only what the story and the decision say.

One oracle, in `/private/tmp/claude-501/s/881077021664/scratchpad/slice22/`: `oracle-session.ts` (output
`oracle-session.out`). It runs the old game's session (`createGame`, `engine/shell/session.ts`) and headless driver
(`engine/tools/headless.ts`) as the black-box recorder does, with the recorder's d6 stub UI and a temporary save
folder, over a content root `packs/` holding copies of the d6 fixture packs and two adventures of this slice's own,
written as YAML: `lighthouse` under d6 (a variant whose fog enters a scene before the start scene; other texts on the
number of visits and on the player's luck; a check whose miss dead-ends at a locked door; a resource and a flag
changed inside a scene) and `parlour` under `house`, a test system of the oracle's own (d6 with one setting, `pace`,
and a predicate a text asks). It prints `listAdventures` (ids with titles) and 31 plays: for each, the screen after
the start and after each answer (scene, told, decision, actor, prompt, choices, ended; 64 screens), the words of each
refusal (5), the inputs the session logged (read back through a save), and whether `replayInputs` over them gives the
session's log (31 of 31 yes). The d6 black-box goldens (`kotlin/testing/blackbox/cases/d6/`) cross-check it:
`haunted-house/bot-0` and `bot-3` are the same screens; `goblin-ambush/bot-4` is the golden path for one more test.

### What was built

```kotlin
// application.play
interface Table { fun start(seed: Seed, settings: Map<SystemSetting.Id, Option.Id>): Session }
interface Session {
    val seed: Seed
    val inputs: List<Input>
    val pending: Decision<*, *>?          // the player's to answer; none once ended
    val ended: EndReason?
    val scene: String?                    // the scene as it reads now
    val told: List<String>                // each scene the last input entered, as it read then
    fun answer(option: Option.Id): Answered
    fun replayed(): Session
}
sealed interface Answered { class Next(val session: Session); class Refused(val reason: Step.Refused) }
class BoundTable<S, C, N, F, E, P, V, R>(game: Game<S, C, N, F, E, P, V, R>) : Table
internal data class BoundSession<S, C, N, F, E, P, V, R>(game, seed, log: List<LogEntry<…>>, state: GameState<…>,
    waiting: Pending<F, R>?, told: List<String>) : Session
interface SeedSource { fun next(): Seed }
object AnswerDecision { operator fun invoke(session: Session, option: Option.Id): Answered }
object ReplayRun { operator fun invoke(session: Session): Session }

// application.content
interface ContentSource { fun adventures(): List<PluginId>; fun open(adventure: PluginId): Opened }
sealed interface Opened { class Ready(val table: Table); class Refused(issues: List<Issue>) }   // never no issues
sealed interface Started { class Playing(val session: Session); class Refused(issues: List<Issue>) }
class ListAdventures(content: ContentSource) { operator fun invoke(): List<PluginId> }   // by id
class StartRun(content: ContentSource, seeds: SeedSource) {
    operator fun invoke(adventure: PluginId, settings: Map<SystemSetting.Id, Option.Id>): Started
}

// domain, new reads for the session
fun Game<…>.sceneText(state: GameState<S, F, R, E>): String?                                  // run.turn
fun Game<…>.told(before: GameState<S, F, R, E>?, events: List<Happened<S, F, R, E, V>>): List<String>  // run.log
val Step.Refused.said: String                                                                   // run.turn
fun Adventure.scene(id: Scene.Id): Scene<E, P, C>                                               // now public
```

- **`StartRun`** opens the adventure; only once it opens does it take the next seed and start the run at the table,
  with the settings as chosen. A refused adventure is `Started.Refused` with its issues in order, and takes no seed.
- **`BoundTable.start`** logs `Input.Start(settings)` with the start's events, keeps the turn's state and the
  decision it stopped on, and what the start told (`told(null, events)`).
- **`Session.answer`**: with nothing waiting (the story has ended) it is refused as `NothingWaiting` before the run is
  asked, since there is no decision id to answer. Otherwise the answer is `Input.Answer(the pending decision's id,
  option)`, put to `Game.step`: refused, `Answered.Refused(reason)`; taken, the next session gains the log entry, the
  turn's state and pending decision, and `told(the state before, the turn's events)`.
- **`Session.replayed`** is `Game.replay(seed, inputs)` made a session: the decision it waits on is `Game.pending` of
  the replayed state, and what it told is the last entry's events told from the fold of the entries before it.
- **`Game.told`** folds the events one at a time from the state before them (or from the run's start they begin
  with) and, at each `SceneEntered`, takes the scene's text as it reads with that event folded and nothing after it,
  as the old session's `narrate` does. **`Game.sceneText`** is the scene's text asked with the run as it stands
  (`Scene.text` over `SystemRules`), none before any scene.
- **`ListAdventures`** sorts the port's ids by their text.

### Architecture changes

`application` is a new module (`api` on `domain/run`; d6 in its tests), in the Application layer, with two packages:
`application.content` reads `application.play`, and `play` reads nothing of `content`. Generated: the two package
pages, the module's box and three module edges in the component view, the baseline's lines (and `run.log`'s new
`story.state`), and a fifth class view, "playing" (`ArchitectureSettings.kt`: a `domains` entry for `application`
and the view of `Table`, `Session`, `Answered`, `BoundTable`, the ports, `Opened`, `Started` and the four use
cases; `BoundSession` is internal, so it is drawn on its package's page). `Step.Refused` gains `said` and
`Adventure.scene` turns public in their views. In `architecture.md`: section 1's and 2's statuses, section 3's module
box built in part with its three edges and its row, 3.6 drawing `application`'s packages and moving `play` and
`content` off the planned table, section 4's ports, use cases, `Table`/`Session` and `BoundTable` built (`SaveRun`,
`LoadRun` and `SaveFormat` planned), 4.1's row, section 5.5 for the new view, section 6's answer and replay, and
section 8's gap settled. `kotlin/CLAUDE.md`'s layout line and `settings.gradle.kts`'s header name the module.

### Where the plan and the old engine disagreed or the plan was open, and what was decided

1. **Packages.** The plan puts `ContentSource` in `content` and `StartRun` in `play`; `Opened.Ready` holds a `Table`,
   so the two packages would read each other, and a cycle fails `check`. `content` holds the port with the two use
   cases that read it, `ListAdventures` and `StartRun` (and `Started`); `play` holds the rest, `SeedSource` included.
2. **No `Table.replay(session)`.** A driver never holds a table (`StartRun` gives a session), and a session holds its
   game, so it replays itself: `ReplayRun(session)` is `session.replayed()`. `Table` has only `start`.
3. **The black-box screen** needs the scene's text and what each input told (`blackbox.md` 1.3), where the plan
   gives `scene: Scene.Id?`. `Session.scene` is the text, and `told` the text of each scene entered. Both are read
   with the rule system's predicates, which only `domain/run` can ask (`SystemRules` is internal), so `domain/run`
   gained `Game.sceneText` and `Game.told`, and `Adventure.scene` became public for it. A test pins the moment a text
   is read: the fog, entered before the shore at a run's start, is told as it read then, not as it reads once the
   shore has been visited.
4. **Not built, with their reader:** `Table.scenes` and `Session.visited` (30: the bot's report of scenes never
   visited). They need the adventure's scenes, which `Adventure` keeps private, and nothing in 22 or the black-box
   core screen reads them. `Session.scene` as a `Scene.Id` (30: the bot's endings by last scene) likewise.
5. **`wouldEnd`'s confirmation goes to the UI**: it is the screen's `shown.endsEarly`, drawn by the UI layer, not the
   core screen milestone A compares.
6. **Text from outside.** `StartRun` takes a typed settings map and a `SeedSource` gives a `Seed`, which cannot be
   empty, so no main code of 22 reads a seed or a setting as text. `Seed.parse`, the refusal of an empty seed and a
   blank setting choice read as none go to the first code that reads them as text: the black-box adapter (a case's
   `start` carries both) and 28 (a save's seed). Rule 5 keeps `parse` out until then.
7. **The seed is taken only once the adventure opens**, so a refused adventure uses up none of a `NumberedSeeds`'
   numbers (30). The old shell takes the seed from its driver before opening.
8. **Refusals.** `Answered.Refused` carries the domain's `Step.Refused`; its words, `said`, moved from `replay`'s
   private function onto `Step.Refused` (the one change to slice 21's code), so `replay` and the session say them
   alike. `AnotherWaiting` cannot come from a session, which always answers the decision pending; no test pretends
   it can (its words are pinned by `ReplayRefusedTest`).
9. **What a session holds**: the game, the seed, the log, the state, the decision the turn stopped on (`Pending`,
   taken from the `Turn`, so reading it asks nothing; after a replay, `Game.pending` of the state, once) and what the
   last input told. `BoundSession` is an internal data class: only its table and itself make one, each from a run as
   it was played, so its parts agree, and every list it is handed is made for it, so none is copied (as `OnOffer`'s
   in section 23). Its `equals` is the first main reader of the equality of `GameState`, `StoryState`, the stack's
   frames, `Pending` and `Decision`. The game compares by identity: sessions of two tables differ.
10. **`Turn` and `Step.Taken` get no equality**: a session keeps a turn's parts, and no main code compares a turn or
    a step whole (14.4).
11. **`Opened`, `Started` and `Answered` compare by identity**: nothing compares one whole; tests read their parts.

### Deliberate differences from the old engine

- **The adventures are listed by id**; the old session sorts them by title, which only the UI reads (Later). The
  oracle's four adventures come in another order by title (`lighthouse`, `goblin-ambush`, `parlour`,
  `haunted-house`) than by id.
- **The start is logged with the settings as chosen**; the old session logs them resolved (every setting, its default
  for an option it does not have, none for one it does not know), and logs no settings at all when none were given.
  The opening resolves them again on every replay, so the same run plays; `Game`'s system is not the application's to
  resolve them with.
- **`nextDecision` is asked once fewer for each answer**: the session reads the decision its turn stopped on, where the
  old session asks `pendingDecision` before `step` asks it again. Nothing a player sees changes.

### Rule 5: readers

| Member | Reader in main code | Behaviour test |
|---|---|---|
| `Table.start`, `BoundTable` | `StartRun` | `StartRunTest`, every session test |
| `Session.seed`, `inputs` | `replayed`; the bot (30) and 23's save | `StartRunTest`, `SessionStartTest`, `SessionAnswerTest` |
| `Session.pending`, `ended`, `scene`, `told` | `answer` (`pending`); the black-box adapter and the UI | `SessionStartTest`, `SessionAnswerTest`, `SessionToldTest` |
| `Session.answer`, `Answered` | `AnswerDecision` | `SessionAnswerTest`, `SessionRefusedTest` |
| `Session.replayed` | `ReplayRun` | `ReplayRunTest` |
| `ContentSource`, `Opened` | `StartRun`, `ListAdventures` | `StartRunTest`, `ListAdventuresTest`, `RefusedTest` |
| `SeedSource` | `StartRun` | `StartRunTest` |
| `Started` | the drivers (30, the black-box adapter) | `StartRunTest`, `RefusedTest` |
| `Game.sceneText`, `Game.told` | `BoundSession` | the session tests |
| `Step.Refused.said` | `replay` | `SessionRefusedTest`, `ReplayRefusedTest` |

### The black-box contract: what `Session` gives, and what is still owed

The core screen (`blackbox.md` 1.3), field by field: `scene` is `Session.scene`; `told` is `Session.told`; `decision`,
`actor`, `prompt` and `choices` are `pending`'s `id`, `actor` (`player` for `ActorId.PLAYER`), `prompt` and
`options` (`id`, `label`, in order); `ended` is `ended` (`Ending`, `DeadEnd`, `Defeat` as `ending`, `deadEnd`,
`defeat`). Commands: `start` is `StartRun`; a number, a string, `choose` and `act` are `AnswerDecision` with an option
of `pending`.

Owed by the adapter, not by `Session`: finding a choice by number, id or label and `ambiguous`; `notAChoice` for a
command no choice on screen answers, including every one once the story has ended (`pending` is none); `told` empty
after a refusal or a `save` (the adapter keeps the session it had, whose `told` is the last input's); `act`'s `told`, which is what each of its
answers told, in turn, and after an id refused half way what the answers before it told, where `Session.told` holds
only the last input's; the case's seed through a `SeedSource` of its own, and a case's settings read as text
(`Seed.parse`, a blank choice as none).
Owed by 23: `save`, `load`, `noSuchSave`, and `told` empty after a load. Later: `restart` (31, through `StartRun`),
`saves`, `delete`, and all of `shown`.

### Tests

Kernel 217, story 201, run 225, application 56 (new), d6 21, tools/architecture 29. (Run 231 after slice 21's validator
round, section 28, built after this slice.)

| File | Tests |
|---|---|
| `content/ListAdventuresTest.kt` | `the adventures are listed by id whatever order the shelf holds them in`; `an adventure the shelf holds last is listed first when its id comes first`; `listing the adventures reads the shelf once` |
| `content/StartRunTest.kt` | `a run starts from the next seed`; `each run takes the seed after the one before`; `starting a run takes one seed`; `starting a run opens the adventure asked for and only it`; `a run of the adventure asked for is played at its own table`; `an adventure that cannot be opened takes no seed`; `an adventure that cannot be opened is refused for each of its issues in order`; `a run is played with the option chosen for a setting`; `the start is logged with the settings as chosen even an option the setting does not have` |
| `content/RefusedTest.kt` | keeps its issues when the caller's list changes, cannot be refused for nothing: for an adventure and for a run |
| `play/SessionStartTest.kt` | `a run that opens in fog tells of the fog as it first reads and then of the shore`; `a run that opens in calm tells of the shore alone`; `a run of the ambush opens on the road with its two choices`; `a run just started holds only its start with no setting chosen` |
| `play/SessionAnswerTest.kt` | the stairs on a first and a second visit, the shore with the tide risen, the lamp lit, the locked door's dead end, the harbour with and without luck; the goblins' costs put to the player (the golden path too), the fight, the safe road; `each answer is logged with the decision it answers after the start` |
| `play/SessionToldTest.kt` | `trying the cellar door as the dread rises tells of the door and then of the footsteps the story cuts to`; `talking the caretaker round tells only of the door it leads to` |
| `play/SessionRefusedTest.kt` | an option not offered and an answer once ended, each as its reason and in its words |
| `play/ReplayRunTest.kt` | a run replayed from its start, after its answers, to a dead end, to a cost the player is asked, with a setting chosen, each comes out as played; `a run replayed after climbing the stairs once tells of them as they read on a first visit`; a session not told, one whose log lost its start's events, one standing where another seed led and one that forgot the decision it waits on each replay to the session their inputs give |
| `play/SessionEqualityTest.kt` | `two runs of one table from one seed are the same session`; differs from one of another table, seed, log, state, decision waiting, and told |

Fixtures: `Lighthouse.kt`, `Parlour.kt` and `HouseRules.kt` (the oracle's adventures and system, in code),
`GoblinAmbush.kt` and `HauntedHouse.kt` (the d6 fixture packs', as `domain/run`'s tests have them), `Story.kt`,
`Shown.kt` (each scene's text), `Screen.kt` (what a player sees of a session), `Playing.kt` (`theShelf`, `aRunOf`,
`answering`); the fakes `Shelf.kt` (a `ContentSource` in memory that counts its reads and keeps what it opened) and
`FixedSeeds.kt` (a `SeedSource` that counts its draws).

### Mutation pass

One mutant at a time in a copy of `kotlin/` under the scratchpad (`slice22/clone`), never in the worktree, `nice -n 15
gtimeout 10m` each, `:application:jvmTest` (and `:reroll-domain:run:jvmTest` for the refusal's words). Runner `mut.py`
(slice 20's, reading `application`'s results too); list `muts22.json`; verdicts with every killing test in
`muts22.out`, the reruns in `rerun22.out`.

**81 mutants, 81 killed, none equivalent.**

- `ListAdventures`, 6: unsorted, sorted backwards, by length, the first or the last dropped, the shelf read twice.
- `StartRun`, 9: a seed drawn twice, one skipped, one drawn before the adventure opens; the settings dropped; the
  issues reversed, sorted, the first or the last dropped; the adventure opened twice.
- `Opened.Refused`, `Started.Refused`, 4: the list not copied, refused for nothing allowed.
- `BoundTable.start`, 8: opened or logged with nothing chosen; the start logged with no events (first written so it
  did not compile, then as `take(0)`); what it told dropped, reversed, cut to its last; waiting on nothing; another
  seed.
- `BoundSession`, 31: the inputs without their first or last, reversed; the system's or the story's decision read as
  none; never ended; no scene; nothing waiting refused as not offered; the answer to another decision, or with the
  first option; the log not kept, kept twice, the answer first, its events dropped; the run staying where it was,
  waiting on the old decision; what was told read from the state after, dropped, reversed, kept from before; a step's
  refusal given as nothing waiting; a replay that is the session itself, that plays the start only, keeps the old
  log, state or decision, waits on nothing, tells from the whole log, from no run, of the start, or keeps the old
  telling. Two survived the first pass, a replay keeping the old decision and one telling from the whole log, and
  died to two tests added for them (`a session that forgot the decision its run waits on replays to one that waits on
  it`, `a run replayed after climbing the stairs once tells of them as they read on a first visit`).
- `AnswerDecision`, `ReplayRun`, 2: another option; the session itself.
- `Game.told`, 15: always from the start; the text read before the event is folded; nothing entering a scene; each of
  the nine other story events read as entering one (`ResourceAdjusted` and the in-scene `FlagSet` are why the
  lighthouse adds oil and the row back, and `ClockAdvanced`, `AttitudeAdjusted`, `SecretRevealed`, `ClueRevealed` and
  `BeatFired` why the haunted house joined); the run's or the system's events read as entering one; reversed.
- `Game.sceneText`, 2: none; the text asked of a fresh story.
- `Step.Refused.said` and `replay`, 4: each of the three words, and `replay` throwing the refusal's name.

### Owed to later slices

| Slice | What |
|---|---|
| 23 | `Session.saved()` from the log and the header; `LoadRun`; `told` empty after a load. Built (section 30). |
| 30 | `Table.scenes`, `Session.visited` and the scene's id, for the report; the replay check compares `ReplayRun(session)` with the session; `NumberedSeeds` is a `SeedSource`. Built (section 38), the scenes on `Session` rather than `Table`; `NumberedSeeds` moved to the composition root, `app/headless`, in slice 30's validator round (section 39). |
| black-box adapter (by 31) | Reads a case's seed and settings as text: `Seed.parse` (an empty seed refused) and a blank setting choice as none; finds a choice by number, id or label; `told` empty after a command that plays nothing. |
| 28 | A save's seed read as text: `Seed.parse`. |
| UI | `wouldEnd`'s confirmation (`shown.endsEarly`), through a new `Session` member: the UI calls only use cases, and nothing it holds reaches the `Game`. |

### For the D&D track, when it merges this

- A D&D run is played through `BoundTable(Game(DndSystem, adventure))`; nothing in `application` names a system.
- A scene's other texts may ask D&D's predicates: `Game.sceneText` asks them with the run as it stands, on dice that
  roll nothing, so `holds` must not roll.
- What a session shows of D&D's state (sheets, the board) is #245's: members of `Session` the system fills, added
  with their reader.

### Slice 22, validator round

The validator matched the old game on 1,732 screens and 223 replays of its own (`validator22/`) and on 17 of the 19 d6
black-box goldens, and reported FAIL on small fixes; this round makes
them. Built after slice 23, on top of its commit.

1. **`Game.told` and `Game.sceneText` are pinned in `domain/run`**, where only `application`'s tests reached them
   (its tests killed none of the validator's 18 mutants of them). `log/ToldTest.kt`: the hall told from a run's start;
   waiting in it the first time, which enters it twice in one input (the story cuts back to it once the party has
   waited) and tells of it twice, each as it read then; waiting again, once; leaving, of the outside alone; the cellar
   door then the footsteps, in that order; events with no run before them that start none refused; and one row for
   each thing that can happen in the house's hallway, only entering a scene told. `turn/SceneTextTest.kt`: a run only
   just started reads as no scene; the hall as empty on the first visit and echoing after. Fixture `EchoingHall.kt`,
   the oracle's `echoes` (the validator's `echo` with a text for a later visit, so a text read before its entry is
   folded differs). Expected values from `slice22v/oracle-told.ts` (output `oracle-told.out`: the old engine tells the
   hall twice for the validator's `echo` and the echoing text twice for `echoes`) and the haunted house's `save-load`
   golden for the cellar door. The validator's 18 mutants, run against `:reroll-domain:run:jvmTest` alone (`slice22v/`,
   `muts22v.out`, `rerun22v.out`): all killed, `.distinct()` by `waiting in the hall the first time tells of it
   echoing twice`, and the reversal by the cellar door's test, added for it.
2. **`architecture.md` 3.6**: `run.log`'s row imports `kernel.actor` (`resume`'s check of whose decision waits), and
   the prose names the `Seed` `run.log` takes from `run.start`: the one a run is replayed from, and since slice 23 the
   one a save's header names.
3. **The adapter's `act`** (section 29's list): an `act` tells what each of its answers told, in turn, and after an id
   refused half way what the answers before it told; `Session.told` holds only the last input's.
4. **`wouldEnd`** (14.4): the UI calls only use cases and nothing it holds reaches the `Game`, so its confirmation
   needs a `Session` member, owed to the UI slice.
5. **`ReplayRun`'s KDoc** says that an input that can no longer be played throws, naming why in a player's words.
   (Slice 28's validator round: it gives `Replayed.Refused` with the `Step.Refused`, section 37.)
6. **Two names**: `an adventure the shelf holds last is listed first when its id comes first`; `a run just started
   holds only its start with no setting chosen`.
7. **Recorded for later.**
   - (26) `Game` compares by identity, and so do the sessions of two tables: if `ContentSource.open` builds a fresh
     table each time, a session from `LoadRun` never equals one from `StartRun`. Tests share one shelf; the content
     adapter should hand out one table an adventure, or the bot's check compare by replay. (Built in 26b, section 35:
     one table an adventure.)
   - (28) A save holds the settings as chosen, an option a setting does not have included, as the start logs them
     (section 29); its JSON writes them as they are.
   - (#245) `Session.pending` is a `Decision<*, *>`, so a driver sees the rule system's resume star-projected; what a
     session shows of a system is #245's.
   - (23) `told` empty after a load, and sessions made only from `resume`: both built (section 30).

Tests: run 242 (was 232): `ToldTest` 7, `SceneTextTest` 3. Application 110, two renamed.

## 30. Slice 23 in detail

The application's saves: a session written as text and a table taking it up again, through two ports, and the two
use cases a driver calls, `SaveRun` and `LoadRun`. No JSON and no files (28): the tests keep each save as it was
handed over, under a text that names it. Decision [#242](https://github.com/yonatankarp/re-roll/issues/242)'s
recommendation is built on, as in slice 21: a save holds the log, so a run loaded never rolls again.

One oracle, in `/private/tmp/claude-501/s/881077021664/scratchpad/slice23/`: `oracle-saves.ts` (output
`oracle-saves.out`), over slice 22's content root (`slice22/packs`: the d6 fixture packs, `lighthouse` under d6 and
`parlour` under the oracle's `house` system). It runs the old game's session (`createGame`) and headless driver as the
black-box recorder does: start, answer, `save`, play on, `load` the save and play on the same way again. Eleven plays:
the lighthouse saved after none, one, three and all four of its answers, and at its dead end; the goblins saved as
the first goblin's cost is asked, after taking time over it, and once won; the house saved at the hallway and past
the cellar door; the parlour saved at a swift pace. For each it prints the screen after the load and each screen
played on after it, and checks that the screen after the load is the saved one but for `told` (11 of 11 yes) and
that playing on gives the screens playing straight on gave (11 of 11 yes). Then what a save's header holds (the
system with its version, the plugins with their hashes, the adventure, the seed), and nine loads: a name nothing is
saved under ("There is no save …"), the lighthouse's save filed under the goblin ambush's name (loaded, as the
lighthouse), another system's, text that is no JSON, the log's first entry dropped, the log reversed, its last entry
dropped (loaded, on the shore), its log emptied, and its start twice. `told` after a load is the contract's, not the
oracle's: the old session tells the last scene again, and the recorder records nothing told (`blackbox.md` 1.3, the
`save-load` goldens' load steps); the oracle prints the contract's.

### What was built

```kotlin
// application.play
@JvmInline value class SavedText(private val text: String)
interface SaveFormat<S, F, R, E, V> {                  // held by the BoundTable
    fun write(save: Save<S, F, R, E, V>): SavedText
    fun read(text: SavedText): Save<S, F, R, E, V>?    // none: the text cannot be read as a save
}
interface Table { fun start(seed, settings): Session; fun load(text: SavedText): Loaded }
interface Session { val adventure: PluginId; …; fun saved(): SavedText }
sealed interface Loaded {
    class Playing(val session: Session)
    class Refused(findings: List<Finding>)             // never none, copied
    sealed interface Finding {
        data object Unreadable
        data class AnotherAdventure(val saved: PluginId, val playing: PluginId)   // never the same
        data class Unresumable(val finding: Resumption.Finding)
    }
}
class BoundTable<S, C, N, F, E, P, V, R>(adventure: PluginId, game: Game<…>, saves: SaveFormat<S, F, R, E, V>) : Table
internal data class BoundSession<…>(table: BoundTable<…>, seed, log, state, waiting, told) : Session

// application.save
data class SaveName(val adventure: PluginId, val name: String)
interface SaveStore { fun write(name: SaveName, text: SavedText); fun read(name: SaveName): SavedText? }
class SaveRun(saves: SaveStore) { operator fun invoke(session: Session, name: String) }
class LoadRun(content: ContentSource, saves: SaveStore) { operator fun invoke(name: SaveName): Restored }
sealed interface Restored {
    class Playing(val session: Session)
    data object NoSuchSave
    class Unplayable(issues: List<Issue>)              // the save's adventure cannot be opened; never none, copied
    class Refused(findings: List<Loaded.Finding>)      // never none, copied
}

// run.log
data class Save.Header(val system: PluginId, val adventure: PluginId, val seed: Seed)
fun Game<…>.save(adventure: PluginId, seed: Seed, log: List<LogEntry<…>>): Save<S, F, R, E, V>
```

- **`SaveRun(session, name)`** keeps `session.saved()` in the store under `SaveName(session.adventure, name)`, once.
- **`Session.saved()`** is `Game.save(adventure, seed, log)` written by the table's `SaveFormat`, once.
  **`Game.save`** names the game's own rule system in the header, beside the adventure and seed it is given.
- **`LoadRun(name)`** reads the store once. Nothing under the name is `NoSuchSave`, and no adventure is opened. Then
  it opens the name's adventure, once: refused, `Unplayable(issues)` in order, and the text is not read; ready, the
  table loads the text, and its `Loaded` is given as `Playing(session)` or `Refused(findings)` in order.
- **`BoundTable.load(text)`**: the format reads the text, once; none is `Refused(Unreadable)`. A save whose header
  names another adventure than the table's is `Refused(AnotherAdventure(saved, playing))` and is not taken up: its
  log is of scenes this adventure need not have, and seeing whether it settled would ask this adventure for them.
  Otherwise `Game.resume(save)`: refused, each finding in order as `Unresumable`; resumed, a session of this table,
  the header's seed and the save's log, at the resumed state, waiting on `Game.pending` of it, having told nothing.
  Sessions are made only from `resume`, so a loaded run was always checked (section 28's validator note).

### Architecture changes

`application.save` is a new package of `application`, reading `application.content` (`ContentSource`, `Opened`) and
`application.play` (`Session`, `Table`, `SavedText`, `Loaded`); nothing reads it. `application.play` now imports
`kernel.plugin` (the table's adventure). Generated: `save`'s class page, its box and two edges in the component view,
the baseline's lines, `run.log`'s and `play`'s pages; the "playing" view (`ArchitectureSettings.kt`) gains
`SavedText`, `SaveFormat`, `Loaded`, `SaveName`, `SaveStore`, `SaveRun`, `LoadRun` and `Restored`. In
`architecture.md`: sections 1 and 2's statuses, section 3's module box and row, 3.6 drawing `save` with its edges and
an application column in the import table and taking `save` off the planned table, section 4's use cases, ports and
`BoundTable` built (edges solid), its table's rows, 4.1's row, 5.5's prose, section 6's save and load drawn as built
and the steps' lists, and section 8's gap narrowed to the adapters.

### Where the plan and the old engine disagreed or the plan was open, and what was decided

1. **Packages.** The plan puts `SavedText`, `SaveFormat` and the table's result in `save`. `Table.load` and
   `Session.saved` name them, and `SaveRun` and `LoadRun` read `Session` and `Table`, so `play` and `save` would
   read each other, and a cycle fails `check`. What `play` names is in `play`; `save` holds the name, the store, the
   two use cases and what loading gives, and reads `play` and `content`.
2. **`SaveFormat.read` gives a save or none** (rule 5), where the plan has `Read(save)` or `Unreadable(findings)`:
   nothing in 23 can say why a text is unreadable, so `Loaded.Finding.Unreadable` carries nothing. 28, whose JSON can
   say why, gives the read its findings and `Unreadable` with them.
3. **Two results.** `Table.load` gives `Loaded`, `Playing` or `Refused`, as `Started` is named; `LoadRun` gives
   `Restored`, which adds `NoSuchSave` (the contract's `noSuchSave`) and `Unplayable` (the save's adventure cannot be
   opened, as `Started.Refused`), so each result holds only what its maker can give.
4. **The table knows its adventure.** `Game` knows no adventure id (section 28, decision 1), so `BoundTable` is
   built with it: `BoundTable(adventure, game, saves)`, whoever opens the adventure by its id (the content adapter)
   building it. `Session.adventure` is read by `SaveRun`, which saves a run only among its own adventure's saves.
5. **A session holds its table** in place of its game, so it reaches the game, the adventure and the format through
   one part, and sessions of two tables still differ (slice 22's equality, `SessionEqualityTest`, unchanged but for
   the part's name).
6. **The domain builds the save**, `Game.save` in `run.log`: the header names the game's rule system, which only
   `domain/run` can read (`Game.system` is internal). The plan has `Session.saved()` build it.
7. **`Save.Header` gains `adventure` and `seed`** (14.4): the adventure is read by `Table.load`'s check, the seed by
   the loaded session, whose `replayed` plays again from it.
8. **Another adventure's save is refused alone**: it is not taken up, so `resume`'s findings are not added to it.
   That narrows section 28's "every finding" to the save's own adventure.
9. **`LoadRun` reads the store before it opens**, as the old session reads the file before it opens the adventure
   its header names; nothing saved opens nothing. That holds for the store read only (validator round): the old
   session also parses the text before it opens anything, where here the text is read by the table's format, after
   the adventure is opened. So two refusals come in another order, neither seen on a black-box screen: text that is
   no save, kept under an adventure that cannot be opened, is `Unplayable` (old: "The save file isn't valid JSON");
   and a sound save kept under an adventure that cannot be opened is `Unplayable` (old: it opens the adventure the
   save's header names and plays it).
10. **A name is any text** (the old session makes a path of any); what a file's name may hold is 28's.
11. **`SaveRun` gives nothing back**: the old session's path is the file store's (28). (Slice 28's validator round: it
    gives `Saved`, section 37.)
12. **The decision-id check** (section 28, validator round, offered for 23 or 28): left to 28. In 23 a save is only
    what a session wrote, through a faithful format; only a file can be damaged in the middle. It would also ask the
    rules what each entry waited on, where loading asks once today (`ResumeUnsettledTest`, the D&D note in 28).
13. **`told` after a load is empty**, the contract's (above).
14. **Two refusals with two findings** (`LoadRunRefusedTest`): another system's save that lost its start, and a log
    run backwards. Each finding is one the old engine makes on its own (another system; no run start; a start after
    the first entry, its "starts its run more than once"), and reporting both, the system's first, is section 28's
    recorded difference "every finding": the old engine names only the first (oracle: "This save uses the …" and "The
    save has no run start").

### Deliberate differences from the old engine

- **Another adventure's save is refused**: the old session opens the adventure the save's own header names and plays
  it (oracle). Recorded in `differences.json` as `another-adventures-save-refused`, `visible: no`: a run is saved
  only among its own adventure's saves.
- **Not ported** (28 decides): the format version, the system's version, the plugins and their hashes, and the words
  of a refusal; the save details record and its card (Later, the session layer); autosave (Later).
- **Loading asks `nextDecision` once more**: `resume`'s settled check asks, then the session reads `pending` of the
  resumed state. Nothing a player sees changes.

### Rule 5: readers

| Member | Reader in main code | Behaviour test |
|---|---|---|
| `SavedText` and its equality | `SaveFormat`, `SaveStore`; the fakes key on it | `SavedTextTest`, every save test |
| `SaveFormat.write`, `read` | `BoundSession.saved`, `BoundTable.load` | `SaveRunTest`, `LoadRunTest`, `LoadRunRefusedTest` |
| `Table.load`, `Loaded` and its findings | `LoadRun` | `LoadRunTest`, `LoadRunRefusedTest`, `LoadedTest` |
| `Session.adventure` | `SaveRun` | `SaveRunTest`, `LoadRunPlayOnTest` |
| `Session.saved` | `SaveRun` | `SaveRunTest`, every load test |
| `SaveName` and its equality | `SaveRun`, `LoadRun`; the store keys on it | `SaveRunTest`, `SaveNameTest`, `LoadRunRefusedTest` |
| `SaveStore.write`, `read` | `SaveRun`, `LoadRun` | `SaveRunTest`, `LoadRunTest`, `LoadRunRefusedTest` |
| `Restored` and its cases | the drivers (30, the black-box adapter) | `LoadRunTest`, `LoadRunRefusedTest`, `RestoredTest` |
| `Save.Header.adventure`, `seed` | `BoundTable.load` | `LoadRunRefusedTest`, `LoadRunPlayOnTest`, `SaveTest` |
| `Game.save` | `BoundSession.saved` | `SavingTest`, every load test |

### The black-box contract: what is given, and what is still owed

`save` is `SaveRun(session, name)`; the adapter keeps the session it had, so `told` is empty after it (the adapter's,
section 29). `load` is `LoadRun(SaveName(the case's adventure, name))`: `Playing` gives the session, whose `told` is
empty; `NoSuchSave` is `noSuchSave`, and the adapter keeps the session it had. `Unplayable` and `Refused` have no
code in the contract, and no case reaches them: the adapter fails the case. Owed by the adapter: an empty save store
for each case, and the session it keeps across a refusal. Later: `saves`, `delete`, `restart` (31, through
`StartRun`).

### Tests

Kernel 217, story 201, run 232 (was 231), application 110 (was 56), d6 21, tools/architecture 29.

| File | Tests |
|---|---|
| `run/log/SavingTest.kt` | `a run is saved under the rule system it is played under with its adventure seed and log` |
| `run/log/SaveTest.kt` | its table gains another adventure and another seed |
| `save/SaveRunTest.kt` | `a run is saved among its adventures saves under the name given`; `saving a run keeps it once`; `saving a run writes it in its format once` |
| `save/LoadRunTest.kt` | the screen after loading a run saved as it starts, on the stairs, as the first goblin's cost is asked, once the lamp is lit, at the locked door, once the fight is won, and in the parlour at a swift pace, each telling nothing; `loading reads the store once`; `loading opens the adventure the save is of and only it once`; `loading reads the save in its format once` |
| `save/LoadRunPlayOnTest.kt` | loaded on the stairs, as the first goblin's cost is asked, after taking time over it, and past the cellar door, each played on as the run that never stopped (whole sessions); the chief's cost and the fight on screen after a load (the oracle's); `a fight loaded is played again from the seed it was started from`; `a run loaded keeps the seed it was started from`; `a run loaded keeps all the player put in in order`; `a run loaded is of the adventure it was saved among` |
| `save/LoadRunRefusedTest.kt` | `nothing saved under a name is no such save`; `nothing saved under a name opens no adventure`; `a save of the lighthouse kept among the ambushs saves is refused as the lighthouses`; `a save whose adventure cannot be opened is refused for each of its issues in order`; `text its format cannot read is refused as unreadable`; another system; another system that lost its start (both, in order); the log's start lost, run backwards (no run start, and a start after an answer), emptied, started twice, cut before its start settled; `a save whose log lost its last answer is loaded where the run stood before it` |
| `save/RestoredTest.kt`, `save/SaveNameTest.kt`, `play/LoadedTest.kt`, `play/SavedTextTest.kt` | lists kept when the caller's change, refused or unplayable for nothing cannot be made, another adventure that is the same cannot be made; equal, and differs on each part |

Fixtures: the fakes `KeptSaves.kt` (a `SaveFormat` that keeps each save as handed over under a text of its own,
reads only what it wrote, and counts its writes and reads) and `SaveChest.kt` (a `SaveStore` in memory that counts
its writes and reads and lists its names); `Saving.kt` (`Keeping`: a shelf whose d6 tables share one format, and a
chest; `Restored.session`, `refusal`, `unplayable`). `Playing.kt`'s tables take their adventure's id and a format,
and `theShelf(saves)` shares one among its d6 tables, so a save of one adventure can be read at another's table and
be refused for what it is, not as unreadable. `SessionEqualityTest` and `ReplayRunTest` build a session on a table.

### Mutation pass

One mutant at a time in a copy of `kotlin/` under the scratchpad (`slice23/clone`), never in the worktree, `nice -n 15
gtimeout 10m` each, `:application:jvmTest` (and `:reroll-domain:run:jvmTest` for the domain's). Runner `mut.py` (slice
22's); list `muts23.json`; verdicts with every killing test in `muts23.out`, the rerun in `rerun23.out`.

**64 mutants (60 of main code, 4 of the format fake), 64 killed.**

- `Save.Header` and `Game.save`, 7: the header not a data class; another system named; the log without its first or
  last entry, reversed, its answers reordered; another seed.
- `SavedText`, `Loaded`, `Restored`, `SaveName`, 11: not a value class; each list not copied, each refused or
  unplayable for nothing allowed; another adventure that is the same allowed; `AnotherAdventure`, `Unresumable` and
  `SaveName` not data classes.
- `SaveRun`, 5: the name ignored; another adventure's saves; kept twice; written twice; nothing kept.
- `LoadRun`, 11: the store read twice; the adventure opened before the store is read, opened twice; the issues
  reversed, without their first or last, reordered; the findings reversed, without their first or last; an adventure
  that cannot be opened given as no such save.
- `BoundTable.load`, 19: the format read twice; the adventure check dropped (killed by the lighthouse's save at the
  ambush's table), inverted, its two ids swapped; `resume`'s findings reversed, without their first or last; text
  that cannot be read given as no run start; another seed; the log reversed, without its first or last entry,
  reordered; waiting on nothing; telling of the start, or of the scene it stands in; a session of another table;
  folded without `resume`; always refused. The last was first written so that it could not change anything
  (`takeIf { false }`), and dies as rewritten (`rerun23.out`).
- `BoundSession.saved`, 7: written twice; the log without its first or last entry, reversed, reordered; another seed;
  another adventure.
- The format fake, 4: it drops the last entry, reverses the log, reorders the answers, or forgets the seed. Each is
  seen by the play-on tests, so a format that does not hand back what it was given cannot pass.

Slice 22's 39 mutants of `BoundSession` and `BoundTable.start` were run again over the changed classes
(`muts22again.json`, `again.out`): 35 applied as written and were killed; four no longer matched (a session now
holds its table, and the start's empty log is written as `take(0)`, as slice 22's own pass had to), were rewritten
for it (`again2.json`, `again2.out`) and were killed. Slice 21's list was not run again: no main file it mutates
changed but `Save.kt`, whose header mutant is above.

### Owed to later slices

| Slice | What |
|---|---|
| 28 | `JsonSaveFormat` (a `SaveFormat` over a system's `SystemJson`) and `FileSaveStore`; why a text is unreadable, as findings of `Unreadable`, with `SaveFormat.read`'s result; what a `SaveName`'s name may hold as a file's name; the decision-id check (decision 12). `SavedText` gains a text that can be read and a way to build one from text (validator round): its `text` is private today, so a format or a store in another module can neither read nor make one. Beside the decision-id check, a save whose header names another seed than the one its log was played from: it loads, as in the old engine, and `ReplayRun` then diverges (validator round). |
| 26 | One table for each adventure, handed out each time it is opened: sessions compare their table by identity (validator round). |
| the UI | After a load the old game tells the scene the run stands in again; the contract's `told` is empty, so the UI shows the scene itself (validator round). |
| 30 | The bot saves and loads only through `SaveRun` and `LoadRun`, if at all. Settled (section 38): the old random bot neither saves nor loads, and neither does this one. |
| black-box adapter (by 31) | `save` and `load` as above; `noSuchSave` from `Restored.NoSuchSave`; a fresh `SaveStore` for each case. |
| Later (session layer) | `saves`, `delete`, autosave, a save's card; `restart` is 31's, through `StartRun`. |

### Slice 23, validator round

The validator reported FAIL on four points and a throw; save and load matched the old engine on 486 save points and
2,312 screens of its own and on the three d6 black-box save and load goldens. Its probes and mutants are in
`/private/tmp/claude-501/s/881077021664/scratchpad/validator23/`.

1. **A loaded run never rolls again, pinned where the application uses it** (#242). Two mutants survived all 110
   application tests: the loaded state taken from `game.replay(save.header.seed, inputs)` in place of the
   resumption's, and `saved()` writing the log replayed from the seed in place of the session's own. New,
   `save/LoadRunSeedTest.kt`: the goblins saved as the first goblin's cost is asked, from bot-4, kept under a header
   that names the seed `other`. `a run kept under another seed plays on with the dice it stood at` (the log after
   three more answers equals the run that never stopped) and `a run kept under another seed is saved again with the
   log it was loaded with`. Both mutants die (`slice24/muts23.json`, `muts23.out`): the first by the first test
   alone, the second by both.
2. **`a save whose adventure cannot be opened is not read` is gone**: it could not fail. `LoadRun` holds no format,
   so it has no way to read the text before or without the table it opens; the property holds by construction.
3. **`SavedText` owed to 28** (the table above, and 14.3's slice 28 entry).
4. **The order of checks** (decision 9, corrected), and `differences.json`'s `every-save-finding-reported` narrowed to
   decision 8: a save naming another adventure, and another system, is refused as `AnotherAdventure` alone.
5. **A save the rules cannot take up is refused, not thrown.** A save standing in a scene the adventure no longer has
   threw `IllegalArgumentException: Unknown scene` out of `Game.resume` through `BoundTable.load`. `resume` now
   refuses as `Resumption.Finding.Damaged`, after `AnotherSystem` when there is one, a log whose taking up the rules
   or the adventure refuse with an `IllegalArgumentException` (every `require` of the domain, and the adventure's
   unknown scene), while folding it or seeing whether it settled; `BoundTable.load` hands it on as
   `Unresumable(Damaged)`. The old engine's "The save is damaged" catches whatever the rules throw; here an
   `IllegalStateException` or any other still escapes, as a bug, not a save (14.4's row). Test:
   `run/log/ResumeDamagedTest.kt`, `a save that enters a scene the adventure does not have is refused as damaged`
   (the house's log taken up at the goblins' table). Where a save also names another system, its log is not seen
   settled, so only `AnotherSystem` is given unless the fold itself refuses.
6. **Notes** (the table above): 26 hands out one table per adventure (built, 35); a header seed that differs from the log is 28's;
   the UI shows the scene after a load; loading asks `nextDecision` twice (below, for D&D).

Run 243 (was 242: one added), application 111 (was 110: two added, one removed).

### For the D&D track, when it merges this

- A D&D table is `BoundTable(adventure, Game(DndSystem, adventure), its SaveFormat)`; the format is 28's
  `JsonSaveFormat` with a D&D `SystemJson`, which no slice plans yet.
- Loading asks `nextDecision` (and `holds`) twice, once to see the run settled and once for the decision the session
  waits on: a D&D system must answer both from the state alone.
- Nothing of the seam changed.

## 31. Slice 24 in detail

The first adapter: `adapters/content-yaml`, package `yaml.plugin`. It scans the roots of a storage for plugins and
reads each plugin's `plugin.yaml` into the kernel's `PluginManifest`, with a typed finding, in the old engine's words,
for every file a plugin may not hold and every manifest that is not one of its folder. What it gives is what
`Selection.of` takes. Content entries (25) and adventures (26) are later. Oracles, in
`/private/tmp/claude-501/s/881077021664/scratchpad/slice24/`, each run with Node 26 over the old engine's source:

- `oracle-scan.ts` over `cases-scan.json` (output `oracle-scan.out`): `scanPlugins` and `loadRun`
  (`engine/run/loader.ts`) through `createNodeStorage` (`engine/platform/node/storage.ts`) over real folders the
  script writes in a temporary directory, the same layouts the Kotlin tests write: six cases (the order across two
  roots and back, a cluttered kind folder, manifests broken every way, copies across three roots, a root with no kind
  folders). The storage's `read` is wrapped to log the order manifests are met in, so the copies the old catalog
  drops can be placed. With `repo` (`oracle-shipped.out`) it scans the repository's `plugins` and `tests/fixtures`,
  apart and together.
- `oracle-manifest.ts` and `oracle-more.ts` (`oracle-manifest.out`, `oracle-more.out`): `parse` of the `yaml`
  package and `PluginManifestSchema.safeParse` over 89 manifests, each issue as `path: message`.
- `probe-zod.ts`, `probe-yaml.ts`: the first look at zod's messages and the `yaml` package's edges.

### The YAML library

**snakeyaml-engine-kmp** (`it.krzeminski:snakeyaml-engine-kmp` 5.0.0, Maven Central, October 2026), in
`libs.versions.toml`. A Kotlin Multiplatform port of snakeyaml-engine (JVM, JS, Wasm and native), kept up by its
author and used under kaml. It reads YAML 1.2 with its core schema, as the old engine's `yaml` package does, so
`yes` and `2001-12-14` are text, `~`, `null`, `True`, `0x1F`, `.inf` and `.NaN` are not, and it gives the composed
tree with each scalar's resolved tag, so a quoted `"123"` is text and a plain `123` a number: what "expected string,
received number" needs. The reading of text is common code; only the file scan is JVM code (`java.nio.file`: symlinks
are reported, never followed, which no multiplatform file API tells apart today).

Considered: **kaml** (`com.charleskorn.kaml`), multiplatform and with a sealed tree, but its scalars are text with no
tag or style, so a number cannot be told from text; it also brings kotlinx.serialization, which nothing here needs.
**snakeyaml-engine** for Java (3.2), JVM-only and the same reader; the multiplatform port costs nothing more.
**SnakeYAML** 2.x reads YAML 1.1 (`yes` is true, `2001-12-14` a date), and Jackson's YAML module sits on it.

Three things the library does differently are undone in the adapter (`YamlDocument`): it merges `<<` keys, which YAML
1.2's core schema has not, so `<<` resolves as text; composing does not refuse a key written twice in one map, which
the old reader refuses, so the adapter does ("the key "…" is written twice in one map"); and a byte order mark before
the text is dropped, as the old reader drops it before a map, or a list written in brackets (before a list written
in block style, `- …`, the old reader cannot read the file: a difference, slice 25's validator round). A list or map met again inside itself through an alias is read there
as an empty one of its kind, which is all a manifest's check looks at (its shape).

### What was built

```kotlin
// yaml.plugin (common)
class Catalog internal constructor(…) {
    val installed: List<PluginManifest>       // every manifest read, a later copy of an id too, in scan order
    val adventures: List<PluginId>            // each id once, whose first copy is in an adventures/ folder
    val findings: List<Finding>
    sealed interface Finding {                // each with plugin (its folder's name, any text), file, issue: Issue
        Symlink, StrayFile, FileTypeNotAllowed, NoManifest, Unreadable(reason), Malformed(flaw: Flaw),
        IdNotFolder(id: PluginId), KindNotFolder(kind: Kind, folder: KindFolder), InstalledTwice(alsoAt: String)
    }
}
enum class Kind(val word: String) { Rules, Adventure, World }
enum class KindFolder(val word: String, val kind: Kind) { Rules, Adventures }
data class Flaw(val at: String, val problem: Problem)       // message: "at: problem" or the problem alone
sealed interface Problem { val message: String
    WrongShape(expected: Shape, received: Shape), NotPluginId, NotVersion, NotCaretRange, NotSystemRequirement,
    NotDistribution, NoSuchKind, UnknownKeys(keys)
}
enum class Shape(val word: String) { Text, Number, NotANumber, Infinity, MinusInfinity, TrueOrFalse, Nothing, List, Map, Absent }
internal sealed interface Yaml { Mapping(entries), Sequence(items), Text(text), Number(value), TrueOrFalse, Nothing }
internal sealed interface YamlDocument { Read(yaml), Unreadable(reason); companion fun of(text) }    // the library's one place
internal sealed interface ManifestRead { Written(kind, manifest), World(id), Refused(flaws); companion fun of(yaml) }

// yaml.plugin (JVM)
fun scanPlugins(storage: Path, roots: List<String>): Catalog

// kernel.content
data class Issue(val plugin: String, val file: String?, val message: String)          // was a plain class
```

- **The scan**, `scanPlugins`: for each root as given, `rules/` then `adventures/`, every file under the kind folder,
  a symlink reported and not followed, `.DS_Store` never listed, ordered by path code unit by code unit. A file in
  the kind folder itself is a stray file (or a symlink); one inside a plugin's folder that is a symlink, or of a type
  outside the allowlist (`.yaml`, `.md`, `.txt`, `.png`, `.jpg`, `.jpeg`, `.webp`, `.mp3`, `.ogg`, `.wav`, `.json`,
  matched without case; a name with no dot after its first character has none), is told, and the plugin is still
  read. A kind folder that is a symlink is one finding under the plugin "". A folder with no file but `.DS_Store`
  is no plugin. Then each plugin folder in the order first met: its `plugin.yaml` missing; not readable (a folder, a
  symlink that leads out of the storage: "path escapes storage root: <path>", or not one YAML document), which is
  `Unreadable` and then `Malformed` "Invalid input: expected object, received undefined", as the old engine gives
  both; each flaw of the manifest; its id not its folder's name; its kind not its folder's; and a later copy of an id
  read before, `InstalledTwice` with the folder of the first copy, which is handed on too.
- **The manifest**, `ManifestRead.of`: zod's `PluginManifestSchema` written out. Not a map: "expected object". The
  kind first, and nothing else without one ("Invalid discriminator value…"). Then `id`, `version`, `sdk`, `requires`
  (absent is none; each requirement a map of `plugin` and `version`, each told by its place, its unknown keys after
  its two), `distribution` (`shipped` or `private`), `edition`, `attribution`, and for rules and adventures `system`
  and `precedence` (a list of ids); last the keys a manifest of that kind may not have, in the order written. A
  value of the wrong shape is told what was expected and what it is, in zod's words (`number`, `NaN`, `Infinity`,
  `-Infinity`, `boolean`, `null`, `array`, `object`, `undefined`). `distribution`, `edition`, `attribution` and
  `precedence` are checked and dropped (Later). A world manifest is read only to its id: no folder holds one.

### Architecture changes

New module `adapters/content-yaml` (Kotlin Multiplatform, JVM target), the first in the Adapters layer, with package
`yaml.plugin`, which reads `kernel.content`, `kernel.plugin` and `kernel.version`. Generated: the module's box and its
edge to `domain/kernel` in the component view, the baseline's lines, `yaml.plugin`'s class page and the index's row,
and `kernel.content`'s page (`Issue` a data class). `ArchitectureSettings.kt` names the module ("Plugins read from YAML
files"); no view of its own. In `architecture.md`: section 1's arrow and rows, section 2's content container, section
3's module box built in part with a solid edge to `domain/kernel` and a planned one to `application` (26), its row,
3.6's paragraph and import table for `yaml.plugin` and the planned table without it, section 4's adapter box built in
part and `ContentSource`'s row. `kotlin/CLAUDE.md`'s layout and `settings.gradle.kts`'s header name the module.

### Where the plan and the old engine disagreed or the plan was open, and what was decided

1. **The module depends on `domain/kernel` only**, where the plan has `application`: nothing of the application is
   read in 24. Slice 26, which implements `ContentSource`, moves it.
2. **`ContentSource.adventures()` is not implemented here**: the port has `open` too, which is 26's, and half an
   interface cannot be built. The list it is to give is built and tested, `Catalog.adventures` (the first copy of each
   id that is in an `adventures/` folder, as the old `listAdventures` reads the catalog), for 26 to hand on.
3. **`kind` stays in the adapter.** Its readers are the scan's folder check and `Catalog.adventures`; nothing in the
   domain reads it, so `PluginManifest` does not gain it (rule 5). `Kind` has `World`, read only so that a world
   manifest in `rules/` or `adventures/` is told what the old engine tells it (an unknown key `system`, or "kind
   "world" does not belong in rules/").
4. **The scan keeps its own `InstalledTwice`**, in the old catalog's place and words, and also hands every copy on,
   so `Selection.of` gives its `InstalledTwice` where the old `loadRun` reports the scan's issue
   (`ScanSelectionTest`); 26 renders the selection's with the scan's and does not add it twice (14.4).
5. **Each `Selection.Finding` rendered as an issue is left to 26**, as 14.4 has it, though the brief for 24 listed it:
   two of the eight are rendered as the scan's own findings (a plugin the scan refused, in place of `Missing`; a
   copy, by the scan's `InstalledTwice`, which knows the first copy's folder), so rendering is putting the two lists
   together, which needs the run's selection and is 26's; the six others have no reader before then.
6. **Findings are typed**, each giving its `issue`. The file of every issue is the storage's path, as the old
   engine's are, so the tests compare them with the oracle's directly; `Issue` is a data class for it.
7. **A scan reads files given relative to a storage**, `scanPlugins(storage, roots)`, as the old `Storage` does, so
   findings name `plugins/rules/a/plugin.yaml` and the copy's "also at plugins/rules/a", never a machine's path.
8. **A manifest read through a symlink**: as the old storage does, the symlink is told and the file it leads to is
   read when it is inside the storage, and "path escapes storage root" when it is not.

### Deliberate differences from the old engine

- **The words after "cannot read: "** are snakeyaml-engine's, or Java's for a file that is not one (a folder): the
  old engine prints the `yaml` package's or Node's. The tests compare such a finding as "cannot read" alone, but for
  the storage's own "path escapes storage root". A key written twice in one map is the adapter's own words.
- **A number past the largest `Int` is no version**: `version: 2147483648.0.0` is "version: must be x.y.z", and a
  range's, a system's or a requirement's number the same, each in the old words for a bad value, where the old
  engine accepts any run of digits. **Zeros before a number are dropped**: `01.002.0003` is 1.2.3, `^01` is `^1`.
  Both since slice 12 (section 18); no manifest under `plugins/` or `tests/fixtures` has either, and
  `ShippedPluginsTest` sees each print as written.
- **A key is kept as written.** The old engine reads a manifest into a JavaScript object, so a key `1.0` is `1`, `0x10`
  is `16`, `~` and `null` are the empty text, `true` and `True` are `true`, and keys that read as whole numbers are
  listed first, smallest first. That changes the words of an "Unrecognized key" (`YamlDocumentTest`), and where two
  keys become one it changes the finding: `1:` beside `1.0:`, `null:` beside `~:`, `true:` beside `True:`, `0x10:`
  beside `16:` are a key written twice there ("cannot read") and two unknown keys here; `1:` beside `"1":` is the
  reverse, one unknown key there and a key written twice here. Either way the manifest is refused.
- **A key that is not a scalar** (`? [a]`, `? {a: 1}`, an alias of a map) cannot be read; the old engine makes text
  of it and reports it as an unknown key.
- **Explicit tags**: a core tag (`!!null`, `!!bool`, `!!int`, `!!float`) gives its value only where the core schema
  reads the text as that tag, and leaves the text as written otherwise (`!!int abc` is the text abc, `!!float 1` the
  text 1, `!!int "12"` the number 12), as the old engine does (validator round). The others differ: `!!binary`,
  `!!timestamp`, `!!set` and `!!omap` give the old engine its own types ("received Buffer", "Date", "Set", "Map");
  here such a scalar is its text and such a collection a map or a list. An unknown tag is text in both.
- **A number in hex or octal** (`0x3`, `0o5`) is the number it writes, as the old engine reads it; one of hundreds of
  digits is `Infinity` in both. Until slice 27's validator round it was read as 0 (the record here said a finite
  number, which was wrong): `NumbersTest`, `FoesTest` and `PartsReadTest` now read it through the story and d6. The
  core schema's other forms read as the old engine reads them (`+3`, `3.`, `1e0` whole; `.5` not whole; `1_0`, `0b11`,
  `-0x3`, `0X3`, `0o8` text), the oracle's `slice27fix/oracle.out`.
- **A `%YAML` directive is not followed.** The old reader reads a document under `%YAML 1.1` with YAML 1.1's schema
  (`yes` and `on` are booleans, `1:20` a number, `2001-12-14` a date, `<<` merges) and one under `%YAML 2.0` with a
  warning; here every document is read with YAML 1.2's core schema, and `%YAML 2.0` cannot be read.
- **What the reader accepts at its edges**: a raw control character or NUL in a scalar cannot be read here and is
  read there; a file whose lines end in a lone carriage return is read here and cannot be read there; a document
  nested more than 500 deep cannot be read here, where the old reader reads one some 900 deep and gives up near 1000,
  as its call stack allows; aliases are bounded differently, the library's 50 aliases of a list or map and at most
  10,000 values read again through aliases here, against the old reader's count of aliases weighed by what each
  holds (200 aliases of one scalar cannot be read there and are read here).
- **`worlds/` is not scanned**: world plugins are Later (14.5). A root's `worlds/` is neither read nor checked, so a
  `worlds/` copy of an id met before an adventure of that id makes the adventure a later copy there and the first
  copy here.
- Registered in `differences.json`: `manifest-version-numbers` (`notWithShippedContent`), the numbers past `Int` and
  the zeros; and `manifest-yaml-edges` (`notWithShippedContent`), the directive, the tags the old engine makes its own
  types, the edges of what the reader accepts and the `worlds/` copy, each of which changes which manifests are taken.
  The key collisions change the finding of a manifest refused either way; the rest change only words, or are Later,
  which `blackbox.md` section 7 does not list.
- **"only an adventure can set precedence"** is not reported: `precedence` is read and dropped (Later, with
  precedence), as the old scan accepts it and only its loader reports it.

### Rule 5: readers

| Member | Reader in main code | Behaviour test |
|---|---|---|
| `scanPlugins` | none before 26 (the content source) | every `Scan…Test`, `ShippedPluginsTest` |
| `Catalog.installed` | none before 26 (`Selection.of`) | `ScanOrderTest`, `ScanSelectionTest`, `ScanCopiesTest`, `ShippedPluginsTest` |
| `Catalog.adventures` | none before 26 (`ContentSource.adventures`) | `ScanOrderTest`, `ShippedPluginsTest` |
| `Catalog.findings`, `Finding.issue` | none before 26 (a refused selection's issues) | every scan test |
| `Kind`, `KindFolder` | the scan's checks, `Catalog.adventures` | `ManifestKindTest`, `ScanManifestTest`, `ScanCopiesTest` |
| `Flaw`, `Problem`, `Shape` | `Finding.Malformed` | every `Manifest…Test` |
| `Issue`'s equality | none (compared by the tests) | every scan test |

### Tests

Kernel 217, story 201, run 243, application 111, adapters/content-yaml 45 (new), d6 21, tools/architecture 29 (run
and application as slice 23's validator round left them).

| File | Tests |
|---|---|
| `ManifestShapeTest` | `an id that is not text is told what it is` (22 rows); `an id written as text in any way reads`; `each key is told the shape it must have`; `a value met again inside itself is told what it is`; `a key that must be written is told it is missing`; `a manifest that is not a map is told what it is` |
| `ManifestPatternTest` | `text of the wrong form is told the form it must have`; `a requirement is told what is wrong with its plugin and its range`; `a bad requirement is found wherever it is listed` (first, middle, last) |
| `ManifestKindTest` | `a manifest of no known kind is told only that`; `a manifest of each kind reads as that kind`; `a world names no rule system` |
| `ManifestKeysTest` | `a key no manifest has is refused` (one, two in the order written, in a requirement, `<<`); `a requirement with neither key is told of both`; `every flaw is told in the order the keys are checked` |
| `ManifestKeptTest` | no requirements; requirements in the order written with one named twice; one named again by an alias; edition, attribution and precedence accepted and not kept |
| `ManifestVersionTest` | zeros before a number; the largest `Int`; a number past it refused in each of the five places (differences) |
| `YamlDocumentTest` | text that is not one document cannot be read (unclosed, two documents, a key twice, a key twice in a nested map, a key that is a list); a key written twice is named; a byte order mark; a key kept as written (difference) |
| `ScanOrderTest` | every plugin handed on in the order met; the roots in the order given; each later copy found where it is met; the adventures, both ways round |
| `ScanSelectionTest` | a run refused for each copy it needs in the order the copies were met (not the order they load in); the first copy met is the one a run reads (version 2 first: `RequirementNotMet` then the copies); a run that needs no copy is chosen |
| `ScanFilesTest` | every file a plugin may not hold, in path order, before the manifests' (16 findings); a plugin with such files still handed on; a root with no kind folders |
| `ScanManifestTest` | every manifest that cannot be a plugin of its folder (22 findings); only a manifest of its folder handed on; a manifest that leads out of the storage |
| `ScanCopiesTest` | a copy is only of a plugin that was read; every copy that was read handed on |
| `FindingTest` | `a finding of nothing wrong cannot be made`: an id that is its folder's name, a kind that is its folder's, a value of the shape expected (rule 2, as `AnotherSystem` and `AnotherAdventure` refuse being the same) |
| `ShippedPluginsTest` | `plugins` and `tests/fixtures` scan clean, each manifest printed as written, and together hold two adventures twice |

Every expected issue, order and message is the oracle's, but for the recorded differences, which are the decision.
The shipped folders are read from the repository (`reroll.repository`, set by the module's build, which also makes
them the test task's inputs), as section 14.7's open question 4 recommends. Test files are under 130 lines.

### Mutation pass

One mutant at a time in a copy of `kotlin/` (with `plugins/` and `tests/fixtures` beside it) under the scratchpad
(`slice24/mutclone`), never in the worktree, `nice -n 15 gtimeout 10m` each, `:adapters:content-yaml:jvmTest`.
Runner `mut.py`; list `muts24.json`, verdicts with the killing tests in `muts24.out`, the rerun in `rerun24.out`.

**100 mutants, 98 killed, 2 survivors explained.**

- `Issue`, 1: a plain class. `Shape` and `Yaml`, 7: three words; NaN, the two infinities. `YamlDocument`, 18: the
  byte order mark kept; `<<` merged (two ways); the JSON schema; a key twice allowed, its reason without the key;
  what is met again inside itself read as a list, as a map; a node left open (an alias used twice); null, true, a
  whole number and a decimal read as text; hex as NaN; the sign and the case of `.inf` and `.nan`. `Kind`,
  `Problem`, `Flaw`, 4: the kinds reordered; one unknown key told in the plural; the keys joined without a space; a
  path written for the whole.
- `ManifestReader`, 28: an unknown kind read as rules, a kind matched ignoring case; the version read before the id,
  the system before the requirements; `distribution` unchecked or allowed absent; `edition`, `attribution`,
  `precedence` and its items unchecked, a place counted from 1; a world allowed a system; a manifest with flaws
  read (world and rules); every key known; an adventure read as rules; the requirements reversed (survived at first:
  the test's list read the same both ways, `zeta, alpha, zeta`; it is now four with two ranges of zeta, and the
  mutant dies), once each, without the last, sorted; a requirement not a map told it should be a list; its keys
  unchecked; its range told as a version; absent told as null; not a map told it should be a list; the unknown keys
  reversed, sorted, told first.
- `Catalog`, 13: `installed` reversed, once each, without the last, sorted; `adventures` of every copy, made distinct
  after the folder check, of the rules, sorted; five findings' words.
- The scan, 29: the roots reversed; `adventures/` first; a stray symlink told stray; stray files grouped; symlinks
  inside unchecked, checked after the file type, not grouped; file types unchecked; `.json` refused; the case of an
  extension kept; a leading dot taken for one; the extension of the whole path (survived at first: no file with a
  leading dot sat in a subfolder; `sub/.yaml` added from the oracle, and it dies); the first copy's folder
  overwritten; copies not handed on, not found; an unreadable manifest without "received undefined"; flaws reversed;
  the kind checked before the id; the kind or the id unchecked; the listing unsorted, by folder name, in reverse; a
  kind folder's symlink followed; a missing kind folder walked; `.DS_Store` listed; the escape unchecked, its words;
  a folder read as no manifest.

Then the three `require`s that keep a finding from saying nothing is wrong (`mutsRequire.json`, `mutsRequire.out`):
each dropped is killed by `FindingTest`.

Survivors: **`Yaml.Mapping.get` taking the last of a key** is equivalent: a map with a key twice is unreadable before
anything looks a key up. **The reason of an unreadable document emptied** is not compared, by decision: its words are
the YAML library's (a difference above); the adapter's own reason, a key written twice, is (`YamlDocumentTest`).

The validator round of slice 23 (section 30) changed `Resume.kt`, mutated here too (`mutsResume.json`,
`mutsResume.out`), `:reroll-domain:run:jvmTest`: an `IllegalArgumentException` let through, and `Damaged` given as
`Unsettled`, are killed by `ResumeDamagedTest`. **`AnotherSystem` dropped from a damaged refusal survives**: with
another system the run is not seen settled, so only a fold that refuses an argument reaches it, and neither d6's nor
any test system's fold refuses one; a D&D fold may.

### Owed to later slices

| Slice | What |
|---|---|
| 25 | `Yaml` grows into the `Node` a system's decoders read (with the file and place); the scan's list of each plugin's files, which the old catalog keeps beside the manifest, arrives with its reader. |
| 26 | `ContentSource.adventures()` hands on `Catalog.adventures`, `open` scans and selects; the module depends on `application`; each `Selection.Finding` rendered with the scan's findings (14.4). A root outside the storage (`../x`, an absolute path) is listed by the scan, where the old storage throws "path escapes storage root"; `open` decides it (validator round). A kind folder that is a regular file, and the other odd forms of a root, are settled in slice 25's validator round (section 32). **Built in 26b, section 35**: the scan refuses such a root, in the old words. |
| Before the Kotlin app ships | `THIRD_PARTY_NOTICES.md` names the Maven dependencies the app bundles: snakeyaml-engine-kmp, okio, urlencoder-lib and the Kotlin standard library (validator round). |
| Later | `worlds/` and world plugins; `distribution`, `edition`, `attribution`, `precedence` and "only an adventure can set precedence"; a key's text read as the old engine's object would print it, if a message ever matters. |

### For the D&D track, when it merges this

- Nothing of the seam changed. `Issue` is a data class.

### Slice 24, validator round

The validator (`/private/tmp/claude-501/s/881077021664/scratchpad/validator24/`: `cases.ts`, `old-scan.ts`, the old
and new outputs and their `diff.txt`, `probe-stack.txt`, `probe-bomb.txt`) found three manifests that stopped the whole
scan, and records that were not true. Fixed, each with a test that reads a real file, the oracle rerun over the new
cases (`slice24fix/oracle-scan.ts` over `slice24fix/cases.json` and `depth*.json`):

1. **A core tag on text it does not fit threw** (`id: !!float abc`, `!!float 0x10`, `!!float ""`, `!!float 1_0`:
   `NumberFormatException`). A scalar with a core tag is that tag's value only where the core schema reads its text as
   that tag; otherwise it is the text as written, as the old engine reads it (`ManifestTagTest`, both ways, 18 rows).
   This also aligns `!!int abc`, `!!bool yes`, `!!null x`, `!!float 1` and `!!int 1.5`, which were values.
2. **Aliases that repeat a list millions of times ran out of memory** (3 aliases a level over 16 levels, 2 over 25,
   inside the library's cap of 50). Reading a document counts the values met again through aliases and refuses one
   past 10,000 ("cannot read: its aliases repeat more than 10000 values").
3. **A document nested 5,000 deep overflowed the stack** in the library's composer. The document's events are read
   first, one after another, and one nested more than 500 deep is refused ("cannot read: it is nested more than 500
   deep") before it is composed.
   The three are in `ScanReadTest.a manifest too large or too deep to read is told it cannot be read and the others
   are read`: the scan gives its catalog, with each finding in the old engine's place and the other plugins read; with
   them, a manifest of 600 lists side by side, one list aliased 50 times and 10,001 values are read, as there, and the
   two depths either side of the limit.
4. **A symlink loop as a manifest** was "missing plugin.yaml"; it cannot be read, as there, and one that leads nowhere
   is still no manifest (`a manifest symlink that leads nowhere is no manifest and one that leads to itself cannot be
   read`). **A file that cannot be opened** was told by its whole path on the machine; its reason is now the
   library's, or "cannot be opened", and the storage's path (`a manifest that cannot be opened is told so by its path
   in the storage`).
5. **Dead and loose code**: `keyOf`'s branch for a key that is not a scalar fails loudly (the library refuses such a
   key first); `Problem.UnknownKeys` is a data class (`the same keys no manifest has are the same flaw`);
   `InstalledTwice` cannot name its own folder as the first copy's (`FindingTest`; undone in slice 25's validator
   round, since a root given twice holds its own copies); the byte order mark test writes
   out what it expects. **Gaps**: a manifest read from disk as UTF-8 after a byte order mark, with a key not in ASCII
   (`a manifest is read as UTF-8 after a byte order mark`), and names that differ in case, listed capitals first
   (`names are listed by their code units`).
6. **Records corrected** above: the key collisions, the explicit tags, the `%YAML` directive, the reader's edges and
   the `worlds/` copy, and `differences.json`'s new `manifest-yaml-edges`; owed to 26: roots outside the storage and a
   kind folder that is a file; owed before the app ships: the third-party notices. `settings.gradle.kts`'s header
   names no engine.

Mutation pass (`slice24fix/muts.json`, `muts2.json`, `muts3.json`, run in the slice-25 clone): **15 mutants, all
killed**, after one that lived and gave the rows at the limit: the limit at 1000 lived while the test's depths were 200
and 1000 (1000 is past it either way); with rows at 499 and 500 deep, the limit at 499 and at 501 die. The others: the
depth check dropped, made at the end only, counting collections and not nesting, at 100; the repeats unbounded (the
test runs out of memory) and at 50, every node counted; a tag always kept, never kept; a symlink that leads
nowhere unreadable; the reason with the machine's path; a copy in its own folder allowed; `UnknownKeys` compared by
identity.

After slice 25 merged on top, three of the validator's own survivors were run against these tests
(`slice24fix/muts4.json`): reading as Latin-1, listing ignoring case, and an empty reason for a file that cannot be
opened, each killed by `ScanReadTest`. Every `.yaml` file under `plugins/` and `tests/fixtures` (93) reads within the
new limits.

adapters/content-yaml 53 tests (was 45).

## 32. Slice 25 in detail

`adapters/content-yaml`, package `yaml.content`: the content entries of a run, read from the files of each of its
plugins' content folders through the seam a rule system implements to be read from YAML, `SystemFiles`, and put
together by the kernel's `Library.of`; each finding, of reading a file or of the library, told as the old engine's
`Issue` in the file it names and in the old engine's order. Adventures (26) and d6's implementation of the seam (27)
are later. Oracles, in `/private/tmp/claude-501/s/881077021664/scratchpad/slice25/`, run with Node 26 over the old
engine's source:

- `oracle-content.ts` (output `oracle-content.out`): twelve cases, each a set of real folders written in a temporary
  directory and read by `scanPlugins` and `loadRun` (`engine/run/loader.ts`) through `createNodeStorage`. The rule
  system is the d6 fixture under the id `coins` with two content kinds of its own, `cards` (`card`) and `tokens`
  (`token`), whose entries have an `id`, a `replaces` that may be left out, a `name` and `links` that may be left
  out, their references; each kind's `parse` is wrapped to log the folder and the item's name, so the seam's calls
  are compared too. The catalog's issues of the selected plugins, which `loadRun` puts first, are checked to be
  exactly the scan's and stripped, so what is printed is what reading the content found. Eleven cases are tests as
  they are; the twelfth, `world-folders`, is the difference below.

### What was built

```kotlin
// yaml.content (common)
interface SystemFiles<out T : ContentEntry> {
    fun entry(folder: String, item: Yaml): Decoded<T>       // folder: one of SystemDefinition.contentKinds' keys
    sealed interface Decoded<out T : ContentEntry> {
        class Entry<out T : ContentEntry>(val entry: T) : Decoded<T>
        class Refused(flaws: List<Flaw>) : Decoded<Nothing>   // never empty, each at its place in the item; a copy
    }
}
sealed interface Content<out T : ContentEntry> {
    class Read<out T : ContentEntry> internal constructor(val library: Library<T>) : Content<T>
    class Refused internal constructor(val issues: List<Issue>) : Content<Nothing>     // never empty
}
internal sealed interface Told<out T> {                       // what one item or file gives, in order
    class Handed(plugin, entry: T, file, kind: ContentKind)
    sealed interface Found { plugin; file; message; issue }
        UnknownFolder(folder, system), NotYaml, Unreadable(reason), NotAList, Malformed(item: Int, flaw: Flaw),
        KindNotFolder(entry: ContentId, kind: ContentKind)
}
internal fun issuesOf(told: List<Told<ContentEntry>>, found: List<Library.Finding>): List<Issue>

// yaml.content (JVM)
fun <T : ContentEntry> readContent(storage: Path, catalog: Catalog, selected: Selection.Selected, files: SystemFiles<T>): Content<T>

// yaml.plugin, changed
sealed interface Yaml                                    // public; Mapping and Sequence with internal constructors
Problem.NotContentId                                     // "must look like plugin:kind/name"
internal class Catalog.Plugin(folder: KindFolder, root: String, manifest: PluginManifest, files: List<String>)
internal fun Catalog.plugin(id: PluginId): Catalog.Plugin?          // the first copy met
internal fileText, FileText, extensionOf                  // were private to PluginScan.kt
```

`readContent` is the content half of `loadRun` (`loader.ts` 501-582, with `parseContentFile` and `addEntry` at
384-460, and the issues of 647-750), step by step in its order:

1. **Plugin by plugin in `Selected.order`**, each read from its first copy in the catalog (the one `Selection.of`
   chose), file by file in the order the scan listed them, by path code unit by code unit, the files the scan told
   (a symlink, a type outside the allowlist) included, as the old engine keeps them in the plugin's record.
2. **Each file**, the first of these that applies: a file in the plugin's own folder is passed over (its manifest,
   or an adventure's story: 26); in an adventure, a file under `assets/` or `narration/` is passed over; a folder
   that is no key of the system's `contentKinds` is "unknown content folder "<folder>" for system <id>"; a file
   whose type, without case, is not `.yaml` is "content files must be .yaml" (`.yml` and `.json` are refused,
   `.YAML` is read); a file not there (a symlink that leads nowhere, which the scan has told) gives nothing; one that
   cannot be read, or leads out of the storage, or is not one YAML document, is "cannot read: <reason>", and only
   that; one that is not a list (an empty file, a comment, `~`, a map, text) is "must be a list".
3. **Each item**, in the order written, is handed to `SystemFiles.entry` with its folder, once: refused, each flaw is
   told at the item's place before its own (`2.links.1: …`, `0: …` for the whole item); an entry whose id has
   another kind than its folder's is told in `NotOwn`'s words (`id "p:token/w" must start with "p:card/"`) and not
   handed to the library; any other entry is handed to `Library.of` under its plugin.
4. **`Library.of(selected, entries by plugin in that order, named = none)`**. Each `NotOwn` and `DeclaredTwice` is
   told at the declaration it is of, among what reading that plugin's files found; then the library's other findings
   in its order, each in the file of the entry it names (the entry that replaces, or the one whose reference it is):
   the first declaration of that id in its own plugin, which is the one the library reads.
5. `Read(library)` when nothing was found, else `Refused(issues)`.

A content file is read as a manifest is, through slice 24's `fileText` and `YamlDocument`, so what its validator
round bounds holds here too: a document nested more than 500 deep or whose aliases repeat more than 10,000 values
cannot be read, a symlink that leads to itself cannot be read and one that leads nowhere gives nothing, and a core tag
on text it does not fit is the text.

The k-th `NotOwn` of an id under a plugin is that id's k-th declaration handed over by the plugin, and the k-th
`DeclaredTwice` its (k+1)-th: a plugin's entries of one id are all of another plugin, or all of its own and the first
read. An item refused for its shape or its kind is never handed over, so it is not counted
(`an entry refused for its kind or its shape declares nothing`).

### Architecture changes

New package `yaml.content` in `adapters/content-yaml`, reading `yaml.plugin`, `kernel.content`, `kernel.library`,
`kernel.plugin`, `kernel.selection` and `kernel.system`. Generated: its box and its edge to `yaml.plugin` in the
component view, its baseline line, its class page and the index's row, and `yaml.plugin`'s page (`Catalog.Plugin`,
`Problem.NotContentId`, `FileText`). `ArchitectureSettings.kt` is unchanged: the module was named in 24, and the new
package needs no view of its own. In `architecture.md`: section 2's content container and its row, section 3's
module box and row, 3.6's paragraph and import table with `yaml.content`, the planned table without it, section 4's
`SystemFiles` built with a solid edge from the adapter and its row, and 7.1's row for the adapter's seam.
`kotlin/CLAUDE.md`'s layout names `yaml.content`.

### Where the plan and the old engine disagreed or the plan was open, and what was decided

1. **`SystemFiles` has one member, `entry(folder, item)`.** The plan lists `system` too. Which folders a system reads
   and the kind of id each holds are `SystemDefinition.contentKinds`, which the selection hands over with the system,
   and so is the system's id, which "unknown content folder" prints; a member giving them again would have no
   reader (rule 5). The factory of S4 (`SystemFiles.system(entries)`, Later) is another member, with its reader.
2. **`SystemDefinition.contentKinds` stays in the kernel.** Its comment said it would move out with this slice. It
   is read here, by folder, and D29 fills it for D&D; moving it to the seam would change the kernel, d6 (whose YAML
   seam is 27's) and ten test systems for nothing this slice needs. The comment now says what it is.
3. **There is no `Node`.** The plan's `Node` carries the file and the place for an issue. The adapter knows the file
   and the item's place, and adds both; a decoder says where in the item a flaw is, as the manifest reader says
   where in a manifest, so the decoder reads slice 24's `Yaml`, made public, and nothing names the YAML library.
   `Yaml.Mapping` and `Yaml.Sequence` keep internal constructors, so their lists stay the reader's alone.
4. **A decoder's flaws are `Flaw`s of `Problem`s**, slice 24's, which gain `NotContentId`. `Problem` is sealed in the
   adapter, so the words of every zod-shaped message are the adapter's, and a system that needs another asks for it
   (14.4).
5. **A refused run's content gives `Issue`s**, not typed findings: the library's findings are typed in the kernel,
   the decoder's are `Flaw`s, and what the adapter finds of its own is a typed `Told.Found`, each told as an issue
   at the end, since the only reader is the player: `Opened.Refused` takes issues.
6. **Files in a plugin's own folder are 26's.** The old engine tells a `.yaml` file there that is not the manifest
   or, in an adventure, one of its story files, "unknown file", and reads the story files; both belong with the
   story (14.4). `readContent` reads folders only, and the tests write no other file there.
7. **`Catalog.plugin(id)` takes the first copy met**, the one `Selection.of` reads. With another copy of a plugin the
   run needs, the selection is refused, so which copy is read cannot be seen (mutation pass).
8. **What an adventure names** is handed to `Library.of` as nothing: it is 26's, with the adventure. A
   `Library.Finding` with no entry (`from` null) is told with no file, the old engine's way, untested until 26.
9. **The slice-24 owed row**: "`Yaml` grows into the `Node` a system's decoders read" is point 3; "the scan's list of
   each plugin's files arrives with its reader" is `Catalog.Plugin`.

### Deliberate differences from the old engine

- **World lore folders are of no kind.** The old engine reads a folder named for a world kind in a rules or adventure
  plugin as that kind: `places/` and the other lore folders are "content folder "places" is lore, which belongs in a
  world plugin", and `rulings/` is read as rulings. World kinds are Later (14.5), so here each is "unknown content
  folder" (`a folder of world lore is no content folder`). No plugin under `plugins/` or `tests/fixtures` has such a
  folder. It changes which runs load, as the `worlds/` copy of slice 24 does, so it is registered the same way:
  `content-world-folders` (`notWithShippedContent`) in `differences.json`.
- **Twins (`playsAs`), `reprint` and `library`** are the D&D track's: an item with a `playsAs` is not put aside to be
  read after every plugin, and the test system's decoder refuses the three as unknown keys. No oracle case has one.
- The words after "cannot read: " are the YAML library's or Java's, as in slice 24; the tests compare such an issue
  as "cannot read" alone, but for "path escapes storage root".

### Rule 5: readers

| Member | Reader in main code | Behaviour test |
|---|---|---|
| `readContent`, `Content` | none before 26 (`open`) | every `Content…Test` |
| `SystemFiles.entry`, `Decoded` | `readContent` | `CardFiles` in every `Content…Test`; `the system is handed each item of the files it reads once and in order`; `DecodedTest` |
| `Yaml` public | a system's decoder: `CardFiles` (tests), `D6Files` (27) | `ContentFindingsTest` |
| `Problem.NotContentId` | a system's decoder | `an item that does not fit is told each thing wrong at its place in the file` |
| `Catalog.plugin`, `Catalog.Plugin` | `readContent` | every `Content…Test` |

### Tests

Kernel 217, story 201, run 243, application 111, adapters/content-yaml 70 (53 after slice 24's validator round), d6 21,
tools/architecture 29.

| File | Tests |
|---|---|
| `ContentOrderTest` | `entries are read in the order their files are listed and their items written` (`listing`); `the system is handed each item of the files it reads once and in order` (its calls); `plugins are read in the order they load and one outside the run is not read` (`plugins`); `a run whose content reads well plays every entry of every plugin` (`built`: what plays for six ids) |
| `ContentDeclaringTest` | `each later declaration of an id is told in its own file` (`declared-twice`); `an entry refused for its kind or its shape declares nothing` (`refused-copies`); `an id of another plugin or of another kind than its folder is told where it is read` (`not-own`: each half alone and both, twice of one id) |
| `ContentFilesTest` | `every content file that cannot be read for entries is told` (`files`: every way a file is refused, a symlink inside and one leading out, a folder inside `cards/`, `.YAML`); `the system is handed only the items of files read for entries` (its calls); `an adventures pictures and clips are not its content` (`adventure-folders`); `a folder of world lore is no content folder` (the difference) |
| `ContentFindingsTest` | `what reading a file finds is told among the entries the library would not declare` (`interleaved`); `an item that does not fit is told each thing wrong at its place in the file` (`shapes`); `what the library finds is told in the file of the entry it names` (`library`: one of every finding of an entry, an id declared by two other plugins before its own, a ring led into from another file, and the first entry to replace listed before entries whose ids sort before it) |
| `DecodedTest` | `a refused entry keeps its flaws when the callers list changes`; `an entry cannot be refused for nothing` |
| `ToldTest` | `an entry of its folders kind cannot be told it is not` |

Every expected issue, order, call and entry is the oracle's, but for the difference. The test system is `coins`
(`Coins.kt`), its entry `Card`, immutable, and its seam `CardFiles`, a hand-written `SystemFiles` that reads a card as
the oracle's schema does, key by key in the schema's order and the unknown keys last, and records each item it is
handed. Test files are under 170 lines.

### Mutation pass

One mutant at a time in a copy of `kotlin/` (with `plugins/` and `tests/fixtures` beside it) under the scratchpad
(`slice25/mutclone`), never in the worktree, `nice -n 15 gtimeout 10m` each, `:adapters:content-yaml:jvmTest`.
Runner `mut.py` (slice 24's), list `gen-muts.py` (`muts25.json`), verdicts with the killing tests in `muts25.out`; after
slice 24's validator round merged under this slice, the 24 mutants of the library's rendering (`ContentIssues`), the hand-over and the
catalog were run again (`muts25b.json`, `muts25b.out`).

**75 mutants, 74 killed, 1 equivalent.**

- `ContentReading`, 39: the plugins reversed, by id, the first only; the files reversed, by name, without the last;
  files in a plugin's own folder read; an adventure's `assets/` and `narration/` read, a rules plugin's skipped, only
  one of the two skipped; an unknown folder silent, under the plugin's id, naming the file; the type unchecked, with
  its case, checked before the folder; the path without the plugin's root; a missing file told unreadable; a failed
  read silent, without its reason; an unreadable document silent, also told not a list; nothing and a map read as
  an empty list; the items reversed, without the first, counted from 1; the flaws reversed, the first only; the kind
  unchecked, the plugin checked in its place, a refused entry handed on too; the seam asked twice, handed the path;
  a library built despite findings, the library's findings dropped; the entries handed over reversed, by id.
- `ContentIssues`, 21: `NotOwn` at the declaration after, `DeclaredTwice` at the first; the times not counted; the
  declarations of any plugin; the file of the last declaration; `NotOwn` under the id's plugin; the library's findings
  first, reversed, the declaring ones after what reading found; `AlreadyReplaced` in the file of `by`, a cycle in the
  file of `through`, `ReferenceUnrequired` in the file of the reference, `ReplacesUnrequired` in the file of the
  replaced; eight findings' words.
- `Told`, 8: five words; the item's place always joined, dropped; `KindNotFolder`'s check. `SystemFiles`, 2: the flaws
  not copied, refused for nothing. `PluginScan`, 3: the root of the kind folder, the files by name, without the last.
  `Problem`, 1: the content id's words. `Catalog`, 1: the last copy (below).

Every mutant of reading and rendering is killed by a test of the group it belongs to; `what the library finds is told
in the file of the entry it names` kills every `ContentIssues` mutant but two: the counting, which
`each later declaration of an id is told in its own file` kills, and the declaring findings put after what reading
found, which the tests of files and of declaring kill.

**The entries handed over sorted by id lived at first**: a stable sort keeps each id's declarations in their order, so
the declaring findings stayed in place, and the library's later findings were of entries already in id order. The
library test's first entry to replace is now `over:card/zu`, listed before `v`, `w` and `y` (the oracle rerun gives
the same issues with the new id), and the mutant dies there.

**`Catalog.plugin` taking the last copy lives, equivalent**: a run that needs a plugin installed twice is refused by
`Selection.of` (`InstalledTwice`), so no selected plugin has a second copy to read.

Not mutated: `Content`'s two classes and `Told.Handed`, plain holders a test compares through what they hold; the
`requireNotNull` of a selection not chosen from the catalog, which throws either way.

### Owed to later slices

| Slice | What |
|---|---|
| 26 | Files in a plugin's own folder: the story files, "unknown file"; what an adventure names handed to `Library.of` and its findings told with no file; the adventure's issues after its plugin's content issues; `open` reading the catalog's first copy as here. |
| 27 (built, 36) | `D6Files`: d6's decoder of `foes/` and `tricks/`, with the `Problem`s d6's schema needs (`menace` a whole number from 1 to 6). |
| Later | World kinds and lore folders; the system factory that reads `Library.entry` (S4). |

### For the D&D track, when it merges this

- **D29 implements `SystemFiles<DndEntry>` for D&D's content kinds**, in the D&D file adapter (D&D 5.2), against
  this seam:
  - `entry(folder, item)` is called once per item of a `.yaml` file of each folder in
    `DndSystem.definition.contentKinds`, which D29 makes complete: each folder by name, each kind's `idPrefix`.
    The adapter has already refused another folder, another file type, an unreadable file and one that is not a
    list; a folder outside `contentKinds` never reaches the decoder, so its `when (folder)` can trust it.
  - It returns `Decoded.Read(entry)` or `Decoded.Refused(flaws)`, never empty (`Decoded` is top-level since slice
    26a). Each `Flaw` is at its place inside the item (`name`, `actions.0.damage`; "" for the whole item); the
    adapter puts the item's place and the file before it. To match zod's issues one for one, a decoder checks the keys in the schema's order, the base keys
    first (`id`, `replaces`, `playsAs`, `reprint`, `library`), then the kind's own, and the keys the kind does not
    have last, as one `Problem.UnknownKeys`, and goes on past a flaw to report every one.
  - It need not check that the id is of its plugin or of its folder's kind: the adapter does both, in the old words.
  - The entry's `references` are what the library checks (`ContentEntry`); `replaces` is followed by the library.
    The entry class is immutable (section 19).
- What D&D needs that is not here, each the engine track's to add when asked (7.1): zod's words for a number out of
  range, not whole, a value not one of a list, a string too short; a public way to make `UnknownKeys`; twins
  (`playsAs`, read after every plugin, with their three issues), `reprint`, `library`, `derive`, precedence. Each
  is a new `Problem` member or a new step of `readContent`, additive.
- The decoder reads `Yaml` (`yaml.plugin`): `Mapping.entries` in the order written and `get(key)`, `Sequence.items`,
  `Text.text`, `Number.value`, `TrueOrFalse.value` (since the validator round: `ritual: false` and `addDex: false`
  are read apart from `true`), `Nothing`, and each one's `shape` for "received …".
- `Yaml.Mapping` and `Yaml.Sequence` have internal constructors, so a decoder in another module cannot build a
  `Yaml` by hand: its tests read real files through the adapter, as `CardFiles`' tests do here. `UnknownKeys` gets a
  public constructor in 27, the first decoder outside the module.

### Slice 25, validator round

The validator (`/private/tmp/claude-501/s/881077021664/scratchpad/validator25/`: `cases.ts`, `oracle.ts`,
`content-diff.txt`, `root-twice.ts`, `probe-bom.ts`, `muts.py`) matched the old engine on some 166 issues and 439 calls
of a decoder of its own, and found two defects and eight smaller things. Fixed, each with a test; the oracle for the new
rows is `slice25fix/oracle-roots.ts` (`oracle-roots` printed to the console) and `slice25fix/oracle-shiny.ts`
(`oracle-shiny.out`), the slice-25 oracle with a card's `shiny`:

1. **A root given twice stopped the scan.** `InstalledTwice` refused to name its own folder as the first copy's (slice
   24's validator round), which a root given twice does: `scanPlugins(storage, ["y", "y"])` threw. The `require` and
   its `FindingTest` row are gone; the old engine's `duplicate plugin id, also at y/rules/a` is
   `a root given twice holds each of its plugins twice` (`ScanRootsTest`). **The odd forms of a root are decided**: a
   root is the folder its path leads to (`y/`, `y//`, `./y`, `z/../y` are `y`), and the same root written two ways
   holds its plugins twice; a root, or a `rules/` or `adventures/` folder, that is a file holds no plugin, and so does
   a root that is not there. The old engine cuts each listed path by the length of the root as written, so under
   `y//`, `./y` or `z/../y` it finds no plugin and tells of a stray file under a garbled name (`gin.yaml`,
   `plugin.yaml`), and under `y/` of `missing plugin.yaml` under the plugin `""` at `y//rules//plugin.yaml` (and
   `y//adventures//plugin.yaml`; corrected in slice 26a's validator round), and it throws `ENOTDIR` for a root or a kind folder that is a file: each a recorded difference,
   `odd-plugin-roots` in `differences.json`. A root outside the storage stays 26's.
2. **True and false could not be told apart**: `Yaml.TrueOrFalse` is a data class with its `value`, and every `when`
   names it with `is`. `ContentValuesTest`: the coins decoder reads a card's `shiny` (`false`, `true`, absent,
   `FALSE`, `True`), and `yes`, `1` and `'true'` are refused as not a boolean, each as the old engine gives it.
3. **The alias limit is pinned**: `aliases may repeat ten thousand values and no more` (`ScanReadTest`): 10,000 values
   met again through aliases are read, 10,001 are not. The limit is this reader's own (a difference since slice 24),
   so the rows pin the decision.
4. **A byte order mark before a list in block style**: the old reader cannot read such a file, this one drops the
   mark and reads it. Recorded in section 31 and in `manifest-yaml-edges`.
5. **`manifest-yaml-edges` covers content and story files** too, and `ShippedPluginsTest` reads every `.yaml` file
   under `plugins/` and `tests/fixtures` (93) through `YamlDocument.of`.
6. **A folder is of a content kind by its name as written**: `Cards/` is an unknown content folder
   (`a folder is of a content kind only by its name as written`).
7. `architecture.md` 4.1 shows `SystemFiles` built.
8. `Content.Refused` cannot be empty and keeps a copy of its issues (`ContentTest`).
9. The test of a manifest that cannot be opened runs only where a file can be locked: POSIX permissions, and not as
   the superuser (a JUnit assumption, the module's tests being JVM tests).
10. **The depth check reads a document twice**: the events are parsed once to find how deep it nests and then again
    to compose it, so a 4 MB manifest takes twice as long (3.1 s to 6.2 s). Not cheap to undo: the library composes
    only from text it parses itself. Recorded; the largest shipped file, the SRD's monsters, is about 1 MB.

Mutation (`slice25fix/muts.json`, `muts.out`, in `slice25fix/mutclone`): **12 mutants, 12 killed** after one more
row. The limit at 9,999 and 10,001, and `>=`, die by the alias test; a root read as written, roots made distinct, a
kind folder that need only exist, every boolean true, the content refused for nothing and not copied, folders
matched ignoring case: each dies. A boolean read only as written in small letters lived while the test's capital
case was `FALSE`; `True` is a row now, and it dies.

adapters/content-yaml 81 tests (was 70).

## 33. Slice 26a in detail

`adapters/content-yaml`, package `yaml.adventure`: an adventure plugin's story files (`adventure`, `scenes`, `npcs`,
`factions`, `secrets`, `encounters`, `variants`, `beats`) read into the story's parts as the old engine's schemas read
them, the rule system's own parts read through a seam of its own, `StoryFiles`, and the adventure put together by the
story's `Adventure.of`; every issue of the adventure told in the old engine's words, file and order, among the issues of
its plugin's content; and what the adventure names of the run's content handed to `Library.of`. The slice is split
(14.3): 26b, `ContentSource`, the selection's and the scan's issues and one table per adventure, is to come.

Oracles, in `/private/tmp/claude-501/s/881077021664/scratchpad/slice26/`, each run with Node 26 over the old engine's
source: `harness.ts` writes real folders in a temporary directory and runs `scanPlugins` and `loadRun`
(`engine/run/loader.ts`) through `createNodeStorage` with the d6 fixture system, whose check schema, encounter parse
and every lookup of a story effect or predicate by name are wrapped to log each call; it prints every issue after the
selected plugins' scan issues (checked to be first and exactly the scan's), each call, and a loaded adventure whole.
`oracle-shapes.ts`, `oracle-items.ts`, `oracle-party.ts`, `oracle-findings.ts`, `oracle-plugin.ts`,
`oracle-past-in-choice.ts` (outputs `*.out`) are the cases the tests write, file for file; `oracle-conditions.ts`
evaluates each condition read with `evaluateCondition` (`engine/story/runtime.ts`) in three places a story can stand;
`oracle-opening.ts` rolls the haunted house's variant as the old engine's start of a run does and draws a party with
`rollCompanions`; `oracle-attitudes.ts` reads the attitudes a story starts with (`initialStory`); `oracle-played.ts`
runs the director, an encounter's ends and a clock's thresholds with `runStoryFrame`; `oracle-long-outcome.ts` gives
the system an outcome named as a stand-in would be; `oracle-house.ts` plays the shipped haunted house's beat and clock;
`oracle-covers.ts` reads what only a screen shows of the shipped adventures; `oracle-shipped.ts` loads the d6 packs' two adventures where they are; `oracle-dnd-scenes.ts`
counts the shipped adventures' scenes; `probe*.ts` are the first looks at zod's unions and lengths. `cmp.py` checks
each test file's expected messages against an oracle output, and `kt.py` prints an oracle case as Kotlin.

### What was built

```kotlin
// yaml.adventure (common)
interface StoryFiles<out E : SystemEffect, out P : SystemPredicate, out C : Check, out N : Encounter> {
    fun effect(name: String, args: Yaml): Decoded<E>?      // null: the system has no effect of that name
    fun predicate(name: String, args: Yaml): Decoded<P>?
    fun check(check: Yaml): Decoded<C>
    fun encounter(encounter: Yaml.Mapping): Decoded<N>      // the item without onVictory, onDefeat, onFlee
}
internal enum class StoryFile(val word: String) { Adventure, Scenes, Npcs, Factions, Secrets, Encounters, Variants, Beats }
internal fun readAdventure(documents: Map<StoryFile, Yaml?>, files: Set<String>, system: SystemDefinition,
                           story: StoryFiles<E, P, C, N>): StoryRead<E, P, C, N>
internal sealed interface StoryRead<E, P, C, N> { val references: List<ContentId>
    Built(adventure), Refused(findings, references)
    sealed interface Finding { file: StoryFile; message }    // Malformed(file, flaw), NotAList, NoScenes,
        // VariantTooHeavy, BeatsTooHeavy, AboveMax, MissingArt, ChoiceTwice, BlankResult, NoSuchEffect,
        // NoSuchPredicate, PartRefused(file, name, flaw), CheckRefused(scene, flaw), Story(finding)
}
internal Got, Read, Fields, Reads<T>            // the old schemas' way of reading a value, its words and order
internal EffectDraft, ConditionDraft, ChoiceDraft, SceneDraft, FactionDraft, VariantDraft, BeatDraft,
         EncounterDraft, Info, Cast, StoryDrafts // what the files say, the system's parts unread
internal Assembly, ScenePart, ChoicePart, Unchecked

// yaml.plugin, changed
sealed interface Decoded<out T> { Read(value), Refused(flaws) }   // was SystemFiles.Decoded<T : ContentEntry>: Entry(entry)
Problem.stops; Problem.Missing, NotRecord, NotWhole, AboveWhole, BelowWhole, TooSmall, NotPositive, TooBig, Blank,
    TooShort, TooFew, NotSlug, ChoicePlace, OutsideAssets, DotSegments, NeedsBound, FewerCompanions, NotOneOf(options)
    (was NotDistribution), NoSuchKind(kinds), InvalidInput, InvalidKey
internal fun Yaml.mapping(), sequence(), text(), number(), trueOrFalse()   // were private to ManifestReader

// yaml.content, changed
fun readContent(storage, catalog, selected, files: SystemFiles<T>, story: StoryFiles<E, P, C, N>): Content<T, E, P, C, N>
Content.Read(library, adventures: Map<PluginId, Adventure<E, P, C, N>>)
Told.UnknownFile, Told.InStory(finding)

// story.adventure, changed
AdventureResult.Refused(findings, references)
```

**How a story file is read** (`Read`, `Fields`, `Got`): as zod reads it. A value is read to what it says or to its
flaws, each a `Flaw` at its place; a `Problem` `stops` when the value is no value of the kind asked for at all (a
wrong shape, a number not whole, a value not one of a list, a missing key, an unknown kind, a union that fails), and
otherwise breaks a rule about such values (too small, too long, a pattern, a rule about the whole map, keys it may not
have). A map's keys are read in the schema's order, then the keys it may not have as one flaw, then a rule about the
whole map, only when nothing in it stopped (a clock's or an attitude's bounds, a party's companions). A length is
asked of whatever has one: text where a list should be is told its length too, and a list where text should be its
count (zod's length checks run on any value with a `length`). A union (a condition: one thing, `all`, `any`; a
choice: direct or a check) reads every way; the one way that does not stop gives its flaws at their places, and
otherwise the value is told only "Invalid input"; a discriminated union (an effect, a condition's one thing) reads
its `kind` first, "Invalid discriminator value…" at `kind` for one it does not know. What is read is a draft: the
story's own parts built (a `StoryEffect<Nothing>`, a `Condition.Leaf<Nothing>`, an `Npc`, a `Secret`, a `Party`), the
system's held unread (an effect's or predicate's name and args, a check). An item that does not read whole is left
out. Each list file: absent, empty, `~` or unreadable is no items; anything else not a list is "must be a list".
Order of what reading finds: `adventure.yaml`, "file is required" when there is no `scenes.yaml` (an unreadable one,
or a symlink leading nowhere, counts as there), then `scenes`, `npcs`, `factions`, `secrets`, `variants` (then each
variant too heavy), `beats` (then the beats too heavy), `encounters`: each item's story keys first, and only when
they read whole the rest handed to `StoryFiles.encounter`, its flaws at the item's place.

**How it is put together** (`Assembly`): the system is asked for each of its parts once, in the order the old
engine checks them: the clocks' thresholds, the variants, the ends of encounters, the beats, then scene by scene
(texts' conditions, then choice by choice: its condition, its check, its results). Then `Adventure.of`. What is
written but cannot be built as written stands in for itself so everything else is still checked, as the old engine
checks it: a system's effect it does not know or refuses is a goto, and a predicate, a check, a second choice id of a
scene, or a picture the plugin does not hold, a visit, of a scene named longer than any text of the story files,
which no adventure can name. The story finds that scene unknown exactly where the refusal belongs (a check's after
its choice's condition and before its outcomes, a second id before its choice's condition, a missing picture before
its scene's texts), and the refusal is told there in its place, its flaws prefixed as the old engine prefixes them
(`d6:gainLuck.amount: …`, `start.check.risk: …`). A blank result name stands in as a name no outcome of the system
has, told in the words written. A threshold above its clock's max is told after what happens away from the scenes
and before what NPCs know; the clock stands in with a max as high as its thresholds. Without a readable
`adventure.yaml` the story has no start, so its unknown start, its unreachable scenes and its want of an ending are
not told, it counts no resources, and the party is the game's own. A check the system refuses stands in as
`Unchecked`, so the adventure is put together at `Adventure<E, P, Check, N>` for its findings, and at
`Adventure<E, P, C, N>` only when every check read.

**Where its issues go** (`readContent`): a plugin's files are read in the order the scan lists them; a file of its
own folder that is YAML and not its manifest is, in an adventure, a story file read there (its "cannot read" told
there), and otherwise "unknown file"; the adventure is put together once its plugin's files are read, its issues told
after the plugin's own, its declaring findings among them; what each adventure plugin of the run names, a required
adventure first, goes to `Library.of` as `named` under its plugin, so a reference it may not name is told with no
file after every entry's. A refused adventure's names are checked too.

### Architecture changes

New package `yaml.adventure` in `adapters/content-yaml`, reading `yaml.plugin`, the story's `story.adventure`,
`story.finding`, `story.party` and `story.scene`, and the kernel's `kernel.check`, `kernel.content`,
`kernel.encounter`, `kernel.plugin` and `kernel.system`; `yaml.content` now reads `yaml.adventure` and
`story.adventure`. The module's `api` gains `domain/story`: `Content.Read` holds adventures. Generated: the module edge
to `domain/story`, `yaml.adventure`'s box, its edges and class page, the index's row, the baseline's lines, and the
pages of `yaml.plugin` (`Decoded`, `Problem`), `yaml.content` (`Content`, `Told`) and `story.adventure`
(`AdventureResult.Refused.references`). `ArchitectureSettings.kt` is unchanged. In `architecture.md`: sections 1 and
2's rows, section 3's module box (and its edge to `domain/story`, its test edge to `testing/system-d6`, the count of
solid arrows), its row, 3.6's paragraph and import table with `yaml.adventure`, the planned table (26b's package), 4's
adapter box, the new `StoryFiles` box and edges, the rows of `ContentSource`, `SystemFiles` and `StoryFiles`, 4.1's row,
6's planned list, 7.1's row. `kotlin/CLAUDE.md`'s layout names `yaml.adventure`.

### Where the plan and the old engine disagreed or the plan was open, and what was decided

1. **The slice is split** (14.3): 26a reads everything a chosen run's plugins give; 26b chooses the run and tells a
   refused choice. Everything that could be built and tested without `ContentSource` is in 26a.
2. **The system's adventure parts are a seam of their own, `StoryFiles`**, beside `SystemFiles`, where the plan has
   `SystemFiles` gain four members. A system's content decoder and its adventure decoder have different readers
   (`readContent`'s content walk and the adventure assembly) and different type parameters; one interface in five
   types would make every test's content decoder implement adventure parts it is never asked for. A system's file
   adapter implements both (`D6Files`, 27; D&D's, D29), so 14.1's "one typed seam in each file adapter, implemented
   once per system" holds per class, and the composition root hands the same object for both.
3. **`effect` and `predicate` give null for a name the system does not have**, so the adapter tells "system … has no
   story effect" in the old words; the other two always read.
4. **`Decoded` is top-level, in `yaml.plugin`**, with `Read(value)`: a system decodes its entries and its adventure
   parts with it, and `yaml.adventure` cannot read `yaml.content`, which reads it.
5. **`readContent` reads the adventures** (the plan has `open` build the adventure): the old engine reads a story
   file among its plugin's content files and tells its issues there, and an adventure's names go into the same
   `Library.of`, so they are one walk. `open` (26b) takes the requested adventure from `Content.Read.adventures`.
6. **A refused adventure still names its content** (21's row): kept, as the old engine does.
   `AdventureResult.Refused` gains `references`, computed by `Adventure.references` over the same parts, so the order
   lives in one place (a one-line story change and a story test).
7. **"missing asset" is reported** (it was Later, with `AssetPath`): the adapter reads `art` against the old schema
   and holds the plugin's files, so the old check costs one stand-in; without it an adventure the old engine refuses
   would load.
11. **What only a screen shows was kept, on the adapter's side** (asked for by the UI plan; undone in the validator
    round below, for want of a reader in main code, rule 5, so only the picture is kept, which the missing asset's
    check reads): the adventure's `title` and
    `blurb` in `Info`, and each scene's `title`, `art` and `ambience` (`Ambience`, a closed set) in `SceneDraft`,
    each as written. No domain member gains them, and nothing of 26 reads them past the drafts: `ShippedStoriesTest`
    pins them (the shipped D&D adventures' titles, blurbs, scene titles and pictures, and a scene's sound). The UI
    slice U1 carries them out to `ListAdventures`' title cards; how (a cover beside `StoryRead`'s adventure, or a
    reading of `adventure.yaml` alone, which a list of adventures needs before any run is chosen) is U1's to decide.
    (U1 built it, section 43: `adventure.yaml` read alone, laxly, as the old menu read it, with levels; scene titles,
    pictures and sounds wait for the game screen, U2, and sound, U5.)
    Levels, a scene's `rest`, a faction's name and goal, a clock's label, an NPC's name, pronouns and motive, and a
    secret's truth and words to hide are still checked and not kept.
8. **Nothing a constructor refuses throws**: the story's parts are built from values the old schema has read, and
   what the old engine checks later (a second choice id, a threshold above its max, a blank result name, the
   system's parts) stands in for itself. The two the old schema allows that a constructor refuses are recorded
   differences: a label of spaces only, and a whole number past `Int`.
9. **A union's "a whole reading wins" is not written**: in the old schemas' unions a reading that is whole is always
   the only one that does not stop, since each way asks for keys the others refuse (the mutation pass found it
   equivalent).
10. **Variant and beat weights past `Int`** are refused by the adapter, as findings of reading the file (14.4); the
    story could hold the rule, but its only author of weights is this reader.

### Deliberate differences from the old engine

- **A whole number past `Int`** (-2147483648 to 2147483647) is refused, "Too big: expected int to be <=2147483647"
  ("Too small: … >=-2147483648"), at its place, as a rule broken, not as a wrong value; the old engine takes any whole
  number up to 9007199254740991 and tells one past that its own bound (`NumbersTest`). Registered:
  `story-number-bounds` (`notWithShippedContent`).
- **A choice whose label is only spaces** is refused, "must not be blank" (`DifferencesTest`); registered since slice
  7b as `blank-choice-label`.
- **Variant options, or beats, that weigh more than 2147483647 in all** are refused (`DifferencesTest`); registered
  as `variant-weight-overflow`.
- **Result names, encounters' ends and undeclared results are in the order written** (slices 6 and 21): the old
  engine lists names that read as numbers first.
- **The words after "cannot read: "** are the YAML library's or Java's, as in slices 24 and 25.
- **An encounter listed twice** has each listing's ends read and the system asked of each (validator round, below);
  the old engine keeps only the last listing's ends and never asks of the first's.
- **What the test system's decoders do not read**: `D6Story` and `D6Entries` are the tests' d6, not d6's own
  (27); where they read less than d6's schemas (an entry's name and menace), no test depends on it.

### Rule 5: readers

| Member | Reader in main code | Behaviour test |
|---|---|---|
| `StoryFiles`, its four members | `Assembly`, `StoryDrafts` | `SystemPartsTest`, `StoryItemsTest` (encounters), `ShippedAdventuresTest` |
| `Decoded` | `readContent`, `Assembly`, `EncounterDraft` | every content and adventure test; `DecodedTest` |
| `Problem.stops` | `Read.either`, `Fields.done` | `SceneShapesTest`, `EffectAndConditionShapesTest`, `AdventureInfoTest` |
| each new `Problem` | the story readers | the shape tests, by message |
| `readContent`'s `story`, `Content.Read.adventures` | none before 26b (`open`) | `ShippedAdventuresTest`, `ConditionsTest`, `OpeningTest` |
| `AdventureResult.Refused.references` | `Assembly` | `AdventureContentTest` (story), `AdventurePluginTest` |
| `Told.UnknownFile`, `Told.InStory` | `readContent` | `AdventurePluginTest`, every adventure test |

### Tests

Kernel 217, story 202 (was 201), run 243, application 111, adapters/content-yaml 137 (81 after slice 25's validator
round), d6 21, tools/architecture 29.

| File | Tests |
|---|---|
| `SceneShapesTest` | every flaw of a scene, its art and its keys; a picture looked for among the plugin's files; each way a choice is read or refused (16 choices) |
| `EffectAndConditionShapesTest` | every flaw of an effect where nothing else is read in its place (14); each way a condition is read or refused (13) |
| `AdventureInfoTest` | every flaw of `adventure.yaml` in key order; a party's rule only when its size and companions are what it asks for (10 rows); a file that is no map or not there |
| `StoryItemsTest` | every flaw of an NPC, a faction and its clocks, a secret (lengths of whatever has one), a variant and a beat, an encounter (and the system asked only of encounters whose ends read whole) |
| `StoryFilesTest` | a story file that is not a list; one with nothing in it; "file is required" only without `scenes.yaml` |
| `NumbersTest` | numbers not whole or not finite; past `Int` (difference); past `Int` inside a choice, at its place |
| `StoryFindingsTest` | every story finding in its file and order; a threshold above its max, after what happens away from the scenes and alone; a second choice id; blank result names; no start |
| `SystemPartsTest` | what the system refuses told where the story finds it; asked once each in the old order, an encounter handed all but the story's keys; not asked of a part that does not read; a stand-in never a name the adventure writes, keys included; a blank result never stands in as one of the system's outcomes |
| `AdventurePluginTest` | own-folder files where listed among content; a story file in a rules plugin; declaring findings before the adventure and its names after; a refused adventure's names; a required adventure first and held to its own requirements |
| `ConditionsTest` | each condition open where what it asks holds, in three places (13 conditions) |
| `OpeningTest` | the haunted house's variant by its weights; a party of the size and companions written; an NPC's attitude, written or not |
| `PlayedPartsTest` | the director's pick of a beat by the weights written (a default 1); an encounter's three ends; a clock's thresholds |
| `ShippedAdventuresTest` | the d6 packs' two adventures: scenes, choices, branches, references, an NPC's attitude; the haunted house's beat (fired when the dread has risen and the player has luck) and clock (sealing the doors at 3) |
| `ShippedStoriesTest` | the shipped D&D adventures' story files read whole; each scene's picture read as written (validator round: the title, blurb and sound rows went with what they pinned) |
| `DifferencesTest` | a blank label; variant and beat weights past `Int` |
| `GotTest`, `StoryReadTest` | a flawed value and a refused adventure cannot be made of nothing, and keep copies |

Every expected issue, order, call and value is the oracle's, but for the recorded differences, which are the
decision. Test files are under 290 lines.

### Mutation pass

One mutant at a time in a copy of `kotlin/` (with `plugins/` and `tests/fixtures` beside it) under the scratchpad
(`slice26/mutclone`), never in the worktree, `nice -n 15 gtimeout 10m` each, `:adapters:content-yaml:jvmTest` (the
story's one, `:reroll-domain:story:jvmTest`). Runner `mut.py` (slice 24's), list `gen-muts.py` (`muts26.json`); verdicts with
the killing tests in `muts26-run1.out` (177 mutants), `muts26b.out` (41: every one that lived or did not compile in the
first run, run again after the tests it called for, and the four whose lines changed since), `muts26c.out` (9: two
that lived the second time, five more for files not yet mutated, two equivalents confirmed) and `muts26d.out` (5: what
is kept for the screen dropped, blank, or another sound).

**187 mutants, 173 killed, 3 do not compile, 11 lived: 3 led to code being removed, 8 are equivalent.**

- `Read`, 27: a length never asked, of a list where text is or text where a list is, units counted for letters; a
  blank label allowed, an empty one called blank; a list's items reversed or placed from 1, its count told first or
  never; not whole never, the bounds of `Int` and each least, most and above-0 off by one; NaN read as a number;
  every boolean true; a missing value told as no input; any word, any record key; a record's words; the kind's flaw
  at the map, its key unknown; a union taking the first that does not stop, or ignoring whether it stops.
- `Fields`, 5; `Got`, 4; `Problem`, 24 (each `stops` flipped, and six words); the drafts, 34 (each default and least,
  each key unread or optional, a union's third way dropped, `any` read as `all`, bounds swapped, the encounter's
  story keys handed on, its ends swapped, its flaws not placed, the system asked despite them); `StoryDrafts`, 9;
  `Assembly`, 31; `StoryRead`, 15; `ContentReading`, 11; `Content`, `Told`, `Yaml`, `ManifestReader`, `StoryFile`, 9;
  the story's `Adventure.of` handing a refused adventure no references, 1.
- Lived at first and killed by a test added for it: a boolean always true, the director's default weight, an
  encounter's ends swapped or its flight dropped, an NPC's default attitude, a party built with its size alone, a
  visit asked twice by default, the bounds swapped, `any` read as `all`, a condition's flag down by default (by
  `ConditionsTest`, `PlayedPartsTest`, `OpeningTest`); a whole number past `Int` that stops (a choice holding one);
  the rule of a party run whatever else is wrong (size 8.5); unknown keys sorted (`y`, `b`); a picture's path told by
  `startsWith` (`assets/`, `assets/a:b`), only `..` refused (`assets/./x`), a text variant's empty text; a picture
  never found (`a scenes picture is looked for among its plugins files`); the stand-in's name not longer than every
  key, or one letter long (`what stands in for a refusal is never a name the adventure writes`); a stand-in name that
  may be an outcome of the system (`a blank result never stands in as one of the systems outcomes`, a system whose
  outcome is named so); the ids taken twice or the ends of encounters not counted among what happens away from the
  scenes, a predicate's second flaw dropped, the stand-ins around a condition in the wrong order (the cases
  `above-max`, `system-parts` and `choice-ids` grown by a duplicate NPC, an encounter's flight, a predicate with two
  flaws, a second `roll` and `go` with `all` and `any` conditions).
- **Removed for living**: a union's "a reading that is whole wins" (decision 9); the filter of the plugin's files to
  `assets/` (a picture's path is inside `assets/` or the scene is not read, so the filter changed nothing; the plugin's
  files are handed whole); and `asm-twice-every`, a rewrite of the second-id check that is the same logic.
- **Do not compile**: `args` and a check's `check` read as optional (the types keep them required), and a mutant of
  mine that left a variable undeclared.
- **Equivalent**:
  - `stops` flipped for `NotOneOf`, `NotPositive`, `NotContentId` and `OutsideAssets`: none of these can be found
    inside a union of the story's schemas (an ambience, a weight, an NPC's stats, a picture are read outside every
    union), and a system's own flaws are read after the unions are settled. `Problem.stops` is public and its values
    are zod's, so a system's decoder may come to rely on them.
  - "file is required" told after the scenes' items: with no `scenes.yaml` there are none.
  - The start that stands in for a missing `adventure.yaml` registered as a stand-in: what is found of the start is
    not told without that file.
  - `Content.Read.adventures` not copied: its one maker never changes the map it hands over.
  - `Yaml.number()` reading text as a number: every reader asks the shape first, and a whole number's rule runs only
    for a number.

Not mutated: `StoryFiles` (an interface), `Unchecked` and `ChoicePart` (plain holders, read by `ScenePart`; a
refused check is `SystemPartsTest`'s), `Cast`'s and the drafts' plain constructors, beyond the defaults and readers
above.

### Owed to later slices

| Slice | What |
|---|---|
| 26b (built, 35) | `ContentSource`: `adventures()` (`Catalog.adventures`), `open(adventure)`: scan, select, `readContent`, the requested adventure's `Game`, a table per adventure; each `Selection.Finding` rendered and the scan's issues where the old engine puts them (in place of "missing plugin", repeated per visit; after the load order's findings, before the SDK's); `InstalledTwice` with the first copy's folder, not doubled; a root outside the storage, an absolute one too; `Seed.parse` is not read in 26 (no seed is read as text there). From the validator round: a run whose plugins the scan found something wrong with is refused, as the old engine refuses it, though `readContent` reads it (a story file that is a symlink leading nowhere is no file there). |
| 27 (built, 36) | `D6Files` implements `SystemFiles` and `StoryFiles` for d6, and makes `UnknownKeys` public; `D6Story` and `D6Entries` in the tests give way to it. A decoder never throws: what d6's old schema takes and a d6 class refuses (an encounter's `id: ''`, which `Encounter.Id` refuses) is a flaw it returns, as the tests' `D6Story` does (`Problem.Blank`), or a recorded difference. |
| U1 (UI plan, built, 43) | Keeps what only a screen shows, with its reader: the adventure's title, blurb and levels, read for `ListAdventures`' cards, sorted by title, from `adventure.yaml` alone as the old menu read it, with each adventure's cover from the art index. Each scene's title, sound and picture move to the game screen (U2) and sound (U5), their readers. |
| Later | World kinds. |

### For the D&D track, when it merges this

- **D29 implements `StoryFiles<DndEffect, DndPredicate, DndCheck, DndEncounter>`** beside `SystemFiles<DndEntry>`, one
  class for both:
  - `effect(name, args)` and `predicate(name, args)` give null for a name D&D has none of; otherwise
    `Decoded.Read` or `Decoded.Refused(flaws)`, each flaw at its place inside `args` (`amount`; "" for the whole), as
    zod's issues of the effect's or predicate's schema; the adapter prefixes the name. `args` is whatever is written,
    `Yaml.Nothing` for `~`; a missing `args` never reaches the seam.
  - `check(check)` reads a check choice's `check` as D&D's check schema; the adapter prefixes `<scene>.check`.
  - `encounter(encounter)` is handed the item as a map without `onVictory`, `onDefeat` and `onFlee`, and only when
    those read whole; its flaws are at their places in the item; its `references` are what the run's library checks.
  - Each is asked once per part, only of parts the story reads whole, in the order the story is checked.
  - The effect's `references` are checked against what the adventure's plugin may name; the effect class compares by
    value (21).
  - A decoder never throws: a value D&D's old schema takes that a D&D class refuses (a blank id, a rule of a
    constructor) is a flaw it returns, or a difference the D&D plan records.
  - `Yaml.Mapping` and `Yaml.Sequence` keep internal constructors, so the decoder's tests read real files.
- The adapter now has zod's words for a number out of range (`TooSmall`, `TooBig`, `NotPositive`), not whole
  (`NotWhole`), past `Int` (`AboveWhole`, `BelowWhole`), a value not one of a list (`NotOneOf`), text too short
  (`TooShort`), a list too short (`TooFew`) and a slug; `UnknownKeys` stays internal until 27 makes it public.

### Slice 26a, validator round

The validator (`/private/tmp/claude-501/s/881077021664/scratchpad/validator26/`: `oracle.ts` over `cases.ts`,
`oracle.out`, `ValidatorProbeTest.kt`, `muts.py`, `muts.out1`, `roots.ts`) matched the old engine on 468 issues and 129
calls of the system and found what follows. Fixed after the restructure (section 34), each with a test whose expected
values are the old engine's (`slice26b/round/oracle-round.ts`, `oracle-conditions.ts`, `oracle-two-outcomes.ts`, each
with its `.out`):

1. **An empty name in a map of names lost its place**: `resources: { "": 2 }` was told at `resources`, and a flaw under
   a check's result named `""` at `results.0.scene`. A record's name is now placed after a dot whatever it is
   (`resources.: Invalid key in record`, `0.choices.0.results..0.scene: …`), as the old engine places it; other places
   still leave out an empty part. `SceneShapesTest.an empty name in a map of names keeps its place in what is told`.
2. **What only a screen shows is no longer kept** (rule 5, reversing decision 11): `Info.title`, `Info.blurb`,
   `SceneDraft.title` and `SceneDraft.ambience` had no reader in main code. Each is still read and checked as the old
   schema reads it; `Ambience` stays, read for its words. Keeping them is U1's, with the reader (14.4).
   `ShippedStoriesTest` keeps its first test and pins each scene's picture, which the missing asset's check reads.
3. **Six gaps, each a mutant that lived**:
   - an effect or predicate named `""` is one the system does not have, `system d6 has no story effect ""` (a name read
     as text of one letter or more lived): `SystemPartsTest.a part of the system named with nothing is one it does not
     have`;
   - `~` under a key that may be left out is told its shape (`0.textVariants: … received null`, and `choices`, `rest`,
     `title`, `art`), not read as left out: `SceneShapesTest.a key that may be left out is not left out by writing
     nothing under it`;
   - a picture's path with a backslash (`assets/a\b`) is outside `assets/`: a row of `SceneShapesTest`'s first test;
   - a condition with a least and a most is open only between them: `ConditionsTest` gains a fourth place, above both
     bounds (a clock at 3, an attitude at 1), where the old engine closes them and `AtLeast` would open them;
   - beats whose weights come round past the largest `Int` to a positive sum (three of 2000000000) are refused:
     `DifferencesTest`'s beats test gains them (a recorded difference; the old engine takes them);
   - a blank result's stand-in passes over every name of the system's outcomes, not only the first:
     `SystemPartsTest.a blank result never stands in as one of the systems outcomes` gives the system the first two
     names a stand-in would take.
4. `architecture.md`'s container view said adventures as YAML were planned.
5. **The odd roots' record** (section 32, validator round, point 1, and `odd-plugin-roots`): under `y/` the old engine
   tells `missing plugin.yaml` under the plugin `""` at `y//rules//plugin.yaml`, not a stray file (`roots.ts`).
6. **An encounter listed twice**, recorded below as a difference.
7. **Owed**, in 14.4 and the table above: to 26b, a run whose plugins the scan found something wrong with is refused
   (`readContent` reads one: a story file that is a symlink leading nowhere), and an absolute root is refused; to 27,
   `UnknownKeys`' public constructor, and `D6Files` refusing a blank encounter id with a flaw, since `Encounter.Id`
   refuses it where the old d6 schema takes it.

Deliberate difference added: **an encounter listed twice** has the ends of each listing read here, the system asked
of each listing's effects and each refusal told; the old engine keeps the last listing's ends alone (its ends are a
map by id), so it never asks the system of the first listing's and tells nothing of them. The story's findings of a
part listed twice are slice 4's (each listing checked); what differs is the system's calls and the refusals of the
first listing's ends.

Mutants (`slice26b/round-muts.json`, `round-muts.out`, one at a time in `slice26b/mutclone`, `nice -n 15 gtimeout
10m`, `:reroll-adapters:output:content-yaml:jvmTest`): **7, all killed**: the record's place through `placeOf` (by the empty
name test), an effect's name of one letter or more (the nameless parts), `~` under a defaulted key read as left out
(nothing written), the backslash allowed (the scene shapes), `Between` read as `AtLeast` (the conditions), the beats'
weights summed as an `Int` and checked below 0 (the beats test), and the stand-in's `while` as an `if` (the stand-in
outcomes).

adapters/output/content-yaml 139 tests (was 137: three added, one removed).

## 34. Restructure by role

A move and a split after slice 26a (`3626111`), with no behaviour change, at the owner's word that the application's
ports did not say which were input and which output. `rename-map.md`, "Restructure by role", lists every old name and
path with its new one.

### What moved

- `application` splits by role, then by subdomain. `port.input` (`content`, `play`, `save`) is what a driver may call:
  one interface per use case, keeping its name (`StartRun`), with its input and result types. `port.output` is what the
  application needs from outside: `ContentSource`, `Opened`, `SeedSource`, `SaveStore`, `SaveFormat`. `usecase` holds
  each use case's implementation, named for its interface with `Service` after it (`StartRunService`; the two that
  hold nothing, `AnswerDecisionService` and `ReplayRunService`, are objects), and `BoundTable` and `BoundSession`.
- `Table`, `Loaded` and `SavedText` stay with `Session` in `port.input.play`. A driver holds a `Table` once an
  adventure is open, and `port.output` names it (`Opened.Ready`) and `SavedText` (`SaveStore`, `SaveFormat`). With
  `SavedText` in `port.output`, as first proposed, `port.input.play` (`Session.saved`, `Table.load`) and `port.output`
  would read each other. As built, `port.output` reads `port.input`, never the other way, and the package graph has no
  cycle (`./gradlew check`). A driven adapter that hands on a `Table`, whose one implementation, `BoundTable`, is
  `usecase`'s, is handed a function that makes it: decided in 26b (section 35).
- `adapters/content-yaml` is `adapters/output/content-yaml` (`:adapters:output:content-yaml`); its packages are
  unchanged. Driving adapters (the headless runner, the bot, the black-box runner, the Compose UI) will go under
  `adapters/input/`; no empty module was made for them. No folder or package is named `in` or `out`: `in` is a Kotlin
  keyword.
- `testing/system-d6` is `fixtures/system-d6` (`:fixtures:system-d6`), package `fixtures.d6`: `fixtures/` holds the
  rule systems only tests use, which never ship.
- `testing/blackbox` stays. It is recorded data, not a module or a fixture rule system; the old game's recorder
  (`app/cli/record-blackbox.ts`) writes there by default, and `blackbox.md` already plans the test packs under
  `kotlin/testing/` (open question 4). Moving it would change the recorder, `npm run blackbox:check` and the docs for
  no gain.
- Rule 5: each use-case interface is read in main code by its implementation. The tests run against the
  implementations.
- `ci.yml` runs `./gradlew check` in `kotlin/` and names no module, so it is unchanged.

### Proof

- Tests, before (`3626111`) and after, from the JUnit results of `./gradlew check --rerun-tasks`, listed by module,
  target, class and name: the same 960 lines (kernel 217, story 202, run 243, application 111, content-yaml 137,
  system-d6 21, tools/architecture 29). No stale result was counted: every result file names a class with a source.
- Each of the 148 test files that moved or changed differs from its old self only in its package line, its imports
  and the use cases it builds (`StartRun(…)` is now `StartRunService(…)`), checked by comparing the files with those
  lines taken out and the six `Service` names mapped back.
- `git diff -M` shows every moved file as a rename, except where a use case's class became an interface and a
  `…Service`: git pairs the old file with whichever of the two holds more of it, or, for the shortest, with neither.

### Mutation pass

Sixteen mutants killed before the move (slices 22, 23 and 25), planted again one at a time in the moved code, each
run against its module's tests: all sixteen killed. In `usecase`: `ListAdventuresService` listing in reverse;
`StartRunService` taking the seed before opening and dropping the last issue; `AnswerDecisionService` answering
another option; `ReplayRunService` handing back the session unreplayed; `SaveRunService` saving under another
adventure; `LoadRunService` opening before reading and telling an unplayable adventure as no save; `BoundTable`
swapping the adventures a save of another names; `BoundSession` answering another decision. In
`adapters/output/content-yaml`: the items of a file read in reverse, the system asked twice for an item, the library's
findings told before the reading's, a plugin's own id that is not its own counted from the wrong read
(`ContentIssues`), the scan keeping the kind folder's path in place of the plugin's root (`PluginScan`), and the
words of two findings changed (`Told`, `Problem`). Two slice-25 mutants no longer apply, since slice 26a
changed the code they were written for, and were replaced by two others from the same list.

## 35. Slice 26b in detail

`adapters/output/content-yaml`, package `yaml.run`: choosing a run's plugins, what a refused choice tells, and the
application's `ContentSource`, implemented by `YamlContentSource`. With it the module depends on `application`, of
which it reads only the ports. The kernel's `Selection` names the plugins that load in a refused run too. Slice 26 is
done (26a, section 33).

Oracles, in `/private/tmp/claude-501/s/881077021664/scratchpad/slice26b/`, run with Node 26 over the old engine's
source: `oracle-open.ts` writes real folders in a temporary directory, the same layouts the Kotlin tests write, scans
their roots with `scanPlugins` and runs `loadRun` (`engine/run/loader.ts`) with the d6 fixture system through
`createNodeStorage`, then `createRunContext` (`engine/run/turn.ts`) for a run that loads, and prints each issue raw, in
`loadRun`'s order, or what loaded and where the adventure starts, or what was thrown; `cases-open.ts` holds the 23
cases (output `cases-open.out`): every kind of finding at once across two roots, so the catalog's order, the load
order and the order of names differ; a version, the SDK and the rule system refused around what the scan found; a ring;
several systems; an unknown system with a file the scan refuses; nothing installed; the plugin asked for unreadable,
and installed twice; a chosen run with what the scan found and what its content holds, and with what the scan found
alone; a refused choice with content the old engine reads all the same; a plugin that is no adventure; a clean run; a
required adventure; roots outside the storage, through `..`, from the top of the file system, and through a symlink;
the load order of a refused run, seen through the SDK every plugin refuses, with a plugin missing and a ring, and under
an unknown system; the adventures listed across two roots. `probe.ts` was the first look.

### What was built

```kotlin
// kernel.selection, changed
sealed interface Selection {
    val order: List<PluginManifest>        // the plugins that load, in order: a refused run's too (was Selected's alone)
    class Selected internal constructor(override val order, val system) : Selection
    class Refused internal constructor(override val order, val findings) : Selection
}

// yaml.run (common)
internal fun Selection.Refused.issues(catalog: Catalog): List<Issue>     // the choice's findings and the scan's, in order
internal fun Catalog.issuesOf(plugins: List<PluginId>): List<Issue>      // the scan's, of the folders of those names

// yaml.run (JVM)
class YamlContentSource<T : ContentEntry, E : SystemEffect, P : SystemPredicate, C : Check, N : Encounter>(
    storage: Path, roots: List<String>, system: SystemDefinition, files: SystemFiles<T>, story: StoryFiles<E, P, C, N>,
    table: (PluginId, Adventure<E, P, C, N>) -> Table,
) : ContentSource

// yaml.plugin, changed
fun scanPlugins(storage, roots)             // refuses a root outside the storage: "path escapes storage root: <root>/rules"
```

- **`adventures()`** scans the roots and hands on `Catalog.adventures` (slice 24): each id once, whose first copy is in
  an `adventures/` folder, in the order the scan met them, as the old engine's list of adventures reads its catalog.
- **`open(adventure)`**: an adventure already set out is handed its table again, unread. Otherwise the roots are
  scanned, the run's plugins chosen with `Selection.of` for the one system, and:
  - a refused choice tells, in the old engine's words and order, what following the requirements met (`Missing`,
    `Cycle`, `RequirementNotMet`, each where it is met), then what the scan found wrong with the folders of the
    plugins that load, in the scan's order and by the folder's name, so a later copy of a plugin that loads
    (`duplicate plugin id, also at <the first copy's folder>`) or one that could not be read is told too, then what
    the SDK and the rule system refuse (`SdkNotMet`, `SeveralSystems`, `UnknownSystem`, `SystemNotMet`). A `Missing`
    plugin whose folder the scan found something wrong with is told by that, each time it is required. The
    selection's own `InstalledTwice` adds nothing: the scan's tells it, with the first copy's folder. Nothing is read
    further (a difference, below);
  - a chosen run's content is read (`readContent`, 25 and 26a). It is refused for what the scan found wrong with the
    folders of its plugins, then for what its content holds, as the old engine refuses it: a run whose content reads
    well is refused for the scan's alone (a story file that is a symlink leading nowhere);
  - a plugin asked for that is no adventure is refused, `Adventure "<id>" is not loaded`, under it, with no file;
  - otherwise the adventure and its id are handed to `table`, and the table it gives is the adventure's from then on.
- **The scan** refuses a root outside the storage (`../x`, `y/../../x`), or written from the top of the file system,
  before it scans anything: `IllegalArgumentException("path escapes storage root: <root as written>/rules")`, the old
  storage's words, which the old scan throws on listing the root's first kind folder. A root that leads out through a
  symlink is listed, and none of its manifests is read: `cannot read: path escapes storage root: <file>`, then the
  manifest's `Invalid input: expected object, received undefined`, so a plugin asked for there is told those.

### The table, decided

`Opened.Ready` takes a `Table`, whose one implementation, `BoundTable`, is `application.usecase`'s, and a driven
adapter reads the application's ports, never its use cases (rule 1; section 34). So the adapter never builds a
`BoundTable`: it is handed, by whoever wires it, a function from an adventure's id and its
`Adventure<E, P, C, N>` to a `Table`. The composition root (31) writes it where every class is known:
`{ id, adventure -> BoundTable(id, Game(D6System, adventure), JsonSaveFormat(D6Json)) }`. Why this shape:

- The adapter reads only `port.output` and `port.input.play` (`yaml.run`'s imports, section 3.6 of architecture.md),
  and holds no type parameter it does not read: the content entry and the adventure's four classes, which its seams
  already decode.
- No cast: the function is typed by the adventure the adapter reads, and the root's `Game(system, adventure)` binds
  the other four of the system's classes, which the adapter never sees.
- It is handed the adventure, not a `Game`: building a `Game` needs the `GameSystem`, which the adapter has no other
  use for, and `Game.adventure` is internal, so a fake in the tests could not see which adventure it was handed. The
  tests' `Tables` records each adventure handed and numbers the tables it lays.
- Not chosen: the port handing the pieces read to a use case that builds the table. `ContentSource` would then carry
  the system's types, which `Table` and the port exist to hide (14.1), or an untyped bundle a use case casts.
- Not handed: the selection and the library. Nothing reads them past the adapter (the library's reader is the system
  factory, S4, Later), so a parameter for them would have no reader (rule 5).

14.1, point 5, says it this way now.

### Where the plan and the old engine disagreed or the plan was open, and what was decided

1. **The binder takes the adventure** (above), where 14.1 had "a function from its `Game` to a `Table`".
2. **One rule system a source**: `YamlContentSource` takes one `SystemDefinition`, and its seams and its function are
   that system's. The shipped game has one (D&D; d6 is tests only), and the old `loadRun` takes every installed
   system. A source of several is a list of what each system's line wires, when a second ships (14.4).
3. **`Selection.order` is on both outcomes**: what the scan found wrong with the plugins that load is told in a refused
   run too, so whoever tells it needs to know which load; working that out again in the adapter would be the walk of
   requirements twice. A kernel change, with `SelectionRefusedOrderTest` from the oracle's order.
4. **A refused choice is not read further** (a difference): the library is put together only over a choice that
   holds, whatever refused it. With a plugin missing or in a ring there is no whole load order to read: what each
   plugin may name is reached through one where every requirement loads (`Library.of`, 13), and the old engine checks
   references against the catalog's requirements instead, which nothing here has. A refusal for the SDK, the rule
   system or a plugin installed twice does have a whole load order, and there the old engine's content issues would be
   the ones the author meets once the choice holds; they are not read here either, so one rule covers every refusal
   and nothing read is thrown away. The author sees them once the choice holds (validator round, below).
5. **One table an adventure, kept from the first open that sets it out** (sections 29 and 30 asked for one): sessions
   compare their table by identity, so a session that `LoadRun` gives equals one `StartRun` gave of the same run. A
   refusal is not kept: an adventure that does not open is read again the next time.
6. **`adventures()` scans every time it is asked**, as the old list of adventures does; only `open` keeps anything.
7. **A root outside the storage is the scan's to refuse**, by an exception, as the old storage throws: roots are
   wiring, not a player's input, so it is a fault of whoever wires the source, not an issue of an adventure.
8. **A plugin that is no adventure** is refused with the old words, as an `Issue` under the plugin with no file: the
   old engine throws them from `createRunContext`; `Opened.Refused` is how this port says an adventure cannot be
   played.
9. **The package is `yaml.run`**, a run's opening, above `yaml.plugin`, `yaml.content` and `yaml.adventure`, which it
   reads; none of them reads it.

### Deliberate differences from the old engine

- **A refused choice's plugins are not read** (decision 4): the old engine, when the run's one system is installed,
  reads their content and tells what it holds after the choice's issues (`refused-and-content`). Here only the choice's
  are told (`ChosenRunTest.a run whose plugins cannot be chosen is told only what is in the way of choosing them`). A
  run refused either way; only the issues differ. The old shell shows a refused load's issues to the player, so it is
  registered as `refused-choice-not-read` (`notWithShippedContent`; validator round, below).
- **An adventure is set out once** (decision 5): the old shell reads it again whenever its plugins' files change. Here
  edits made after it opened are not seen until the source is made again. Not registered: no recorded case edits files.
- **A root written from the top of the file system is refused** inside the storage too: the old storage takes one
  inside it and, cutting each path by the root's length, finds no plugin there. Registered in `odd-plugin-roots`.
- **A plugin that is no adventure** is refused, where the old engine throws (decision 8).

### Rule 5: readers

| Member | Reader in main code | Behaviour test |
|---|---|---|
| `Selection.order` (on `Refused`) | `Selection.Refused.issues` | `SelectionRefusedOrderTest`, `RefusedChoiceTest` |
| `YamlContentSource` and its six parameters | the composition root (31) | `RefusedChoiceTest`, `ChosenRunTest`, `OpenTablesTest` |
| `Selection.Refused.issues`, `Catalog.issuesOf` | `YamlContentSource.open` | `RefusedChoiceTest`, `ChosenRunTest` |
| the refusal of a root outside the storage | `scanPlugins` | `ScanRootsTest` |

### Tests

Kernel 219 (was 217), story 202, run 243, application 111, adapters/output/content-yaml 156 (139 after slice 26a's
validator round), d6 21, tools/architecture 29.

| File | Tests |
|---|---|
| `SelectionRefusedOrderTest` (kernel) | a refused run's plugins in their load order: a plugin missing, a ring and every plugin's SDK refused; and under a rule system that is not installed |
| `RefusedChoiceTest` | every kind of finding at once across two roots: a plugin that could not be read told each time it is required, a version, a missing plugin, the scan's findings of the plugins that load in the scan's order (a later copy, an unreadable copy, files that may not be there; another plugin's left out), then the SDK; a version, the scan, the SDK and the rule system in that order; a plugin installed twice told once; an adventure not installed or not readable; a ring, several systems and an unknown system, each in its words, the scan's before the system's |
| `ChosenRunTest` | the scan's findings before what the content holds; the scan's alone when the content reads; a plugin that is no adventure, and one with a file the scan refuses, told that alone; a refused choice not read further (difference) |
| `OpenTablesTest` | the adventure asked for handed, not one it requires; set out once however often opened; a table each; a refusal set out at no table and read again; the adventures listed; the d6 packs' two adventures open |
| `ScanRootsTest` (two added) | roots outside the storage refused (`..`, through `..`, from the top, from the top inside the storage); a root that leads out through a symlink holds no plugin that can be read |

Every expected issue, order and word is the oracle's, but for the recorded differences, which are the decision, and
the tables' identity, which is this design's. Test files are under 200 lines.

### Mutation pass

One mutant at a time in a copy of `kotlin/` (with `plugins/` and `tests/fixtures` beside it) under the scratchpad
(`slice26b/mutclone`), never in the worktree, `nice -n 15 gtimeout 10m` each, `:reroll-adapters:output:content-yaml:jvmTest`
(and `:reroll-domain:kernel:jvmTest` for the kernel's). Runner `mut.py` (slice 26a's, pointed at the new clone); lists
`muts26b.json`, `muts26b-2.json`, `muts26b-3.json`, verdicts with the killing tests in the `.out` beside each.

**47 mutants, all killed** (46 in the first run, of which 2 lived and 1 did not compile; then those 3, respelt where
needed, and 1 more, all killed).

- `Selection`, 3: a refused run's order empty where no system is found, reversed, by id.
- `ChoiceIssues`, 24: the scan's findings dropped, first, last, reversed, unfiltered, by name, by load order, short of
  the last; the SDK's among what following the requirements meets; a version and a missing plugin after the scan's;
  what following the requirements meets reversed, and the rest; a missing plugin never told by the scan's, told by
  the requirer's folder, told under itself; a ring's parts swapped; the words of a version, the SDK, several systems
  (and under the last), an unknown system and a system's version; a copy told by the selection too.
- `YamlContentSource`, 14: no table kept; the table kept under another id; every plugin listed as an adventure, the
  list reversed; the scan's findings of a chosen run dropped, only the asked-for plugin's, after the content's, the
  content's alone, ignored when the content reads, after the no-adventure refusal; the no-adventure words; the first
  adventure read handed, the first plugin's id handed; no system installed.
- `scanPlugins`, 6: the refusal dropped; a root from the top allowed; `..` allowed; the root not made normal; the
  message with the normal root, without the kind folder.
- **Lived at first and killed by a test added for it**: a refused run's order empty where no system is found (no
  test refused a run for its system with a file the scan refuses: the unknown system's row gains one, and the kernel
  `SelectionRefusedOrderTest` its second test, from `order-unknown-system`); what following the requirements meets
  reversed (the findings read the same both ways: the tale now needs the keep at ^2, so a version comes between).
- **Did not compile**: the SDK taken out of the `when` without being put in the other branch; respelt, killed.

Not mutated: `LaidTable`, `Tables` (test fakes), and `told`'s `Issue` with no file, which every row compares.

### Owed to later slices

| Slice | What |
|---|---|
| 27 (built, 36) | `D6Files` implements `SystemFiles` and `StoryFiles` for d6; a `YamlContentSource` over the d6 packs takes it for both seams. |
| 31 | Wires `YamlContentSource(storage, roots, D6System.definition, D6Files, D6Files) { id, adventure -> BoundTable(id, Game(D6System, adventure), JsonSaveFormat(D6Json)) }`, the roots as `tests/fixtures` (open question 4). |
| U1 (UI plan, built, 43) | The cards: an adventure's title, blurb, levels and cover, read with their reader, `ListAdventures` (section 33's validator round). |
| Later | A source of several rule systems; an author's edits picked up during play (the session layer). |

### For the D&D track, when it merges this

- `Selection.order` is on `Selection`, both outcomes; `Refused(order, findings)` is built by `Selection.of` alone.
- D29's file adapter, one class implementing `SystemFiles<DndEntry>` and `StoryFiles<DndEffect, DndPredicate,
  DndCheck, DndEncounter>`, is handed to a `YamlContentSource` with `DndSystem.definition`; its root line builds
  `BoundTable(id, Game(DndSystem, adventure), …)`.
- Nothing of the seam changed.

### Slice 26b, validator round

The validator (`/private/tmp/claude-501/s/881077021664/scratchpad/validator26b/`: `cases.ts`, `oracle.ts`, `oracle.out`,
`probe/`, `muts.py`, `survivors.out`) matched the old engine on 87 of 94 issues of its own cases (the rest recorded)
and reported FAIL for 8 mutants that lived and two forms of a root not recorded. Fixed after slice 27 (section 36), in
a commit of its own; every expected value is the validator's oracle's, from its cases, which the tests write again.

1. **A finding of the scan outside the run kept no test**: `ChosenRunTest` gains `what the scan found outside the
   plugins of a run does not keep it from opening` (folder metadata, a stray file; the validator's `ds-store`) and a
   plugin that is no adventure beside another holding a file that may not be there (`not-adventure`).
2. **A version found that is not the SDK's**: `RefusedChoiceTest.each version a run needs that is not installed is told
   with the version found` (`^1` against 2.5.0, `^2` against 1.0.0, `^0.2` against 0.3.0 and 0.2.9, `^1.2` against 1.1.0).
3. **A ring and several systems beside the scan's findings**: `RefusedSystemsTest`, a file of its own, one behaviour a
   test: a ring before what the scan found of a plugin in it, several systems after it (`cycle-and-scan`,
   `several-and-scan`), and the ring, several systems and an unknown system as they were.
4. **A plugin that is no adventure and requires one**: `ChosenRunTest.a plugin that is no adventure and requires one
   does not open as the one it requires` (`Adventure "needs" is not loaded`).
5. **A root given twice with a finding of a plugin of the run**: told in each copy
   (`RefusedChoiceTest.a root given twice tells what the scan found wrong with a plugin of the run in each copy`).
6. **A root whose name begins with dots** is a folder of the storage (`ScanRootsTest`).
7. **An adventure that does not say its title** is told so (`AdventureInfoTest`), though the title is not kept.
8. **The forms of a root**: the empty root is refused, `path escapes storage root: /rules`, as the old storage refuses
   it (it was scanned as the storage's own folders); a root that leads out of the storage and back in (`../<storage>/y`)
   is refused, since the check reads the path as written, where the old engine scans it: a difference, added to
   `odd-plugin-roots`. Every root is now checked before any is scanned, so `ScanRootsTest`'s name says what it pins:
   `a root outside the storage or empty is refused whatever roots come before it`.
9. **Decision 4's reason** said only a missing plugin or a ring; a refusal for the SDK or a copy installed twice has a
   whole load order. Corrected above, and registered, `refused-choice-not-read`.
10. **Rule 1 for adapters is enforced**: `tools/architecture`'s `PackageGraph` refuses a package of a module under
    `adapters/` that refers to `application.usecase`, naming each such edge, so `./gradlew check` fails on one
    (`PackageGraphTest`: refused for a driven and a driving adapter; a port read, and a module outside the adapters
    reading a use case, are not). `kotlin/CLAUDE.md` and `architecture.md` 3.1 say so.
11. Tables of rows that were different behaviours are split: `RefusedChoiceTest`'s missing or unreadable adventure (two
    tests) and its ring and systems (`RefusedSystemsTest`); `ChosenRunTest`'s plugin that is no adventure (three).
    `aTale` moved to `Sources.kt` for both files; `manifest` takes a version.

Owed to slice 31, in 14.4: build the source's `SystemDefinition` and the `Game`'s system from the one object
(`D6System.definition` and `D6System`); check the roots when the source is built, not on its first scan; the source's
tables are kept for good in a map that is not synchronized: for the UI, which may open adventures from more than one
thread, and for a long session, which keeps every adventure it opened.

Mutation (`slice27/round.json`, `round.out`, one at a time in `slice27/mutclone`): **14 mutants, all killed**: the validator's eight (`y-handed-last-adv`, `y-scan-all`,
`c-issuesof-distinct`, `c-cycle-late`, `c-several-early`, `c-version-found-sdk`, `r-up-as-text` on the new check,
`a-title-optional`), each by the test added for it; the empty root allowed and only the first root checked (by the roots
test); and the adapters' check over every module, over `adapters/output/` alone, missing the `usecase` package itself,
or over the whole application (by `PackageGraphTest`). The validator's `c-loaded-reversed` is equivalent: the scan's
findings are filtered by a set of the names that load, so their order cannot matter.

adapters/output/content-yaml 167 tests (was 155), tools/architecture 31 (29).

## 36. Slice 27 in detail

New module `fixtures/system-d6-files`, package `fixtures.d6.yaml`: the d6 rule system read from YAML. `D6Files` is
d6's `SystemFiles` and `StoryFiles`, so the d6 fixture packs (`d6-base`, `d6-override`, `goblin-ambush`,
`haunted-house`) open through `YamlContentSource` with the real d6 system and play. `fixtures/system-d6` gains d6's
content classes, and the adapter's `Problem.UnknownKeys` a public constructor.

Oracles, in `/private/tmp/claude-501/s/881077021664/scratchpad/slice27/`, run with Node 26 over the old engine's
source: `oracle-cases.ts` (output `oracle-cases.out`) writes, through slice 26a's `harness.ts`, the storages the
Kotlin tests write, file for file (the adventure `a` of d6 with its foes, tricks, encounters and scenes), and runs
`scanPlugins` and `loadRun` (`engine/run/loader.ts`) with the d6 fixture system (`tests/fixtures/system-d6/index.ts`:
`FoeSchema`, `TrickSchema`, the encounter, check, `d6:gainLuck` and `d6:hasLuck` schemas); `oracle-packs.ts` loads each
of the four shipped packs and prints what plays for every content id of its run and the adventure's encounters;
`oracle-replace.ts` a foe that replaces another of its plugin; `oracle-d6.ts` was the first look; `kt.py` prints a case
as Kotlin. The black-box goldens under `kotlin/testing/blackbox/cases/d6/` are the old game's screens, recorded.

### What was built

```kotlin
// fixtures.d6 (fixtures/system-d6)
sealed interface D6Entry : ContentEntry {
    data class Foe(id, replaces, trick: ContentId?) : D6Entry     // references: its trick
    data class Trick(id, replaces) : D6Entry                      // references: none
}

// fixtures.d6.yaml (fixtures/system-d6-files, common)
object D6Files : SystemFiles<D6Entry>, StoryFiles<GainLuck, HasLuck, D6Check, D6Encounter>
internal class Item(map)                // a map's keys read in schema order, every flaw at its place; strict or not
internal object Values                  // text, contentId, whole(least, most), oneOf(options), list(item, atLeastOne)
internal typealias Reads<T> = (value: Yaml?, at: String, flaws: MutableList<Flaw>) -> T?

// yaml.plugin, changed
class Problem.UnknownKeys(keys: List<String>)   // public; one key or more, a copy; was an internal data constructor
```

How d6 reads, each as the old schema reads it and each refusal in zod's words and order:

- **An entry**, by folder: `foes/` a foe, `tricks/` a trick, any other folder (which the adapter never hands over) is
  refused as `NoSuchKind(["tricks", "foes"])` at the item. Not a map: `Invalid input: expected object, received …`.
  The keys are read in the schema's order whatever order they are written in: `id` (a content id), `replaces`,
  `playsAs`, `reprint` (each an optional content id), `library` (an optional list of text), then a foe's `name` (text),
  `menace` (a whole number from 1 to 6) and `trick` (an optional content id), or a trick's `name`; then the keys it
  does not read, as one `Unrecognized key(s): …` at the item, in the order written. `~` under a key that may be left
  out is told its shape. Every flaw of an item is told, none stops the rest.
- **A check**: a map of `risk`, `low` or `high` (`Invalid option: expected one of "low"|"high"` for anything else, a
  number or nothing too), and no other key.
- **`d6:gainLuck`, `d6:hasLuck`**: a map of `amount` (`atLeast`), a whole number of 1 or more, and no other key; any
  other name is no effect (predicate) of d6's, so the adapter tells it.
- **An encounter**: `id` (text, and not blank: a difference) and `foes` (a list of one content id or more; empty text
  in its place is told too short as well, as zod tells it), and whatever else it holds passed over.
- **A whole number**: not a number (`NaN` and the infinities are told as such), not whole, below its least, above its
  most; past what an `Int` holds only where no bound of its own refused it (a difference).

Nothing is built that a constructor could refuse: `GainLuck` and `HasLuck` of 1 or more, a `D6Encounter` of a foe or
more under an id that is not blank. A decoder never throws.

### Architecture changes

New module `fixtures/system-d6-files` (in `settings.gradle.kts`, its header, `ArchitectureSettings.kt`'s `domains`,
`kotlin/CLAUDE.md`'s layout), `api` on `fixtures/system-d6` and `adapters/output/content-yaml`; its tests use
snakeyaml-engine-kmp, from the version catalog, to read the black-box cases, which are JSON. Generated: the module and
its package in the component view and the baseline, its class page, and `yaml.plugin`'s page (`UnknownKeys`) and
`fixtures.d6`'s (`D6Entry`). In `architecture.md`: sections 1 and 2's rows, section 3's module box (built in part,
three solid edges and a test edge to `application`, fourteen solid arrows), its row and section 3.4.1, section 4's
`D6Files` built and implementing both seams, and `D6Json` planned on its own (since built, with slice 28, in
`fixtures.d6.json` of this module: section 37), and the seam rows.

### Where the plan and the old engine disagreed or the plan was open, and what was decided

1. **The module is `fixtures/system-d6-files`, package `fixtures.d6.yaml`** (the plan's `testing/` predates section
   34). Slice 29's JSON seam goes beside it in a package of its own.
2. **`D6Files` is one object**, both seams, as 14.1 and slice 31's line want it (`D6Files, D6Files`).
3. **A foe keeps its trick, not its name or its menace** (rule 5): nothing in main code reads a name or a menace (d6's
   rounds never ask a foe's menace, and the system factory that would read the library is Later, S4). Both are read
   and checked as the old schema reads them, as slice 26a's validator round decided for what only a screen shows. The
   plan's "`Foe` (menace 1 to 6)" is the decoder's rule, not a field.
4. **d6 reads with readers of its own** (`Item`, `Values`), not the adapter's internal `Read` and `Fields`: making
   those public would widen the adapter's API for one reader. They are small, and D29's decoder can copy them (below).
   The adapter gave `UnknownKeys` a public constructor, which now refuses an empty list and copies its keys, since it
   can be built outside the module.
5. **The test stand-ins stay where what they record is the test**: the adapter's tests' `D6Story` and `D6Entries`
   record each part they are asked for and read entries laxly (a foe of an id alone), which the adapter's tests are
   written for; `CardFiles` is the test system coins. What was about the d6 packs moved to the new module and reads
   through `D6Files`: `ShippedAdventuresTest`, and `OpenTablesTest`'s test of the packs' two adventures
   (`ShippedTablesTest`). The adapter's tests do not depend on the new module, which depends on the adapter.
6. **The black-box cases are compared here** before the runner exists (31): the twelve d6 cases marked `A` that answer
   one option a command (`bot-*`, `answer-by-id`, `answer-by-number`, `answer-by-label`), each command resolved to the
   option it names on the screen before it. Saves (`save-load`) wait for 28; `act`, `act-partly-refused` and
   `not-a-choice` need the adapter's refusals and several answers a command, the runner's.

### Deliberate differences from the old engine

Each registered in `differences.json`, `notWithShippedContent`:

- **`blank-encounter-id`**: an encounter whose id is empty or only whitespace (spaces, tabs, a no-break space) is
  refused, `0.id: must not be blank`, so the story cannot start it (`unknown encounter …`); the old d6 schema takes
  it, and `Encounter.Id` cannot hold it.
- **`d6-number-bounds`**: a whole number past `Int` that d6's bounds take (`amount: 3000000000`) is refused, `Too big:
  expected int to be <=2147483647`; one d6's own bound refuses is told only that bound, where the old engine, past
  9007199254740991, tells its own bound too. Beside `story-number-bounds` (26a). Luck a run holds is a `Long`, so
  luck gained past `Int` meets an `atLeast` as it does in the old engine (validator round, below).

`d6-plays-as`, registered here at first (an entry that plays as another read alone), is gone: the validator round
resolves twins in the adapter as the old engine does.

### Rule 5: readers

| Member | Reader in main code | Behaviour test |
|---|---|---|
| `D6Entry`, `Foe`, `Trick` | `D6Files.entry`; `references` by the kernel's `Library.of` | `ShippedPacksTest`, `FoesTest` (a trick not held), `D6ContentTest` |
| `D6Files` | the composition root (31) | every test of the module |
| `Item`, `Values`, `Reads` | `D6Files` | every shape test |
| `UnknownKeys`' public constructor | `Item` | `UnknownKeysTest` |

### Tests

Kernel 219, story 202, run 243, application 111, adapters/output/content-yaml 155 (156: 4 moved out, `UnknownKeysTest`'s 3
added), fixtures/system-d6 22 (21), fixtures/system-d6-files 37 (new; 34 at `5824569`, then three tables split by behaviour), tools/architecture 29.

| File | Tests |
|---|---|
| `FoesTest` | an item no map, an empty map; every key flawed, written in two orders, unknown keys last; the menace over 16 values; keys a foe may leave out, written wrong; names; unknown keys in the order written; 14 ids; a trick not held, told in the foes' file |
| `TricksTest` | every flaw of a trick; an entry read as its folder's kind; a folder d6 does not name |
| `EncountersTest` | every flaw of eleven encounters, keys passed over; foes as often and in the order listed; a foe not held |
| `StoryPartsTest` | a check's risk (6) and its map (5), luck gained (11) and its map (5), luck asked for (6) and its map (2); names d6 does not have |
| `PartsReadTest` | the amount gained and the luck asked for as written; a check rolled at the risk written, played |
| `DifferencesTest` | the differences above (three at first; `d6-plays-as` went in the validator round) |
| `ShippedPacksTest` | every pack reads whole; what plays for each id in the ambush (the override's trick for the base's) and the house; a foe replacing another of its plugin |
| `ShippedAdventuresTest` (moved) | the two adventures' scenes, references, an attitude; the house's beat and clock |
| `ShippedTablesTest` | the packs' two adventures open, each at a table, naming their foes |
| `BlackBoxTest` | the goblin ambush's seven cases and the haunted house's five, screen by screen |
| `UnknownKeysTest` (adapter) | the keys told in the order written, a copy; none refused; equal by keys |

Every expected issue is the oracle's, but for the recorded differences, which are the decision; every screen is the
recorded golden's. Test files are under 240 lines.

### Mutation pass

One mutant at a time in a copy of `kotlin/` (with `plugins/` and `tests/fixtures` beside it) under the scratchpad
(`slice27/mutclone`), never in the worktree, `nice -n 15 gtimeout 10m` each, `:reroll-fixtures:system-d6-files:jvmTest` (with
`:reroll-fixtures:system-d6:jvmTest` for `D6Entry`, and `:reroll-adapters:output:content-yaml:jvmTest` for `Problem`). Runner `mut.py`
(slice 26b's), list `gen-muts.py` (`muts27.json`), verdicts with the killing tests in `muts27.out`; the four that lived,
run again after the tests they called for, in `muts27b.json` and `muts27b.out`.

**77 mutants, all killed** (73 in the first run, 4 more once the tests they called for were added).

- `D6Files`, 42: each map strict or lax the wrong way (foes, tricks, the encounter, the check, both effects' args);
  the menace's bounds off by one or its most dropped; a name unread (foe, trick); a foe's trick, a foe's or a trick's
  `replaces` dropped; the keys read out of the schema's order (the trick before the menace, `reprint` before
  `playsAs`); `library` read as content ids or unread; `playsAs` or `reprint` unread; `replaces` read as text; the
  kinds' words reversed; the folders swapped; the effect's and the predicate's names misspelt; the bounds of `amount`
  and `atLeast` off; `amount` read under `atLeast`'s key; luck gained or asked for always 1; the risk always low or
  always high; the risks' words in capitals, reversed; a blank id let through as spaces, or always; foes of none
  allowed, reversed, made distinct, the last put first; the encounter's foes read before its id; the blank id told
  at the item.
- `Values`, 22: text told missing; a content id's words, unchecked; `NaN` read as a number; not whole never; the least
  and the most counted inclusive; past `Int` dropped, before the bounds, off by one; the least checked before
  wholeness; an enum's options reversed, read without case; a list's items reversed, counted from 1, short of the
  last; too few and too short dropped, too short always, too short for a list that may be empty; a list read whole
  despite its flaws; text where a list is asked not told its shape.
- `Item`, 8: an optional key read as required; a required key not noted as read; unknown keys sorted, first, one flaw
  each; strict always; not a map told `undefined`; a refusal that adds no flaw.
- `D6Entry`, 2: a foe naming nothing; a trick naming itself. `Problem.UnknownKeys`, 3: an empty list allowed, the keys
  not copied, any two equal.
- **Lived at first and killed by a test added for it**: the risk always low (no test played a check: `PartsReadTest`'s
  `a check is rolled at the risk written`, seeds from the oracle where low and high differ, `oracle-risk.ts`); the
  least checked before wholeness (`amount: 0.5` and `-1.5`, both `expected int` in the old engine); too short told for
  empty text where a list that may be empty is asked (`library: ''`); a list read whole despite its flaws, which built
  an encounter of no foes and threw (`{ id: e7, foes: [] }`).

Not mutated: `UnknownKeys.hashCode` (any constant is a lawful hash) and `toString`, `D6Files`' `when (name)` returning
null for other names (the adapter's words for it are the adapter's, `StoryPartsTest` pins them), and the test fixtures.

### Owed to later slices

| Slice | What |
|---|---|
| 29 | `D6Json`, in a package of its own in this module. Built with slice 28: `fixtures.d6.json` (section 37). |
| 31 | Wires `YamlContentSource(storage, roots, D6System.definition, D6Files, D6Files) { … }`; the black-box runner and adapter, which resolve every command (`act`, refusals, saves) where `BlackBoxTest` resolves one option a command. |
| Later | The system factory that reads the library (S4) is the first reader a foe's name or menace would have. |

### For the D&D track, when it merges this

- **D29's decoder can copy `D6Files`' shape**: one object for both seams; an `Item` that reads a map's keys in the
  schema's order, notes each key it reads, and tells the rest as one `UnknownKeys` at the item after every other flaw,
  only for a strict schema (`z.object` without `.strict()` passes them over, as d6's encounter does); `Values`' readers
  that add each flaw at its place and give null, so nothing a constructor refuses is built; and the zod details d6
  met: `~` under an optional key is told its shape, `NaN` and the infinities are no number, a whole number is checked
  for being whole before its bounds, empty text where a list of one or more is asked is told too short as well, an
  enum is told its options for any value, missing included.
- **Base keys**: every entry may write `id`, `replaces`, `playsAs`, `reprint`, `library` before its own; d6 reads the
  last three and keeps none. Twins are resolved by the adapter (`yaml.content.Twin`, validator round below), so a
  system's decoder only ever sees an entry already filled from the one it plays as.
- **Numbers past `Int`**: tell `AboveWhole` only where the schema's own bound has not refused the number, so a bounded
  number is told what zod tells it.
- `Problem.UnknownKeys(keys)` is public; it refuses an empty list.

### Slice 27, validator round

The validator (`/private/tmp/claude-501/s/881077021664/scratchpad/validator27/`: `oracle/`, `mutation/muts.py`,
`out1.txt` to `out3.txt`) reported FAIL: hex and octal numbers read as 0, twins never resolved, luck overflowing `Int`,
the package graph fooled by a comment or a split line, four mutants that lived, and docs out of step. Fixed after
slice 28 (section 37), in a commit of its own. Oracles in `/private/tmp/claude-501/s/881077021664/scratchpad/slice27fix/`,
run with Node 26 over the old engine's source: `oracle2.ts` writes each case of a `cases*.json` into a fresh storage,
loads it with the d6 fixture system and prints the issues, what each asked id plays as, and the played screens
(`oracle.out`: numbers and luck; `oracle-plays.out` to `oracle-plays4.out`: twins; `oracle-oct.out`, `oracle-kind.out`,
`oracle-enc.out`); `roots.ts` the roots.

1. **Hex and octal** (`YamlDocument.wholeNumber`): `0x…` and `0o…` are read digit by digit as the number they write;
   past 2^53 the sum rounds as it goes, which every reader refuses as too big. The record at "A number in hex or
   octal" (section 31) is corrected. Through the story, `NumbersTest`'s `a whole number written in
   hex or octal gates a choice at the number it writes` (attitudes `0x3`, `0o5`, `3.` against gates written each
   way); through d6, `FoesTest`'s menace rows (`0x3`, `0o5`, `+3`, `3.`, `1e0` fine; `0x7` too big; `0o0` too small;
   `.5` not whole; `1_0`, `0b11`, `-0x3`, `0X3`, `0o8` text) and `PartsReadTest`'s amounts (`0o5`, `0o12`, `0x10`) and
   luck asked for (`0x3`, `0o3`).
2. **Twins** (`yaml.content.Twin`, `twinsRead`): an item whose `playsAs` is text is set aside as it is read and read
   once every plugin is, in passes: each pass reads, in the order written, those whose target is in by then, so one
   read early in a pass is there for the next twin of the same pass; passes go on while one reads any. A twin is
   filled from its target as written, all but the target's `id`, `replaces` and `library`, its own keys after, and
   handed to the system's decoder; what it reads is a target for the twins after it. Those left are told in the order
   written: `plays as unknown entry` (no entry, itself, a ring, or an entry its plugin may not declare), then `plays
   as "…" without requiring its plugin` (outside the closure of what its plugin requires), then `plays as a different
   kind` (the text between the id's first colon and its first slash, or up to its last character without one). An id
   that is not text is named as the old engine writes it (`undefined`, `3`, `1.5`, `true`, `null`, `[object Object]`,
   `a,,2`). Only the first entry its own plugin declares under an id is a target. `Told.Handed` keeps the item it was
   read from. `PlaysAsTest` (13 tests) and `PlaysAcrossPluginsTest` (4: the twins' issues come after every plugin's and the
   adventure's story's, `oracle-order.out`). The difference `d6-plays-as` is removed.
3. **Luck past `Int`**: `D6State.luck` is a `Long`, so every comparison of `d6:hasLuck` agrees with the old engine
   however much is gained; `D6Json` reads it with `Fields.longWholes`, and `Fields.wholes` is internal again.
   `PartsReadTest.luck gained past the most an amount may be still opens a choice asking for the most` plays it (seeds
   1 to 6, from the oracle), `D6SystemTest` folds and compares past `Int`, `EveryD6Kind` holds luck past `Int`, and
   `D6JsonTest` refuses luck written as text or with a point. Recorded in `d6-number-bounds`.
4. **The package graph** reads a file without its comments (`//` to the line's end; `/* */`, nested), keeps text,
   raw text and characters in quotes whole, escapes and all, finds the package declared on a line of its own, and
   joins a name split across lines at its dots. `PackageGraphTest` plants each: a comment before a name, a name split
   across lines, nested comments, comment marks in text and characters, an escaped quote, a raw string ending in a
   backslash, a quote in raw text, a line comment followed by a name, a comment between two words, an annotation
   before the package, and an adapter reading the use cases after a comment or across lines.
5. **The four mutants**: `d-encounter-id-trim` (`EncountersTest.an encounters id is kept as written spaces and all`),
   `e-foe-refs-replaces` (`FoesTest.a foe that replaces no entry is told only that`), `r-blank-refused`
   (`ScanRootsTest.a root of nothing but spaces or a tab is the folder of that name`, from `roots.ts`) are killed;
   `d-plays-as-text` is now equivalent: a `playsAs` reaches `D6Files` only filled, when it names an entry, or when it
   is no text, which both readers refuse in the same words. Under rule 5 `D6Files` then reads `playsAs` as plain text
   (`Values.text`), the shape check nothing could break gone; nothing else lost its reader.
6. **Docs**: the D6Json lines point to section 37; 14.4's rows for `playsAs` and the data-plugin YAML; the dashed
   arrow from `fixtures/system-d6-files` to `application` is a test dependency its build file now declares
   (`architecture.md`); `blank-encounter-id` names tabs and the no-break space (`DifferencesTest`, four encounters);
   `odd-plugin-roots` records what the old engine tells under `../<storage>/y`.
7. Test names and comments no longer name the old game or engine (`BlackBoxTest`, `ScanRootsTest`, `ScanReadTest`,
   the adventure `DifferencesTest`, `NumbersTest`, `ChosenRunTest`).
8. `Reads` has a file of its own.

Mutation (`slice27fix/mut/`: `gen.py`, `muts.json`, `muts-a.out`, `muts-b.out`; survivors run again after the tests
they called for in `muts-r-a.json`, `muts-r-b.json` and their `.out`): **64 mutants, 61 killed, 3 equivalent**. Hex
and octal (7: each radix swapped or dropped, the digits from 1 or reversed); twins (27: not the plugin's own entry,
the last of an id, the reach of a plugin without itself, direct only or any, the three checks dropped or reordered,
the target's own keys taken, the twin's or the target's keys winning, twins of twins not taken, one pass, a pass
reading only what was in before it, those left untold, each way an id is named, the kind read to the end, from the
colon or the last colon); the three refusals' words and the item kept (4); twins read at all or after every plugin
(3); the package graph (15: nesting, escapes, raw text, characters, the line comment's end, the space a comment
leaves, the dots, the declaration's anchor and line, comments kept); luck as an `Int` in the fold, in the
comparison, and in the save, as text (4); the validator's four. Equivalent: `tw-kind-empty-allowed` (a kind that is
not one, empty or not, never equals a real kind), `tw-library-taken` (d6 checks a library and keeps none, and a
library valid where the target writes it is valid in the twin), `d-plays-as-text` (above). First run 48 killed; the
15 that lived called for the tests named above, and one did not compile and was written again.

adapters/output/content-yaml 169 tests (was 167 after slice 28), fixtures/system-d6-files 66 (47), tools/architecture 38
(31); the rest as slice 28 left them.

## 37. Slice 28 in detail

New module `adapters/output/save-json`: `json.save`, the save format, `JsonSaveFormat`, generic over a rule system's
classes and handed the `SystemJson` the system implements; `json.store`, `FileSaveStore`, a file for each save. Slice
29 is taken whole: `D6Json`, d6's `SystemJson`, in `fixtures/system-d6-files`' new package `fixtures.d6.json`, and
every d6 run the packs play can now be saved and loaded. The domain and the application gain what a format in
another module needs to read and build, and the checks only a save read from outside meets.

Oracles, in `/private/tmp/claude-501/s/881077021664/scratchpad/slice28/`, run with Node 26 over the old engine's
source: `oracle-load.ts` (output `oracle-load.out`) builds a save of the goblin ambush (`bot-4`, the cost decision
waiting) with the old `createSave`, then damages it one way at a time and prints what `loadSave` says: text that is
not JSON, cut short or empty; an array; format versions 99, 2, 0, -1, 1.5 and `"1"`; another system, alone and with a
damaged log; an event of no kind it knows, one of `d6:` it does not have, one of another system; a blank option, a
blank decision id, an answer naming another decision; an empty seed and another seed; the log or the seed missing; a
key it does not know; an input of no kind it knows. The old event kinds in that save confirmed the names kept here.
The black-box goldens `kotlin/testing/blackbox/cases/d6/*/save-load.json` are the old game's screens, recorded.

### What was built

```kotlin
// json.save (adapters/output/save-json, common)
interface SystemJson<S, F, R, E, V> {
    val system: PluginId
    fun writeState(state: S): JsonObject;  fun readState(fields: Fields): S
    fun writeFrame(frame: F): Kinded;      fun readFrame(name: String, fields: Fields): F?     // and so for
    fun writeResume(resume: R): Kinded;    fun readResume(name: String, fields: Fields): R?    // resumes, effects
    fun writeEffect(effect: E): Kinded;    fun readEffect(name: String, fields: Fields): E?    // and events: none for
    fun writeEvent(event: V): Kinded;      fun readEvent(name: String, fields: Fields): V?     // a name not its own
}
data class Kinded(name, fields)          // a lower camel case name, fields without "kind", a copy
class Fields                              // whole, value, values, wholes: what a system reads; the rest internal
class JsonSaveFormat<S, F, R, E, V>(system: SystemJson<S, F, R, E, V>) : SaveFormat<S, F, R, E, V>
internal class RunJson, StoryJson, OwnKinds; internal object ToldJson; internal class Flawed (an exception, caught in read)

// json.store (adapters/output/save-json, JVM)
class FileSaveStore(root: Path) : SaveStore

// fixtures.d6.json (fixtures/system-d6-files, common)
object D6Json : SystemJson<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged>

// application, changed
sealed interface SaveFlaw { val said: String }   // Garbled, NewerFormat, UnknownFormat, AnotherSystem, Malformed, UnknownKind
sealed interface SaveFormat.Read                  // Saved(save), Unreadable(flaw); SaveFormat.read gives one
data class Loaded.Finding.Unreadable(flaw)        // was an object
value class SavedText(val text: String)           // its text public

// domain, changed
StoryState(scene, visits, flags, clocks, attitudes, resources, revealed, fired, lastEncounter, ended)  // parts public
StoryFrame.ResolveChoice(scene, answer)           // constructor public
Seed.parse(text): Seed?; internal val Seed.playDice
Resumption.Finding.AnotherSeed, Resumption.Finding.AnsweredUnasked
```

A save as JSON, its keys in the order written:

```json
{ "formatVersion": 1, "system": "d6", "adventure": "goblin-ambush", "seed": "bot-4",
  "log": [ { "input": { "kind": "start", "settings": {} }, "events": [ { "kind": "runStarted", "state": { … } }, … ] },
           { "input": { "kind": "answer", "decision": "scene:road", "option": "0" }, "events": [ … ] } ] }
```

Every object of several kinds names its kind under `kind`. The save's own: inputs `start` (`settings`, an object of
setting to option) and `answer` (`decision`, `option`); the run's events `runStarted` (`state`), `diceRolled` (`rolls`,
each `below` and `value`, in the order rolled; `dice`), `framePushed` (`frame`), `framePopped`; the story's
`sceneEntered`, `flagSet`, `clockAdvanced`, `attitudeAdjusted`, `resourceAdjusted`, `secretRevealed`, `clueRevealed`,
`beatFired`, `checkResolved`, `adventureEnded` (`reason`: `ending`, `deadEnd`, `defeat`); what a system told,
`actorDefeated`, `encounterStarted`, `encounterEnded` (`outcome`: `victory`, `defeat`, `flee`), `gmOpportunity`,
`partyDefeated`; what a run waits on, the story's frames `applyEffects` (`effects`, in order), `enterScene`,
`director`, `afterEncounter` (`encounter`, `effects`), `resolveChoice` (`scene`, `answer`), and `waiting` (`decision`:
`id`, `actor`, `prompt`, `options` in order, each `id` and `label`, and `resume`); the story's effects `setFlag`,
`goto`, `advanceClock`, `adjustAttitude`, `adjustResource`, `startEncounter`, `reveal`. A run's state is `dice` (`a`,
`b`, `c`, `d`), `stack` (its top last), `story` (`scene`, `visits`, `flags`, `clocks`, `attitudes`, `resources`,
`revealed`, `fired`, `lastEncounter`, `ended`; a scene, an encounter's end or an ending not yet come is left out) and
`system`, the object the system writes. A system's own frame, resume, effect or event is the object of its `Kinded`
fields with `kind` `system:name`; d6's are `d6:round` and `d6:payCost` (`encounter`, `remaining` in order, `cost`:
`spendLuck` or `takeTime`), `d6:chooseCost` (`encounter`, `remaining`), `d6:gainLuck` (`amount`) and `d6:luckChanged`
(`actor`, `by`), and its state `{ "luck": { actor: luck } }`.

Reading, the first flaw found refuses the whole text, as a `SaveFlaw`, never an exception:

| Read | Flaw, words |
|---|---|
| text the JSON library cannot parse (empty, cut short, a trailing comma); since slice 28's validator round, anywhere in it a bare word JSON has not (`scribbles`, `tru`, `NaN`, `Infinity`, `0x1`, `Null`) or a number JSON does not write (`01`, `+1`, `1.`), which the library takes as written | `Garbled`, "The save file isn't a save" |
| JSON that is not an object (an array, a number, text, `null`, `true`) | `Malformed("save")` |
| `formatVersion` not a whole number (`1.5`, `1e-1`, `1e400`), or missing | `Malformed("save.formatVersion")` |
| `formatVersion` above 1, of any size (`2`, `2.0`, `2147483648`, `1e20`) | `NewerFormat(v)`, `v` as the save writes it, "Unknown save format v: this save was made by a newer version of Re-roll" |
| `formatVersion` below 1 (`0`, `-0`, `-1`) | `UnknownFormat(v)`, `v` as the save writes it, "Unknown save format v" |
| `formatVersion` 1 written with a point or an exponent (`1.0`, `1e0`, `10e-1`) | read as 1 |
| `system` another than the reading system's id, as the save writes it, a plugin id or not (`d6`, `Bout`, empty) | `AnotherSystem(saved, reading)`, `This save uses the "saved" system, not "reading"` |
| `system` not text; `adventure` not a plugin id; `seed` empty; `log` not a list | `Malformed` at it |
| a whole number written with a point or an exponent that comes out whole (`1.0`, `1e3`) | read as that number |
| a whole number further from 0 than 2^53 - 1, or past `Int` where an `Int` is read | `Malformed` at it |
| a kind neither the save's own nor the system's (`madeUp`, `d6:madeUp`, `other:x`, `d6:`) | `UnknownKind(at, kind)`, `Invalid save file: unknown kind "kind" at at` |
| a field missing, of another shape (text for a number, a number for text, a list for an object) or that names nothing (`Gate` for a scene, a blank option) | `Malformed(at)`, "Invalid save file: nothing readable at at", `at` the field's place, `save.log.1.input.option` |
| a thing its domain cannot hold (a clock advanced to 0, dice that rolled nothing, no effects, an option with a blank label, `GainLuck(0)`, a blank decision id) | `Malformed` at the thing |

### Where the plan and the old engine disagreed or the plan was open, and what was decided

1. **The JSON library: kotlinx-serialization-json 1.13.0**, the current release, multiplatform and maintained by
   JetBrains, its tree API only (`Json.parseToJsonElement`, `JsonObject`, `buildJsonObject`): no compiler plugin, no
   `@Serializable`, so the domain stays free of it (rule 1) and the save's names are written by hand where they are
   read. A hand-written codec over a small tree of its own would be about the same size for writing, but its parser
   (strings with escapes and surrogates, numbers, nesting depth) would be new code to test and keep, for nothing the
   library does not already do; and a rule system's seam would then speak that tree instead of the library's. It
   enters the version catalog here and is `api` of the module, since `SystemJson` writes and reads its tree.
2. **The seam has five slots, not four**: state, frames, resumes, effects and events. The plan listed four; an
   `ApplyEffects` or `AfterEncounter` frame holds the system's own effects (`d6:gainLuck`), so a save needs them too.
3. **A system names its things; the save namespaces them**: a `Kinded` name is one lower camel case word, and the save
   writes `system:name`. The old engine checked at registration that a kind was namespaced (`assertNamespaced`);
   here no other kind can be written. Reading strips the system's prefix and asks the system; a kind of another
   system, or one with no name after the prefix, is `UnknownKind`.
4. **`Fields`, not the library's tree, is what a system reads**: it reads a field at its place and turns every refusal,
   a missing key, another shape, a value a domain constructor refuses, into `Malformed` at that place, through an
   exception of its own (`Flawed`) that `read` catches. So a system's reader stays a plain expression
   (`LuckChanged(fields.value("actor", ::ActorId), fields.whole("by"))`) and never builds a half-read thing. Public are
   only the readers d6 needs (`whole`, `value`, `values`, and, since slice 27's validator round, `longWholes` for
   luck in place of `wholes`); the rest are internal until a system reads them.
5. **Format version 1, no migrations**: Kotlin saves are a clean break, so there is nothing older to migrate.
   `formatVersion` is checked before anything else, as the old engine checks it.
6. **The header holds the system, the adventure and the seed, no plugin list or hashes** (14.4): "needs the plugin"
   and "has changed since this save" stay Later (14.5, content hash). A run is taken up under the content as it is
   now; a log it cannot take is `Damaged`.
7. **Leniency: keys the format does not read are passed over** (a `plugins` list, a field a later version adds). The
   old schema was strict. This lets a later version add an optional field (the party, 14.4) without a new format
   version, and a save that holds more than this version reads still loads.
8. **The seed is checked against the log, and each answer against what the run waited on** (decision 12 of
   section 30, and the seed in its row for 28 in that section's owed table). Both are the domain's, in `Game.resume`:
   `AnotherSeed` when the run's start stands at other play dice than `Seed.playDice` gives, and `AnsweredUnasked`
   when an answer names another decision than the one the run waited on before it, which asks the system's
   `nextDecision` once for each answer where the old engine asked once (`ResumeUnsettledTest`). The log is folded only
   when nothing else is wrong, once, entry by entry (`runningFold`), so `Damaged` can no longer stand beside another
   finding of the header; a thrown fold of a log whose header is sound is still `Damaged`.
9. **`StoryState`'s parts are public and it has a factory from them**, which refuses what no fold makes: a visit count
   or a clock below 1, a resource below 0. `ResolveChoice`'s constructor is public; a forged answer is refused when
   the frame runs, `Damaged`, as any log the story cannot take.
10. **`FileSaveStore`**: `<root>/<adventure>/<name>.json`, the name with every character but `a`-`z`, `0`-`9`, `-` and
    `_` written as `%xx` of its UTF-8 bytes, so two names never share a file (case, `/`, `..`, the empty name). The
    old engine wrote `saves/<adventure>-<name>.json`, the name as given, so `a-b`'s `c` and `a`'s `b-c` shared a file.
    A save is written beside its file, flushed, then moved over it atomically, and the written copy removed if the
    move fails, as `replaceAtomically` does; a folder that a link leads out of the root is refused, as the old
    storage refuses a path whose real path escapes it (an `IOException`: the port has no refusal, and a failing disk
    throws the same way). Slice 28's validator round: a save file that a link leads out of the root is refused
    too, as the old storage refuses it (the claim of parity here held only for the folder before), and a write gives
    `Saved` and a read `SaveStore.Read`, a failure in its words, never an exception.
11. **Slice 29 is taken whole**, as the brief allowed: `D6Json` and its tests (the golden of every d6 thing, the runs
    of both packs saved at every point, the black-box `save-load` cases), since the round trips the slice owes could
    not be shown without it.

### Deliberate differences from the old engine

Each registered in `differences.json` (`save-checked-against-its-log`, `save-refusal-words`, `save-files-by-adventure`),
all `visible: no`:

- A save whose seed is not the one its log was played from, whose answer names another decision than the one waiting,
  or that holds a blank answer, a blank decision id or an empty seed is refused; the old game loads each (the blank
  ones and the empty seed as they are; another seed or decision to diverge later). Since slice 28's validator round,
  so is a save whose start lost the event of entering its first scene: the run stands in no scene, which offers
  nothing, so its first answer was not asked (`AnsweredUnasked`), or, with no answer, it has not settled.
- Refusal words: "The save file isn't a save" where the old says it "isn't valid JSON"; `Invalid save file: nothing
  readable at …` and `Invalid save file: unknown kind "…" at …` name the place, where the old printed zod's issues or
  `Invalid event in save`. The system is checked before the log's shape (the old checked the shape first); keys not
  read are passed over. A format version is told as the save writes it (`2.0`, `1e20`, `-0`), where the old tells the
  number (`2`, `100000000000000000000`, `0`). Since slice 28's validator round, a bare word (`scribbles`) is not JSON,
  as the old says, no longer malformed.
- Saves are kept in a folder for each adventure, each name encoded, not `saves/<adventure>-<name>.json`; since slice
  28's validator round a name whose file name would pass 255 bytes is not kept (`Saved.NameTooLong`), where the old
  game keeps the name as given, up to what its file name holds.

### Rule 5: readers

| Member | Reader in main code | Behaviour test |
|---|---|---|
| `SystemJson`, its ten members | `JsonSaveFormat` (through `RunJson`, `StoryJson`, `OwnKinds`) | `EveryKindTest`, `D6JsonTest` |
| `Kinded`, `name`, `fields` | `OwnKinds.write` | `KindedTest`, `EveryKindTest` |
| `Fields.whole`, `value`, `values`, `longWholes` (`wholes` before slice 27's validator round) | `D6Json`, `RunJson`, `StoryJson` | `D6JsonTest`, `DamagedLogTest` |
| `JsonSaveFormat` | the composition root (31); `D6Tables` in tests | every test of the module |
| `FileSaveStore` | the composition root (31) | `FileSaveStoreTest`, `SavedToFilesTest`, `SavePointsTest` |
| `SaveFlaw` and its six, `said` | `JsonSaveFormat`; `said` by whoever shows a refused load | `SaveFlawTest`, the damaged tests |
| `SaveFormat.Read` | `BoundTable.load` | `LoadRunRefusedTest`, `LoadedTest` |
| `StoryState`'s parts and factory | `StoryJson` | `StoryStatePartsTest`, `EveryKindTest` |
| `Seed.parse` | `JsonSaveFormat` | `SeedTest`, `DamagedHeaderTest` |
| `AnotherSeed`, `AnsweredUnasked` | `Game.resume` | `ResumeMismatchTest`, `LoadRunKeptLogTest` |

### Tests

Kernel 219, story 210 (202), run 254 (243), application 117 (111), adapters/output/content-yaml 167,
adapters/output/save-json 43 (new), fixtures/system-d6 22, fixtures/system-d6-files 47 (37), tools/architecture 31.

| File | Tests |
|---|---|
| `EveryKindTest` | the save holding every kind written as its golden JSON, the golden read as that save, written and read back; a story with no scene, no encounter ended and no end written without them |
| `DamagedHeaderTest` | not JSON (empty, cut short, a trailing comma, `{scribbles`); not an object, a bare word; versions above 1 (whatever else the save holds), below 1, not whole; another system before the log; a system, adventure or seed naming none; an empty log; keys not read |
| `DamagedLogTest` | an event of no kind; a kind of another system, of none, unprefixed; a frame, resume and effect of no kind; an input of no kind; a blank or missing option, a blank decision; ten fields of another shape; four things their domain cannot hold; a name or an item of the story naming nothing; nulls for none |
| `KindedTest` | names refused, names taken, a kind among the fields, a copy |
| `PlayedBoutTest` | the bout saved at every point and saved again the same; saved while the bell waits and at the gate, played on as the run that never stopped; saved after the defeat |
| `FileSaveStoreTest` | read back; nothing under another name; a save replaced; names differing in case or in characters a file cannot hold kept apart; names encoded (`a`-`z`, digits, `-`, `_`, capitals, a space, UTF-8, `/`, `..`, a tab); nothing left beside a save, nor when it cannot take its place; a folder a link leads out of; the saves reached through a link |
| `SavedToFilesTest` | through `SaveRunService` and `LoadRunService` with the files: saved while the bell waits and played on, saved after the defeat, saved over, a file cut short refused as no save |
| `D6JsonTest` | d6's golden of every kind written and read; a kind d6 does not have; a d6 field that does not read; luck held by an actor with no name (and, since slice 27's validator round, luck written as text or with a point) |
| `SavePointsTest` | every save point of goblin-ambush `bot-4` [0, takeTime, spendLuck, 0] (the cost decision waiting), `bot-0` [1], haunted-house `bot-3` [0, 0, 0] (an ending) and [1, 0], each saved to a `FileSaveStore` in a temp folder, loaded through `LoadRunService`, read back equal, and played on to the same screens and final save as the run that never stopped |
| `SaveLoadBlackBoxTest` | the goblin ambush's and the haunted house's `save-load` goldens through `SaveRun` and `LoadRun`, screen by screen |
| `StoryStatePartsTest` | built from a played story's parts and read part by part; a copy; carries on as the played one; refuses a visit or clock below 1 and a resource below 0, takes 1, 1 and 0 |
| `SeedTest` (added) | `parse`: an empty text names no seed, one of a character or more the seed it reads as |
| `ResumeMismatchTest` | another seed; another system and seed in that order; no run start before another seed; an answer lost in the middle; the first and the last answer naming another decision; the scene answered where the cost was asked; an answer after the end; every answer matching |
| `SaveFlawTest` | each flaw's words; another system that is this one refused; equal at one place, different at another place, kind, version or system |
| `LoadRunKeptLogTest` (replaces `LoadRunSeedTest`) | the log loaded is the log played (the key found offers the locked door), saved again as loaded; another seed refused |

Every refusal's words are the old engine's where the check is the same (`oracle-load.out`), or the recorded
difference; every screen is the recorded golden's. Test files are under 290 lines.

### Mutation pass

One mutant at a time in two copies of `kotlin/` under the scratchpad (`slice28/clone-a`, `clone-b`), never in the
worktree, `nice -n 15 gtimeout 10m` each, the module's own `jvmTest` (with `:reroll-fixtures:system-d6-files:jvmTest` for
`D6Json`, `:reroll-domain:run:jvmTest` for `Resume` and `Seed`, `:reroll-domain:story:jvmTest` for `StoryState`,
`:application:jvmTest` for `SaveFlaw` and `BoundTable`). Runner `mut.py`, list `gen.py` (`muts-a.json`,
`muts-b.json`), verdicts with the killing tests in `muts-a.out` and `muts-b.out`; those that lived, run again after
the tests they called for, in `muts-r.json`, `muts-r2.json` and their `.out`.

**175 mutants: 169 killed, 6 lived, each explained** (157 killed in the first run, 12 more once the tests they called
for were added).

- `StoryJson` 35, `JsonSaveFormat` 19, `RunJson` 18, `FileSaveStore` 18, `Fields` 16, `D6Json` 13, `Resume` 12,
  `BoundTable` 9, `SaveFlaw` 7, `StoryState` 7, `ToldJson` 6, `Kinded` 5, `Kinds` 4, `OwnKinds` 4, `Seed` 2: each kind's
  name misspelt, two names swapped, a field written under another key, read from another, or not read; an optional
  part written as null, or read as none always; a list reversed or read from 1; the end reasons' and outcomes' words
  swapped; the version's bounds off by one, its checks swapped, the system unchecked or checked after the log; the
  seed not parsed; places dropped from a flaw; `refusedAs` and `built` letting a refusal through; the run events read
  after the told; the encoding's kept characters widened, its hex unpadded, the root check dropped or inverted; the
  seed check, the answers check and its order in `resume` dropped or inverted; the factory's bounds off by one; each
  flaw's words.
- **Lived at first and killed by a test added for it**: null read as a missing field (`fl-null-not-none`); a story
  list reversed (`fl-values-reversed`) and the places of a name and an item that name nothing (`fl-named-place`,
  `fl-values-place`); a truth read from text (`fl-truth-from-string`); the system read before the version
  (`jf-system-before-version`, a newer save whose system is a number); a decision's actor always the player
  (`rj-actor-player`, the golden's bell now rung for the player's second); the scene written as null
  (`sj-scene-null-written`); a system's kind read without its prefix (`ok-unprefixed-read`); one hex digit for a byte
  below 16 (`fs-hex-short`, a name starting with a tab); the temp file kept when the move fails (`fs-temp-kept`, a
  folder where the save would go); an answer taken when nothing waits (`rs-answer-null-ok`).
- **Lived, equivalent**: `jf-newer-equal` (`version >= 1 && version != 1` is `version > 1`); `rj-story-before-system`
  and `ok-fields-first` (no run event shares a story event's name, and `Kinded` holds no `kind`, so the order tried and
  the order of keys written change nothing read); `fs-no-replace` (an atomic move replaces the file it lands on, on
  every file system the game runs on).
- **Lived, not observable in a test**: `fs-no-force` (the flush to the disk shows only when the machine stops) and
  `fs-not-atomic` (a move that is not one step shows only when it is cut in the middle).

Not mutated: the data declarations whose only change is a public constructor or part (`ResolveChoice`, `SavedText`,
`Loaded.Finding.Unreadable`, `SaveFormat.Read`, `Resumption`'s findings), `Flawed`, and the test fixtures.

### Owed to later slices

| Slice | What |
|---|---|
| 31 | Wires `JsonSaveFormat(D6Json)` and a `FileSaveStore` in the saves folder; the black-box runner, whose `save` and `load` are `SaveLoadBlackBoxTest`'s. |
| Later | The save header's plugin list and hashes (14.5); a save listing (`saves-listing.json`, the session layer); migrations, when a second format version exists. |

### For the D&D track, when it merges this

Superseded by section 40 (slice 32): a rule system's save code implements `SystemRecords` of `adapters/output/save`,
not `SystemJson`, and depends on no save format.

- **`DndJson : SystemJson<DndState, DndFrame, DndResume, DndEffect, DndEvent>`**, in the D&D file adapter's module
  beside its `SystemFiles`, one object: `system` is the D&D system's id; a `when` over each sealed class for its
  write, each case one `Kinded` name, and a `when (name)` for its read giving null for a name not its own.
- **What it reads will need more of `Fields`**: nested objects and lists of objects (a creature's sheet, the board),
  optional fields, text. `Fields` keeps those internal until a reader needs them: D13's save is that reader, and
  makes `fields`, `objects`, `valueOrNull`, `text` and `truth` public in the same change.
- **A field a later version adds is optional**: the save passes over keys it does not read, so a D&D field added
  after saves exist reads as its default when it is missing, never as a new format version.
- **Its golden save**: one save holding every kind of the system's, written and read back against a JSON text, as
  `EVERY_D6_KIND`, is what proves no two classes of a slot share a name.

### Slice 28, validator round

The validator (`/private/tmp/claude-501/s/881077021664/scratchpad/validator28/`: `findings.md`, `oracle/`,
`mutation/`) reported FAIL over `6446bbf..67b2aff`: a save that throws out of `LoadRun`, saves that load and then
throw when played again, a save file read through a link out of the saves, long names that throw out of `SaveRun`,
numbers read otherwise than the old engine and this section's own table, a package graph that a template could fool,
and a row of 14.4 out of step. Fixed after slice 30 (section 38), in a commit of its own.

1. **A run in no scene offers nothing** (`run.turn.pending`). A save whose start lost the event of entering its first
   scene (the goblin ambush's `log.0.events.2`, the haunted house's `log.0.events.4`) folded to a run with nothing
   stacked and no scene; `resume`'s check of each answer asked what it waited on, the scene was asked what it offers,
   and `offer`'s `checkNotNull` threw an `IllegalStateException` past `resume`'s catch of `IllegalArgumentException`.
   The root is `pending`: with nothing on top and nothing the system asks, it asks the scene only when the run stands
   in one, and otherwise waits on none, as its KDoc already said a run that has not settled may. Every check `resume`
   makes is then total over a log whose header is sound: the fold refuses with `IllegalArgumentException`s (caught,
   `Damaged`), and nothing else on its path throws (`Policy`, `Settle`, `Choice.result` and `GameSystem` throw only
   while playing). Such a save is now refused as `AnsweredUnasked` (its first answer was not asked), or, with no
   answer, as `Unsettled`. **Against the brief's "match the old engine where it loads"**: the old engine loads it, and
   so would hand back a run waiting on nothing; it is the same case as an answer naming a decision not waiting, which
   section 37 already refuses, and is recorded under `save-checked-against-its-log`. `ResumeNoSceneTest` (4: both
   packs refused, a start alone unsettled, a sound start taken up) and `LoadRunKeptLogTest`'s
   `a save whose start entered no scene is refused as answering what was not asked`.
2. **A replay is typed** (`run.log.Replayed`, `port.input.play.Replayed`). Saves whose inputs do not play again (an
   unoffered option `7`, option 1 carrying option 0's events, an answer without events, `spendLuck` carrying
   `takeTime`'s events) loaded as `Playing`, as the old engine loads them, and `replayed()` then threw. The brief
   preferred refusing them on load as damaged; **not taken**, because a run is taken up from what its log says
   happened, never played again (decision 8, and the rule that events carry outcomes so a rules change cannot rewrite
   history): refusing a save whose inputs no longer replay would refuse every save a rules change touches, and refusing
   only one whose replay throws still lets one load whose replay comes out elsewhere, after which an answer the folded
   run offers can be one the replayed run refuses, so `replayed()` would still throw. So it matches the old engine and
   loads them, and the replay says what it found: the domain's `replay` gives `Replayed.Played(state, log)` or
   `Replayed.Refused(reason)` with the answer's `Step.Refused`; `Session.replayed()` and `ReplayRun` give the
   application's `Replayed.Again(session)` or `Replayed.Refused(reason)`, shaped as `Answered`. A replay of inputs that
   do not begin with one start is still a caller's mistake, an `IllegalArgumentException`, which no session reaches:
   a started session's inputs begin with its start, and `resume` refuses a save whose log does not begin with one
   (`NoRunStart`) or starts again (`StartedTwice`) before a loaded session exists. The bot reads it (section 38): `Refused` in `reason.said`, with no `try`. `ReplayRefusedTest` (three
   refusals now compared whole), `LoadRunKeptLogTest`'s `a save answered with an option never offered loads and is
   refused when played again naming the option`, `FailingTest`.
3. **The save file's own real path** (`FileSaveStore.read`): a save that a link leads out of the saves is refused as
   the folder is, as the old storage's `assertRealPathInside(target)` refuses it; one that a link leads to inside the
   saves is read. Decision 10's claim of parity now holds. **Reading is typed** too, so nothing thrown by the disk
   reaches `LoadRun`'s caller: `SaveStore.read` gives `SaveStore.Read` (`Found(text)`, `Missing`, `NotRead(said)`),
   `FileSaveStore` turns any `IOException` of a read (a link out, a folder where the file is, a failing disk) into
   `NotRead` in its words, and `LoadRun` hands it on as `Restored.NotRead(said)`, opening no adventure.
   `FileSaveStoreLimitsTest`, `FileSaveStoreTest`, `LoadRunRefusedTest` (through `RefusingChest`).
4. **Saving is typed** (`port.input.save.Saved`: `Kept`, `NameTooLong`, `NotKept(said)`), given by `SaveStore.write`
   and handed on by `SaveRun`, so no exception reaches a driver. `FileSaveStore` refuses a name whose file name,
   `.json` and all, would pass 255 bytes (84 capitals, 42 accented letters, 28 CJK characters already do), as
   `NameTooLong`, before touching the disk, and turns any `IOException` of a write (a folder that a link leads out of
   the saves, a folder where the file would go, a failing disk) into `NotKept` in its words. **The encoding is kept,
   and long names refused rather than encoded to fit**: capitals and accents written as they are would share a file on
   file systems that tell names apart neither by case nor by how an accent is written (the default on macOS and
   Windows), which is what the encoding is for; a shorter encoding of every name would make none readable. Reading a
   name too long to keep is nothing saved. Recorded in `save-files-by-adventure`. `FileSaveStoreLimitsTest`,
   `FileSaveStoreTest`, `SaveRunTest` (the result handed on, through `RefusingChest`).
5. **Numbers as JSON writes them** (`JsonSaveFormat`, `Fields`). The JSON library takes any bare word as written
   (`tru`, `NaN`, `Infinity`, `0x1`, `Null`, `01`, `+1`, `1.`); every one in the text is now checked against JSON's
   grammar, walked without recursion, and any other is `Garbled`, as the old says it is not JSON (`scribbles` too,
   once `Malformed`). A whole number is read as a double, as the old engine reads every number, and taken when it
   comes out whole and lies no further from 0 than 2^53 - 1, where a double holds every whole number: `1.0` and `1e3`
   read as `1` and `1000`, as in the old engine, and d6's luck is bounded where the old engine bounds it (past it,
   `Malformed` where the old says the system state is invalid); a number the story counts is an `Int` besides
   (`story-number-bounds`). The format version is any whole number, told as the save writes it, so `2147483648`,
   `1e20` and `9223372036854775808` are `NewerFormat`, as in the old engine, and `1.0` is version 1; the system is the
   text the save writes, so `D6` and the empty name are `AnotherSystem`, as in the old engine
   (`SaveFlaw.NewerFormat`, `UnknownFormat` and `AnotherSystem` hold what the save writes, as text). Recorded: the
   version told as written (`save-refusal-words`), luck and its bound (`d6-number-bounds`), story numbers past `Int`
   in a save (`story-number-bounds`). `DamagedHeaderTest`, `DamagedLogTest`, `D6JsonTest`, `SaveFlawTest`.
6. **The package graph reads code, not text** (`PackageGraph`'s `Code`). A file is read as Kotlin's lexer reads it:
   comments as before; text in quotes, raw text (no escapes, closing on the last three of a run of quotes) and
   characters are dropped, but the code of each `${…}` template is read as code again, its own braces, text and
   templates counted, so a template holding a quote or a brace no longer flips what follows into a comment or into
   text, a name inside text is no reference (a string holding `import …usecase` is not refused), and a `package` in
   raw text before the declaration is not the file's. The validator's plant (`"${"\""}/*"` before a fully qualified
   use case) is refused. `PackageGraphTest.kt` (340 lines) is split by subject: `PackageGraphReadingTest` (14, how a
   file is read) and `PackageGraphTest` (10, the graph and its refusals).
7. **14.4**: the twins row says, as the `playsAs` row does, that 27's validator round built them.

Mutation, as before, in `slice30/clone` and `clone-b`, list `v28fix/gen.py` (`muts-a.json`, `muts-b.json`), the
follow-up `muts-c.json`, verdicts in the `.out` beside each: **61 mutants, 60 killed, 1 equivalent** (54 in the first
run). Lived and then killed by a test added for it: a story number past `Int` read as it wraps
(`fl-int-bound-dropped`, `DamagedLogTest`), and a template closed by a lambda's brace (`pg-no-brace-count`,
`pg-template-any-brace`, the template read after `run { "a" }`). Equivalent: `fl-double-first`, reading every number
as a double where the first reading took digits as a `Long`: below 2^53 the two agree, so the `Long` path was
dropped. The validator's three (`pg-no-char-quote`, `pg-raw-escapes`, `pg-strings-dropped`) are killed: a character
holding a quote and a raw text ending in a backslash now hide what follows when misread, since text is dropped, and
dropping a template's code loses its name. `w-scene-unguarded` (the run in no scene asked what it offers) is killed by
`ResumeNoSceneTest` and `LoadRunKeptLogTest`. The typed read, after: `v28fix/readmut.py`, **8 mutants, 8 killed**
(a read that fails handed on as nothing saved or without its words, an adventure opened for it, the read's catch, the
file's and the folder's real path unchecked, a missing folder taken as unreadable).

Kernel 219, story 211, run 259, application 127, adapters/output/content-yaml 169, adapters/output/save-json 55,
adapters/input/bot 33, fixtures/system-d6 22, fixtures/system-d6-files 75, tools/architecture 45.

## 38. Slice 30 in detail

New module `adapters/input/bot`, the first driving adapter: `bot`, the random bot. `RandomBot` tests an adventure
by playing runs of it through the application's use cases alone, `StartRun`, `AnswerDecision` and `ReplayRun`; each
run's seed comes from the `SeedSource` its `StartRun` was given, `NumberedSeeds` for the bot. To report where runs
stopped and what they entered, `Session` gains `standsIn`, `visited` and `scenes`, read from the story's state and,
through `Game.sceneIds`, from the new `Adventure.sceneIds`. Only the random bot is this slice: `--smart` (the system's
tactics), `--rests` and `--avoid-endings` are the D&D track's (milestone B, D30; 14.5), and the command line is 31's.

Oracles, in `/private/tmp/claude-501/s/881077021664/scratchpad/slice30/`, run with Node 26 over the old engine's
source:

- `oracle-bot.ts` (first look): `playRun` and `testAdventure` over both d6 packs, seeds `bot-0` to `bot-9`.
- `oracle-picks.ts` (`oracle-picks.out`): the old bot's own dice, `createDice(rngFromSeed(seed + ":bot"))`, drawing
  `below(n)` for a list of counts in turn: `bot-0` to `bot-2` over 3, 5, 2, 7; `bot-0` over 2, 5, 2, 7, over 1, 1, 1,
  over 1, 3, 3 and over 3, 3, 3; others. `PickingTest`'s expected answers are these draws.
- `oracle-bot2.ts` (`oracle-bot2.out`, recorded as `kotlin/testing/bot/d6.tsv`): `playRun` for each run and
  `testAdventure` for the report, over the goblin ambush and the haunted house as they ship (seeds `bot-0` to
  `bot-39` at a limit of 300; `bot-0` to `bot-9` at limits 0, 1 and 2; `night-0` to `night-9` at 300), and three
  small adventures written as the old bot's own tests write theirs: a dead end (`dead-end`), a scene that only leads
  back to itself (`loop`), and a start scene with no choices (`at-once`), `bot-0` on at a limit of 10. Each run's
  answers, outcome and last scene, and each report's endings, defeats, failures and unvisited scenes. 181 rows.

### What was built

```kotlin
// bot (adapters/input/bot, common)
class RandomBot(startRun: StartRun, answerDecision: AnswerDecision, replayRun: ReplayRun, limit: Int) {
    fun test(adventure: PluginId, runs: Int): Tested        // runs >= 1, limit >= 0
}
class NumberedSeeds(prefix: String) : SeedSource            // "$prefix-0", "$prefix-1", …
sealed interface Tested { class Reported(report: Report); class Refused(issues: List<Issue>) }
class Report(runs: List<BotRun>, scenes: List<Scene.Id>) {  // internal constructor
    val runs; val failures: List<BotRun>; val endings: Map<Scene.Id?, Int>; val defeats: Int; val unvisited: List<Scene.Id>
}
data class BotRun(seed: Seed, inputs: List<Input>, outcome: Outcome)   // internal constructor
sealed interface Outcome {
    val failed: Boolean
    sealed interface Played : Outcome { val scene: Scene.Id?; val visited: Set<Scene.Id> }
    data class Ended(reason: EndReason, scene, visited, replay: Replay) : Played   // an ending or a defeat
    { sealed interface Replay { Same; Diverged; Refused(said) } }
    data class DeadEnd(scene, visited) : Played
    data class TooLong(scene, visited) : Played
    data class Broke(said: String) : Outcome
}

// application.port.input.play
interface Session { …; val standsIn: Scene.Id?; val visited: Set<Scene.Id>; val scenes: List<Scene.Id> }
// story.adventure: Adventure.sceneIds; run.state: Game.sceneIds
```

How a run is played, as the old bot plays it:

1. `StartRun(adventure, no settings)`; the session's seed is the run's. The bot's dice are `SeededDice` from
   `RngState.fromSeed("$seed:bot")`, new for each run, so its picks never touch the run's own dice.
2. While a decision waits and fewer than `limit` have been answered: the option at `dice.below(options.size)` among
   the decision's options in the order offered, one draw a decision, a decision of one option too, answered through
   `AnswerDecision`.
3. Where it stopped: no end yet (a decision still waits) is `TooLong`; a dead end is `DeadEnd`; neither is played
   again. An ending or a defeat is played again through `ReplayRun`, and the session it gives compared whole with the
   bot's own: `Same`, `Diverged`, or `Refused` in the words of the answer refused (`Replayed.Refused`, in
   `Step.Refused.said`; before slice 28's validator round, the words of the `IllegalArgumentException` it threw).
4. An answer refused (`Answered.Refused`, in `Step.Refused.said`) or one the rules cannot play (an
   `IllegalArgumentException`, in its message) is `Broke`.
5. The report: failures are every run but an ending or a defeat that played the same; endings count the scene each
   played run stopped in, in the order first stopped in, none for a run stopped before any scene; defeats count every
   defeat, played the same again or not; unvisited are the adventure's scenes, in its order, that no played run
   entered. A run that broke counts for neither endings nor visits, as in the old bot, where it threw before either.

### Architecture changes

- New module `adapters/input/bot`, package `bot`, `api` on `application`. It reads `application.port.input.content`,
  `.play` and `application.port.output` (`SeedSource`, which `NumberedSeeds` implements), never `application.usecase`;
  `check` holds it to that. `domains` names it "The random bot"; class view `bot` (section 5.7 of `architecture.md`).
- `application.port.input.play`, `application.usecase` and `run.state` now read `story.scene` (`Scene.Id`).
- `fixtures/system-d6-files`' tests depend on the bot (a dashed arrow) and read `kotlin/testing/bot`.
- `architecture.md`: the bot built in sections 1 to 4 and 6, its package table in 3.6, section 5.7; the module graph's
  solid arrows are twenty-three.

### Where the plan and the old engine disagreed or the plan was open, and what was decided

1. **The scenes are `Session`'s, not `Table`'s.** The plan names `Table.scenes`, but the bot holds only the sessions
   `StartRun` gives, never a `Table`, so a `Table.scenes` would have no reader. `Session.scenes` is the adventure's
   scenes in its order (a `List`, since the old report lists the unvisited in the adventure's order; `ReportTest`
   reverses and drops it). `Session.scene` was already the scene's text, so its id is `standsIn`. `visited` is a
   `Set`: only membership is read.
2. **The bot reads the kernel's dice.** A driving adapter reads the application's ports alone, and the types they are
   written in; the bot also builds `SeededDice` from `RngState.fromSeed`, its own dice, which no port gives and which
   must draw as the run's dice draw (the old bot's are the engine's `createDice(rngFromSeed(…))`). A second sfc32 in
   the adapter would be the same code twice. Recorded here and in `architecture.md` 3.6 as the one exception.
3. **Picking**: the old bot draws among the options left after three filters: `rest:` options (it never rests
   unless asked), the scene's actions from the sheet, and hidden options of a tactical decision. None can occur in
   Kotlin yet: the story has no rests or scene actions (S10, D22, D23) and `Option` no `hidden` (14.5), and d6 has
   none. They change the count handed to `below`, so they are draw-order behaviour: the D&D notes below carry them.
4. **The old "has no options" error** cannot happen: a `Decision` holds at least one option.
5. **Seeds.** `NumberedSeeds` is handed to `StartRunService` by whoever wires the bot (31), which must give each
   adventure a fresh one: the old bot numbers each adventure's runs from `-0`. Its prefix has no default; the old
   command line's `bot`, and its empty `--seed-prefix=` read as `bot`, are 31's. A seed is taken only once the
   adventure opens (slice 22), so the bot's seeds are the old bot's run for run.
6. **An adventure that cannot be opened** has no counterpart in the old bot, which is handed a run already loaded:
   `Tested.Refused(issues)`, the first refusal's, and no report.
7. **Every run is started before any is played.** The seeds are taken in the same order, so nothing differs unless a
   start throws, which escapes (below).
8. **No setting is chosen.** d6 declares none, and the old bot's `--difficulty` is the D&D track's to bring with
   31's command line; `StartRun` takes the settings, so adding them is a parameter.
9. **A run still waiting is too long whether or not the story ended**: a session waits on a decision only while its
   story goes on, so `TooLong` is "no end", which is the old `pending || ended === null`.
10. **The words of a failure** (`deadEnd at scene …`, `tooLong at scene …`, `Replay diverged`) are the command line's
    to print (31); the domain gives the outcome typed. `BotRuns.kt` in the tests writes them for the comparison.
11. **A defeat is shown with fakes only**: d6 never defeats the party, so no recorded run ends in defeat.

### Deliberate differences from the old engine

None reaches a black-box screen, so `differences.json` and `blackbox.md` are unchanged.

- **What is caught.** The old bot turns anything thrown while a run is played or played again into a failure in its
  message. This one catches `IllegalArgumentException` only, from an answer, the rules refusing (the convention
  `Game.resume` keeps); anything else is a fault and escapes. A replay throws nothing since slice 28's validator
  round: an answer it refuses is `Replayed.Refused`, and anything thrown while a run is played again escapes. A
  start that throws escapes too: its seed is `StartRun`'s, so the bot could not name the run.
- **A run that broke keeps what was put in before it broke**, where the old one reports no inputs (they were set only
  once `playRun` returned): the seed and those inputs reproduce the break.
- **A bot plays at least one run and answers no fewer than none** (`require`); the old one reports nothing played and
  every scene unvisited for zero runs.
- **Endings are kept in the order a run first stopped in a scene.** The old report is a JavaScript object, which puts
  a scene whose slug is a whole number (`10`) before the rest; no shipped scene is one.

### Rule 5: readers

| Member | Reader in main code | Behaviour test |
|---|---|---|
| `Adventure.sceneIds` | `Game.sceneIds` | `AdventureScenesTest` |
| `Game.sceneIds` | `BoundSession.scenes` | `GameScenesTest` |
| `Session.standsIn`, `visited`, `scenes` | `RandomBot` | `SessionScenesTest`, `StoppingTest`, `RandomBotOnD6Test` |
| `RandomBot`, `test`, `limit` | the composition root (31) | every test of the module, `RandomBotOnD6Test` |
| `NumberedSeeds` | the composition root (31), handed to `StartRunService` | `NumberedSeedsTest`, `TestingAnAdventureTest` |
| `Tested` and its two | the composition root (31) | `TestingAnAdventureTest` |
| `Report` and its five | the composition root (31), which prints them | `ReportTest`, `RandomBotOnD6Test` |
| `BotRun`, `Outcome` and its parts, `failed` | `Report`; the composition root (31) | `StoppingTest`, `FailingTest`, `OutcomeTest` |

### Tests

| File | Tests |
|---|---|
| `NumberedSeedsTest` | numbered from 0 after the prefix and a dash; another prefix numbers its own from 0; an empty prefix gives `-0`, never an empty seed |
| `PickingTest` | a line of forks of 3, 5, 2 and 7 options answered for `bot-0` to `bot-2` as the old bot's dice draw; the same forks offered reversed and rotated; one option fewer changes the draw; a decision of one option still draws (`oracle-picks.out`) |
| `StoppingTest` | the ending, played again the same; too long at a limit one short of the ending, at a limit of none, and on a loop; a story that ends at its start ends at any limit; a defeat ends and is played again; a dead end is not played again (a replay that would be refused shows it) |
| `FailingTest` | played again elsewhere: diverged; played again refused, in its words; anything thrown by the replay escapes; an answer refused breaks the run with the inputs before it; an answer the rules cannot play, in its words and in none; anything else thrown by an answer escapes |
| `OutcomeTest` | a dead end is no way for a run to end; only an ending or a defeat played the same did not fail |
| `ReportTest` | failures in the order played (as played, reversed, two dropped); endings counted in the order first stopped in, none for a run before any scene (three orders); defeats, played the same or not; the unvisited in the adventure's order (as listed, reversed, one dropped); unvisited until a run enters, a broken run entering none |
| `TestingAnAdventureTest` | each run from the next seed, the adventure asked for, no setting; a scene no way leads to unvisited after every run; a refused adventure's issues as told (reversed, dropped); the limit and the runs refused below their least |
| `AdventureScenesTest`, `GameScenesTest`, `SessionScenesTest` | the scenes in the adventure's order (as listed, reversed, reordered, one dropped); where a run stands and what it entered: in fog, a scene come back to, an ended run |
| `RandomBotOnD6Test` | every recorded row of `kotlin/testing/bot/d6.tsv`: each run's answers, outcome and last scene, and each report, for the goblin ambush and the haunted house (seeds `bot-0` to `bot-39` at 300; `bot-0` to `bot-9` at 0, 1 and 2; `night-0` to `night-9`), the dead end, the loop, and an adventure that ends at its start; and that the recording holds every group |

The fakes, each in its own file: a `Walk` is a `Session` along a made-up `Trail` of forks and ends; `OpensTrail` and
`OpensNothing` are `StartRun`s; `Answering`, `AnswersRefused` and `AnswersThrowing` are `AnswerDecision`s;
`ReplaysTheSame`, `ReplaysElsewhere`, `ReplaysRefused` and `ReplaysThrowing` are `ReplayRun`s.

**The fidelity, on d6**: for every seed recorded, the Kotlin bot's answers, the outcome (ended, stuck: dead end or
too long, failed) and the scene it stopped in are the old bot's, and so is each report: endings in the same order,
defeats, failures with their words, unvisited scenes. The seeds line up because the run's dice and the bot's are the
same generator seeded the same way (`$seed:play`, `$seed:bot`), and the play dice's rolls were already the old
engine's (slices 17 to 21, 27). No run of d6 is a defeat, breaks, or fails its replay: those outcomes are the fakes'.

Kernel 219, story 211 (210), run 255 (254), application 121 (117), adapters/output/content-yaml 169,
adapters/output/save-json 43, adapters/input/bot 34 (new), fixtures/system-d6 22, fixtures/system-d6-files 72 (66),
tools/architecture 38. Test files are under 145 lines. After slice 28's validator round (section 37) the bot has 33:
a replay refused without words cannot happen once a refusal is a `Step.Refused`.

### Mutation pass

One mutant at a time in two copies of the worktree under the scratchpad (`slice30/clone`, `clone-b`), never in the
worktree, `nice -n 15 gtimeout 10m` each: the bot's `jvmTest` and `RandomBotOnD6Test`, with the story's, the run's and
the application's `jvmTest` for the scenes. Runner `mut.py`, list `gen.py` (`muts-a.json`, `muts-b.json`), verdicts
with the killing tests in `muts-a.out` and `muts-b.out`; `muts-c` for `D6Files`.

**69 mutants: 68 killed, 1 equivalent.** All 68 were killed in the first run.

- `RandomBot` 30: the dice seeded without `:bot`, or with the run's own `:play`; one dice shared by every run; the
  option drawn from the end, the first always, or by `roll`; the limit one more or one less; every exception caught,
  for an answer or a replay; the words of a refusal or a throw dropped, or `null` written for none; a broken run's
  inputs dropped; a dead end read as too long and the reverse; the replay's comparison inverted or skipped; the runs'
  and the limit's least moved; no scenes for the report; the outcome read off the start, or the start's inputs kept;
  a setting chosen; another adventure started; the refusal's issues dropped. Killed by `PickingTest`, `StoppingTest`,
  `FailingTest`, `TestingAnAdventureTest` and `RandomBotOnD6Test`.
- `Report` 14: the failures inverted, reversed or all; endings reversed, of endings only, of fine runs only, without
  none; defeats of any end, or of those played the same only; unvisited all, inverted, of fine runs only, of the
  scenes stood in only, sorted. Killed by `ReportTest` and `RandomBotOnD6Test`.
- `Outcome` 6: the dead end let in as an end; `failed` for a refused replay, for any replay, for a dead end, too long
  and broke. Killed by `OutcomeTest` and `RandomBotOnD6Test`.
- `NumberedSeeds` 4: from 1, no dash, no count, the prefix ignored. Killed by `NumberedSeedsTest`.
- `BoundSession` 7, `Game` 3, `Adventure` 4: where the run stands none or the first scene visited; the visits none,
  the scene stood in only, those visited twice; the scenes none or those visited; the adventure's scenes reversed,
  none, the first or the last dropped, sorted. Killed by `SessionScenesTest`, `GameScenesTest`,
  `AdventureScenesTest`.
- **Lived, equivalent**: `d-plays-as-id`, `D6Files` reading `playsAs` as a content id again: a `playsAs` reaches
  `D6Files` only filled, which the content reader has found by that name, or as no text, which both refuse alike
  (slice 27's validator round).

Not mutated: `Session` (an interface), `BotRun` and `Tested` (data with nothing to get wrong but what the tests
above compare), and the test fixtures.

### Owed to later slices

| Slice | What |
|---|---|
| 31 | The command line and its `main`: for each adventure (all listed, or the one named), a `RandomBot` over `StartRunService(content, NumberedSeeds(prefix))` with a fresh `NumberedSeeds` for each adventure, `AnswerDecisionService` and `ReplayRunService`; runs 500 unless given, a limit of 5,000 decisions, `--seed-prefix=<prefix>`, `bot` when none or empty. It prints, as the old one: `<adventure>: <runs> runs`, `Final scenes: {"scene":count,…}` (none as `none`), `Party defeats: <n>`, `Unvisited scenes: a, b` or `none`, `Failures: <n>`, then at most five failures, `<seed>: <problem>` with `Inputs: <json>`, the problem `deadEnd at scene <id>`, `tooLong at scene <id>`, `Replay diverged`, or the words said; exit code 1 when any run failed. A refused adventure prints its issues. Section 31's test "the bot plays the packs to an ending" is `RandomBotOnD6Test`'s. |
| Later | `--difficulty` (a setting chosen for every run; d6 has none), `--check` and its defeat bands, `--smart`, `--rests`, `--avoid-endings`: the D&D track's (D30). |

### For the D&D track, when it merges this

- **The smart bot answers a tactical decision with the system's policy**: `decidePolicy(decision, state, the bot's
  dice, content)`, with the bot's own dice, so its tactics draw where the random picks would. The bot calls use cases
  only, so it needs a use case or a `Session` member that answers "what would the system play here", and whether a
  decision is tactical (the old `system.tactical(pending)`).
- **What the random bot leaves out of the draw**: the old bot draws among the options left once it drops rest options
  (`rest:`), the scene's actions on a scene's decision (the sheet's potions and gear), and a tactical decision's
  hidden options. Each changes the count handed to `below`, so each is draw-order behaviour, and the session must say
  which options they are, typed, not by an id's prefix (`Option.hidden`, rests and scene actions are 14.5's, S10,
  D22, D23). With `--rests` the bot takes the last rest offered, before any draw.
- **`--avoid-endings`** drops the choices that `wouldEnd` says surely end the adventure while another is left, on a
  scene's decision visited at most 20 times; trying a choice sees the dice the real one would. It needs the
  `wouldEnd` reading the UI's `endsEarly` member brings (14.4).
- **A defeat** is counted by the report and never reached by d6: the D&D bot runs are its first real readers.

## 39. Slice 31 in detail

Milestone A: the engine wired and played with no screen. Two new modules. `adapters/input/blackbox`, the second
driving adapter, speaks the black-box contract (`blackbox.md`) through the application's use cases; `app/headless` is
the composition root, the one place that names the use cases, the adapters and a rule system together, and installs
d6. Its `main` runs the random bot's command line, `BotCommandLine` in `adapters/input/bot`; its tests are the
black-box runner. No text `play` entry: it stays in Later (14.5).

Oracles, in `/private/tmp/claude-501/s/881077021664/scratchpad/slice31/`, run with Node 26 over the old engine's
source:

- `oracle-trim.ts` (`oracle-trim.out`): what the old driver's label match drops around a text (`ref.trim()`) and how
  it lowers case: every space separator, tab, line end, U+2028, U+2029 and the byte order mark are dropped; U+001C,
  U+0085, U+180E and U+200B are kept; a final capital sigma lowers to `ς`, a dotted capital I to `i` and U+0307.
- `oracle-case.ts` (`oracle-case.out`): the same rows played through the old driver against a pass labelled each way.
- `oracle-botcli.ts` (`oracle-botcli.out`): the old command line (`app/cli/bot.ts`) over the d6 packs: `40`,
  `10 goblin-ambush --seed-prefix=night`, `7 haunted-house --seed-prefix=`, an unknown adventure, two prefixes, and
  `1 goblin-ambush`, each line of its output and its exit code.
- `oracle-botfail.ts` (`oracle-botfail.out`): its report of failures, from a dead end: at most five on the error
  stream, each `  <seed>: <problem>` and `    Inputs: <json>`, exit code 1.
- `npm run blackbox:check` at `022530a`: 36 cases, 308 screens, no drift (`blackbox-check.out`), so the corpus the
  runner reads is what the old game shows today.

### What was built

```kotlin
// blackbox (adapters/input/blackbox, common)
class BlackBox(startRun: (Seed) -> StartRun, answerDecision: AnswerDecision, saveRun: SaveRun, loadRun: LoadRun) {
    fun play(command: Command): Played
}
sealed interface Command { Start(adventure, seed: String, settings: Map<String, String>); Choose(pick: Pick);
    Act(ids: List<String>) /* at least one */; Save(name); Load(name); Restart(seed: String); ListSaves; Delete(name) }
sealed interface Pick { Place(number: Double); Text(text: String) }
data class Screen(scene: String?, told: List<String>, decision: String?, actor: ActorId?, prompt: String?,
    choices: List<Option>, ended: EndReason?)
enum class Refusal { NotAChoice, Ambiguous, NoSuchSave }
sealed interface Played { Shown(screen, refused: Refusal?); Stopped(said: String); Owed(command: Command) }

// bot (adapters/input/bot, common)
class BotCommandLine(listAdventures, startRun: (prefix: String) -> StartRun, answerDecision, replayRun) {
    fun run(args: List<String>, out: (String) -> Unit, err: (String) -> Unit): Int    // 0, 1, or 2 for refused args
}

// headless (app/headless, JVM)
fun <S, C, N, F, E, P, V, R, T> installed(storage, roots, system: GameSystem<S, C, N, F, E, P, V, R>,
    files: SystemFiles<T>, story: StoryFiles<E, P, C, N>, json: SystemJson<S, F, R, E, V>): ContentSource
fun d6Adventures(storage: Path, roots: List<String>): ContentSource   // installed(…, D6System, D6Files, D6Files, D6Json)
const val D6_PACKS = "tests/fixtures"
fun blackBox(content: ContentSource, saves: Path): BlackBox
fun botCommandLine(content: ContentSource): BotCommandLine
fun main(args: Array<String>)                                         // ./gradlew :reroll-app:headless:bot --args="…"
```

How the black box plays a command, as the old driver and its recorder do:

1. `Start`: the seed is read with `Seed.parse` (an empty one starts no run); a setting or a choice left blank is no
   choice; the run starts through the `StartRun` its wiring gives for that seed. The screen tells the start's text.
2. `Choose` by `Place`: the choice at that place counted from 1, compared as a number, so `1.5`, `0` and one past the
   last are no choice. By `Text`: the choice whose id it is, exactly; else every choice whose label equals the text
   with spaces and line ends dropped around it (`oracle-trim.out`), compared in lower case. None is `NotAChoice`, two
   are `Ambiguous`, one is answered through `AnswerDecision`.
3. `Act`: each id answered in turn, by id only, each against the screen as it stands at its turn. An id not on screen
   keeps the answers before it and shows what they told, with `NotAChoice`.
4. `Save` through `SaveRun`, showing the run as it stands and telling nothing; `Load` through `LoadRun` under the
   adventure being played, showing the run where it was saved, telling nothing (the session loaded tells nothing);
   no such save is `NoSuchSave`, the run left where it stood.
5. `Restart`: a start from the new seed with the first start's settings.
6. A refusal leaves the run where it stood and tells nothing. `ListSaves` and `Delete` are `Owed`.
7. What the contract has no refusal for (no run started, a start the content refuses, an answer on screen the run
   refuses, a save the store cannot keep, a load it cannot read or take up) is `Stopped`, in the application's words.

The bot's command line plays `[runs] [adventure] [--seed-prefix=<prefix>]` as the old one: 500 runs unless given, a
limit of 5,000 decisions, each adventure `ListAdventures` lists (or the one named) with a fresh `NumberedSeeds`, its
prefix the first `--seed-prefix=`, `bot` for none or an empty one; the report in the old words, the endings written as
a JSON object; at most five failures on the error stream; exit code 1 when a run failed or an adventure cannot be
opened.

### Architecture changes

- New module `adapters/input/blackbox`, package `blackbox`, `api` on `application` (on `application/port` since the
  validator round below); it reads the application's ports
  alone, which `check` holds it to. `domains` names it "The black box: a case's commands played"; class view
  `black box` (section 5.8 of `architecture.md`).
- New module `app/headless`, package `headless`, layer "Apps": `implementation` on `application` (`application/usecase`
  since the validator round below), both file adapters,
  both drivers and `fixtures/system-d6-files`. KMP with `jvm()` only, so the package graph reads its `jvmMain`. A
  `JavaExec` task `bot` runs its `main` from the repository's root, where the d6 packs are.
- `adapters/input/bot` gains `BotCommandLine` and an `implementation` on kotlinx-serialization-json (in the catalog
  already), for the endings it writes.
- `YamlContentSource` checks its roots when it is built: `checkRoots`, shared with `scanPlugins` (14.4, the wiring row).
- `fixtures/system-d6-files` loses `BlackBoxTest`, `SaveLoadBlackBoxTest`, `Recorded.kt` and its snakeyaml test
  dependency: the runner replaces them.
- `tools/architecture`: a package that shows no class (`headless`: functions and one private class) gets a line that
  says so, since an empty class diagram does not render. Removed in the validator round below: `headless` shows
  `NumberedSeeds` since slice 30's, and no package reaches it.
- `architecture.md`: both modules built in sections 2 to 4 and 4.1, their package tables in 3.6, section 5.8; the
  module graph's solid arrows are thirty-six; the gap on `app/headless`'s dependencies settled (section 8).

### Where the plan was open or the old engine disagreed, and what was decided

1. **Two modules, not one.** The plan names only `app/headless`. The black box is a driving adapter beside the bot,
   held to the ports by `check`, which a module under `app/` is not; the composition root wires it. The runner is a
   JVM test of `app/headless`, as `architecture.md` section 2 draws it, so no `main` replays cases.
2. **The composition root is a harness.** `app/headless` installs d6, a test rule system, so its main code depends on
   `fixtures/system-d6-files`. It never ships; `app/desktop` will not depend on a fixture. `installed` is the generic
   line the desktop app reuses with D&D's seams.
3. **A case is read in the tests only**, with snakeyaml (JSON is YAML), so main code reads no JSON outside the save
   format and writes none outside it and the bot's report.
4. **`restart` is played through `StartRun`**, a start from the new seed with the start's settings, where `blackbox.md`
   gave it to the session layer. It needs nothing the session layer brings, and the d6 `restart` case passes whole.
5. **`saves` and `delete` are `Played.Owed`**, typed, so a case that holds one cannot pass by accident. The session
   layer (14.5) owes them; `saves-listing` is compared whole since the validator round, its owed steps as owed and
   the load after them as it plays while `delete` is owed.
6. **The seed is the case's.** `BlackBox` takes a `(Seed) -> StartRun`: the composition root builds a `StartRunService`
   with a `SeedSource` that gives that seed, so a case's seed reaches the run without `StartRun` taking seed text.
7. **An answer on screen that the run refuses** is `Stopped`, not `notAChoice`: the old recorder threw there, and no
   case reaches it.
8. **`differences.json` tolerates nothing**, so the runner has no tolerance code and compares every step whole.
9. **The roots are checked when the source is built**, so a wrong root fails the wiring before any scan. The tables'
   map stays unsynchronized: one thread opens adventures here; the UI decides (14.4).
10. **The plan's tests**: "the bot plays the packs to an ending" is `RandomBotOnD6Test` (slice 30) and `BotOnD6Test`;
    "every `DiceRolled` equals the old engine's" is `DiceRolledOnD6Test` since the validator round, read from what each
    run would save (`Session.saved`); "a run saved in the middle, loaded and played on" is `SavedMidRunTest`.

### Deliberate differences from the old engine

None reaches a black-box screen, so `differences.json` is unchanged but for the black box's start in
`blank-setting-choice`. The bot's command line is not a screen:

- It refuses `--smart`, `--rests`, `--avoid-endings`, `--check` and `--difficulty=…` as the D&D bot's, and any option
  it does not know, with exit code 2; the old one ignores options it does not know.
- It refuses runs that are not a whole number from 1 to 2147483647, exit code 2; the old one plays `NaN` runs as none,
  `0` as none, `1.5` as two, and any number past an Int (`2147483648`, `1e10`) as that many, which no run of the bot
  finishes. A whole number is read however it may be written, as the old one reads it (`1e2`, `0x10`, `3.0`, ` 3`;
  the validator round).
- A failure's start input is written `{"kind":"start"}`: the bot chooses no setting, so there is none to write.

### Rule 5: readers

| Member | Reader in main code | Behaviour test |
|---|---|---|
| `BlackBox`, `Command` and its cases, `Pick`, `Played`, `Screen`, `Refusal` | the runner reads them through `blackBox`; `app/headless` | `ChoosingByPlaceTest`, `ChoosingByNameTest`, `ChoosingByLabelTest`, `ActingTest`, `StartingTest`, `SavingTest`, `BlackBoxCorpusTest` |
| `BotCommandLine` | `main` | `CommandLineArgumentsTest`, `CommandLineReportTest`, `BotOnD6Test` |
| `installed`, `d6Adventures`, `D6_PACKS` | `main`, `blackBox`'s callers | `BlackBoxCorpusTest`, `BotOnD6Test`, `SavedMidRunTest` |
| `blackBox`, `botCommandLine` | `main` (the bot's); the runner | `BlackBoxCorpusTest`, `BotOnD6Test` |
| `checkRoots` | `scanPlugins`, `YamlContentSource` | `SourceRootsTest`, the scan's root tests |

### Tests

| File | Tests |
|---|---|
| `ChoosingByPlaceTest` | the first and the last place; a place names the choice there in the order offered (as offered, reversed, reordered); before the first, after the last and between two are no choice; a refusal leaves the run where it stood; none after the ending; a choice the run refuses stops the case in its words |
| `CommandTest` | an act's ids and a start's settings kept when what they were read from changes; an act of no id refused |
| `ChoosingByNameTest` | by id; by label in any case; an id before a label; an id only as written; no choice; two labels alike ambiguous, either id names its own; none after the ending |
| `ChoosingByLabelTest` | the oracle's rows: what is dropped around a text and what is kept; a label with spaces around it no text names; the final sigma; the dotted capital I |
| `ActingTest` | what each answer told in turn, in two orders; an id not on screen keeps the answers before it; play goes on from there; a first id not on screen changes nothing; ids only, never labels or places; an answer the run refuses stops the act where it got to |
| `StartingTest` | the start's screen; the case's seed and the settings chosen; a blank setting or choice is none; an empty seed; an adventure refused with each issue; nothing before a start; a restart, its seed and the start's settings, an empty one keeping the run |
| `SavingTest` | a save shows the run and tells nothing, under its adventure; a load shows the run and what it told when taken up; play on; no such save; a save not kept, a load not taken up; listing and deleting owed |
| `CommandLineArgumentsTest` | 500 runs by default; runs refused; every adventure in the order listed, a failure in any; the one named, one not listed; the first prefix, an empty one; the D&D options and unknown ones refused |
| `CommandLineReportTest` | a report with no failure; the unvisited one after another and endings before any scene as none; dead ends, five at most with their inputs; defeats and visits; too long at the scene it stood in; played again elsewhere or refused; an answer refused; an adventure refused |
| `SourceRootsTest` | `../x`, `/tmp` and the empty root refused when the source is built; `plugins` and `./plugins` read |
| `DocsTest` | a package that shows no class says so; one that shows a class draws it (both removed in the validator round below, with the line) |
| `BlackBoxCorpusTest` | the d6 cases kept are the corpus's; 11 and 6 marked `A`; every goblin-ambush and haunted-house `A` case shows its recorded screens and refusals; `restart` whole; `saves-listing` to its first `saves`, then owed (the validator round below reads the cases and milestones from the corpus and plays `saves-listing` whole) |
| `BotOnD6Test` | `40`, `10 goblin-ambush --seed-prefix=night`, `7 haunted-house --seed-prefix=`, `1 goblin-ambush`, line for line as `oracle-botcli.out` |
| `SavedMidRunTest` | a goblin ambush saved while d6 waits on its cost decision, loaded and played on, ends in the session that never stopped |

The fakes, each in its own file: `Visit` is a `Session` over made-up `Lands` (`theGate`, `theCamp`, `theHut`, a pass
labelled as asked); `Opening` and `Closed` are `StartRun`s; `Answering` and `AnsweringOnce` are `AnswerDecision`s;
`Keeping` and `Saving` are `SaveRun`s; `Fetching` and `Loading` are `LoadRun`s; `Shelf` is a `ListAdventures`;
`OpensTrails` a `StartRun` over the bot's trails; `OneSeed` a `SeedSource`.

**The black-box result, milestone A.** Every d6 case played through `BlackBox` over the d6 packs as they ship, a fresh
folder of saves each, compared step by step with what it recorded (the core screen, the refusal):

| Case | Milestone | Result |
|---|---|---|
| goblin-ambush: `bot-0`, `bot-1`, `bot-3`, `bot-4`, `answer-by-number`, `answer-by-id`, `answer-by-label`, `not-a-choice`, `act`, `act-partly-refused`, `save-load` | A | all 11 pass, every screen |
| haunted-house: `bot-0`, `bot-2`, `bot-3`, `bot-5`, `answer-by-label`, `save-load` | A | all 6 pass, every screen |
| goblin-ambush `restart` | gate | passes whole |
| goblin-ambush `saves-listing` | gate | its first four steps pass; the fifth to seventh, `saves`, `delete` and `saves`, are owed to the session layer; the eighth, `load first`, takes the first save up where the old game found none, since `delete` is owed; the ninth and tenth pass (validator round) |

**Milestone A is reached**: all 17 d6 cases marked `A` show their recorded core screens and refusals, and the bot,
wired in `app/headless`, reports the d6 packs as the old bot does.

Kernel 219, story 211, run 259, application 127, adapters/output/content-yaml 171 (169), adapters/output/save-json 55,
adapters/input/bot 51 (33), adapters/input/blackbox 47 (new), fixtures/system-d6 22, fixtures/system-d6-files 71 (75:
its black-box tests moved to the runner), app/headless 11 (new), tools/architecture 47 (45). Test files are under 160
lines.

### Mutation pass

One mutant at a time in two copies of the worktree under the scratchpad (`slice31/clone`, `clone-b`), never in the
worktree, `nice -n 15 gtimeout 10m` each: the black box's and the bot's `jvmTest` with `app/headless`'s, the YAML
adapter's for the roots, `tools/architecture`'s for the pages. Runner `mut.py`, list `gen.py` (`muts-a.json`,
`muts-b.json`), verdicts with the killing tests in `muts-a.out`, `muts-b.out` and, after the gaps were closed,
`muts-re.out`.

**93 mutants: 93 killed**, 86 in the first run; 6 lived and 1 did not compile (written again, killed).

- `BlackBox` 45: a place counted from 0 or read as a whole number; ids ignored, or labels matched with them; the text
  not trimmed, trimmed as Kotlin trims, without space separators, the byte order mark or the vertical tab, at its
  start only; labels in their own case or trimmed too; two labels answered as one; none read as ambiguous; an answer
  told nothing; an act telling only its last, refused from its start, telling nothing, matching labels, forgetting
  where it stopped, cut short; a save telling, a name too long or not kept shown; a load telling nothing, keeping the
  old run, no such save stopped, not read shown, its words dropped; a restart without settings, from the old seed;
  the owed commands stopped; an empty seed played; a start telling nothing, without settings; a blank choice or
  setting kept; the run not kept; the screen without actor, end, or with its choices reversed. Killed by
  `ChoosingByPlaceTest`, `ChoosingByNameTest`, `ChoosingByLabelTest`, `ActingTest`, `StartingTest`, `SavingTest`
  and `BlackBoxCorpusTest`.
- `Command` 3: an act's ids and a start's settings kept as the caller's collection, an empty act let in. Killed by
  `CommandTest`.
- `BotCommandLine` 35: the default runs, the limit and the five failures moved; the prefix's default, an empty one
  kept, the last one taken; options unchecked or refused with 1; runs from 0 or 2, refused with 1; the adventure named
  ignored; one `NumberedSeeds` for every adventure; the exit code of the last adventure only; a refused adventure
  silent or 0; `null` for none; the unvisited joined without a space or empty; failures on the output, reversed,
  counted as told; defeats none; exit 0 always; the start and answer written otherwise; the words of a dead end, too
  long, a divergence, a refused replay, a break; `--rests` unknown; `--difficulty` exact; the inputs' indent. Killed
  by `CommandLineArgumentsTest`, `CommandLineReportTest` and `BotOnD6Test`.
- `app/headless` 4: every case from one seed; the saves read from another folder; the bot's seeds fixed; the packs'
  root moved. Killed by `BlackBoxCorpusTest` and `BotOnD6Test`.
- The roots 3: not checked by the source, nor by the scan, the empty one let in. Killed by `SourceRootsTest` and
  `ScanRootsTest`.
- `Docs` 2: a diagram always or never. Killed by `DocsTest` and `GeneratedDocsTest`.

The six that lived, and the tests that now kill them: an answer on screen the run refuses shown as `notAChoice`
(`ChoosingByPlaceTest`, `a choice on screen that the run refuses stops the case in the runs words`); an act's ids and
a start's settings kept as the caller's, an empty act let in (`CommandTest`); the endings' none written `null`, the
unvisited joined by a bare comma (`CommandLineReportTest`, `the scenes no run entered are told one after another and
the runs that ended before any scene as none`, over a walk whose first place is no scene).

Not mutated: `Played`, `Pick`, `Screen` and `Refusal` (data the tests above compare whole), `Installed.kt`'s one
line (every test of `app/headless` reads through it), `main` (it hands `botCommandLine` the packs and the streams;
run by hand: `./gradlew :reroll-app:headless:bot --args="40 goblin-ambush --seed-prefix=night"` prints the report and exits
0, `--smart` is refused).

### What earlier slices owed to 31, settled

| Owed by | What | Settled |
|---|---|---|
| 29, 30 (the black-box adapter's rows) | reading a case's seed and settings as text, a choice by number, id or label, `told`, `save`, `load`, `noSuchSave`, a fresh store each case | `BlackBox`; `blackBox` gives each case a fresh folder |
| 35 | the line that wires a `YamlContentSource`, one object for both systems, roots checked when built | `installed`, `d6Adventures`, `checkRoots` |
| 36, 37 | the runner and adapter that resolve every command where `BlackBoxTest` and `SaveLoadBlackBoxTest` resolved one option a command; `JsonSaveFormat(D6Json)` and a `FileSaveStore` wired | `BlackBoxCorpusTest`; both old tests removed |
| 38 | the command line and its `main`, its words, its prefix, a fresh `NumberedSeeds` each adventure | `BotCommandLine`, `main`, `BotOnD6Test` |

### Owed to later slices

| Slice | What |
|---|---|
| Later (session layer, 14.5) | `saves` and `delete`, `Played.Owed` then: built in section 52, and `saves-listing` passes whole. |
| D30 | The D&D `goblin-ambush` cases (milestone B) through the same runner, with D&D installed by `installed` and its seams; the bot's `--smart`, `--rests`, `--avoid-endings`, `--difficulty` and `--check`. |
| the UI (`app/desktop`) | A composition root of its own, `installed` with D&D's seams, no fixture; whether the tables' map is synchronized. |

### For the D&D track, when it merges this

The save part of the first point is superseded by section 40 (slice 32): `installed` takes `records: SystemRecords`,
D&D's `DndRecords` in `adapters/output/dnd-files`, not a `SystemJson`.

- **Wiring D&D the same way** is one line: `installed(storage, roots, DndSystem, dndFiles, dndStory, dndJson)`, where
  `dndFiles` is D&D's `SystemFiles` (D29), `dndStory` its `StoryFiles` and `dndJson` its `SystemJson`, not planned
  yet. The compiler infers the eight types; nothing else changes in `blackBox` or `botCommandLine`.
- **The D&D black-box cases** need the D&D packs read from `plugins/` (`blackbox.md` 2, step 1), a second content source
  or a list of roots, and the screen's fields the core screen does not hold yet (`shown`, the map) when the gate comes.
- **The command line's D&D options** are refused today with words that name them as the D&D bot's. `--difficulty`
  becomes a setting chosen for every run (`StartRun` takes the settings); `--smart`, `--rests` and `--avoid-endings`
  need the use cases noted in section 38; `--check` needs the defeat bands of the old command line.
- **`act` and the map**: an act answers by id only, so a map move is the ids the board sends, as the recorded D&D
  `act` case does.
- **An answer the rules cannot play** is `Step.Refused.Unplayable` in their words (slice 30's validator round, below):
  where D&D's rules `require` an answer they are handed, a damaged save's option reaches them only from a loaded
  run, and the player is told, not thrown at. Only the decision's answering (`Resume.answered`) is read so since
  slice 31's validator round: an `IllegalArgumentException` while the run then settles is a fault and escapes. So
  D&D refuses an option it cannot play in its resume's answering, or refuses such a save in `resume`, where it can
  read its own decisions; either way no `IllegalArgumentException` reaches a driver.
- **A system's decision while no scene stands**: `pending` asks the system for its next decision before the scene, and
  asks it whether or not a scene stands (`Waiting.kt`). d6 never has one outside a scene, so a mutant that asks the
  system only inside a scene (`wt-system-only-in-scene`, the validator's) lives on d6. The first D&D slice whose
  system asks a decision while no scene stands adds the test that kills it.
- **The seeds**: `NumberedSeeds` is the composition root's; the D&D bot's runs take their seeds the same way, a
  `SeedSource` handed to `StartRunService` in `app/headless`, never one the bot makes.

### Slice 30, validator round

The validator failed slice 30 and slice 28's fix round (`67b2aff..022530a`; evidence in
`/private/tmp/claude-501/s/881077021664/scratchpad/validator30/`). Fixed after slice 31, in one commit.

1. **The use cases are a module of their own.** `application` is a folder of two modules, as `domain/` is:
   `application/port` (`:application:port`, the packages `application.port.input.*` and `application.port.output`,
   `api` on `domain/run`) and `application/usecase` (`:application:usecase`, `application.usecase`, `api` on
   `application/port`). Every adapter's build file names `application/port` alone, so an adapter that imports a use
   case does not compile; only `app/headless` names `application/usecase`. The package names are unchanged, so nothing
   is renamed and no import moves. The ports' tests stay in `application/usecase`'s `commonTest`: they read the same
   fixtures (`GoblinAmbush`, `Playing`), which play through `BoundTable`, and a port module with tests of its own would
   need those fixtures twice. The textual rule in `PackageGraph` is kept as a second check: it now refuses an adapter
   package that refers to any package of the `application/usecase` module (by the module, so a package under
   `application.usecase` is covered without a prefix test, which is why `pg-usecase-subpackages` has no counterpart).
   `Code` reads a backticked name whole up to its closing backtick or the line's end, so a quote in it (`` `don't` ``,
   `` `a"` ``) opens no text and the code after it is read (`PackageGraphBackticksTest`: the validator's four
   candidates from `pg/cands/` and a backticked segment of an import).
2. **The bot compares what each run would save.** A session loaded tells nothing, and the same run played again tells
   the text of its last scene, so a loaded session's replay never equalled it. The replay check compares `saved()`:
   the seed, the inputs and the log of what happened, from which the state follows. `told` after a load is unchanged.
   `SavedMidRunTest`: a goblin ambush saved at its ending, loaded and handed to the bot, is `Same`. `ReplaysElsewhere`
   (inputs kept, another scene stood in) and `ReplaysUntold` (a replay that tells nothing) are the fakes that kill
   comparing the inputs or the ending alone.
3. **An answer the rules cannot play is refused, typed.** A loaded save whose waiting decision offers an option the
   system does not know (a cost d6 has none of) threw `IllegalArgumentException` ("Not a cost: …") out of
   `AnswerDecision`. `resume` cannot refuse it for d6: the waiting decision's options are the generic decision's,
   written by the save format, and only the system knows which it can play. So `step` gives
   `Step.Refused.Unplayable(said)`, the rules' words, and nothing happens: an `IllegalArgumentException` from the
   rules while an answer is taken is the rules refusing it, the convention `resume` already reads as damage.
   `AnswerDecision` gives `Answered.Refused(Unplayable)`; the bot's catch is gone, the refusal is `Broke` in its words
   (`StepUnplayableTest`, `SavedMidRunTest`, `FailingTest`).
4. **Only a save not there is missing.** `FileSaveStore.read` no longer asks `exists()`, which answers false for a
   folder it cannot search and a link to itself: it reads, and `NoSuchFileException` alone is `Missing`; every other
   `IOException` is `NotRead`. A name too long to be kept is `Missing` before any look, as it is never saved. Where the
   file system's error names the file and no reason (`AccessDeniedException`, `FileAlreadyExistsException`), `NotRead`
   and `NotKept` add one (`Permission denied`, `File exists`), so neither is a bare path (`FileSaveStoreLimitsTest`).
5. **`NumberedSeeds` is the composition root's** (`app/headless`). `BotCommandLine` takes a `(prefix) -> StartRun`
   and calls it once for each adventure; the bot reads the driving ports and the kernel's dice, and no driven port.
6. **`differences.json`**: `story-number-bounds` now names an NPC's attitude, a die rolled (its value and the number it
   was rolled below) and the dice's state, each refused past an Int where the old game loads up to 2^53 - 1
   (`num/old.out` against `num/list.txt.kotlin.out`); `d6-number-bounds` records the player's luck as `true`, `false`,
   `null` or -2^53 in a save's first state, refused here, loaded by the old game only because the `luckChanged` after
   it writes the luck over.
7. **Test gaps**: `BotRuns` fails on a group recorded twice and on rows after the last report
   (`RandomBotOnD6Test`); the name one byte too long is 256 bytes (`"A" * 83 + "aa"`, `"é" * 41 + "aaaaa"`), the
   longest kept 255 (`store/store.out`); `wt-system-only-in-scene` is in the D&D notes above.

Tests: kernel 219, story 211, run 261 (259), application/usecase 127 (`application`'s 127, all moved),
application/port none of its own, adapters/output/content-yaml 171, adapters/output/save-json 58 (55),
adapters/input/bot 49 (51: `NumberedSeedsTest`'s three moved out, two added, one replaced, one dropped),
adapters/input/blackbox 47, fixtures/system-d6 22, fixtures/system-d6-files 73 (71), app/headless 16 (11),
tools/architecture 53 (47). A fresh `./gradlew check --rerun-tasks` is green.

Mutation pass: in the two copies of section 39 (`slice31/clone`, `clone-b`), list
`/private/tmp/claude-501/s/881077021664/scratchpad/round30/gen.py`, verdicts in `muts-a.out`, `muts-b.out` and
`muts-re.out`. **28 mutants, 28 killed**, 26 in the first run. The validator's `rb-compare-inputs-only` and
`rb-compare-ended-only` are killed by `FailingTest` (`ReplaysElsewhere`), comparing sessions whole again
(`rb-compare-whole`) by `ReplaysUntold`; `pg-backticks-kept`'s counterpart, the backticked branch removed, by
`PackageGraphBackticksTest`; the use-case rule by package only, or dropped, by `PackageGraphTest`; `Unplayable` not
caught or without words by `StepUnplayableTest` (and `SettleStopsTest`, whose work limit is not the rules refusing);
`BotRuns`' two refusals by `RandomBotOnD6Test`; `FileSaveStore`'s reasons, its missing and unread saves and the
too-long name read by `FileSaveStoreLimitsTest` and `FileSaveStoreTest`; `NumberedSeeds` (no dash, from 1), its prefix
ignored or its seeds shared between adventures, and one `StartRun` for every adventure, by `BotOnD6Test`. The two that
lived, the backticked name read to the line's end and its opening backtick kept, are killed now that `a package named
in backticks is read without them` names a package nothing else in the file refers to.

### Slice 31, validator round

The validator passed slice 31 (`022530a..2c50279`; evidence in
`/private/tmp/claude-501/s/881077021664/scratchpad/validator31/`) and left low findings, closed in one commit. Oracles
and the mutation pass in `/private/tmp/claude-501/s/881077021664/scratchpad/slice31fix/`.

1. **A replay that diverges at the same length.** Comparing the length of what each run would save passed every test.
   `ReplayedOtherwiseTest` (`app/headless`): the bot's goblin ambush from `bot-3` played again through
   `RollsOneFaceOtherwise`, a `ReplayRun` whose first die falls one face on, so its save is as long and differs by one
   digit, is `Diverged`.
2. **The corpus by name.** The runner read the adventures from a list and pinned the `A` cases by count. Now
   `corpus.json` says which cases there are and their milestones: `Listed` (pack, adventure, name, milestone) is read
   from the corpus and from each case file, a corpus or a case under another contract than `blackbox/1` is refused, and
   `BlackBoxCorpusTest` fails on a case file the corpus does not list (any folder under `cases/d6`), on a file whose
   pack, adventure, name or milestone is not the corpus's, and plays every d6 case the corpus marks `A`. The
   validator's plants, played again over a clone (`plants.py`, `plants.out`): goblin `bot-0` moved to `gate` and
   `restart` to `A` in the corpus, a third adventure's folder, a file's milestone that differs, and `blackbox/2`, each
   fail now, as do the others it caught before. `step-removed`, a case file with its last step dropped, still passes:
   the runner plays the steps a case holds, and nothing says how many it should hold; so does a case removed from
   both its folder and the corpus. A digit of `dice.tsv` changed fails `DiceRolledOnD6Test` (item 4).
3. **`saves-listing` whole.** It was compared up to its fifth step. Played whole, steps 5 to 7 (`saves`, `delete first`,
   `saves`) are `Played.Owed`, and step 8, `load first`, takes up the first save, where the old game refused it as
   `noSuchSave`, only because `delete` is owed (`listing.out`): it shows the run where it was saved, as step 2 did.
   Steps 9 and 10 pass. The test compares all ten so; 14.5 and `blackbox.md` section 2 say what the session layer
   must make pass.
4. **`DiceRolled`.** Section 39 had said the dice were not visible through the ports; `Session.saved` shows them.
   `oracle-dice.ts` plays the bot's 360 runs of the d6 packs (seeds `bot-0` to `bot-59`, `night-0` to `night-59` and
   `x-0` to `x-59` of each adventure, their answers read from the validator's recording) through the old engine's `startRun` and `step`, and
   writes every `diceRolled`: 502, recorded in `kotlin/testing/bot/dice.tsv` with each run's answers.
   `DiceRolledOnD6Test` plays each run through `StartRunService` and `AnswerDecisionService` and reads the dice from what
   it would save: each roll (below, value) and the dice's state after it, entry by entry. All 360 match, as the
   validator's 360 did (`compare-dice.py`).
5. **Runs as a number is written.** The old command line plays `1e2`, `0x10`, ` 3` and `3.0` as runs
   (`oracle-runs.ts`, `oracle-runs.out`). `BotCommandLine` reads them so: decimal, signed or not, with a point or an
   exponent; whole in hexadecimal, octal or binary after `0x`, `0o` or `0b`; the spaces and line ends around it
   dropped as the black box drops them around a label. Whole, from 1 to 2147483647; past that is the one difference
   left (section 39's differences), with its words: "The runs must be a whole number from 1 to 2147483647, not …".
   Nothing in `differences.json`: the bot's command line is no screen.
6. **The catch in `step`.** It covered settling too, so a `require` broken while the run settled became
   `Unplayable`. Only the decision's answering is caught now; settling needs none of it. `StepUnplayableTest`: the
   croupier's cash-in over a way into a scene the casino does not have throws "Unknown scene nowhere" out of `step`;
   a wheel that jams when handed the answer (an `IllegalStateException`, `Croupier`'s `Raise(jams)`) escapes too; the
   costs d6 knows are played where one more is offered as where none is, compared whole (state and events) with the
   cost as d6 offers it.
7. **Mutation gaps.** `SavingTest`: a save named `Crossroads` is loaded by that name. `CommandLineArgumentsTest`: the
   adventure named is played and `crossroads-east` is not. `BotProgramTest`: `main` run in a process of its own from
   the repository's folder, its report on the output and nothing on the error stream (`10 goblin-ambush
   --seed-prefix=night`, `oracle-botcli.out`), `--smart` refused on the error stream with exit code 2. `FileSaveStore`:
   the class-name fallback is gone (a class name is no words for a player), so an error the file system gives no
   reason for, other than permission or a file there, keeps its message; the JDK gives those two no reason of their
   own, so the check for one is gone too.
8. **Wording.** `Loaded.Finding.said` (`application.port.input.play`) says each finding in the words a player is
   told, the old `loadSave`'s where it had them ("The save has no run start", "The save starts its run more than
   once", "This save uses the "…" system, not "…""); a damaged save is told "The save is damaged: what it holds cannot
   happen under the rules and the adventure as they are", where the old game adds the rules' message (in
   `differences.json`'s `save-refusal-words`). The black box stops a refused load with each finding's words, a line
   each (`LoadedTest`, `SavingTest`). A folder of saves that is a link to no folder is not kept, "A link that leads to
   no folder", where the file system said "File exists" (`FileSaveStoreLimitsTest`).
9. **Docs.** 14.5's session layer no longer lists `restart`, nor do the older owed rows (sections 29 and 30): it is
   played through `StartRun`.
10. **The page of a package that shows no class.** No package reaches it since `headless` shows `NumberedSeeds`, so
    `packagePage` draws every package's diagram again, as before slice 31; `NO_CLASS`, its two `DocsTest` tests and
    `tavern/Cask.kt` are gone.

Rule 5: `Loaded.Finding.said` is read by `BlackBox`, tested by `LoadedTest` and `SavingTest`.

Tests: kernel 219, story 211, run 263 (261), application/usecase 128 (127), content-yaml 171, save-json 59 (58), bot 50
(49), blackbox 48 (47), system-d6 22, system-d6-files 73, app/headless 19 (16), tools/architecture 51 (53). Test files
are under 165 lines. A fresh `./gradlew check --rerun-tasks` is green, and every Mermaid block of the pages this round
changed renders (`mmd/`).

Mutation pass: one mutant at a time in two copies of the worktree (`slice31fix/clone`, `clone-b`), `nice -n 15
gtimeout 10m` each, over the main files touched and the validator's survivors; list `gen.py` (`muts.json`, then
`muts-re.json`), verdicts with the killing tests in `muts-0.first.out`, `muts-1.first.out`, `muts-0.out` and
`muts-1.out`. **45 mutants: 42 killed, 2 lived, 1 gone with its code.**

- `Stepping` 4: settling back inside the catch (the old code) and catching any exception, killed by the two new
  `StepUnplayableTest` tests; the words dropped, the refusal thrown again, by `StepUnplayableTest` and
  `SavedMidRunTest`. The first was written again after it did not compile, and catching any exception lived until the
  jammed wheel.
- `Loaded.Finding.said` 6: a flaw by its `toString`, the adventures or systems swapped, three findings in another's
  words. Killed by `LoadedTest` (and `SavingTest`).
- `BlackBox` 4: the name lowered on loading (the validator's), the first finding only, joined by a comma, by
  `toString`. Killed by `SavingTest`.
- `FileSaveStore` 8: a link said as a file and the reverse, the class-name fallback put back (killed once the
  reason-check is gone: every other error then takes a class name), the file in place of the message for every error,
  joined by a space, permission unsaid. Killed by `FileSaveStoreLimitsTest` and `FileSaveStoreTest`. The other two
  are below.
- `BotCommandLine` 20: the adventure by its start (the validator's), the runs read as an Int, trimmed as Kotlin trims
  or not at all, without space separators, the byte order mark or U+2028, with U+001C and U+200B dropped, no radix,
  octal read as decimal, a sign before a radix, the radix's letter in lower case only, no exponent, no leading point,
  no sign, any number Kotlin reads, `1.5` let in, `0` let in, the old words. Killed by `CommandLineArgumentsTest`;
  the twentieth is below.
- `RandomBot` 1: the lengths of the saves compared (the validator's), by `ReplayedOtherwiseTest`.
- `main` 2: the streams swapped (the validator's), the exit code dropped, by `BotProgramTest`.
- **Gone with its code**: `fs-reason-always-added`, the reason added though the error gave one; it lived, since the
  JDK gives a permission error and a file already there no reason, so the check was removed.
- **Lived, equivalent**: `bc-radix-empty`, a radix with no digit let through the pattern: `0x` then reads no number
  and is refused all the same. `fs-said-file-only-reasonless`, the file in place of the message for an error with no
  reason of its own: the two differ only where the error names a second file, which only the move's rename sets
  (EACCES, EEXIST), and the store's own temporary file, written in the same folder a moment before, cannot meet
  either in a test.

Not mutated: the Int bound on the runs (a mutant plays 2^31 runs), `Docs.kt` (back as it was before slice 31), and the
test fixtures.

## 40. Slice 32 in detail

Saves stored in no encoding. The owner: the load and save ports are agnostic to how a save is stored, and the domain
is not serializable at all; what is stored, and how, is the adapters' to decide, and the stored shape need not match
the domain one to one. Until now the seam a rule system implements to have its things saved, `SystemJson`, handed it
kotlinx-serialization-json's `JsonObject` and `save-json`'s own `Fields` and `Kinded`, so every rule system wrote JSON
and depended on the JSON adapter (the D&D track's save code needed optional readers added inside `save-json`).

The slice is two commits. The first adds the interface alone, so the D&D track can code against it at once: the new
module `adapters/output/save`, shared by every save format, with no change to the domain, the application or
`save-json`. The second moves the engine's own parts of a save onto it, makes `save-json` the JSON encoding of it,
and moves d6's save code to it.

### The interface (first commit)

Module `adapters/output/save`, `api` on `application/port` (for `SaveFlaw`, and through it the domain's types). No
serialization library. A rule system's save mapping is an adapter, in that system's file adapter beside its
`SystemFiles` (D&D's `DndRecords` in `adapters/output/dnd-files` beside `DndFiles`, d6's `D6Records` in
`fixtures/system-d6-files` beside `D6Files`); it depends on this module and on nothing of `save-json`.

```kotlin
// save.record: what a save stores, in no encoding, and reading it
sealed interface Stored {
    data class Text(val text: String)
    data class Whole(val whole: Long) { constructor(whole: Int) }
    data class Truth(val truth: Boolean)
    class Listed(items: List<Stored>) { val items: List<Stored> }          // a copy; equal by items
    class Record(fields: Map<String, Stored>) { val fields: Map<String, Stored> }  // a copy in the order given; equal by fields
    data object None         // nothing said in place of a value: an optional field holding it reads as absent
    data object Unreadable   // what a format read that is none of these (a number with a fraction): every reader refuses it
}

class Fields /* internal constructor */ {
    fun text(key: String): String;                 fun textOrNull(key: String): String?
    fun whole(key: String): Int;                   fun wholeOrNull(key: String): Int?          // an Int's range
    fun longWhole(key: String): Long;              fun longWholeOrNull(key: String): Long?
    fun truth(key: String): Boolean;               fun truthOrNull(key: String): Boolean?
    fun <T> value(key: String, read: (String) -> T?): T;          fun <T> valueOrNull(...): T?
    fun <T> record(key: String, read: (Fields) -> T): T;          fun <T> recordOrNull(...): T?
    fun <T> list(key: String, item: Item<T>): List<T>;            fun <T> listOrNull(...): List<T>?
    fun <K, T> map(key: String, name: (String) -> K?, item: Item<T>): Map<K, T>;  fun <K, T> mapOrNull(...): Map<K, T>?

    class Item<out T> {      // how one value is read, as an item of a list or a map
        companion object {
            val text: Item<String>; val whole: Item<Int>; val longWhole: Item<Long>; val truth: Item<Boolean>
            fun <T> value(read: (String) -> T?): Item<T>
            fun <T> record(read: (Fields) -> T): Item<T>
            fun <T> list(item: Item<T>): Item<List<T>>
            fun <K, T> map(name: (String) -> K?, item: Item<T>): Item<Map<K, T>>
        }
    }

    sealed interface Read<out T> { data class Value<out T>(val value: T); data class Refused(val flaw: SaveFlaw) }
    companion object { fun <T> read(record: Stored.Record, read: (Fields) -> T): Read<T> }  // the record as a save's top, "save"
}

// save.system: the seam a rule system implements
interface SystemRecords<S : SystemState, F : SystemFrame, R : Resume<F>, E : SystemEffect, V : SystemEvent> {
    val system: PluginId
    fun writeState(state: S): Stored.Record;   fun readState(fields: Fields): S
    fun writeFrame(frame: F): Kinded;          fun readFrame(name: String, fields: Fields): F?    // and so for resumes,
    fun writeResume(resume: R): Kinded;        fun readResume(name: String, fields: Fields): R?   // effects and events:
    fun writeEffect(effect: E): Kinded;        fun readEffect(name: String, fields: Fields): E?   // none for a name not
    fun writeEvent(event: V): Kinded;          fun readEvent(name: String, fields: Fields): V?    // its own
}
data class Kinded(name: String, fields: Map<String, Stored>)  // a lower camel case name; fields without "kind", a copy, as `fields: Stored.Record`
```

How it reads:

- **Every refusal is a typed flaw at the field's place.** A field missing, of another kind, holding `None` or
  `Unreadable`, a whole number past an `Int` for `whole`, a text that `read` gives none for or whose value refuses to be
  built (`IllegalArgumentException`): `SaveFlaw.Malformed` at the place, `save.log.0.events.1.by`, a list's item at its
  index, a map's name at the name, a record that its own reader refuses at the record. The first flaw found refuses the
  whole save; nothing is half built. `Fields.read` gives `Read.Value` or `Read.Refused` for every flaw of the save.
  A reader's `IllegalArgumentException` (or a subclass, such as `NumberFormatException`) is a value refused, so a
  malformed field; anything else a reader throws (`error()`, `!!`, an index out of range) is a bug in the rule
  system's reader and is thrown on, never hidden as a bad save.
- **Each reader has an optional twin**, `…OrNull`: a field missing or holding `None` gives null; one holding anything
  else that does not read is refused as the required reader refuses it. Every field a save gains after saves exist is
  read with one, so saves written before it still load.
- **A rule system's own things are kinds**: `Kinded`'s name is one lower camel case word, and the save writes it as
  `system:name` under `kind`; reading strips the prefix and asks the system, which gives none for a name not its own,
  refused as `SaveFlaw.UnknownKind`.
- **Writing**: a system builds `Stored` values (`Stored.Record(mapOf("luck" to Stored.Whole(3)))`) and `Kinded` ones.

`SystemRecords` is today's `SystemJson` with `Stored.Record` for `JsonObject`; its ten members are unchanged, so a
system's codec ports name for name: `Fields.whole`, `value`, `longWhole`; `values(key, read)` is now
`list(key, Item.value(read))`, `objects(key, read)` is `list(key, Item.record(read))`, `fields(key, read)` is
`record(key, read)`, and `longWholes(key, read)` is `map(key, read, Item.longWhole)`.

Tests: `FieldsTest` (each kind read; an `Int`'s bounds; a value that names nothing or refuses; a record's field at its
place, a record its value refuses; a list's item first, in the middle and last; lists of lists and of records; a map's
order, a bad name and a bad value; the first flaw read; the top refused), `FieldsRefusedTest` (each reader given every
other kind of value, nothing and the unreadable), `OptionalFieldsTest` (each optional reader present, missing, holding
nothing, of another kind, unreadable, and a value naming nothing), `StoredTest` (copies, order, equality),
`KindedTest` (moved from `save-json`).

### The rest (second commit)

```kotlin
// save.run (adapters/output/save): a save laid out as records
class StoredSaves<S, F, R, E, V>(system: SystemRecords<S, F, R, E, V>) {
    fun write(save: Save<S, F, R, E, V>): Stored.Record          // system, adventure, seed, log
    fun read(record: Stored.Record): SaveFormat.Read<S, F, R, E, V>
}
internal class RunRecords, StoryRecords; internal object ToldRecords   // were RunJson, StoryJson, ToldJson
internal fun kind(kind, vararg fields): Stored.Record                  // was kind(kind) { put(…) }
internal class OwnKinds (save.system); internal fun Fields.ofKind; internal class Flawed (save.record)

// json.save (adapters/output/save-json): JSON only
class JsonSaveFormat<S, F, R, E, V>(system: SystemRecords<S, F, R, E, V>) : SaveFormat<S, F, R, E, V>
internal object JsonValues { fun write(stored: Stored): JsonElement; fun write(record): JsonObject; fun read(json: JsonObject): Stored.Record }

// fixtures.d6.save (fixtures/system-d6-files)
object D6Records : SystemRecords<D6State, D6Frame, ChooseCost, GainLuck, LuckChanged>   // was D6Json, fixtures.d6.json
```

### Decisions

1. **The persistence model is the adapters', not the application's.** The owner's word, after the brief that put it in
   `application/port`: the domain is not serializable, and what is stored and how is the adapters' to decide. So
   `application/port` keeps `SaveFormat` (a domain `Save` to text and back) and `SaveStore` (where the text is kept),
   both unchanged; `SavedText` stays, since every format the game has or plans writes a file's text. The stored values,
   their reader, the rule system's seam and the engine's layout of a save live in `adapters/output/save`, a driven
   adapter every save format shares; a rule system's save code depends on it (and through it on `application/port`
   and the domain), never on `save-json`, a serialization library or the use cases. Rule 1 of `kotlin/CLAUDE.md` says
   so now.
2. **"Persistence types the adapter designs" are the closed set of stored values and the adapter's own layout, not a
   data class mirroring each domain class.** A typed record per event, frame and effect would be the one-to-one
   mirror of the domain the owner warns against, at twice the code, and a second encoding would still need a generic
   tree to walk. The layout is the adapter's: kinds namespaced by the save, a story's absent scene, encounter and end
   left out, a system's own things under their `Kinded` names. It is today's layout, unchanged, because the JSON it
   gives is not a bad shape: no case was found where mirroring forced one. A save still holds the log of outcomes
   (#242); storing only the inputs would be the owner's decision, and is not raised here as worth it, since a rules
   change must not rewrite a saved run.
3. **Seven stored values.** `Text`, `Whole` (a `Long`), `Truth`, `Listed`, `Record` (ordered) are what a save writes.
   Two more exist only because a format reads text written elsewhere, and reading must never refuse (keys not read are
   passed over, and the first flaw found wins, `NewerFormat` "whatever else the save holds", the system before the
   log): `None`, JSON's `null`, which an optional reader takes as absent, as today's `valueOrNull` did, and which is
   refused everywhere else, as today (a `null` in a list or a story map is `Malformed` there); and `Unreadable`, a
   number with a fraction or further from 0 than 2^53 - 1, refused wherever it is read and only there. Merging the two
   would read `"scene": 2.5` as no scene, where today it is refused; dropping `null` keys would read
   `"visits": {"gate": null}` as no visit, where today it is refused. Writing either gives `null`; nothing writes them.
4. **The number rules are JSON's.** The 2^53 - 1 bound and the whole-number check move into `JsonValues`; the reader
   holds a `Long` and bounds an `Int` where it reads one (`whole`). A format that stores a `Long` as it is stores all
   of it (`D6RecordsTest`: luck stored as `Long.MAX_VALUE` is read).
5. **The format version is the format's.** `JsonSaveFormat` reads `formatVersion` from the parsed object before the
   records are read, because it is told as the text writes it (`2.0`, `1e20`, `9223372036854775808`), which no stored
   value keeps, and writes it first, before the records' fields. Another format writes and checks its own version.
   The order of refusals is unchanged: not JSON, a bare word JSON has not, not an object, the version, then the
   records (system, adventure, seed, log).
6. **Reading never runs out of stack**: kotlinx-serialization-json refuses text nested deeper than 400 (`Garbled`), so
   `JsonValues.read` recurses plainly.
7. **`SaveFormat` and `SavedText` keep their names.** `SaveFormat` is how a save is written, which a pluggable
   encoding still is; `SavedText` is what every planned store keeps. A database store would be a `SaveStore` over the
   same text, or a `SaveFormat` of its own over `StoredSaves`' records; neither changes a rule system.
8. **`FileSaveStore` stays in `save-json`**: it names its files `.json`, and only the composition root reads it.
9. **The engine's own codecs moved to `save.run`**, so that a second format reuses the layout and only encodes it;
   `save-json` keeps the text: parsing, the bare-word check, the version and `JsonValues`. The JSON library is
   `implementation` of `save-json`, part of no seam.
10. **The reader's API**: `record` (was `fields`) is named for a stored record; lists and maps take a
    `Fields.Item`, so a list of lists, a map of records or an optional map of wholes needs no new member. Every
    refusal is `SaveFlaw.Malformed` at the place, as before. `Fields.read` is public so that a rule system's tests
    read their own records without a whole save (`D6RecordsTest` reads d6's state so).

### Proof that nothing written changed

Expected values come from the code as it was before this slice, captured before any change (the old engine's oracle
does not cover a refactor of the Kotlin save code):

- `EveryKindTest` and `D6SavedAsJsonTest` gained a test each, `… is written as the golden text in its order and
  nothing else`: the golden JSON, reparsed and printed compact, equals the written text byte for byte. Both passed on
  the code before the change, and pass after it; the tests before compared parsed JSON, which ignores key order.
- A throwaway harness, not committed, wrote 23 texts with the code before (the bout's every-kind save and run start,
  six bout save points, d6's every-kind save, and every save point of `SavePointsTest`'s four runs) and again after:
  `diff -r` found them identical. Each of the 15 d6 texts written before was then read by the new format and written
  again: each came out the same text. The saves' digests are in the scratchpad (`storeslice/before`, `after`).
- Every refusal test of `save-json` (`DamagedHeaderTest`, `DamagedLogTest`) and `D6SavedAsJsonTest` is unchanged and
  passes: the same flaws, words and places, in the same order.

### Tests

New: `adapters/output/save` (section above; `OwnKindsTest`, 3: a system's thing written as `system:name` first, read
by its name, another system's or an unprefixed kind none of its own), `JsonValuesTest` (8: a record written as JSON in
its order, read back in its order, whole numbers written with a point or an exponent, the 2^53 - 1 bound, a fraction
or an infinity unreadable, `null` as nothing in a record, a list and a map, text that looks like a number or `true`
stays text, nothing written as `null`), `D6RecordsTest` (8, through stored values only: d6's state, frames, resume,
effect and event as records, every kind round-tripped through `StoredSaves`, a kind d6 has not among its events, a
field that does not read, luck as far as a long holds, luck under no name or as text). Moved: `KindedTest` to
`adapters/output/save`. Renamed: `D6JsonTest` to `D6SavedAsJsonTest`, package `fixtures.d6.json` to
`fixtures.d6.save`. Added from the mutation pass: `EveryKindTest`'s `secrets are written in the order they were
revealed` and `a flag set to false is written as false`, the every-kind save holding one secret and only a flag set to
true; the fixture's run start is now `aRunStart(story, events)`.

### Mutation pass

One mutant at a time in two copies of the worktree (`storeslice/clone-a`, `clone-b`), `nice -n 15 gtimeout 10m`
each, over the main code of `adapters/output/save` (`Fields` 27, `Stored` 4, `Kinded` 2, `OwnKinds` 3, `Kinds` 2,
`StoryRecords` 11, `RunRecords` 8, `ToldRecords` 3, `StoredSaves` 6), `save-json` (`JsonValues` 8, `JsonSaveFormat`
6) and `D6Records` 6: the reader's refusals, optional readers and number bounds, JSON writing and reading, the format
version, the header and inputs, each kind's name, keys, order and reading, and the system prefix. 86 mutants:
83 killed, 3 lived. Two were gaps, closed by the two tests above and rerun killed (`st-revealed-reversed`, the revealed
secrets written backwards; `st-flags-set-value`, every flag set written as true). One is equivalent:
`r-told-before-run` reads a story event before a run event, and no story event kind shares a name with a run event
kind, while a system's are prefixed with its id, so no kind can be read by both.

### For the D&D track

- **D&D's save code depends on the save adapter only, never on `save-json`.** A rule system's save mapping is an
  adapter: `DndRecords` lives in `adapters/output/dnd-files`, the D&D track's file adapter, beside its `DndFiles`,
  as d6's `D6Records` sits beside `D6Files` in its files module. That module depends on `plugins/dnd`,
  `adapters/output/content-yaml` and `adapters/output/save`. A module under `plugins/` never depends on an adapter, so
  `plugins/dnd` stays on the kernel only, and no domain module names a stored value.
- `DndJson` becomes `DndRecords : SystemRecords<DndState, DndFrame, DndResume, DndEffect, DndEvent>`: `JsonObject` is
  `Stored.Record`, `JsonPrimitive(x)` is `Stored.Text` / `Stored.Whole` / `Stored.Truth`, `JsonArray` is
  `Stored.Listed`. The `fieldsOrNull` and `wholeOrNull` it added inside `save-json` are `recordOrNull` and
  `wholeOrNull` here, and every other reader has its optional twin, so a field added after saves exist is read with
  one and older saves still load.
- Its golden save is written through `JsonSaveFormat(DndRecords)` in its tests, as d6's is, and its codec tested
  through stored values (`Fields.read`, `StoredSaves`) as `D6RecordsTest` does.

### Validator round

The validator passed the JSON byte for byte, the refusals, the additive interface and the boundaries, and found:

- **Where D&D's save code goes.** Decided: a rule system's save mapping is an adapter, so `DndRecords` sits in
  `adapters/output/dnd-files` beside `DndFiles`, the D&D track's module, on `plugins/dnd`, `adapters/output/content-yaml`
  and `adapters/output/save`, never on `save-json`. A module under `plugins/` never depends on an adapter. This
  section, section 39's notes for the D&D track (marked superseded), `architecture.md` (the C4 view, the module table,
  section 7's ownership and section 8) and `dnd-slices.md` 5.2 say so; no D&D module is created here.
- **`Stored` equality.** Two mutants lived: `Record.equals` comparing names alone and `Listed.equals` comparing sizes
  alone. `StoredTest` now has records of the same names with another value, and lists of as many items with another
  item, each not alike.
- **Write-side gaps.** `D6RecordsTest`: luck changing for an ally is stored with the ally (every fixture changed the
  player's alone). `EveryKindTest`: beats are written in the order they fired, in an order neither sorted nor reversed.
- **Refusals pinned.** Each was already refused; now a test says so. A record that names no kind is malformed at its
  `kind`, not of an unknown kind (`OwnKindsTest`); an answer without a decision is malformed at its `decision`, a
  `clueRevealed` without its text at `text`, and a story without its resources at `resources` (`DamagedLogTest`; the
  fixture `aRunStartWith` leaves out a field given as none).
- **"Never throws."** `Fields.read` turns a reader's `IllegalArgumentException` into a malformed field, and lets
  anything else through, a bug in the reader. The interface's notes above and `Fields.read`'s KDoc now say exactly
  that, and `FieldsTest` shows a reader's `IllegalStateException` thrown on.
- **A guard for serialization in the code.** `PackageGraph` refuses a package of any module but
  `adapters/output/content-yaml`, `adapters/output/save-json` and `adapters/input/bot` whose main code names
  kotlinx-serialization or snakeyaml (test sources are not read). The bot is allowed beside the two the finding named:
  its command line writes its report as JSON (section 39), and refusing it would fail `check` on today's code. Tested
  with fixtures in `PackageGraphTest`; an import planted in `adapters/output/save`'s main code, with the library added
  to its build file, fails `:reroll-tools:architecture:test` with the rule's message.

## 41. Slice 33 in detail

The two content seams the D&D track asked for in D29b (issue #237): a channel for what a rule system reads and does
not play yet, and a way to build a system's content from what a run loaded. Until now `Decoded` was only `Read` or
`Refused`: a refusal blocked a whole content folder (srd52's `conditions`, `companions`, a monster size not modelled),
and a read dropped an unplayed piece unseen. `Library` answered for one id only, `Content.Read` could not list its
entries, and `YamlContentSource` handed its table an adventure and nothing of its run. The owner's standing rule
(rule 5): content the game cannot play yet is reported as a typed `NotPlayedYet` finding, the burn-down list of later
rule families, never a failure and never silently dropped. That holds for library entries and for pieces of a part
whose rest plays as written; a story part the system cannot play at all is refused, since nothing may play in place of
what the content says (the validator round, below).

Two commits: the interface, with d6 using it and its tests (pushed first, so the D&D track could code against it),
then these docs and the mutation round. Nothing in the domain, the application or the kernel changes.

### The API (all in `adapters/output/content-yaml`)

```kotlin
// yaml.plugin
data class NotPlayedYet(val at: String, val piece: String)         // piece not blank; at "" is all of the value
    internal fun within(place: String): NotPlayedYet                // "place.at", either alone when the other is ""
sealed interface Decoded<out T> {
    class Read<out T>(val value: T, notPlayed: List<NotPlayedYet> = emptyList())   // val notPlayed, a copy
    class Refused(flaws: List<Flaw>)                                               // unchanged
}
internal class ManifestRead.Written(kind, manifest, val precedence: List<PluginId>?)   // null: not written
internal class Catalog.Plugin(folder, root, manifest, files, val precedence: List<PluginId>?)

// yaml.content
interface SystemFiles<out T : ContentEntry> {
    fun entry(folder: String, item: Yaml): Decoded<T>               // unchanged
    fun rank(plugin: PluginId): Int = 0                             // new, lower first
}
sealed interface Content<T, E, P, C, N> {
    class Read /* internal constructor */ {
        val library: Library<T>                                     // unchanged
        val adventures: Map<PluginId, Adventure<E, P, C, N>>        // unchanged
        val entries: List<T>                                        // new: what plays under its own id, by precedence then id
        val notPlayed: List<NotPlayed>                              // new
    }
    class Refused /* unchanged */
    data class NotPlayed(val plugin: PluginId, val file: String, val at: String, val piece: String)   // new
}
internal class Precedence(order: List<PluginId>, issues: List<Issue>) { companion object { fun of(catalog, selected, files) } }
internal class Told.Handed(..., val notPlayed: List<NotPlayedYet>)                // placed in its file
// yaml.adventure (internal)
StoryRead.Built(adventure, notPlayed: List<StoryRead.NotPlayed>); data class StoryRead.NotPlayed(file: StoryFile, piece: NotPlayedYet)
EncounterDraft(encounter, onVictory, onDefeat, onFlee, notPlayed: List<NotPlayedYet>)

// yaml.run
class YamlContentSource<T, E, P, C, N>(
    storage, roots, system, files, story,
    table: (PluginId, Adventure<E, P, C, N>, Content.Read<T, E, P, C, N>) -> Opened,   // was (PluginId, Adventure) -> Table
)
```

How it reads:

- **A piece not played yet** is `NotPlayedYet(at, piece)`: the content's own word for it (a key, as `weightLb`, or a
  value of a closed set, as a weapon's `heavy`), at its place in the value the system was handed, "" for all of it. A
  system gives it with the value it plays: `Decoded.Read(value, notPlayed)`. A piece refuses nothing; a story part
  the system cannot play at all is no piece, and is `Decoded.Refused`.
- **Placed in its file.** `Content.NotPlayed` is the piece where its author finds it: an entry's at its item's index
  (`3.levels.0`, as `Told.Malformed` places a flaw); a story part's as its refusal is placed: an effect or predicate
  under its name (`d6:gainLuck.later`), a check under `scene.check` (`start.check.later`), an encounter under its index
  in `encounters.yaml` (`1.later`). A twin's piece that it inherits from the entry it plays as is told at the twin's
  own item, at a key its author did not write.
- **The order told**: plugin by plugin as they load; each one's entries file by file and item by item; then its
  adventure's story, in the order the system is asked for its parts (what happens away from the scenes, the
  encounters, the beats, then scene by scene, a choice's condition before its effects and its check); then the
  entries that play as another (twins), in the order they are read. Every entry read is told, a replaced one too:
  what is left to play is what was written, not only what wins.
- **Refused content tells only its issues.** `Content.Refused` carries no pieces; once it opens, they are there.
- **`entries`** holds every entry that plays under its own id (none another replaces), by the run's precedence and
  then by id, code unit by code unit. The precedence is the adventure played; then the plugins its manifest's
  `precedence:` names, as written, only those the run loads, each where it is first named; then the rest by
  `SystemFiles.rank` and then by plugin id. Where entries of two plugins share a name, the first in this order wins:
  that is the system's to apply (D&D's character creation takes the first class of each name).
- **What is wrong with a precedence** is told, of no file, as the old loader words it: each rules plugin of the run
  whose manifest writes `precedence` (an empty list too), in load order, as `only an adventure can set precedence`;
  then each plugin the adventure's precedence names that the run does not load, as
  `precedence names "x", which this run doesn't load`. They come after the scan's issues and before everything
  reading the files finds.
- **The table** is handed the adventure, its id and the run's `Content.Read`, and gives `Opened`: `Ready(table)`,
  kept for every later opening, or `Refused(issues)`, for what the system finds wrong with the content (D&D's
  `NoPregen`, or an encounter that names an entry the system does not play), read again each time the adventure is
  opened.

### Decisions

1. **The finding lives in the adapter.** The hexagonal test: if the application or a use case had to show or count
   findings, the type would belong in the domain or the application port. None does: `ContentSource.open` gives
   `Opened`, ready or refused, and no use case, the bot or the UI reads what is not played. Who reads the pieces is
   whoever wires a rule system (D&D's composition, building its rulebook, and later `check-pack`), all of it next to
   the adapter. So `NotPlayedYet` sits beside `Flaw` in `yaml.plugin`, and `Content.NotPlayed` beside `Content` in
   `yaml.content`; rule 5 keeps them out of the port until a screen or a use case reads them. When one does (a
   "not played yet" list in the UI), the port gains a type of its own and this adapter maps to it.
2. **One channel, no third outcome.** `Decoded` stays two outcomes; `Read` carries the pieces. A third,
   "not played at all", is not needed: a story part the system cannot play at all (an effect, a predicate, a check or
   an encounter) is `Decoded.Refused`, as D29b3 does, so the run does not open and its author reads why. Nothing
   plays in its place: a stand-in that played would change the adventure (the owner's rule: never change what the
   content says), and its only trace would be a note nothing reads. The notes channel is for library entries and for
   the pieces of a part whose rest plays as written, never for a whole story part. Leaving unplayed library entries
   out of what plays is the rule system's rulebook builder's, handed `entries` and `notPlayed` by the table callback,
   which refuses (`Opened.Refused`) when, say, an encounter names an entry that does not play.
3. **Entries by id, not by file.** The brief said "plugin precedence, then file order". The TS loader's
   `contentIds()` sorts by the owner's place in the precedence, then by `compareText` of the id (code units, as
   Kotlin's `String.compareTo`), and leaves out every replaced id; D&D's own D29b text asks for the same ("each
   plugin's entries by id"). Port fidelity (rule 7) decides: by id. The shipped d6 runs pin it
   (`ShippedContentTest`, the oracle's `shipped` rows).
4. **Precedence in the adapter, `Library` unchanged.** The manifest's `precedence:` is read by the YAML adapter, the
   plugin kind (rules or adventure) is the adapter's (`KindFolder`), and the rank is the rule system's: so the order
   is worked out in `yaml.content` (`Precedence.of`), with the plugin a run is chosen for being the last its
   `Selection` loads. The entries that play under their own id are those the library gives back for their own id
   (`library.entry(id) === entry`), so the kernel gains nothing. The rank hook (S12) is `SystemFiles.rank`, not the
   kernel's `SystemDefinition`: only the reader of a system's plugins asks it, and D&D's `precedence(plugin)` already
   takes a `PluginId`. The TS hook also read a manifest's edition; the Kotlin manifest keeps none, and D29a's rank
   takes the id alone.
5. **The precedence is nullable.** In the old loader a rules manifest's `precedence: []` is truthy and told; so
   `Written.precedence` is null when not written and empty when written empty (oracle row `rules-precedence-empty`).
6. **The table may refuse.** A rulebook built from the content can be wrong (D&D's `NoPregen`), which must reach the
   author as an issue, not an exception; the callback returns the port's own `Opened` rather than a new type.
7. **d6 uses both seams.** `D6Files` tells a foe's `menace` as not played yet (`Item.notPlayed`): d6 checks it and no
   rule of d6 reads it. Headless wires the new callback (`{ id, adventure, _ -> Opened.Ready(BoundTable(…)) }`); d6's
   `object D6System` reads no content, so nothing more of d6 changes. The black-box screens are unchanged (the
   black-box runner and `ShippedAdventuresTest` pass as they were).

### Oracle

`/private/tmp/claude-501/s/881077021664/scratchpad/seams/oracle-precedence.ts` (output `oracle-precedence.out`), TS
`loadRun` over a memory storage with the test d6 system: the adventure tale requiring the books zed and amber
(`aShelfOfBooks`), plain, with tale's precedence `[zed]`, `[zed, tale, zed]`, `[zed, amber, zed]`, `[amber, zed]`, a
system ranking zed first and one ranking tale last; a rules plugin's empty precedence; rules precedences and an
unloaded name together; a precedence issue with a file's, with the scan's and with a duplicate id; a chain that loads
out of id order; a run of a rules plugin; and the shipped d6 runs of goblin-ambush
and haunted-house: `registry.precedence`, `registry.contentIds()` or the issues. The validator round added two rows:
tale's precedence naming `other`, installed and outside the run (`precedence-names-installed-outside-run`), and a twin
of tale's playing as zed's foe (`twin-in-entries`).

### Tests

- `ContentPrecedenceTest` (13): the adventure's entries first, then each book's by id, none replaced; the books the
  adventure names next, in its order; a book named twice where first named; the system's rank; the adventure first
  whatever its rank; the rest by id whatever order they load in; a run of a rules plugin puts none first; a rules
  plugin's precedence told, an empty one too; rules plugins' then unloaded names; a name installed but outside the
  run told; a twin listed in its place; the precedence's issues before a file's and before the library's.
- `ContentNotPlayedTest` (9): an entry's piece at its place; plugin by plugin, file by file, item by item; a twin's
  after every plugin's own; a predicate's, an effect's and a check's in the order asked; an encounter's at its index
  before its outcome's effects; the story's after its plugin's entries'; the story's of the adventure's plugin when
  another loads first; a beat's predicate's in `beats.yaml`; an unnamed piece refused.
- `TableContentTest` (3): the table handed the entries by precedence and the pieces; a refusal of the table told; a
  refused adventure read and handed again.
- `NotPlayedYetTest` (4), `DecodedTest` (+2), `ManifestKeptTest` (+3, the old "precedence not kept" test split).
- `ShippedContentTest` (`fixtures/system-d6-files`, 3): goblin-ambush's and haunted-house's entries in the oracle's
  order, and each foe's menace told in load order.
- The test stand-ins: `D6Entries` tells a `menace` and takes ranks; `D6Story` tells a key `later` in any part.

### For the D&D track

- Delete `dnd.yaml.NotPlayedYet` and import `com.yonatankarp.reroll.yaml.plugin.NotPlayedYet`: same shape, same
  `require`. `DndEntry`'s own `notPlayed` list goes: `DndFiles.entry` returns
  `Decoded.Read(entry, found.notPlayed)` and the adapter places each piece in its file.
- An `UnplayedEntry` that stands for a whole folder or entry not played gives its value and
  `NotPlayedYet("", "<kind>")`, as now, through `Decoded.Read`. It is a library entry, not a story part, and plays
  nothing: D29b2's rulebook builder leaves it out of what plays, and refuses the run (`Opened.Refused`) when an
  encounter or anything else the adventure plays names it.
- D29b3's refusal stays: a story part D&D cannot play at all (an `effect`, a `predicate`, a `check` or an
  `encounter`) is `Decoded.Refused`, so the run does not open and the author reads why. None is read as a stand-in
  value that plays in its place, which would change the adventure. Only a part whose rest plays as written returns
  `Decoded.Read(part, listOf(NotPlayedYet(at, piece)))` for what it leaves unplayed (a key D&D reads and does not
  play yet), placed under the effect's or predicate's name, as `scene.check`, or at the encounter's index.
- `override fun rank(plugin: PluginId): Int = precedence(plugin)` in `DndFiles`, D29a's `dnd.system.precedence`: the
  books after the adventure and what it names go by that rank, then by id.
- D29b2 wires D&D as headless wires d6, with the content:

  ```kotlin
  YamlContentSource(storage, roots, DndSystem.definition, DndFiles, DndFiles) { id, adventure, content ->
      when (val rulebook = Rulebook.of(content.entries)) {          // entries: by precedence, then id
          is Rulebook.Result.Built -> Opened.Ready(BoundTable(id, Game(DndSystem(rulebook.rulebook), adventure), JsonSaveFormat(DndRecords)))
          is Rulebook.Result.Refused -> Opened.Refused(rulebook.findings.map(::issueOf))
      }
  }
  ```

  `content.notPlayed` is the burn-down list, each with its plugin, file, place and piece; D29b2 decides where it is
  shown (logged, counted, or later `check-pack`). `Rulebook.of` is where an entry that plays nothing is left out, and
  where the run is refused when the adventure needs one. `content.library.entry(id)` still follows replacements for a lookup
  by id. A manifest's `precedence:` is kept and applied; nothing more is owed by the engine for the order.
- `Content.Read`'s constructor stays internal: tests build one by reading a storage through `readContent`, as D29b1a's
  tests already do.

### Mutation round

`/private/tmp/claude-501/s/881077021664/scratchpad/seams/mutate-seams.py` (results in `mutate-seams.out`): 40 mutants
on the new code, each alone, against `content-yaml`'s and `system-d6-files`' tests, each kill checked to be a failing
test and not a compile error. 37 were killed at once. Three lived, each a real gap, and each is now killed by a new
test with its oracle row:

- the precedence's issues told after the library's findings rather than before (`what is wrong with the precedence is
  told before what the library finds`);
- the plugins neither played nor named sorted by rank alone, falling back on load order, which matched id order in
  every fixture (`the books neither played nor named go by id whatever order they load in`);
- the plugin a run is chosen for put first whatever its kind (`a run of a rules plugin puts no plugin first`).

The mutants: the copy of `Decoded.Read.notPlayed`; `within` without its filter and reversed; `NotPlayedYet`'s
`require`; a piece not placed in its file at an item, an encounter, a story part; a check placed at its scene; the
pieces of checks, effects, predicates, encounters dropped, and an encounter's told in `scenes.yaml`; an entry's, a
story's, a twin's pieces dropped, and the story's told before the entries'; replaced entries listed; entries not by id,
not by precedence; the precedence's issues dropped, and told after a file's and after the library's; no `distinct`; no
rank, rank reversed, the rest not by id; an empty precedence not told; an adventure's precedence told; an unloaded name
not told; a named plugin ignored; the adventure not first; the played plugin of any kind; the manifest's precedence
dropped and deduplicated; the scan's precedence dropped; a ready table not kept; a table's refusal not passed on; d6's
menace not told, and told unchecked.


### Validator round

The validator passed the order and the issues against the old loader in 17 scenarios, where the pieces are placed,
the table callback (a refusal never kept), the boundaries (domain, application and plugins untouched) and a fresh
full check, and found:

- **Five mutants lived**, each now killed by a new test (the reruns in
  `/private/tmp/claude-501/s/881077021664/scratchpad/seams/vr-mutate.py`, results in `vr-mutate.out`, each a failing
  test and not a compile error):
  - a named plugin checked against the catalog rather than the run (`a plugin the adventure's precedence names that is
    installed but outside the run is told`, oracle row `precedence-names-installed-outside-run`);
  - twins left out of `entries` (`an entry that plays as another is listed in its place among its plugin's entries`,
    oracle row `twin-in-entries`); a book's copy of an SRD entry is a twin, so D&D's rulebook depends on it;
  - a story's pieces told of the run's first plugin (`a piece of the story is told of the adventure's plugin and file
    whatever plugin loads first`);
  - a predicate's piece told in `scenes.yaml` wherever it is (`a piece of the system's predicate in a beat is told in
    the beats file`);
  - `Content.NotPlayed`'s `require` dropped (`a piece not played yet cannot go unnamed`). It stays: the data class's
    constructor and `copy` are public, so rule 2 needs it even though `NotPlayedYet` checks the piece first.

  The two story tests have no oracle row: the old loader has no notes channel, so their expected values come from
  the placement this section sets.
- **Stand-ins contradicted the owner's rule.** Decision 2 and the D&D notes said a story part the system does not play
  at all is read as the system's stand-in value with a piece. A stand-in that plays changes the adventure, and its only
  trace is a note nothing reads. Rewritten: such a part is `Decoded.Refused`, as D29b3 does, and the run does not
  open; the notes channel is for library entries and for pieces of a part whose rest plays as written; leaving
  unplayed entries out of what plays is the rule system's rulebook builder's, which may refuse the run through the
  table callback's `Opened.Refused`. Decision 2, "How it reads", "The table", "For the D&D track", `architecture.md`,
  `kotlin/CLAUDE.md` and the KDoc of `StoryFiles`, `Decoded.Read` and `NotPlayedYet` say so. No code changes: the
  adapter never asked for a stand-in, and it does not police a story part's piece at `""`; the contract is the
  system's, in `StoryFiles`' KDoc.
- **A twin's pieces point at keys nobody wrote.** "Placed in its file" now says so.

## 42. U7, the shown seam, in detail

The engine side of how a rule system's screens reach the UI (`ui-slices.md` 4.1 and U7; decision 12, A: generic views
any system fills, the UI never names a rule system). A driven port, `SystemView`, generic in the system's types, held
by the `BoundTable` as its `SaveFormat` is; plain view data that the driving ports carry; four new `Session` members
the UI and the black box read alike; d6's view; the composition root's line takes it; the black box fills `shown`'s
`log`, `details`, `party` and `playerDied` from them. The other members of 4.1 (card, shop, creation, rolls, combat,
cues) are U8's and U9's and are not begun. Drawing the lines and grouped choices waits for the game screen (U2).

Commits: the interface with d6's view and the session's tests (`9601735`, pushed first so the D&D track can code
against it); the black box (`5bc0535`); `kotlin/CLAUDE.md`'s layout on its own (`bc51ca1`); then these docs and the
mutation round.

### The API

```kotlin
// application/port: application.port.input.shown, the plain data a session carries (the UI may name it)
data class Line(val kind: Kind, val text: String) { enum class Kind { Scene, Event } }
data class ChoiceGroup /* private constructor, choices copied */ (val title: String?, val choices: List<Choice>) {
    data class Choice(val option: Option.Id, val label: String, val detail: String?)
}
data class Sheet /* private constructor, lists copied */ (
    val actor: ActorId, val title: String, val subtitle: String?, val summary: List<Row>, val tags: List<String>,
) { data class Row(val label: String, val value: String) }

// application/port: application.port.output
interface SystemView<S : SystemState, F : SystemFrame, R : Resume<F>, V : SystemEvent> {
    fun line(occurrence: Occurrence<V>, before: S): String?          // none: the player is told nothing of it
    fun choices(pending: Pending<F, R>, state: S): List<ChoiceGroup>  // the story's decision or the system's
    fun party(state: S): List<Sheet>                                  // the player's first; none before a character
    fun playerDied(state: S): Boolean
}

// application.port.input.play
interface Session {
    // … as before; told is now the scene lines of lines
    val lines: List<Line>            // every line the last input told, in order; none after a load
    val choices: List<ChoiceGroup>   // the pending decision's options grouped; none once ended
    val party: List<Sheet>
    val playerDied: Boolean
}

// application.usecase
class BoundTable<S, C, N, F, E, P, V, R>(adventure, game, saves, internal val view: SystemView<S, F, R, V>)
internal data class BoundSession(table, seed, log, state, waiting, override val lines: List<Line>)   // was told

// domain/run: run.log
sealed interface Telling<out S, out V> {
    data class Scene(val text: String) : Telling<Nothing, Nothing>
    data class Said<out S, out V>(val occurrence: Occurrence<V>, val before: S) : Telling<S, V>
}
fun Game<…>.told(before: GameState<S, F, R, E>?, events: List<Happened<…>>): List<Telling<S, V>>   // was List<String>

// app/headless
fun installed(storage, roots, system, files, story, records, view: SystemView<S, F, R, V>): ContentSource
// fixtures/system-d6-files: fixtures.d6.view
object D6View : SystemView<D6State, D6Frame, ChooseCost, LuckChanged>

// adapters/input/blackbox
data class Screen(/* the seven core fields */, val log: List<Line>, val details: Map<Option.Id, String>,
    val party: List<Sheet>, val playerDied: Boolean)
```

Every new or changed type and member: `Line`, `Line.Kind`, `ChoiceGroup`, `ChoiceGroup.Choice`, `Sheet`, `Sheet.Row`
(new, `application.port.input.shown`); `SystemView` and its four members (new, `application.port.output`);
`Session.lines`, `choices`, `party`, `playerDied` (new) and `Session.told` (now derived); `BoundTable.view` and
`BoundTable.lines(tellings)` (new), the constructor's fourth argument; `BoundSession`'s `lines` in place of `told`, and
its `told`, `choices`, `party` and `playerDied`; `Telling`, `Telling.Scene`, `Telling.Said` (new, `run.log`) and
`Game.told`'s result; `installed`'s `view` parameter; `d6Adventures` passing `D6View`; `D6View` (new);
`Screen.log`, `details`, `party`, `playerDied` (new) and how `BlackBox` fills `told` (the scene lines of what it
logged).

### Decisions

- **Where the view data lives.** 4.1 said "a new `application` package, `shown`". It is `application.port.input.shown`
  in `application/port`: the application splits by role first (rule 11), and this is what the driving ports carry. The
  architecture check lets the UI name any package under the driving ports, so the UI may name it
  (`PackageGraphUiTest`, `the ui may name what a session shows`). `SystemView` names those types from `port.output`,
  as `SaveFormat` names `port.input.play`'s; `port.input` names nothing of `port.output`.
- **One walk of what was told.** The words for an event are read against the system's state just before it, so a foe
  an event takes away still has a name, while a scene's text is read just after it is entered. `domain/run`'s `told`
  already walked the events with that ordering; it now gives `Telling`s, a scene's text or what the system said with
  its state before, and the table words each through its view. `Session.told` is the scene lines of `lines`, so the
  two cannot drift. The domain names no view: words are the application's to ask for.
- **Which events are worded.** Only what the rule system said (`Happened.OfSystem`): the events every system shares
  (`Occurrence.Told`) and its own (`Occurrence.Own`). The run's own events and the story's are never worded, as the old
  shell worded only narrative and namespaced events.
- **`choices` takes the typed `Pending<F, R>`**, not `Decision<*, *>`: a system groups its own decision's options by
  reading its own resume, which it could not reach from a star-projected decision without a cast (rule 3).
- **What is not there yet** (rule 5): the encounter type (the board's map, U9); `Sheet`'s sections, level and kind (U8
  and U3); a row's detail, note, mark, meter, looks and option (U8); the card, shop, creation, rolls, combat and cues
  (U8, U9); the glossary terms (U11). Owed from the validator round:
  - `Line` has no actor and no moment. The old journal put the speaker's name before a line, the game screen marked
    the player's latest line, and a level gained was a moment of its own; a `Line` is a kind and a text only. Added
    with the screen that first draws one of them. The journal (U4, section 47) shipped without them, since no system
    yet has a speaker; the actor and the moments are D&D's, with U8.
  - Nothing checks that `Session.choices` holds exactly the options of `pending`, each once and no other. A view that
    drops or invents an option shows the player a list that answers differently. The black box gains the check, for
    every case and screen, by milestone B.
  - The black box's `details` holds the small print of `choices` alone. For D&D cases the old screen's small print
    also came from rests and sheet actions (U8's to place), so `details` misses theirs until those are offered through
    the view.
  - `playerDied` across an ended run: whether the hero is dead once the story ends in defeat (`playerDied` or `ended`
    being `Defeat`, the validator's M12) has no test, as no d6 adventure ends in a party's defeat. It is owed to the
    first fixture or D&D case where the party falls.
- **`installed` takes a view, not a factory over the run's content.** d6's view reads nothing of the content. If
  D&D's view needs the run's content (the old `describe` was handed it), `installed`'s parameter becomes
  `(Content.Read<T, E, P, C, N>) -> SystemView<S, F, R, V>`, called in the table callback with the content slice 33
  hands it; `BoundTable` does not change.
- **d6's view is not silent on choices.** As the old recorder's stub did, it lists each decision's options as one
  untitled group, in the order offered, with no small print; an empty list would leave the game screen nothing to
  draw. It has no words, no sheets and no deaths.
- **The black box gathers lines, not texts.** An act's answers each add their lines; a refusal and a save log nothing;
  `details` holds only the choices with small print, by option id, as the recorder wrote it.

### Oracle

`/private/tmp/claude-501/s/881077021664/scratchpad/oracle/shown-oracle.ts`: the old shell (`createGame` and the
headless driver) over the d6 packs with a d6 view that words its events (luck changing from the luck had before, a
fight beginning and ending, a foe falling, nothing for a chance for the director), titles d6's cost group with the
luck there is to spend, shows the hero's luck on a sheet, and calls the hero dead below no luck. Played: the goblin
ambush from bot-4 (`0`, `takeTime`, `spendLuck`, `0`) and the haunted house from bot-3 (`0`, `0`, `0`). The usecase
tests' `Chronicle` words d6 the same way, so `SessionLinesTest` and `SessionShownTest` expect the oracle's lines,
groups, sheets and deaths. The hound's sheet and the `SplitCost` groups in `SessionShownTest` take their expected
values from the test views (`Chronicle` and `SplitCost`), not from the oracle. d6's own view is checked against the black-box goldens (no words, `details` `{}`, `party`
`[]`, `playerDied` false).

### Tests

- `ToldTest` (`domain/run`, 8): its tellings as `Telling.Scene`; the table of what can happen now tells the system's own
  event and its telling of a chance as `Telling.Said` with the hallway's state; what the system says is told with its
  state from before it and before the scene it led to.
- `SessionLinesTest` (9): a start's scene; the fight beginning in the system's words; taking time telling nothing;
  spending luck told against the luck there was and each foe falling before the scene; the luck gained before the
  safe road; the system's words not among `told`; the haunted house's two scenes; a replay telling what its last
  answer told; a run taken up again from its save telling nothing.
- `SessionShownTest` (10): the road's plain list; the goblin's cost under its heading with the luck to spend; the cost
  drawn under two headings, in the view's order (through `SplitCost`); nothing offered once ended; the hero's luck at
  the start and spent, marked unlucky; the hero's sheet before the hound's; alive, dead of spending luck, alive again.
- `SessionToldTest` (+1): waiting in the echoing hall the first time tells of it echoing twice, as `ToldTest` has the
  same run from `e1`.
- `SheetTest` (2) and `ChoiceGroupTest` (1): each keeps its lists as given.
- `D6ViewTest` (`fixtures/system-d6-files`, 6, over the shipped goblin ambush): the road's and the cost's options in a
  plain list as offered; no words for luck spent or foes falling, nor for a fight beginning; no sheet; no death.
- `ShownTest` (`adapters/input/blackbox`, 13, the watch, a made-up adventure with words, small print, a sheet and a
  death, and the duel, whose ways are under two headings): a start's log; the system's words and the scene in order;
  the words not among `told`; an act's lines in turn; an act refused half way; a refusal and a save logging nothing;
  only the choices with small print; the small print of a choice under a later heading; the party, Hollis before
  Wren, in the session's order; the hero alive and dead; a restart's own start.
- `PackageGraphUiTest` (+1): the UI may name what a session shows.
- `BlackBoxCorpusTest`: all 17 d6 cases of milestone A match their recorded `log`, `details`, `party` and `playerDied`
  as well as their core screens and refusals; the `restart` and `saves-listing` tests compare them too.
- The test views: `Chronicle`, `SplitCost` and `ShowsNothing` (usecase), `BoutUnseen` (save-json). The usecase
  shelf also holds the echoing hall. The bot's `Walk` and the black
  box's `Visit` fakes implement the new members.

### For the D&D track

`DndView`, in the planned `adapters/output/dnd-view` (depending on `plugins/dnd` and `application/port`), implements
`SystemView<DndState, DndFrame, DndResume, DndEvent>` with D&D's own state, frame, resume and event classes:

- `line(occurrence, before)` is the old `describe`, handed the state from before the event: `Occurrence.Told` for the
  events every system shares (a foe defeated, an encounter begun or ended, the party defeated, and, once a D&D branch
  is merged, an actor downed and a level gained), `Occurrence.Own` for D&D's own; `null` for an event the log does not
  show. The engine puts the line in place among the scene lines, so
  "You are playing Corin Vale." comes before the first scene, as the `dnd` goldens have it.
- `choices(pending, state)` is the old `optionGroups`: `Pending.OfStory` gives the scene's options (D&D's rests and
  sheet actions are U8's to place), `Pending.OfSystem` reads D&D's own resume to group a turn's options under Attacks,
  Actions, Move; each `Choice` carries the option's id, the label as drawn and its small print (a rest's, a price).
- `party(state)` is the old `sheets`: the player's first, each `Sheet(actor, title, subtitle, summary, tags)` with
  `Sheet.Row(label, value)` for HP and AC; sections come with U8.
- `playerDied(state)` is the old `playerDied`.
- The D&D root's line is `installed(storage, listOf("plugins"), dndSystem, DndFiles, DndFiles, DndRecords, DndView)`;
  if `DndView` needs the run's content, change `installed`'s `view` to a function of the run's `Content.Read`, called
  in the table callback beside `Rulebook.of` (section 41's D29b2 snippet gains `, DndView` as `BoundTable`'s fourth
  argument).
- For milestone B and the gate: in the old game the screen's numbered `choices` came from the option groups plus rests
  and sheet actions, so a `dnd` case answering by place relies on that order; the black box numbers
  `pending.options`. Check the D&D cases' order when `DndView` lands.
- **The merge breaks two exhaustive `when`s.** Both D&D branches, `claude/kotlin-dnd` and `claude/kotlin-dnd-rules`,
  add `NarrativeEvent.ActorDowned` and `NarrativeEvent.LevelGained` to the kernel's shared events, and already give
  them their arms in `domain/run`'s `Game` and story's test `Fixtures.kt`. Merging this branch into either breaks:
  - `Chronicle.kt` (the usecase tests' view), which words every shared event in one `when`: neither branch has it, so
    the merge adds an arm for each, words or `null`;
  - `save/run/ToldRecords.kt` (`adapters/output/save`), which stores every shared event: `claude/kotlin-dnd-rules`
    already stores both (`actorDowned`, `levelGained`), so its side is kept; `claude/kotlin-dnd` has no such file
    yet, so a merge of this branch into it does not compile until `claude/kotlin-dnd-rules`' version arrives with it.
  `architecture.md` 7.1 says the same.

### Mutation round

`/private/tmp/claude-501/s/881077021664/scratchpad/mutants.py` (results in `mutants.out`): 32 mutants, each alone,
against the tests of the module it is in (the black box's corpus too), a kill being a failing test and not a compile
error. Of the first 30, 28 were killed at once: what the system said read against the state after it, or never told; scenes dropped;
the system's words logged as scenes, or dropped; lines in reverse order; `told` holding the system's words; a replay
wording its whole log; a load keeping the log's lines; the session's choices, party and death constant; d6's view
dropping or reordering an option, adding a heading, listing nothing for its own decision, giving the label as small
print, wording every event, giving a sheet; the black box showing an empty small print for none, the label as small
print, an act logging only its last answer, a refusal and a save logging the session's lines (in `ShownTest` and in
the d6 corpus), `told` with the system's words, no party, never dead. Two lived, the copies of `Sheet`'s summary and
`ChoiceGroup`'s choices; `SheetTest` and `ChoiceGroupTest` now kill them, and `Sheet`'s tags not copied, planted
with those tests. The 32nd, the black box reading the small print of the first group only, which no fake with one
group could catch, is killed by the duel's test (`the small print of a choice under a later heading is shown`). A kill
was checked to name failing tests (the load keeping the log's lines fails nine of `LoadRunTest`'s and its siblings').

### Validator round

The validator matched the old shell on 80 probe runs with no difference, and found:

- **Four mutants lived**, each now killed by a new or changed test, planted alone and run against its module's tests,
  each a failing test and not a compile error:
  - the session's party cut to its first sheet (`take(1)` in `BoundSession.party`): `SessionShownTest`'s `the party
    shows the heros sheet first and the hounds after it`, `Chronicle` showing the hound's sheet after the hero's;
  - the session's choice groups reversed (`BoundSession.choices`): `SessionShownTest`'s `the goblins cost drawn under
    two headings is shown in the order the view draws them`, through `SplitCost`, a view that draws d6's cost under
    Luck and then Time;
  - the session's `told` with a scene told twice given once (`distinct()`): `SessionToldTest`'s `waiting in the hall
    the first time tells of it echoing twice`, over the echoing hall, now on the usecase shelf;
  - the black box's party reversed (`BlackBox`'s screen): `ShownTest`'s `the party is shown in the order the session
    gives it`, the watch kept by Hollis and then Wren.

  The new expected values come from the test views themselves, except the echoing hall's, which `ToldTest`'s
  oracle row for `e1` gives.
- **Docs.** "For the D&D track" says how merging this branch into a D&D branch breaks `Chronicle.kt` and
  `ToldRecords.kt`, and lists the two events those branches add among the shared ones; `architecture.md` 7.1 says so
  too. "What is not there yet" records a line's actor and moment, the check of `choices` against `pending`'s options,
  the D&D small print `details` misses, and the untested death in defeat.

## 43. U1, the shelf's cards, settings and pictures, in detail

The engine side of the menu and the setup of a new run (`ui-slices.md` 4.2 and U1): `ListAdventures` gives a card
for each adventure in place of its id; a new use case, `SettingsFor`, offers the settings of the rule system an
adventure is played under; a new use case, `ReadPicture`, over a new driven port, `PictureSource`, reads a
picture of the content folder. `adapters/output/content-yaml` implements both driven ports. The UI's half (the
shelf's cards and filter, the setup screen) is in `ui-slices.md`'s "U1 in detail".

Commits: the code, the UI and the generated docs (`e36fc88`), then these docs and the mutation round.

### The API

```kotlin
// application/port: application.port.input.content
data class AdventureCard(val id: PluginId, val title: String, val blurb: String?, val levels: String?, val cover: PicturePath?)
    // title not blank; blurb and levels null or not blank
@JvmInline value class PicturePath private constructor(val value: String) {
    companion object { fun parse(value: String): PicturePath?; fun of(value: String): PicturePath }
}   // a relative path, no empty, `.` or `..` part, no `\`, `:` or control character, ending .png, .jpg, .jpeg, .webp
    // or .gif in any case
sealed interface Picture {
    class Found(bytes: ByteArray) : Picture { val bytes: ByteArray }   // copied in and out
    data object Missing : Picture
}
sealed interface Offered {
    class Settings(settings: List<SystemSetting>) : Offered { val settings: List<SystemSetting> }   // copied
    class Refused(issues: List<Issue>) : Offered { val issues: List<Issue> }                        // copied, not empty
}
interface ListAdventures { operator fun invoke(): List<AdventureCard> }   // was List<PluginId>; sorted by title
interface SettingsFor { operator fun invoke(adventure: PluginId): Offered }
interface ReadPicture { operator fun invoke(path: PicturePath): Picture }

// application.port.input.play
interface Table { /* … as before */ val settings: List<SystemSetting> }

// application/port: application.port.output
interface ContentSource { fun adventures(): List<AdventureCard> /* was List<PluginId> */; fun open(adventure: PluginId): Opened }
interface PictureSource { fun read(path: PicturePath): Picture }

// application.usecase
class ListAdventuresService(content: ContentSource)   // by title, letter by letter as written, then by id
class SettingsForService(content: ContentSource)      // Ready: its table's settings; Refused: its issues
class ReadPictureService(pictures: PictureSource)
class BoundTable<…> { override val settings: List<SystemSetting> get() = game.settings }

// domain/run: run.state
class Game<…> { val settings: List<SystemSetting> get() = system.definition.settings }

// domain/kernel: kernel.system
class SystemSetting(val id: Id, val label: String, options: List<Option>, val default: Option.Id) { val options: List<Option> }   // label, options, default now public

// adapters/output/content-yaml
class FilePictureSource(storage: Path) : PictureSource   // yaml.art, JVM
internal fun coversIn(index: Yaml): List<Pair<String, String>>                       // yaml.art: (plugin, file) in order
internal fun covers(storage: Path, catalog: Catalog): Map<String, PicturePath>      // yaml.art, JVM
internal fun cardOf(id: PluginId, info: Yaml?, cover: PicturePath?): AdventureCard  // yaml.adventure
internal val Catalog.plugins: List<Plugin>       // every plugin met, once each, in scan order
internal fun yamlAt(storage: Path, path: String): Yaml?
internal data class FileText.Read(val bytes: ByteArray) { val text: String }   // held the text before
internal const val MOST_BYTES_READ = 16 * 1024 * 1024   // yaml.plugin: the most a file may hold to be read (fix round)
internal fun fileText(storage: Path, path: String): FileText   // reads the checked real path; NUL is Missing; capped
```

Every new or changed type and member: `AdventureCard`, `PicturePath` (`value`, `parse`, `of`), `Picture`,
`Picture.Found` (`bytes`), `Picture.Missing`, `Offered`, `Offered.Settings` (`settings`), `Offered.Refused`
(`issues`), `SettingsFor`, `ReadPicture` (new, `port.input.content`); `ListAdventures`' result; `Table.settings`
(new); `ContentSource.adventures`' result; `PictureSource` (new, `port.output`); `ListAdventuresService`'s order;
`SettingsForService` and `ReadPictureService` (new); `BoundTable.settings` (new); `Game.settings` (new);
`SystemSetting.label`, `options` and `default` (public, were private); `YamlContentSource.adventures` (cards);
`FilePictureSource`, `coversIn`, `covers` (new, `yaml.art`); `cardOf` (new, `yaml.adventure`); `Catalog.plugins`,
`yamlAt` (new), `FileText.Read`'s bytes, `MOST_BYTES_READ` (new in the fix round) and `fileText`'s reading
(`yaml.plugin`); the bot's command line taking the cards' ids, in
`ListAdventures`' order.

### Decisions

- **A card is read as the old menu read it, not through the story's `Info`.** The brief and 4.3 said to keep the
  title, blurb and levels in the adventure read by 26a. The old menu did not read them that way: it read each
  `adventure.yaml` on its own with a lax schema (a title of text, a blurb and levels of text where present, any other
  key ignored), and fell back to the id with no blurb or levels when the file was missing, broken, not a map, or any
  of the three of another kind, so an adventure whose story fails still has its card, and its saves stay in reach.
  `cardOf` does the same over `yamlAt`, before any run is chosen; `Info` keeps nothing. 26a's strict reading of the
  same file still refuses a broken adventure when it is opened.
- **Recorded differences from the old menu.** A blank title is the id (the old menu drew an empty title, which
  `AdventureCard` refuses); a blank blurb or levels is none. Adventures of one title are listed by id (the old
  comparator never returned 0, so their order was the sort's). A cover's file name with a `:` or a control character
  is refused by `PicturePath` (the old one let it through; a NUL made the read throw). The sort is case-sensitive,
  capitals first, as the old `<` was. A file of more than 16 MiB (`MOST_BYTES_READ`, one constant beside `fileText`)
  is not read, whether a picture, an art index, an `adventure.yaml`, a manifest or a story's file; the old storage read
  any size, so a huge file could exhaust the memory. The largest shipped file, the SRD's monsters, is under 1 MiB.
- **Art indexes are read as YAML, so more of them give covers** (a recorded difference). The old game parsed
  `assets/index.json` as strict JSON, so an index with unquoted keys or values, a byte order mark, a `#` comment,
  single quotes, or written as a YAML block list gave no covers; here each of those gives its covers, since every
  JSON text is also YAML and the YAML reader is the adapter's one reader. The validator's probe rows (`lenient` in
  `vprobe/old.json` and `new.json`) show the five. Kept on purpose: an author's index that a YAML tool wrote still
  works, and nothing that gave covers before stops.
- **Covers come from the plugins' art indexes.** Each scanned plugin's `assets/index.json`, rules before adventures
  and then by path (the scan's order); the first picture an entry tags `cover` for a plugin keeps it. An entry counts
  only with a bare file name and a picture's extension. An index any entry of which does not read as an entry (a
  `file` of text; a `monster` of text; `subjects`, `cover`, `chapter`, `items`, `treasure` lists of text; a `face` of
  three numbers) gives no covers at all, as the old schema dropped it; so does one that cannot be read as YAML (see
  the difference above). No new content key.
- **Book art is not read (owed, deliberate).** The old game read the books' indexes first, every
  `books/assets/<book>/index.json`, a later book's cover replacing an earlier one's, and then the plugins' indexes,
  which only filled covers no book pictured. Here only the plugins' indexes are read: no book content is wired yet, and
  the books model (the SRD plus bring-your-own books) is still to be built. Whoever wires book content adds the books'
  tier in front of `covers`, last book winning, plugins filling the gaps, and its tests.
- **Settings through the opened table**, not a new `ContentSource` member: `SettingsFor` opens the adventure as
  `StartRun` does and reads `Table.settings`, which `BoundTable` takes from its `Game`'s system. `Table` rather than
  `Opened.Ready`, since the content adapter's tests have the one fake table (`LaidTable`). A refused adventure offers
  its issues; the setup screen says it cannot be played and leaves the notices to U4.
- **Pictures are read through the storage's escape check.** `FilePictureSource` reads through `fileText`, which
  refuses a path whose real path leaves the content folder (a symlink out) and reports a folder or an unreadable file
  as failed; all three are `Missing`. `PicturePath` refuses `..`, absolute-looking parts and control characters
  before that. Since the fix round `fileText` opens the real path it checked, with no link followed, so the file
  read is the one checked and a link put in its place in between is not followed (a folder above it swapped for a
  link in between is not guarded); a name the file system cannot take (a NUL) is `Missing`,
  never thrown; and a file over `MOST_BYTES_READ` is failed before it is read, or while it is read if it grows. No
  test races the check and the read: nothing makes the swap happen between them on demand.
- **The bot plays in `ListAdventures`' order**, now by title; the old bot sorted ids. For the shipped and d6 packs the
  two orders are the same, so its test, "played in the order listed", keeps its meaning; with books they may differ.
- **Levels are shown only where an adventure declares them**; no shipped or d6 adventure does.
- **Deferred** (rule 5, no reader yet): an option's description (`detail`) and the old setup's folded variant rules
  (`04`), since `SystemSetting` has neither and no rule system declares a setting yet; the art index's other tags
  (`subjects`, `face`, `chapter`) beyond checking their shape, U2's and U9's readers; a duplicate key in an index, which
  JSON parsers take differently.

### Oracle

`/private/tmp/claude-501/s/881077021664/scratchpad/oracle/cards.ts` and `indexes.ts` (outputs `cards.json`,
`indexes.json`): the old menu's `AdventureInfoSchema` and `listAdventures`, and its art index schema and cover
lookup, run with Node over the shipped plugins, the d6 packs and a table of made-up files: a missing file, broken
YAML, an empty file, a list, a title of a number, `levels: 3`, `blurb: ~`, blank strings, extra keys; and art
indexes with each kind of bad entry, broken JSON, a file in a folder, a non-picture, upper-case extensions, two
plugins claiming one cover. `AdventureCardsTest` and `CoverIndexTest` expect its values, except the recorded
differences above.

### Tests

- `ListAdventuresTest` (4): by title whatever the shelf's order; capitals first; one title by id; the shelf read once.
- `SettingsForTest` (4): the house rules' pace with its options and steady chosen; d6 offers none; a refused
  adventure offers nothing and says why; the settings of the adventure asked for.
- `ReadPictureTest` (3): the bytes of a picture there; missing; the path asked for.
- `PictureTest` (2), `PicturePathTest` (3, a table of paths), `AdventureCardTest` (3), `OfferedTest` (1),
  `RefusedTest` (+2): the copies, the refusals and the invariants.
- `AdventureCardsTest` (`content-yaml`, 5): the shipped adventures' titles, blurbs and covers and no levels; the d6
  packs by title alone; the lax table of `adventure.yaml`s from the oracle; a blank title, blurb and levels; covers
  across plugins, the first claim keeping it.
- `CoverIndexTest` (1, a table of 23 indexes from the oracle).
- `FilePictureSourceTest` (5): the bytes; missing; a symlink out of the storage missing; one inside read; a folder
  missing.
- `FileTextTest` (`yaml.plugin`, 4, fix round): a NUL path is no file; a file of exactly `MOST_BYTES_READ` bytes read
  whole; one byte more refused by its storage path; three GiB refused (sparse files).
- `SourceRootsTest`, `OpenTablesTest`, `SavedToFilesTest`, the bot's `Shelf`: read the cards' ids; the bot's tests
  unchanged in meaning.
- `ArchitectureSettings` names the new types in a "content" view (`architecture.md` 5.9).

### For the D&D track

- `SystemSetting`'s `label`, `options` and `default` are public, so a driver can draw a setting. D&D declares no
  setting yet; its difficulty (Story, Normal, Hard) becomes a `SystemSetting` in its `definition.settings`, which the
  setup screen then draws with no change. Its words for each option, and the variant rules the old setup folded under
  it, need a `detail` on `Option` or on `SystemSetting` that does not exist yet: add it with its reader, the setup
  screen, when D&D declares its settings (U10).
- `Game.settings` and `Table.settings` are the system's `definition.settings`; nothing else to bind.
- `ContentSource.adventures()` gives `AdventureCard`s; a fake `ContentSource` in a D&D test gives cards (`AdventureCard(id,
  title, null, null, null)` is enough).
- `FileText.Read` holds bytes; read `text` for a file's text.
- Book art is not read yet (Decisions, "Book art is not read"): the old game's books tier, every
  `books/assets/<book>/index.json` before the plugins', is owed to whoever wires book content. A plugin index with
  one bad entry loses all its covers, as the old schema did.

### Mutation round

`/private/tmp/claude-501/s/881077021664/scratchpad/u1-mutants.py` (results in `u1-mutants.first.out` and
`u1-mutants.second.out`): 31 mutants, each alone, against the tests of the module it is in, a kill being a failing
test and not a compile error. 29 were killed at once: the sort without its tie-break by id, in any case, or by id;
`SettingsForService` offering none and `BoundTable` holding none; `Picture`'s bytes not copied in or out;
`PicturePath` allowing `..` or any file; `Offered`'s settings or issues not copied; the last claim to a cover winning;
an index with a bad entry kept; a file in a folder taken as a cover; a face of any values; levels of a number read as
text; a blank title or blurb kept; a link out of the storage read; and, in the UI, a filter from five adventures, not
trimmed or matching case, covers read on the drawing thread, two cards to a desktop's row, a choice replacing the
others, nothing chosen at first, a refusal offering no settings, Begin sending the defaults, a desktop's options
stacked. Two lived: filtering forgetting the covers read, and the setup's route losing the blurb on the way;
`ShelfHolderTest`'s `filtering keeps the covers already read` and `SetupRouteTest`'s `the setup opened from the shelf
shows the adventure's levels and blurb` now kill them.

### Validator round

The validator failed U1 at `d2541cf`; its probes are in `/private/tmp/claude-501/s/881077021664/scratchpad/vprobe/`.
Fixed:

- **A NUL in a picture's path threw** (`nul.txt`, `security.txt`): `PicturePath` refuses a control character in any
  part; `fileText` resolves the path inside its `try` and takes a name the file system refuses as `Missing`; the UI's
  `bitmap` reads the picture inside its `runCatching`, so a read that throws leaves the shelf's card or the setup
  without a cover instead of ending the holder's work.
- **A huge file was read whole** (`security.txt`: 3 GiB and 1 GiB sparse files ran out of memory): `fileText` refuses
  a file over `MOST_BYTES_READ` (16 MiB) before reading, and reads at most one byte past it.
- **The check and the read named different files**: `fileText` now opens the real path it checked, not following a
  link put in that file's place; a folder above it swapped in between is still not guarded.
- **Docs**: the book art tier and the YAML leniency of art indexes recorded as differences; "as before" and "no JSON"
  corrected; the ports written as `interface`, as the code has them.
- **Four mutants lived and are killed**: an entry's `treasure` and `chapter` lists not checked (`CoverIndexTest`'s two
  new rows, the oracle's `null` for `[1]` in each); the filter also matching the blurb (`ShelfScreenTest`'s "pines"
  row, a word of the old road's blurb and of no title); the leather plate read out (`ShelfTest`'s `a card without a
  cover gives its title to a screen reader once`, counting the title in the card's merged text).

Mutants of the fix (`/private/tmp/claude-501/s/881077021664/scratchpad/u1fix/mutants.py`, results in `mutants.out`),
each alone against its module's tests, a kill naming a failing test: the four above; `PicturePath` allowing control
characters (`PicturePathTest`); the `InvalidPathException` catch removed (`FileTextTest`'s NUL test); `bitmap`
reading outside `runCatching` (`BitmapTest`, `ShelfHolderTest`'s `a cover whose reading fails leaves its card
without one and the others shown` and `SetupHolderTest`'s `a cover whose reading fails leaves the setup without one`,
run under `runTest`); no cap at all (`FileTextTest`'s one-byte-over and three-GiB tests); the read
bound or the size check off by one (`FileTextTest`'s exactly-the-most test). Two live and are equivalent: the size
check alone removed, or the read bound alone removed, since either guard refuses an oversized file by itself; the
check saves reading 16 MiB of a huge file, the bound covers a file that grows while read.

Not fixed, as the brief asked: `Picture.Found` still copies its bytes in and out (rule 2 and `PictureTest` keep the
picture immutable; the cap bounds what is copied). The validator's other survivors, a backslash in an index's file
name and a card's minimum height, were not in the brief. The UI's owed items are in `ui-slices.md`'s "U1 in detail".

## 44. U2, the game screen's engine side, in detail

What the game screen needs of a run that U1 did not give (`ui-slices.md`'s U2): which choices end the adventure
early, so the screen asks before taking one; the title of the ending come to; and the scene's painting. The content
adapter now keeps each scene's title and art, which no rule reads, beside the story. The UI's half (the open book,
the choices, the closing, the party's drawer, `app/desktop`) is in `ui-slices.md`'s "U2 in detail".

Commits: the engine side (`f16fd15`), the UI and `app/desktop` (`e2fa428`), the mutation round (`4021875`), CI's
pictures (`12172d3`), then these docs.

### The API

```kotlin
// application/port: application.port.input.picture (moved from port.input.content)
@JvmInline value class PicturePath   // as in section 43
sealed interface Picture              // as in section 43
interface ReadPicture                 // as in section 43

// application.port.input.play
interface Session {
    /* … as before */
    val endsEarly: Set<Option.Id>   // the choices that surely end the adventure while another carries it on
    val ending: String?             // the title of the ending come to; none while it goes on or when it ended otherwise
    val picture: PicturePath?       // the painting of the scene the story stands in
}

// application/port: application.port.output
class Presentation(titles: Map<Scene.Id, String>, pictures: Map<Scene.Id, PicturePath>) {   // maps copied
    fun title(scene: Scene.Id): String          // its own, or its id with each dash a space and a capital first
    fun picture(scene: Scene.Id): PicturePath?
}

// application.usecase
class BoundTable<…>(adventure, game, saves, view, internal val presentation: Presentation)   // fifth parameter, new

// domain/run: run.turn
fun <…> Game<…>.endsForCertain(state: GameState<…>, answer: Input.Answer): Boolean

// adapters/output/content-yaml
class Content.Read<…>(library, adventures, presentations: Map<PluginId, Presentation>, entries, notPlayed)   // yaml.content
internal class SceneDraft(id, val title: String?, art, text, textVariants, choices)   // yaml.adventure: title kept
internal class StoryRead.Built(…, scenes: List<SceneDraft>)                          // yaml.adventure
internal fun presentationOf(root: String, scenes: List<SceneDraft>): Presentation     // yaml.adventure

// adapters/input/blackbox
data class Screen(/* … as before */, val endsEarly: Set<Option.Id>, val ending: String?)

// app/headless
installed(…)   // the opened table is handed the content's presentation of its adventure
```

Every new or changed type and member: `PicturePath`, `Picture`, `ReadPicture` (moved to `port.input.picture`);
`Session.endsEarly`, `ending` and `picture` (new, implemented by `BoundSession`); `Presentation` (new,
`port.output`); `BoundTable`'s `presentation`; `endsForCertain` (new, `run.turn`); `Content.Read.presentations`;
`SceneDraft.title` (read before, now kept); `StoryRead.Built.scenes`; `presentationOf`; `Screen.endsEarly` and
`ending`; `installed`'s binding.

### Decisions

- **The picture types move to their own package.** `Session` now names `PicturePath`, so `port.input.play` would name
  `port.input.content`, which already names `play` (`StartRun` gives a `Table`): a cycle. `port.input.picture` holds
  `PicturePath`, `Picture` and `ReadPicture`, and both `play` and `content` name it.
- **A choice ends the adventure early as the old screen judged it.** Only the scene's own decision is tried, each
  option as the screen draws it, through the run's pure step: it counts when the step comes to an ending (not a dead
  end or a defeat) and the dice are where they were, since a check could go either way and only its roll decides, and
  asking first must not give a pending roll away. When every choice would end the adventure, none is put to the
  player, since nothing else carries it on. The rule system's decisions are never tried; they come back to the scene.
  Trying an answer changes nothing.
- **Rests and the system's actions are not filtered out.** The old screen tried only the scene's own choices, leaving
  out the rests and system actions it folded into the scene's decision. Here a story decision holds the scene's
  choices alone (`StoryFrame.ResolveChoice`), so there is nothing to leave out; the slice that folds rests or actions
  into it keeps them out of `endsForCertain` (below, for the D&D track).
- **The ending's title is the scene's**, its own title or else its id made readable (each dash a space, the first
  letter a capital), as the old screen named it; none for a dead end, a death or a fall, whose words are the UI's.
  The old screen's "Adventure complete", an ending with no scene, has no form here: a Kotlin run always ends in one.
- **Titles and paintings are kept beside the story, not in it** (rule 1: no rule reads them). The content adapter
  builds a `Presentation` from each adventure's scene drafts; `installed` hands it to the `BoundTable`. A scene's art
  is read from under its plugin's folder; a path `PicturePath` refuses shows nothing rather than refusing the
  adventure, since the story's own reading already checked it is one of the plugin's assets.
- **`endsEarly` is worked out when read**, trying each option once. The UI reads it on its worker (`Page.of`), never
  on the drawing thread.

### Oracle

A scratch script, not kept: it called the old engine's certain `wouldEnd` for every option of every story decision
along a d6 run, run with Node over the d6 packs for the seeds and answers of each test, and printed, at each step,
the decision waited on, its options, those that end the adventure for certain, how the story ended and the ending's
title. Writing it again takes those five things from the old engine at each step. `EndsForCertainTest` and `SessionEndingTest` expect its values; the haunted house's cellar lock from the seed
`2` after `0` rolls and then comes to its escape, so it is no certain ending. The black-box cases already recorded
`endsEarly` and `ending` on every screen; the black box now fills both, and all 17 d6 cases match.

### Tests

- `EndsForCertainTest` (`domain/run`, 9): turning back to the village ends the ambush for certain; checking the
  treeline rolls, so it does not; driving the goblins off ends it on the safe road; the goblins' cost is the system's
  decision, never tried; a locked door is a dead end, no ending; turning home from the gate ends the story; an answer
  the gate does not offer ends nothing; forcing the cellar lock ends the house only by chance; the gatekeeper's cost
  would end the story but is the system's and never tried. The gatehouse fixture gains a third choice, "Face the
  gatekeeper", an encounter whose cost ends the story with no roll, for the last case.
- `SessionEndingTest` (`application/usecase`, 11): `endsEarly` on the road, the fight (its one choice ends it, nothing
  else carries on), the goblins' cost, the hallway, an ended ambush; `ending` for the safe road by its title, the
  village by its name in words, none under way, none at a dead end; `picture` on the road and none in the fight.
- `PresentationTest` (4): a title kept; a name of several words and of one made readable; the maps copied.
- `ScenePresentationTest` (`content-yaml`, 4): a title written; none written; a painting under its plugin's folder; a
  picture that is no painting shows nothing.
- The black box's `Lands` and `Visit` fakes and the other `Session` fakes fill the new members.

### Mutation round

A scratch script, not kept, planted 30 mutants over the engine side and the UI, each alone, and ran its module's
tests. Of the engine's ten, eight were killed at once (a dead
end counted, `endsEarly` kept when every choice ends, an ending given for any end, the title fallback not capitalised
or keeping its dashes, the painting's path missing its plugin's folder, the black box dropping `endsEarly` or
`ending`). Two lived and are killed: `endsForCertain` counting a roll (now killed by the haunted house's cellar lock, a roll
that comes to an ending) and counting the system's decisions (now killed by the gatehouse's gatekeeper, a cost that
would end the story with no roll). Of the UI's twenty, nineteen were killed; the one that lived, the game screen's
check that no digit picks behind the early-ending question, was dropped, since the question's dialog holds the
keyboard and the holder takes nothing while asking. The validator's fix round is in `ui-slices.md`'s "U2 in detail".

### For the D&D track

- `Session` has three new members; a D&D test's fake `Session` gives `emptySet()`, `null` and `null` unless it tests
  them.
- `BoundTable` takes a `Presentation`; D&D's composition root hands it the content's
  (`content.presentations.getValue(id)`), as `installed` does. A test may give `Presentation(emptyMap(), emptyMap())`.
- When rests or the system's actions are folded into the scene's decision, as the old game did, `endsForCertain` must
  try only the scene's own choices, as the old screen did; a rest that ends nothing is harmless, but an action that
  ends the story with no roll would be put to the player.
- D&D's own decisions (a cost, a reaction) are never tried for `endsEarly`.
- `PicturePath`, `Picture` and `ReadPicture` are imported from `application.port.input.picture`.

## 45. U2b, the scene's title, in detail

What U2b's game screen needs of a run that U2a did not give: the title of the scene the story stands in, for the
caption under a painting shown whole on the left page (`ui-decisions.md`, decision 7) and for the window's title. The
UI's half is in `ui-slices.md`'s "U2 in detail", under U2b.

### The API

```kotlin
// application.port.input.play
interface Session {
    /* … as before */
    val sceneTitle: String?   // the scene's own title, or its name read as words; none before it has come to one
}
```

`BoundSession` fills it from its table's `Presentation` (`presentation.title(scene)`, section 44), as `ending` is
filled. The black box's `Visit`, the bot's `Walk` and the UI's `Walk` fakes give it.

### Decisions

- **A scene's title is its own, or else its name read as words**, as the old game named a scene for its window's
  title (each dash a space, the first letter a capital); `Presentation.title` already does this for `ending`. So a
  d6 run, whose packs write no titles, is titled by its scene's name ("Safe road").
- **It is read while the story goes on and once it has ended**, unlike `ending`, which is only an ending's.

### Oracle

The old engine's scene title for the window (`sceneTitle`: the scene's title, or its id with each dash a space and a
capital first) is `Presentation.title`'s, already checked against it in section 44. `SessionEndingTest` expects the
fight's own title, "Ambush", and the road's name read as words, "Road", from the ambush's presentation fixture.

### Tests

- `SessionEndingTest` (`application/usecase`, +2): the fight titled by its own title; the road, which writes none,
  by its name read as words.

### For the D&D track

- `Session` has one new member; a D&D test's fake `Session` gives `null` unless it tests it.

## 46. U3, saves, in detail

What U3's screens need of the engine: every adventure's saves listed with what each shows, one thrown away, the run
kept after each answer, and a run started again. The UI's half is in `ui-slices.md`'s "U3 in detail". Built as U3b
on `claude/kotlin-rewrite`.

### The API

```kotlin
// application.port.input.save
data class SaveCard(val kind: Kind, val savedAt: Instant, val scene: String?, val picture: PicturePath?, val hero: String?, val ended: Boolean) {
    enum class Kind { Autosave, Manual }
}
interface Autosave { operator fun invoke(session: Session): Saved }     // under SaveName(adventure, "<seed>-autosave"); five kept
interface ListSaves { operator fun invoke(): List<ListedSave> }        // newest first
sealed interface ListedSave { val name: SaveName
    data class Kept(override val name: SaveName, val adventure: AdventureCard, val card: SaveCard?) : ListedSave
    data class Damaged(override val name: SaveName, val said: String) : ListedSave   // neither card nor text reads
}
interface DeleteSave { operator fun invoke(name: SaveName): Deleted }
sealed interface Deleted { data object Gone : Deleted; data class NotDeleted(val said: String) : Deleted }

// application.port.input.content
interface RestartRun { operator fun invoke(session: Session): Started }  // the run's adventure and settings, the next seed

// application.port.output
interface SaveStore {
    fun write(name: SaveName, text: SavedText, card: SaveCard): Saved     // was write(name, text)
    fun read(name: SaveName): Read
    fun list(): List<Listed>                                              // Carded, Bare, Unreadable
    fun delete(name: SaveName): Deleted
}
```

`SaveRunService` and `AutosaveService` take a `Clock` (the system's unless given) and write the card with the save:
the session's scene title, its painting, the first sheet as the hero ("Title, subtitle · value label", the subtitle
left out when it repeats the title, none with no party), whether the story has ended, and the time. `AutosaveService`
keeps each run under its own name, `<seed>-autosave`, then throws away all but the five newest autosaves (below).
`ListSavesService` reads `ContentSource.adventures()` only when something is kept, and gives a save of an adventure no
longer installed a card titled by its id, so it can still be deleted. A save whose card cannot be read is read as text
(`SaveStore.read`, nothing replayed): when the text reads it is listed as kept with no card, since it may still load;
when it does not, it is `Damaged`, with what the store said of the text. `RestartRunService` reads the settings from
the run's first input, its start. `RestartRun` sits in `content`, beside `StartRun`: `save` names `content` and
`play`, and `content` naming `save` would make a cycle.

`FileSaveStore` keeps each save's card beside it, in `<file>.card`, JSON written by `json.store.SaveCards`: `kind`
("autosave" or "manual"), `savedAt` (ISO 8601), `scene`, `picture` and `hero` when shown, and `ended`. A field it does
not know is passed over, so a later card with more on it still reads. It writes the save first, replaced whole, then
its card, replaced whole: a save that cannot be written leaves the save before it and its card as they were, and a
card that cannot be written once its save was is thrown away where it can be, so the save is still `Kept` and is
listed with none rather than by the card of the save it replaced. Two files cannot be replaced in one step, so a crash
or a power cut between the save and its card leaves the new save shown by the card of the one before, until it is
saved again; the save itself is whole either way. `list` lists only what it would have written: a
folder named by an adventure id, under the root (a link out of it is not followed), and in it a save file whose name
decodes to a save's name that encodes back to the same file name, so a half-written `.tmp`, a file named by hand or a
stray `%` is never listed. A missing card is `Bare`, a card that does not read `Unreadable`. `delete` throws away the
save, then its card, so a save that cannot be thrown away keeps its card; a card left behind when it cannot be thrown
away is never listed, and the next save under its name replaces it. A name too long to keep, or an adventure with no
folder, is already gone.

### Decisions

- **The card is kept beside the save, not inside it.** Slice 28's format (and the golden saves of `EveryKindTest`
  and `D6SavedAsJson`) stays byte for byte as it was; listing reads small cards, never a run. This departs from the
  plan's row "28's format holds it" (`ui-slices.md` 4.2): no save format changes, so no `SAVE_FORMAT_VERSION` step.
- **"Damaged" means neither the card nor the text can be read** (fix round; before it, a torn card alone). The old
  game called a save damaged when the save itself would not open. Here a save whose card reads but whose text is
  garbled lists as a normal card and says why when loaded (`Restored.NotRead`, `Refused`); one whose card is torn but
  whose text reads lists as a save with no card, to be loaded or deleted; only one whose text cannot be read either
  is damaged, to be deleted.
- **One autosave per run, like the old game** (fix round). U3b kept one autosave per adventure, so starting again,
  or taking up another run, and answering once wrote over the only save of the run before; that departure is
  removed. Each run is autosaved under `<seed>-autosave` in its adventure's folder (the old game's
  `<adventure>-<seed>-autosave` in its one folder of saves), and only the five newest autosaves of every adventure
  together stay, the run's own among them: the oldest of the others go first, those with no card (so no time) before
  any with one, ties by adventure id and then name, the last first. The player's own saves are never thrown away, nor
  a single `autosave` an earlier build of this slice left, which keeps listing (nothing shipped, so nothing migrates).
  Two departures: the old game pruned only when a run started, the only time a new autosave appeared there, and here
  a run is first autosaved after its first answer, so the pruning follows every kept autosave; and the old game left
  ties in the order its folder listed them. As there, an old autosave that cannot be thrown away is left, and the run
  is kept all the same.
- **Ties.** Saves kept at the same instant are listed by their adventures' ids, then their names, the last first, by
  `String.compareTo`, which compares UTF-16 code units (a character past the Basic Multilingual Plane sorts by its
  surrogates, not its code point). The old game broke ties by its file path with `localeCompare`, which differs where
  one id begins another (`the-ring` and `the-ring-2`). Two saves in one millisecond are not something a player makes.
- **What the card shows is d6's and the shared view's.** The level, the hit points as their own field, and the
  difficulty's label are owed to D&D (below); the hero's first figure stands in for HP today.
- **A save older than its content says so once** (the U3 row) is not built: there is no content hash to compare yet
  (14.5, Later).

### Oracle

The old shell's list order (newest `savedAt` first, those with no time last) and the relative times and dates the
saves screen shows (`ui-slices.md`, "U3 in detail") were run in Node 26. The card's hero line follows the old
`saveHeading` ("Character, Kind · Level n · value label") with what the shared `Sheet` holds.

### Tests

- `application/usecase`: `SaveCardTest` (14: kind, time, scene, painting, the hero in four shapes, no party, ended),
  `AutosaveTest` (12: the run's own name, another run beside it, the cap of five, across adventures, ties, the
  player's saves and the old single autosave never thrown away), `ListSavesTest` (14: order, ties, bare, damaged, a
  torn card whose text reads or does not, an adventure not installed, nothing read when nothing is kept),
  `DeleteSaveTest` (3), `RestartRunTest` (4); the fakes `SaveChest` and `RefusingChest` list and delete.
- `adapters/output/save-json`: `SaveCardsTest` (6, a table of 16 texts that are no card), `FileSaveStoreListTest`
  (12: listing, cards missing, torn or replaced, files not its own, links out, deleting), `FileSaveStoreFaultsTest`
  (5: a folder full of things where a save or its card would be written or thrown away, so one step fails); the
  store's tests pass a card.
- `app/headless`: `AutosavedRunsTest` (5, the real wiring over files: the file `goblin-ambush/bot-0-autosave.json`
  and its card, a restart and an earlier run taken up each leaving the other run's autosave, the sixth run dropping
  the oldest, a cardless autosave dropped first).
- The mutation round planted 13 defects here; the four that lived (a blank title, a restart after answers, a file
  named by hand on a disk that ignores case, a card left from the save before) each have a test now. The fix round
  kills the one left (a card that cannot be written after its save was fails the save, M13) with a folder where the
  card would go. Still untested: the atomic move and the flush to disk when a save is replaced (M2, M3), which need a
  disk that fails or loses power mid-write; no fault-injecting seam was added for them.

### Fix round

The validator failed U3; what it found and what changed, the screens' half in `ui-slices.md`'s "U3 in detail":

- **A new run wiped the old run's only save.** One autosave per run now, five kept (Decisions, above). The tests:
  `AutosaveTest`'s five new ones and `AutosavedRunsTest`.
- **The store's order** contradicted "kept as it was" (`Saved.NotKept`, `Deleted.NotDeleted`): a save is written
  before its card, and thrown away before it (above). `FileSaveStoreFaultsTest`.
- **A torn card read as a damaged save**: its text is read now, and it loads when it reads (above). `ListSavesTest`.
- **Plugin ids that Windows cannot hold as a folder's name**: `PluginId` refuses an id ending in `.` and one Windows
  keeps for a device, with or without an extension (`con`, `prn`, `aux`, `nul`, `com0` to `com9`, `lpt0` to `lpt9`,
  `nul.x`): an id names the folder its saves are kept in, and Windows drops a trailing dot and opens a device for
  those names. A deliberate difference from the old game's pattern (`[a-z0-9][a-z0-9.-]*`), which allowed them;
  `com0` and `lpt0` are refused too, as Windows' own list names them. Every id of the shipped plugins, d6 and the tests
  still reads; the ids of the owner's books are not read here (`books/` is never read for this work), so a book plugin
  with such an id would now be refused when scanned, a risk to check there. A save's own name is not checked so: a
  name `con` would be written as `con.json`, which Windows refuses, but the game names saves only by their time and a
  run's seed, so none comes from the UI.
- **Ties "by code point"** were by UTF-16 code unit, as `String.compareTo` compares; the words are fixed (Decisions).
- **The desktop's folder of saves** took an empty `APPDATA` or a relative `XDG_DATA_HOME` (`savesFolder`): only a
  whole path is taken now, else the folder under the home. `SavesFolderTest`.

### For the D&D track

- `DndRecords`' slice writes the D&D card's fields: the hero's level and kind, hit points, and the difficulty's label,
  added to `SaveCard` as optional fields (with defaults, so a card written before reads) and to `SaveCards` under new
  names, never by changing the ones here. Until then a D&D save's card shows the first sheet's title, subtitle and
  first figure.
- A D&D test's fake `SaveStore` implements `list` and `delete`.

## 47. U4, the journal's story and leads, in detail

What U4's journal needs of the engine: everything told since the run began, so the journal survives a load, and the
clues found. The UI's half is in `ui-slices.md`'s "U4 in detail". Built as U4a on `claude/kotlin-rewrite`.

### The API

```kotlin
// application.port.input.play
interface Session {
    val story: List<Line>   // every line told since the run began, told whole again after a load or a replay
    val leads: List<Lead>   // the clues found, those of one secret together, the newest secret first
}

// application.port.input.shown
data class Lead private constructor(val clues: List<Clue>) {   // at least one clue, the list copied
    data class Clue(val text: String, val step: Int)              // step: the log entry, so the input, it was found at
}

// run.log
val LogEntry<*, *, *, *, *>.clues: List<StoryEvent.ClueRevealed>
```

`BoundSession.story` tells the whole log's events through the system's `told` and the table's `lines`, as `lines`
tells one answer's. `BoundSession.leads` takes each entry's `ClueRevealed` events with the entry's index as the step,
newest first, and groups them by secret, keeping that order: the newest secret first, and in each its newest clue
first. A clue found twice is there twice. A session's inputs are its log's (`inputs = log.map { it.input }`), so a
clue's step and the UI's count of inputs seen are one unit.

### Decisions

- **`story` is `List<Line>`**, not the plan's `List<String>` (`ui-slices.md` 4.1): the old journal showed the system's
  words beside the scenes, each kind styled apart.
- **The whole story after a load.** The old game kept the journal in the page and, after a load, retold only from the
  last scene; `story` folds the whole log, as the plan's row ("survives a load") asks.
- **Leads as the old game grouped them** (its journal's groups: reversed, grouped by secret). A clue's step is its log
  entry's index, the old game's step.
- **Not in the black box.** `blackbox.md` 1.4 lists the journal and clues as not on the recorded screen; recording them
  would mean recording every case again, and the whole-story difference above would disagree with the old recorder.
  The use-case tests compare them with the old game instead (Oracle).
- **Shortcut**: the whole log is told again at each read (a comment says so in `BoundSession`), read off the thread
  that draws; a long campaign may want it kept on the session as it grows. The journal shows the newest 500 lines.

### Oracle

A Node 26 script over the old engine printed the journal's story (`view.log`) and leads after each command, with a
save and load between: the haunted house's caretaker clue at step 1, the story after a load (the old tail, the
recorded difference), the goblin ambush's whole story with the chronicle's words, and a small test pack of stables
with two secrets, whose leads regroup as a third clue is found. The stables pack is the use-case tests' `Stables`
fixture, written for these tests.

### Tests

- `application/usecase`: `SessionStoryTest` (6: the start, a whole story with the system's words, a turn that tells
  nothing, a load telling the whole story, a load then an answer, a replay equal to the story played),
  `SessionLeadsTest` (6: none at the start, the caretaker's clue at its step, an answer that finds nothing, leads kept
  across a load, the stables' two groups and their regrouping), `LeadTest` (2).
- The mutation round planted 7 defects here (the order, the grouping, the step, the whole log, the clue read, the
  lead's checks); all were killed.

### Fix round

The validator's mutants of a clue order within one answer reversed, of only an answer's first clue kept, and of a clue
found again dropped all lived: no fixture found two clues in one answer or one clue twice. The use-case fixture
`Stables` has a second adventure now, the stables gone over again (`stablesAgain`): the ledger at the gate can be read
again and again (a reveal that loops back to its own scene), the stablehand in the yard gives a clue of the missing
horse and then one of the smuggling in one answer, and the loft's straw the crates and then the bridle, or is set
alight to end the run. The same pack, written as YAML for the old engine, played `0 0 1 0 0` from seed e1 gave
`[[2 ledger, 1 ledger]]` after two answers, `[[4 ledger, 2 ledger, 1 ledger], [4 stall]]` after four and
`[[5 bridle, 4 stall], [5 crates, 4 ledger, 2 ledger, 1 ledger]]` after five, the values the validator found; the
Kotlin answers them alike. `SessionLeadsTest` has three tests more (9): a clue found again kept again, two clues of
one answer the second first, and each of two clues of one answer heading its own lead, the second's on top. Each of
the three mutants was planted alone and made only these fail.

### For the D&D track

- `Session` has two more members: every fake `Session` in a D&D test implements `story` and `leads` (the black box's
  and the bot's fakes give none).
- A line's actor (the old journal's "Ash: …") needs `SystemView.line` to give one; D&D's view is the first with
  speakers, so it is D&D's to add, with the screen that shows it (U8).
- A save older than its content (U3) still needs a content hash, which no port carries (14.5, and `ui-slices.md`'s
  "U4 in detail", Owed).

## 48. The tactics a bot may ask for (D&D track, D30, owner-approved 2026-12-07)

The smart bot plays the player's own decisions with the rule system's tactics, as the old bot's `--smart` did with
`system.tactical` and `decidePolicy`. The owner approved the seam on these terms, and it is built so:

- The kernel's `GameSystem` has `open fun tactical(decision, state, dice): Option.Id?`, null by default, the shape of
  `decidePolicy`: the answer its tactics would give to its own decision, or null where they say nothing. d6 and every
  test system keep the default.
- `domain/run` is unchanged. The usecase's `BoundTable` keeps the system as its tactics when it is set out from a
  system and an adventure (its new constructor, which builds the `Game` itself, so the two cannot disagree; the app
  sets out every table so), and `BoundSession.suggested` asks them of the system's decision the session waits on; a
  scene's choice is the story's and gets none. A table set out from a `Game` alone, as test tables of systems without
  tactics are, suggests nothing.
- The driving port `SuggestAnswer(session, dice)` (`application.port.input.play`), with `SuggestAnswerService` in
  `usecase`, answers through the new `Session.suggested(dice)`, as `AnswerDecision` does through `Session.answer`. It
  only asks: the bot then answers through `AnswerDecision`.
- The dice are the asker's, drawn from the bot's own seed, never the run's; nothing tactics roll is written to the
  run's log, so a save replays without the bot.
- Tests (`SuggestAnswerTest`, over `Fencing`, a usecase test system with tactics or without, in the salle): the
  suggestion drawn on the asker's dice; none from a system without tactics; none for a scene's choice; answering after
  a suggestion plays as answering without one; the session asked is left as it was. The session fakes of the bot, the
  black box and the UI suggest nothing.

## 49. U5, a scene's sound and its recorded reading, in detail

What U5's sound needs of the engine: the sound of the place a scene stands in, where the recorded reading of what it
reads as is kept, and the reading's bytes. The UI's half is in `ui-slices.md`'s "U5 in detail". Built on
`claude/kotlin-u5` (`c6b564e`).

### The API

```kotlin
// application.port.input.sound
enum class Ambience { Wind, Cave, Town, Rain, Storm, Campfire, Sea, Swamp, Temple, Interior, None }
value class SoundPath   // a path inside the storage to an Ogg Opus file (.ogg, any case); parse/of
sealed interface Sound { class Found(bytes: ByteArray); data object Missing }   // Found copies in and out
interface ReadSound { operator fun invoke(path: SoundPath): Sound }

// application.port.input.play
interface Session {
    val ambience: Ambience    // the sound behind the scene as it reads now; None before a scene
    val reading: SoundPath?   // where the recorded reading of what it reads as would be; the file may be missing
}

// application.port.output
interface SoundSource { fun read(path: SoundPath): Sound }
class Presentation(..., ambiences: Map<Scene.Id, Map<String, Ambience>>, readings: Map<String, SoundPath>)
```

`ReadSoundService` hands the path to the `SoundSource`. `content-yaml` gives `FileSoundSource` (`yaml.sound`), a file
of the storage read as bytes, one missing, unreadable, a folder, or reached through a symlink out of the storage
`Missing`, by the same `fileText` the pictures use. `presentationOf` fills the two maps: for each text a scene can show
(its own and each variant's), the sound it names (`ambience:` in its story file, `none` keeping it quiet), else the one
its text suggests, else the sound of the place it stands in; and for every text, `narration/af_heart/<hash>.ogg` under
the plugin's folder.

- **The guess** (`guessAmbience`): the old engine's keyword table, whole words in any letter case, the one named most
  often, the first listed on a tie (weather before places); a wall, floor, door or the like says indoors only when
  nothing else says where; else quiet. The case folds in the pattern (`(?i)`) so only ASCII letters fold, as a
  JavaScript regex without its `u` flag does (`island` spelt with a long s is not an island).
- **The place** (`placesOf`): a scene whose text names no place carries the sound of a scene that leads to it, by a
  `goto` or by a check's result, gone over in order until nothing changes, so a run of talk carries the place it began
  in. One led to only from quiet scenes stays quiet.
- **The hash** (`textHash`): cyrb53 of the text with every run of JavaScript's `\s` characters made one space and the
  ends trimmed, in lower-case hexadecimal, so a text keeps the name the old narration tool gave its clip.

### Decisions

- **A reading is a path, never a voice.** The old game read a scene with no clip through a voice model on the device;
  decision 11 keeps narration to recorded clips, so a path whose file is missing is silence, not an error, and the
  session never says whether the file is there.
- **One voice**, `af_heart`, the only one the shipped clips were recorded in; the old voice picker is not kept.
- **Ogg Opus only.** The shipped adventures' 13 clips were converted once with ffmpeg (libopus, 32 kb/s, mono) and
  added beside their MP3s (`aa030f7`), which the old game still reads; its narration index is unchanged. **Owed**: the
  private books repository's clips need the same one-time conversion there, and a Kotlin narration tool (#240) writes
  Opus from the start.
- **The sound's guess stays in the adapter.** It reads the content's words, so it is the YAML reader's, not the
  domain's; the application only carries the result.
- **Not in the black box**: the recorded screens hold no sound. The tests compare the old engine instead (Oracle).

### Oracle

A Node 26 script over the old engine's `story/ambience.ts` and `story/narration.ts` gave the guessed sound of each
test text (ties, endings, whole words, `ſ`, the indoors words), the places of a small test adventure (talk after a
place, talk listed before its place, a check's result, a scene that names its sound, one led to only from quiet), and
the hash of each shipped text, which names its clip in the shipped narration folders.

### Tests

- `reroll-application/port`: `SoundPathTest` (3), `PresentationSoundTest` (6).
- `reroll-application/usecase`: `ReadSoundTest` (4), `SessionSoundTest` (5: the road heard as its scene sounds, a village
  given no sound quiet, an adventure that gives none quiet, the road read from its recording, the fight with no
  recording having none).
- `content-yaml`: `TextHashTest` (2), `AmbienceGuessTest` (10), `ScenePlacesTest` (8), `ShippedSoundsTest` (5: each
  text of both shipped adventures read from the clip named for it, every such clip there, the goblin ambush in the wind
  but for its camp, the haunted house indoors throughout), `FileSoundSourceTest` (4).
- Every test was proved by planting its defect; one mutant, case folding made Unicode-aware, lived until the test text
  held a letter only Unicode folds.

### For the D&D track

- `Session` has two more members: every fake `Session` implements `ambience` and `reading`.
- A fight's music and its ducking of the ambience (the old game's), and the level-up, rest and shop sounds, wait for
  the screens that show them (U9, U10).

## 50. U6, updates, in detail

What U6's updater needs of the engine and the application. Number 49 is left to U5, which was built beside it. The
UI's half, the installers and the release workflow are in `ui-slices.md`'s "U6 in detail".

### The kernel

`Version` is `Comparable`: one version comes after another by its major number, then its minor, then its patch, each
as a number (1.10.0 after 1.9.0). The update check reads it to offer only a release after the version installed.
`VersionOrderTest` (2) covers each part deciding, a tie, numbers past nine and a sort. No content reads the order yet;
the caret ranges keep their own rule.

### The ports and use cases

```kotlin
// application.port.input.update
interface CheckForUpdate { operator fun invoke(): Checked }       // UpToDate, Ready(Update), Failed(said)
interface InstallUpdate { operator fun invoke(update: Update): Installed }   // HandedOver, Tampered, Failed(said)
data class Update(val version: Version, val installer: Installer)
data class Installer(val platform: Platform, val url: String, val sha256: String, val size: Long)
enum class Platform { MAC_ARM64, MAC_X64, WINDOWS_X64, LINUX_X64_DEB, LINUX_X64_RPM }

// application.port.output
interface ReleaseSource { fun latest(): Latest; fun download(installer: Installer): Downloaded }
interface ThisMachine { val version: Version; val platform: Platform?; fun handOver(update: Update, bytes: ByteArray): Result<Unit> }
```

`CheckForUpdateService` offers the newest release only when it is after the version installed (never the same, never
older) and lists an installer for the machine's platform; a machine with no platform, or a release without its
installer, is up to date; releases that cannot be read are `Failed`, which the UI shows as nothing, so a check never
stops the game. `InstallUpdateService` downloads the update's installer and hands it to the machine only when the
release source gives it `Signed`; `Tampered` and a failed download or start are refusals, and nothing is handed over.
The machine is handed the whole update, so the installer it writes is named for the new version.

### Decisions

- **The signature is checked in the adapter.** The use cases are common code and the JDK's Ed25519 and SHA-256 are
  JVM code, so `ReleaseSource.latest` gives a release only once `latest.json.sig` shows the release key signed the
  exact bytes of `latest.json`, and `ReleaseSource.download` gives an installer's bytes only once their SHA-256 and
  size are the ones listed, and `Tampered` otherwise; the use case never hands over anything else.
- **`latest.json` is signed whole** (the validator's fix round), not each installer: the version the no-downgrade rule
  reads is then the release key's too, so a newer version written over an old release is refused, and an old release's
  file replayed whole offers nothing, since `CheckForUpdate` offers only a newer one. A signature per installer would
  have been one more thing to check for no more safety, so it was dropped before any release used it.
- **No serialization in the application**: `latest.json` is read in `reroll-adapters/output/github-releases`, the fifth
  module the architecture check lets name a serialization library.

### Tests

`CheckForUpdateTest` (8) and `InstallUpdateTest` (6) in `reroll-application/usecase`, over hand-written fakes of both
ports (`ReleaseShelf`, `Computer`): a newer release offered, the same and an older one not, each platform its own
installer, no installer or no platform up to date, a failed reading told, nothing downloaded by a check; a signed
installer handed over with its bytes, a tampered one and a failed download refused and never handed over, a start that
fails told, the installer chosen the one downloaded, the update handed over whole.
The mutation round planted 6 defects here (the version order without its patch, minor before major; the same version
offered, an older one offered, any platform's installer offered; a tampered installer handed over); each was killed by
the tests above and only by them.

## 51. U8a, the seam for D&D's screens, in detail

What D&D's screens (U8) read of a session, built first and alone so the screens can be built in parallel without
editing the port. The UI's half, the recorded fixtures and the omissions are in `ui-slices.md`'s "U8a in detail".
Built on `claude/kotlin-u8-seam` (`9f33415`, `12169f4`, `cfb7712`).

### The API

```kotlin
// application.port.input.shown (every list copied in; every closed set an enum)
class Sheet(actor, title, subtitle, summary, tags, sections: List<Section> = emptyList())
class Sheet.Section(title, layout: Layout /* List, Boxes, Marks */, mark: String?, rows: List<Row>)
data class Sheet.Row(label, value, detail?, note?, marked = false, answer: Answer? = null)
data class Sheet.Answer(option: Option.Id, label, hint: String?, offered = false)
class Card(title, icon: Icon? /* Coin */, lines: List<String>, footer?)
class Shop(merchant, purse, buy: List<Ware>, sell: List<Ware>, leave: Option.Id)
data class Shop.Ware(name, summary, price, note?, option: Option.Id?)   // no option: shown, not offered
class Creation(steps, heading, intro, choices, summary: List<Sheet.Row>, doors, groups, steppers?, hero?,
               review, next?)   // Step, Choice, Door, Question, Group, Steppers, Hero, Review, Next nested
data class Roll(actor, label, math, outcome: Outcome /* Success, Failure, None */)

// application.port.output
interface SystemView<S, F, R, V> {
    fun card(pending: Pending<F, R>, state: S): Card? = null
    fun shop(pending: Pending<F, R>, state: S): Shop? = null
    fun creation(pending: Pending<F, R>, state: S): Creation? = null
    fun roll(event: V, before: S): Roll? = null   // the system's own events only
}

// application.port.input.play
interface Session {
    val card: Card?; val shop: Shop?; val creation: Creation?
    val rolls: List<List<Roll>>   // one list per input, the start first
}
```

`BoundSession` asks the view for the card, shop and creation of the decision it waits on (none once the run has ended),
and for the roll of each event of the system's own, entry by entry over the log, each against the state before it, so a
loaded or replayed run lists the same rolls as the one played.

### Decisions

- **The members answer none by default.** Only D&D draws cards, shops, steps of making a hero and rolls, so d6's
  `D6View`, the test views and `DndView` compile unchanged and answer empty; the D&D track fills `DndView`'s (U10).
- **`party` is no longer a pure pass-through.** A row's answer is a stow, equip, drink or attune the player may give
  from the sheet. The session draws it offered only where the decision it waits on is the sheet's actor's and accepts
  that option; an answer not offered keeps its row only if it has a hint saying why (shown, not pressable), and is
  dropped otherwise. The system says what each row could answer; the session, which holds the decision, says whether
  it can now (`Answering.kt`).
- **Answers are options.** The old build sheet took typed text; the Kotlin `MakeHero` already offers each change as an
  option with the same ids, so every answer the screens send is an `Option.Id` and goes through `AnswerDecision`.
- **Rolls are per input.** The journal's Rolls tab groups them by what the player did; a flat list would lose that.
- **Only the system's own events roll**, as the old game asked only of them: the dice are the system's, and an event
  every system shares (a foe beaten, a fight begun) is the story's. `roll` takes the system's event type, so the
  compiler keeps the shared ones out.
- **A creation has no layout.** The old game drew a step's choices as a list only when none had a summary or picture,
  and every recorded step is cards; the screen slice adds the layout back with its first reader (rule 5).
- **Not modelled** (rule 5, no reader): pictures and looks (shipped content has none), rests (S10 is not built),
  typed names and undo (S8 and D26, Later), a ware's item, a sheet's pinned rows and meter, glossary terms.

### Oracle

None needed for the usecase tests: they check the plumbing over a test system's view (`Chronicle`, `Showcase`,
`Outfitter`), whose values come from the test, not from rules. What D&D shows was recorded once from the old game over
the shipped goblin ambush into `testing/dnd-views` (`ui-slices.md`, "U8a in detail"), for U8's screens and for U10's
check of `DndView`.

### Tests

- `reroll-application/port`: `SheetTest` (+2: sections and a section's rows copied), `CardTest` (1), `ShopTest` (2),
  `CreationTest` (1, every nested list copied).
- `reroll-application/usecase`: `SessionRollsTest` (5: none at the start, spending luck rolled at its own answer after
  the inputs before it and the foes it beats rolling none, the last answer's added, a loaded run's the same, a
  replay's the same, each written out), `SessionDrawnTest` (3: the
  card, the shop and the creation of the decision waited on), `SessionSheetAnswersTest` (4: an answer offered to its
  actor, another actor's not, a hinted one kept and an unhinted one dropped when not offered, none offered once ended).
- `ui-compose`: `RecordedViewTest` (8) and `RecordedCreationTest` (6) read every recorded fixture into the `shown`
  types, and one of each kind whole, written out in the test: the treasure card, Tam's stall, the fight's combat boxes
  and saving throws, every roll, the ways in, the steppers, the hero, the elf's picks, the folded groups, the review.
- The mutation round planted 29 defects (each member answering none, the rolls of the last entry only, the state never
  advanced or folded from the entry alone, the rolls reversed; the party not answered, offered to anyone or whatever
  is offered, an offered answer not marked, a hinted answer dropped, an unhinted kept, a section's mark or the tags
  lost; each list copy; six of the fixture reader's fields). All were killed; the rolls reversed lived until the test
  system rolled more than once for one answer.
- **Fix round.** The validator found 10 of the reader's field mutants alive (a choice's selected and recommended
  swapped, a stepper's minus and plus swapped, a row's detail and note swapped, a ware's option, a door's question, a
  review's change and the hero dropped, a roll's outcome always `None`, a section's mark lost, folded never true): the
  answers test only checked that each answer was among the decision's options. The whole values above were written,
  and all 10, planted again, are caught. With the rolls narrowed to the system's own events, d6 rolls at most once an
  answer, so the rolls reversed within an answer is no longer caught here; U10's check of `DndView` against
  `rolls.json`, whose answers roll up to six times, catches it.
- **Owed to U10 (U8b).** Because the d6 test system rolls at most once for each answer, two defects of
  `Session.rolls` cannot be caught in `usecase`: an answer's rolls reversed, and only the first roll of each answer
  kept. U10 must compare a live `Session.rolls`, played through the goblin ambush to the moment recorded, with
  `rolls.json`, not `DndView.roll` on its own events, to catch both.

### For the D&D track

- `DndView` fills `card`, `shop`, `creation`, `roll` and the sheet's sections and answers (U10), checked against the
  fixtures in `testing/dnd-views`: each holds the decision waited on and the view, shaped like the `shown` types.
- Every fake `Session` implements `card`, `shop`, `creation` and `rolls`.
- `Session.party`'s answers are worked out by the session: a view gives each answer it could offer, with a hint where
  the row should stay shown when it cannot.
- **Open**: the old game kept a potion's Drink at full health among the decision's options, hidden from the list, and
  drew it not offered; `camp.json` and `camp-after-the-rest.json` record it so. The session draws offered whatever the
  decision accepts for the sheet's actor, so `DndView`'s decision leaves a Drink that cannot heal out of its options,
  or the seam gains a disabled answer; U10 settles which.

## 52. The session layer, in detail

What was left of the old session (`createGame` in the old shell) once U1 and U3 had built `SettingsFor`, `ListSaves`,
`DeleteSave` and `Autosave`: taking back an answer, the steps a save's card counts, and the black box's `saves` and
`delete`, so the d6 gate case `saves-listing` passes whole. Built on `claude/kotlin-session-layer`.

### What the oracle showed

- **Autosave.** The old session wrote a run's own autosave, `<adventure>-<seed>-autosave`, after its start, after each
  answer and after an undo, never after a load or a save, and a failed one only warned. U3 built it (section 46) with
  one departure the UI keeps: the window autosaves after each answer, not at the start. The black box now autosaves as
  the old session did, after each start (a restart too) and each answer (each id of an `act`), and an autosave that
  fails leaves the run playing; the corpus cannot tell the start's apart, since no case lists the saves before its
  first answer.
- **Listing.** The old `listSaves` gave every save of every adventure, each with its kind (an autosave when its file
  ends `-<seed>-autosave`), adventure, steps (the log's length: the start and each answer) and whether it ended, read
  from the save's details or else from the save itself; the black box's recorder listed them with the name only for a
  manual save of the adventure played and sorted by each entry's JSON text. The steps were missing here: a card
  (section 46) now counts them (`SaveCard.steps`, optional: a card written before has none).
- **Deleting.** The old `deleteSave` removed the file and its records, so loading it again was "There is no save",
  `noSuchSave`. `DeleteSave` was already so (section 46).
- **`settingsFor`** returned the system's settings, opening the adventure early only to be quicker: U1's
  `SettingsFor`. Nothing to add.
- **Undo** (the old session's `undo`, `canTakeBack` and `undoAllowed`). Refused with "There is no choice to undo."
  while only the start is logged, and with "This difficulty doesn't allow undoing a choice." unless one of two holds:
  the run's start, its settings resolved with their defaults, chose an option marked `undo` (D&D's Story); or both the
  decision waiting now and the one the last answer answered are `revisable` (D&D marks its choice of character, its
  sheet, and the old step-by-step builder's steps while no character exists). It tells the log again without its last
  entry, so the dice stand where they did and the same answer rolls the same again; it does not look at whether the
  story ended, so under Story the answer that ended it is taken back too. After a load the whole log is there, so undo
  works as before it. `oracle/undo.ts` and `oracle/undo-load.ts` (scratchpad of this slice) played the shipped goblin
  ambush from `bot-0` through the old session: ten walks and a save made inside the sheet, loaded and taken back
  (`undo.out`, `undo-load.out`); `UndoOnDndTest` writes each out.

### The API

```kotlin
// kernel.decision
data class Decision<F, R>(…, val revisable: Boolean)        // invoke(…, revisable = false)
// kernel.system
class SystemSetting(id, label, options, default, forgiving: Set<Option.Id> = emptySet()) {
    fun forgives(chosen: Option.Id?): Boolean                 // resolve(chosen) in forgiving
}
// application.port.input.play
interface UndoAnswer { operator fun invoke(session: Session): Undone }
sealed interface Undone {
    data class Back(val session: Session) : Undone
    data class Refused(val reason: Reason) : Undone
    enum class Reason(val said: String) { NothingToUndo, NotAllowed }
}
interface Session { val undoable: Boolean; fun undone(): Undone }   // defaults: false, NothingToUndo
// application.port.input.save
data class SaveCard(…, val steps: Int? = null)               // the start and each answer; none on an older card
// adapters/input/blackbox
class BlackBox(startRun, answerDecision, saveRun, loadRun, autosave, listSaves, deleteSave)
data class KeptSave(kind, name: String?, adventure, steps, ended)
data class Played.Shown(screen, refused, saves: List<KeptSave>? = null)  // Played.Owed is gone
```

`UndoAnswerService` is an object, as `AnswerDecisionService` is: the session knows its run. `BoundSession.undone()`
folds the log without its last entry and tells the lines of the entry now last, as `replayed()` does, so a session
answered and taken back equals the session it was before. The save adapter writes a waiting decision's `revisable`
only when true and reads it as false when it is missing or false, so every save before this slice, and every golden
save, is written byte for byte as it was. D&D's Story is forgiving, and its choice of character and its sheet are
revisable; the old step-by-step builder (the hidden `create` option) is not played in Kotlin, so nothing else is
marked. `SaveCards` writes `steps` after `ended` and reads a card without it as counting none; a count below 1, not
whole or not a number makes the card unreadable.

The black box lists through `ListSaves`: each save as a `KeptSave`, the name only for a manual save of the adventure
played, sorted by the text of its entry as the contract writes it (`{"kind":…,"name":…,"adventure":…,"steps":…,
"ended":…}`, its texts quoted and escaped as JSON escapes a quote, a backslash and a control character), so by kind,
then name, then adventure, then the steps' digits (10 before 9). A save with no card, or a card with no steps, or a
damaged one, stops the listing with words of its own: the corpus has none, and the old game, which read the save
itself for what its details lacked, has no counterpart here without replaying it. `delete` deletes the adventure's
save of that name through `DeleteSave`: deleted, the run is shown as it stands; one the saves could not delete stops
the command with what they said.

### Decisions

- **`Session.undoable` and `undone()` have defaults** (false, and `NothingToUndo`), as `tally` has, because the UI's
  test fakes implement `Session` and `reroll-adapters/input/ui-compose` is being rewritten by the restyle slice and was
  not to be touched here. A session that keeps no log to go back over takes nothing back. Once the restyle lands, the
  defaults can go and each fake say what it means.
- **`steps` is optional on the card**, so a card written before this slice still reads, with its time, scene and hero.
- **The black box autosaves at the start** as the old session did; the window does not (U3's departure, kept). Neither
  is visible in the corpus.
- **A save of another adventure whose id begins with the played one's** was named in the old listing (its path began
  `saves/<adventure>-`); here a name is listed only for the played adventure's own folder. No case has one.
- **Deleting a save that is not there** is `Gone` here; the old storage's remove would have thrown. No case has one.
- **Save format.** No break: `revisable` is written only when true, `steps` is an optional field of the card file.

### Black-box results

- d6 `goblin-ambush/saves-listing` (gate) passes whole, all ten steps: the two saves and the autosave listed after
  the answer (steps 1, 2 and 2), the first deleted, the list again, the first refused as `noSuchSave`, the second
  taken up and played to its ending. `BlackBoxCorpusTest` compares it as recorded.
- Every d6 case of milestone A and the `restart` case still pass; every D&D case compares as before
  (`DndBlackBoxCorpusTest`), autosaving after each answer (its time 5.3 s before, 7.6 s after, on this Mac).
- No case holds an undo: `blackbox/1` has no command for it. The D&D gate cases wait on what they waited on (rests and
  scene actions, S10; the haunted house), none on the session layer.

### Tests

- `kernel`: `SystemSettingTest` (forgiving options resolved over the default, refused when not an option, copied),
  `DecisionTest` (revisable only when asked), `DecisionEqualityTest` (a revisable decision differs).
- `adapters/output/save-json`: `RevisableDecisionTest` (6: written only when true, read back, false and missing read
  as false, words refused where they stand), `SaveCardsTest` (the steps written after `ended`, one step read, null
  read as none, six texts that are no card).
- `application/usecase`: `UndoAnswerTest` (8) and `UndoAnswerForgivenTest` (7) over a new test system, heraldry at the
  lists (an oath sworn once and for all, a crest and a motto that can be gone back over, the heralds' mercy lenient or
  strict): every edge of the two rules, the default and an unknown choice, the same die rolled again, walking back to
  the start, after the ending, after a load, and the lines told again; `SaveCardTest` (the steps of a save and an
  autosave).
- `adapters/input/blackbox`: `ListingTest` (10), `DeletingTest` (3), `AutosavingTest` (6).
- `app/headless`: `UndoOnDndTest` (9, the oracle's walks and the save loaded from files), `BlackBoxCorpusTest`'s
  `saves-listing` played whole.

Mutation pass (one mutant at a time, each module's tests): 13 mutants, all killed: undo allowed at the start; the
last answer's decision or the waiting one not checked for `revisable`; the forgiving rule alone; a forgiving setting
read without its default; the card's steps one too many and a count of 0 read; `revisable` always written; a listed
name kept for an autosave; the listing unsorted; no autosave in the black box; and D&D's choice of character, its
sheet and Story each left unmarked.

### For the D&D track

- A D&D decision that is a step of making something, to be gone back over, is asked `revisable = true`; a forgiving
  setting option names itself in `forgiving`.

