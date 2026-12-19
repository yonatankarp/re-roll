import { execFileSync } from "node:child_process";
import {
  mkdir,
  mkdtemp,
  readFile,
  readdir,
  rm,
  writeFile,
} from "node:fs/promises";
import { tmpdir } from "node:os";
import { join } from "node:path";
import { z } from "zod";
import type { GameSystem } from "#sdk";
import { formatIssue } from "../../engine/kernel/issues.ts";
import { loadRun, scanPlugins } from "../../engine/run/loader.ts";
import { createRunContext } from "../../engine/run/turn.ts";
import {
  createNodeStorage,
  createPlayStorage,
} from "../../engine/platform/node/storage.ts";
import { createGame } from "../../engine/shell/session.ts";
import type { SystemUi } from "../../engine/shell/system-ui.ts";
import {
  type Driver,
  type Screen,
  createDriver,
} from "../../engine/tools/headless.ts";
import { playRun } from "../../engine/tools/bot.ts";
import { dndUi } from "../../plugins/systems/dnd5.5e/ui/index.ts";
import { d6System } from "../../tests/fixtures/system-d6/index.ts";
import { systems } from "../systems.ts";

// Records the black-box goldens for the Kotlin rewrite (kotlin/docs/blackbox.md): each case of
// kotlin/testing/blackbox/corpus.json played through the same game layer as `npm run play`, every screen mapped
// to the contract and written to kotlin/testing/blackbox/cases/<pack>/<adventure>/<case>.json.
// npm run blackbox:record [-- --out=dir]   writes the goldens (or into dir)
// npm run blackbox:check                   records again into a temporary folder and diffs against the goldens
// Both take --dir=<folder holding corpus.json and cases/>, such as the private books repository's (blackbox.md).

const CONTRACT = "blackbox/1";
const MAX_BOT_DECISIONS = 600;

// d6 has no UI plugin, so the shell shows it through this: no words for its own events, no sheets or board, and
// each decision's options as one plain list in the order the engine gives them.
const d6Ui: SystemUi = {
  systemId: "d6",
  about: "",
  sheets: () => [],
  combat: () => null,
  describe: () => null,
  actorOf: () => null,
  optionGroups: (decision) => [
    {
      title: null,
      options: decision.options.map(({ id, label }) => ({
        id,
        label,
        detail: null,
      })),
    },
  ],
  playerDied: () => false,
};

// Each pack is read from its own root only: never books/, and the d6 fixtures share their ids with the shipped ones.
const PACKS: Readonly<
  Record<
    string,
    {
      readonly roots: readonly string[];
      readonly systems: readonly GameSystem[];
      readonly ui: SystemUi;
    }
  >
> = {
  d6: { roots: ["tests/fixtures"], systems: [d6System], ui: d6Ui },
  dnd: { roots: ["plugins"], systems, ui: dndUi },
  // The owner's book adventures, recorded only into the private books repository (blackbox.md).
  books: { roots: ["plugins", "books"], systems, ui: dndUi },
};

const Ref = z.union([z.string(), z.number()]);
const CommandSchema = z.union([
  Ref,
  z.object({ choose: Ref }).strict(),
  z.object({ act: z.array(z.string()).min(1) }).strict(),
  z.object({ save: z.string().min(1) }).strict(),
  z.object({ load: z.string().min(1) }).strict(),
  z.object({ delete: z.string().min(1) }).strict(),
  z.object({ saves: z.literal(true) }).strict(),
  z.object({ restart: z.string().min(1) }).strict(),
]);
type Command = z.infer<typeof CommandSchema>;

const CaseSchema = z
  .object({
    pack: z.enum(["d6", "dnd", "books"]),
    adventure: z.string(),
    name: z.string().regex(/^[a-z0-9-]+$/),
    milestone: z.enum(["A", "B", "gate"]),
    purpose: z.string(),
    seed: z.string().min(1),
    settings: z.record(z.string(), z.string()).optional(),
    bot: z.object({ smart: z.boolean() }).strict().optional(),
    commands: z.array(CommandSchema).optional(),
  })
  .strict()
  .refine(
    (item) => (item.bot === undefined) !== (item.commands === undefined),
    { error: "a case has either bot or commands" },
  );
