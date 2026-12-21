import { readFileSync } from "node:fs";
import { describe, expect, it } from "vitest";
import { parse } from "yaml";

// combat/grapple.ts escapeDc reads a grapple's printed "(escape DC N)" from the stat block text line that starts with
// the action's name, so every srd52 action that grapples needs its own line, as the SRD prints it.
interface Action {
  name: string;
}
interface Monster {
  id: string;
  text: string;
  actions: Action[];
}

const grapples = (node: unknown): boolean =>
  typeof node === "object" &&
  node !== null &&
  (("condition" in node &&
    node.condition === "grappled" &&
    "kind" in node &&
    node.kind === "applyCondition") ||
    Object.values(node).some(grapples));

describe("srd52 escape DCs", () => {
  const monsters = parse(
    readFileSync("plugins/rules/srd52/monsters/srd.yaml", "utf8"),
  ) as Monster[];

  it("prints each grappling action's escape DC on a line of its own", () => {
    const missing = monsters.flatMap((monster) => {
      const lines = monster.text.split("\n");
      return monster.actions.filter(grapples).flatMap(({ name }) => {
        const line = lines.find(
          (item) => item.startsWith(`${name}.`) || item.startsWith(`${name} (`),
        );
        return line && /\bescape DC \d+/i.test(line)
          ? []
          : [`${monster.id}: ${name}`];
      });
    });
    expect(missing).toEqual([]);
  });

  it("finds the chain devil's printed DC 14, not 8 + Str + PB", () => {
    const devil = monsters.find(
      (monster) => monster.id === "srd52:monster/chain-devil",
    );
    const line = devil?.text
      .split("\n")
      .find((item) => item.startsWith("Chain."));
    expect(/\bescape DC (\d+)/.exec(line ?? "")?.[1]).toBe("14");
  });
});
