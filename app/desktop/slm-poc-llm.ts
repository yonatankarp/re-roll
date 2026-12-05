import Anthropic from "@anthropic-ai/sdk";
import { ADVENTURE, SKILLS } from "./slm-poc-scene.ts";

// Throwaway proof of concept (slm-poc.html): a language model proposes the lasting consequences of a
// free action, from a fixed vocabulary, and the game checks every one before it applies.
// shortcut: the browser holds the API key for this dev page; the real app would keep it out of the
// webview, as it would keep the model ids, effort and prompt out of the player's reach.

export interface Consequence {
  readonly who: { readonly kind: string; readonly id: string };
  readonly change: {
    readonly kind: string;
    readonly key: string;
    readonly mode: string;
    readonly amount: number;
  };
  readonly lasts: {
    readonly kind: string;
    readonly count: number;
    readonly until: string;
  };
  readonly why: string;
}

export interface Proposal {
  readonly consequences: readonly Consequence[];
  readonly ends: readonly string[];
  readonly narration: string;
}

// One schema for every provider. Every field is required, so a strict structured-output mode accepts
// it, and fields a change doesn't use are "" or 0.
const string = { type: "string" } as const;
const integer = { type: "integer" } as const;
const object = (properties: Record<string, unknown>) => ({
  type: "object",
  properties,
  required: Object.keys(properties),
  additionalProperties: false,
});
export const SCHEMA = object({
  consequences: {
    type: "array",
    items: object({
      who: object({
        kind: { type: "string", enum: ["person", "group", "place", "party"] },
        id: string,
      }),
      change: object({
        kind: {
          type: "string",
          enum: ["attitude", "check", "clock", "flag", "clue"],
        },
        key: string,
        mode: {
          type: "string",
          enum: ["advantage", "disadvantage", "modifier", "none"],
        },
        amount: integer,
      }),
      lasts: object({
        kind: {
          type: "string",
          enum: ["scene", "rest", "scenes", "until", "adventure"],
        },
        count: integer,
        until: string,
      }),
      why: string,
    }),
  },
  ends: { type: "array", items: string },
  narration: string,
});

export const SYSTEM = `You are the consequence engine of a single-player D&D (2024 rules) game. The player typed a free action that the adventure didn't script, and the game has already settled whether it needed a roll and how that went. Decide what follows from it, as a fair dungeon master would, and stay inside this adventure.

Propose 0 to 3 consequences. Each one names who it affects (a person, a group, a place, or the party), what changes, how long it lasts, and why in one short sentence for the player's journal:
- attitude: key "", amount +1 or -1. The person's or group's attitude toward the hero shifts one step.
- check: key is a skill id, "attack", "saves" or "all"; mode advantage, disadvantage, or modifier with amount -2 to +2. It applies to rolls made by, or against, whoever it names.
- clock: key is a clock id, amount 1 or 2. Clocks only move forward.
- flag: key is a short lowercase slug for a fact the story should remember, amount 1 to set it or 0 to clear it.
- clue: key is a clue id, revealed only when the action could plausibly uncover it.
"lasts" matters for check changes: scene, rest (until the hero's next long rest), scenes (count 1 to 5), until (a condition in a few words), or adventure. Attitude, clock, flag and clue changes are permanent; give them lasts kind "adventure".

Rules:
- "What the game decided" has already happened. Propose only what follows beyond it, and never repeat an attitude or clock change listed there.
- Use only the ids in the facts. Never invent people, groups, places, monsters, scenes, items or plot. The game refuses anything else.
- Keep effects proportionate. A trivial action usually has no consequence at all; propose none rather than something forced.
- Lasting effects can be long when the story earns it. If this action undoes or overrides an earlier consequence, list that consequence's id in "ends".
- "narration": one or two sentences in the second person, present tense, describing what happens and how the people present react. No dice, numbers or game terms.`;

// The game's side of the bargain: refuse unknown names, cap sizes, and say why.
export interface Checked {
  readonly consequence: Consequence;
  readonly ok: boolean;
  readonly note: string; // why it was refused, or what was capped
}

