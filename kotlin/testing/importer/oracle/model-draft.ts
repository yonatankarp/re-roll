// Regenerates the model-draft fixtures: the invented spell book (encodings/) drafted by the oracle's own `draft`
// command with no encodings, against a llama-server on this machine that answers each spell with its encoding from
// the book's encodings (or none), except where the scripts below say otherwise, and passes each review unless they say
// otherwise. Writes the answers in the order given (answers.json), each request as sent (requests.json, the schema
// named by its first property), the drafts and the command's output.
// Usage: node model-draft.ts <the oracle tree> <the fixtures folder> <a scratch folder>
import { cpSync, mkdirSync, readdirSync, readFileSync, rmSync, writeFileSync } from "node:fs";
import { createServer } from "node:http";
const [TS, F, W] = process.argv.slice(2);
const E = `${F}/../encodings`;
const encodings = JSON.parse(readFileSync(`${E}/ember-spells.encodings.json`, "utf8"));
const slugOf = (name: string) => name.toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/^-+|-+$/g, "");
const stop = (text: string) => ({ text, finishReason: "stop" });
const cut = (text: string) => ({ text, finishReason: "length" });
const verdict = (...differences: unknown[]) => stop(JSON.stringify({ differences }));
// Answers by slug and attempt: a draft's, then a review's.
const drafts: Record<string, Record<number, { text: string; finishReason: string }>> = {
  "ember-dart": { 0: cut('{"encoding":{"tar') },
  "glow-bolt": { 0: stop("Glow Bolt hits.") },
};
const reviews: Record<string, Record<number, { text: string; finishReason: string }>> = {
  "ember-dart": { 1: verdict({ quote: "Half as much on a SUCCESS", problem: "The save's half is left out." }) },
  "glow-bolt": { 1: verdict({ quote: "it bursts into flames", problem: "Flames are left out." }) },
  "swift-mend": {
    0: stop("looks fine"),
    1: cut('{"differences":['),
    2: verdict(...[1, 2, 3, 4].map((n) => ({ quote: "regains", problem: `Problem ${n}.` }))),
  },
  "hissing-rebuke": {
    0: stop(JSON.stringify({ differences: [{ quote: "creature", problem: "x", extra: 1 }] })),
    1: verdict({ quote: "The creature makes", problem: "Who saves is changed." }, { quote: "2d10 fire", problem: "The fire is changed." }),
    2: verdict({ quote: " ... ", problem: "Nothing quoted." }),
  },
  "parry-glint": { 0: stop(JSON.stringify({ differences: [], note: "fine" })) },
  "blessed-aim": { 0: stop(JSON.stringify({ differences: [{ quote: 3, problem: "x" }] })) },
};
const answered: unknown[] = [];
const requests: unknown[] = [];
let slug = "";
const server = createServer((req, res) => {
  let body = "";
  req.on("data", (chunk) => (body += chunk));
  req.on("end", () => {
    const sent = JSON.parse(body);
    const schema = Object.keys(sent.response_format.json_schema.schema.properties)[0];
    const prompt = sent.messages[1].content;
    requests.push({ system: sent.messages[0].content, prompt, schema, maxTokens: sent.max_tokens, temperature: sent.temperature, seed: sent.seed });
    const attempt = sent.seed - 42;
    let answer;
    if (schema === "encoding") {
      slug = slugOf(/\nSpell: (.*)\n/.exec(prompt)![1]!);
      const given = encodings[slug];
      answer = drafts[slug]?.[attempt] ?? stop(JSON.stringify(given?.encoding === undefined ? { encoding: null } : { encoding: given.encoding }));
    } else {
      answer = reviews[slug]?.[attempt] ?? verdict();
    }
    answered.push(answer);
    res.setHeader("Content-Type", "application/json");
    res.end(JSON.stringify({ choices: [{ finish_reason: answer.finishReason, message: { content: answer.text } }], usage: { completion_tokens: 1 } }));
  });
});
await new Promise<void>((resolve) => server.listen(0, "127.0.0.1", resolve));
const port = (server.address() as { port: number }).port;
rmSync(W, { recursive: true, force: true });
mkdirSync(`${W}/books`, { recursive: true });
cpSync(`${E}/plugins`, `${W}/plugins`, { recursive: true });
cpSync(`${E}/ember-spells.txt`, `${W}/ember-spells.txt`);
const out = await new Promise<string>((resolve, reject) => {
  import("node:child_process").then(({ execFile }) =>
    execFile(process.execPath, [`${TS}/app/cli/import.ts`, "draft", "--plugin", "ember-spells", "--kind", "spells", "--input", "ember-spells.txt", "--requires", "fixture", "--server", `http://127.0.0.1:${port}`], { cwd: W }, (error, stdout, stderr) => (error ? reject(new Error(stderr)) : resolve(stdout))),
  );
});
server.close();
rmSync(`${F}/drafted`, { recursive: true, force: true });
mkdirSync(`${F}/drafted`, { recursive: true });
const D = `${W}/books/import/ember-spells/spells`;
for (const name of readdirSync(D)) cpSync(`${D}/${name}`, `${F}/drafted/${name}`);
writeFileSync(`${F}/drafted.out.txt`, out);
writeFileSync(`${F}/answers.json`, JSON.stringify(answered, null, 2) + "\n");
writeFileSync(`${F}/requests.json`, JSON.stringify(requests, null, 2) + "\n");