type Case = z.infer<typeof CaseSchema>;

const CorpusSchema = z
  .object({ contract: z.literal(CONTRACT), cases: z.array(CaseSchema) })
  .strict();

// The contract's screen: what the player can observe. Core is compared from milestone A; shown is what the
// system's UI and the shell draw, compared once the Kotlin game draws it (blackbox.md).
function observe(screen: Screen, told: Screen["lines"]): unknown {
  if (screen.problems.length > 0) {
    throw new Error(`Stuck: ${screen.problems.join("; ")}`);
  }
  const details = Object.fromEntries(
    screen.choices.flatMap((choice) =>
      choice.detail === null ? [] : [[choice.id, choice.detail]],
    ),
  );
  return {
    scene: screen.scene,
    told: told.filter((line) => line.kind === "scene").map((line) => line.text),
    decision: screen.decision,
    actor: screen.actor,
    prompt: screen.prompt,
    choices: screen.choices.map(({ id, label }) => ({ id, label })),
    ended: screen.ended,
    shown: {
      ending: screen.endingName,
      log: told.map(({ kind, text }) => ({ kind, text })),
      details,
      endsEarly: screen.choices
        .filter((choice) => choice.endsEarly)
        .map((choice) => choice.id),
      card: screen.card && {
        title: screen.card.title,
        lines: screen.card.lines,
        footer: screen.card.footer ?? null,
      },
      combat: screen.combat && {
        title: screen.combat.title,
        combatants: screen.combat.combatants.map(
          ({ name, side, active, details: about, status }) => ({
            name,
            side,
            active,
            details: about,
            status,
          }),
        ),
      },
      party: screen.party.map(({ id, title, subtitle, summary, tags }) => ({
        id,
        title,
        subtitle,
        summary,
        tags,
      })),
      playerDied: screen.playerDied,
    },
  };
}

// A refusal as the contract's code, never the old shell's words.
function refusal(error: unknown): string {
  const text = error instanceof Error ? error.message : String(error);
  if (
    /^There is no choice \d+ on screen$|isn't one of the choices on screen$/.test(
      text,
    )
  ) {
    return "notAChoice";
  }
  if (text.includes("matches more than one choice")) return "ambiguous";
  if (text.startsWith("There is no save")) return "noSuchSave";
  throw error instanceof Error ? error : new Error(text);
}

const savePath = (adventure: string, name: string): string =>
  `saves/${adventure}-${name}.json`;

// The save list without paths and times, in code-point order of each entry's JSON (so by kind, then name), since
// saves made in one millisecond list in either order.
async function listing(driver: Driver, adventure: string): Promise<unknown> {
  const prefix = `saves/${adventure}-`;
  return (await driver.saves())
    .map((save) => ({
      kind: save.kind,
      name:
        save.kind === "manual" && save.path.startsWith(prefix)
          ? save.path.slice(prefix.length, -".json".length)
          : null,
      adventure: save.adventure,
      steps: save.steps,
      ended: save.ended,
    }))
    .map((save) => ({ save, key: JSON.stringify(save) }))
    .sort((a, b) => (a.key < b.key ? -1 : a.key > b.key ? 1 : 0))
    .map(({ save }) => save);
}

// What the command returns beyond the screen: only the save list does.
async function perform(
  driver: Driver,
  adventure: string,
  command: Command,
): Promise<unknown> {
  if (typeof command === "string" || typeof command === "number") {
    await driver.choose(command);
  } else if ("choose" in command) await driver.choose(command.choose);
  else if ("act" in command) await driver.act(...command.act);
  else if ("save" in command) await driver.save(command.save);
  else if ("load" in command) {
    await driver.load(savePath(adventure, command.load));
  } else if ("delete" in command) {
    await driver.deleteSave(savePath(adventure, command.delete));
  } else if ("saves" in command) return listing(driver, adventure);
  else await driver.restart(command.restart);
  return undefined;
}

