import {
  ATTITUDES,
  GREETINGS,
  type KeywordGuess,
  NEXT,
  NO_ROLL,
  SCENE,
  SKILLS,
  keywordGuess,
} from "./slm-poc-scene.ts";
import {
  NARRATORS,
  type NarratorId,
  type PocReply,
  type PocRequest,
  type Scored,
} from "./slm-poc-worker.ts";

// Throwaway proof of concept: shows what each approach would pre-fill for a typed action.

const SAMPLES = [
  "I try to calm the frightened horse",
  "I climb the wall to look over",
  "I bluff the guard that we're expected",
  "I search the cart for anything hidden",
];

const $ = (id: string): HTMLElement => {
  const found = document.getElementById(id);
  if (found === null) throw new Error(`#${id} missing`);
  return found;
};
const action = $("action") as HTMLTextAreaElement;
const threshold = $("threshold") as HTMLInputElement;
const floor = $("floor") as HTMLInputElement;

const skillName = (id: string | null): string =>
  SKILLS.find((skill) => skill.id === id)?.name ?? "—";
const targetName = (id: string): string =>
  SCENE.targets.find((target) => target.id === id)?.name ?? id;
const choiceLabel = (id: string): string => {
  const choice = SCENE.choices.find((each) => each.id === id);
  if (choice === undefined) return id;
  return choice.skill === undefined
    ? `“${choice.label}”`
    : `“${choice.label}” (${skillName(choice.skill)} DC ${String(choice.dc)})`;
};
const mb = (bytes: number): string => `${(bytes / 1e6).toFixed(1)} MB`;
const ms = (time: number): string => `${time.toFixed(0)} ms`;

function list(
  target: HTMLElement,
  rows: readonly (readonly [string, string])[],
): void {
  target.replaceChildren(
    ...rows.flatMap(([term, value]) => {
      const dt = document.createElement("dt");
      dt.textContent = term;
      const dd = document.createElement("dd");
      dd.textContent = value;
      return [dt, dd];
    }),
  );
}

function drawScene(): void {
  const scene = $("scene");
  const left = document.createElement("div");
  const right = document.createElement("div");
  const heading = document.createElement("h2");
  heading.textContent = SCENE.title;
  const text = document.createElement("p");
  text.textContent = SCENE.text;
  const choices = document.createElement("ul");
  for (const choice of SCENE.choices) {
    const item = document.createElement("li");
    item.textContent = choiceLabel(choice.id);
    choices.append(item);
  }
  const people = document.createElement("ul");
  for (const target of SCENE.targets.filter((each) => each.id !== "place")) {
    const item = document.createElement("li");
    item.textContent = target.name;
    people.append(item);
  }
  left.append(heading, text, "Choices:", choices, "Characters:", people);
  const hero = document.createElement("h2");
  hero.textContent = SCENE.hero;
  const skills = document.createElement("div");
  skills.className = "skills";
  for (const skill of SKILLS) {
    const cell = document.createElement("span");
    cell.textContent = `${skill.name} ${skill.bonus >= 0 ? "+" : ""}${String(skill.bonus)}`;
    skills.append(cell);
  }
  const state = document.createElement("dl");
  state.id = "state";
  right.append(hero, skills, state);
  scene.append(left, right);
}

// The mock outcome state: what Confirm changes. Page-only, where the real feature would fold events.
let clock = 0;
const attitudes: Record<string, number> = { ...SCENE.witnesses };
const advantages: string[] = [];
let rudeness = 0; // the town's memory of rude acts, for the reputation rule
const usedHooks = new Set<string>(); // a hook fires once; after that the general tiers apply
function drawState(): void {
  list($("state"), [
    [
      "Clock",
      `${SCENE.clock.name}: ${String(clock)}/${String(SCENE.clock.size)}`,
    ],
    ...Object.entries(attitudes).map(
      ([id, level]) => [targetName(id), ATTITUDES[level] ?? "hostile"] as const,
    ),
    ["Advantage", advantages.join("; ") || "none"],
  ]);
}

