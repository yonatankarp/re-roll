import {
  type FeatureExtractionPipeline,
  type TextGenerationPipeline,
  env,
  pipeline,
} from "@huggingface/transformers";
import { NO_ROLL, SCENE, SKILLS } from "./slm-poc-scene.ts";

// Throwaway proof of concept (slm-poc.html). The page starts this worker twice, one per model,
// so a slow chat answer never holds up the live embedding suggestions.
// shortcut: files aren't pinned to a commit or hash-checked as kokoro-files.ts does, and the Tauri
// CSP has no connect-src for these repos; the real feature needs both.

export const EMBED_MODEL = "Xenova/all-MiniLM-L6-v2";
export const CHAT_MODEL = "onnx-community/Qwen2.5-0.5B-Instruct";

// Narrators: small instruct models that only write the reaction lines (option 3's small end).
export const NARRATORS = {
  "qwen-0.5b": {
    model: "onnx-community/Qwen2.5-0.5B-Instruct",
    name: "Qwen2.5 0.5B",
  },
  "qwen3-0.6b": { model: "onnx-community/Qwen3-0.6B-ONNX", name: "Qwen3 0.6B" },
  // Neither 1B-class model loads on this runtime (transformers.js 3.8.1, ORT-web 1.22-dev): see the page.
  "gemma-1b": {
    model: "onnx-community/gemma-3-1b-it-ONNX",
    name: "Gemma 3 1B",
  },
  "qwen-1.5b": {
    model: "onnx-community/Qwen2.5-1.5B-Instruct",
    name: "Qwen2.5 1.5B",
  },
} as const;
export type NarratorId = keyof typeof NARRATORS;

export type PocRequest =
  | {
      readonly kind: "embed" | "chat";
      readonly id: number; // 0 only loads the model
      readonly text: string;
    }
  | {
      readonly kind: "narrate";
      readonly id: number;
      readonly text: string; // the facts the game decided
      readonly narrator: NarratorId;
      readonly dtype: "q4" | "q4f16";
    };

export interface Scored {
  readonly id: string;
  readonly score: number;
}

export type PocReply =
  | {
      readonly type: "progress";
      readonly loaded: number;
      readonly total: number;
    }
  | {
      readonly type: "ready";
      readonly device: string;
      readonly dtype: string;
      readonly seconds: number;
      readonly bytes: number;
    }
  | {
      readonly type: "embed";
      readonly id: number;
      readonly ms: number;
      readonly skills: readonly Scored[];
      readonly noRoll: readonly Scored[];
      readonly hooks: readonly Scored[];
      readonly targets: readonly Scored[];
      readonly choices: readonly Scored[];
    }
  | {
      readonly type: "chat";
      readonly id: number;
      readonly ms: number;
      readonly raw: string;
    }
  | {
      readonly type: "narrate";
      readonly id: number;
      readonly ms: number;
      readonly text: string;
    }
  | { readonly type: "error"; readonly message: string };

// The ONNX runtime's WASM ships with the app rather than coming from a CDN, as for the narrator.
if (env.backends.onnx.wasm)
  env.backends.onnx.wasm.wasmPaths = {
    wasm: new URL(
      "../../node_modules/onnxruntime-web/dist/ort-wasm-simd-threaded.jsep.wasm",
      import.meta.url,
    ).href,
  };
// Otherwise it probes /models/ on the dev server and gets the page's HTML back.
env.allowLocalModels = false;

const reply = (message: PocReply): void => {
  postMessage(message);
};

// Files load in parallel; the page shows the sum of all of them.
const files = new Map<string, { loaded: number; total: number }>();
const progress_callback = (info: {
  status: string;
  file?: string;
  loaded?: number;
  total?: number;
}): void => {
  if (info.status !== "progress" || info.file === undefined) return;
  files.set(info.file, { loaded: info.loaded ?? 0, total: info.total ?? 0 });
  let loaded = 0;
  let total = 0;
  for (const file of files.values()) {
    loaded += file.loaded;
    total += file.total;
  }
  reply({ type: "progress", loaded, total });
};
const downloaded = (): number =>
  [...files.values()].reduce((sum, file) => sum + file.total, 0);

