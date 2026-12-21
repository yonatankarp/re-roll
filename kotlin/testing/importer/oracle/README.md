# The oracle behind the parsers' fixtures

The expected reads of the parsers' fixtures (`../shapes.json`, `../reactions/`, `../oneoffs/`, `../readers/`,
`../monsters/`, `../origins/`, `../classes/`, `../equipment/`, `../companions/`, `../spells/`) come from the TypeScript importer at the tag `ts-final`, run by the scripts here. Some read functions
the oracle keeps private, or answer at the spells' seam, so they run in a copy of the oracle with `instrument.patch`
applied. The patch changes no output: it exports the attack reader and the area-trait reader, and records each call the
monster parser makes into its pieces, the general readers and the spells' rules (`REC`, a JSON-lines file), which only
a run that sets `REC` writes.

## Regenerating the fixtures

From the repository root, with Node 26 (`$HOME/.nvm/versions/node/v26.13.0/bin`):

```sh
git worktree add --detach ../oracle ts-final
cd ../oracle && npm ci && git apply ../re-roll/kotlin/testing/importer/oracle/instrument.patch
cp ../re-roll/kotlin/testing/importer/oracle/*.ts .
F=../re-roll/kotlin/testing/importer
node shapes.ts > $F/shapes.json
node reactions.ts $F/reactions > $F/reactions/read.json
node oneoffs-riders-traits-reactions.ts $F/oneoffs
node oneoffs-actions-legendary.ts $F/oneoffs
node readers.ts $F/readers
node traits.ts $F/monsters
node spells.ts $F/monsters
node monsters.ts $F/pages/ember-bestiary.html $F/monsters/spell-content.json $F/monsters/ember-bestiary.json
node monsters.ts $F/pages/ember-oddities.html $F/monsters/spell-content.json $F/monsters/ember-oddities.json
rm $F/monsters/ember-oddities.yaml $F/monsters/ember-oddities.rules.json
node origins.ts $F/pages/ember-origins.html $F/origins
node classes.ts $F/classes $F/pages/ember-classes.html $F/pages/ember-handbook.html $F/pages/ember-options.html $F/pages/ember-guards.html
node equipment.ts $F/equipment $F/pages/ember-armoury.html:equipment $F/pages/ember-workshop.html:equipment $F/pages/ember-hoard.html:magic-items
node companions.ts $F/companions $F/pages/ember-kennel.html
node printings.ts $F/monsters
node split.ts $F/spells
node split-page.ts $F/pages/cinder-grimoire.spells.txt > $F/pages/cinder-grimoire.split.json
node spell-schema.ts > ../re-roll/kotlin/reroll-tools/importer-dnd/src/main/resources/com/yonatankarp/reroll/importer/dnd/spell-schema.json
cp <books>/.claude/skills/save-book/fidelity-tools/validate-encodings.ts ..
sh encodings.sh $PWD $PWD/$F/encodings <scratch folder>
```

Run over the committed inputs, every output is identical to the committed fixture.

- `reactions.ts`, the one-off scripts and `spells.ts` answer the readers they are handed from the fixture's fake files
  (`saves.json`, `action-saves.json`, …), the same fakes the Kotlin tests use.
- `spells.ts` and `monsters.ts` read invented spells (`monsters/spell-content.json`) through the oracle's own spell
  code, and write every call it made into the run's content and the rules (`*.rules.json`), which the Kotlin tests'
  fake rules answer from.

- `printings.ts` looks up invented spells by name among several printings (`monsters/printings.content.json`) with the
  oracle's own lookup, which reads each through the spell schema, and writes what it found (`monsters/printings.json`).
- `encodings.sh` drafts the invented spell book (`encodings/`) with the oracle's own `draft` command over the
  `fixture` rules, twice (the second after breaking one draft's status and changing another's hash) and once over its
  one spell with nothing to look at, and checks its encodings with the books skill's `validate-encodings.ts`, copied
  beside the oracle's tree, against rules files `encodings-check.ts` makes from the drafts (two changed) and the
  encodings with a key no spell has.
- `spell-schema.ts` writes the oracle's spell schema as data, the importer's `spell-schema.json`, which the port's
  lookup reads spells through.

## The books' parity runs

`record-books.ts <pages folder> <out folder>` reads every saved page with the instrumented oracle and writes, for each
page, its monsters (`<page>.monsters.json`, `<page>.monsters.yaml.json`) and every recorded call (`<page>.calls.jsonl`).
The parity runs feed those calls to the Kotlin readers and compare. It reads `books/`, so it is run locally and its
output is never committed.

`record-origins-books.ts <pages folder> <out file>` reads every saved page with the origin parsers (species, their
traits, backgrounds, feats and the features feats grant), with srd52's content ids as `parse` loads them by default,
and writes each page's reads and each entry's YAML, one JSON line a page and parser, and the ids beside them
(`<out file>.ids.json`). Local, never committed, like the other.

`record-classes-books.ts <pages folder> <out file>` does the same for the class parsers (classes, subclasses and
features), with the same ids.

`record-equipment-books.ts <pages folder> <out file>` does the same for the equipment and magic item parsers, which
read no content ids.