interface Outcome {
  readonly lines: readonly string[];
  readonly apply?: () => void; // only outcomes with no roll; rolling isn't part of this POC
  readonly facts?: string; // what the game decided, for a narrator model to put into words
}

// The facts a narrator gets: the scene, who is present and how they feel, and the game's decision.
function facts(decision: readonly string[]): string {
  const people = SCENE.targets
    .filter((target) => target.id !== "place")
    .map((target) => {
      const level = attitudes[target.id];
      return `- ${target.embed}${level === undefined ? "" : ` (${ATTITUDES[level] ?? "hostile"} toward the hero)`}`;
    });
  return [
    `Scene: ${SCENE.title}. ${SCENE.text}`,
    "People present:",
    ...people,
    `The hero: ${SCENE.hero}.`,
    `What the hero does: "${lastText}"`,
    "What the game decided:",
    ...decision.map((line) => `- ${line}`),
  ].join("\n");
}
let outcome: Outcome | null = null;
let lastText = "";

function tick(): string {
  return clock >= SCENE.clock.size
    ? "The gate is already shut for the night."
    : clock + 1 === SCENE.clock.size
      ? `The clock fills (${String(SCENE.clock.size)}/${String(SCENE.clock.size)}): the gate shuts for the night.`
      : `Time passes: ${SCENE.clock.name} ${String(clock + 1)}/${String(SCENE.clock.size)}.`;
}
function witnessed(): string[] {
  return Object.entries(attitudes).map(([id, level]) =>
    level === 0
      ? `${targetName(id)} saw that, and is already hostile.`
      : `${targetName(id)} saw that: ${ATTITUDES[level] ?? ""} → ${ATTITUDES[level - 1] ?? ""}.`,
  );
}
function drawOutcome(): void {
  const box = $("outcome");
  box.replaceChildren(
    ...(outcome?.lines ?? []).map((line) => {
      const p = document.createElement("p");
      p.textContent = line;
      return p;
    }),
  );
  ($("confirm") as HTMLButtonElement).disabled = outcome?.apply === undefined;
}
// The next scene: nothing here is written for the free actions; general rules and stock lines
// read the state they left. Each line says which mechanism made it.
function drawNext(): void {
  const lines: [string, string][] = [];
  const shut = clock >= SCENE.clock.size;
  const scene = shut ? NEXT.outside : NEXT.inside;
  if (shut) {
    lines.push(
      [
        "Rule: time",
        "You took too long and the gate shut: no long rest out here tonight.",
      ],
      ["Rule: time", "Roll for a wandering encounter at night (1 in 6)."],
      ["Rule: time", `${targetName("marl")} got his cart in without you.`],
    );
  }
  const attitude = (id: string): (typeof ATTITUDES)[number] =>
    ATTITUDES[attitudes[id] ?? 1] ?? "hostile";
  for (const id of scene.present) {
    lines.push([
      "Stock reaction",
      GREETINGS[attitude(id)].replace("{name}", targetName(id)),
    ]);
  }
  if (!shut) {
    const prices = { hostile: 0, indifferent: 10, friendly: 8 };
    const price = prices[attitude("marl")];
    lines.push([
      "Rule: attitude → trade",
      price === 0
        ? `Buy supplies from ${targetName("marl")}: he won't sell to you.`
        : `Buy supplies from ${targetName("marl")}: ${String(price)} gp${price < 10 ? " (a friend's price)" : ""}.`,
    ]);
    const social = {
      hostile: " with disadvantage",
      indifferent: " normally",
      friendly: " with advantage",
    }[attitude("brenna")];
    lines.push([
      "Rule: attitude → social checks",
      `[Persuasion DC 12] Ask ${targetName("brenna")} about the road north: rolled${social}.`,
    ]);
    if (rudeness >= 2)
      lines.push([
        "Rule: reputation",
        "Word of your manners has spread: the watch follows you, so Stealth and Sleight of Hand in town have disadvantage.",
      ]);
  }
  for (const effect of advantages)
    lines.push(["Carried over", `You still have ${effect}.`]);
  const box = $("next");
  const heading = document.createElement("h2");
  heading.textContent = `Next: ${scene.title}`;
  const text = document.createElement("p");
  text.textContent = scene.text;
  const dl = document.createElement("dl");
  list(dl, lines);
  box.replaceChildren(heading, text, dl);
}

