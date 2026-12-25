# The parsers' fixtures

The expected reads of the parsers' fixtures (`../shapes.json`, `../reactions/`, `../oneoffs/`, `../readers/`,
`../monsters/`, `../origins/`, `../classes/`, `../equipment/`, `../companions/`, `../tables/`, `../spells/`, `../glossary/`, `../rulings/`, `../world/`) are committed data, recorded once from the old importer and not regenerated. The
monster fixtures also hold each call the monster parser made into its pieces, the general readers and the spells'
rules.

## What the fixtures hold

- The reactions, one-off and spells fixtures answer the readers from the fixture's fake files (`saves.json`,
  `action-saves.json`, …), the same fakes the Kotlin tests use.
- The monster fixtures read invented spells (`monsters/spell-content.json`) and hold every call made into the run's
  content and the rules (`*.rules.json`), which the Kotlin tests' fake rules answer from.
- `monsters/printings.json` is what a lookup of invented spells by name among several printings
  (`monsters/printings.content.json`) found, each read through the spell schema.
- `encodings/` is the invented spell book drafted over the `fixture` rules, twice (the second after breaking one
  draft's status and changing another's hash) and once over its one spell with nothing to look at, with its encodings
  checked against rules files made from the drafts (two changed) and the encodings with a key no spell has.
  `encodings/check/out.show.txt` and `clean.out.show.txt` are that check's output.
- `scrolls-model/` is the made-up scroll kind drafted with no encodings, a fake model giving
  `scrolls-model/answers.json` in turn: the drafts, the summary and every request the model was sent (`requests.json`).
- `model-draft/` is the invented spell book (`encodings/`) drafted with no encodings, against a model that answers
  each spell with its encoding from the book's encodings and passes each review, except in set cases (an answer cut
  off or not JSON, a review with a real or an invented quote, not JSON, cut off or not in the verdict's shape): the
  answers in the order given (`answers.json`, which the port's fake model gives back), each request (`requests.json`,
  the schema named by its first property), the drafts and the command's output. `model-draft/described.json` holds
  invented encodings with what was said of each.
- The model's schemas in `importer-dnd`'s resources (`spell-draft-schema.json.gz`, `spell-verdict-schema.json`) are
  pinned by SHA-256 in `SpellJobTest`; `spell-schema.json` there is the spell schema as data, which the port's lookup
  reads spells through.
- `world/drafts/` holds each case of `world/drafts/cases.json` drafted (`recorded.json`); `world/command/` holds an
  `import-world` run from a scratch folder holding `world/command/before/content` as its `books` (and no `plugins`),
  the books it left as `world/command/after/content` and its lines as `out.txt` and `err.txt`, then a second run over
  what it left, kept as `world/command/second/content`, `second-out.txt` and `second-err.txt`.

## The books' parity runs

The parity runs over `books/` compare the Kotlin readers against recorded reads of every saved page: monsters,
origins (species, their traits, backgrounds, feats and the features feats grant), classes (classes, subclasses and
features) and equipment and magic items. They read `books/`, so they are run locally and their recordings are never
committed.
