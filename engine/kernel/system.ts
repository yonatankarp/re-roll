import { z } from "zod";
import type { Dice } from "./dice.ts";
import {
  type Decision,
  type Frame,
  FrameSchema,
  type JsonObject,
  type SystemEvent,
} from "./events.ts";
import {
  CARET_RANGE_PATTERN,
  VERSION_PATTERN,
  satisfiesCaret,
} from "./semver.ts";
import { PLUGIN_ID_PATTERN, type PluginManifest } from "./manifest.ts";

export const SDK_VERSION = "1.0.0";

const RESERVED_FOLDERS = new Set(["assets"]);

export const ContentIdSchema = z
  .string()
  .regex(
    /^[a-z0-9][a-z0-9.-]*:[a-z][a-z-]*\/[a-z0-9][a-z0-9-]*$/,
    "must look like plugin:kind/name",
  );

export const ContentEntrySchema = z.object({
  id: ContentIdSchema,
  replaces: ContentIdSchema.optional(),
  // Another entry of the same kind whose fields fill every one this entry leaves out, so twins share one encoding.
  playsAs: ContentIdSchema.optional(),
  // An older edition's entry that the edition the game plays reprints: this one is reference text linked to that one.
  reprint: ContentIdSchema.optional(),
  // The library headings this entry describes, by heading id ("phb/0123-section#heading"), for coverage.
  library: z.array(z.string()).optional(),
});

export interface ContentEntry {
  readonly id: string;
  readonly replaces?: string | undefined;
  readonly playsAs?: string | undefined;
  readonly reprint?: string | undefined;
  readonly library?: readonly string[] | undefined;
}

type Parsed<T> =
  | {
      readonly ok: true;
      readonly entry: T;
      readonly references: readonly string[];
    }
  | { readonly ok: false; readonly error: z.ZodError };

function parser<T>(
  schema: z.ZodType<T>,
  references?: (entry: T) => readonly string[],
) {
  return (raw: unknown): Parsed<T> => {
    const result = schema.safeParse(raw);
    return result.success
      ? {
          ok: true,
          entry: result.data,
          references: references?.(result.data) ?? [],
        }
      : { ok: false, error: result.error };
  };
}

export interface ContentKind {
  readonly idPrefix: string;
  readonly parse: (raw: unknown) => Parsed<ContentEntry>;
  // An entry for an id no file lists, built from the ones that do, such as one version of an item with several.
  readonly derive?: (
    id: string,
    access: ContentAccess,
  ) => ContentEntry | undefined;
  // Text a book prints that play never reads, like world lore: kept out of the save hash. Its names are
  // common words, so coverage links a heading to one only where a rule names the kind.
  readonly lore?: true;
  // The engine's own values that name an entity of this kind, by the id's name: condition "blinded" is
  // "<book>:condition/blinded". Coverage reports one no book has.
  readonly keys?: readonly string[];
}

// The closure keeps each kind's exact type, so the engine never needs to cast entries.
export function contentKind<T extends ContentEntry>(definition: {
  readonly idPrefix: string;
  readonly schema: z.ZodType<T>;
  readonly references?: (entry: T) => readonly string[];
  readonly derive?: (id: string, access: ContentAccess) => T | undefined;
  readonly lore?: true;
  readonly keys?: readonly string[];
}): ContentKind {
  const { derive, schema, lore, keys } = definition;
  return {
    idPrefix: definition.idPrefix,
    parse: parser(schema, definition.references),
    ...(lore ? { lore } : {}),
    ...(keys ? { keys } : {}),
    // A derived entry is checked like a listed one, so a bug building it can't reach play.
    ...(derive
      ? {
          derive: (id: string, access: ContentAccess) => {
            const built = derive(id, access);
            return built && schema.safeParse(built).success ? built : undefined;
          },
        }
      : {}),
  };
}

export interface EncounterEntry {
  readonly id: string;
}

export interface EncounterKind {
  readonly parse: (raw: unknown) => Parsed<EncounterEntry>;
}

export function encounterKind<T extends EncounterEntry>(definition: {
  readonly schema: z.ZodType<T>;
  readonly references?: (entry: T) => readonly string[];
}): EncounterKind {
  return { parse: parser(definition.schema, definition.references) };
}

export interface SystemOutcomes {
  readonly keys: readonly string[];
  readonly groups?: Readonly<Record<string, readonly string[]>>;
}

export interface SystemContext<S> {
  readonly state: S;
  readonly dice: Dice;
  readonly content: (id: string) => ContentEntry | undefined;
  readonly contentIds: () => readonly string[];
  readonly setting?: string | undefined; // the adventure's, as ContentAccess has it
  // Asks the player in the middle of a step, as for Lucky on a save, and returns their answer. The step is set
  // aside and run again from the start once they answer, with the same dice, so it must stay pure. Missing where
  // nobody can be asked, as in a policy's or a test's context.
  readonly ask?: (question: Question) => string;
}