function confirm(): void {
  if (outcome?.apply === undefined) return;
  outcome.apply();
  const item = document.createElement("li");
  // The narrator's words stand in for the player's words and the stock line; the rest is mechanics.
  item.textContent =
    narration === ""
      ? outcome.lines.join(" ")
      : [narration, ...outcome.lines.slice(2)].join(" ");
  $("journal").prepend(item);
  outcome = null;
  drawOutcome();
  drawState();
}

// One worker per model, so a slow chat answer never holds up the live embedding column.
function startWorker(onReply: (reply: PocReply) => void): Worker {
  const worker = new Worker(new URL("./slm-poc-worker.ts", import.meta.url), {
    type: "module",
  });
  worker.addEventListener("message", (event: MessageEvent<PocReply>) => {
    onReply(event.data);
  });
  return worker;
}
const send = (worker: Worker, request: PocRequest): void => {
  worker.postMessage(request);
};

// What each approach said about the action being suggested, for the history table.
interface Row {
  readonly action: string;
  keywords: string;
  embed: string;
  chat: string;
  readonly cells: HTMLTableCellElement[];
}
let row: Row | null = null;
function update(field: "keywords" | "embed" | "chat", text: string): void {
  if (row === null) return;
  row[field] = text;
  const cell = row.cells[{ keywords: 1, embed: 2, chat: 3 }[field]];
  if (cell) cell.textContent = text;
}
function newRow(text: string): void {
  const tr = document.createElement("tr");
  const cells = [0, 1, 2, 3].map(() => document.createElement("td"));
  tr.append(...cells);
  $("history").prepend(tr);
  const [first] = cells;
  if (first) first.textContent = text;
  row = { action: text, keywords: "", embed: "", chat: "", cells };
}

function showKeywords(guess: KeywordGuess): void {
  const choice =
    guess.choice === null
      ? "no match → general outcome"
      : `${choiceLabel(guess.choice)} (${String(guess.overlap)} shared word${guess.overlap === 1 ? "" : "s"})`;
  list($("keywords"), [
    ["Skill", skillName(guess.skill)],
    ["Target", targetName(guess.target)],
    ["Choice", choice],
    ["Time", "< 1 ms"],
  ]);
  update(
    "keywords",
    `${skillName(guess.skill)} · ${targetName(guess.target)} · ${guess.choice ?? "no match"}`,
  );
}

// Embeddings: cosine scores against each label, top skill, top target, best choice over the threshold.
let lastEmbed: Extract<PocReply, { type: "embed" }> | null = null;
let embedRuns = 0;
const top = (
  scored: readonly Scored[],
  name: (id: string) => string,
  count: number,
): string =>
  scored
    .slice(0, count)
    .map((each) => `${name(each.id)} ${each.score.toFixed(2)}`)
    .join(", ");
