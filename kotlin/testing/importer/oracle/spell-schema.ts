// The oracle's spell schema (SpellSchema at ts-final) as data, for the Kotlin importer's spell lookup, which reads a
// spell as the oracle's `spellLookup` did: through the schema, its defaults filled and its keys in the schema's order.
// Each node is one zod schema, named by its place in the list; the first is SpellSchema. Run from a ts-final checkout:
// node spell-schema.ts > <importer-dnd>/src/main/resources/com/yonatankarp/reroll/importer/dnd/spell-schema.json
import { SpellSchema } from "./plugins/systems/dnd5.5e/core/schemas.ts";

type Node = Record<string, unknown>;
const ids = new Map<unknown, number>();
const nodes: Node[] = [];

function checksOf(def: { checks?: { _zod: { def: Record<string, unknown> } }[] }): unknown[] {
  return (def.checks ?? []).flatMap(({ _zod: { def: c } }) => {
    if (c.check === "min_length") return [{ c: "min", v: c.minimum }];
    if (c.check === "max_length") return [{ c: "max", v: c.maximum }];
    if (c.check === "greater_than") return [{ c: "gt", v: c.value, inclusive: c.inclusive }];
    if (c.check === "less_than") return [{ c: "lt", v: c.value, inclusive: c.inclusive }];
    if (c.check === "number_format" && c.format === "safeint") return [{ c: "int" }];
    if (c.check === "string_format" && c.format === "regex") {
      const pattern = c.pattern as RegExp;
      return [{ c: "regex", source: pattern.source, flags: pattern.flags }];
    }
    // A refinement is code, so it is not data: the content the Kotlin reader took already passed its own.
    if (c.check === "custom") return [];
    throw new Error(`A check not written as data: ${String(c.check)} ${String(c.format)}`);
  });
}

function id(schema: { _zod: { def: Record<string, any>; propValues?: Record<string, Set<unknown>> } }): number {
  const known = ids.get(schema);
  if (known !== undefined) return known;
  const place = nodes.length;
  ids.set(schema, place);
  nodes.push({});
  const def = schema._zod.def;
  const node: Node = { t: def.type };
  switch (def.type) {
    case "object":
      if (def.catchall?._zod.def.type !== "never") throw new Error("An object that is not strict");
      node.shape = Object.entries(def.shape).map(([key, value]) => [key, id(value as never)]);
      break;
    case "array":
      node.of = id(def.element);
      break;
    case "union":
      node.of = def.options.map(id);
      if (def.discriminator) {
        node.disc = def.discriminator;
        node.by = def.options.flatMap((option: typeof schema, index: number) =>
          [...(option._zod.propValues?.[def.discriminator] ?? [])].map((value) => [value, index]),
        );
      }
      break;
    case "optional":
      node.of = id(def.innerType);
      break;
    case "default":
      node.of = id(def.innerType);
      node.value = typeof def.defaultValue === "function" ? def.defaultValue() : def.defaultValue;
      break;
    case "lazy":
      node.of = id(def.getter());
      break;
    case "literal":
      node.values = def.values;
      break;
    case "enum":
      node.values = Object.values(def.entries);
      break;
    case "string":
    case "number":
    case "boolean":
    case "unknown":
      break;
    default:
      throw new Error(`A schema not written as data: ${String(def.type)}`);
  }
  const checks = checksOf(def);
  if (checks.length > 0) node.checks = checks;
  nodes[place] = node;
  return place;
}

id(SpellSchema as never);
console.log(JSON.stringify(nodes));
