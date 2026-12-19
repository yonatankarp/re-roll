import { describe, expect, it } from "vitest";
import { loadRun, scanPlugins } from "../engine/run/loader.ts";
import { createRunContext, startRun } from "../engine/run/turn.ts";
import { d6System } from "./fixtures/system-d6/index.ts";
import { memoryStorage } from "./memory-storage.ts";

// #220: content, plugins and saves come from outside the game, so each is fed something hostile here.

const manifest = (id: string, kind = "rules", requires = ""): string =>
  `id: ${id}\nkind: ${kind}\nversion: 1.0.0\nsdk: ^1\nsystem: d6@^1\ndistribution: shipped\n${requires}`;

async function load(files: Record<string, string>, requested: string[]) {
  const storage = memoryStorage(files);
  return loadRun(
    storage,
    await scanPlugins(storage, ["plugins"]),
    [d6System],
    requested,
  );
}

async function errorsOf(files: Record<string, string>, requested: string[]) {
  const result = await load(files, requested);
  return result.ok
    ? ""
    : result.issues.map((issue) => issue.message).join("\n");
}

const ROOT = "plugins/adventures/inline";
function inline(documents: Record<string, string>): Record<string, string> {
  return {
    [`${ROOT}/plugin.yaml`]: manifest("inline", "adventure"),
    [`${ROOT}/adventure.yaml`]: "title: Inline\nstartScene: start\n",
    ...Object.fromEntries(
      Object.entries(documents).map(([name, text]) => [
        `${ROOT}/${name}`,
        text,
      ]),
    ),
  };
}

async function loadInline(documents: Record<string, string>) {
  const result = await load(inline(documents), ["inline"]);
  if (!result.ok) throw new Error(JSON.stringify(result.issues));
  return {
    registry: result.registry,
    run: createRunContext(result.registry, "inline"),
  };
}

describe("keys from content that name Object.prototype's own", () => {
  it("reports a content folder named constructor instead of throwing", async () => {
    const files = {
      "plugins/rules/a/plugin.yaml": manifest("a"),
      "plugins/rules/a/constructor/x.yaml": "- { id: x }\n",
    };
    expect(await errorsOf(files, ["a"])).toContain(
      'unknown content folder "constructor"',
    );
  });

  it("reports an adventure's story effect, predicate and outcome named after prototype keys", async () => {
    const scenes = `
- id: start
  text: Start.
  choices:
    - label: Odd
      when: { kind: system, predicate: toString, args: {} }
      effects: [{ kind: system, effect: constructor, args: {} }, { kind: goto, scene: end }]
    - { label: Roll, check: { risk: low }, results: { constructor: [{ kind: goto, scene: end }], hit: [{ kind: goto, scene: end }], mixed: [{ kind: goto, scene: end }], miss: [{ kind: goto, scene: end }] } }
- { id: end, text: End. }
`;
    const errors = await errorsOf(inline({ "scenes.yaml": scenes }), [
      "inline",
    ]);
    expect(errors).toContain('no story effect "constructor"');
    expect(errors).toContain('no predicate "toString"');
    expect(errors).toContain('undeclared outcome "constructor"');
  });

  it("reads a flag named constructor as unset", async () => {
    const scenes = `
- id: start
  text: Start.
  choices:
    - { label: Unset, when: { kind: flag, flag: constructor, is: false }, effects: [{ kind: goto, scene: end }] }
- { id: end, text: End. }
`;
    const { run } = await loadInline({ "scenes.yaml": scenes });
    expect(startRun(run, "s").pending?.options.map((o) => o.label)).toContain(
      "Unset",
    );
  });
});

describe("a plugin whose manifest doesn't load", () => {
  it("says why, rather than calling it missing", async () => {
    const files = {
      "plugins/rules/a/plugin.yaml": manifest(
        "a",
        "rules",
        "requires:\n  - { plugin: b, version: ^1 }\n",
      ),
      "plugins/rules/b/plugin.yaml": "id: b\nkind: [rules\n",
    };
    const errors = await errorsOf(files, ["a"]);
    expect(errors).toContain("cannot read");
    expect(errors).not.toContain('missing plugin "b"');
  });
});

describe("smaller boundaries", () => {
  it("refuses a clock that runs backwards", async () => {
    const factions =
      "- { id: f, name: F, goal: G, clocks: [{ id: c, label: C, max: 3 }] }\n";
    const scenes = `
- id: start
  text: Start.
  choices:
    - { label: Back, effects: [{ kind: advanceClock, clock: c, by: -1 }, { kind: goto, scene: end }] }
- { id: end, text: End. }
`;
    expect(
      await errorsOf(
        inline({ "factions.yaml": factions, "scenes.yaml": scenes }),
        ["inline"],
      ),
    ).toContain("by");
  });

  it("loads a chain of twins whichever file comes first", async () => {
    const files = {
      "plugins/rules/a/plugin.yaml": manifest("a"),
      "plugins/rules/a/foes/1.yaml":
        '- { id: "a:foe/z", playsAs: "a:foe/y", name: Z }',
      "plugins/rules/a/foes/2.yaml":
        '- { id: "a:foe/y", playsAs: "a:foe/x", name: Y }',
      "plugins/rules/a/foes/3.yaml": '- { id: "a:foe/x", name: X, menace: 3 }',
    };
    const result = await load(files, ["a"]);
    if (!result.ok) throw new Error(JSON.stringify(result.issues));
    expect(result.registry.content("a:foe/z")).toMatchObject({
      name: "Z",
      menace: 3,
    });
    const cycle = {
      "plugins/rules/a/plugin.yaml": manifest("a"),
      "plugins/rules/a/foes/1.yaml":
        '- { id: "a:foe/z", playsAs: "a:foe/y", name: Z }\n- { id: "a:foe/y", playsAs: "a:foe/z", name: Y }',
    };
    expect(await errorsOf(cycle, ["a"])).toContain("plays as unknown entry");
  });

  it("fills the party from the adventure's own size and companions", async () => {
    const one = await loadInline({
      "adventure.yaml":
        "title: Inline\nstartScene: start\nparty: { size: 2, companions: [{ name: Kit, pronouns: they/them }] }\n",
      "scenes.yaml": "- { id: start, text: End. }\n",
    });
    const { state } = startRun(one.run, "s");
    expect(state.partyIds).toHaveLength(2);
    expect(Object.values(state.companions).map((c) => c.name)).toEqual(["Kit"]);
    const short = inline({
      "adventure.yaml":
        "title: Inline\nstartScene: start\nparty: { size: 3, companions: [{ name: Kit, pronouns: they/them }] }\n",
      "scenes.yaml": "- { id: start, text: End. }\n",
    });
    expect(await errorsOf(short, ["inline"])).toContain("fewer companions");
  });
});