function showEmbed(): void {
  if (lastEmbed === null) return;
  const [best] = lastEmbed.choices;
  const [top1] = lastEmbed.skills;
  const [target] = lastEmbed.targets;
  const limit = Number(threshold.value);
  // No roll when an ordinary action fits better than any skill; no suggestion when nothing fits well.
  const noRollScore = lastEmbed.noRoll[0]?.score ?? 0;
  const noRoll = top1 === undefined || noRollScore >= top1.score;
  const unsure = !noRoll && top1.score < Number(floor.value);
  const skill = noRoll || unsure ? undefined : top1;
  const verdict = noRoll
    ? `No roll: it just happens (${noRollScore.toFixed(2)} ≥ best skill)`
    : unsure
      ? `Unsure: no skill reaches ${Number(floor.value).toFixed(2)}, the player picks`
      : skillName(top1.id);
  // A check choice only matches when it rolls the suggested skill; a bluff isn't "talk your way past".
  const bestSkill = SCENE.choices.find((each) => each.id === best?.id)?.skill;
  // A choice with no check matches on its words alone: the player just takes it, with no roll.
  const direct =
    best !== undefined && bestSkill === undefined && best.score >= limit;
  const matched =
    direct ||
    (skill !== undefined &&
      best !== undefined &&
      best.score >= limit &&
      bestSkill === skill.id);
  const choice =
    best === undefined
      ? "—"
      : matched
        ? `${choiceLabel(best.id)} ${best.score.toFixed(2)}`
        : best.score < limit
          ? `no match → general outcome (best ${best.id} ${best.score.toFixed(2)} < ${limit.toFixed(2)})`
          : `no match → general outcome (${best.id} ${best.score.toFixed(2)} rolls ${skillName(bestSkill ?? null)}, not ${skillName(skill?.id ?? null)})`;
  // What would happen if the player confirmed: the tiers, then the no-roll extras.
  const hookScore = lastEmbed.hooks.find((each) => !usedHooks.has(each.id));
  const hook =
    !matched && hookScore !== undefined && hookScore.score >= limit
      ? SCENE.hooks.find(
          (each) => each.id === hookScore.id && each.target === target?.id,
        )
      : undefined;
  const said = `“${lastText}”`;
  if (direct) {
    outcome = {
      lines: [
        `That's the choice ${choiceLabel(best.id)}: it applies its own results, with no roll.`,
      ],
    };
  } else if (hook !== undefined) {
    outcome = {
      lines: [
        said,
        hook.line,
        `Scene hook ${hook.id}: ${hook.effect}.`,
        tick(),
      ],
      facts: facts([
        "It needs no roll and it works.",
        hook.line,
        "The horse will be easier to handle from now on.",
      ]),
      apply: () => {
        advantages.push(hook.effect);
        usedHooks.add(hook.id);
        clock = Math.min(SCENE.clock.size, clock + 1);
      },
    };
  } else if (noRoll) {
    const kind = NO_ROLL.find((each) => each.id === lastEmbed?.noRoll[0]?.id);
    const rude = kind?.id === "rude";
    outcome = {
      lines: [said, kind?.line ?? "", tick(), ...(rude ? witnessed() : [])],
      facts: facts(
        rude
          ? [
              "It needs no roll and simply happens.",
              "It is rude, and the people present saw it.",
              ...witnessed(),
            ]
          : kind?.id === "chat"
            ? ["It needs no roll.", "Nobody has much to say back."]
            : [
                "It needs no roll and simply happens.",
                "Nothing much comes of it.",
              ],
      ),
      apply: () => {
        clock = Math.min(SCENE.clock.size, clock + 1);
        if (!rude) return;
        rudeness += 1;
        for (const id of Object.keys(attitudes))
          attitudes[id] = Math.max(0, (attitudes[id] ?? 0) - 1);
      },
    };
  } else if (unsure) {
    outcome = {
      lines: ["The player picks a skill, then it resolves as a roll would."],
    };
  } else if (matched) {
    const authored = SCENE.choices.find((each) => each.id === best.id);
    outcome = {
      lines: [
        `Roll ${skillName(top1.id)} against DC ${String(authored?.dc)}: “${authored?.label ?? ""}” applies its own results.`,
      ],
    };
  } else {
    outcome = {
      lines: [
        `Roll ${skillName(top1.id)}: a success earns a general outcome (attitude +1, a clue, advantage or a clock tick).`,
      ],
    };
  }
  drawOutcome();
  list($("embed"), [
    [
      "Suggest",
      direct
        ? "No roll: an existing choice"
        : hook === undefined
          ? verdict
          : `Scene hook: ${hook.id}`,
    ],
    ["Skills", top(lastEmbed.skills, skillName, 3)],
    ["Target", top(lastEmbed.targets, targetName, 2)],
    ["Choice", choice],
    [
      "No roll",
      top(lastEmbed.noRoll, (id) => id, 3) +
        `; hook ${top(lastEmbed.hooks, (id) => id, 1)}`,
    ],
    ["Time", `${ms(lastEmbed.ms)}${embedRuns === 1 ? " (first, cold)" : ""}`],
  ]);
  update(
    "embed",
    `${noRoll ? "no roll" : unsure ? "unsure" : skillName(top1.id)} · ${targetName(target?.id ?? "")} · ${matched ? best.id : "no match"} · ${ms(lastEmbed.ms)}`,
  );
}

