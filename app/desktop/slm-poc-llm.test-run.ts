// Self-test for the consequence validator: node app/desktop/slm-poc-llm.test-run.ts
import assert from "node:assert/strict";
import { type Checked, check, parse } from "./slm-poc-llm.ts";

const c = (
  who: [string, string],
  change: [string, string, string, number],
  lasts: [string, number, string] = ["adventure", 0, ""],
) => ({
  who: { kind: who[0], id: who[1] },
  change: {
    kind: change[0],
    key: change[1],
    mode: change[2],
    amount: change[3],
  },
  lasts: { kind: lasts[0], count: lasts[1], until: lasts[2] },
  why: "x",
});
const only = (list: readonly Checked[], index: number): Checked => {
  const found = list[index];
  assert.ok(found);
  return found;
};

const { checked, ends } = check(
  {
    narration: "",
    ends: ["c1", "c9"],
    consequences: [
      c(
        ["party", ""],
        ["check", "persuasion", "modifier", 3],
        ["scenes", 9, ""],
      ),
      c(["person", "goblin"], ["attitude", "", "none", 1]),
      c(["person", "brenna"], ["attitude", "", "none", -4]),
      c(["group", "watch"], ["clue", "false-bottom", "none", 0]),
    ],
  },
  ["c1"],
);
assert.deepEqual(
  checked.map((x) => x.ok),
  [true, false, true, false],
);
assert.equal(only(checked, 0).consequence.change.amount, 2);
assert.equal(only(checked, 0).consequence.lasts.count, 5);
assert.match(only(checked, 0).note, /3→2.*9→5/);
assert.match(only(checked, 1).note, /unknown person "goblin"/);
assert.equal(only(checked, 2).consequence.change.amount, -1);
assert.match(only(checked, 3).note, /more than 3/);
assert.deepEqual(ends, ["c1"]);

const one = (x: ReturnType<typeof c>, decided: string[] = []): Checked =>
  only(
    check({ narration: "", ends: [], consequences: [x] }, [], decided).checked,
    0,
  );
assert.match(
  one(c(["place", "gate"], ["attitude", "", "none", 1])).note,
  /only people and groups/,
);
assert.match(
  one(c(["party", ""], ["check", "lockpicking", "advantage", 0])).note,
  /unknown check/,
);
assert.match(
  one(c(["party", ""], ["check", "stealth", "none", 0])).note,
  /needs a mode/,
);
assert.match(
  one(c(["party", ""], ["clock", "doom", "none", 1])).note,
  /unknown clock/,
);
assert.match(
  one(c(["party", ""], ["flag", "Bad Flag!", "none", 1])).note,
  /flag slug/,
);
assert.match(
  one(c(["party", ""], ["check", "stealth", "advantage", 0], ["until", 0, " "]))
    .note,
  /until nothing/,
);
assert.equal(
  one(c(["party", ""], ["clock", "word", "none", 7])).consequence.change.amount,
  2,
);
// What the game's rules already changed this action can't be changed again.
const decided = ["attitude:brenna", "clock:gate"];
assert.equal(
  one(c(["person", "brenna"], ["attitude", "", "none", -1]), decided).ok,
  false,
);
assert.equal(
  one(c(["party", ""], ["clock", "gate", "none", 1]), decided).ok,
  false,
);
assert.equal(
  one(c(["person", "marl"], ["attitude", "", "none", 1]), decided).ok,
  true,
);

assert.equal(
  parse('<think>hm</think> sure: {"consequences": [], "narration": "a"} done')
    .narration,
  "a",
);
assert.throws(() => parse("no json here"));
console.log("slm-poc-llm self-test: ok");
