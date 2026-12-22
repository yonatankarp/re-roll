// Regenerates the scrolls-model fixtures: the made-up scroll kind drafted with no encodings, so a model is asked for
// each scroll no reviewed scroll lends to, answered in turn from answers.json, each request it was sent recorded.
// Usage: node scrolls-model.ts <the oracle tree> <the fixtures folder>
import { mkdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
const [TS, F] = process.argv.slice(2);
const { importSource } = await import(`${TS}/engine/tools/import.ts`);
const files = new Map<string, string>();
const storage: any = {
  read: async (p: string) => files.get(p) ?? null,
  replaceAtomically: async (p: string, t: string) => { files.set(p, t); },
};
const answers: any[] = JSON.parse(readFileSync(`${F}/answers.json`, "utf8"));
const requests: unknown[] = [];
const client = {
  complete: async (request: unknown) => {
    requests.push(request);
    const answer = answers.shift();
    return { text: answer.text, finishReason: answer.finishReason, completionTokens: 1, durationMs: 1 };
  },
};
const fail = (...m: string[]) => ({ success: false, error: { issues: m.map((message) => ({ message, path: [] })) } });
const check = (v: any) => typeof v?.power === "number" ? { success: true, data: v } : fail("A power must be a number.", "A scroll needs its power.");
const kind: any = {
  idPrefix: "scroll",
  split: (text: string) => text.split("\n").filter((l) => l.trim() !== "").map((line) => {
    const [name, body] = [line.slice(0, line.indexOf(":")), line.slice(line.indexOf(":") + 1).trim()];
    return { name, slug: name.toLowerCase().replace(/[^a-z0-9]+/g, "-"), text: line, problem: body === "" ? "no words" : null, body };
  }),
  systemPrompt: "You write a scroll's power.",
  prompt: (s: any) => `Scroll: ${s.name}\n${s.body}`,
  modelSchema: { type: "object", properties: { power: { type: "number" } } },
  maxTokens: 64,
  validate: check,
  validateProvided: check,
  matchesReference: (s: any, r: any) => r.text === s.body,
  verification: {
    system: "You check a scroll's power.",
    schema: { type: "object" },
    applies: (d: any) => d.power > 0,
    prompt: (answer: string, s: any) => `Is ${answer} right for ${s.name}?`,
    judge: (v: any) => v?.ok === true ? null : typeof v?.problem === "string" ? v.problem : undefined,
  },
  build: ({ source, draft, reference, pluginId }: any) => ({
    entry: {
      id: `${pluginId}:scroll/${source.slug}`, name: source.name, text: source.body,
      automation: reference ? reference.automation : draft ? "partial" : "text",
      ...(draft ? { power: draft.power } : {}),
    },
    notes: reference ? [`mechanics reused from ${reference.id}`] : [],
  }),
};
const system: any = {
  id: "scrolls-fixture",
  importKinds: { scrolls: kind },
  contentKinds: { scrolls: { parse: (e: any) => {
    const issues = [
      ...(e.name.length > 12 ? [{ message: "a name longer than twelve letters" }] : []),
      ...(/[0-9]/.test(e.text) ? [{ message: "a text with a number" }] : []),
    ];
    return issues.length ? { ok: false, error: { issues } } : { ok: true, value: e };
  } } },
};
const text = ["Fire Ward: A ward of flame.", "Frost Ward: A ward of ice.", "Gust: A breath of wind.", "Stone Skin:", "Thunderous Clap: Strikes 3 foes.", "Gust: Again.", "Mist: A veil."].join("\n");
const reviewed: Record<string, unknown> = {
  "shelf:scroll/fire-ward": { id: "shelf:scroll/fire-ward", text: "A ward of flame.", automation: "partial" },
};
const summary = await importSource({
  storage, client, system, pluginId: "tome", folder: "scrolls", sourceText: text,
  knownIds: ["shelf:scroll/fire-ward"], contentOf: (id: string) => reviewed[id],
});
const root = "books/import/tome/scrolls";
rmSync(`${F}/drafted`, { recursive: true, force: true });
mkdirSync(`${F}/drafted`, { recursive: true });
writeFileSync(`${F}/summary.json`, JSON.stringify(summary, null, 2) + "\n");
writeFileSync(`${F}/requests.json`, JSON.stringify(requests, null, 2) + "\n");
for (const [path, text] of files) writeFileSync(`${F}/drafted/${path.slice(root.length + 1)}`, text);
if (answers.length !== 0) throw new Error(`${answers.length} answers left`);