const clamp = (value: number, low: number, high: number): number =>
  Math.min(high, Math.max(low, Math.trunc(value)));
const has = (list: readonly { readonly id: string }[], id: string): boolean =>
  list.some((each) => each.id === id);

export function check(
  proposal: Proposal,
  active: readonly string[],
  decided: readonly string[] = [], // "attitude:brenna", "clock:gate": what the game's rules already changed
): { readonly checked: Checked[]; readonly ends: string[] } {
  const checked = proposal.consequences.map((given, index): Checked => {
    const refuse = (note: string): Checked => ({
      consequence: given,
      ok: false,
      note,
    });
    if (index >= 3) return refuse("more than 3 consequences");
    const { who, change, lasts } = given;
    const known =
      who.kind === "person"
        ? has(ADVENTURE.people, who.id)
        : who.kind === "group"
          ? has(ADVENTURE.groups, who.id)
          : who.kind === "place"
            ? has(ADVENTURE.places, who.id)
            : who.kind === "party";
    if (!known) return refuse(`unknown ${who.kind} "${who.id}"`);
    // Small models repeat the rule's own effect; the game won't apply it twice.
    if (
      decided.includes(
        `${given.change.kind}:${given.change.kind === "clock" ? given.change.key : who.id}`,
      )
    )
      return refuse("the game already applied this");
    let amount = change.amount;
    const mode = change.mode;
    let key = change.key;
    switch (change.kind) {
      case "attitude":
        if (who.kind !== "person" && who.kind !== "group")
          return refuse("only people and groups have attitudes");
        if (amount === 0) return refuse("an attitude change of 0");
        amount = clamp(amount, -1, 1);
        key = "";
        break;
      case "check": {
        const keys = [
          ...SKILLS.map((skill) => skill.id),
          "attack",
          "saves",
          "all",
        ];
        if (!keys.includes(key)) return refuse(`unknown check "${key}"`);
        if (mode === "modifier") {
          if (amount === 0) return refuse("a modifier of 0");
          amount = clamp(amount, -2, 2);
        } else if (mode !== "advantage" && mode !== "disadvantage")
          return refuse(`a check change needs a mode, not "${mode}"`);
        break;
      }
      case "clock":
        if (!has(ADVENTURE.clocks, key))
          return refuse(`unknown clock "${key}"`);
        amount = clamp(amount, 1, 2);
        break;
      case "flag":
        if (!/^[a-z0-9][a-z0-9-]{1,39}$/.test(key))
          return refuse(`"${key}" isn't a flag slug`);
        amount = amount === 0 ? 0 : 1;
        break;
      case "clue":
        if (!has(ADVENTURE.clues, key)) return refuse(`unknown clue "${key}"`);
        break;
      default:
        return refuse(`unknown change "${change.kind}"`);
    }
    const count =
      lasts.kind === "scenes" ? clamp(lasts.count, 1, 5) : lasts.count;
    if (lasts.kind === "until" && lasts.until.trim() === "")
      return refuse("lasts until nothing");
    if (!["scene", "rest", "scenes", "until", "adventure"].includes(lasts.kind))
      return refuse(`unknown duration "${lasts.kind}"`);
    const capped =
      amount !== change.amount || count !== lasts.count
        ? `capped ${String(change.amount)}→${String(amount)}`
        : "";
    return {
      consequence: {
        ...given,
        change: { ...change, key, mode, amount },
        lasts: { ...lasts, count },
      },
      ok: true,
      note:
        lasts.kind === "scenes" && count !== lasts.count
          ? `${capped} scenes ${String(lasts.count)}→${String(count)}`
          : capped,
    };
  });
  return {
    checked,
    ends: proposal.ends.filter((id) => active.includes(id)),
  };
}

// Reads the model's JSON, tolerating a <think> block or prose around it. The shape is checked field
// by field, since a local model may ignore the schema.
export function parse(raw: string): Proposal {
  const text = raw.replace(/<think>[\s\S]*?<\/think>/g, "");
  const json = /\{[\s\S]*\}/.exec(text)?.[0];
  if (json === undefined) throw new Error("no JSON in the answer");
  const value = JSON.parse(json) as Partial<Proposal>;
  if (!Array.isArray(value.consequences))
    throw new Error("the answer has no consequences list");
  return {
    consequences: value.consequences,
    ends: Array.isArray(value.ends) ? value.ends : [],
    narration: typeof value.narration === "string" ? value.narration : "",
  };
}