export type Question = Omit<Decision, "resume">;

// Thrown by `ask` to set the step aside until the player answers; only the engine catches it.
export class Asked extends Error {
  readonly question: Question;
  readonly answers: readonly Answer[]; // those this step had already used

  constructor(question: Question, answers: readonly Answer[]) {
    super(`Waiting on ${question.id}`);
    this.question = question;
    this.answers = answers;
  }
}

export interface Answer {
  readonly id: string;
  readonly answer: string;
}

// A step set aside by `ask`: the frame itself, and the answers it has had so far, in the order it asked.
export const REPLAY_FRAME = "kernel:replay";

export const ReplayPayloadSchema = z.object({
  frame: FrameSchema,
  answers: z.array(z.object({ id: z.string(), answer: z.string() })),
  asked: z.string(), // the question the player is answering now
  answer: z.string(),
});

// Handlers report what happened and never change state, so saves can replay them.
export interface SystemResult {
  readonly events?: readonly SystemEvent[];
  readonly frames?: readonly Frame[]; // the first one listed runs first
}

export interface StoryEffectDef<S> {
  readonly schema: z.ZodType;
  readonly apply: (args: unknown, context: SystemContext<S>) => SystemResult;
  // Content ids the arguments name, checked when the adventure loads.
  readonly references?: (args: unknown) => readonly string[];
}

export interface StoryPredicateDef<S> {
  readonly schema: z.ZodType;
  // `access` reads the run's content, for a predicate about what the party's rules give, as knowing a language.
  readonly evaluate: (
    args: unknown,
    state: S,
    access: ContentAccess,
  ) => boolean;
}

export interface FrameDef<S> {
  // The payload's shape, so a save can be checked at load before a frame runs.
  readonly schema?: z.ZodType;
  readonly run: (
    payload: JsonObject,
    context: SystemContext<S>,
  ) => SystemResult;
}

export function storyEffect<A, S>(definition: {
  readonly schema: z.ZodType<A>;
  readonly apply: (args: A, context: SystemContext<S>) => SystemResult;
  readonly references?: (args: A) => readonly string[];
}): StoryEffectDef<S> {
  const { references } = definition;
  return {
    schema: definition.schema,
    apply: (args, context) =>
      definition.apply(definition.schema.parse(args), context),
    ...(references
      ? { references: (args) => references(definition.schema.parse(args)) }
      : {}),
  };
}

export function storyPredicate<A, S>(definition: {
  readonly schema: z.ZodType<A>;
  readonly evaluate: (args: A, state: S, access: ContentAccess) => boolean;
}): StoryPredicateDef<S> {
  return {
    schema: definition.schema,
    evaluate: (args, state, access) =>
      definition.evaluate(definition.schema.parse(args), state, access),
  };
}

export function frameHandler<P, S>(definition: {
  readonly schema: z.ZodType<P>;
  readonly run: (payload: P, context: SystemContext<S>) => SystemResult;
}): FrameDef<S> {
  return {
    schema: definition.schema,
    run: (payload, context) =>
      definition.run(definition.schema.parse(payload), context),
  };
}

export const AWAIT_FRAME = "kernel:await";

// Suspends play until the decision is answered. A save at this point resumes exactly here.
export function awaitDecision(decision: Decision): Frame {
  return { kind: AWAIT_FRAME, payload: { decision } };
}

// A choice the player makes when starting a game, such as difficulty, kept with the run.
export interface SystemSetting {
  readonly id: string;
  readonly label: string;
  readonly options: readonly {
    readonly id: string;
    readonly label: string;
    readonly detail: string;
    readonly undo?: boolean; // lets the player take back their last choice, as a forgiving option
  }[];
  readonly default: string;
  // A variant rule: its id names the rule's entity, its options are off (the default) then on, and the setup
  // screen offers it folded away as a switch.
  readonly variant?: true;
}

export interface RunSetup {
  readonly settings: Readonly<Record<string, string>>; // one valid option per declared setting
  readonly actors: readonly {
    readonly id: string;
    readonly name: string;
    readonly role: "player" | "companion";
  }[];
  readonly dice: Dice;
  readonly content: (id: string) => ContentEntry | undefined;
  readonly contentIds: () => readonly string[];
  readonly setting?: string | undefined; // the adventure's, as ContentAccess has it
}

export interface ContentAccess {
  readonly content: (id: string) => ContentEntry | undefined;
  // Highest-precedence plugin first, then by id, so when two plugins name the same thing the first one wins.
  readonly contentIds: () => readonly string[];
  // The world the adventure is set in, such as "ravenloft", for content that needs one. None outside a run.
  readonly setting?: string | undefined;
}

