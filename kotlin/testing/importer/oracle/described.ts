// Regenerates model-draft/described.json: invented encodings in the model's format, each with what the oracle says it
// does in plain English, as a reviewing model is shown it.
// Usage: node described.ts <the oracle tree> <the fixtures folder>
import { writeFileSync } from "node:fs";
const [TS, F] = process.argv.slice(2);
const { describeEncoding } = await import(`${TS}/plugins/systems/dnd5.5e/core/import/spells.ts`);
const fire = { amount: { dice: "2d6" }, type: "fire" };
const encodings = [
  { targeting: { area: { shape: "sphere", radius: 20 }, range: 150, side: "enemy" }, resolution: { kind: "save", ability: "dex", damage: [fire, { amount: { dice: "1d6", bonus: { base: 2, add: [] } }, type: "cold" }], onSuccessDamage: "half", onFail: [{ kind: "applyCondition", condition: "prone", repeatSave: true, endsOnDamage: true }], onSuccess: [] } },
  { targeting: { area: { shape: "cube", radius: 15 }, range: "self", side: "ally" }, resolution: { kind: "automatic", damage: [], effects: [{ kind: "heal", amount: { dice: "1d8", bonus: { base: 0, add: [{ kind: "spellMod" }, { kind: "proficiency" }] } } }] } },
  { targeting: { creatures: 2, range: "touch", side: "ally" }, resolution: { kind: "automatic", damage: [], effects: [{ kind: "tempHp", amount: { bonus: { base: 5, add: [] } } }, { kind: "removeCondition", condition: "poisoned" }, { kind: "modifier", modifier: { kind: "bonus", to: "ac", amount: { bonus: { base: -1, add: [] } } } }] } },
  { targeting: { creatures: 1, range: 60, side: "enemy" }, resolution: { kind: "save", ability: "wis", damage: [], onFail: [{ kind: "applyCondition", condition: "frightened" }], onSuccess: [] } },
  { targeting: { creatures: 1, range: 120, side: "enemy" }, resolution: { kind: "attack", attack: { type: "spell" }, damage: [{ amount: { dice: "1d10", bonus: { base: 0, add: [{ kind: "spellMod" }] } }, type: "radiant" }], onHit: [], onMiss: [] } },
  { targeting: { self: true }, resolution: { kind: "automatic", damage: [fire], effects: [{ kind: "modifier", modifier: { kind: "advantage", on: "attacks" } }, { kind: "cure", conditions: ["blinded"] }] } },
  { targeting: { area: { shape: "line", radius: 30 } }, resolution: { kind: "automatic", damage: [fire], effects: [] } },
  { targeting: { creatures: 3, range: 2.5, side: "enemy" }, resolution: { kind: "save", ability: "cha", damage: [fire], onSuccessDamage: "none", onFail: [], onSuccess: [] } },
];
writeFileSync(`${F}/described.json`, JSON.stringify(encodings.map((encoding) => ({ encoding, described: describeEncoding(encoding) })), null, 2) + "\n");
