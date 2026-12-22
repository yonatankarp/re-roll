// Regenerates the eval fixtures: the invented SRD shelf (eval/) run through the oracle's own eval, against a
// llama-server on this machine that answers each spell with the encoding below (none for a spell not listed) and passes
// every review, with the clock read twice giving the times below. Three runs: two spells sampled, the default sample
// (more than the spells there are), and every spell over the second run's drafts, one of them edited by hand. Writes each run's report, output,
// the answers in the order given and each request as sent (the schema named by its first property).
// Usage: node eval.ts <the oracle tree> <the fixtures folder> <a scratch folder>
import { execFile } from "node:child_process";
import { cpSync, mkdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { createServer } from "node:http";
const [TS, F, W] = process.argv.slice(2);
const slugOf = (name: string) => name.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-+|-+$/g, "");
const ally = (creatures: number, range: number | string) => ({ creatures, range, side: "ally" });
const enemy = (range: number) => ({ creatures: 1, range, side: "enemy" });
const dc = { add: [{ kind: "spellSaveDc" }] };
const heal = (dice: string, mod = false) => ({ kind: "heal", amount: mod ? { dice, bonus: { add: [{ kind: "spellMod" }] } } : { dice } });
const save = (ability: string, dice: string, type: string, onSuccessDamage?: string) => ({ kind: "save", ability, dc, damage: [{ amount: { dice }, type }], ...(onSuccessDamage ? { onSuccessDamage } : {}) });
const encodings: Record<string, unknown> = {
  bless: { targeting: ally(3, 30), resolution: { kind: "automatic", effects: [heal("1d4")] } },
  "cure-wounds": { targeting: ally(1, "touch"), resolution: { kind: "automatic", effects: [heal("2d8", true)] } },
  "fire-bolt": { targeting: enemy(120), resolution: { kind: "attack", attack: { type: "weapon" }, damage: [{ amount: { dice: "1d10" }, type: "fire" }] } },
  fireball: { targeting: enemy(150), resolution: save("dex", "8d6", "fire", "half") },
  "magic-missile": { targeting: enemy(120), resolution: { kind: "automatic", damage: [{ amount: { dice: "1d4", bonus: { add: [{ kind: "spellMod" }] } }, type: "force" }] } },
  "sacred-flame": { targeting: enemy(60), resolution: save("dex", "1d8", "radiant", "half") },
  "healing-word": { targeting: ally(1, 60), resolution: { kind: "automatic", effects: [heal("3d4")] } },
  "ember-dart": { targeting: enemy(60), resolution: save("dex", "2d6", "fire", "half") },
  "warding-word": { targeting: enemy(60), resolution: save("con", "3d8", "psychic") },
  "swift-mend": { targeting: ally(1, 60), resolution: { kind: "automatic", effects: [heal("1d4", true)] } },
};
let answered: unknown[] = [];
let requests: unknown[] = [];
const server = createServer((req, res) => {
  let body = "";
  req.on("data", (chunk) => (body += chunk));
  req.on("end", () => {
    const sent = JSON.parse(body);
    const schema = Object.keys(sent.response_format.json_schema.schema.properties)[0];
    const prompt = sent.messages[1].content;
    requests.push({ system: sent.messages[0].content, prompt, schema, maxTokens: sent.max_tokens, temperature: sent.temperature, seed: sent.seed });
    const text = schema === "encoding"
      ? JSON.stringify({ encoding: encodings[slugOf(/\nSpell: (.*)\n/.exec(prompt)![1]!)] ?? null })
      : JSON.stringify({ differences: [] });
    const answer = { text, finishReason: "stop" };
    answered.push(answer);
    res.setHeader("Content-Type", "application/json");
    res.end(JSON.stringify({ choices: [{ finish_reason: "stop", message: { content: text } }], usage: { completion_tokens: 1 } }));
  });
});
await new Promise<void>((resolve) => server.listen(0, "127.0.0.1", resolve));
const port = (server.address() as { port: number }).port;
const shelf = (name: string) => {
  rmSync(`${W}/${name}`, { recursive: true, force: true });
  mkdirSync(`${W}/${name}/out/import-eval`, { recursive: true });
  cpSync(`${F}/plugins`, `${W}/${name}/plugins`, { recursive: true });
  cpSync(`${F}/srd-spells.txt`, `${W}/${name}/out/import-eval/srd-spells.txt`);
};
// The clock read when the run starts and when the drafting ends, in milliseconds.
const run = (name: string, folder: string, env: Record<string, string>, times: [number, number]) =>
  new Promise<void>((resolve, reject) => {
    answered = [];
    requests = [];
    const clock = `data:text/javascript,const t=${JSON.stringify(times)};let i=0;performance.now=()=>t[Math.min(i++,1)];`;
    execFile(process.execPath, ["--import", clock, `${TS}/tests/import-eval.ts`], { cwd: `${W}/${folder}`, env: { ...process.env, LLAMA_URL: `http://127.0.0.1:${port}`, ...env } }, (error, stdout, stderr) => {
      if (error) return reject(new Error(stderr));
      writeFileSync(`${F}/${name}.out.txt`, stdout);
      cpSync(`${W}/${folder}/out/import-eval/report.md`, `${F}/${name}.report.md`);
      writeFileSync(`${F}/${name}.answers.json`, JSON.stringify(answered, null, 2) + "\n");
      writeFileSync(`${F}/${name}.requests.json`, JSON.stringify(requests, null, 2) + "\n");
      resolve();
    });
  });
shelf("sampled");
await run("sampled", "sampled", { SAMPLE_SIZE: "2" }, [1000, 9451000]);
shelf("default");
await run("default", "default", {}, [250, 27750]);
// A draft edited by hand after it was made, its text unchanged so it is not drafted again: its cost and what a
// success saves left out, and its text on two lines.
const { parse, stringify } = await import(`${TS}/node_modules/yaml/dist/index.js`);
const edited = `${W}/default/out/import-eval/verified-drafts/srd-eval/spells/fireball.yaml`;
const draft = parse(readFileSync(edited, "utf8"));
delete draft.entry.activation.cost;
delete draft.entry.activation.resolution.onSuccessDamage;
draft.entry.text = draft.entry.text.replace(" makes ", "\nmakes ");
writeFileSync(`${F}/edited-fireball.yaml`, stringify(draft));
cpSync(`${F}/edited-fireball.yaml`, edited);
await run("everything", "default", { RUN_ALL: "1" }, [0, 1500]);
server.close();