function progress(status: HTMLElement, loaded: number, total: number): void {
  status.textContent = `Downloading ${mb(loaded)} of ${mb(total)} (${total > 0 ? ((100 * loaded) / total).toFixed(0) : "0"}%)…`;
}
const readyText = (reply: Extract<PocReply, { type: "ready" }>): string =>
  `Ready: ${mb(reply.bytes)} on ${reply.device} (${reply.dtype}), loaded in ${reply.seconds.toFixed(1)} s`;

const embedStatus = $("embed-status");
const embedWorker = startWorker((reply) => {
  if (reply.type === "progress")
    progress(embedStatus, reply.loaded, reply.total);
  else if (reply.type === "ready") embedStatus.textContent = readyText(reply);
  else if (reply.type === "error") {
    embedStatus.textContent = reply.message;
    embedStatus.classList.add("bad");
  } else if (reply.type === "embed" && reply.id === requestId) {
    embedRuns += 1;
    lastEmbed = reply;
    showEmbed();
    maybeNarrate();
  }
});

// Chat: the model writes JSON; anything outside the scene's ids is shown as invalid, not fixed.
let chatWorker: Worker | null = null;
let chatRuns = 0;
const chatStatus = $("chat-status");
const chatLine = document.createElement("div");
chatStatus.append(chatLine);
function showChat(raw: string, time: number): void {
  chatRuns += 1;
  let parsed: { skill?: unknown; target?: unknown; choice?: unknown } = {};
  let problem = "";
  try {
    parsed = JSON.parse(/\{[\s\S]*?\}/.exec(raw)?.[0] ?? "") as typeof parsed;
  } catch {
    problem = "not JSON";
  }
  const valid = (value: unknown, ids: readonly string[]): string | null =>
    typeof value === "string" && ids.includes(value) ? value : null;
  const skill = valid(
    parsed.skill,
    SKILLS.map((each) => each.id),
  );
  const target = valid(
    parsed.target,
    SCENE.targets.map((each) => each.id),
  );
  const choice =
    parsed.choice === null || parsed.choice === "null"
      ? "none"
      : valid(
          parsed.choice,
          SCENE.choices.map((each) => each.id),
        );
  const show = (
    value: string | null,
    name: (id: string) => string,
    said: unknown,
  ): string =>
    value === null
      ? `invalid: ${said === undefined ? "missing" : JSON.stringify(said)}`
      : name(value);
  list($("chat"), [
    ["Skill", show(skill, skillName, parsed.skill)],
    ["Target", show(target, targetName, parsed.target)],
    [
      "Choice",
      choice === "none"
        ? "no match → general outcome"
        : show(choice, choiceLabel, parsed.choice),
    ],
    ["Time", `${ms(time)}${chatRuns === 1 ? " (first, cold)" : ""}`],
    ["Raw", problem === "" ? raw : `${problem}: ${raw}`],
  ]);
  update(
    "chat",
    `${skill === null ? "invalid" : skillName(skill)} · ${target === null ? "invalid" : targetName(target)} · ${choice ?? "invalid"} · ${ms(time)}`,
  );
}
$("chat-on").addEventListener("change", (event) => {
  const on = (event.target as HTMLInputElement).checked;
  if (!on) {
    chatWorker?.terminate();
    chatWorker = null;
    chatLine.textContent = "";
    return;
  }
  chatLine.textContent = "Loading…";
  chatWorker = startWorker((reply) => {
    if (reply.type === "progress")
      progress(chatLine, reply.loaded, reply.total);
    else if (reply.type === "ready") chatLine.textContent = readyText(reply);
    else if (reply.type === "error") {
      chatLine.textContent = reply.message;
      chatLine.classList.add("bad");
    } else if (reply.type === "chat" && reply.id === requestId) {
      showChat(reply.raw, reply.ms);
    }
  });
  send(chatWorker, { kind: "chat", id: 0, text: "" });
});