export interface ImportSource {
  readonly name: string;
  readonly slug: string;
  readonly text: string; // the whole entry as found, used to spot changes between runs
  readonly data: unknown; // what the system's own code parsed from the text
  readonly problem: string | null; // set when the entry can't be used
}

// An entry that code parsed entirely from a saved book page, with no model involved.
export interface ParsedImport {
  readonly slug: string;
  readonly entry: unknown;
  readonly notes: readonly string[];
}

// A second model pass that compares accepted mechanics with the source text.
export interface ImportVerification {
  readonly system: string;
  readonly schema: Readonly<Record<string, unknown>>;
  readonly applies: (draft: unknown) => boolean;
  readonly prompt: (answer: string, source: ImportSource) => string;
  // Returns a problem, null for a pass, or undefined when the verdict can't be read.
  readonly judge: (
    verdict: unknown,
    source: ImportSource,
  ) => string | null | undefined;
}

// How a system turns one kind of book text into content. Code does as much as it can,
// and the model only fills in what code can't work out on its own.
export interface ImportKind {
  readonly idPrefix: string;
  readonly split: (text: string) => readonly ImportSource[];
  readonly systemPrompt: string;
  readonly prompt: (source: ImportSource) => string;
  readonly modelSchema: Readonly<Record<string, unknown>>;
  readonly maxTokens: number;
  readonly validate: (
    value: unknown,
    source: ImportSource,
  ) => z.ZodSafeParseResult<unknown>;
  // Checks an encoding written ahead of time (`draft --encodings`), which may say more than a model may; `validate`
  // when left out.
  readonly validateProvided?: (
    value: unknown,
    source: ImportSource,
  ) => z.ZodSafeParseResult<unknown>;
  // True when a reviewed entry has the same text, so its mechanics are reused and the model isn't asked.
  readonly matchesReference: (
    source: ImportSource,
    reference: unknown,
  ) => boolean;
  readonly verification: ImportVerification;
  readonly build: (args: {
    readonly source: ImportSource;
    readonly draft: unknown;
    readonly reference: unknown;
    readonly pluginId: string;
    readonly knownIds: readonly string[];
  }) => { readonly entry: unknown; readonly notes: readonly string[] };
}

// What the adventure has planned for the ways an encounter can end.
export interface EncounterOptions {
  readonly canFlee: boolean; // offer the player a way out mid-fight
  // The way out is only the story's default retreat, so a stand-off still ends as won rather than
  // sending the party back to choose the same fight again.
  readonly standOffWins?: boolean;
  // Losing without the player's character dying ends the encounter with outcome "defeat",
  // and otherwise it's partyDefeated. The character dying is always partyDefeated.
  readonly defeatContinues: boolean;
}

// A rest the player may call between scenes. `effect` names one of the system's story effects.
export interface RestOption {
  readonly id: string;
  readonly label: string;
  readonly detail?: string; // one line on what it gives back, such as "Spend Hit Dice"
  readonly effect: string;
}

// Something the player may do between a scene's choices, such as drink a potion, from the character
// sheet rather than the list of choices. `effect` names one of the system's story effects, given `args`.
export interface SceneAction {
  readonly id: string;
  readonly label: string;
  readonly effect: string;
  readonly args: Readonly<Record<string, unknown>>;
  readonly rest?: boolean; // only where the scene allows a rest, as for something that takes one
  readonly hidden?: true; // still answerable, so older saves replay, but not shown, such as a potion at full health
}

// The scene the party is in, as far as a system's actions care: the checks its choices offer now, so an action
// fits what's here, as a spell that opens a lock where a check is about one.
export interface SceneHere {
  readonly checks: readonly unknown[];
  readonly fights?: boolean; // a choice open here starts a fight, so a ward readied now can go off in it
}

