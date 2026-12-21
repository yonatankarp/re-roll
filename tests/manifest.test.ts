import { describe, expect, it } from "vitest";
import {
  type CoverageReport,
  type Entity,
  indexEntities,
} from "../engine/tools/coverage.ts";
import {
  ManifestRuleSchema,
  ManifestRulesSchema,
  type ManifestItem,
  checkManifests,
  classifyItems,
  formatManifests,
  manifestFails,
  templateIds,
} from "../engine/tools/manifest.ts";

// Every name here is invented.
const entity = (id: string, name: string, plugin = "hb"): Entity => ({
  id,
  plugin,
  kind: /:([^/]+)\//.exec(id)?.[1] ?? "",
  name,
  edition: "new",
  library: [],
  about: [],
});

const ENTITIES = [
  entity("hb:class/drummer", "Drummer"),
  entity("hb:feature/drummer-steady-beat", "Steady Beat"),
  entity("hb:feature/drummer-loud-finish", "Loud Finish"),
  entity("hb:feature/drummer-loud-finish-9", "Loud Finish"),
  entity("hb:item/glow-jar", "Glow Jar"),
  entity("hb:table/omens", "Omens"),
  entity("ob:item/mud-boots", "Mud Boots", "ob"),
];
const index = indexEntities(ENTITIES);

const item = (
  id: string,
  what: ManifestItem["what"],
  path: string[],
  name: string,
  extra: Partial<ManifestItem> = {},
): ManifestItem => ({ id, what, path, name, ...extra });

const ITEMS = [
  item("drummer", "heading", ["Classes"], "Drummer", { level: 2 }),
  item("beat", "heading", ["Classes", "Drummer"], "Level 1: Steady Beat"),
  item("finish", "heading", ["Classes", "Drummer"], "Level 5: Loud Finish"),
  item("finish-2", "heading", ["Classes", "Drummer"], "Level 9: Loud Finish"),
  item("echo", "heading", ["Classes", "Drummer"], "Level 3: Echo"),
  item("jar", "row", ["Gear"], "Glow Jar", { table: "Gear" }),
  item("boots", "row", ["Gear"], "Mud Boots", { table: "Gear" }),
  item("omen-1", "row", ["Lore"], "1", { table: "Omens" }),
  item("planes", "row", ["Lore"], "Cloud Sea", { table: "Planes" }),
  item("intro", "heading", ["Welcome"], "Read This First"),
  item("stray", "runin", ["Gear"], "Footnote"),
];

const RULES = ManifestRulesSchema.parse({
  rules: [
    { what: ["heading"], path: "^Classes$", is: "class" },
    {
      what: ["heading"],
      path: "^Classes > (\\w+)$",
      is: "feature",
      id: "{path1}-{name}",
    },
    { what: ["row"], table: "^Gear$", is: "item" },
    { what: ["row"], table: "^Omens$", is: "table", id: "{table}" },
    { what: ["row"], table: "^Planes$", is: "not-played", reason: "lore only" },
    { path: "^Welcome", is: "structural" },
  ],
  links: { "glow-jar-again": ["hb:item/glow-jar"] },
});

const statuses = () =>
  Object.fromEntries(
    classifyItems("hb", "new", ITEMS, RULES, index).map((verdict) => [
      verdict.item.id,
      `${verdict.status} ${verdict.entity ?? verdict.kind}`,
    ]),
  );

