// Prints the spell import kind's model schema as JSON: the draft's, or with `verdict` the review's, with a line end.
const { spellImportKind: k } = await import("./plugins/systems/dnd5.5e/core/import/spells.ts"); const v = process.argv[2] === "verdict"; process.stdout.write(JSON.stringify(v ? k.verification.schema : k.modelSchema) + (v ? "\n" : ""));