export interface Answer {
  readonly raw: string;
  readonly ms: number;
  readonly usage: string;
}

export interface ClaudeSettings {
  readonly apiKey: string;
  readonly model: string;
  readonly effort: "low" | "medium" | "high";
}

// Claude through the official SDK, with structured output and server-side refusal fallbacks on the
// models that take them.
export async function askClaude(
  settings: ClaudeSettings,
  facts: string,
): Promise<Answer> {
  const client = new Anthropic({
    apiKey: settings.apiKey,
    dangerouslyAllowBrowser: true, // shortcut: dev page only, see the note at the top
  });
  const started = performance.now();
  const fallbacks = /^claude-(opus|sonnet|fable)-/.test(settings.model);
  const response = await client.beta.messages.create({
    model: settings.model,
    max_tokens: 16000,
    ...(fallbacks
      ? { betas: ["server-side-fallback-2026-07-01"], fallbacks: "default" }
      : {}),
    system: SYSTEM,
    messages: [{ role: "user", content: facts }],
    output_config: {
      effort: settings.effort,
      format: { type: "json_schema", schema: SCHEMA },
    },
  });
  const ms = performance.now() - started;
  if (response.stop_reason === "refusal")
    throw new Error(
      `declined (${response.stop_details?.category ?? "no category"})`,
    );
  const raw = response.content
    .map((block) => (block.type === "text" ? block.text : ""))
    .join("");
  const { input_tokens, output_tokens } = response.usage;
  return {
    raw,
    ms,
    usage: `${String(input_tokens)} in, ${String(output_tokens)} out, ${response.model}`,
  };
}

export interface LocalSettings {
  readonly baseUrl: string; // e.g. http://127.0.0.1:11434/v1 for Ollama, http://127.0.0.1:1234/v1 for LM Studio
  readonly model: string;
  readonly apiKey: string; // most local servers need none
}

// Any server with an OpenAI-style chat completions endpoint: Ollama, LM Studio, llama.cpp's server,
// vLLM, or a hosted one. They differ in how strictly they follow the schema, so parse() checks it.
export async function askLocal(
  settings: LocalSettings,
  facts: string,
  retries = 1,
): Promise<Answer> {
  const started = performance.now();
  const response = await fetch(
    `${settings.baseUrl.replace(/\/+$/, "")}/chat/completions`,
    {
      method: "POST",
      headers: {
        "content-type": "application/json",
        ...(settings.apiKey === ""
          ? {}
          : { authorization: `Bearer ${settings.apiKey}` }),
      },
      body: JSON.stringify({
        model: settings.model,
        messages: [
          { role: "system", content: SYSTEM },
          { role: "user", content: facts },
        ],
        response_format: {
          type: "json_schema",
          json_schema: { name: "consequences", strict: true, schema: SCHEMA },
        },
        stream: false,
      }),
    },
  );
  if (!response.ok) {
    const error = await response.text();
    // Small models sometimes loop inside the JSON grammar (Ollama: "token repeat limit"); a fresh
    // sample usually gets through, so try once more before giving up.
    if (retries > 0 && response.status >= 500) {
      const again = await askLocal(settings, facts, retries - 1);
      return {
        ...again,
        ms: performance.now() - started,
        usage: `${again.usage}, 2nd try`,
      };
    }
    throw new Error(`${String(response.status)}: ${error}`);
  }
  const body = (await response.json()) as {
    choices?: { message?: { content?: string } }[];
    usage?: { prompt_tokens?: number; completion_tokens?: number };
  };
  return {
    raw: body.choices?.[0]?.message?.content ?? "",
    ms: performance.now() - started,
    usage: `${String(body.usage?.prompt_tokens ?? "?")} in, ${String(body.usage?.completion_tokens ?? "?")} out, ${settings.model}`,
  };
}