let requestId = 0;
// Narrator: a small instruct model writes the reaction from the facts, on Suggest only.
let narratorWorker: Worker | null = null;
let narratorName = "";
let narration = "";
let narrateFor = 0; // the Suggest whose outcome still waits for a narrator
const narratorStatus = $("narrator-status");
$("narrator").addEventListener("change", (event) => {
  narratorWorker?.terminate();
  narratorWorker = null;
  narratorStatus.textContent = "";
  narratorStatus.classList.remove("bad");
  const [id, dtype] = (event.target as HTMLSelectElement).value.split(":") as [
    NarratorId | "",
    "q4" | "q4f16",
  ];
  if (id === "") return;
  narratorName = `${NARRATORS[id].name} ${dtype}`;
  narratorStatus.textContent = "Loading…";
  narratorWorker = startWorker((reply) => {
    if (reply.type === "progress")
      progress(narratorStatus, reply.loaded, reply.total);
    else if (reply.type === "ready")
      narratorStatus.textContent = readyText(reply);
    else if (reply.type === "error") {
      narratorStatus.textContent = reply.message;
      narratorStatus.classList.add("bad");
    } else if (reply.type === "narrate" && reply.id === requestId) {
      narration = reply.text;
      $("narration").textContent =
        `Narrator (${narratorName}, ${(reply.ms / 1000).toFixed(1)} s): ${reply.text}`;
    }
  });
  send(narratorWorker, {
    kind: "narrate",
    id: 0,
    text: "",
    narrator: id,
    dtype,
  });
  ($("narrator") as HTMLSelectElement).dataset.dtype = dtype;
  ($("narrator") as HTMLSelectElement).dataset.id = id;
});
function maybeNarrate(): void {
  if (narrateFor !== requestId || narratorWorker === null) return;
  narrateFor = 0;
  const select = $("narrator") as HTMLSelectElement;
  if (outcome?.facts === undefined) return;
  $("narration").textContent = "Narrator writing…";
  send(narratorWorker, {
    kind: "narrate",
    id: requestId,
    text: outcome.facts,
    narrator: select.dataset.id as NarratorId,
    dtype: select.dataset.dtype as "q4" | "q4f16",
  });
}

function suggest(withChat: boolean): void {
  const text = action.value.trim();
  if (text === "") return;
  requestId += 1;
  narration = "";
  $("narration").textContent = "";
  if (withChat) narrateFor = requestId;
  lastText = text;
  // Only Suggest (or a sample) adds a row to the history; live typing just refreshes the columns.
  if (withChat) newRow(text);
  else row = null;
  showKeywords(keywordGuess(text));
  send(embedWorker, { kind: "embed", id: requestId, text });
  if (withChat && chatWorker !== null) {
    $("chat").replaceChildren("Thinking…");
    send(chatWorker, { kind: "chat", id: requestId, text });
  }
}

drawScene();
drawState();
drawOutcome();
$("confirm").addEventListener("click", confirm);
$("go-on").addEventListener("click", drawNext);
send(embedWorker, { kind: "embed", id: 0, text: "" });
let typing: ReturnType<typeof setTimeout> | undefined;
action.addEventListener("input", () => {
  clearTimeout(typing);
  typing = setTimeout(() => {
    suggest(false);
  }, 400);
});
$("suggest").addEventListener("click", () => {
  suggest(true);
});
threshold.addEventListener("input", () => {
  $("threshold-value").textContent = Number(threshold.value).toFixed(2);
  showEmbed();
});
floor.addEventListener("input", () => {
  $("floor-value").textContent = Number(floor.value).toFixed(2);
  showEmbed();
});
for (const sample of SAMPLES) {
  const button = document.createElement("button");
  button.type = "button";
  button.textContent = sample;
  button.addEventListener("click", () => {
    action.value = sample;
    suggest(true);
  });
  $("samples").append(button);
}
