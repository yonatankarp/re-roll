# The importer in Kotlin (#282)

The importer turns a book the owner bought into rules files: its saved page into a library of sections, the sections
into drafts, the drafts into approved rules. The TypeScript importer (`npm run import`, `import:world`, `import:eval`,
`app/cli/webp.ts`) is the oracle and is frozen. The port plan, with the inventory, the slices, the parity method and the
risks, is `audit/importer-port-plan.md` in the books repository, since it measures the books; this page records what
each slice built and every deliberate difference, so no Kotlin source has to.

Expected values in tests come from the TypeScript at the oracle commit, from `yaml` 2.9.1's `stringify` and from
JavaScript's own `RegExp`, `JSON.stringify` and `Number` run in Node 26 over invented inputs. Tests never read `books/`.

## Modules

- `reroll-tools/importer`: names no rule system. Packages by subdomain: `importer.page` (`JsRegex`), `importer.value`
  (`Value`, `numberText`), `importer.json` (`jsonText`), `importer.yaml` (slice 1).
- `reroll-tools/importer-dnd`: D&D's part and the command line, `./gradlew -q :reroll-tools:importer-dnd:import
  --args="<command> [--books <folder>] …"`, run from the repository.

The architecture check has a Tools layer: a module under `reroll-tools/` may depend on the domain, the rule systems,
the adapters, third-party code and another tool; no layer lists the tools, so nothing that ships depends on one. The
importer is on the serialization allowlist (the drafts it reads back, a model's replies). The check now reads a Kotlin
JVM module's `src/main`, which it skipped before, so the importer is held to every text rule.

## Slice 0: ground

- **The command line.** `ImportCommandLine` takes `<command>` and `--books <folder>` (or `--books=<folder>`, default
  `books` under the folder it runs from). No command, an unknown one, or `--books` with no folder print the usage and
  exit 2, as before. A command not ported yet is refused with exit 2. `--books` is new: the TypeScript hard-codes
  `books/import`, `books/library` and `books/rules`, and the parity run needs other roots. The commands keep their
  names; `import:world` becomes `world`, `import:eval` becomes `eval`, and `webp` joins them.
- **`hashText`** is public in the kernel (`kernel.dice`): cyrb128 of the text's UTF-16 units as four words of eight
  lower-case hex digits. It was private to `RngState`, which seeds from the same hash.
- **`JsRegex`** compiles a pattern in JavaScript's flavour (no `u` flag) to a Java pattern that matches the same text.
  It reads the pattern itself rather than handing it to Java with flags, because the flags do not line up:
  - `\s` and `\S`, in a class or out of one, are JavaScript's whitespace set: the Unicode spaces, NBSP among them, the
    line and paragraph separators and the BOM, never U+0085.
  - `.` excludes `\n`, `\r`, U+2028 and U+2029 only (Java's also excludes U+0085); under `s` it is anything.
  - `$` without `m` is the end of the text (Java's also matches before a final line break); `^` and `$` under `m`
    use the same four line breaks.
  - `i` is applied by the translation, not by Java's case flag: each literal letter becomes the class of every UTF-16
    unit with the same upper case, where the upper case is one unit and a unit outside ASCII never maps into ASCII,
    and each class is closed the same way. So the long s is not an `s`, the Kelvin sign not a `k`, dotless i not an
    `I`; Java's `CASE_INSENSITIVE | UNICODE_CASE` would take all three.
  - A `{` that starts no count, a lone `}` or `]`, `[]` (nothing) and `[^]` (anything) are read; `\v` is the vertical
    tab (Java's is a class); a `-` after a class escape in a class is itself.
  - Replacement is JavaScript's: without `g` the first match, with it every one, and `$$`, `$&`, `` $` ``, `$'`,
    `$1` to `$99` and `$<name>` read as JavaScript reads them; a backslash is itself. Kotlin's `replace` with a string
    reads Java's `$` and `\` syntax and replaces every match, so the port never uses it on a pattern.
  - Refused rather than read another way, until a slice needs them: the `u`, `y`, `d` and `v` flags, a back reference
    under `i` (JavaScript compares it ignoring case, Java's would not without its flag) or past `\9`, octal escapes,
    `\c` without a letter, and group names that are not ASCII letters and digits (Java refuses `_`).
  - Known residue, accepted: Java matches by code point, so `.`, `[^…]` and a negated escape take a whole surrogate
    pair where JavaScript takes one unit. Book pages carry few characters outside the BMP, and the parity run will show
    any that matter.
  - Every one of the 723 distinct patterns in the TypeScript importer, D&D's import code and `yaml`'s stringify was
    compiled through it once: all but the five with `u` compile.
- **`Value`** is what the writers print: text, a number (a `Double`), a flag, null, a sequence or a mapping. A mapping
  lists names that are array indexes (`0`, or digits without a leading zero, below 2^32 − 1) first in number order,
  then the rest as given, which is the order a JavaScript object's keys come in. Sequences and mappings are compared
  by identity, since the YAML writer prints a value placed twice once and refers back to it.
- **`numberText`** writes a finite number in the fewest digits that read back as it, plain from 10^-6 to 10^21 and
  with a signed exponent outside, negative zero as `0`. Java's own `Double.toString` writes at least two significant
  digits (`4.9E-324` for the smallest subnormal), so a one-digit form that reads back is taken first.
- **`jsonText`** writes `JSON.stringify(value, null, 2)`: two spaces a level, `[]` and `{}` for empty ones, `null` for a
  number not finite, and only `"`, `\`, the controls below U+0020 (short forms where JSON has them, else `\u00xx`) and
  lone surrogates escaped; U+007F and U+2028 are written as they are.

## Slice 1: the YAML writer

`yamlText(value, lineWidth = 80)` in `importer.yaml` prints a `Value` byte for byte as `yaml` 2.9.1's default
`stringify` does, the way every draft, approved base and rules file the importer writes is printed (`lineWidth` 0 is
the world step's). It is a port of that package's stringify functions one by one, keeping their order of decisions,
since a writer rebuilt from the YAML spec would print validly and differently:

- block style throughout, two spaces a level, a sequence indented under its name, an empty sequence or mapping `[]` or
  `{}` on its name's line;
- text plain where plain reads back as the same text, else in single quotes where it holds a double quote and no
  single one, else in double quotes; double quotes where it holds a control character or a lone surrogate, with
  YAML's short escapes (`\a`, `\v`, `\e`, `\0`) and `\x` for the rest, a line break written as two past 40
  characters, and a space beside a break escaped;
- text over several lines as a block: literal when every line fits, folded when one does not (falling back to literal
  where folding overflows), with the chomping indicator from its trailing breaks and an indent indicator where it starts
  with a space;
- folding at 80 columns between words, a plain value from where its name leaves off;
- numbers as JavaScript writes them, `-0` for negative zero, `.nan`, `.inf` and `-.inf`;
- a sequence or mapping placed more than once is written in full where first met under `&aN` and as `*aN` after,
  numbered in the order the later places are met. The anchor also moves on the column the rest of its sequence's items
  fold from (the package keeps the anchor's width in the context its siblings share), so text after an anchored item
  folds sooner; the writer keeps that.

Comments are not written yet: approve's rewrite of a rules file keeps them (slice 6).

**Checked over the books.** A local run (not a test, never committed) read each of the 6,751 drafts and 756
`.approved` bases under `books/import/` with snakeyaml-engine-kmp's core schema, anchors coming back as the same
value, and printed it again with `yamlText`: all 7,507 came out identical to their bytes, the 284 with anchors among
them. The rules files under `books/rules/` are slice 6's: approve rewrites them through a reader that keeps comments
and hand formatting, and the baseline it is measured against (how many of them the package's own document round trip
prints back unchanged) was not measured here.

## Slice 2: a page to blocks

`blocksOf(html)` in `importer.page` reads a saved page into a `Page`: its title and its `Block`s (`Heading` with its
level and id, `Paragraph`, `ListItem`, `Table` with its caption and rows), by its tags alone through one tokenizing
pattern, with no document model (the plan says why). `decodeEntities` reads numeric references and the named ones a
saved page uses; `tableMarkdown` and `render` write a block as Markdown. Every pattern goes through `JsRegex`, and the
trim at the end of the text tidy is JavaScript's (`\s` at either end), since Kotlin's `trim` takes U+001C to U+001F
and leaves the BOM.

What the reader does that a document model would not, kept for parity and pinned by the fixture page
`kotlin/testing/importer/pages/mirefen-hollow.html` (invented text, its expected blocks beside it from the oracle):

- a `<` that starts no tag is dropped, with nothing of it in the text (`<!DOCTYPE html>` leaves `!DOCTYPE html>` as a
  paragraph);
- a heading's id is the first attribute ending in `id="…"`, so `data-content-chunk-id` counts;
- an item of a list in a read-aloud box is not quoted itself (its own frame says not), though the box's paragraphs are;
- a heading inside a table only names the table, breaking none of the caption's text.

**Checked over the books.** A local run (not a test, never committed) read the 32 saved pages under
`books/sources/html/` with the oracle and with `blocksOf`, writing each block's kind, level, id and quote mark and its
Markdown: all 32 came out identical.