interface Embedder {
  readonly extract: FeatureExtractionPipeline;
  readonly skills: number[][];
  readonly noRoll: number[][];
  readonly hooks: number[][];
  readonly targets: number[][];
  readonly choices: number[][];
}

async function embed(
  extract: FeatureExtractionPipeline,
  texts: readonly string[],
): Promise<number[][]> {
  const output = await extract([...texts], {
    pooling: "mean",
    normalize: true,
  });
  return output.tolist() as number[][];
}

async function loadEmbedder(): Promise<Embedder> {
  const started = performance.now();
  // shortcut: more than one WASM thread hung loading in this worker on the dev server; one is plenty for MiniLM.
  if (env.backends.onnx.wasm) env.backends.onnx.wasm.numThreads = 1;
  const extract = await pipeline("feature-extraction", EMBED_MODEL, {
    dtype: "q8",
    device: "wasm",
    progress_callback,
  });
  // The scene's labels are embedded once, so a suggestion only embeds what the player typed.
  const embedder: Embedder = {
    extract,
    noRoll: await embed(
      extract,
      NO_ROLL.map((each) => each.embed),
    ),
    hooks: await embed(
      extract,
      SCENE.hooks.map((hook) => hook.embed),
    ),
    skills: await embed(
      extract,
      SKILLS.map((skill) => skill.embed),
    ),
    targets: await embed(
      extract,
      SCENE.targets.map((target) => target.embed),
    ),
    choices: await embed(
      extract,
      SCENE.choices.map((choice) => choice.label),
    ),
  };
  reply({
    type: "ready",
    device: "wasm",
    dtype: "q8",
    seconds: (performance.now() - started) / 1000,
    bytes: downloaded(),
  });
  return embedder;
}

const dot = (a: readonly number[], b: readonly number[]): number =>
  a.reduce((sum, value, index) => sum + value * (b[index] ?? 0), 0);

const rank = (
  ids: readonly string[],
  vectors: readonly number[][],
  query: readonly number[],
): Scored[] =>
  ids
    .map((id, index) => ({ id, score: dot(vectors[index] ?? [], query) }))
    .sort((a, b) => b.score - a.score);

async function loadChat(
  model: string = CHAT_MODEL,
  wanted: "q4" | "q4f16" = "q4",
): Promise<TextGenerationPipeline> {
  const started = performance.now();
  const adapter =
    "gpu" in navigator
      ? await navigator.gpu.requestAdapter().catch(() => null)
      : null;
  const device = adapter === null ? "wasm" : "webgpu";
  // Qwen 0.5B's q4f16 (483 MB) wrote garbage on WebGPU, so its picker uses q4; narrators may try either.
  const dtype = device === "webgpu" ? wanted : "q4";
  if (env.backends.onnx.wasm) env.backends.onnx.wasm.numThreads = 1; // see loadEmbedder
  const generate = await pipeline("text-generation", model, {
    dtype,
    device,
    progress_callback,
  });
  reply({
    type: "ready",
    device,
    dtype,
    seconds: (performance.now() - started) / 1000,
    bytes: downloaded(),
  });
  return generate;
}

const SYSTEM = [
  "You turn a player's action in a D&D scene into a skill check. Reply with one line of JSON and nothing else:",
  '{"skill": "<skill id>", "target": "<target id>", "choice": "<choice id or null>"}',
  `Skill ids: ${SKILLS.map((skill) => skill.id).join(", ")}.`,
  `Target ids: ${SCENE.targets.map((target) => `${target.id} (${target.name})`).join(", ")}.`,
  `Choice ids: ${SCENE.choices.map((choice) => `${choice.id} ("${choice.label}")`).join(", ")}.`,
  'Use "choice": null when the action is not one of the choices.',
  `Scene: ${SCENE.title}. ${SCENE.text}`,
].join("\n");

