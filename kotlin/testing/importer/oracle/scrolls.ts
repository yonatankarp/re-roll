// Regenerates the scrolls fixtures: a made-up import kind drafted twice, the second run over drafts edited by hand.
// Usage: node scrolls.ts <the oracle tree> <the fixtures folder>
import { mkdirSync, rmSync, writeFileSync } from "node:fs";
const [TS, F] = process.argv.slice(2);
const { importSource } = await import(`${TS}/engine/tools/import.ts`);
const files = new Map<string, string>();
const storage: any = {
  read: async (p: string) => files.get(p) ?? null,
  replaceAtomically: async (p: string, t: string) => { files.set(p, t); },
  write: async (p: string, t: string) => { files.set(p, t); },
};
const fail = (...m: string[]) => ({ success: false, error: { issues: m.map((message) => ({ message })) } });
const kind: any = {
  idPrefix: "scroll",
  split: (text: string) => text.split("\n").filter((l) => l.trim() !== "").map((line) => {
    const [name, body] = [line.slice(0, line.indexOf(":")), line.slice(line.indexOf(":") + 1).trim()];
    return { name, slug: name.toLowerCase().replace(/[^a-z0-9]+/g, "-"), text: line, problem: body === "" ? "no words" : null, body };
  }),
  validateProvided: (v: any) => typeof v?.power === "number" ? { success: true, data: v } : fail("A power must be a number.", "A scroll needs its power."),
  matchesReference: (s: any, r: any) => r.text === s.body,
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
  "older:scroll/fire-ward": { id: "older:scroll/fire-ward", text: "A ward of flame.", automation: "full" },
};
const run = () => importSource({
  storage, client: null as any, system, pluginId: "tome", folder: "scrolls", sourceText: text,
  knownIds: ["shelf:scroll/fire-ward", "shelf:scroll/ember", "older:scroll/fire-ward"], contentOf: (id: string) => reviewed[id],
  encodings: { "frost-ward": { power: 3 }, gust: { power: "high" } },
});
const root = "books/import/tome/scrolls";
rmSync(F, { recursive: true, force: true });
mkdirSync(`${F}/drafted`, { recursive: true });
const summary = (s: any) => JSON.stringify(s, null, 2) + "\n";
writeFileSync(`${F}/drafted.summary.json`, summary(await run()));
for (const [path, text] of files) writeFileSync(`${F}/drafted/${path.slice(root.length + 1)}`, text);
files.set(`${root}/frost-ward.yaml`, files.get(`${root}/frost-ward.yaml`)!.replace("notes: []\n", ""));
files.set(`${root}/mist.yaml`, files.get(`${root}/mist.yaml`)!.replace("notes: []", "notes:\n  - 1"));
writeFileSync(`${F}/redrafted.summary.json`, summary(await run()));
writeFileSync(`${F}/redrafted.report.md`, files.get(`${root}/report.md`)!);