export interface SystemDefinition<S> {
  readonly id: string;
  readonly version: string;
  readonly sdk: string;
  readonly contentKinds: Readonly<Record<string, ContentKind>>; // keyed by folder name
  readonly checkSchema: z.ZodType;
  readonly encounters: EncounterKind;
  readonly outcomes: SystemOutcomes;
  readonly stateSchema: z.ZodType<S>;
  readonly eventSchemas: Readonly<Record<string, z.ZodType>>; // payload of each namespaced event
  readonly storyEffects: Readonly<Record<string, StoryEffectDef<S>>>;
  readonly storyPredicates: Readonly<Record<string, StoryPredicateDef<S>>>;
  readonly frames: Readonly<Record<string, FrameDef<S>>>;
  readonly settings?: readonly SystemSetting[];
  readonly createRun: (setup: RunSetup) => S;
  readonly resolveCheck: (
    check: unknown,
    context: SystemContext<S>,
  ) => SystemResult & { readonly outcome: string };
  readonly startEncounter: (
    encounter: unknown,
    context: SystemContext<S>,
    options: EncounterOptions,
  ) => SystemResult;
  readonly applyEvent: (state: S, event: SystemEvent) => S;
  readonly nextDecision: (state: S, access: ContentAccess) => Decision | null;
  // The rests the rules allow right now, offered with each scene's choices.
  readonly rests?: (state: S) => readonly RestOption[];
  // What happens to the system's state as the party enters a scene, as time passing for the dead.
  readonly sceneEntered?: (
    state: S,
    access: ContentAccess,
  ) => readonly SystemEvent[];
  // What the player may do between the scene's choices right now, offered with them.
  readonly sceneActions?: (
    state: S,
    access: ContentAccess,
    here?: SceneHere,
  ) => readonly SceneAction[];
  readonly importKinds?: Readonly<Record<string, ImportKind>>; // keyed by content folder
  // Ranks a plugin when entries of the same name collide, lower first. Unset ranks all plugins alike, by id.
  // The adventure being played, and the plugins its manifest's precedence lists, still come first.
  readonly precedence?: (plugin: PluginManifest) => number;
  // The edition a plugin follows, when the system reads an unset one as something else. Unset: the manifest's.
  readonly edition?: (plugin: PluginManifest) => string;
  // What check-pack reports about an entry that loads but would play wrong, as a rule placed where nothing reads it.
  // Only check-pack asks, so it never stops a game loading.
  readonly lint?: (entry: ContentEntry) => readonly string[];
  // A book section's kind from the system's own wording, such as "monster" for a stat block, for the import library.
  readonly libraryKind?: (body: string) => string | null;
  readonly htmlParsers?: Readonly<
    Record<
      string,
      (
        html: string,
        pluginId: string,
        knownIds?: readonly string[], // what other plugins hold, so a book can refer to their classes and feats
        contentOf?: (id: string) => unknown, // and what those entries say, such as the spells a monster casts
      ) => readonly ParsedImport[]
    >
  >; // keyed by content folder
  readonly decidePolicy: (
    decision: Decision,
    context: SystemContext<S>,
  ) => string;
  // Decisions decidePolicy can also make well for the player, such as a combat turn. The test bot
  // uses this to play like a sensible person rather than at random.
  readonly tactical?: (decision: Decision) => boolean;
}

// What the engine sees: the system's state type is opaque to it.
export type GameSystem = SystemDefinition<unknown>;

function assertNamespaced(id: string, names: readonly string[]): void {
  for (const name of names) {
    if (!name.startsWith(`${id}:`)) {
      throw new Error(
        `System ${id}: "${name}" must be namespaced as ${id}:name`,
      );
    }
  }
}

const RESERVED_IDS = new Set(["kernel", "story"]);

// A broken system is a programming error, so it fails at startup rather than reporting issues.
export function defineSystem<S>(system: SystemDefinition<S>): GameSystem {
  const fail = (message: string): never => {
    throw new Error(`System ${system.id}: ${message}`);
  };

  if (!PLUGIN_ID_PATTERN.test(system.id)) fail("invalid id");
  if (RESERVED_IDS.has(system.id)) fail("this id is reserved");
  if (!VERSION_PATTERN.test(system.version)) fail("version must be x.y.z");
  if (!CARET_RANGE_PATTERN.test(system.sdk)) fail("sdk must be a caret range");
  if (!satisfiesCaret(SDK_VERSION, system.sdk))
    fail(`needs SDK ${system.sdk}, not ${SDK_VERSION}`);

  const { keys, groups = {} } = system.outcomes;
  if (keys.length === 0) fail("must declare at least one outcome");
  if (new Set(keys).size !== keys.length) fail("outcome keys must be unique");
  for (const [group, members] of Object.entries(groups)) {
    if (keys.includes(group))
      fail(`outcome group "${group}" has the same name as a key`);
    for (const member of members) {
      if (!keys.includes(member))
        fail(`outcome group "${group}" has unknown key "${member}"`);
    }
  }

  for (const folder of Object.keys(system.contentKinds)) {
    if (RESERVED_FOLDERS.has(folder))
      fail(`content folder "${folder}" is reserved`);
  }

  for (const names of [
    system.storyEffects,
    system.storyPredicates,
    system.frames,
    system.eventSchemas,
  ]) {
    assertNamespaced(system.id, Object.keys(names));
  }

  // The engine only ever hands a system back state that system produced, or that passed its stateSchema.
  return Object.freeze(system) as unknown as GameSystem;
}