async function ask(
  generate: TextGenerationPipeline,
  text: string,
): Promise<string> {
  const output = await generate(
    [
      { role: "system", content: SYSTEM },
      {
        role: "user",
        content: "I sneak along the wall while the guard looks away",
      },
      {
        role: "assistant",
        content: '{"skill": "stealth", "target": "brenna", "choice": null}',
      },
      { role: "user", content: text },
    ],
    { max_new_tokens: 60, do_sample: false },
  );
  const first = (Array.isArray(output[0]) ? output[0][0] : output[0]) as
    { generated_text: string | { content: string }[] } | undefined;
  const generated = first?.generated_text;
  return typeof generated === "string"
    ? generated
    : (generated?.at(-1)?.content ?? "");
}

// One user turn, since not every narrator's chat template takes a system message.
const NARRATE = [
  "You narrate a D&D game in second person, present tense, like a dungeon master at the table.",
  "Write one or two short sentences (under 35 words) showing what happens and how the people present react to what the hero just did.",
  "Use only the people and facts below. No dice, numbers, rules or game terms, no new characters, no quotes around the answer.",
].join(" ");

async function narrate(
  generate: TextGenerationPipeline,
  facts: string,
): Promise<string> {
  const output = await generate(
    [{ role: "user", content: `${NARRATE}\n\n${facts} /no_think` }],
    { max_new_tokens: 70, do_sample: false, repetition_penalty: 1.1 },
  );
  const first = (Array.isArray(output[0]) ? output[0][0] : output[0]) as
    { generated_text: string | { content: string }[] } | undefined;
  const generated = first?.generated_text;
  // Qwen3 may still open an empty <think></think> block before its answer.
  return (
    typeof generated === "string"
      ? generated
      : (generated?.at(-1)?.content ?? "")
  )
    .replace(/<think>[\s\S]*?<\/think>/g, "")
    .trim();
}

let embedder: Promise<Embedder> | null = null;
let chat: Promise<TextGenerationPipeline> | null = null;
let queue = Promise.resolve();
let latest = 0;

async function handle(request: PocRequest): Promise<void> {
  // Only the newest request is worth answering; older ones are what the player typed over.
  if (request.id !== latest) return;
  try {
    if (request.kind === "embed") {
      embedder ??= loadEmbedder();
      const model = await embedder;
      if (request.id === 0) return;
      const started = performance.now();
      const [query = []] = await embed(model.extract, [request.text]);
      reply({
        type: "embed",
        id: request.id,
        noRoll: rank(
          NO_ROLL.map((each) => each.id),
          model.noRoll,
          query,
        ),
        hooks: rank(
          SCENE.hooks.map((hook) => hook.id),
          model.hooks,
          query,
        ),
        skills: rank(
          SKILLS.map((skill) => skill.id),
          model.skills,
          query,
        ),
        targets: rank(
          SCENE.targets.map((target) => target.id),
          model.targets,
          query,
        ),
        choices: rank(
          SCENE.choices.map((choice) => choice.id),
          model.choices,
          query,
        ),
        ms: performance.now() - started,
      });
    } else if (request.kind === "narrate") {
      chat ??= loadChat(NARRATORS[request.narrator].model, request.dtype);
      const model = await chat;
      if (request.id === 0) return;
      const started = performance.now();
      const text = await narrate(model, request.text);
      reply({
        type: "narrate",
        id: request.id,
        text,
        ms: performance.now() - started,
      });
    } else {
      chat ??= loadChat();
      const model = await chat;
      if (request.id === 0) return;
      const started = performance.now();
      const raw = await ask(model, request.text);
      reply({
        type: "chat",
        id: request.id,
        raw,
        ms: performance.now() - started,
      });
    }
  } catch (error) {
    embedder = null;
    chat = null;
    reply({ type: "error", message: String(error) });
  }
}

// The ONNX runtime's WASM threads load this same bundle and their messages aren't ours.
if (!self.name.startsWith("em-pthread")) {
  addEventListener("message", (event: MessageEvent<PocRequest>) => {
    latest = event.data.id;
    const request = event.data;
    queue = queue.then(() => handle(request));
  });
}