// Lines told by this command: a start, load or restart tells a new log, any other command adds to it.
const RETOLD = (command: Command): boolean =>
  typeof command === "object" && ("load" in command || "restart" in command);

// The bot's answers, each with the decision it answered, so recording can check the screen waits on that one.
async function botAnswers(
  item: Case,
): Promise<{ readonly decisionId: string; readonly optionId: string }[]> {
  const pack = PACKS[item.pack];
  if (!pack) throw new Error(`No pack ${item.pack}`);
  const storage = await createNodeStorage(process.cwd());
  const catalog = await scanPlugins(storage, pack.roots);
  const loaded = await loadRun(storage, catalog, pack.systems, [
    item.adventure,
  ]);
  if (!loaded.ok) throw new Error(loaded.issues.map(formatIssue).join("\n"));
  const run = playRun(
    createRunContext(loaded.registry, item.adventure),
    item.seed,
    {
      maxDecisions: MAX_BOT_DECISIONS,
      smart: item.bot?.smart ?? false,
      ...(item.settings ? { settings: item.settings } : {}),
    },
  );
  if (run.outcome === "tooLong") {
    throw new Error(
      `${item.name}: the bot took over ${String(MAX_BOT_DECISIONS)} decisions`,
    );
  }
  return run.inputs.flatMap((input) =>
    input.kind === "answer" ? [input] : [],
  );
}

async function record(item: Case, stamp: string): Promise<string> {
  const pack = PACKS[item.pack];
  if (!pack) throw new Error(`No pack ${item.pack}`);
  const answers = item.bot ? await botAnswers(item) : null;
  const commands: Command[] =
    item.commands ?? (answers ?? []).map((answer) => answer.optionId);
  const expected = answers?.map((answer) => answer.decisionId);
  const saves = await mkdtemp(join(tmpdir(), "blackbox-"));
  try {
    const driver = createDriver(
      createGame({
        storage: await createPlayStorage(process.cwd(), saves),
        roots: pack.roots,
        systems: pack.systems,
        uis: [pack.ui],
      }),
    );
    const start = {
      start: {
        adventure: item.adventure,
        seed: item.seed,
        ...(item.settings ? { settings: item.settings } : {}),
      },
    };
    await driver.start(item.adventure, {
      seed: item.seed,
      ...(item.settings ? { settings: item.settings } : {}),
    });
    const steps: string[] = [
      JSON.stringify({
        command: start,
        screen: observe(driver.screen(), driver.screen().lines),
      }),
    ];
    for (const [index, command] of commands.entries()) {
      if (expected && driver.screen().decision !== expected[index]) {
        throw new Error(
          `${item.name}: step ${String(index + 1)} waits on ${String(driver.screen().decision)}, the bot answered ${String(expected[index])}`,
        );
      }
      const before = driver.view().log.length;
      let result: unknown;
      let refused: string | undefined;
      try {
        result = await perform(driver, item.adventure, command);
      } catch (error) {
        refused = refusal(error);
      }
      if (expected && refused) {
        throw new Error(
          `${item.name}: the bot's answer ${JSON.stringify(command)} is not on screen`,
        );
      }
      const screen = driver.screen();
      const told =
        RETOLD(command) && !refused
          ? screen.lines
          : driver.view().log.slice(before);
      steps.push(
        JSON.stringify({
          command,
          ...(refused ? { refused } : {}),
          ...(result === undefined ? {} : { saves: result }),
          screen: observe(screen, told),
        }),
      );
    }
    const head = JSON.stringify(
      {
        contract: CONTRACT,
        recordedAt: stamp,
        pack: item.pack,
        adventure: item.adventure,
        name: item.name,
        milestone: item.milestone,
        purpose: item.purpose,
      },
      null,
      2,
    );
    // One step a line, so a diff names the step that changed.
    return `${head.slice(0, -2)},\n  "steps": [\n    ${steps.join(",\n    ")}\n  ]\n}\n`;
  } finally {
    await rm(saves, { recursive: true, force: true });
  }
}

