import { splitSpells } from "./plugins/systems/dnd5.5e/core/import/spells.ts";
import { readFileSync } from "node:fs";
process.stdout.write(JSON.stringify(splitSpells(readFileSync(process.argv[2], "utf8")), null, 2) + "\n");