describe("book manifest", () => {
  it("reads each item by the first rule that fits it", () => {
    expect(statuses()).toEqual({
      drummer: "linked hb:class/drummer",
      beat: "linked hb:feature/drummer-steady-beat",
      finish: "linked hb:feature/drummer-loud-finish",
      "finish-2": "linked hb:feature/drummer-loud-finish-9",
      echo: "missing feature",
      jar: "linked hb:item/glow-jar",
      boots: "missing item",
      "omen-1": "linked hb:table/omens",
      planes: "not-played not-played",
      intro: "structural structural",
      stray: "unmapped ",
    });
  });

  it("counts another book's entity of the same name as missing from this one", () => {
    expect(statuses().boots).toBe("missing item");
  });

  it("counts another book's entity where the rule names that book, and takes a whole id", () => {
    const [named, whole] = classifyItems(
      "hb",
      "new",
      [
        item("boots", "row", ["Gear"], "Mud Boots", { table: "Gear" }),
        item("boots-2", "row", ["Gear"], "Mud Boots", { table: "Kit" }),
      ],
      ManifestRulesSchema.parse({
        rules: [
          { table: "^Gear$", is: "item", from: ["ob"] },
          { table: "^Kit$", is: "item", id: "ob:item/{name}" },
        ],
      }),
      index,
    );
    expect(named?.entity).toBe("ob:item/mud-boots");
    expect(whole?.entity).toBe("ob:item/mud-boots");
  });

  it("follows an explicit link before any rule", () => {
    const [verdict] = classifyItems(
      "hb",
      "new",
      [item("stray", "runin", ["Gear"], "Footnote")],
      { rules: [], links: { stray: ["hb:item/glow-jar"] } },
      index,
    );
    expect(verdict?.entity).toBe("hb:item/glow-jar");
  });

  it("names the level-suffixed id first for a name with a level label", () => {
    expect(
      templateIds(
        "{path1}-{name}",
        item("x", "heading", ["A", "Bell Ringer"], "Level 9: Big Swing (Once)"),
      ),
    ).toEqual(["bell-ringer-big-swing-9", "bell-ringer-big-swing"]);
    expect(
      templateIds(
        "{table}",
        item("x", "row", [], "1", { table: "Mage’s Odds" }),
      ),
    ).toEqual(["mage-s-odds"]);
  });

  it("asks a not-played rule why", () => {
    expect(ManifestRuleSchema.safeParse({ is: "not-played" }).success).toBe(
      false,
    );
    expect(
      ManifestRuleSchema.safeParse({ is: "not-played", reason: "lore" })
        .success,
    ).toBe(true);
  });

  it("fails check-pack on a link to nothing, and links an adventure's people", async () => {
    const files: Record<string, string> = {
      "books/coverage/hb.manifest.yaml": `source: abc\nitems:\n${[...ITEMS, item("fence", "runin", ["Gear"], "Fenn the Fence")].map((i) => `  - ${JSON.stringify(i)}`).join("\n")}\n`,
      "books/coverage/hb.yaml": `manifest:\n  links:\n    jar: [hb:item/glow-jar]\n    nowhere: [hb:item/glow-jar]\n    beat: [hb:feature/nothing]\n  rules:\n`,
    };
    const storage = {
      read: (path: string) => Promise.resolve(files[path] ?? null),
      list: (dir: string) =>
        Promise.resolve(
          Object.keys(files)
            .filter((path) => path.startsWith(`${dir}/`))
            .map((path) => ({ path, symlink: false })),
        ),
    };
    const coverage: CoverageReport = {
      books: [{ book: "hb", edition: "new", verdicts: [], members: {} }],
      entities: ENTITIES,
      issues: [],
    };
    files["books/adventures/caper/plugin.yaml"] =
      "id: caper\nrequires:\n  - { plugin: hb, version: ^1 }\n";
    files["books/adventures/caper/npcs.yaml"] =
      "- id: fenn\n  name: Fenn the Fence\n";
    // An adventure's people count where a rule names the adventure.
    files["books/coverage/hb.yaml"] =
      `${files["books/coverage/hb.yaml"] ?? ""}    - { what: [runin], name: Fenn, is: npc, from: [caper] }\n    - { is: structural }\n`;
    const report = await checkManifests(storage, ["books"], coverage);
    expect(report.issues.map((issue) => issue.message)).toEqual([
      "manifest links nowhere, which no item has",
      "manifest links beat to hb:feature/nothing, which no entity has",
    ]);
    expect(manifestFails(report)).toBe(true);
    expect(formatManifests(report)[0]).toBe(
      "Manifest hb: 12 items: 2 linked, 10 structural, 0 not played, 0 missing, 0 unmapped",
    );
    const clean = await checkManifests(
      {
        ...storage,
        read: (path: string) =>
          Promise.resolve(
            path.endsWith("hb.yaml")
              ? "manifest:\n  rules:\n    - { is: structural }\n"
              : (files[path] ?? null),
          ),
      },
      ["books"],
      coverage,
    );
    expect(manifestFails(clean)).toBe(false);
  });
});
