# Technical Design: Re-roll

> **Removed.** All the TypeScript is now deleted from the repository; the tag [`ts-last`](https://github.com/yonatankarp/re-roll/tree/ts-last) keeps the last tree that had it.

> **History.** This is the design of the TypeScript game, which the Kotlin game in `kotlin/` replaced. Its UI, Tauri app, saves, drivers and game tests are deleted; every path and command below refers to the tag [`ts-final`](https://github.com/yonatankarp/re-roll/tree/ts-final) (cc1526809), the last tree that had them. The plugin and content schemas (sections 4, 7 and 8) still describe the files in `plugins/`, which the Kotlin game reads, and section 11 still describes the importer, which now runs in Kotlin (`kotlin/docs/importer-slices.md`, slice 25). The Kotlin design is in `kotlin/CLAUDE.md` and `kotlin/docs/`.

**Status:** Draft for review. The engine, the D&D 5.5e plugin, the importer and the UI are playable in the browser, the Tauri app and the terminal.
**Checked:** 5 November 2026. Package versions came from the npm registry that day. Sections 3, 7.1 to 7.4, 8.12 to 8.17 and 9 were brought up to date against the code on 12 November 2026, and section 3's domain model was written against it on 18 November 2026.

## 1. Goal and assumptions

Re-roll is a single-player game where you join a generated party and play a published-style adventure. Play needs no model; a local model only helps the book importer draft mechanics.

The engine contains no game rules and no adventure content. **Everything specific to a game lives in a plugin.**

**Requirements**
- Adventures and rulebooks are added as plugins, with no engine change.
- The first rule system is D&D 5.5e (2024), including full book content in private local plugins.
- A new rule system can be added later as a plugin, with no engine change. Daggerheart is the known future case.
- It needs no subscription, service account or expensive machine.
- No two runs play out the same way.

**In scope:** the plugin system, and the D&D 5.5e system plugin.

**Not in scope:** implementing other rule systems (the design must allow them, but only D&D is built now), multiplayer, a database, a central plugin marketplace, and live model calls during play. The desktop app's Store installs only from GitHub repos the player adds (see the README). The live model may return later as an optional add-on.

**Assumptions to confirm**
- **Platform:** TypeScript, with illustrated scenes and grid combat for D&D. Free roaming would add map-position state and change the UI, but the rest of the design would stand.
- **Target machine:** the importer's local model must fit in 16 GB of memory, even though this development machine has 32 GB.

## 2. TypeScript best-practice findings

| Topic | Decision | Why | Source |
|---|---|---|---|
| Compiler version | Pin `typescript@~6.0.3`, not 7.0 | `typescript-eslint` declares `typescript >=4.8.4 <6.1.0`, so 7.0.2 is outside its supported range | npm registry, [typescript-eslint](https://typescript-eslint.io/users/dependency-versions/) |
| Upgrade path | Move to 7 when `typescript-eslint` supports it | Community guides say 7.0 has no compiler API yet. I couldn't reach Microsoft's announcement, so this is unconfirmed | Third party: [migration guide](https://github.com/boranfurkan/typescript-7-migration) |
| Strictness | `strict`, `exactOptionalPropertyTypes` and `noUncheckedIndexedAccess`, all set explicitly | The engine looks up content by ID everywhere, so unchecked lookups would be a common bug. The docs mark the first two as recommended, and the third is my choice | [TSConfig reference](https://www.typescriptlang.org/tsconfig/) |
| Syntax | `erasableSyntaxOnly` and `verbatimModuleSyntax`, so no enums, runtime namespaces or parameter properties | Node can then run the source directly | [Node TypeScript docs](https://nodejs.org/api/typescript.html) |
| Import extensions | Write `.ts` in relative imports, with `allowImportingTsExtensions` and `noEmit` in every config | Nothing emits JavaScript, as Node strips types and Vite bundles, so `rewriteRelativeImportExtensions` isn't needed | [Node TypeScript docs](https://nodejs.org/api/typescript.html), [Choosing compiler options](https://www.typescriptlang.org/docs/handbook/modules/guides/choosing-compiler-options.html) |
| Closed sets | `as const` lists turned into Zod enums and inferred literal unions | Replaces enums, and gives runtime checks and types from one definition | Follows from the syntax row |
| Runtime | Node 26.13.0, pinned in `.nvmrc`; `engines` asks for 26 or later, the only major CI tests | Type stripping is stable from 24.12 and 25.2, but older majors go untested | [Node TypeScript docs](https://nodejs.org/api/typescript.html), [Node releases](https://nodejs.org/dist/index.json) |
| Modules | `module: nodenext` for shared code, bundler settings only in the UI | Bundler-only code can fail in Node, while Node-valid code generally works in bundlers | [Choosing compiler options](https://www.typescriptlang.org/docs/handbook/modules/guides/choosing-compiler-options.html) |
| Aliases | No tsconfig `paths`. Plugins import the SDK through the `#sdk` subpath import | Node ignores `tsconfig.json` at runtime, and subpath imports are its supported alternative | [Node TypeScript docs](https://nodejs.org/api/typescript.html) |
| Repo shape | One package, with plugins as folders rather than workspace packages | Node refuses to strip types under `node_modules`, and workspaces link packages there | [Node TypeScript docs](https://nodejs.org/api/typescript.html) |
| Variants | Discriminated unions, plus exhaustive `switch` checks ending in `never` | The handbook recommends a separate type per case over one type with optional fields, and the compiler flags forgotten cases | [TS handbook](https://www.typescriptlang.org/docs/handbook/2/narrowing.html) |
| External data | Parse once at the boundary with Zod, then trust the inferred type | This covers plugins, saves and model output. Community guidance rather than official docs | Third party: [tutorial](https://dev.to/paradane/parse-dont-validate-in-typescript-a-practical-tutorial-1ahc) |
| IDs | Branded types created only through the schema | TypeScript is structural, so a spell ID would otherwise be accepted as a monster ID. Community guidance | [Zod docs](https://zod.dev/) and third-party guides |
| Linting | `strict-type-checked` and `stylistic-type-checked`, plus `switch-exhaustiveness-check`. Pin exact versions | The strict configs aren't stable under semver | [typescript-eslint configs](https://typescript-eslint.io/users/configs/) |
| Formatting | Prettier | The lint presets deliberately leave out formatting | [typescript-eslint configs](https://typescript-eslint.io/users/configs/) |
| Testing | Vitest and `@fast-check/vitest`, with fixed seeds to replay failures | 0.5.0 declares support for Vitest 5 | npm registry, [fast-check docs](https://fast-check.dev/docs/tutorials/setting-up-your-test-environment/property-based-testing-with-vitest/) |

### Versions to start from

| Package | Version | Package | Version |
|---|---|---|---|
| `typescript` | 6.0.3 | `vitest` | 5.1.0 |
| `typescript-eslint` | 8.72.1 | `fast-check` | 4.10.2 |
| `eslint` | 10.14.0 | `@fast-check/vitest` | 0.5.0 |
| `zod` | 4.6.7 | `yaml` | 2.9.1 |
| `prettier` | 3.9.10 | `vite` | 8.3.6 |
| `@tauri-apps/cli` | 2.12.4 | | |

The D&D combat board is drawn with the DOM and CSS animations rather than PixiJS: a grid of a few dozen squares doesn't need WebGL, it saves a dependency, and pictures from the content folders work as plain images.

The app looks like a fifth edition book page. Its fonts are Solbera's CC BY-SA 4.0 recreations of the book fonts (Bookinsanity, Mr Eaves Small Caps, Nodesto Caps Condensed and Scaly Sans), bundled unchanged in `app/desktop/fonts` with their licence and credited in About, because the desktop app can't load fonts from the web and the original fonts are commercial.

## 3. Architecture and layout

```text
engine/                    Knows no game rules and no adventure
  kernel/                  IDs, Storage interface, system and plugin types, dice, events. Imports nothing else in engine/
  story/                   Scenes, clocks, secrets, variants, director, companions, ambience ids, narration clip names
  run/                     Plugin loader, registry, turn loop and saves, which tie kernel and story together
  prep/                    The ModelClient interface and runJob, which the book importer drafts with
  sdk/                     The only part of the engine plugins may import
  shell/                   App UI. Knows no rule system:
    session.ts             The game layer: views, saves, autosave, undo (also used headless)
    shell.ts               Page layout, menus, drawers, the option list
    adventure-picker.ts    Cover cards on the main menu
    load-screen.ts         Save cards
    campfire.ts            Rests from the top bar
    journal-tabs.ts        Story, Rolls and Leads tabs
    shop.ts                The merchant panel
    narration*.ts          Read-aloud with Kokoro-82M, in a worker
    ambience.ts audio.ts sound-panel.ts   Soundscapes and sound settings
    system-ui.ts           The seam a system's UI implements
  platform/                Storage and ModelClient for browser/, node/ and tauri/
  tools/                   check-pack, test bot, headless play driver, book importer logic

plugins/
  systems/
    dnd5.5e/            Code plugin: the D&D 5.5e rules
      core/                Schemas, rules, combat, character building, AI policies, and:
        gear.ts            Treasure, the pack, equipping and attunement
        shop.ts carry.ts   Merchants, and carrying capacity
        rest.ts            Short and Long Rests, and when they're allowed
        legendary.ts       Legendary and lair actions, Legendary Resistance, surprise, fleeing
        targeting.ts       Picking spell targets and aiming areas
        feature-rules.ts class-rules.ts   Mechanics for class features, by id
        import/            Book parsers for the importer
      ui/                  Character sheet, combat board, cues, shop and sound (DOM and CSS)
  rules/
    srd52/                 Data plugin for dnd5.5e
      plugin.yaml
      classes/ subclasses/ species/ backgrounds/ feats/ features/ spells/ equipment/ monsters/ pregens/
  adventures/
    goblin-ambush/         Data plugin, original sample using dnd5.5e
    haunted-house/         Data plugin, original sample using dnd5.5e

books/                   Your book plugins, same structure, excluded from git (its own private repository)
  rules/ adventures/ assets/ library/

app/
  systems.ts               The one static list of system plugins
  desktop/                 Vite entry, styles, fonts, and the Tauri app in src-tauri/
  cli/                     Command-line entry points: play, bot, check-pack, import, narrate

docs/
  technical-design.md      This document
  class-features.md        Generated by npm run class-features (section 8.17)

tests/fixtures/
  system-d6/               Tiny test-only rule system (section 12)
  rules/ adventures/       Data plugins for it. These d6 copies keep proving the engine works with any rule system
```

`app/` is the only place that imports both the engine and system plugins. It passes them to the engine, so the engine never refers to a plugin by name.

### Boundaries, enforced by `no-restricted-imports`

| Layer | May import |
|---|---|
| `engine/*` | Other engine layers, never `plugins/` or `app/` |
| `plugins/systems/<id>/core` | `#sdk` and its own folder. Never the rest of the engine or another plugin |
| `plugins/systems/<id>/ui` | `#sdk`, its own `core`, and UI libraries |
| `app/` | Everything |

**Determinism rules, enforced by lint** in `engine/kernel`, `engine/story` and every `plugins/systems/*/core`: no `Math.random`, `Date`, `fetch` or `node:` imports. Dice come from the seeded generator held in game state.

### TSConfig layout

Each layer gets a config that limits what it can reach:

| Config | Covers | `lib` and `types` | Effect |
|---|---|---|---|
| `tsconfig.core.json` | `engine/{kernel,run,story,prep,sdk}`, `plugins/systems/*/core`, the fixture system in `tests/fixtures/system-d6` | `ES2023`, `types: []` | Can't compile against DOM or Node APIs |
| `tsconfig.tools.json` | `engine/tools`, `engine/platform/node`, `app/cli`, and the Vite, Vitest and Playwright configs | `ES2023`, `types: ["node"]` | Runs directly in Node |
| `tsconfig.test.json` | `tests/`, except the fixture system | `ES2023`, `types: ["node"]` | Tests can read fixtures from disk |
| `tsconfig.ui.json` (added in step 6) | `engine/shell`, `engine/platform/browser`, `engine/platform/tauri`, `plugins/systems/*/ui`, `app/desktop` | `ES2023, DOM`, bundler resolution | Built by Vite |

All four extend `tsconfig.base.json`, which sets `strict` and `rootDir`, and each sets `types` explicitly, so changes in compiler defaults can't alter behavior on a later upgrade.

### File and network access

Only `engine/platform` touches files or the network. The plugin loader, the importer's model jobs and saves depend on two small interfaces, so the same logic runs from a Node command during development and inside the Tauri app. `Storage` lives in `engine/kernel` because the loader needs it, and `ModelClient` lives in `engine/prep`:

```ts
export interface Storage {
  read(path: string): Promise<string | null>;
  replaceAtomically(path: string, contents: string): Promise<void>;
  list(prefix: string): Promise<readonly string[]>;
}

export interface ModelClient {
  complete(request: ModelRequest): Promise<ModelResponse>; // text, finish reason, tokens, duration
}
```

The UI runs in Tauri through `npm run desktop`, which needs a Rust toolchain for development but not for playing. It also runs in a plain browser through `npm run ui`, reading `plugins/` and `books/` through a read-only endpoint on the dev server. A built desktop app has no checkout: it reads the shipped plugins from its bundled resources, and the player's own from a content folder in its app data, laid out like `books/` (see the README). The fs plugin can only read the two content folders. The app's own commands do its writing: saves go to its app data, and **Install from a zip** unzips a plugin or a book into the content folder's `adventures/`, `rules/`, `assets/` and `library/`, with every path checked again in Rust (section 9).

One exception to "only `engine/platform` touches the network": the narration worker in `engine/shell` downloads the Kokoro-82M model from Hugging Face on first use (section 7.3). The Tauri CSP's `connect-src` allows the page only its own origin, the app's IPC, `blob:`, the model's `huggingface.co/onnx-community/Kokoro-82M-v1.0-ONNX/resolve/` path and Hugging Face's file CDN, `*.cdn.hf.co`. The Store's downloads don't go through the page: the app's `store_fetch` command fetches release assets in Rust from `github.com`, or from `api.github.com` with the repo's token.

### Domain model

The project's style is domain-driven design, applied to the code as it stands and step by step, never as a big rewrite. The engine already splits along domain lines, the boundaries above enforce most of that split, and state changes only by folding events. This section names the parts so new code keeps to them. Repositories, service layers and application layers are out of scope.

#### Bounded contexts

| Context | Code | Owns | May depend on |
|---|---|---|---|
| Engine core | `engine/kernel`, `engine/sdk` | Content ids and entries, plugin manifests, the `GameSystem` seam, dice, events, frames, decisions, game state, `Storage` | Nothing. `kernel` imports no other part of the engine, and `sdk` only re-exports `kernel` |
| World lore | `engine/kernel/world.ts`, the world plugins such as `books/worlds/phb-world` | Setting lore under any rule system: places, areas, deities, pantheons, factions, NPCs, peoples, adventures, eras, events, calendar days, phenomena, settings, materials, and rulings. Lore ships in world plugins, which name no system, so any system can load it. Rulings rule on one system's books and ship in its rules plugins | Engine core. World plugins are data and require only other world plugins |
| Rules system | `plugins/systems/dnd5.5e` (`core/`, `ui/`), the rules data plugins such as `plugins/rules/srd52` | The D&D 5.5e rules: content kinds and their schemas, characters, monsters, fights, checks, rests, gear, tactics, and the system's frames and events. `ui/` draws its sheet and board | `#sdk` and its own folder. `ui/` may also use `core/` and the DOM |
| Adventures and scenes | `engine/story`, the adventure plugins such as `plugins/adventures/goblin-ambush` | Scenes, choices, flags, clocks, attitudes, resources, secrets, beats, variants, NPC profiles, companions, narration clip names and ambience ids | Engine core. Adventure plugins are data: they name a system (`system: dnd5.5e@^1`) and the rules plugins they need, and give the system's content by id |
| Run and saves | `engine/run` | Loading plugins into a registry, the turn loop that folds events into game state, saves, replay and migrations | Engine core, Adventures and scenes |
| Model jobs | `engine/prep` | The `ModelClient` seam and `runJob`, for the book importer. It never changes game state | Adventures and scenes |
| UI shell | `engine/shell`, `app/desktop` | Screens, menus, drawers, the option list, saves on disk, autosave, undo, narration and sound. It knows no rule system: a system draws its own parts through `system-ui.ts` | Engine core, Adventures and scenes, Run and saves. Never a system plugin |
| Tools | `engine/tools`, `app/cli`, `engine/platform/node` | check-pack, coverage, the importer's logic, the test bot and headless play | Everything in the engine, including `platform` and the shell's game layer (`session.ts`) for headless play |

`app/` is where contexts are wired together: `app/systems.ts` is the one static list of system plugins. The importer's parsers (`plugins/systems/dnd5.5e/core/import/`) belong to Tools in spirit. They live in the system because they know its schemas.

The lint rules and tsconfigs above enforce these boundaries. Two rules are not yet enforced by them: that `engine/kernel` imports nothing else in the engine, and that Run, Prep and Story never import the shell.

#### Ubiquitous language

Each context's terms are its entity kinds, named the way the code names them. A content id always reads `plugin:kind/name`, where `kind` is the kind's id prefix.

- **Engine core:** content entry, content id, kind, plugin (system, rules, adventure, world), manifest, game state, event, narrative event, frame, decision, option, input, dice.
- **World lore** (`WORLD_KINDS`): `place`, `area`, `deity`, `pantheon`, `faction`, `npc`, `people`, `adventure`, `era`, `event`, `calendar-day`, `phenomenon`, `setting`, `material`, `ruling`.
- **Rules system** (the kinds in `core/index.ts`, with the glossary-shaped kinds from `core/schemas.ts`):
  - Character options: `class`, `subclass`, `species`, `background`, `feat`, `feature`, `pregen`, and `supernatural-gift`, `epic-destiny`, `survivor-talent`, `circle-casting-option`, `beast-shape-list`, `variant-rule`.
  - Things in play: `spell`, `item`, `monster`, `monster-family`, `lair`, `companion`, `table`, `lookup`, `budget`.
  - The world's dangers: `trap`, `hazard`, `poison`, `environmental-effect`, `disease`, `curse`, `dungeon-feature`.
  - Downtime: `bastion`, `downtime-activity`, `lifestyle`, `service`, `renown-track`, `group-patron`, `mark-of-prestige`, `bastion-order`, `vehicle-upgrade`.
  - The rules glossary: `rule-term`, `condition`, `action`, `sense`, `skill`, `creature-type`, `area-of-effect`, `weapon-property`, `weapon-mastery`, `attitude`.
  - In a run: actor (a character, monster, companion or summon), party, side, fight (`combat` in state), turn, round, effect, resource, Concentration.
- **Adventures and scenes:** adventure, scene, choice, check choice, encounter, outcome, flag, clock, attitude, resource, secret, clue, beat, variant, NPC, companion, ending, dead end.
- **Run and saves:** run, save, log entry, replay, migration, format version.

New code uses these words for these things. A new kind of thing gets a kind, with an id prefix, before code refers to it.

#### Aggregates and the events that change them

All state is one `GameState`, changed only by folding events: `applyEvent` in `engine/run/turn.ts` for the engine's, and the system's `applyEvent` (`applyDndEvent` in `core/state.ts`) for the system's. Each part below is folded only by its own events.

| Aggregate | Where it lives | Changed by |
|---|---|---|
| Run | `GameState`: `rng`, `partyIds`, `companions`, `stack` | `runStarted` sets all of it as the run starts, then `diceRolled` (the play dice), `framePushed` and `framePopped` |
| Scene and story | `GameState.story` | `sceneEntered`, `flagSet`, `clockAdvanced`, `attitudeAdjusted`, `resourceAdjusted`, `secretRevealed`, `beatFired`, `restTaken`, `adventureEnded`, and the narrative `encounterEnded` (its outcome) |
| Character (any actor) | `DndState.actors[id]` | The `dnd5.5e:` events that update one actor, such as `characterChosen`, `characterAdvanced`, `xpAwarded`, `rested`, `moved`, `damaged`, `healed`, `hpSet`, `tempHpGained`, `effectAdded`, `effectEnded`, `conditionRemoved`, `concentrationStarted`, `deathSaveRolled`, `stabilized`, `resourceSpent`, `resourceRestored`, `budgetSpent`, `exhaustionChanged`, `treasureFound`, `gearChanged`, `itemUsed`, `traded`, `optionGranted`, `abilityRaised` |
| Encounter | `DndState.combat` | `combatStarted`, `combatEnded`, `turnAdvanced`, `summoned`, `initiativeSwapped`, `damageShareLowered`, `weaponThrown` and `itemPickedUp` (weapons lying on the field), and `damaged` (the rounds since anyone was hurt) |
| Party between fights | `DndState`: `gold`, `shopBought`, `ambient`, `surprise`, `revealed`, `sinceLongRest` | `goldSpent`, `traded`, `environmentEntered`, `surpriseSet`, `squaresSeen`, `timePassed` |

Frames on the `stack` are the steps a run is waiting on, such as `dnd5.5e:attackRoll` or `dnd5.5e:afterMove`. A frame handler reads state and returns events and frames. It never changes state itself. Narrative events (`checkResolved`, `actorDowned`, `encounterStarted` and the rest in `kernel/events.ts`) are how a system tells the story what happened without its knowing the rules. Of them only `encounterEnded` changes story state, through its outcome.

Some events cross aggregates in one fold. `damaged` changes an actor and the fight's count of calm rounds, `weaponThrown` and `itemPickedUp` change an actor and the field, and `timePassed` ages every actor. That is accepted today. A new event changes one aggregate where it can.

#### References by id

Contexts refer to each other's entities by id, never by name or free text:
- Content refers to content by content id (`ContentIdSchema`): an encounter's `monster: "srd52:monster/goblin-warrior"`, an NPC's `statsId`, an item in loot. A kind lists the ids its entries reference (`references` in `contentKind`), so the loader can check that they resolve. A ruling's `about` is a soft link, which check-pack's coverage checks instead of the loader.
- An adventure's own things (scenes, flags, clocks, NPCs, secrets, encounters) have slug ids that are local to the adventure, and the story refers to them by slug.
- State refers to actors by actor id, and to content by content id.

Exceptions in the code today. They stay until the area is touched:
- An entity's own parts are named rather than given ids, and other parts of the same entity refer to them by name: a monster's actions (multiattack, legendary actions), a stat block's forms and shapes, a companion's forms, and a transformation's options.
- `DndState.shopBought` keys a merchant's sold stock by the merchant's name.
- Spell lists of a class, as some rules name them, are "by name after the plugin", and tool proficiencies are keyed by name (`explore.ts`).

#### Event and frame names

Saves store events and frames, so every existing kind keeps its name and payload (see the save rules in `CLAUDE.md` and section 9). That covers both those that already follow this style and those that don't. The naming below applies to new kinds only:
- **Events** are named for what happened, in the past tense, in the domain's words: the thing, then what happened to it (`effectAdded`, `concentrationStarted`, `diseaseCured`). A system's events are namespaced (`dnd5.5e:`). Their payloads carry outcomes, not inputs a reducer would re-derive.
- **Frames** are named for the step the run waits on (`attackRoll`, `aimArea`, `afterMove`). A new frame kind goes into `FRAME_KINDS`.

#### Refactoring as areas are touched

When an issue touches an area, that change brings the area in line with this section: the right context, the context's words, references by id, and one concept per module. There is no separate cleanup pass, and no change that only renames. A file that mixes concepts is split into a folder of modules beside it, one module per concept. The old module stays as a re-export, so imports elsewhere don't change. `core/actions.ts` is split this way into `core/actions/`. Splits move code without changing what it does, and every test passes unchanged.

## 4. Plugin system

### 4.1 Plugin kinds

| Kind | Contains | Loaded | Example |
|---|---|---|---|
| `system` | TypeScript rules and UI | Built in, through `app/systems.ts` | `dnd5.5e` |
| `rules` | Data only | Found at runtime | `srd52`, your `phb24` |
| `adventure` | Data and art only | Found at runtime | `goblin-ambush` |

**Adding an adventure or book means adding a folder, with no rebuild.** Adding a rule system means adding a code plugin and one line in `app/systems.ts`, followed by a rebuild.

**Data plugins can't contain code.** The loader accepts only an allowlist of YAML, text, image and audio formats, and rejects symlinks. SVG is left out because it can carry scripts. This means downloading an adventure can't run code on your machine, and there's no need to load scripts at runtime inside Tauri. If an adventure needs an unusual mechanic, it goes into the system plugin as a new effect.

### 4.2 Manifest

Data plugins have a `plugin.yaml`. A system plugin's ID and version live in `defineSystem`, so it doesn't need one.

```yaml
id: srd52
kind: rules                  # rules | adventure | world
version: 1.0.0
sdk: ^1                      # engine SDK version it was written for
system: dnd5.5e@^1           # the rule system it was written for; a world plugin names none
requires: []                 # such as { plugin: srd52, version: ^1 }
distribution: shipped        # or private
edition: "2024"              # optional; each system says what an unset edition means
precedence: [phb]            # adventures only: plugins whose entries win in this adventure's runs
attribution: >-
  Credit text, shown on the About screen whenever this plugin is loaded
```

### 4.3 Loading

1. Scan `plugins/` and `books/`, plus a user plugin folder in the packaged app.
2. Parse each `plugin.yaml` with Zod, and check that its SDK and system versions match.
3. Sort by dependency, and reject missing dependencies and cycles.
4. A run uses one system. The loader refuses to mix plugins from different systems. World plugins (`worlds/`) name no system, so they load beside any system's plugins, and a run of world plugins alone loads with none (`registry.system` is null).
5. Parse each content file with the schema the system registered for that folder, reporting the file and the path within it.
6. Apply replacements. Because IDs are namespaced, a book's version of a spell declares `replaces: srd52:spell/fireball`. It replaces the whole entry, with no deep merging, and any reference to the old ID resolves to the replacement.
7. Resolve every reference, and report anything missing.
8. Order the plugins by precedence: the adventure being played, then the plugins its `precedence` lists, then the rest by the system's `precedence` rank and ID. `contentIds()` lists entries in that order, so when two books print an entry of the same name, a system takes the first. The D&D system ranks `phb`, `monster-manual` and `dmg` first, then other books, then `srd52`, then 2014-edition books.
9. Freeze the result into a read-only registry.

**Data plugin files are untrusted input.** Asset paths must stay inside the plugin folder, and all text is rendered as text, never as HTML. The same applies to model output.

### 4.4 IDs

IDs are namespaced by plugin and kind, and branded per kind in the system plugin:

```ts
// srd52:spell/fireball, phb24:feat/alert
const idPattern = /^[a-z0-9.-]+:[a-z-]+\/[a-z0-9-]+$/;
export const SpellIdSchema = z.string().regex(idPattern).brand<"SpellId">();
export type SpellId = z.infer<typeof SpellIdSchema>;
```

## 5. The game system interface

This is the seam that keeps rules out of the engine. A system plugin uses `defineSystem`, which infers its types and validates its payloads. The engine sees only opaque, serializable values, so generics don't spread through engine code.

```ts
export const dnd55e = defineSystem({
  id: "dnd5.5e",
  version: "1.0.0",
  sdk: "^1",

  contentKinds: {                    // keyed by folder name
    spells: contentKind({ idPrefix: "spell", schema: SpellSchema }),
    /* ... */
  },
  stateSchema: SystemStateSchema,    // actors and run-level state, checked when a save loads
  eventSchemas: { "dnd5.5e:damaged": DamagedSchema },
  checkSchema: CheckSchema,          // what a scene's check looks like
  encounters: encounterKind({ schema: EncounterSchema }),
  outcomes: { keys: ["success", "failure"] },

  storyEffects: { "dnd5.5e:awardXp": storyEffect({ schema, apply }) },
  storyPredicates: { "dnd5.5e:partyHasClass": storyPredicate({ schema, evaluate }) },
  frames: { "dnd5.5e:resolveAttack": frameHandler({ schema, run }) },

  createRun,            // starting state, including the party's characters
  resolveCheck,         // returns an outcome key, events and frames
  startEncounter,
  applyEvent,           // the only place system state changes
  nextDecision,         // whose decision comes next, if anyone's, with read access to content
  decidePolicy,         // non-player decisions, without a model
  // Still to come: glossary, and importSchemas for the book importer.
});
```

The `contentKind` and `encounterKind` helpers keep each kind's exact type in a closure, so the engine never casts an entry. Today, `defineSystem` holds the slots the loader and checker use, and the runtime slots arrive with the kernel in step 3.

At startup, the engine confirms that every namespaced kind has exactly one handler and that no two collide.

The UI half is registered separately from `plugins/systems/<id>/ui`: sheet view, encounter view, and any decision views the shell doesn't handle generically.

### 5.1 Checking the seam against Daggerheart

Every slot must make sense for both systems. If a Daggerheart cell had to say "not applicable" or use a D&D concept under a new name, that would be D&D leaking into the engine. I checked the Daggerheart cells against its [SRD 1.0](https://www.daggerheart.com/srd).

| Slot | D&D 5.5e | Daggerheart |
|---|---|---|
| Content kinds | Classes, species, backgrounds, feats, spells, monsters | Classes, ancestries, communities, domain cards, adversaries, environments |
| World kinds (engine) | Places and their keyed areas, deities, factions, NPCs, eras, and rulings on the rules | The same kinds, filled by that system's books, and the same world plugins' lore |
| Check | Ability or skill against a DC | Trait against a Difficulty, using a pair of d12s |
| Outcome keys | `success`, `failure` | `critical`, `successHope`, `successFear`, `failureHope`, `failureFear` |
| `nextDecision` | Initiative order, turn by turn | Spotlight moves with the story and roll results, with no initiative |
| `gmOpportunity` event | Failed checks and director moments | Rolls with Fear and failed rolls, where the GM makes a move |
| Actor state | HP, spell slots, exhaustion, action budget | HP, Stress, Armor Slots, Hope, domain card loadout |
| Run state | Initiative order, round number | GM's Fear pool, current spotlight |
| Positions | 5-foot grid | Range bands from Melee to Very Far |
| Damage | Subtract after Resistance and Vulnerability | Compare to thresholds, then mark 1, 2 or 3 HP |
| Recovery | Short and Long Rests | Downtime moves during a rest |
| Advancement | XP thresholds and class levels | Level-up advancement choices |
| Encounter UI | Grid board | Range band view, built by that plugin |

**What this changed in the engine**
- **Outcomes aren't pass or fail.** Each system declares its own keys, and scenes branch on them. A system can also declare groups, such as `success` covering `successHope` and `successFear`, so writers aren't forced to handle every case.
- **The engine has no concept of turns.** It only asks `nextDecision`, which covers both initiative and spotlight.
- **The grid belongs to the D&D plugin.** The engine shell only provides space for a system's encounter view: `app/` passes `mountShell` a board for each system id, and the shell hands it the view, the pending decision and the cues since its last update. A system's `cue` turns each event into plain data to animate, so the board is the only system code that touches the DOM.
- **HP isn't an engine concept.** Damage and health stay entirely inside each system.
- **Clocks stay in the engine.** Daggerheart's countdowns map onto them directly, which suggests that the concept is general enough.
- **Setting lore belongs to the engine.** A Faerûn place is the same under any rule system, so the engine owns its world kinds (`engine/kernel/world.ts`), and lore ships in world plugins (#206): `kind: world` in `worlds/<id>/`, with no `system`. A world plugin holds only world kinds and rulings and requires only other world plugins, and the loader refuses lore in a rules or adventure plugin. Each book's lore is its own world plugin, `<book>-world`, which the book's rules plugin requires and its store package installs, so a lore id reads `phb-world:place/…`. Coverage counts a world plugin's entities as the book whose rules plugin requires it. Rulings rule on one system's books, so they stay in its rules plugins. They are `place`, `area`, `deity`, `pantheon`, `faction`, `npc`, `people`, `adventure`, `era`, `event`, `calendar-day`, `phenomenon`, `setting` and `material`, each in a content folder of its own, such as `places/`. Every entry has an id, name, source, page and text, the same shape as an `automation: text` rule. `page` is optional while the imported library has no printed page numbers. Links are optional: an `area` must name its `place`, a place can sit in another, a deity can name its `pantheon`, and an NPC can name its `faction` and `place`. The loader checks each link like any other reference. A system can't take a world kind's folder or id prefix. Lore is only read, so it stays out of a plugin's save hash. `npm run import:world` drafts an entry for each library heading that coverage says should be one, into the book's world plugin, which it makes when the book has none. It works by code alone: the heading is the name, the text under it is the text, and the links come from how the book nests its headings.
- **Rulings belong to the engine too.** A Sage Advice answer or an erratum is a `ruling` (`rulings/`, in `engine/kernel/world.ts`): text a book prints, whatever the rule system, though what it rules on is a system's spell, feat, feature or monster. Its links are content ids, which the engine can hold without knowing the kinds. So the engine owns the shape, and each ruling book is a rules plugin of its own system. A ruling's `about` lists the entities it rules on. It is a soft link like `library`, not a reference the loader checks: a ruling book would otherwise have to require every book it mentions. Coverage reports an `about` id that no entity has. `npm run import:world` drafts rulings with the other text kinds and finds `about` by code. An erratum's entry is looked up in the book its top heading names. An erratum corrects one book, so it links only to that book's entity. A question rules on the class or feat its section is about, and on the names it prints, read as a reader would: capitalized words, words before "spell", lower-case words that make a whole name, or one lower-case spell after a word such as "by" or "casting". A rules term's name rules on the term's glossary entity where the ruling's edition has one, and never on a spell that shares the name of a term the game explains. The importer also writes each ruling book's `library/<book>/rulings.json`, which maps each section to the rulings on what it describes, holding ids, files and headings only. The book reader shows those rulings in a drawer under the section.
- **The rules glossary belongs to the system.** D&D's terms, conditions, actions, senses, skills, creature types, areas of effect, weapon properties, weapon masteries and attitudes are text kinds of the D&D plugin (`GLOSSARY_KINDS` in `schemas.ts`, folders such as `conditions/`), each entry an id, name, source, page and text. They are lore kinds (`lore: true` on the kind): only read, so out of the save hash, and their names are common words, so coverage links a heading to one only where a rule names its kind. The engine's own values are their names: condition `blinded` is `<book>:condition/blinded` and property `twoHanded` is `<book>:weapon-property/two-handed`. A kind's `keys` list the values the system plays, and coverage reports one that no book has. `npm run import:world` drafts them with the world kinds, leaving a heading's label (`[Condition]`) out of the name. `npm run import -- glossary` writes `library/glossary.json` from them, and the game's term hover reads the entity's text, with More opening the section it describes. A term may name its own books (`books` on `GlossaryTerm`): a creature type reads the Monster Manual's Creature Type section (a `rule-term` there), whose paragraph led by the type in bold the hover adds after the first, as it adds a table row named by the word. A term's word inside a name from the run's content, as Giant in Giant Rat or Fey in a stat block's Fey Step, links nothing: `termFinder` matches those names whole, from `termNames()` in `session.ts`, which reads the names in every entry of a kind that isn't lore.
- **Monster families and lairs belong to the system too** (`MONSTER_TEXT_KINDS` in `schemas.ts`). A `monster-family` (`monster-families/`) is a family heading such as Bandits, and its `members` are the stat blocks and families it holds. A group such as Demons holds none of its own, so its members are the names it lists, with "(all)" naming a family. A `lair` (`lairs/`) holds a lair's regional effects as text, and its `owners` are whose lair it is. Those are the stat blocks under the same family that print in-Lair numbers, or the one it's named for ("Name's Lair"), a stat block before an npc. Both kinds are lore kinds. A 2024 stat block prints its in-Lair numbers and any lair actions itself, so play reads the monster, never the lair. The links sit on the family and the lair, not on the monster, so the stat blocks keep their encoding and their plugin's save hash. The loader checks them as references. `npm run import:world` drafts both kinds and finds the links by how the book nests its headings. A family heading that holds only another book's stat blocks, under the name of that book's family (Basic Rules' Bandits), links to that family on the next run instead of becoming one of its own. The importer also writes each book's `library/<book>/links.json`, holding files and headings only: for each section, the sections of its family, members, lair or owners. The book reader shows them as buttons under the section.
- **What a book describes beside its rules belongs to the system too** (#134–#136): the environment (`ENVIRONMENT_KINDS` in `schemas.ts`: `environmental-effect`, `disease`, `curse` and `dungeon-feature`, registered beside hazards and traps), downtime and the economy (`DOWNTIME_KINDS`: `downtime-activity`, `lifestyle`, `service`, `renown-track`, `group-patron`, `mark-of-prestige`, `bastion-order` and `vehicle-upgrade`), and character options (`OPTION_KINDS`: `supernatural-gift`, `epic-destiny`, `survivor-talent`, `circle-casting-option`, `beast-shape-list` and `variant-rule`). Each entry has the glossary's shape and each kind is a lore kind, so for now they are text that a scene, an encounter or a character can name by id. What a disease, a curse or a gift does in play is later work. A variant rule a run can play is a system setting with `variant: true` (#190), whose id is the rule's entity and whose options are off then on. The setup screen folds these away under "Variant rules" as switches, a save card names only those that are on, and D&D keeps the run's in its state as `variantRules` (`core/variant-rules.ts`). Stats read them through `variantOn(access)`, from the state the engine's context carries and the ui passes along (`playing()`). Encumbrance slows a character carrying over a third of its capacity by 10 feet, and over two thirds by 20 with Disadvantage on Strength, Dexterity and Constitution rolls, in place of armor's Strength score. Skills with Different Abilities lets a scene check that names a skill and another ability (`{ skill, ability, dc }`) add the skill's proficiency, where without it that check is the ability's plain one. Each other variant rule has a one-line reason in `NO_RULES_EFFECT` why it changes nothing here, such as the grid always being on. `npm run import:world` drafts them with the other text kinds, leaving a heading's "Variant:" or price ("Modest (1 GP per Day)") out of the id and name, and writes each book's `library/<book>/kinds.json`, which maps a section to the kinds of the entities it holds, with headings only. The book reader labels the section with them, such as "Disease: …".
- **The director doubles as the GM.** It answers `gmOpportunity` events, which handles Daggerheart's GM moves without a new mechanism.

## 6. Engine kernel

### 6.1 Game state

```ts
export interface GameState {
  readonly rng: { readonly world: RngState; readonly play: RngState };
  readonly partyIds: readonly ActorId[];
  readonly companions: Readonly<Record<ActorId, CompanionProfile>>;
  readonly stack: readonly Frame[];
  readonly story: StoryState;       // scene, flags, clocks, attitudes, secrets, beats, variants, ending
  readonly system: unknown;         // opaque to the engine, checked by the system's stateSchema on load
}
```

World generation and play use separate dice streams, so a change to how a world is generated doesn't shift the rolls of a replayed session.

### 6.2 The turn loop

```ts
export function step(
  state: GameState,
  input: Input,
  context: RunContext,        // registry and the loaded system
): { readonly state: GameState; readonly events: readonly GameEvent[] };
```

**One code path for state:** handlers decide what happens and return events, and the new state is always `events.reduce(applyEvent, state)`. Live play and loading a save therefore can't drift apart. This includes bookkeeping: dice results, pushed and popped frames, and the whole starting state are all events.

**Pending work is data.** Rules often interrupt each other, and callbacks or async code would break saving and replay. So the engine keeps a stack of frames with namespaced kinds, and the owning handler processes each one:

```ts
export interface Frame {
  readonly kind: string;              // "story:resolveChoice", "dnd5.5e:resolveAttack"
  readonly payload: OpaquePayload;    // checked by that handler's schema
}
```

`step` works through frames until the stack is empty or a decision is needed, then waits for the next input. A game can be saved at any moment, including halfway through an attack.

A step that needs the player's answer partway through, as a save that Lucky could reroll, calls the context's `ask`. The engine sets the step aside and keeps nothing it did, not even its dice. It waits on the question, then runs the step again from the start in a `kernel:replay` frame that holds the step and the answers so far. The step rolls the same dice again and reaches the same question, so the answer fits. Handlers have to stay pure for this. Story frames get `ask` too, so a scene's check can ask.

### 6.3 Decisions

All decisions use one interface. The UI answers for the player, the system's `decidePolicy` answers for companions and opponents, and the test bot answers with random valid options. The engine doesn't know which one it's talking to.

Combat AI is plain code rather than a model, so play stays fast and works without one.

### 6.4 Narrative events

Every system must emit these events, so that the director and companions can react without knowing the rules:

| Event | Meaning |
|---|---|
| `checkResolved` | A check finished, with its outcome key |
| `actorDowned` / `actorDefeated` | Someone is out of the fight, or gone for good |
| `encounterStarted` / `encounterEnded` | A fight or similar conflict began or finished. An optional outcome says `defeat` or `flee`, and with none it was won |
| `clueRevealed` | The player learned a secret's clue, with its text. The engine emits this one, when a `reveal` effect fires |
| `levelGained` | A character advanced |
| `itemGained` / `itemLost` | Something changed hands |
| `gmOpportunity` | The rules say the GM may now act |
| `partyDefeated` | The party has lost. The engine ends the run instead of continuing to the choice's next scene |

Systems may emit any further events under their own namespace. Those are saved and replayed, but the engine doesn't interpret them.

## 7. Story runtime

These are generic concepts, and the engine has no knowledge of any particular adventure or rule system.

| Concept | Purpose |
|---|---|
| **Scene** | Text, art and choices, and an optional short `title` for save cards and the window title. A scene with no choices is an ending. Optional `textVariants` replace the text when their condition holds, and the first match wins. Unless it sets `rest: false`, the player may also rest once per visit, from the rests the system allows (`rests`), offered as `rest:` options beside the choices |
| **Condition** | Flags, attitudes, clocks and resources (`atLeast`, `atMost` or both), scenes `visited`, combined with `all` or `any`, plus predicates registered by the system |
| **Story effect** | Engine effects: `setFlag`, `goto`, `advanceClock`, `adjustAttitude`, `adjustResource`, `startEncounter`, `reveal`. Everything else is a namespaced system effect |
| **Resource** | A named party number such as gold, declared with its starting value under `resources` in `adventure.yaml`. It can't go below 0, so a choice that costs something checks the price with a condition first |
| **NPC** | Motives, knowledge, attitude, and a system-specific stat reference |
| **Faction and clock** | Goals that advance with time and player choices, with effects at set thresholds |
| **Secret** | Hidden truth with several clues and unlock conditions, so one failed roll can't end the story. A `reveal` shows the player the clue for the current scene, or the first clue if this scene has none, and never the truth |
| **Variant** | Seed-chosen alternatives, such as who the spy is |
| **Beat** | Event in the director's pool, with conditions and a weight |

A scene's `check` and `results` are the only part tied to rules. The system's schema validates the check, and `check-pack` confirms that each result uses a declared outcome and that all outcomes are covered:

```yaml
- id: road-ambush
  text: Two dead horses block the trail.
  choices:
    - label: "[Perception] Check the treeline"
      check: { skill: perception, dc: 12 }   # validated by the dnd5.5e plugin
      results:
        success:
          - { kind: setFlag, flag: spotted-ambush }
          - { kind: goto, scene: ambush-prepared }
        failure:
          - { kind: goto, scene: ambush-surprised }
```

A choice can carry an `id` (a slug that isn't a number), which is what the player's answer records. Without one its place in the list stands in, so a save waiting inside a choice finds a different one if choices are added or moved above it. An `advanceClock` only moves a clock forward (`by` of at least 1), so no threshold fires twice.

Scene checks are made by the player's character, with the same roll as a check in a fight: Advantage limited to some skills, bonuses limited to a skill or ability, a d20 floor such as Reliable Talent's, a total floor such as Indomitable Might's, half proficiency, and a rescue that adds a die to a failed check. Effects end with a fight, so in a scene only passives and worn magic items' `passives` count. A scene never asks for a tool check yet.

**Encounter outcomes.** An encounter can branch on how it ends, using three optional lists of story effects. These keys belong to the story, and the rest of the entry goes to the system's encounter schema:

```yaml
- id: rearguard
  monsters:
    - { monster: "srd52:monster/goblin-warrior", count: 3 }
  onVictory: [{ kind: setFlag, flag: road-clear }]
  onDefeat: [{ kind: goto, scene: captured }]
  onFlee: [{ kind: goto, scene: back-at-camp }]
```

| Ending | With the list | Without it |
|---|---|---|
| **Win** | The choice's remaining effects run, then `onVictory`. Its `goto` replaces the choice's own | The choice's remaining effects run |
| **Party down, player's character alive** | `onDefeat` runs and the choice's remaining effects are dropped | The run ends in defeat |
| **Fleeing** | The player can flee on their turn. `onFlee` runs and the choice's remaining effects are dropped | Fleeing isn't offered |
| **Player's character dead** | The run ends in defeat | The run ends in defeat |

An outcome with no `goto` leaves the party in the current scene. The engine tells the system what's allowed through the third argument of `startEncounter`, `{ canFlee, defeatContinues }`, and the system reports the ending as an `encounterEnded` outcome, keeping `partyDefeated` for a loss the run can't survive. A system with no such rules can ignore the argument.

**Rests** are the D&D plugin's: its `shortRest` effect spends hit dice between fights. Encounters keep the book's printed monster counts; difficulty settings, not the counts, tune a fight to the party.

**The director** is a plain function that picks the next beat from the eligible ones, using the seed and current state. It also answers `gmOpportunity` events. If an adventure has no eligible beats, the base story continues as written.

**Companions** are split between the engine and the system, so any party works in any adventure:
- **The system** builds the character through `createCharacter`.
- **The engine** holds each companion's name and pronouns. An adventure sets the party's size and who may join with `party: { size, companions }` in `adventure.yaml`; unset, the party is four, drawn from a table of six in `story/companions.ts`. Saves from before #220 also hold a personality, goal, secret and loyalty for each, written for session prep, which nothing reads.
- **Adventures** only offer hooks, such as "a companion with a reason to hate goblins".

**Adventure plugin layout**

```text
plugins/adventures/<id>/
  plugin.yaml
  adventure.yaml    # title, starting scene
  scenes.yaml
  npcs.yaml
  factions.yaml
  secrets.yaml
  encounters.yaml   # validated by the system's encounter schema
  variants.yaml
  beats.yaml
  assets/
  monsters/ equipment/ ...   # optional: any content folder its system registers
```

Published adventures bring their own monsters, NPC stat blocks and magic items, so an adventure can hold any content folder its system registers. These files use the same schemas as a rules plugin and are namespaced by the adventure's ID, so a module needs no companion rules plugin.

An adventure targets one system. Running it under another means a converted copy, as with converting a book at a real table. Conversion note: Lost Mine and Phandelver and Below predate the 2024 rules, so plugins for them need their monsters and rule references updated.

### 7.1 Rests at the campfire

A scene decision also offers `rest:short` and `rest:long`, from the system's optional `rests(state)` hook (`engine/story/runtime.ts`). A rest is allowed once per scene visit (`story.restedIn`) and never on a scene with `rest: false`. Answering one is an ordinary input, so saves replay it.

The D&D plugin (`availableRests` in `core/rest.ts`) allows a Short Rest (1 hour) and a Long Rest (8 hours) at any time out of combat. The rules allow one Long Rest in 24 hours, so a Long Rest within a day of the last one's start first waits out the hours left, and says how many. Nothing but rests passes time, so a party never needs 16 Short Rests to earn its next Long Rest.

`engine/shell/campfire.ts` puts a campfire button in the top bar. Its dialog asks which rest, plays the rest's own questions (such as spending Hit Dice), then lists what came back by comparing each sheet before and after. It knows no rule system. The test bot rests only with `--rests`, and then takes the Long Rest at every scene that allows a rest.

**Gaps:** rests don't advance adventure clocks, and a Long Rest the story triggers ignores the 24-hour rule.

### 7.2 Scene actions from the sheet

A scene decision also offers the system's optional `sceneActions(state, access)` (`SceneAction` in `engine/kernel/system.ts`): things the player may do between the choices, each naming a story effect and its `args`. An action marked `rest: true` is offered only on a scene that allows a rest. Answering one runs its effect through `story:applyEffects`, and the scene's choices come back without entering the scene again. The shell keeps them out of the option list, since sheet rows answer them by the same ids, and the bot never picks them.

The D&D plugin (`sceneGearActions` in `core/gear.ts`) offers, outside a fight, one gear change per item (`equip:`, `stow:`), `drink:` for a healing potion, and `attune:` and `unattune:` only where the party could rest, since attuning takes a Short Rest. Drinking rolls its healing into the `healed` event and uses the potion up with `itemUsed`. Armor and shields the character isn't trained with are never offered to put on, here or in a rest's Change gear.

It also offers (`sceneCastActions` in `core/camp.ts`) `cast:<caster>:<action>` for each party member's spell or feature that heals, cures Exhaustion, gives a Short Rest's benefits or raises the dead, when it can pay for it and someone would gain from it. Between fights it costs its slot, uses and gold, not an action, and reaches anyone in the party. One that goes to a single creature asks whom (the `castOn` frame). An activation marked `outOfCombat`, such as Raise Dead's hour, is offered only here. The player's own show on their spell or feature rows, and companions' on the player's sheet, since only the player's sheet answers. The time a party member has lain dead counts in rest hours (`deadHours`, stopped by Gentle Repose's `reposed`) against a raising's `diedWithin`, and a raising's `ordeal` takes from D20 Tests, one less each Long Rest.

The engine also hands `sceneActions` and the UI's `sheets` the scene the party is in (`SceneHere`: the checks its choices offer now, `sceneHere` in `engine/story/runtime.ts`), so the system offers only what helps here.

**Exploring outside fights** (`core/explore.ts`, #153, #185). A scene check can say what it acts on (`about`: a `lock`, something `stuck`, a `wall`, a `climb`, `water`, a `gap`, a `trap`, something `heavy`, or a `chase`), and a dungeon feature's check carries its own. A `sceneAid` modifier deals with those: it makes the check succeed without a roll (the `obstacleCleared` event), or gives Advantage. It can come from a passive on an item carried, as a Rope of Climbing, or from an effect cast between fights. With `chance` it works only that often, and with `spends` the item is gone once it has, as a Mystery Key. Spells and features that help the player's checks (bonuses, Advantage, `checkFloor`, `expertise` on checks) and `sceneAid`s are offered between fights only where a check here would use them. An activation marked `outOfCombat: "scene"` is offered in any scene and never in a fight, and a spell's `scene` activation is its between-fights mode beside its fight's, as Freezing Sphere's frozen water. Effects cast outside a fight last the scene (`lingers: 0`, ended by the next scene's `timePassed`) or their hours, Concentration included, and Concentration ends when they do. `until: "longRest"` lasts through fights and scenes until a Long Rest. A `holds` modifier carries the pack's load weightless up to its pounds (`carry.ts`). `water` answers an exposure marked `water`, as Extreme Heat. `weather` calms the environmental effects of those kinds of weather, in scenes and in the fights started there. A check's skill adds what it deals with: swaying someone (`influence`: Persuasion, Deception, Intimidation, Performance), seeing through a lie (`truth`: Insight), an animal (`beast`: Animal Handling), finding what's hidden (`hidden`: Perception, Investigation), knowing about something (`lore`: Arcana, History, Nature, Religion) and finding the way (`way`: Survival), so Friends, Zone of Truth, Speak with Animals, the detection spells and the divinations help it. A check can name whom it's made with (`with`: a creature type, a kin such as `dwarf`, a Challenge Rating, `hostile`): Advantage that goes by whom (`advantage.with`) counts only on such a check, and one to influence a Hostile creature has Disadvantage unless the bearer has `cunningSpeaker`. Languages are passives (`languages`), and `comprehension` understands every language; the story predicate `dnd5.5e:understands` tells whether anyone in the party understands one, for a choice that needs it.

**Tool checks.** A check can name a `tool` (with `needs`, it fails without the tool, as a Locked Door's Thieves' Tools: the `toolMissing` event). A tool's `handles` lets its proficiency count on checks about those obstacles while it's carried. Proficiency comes from a class's `tools`, a background's tool (matched by name), and `toolProficiency` passives. Tools match by name, so the SRD's and a book's Thieves' Tools are one tool. A proficient tool adds the Proficiency Bonus, or gives Advantage when the skill is proficient too, and counts for Reliable Talent. A bonus can name its `tool` (or `artisan` for any Artisan's Tools), and `anyTool` makes the bearer carry and be proficient with every Artisan's Tools, as a Manifold Tool. New characters start with their class's and background's tools.

**D20 Test pieces** (#185). `cancelDisadvantage` spends a resource to cancel Disadvantage on a check, save or attack (Drunkard's Luck, `luckyEdge` in `combat/queries.ts`). `naturalOne` makes a save right after a D20 Test of the bearer's rolls a 1, and lands its effects on a failure; that save doesn't set it off again (Echoing Soul, `naturalOneEvents` in `combat/effects.ts`). `initiativeDie` adds a resource's die to Initiative and spends it (Ambush). Advantage with `halfMove` holds only while the bearer has moved no more than half its Speed (Steady Eye). `saveProficiency` with `orElse` gives another save when the character already had the one it gives (Elegant Courtier). A `saveRescue` with `hitDice` and `uses` spends a use of that resource with the Hit Die (Sustained Symbiosis).

**Gap:** attuning between choices doesn't pass the Short Rest's hour.

### 7.3 Narration and ambience

**Ambience.** A scene may name an `ambience` (`wind`, `cave`, `town`, `rain`, `storm`, `campfire` or `none`). Without one, `guessAmbience` in `engine/story/ambience.ts` picks one from words in the text. `engine/shell/ambience.ts` makes each soundscape with Web Audio from looped noise, filters and random one-off sounds, so there are no sound files. A new scene crossfades, and a fight or the narrator ducks it.

**Narration.** `engine/story/narration.ts` names each clip `<voice>/<hash of the text>.mp3` under the adventure's `narration/` folder, so changed text is a new clip. `narration/index.yaml` holds ids, hashes and durations, never text. The loader skips that folder and leaves it out of the plugin hash.

- **Made ahead:** `npm run narrate -- <adventure> [--voice=…]` (`app/cli/narrate.ts`) reads each scene once with Kokoro-82M in Node and encodes it with `ffmpeg`. It runs on book and shipped adventures alike, skips unchanged text, and removes a changed text's old clip.
- **Read in the app:** when a clip is missing, `engine/shell/narration-worker.ts` reads the scene in a worker, a sentence at a time, on WebGPU or else WASM. `narration.ts` reads ahead the scenes the current choices lead to, because a CPU reads slower than speech, and restarts a worker that stays silent too long. If no voice can be had, the controls hide rather than fall back to a system voice.
- **Settings** live in the Sound panel (`sound-panel.ts`), from the game menu.

### 7.4 Adventure covers

The main menu shows each adventure as a cover card (`engine/shell/adventure-picker.ts`) with a title plate under the picture. A cover is an entry in a `books/assets/<folder>/index.json` art index with `cover: [<adventure id>, …]`, or in an adventure plugin's own `assets/index.json`, which has the same entries (covers, chapter plates, monster portraits and tokens). A plugin's index only fills what no book pictures, so a player with books sees the books' art. An adventure with no cover, or one whose picture won't load, still gets a designed card with its title and levels.

A shipped plugin lists every file in its `assets/` in `assets/credits.json` (`file`, `title`, `author`, `source`, `licence` and optional `changes`). `check-pack` fails a file with no entry, and accepts only CC0, CC BY 3.0 or 4.0 and public domain. The About section of a game shows the credits of its plugins. The shipped adventures' plates are public-domain paintings from Wikimedia Commons, and their tokens and battle map use Lorc's and Delapouite's icons from game-icons.net (CC BY 3.0).

### 7.5 Roll history, Leads and rewind

The Journal drawer has three tabs (`engine/shell/journal-tabs.ts`):

- **Story:** the log so far.
- **Rolls:** every die rolled, oldest first, such as "Sera · Longsword → Goblin · 14 + 5 = 19 vs AC 15 ✓". The system writes each line through the optional `SystemUi.roll(event, stateBefore, access)` seam, so the shell knows no rules. A "Why?" button beside the ticker shows the latest choice's rolls. The D&D plugin's saving throws emit a `dnd5.5e:saveRolled` event that only this history reads.
- **Leads:** the clues `reveal` has shown, grouped by secret with the newest first. Only the clue text appears, never the secret.

**Rewind.** A system setting option can set `undo: true`, as D&D's Story difficulty does. Then the game menu offers "Undo last choice" (shortcut `z`). `undo()` in `session.ts` drops the last input and tells the log again (`retell`), as loading does, then autosaves. The dice live in the state, so making the same choice again rolls the same numbers.

## 8. The D&D 5.5e system plugin

Everything in this section lives in `plugins/systems/dnd5.5e`. The rest of the design doesn't depend on it.

### 8.1 Modeling decisions

**D&D classes aren't TypeScript classes.** A `Fighter extends Character` hierarchy breaks on multiclassing, and new books would need new code. Instead:

- **Content is immutable data.** Classes, spells and monsters are validated records in the registry.
- **State is minimal and serializable.** It records what happened, such as choices, damage and spent resources.
- **Derived values are computed.** AC, save DCs, attack bonuses and slot counts come from pure functions and are never stored.
- **Behavior is a fixed set of interpreters.** New content adds data, and only a genuinely new mechanic adds code.

### 8.2 Rules this model must fit

Checked directly against the SRD 5.2 text, because these are the details that would change the schema:

| Rule | Consequence for the design |
|---|---|
| Backgrounds supply ability increases from a list of three, plus an Origin feat, skills and a tool | `Background` holds these, and the increase is a recorded choice |
| Species supply creature type, size, Speed and traits, but no ability increases | `Species` has no ability field |
| All 12 classes gain their subclass at level 3 | Stored per class as level data, not hardcoded |
| Weapons each have a mastery property, usable only if unlocked | Weapon data plus a per-character choice |
| Feats are Origin, General, Fighting Style or Epic Boon | `category` is a required field |
| Only one AC calculation applies at a time | Base formulas are alternatives, and bonuses are separate |
| Advantage never stacks, and advantage and disadvantage cancel | Modeled as flags, not counters |
| Damage order: adjustments, then Resistance (round down), then Vulnerability. Multiple instances count once, and Immunity means no damage of that type | One tested pipeline |
| An effect that forces several targets to save at once rolls its damage once for all of them, and a successful save usually halves it, rounded down | Damage belongs to the resolution, not to each target's outcome |
| Different spells' effects add. The same spell's effects don't combine: the strongest applies, or the most recent if equal | Every active effect has a source ID |
| Concentration save DC is the higher of 10 or half the damage, to a maximum of 30. It also ends on Incapacitated, death or a new Concentration effect | Handled in one rule |
| Exhaustion is cumulative: D20 Tests drop by 2 per level, Speed by 5 feet per level, and level 6 is death. A Long Rest removes 1 | Stored as a level, with effects computed |

### 8.3 Closed sets

```ts
export const ABILITIES = ["str", "dex", "con", "int", "wis", "cha"] as const;
export const AbilitySchema = z.enum(ABILITIES);
export type Ability = z.infer<typeof AbilitySchema>;
```

Skills, damage types, conditions, mastery properties, spell schools, feat categories and rest types all follow this pattern. Conditions and damage types are closed because the rules code branches on them. Content can use them but can't add to them.

### 8.4 Features: the shared building block

Class features, species traits, feats, magic item powers and monster abilities all share one shape, so one interpreter handles all of them.

```ts
export const FeatureSchema = z.object({
  id: FeatureIdSchema,
  name: z.string(),
  text: z.string(),                              // always available to read
  automation: z.enum(["full", "partial", "text"]),
  passives: z.array(PassiveSchema).default([]),   // always-on modifiers
  activations: z.array(ActivationSchema).default([]),
  resources: z.array(ResourceDefSchema).default([]),
});
```

| `automation` | Meaning |
|---|---|
| `full` | The plugin applies the feature completely, or it has no rules effect to apply (an item that only looks, sounds or tidies differently) |
| `partial` | The plugin handles the numbers, and the rest becomes a prepared choice or a note to you |
| `text` | Readable only. `check-pack` reports these |

### 8.5 Classes and progression

```ts
export const ClassSchema = z.object({
  id: ClassIdSchema,
  name: z.string(),
  hitDie: z.enum(["d6", "d8", "d10", "d12"]),
  primaryAbilities: z.array(AbilitySchema).min(1),
  savingThrows: z.array(AbilitySchema),
  proficiencies: ProficienciesSchema,
  multiclass: MulticlassRulesSchema,
  spellcasting: SpellcastingSchema.optional(),
  levels: z.array(ClassLevelSchema).length(20),
});

export const ClassLevelSchema = z.object({
  level: z.number().int().min(1).max(20),
  grants: z.array(FeatureIdSchema).default([]),
  choices: z.array(ChoiceDefSchema).default([]),
  scaling: z.record(z.string(), z.number()).default({}), // such as rage damage
});
```

Choices are first-class data, so character creation, level-up and companion generation all use the same flow:

```ts
export const ChoiceDefSchema = z.discriminatedUnion("kind", [
  z.object({ kind: z.literal("subclass"), id: ChoiceIdSchema }),
  z.object({ kind: z.literal("feat"), id: ChoiceIdSchema, category: FeatCategorySchema }),
  z.object({ kind: z.literal("skills"), id: ChoiceIdSchema, count: z.number(), from: z.array(SkillSchema) }),
  z.object({ kind: z.literal("weaponMastery"), id: ChoiceIdSchema, count: z.number() }),
  z.object({ kind: z.literal("spells"), id: ChoiceIdSchema, count: z.number(), maxLevel: z.number(), list: ClassIdSchema.optional(), schools: z.array(SpellSchoolSchema).optional() }),
  z.object({ kind: z.literal("option"), id: ChoiceIdSchema, count: z.number(), from: z.array(FeatureIdSchema) }),
]);
```

Subclasses have the same level structure and point to a parent class. Species, backgrounds and feats are smaller records that also grant features and choices.

### 8.6 Spells, equipment and monsters

```ts
export const SpellSchema = z.object({
  id: SpellIdSchema,
  name: z.string(),
  level: z.number().int().min(0).max(9),
  school: SpellSchoolSchema,
  classes: z.array(ClassIdSchema),
  castingTime: CastingTimeSchema,
  ritual: z.boolean(),
  range: RangeSchema,
  components: ComponentsSchema,
  duration: DurationSchema,                       // includes concentration
  text: z.string(),
  automation: AutomationSchema,
  activation: ActivationSchema.optional(),        // absent when text only
  upcast: UpcastSchema.optional(),
});
```

- **Equipment** is a discriminated union of `weapon`, `armor`, `shield`, `gear`, `tool` and `magicItem`. Weapons hold their mastery property, and armor holds its AC formula and restrictions. Magic items grant features while equipped or attuned.
- **Monsters** are stat blocks that use the same `FeatureSchema` for traits, actions, bonus actions, reactions and legendary actions.
- **Shared runtime:** characters and monsters use one actor type during play, so a monster's ability works through the same rules as a player's.

### 8.7 Effects

An activation states its cost, targets and how it resolves. Nesting is **deliberately limited to one level**: a resolution holds a list of leaf effects, and a leaf can't contain another resolution. Section 10.1 explains why this matters for the local model.

```ts
export const AmountSchema = z.object({
  dice: DiceSchema.optional(),                 // 8d6
  bonus: FormulaSchema.optional(),             // spellcasting modifier
});

export const DamageSchema = z.object({ amount: AmountSchema, type: DamageTypeSchema });

export const ModifierSchema = z.discriminatedUnion("kind", [
  z.object({ kind: z.literal("bonus"), to: BonusTargetSchema, amount: AmountSchema }), // AC, attacks, saves
  z.object({ kind: z.literal("advantage"), on: RollTargetSchema }),
  z.object({ kind: z.literal("disadvantage"), on: RollTargetSchema }),
  z.object({ kind: z.literal("resistance"), damage: DamageTypeSchema }),
  z.object({ kind: z.literal("vulnerability"), damage: DamageTypeSchema }),
  z.object({ kind: z.literal("immunity"), damage: DamageTypeSchema }),
  z.object({ kind: z.literal("acFormula"), formula: FormulaSchema }),
]);

export const LeafEffectSchema = z.discriminatedUnion("kind", [
  z.object({ kind: z.literal("heal"), amount: AmountSchema }),
  z.object({ kind: z.literal("tempHp"), amount: AmountSchema }),
  z.object({ kind: z.literal("applyCondition"), condition: ConditionSchema, duration: DurationSchema }),
  z.object({ kind: z.literal("removeCondition"), condition: ConditionSchema }),
  z.object({ kind: z.literal("modifier"), modifier: ModifierSchema, duration: DurationSchema }),
  z.object({ kind: z.literal("forcedMove"), feet: z.number(), direction: PushDirectionSchema }),
  z.object({ kind: z.literal("note"), text: z.string() }),
]);

export const ResolutionSchema = z.discriminatedUnion("kind", [
  z.object({ kind: z.literal("automatic"), damage: z.array(DamageSchema).default([]),
             effects: z.array(LeafEffectSchema) }),
  z.object({ kind: z.literal("attack"), attack: AttackDefSchema, damage: z.array(DamageSchema),
             onHit: z.array(LeafEffectSchema), onMiss: z.array(LeafEffectSchema) }),
  z.object({ kind: z.literal("save"), ability: AbilitySchema, dc: FormulaSchema,
             damage: z.array(DamageSchema).default([]),   // rolled once per activation
             onSuccessDamage: z.enum(["half", "none"]).default("none"),
             onFail: z.array(LeafEffectSchema), onSuccess: z.array(LeafEffectSchema) }),
]);

export const ActivationSchema = z.object({
  cost: z.array(CostSchema),                   // action, bonus action, reaction, slot, resource
  trigger: TriggerSchema.optional(),           // for reactions
  targeting: TargetingSchema,                  // self, creatures with count and range, or area
  resolution: ResolutionSchema,
});
```

Anything that doesn't fit becomes `partial` or `text`, and the vocabulary grows only when real content needs it. Unusual spells such as *Wish* may stay `text` or get handwritten code.

Every `switch` over `kind` ends with an exhaustive check, so adding an effect type produces a compile error wherever it isn't handled.

**Test encodings.** I worked these entries through the schema by hand against the SRD text. My first draft couldn't express shared damage rolls, healing dice or ability bonuses on damage, and these shapes are the corrected version. They become permanent test fixtures:

```yaml
- name: Fireball            # automation: full
  cost: [action, slot]
  targeting: { area: { shape: sphere, radius: 20 }, range: 150 }
  resolution:
    kind: save
    ability: dex
    dc: { add: [{ kind: spellSaveDc }] }
    damage: [{ amount: { dice: 8d6 }, type: fire }]
    onSuccessDamage: half
  upcast: { perSlotLevel: { addDice: 1d6 } }

- name: Cure Wounds         # automation: full
  cost: [action, slot]
  targeting: { creatures: 1, range: touch }
  resolution:
    kind: automatic
    effects:
      - { kind: heal, amount: { dice: 2d8, bonus: { add: [{ kind: spellMod }] } } }
  upcast: { perSlotLevel: { addDice: 2d8 } }

- name: Longsword attack    # built by the plugin from weapon data
  resolution:
    kind: attack
    attack: { type: weapon, ability: str }
    damage:
      - { amount: { dice: 1d8, bonus: { add: [{ kind: abilityMod, ability: str }] } }, type: slashing }

- name: Bless               # automation: full
  cost: [action, slot]
  targeting: { creatures: 3, range: 30 }
  resolution:
    kind: automatic
    effects:
      - { kind: modifier, duration: { concentration: true, minutes: 1 },
          modifier: { kind: bonus, to: attacks, amount: { dice: 1d4 } } }
      - { kind: modifier, duration: { concentration: true, minutes: 1 },
          modifier: { kind: bonus, to: saves, amount: { dice: 1d4 } } }
  upcast: { perSlotLevel: { addTargets: 1 } }

- name: Shield              # automation: partial
  cost: [reaction, slot]
  trigger: { hitByAttack: true, targetedBySpell: magic-missile }
  targeting: { self: true }
  resolution:
    kind: automatic
    effects:
      - { kind: modifier, duration: { until: yourNextTurnStart },
          modifier: { kind: bonus, to: ac, amount: { bonus: { base: 5 } } } }
      - { kind: note, text: Magic Missile immunity is not yet automated }
```

Weapon options such as Finesse are handled by the plugin when it builds the attack. On a *Shield* trigger, the plugin holds the hit in a pending frame (section 6.2) and rechecks it against the new AC.

A trigger of `allyAttacked` or `allyHit`, with what the bearer must be `holding`, is a reaction for another creature within 5 feet (or `within`), as Protection gives before the attack roll and Interception after a hit. An ally who can see the attacker takes it as soon as it can, without asking, and the log names it through `budgetSpent`'s `label`.

A trigger of `attacked` is the bearer's own, before an attack roll against it, as Lucky's Disadvantage or Redirect Attack. It's taken without asking once the bearer is at half its Hit Points or fewer, or the attacker has Advantage. An activation's `carrying` names an item the bearer must carry, as Battle Medic's Healer's Kit.

The other reactions are answered in `combat/reactions.ts`, through the same hooks for characters and monsters:

- **A d20 roll, before it lands** (`rolled`): an attack, save or check by the bearer, an ally or a foe, as Bountiful Luck, Second Chance, Boon of Fate or Portent. The response rerolls the die, adds or takes away an amount, or puts the bearer's own d20 in its place. Reactors answer only when that could change the result for their side.
- **A moment**, offered by a `react` frame: damage taken (`damaged`, now from any source, with `within`, `damagedBy`, `melee`), an attack that hits (`struck`) or misses (`missed`) the bearer, a foe hitting someone else (`foeHitsOther`), a Bloodied creature hurt (`otherDamaged`), a walk entering reach (`entersReach`) or ending nearby (`endsMove`), a turn starting nearby (`turnStart`), a save to keep Concentration (`concentrationSave`), and the bearer's own save against a creature's effect (`ownSave`). A `strike` effect answers with one attack, or an Opportunity Attack; `split` halves a creature into two.
- **Before damage lands** (`damaged` with `before`), as Vitality Ward or Elemental Absorption.

The player decides every reaction through a `dnd5.5e:reaction:` decision. The attack roll waits in its payload (`rolled`) until they answer. Saves, checks, damage about to land, falls and a failed save against a spell are asked in the middle of their step through `ask` (`playerTakes`). Monsters and companions decide by tactics.

- **A fall** (`falls`), as Feather Fall: Reverse Gravity's `lift` holds creatures up, and out of reach of those below, until it ends. Then everyone it held falls together (`combat/falling.ts`) and takes 1d6 per 10 feet, unless a `slowFall` reaction catches them. Levitate's `gentle` lift floats them down instead. A creature with a Fly Speed, or a Climb Speed beside a wall (anywhere with Spider Climb's `ceiling`), goes up or down 10 feet for 10 feet of movement, an `aloft` effect with its `mode`. Height counts in reach and Opportunity Attacks. A flyer falls once it's Prone, Incapacitated or can't move, unless it hovers, and once it loses that Speed.
- **A table** on the activation (`table`), as Mythal Ward's, rolled as the reaction is taken. It's taken before a spell attack's hit or a failed save against a spell lands, so a row can turn the spell aside. A walk that enters a reaction's reach stops on that square, takes the reaction, then goes on as a `move` with `rest`.

**Smites and attack-spell riders** (`combat/spell-riders.ts`, `combat/effects.ts`):

- **Damage against one target:** a damage entry's `types` deals the one its target resists least, as Chromatic Orb's chosen type or Shillelagh's Force or the weapon's own. `hurtDie` is the die size against a target missing Hit Points, as Toll the Dead's d12, and `vs` adds dice against creatures of some types, as Divine Smite's against a Fiend or an Undead, which a higher slot doesn't grow.
- **Saves:** a save's `edges` give Advantage or Disadvantage, or a failure or success without a roll, by creature type or size, as Blight's Plant, Shatter's Construct or Ensnaring Strike's Large creature. With `hpAtMost`, the damage lands first and only a target left that low saves, as against Banishing Smite. A smite that asks for a save still doubles its dice on a Critical Hit, unless it is an area round the target.
- **Attacks:** `missDamage: half` deals half the damage on a miss and `onMiss` effects play, as Acid Arrow's splash. A `burst` makes the target and everyone within its radius save, hit or miss, as Ice Knife's shard (frame `burst`).
- **Effects:** `forcedMove` pulls as well as pushes, up to `maxSize`, as Thorn Whip. `reactionMove` with `away` spends the target's Reaction to flee straight from the caster, as Dissonant Whispers. `actionLimit.noOpportunityAttacks` is Shocking Grasp's, and a `once` bonus to saves is spent on the next save, as Mind Sliver's 1d4. `disperse` with `zones` ends those zones in the area, as Sunburst ends Darkness.

**Strike options and attack riders** (`combat/strikes.ts`, `combat/attack.ts`, `weapon-riders.ts`, `combat/queries.ts` `hitFits` and `extraFits`):

- **Which hits:** `afterHit`, an `extraDamage`'s `with` and a `weaponRider`'s `with` share one list of hit kinds: any weapon, melee or ranged, an Unarmed Strike (an attack marked `unarmed`), a Monk weapon, a magic weapon, a Strength-based attack, a Heavy (or Versatile) weapon, a Finesse or Ranged weapon (a feature's attack marked `finesse` counts), or any attack roll.
- **After the hit:** an `afterHit` activation can be `oncePerTurn` (for all its feature's activations, or for every activation sharing a name, as Brutal Strike's and Improved Brutal Strike's), need Sneak Attack dealt (`sneakAttack`) or a hit with one feature's attacks (`withFeature`), and go for another creature `near` the one hit, which with `sameRoll` the same attack roll must also hit, as Sweeping Attack or Wails from the Grave. Its `selfEffects` go on the bearer, as Cunning Strike's Withdraw. The party weighs each option by its worth against what it spends; a slot only goes on a fight that needs one.
- **Before the dice:** an option with `forgo` gives up that many Sneak Attack dice. It's asked as the hit lands with Sneak Attack (decision `dnd5.5e:strike:`), and the dice are dropped before the roll, as Cunning Strike's. One with `forgoAdvantage` is asked before an attack roll that has Advantage, which it then loses, as Brutal Strike's. `strikeEffects` lets a hit take more than one. The options picked travel in the attack's and the hit's `strikes`, and each resolves after the damage as a smite does.
- **Always on:** `extraDamage` adds dice and a `bonus` on every hit it allows (`when: always`), on a natural 20, only on the bearer's turn, in the first round, while each feature in `while` has an effect on the bearer, or against a creature under an effect of the bearer's from `against`, as Divine Fury, Radiant Strikes, Frenzy, Assassinate or Guided Precision. Its `types` deal the one the target resists least. A `weaponRider` gives weapon attacks of a kind a bonus to hit or to damage, more reach (a `reach` attack is melee at any range, as a Reach weapon's 10 feet), or damage types to choose from, as Archery, Dueling, Great Weapon Master, Pact of the Blade, Looming Shadows or Empowered Strikes.
- **On a hit or a miss:** a `damageRider` with `with` and no `damage` answers any such hit, and with `opportunity` only an Opportunity Attack's, as Eldritch Strike or Relentless Avenger. A `missRider` marks the creature missed, as Studied Attacks. `attackAdvantage` can be against a creature the bearer marked (`marked`, Precise Hunter) or one yet to act in the first round (`unacted`, Assassinate).
- **Small pieces:** `beforeAction` holds an activation to before the bearer's action, as Reckless Attack. An amount's `halfDice` rolls half its dice, rounded up. A formula's `abilityScore` is a score itself, as Overwhelming Strike's. A `duel` that's `unleashed` keeps the target near nothing, as Goading Attack.
- **Options chosen when gained** (`stats.ts` `withVariant`, `character.ts` `levelChoices`): a feature's `variants` are options printed inside it, each with its passives, activations and resources. A level granting it asks a `variant` choice, answered by a `variant` answer on that level (the first when none was given, as in a build from before). `variantPicks` gives several and more at later levels (Arcane Shot); `follows` takes the pick of an earlier feature instead of asking (Improved Blessed Strikes, Perfected Armor), and a picked variant's `replaces` drops the followed feature's activations of those labels. `variantSwap` lets the player change it between fights after a rest (`swap.ts`), as Hunter's Prey or Armor Model. A feature's `overrides` drops another feature's activations of some labels while the bearer has it, as Envenom Weapons' Poison for Cunning Strike's.
- **More after the hit:** `trigger.following` offers an option right after another feature's or spell's option lands on the same hit (Stalker's Flurry after Dreadful Strike, Elemental Smite after Divine Smite). `ownTurn`, `charge` (a straight walk toward the target, recorded from the last walk), `dealing` (a damage type the hit can deal) and the activation's `withShield` gate an option. One aimed at the bearer itself (`self`) lands on the bearer. `alsoStrikes` makes a feature's option land on another creature too (Death's Lament, Versatile Trickster). A second strike option sharing a once-a-turn name rolls no damage (`noDamage`), so Improved Brutal Strike's die comes once. `keepsHidden` re-hides an attacker that struck from hiding (the hit's `hidden`) until it ends the turn out of cover, as Stealth Attack. `weaponDie` deals one of the weapon's dice (Orcish Fury), `weaponDamage` a replaced shot's weapon damage (Piercing Arrow).
- **Misses and masteries:** `missBoost` adds a die to a missed roll, spent only if it then hits (Homing Strikes); `missReroll` rolls a miss again with Advantage, once a turn, for a resource or a Bonus Action, or at another creature (`newTarget`, Curving Shot), through decision `dnd5.5e:missReroll:` and frame `missReroll`. `masterySwap` asks which mastery a hit uses (decision `dnd5.5e:mastery:`, Tactical Master); `extraMastery` adds Push or Topple on the bearer's turn (Battering Roots).
- **Effects on the target:** `exposed` doubles the next hit from the caster's side, `hitDamage` dealt by the caster's `side` (or the caster, `once`) is spent by the hit and can `retype` it, `weakened` halves the bearer's weapon damage (except against its caster), `moveDamage` hurts its first walk each turn, `sightLimit` stops sight, `coating` makes the next damaging weapon hit bring a save (a Poisoner's dose), and `disarm` drops the weapon a creature holds. An activation's `oneTarget` keeps its effects on one creature, `transfers` moves them as that creature drops, and `endsAffliction` ends what its `afflicted` names (Quivering Palm). A damage entry's `except` spares creature types; an `actionLimit`'s `oneThing` allows one of moving, an action or a Bonus Action (Daze).
- **Bearer passives:** `weaponRider` takes `ownTurn` and `attackMod`; `spellDamage` adds to a spell's damage once a turn; `cantripRider` takes a class `list`, `range` and `selfEffects`; `sneakOpening` allows Sneak Attack without Advantage; `extraAttacks`, `firstTurnSpeed` and `attackSpeed` add attacks or Speed; `hew` readies a Bonus Action attack after a crit or a drop; `mountedCombatant`, `martialTraining`, `grappleDamage`, `crossbowDualWielding`, an `overcomeResistance` with `sources`, `criticalRange` and `onKill` limited to a marked foe, and the hit kind `pactWeapon` (the first melee weapon held) do what their names say.

**More attack-spell riders** (`combat/spell-riders.ts`, `combat/attack.ts`, `combat/effects.ts`, `combat/fear.ts`):

- **Dice:** an amount's `explode` adds a die for each highest face, up to a formula, as Sorcerous Burst's. A damage entry's `rolledTypes` takes its type from a die's face, the one the target resists least, and the hit's other damage takes it too (Chaos Bolt). `only` deals it only to some creature types, `shapeShifted` only to a creature in a shape not its own, and `tempHp` gives the attacker its damage as Temporary Hit Points.
- **Leaps:** an attack's `leap` makes a new roll at another creature near the one hit when two of its first damage's dice match, as often as the slot's level with `max: slotLevel` (Chromatic Orb) or without limit (Chaos Bolt). The hit's `leapt` lists who it struck, and frame `leap` picks the nearest foe left.
- **Weapon attacks a spell makes:** the attack roll carries the spell (`spell`), so the spell's other effects land only on a hit (Booming Blade's `moveDamage` with `once`). A `splash` deals damage to the nearest other foe beside the target, growing with `perTier` (Green-Flame Blade).
- **Saves:** a save's `damageWithin` waits on where its pull leaves the target (Lightning Lure), and its `burst` explodes round each target once it has saved, `others` sparing the target, `everyone` of either side and `dropped` with Disadvantage when the spell dropped the target (Detonate). An applyCondition's `escape` is a check against the save's DC, by the creature as an action or by another within 5 feet (Ensnaring Strike), through the `collect` and `shake` tactics.
- **Granted actions:** a cantrip's granted action grows with its tier (Produce Flame), a granted reaction answers as any reaction does (Fount of Moonlight), and one that `dismisses` ends its spell (Holy Weapon). An activation's `teleportAfter` teleports the caster beside its first target once its attacks are made (Steel Wind Strike).
- **Small pieces:** `hitDamage` takes `oncePerTurn`, `melee`, and `ammunition` with `uses` drawn by each attack (Flame Arrows). Disadvantage with `weapon` waits for a weapon attack (Frostbite); `forcedMove` can go a `random` way (Infestation); a line can be `width` wide; `unprovoking` lets the bearer walk past foes (Zephyr Strike); a finesse weapon a spell makes swings with the better of Strength and Dexterity, with `shadowAdvantage` in Dim Light or Darkness (Shadow Blade).

**Magic weapon riders** (`variants.ts`, `stats.ts` `weaponActivation`, `combat/attack.ts`):

- **Carried into the weapon:** a weapon-category or staff magic item's `hitSave`, `hitEffects`, `natural20`, `breaksConcentration`, `vs`, `thrown`, `classAbility`, `sworn` and `abilities` go into the weapon made from it, and then into its attack, only while its magic works. Its `hitDamage` with no type deals the weapon's own, and `weaponDie` is one of the weapon's dice. `damageType` and `addProperties` change the weapon itself (Sun Blade).
- **On a hit:** an attack's `onHitSave` takes `only`, `hpAtMost`, a `resource` a failure spends, a `radius` round the target (Hammer of Thunderbolts) and `allHit` once each projectile has hit (Tentacle Rod). `natural20` adds damage, effects and a save on a 20, or any Critical Hit with `critical`, and can need another item attuned (Giant's Bane). `vs` adds to hit against creature types (Mace of Smiting); `slay` takes `creatureTypes` and `behead` kills unless the target is spared, immune or spends a Legendary Resistance (Vorpal Sword).
- **The bearer's choices:** an item's strike options answer only hits with that item (`queries.ts` `itemFits`), as a Staff of Striking's charges. A trigger's `critical` makes the hit a Critical Hit before the damage (decision `dnd5.5e:strike:`, frame `criticalChosen`), as a Namer's Needle's. `replacesHit` with `hitOnly` is offered only on a hit (Energy Bow). A `strike` with `ownWeapon` and `overcomes` attacks with the item's weapon through Resistance and Immunity (Sword of Answering), and an attack's `sworn` gives Advantage on its item's marked foe, past cover and long range, with Disadvantage for the bearer's other weapons while that foe lives (Oathbow).
- **Small pieces:** a thrown weapon's `resource` is spent by each throw; an item's ability `boost` raises a score another attuned item sets (Might of Giants); an `aura` is `wider` from a class level and now comes from a character's items too (Holy Avenger); `coating` takes `minutes`; `overcomeResistance` `sources` can name a magic weapon; `teleport` lands `beside` its user; `concentrationSave` shakes a creature's Concentration.

**Extra actions, Bonus Actions and movement** (`combat/trade.ts`, `combat/queries.ts` `gatesOpen`, `stats.ts` `withRiders`):

- **Riders on another feature:** an `activationRider` passive adds its effects to every automatic activation of the feature it names, as Tactical Shift's move on Second Wind or Arcane Charge's teleport on Action Surge. A `castRider` with `school` rides spells of that school cast with an action and a slot, as Bewitching Magic's Misty Step.
- **Moving as part of another action:** `dash` takes `half` (half the Speed more) and `safe` (no Opportunity Attacks this turn), and `dodge` and `swapPlaces` join `disengage`. A teleport's `around` can deal `damage`, half on a save against a formula DC, as Warping Implosion. An activation triggered on `initiative` with a teleport moves right after Initiative (frame `initiativeMove`), as Unpredictable Movement.
- **Gates:** an activation can need the bearer unmoved (`unmoved`, Steady Aim), a spell cast with an action this turn (`afterCast`, Battle Magic), its Bonus Action spent (`afterBonusAction`, Fleet Step), or an effect of a feature, or Concentration on a spell, it names (`while`, Travel along the Tree in a Rage). Action Surge's `extraAction` is offered once the action is spent, once a turn, and the action it gives can't cast a spell.
- **Trading attacks:** an `attackReplacement` passive lets the Attack action trade `attacks` of its attacks for a cantrip, a spell of some `levels`, or an activation spending a `resource`, as War Magic or Breath Weapon. The trade is readied as an option (`tactic:trade`), the cast spends the action, and each attack left is a `tactic:strike` option until made.
- **Small passives:** `fastHands` makes gear used with an action take a Bonus Action. Cunning Action, Patient Defense and Step of the Wind are `bonusTactics`.

A hit on a creature during that creature's own turn counts as an Opportunity Attack, for Sentinel's Halt and Zhentarim Ruffian's damage. A walk whose Speed drops to 0 before it finishes, from Halt or a grapple, ends where it started.

**Hit points, Temporary Hit Points and death** (`combat/effects.ts` `enduredEvents`, `combat/actions.ts`, `combat/turn.ts`):

- **Not dropping:** `dropToOne` can land on a formula's `hp` (a `maxHp` term for half the maximum), hold only `while` a feature's effect lasts, ask a `save` whose DC rises by `step` per use or by the damage (`plusDamage`), skip `except` damage types or a Critical Hit, burst on nearby foes (`burst`) and give `exhaustion`. With `allies` it holds for the bearer's allies, spending the bearer's use, as Relentless Rage, Strength of the Grave, Necrotic Husk or Gift of the Protectors.
- **Death Saving Throws:** `deathSaveRoll` counts a roll as a 20 from `twentyFrom` or at least `floor` (the event's `counts`), `deathSaveHeal` heals on a success, and `deathSaveRescue` springs a creature up with half its maximum as its turn starts, burning and blinding foes nearby, as Searing Vengeance.
- **Healing over time:** `regeneration` takes a rolled `hp`, `bloodied`, `turnEnd` or `whileEffect`, as Heroic Rally, Protective Spirit or Boon of Misty Escape. `turnTempHp` gives an ally Temporary Hit Points as a raging turn starts, `onKill` gives the bearer effects as a foe drops, and `restTempHp`'s `alliesAmount` is the allies' own share.
- **The maximum:** a save's `drainMaxHp` lowers it by the damage until a Long Rest (event `maxHpReduced`, the actor's `maxHpLoss`), as Harm. `disintegrate` kills a character it drops outright, a `slayAtMost` save kills weaker targets without a save, and `heard` spares the Deafened, as Wail of the Banshee.
- **Small pieces:** a `tempHp` effect that's `divided` is shared evenly, `hitDieRolls.double` doubles Hit Point Dice healing, `healBonus` adds to healing once a turn, `restExhaustion` takes a level off in a Short Rest, and a `castRider` with `uses` rides the spells it names.
- **Fighting on at 0:** `fightOn` keeps a creature conscious at 0 Hit Points through a `fightingOn` effect: `while` a Rage lasts, still saving and dying of three failures only once it ends (Rage beyond Death), or for one turn with a Reaction and a use (Strength before Death). `whenDowned` calls `animate`d beasts on dropping or being Incapacitated by a foe (Faithful Summons), and a character's beasts die at 0 (`calledBy`). `onKill` can heal the most hurt nearby by the fallen foe's Hit Dice (`ally`, `fallenHitDice`, `oncePerTurn`), as Keeper of Souls.
- **Dust and time:** `disintegrated` leaves `dust`, which only a raising whose targeting has `dust` reaches (True Resurrection). Revivify's `diedWithinRounds` counts a fight's rounds (`deadRounds`), and the system's `sceneEntered` hook passes an hour (`timePassed`) as the party goes to another scene. A day passes with each Long Rest, for a `clone` growing (`cloneStarted`, `cloneAwakened` on a scene with the clone ready) and a recharge with `every` (Cauldron of Rebirth's 7 days).

**Upcasting and raising** (`stats.ts` `scaleActivation`, `combat/effects.ts`, `camp.ts`, `reincarnate.ts`):

- **Upcast steps:** besides `addDice`, `addTargets` and `addRadius`, a step's `addBonus` alone raises healing, Temporary Hit Points, a damage bonus, a retaliation's damage or Dispel Magic's level; `at` adds once at each listed slot above (Magic Weapon), `initial` leaves lingering damage alone (Vitriolic Sphere), and `hitDice` rolls more Hit Point Dice (`hitDieHeal.dice`). Between fights a spell can be cast with a higher slot, and a ritual with none.
- **Shapes of a cast:** an automatic resolution's `burst` saves round the creature it targets (Jolt to Life), a save's `chosen` heals the most hurt of the caster's side in the area (Wither and Bloom), `dispel.check` ends a higher spell on a spellcasting check, an attack's `bypassCover` ignores Half and Three-Quarters Cover, and a modifier's `whileTempHp` ends with the Temporary Hit Points (Armor of Agathys). A feature's `classTiers` grows its dice at levels in one class.
- **Raising and mending:** `transference` heals twice the caster's own damage, `reincarnate` rolls a species and records its picks (`reincarnated`, which `effectiveBuild` applies; the player is asked between fights), `castHitDice` heals by a slot's level in Hit Point Dice, `cure` can end a curse, restore a lowered maximum or spend a pool per condition, and an activation's `bloodied` waits for the bearer to be Bloodied. A spell's Short Rest leaves the player's Hit Dice to them (`givenDice`).

### 8.8 Formulas

Formulas are a flat sum, with no expression language:

```ts
export const FormulaSchema = z.object({
  base: z.number().default(0),
  add: z.array(z.discriminatedUnion("kind", [
    z.object({ kind: z.literal("abilityMod"), ability: AbilitySchema }),
    z.object({ kind: z.literal("proficiency") }),
    z.object({ kind: z.literal("classLevel"), class: ClassIdSchema }),
    z.object({ kind: z.literal("scaling"), key: z.string() }),
    z.object({ kind: z.literal("spellMod") }),
    z.object({ kind: z.literal("spellSaveDc") }),
  ])).default([]),
  min: z.number().optional(),
});
```

### 8.9 Actor state

An actor stores only what can't be computed:

```ts
export interface CharacterBuild {
  readonly baseAbilities: Readonly<Record<Ability, number>>;
  readonly speciesId: SpeciesId;
  readonly backgroundId: BackgroundId;
  readonly backgroundIncrease: BackgroundIncrease;   // +2/+1 or +1/+1/+1
  readonly levels: readonly LevelUpRecord[];         // one per level gained
}

export interface LevelUpRecord {
  readonly classId: ClassId;                         // multiclassing is just this varying
  readonly hitPointGain: number;
  readonly answers: readonly ChoiceAnswer[];
}

export interface Actor {
  readonly id: ActorId;
  readonly source:
    | { readonly kind: "character"; readonly build: CharacterBuild }
    | { readonly kind: "monster"; readonly statBlockId: MonsterId };
  readonly hp: number;
  readonly tempHp: number;
  readonly deathSaves: { readonly successes: number; readonly failures: number };
  readonly exhaustion: number;
  readonly heroicInspiration: boolean;
  readonly turn: TurnBudget;                         // action, bonus action, reaction, movement used
  readonly resourcesSpent: Readonly<Record<string, number>>;
  readonly activeEffects: readonly ActiveEffect[];   // each has sourceId and casterId
  readonly concentratingOn: ActiveEffectId | null;
  readonly inventory: readonly ItemInstance[];
  readonly position: GridPosition | null;            // null outside combat
}
```

Run-level D&D state, held alongside the actors, covers initiative order and the round number.

`deriveStats(actor, registry)` is a pure function that returns abilities, proficiency bonus, AC, speed, save and skill bonuses, spell DC, maximum HP, available slots, resistances and active condition effects. It is recalculated rather than stored, and caching waits until it proves slow.

The resolution order follows section 8.2. For example, AC is the best available base formula (with an option to choose another) plus all bonuses. Damage is tested against the SRD's own worked example, where 28 Fire damage with a −5 aura, Resistance to all damage and Vulnerability to Fire ends at 22.

### 8.10 Resources

One pool type covers spell slots, Pact Magic, Rage, Second Wind, once-per-turn features and monster recharge abilities:

```ts
export const ResourceDefSchema = z.object({
  id: ResourceIdSchema,
  max: FormulaSchema,
  recharge: z.array(z.object({
    on: z.enum(["turnStart", "shortRest", "longRest", "dawn", "initiative"]),
    amount: z.union([z.literal("all"), z.number(), FormulaSchema]),
    rollAtLeast: z.number().optional(),          // monster abilities such as Recharge 5-6
    upTo: z.number().optional(),                 // no more back than leave this many, as Superior Inspiration
    uses: ResourceIdSchema.optional(),           // spends a use of another pool, as Persistent Rage's once a rest
    heal: AmountSchema.optional(),               // Hit Points regained with it, as Uncanny Metabolism
  })),
});
```

Multiclass spell slots are computed using the SRD's multiclass table, and Pact Magic stays a separate pool.

Two features can give the same pool, and each adds its recharges, as Font of Inspiration adds a Short Rest to Bardic Inspiration's. Pools also move:
- **Conversions:** a `regain` effect gives back spent uses, a slot (`slot:<level>`) or slots of any level (`slots`), as Font of Inspiration's use for a slot or Magical Cunning's rite. An activation with one isn't offered while nothing is spent.
- **Rest recovery:** a `slotRecovery` passive gives spent slots back as a Short Rest ends, the highest that fit its budget, spending its once-a-Long-Rest use, as Arcane Recovery. A Long Rest takes the hours of the party's slowest member (`restHours`, as Trance).
- **Free casts:** a feature's or choice's `freeCast` casts its spells without a slot once a Long Rest (`true`), once a Short Rest (`"shortRest"`), at will (`"atWill"`) or by spending a pool's use, without Concentration for `minutes` (`{ resource, minutes }`, as War God's Blessing). The pool form can cast as with a higher slot from a character level (`slotLevel`, as Genie Magic's level 2 slot from level 11) or only on the caster (`self`), and a feature can give each spell its own way (a record by spell, as Drow High Magic) or cast spells it never makes known (`castsOnly`). A spell given twice the same way shares one pool of two uses; a second way of casting it free is its own action, `spell:<spell>:free:<resource>`, as Potent Dragonmark's extra slot (`preparedWith.freeCast`). Each pool is in `stats.resources`, so a turn offers the cast.

### 8.11 Frames

The plugin registers frames such as `dnd5.5e:resolveAttack`, `dnd5.5e:applyDamage` and `dnd5.5e:concentrationSave`. These model chains such as an attack triggering *Shield*, then damage triggering a Concentration save, or movement triggering an Opportunity Attack.

### 8.12 What step 4 has built so far

**Content:** four level 1 pregens, and Fighter, Rogue, Cleric and Wizard from level 1 to 5 with one subclass each, three species, three monsters, the SRD's 339 spells, and enough of the rest of the SRD to support them. The adventures can also bring their own monsters, as the Goblin Chief does. A potion of healing, a ring of protection and a spell scroll of *Magic Missile* give the sample adventures loot.

| Automation | Content |
|---|---|
| `full` | Weapon attacks, Extra Attack, Second Wind, Fire Bolt, Sacred Flame, Cure Wounds, Healing Word, Bless, Fireball, Magic Missile |
| `partial` | Sneak Attack, Shield (no Magic Missile immunity) |
| `text` | Fighting Style, Weapon Mastery, Expertise, Thieves' Cant, Spellcasting, Divine Order, Ritual Adept, Arcane Recovery, species traits, origin feats, Sleep |

**Characters run through the engine's decision system too** (`core/character.ts`, `core/rest.ts`), so the terminal and the UI need nothing of their own:
- **Creation:** the player takes a pregen or creates a character: class, species, background, the standard array one score at a time, the background increase, then the level's choices one pick at a time. Gear is picked automatically.
- **In-progress choices live in frames** on the stack, with `awaitDecision`, so a save mid-creation resumes in place and the state schema gains nothing but `xp`. The finished character arrives as the existing `characterChosen` event.
- **What a level asks for** comes from `levelChoices`. A class can state `choices`, and imported classes don't, so the rest is read from the level's grants (a name ending `-subclass`, `-ability-score-improvement`, `-fighting-style` or `-epic-boon`) and how `scaling.cantrips`, `scaling.preparedSpells` and `scaling.weaponMastery` change. A stated choice replaces an inferred one with the same id. The same convention reads Extra Attack and Pact Magic from their names.
- **Levelling:** the story decides. `dnd5.5e:awardXp` adds XP, and `dnd5.5e:levelUp` is a milestone that awards whatever reaches the next level, so one number drives both. Hit points use the fixed value (half the die plus one), and a higher Constitution raises every earlier level too. Content can stop short of level 20, and characters then stay where they are.
- **Rests:** `dnd5.5e:shortRest` lets the player spend Hit Dice one at a time, and `dnd5.5e:longRest` restores HP, Hit Dice and slots, clears temporary HP and removes one level of Exhaustion. Features recharge from their `resources` data, and Pact Magic slots return on a Short Rest.
- **Rests, gear, shops and carrying** have their own sections: 7.1, 8.13 and 8.14.
- **Companions** get their names from `rollCompanions` and their character from the same steps the player answers, answered by policy with the world dice, so each run differs. They favor their class's abilities and spells that do something in play, avoid repeating a class, and level whenever the player does.

**To finish this for an imported book,** parse it again with `npm run import -- parse`. That adds what older imports lack: each class's skill list (until then, any two skills), Martial weapon limits such as the Rogue's (`martialWeaponProperties`, until then all Martial weapons), and the new `subclasses` kind (until then the subclass choice is skipped).

**Combat runs through the engine's decision system.** Initiative and turns are handled entirely by the plugin, and simple code-based tactics play monsters and companions: heal an ally below half HP, otherwise attack the weakest enemy, stepping toward the nearest foe they can hurt by the shortest walk. Companions use cantrips and weapons, and spend a spell slot on a spell that isn't already running. Everyone, the player included, spends at most one spell slot a turn between an Action and a Bonus Action (2024 rules), and a turn goes on after acting while the creature can still move.

**The grid:** without a battle map, the party starts along the bottom edge and the enemies 30 feet away along the top. An encounter's `battlemap` (`BattlemapSchema`) instead places the fight on part of a book picture, cut to whole squares, with walls (`#` in one string per row) and each side's start squares. Walls block movement and placement. The schema checks that the party can walk to a monster.

**Fog of war** (`core/fog.ts`): a fight on a battle map covers what the party hasn't seen. After every step, the squares a conscious party member sees for the first time go into a `squaresSeen` event: line of sight against walls (`coverBetween`, searched outward from each viewer and kept per map and square), then light, zones and darkvision (`seeing`). A walk reveals what it passes, not only where it stops. The cells are counted on the picture's own grid and kept in the run's `revealed`, so a later fight on the same picture, even on another crop of it, starts with them shown. The party's side knows only the foes it sees now (`knownFoes`): its tactics, the threat and worth estimates, the fight-start pressure, auto-picked targets, the move order and the options it's offered leave the rest out, and the board, turn order, cues and journal don't show them. With no foe in sight while the fight goes on, a party member walks toward the nearest square the party doesn't see now (`searchStep`). Monsters, as the DM's side, know everything. A fight without `fog` on its `combatStarted`, as in older saves, shows everything.

**Lasting areas** (`core/zones.ts`): a spell's zone is an effect on its caster, fixed where it was aimed or moving with the caster, and a monster's aura is a stat-block passive that moves with it. A zone can hide what's in it (darkness, fog), cost double to cross, wall off squares (`blockedSquares`, which every wall test reads), shed light or sunlight, and act on whoever starts or ends a turn in it or on everyone in it as its owner's turn ends, by resolving its `area` as an action of its owner's (`combat/areas.ts`). A monster with a death burst resolves it where it fell, before the fight is called. Sunlight comes from an encounter's `sunlight` field (an outdoor daytime fight) or a sunlight zone, and hampers or burns the creatures it harms. Timed effects end after their rounds (a minute is ten) through the effect's `lasts` (`combat/durations.ts`), which can also count the target's own turns. Slow's limits, Haste's extra action and lethargy, Time Stop's turns in a row and sealed-away creatures (Resilient Sphere, Forcecage, Maze) work through the same events as everything else; a foe sealed past a stand-off counts as beaten. A controlled creature (Dominate) fights on its controller's side while the control lasts (`state.ts` settleSides), and a controlled player character's choices go to the tactics; a compelled one is driven toward or away from its caster as its turn starts (`combat/fear.ts`), as by Command; and a pacified foe (Suggestion, Calm Emotions) sits the fight out, left be by the party's tactics and counted as beaten. Summons (`combat/summon.ts`): a companion stat block's `play` numbers grow with the slot (or a feature's `level` formula), and its `forms` are picked through the cast's `shapes`, each changing numbers, traits and which actions it has; `animate` brings monster stat blocks, lasting as long as their spell's Concentration with `duration` or coming hostile; `raiseCorpse` with `slain` raises the target its action killed; a caster's `summonBoost` passives give what it calls Temporary Hit Points, Hit Points, Resistances or extra damage; and `retain`, cast between fights, keeps creatures in the caster's `retinue`, which join each fight beside it with the Hit Points they kept (`combat/familiar.ts`).

**Conditions** apply in play: advantage and disadvantage on attacks (Blinded, Frightened, Invisible, Paralyzed, Poisoned, Prone near or far, Restrained, Stunned, Unconscious and the like), automatic failure of Strength and Dexterity saves while Paralyzed, Petrified, Stunned or Unconscious, disadvantage on Dexterity saves while Restrained, Speed 0 while Grappled, Restrained or Incapacitated, and Incapacitated ending Concentration.

**Dying:** the SRD's death saves, Stable at three successes, and Massive Damage all apply. **If the player's character dies, the run ends, even if companions win the fight.** That's a design choice, because the story follows the player, and could change once there's a way to carry on with another character.

**Deliberately cut for now, each with a `shortcut:` comment where it applies:**
- **The grid:** no difficult terrain, cover, line of sight or creature sizes, and no flanking. An Opportunity Attack checks only where a move starts and ends.
- **Character building:** no taking a level in a second class while playing (the rules for a multiclass build, its slots and Pact Magic, are in place for content that has one), no swapping prepared spells, feat prerequisites, or starting gear from the class tables. Expertise, Eldritch Invocations and other options with no choice data stay as text. Companions' classes don't follow their personalities.
- **Spell rules:** no swapping prepared spells. One slot a turn holds only between an Action and a Bonus Action; a reaction's slot on the same turn isn't counted. Upcasting works for spells whose data has `upcast`, and cantrips scale by tier from their `cantrip` data.
- **Other rules:** no Arcane Recovery, weapon mastery effects or armor training limits, and forced movement pushes or pulls only in a straight line. Section 8.17 lists which class features work.
- **Recovery after a fight:** anyone down but not dead gets back up with 1 HP, since an adventure doesn't have to offer a rest. HP otherwise carries over between fights.
- **Branded IDs:** content IDs are checked strings, not per-kind branded types as section 4.4 planned.
- **Underwater fights:** no encounter sets `underwater` any more, since no book adventure has a fight fully under water; `combat/water.ts` stays for saves that fought one. A fight's environmental effects come from the story's `dnd5.5e:environment` effect, and surprise from `dnd5.5e:surprise`, not from encounter fields.
- **Hands:** they aren't tracked. A Versatile weapon uses its larger die whenever no Shield is worn, and Great Weapon Fighting counts only Two-Handed weapons.

**Inert by design:** the effect kind `note` is an author's note on what isn't automated, read only by people. Kinds that only some lists act on (`READ_ELSEWHERE` in `combat/effects/leaf.ts`) are reported by `check-pack` when placed where nothing reads them (`core/lint.ts`). **Heroic Inspiration** comes from the rules that grant it and from an adventure's `dnd5.5e:grantInspiration` story effect, the way a DM awards it: goblin-ambush gives it for spotting the ambush, for instance.

**Damage order** (`dealEvents`): a hit carries its target's damage `response` unresisted. Adjustments come first (extra damage, doubling and halving, flat cuts such as Heavy Armor Master or a Ring of Warmth), then Resistance, Spell Resistance counted as one, then Vulnerability, as the 2024 rules order them. Each damage type of a hit lands on its own.

### 8.13 Loot and gear

`core/gear.ts` handles treasure and what each character carries.

- **Treasure** comes from the story effect `dnd5.5e:treasure` `{ gold?, items? }`, or from an encounter's `loot`, which is granted only on a win. Item ids are checked through the `references` hook on `storyEffect()`, so the plugin loader, and with it `check-pack`, catches a typo. An item entry with `variants` names one version as `<id>--<n>`, the nth counted from 1, and a magic weapon also names its plain weapon, as `dmg:item/weapon-1-2-or-3--2--longsword` for a +2 Longsword. The `derive` hook on `contentKind()` builds that entry when the id is looked up, so every lookup and `check-pack` see it, and lists of content leave it out. A `treasureFound` event adds the coins and items to the player's character. Companions never carry loot.
- **The pack:** `Actor.stowed` holds what's carried but not worn, and `Actor.attuned` up to three magic items. Both are optional, so pregens and older saves keep everything worn. Stowed weapons, armour and shields give no attack or AC. Putting on armour or a shield stows the one worn before. Every change is a `gearChanged` event with the full lists.
- **Attunement:** an attuned magic item, or one that needs no attunement, adds its bonuses and its `passives`. Attuning happens during a Short Rest.
- **Passives while worn:** a magic item's `passives` join its wearer's, so they reach AC, saves and Darkvision as a feature's do. A magic weapon, armour or Shield made from a plain one (`dmg:item/frost-brand--1--longsword`) carries the item's passives, attunement and `hitDamage`, and a version's own `passives` add to the item's, as `dmg:item/ring-of-resistance--3`'s Fire. A Ring of Regeneration's `slowRegeneration` heals over a Short Rest, since only rests pass time.
- **When gear changes:** the **Found card** (`SystemUi.card`, shown above the choices with the purse it went into) offers "Equip X" for found weapons, armour and shields. A Short Rest offers "Change gear" when something can be equipped or attuned. The Character drawer's Equipment rows show Equip, Stow, Attune and End attunement buttons whenever the pending decision offers them, and only on the deciding character's sheet.
- **Items in a fight:** an item with `healing` becomes "Drink X" (a Bonus Action), and a magic item with a `spell` becomes "Read X" for spellcasters, with no slot spent. Both sit in an Items tab and are used up by a `useItem` frame once the action resolves.
- **Charges:** a magic item's `resources` are pools, as a feature's, kept for every item carried, so a stowed wand still recharges. A recharge's `roll` (a wand's 1d6 + 1 at dawn) is rolled as the rest ends, and the `rested` event carries what came back. Each of its `casts` is a spell, named after its plugin and played by the book that leads, cast from a worn item without a slot as `spell:<spell>:item:<item>:<charges>`: one action for each number of charges it can spend, a level higher for each charge beyond the first, with the item's printed DC and attack or else the bearer's. Spending the first pool's last charge rolls a d20 for its `lastCharge`, and on a 1 the item is gone (`itemUsed`) or left as the plain item it `becomes`. Weapons, armour and Shields made from a charged item carry all three.
- **Activations:** a magic item's own `activations`, each a name and an activation, are offered from a worn item as `use:<item>:<n>` and spend its pools as a feature's spend its own, as a Pearl of Power's slot back once a dawn. Its `lastCharge` counts these as it counts casts. A `regain` of `slots` can stop at a `maxLevel`, or at half the slot it's cast with (`halfSlot`, with the `slotOnly` upcast step), as Mordenkainen's Lucubration.
- **Passives from #193:** a `ward` that a hit or a Speed of 0 suppresses (Cloak of Displacement); a worn `damageReduction` that cuts every hit (Ring of Warmth); `protectedMount` (Saddle of the Cavalier); `steadySpeed` (Ring of Free Action); `pairedBand`, which spares the other wearer from its partner's area (Boon Companions' Bands); `trapShield`, which takes a scene's `trap: true` damage on the item's own Hit Points (Thief's Thimble); `spellTurning`'s `deflect`, a Reaction that casts a one-target spell back at its caster through a cost-free `useAction`; and the `drawAttack` reaction effect that takes a ranged attack on an ally beside it (Arrow-Catching Shield). A `saveRescue` or `saveAdvantage` with `from` holds only against a spell school or a creature type (by its breath weapon with `breath`), as a Scarab of Protection or Dragon Scale Mail; a `saveRescue` with `item` spends that item with its last use, and one with `hitDice` adds the bearer's Hit Point Dice (Ring of Dedicated Focus); a `saveAdvantage` with `while` holds only under a condition (Dream Weaver's Mind Wall). A reaction to a hit on someone else can deal the damage that hit dealt, through the Formula term `dealt` (Rebuke the Violent).
- **Single-use items (#142):** a magic item's `activation` (and a version's) is offered as "Drink X", "Read X" or "Use X" (`verb` names another) under the `item:<id>` id that spends it, as a Potion of Speed's Haste without lethargy (`hasted.noLethargy`). A `grantedAction` it gives takes the item's `granted` activation, `uses` times at most (Potion of Fire Breath). Effects end with the fight, so an hour's potion lasts the fight it's drunk in; an `untilLongRest` effect gives the item's `untilLongRest` passives until a Long Rest (Potion of Vitality). Between fights the camp uses an item whose effects mean something then, and the sheet's Item uses section applies an oil's `coats` to a plain weapon or ammunition (Oil of Sharpness), casts a party member's spell into an item's `storesSpells` (Ring of Spell Storing, kept on the bearer's `storedSpells` with the caster's numbers) and picks an item's `chooseSkill`. A spell's `createItems` hands over items (Tasha's Bubbling Cauldron).
- **Spells bound into items:** an entry with `boundSpell` names its spell by the content id's last part, `dmg:item/spell-scroll--fireball` or `dmg:item/enspelled-armor--1--chain-mail--shield` (`variants.ts`), with the DC and attack its level gives (`boundNumbers`): read as a scroll, which needs the spell on the reader's class list and, above their slots, a check of DC 10 + its level first (`KnownAction.castCheck`, the `castCheck` frame); cast with charges (Enspelled items); or kept prepared and cast once free (Thayan Spell Tattoo). `unknownSpell` offers a class's spells the bearer doesn't know behind an Arcana check (Hat of Wizardry, Dark Shard Amulet).
- **Counts and versions (#199):** a pool's `rolled` dice are rolled as it's found as treasure or bought (`gainRolls`), or else as it's first spent, into `Actor.rolledPools`; `split` rolls pieces and their types by a die (Necklace of Prayer Beads); `whileCharged` passives and activations hold only while a pool has a use left (Helm of Brilliance). An `evolving` item's version keeps its lower versions' passives, casts, pools, activations, forms and bonuses (Arcana Unleashed's evolving items). Casts take limits (`self`, `radius`, `creatureTypes`, `swimmers`, `edges`, `bonusAction`, `tears`); a last charge can vanish or regain on a 20 (`lastChargeTwenty`); `retribution` breaks a staff by its charges left, and a `counter` can cancel outright from a pool of levels or absorb them into one (Ioun Stone of Absorption, Staff of the Magi).
- **Riders (#180):** every character has an Unarmed Strike (`unarmed-strike`), which bonuses with that weapon name reach, as do features' Unarmed Strikes (Wraps of Unarmed Power); magic `ammunition` adds its bonus to a shot and a hit spends a piece; `setScore` sets an ability while it lasts (Potion of Giant Strength); a weapon's `forms` let it attack as its hardest-hitting form (Keyholes Dagger); and `bracing`, `ignoreHalfCover`, `empoweredSpells` and a class-only `spellDc` bonus cover Dwarven Plate, the Wand of the War Mage, the Robe of Thayan Arcana and the Rod of the Pact Keeper.

### 8.14 Shops and carrying

**Shops** (`core/shop.ts`): the story effect `dnd5.5e:shop` opens a merchant with `merchant`, a `stock` of item ids (each with an optional `price` in gp and a `quantity`) and a `discount` percent. Prices come from each item's `costCp`, and selling pays half, rounded down to the copper. An item with no cost, such as every magic item today, can't be sold. Each step is a decision (`dnd5.5e:shop:<n>`) with Leave first, answered by a `traded` event, so saves replay it. Sales are kept per merchant name (`shopBought`), so limited stock stays sold on later visits. A friendlier price is the adventure's to give: gate two trade choices on an attitude's `atLeast` and `atMost`. Gold keeps copper as hundredths of a gp, shown by `coins()` as "12 gp, 5 sp". The shell draws the panel through the optional `SystemUi.shop` hook (`engine/shell/shop.ts`) in place of the choices.

**Carrying** (`core/carry.ts`): capacity is Strength × 15 lb (× 7.5 Tiny, × 30 Large), from the items' `weightLb`. Past it, Speed is at most 5 feet, and past twice it, 0. Coins weigh nothing. The importer reads Cost and Weight for weapons, armour, shields and gear, so an older import needs `npm run import -- parse` again before those have a price or weight.

### 8.15 Legendary actions, lairs and surprise

`core/legendary.ts` holds boss fights and ambushes. `MonsterSchema` gains optional `legendary`, `legendaryResistance` and `lairActions`. A stat block imported before them has them read from its printed text at run time (`legendOf`), as Multiattack is.

- **Legendary actions:** right after another creature's turn, each monster with a use left may take one. `runFinishTurn` splits off `runAdvanceTurn` (frame `dnd5.5e:advanceTurn`) so they run between turns. A legendary move toward a target never provokes Opportunity Attacks.
- **Legendary Resistance** turns a failed save into a success while uses remain. "Per day" is per fight, since a monster exists for one fight.
- **Lair actions:** an encounter's `lair` takes them on initiative count 20, losing ties, and gives every monster in it its in-lair numbers (legendary action uses, Legendary Resistance).
- **Surprise:** the story effect `dnd5.5e:surprise` (`party` or `enemies`), such as after a Stealth check, makes that side roll initiative with disadvantage in the next fight.
- **Fleeing:** when the encounter allows it, the player may flee on their turn. Every foe that can reach them gets an Opportunity Attack first, unless they Disengaged, and the party gets away if the player is still standing. Companions run with the player and draw no attacks.
- **Stand-offs:** after 10 rounds in which nobody takes damage (`STAND_OFF_ROUNDS`, counted in `calmRounds`), the fight ends at the next round: the party withdraws (`flee`) where the encounter allows fleeing, and otherwise the story goes on as after a win, without treasure. A fight can't then run for ever while no decision comes, as when the player is down and stable. As a fight starts, `openedCorners` (`core/grid.ts`) also opens any wall corner that is the party's only way out of its start squares, kept as `openCorners` in `combatStarted`.

### 8.16 Spell targeting

`core/targeting.ts` is pure geometry with no rolls and no content, so the combat board uses the same rules as the engine.

- **Choosing targets:** a spell with one target is offered once per creature. One with more targets, or with darts and rays, opens a follow-up decision (frame `pickTargets`, options `+id`, `-id`, Cast and Back), like choosing where to move. Darts and rays may go at the same creature more than once, and all must be aimed before casting. `targetCount` scales with the slot.
- **Aiming areas:** on a grid, an area opens frame `aimArea`. A cone, line or cube from the caster is aimed by one of the eight squares around them, named by direction, and any other area at a square in range. The area catches everyone in it, both sides and the caster (`caughtBy`), and the option says who. Emanations, areas with no grid, and areas of creatures of the caster's `choice`, as Conjure Barrage, keep catching one side.
- **The AI** scores each aim with `aimScore` (foes caught against allies caught, the caster counting most) and drops aims worth nothing, so it avoids hitting its own side where it can.
- **The board** lights covered squares on hover, and rings picked and caught tokens.

Saves that answered a multi-target `|all` option, or a gridded area aimed at a creature, still load from their events but no longer replay from their inputs, since those options are gone. `SAVE_FORMAT_VERSION` stayed at 1 (section 9).

### 8.17 Class-feature audit

`npm run class-features` (`tests/class-features.ts`) levels every class and subclass from 1 to 20 through the real level-up decisions and checks each feature gained against what the engine does with it. It writes [class-features.md](class-features.md), with each feature marked working, partial or text-only and why. It reads the imported classes under `books/`, and falls back to SRD content without them.

Mechanics for features that are text in the content live in `core/feature-rules.ts`, by feature id: ids and numbers only, merged in at the one lookup in `stats.ts`. It also holds always-prepared subclass spells (`grantedSpells`). `core/class-rules.ts` holds the turn-based recharges, a wider critical range, and spending Heroic Inspiration on a reroll after a missed attack.

## 9. Saves

```ts
export interface SaveFile {
  readonly formatVersion: number;
  readonly system: { readonly id: string; readonly version: string };
  readonly plugins: readonly { id: string; version: string; hash: string }[];
  readonly seed: string;
  readonly log: readonly { input: Input; events: readonly GameEvent[] }[];
}
```

`engine/run/save.ts` holds the format, `SAVE_FORMAT_VERSION` (1), loading and replay. `engine/shell/session.ts` decides when to write and how saves are listed.

- **Loading** checks the file with Zod, checks every system event against its schema, that the run starts once and first, and every step the save is waiting on (the engine's own `story:` steps too), and rebuilds state by applying the recorded events, so it doesn't re-roll dice and is safe if content later changes. Events that each look right but disagree, which the rules throw on, give a "damaged save" error instead. Keys from content and saves are looked up with `own` (`kernel/own.ts`), so an id such as `constructor` never finds something from `Object.prototype`. The shell then tells the log again (`retell`) to rebuild the story text, rolls and leads.
- **Replay checking:** `replayInputs` runs the inputs again from the seed. The tests confirm that the same events and final state come out. This is the core determinism test.
- **Refusals and warnings:** a different `formatVersion`, a different system or a missing plugin stops the load with a clear message rather than risking the save. A plugin whose hash has changed only warns. The hash covers the plugin's parsed YAML with keys sorted, so comments, key order and formatting don't change it. A save that still holds the older raw-text hash loads without a warning while the text is unchanged, and the next save stores the content hash.
- **Migrations:** `migrations` in `save.ts` maps format n to a function that turns a save into format n + 1, and `migrate` runs them in turn before the schema sees the save. The table is empty while the format is 1. A save from a newer format, or one with no migration path, is refused (issue #35). Rule changes don't bump the version either: a save whose answers a newer build no longer offers still loads from its events, but `replayInputs` on it fails (section 8.16).
- **Autosaves:** each run has one, `saves/<adventure>-<seed>-autosave.json`, written after the start, every choice and every undo. Starting the same seed again replaces it. A failed autosave warns and play carries on. Continue on the main menu loads the newest save.
- **Manual saves** from the game menu each get a file of their own. Only a run's own autosave is ever overwritten.
- **Save cards:** the Load screen (`engine/shell/load-screen.ts`) lists saves newest first, as cards with the adventure, character, health, scene, party level, settings such as the difficulty, and scene art. It deletes on a second press. The save format has no clock and no card data, so two records sit beside the saves: `saves/times` (path to ISO time, kept in its old shape so older builds can read it) and `saves/details` (what each card shows). A save made before details existed shows a bare card until it's next loaded.
- **Where they live:** `app/desktop/main.ts` picks the store, and `withSaveFiles` in `engine/platform/browser/storage.ts` puts it behind `Storage`. Content stays read-only, and only `saves/` paths can be written.
  - The desktop app keeps each save as a gzipped file in `saves/` inside its app data folder (the README lists it per OS), through the `save_*` commands in `main.rs` (`engine/platform/tauri/saves.ts`). A file name is the percent-encoded save path plus `.gz`.
  - The browser build keeps saves in the page's IndexedDB (database `re-roll`, `engine/platform/browser/indexeddb.ts`), tied to the page's origin, so another dev-server port has its own saves. When IndexedDB won't open they stay in `localStorage`, which holds about 5 MB.
  - Saves an older build kept in `localStorage` are copied into the new store once (`moveSavesToFiles`), never over a newer copy, and the originals stay as a backup.
  - `npm run play` writes files under `<dir>/saves` through Node storage.
- **Writes:** Node storage and the desktop app write a temporary file and rename it, so a crash can't destroy a save. IndexedDB and `localStorage` write one save at a time, which is atomic per save.
- **Snapshots** wait until loading is actually slow.

## 10. Model jobs

Session prep, a background job that would have written each session's scenes and banter with a local model, was removed in #220: nothing played it, and it put companion fields and a world dice stream into every save. What it left is the `ModelClient` seam and `runJob` in `engine/prep`, which the book importer drafts mechanics with. Each request has a timeout (15 minutes by default, since generating on a laptop is slow), and a reply that isn't a chat completion fails with its own message, apart from a failed connection.

**Model connection:** the `ModelClient` implementations use plain `fetch` to `llama-server`'s OpenAI-compatible endpoint, with no SDK.

### 10.1 Model output can't be trusted

`llama-server` supports schema-constrained output, but its issue tracker reports two relevant failure modes: [silently unconstrained output with a 200 response](https://github.com/ggml-org/llama.cpp/issues/19051), and [`$ref` and `$defs` schemas losing their constraint](https://github.com/ggml-org/llama.cpp/issues/21228). I haven't checked whether these are fixed. The design therefore doesn't rely on the constraint:

- **Schemas for the model are separate** from internal ones: small and non-recursive.
- **They're generated without references**, using [`z.toJSONSchema(schema, { reused: "inline", cycles: "throw" })`](https://zod.dev/json-schema), so a recursive schema fails at build time.
- **Every response is parsed again with Zod.** The constraint is treated as a helpful hint only.
- **Allowed IDs are built into each request's schema** as an enum, so the model chooses from real NPCs and items. Very large lists may be slow, so this needs testing.
- **Failures are bounded:** after a set number of retries, that job falls back to base text and the failure is logged.

This is why effects in section 8.7 have only one level of nesting. It also means the book importer can use the same constraint.

## 11. Book importer

The importer turns the owner's saved book pages and PDFs into private plugins under `books/`, which git ignores, with no manual review. It never logs in to or downloads from D&D Beyond. Whether exporting fits D&D Beyond's terms is the owner's call.

**How each kind of content gets in**

| Content | Method |
|---|---|
| Monsters, classes, subclasses, features, species, backgrounds, feats, equipment, magic items, roll tables, lookups, traps, hazards, poisons, bastions, companions | Code parses the HTML with `parse`, and `approve` creates the private plugin |
| Spell facts and text | Code. A spell whose text matches a reviewed SRD spell reuses its mechanics |
| Spell, class feature, feat and species trait mechanics that code can't read | Claude agents encode them, then code checks them. They write mechanics only, and code copies the book's wording |
| Adventures | Agents write the scene graph in their own words, and the fidelity tool's `readAloud` copies read-aloud text |
| Reference library | `library` writes each book's sections and an index to `books/library/` |
| Images | `pdfimages` from local PDFs to `books/assets/`, matched to monsters and scenes by page |

Leaving out `--encodings` on `draft` uses the local model instead, which is free but slower and less accurate. `draft --encodings <file> --check` checks a book's encodings and writes nothing (`--show` adds each in plain English).

**The commands.** The importer runs in Kotlin, from `kotlin/`: `./gradlew -q :reroll-tools:importer-dnd:import --args="<command> …"`, with `library`, `parse`, `extract`, `split`, `draft`, `approve`, `glossary`, `eval` and `webp`, paths read from the repository's folder and `--books <folder>` naming another books folder. Its usage names each command's options. What it does not run yet still runs in the TypeScript, until the slices in `kotlin/docs/importer-slices.md` port it: `parse` of tables, lookups, bastions, traps, hazards, poisons and budgets (`npm run import -- parse`, slice 20) and `npm run import:world` (slice 11). The read-aloud text: `./gradlew -q :reroll-tools:fidelity:readAloud --args="<book.html> <scenes.yaml> <map.json>"`. The plugins checked: `./gradlew :reroll-app:headless:checkPack`.

**Rules when re-importing**
- Never run `approve --all` on PHB features, feats, species or spells, or on any book's feats, feat features or species: their mechanics and choices exist only in the approved files.
- Each feat grants a feature of its own text (`feature/feat-<slug>`), which holds its mechanics. A spell a feat or trait gives, with `freeCast` on the feature or on its spell choice, is also cast once per Long Rest without a slot. The sheet and character creation show each feature's `automation` as in play, partly in play or text only. A species' or feat's `choices` are asked at character creation, and a choice of lineage or ancestry picks one feature among several. Between scenes (`swap.ts`, so old saves never meet a new decision), the player changes a pick a choice lets them swap after a Long Rest, or once a level (`swap: "levelUp"`, as Magic Initiate's spells), swaps a trait's cantrip for one from its `swapCantrip` lists, and makes the picks of a choice asked only there: `late` ones, as the SRD backgrounds' Magic Initiate, `grows` ones up to the Proficiency Bonus, as Ritual Caster's, and `ifKnown` ones for a character who already knows that spell, as Light Bringer's Cleric cantrip. These are kept in the actor's `swaps`. A feat's `abilityIncrease` lists the abilities its Ability Score Increase can raise by 1, and taking the feat asks which one.
- A damage type chosen when a feat or trait is taken, as for Elemental Adept or Strange Endurance, is an `option` choice among one feature per type. Each keeps the feature's own text, and the likeliest type is listed first so the builder preselects it.
- A feat's `requires` lists what meets its prerequisite: a species, a trait or lineage, or a feat. General feat choices also offer the racial feats a character meets and one Dragonmark feat. A background's `featOr` names a category its feat can give way to (its own feat, or any feat of that category), and the builder asks which, with the background's own feat first.
- Parse subclasses and backgrounds with `--requires phb`.
- A book's plugin id can't match an adventure's, so book plugins use a `-rules` suffix in that case.
- Older-edition content is marked and kept out of the character builder by default.

### 11.1 Accuracy

An independent audit checked 145 encoded spells and 120 monsters against their own text: 12.4% of spells and 16.7% of monsters were wrong in play. The monster parser's systematic errors and the spell errors the engine can now express were then fixed, but the audit wasn't re-run, so current rates are unmeasured. `books/audit/mechanics-audit.md` holds the list. Local model encodings were worse, at about a quarter wrong among those it accepted.

**Known gaps:** the extra parsing since the audit is unaudited, including the 2014-format books. Monster matches and scene art are by page and unchecked by eye. Many monster abilities and most class features above the priority list stay text only. Sage Advice errata aren't applied.

## 12. Testing

| Check | What it proves |
|---|---|
| Unit tests with fixed seeds | Individual rules, including the SRD's own worked examples |
| Encoding fixtures | The schema can really express sample entries such as *Fireball* and *Shield*, and the plugin resolves them correctly |
| Property tests | Engine: any input keeps state valid. D&D plugin: HP stays in range, advantage and disadvantage always cancel, Resistance never stacks |
| Replay test | Same seed and inputs always produce the same events and final state |
| `check-pack` | Broken references, unreachable scenes, uncovered outcomes, code in data plugins, automation coverage |
| Library coverage (in `check-pack`) | Every heading in a book's library links to an entity or is structural, or `check-pack` fails (#126). The matcher is in `engine/tools/coverage.ts`. Each book's rules are in the private `books/coverage/<book>.yaml`, since they name its headings. An entry's `library` field, or the file's `links`, names a link the matcher can't find. A world entity links by name only within its own book, unless a rule asks for its kind |
| Test bot | Each adventure can be finished, with no dead ends or crashes across many seeds |
| Headless play | The game layer the UI uses offers every choice a decision has, and only those, through whole adventures |
| Second adventure | The engine is adventure-agnostic: it must work with no engine change |
| **Fixture system** | The engine is system-agnostic: a tiny test-only rule system runs a story with no engine change |

**The fixture system** lives in `tests/fixtures/system-d6`. It rolls one d6 with three outcome keys and has no turn order, HP or grid. It isn't a copy of any published game. Because it's so unlike D&D, any D&D assumption that creeps into the engine breaks a test straight away, rather than being discovered when Daggerheart is built.

A failed bot run prints its seed and input list, so any failure can be reproduced exactly.

### Headless play

The bot plays at the engine level, so it can't see what the page shows. Headless play goes through `createGame` in `engine/shell/session.ts`, the same game layer as the UI, with no DOM. `engine/tools/headless.ts` has the driver, and `app/cli/headless-game.ts` wires it to Node storage, the systems and their UIs.

**What counts as on screen** is the view's `choices`, built once in `view()` by `engine/shell/choices.ts`, which the page draws from too. It is the option list, the campfire's rests, the sheet row buttons, such as Equip, a merchant's cards, and a step of making the character; the last two stand in for the option list. A row's button is a choice only on the sheet of whoever the decision is for, and only while the decision offers it; a row with a hint stays on the sheet otherwise, drawn disabled. A story choice that surely ends the adventure while another on the list carries on is marked `endsEarly`, and the page asks before taking it. The driver chooses by a choice's number on screen, its id or its label, and refuses anything that isn't on screen. `act(...ids)` answers ids one after another, as the combat board does, such as `move` then `3,4`. The board itself is only a shortcut: token menus offer the list's own options, and every square it lights is offered once Move is chosen. Dice are rolled inside each answer, so rolling means choosing the option, such as a check or a death save. The board's throw is only animation. Saves, the save list, loading, deleting and restarting are the session's own.

**Stuck states** are reported with every screen as `problems`:

- a decision that shows no choice, or only rests;
- a choice shown that the decision doesn't offer;
- an option the decision offers that nothing shows;
- no decision, before the story has ended.

`tests/ui/agree.e2e.ts` loads the page's autosave headless at the character choice, the first scene with its rests, and a turn in the fight, and checks the page's clickable choices match the headless screen's.

`tests/headless.test.ts` plays `goblin-ambush` through a fight with a move and an attack, treasure, equipping from the sheet, buying and selling at Tam's camp, a rest, a save and load, an ending and a restart. It also plays random on-screen choices through every adventure. Book adventures run only where `books/` exists.

**The CLI** plays an adventure from a terminal:

```sh
npm run play -- <adventure> [--seed=N] [--difficulty=story|normal|hard] [--saves=dir] [--script=file.json|-]
npm run play -- --load=<n|path> [--saves=dir] [--script=file.json|-]
```

Without an adventure it lists them. Saves go under `<dir>/saves`, which defaults to the current folder. Every step autosaves to `saves/<adventure>-<seed>-autosave.json`. Starting the same seed again replaces that autosave, so `--load` resumes a run, by its number in the save list (newest first) or its path. Content is read-only, and a symlinked `books/`, such as a worktree's link to the main checkout, is read through its real folder.

- **Interactive** prints the screen and numbered choices. It reads a number or label, or `act <ids…>`, `save [name]`, `saves`, `load <n|path>`, `delete <n|path>`, `restart [seed]`, `json` or `quit`.
- **Scripted** (`--script`) reads a JSON array from a file, or one JSON command per line from stdin with `-`, so an agent can read each screen before it sends the next command. A command is a choice: a JSON number is its `n`, and a string is its id or else its label, never a number, since story options have ids such as `"0"`. Or it is or one of `{"choose": ref}`, `{"act": [ids]}`, `{"save": name}`, `{"saves": true}`, `{"load": ref}`, `{"delete": ref}` and `{"restart": seed|null}`. Each command prints one JSON line: `{version, step, command, result?, screen}`. Step 0 is the start. The screen has `version`, `title`, `scene`, `lines` (the log since the last action), `card`, `decision`, `actor`, `prompt`, `choices` (each with `n`, `id`, `label`, `where`, `group` and `detail`), `combat` (its `board` holds the squares to move to), `party`, `ended`, `endingName`, `playerDied`, `warnings` and `problems`. A failed command prints `{version, step, command, error, screen}`, where the screen is the game as it now stands, since an `act` may have answered some of its ids. A file script stops there with status 1. From stdin, play carries on and the exit status is 1 at the end. A failed start or load prints `{version, step: 0, command, error}` and exits with status 1. Any change to that shape bumps `version`.

## 13. Legal and licensing

- **Attribution:** plugins carry their own `attribution`, and the About screen shows it for every loaded plugin.
- **SRD 5.2:** the `srd52` plugin must use the exact attribution statement from the SRD's legal page, and no other credit to Wizards. The game may say "compatible with fifth edition" or "5E compatible". `dnd5.5e` is the internal plugin ID, so any public wording should use one of those two phrases.
- **Book plugins:** stay in `books/`, excluded from git. `npm run desktop:build` fails if a `distribution: private` plugin, a `books/` path or a symlink would be bundled (`npm run check-bundle`, see [release.md](release.md)).
- **Source material:** data plugins come from copies you own. The engine won't include an importer for sites that host unlicensed copies.
- **Daggerheart:** treat its content as private until the license is checked. [The license page](https://darringtonpress.com/license) describes permitted formats and approved virtual tabletops, but doesn't address standalone software. It also lists SRD 2.0 and license 2.0 from August 2026, while I read SRD 1.0, so the mechanics need rechecking before that plugin is built.

## 14. Build order

1. **Foundations (done):** tooling, the SDK, the plugin loader and `check-pack`, with the fixture system and two tiny original adventures kept in `tests/fixtures`.
2. **Prep test (three runs done, awaiting your read):** generate an overlay from a sample log using a model that fits in 16 GB. Judge quality and speed. **If this fails, the design needs rethinking, so it comes early.** See section 16.
3. **Engine kernel and story runtime (done):** turn loop, seeded dice, replay test and test bot, all running against the fixture system. Not included yet: levels and items, and a smarter director.
4. **D&D plugin core (first slice done):** derived stats, damage pipeline and frames, with both adventures copied to `plugins/adventures` in D&D form and playable from the command line. See section 8.12.
5. **Levels 1–5 content (importer started):** all classes and the monsters they meet. The importer's spell path is built and tested on SRD text, and other kinds of content come next.
6. **UI (first slice done):** the engine shell, in a browser and in Tauri, with the sheet and combat data from `plugins/systems/dnd5.5e/ui`, and the D&D combat board: tokens on a 5-foot grid over the scene's picture, animated dice, hits, damage and movement, and clicking a token or square to act. It previews the route to a square and whether it gives an Opportunity Attack, shades an enemy's reach, and outlines an area spell's squares, and a cursor moved with the arrow keys does everything a click does. A game starts with the system's settings, which D&D uses for difficulty: Story cuts the damage the party takes to a third, Normal is the book as written, and Hard adds half again. A fight far beyond the party is softened at each difficulty: as it starts, `damageToPartyFor` (`worth.ts`) weighs the rounds the party needs to win against the rounds the foes need to drop it (a legend's round counts its legendary actions), and where that pressure passes the difficulty's `MOST_PRESSURE`, the party takes less damage, just enough to bring it down to that. The share is kept in the `combatStarted` event, so it doesn't change on load. On a battle map with fog, it's weighed on the foes the party sees, and weighed again when it first sees another (`damageShareLowered`), kept only if lower. Monsters keep the books' numbers. The choice is recorded in the run's start input, so saves and replays keep it. An encounter can name a battle map from its book (`battlemap` in `EncounterSchema`): the picture, the crop that holds the fight on the printed grid, its columns and rows, one string per row marking walls with `#`, and where each side starts. Walls block movement, and the picture sits under the grid. Tokens show a picture from the image index, cropped to the `face` marked there, found by a monster's name or a character's species and class (`subjects`).
7. **Full loop:** dropped with session prep (#220).
8. **Your books:** import, review and expand automation over time.

Daggerheart would come after this as a new plugin in `plugins/systems/daggerheart`, with its own rules data and adventures.

## 15. Open questions and risks

**Questions for you**
1. Which book or adventure should come first after the two samples? I suggest Lost Mine, as it's much shorter than Phandelver and Below.

**Confirmed in steps 1 to 3:** the TSConfig layout, `.ts` imports and `#sdk` work in Node, `tsc` and Vitest, and Zod's optional fields work with `exactOptionalPropertyTypes`. `defineSystem` keeps engine payloads opaque, with one commented cast at the boundary.

**Things still to verify**
- `.ts` imports and the `#sdk` subpath also work through Vite, in step 6.
- The type sketches here compile. They illustrate the design and haven't been run, and some helper schemas such as `TargetingSchema` are named but not yet defined.
- The Tauri app can call `llama-server` on localhost and run it as a sidecar.

**Main risks**

| Risk | Impact | Response |
|---|---|---|
| Small-model writing feels generic | Undermines the main feature | Test in step 2, then consider better prompts, a larger model or more handwritten base text |
| The system interface is shaped by one real system and a paper check | Daggerheart may still need SDK changes | The fixture system and section 5.1 reduce this but can't remove it. Version the SDK and expect some change |
| Encoding content is larger than estimated | Delays full-book support | `automation` levels let content work partly from the start |
| Effect vocabulary can't express enough | More `partial` content | Grow it from real content, and track coverage in `check-pack` |
| Wrong mechanics pass the importer's checks | Bad rules in the game | Claude encodes instead of the local model, code checks every encoding, and uncertain spells stay text only |
| `typescript-eslint` falls behind TypeScript | Stuck on 6.0 for longer | No real harm: 6.0 is enough for this project |

## 16. Prep test results

Kept as a record: session prep itself was removed in #220.

**First run, 5 November 2026:** Gemma 4 12B Q4_0 (7.2 GB, Apache 2.0) on `llama-server` 0.8.0, with four hand-written session histories and four jobs each. These are development numbers from a 32 GB M2 Max with other apps competing for the GPU.

| Measure | Result |
|---|---|
| Jobs ending valid | 16 of 16, using 21 model calls |
| Retries | All 5 were answers over a length limit, and all 4 rumors went over on the first try |
| Schema constraint | No invalid output in 22 calls, but this doesn't prove the constraint is enforced |
| Time | About 45 seconds per job, or 3 minutes per four-job pack. Unreliable, because other apps were using the machine |

**What worked:** each run clearly reflects its own history, and companion banter is the strongest output.

**Problems found by reading the text**
- **Character facts drift between jobs:** the elder is a man in the scene text and a woman in the conversation, because the scene job isn't told about the NPC.
- **Companion voice can flip:** Sera calls the retreat cowardice in the history, then defends cowardice as survival in her banter.
- **Scene links don't make sense yet:** dialogue options can lead back to scenes the party has already finished, because jobs don't know what comes next.
- **No player character:** options and text sometimes address companions as if they were the players.
- **Paraphrased spoilers get through:** one rumor all but gives the secret away, and the spoiler-term check can't catch this, as section 10.2 predicted.
- **Invented details can contradict clues:** a rumor says the village is hoarding grain, while a clue says the granary is half empty.

**Later runs**

| Run | Change | Result |
|---|---|---|
| 2 | Told each job about the player and NPC, limited options to reachable scenes, and added reviews | The writing improved, but all 16 jobs fell back. The consistency review rejected text while saying it found no violations |
| 3 | The consistency review now passes by default and must quote the words at fault, which code verifies. It also sees the scene's own text | 15 of 16 jobs written. One rumor kept running too long and got cut off, so it used no text |

**Limits of run 3**
- **Reviews may be too lenient now:** neither review rejected anything, so this run doesn't show that they catch real errors. The spoiler review did catch one real leak in run 2.
- **Invented details remain:** Elder Maren is shown "sketches of the trap" that the history never mentions.
- **Near-spoilers remain:** one rumor has timber hauled to the cellar, close to the secret without naming anyone.

**Speed and memory:** about 54 seconds per job including reviews, or 3.6 minutes per four-job pack, with Godot competing for the machine. At that rate, a 30-job session pack takes about 27 minutes here. All 49 layers run on the GPU, using about 8.5 GB of buffers.

**Not yet tested:** a real 16 GB machine, writing quality with a smaller model, and longer campaigns.

## Sources

**Official documentation and primary sources**
- [TSConfig reference](https://www.typescriptlang.org/tsconfig/)
- [TypeScript handbook: Narrowing](https://www.typescriptlang.org/docs/handbook/2/narrowing.html)
- [TypeScript handbook: Choosing compiler options](https://www.typescriptlang.org/docs/handbook/modules/guides/choosing-compiler-options.html)
- [Node.js: TypeScript](https://nodejs.org/api/typescript.html)
- [Node.js release index](https://nodejs.org/dist/index.json)
- [typescript-eslint: Shared configs](https://typescript-eslint.io/users/configs/)
- [typescript-eslint: Dependency versions](https://typescript-eslint.io/users/dependency-versions/)
- [Zod](https://zod.dev/) and [Zod: JSON Schema](https://zod.dev/json-schema)
- [fast-check with Vitest](https://fast-check.dev/docs/tutorials/setting-up-your-test-environment/property-based-testing-with-vitest/)
- [llama.cpp server README](https://github.com/ggml-org/llama.cpp/blob/master/tools/server/README.md)
- [SRD 5.2](https://media.dndbeyond.com/compendium-images/srd/5.2/SRD_CC_v5.2.pdf)
- [Daggerheart SRD](https://www.daggerheart.com/srd)
- [Darrington Press Community Gaming License](https://darringtonpress.com/license)

**Third party, lower confidence**
- [TypeScript 7 migration notes](https://github.com/boranfurkan/typescript-7-migration): compiler API status
- [Parse, don't validate tutorial](https://dev.to/paradane/parse-dont-validate-in-typescript-a-practical-tutorial-1ahc): boundary parsing
- llama.cpp issues [#19051](https://github.com/ggml-org/llama.cpp/issues/19051) and [#21228](https://github.com/ggml-org/llama.cpp/issues/21228): user reports, current status unchecked
