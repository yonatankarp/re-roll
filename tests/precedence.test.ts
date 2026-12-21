import { describe, expect, it } from "vitest";
import { parse, stringify } from "yaml";
import { PluginManifestSchema } from "../engine/kernel/manifest.ts";
import { dnd55e } from "../plugins/systems/dnd5.5e/core/index.ts";

// The loader's precedence cases (an adventure's own order, file order, the issues it reports) are Kotlin's
// ContentPrecedenceTest now.

function manifest(
  id: string,
  extra: Readonly<Record<string, unknown>> = {},
): string {
  return stringify({
    id,
    kind: "rules",
    version: "1.0.0",
    sdk: "^1",
    system: "dnd5.5e@^1",
    distribution: "private",
    ...extra,
  });
}

describe("content precedence", () => {
  it("orders books by the system's default", () => {
    const rank = dnd55e.precedence;
    if (!rank) throw new Error("dnd5.5e sets no precedence");
    const ids = [
      "xanathars-guide",
      "srd52",
      "heroes-of-faerun",
      "dmg",
      "basic-rules-2014",
      "monster-manual",
      "phb",
    ];
    const order = (edition: Readonly<Record<string, string>> = {}) =>
      ids
        .map((id) =>
          PluginManifestSchema.parse(
            parse(manifest(id, edition[id] ? { edition: edition[id] } : {})),
          ),
        )
        .sort((a, b) => rank(a) - rank(b) || (a.id < b.id ? -1 : 1))
        .map((item) => item.id);
    const older = { "basic-rules-2014": "2014", "xanathars-guide": "2014" };
    expect(order(older)).toEqual([
      "phb",
      "monster-manual",
      "dmg",
      "heroes-of-faerun",
      "srd52",
      "basic-rules-2014",
      "xanathars-guide",
    ]);
    // The manifest's edition decides, and an unset one is 2024.
    expect(
      order({ "basic-rules-2014": "2014", "heroes-of-faerun": "2014" }),
    ).toEqual([
      "phb",
      "monster-manual",
      "dmg",
      "xanathars-guide",
      "srd52",
      "basic-rules-2014",
      "heroes-of-faerun",
    ]);
  });
});
