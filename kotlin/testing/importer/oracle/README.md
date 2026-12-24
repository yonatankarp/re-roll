# The oracle behind the parsers' fixtures

The expected reads of the parsers' fixtures (`../shapes.json`, `../reactions/`, `../oneoffs/`, `../readers/`,
`../monsters/`, `../origins/`, `../classes/`, `../equipment/`, `../companions/`, `../tables/`, `../spells/`, `../glossary/`, `../rulings/`, `../world/`) come from the TypeScript importer at the tag `ts-final`, run by the scripts here. Some read functions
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
node tables.ts $F/tables $F/pages/ember-tables.html $F/pages/ember-dangers.html $F/pages/ember-untitled.html
node printings.ts $F/monsters
node split.ts $F/spells
node split-page.ts $F/pages/cinder-grimoire.spells.txt > $F/pages/cinder-grimoire.split.json
node spell-schema.ts > ../re-roll/kotlin/reroll-tools/importer-dnd/src/main/resources/com/yonatankarp/reroll/importer/dnd/spell-schema.json
cp <books>/.claude/skills/save-book/fidelity-tools/validate-encodings.ts ..
sh encodings.sh $PWD $PWD/$F/encodings <scratch folder>
node scrolls-model.ts $PWD $PWD/$F/scrolls-model
node model-draft.ts $PWD $PWD/$F/model-draft <scratch folder>
rm -rf <scratch>/books && cp -R $F/glossary/before <scratch>/books && mkdir <scratch>/books/library
node glossary.ts $F/glossary/terms.json <scratch>/books > $F/glossary/summary.txt && cp <scratch>/books/library/glossary.json $F/glossary/
rm -rf <scratch>/books && cp -R $F/glossary/command/before <scratch>/books && mkdir <scratch>/books/library
(O=$PWD G=$PWD/$F/glossary/command && cd <scratch> && node $O/app/cli/import.ts glossary > $G/summary.txt && cp books/library/glossary.json $G/)
node rulings.ts $F/rulings/cases.json $F/rulings/recorded.json
node world.ts $F/world <scratch folder>
node eval.ts $PWD $PWD/$F/eval <scratch folder>
node described.ts $PWD $PWD/$F/model-draft
R=../re-roll/kotlin/reroll-tools/importer-dnd/src/main/resources/com/yonatankarp/reroll/importer/dnd
node model-schemas.ts | gzip -9 -n > $R/spell-draft-schema.json.gz
node model-schemas.ts verdict > $R/spell-verdict-schema.json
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
- `scrolls-model.ts` drafts the made-up scroll kind with no encodings, a fake model giving `scrolls-model/answers.json`
  in turn, and writes the drafts, the summary and every request the model was sent (`requests.json`).
- `model-draft.ts` drafts the invented spell book (`encodings/`) with the oracle's own `draft` command and no encodings,
  against a llama-server on this machine (a Node server) that answers each spell with its encoding from the book's
  encodings and passes each review, except where the script's tables say otherwise (an answer cut off or not JSON, a
  review with a real or an invented quote, not JSON, cut off or not in the verdict's shape); it writes the answers in
  the order given (`answers.json`, which the port's fake model gives back), each request (`requests.json`, the
  schema named by its first property), the drafts and the command's output.
- `encodings/check/out.show.txt` and `clean.out.show.txt` are the books skill's `validate-encodings.ts` run as
  `encodings.sh` runs it, with `SHOW=1`.
- `described.ts` writes invented encodings with what the oracle's `describeEncoding` says of each
  (`model-draft/described.json`).
- `model-schemas.ts` prints the model's schemas in `importer-dnd`'s resources from the oracle's spell import kind
  (`SpellJobTest` pins both by SHA-256).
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
- `world.ts` drafts each case of `world/drafts/cases.json` through the old `draftWorld` (`recorded.json`), then runs the
  old `import-world` command from a scratch folder holding `world/command/before/content` as its `books` (and no
  `plugins`), keeping the books it leaves as `world/command/after/content` and its lines as `out.txt` and `err.txt`;
  then runs it again over what it left, kept as `world/command/second/content`, `second-out.txt` and `second-err.txt`.