// The old game's commit, marked when its code differs from that commit.
function stampOf(): string {
  const git = (...args: string[]): string =>
    execFileSync("git", args, { encoding: "utf8" }).trim();
  const head = git("rev-parse", "HEAD");
  const dirty = git(
    "status",
    "--porcelain",
    "--",
    "engine",
    "plugins",
    "app",
    "tests/fixtures",
    "package-lock.json",
  );
  return dirty ? `${head}+dirty` : head;
}

const fileOf = (root: string, item: Case): string =>
  join(root, "cases", item.pack, item.adventure, `${item.name}.json`);

async function filesUnder(dir: string): Promise<string[]> {
  const entries = await readdir(dir, {
    withFileTypes: true,
    recursive: true,
  }).catch(() => []);
  return entries
    .filter((entry) => entry.isFile() && entry.name.endsWith(".json"))
    .map((entry) => join(entry.parentPath, entry.name))
    .sort();
}

const flags = process.argv.slice(2);
const flag = (name: string): string | undefined =>
  flags.find((item) => item.startsWith(`--${name}=`))?.slice(name.length + 3);
const check = flags.includes("--check");
const BLACKBOX = flag("dir") ?? "kotlin/testing/blackbox";
const out =
  flag("out") ??
  (check ? await mkdtemp(join(tmpdir(), "blackbox-check-")) : BLACKBOX);

const corpus = CorpusSchema.parse(
  JSON.parse(await readFile(join(BLACKBOX, "corpus.json"), "utf8")),
);
const names = new Set<string>();
for (const item of corpus.cases) {
  const file = fileOf("", item);
  if (names.has(file)) throw new Error(`Two cases at ${file}`);
  names.add(file);
}
if (!check) await rm(join(out, "cases"), { recursive: true, force: true });
const stamp = stampOf();
let screens = 0;
for (const item of corpus.cases) {
  const text = await record(item, stamp);
  screens += text
    .split("\n")
    .filter((line) => line.startsWith('    {"command"')).length;
  await mkdir(join(fileOf(out, item), ".."), { recursive: true });
  await writeFile(fileOf(out, item), text);
}
console.log(
  `${String(corpus.cases.length)} cases, ${String(screens)} screens, at ${stamp}`,
);

if (check) {
  // The stamp is left out: the goldens differ from a new recording only where the old game's behaviour did.
  const unstamped = (text: string): string =>
    text.replace(/^ {2}"recordedAt": .*$/m, "");
  const golden = (await filesUnder(join(BLACKBOX, "cases"))).map((file) =>
    file.slice(BLACKBOX.length),
  );
  const fresh = (await filesUnder(join(out, "cases"))).map((file) =>
    file.slice(out.length),
  );
  const drifted: string[] = [];
  for (const file of new Set([...golden, ...fresh])) {
    const was = await readFile(join(BLACKBOX, file), "utf8").catch(() => null);
    const now = await readFile(join(out, file), "utf8").catch(() => null);
    if (was === null || now === null) {
      drifted.push(
        `${file}: ${was === null ? "no golden" : "no longer in the corpus"}`,
      );
      continue;
    }
    const before = unstamped(was).split("\n");
    const after = unstamped(now).split("\n");
    const line = before.findIndex((text, index) => text !== after[index]);
    if (line >= 0 || before.length !== after.length) {
      drifted.push(
        `${file}: differs from line ${String((line >= 0 ? line : before.length) + 1)}`,
      );
    }
  }
  for (const item of drifted) console.log(`drift ${item}`);
  console.log(
    drifted.length === 0
      ? "No drift: the old game shows the goldens' screens."
      : `${String(drifted.length)} cases drifted; the new recording is in ${out}`,
  );
  if (drifted.length > 0) process.exitCode = 1;
  else await rm(out, { recursive: true, force: true });
}
