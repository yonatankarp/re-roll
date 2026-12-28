# The importer in Kotlin (#282)

The importer turns a book the owner bought into rules files: its saved page into a library of sections, the sections
into drafts, the drafts into approved rules.
The plan, with the inventory, the slices and the
risks, was `audit/importer-port-plan.md` in the books repository (in its history before cc217d6f); what is still open of it
is on #282 (https://github.com/yonatankarp/re-roll/issues/282#issuecomment-7906550096). This page records what
each slice built and each choice it made, so no Kotlin source has to.

Expected values in tests were recorded once, from `yaml` 2.9.1's `stringify` and from
JavaScript's own `RegExp`, `JSON.stringify` and `Number` over invented inputs. Tests never read `books/`.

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
  exit 2. A command not ported yet is refused with exit 2. `--books` lets a run read other roots than `books/import`,
  `books/library` and `books/rules`. The commands include `world`, `eval` and `webp`.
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
    reads Java's `$` and `\` syntax and replaces every match, so the importer never uses it on a pattern.
  - Refused rather than read another way, until a slice needs them: the `u`, `y`, `d` and `v` flags, a back reference
    under `i` (JavaScript compares it ignoring case, Java's would not without its flag) or past `\9`, octal escapes,
    `\c` without a letter, and group names that are not ASCII letters and digits (Java refuses `_`).
  - Under the `u` flag (slice 3) a character outside the BMP is one character, which is how Java matches anyway, and
    `\p{…}` and `\P{…}` name a general category, in a class or out of one. `i` with `u` is refused.
  - The validator's review of slices 0 and 1 found four more, now matched: a global replace also takes the empty
    match at the very end of the text (`JsRegex` finds and replaces by its own loop, each next search where the last
    ended or one past an empty match); `\b` and `\B` stand between ASCII word characters and the rest, a combining
    mark being no word character (Java's take it as part of a word); a back reference to a group that took no part
    matches the empty text (Java's fails; the group is followed by an empty marker group, and the reference is the
    group's text or, where the marker took no part, nothing); `\8` and `\9` with no such group are the digits.
    Because marker groups shift Java's numbers, callers read matches through `JsRegex`'s own `test`, `find`,
    `findAll` and `split` and its `JsMatch`, groups numbered as written; `split` puts each match's groups between the
    pieces.
  - Refused since the validator's second look: a group that may repeat more than once (`*`, `+`, `{n,}`, `{n,m}` with
    m of 2 or more) holding a capture inside it. The flavour clears the captures inside a repeated group at each
    repetition (`/(?:(a)|b)+/` on `ab` leaves group 1 unset), which Java's matcher cannot do. None of the importer's
    patterns has the shape: the 20 with a capture inside a group all repeat it at most once (`?`), which reads alike.
  - Known residue, accepted: Java matches by code point, so `.`, `[^…]` and a negated escape take a whole surrogate
    pair where JavaScript takes one unit, and under `m` the `^` written as a look-behind can match between the two
    halves of a pair, where JavaScript's cannot (the validator's review of slices 0 and 1, books
    `audit/importer-review-0-1.md`, in its history before cc217d6f). Book pages carry few characters outside the BMP.
  - Every one of the 723 distinct patterns in the importer, D&D's import code and `yaml`'s stringify was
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

What the reader does that a document model would not, pinned by the fixture page
`testing/importer/pages/mirefen-hollow.html` (invented text, its expected blocks beside it):

- a `<` that starts no tag is dropped, with nothing of it in the text (`<!DOCTYPE html>` leaves `!DOCTYPE html>` as a
  paragraph);
- a heading's id is the first attribute ending in `id="…"`, so `data-content-chunk-id` counts;
- a box is told by its `class` alone, never by an `id` or a link that holds a box's word: `quote-box` and `read-aloud`
  are read aloud, `aside`, `sidebar` and `rules-text` (a sidebar in the older pages) are quoted; an `<aside>` with no
  class whose `id` is the heading's before it and `Aside` is a read-aloud box printed without its class (#276).
  `isReadAloudBox` is the one rule for a read-aloud box, which the fidelity tools' filler reads the page by too;
- a paragraph or a list inside a table's cell stays in the cell, its blocks parted by a space (#276);
- an item of a list in a read-aloud box is not quoted itself (its own frame says not), though the box's paragraphs are;
- a heading inside a table only names the table, breaking none of the caption's text.

## Slice 3: the library

`buildLibrary(html, systemKind)` in `importer.library` cuts a page's blocks into sections at each heading of level 3
or above, one Markdown file each (`0001-<slug>.md`), the text before the first heading a section under the book's
title (or `Front matter`), and leaves out a section with no words but its headings, which stays in the paths below.
Each entry's kind is the rule system's word on its body where it gives one, else its own heading's words, then its
last three headings', else `adventure` for a read-aloud box, else `other` (`kindOf`). `wordCount` counts runs of
letters and digits with their apostrophes and hyphens; `slugOf` takes accents off (NFKD) and keeps lower-case ASCII
letters and digits, at most 48, or `section`. `writeLibrary` replaces `<books>/library/<id>` with the files and an
`index.json` (`plugin`, `title`, `entries`: `path`, `anchor`, `file`, `words`, `kind`). `libraryHtml` makes a page
again from a library's sections, for `--library`, which `parse` takes.

**A bold line above a table stays a paragraph as well as the table's caption (#384).** The parsers
read a feature's (or any entry's) text by its paragraphs, list items and rows, never a caption, so a line kept only as
a caption is lost to an entry drafted from a library: three Sword Coast features in the book import audit.
The library writes the line as its paragraph and also as the caption, so the text keeps it just before the table's rows
and a caption is still read where a parser looks for one (a class's tables, the equipment's). Only a page made again
from a library has the paragraph; on a saved page the line is the table's caption alone. The two `*.rebuilt.html` fixtures each gain that paragraph.

D&D's word on a section is `libraryKindOf` in `reroll-tools/importer-dnd`: a monster where the body gives an armour
class and hit points, a spell where it gives a casting time and a duration, a magic item where a line in its first
600 characters names an item's type then its rarity. Another `--system` gives no word.

**The command.** `library --plugin <id> --input <page> [--system <id>] [--books <folder>]` writes the library and
prints `<id>: <n> sections, <w> words {"<kind>":<n>,…}`, kinds in the order first met. An id that is not lower-case
letters, digits and dashes, or a missing `--plugin` or `--input`, prints the usage and exits 2. The command line
reads every option (`--plugin`, `--kind`, `--input`, `--library`, `--system`, `--requires`,
`--slugs`, `--server`, `--encodings`, `--output`, `--base`, and the flags `--all`, `--allow-remote`, `--dry-run`), with
or without `=`, defaults `--system dnd5.5e`, `--requires srd52` and `--server http://127.0.0.1:8181`. An unknown
option or one with no value prints the usage and exits 2.

Fixtures: `testing/importer/pages/ashfall-bestiary.html` (invented: a stat block, a spell, an item, villains,
a read-aloud box, a heading with nothing under it, a long accented heading, one of symbols, a captioned table and one
under a heading) and `mirefen-hollow.html`, each with its library, its printed line and its page made again from the
library, under `testing/importer/library/`. The coverage reader in `content-yaml`
(`headingsOf`) reads the headings of the library the command writes.

**Stable section ids (#276 B0, a Kotlin addition the oracle never had).** A section id is `<book>/<file stem>` for a
file's first heading, else `…#<anchor>` (`headingsOf`), so a save that puts a section in front renumbers every file
after it. `writeLibrary` therefore also writes `ids.json`, the record of section ids: `ids`, every heading's id in
reading order without the book, and `aliases`, each id an earlier save had that no heading has now, to the heading it
became (`sectionIds` in `importer.library`). It reads the old files and the old record before it replaces the section files and `index.json` (the world step's
`kinds.json`, `links.json` and `rulings.json` beside them are kept, #276),
and matches old headings to new ones by the longest run kept in order with the same name, anchor and text, then by
name and anchor (the same text, then the nearest number), by text, and by the words of the name. A heading matched to
none gets no alias, so a link to it is refused, and the save names it on stderr; so it does an old id that a heading
still has though its own heading moved on (the id itself is read first). An anchor whose file's alias already leads to it by the same anchor gets no
alias of its own, and the earlier aliases are led on to the new headings, so a chain of saves stays one step. The
same page saved again writes the same record, byte for byte. `library --plugin <id> --from <older library folder>`
writes only the record of a library against an older copy of it, for a library saved before the record existed.
`SectionIds.resolve` in `content-yaml` reads an id through the record: coverage links and entities' `library:` ids,
and `FolderRulingsSource.section` for a file that moved. Library coverage (checkPack) tells a heading the record
lacks, a recorded id no heading has and no alias leads from, and an alias leading to no heading.

**Checked over the books.** A local run (not committed) wrote the library of each of the 32 saved pages with the
Kotlin command into an empty folder: the libraries committed under `books/library/` differ from what it writes in 30
books, so they come from older runs of the importer or later edits; running `library` again over a book would change them.

**The read-aloud mark (#276 B7 groundwork, a Kotlin addition the oracle never had).** A scene's linked sections are
the model's DM context, and a player may see only their read-aloud text, so the library tells the boxes apart. Each
blockquote whose innermost box is a read-aloud box (a class naming `quote-box` or `read-aloud`, so `text--quote-box`
and `read-aloud-text`) opens with the line `> [!read-aloud]` (`READ_ALOUD_MARK` in the port's `input.library`); a
sidebar's, an aside's or another box's blockquote has none. It is the GitHub and Obsidian callout form: a Markdown
reader that knows callouts shows a box, one that does not shows a quote, and the line adds no word of the book. Every
quote of a box carries it, since the library writes each paragraph of a box as a blockquote of its own. The words of
a section and its kind are read without the marks, so `index.json` stays as it was; `headingsOf` leaves the marks out
of a heading's body, so the record of section ids matches as before; the page made again (`libraryHtml`) and the
rulings drawer print none (`withoutReadAloudMarks`). The fixtures' libraries gained their marks by hand, nothing else.

## Slice 4: drafts (in part)

`importer.draft` holds the draft file and the seam a rule system fills:

- `DraftFile` is what a draft's file holds, printed with `yamlText`: `sourceHash`, `status` (`encoded`, or `textOnly`
  for an entry whose `automation` is `text`), `notes` and `entry`.
- `ImportSystem` is a rule system to the importer: its id, its `HtmlParser`s by content folder (each giving a
  `ParsedEntry`: slug, entry, notes) and `accepts(folder, entry)`, its check of an entry.
- `importParsed(books, system, plugin, folder, html)` writes each parsed entry as a draft under
  `<books>/import/<plugin>/<folder>/<slug>.yaml`, each known by the hash of the whole page (the kernel's `hashText`),
  written whole or not at all. A slug met again is a duplicate before it is checked; an entry the system does not
  accept, or a slug not safe as a file name, is invalid; the summary counts the drafts written and their notes. A
  plugin id or folder not safe as a file name, or a folder with no parser, is refused with a message.

Tested with a rule system made up for the tests (`BestiarySystem`), its drafts and summary recorded in
`testing/importer/drafts/`.

D&D's part is `DndImportSystem` (`reroll-tools/importer-dnd`): an entry is accepted where D&D's own reader reads it
as an entry of its folder, the entry printed as its file prints it and read back through `content-yaml`'s `readYaml`
(R9, made public with the owner's approval, 2026-12-20) into `DndFiles.entry`. Its parsers come with their slices.
Until R1 makes `DndFiles` refuse what an entry of each folder may not hold, it accepts some entries that break
their folder's shape.

Not in this slice, each for a reason:

- Resume by `sourceHash` and `report.md` belong to `importSource`, the `draft` command, which needs an import kind,
  the run's content (R2) and the model. They move to slice 23, with the first real kind.
- The `parse` command, with `--requires` and `--library` (which reads a library back through `libraryHtml`), is wired
  with D&D's first parser (slice 14): with none, it would refuse every folder.

## Slice 5: the three-way merge

`mergeEntry(base, draft, current)` in `importer.approve` merges a re-imported entry: the base is the draft the
approved entry came from (null where there is none), the draft the new one, the current entry what the book holds,
hand edits included. What the draft changed comes in, what a person changed stays, and where both changed one value
the person's stays and its path is a conflict (`.speed.walk`, `.actions[Bite]`, `.dice[1]`, `.` for the whole).
Mappings merge name by name (with no base, against nothing); lists whose items all have a `name` merge by name, the
nth of a name with the nth, an item the draft dropped going unless a person edited it (then a conflict), and an item
the draft added going after the draft's item before it, or at the end; other lists of one length merge item by item,
the rest as sets. `same(a, b)` compares values as the merge does: numbers as numbers (negative zero is zero, a number
that is not one equals nothing), mappings whatever their order.

Tests: thirteen cases, each a base, a draft and a current entry written as YAML text, with the merged entry printed
and its conflicts beside it. The tests read their YAML through snakeyaml-engine-kmp in test
scope only.

**Checked over the books.** A local run (not committed) merged each of the 756 approved entries that has a recorded
base (`books/import/<id>/.approved/`), its draft and its rules file, with `mergeEntry`: none of the 756
merges gives a conflict. Those merges are mostly the easy ones, the draft
unchanged since its base; the test cases hold the rest.

## Slice 6: approve

`readYamlValue(text)` in `importer.yaml` reads a YAML document back as a value with YAML 1.2's core schema, through
snakeyaml-engine-kmp's composer and the core schema's own forms: plain `~`, `null`, `true`, `0o17`, `0x1F`, `-0` (its
sign kept), `1e3`, `.inf` and the rest as the package reads them; quoted and block scalars are text; a mapping's names
are text (a null name the empty text); `<<` is an ordinary name; an alias is the very value its anchor names. A
mapping that gives one name twice (`a` twice, or `0x1` and `1`) is refused with the package's message, `Map keys must
be unique at line L, column C`: a duplicate in book data is a mistake to surface. Tested on
`testing/importer/yaml/forms.yaml` against the reads recorded beside it.

`approveImport(request, rewrite)` in `importer.approve` approves drafts into `<books>/rules/<plugin>/<folder>`: the
drafts found (links left out, in path order), the slugs asked for or all of them, the missing ones told; the manifest
written where there is none (`kind: rules`, `version: 1.0.0`, `sdk: ^1`, `system: <system>@^1`, the `--requires`
plugin, `distribution: private`); a new entry written whole as `[draft]`; one already its draft only recorded; one
that differs with no base (recorded under `import/<plugin>/.approved/<folder>`, or read from `--base`) kept and told;
otherwise merged three ways, the conflicts told, the file rewritten where the merge changed it (told as approved where
the file still held its base, else as merged), and each draft recorded as the next base. `--dry-run` works it all out
and writes nothing. Tested over an invented books tree, `testing/importer/approve/before`, against the tree and
result recorded beside it (`after`, `all.result.json`, `dry.result.json`, and `with-base` for an
older draft given by `--base`).

**The rewrite keeps the file's own text.** Printing the whole file again through the `yaml` package's document model
keeps comments but normalises the rest: its round trip changes 2,870 of the 9,420 rules files (flow collections,
quoting, block scalars, where comments sit). So `rewriteEntry` (`importer.yaml`) writes only the values the merge changed, in place, and leaves every
other character as it was: comments, blank lines, quoting, block text and flow collections. A name taken away goes
with its line, its comment included; a name added goes on a line after the mapping's last, after that line's comment;
a changed value is written again with its name in block style; a list of another length is written again whole. A
change it cannot place in place (inside a flow collection, under an anchor or an alias, a name added after an alias,
or taking away the first name of a list's item) leaves the file as it is, is told as a conflict at its path, and the
draft is not recorded, so the next approve tries again; so is any rewrite that would not read back as the merged
entry. Fixtures: `testing/importer/rewrite/` (comments before names and after values, double and single quotes,
folded and literal blocks, flow collections, lists, an anchor), with each rewrite expected under `expected/`.
A local stress run (not committed) added a name and changed `name` in every one of the 9,420 rules files: 9,068
changed only those lines, 316 also folded a `name` grown past 80 columns, and 3 were refused, each ending in an alias.

**Check-pack after approve.** `approve` (but a dry run) ends by checking the plugins: the installed game's
`dndCheck` (`reroll-app/installed`) over `plugins` and the books folder beside it, each issue it finds broken on the
error stream, `check-pack: N issues`, and exit 1 where there is any. The owner allowed a tool to depend on
`reroll-app/installed`, and on no other composition root (2026-12-20); its issues are the ones the harness's
`checkPack` counts (140 on the books today, the same lines), coverage and manifests staying the harness's.

**The command.** `approve --plugin <id> --kind <folder> (--all | --slugs a,b,c) [--base <draft folder>] [--dry-run]
[--requires <id>] [--books <folder>]` prints its results (`Dry run: nothing written.`, `Approved: n`,
`Not found: …`, `Merged, keeping their hand edits: …`, `Kept as they are, with no earlier draft to merge against (pass
--base): …`, the conflicts and each one's slug and path), then the check-pack line above. No `--kind`, neither `--all`
nor `--slugs`, or a system but D&D prints the usage and exits 2.

## Slice 12: pictures to WebP

`convertBooks(books, codec, log)` in `importer.picture` converts a books folder's PNG and JPEG pictures to WebP and
crops each battle map to the part its fights use: references found in YAML, JSON and Markdown and
resolved against the file's folder and its plugin's root; a picture in two old formats skipped; a battle map a scene
also shows kept whole; the crop the union of its fights' crops (`Crop.union`), each fight's crop measured again from
the union's corner (`Crop.rebased`); a picture past 4096 on a side shrunk to fit, its art index told its new size; a
picture past WebP's 16383 left; maps and faces written at quality 95 with sharp subsampling, the rest at 85; the old
files taken away; then the self-check, which stops on a battle map whose file is not its size or a reference this run
left behind, and gives the references to pictures the books never had.

The encoder is a seam, `PictureCodec` (a picture's size, its pixels, a picture written as WebP). `CwebpCodec` is
libwebp's own `cwebp` and `dwebp` on the PATH (as the books' earlier picture work used), a WebP's size read from its
header; cropping and shrinking are Java2D's (bicubic). The tests use a codec that writes PNG under the WebP name, so
nothing in CI needs `cwebp`. The command is `webp [--books <folder>]`, the folder a flag like the other commands'.

A known gap, kept: a battle map past WebP's limit whose fights crop it is reframed in its YAML though its
picture is not written, so the self-check then stops. The fixture keeps that map uncropped.

Tests: `testing/importer/webp/before` (invented pictures, invented YAML, an art index, Markdown), with
the texts expected after (`after`), the files left (`files.txt`), each WebP's size (`sizes.txt`) and its report.

## Slice 22, first part: extract

`spellTextFromHtml(html)` in `reroll-tools/importer-dnd` turns a saved book page into the plain text spells are split
and drafted from, with its helpers `plainText`, `slugOf` and `isStatBlockTitle`: each 2024 spell block (or a plain
group whose first lines hold a Casting Time) as the spell's name, the block's lines and the lines after it to the next
heading as high, a stat block's title inside the spell not counting as one; then each 2014 spell, headed as a newer
book heads it, its classes gathered from the page's class spell lists (links, lines, or a table of spells and
classes), a ritual told on its Casting Time line, and `2014 rules.` last.

**The command.** `extract --kind <folder> --output <file> (--input <page> | --library <book>) [--books <folder>]`
writes the text and prints `Wrote <file>`; with `--library` it reads the book's page made again from its library
(`libraryHtml`), for a book whose saved page is gone. `--kind` is required though unread. No `--output`,
no `--kind`, or neither `--input` nor a library prints the usage and exits 2; a page that cannot be read prints `Can't
read <file>` and exits 1.

Fixture: `testing/importer/pages/cinder-grimoire.html` (invented spells in a book's markup), its text and the
text read from its library.

The split, and the `split` command, are the second part (below).

## Slice 22, second part: the split

`splitSpells(text)` in `reroll-tools/importer-dnd` (`SpellSplit.kt`) cuts a book's spell text, `extract`'s output, into
its spells, each a `SpellSource`: its name, slug, its text (the name and its lines) and either its `SpellFacts` or the
problem that kept them from being read (`unreadable header`, `missing field: <field>`, `duration can't be represented
yet`). The lines are split at `\r?\n`, trimmed of whitespace at either end, and blank lines and page footers (a number,
`System Reference Document 5.2`) dropped. A spell starts at each line past the first giving its level and school
(`Level 3 Evocation (…`, `Evocation Cantrip (…`), is named by the line before it, and runs to the line before the next
one's name, so two headers in a row leave the first spell no lines and name the second by the first's header. Its
classes run on over the next lines until a bracket closes them; a field's value runs on until the next field begins,
the Duration's never, and a field already read starts nothing; every other line is the description, its spaces run
together. `Component:` is `Components`, and a casting time with the word `ritual` makes a ritual.

`parseDuration(text)` (`SpellDuration.kt`) reads a Duration line as an entry writes its duration, a `Value` because
that is what the draft will hold: `instantaneous`, one round as `{until: yourNextTurnStart}`, a count of rounds,
minutes, hours or days as `{minutes}` (a round a tenth of a minute, multiplied in floating point, so three
rounds are `0.30000000000000004`), with `concentration: true` where it starts so, the line's own words (`{text}`) where
it is special, lasts until dispelled or ends `(see below)`, and null otherwise; the first `one` before a unit is read
as `1`.

**The command.** `split --kind <folder> (--input <file> | --library <book>) [--books <folder>]` prints `Found n
entries.`, `Unreadable: n. Duplicates: n.` and the names, a spell whose slug was met before left out and counted as a
duplicate. It is wired here rather than with slice 23: it needs the split and the dedupe by slug and nothing
of the import kind, the model or the drafts. Slice 23 brings the import source as the seam a rule system fills and
moves the dedupe beside `importSource` then. Refused: no `--kind` or a system but D&D print the usage, exit 2, as
`extract`'s do; a page that cannot be read prints `Can't read <file>`, exit 1. A folder but
`spells` prints `System dnd5.5e can't import "<folder>" yet` and exits 2 before reading anything, as `parse` refuses
a folder with no parser.

**The shortcut is gone.** The classes parser's own spell names (slice 17) are now the split's slugs, so the copy of its
header, footer and name-line rules in `Classes.kt` is removed.

Tests: `SplitSpellsTest` and `SpellDurationTest` read invented spell texts and Duration lines
(`testing/importer/spells/entries.json`, `durations.json`) against the reads recorded beside them (`*.read.json`). The entries cover the branches the mutation pass and a later review found, not every branch: a
review added a capitalised `(See Below)`, a note in brackets after the classes, a no-break space or a tab after a
field's label, no-break spaces around a name and a line separator inside a header. `FixtureCoverageTest` counts them
and checks each is named by a test; `cinder-grimoire.spells.txt` split as recorded
(`pages/cinder-grimoire.split.json`); `SplitCommandTest` the command's counts, its duplicates (one of them a spell that could not
be read, whose slug was met before, so it counts as a duplicate and not as unreadable) and its refusals, against the output
recorded over the same text.

Mutation pass: 45 defects planted in the split, the duration reader, the command and the classes parser's use of the
split; 42 killed. The first run left five alive (a spelled-out `one` inside a word, `(see below)` read anywhere in
the line, a range and components untrimmed, and a field's value never running on, which did not compile as written):
three Duration lines and a spell were added, and all five are killed. The three alive are equivalent: a round as
`1.0 / 10` is the same number; the description's line leaving the field it follows unset changes nothing, since that
field can only be the Duration or none; and classes read to the end where no bracket closes them are never read, since
such a header leaves no fields. Of seven more a review planted after, six are killed by the tests it added; the seventh, a
field's label followed by `: *` in place of `:\s*`, is equivalent, since every value is trimmed of the same spaces
after.

## Slice 23: `draft --encodings`

The import source is the seam a rule system fills, in `importer.draft`, naming no rule system:

- `ImportSource` (a name, a slug, the text as found and the problem that keeps it from being drafted) and
  `ImportKind<S>`: its id prefix, `split`, `validateProvided` (giving `Checked.Passed` with the encoding taken or
  `Checked.Rejected` with each problem), `matchesReference` and `build` (a `Built`: the entry and its notes).
  `ImportSystem` lists its `importKinds` by folder beside its parsers, and its check of an entry is now `refusals`
  (each thing its reader finds wrong, none where it reads it), which `importParsed` and the draft's report both read.
- `splitSource(kind, text)`: the dedupe by slug the `split` command did, moved here; `split` reads it.
- `importSource(SourceRequest)`: each source drafted under `<books>/import/<plugin>/<folder>`, written whole as it is
  made, with a `report.md`, and a `SourceSummary`: a source that cannot be read is told and passed over; a
  draft whose file records the same source hash (a file read as a draft: text hash, a status of the two, notes all
  text) is passed over, so a run stopped part way goes on; the first of the rules' ids ending `:<prefix>/<slug>` lends
  its reviewed entry where the kind says its text matches; an encoding written ahead of time for the slug is
  checked, and one rejected is told in the draft's notes as `mechanics rejected: <problems>`; an entry the system
  refuses is invalid. The model's path, run where no encodings are given, is slice 24's.

D&D's part, in `reroll-tools/importer-dnd`: `SpellImportKind` (idPrefix `spell`, the split of slice 22, and `build`,
which builds a spell: its classes by the rules' ids, mechanics written by hand spread over the book's facts,
a reviewed spell's activation, automation, lasting, granted and rolled, else an encoding's targeting and resolution
under the spell's cost and trigger as `partial`, a spell attack always the caster's, a casting time no fight plays,
a reaction with no trigger the rules know and a spell cast after hitting dropped with a note, and the scaling with
the mechanics it scales, none where they are dropped); `checkProvided`, mechanics written by hand (`{mechanics: …}`, the spell file's thirteen
mechanics keys) or the model's format (`{encoding: …}` or null); `shapeProblems` and `sourceProblems`, the format's
shapes and the numbers, dice, damage types, save and attack its text must write (before a higher-level slot or a
cantrip upgrade); and `refusalsOf`, D&D's reader's flaws in an entry.

**The command.** `draft --plugin <id> --kind spells --input <file> --encodings <file> [--requires <id>]` reads the
`--requires` rules (their ids, and each reviewed spell as its file writes it, `RulesRead.Read.written`), drafts the text and
prints its progress (`\rEntry n of m`) and summary, the report's path under the books folder given.
`--check` checks a book's encodings: one book a run, named by `--plugin`, its encodings
checked as drafting reads them and nothing written (`checkEncodings`): `EXTRA KEY`, `REJECTED`, `INVALID`, `DIFFERS`
(against `<books>/rules/<plugin>/spells/<slug>.yaml`), `DROPPED`, the counts and `ok: …` or `n problems`, exit 1 on a
problem. It reads every spell of the text, a repeated slug among them, and no rules.

How it reads and refuses:

- **Well formed is D&D's reader's to say.** The importer reads the
  spell it would make through `dnd-files` (`refusalsOf`): the book's facts with the mechanics, or with the encoding as an
  action's activation (a slot spent past the cantrips). That is checkPack's structural read of one entry: a reference
  to another entry, such as a summoned creature's id, is checked only by the checkPack `approve` runs. An encoding the
  reader reads is taken (targets kept `within` feet of each other); one the reader refuses is rejected with the
  reader's flaws, and the checks of its own are not run then (dice of `9d9` are rejected with the reader's flaw and
  none of the source checks; an amount with nothing in it is the reader's flaw; `{bonus: {}}` still
  reaches that check). `ProvidedSpellTest` pins both. A key a format does not name is told as
  `Unrecognized key: "x"` or `Unrecognized keys: "a", "b"`, in its order (the inner map's, its refinements, the
  outer map's, then the checks); an encoding that is no map, one neither a map nor null, one with no targeting or
  resolution and mechanics that are no map are told in the importer's own words.
- **The draft is shaped as the first drafts were.** An encoding in the model's format that is taken is read through
  the spell schema drafts were first written against (`OldSpellSchema`, as `parse --kind monsters` reads the rules'
  spells): every default filled and each map in the schema's order, so drafts and the rules files approved from them
  read alike, and the check's comparison with a rules file holds. One that schema refuses, though the reader reads it,
  is kept as written. A reviewed spell is read the same way. Mechanics written by hand are kept as written.
  A key no map of that schema names, one written since (`seen`, `endsWith`, `material`), is no refusal: it is kept as
  written after the keys its map reads, and the rest is read with its defaults, so a cast spell whose rules gained
  `seen` still gets a shape-change's Temporary Hit Points (#384). A key another map names, misplaced, still refuses. A reviewed
  printing it refuses is read by `readPrinting` with each refused part kept as written (see "Spell drafting" below).
  `OldSpellSchema` now fills each default as a value of its own: two empty lists filled in one resolution printed as
  an anchor and an alias (`&a1 []`, `*a1`).
- **An invalid draft is told in the reader's words**, its flaws joined by `; `.
- **The command line.** `draft` without `--encodings` is refused (exit 2) until the model comes (slice 24); an
  encodings file that cannot be read exits 1 (`Can't read <file>`), and one that is no map of slugs exits 1; the
  encodings file is read from any path, as `--input` is; a folder but `spells` exits 2
  (`System dnd5.5e can't import "<folder>" yet`). The usage line names `--encodings` as needed.
  The encodings file is read as JSON (`readJsonValue`), a slug given twice drafted from the one
  written last, in the first one's place; one that is not JSON exits 1 with its path and the reader's message.
- **`--check` needs `--input`** (or `--library`) for the book's spell text.
- **The check** builds with no known class ids (no check reads the classes) and tells no encoding in plain English:
  that is the verifier's, which comes with the model (`--show`, slice 24).

Tests, on the invented spell book `testing/importer/encodings/` (38 spells, 32 encodings, the rules plugin
`fixture` with two classes, four reviewed spells and two feats whose ids end as a spell's and hold a class's name), every expected file recorded: `DraftCommandTest` (each draft and the
report and summary, a second run with one draft's status broken and another's hash changed, a run with nothing to
look at, an invalid spell told in the reader's words, the refusals), `EncodingsCheckTest` (every kind of line, and a
book with none), `ProvidedSpellTest` (how it reads and refuses), `SourceImportTest` (the refusals), and
`FixtureCoverageTest`'s counts of the book, and `ScrollImportTest`, `importSource` in the importer module through a
made-up scroll kind (`ScrollSystem`; its expected drafts, summaries and report recorded over the
same kind, in `testing/importer/scrolls`): a reviewed scroll lent by the first id that names it
though rules after it name one too, an encoding taken and one rejected, an unreadable scroll, a duplicate, a scroll the
reader refuses twice, its flaws joined by `; `, and a second run that makes again a draft with no notes and one whose
notes are not all text. The book's spells cover each branch of the check, the build and the run:
each shape problem and each source problem (an effect on a miss among them), a spell of one round that deals damage, a bonus of the caster's modifier alone, every refinement, a reaction to damage and to a hit and one to neither, a
spell cast after hitting, one of a minute, a ritual, an attack's bonus replaced, a reviewed spell reused with its
lasting and upcast and a text with the same words in other case and punctuation, one whose text differs, one that is text only, one with no activation lending its upcast, an
unreadable spell, a duplicate, a spell with no description, and classes the rules do not hold. Mutation pass: of 64
planted defects 62 killed, eight of them in a second form after the first did not compile; one showed a check that
could never fail, now taken out; the survivor in the check's `DROPPED` line is equivalent, since notes are dropped only
from a spell left as text.

Review follow-up: an encodings file giving a slug twice crashed the command (`readYamlValue` refuses a repeated name)
and one not well formed stopped with a stack trace; both fixed as above, with tests. Ten survivors of the review's own
mutation pass are killed by new cases, each checked by planting it again: resume taking a draft with no notes or notes
not all text (`ScrollImportTest`), the last of the rules' ids lent instead of the first, an invalid draft's flaws joined
by `, `, the leading `1` of a casting time kept (Mind Spark now cast in `1 Action`), a bonus's sign kept in its check (a
penalty of 2 in `ProvidedSpellTest`), a key for the unreadable spell told as an `EXTRA KEY` (`broken-spell` in the
check's encodings), the exit of an encodings file with no encodings by slug, a key unknown outside mechanics told
before one inside them where the reader refuses the mechanics, and `lasting`, `granted` and `rolled` lent only from a
reviewed spell with an activation (Mended Ward now has a `lasting`). With the two new mutants of the fix (the last
name not winning, and the file's path left out of a parse error), 12 planted, 12 killed.

**Checked over the books.** The four books with spell encodings and a spell text (Heroes of Faerûn, the Player's
Handbook, Tasha's, World of Warcraft), each drafted into a shelf of its own over a copy of the books: 500 drafts
(19, 391, 21, 69; 280 of the Handbook's reused from srd52). `--check` over the same four finds World of Warcraft's
one `DIFFERS` (serpent-sting, its rules file not what its encoding builds). `conditions.json` and `new-spells.json` in `books/encodings` have no spell text and were not run.

## Slice 24: the model

`draft` without `--encodings` asks a model for each spell's encoding.

In the importer, naming no rule system:

- `importer.model`: the `ModelClient` port (`ModelRequest`: system prompt, prompt, JSON schema, tokens, temperature,
  seed; `ModelResponse`: text and finish reason), a model that cannot be asked throwing a `ModelFailure`; and its
  adapter, `LlamaClient`, a llama-server's `/v1/chat/completions` asked over HTTP/1.1 (no h2c upgrade asked) with the
  request as `json_schema` response format, strict, any 2xx status a reply, the first choice its answer (no content an empty answer, no reason `unknown`), a server off this
  machine refused unless `allowRemote` (`isLoopbackUrl`: `127.0.0.1`, `localhost` or `[::1]`), one silent for 15
  minutes given up, and a reply refused when it is not JSON or no chat completion (a choice at least, each with a
  reason and a message whose content are text or null, and a count of the tokens taken).
- `importer.draft`: `runJob`, a `ModelJob` (prompts, schema, tokens, the check of an answer as a `Checked` and one
  `JobReview`) asked up to three times from seed 42 at 0.2, each attempt after the first told the last one's problems; an answer cut off, not JSON or rejected has problems, one taken is reviewed where the review
  applies (from the same seed, 250 tokens, temperature 0), its `Verdict` passing it, telling a problem, or unreadable
  (as is a verdict cut off), which is a problem too. `ImportKind.job` gives a source's job; `importSource` asks it for
  each source no reviewed entry lends to when no encodings are given (`SourceRequest.encodings` null), and a source
  whose three attempts failed is told in its notes as `mechanics rejected after 3 attempts: <the last problems>`; a
  model that cannot be asked stops the run.
- `importer.json`: `jsonValue`, an answer read as strict JSON, as `JSON.parse` reads it (kotlinx-serialization-json,
  with what that library does not check held to JSON: each number to JSON's own form, `true`, `false` and `null` in
  lower case only, and no control character written as it is inside a string; a name given twice takes its last value in its first place, as
  `JSON.parse` does), and `jsonLine`, a value on one line as `JSON.stringify` writes
  it.

D&D's part, `spellJob`: the system prompt, examples, review system prompt and review prompt, verbatim (they
hold no book text; the examples are the format's own); the prompt the spell's name, range, duration as one line of
JSON and text; 500 tokens; an answer checked as an encoding written ahead of time in the model's format is
(`checkEncoding`, slice 23: read by `dnd-files`, which refuses a creature type that is none of the rules' fourteen
wherever an entry writes one, #330), the reader's refusals told at their place in the model's format (`encoding.…`, not the probe's
`activation.…`) and dice it refuses that the text does not write told as such dice are (`The dice 1d7 don't appear in
the spell's text.`), then the text and shape checks; mechanics written by hand are not the model's to give); the review, named `mechanics`, applying where the answer encodes something, shows the spell's rules
before any higher-level slot or cantrip upgrade and the encoding in plain English (`describeEncoding`), and counts a
difference only where its quote's words are in the spell's text (a verdict is exactly `{differences: [{quote,
problem}]}`, three at most, else unreadable). The two schemas are committed as data and not rebuilt:
the draft's, `spell-draft-schema.json.gz` (the model's schema as JSON, 7.6 MB, its subschemas inlined, so gzipped: 221 KB; SHA-256 of the JSON `dff04123…c057`), and the verdict's,
`spell-verdict-schema.json`. `SpellJobTest` pins both by the SHA-256 of their JSON (`dff04123…c057` and
`45d9c131…cae0`), recorded byte for byte through `gzip -9 -n`.

`draft --check --show` tells each spell that passed told as its encoding plays (`<slug>
[<automation>] <plain English>`, with ` upcast <json>` and ` cantrip <json>` where set, or `mechanics written by
hand`), and the slugs with no key after the counts.

The command: `--server <url>` (default `http://127.0.0.1:8181`) and `--allow-remote`. A server off this
machine without `--allow-remote` is refused once the rules and encodings are read, even when encodings are given.

How it tells and refuses:

- **A rejected answer's problems carry no path, only its colon.** Every problem is told after `: ` in the retry's
  prompt and the draft's notes, except a key the format does not have inside the encoding, told after its path
  (`encoding: Unrecognized key: "spare"`; a problem carries the path of the part it is about, `Checked.Problem`, which
  `draft --encodings` and `draft --check` leave out, telling only the message);
  where the reader refuses an answer it is told in the reader's words, as in slice 23, each at
  its place in the model's format (`: encoding.…: …`). Dice the
  reader refuses (`1d7`, `99d99`) are told as dice the text does not write, and only the reader's refusals are told
  on that answer; dice the reader refuses that the text does write (a printed `1d7`)
  are told as the reader's refusal. A scaling's dice (`addDice`) stay the reader's refusal.
- **A creature type not the rules' own is the reader's refusal** (#330): `encoding.targeting.creatureTypes.0: must be
  one of "aberration", …`. The importer's own check
  of every `creatureTypes`, added in this slice's review, is gone now that `dnd-files` refuses such a word itself; as
  the reader does, a save's `edges` and a hit's `vs`, which may name a people, are left to the rules, and an
  `exceptTypes` is held to the fourteen too.
- **The review's prompt is made from the answer as checked**, the encoding shaped as slice 23 shapes it.
- **What no import reads is left out**: the job's id, kind, spoiler terms and fallback (always none), a review that
  passes when unreadable, the default review prompt (`REVIEW_SYSTEM`: the import's review names its own), several
  reviews, and the tokens and time each answer took (no import reads them; the eval, slice 13, will).
- **A failure is told, not thrown at the player.** A server off this machine, one that cannot be reached, is silent,
  refuses, or replies with no chat completion is told in a line on the error stream, exit 1. A reply that is no chat
  completion is told without a list of what is missing. A connection refused is told as `llama-server at <url> can't
  be reached: …`.
- **Loopback is read by `java.net.URI`**, so a loopback address spelled otherwise (`127.1`, `[0:0:0:0:0:0:0:1]`),
  is refused.
- **`--check` needs `--encodings`**, exit 2 with the usage, now that `draft` alone is the model's.

Tests: `ModelImportTest` (the made-up scroll kind drafted by a fake model through `importSource`: every branch of the
run, an answer whose review is not JSON then one passed, one cut off, one not JSON and one rejected, one passed for a
scroll the reader refuses, a review with a problem, one cut off and an answer not reviewed; the drafts, summary and
every request sent compared with those recorded over the same answers; and a model that cannot be
asked stopping the run), `LlamaClientTest` (a table of addresses, the request's body as recorded, through a llama-server faked on this machine, the replies read and refused, a timeout rounded to seconds,
a server gone), `JsonValueTest`, `ModelDraftCommandTest` (the invented spell book drafted by the command with a fake
model giving the recorded answers: every draft,
the output and every request, 90, the prompts with the encodings in plain English among them; the server and
`--allow-remote` handed to the client; a server off this machine and a model that cannot be asked, exit 1),
`EncodingWordsTest` (eight invented encodings, every branch of the plain English, recorded), `EncodingsCheckTest`'s `--show` over the book and the clean one, `SpellJobTest` (mechanics written by hand taken ahead of time, never
from a model; dice of a die the rules don't roll and creature types not the rules'
own, told as above; a verdict's quote matched by its words whatever its case and punctuation; the
schemas' hashes), `ProvidedSpellTest` (refusals at their place in the format), and `DraftCommandTest`'s refusals. Mutation pass: of 26 planted
defects 24 killed at once; the two survivors (a review cut off but JSON judged, and a model's answer with mechanics
written by hand taken) are killed now by a review cut off after whole JSON among the scrolls' answers and by
`SpellJobTest`, and a third planted after (a number not in JSON's form read) by `JsonValueTest`: 29 planted, 29 killed.
An independent review then found four defects (a creature type not the rules' own taken, dice the
reader refuses told by the probe's path, literals in another case and raw control characters read as JSON, the schema
pinned by no test), an h2c upgrade asked of the server, and two survivors (a quote matched by its letters in lower
case, a status of 201 refused), each now with a test. The mutation check after: 15 planted (the two survivors, the
HTTP version, four in `jsonValue`'s new checks, the creature type check and six in `toldInFormat`): 13 killed, two
of them only by tests added for them (an escape that never ends, a scaling's refusal left at the probe's path); the
two that survived (dice read from an amount as well as at their own path, and repeated problems dropped) were code no
case needed, and are gone, so a die given twice is told twice.

**Checked over the books** (replay): no recorded model answers exist in the books (`books/import`, `books/audit` and
the save-book skill hold none), so the four books with spell encodings and a spell text (Heroes of Faerûn, the
Player's Handbook, Tasha's, World of Warcraft) were drafted with no encodings, against one fake llama-server on this
machine that answers each spell with its encoding from the book's encodings file (`{encoding: null}` for one written by
hand or none) and passes every review, through the real llama client: 500 drafts (19, 391, 21, 69) and 249 requests
(220 asking for an encoding and 29 reviews).

## Slice 25: the switch-over

A book's import runs on this importer: `./gradlew -q :reroll-tools:importer-dnd:import --args="<command> …"` from
`kotlin/`, paths read from the repository's folder (the task's working folder) and `--books <folder>` naming another
books folder. The design doc's section 11 (`docs/technical-design.md`), the README and both `CLAUDE.md` files name it.
No code changed.

`parse` of tables, lookups, bastions, traps, hazards, poisons and budgets (slice 20) and `world` (slice 11) were
ported after it, as were `glossary` (slice 7) and `eval` (slice 13).

The books skill (`books/.claude/skills/save-book`) is switched, in the books repository at 78c63783: its `SKILL.md`
runs this importer, `fidelity-tools/validate-encodings.sh` runs `draft --encodings <file> --check` (`--show` for each
encoding in plain English), and the two `monster-merge` scripts call the Gradle command.

**Checked over two books** (World of Warcraft and Heroes of Faerûn): the skill's import flow, 74 steps, run through
the Gradle command on a copy of a shelf (the shipped `plugins`, the two books' saved pages, encodings and spell texts,
and their rules with the Player's Handbook's and the world plugins they require): `library`; `parse` of the nine
folders the importer reads, and of feats from the library (`--library`), each with `--requires srd52`; `extract`;
`split`; `draft --encodings`; `draft --encodings --check` and `--check --show`; `draft` with no encodings against one
fake llama-server on this machine (slice 24's); and `approve --all`, dry and not, for each folder. Every `approve`
exits 0: its check of the plugins is the installed game's, which reads today's Player's Handbook with no issue
(`check-pack: 0 issues`).

## Slice 13: eval

`eval` measures how well the model drafts a spell text: the eight spells the rules
encode by hand (`HAND_ENCODED`: Bless, Cure Wounds, Fire Bolt, Fireball, Healing Word, Magic Missile, Sacred Flame and
Shield) and a sample of the others, drawn one at a time from those left by the kernel's seeded dice from the seed
`import-eval` (`sampleOf`), are drafted by the model at `--server` through `importSource`, with no reviewed spell lent
and no encodings, as plugin `srd-eval` under `<output>/verified-drafts`; then `<output>/report.md` gives the counts,
the seconds per drafted spell and the projected hours for every spell (each rounded as JavaScript's `toFixed` rounds,
`fixed`), each spell encoded by hand against the shape of its draft (`SpellShape`: cost, targeting, count, side,
resolution, damage, ability, what a success saves and effects, a field the activation leaves out printed as nothing
and compared as such, a spell not encoded `{"encoded":false}`), and each sampled spell with its text on one line, its
shape, its encoding in plain English (`describeEncoding`) and its notes. The command prints each `Entry n of m` and
the report's path with the seconds taken.

`importSource` takes two more fields: `only`, the sources to draft (the summary's total
and the progress count those), and `drafts`, the folder drafts are written under (the books folder's `import` unless
named). The command line takes its clock, so tests read fixed times.

The command: `eval [--input <file>] [--output <folder>] [--sample <n> | --all] [--requires <id>] [--server <url>
[--allow-remote]]`, with `--output` `out/import-eval` and `--input` `<output>/srd-spells.txt` by default, and `--sample`
25.

The model's per-answer tokens and timings are still left out of `ModelResponse`: the eval reads none of them, only the
drafting's summary and the clock around it.

How it reads and refuses:

- **The rules are read as `draft` reads them**: the `--requires` plugin (`srd52` by default) from the plugins beside
  the books folder and in it; each spell encoded by hand is read through `OldSpellSchema`, as a reviewed spell is.
- **A spell encoded by hand that `OldSpellSchema` refuses is compared as the rules file writes it**
  (`OldSpellSchema.read(spell) ?: valueOf(spell)`), its activation shaped as written; this is `draft`'s convention for an encoding that schema refuses though D&D's reader
  reads it, kept as written.
- **Refusals are told, not thrown.** A spell text that cannot be read exits 1 (`Can't read <file>`), a rules plugin
  with no spell of a slug encoded by hand exits 1 (`[srd52] no spell srd52:spell/<slug> to compare with`), before the
  model is asked, and a model that cannot be asked exits 1 with its failure. A `--sample` that is not a whole number of 0 or more in
  decimal digits (`2.5`, `1e1`, `0x2`, an empty value, `Infinity`, a negative number, NaN) exits 2 with the usage.
- **A draft or a shape missing a part the drafts always hold** (an activation with no targeting or resolution, a damage
  with no amount, a resolution with no effects list, a draft with no entry or no notes list, an entry whose text is not
  text) is read as having none, the text as empty. Any other value a hand edit leaves is
  written as JavaScript writes it in a string (`jsString`): one left out as `undefined`, null as `null`, a
  number as JavaScript prints it, a list's items joined by commas, a map as `[object Object]`; the automation of a
  spell encoded by hand is `none` where it is left out or null, a damage's dice blank where left out or null, and a
  null note blank.

Tests: `EvalCommandTest`, on the invented shelf `testing/importer/eval/` (a rules plugin `srd52` with two
classes and the eight spells encoded by hand, written for the test, and a spell text of twelve spells, a duplicate and
one unreadable), every expected report, output, answer and request recorded
against a llama-server faked on this machine with its clock stubbed: two spells sampled, the default sample (more than
the spells not encoded by hand), and `--all` over the second run's drafts, none asked again, one edited by hand (its
cost and what a success saves left out, its text on two lines, `edited-fireball.yaml`); the spells encoded by hand
cover a match, a different targeting, a draft left as text after three rejected answers with its notes, damage with
no dice, a different save and a spell not in the text; the sampled ones a spell not drafted, one encoded, one text
only and one with notes; the times a tie rounded up, a run that drafted nothing and hours to one place. Also the server
and `--allow-remote` handed to the client, a sample refused, and the refusals above.
Also the spell text read from `--input`, the spells encoded by hand read from the rules named by `--requires` (an
invented plugin id), and `--sample 0` (`none.*`: the spells encoded by hand
only, one spell unreadable overall and none in this run); a draft edited to leave out its automation and its damage's
type made null (`edited-ember-dart.yaml`). `EvalReportTest`: `fixed` against `toFixed` (`0.15` to one place `0.1`,
`1.005` to two `1.00`), `jsString` against JavaScript's string of each kind of value, and a damage with null dice and
no type shaped as `" undefined"`.

Mutation pass: 33 planted (the shape's fields, the comparison's keys and order, the counts, the rounding, the report's
sections, the sample's draw, the selection, no reviewed spell lent, the seed, the default sample, the clock, and
`importSource`'s `only` and counts), one of them in a second form after the first did not compile: 29 killed at once;
the three survivors (a field left out printed as null, the seconds per entry over at least two drafts, the text's line
breaks kept) are killed now by the edited draft and a run timed at 1.5 seconds.

**Checked over the books.** The eval run against one fake llama-server on this machine (slice 24's, answering each
spell with its encoding from the Player's Handbook's encodings file and passing every review), with two texts as the
spell text: the SRD 5.2.1's spells chapter (`sources/srd52/text/07-spells.txt`, 339 spells) and the Player's
Handbook's (391), each with the default sample and with `--all`: 34, 340, 34 and 392 draft files and 33, 343, 33 and
405 requests.

## Slice 10, first part: families, links and the SRD's originals

D&D's readers the world step uses, in `reroll-tools/importer-dnd`, with no reader in main code until that step
(slice 11), so their tests are their readers for now:

- `familyLinks(book, headings, look)`: each of the book's monster families' members and lairs' owners, by entity id.
  A family holds the stat blocks below it that no nearer family holds, or else those its text lists by name, a line
  `Name (all)` naming a family; a lair named for someone (`Name's Lair`) is theirs, a monster before a person; else a
  family's or a monster's it sits under; else the stat blocks below it; narrowed to those that print in-lair numbers
  where any do.
- `linksIndex(headings, links, elsewhere)`: for each section file, the sections of its family, members, lair and
  owners, both ways within the book but not within one file, one way to another book's section (`Elsewhere`).
- `srdOriginals(ids, owners)` and `srdOwners(classes, subclasses)`: the 2024 core books' entries an SRD entry copies,
  behind the class and subclass names the core books' ids carry.

Tested on an invented book (`AshfallBook.kt`) against the output recorded for the same headings.

`skillRows(body)` reads a section's table of skills, as the 2024 books list them: each row a skill by its glossary id
(`animal-handling`), its other cells its text joined by `: `, the header and the rule under it left out; none where a
row is no skill of the rules' or has nothing to say. The skills are the rules' own `Skill` enum, its names dashed and
in lower case: `DndWords` (R5) holds six closed sets but not the skills, and the enum's names are the content's skill
keys, so nothing is redeclared. Locally, over every section of every book's library, Kotlin finds six tables of skills.

## Slice 9: the parsers' kit

D&D's parsers read a page through the kit in `reroll-tools/importer-dnd` (`BookKit.kt`), beside `plainText`, `slugOf`
and `isStatBlockTitle` from `extract`: `headingsIn` (a heading in a table's caption only labels the table, so it is
none), `headingsUnder`, `bodyOf`, `statBlocksIn` (each marking a book uses but the example stat block, and a plain
frame only where it holds a stat block's title, each block closed by depth), `dependsOnCaster` (a creature whose
armour class, hit points or attack are worded after the caster is a companion), `tablesIn`, `captionOf`, `rowsOf`
(header and data cells alike), `blockText` (one line a block, art and its credits left out), `abilitiesIn` (the
abilities named, by their content keys, taken from `DndWords.abilities`, R5), `knownId` and `camelCase`.

Fixture: `testing/importer/pages/hollow-menagerie.html`, with every function's output over it recorded
(`hollow-menagerie.kit.txt`). Locally, the 32 saved pages hold 18,127 headings, 1,559 stat blocks with their
companion flag and 4,377 tables.

## Slices 14 to 16: the monster parser (all but its spells' data)

The monster parser reads through the shapes, reactions, spellcasting and one-off readers, so a monster draft is whole
only once all five are built (about 6,750 lines); each is built and tested on its own first.
Spellcasting reads each spell through the run's content with its defaults (R2) and the rules'
own `doesSomething` and `scaleActivation`, so it waits on R2.

- `Shapes.kt`: a shapechanger's shapes (`shapesIn`), the forms a label is printed for (`formsOnly`) and one
  Shape-Shift action a shape (`shapeShiftActions`), built as the entry's values. Tested on two invented stat blocks
  (Speeds by form, a Multiattack gated to some forms, inline Speeds, a true form's size, a Speed only the true form
  has) and two that name no shapes, against the reads in `testing/importer/shapes.json`.
- `Reactions.kt`: a Reactions entry read into its trigger, targeting and resolution (`reactionOf`), with what it
  leaves out. Its saving throws are read through an `ActionReader`, the seam the monster parser fills with its save reader
  (passed in, so the piece is tested on its own); its result is a `ParsedAction`. `EntryValues.kt` holds the small builders and readers of an entry's values the parsers share.
  Tested on invented entries
  (`testing/importer/reactions/entries.json`) with a fake save reader answering from `saves.json`, every trigger, response clause, save form, split and older form against its `read.json`.
  Mutation pass: 23 of 24 planted defects killed; the survivor (a save at the very start of the response read as a
  lead first) is equivalent, since an empty lead reads nothing.

- One-offs, first part: the riders a failed save or a hit brings (`riderEffects`, `eitherEffects`), the traits
  (`oneOffTrait`, with `NO_COMBAT_ONE_OFF` and `VARIANT`, which the monster parser reads) and the reactions
  (`oneOffReaction`) only one creature or a few have, with the words they share (`OneOffWords.kt`: a damage type, a
  condition, a count, an amount, a turn's edge, a mark). A value placed in several spots
  (the bearer as its own target, one duration shared by two effects) is built once, so a draft refers back
  to it. Tested on invented entries (`testing/importer/oneoffs/riders.json`,
  `traits.json`, `reactions.json`) against the reads recorded beside them. Mutation pass: 22 of 24 killed; of the
  two left, an empty text read for riders is equivalent (it reads none either way), and a minus sign in an amount is
  printed only by the actions the second part reads, whose tests hold it.
- One-offs, second part: the actions and Bonus Actions (`oneOffAction`: moves, a known attack after a Bloodied
  hit, Temporary Hit Points (`boonOf`), going unseen (`invisibleOf`), killing saves (`slayingSave`), the particular
  wordings (`particularAction`), uses taken in order, a roll for one of several effects (`rolledOptions`) and a
  failure of the monster's choice (`chosenOptions`, with `optionsOf`, which the monster parser reads)) and the legendary
  actions (`oneOffLegendary`) only a few creatures have. They read saves and attacks through `Readers`, the general
  save and attack readers the monster parser hands them, and `ParsedAction` now keeps
  all a reader gives (`fields`), since a legendary action's activation carries a reader's thrown ranges and dice with
  Advantage along with its targeting and resolution, and a wound's ranged copy reads the thrown range.
  Tested on
  invented entries (`actions.json`, `legendary.json`) with fake readers answering from `action-saves.json`,
  `action-attacks.json` and `legendary-saves.json`. Mutation pass: of 36 planted
  defects 30 killed (the minus sign of the first part's among them), 5 refused by the compiler (each dropped a check a
  later line needs), and 1 equivalent (numbering a particular reading's later actions: both readings that give
  several name them).

- The general readers: a saving throw (`parseSave`, newer or older, with `parseSaveFrom`, `newerSave`, the
  target's gates by condition, size and creature type, the immunity a success leaves, a second failure, either result
  and a Hit Point maximum drain) and an attack (`parseAttack`, with the save a hit sets off, newer or older), and the
  readers they share: damage and its limits (`DamageReading.kt`: `damageIn`, `limitOn`, `noteLaterDamage`,
  `largestIn`, `withoutSizeLimits`, `sentencesOf`) and the effects a failure or a hit leaves
  (`EffectReading.kt`: `conditionsIn`, `ongoingDamage`, `modifiersIn`, `actionLimitIn`, `nextAttackIn`). They are
  what the monster parser hands the reactions and one-off readers as `Readers`. A condition that lasts as long as another
  takes that one's duration as the very same value, so a draft refers back to it. Tested on
  invented saves and attacks (`testing/importer/readers/`) against the reads recorded beside them. Mutation pass: all 42 planted defects killed.
  - **The empty check.** The flavour the parsers are written in refuses a repetition past a part's least count that
    matches nothing (ECMAScript's RepeatMatcher), and takes another way through the part that matches something, or
    none of it; Java takes the empty repetition, and sets the captures inside it to the empty text where the flavour
    leaves them unset. Java's matcher cannot be made to refuse it, so `JsRegex` now refuses the shape outright: a
    group, a lookaround, a word boundary, an anchor or a back reference that can match nothing, under `?`, `*`, `+` or
    a count that is not exact (`JsRegexEmptyCheckTest`, written failing first). A pattern of that shape must be written
    so its repeated part cannot match nothing. The scan: every one of the 848 patterns of the
    importer, D&D's import code and `yaml`'s writer (slice 0's inventory, with the ones built at run time)
    compiled through the new `JsRegex`: one of them is refused for it (the other refused is one of slice 0's own edge
    cases, `(?=(a))?b`, in no parser), the save's area (`(?:,?[^.]*?)?` before the
    shape, so "a 15-foot cone of sparks or a line" is the line), which the importer writes as `(?:,[^.]*?|[^.]+?)?`. Every
    pattern of the Kotlin importer compiles when its file loads, and the importer's, D&D's importer's and the fidelity
    tools' tests pass with it. A parser ported later
    with such a pattern is refused when its file loads, not read another way. Mutation pass: 14 of 14 killed.
  - **Five more shapes refused** (the review of slices 14 to 16, books `audit/importer-review-14-16.md`, in its history before cc217d6f, compared
    30,000 random patterns with the flavour and found 89 accepted ones read apart): a count of two or more over a part
    that can match nothing (Java does not go back into an earlier empty repetition, so `{0}` and `{1}` alone are
    kept), a back reference to a repeated group or from inside its own group (the flavour clears a repeated group's
    capture at each repetition and reverts one it backtracks out of), a capture inside a negative lookaround (one from
    a failed attempt leaks in Java) or inside any lookbehind (the flavour reads a lookbehind right to left, greedily,
    where Java tries the shortest first), and a `*`, `+` or `{n,}` inside a lookbehind (Java's lookbehind must have a
    bound, and reads some without one apart). Each was the review's short case, written failing first
    (`JsRegexDivergenceTest`). The 848 patterns scanned again: no real one newly refused, only slice 0's own edge cases.

- The stat block itself, the monster parser but its spells' data: `parseMonstersFromHtml(html, plugin, spells)` and the
  block's reader (`MonsterBlocks.kt`: the numbers, abilities and saves, the entries by section, the actions an entry's
  options make with their shared recharge, a swallow, a thrown attack's ranged copy, the shapes a label limits actions
  to, the second pass for a block whose first found no action), with the parts it reads by (`StatBlockParts.kt`:
  counts, ability rows, an entry's label and text, options folded under an entry, the played variant, a choice of
  damage types), the defences and Parry-shaped guards (`Defences.kt`), the traits the game plays (`Traits.kt`) and
  those that are areas (`AreaTraits.kt`), and the legendary and lair actions with teleports (`LegendaryActions.kt`).
  A monster's spells read the run's content and the rules through a seam, `SpellRules`, holding only the three
  things that do: the spell a name names, as the content holds it with its defaults (R2), and the rules' own
  `doesSomething` and `scaleActivation` (R10). Everything else is ported: `SpellBook` makes a spell an action with the
  monster's numbers (`spellAction`: the aside read, a spell cast before the fight or counted in the armour class left
  out, one limited to a kind no creature type names refused, "level N version" cast higher where the spell's data says
  how (more dice, targets or area, or the rules' scaling), the reaction gate, the DC and attack bonus written in, a
  shape limited to some forms, a damage type chosen) and tells an entry with nothing to cast (`nothingToCast`); and
  `Spellcasting.kt` reads the caster's numbers (`casterIn`), the lists and their uses (`spellcastingItems`,
  `spellcastingActions`) and a spell an entry casts (`castItems`, `castActions`). With no `SpellBook` a block's
  Spellcasting is not played. Tested on an invented bestiary
  (`testing/importer/pages/ember-bestiary.html`) and invented casts (`monsters/casts.json`), read from invented
  spells in the content's own shape (`monsters/spell-content.json`), the rules' answers
  to each question asked recorded beside them (`ember-bestiary.rules.json`, `casts.rules.json`) and given back by
  the Kotlin tests' fake rules; each block against its recorded entry (`monsters/ember-bestiary.json`), each entry's
  draft text against the recorded YAML (`ember-bestiary.yaml`, its references back included), each cast against
  `casts.read.json`; and invented traits (`monsters/traits.json`) read as areas and as passives. The spell book's mutation pass: 31 of 32 killed (one in a second form
  after the compiler refused the first), the survivor equivalent (a slot-only or duration step and a flat one both
  call the rules' scaling with the same arguments). Mutation pass: all 69 planted defects killed, six of them in a second form after the
  first was refused by the compiler (a dropped check a later line needs, or a value left unread); the first run left 23
  alive, each a branch the bestiary did not reach, which it now does (an older spellcaster with slots, a spellcaster
  with nothing to cast, heads counted from a trait, a familiar worded after its caster, a numbered line folded into its
  entry, among others).

### The review of slices 14 to 16, fixed

Books `audit/importer-review-14-16.md`, in its history before cc217d6f. Beside the five shapes JsRegex now refuses and the narrowed seam above:

- **A block whose ability scores are not all numbers is left out.** A block whose Dexterity is a dash and that
  prints no Initiative made the parser throw writing the fallback initiative, losing the whole page. Now the block is
  no monster, as one with no armour
  class is, and the page's other monsters read as ever (`MalformedBlocksTest`, `pages/ember-oddities.html` beside its
  reading in `monsters/ember-oddities.json`). No saved page has such a block.
- The reactions reader reads its numbers as the other readers do (`toDouble`), so a number past 2^31 − 1 reads as JavaScript's
  `Number` does instead of throwing.
- A target clause replaced in a save's scope expands `$&`, `` $` ``, `$'` and `$$` as JavaScript's string replace does
  (`replacedOnce`, `ReplacedOnceTest`).
- `jsNumber` reads `Infinity` with its sign and unsigned `0x`, `0b` and `0o` integers as JavaScript's `Number` does
  (`JsNumberTest`).
- `parse monsters` is refused by name, exit 2, saying it needs the run's spells (`ImportCommandLineTest`); `parse` of
  any other kind was refused as not ported yet, until the parse command (below) wired the kinds of slices 17 to 19.
- The test floors count test methods, and most of the parser's tests read many fixture entries in one: a guard
  (`FixtureCoverageTest`) pins each fixture's count, checks each entry has its recorded read, and checks each is named
  by a test that reads it.
- The fixtures are committed data (`testing/importer/oracle/README.md` says what each holds) and are not
  regenerated.

## Slice 18: species, backgrounds and feats

`Origins.kt` in `reroll-tools/importer-dnd`: a page's species (`parseSpeciesFromHtml`, each found by its "X Traits"
heading under a heading that names it, ends with it or holds a heading of its name: its size, a choice of size kept as
the first with the printed line in its text, its creature type, Speed and traits), their traits as features
(`parseSpeciesTraits`, a trait whose whole text is a resistance or a Hit Point increase played, any other as text; the
labels each book prints traits with, bold italic, italic bold, an older book's labelled fields among them, or plain
bold where a section has none of those), its backgrounds (`parseBackgroundsFromHtml`, by their ability scores' label:
the abilities, the feat (a known one where the run's content holds it and the book's own feat does not, an option or
"any Dark Gift" noted), the skills and the tool), its feats (`parseFeatsFromHtml`, by the line under each one's name,
an older book's chapter of feats with no such line as general and its racial feats as racial, with the abilities a
feat raises, `abilityIncreaseOf`), and the feature each feat grants (`parseFeatFeatures`). They read the page through
slice 9's kit. A Hit Point increase's level terms are one value placed once for each point, so the draft refers back to
it. A species printing no number for its Speed has NaN.

Wired to `parse` since (see the parse command below), a background's known feats among the `--requires` plugin's ids. Tested on an invented page (`pages/ember-origins.html`, with invented
known ids in `origins/known-ids.json`) against the recorded reads and each entry's YAML (`origins/*.json`,
`origins/*.yaml`), the fixture guard counting them too. The first mutation pass counted
all 24 planted defects killed, four of them once the page reached a branch it missed (a traits heading that only leads
into another species', an option with no aside, a book's own feat that is also a known one, a chapter of feats that
carry their line); the review's own left two more alive, killed since (see the review of slices 17 and 18).

**Checked over the books.** The Kotlin parsers read the 32 saved pages, with srd52's content ids as
`parse` loads them by default: species 77, their traits 299, backgrounds 79, feats 259 and the features they grant
259, 973 in all.

**A feat's ability increase keeps its listed subset (#384).** An increase offering a few abilities listed after
"by 1" is no increase of any of them, which would play stronger than printed. `abilityIncreaseOf` reads the rest of
that sentence too and keeps
the abilities it names; all six only where it offers one "of your choice", "any one" ability score, or one "in which you
lack saving throw proficiency". A sentence naming no ability and offering none of those writes no `abilityIncrease` and
is noted on the draft ("ability score increase names no ability it can be read as"), never all six. A subset is written
as srd52's feats write one, the abilities' keys in order (`[int, wis, cha]`). The fixture page's feats read as before.
Tested on invented feats (`FeatAbilityIncreaseTest`).

## Slice 17: classes, subclasses and features

In `reroll-tools/importer-dnd`, a page's classes (`parseClassesFromHtml`, `Classes.kt`), each a chapter found by its core
traits' table and its table of levels (`ClassChapters.kt`, a class with a chapter of its own read one heading lower):
its hit die, abilities, saves, weapons with the properties martial ones are limited to, armour, spellcasting ability,
the spells a class with its own chapter lists (the page's own first, then the known ids, the rest noted), and each
level's features by the heading the table links to, its slots (pact slots stored below their level, with a note), its
dice and numbers as scaling, its skill choice and an options list offered as its column grows, a weapon mastery count
the table has no column for taken from the feature's words. Its subclasses (`parseSubclassesFromHtml`,
`Subclasses.kt`): those of a chapter, those a later book prints apart as "Name (Class)" with a casting table of their
own, and the 2014 books' (`OlderClasses.kt`: a handbook's class with its "Class Features", an older book's subclass with
features at three levels or more, read by their first line or their text), each naming its class among the known ids
unless the page holds it. Every feature as its printed text (`parseFeaturesFromHtml`, `ClassFeatures.kt`), with a later
book's optional features and options, each Eldritch Invocation, a 2014 background's feature, and slice 18's species
traits and feat features. A list of options offered at several levels is one value placed at each, so the draft refers
back to it.

- The spell list reads only the slugs of the page's own spells, the name line before each spell's level and school,
  as the spell split gives them (slice 22).
- A named skill is kept only when it is one of the eighteen skills, never a name every script object inherits
  (`constructor`, `toString`, …) (`ClassPageEdgesTest`). No book's line of skills names one.
- A pact slot level that is not a number, a fraction such as `2.5`, or one past 2^32 − 1 is read safely: the parser
  reads every slot level that is no spell
  level (not a whole number, or past the ninth) as having no empty slots below the pact's, and notes each such level
  printed, so it never asks for billions of slots (`ClassPageEdgesTest`). A whole level from 10 up is noted the same way. No saved page prints any of them.
- A class with a chapter of its own whose name holds `(` or `[` still has its spell tables found: the parser matches
  the caption's end
  ("Level 1 Hexweaver Spells", or the same in brackets) as text, and lists that class's spells (`ClassPageEdgesTest`).
  No saved page has such a name.

Wired to `parse` since (see the parse command below), classes and subclasses reading the `--requires` plugin's ids. Tested on four invented pages (`pages/ember-classes.html`, a 2024 book's chapters, one class with
a chapter of its own, subclasses printed apart; `ember-handbook.html`, the 2014 handbook's shapes; `ember-options.html`,
an older book's subclasses and optional features with a species and a feat; `ember-guards.html`, a page with a whole
class that holds the older shapes, which it must not read), each read with invented known ids
(`classes/known-ids.json`) and with none, against the recorded reads and each entry's YAML (`classes/*.json`,
`classes/*.yaml`), the fixture guard counting them too. The first mutation pass counted
86 of 87 planted defects killed, but the review's own 19 left 6 alive (below), so that count overstated the tests.

**Checked over the books.** The Kotlin parsers read the 32 saved pages with srd52's content ids as
`parse` loads them by default: classes 25, subclasses 153 and features 1,899, 2,077 in all.

### The review of slices 17 and 18, fixed

The review on #282 (https://github.com/yonatankarp/re-roll/issues/282#issuecomment-7906152631). Beside the two cases recorded above (pact slot levels, a class's name in
its spell captions):

- A level in a chapter's "Level N: Feature" heading, a subclass's printed apart, and an older book's "Nth level" in a
  feature's text are read as numbers (`toDouble`), so one past 2^31 − 1 reads as JavaScript's `Number` does instead of
  losing the page's classes, subclasses and features; one too long for a number names a repeated feature `…-Infinity`
  (`ClassPageEdgesTest`).
- Shapes no invented page held are read over an invented page with one thing changed, its reads recorded over
  the same edited page (`ClassPageEdgesTest`, `OriginPageEdgesTest`): an older feature's first line giving its level
  before a level its text names, which 15 of Tasha's subclasses depend on; a feature whose whole text is that line; a
  skill line with no colon; a page number between a spell's name and its level; a size line naming one size twice; and
  a species' own heading with another heading of traits after its traits.
- The fixture guard counts a slug as named only by a test that compares the same page and parser.
- Feats are read once (`BookFeat`), and the backgrounds and the features feats grant build on that rather than reading
  back the feats' entries.
- The page's own spell names repeated the spell split's rules, marked as a shortcut; slice 22's second part replaced
  them with the split.

Mutation pass after the fix: the review's 6 survivors and 9 defects planted in the fixed code (the caption's bracket
and spell level, a slot level's whole-number and ninth-level limits and its note, the infinite level's name, the Dark
Gift's category, and a subclass feature's missing level read as another), 14 of 15 killed. The survivor is equivalent:
a feature of a subclass printed apart always has a level, so the level its missing one would read as is never used.

## Slice 19: equipment and magic items

In `reroll-tools/importer-dnd`, a page's equipment (`parseEquipmentFromHtml`, `Equipment.kt`): the first table captioned
Weapons that holds a Mastery column (each row's damage, flat or dice, its properties with a bracket's range or die
noted, its mastery, its category from the group row above it) and the first captioned Armor that holds an Armor Class
column (a shield's bonus, armour's base, Dexterity cap, Strength and Disadvantage on Stealth, any other stealth
requirement noted); the tools under a chapter's Tools (each fourth-level heading) or an older book's Tool Descriptions
(one level down), with their price from the heading and ability and weight from the text; the gear tables by their
caption (a pack its own category, a focus slugged without its usage note, a row linked under a group heading named
after it, every other column kept as a fact in its text, an Adventuring Gear chapter's descriptions by heading); the
gemstone and art object tables priced by their caption; and then the page's magic items (`parseMagicItemsFromHtml`,
`MagicItems.kt`), each found by the category and rarity line under its heading (pictures before it passed over, one
at a time rather than by a repeated pattern, which overflowed the stack on about a thousand of them), its
attunement, its versions by rarity with the "(+N)" bonus where its text says what it applies to, a potion's healing
from its table, and a bonus read only where an item of one rarity prints it once, with no condition. It needs no
run's content: neither parser looks a spell or any other id up.

- **A table is gear only when its caption is one of the ten gear tables.** A table captioned with a name every script
  object inherits (`constructor`, `toString`, `__proto__`, …) gives no gear (`EquipmentPageEdgesTest`). No saved page has such a caption.
- **A weight with a fraction or a bracket after it is read.** Beside "3 lb." and "1/2 lb.", "1½ lb." and "5 lb.
  (full)" are read, so the 2024 PHB's and basic rules' Bolts, Sling Bullets, Entertainer's Pack and Waterskin keep
  their weight: ¼, ½ and ¾ after the pounds are added to them, and a bracket
  after "lb." is passed over (`EquipmentReviewEdgesTest`, `EquipmentPageEdgesTest`). That is 8 entries over the
  saved pages.
- **A bonus listed with others in one sentence gives each.** The parser reads every target listed after "bonus to" (Armor Class, saving throws, spell attack rolls,
  joined by commas and "and"), each still only where its wording appears once in an unconditional sentence, so the
  staff also gets its bonuses to saving throws and spell attacks (`EquipmentReviewEdgesTest`). Dragon Scale Mail's
  sentence, which goes on from its bonus to Armor Class to Advantage on saves against breath, still gives no bonus: the
  list holds only those three targets, so the saves are never read as a bonus, and the sentence names a condition
  (`EquipmentPageEdgesTest`). Each target is still counted on its own, so an item printing its bonus to Armor Class
  in a list and again in another sentence gets none. Over the saved pages this changes only Staff of Power on its 2
  pages, read by both parsers.
- **A thrown weapon reads the range its Thrown property prints.** D&D's equipment reader refuses a thrown weapon with
  no `range`, so without it the 2024 PHB's and basic rules' Dagger, Handaxe, Javelin, Light Hammer, Spear, Dart and
  Trident (14 entries) would never be drafted. A property printed exactly `Thrown (Range N/M)` gives `range: { normal: N,
  long: M }` after the mastery, and is not noted. A thrown property printing no range still gives none (the
  reader refuses it), and any other bracket, an Ammunition weapon's range among them, is still only noted, as the
  reader fills an unprinted ammunition range itself (`EquipmentReviewEdgesTest`, `ParseCommandTest`). In the recorded
  reads of `ember-armoury.html` its Coal Knife holds its range and no note.
- **Armour printing no number for its Armor Class has no base.** The parser leaves `base` out, so the equipment reader refuses
  the entry for a missing base rather than a value that is not a number, and a reviewer fills it in
  (`EquipmentPageEdgesTest`). No saved page has such a row.

Wired to `parse` since (see the parse command below). Of the `--requires` plugins it reads only their light gear (#396,
`RulesLights`): gear named, by its slug, as an item of theirs that writes `sheds` or `kindles` (the book's own first, the
SRD last, the first that writes one) is given each key only where its own text bears it out (`lit` in `Equipment.kt`).
`sheds` needs the Bright Light's feet and shape (a radius, or a cone for `cone: true`), the Dim Light's further feet,
and the hours, printed by the item or, for a `fuel` burner, by the page's item of the fuel's name, which the burner's
text must name; the `fuel` stays the rules' id. `kindles` needs its text to say lighting with it takes a Bonus Action.
Otherwise the key is left out, the weaker. Over the saved pages this adds only the 2024 PHB's Candle, Lamp, both
Lanterns and Torch (`sheds`) and Tinderbox (`kindles`) (`EquipmentLightsTest` on the invented `equipment/ember-lights.html`
beside `ember-lights.rules.yaml`, `ParseCommandTest`). Tested on three invented pages (`pages/ember-armoury.html`, a 2024 book's equipment chapter with a decoy
weapons and armour table, tools, gear, treasure and one magic item; `ember-workshop.html`, an older book's tool
descriptions and gear tables with no weight or description; `ember-hoard.html`, magic items), against the recorded
reads and each entry's YAML (`equipment/*.json`, `equipment/*.yaml`), the fixture
guard counting them too (30, 7 and 22 entries).

**Checked over the books.** The Kotlin parsers read the 32 saved pages: equipment 1,406 entries over 19 pages (551
weapons, armour, tools, gear and treasure, and the 855 magic items it reads with them) and magic items 855 over 18
pages, 2,261 in all (before the review's fixes, which change only the 12 reads the cases above name).

The first mutation pass counted 70 of 71 planted defects killed, but the review's own 64 left 18 alive, 15 of them not
equivalent (below), so that count overstated the tests: most died only by the whole-page YAML test.

### The review of slice 19, fixed

The review on #282 (https://github.com/yonatankarp/re-roll/issues/282#issuecomment-7908557619). Beside the three
cases recorded above (weights with a fraction or a bracket, a list of bonuses, armour with no number):

- The invented pages now hold the shapes the books depend on, their reads recorded over the changed pages: an
  older book's Tool Descriptions at the third level (`ember-workshop.html`), an armour row whose Stealth is "—" and
  whose cells name a "+1", Dexterity and Strength only in passing, an empty weapon row, cost and weight columns named
  with a unit, a group's link in another case, a third-level heading named Adventuring Gear before the chapter, and a
  third-level heading named after a gear row (`ember-armoury.html`), and an item of one rarity whose bonus is "made with it", a
  conditional sentence starting "If", a bonus after a sentence ending "!", a "(+N)" with no space before it and a
  potion with another table before its HP Regained one (`ember-hoard.html`). Each has a test naming it.
- Pictures before an item's line are passed over one at a time (`typeLineAfter`), so two thousand of them no longer
  overflow the stack and lose the page (`EquipmentReviewEdgesTest`); 300,000 random runs of pictures, paragraphs and
  other tags read the same paragraph as a plain pattern does.
- `ClassesPage`, `OriginsPage` and `EquipmentPage` share one fixture reader (`RecordedPages`).

Over the 32 saved pages the Kotlin parsers' reads before and after the fix differ only in the two recorded
cases: the 8 weights, and Staff of Power's bonuses on 2 pages, each read by both parsers.

Mutation pass after the fix: the review's 15 survivors that were not equivalent, and 11 defects planted in the fixed
code (armour's missing base written as NaN, ½ read as nothing, the bracket after a weight refused, a list joined by
commas only, by "and" only or of two at most, and in the pictures' loop: no picture passed, only the first picture's
end tried, the spaces after the heading or a picture's end not skipped, and a paragraph found later than where it should
start), each run over all of `importer-dnd`'s tests. The first pass left one alive, the paragraph found later, killed
since by a heading whose next block is a `<pre>` (`MagicItemsTest`); the second killed all
26, each by a test that names its behaviour as well as the whole-page YAML test.

## Slice 21: companions

In `reroll-tools/importer-dnd`, a page's companions (`parseCompanionsFromHtml`, `Companions.kt`): each stat block the
kit finds (`statBlocksIn`) whose numbers come from whoever brings the creature (`dependsOnCaster`), such as a summoned
spirit or a ranger's beast, and that prints hit points. Its name is its first heading, or in an older block the
paragraph styled as its title, which is then left out of its lines; a block with an empty heading or no name is none.
Each `<p>` after that, whatever its attributes, is a line: the size is the first line's first word, if it is one of the
six sizes, in lower case, and left out otherwise; armour class, hit points and speed are what follows their label ("AC" or "Armor Class",
"HP" or "Hit Points", "Speed" and a space) on the first line holding it, kept as the words printed, "" where there is
none. The abilities are an older block's score divs where it has any (the heading trimmed and in lower case, its score),
else every table row whose first cell is an ability's three letters in any case and whose second is only digits, a
name given twice keeping its first place and its later score. The text is the whole block's (`blockText`). No notes;
the id is `<plugin>:companion/<slug>`. It needs no run's content.

D&D's reader reads the `companions` folder as a kind the rules do not play (`readUnplayed` in `dnd-files`): any entry
with an id is accepted and told whole as not played yet when the game reads it, so every draft is written. The reader
checks nothing else of it; IR1 (#301) is where a companion reader would come.

Wired to `parse`. Tested on one invented page (`pages/ember-kennel.html`: a 2024 book's hounds and spirits, one whose
attack alone is its caster's, one with printed numbers, one with no hit points, one with no name and one with an empty
heading over a title paragraph, a label run into its number, a type line with no size first, rows a companion's table
must pass over, older background and plain frames with score divs and a table, a sidebar and the example block, and the cases the review below added), against
the recorded reads and each entry's YAML (`companions/ember-kennel.companions.json` and `.yaml`), the fixture guard counting its 14 companions (`CompanionsTest`, `FixtureCoverageTest`,
`ParseCommandTest`).

**Checked over the books.** `parse --kind companions` over the 32 saved pages: 44 drafts over 7 pages (phb 15,
tashas-cauldron 16, basic-rules 5, arcana-unleashed 4, eberron-forge-of-the-artificer 2, dmg 1,
ravenloft-horrors-within 1), none invalid.

Mutation pass: 28 defects planted (the title from the paragraph only or the paragraph after an empty heading, the
title paragraph kept in the lines, no hit points, no title or printed numbers taken, the size anywhere in the line,
without a word end, from the last line or in its case, older score names untrimmed or in their case, tables before or
merged with older divs, table names in one case or unanchored, a score unanchored or from the third cell, the first of
two scores kept, a label left on its line or without its space, armour class by AC only, the last line of a label, the
text of the lines only, a monster's id, the size after the numbers, a note on each, and the folder not wired), each run
over all of `importer-dnd`'s tests: all 28 killed, each by a test naming its behaviour as well as the whole-page YAML
and parse tests.

### The review of slice 21, fixed

The review on #282 found the parser correct and the tests weak: 12 of its 18 mutants lived, none changing a book draft
but two that would have (every saved page's paragraphs carry attributes; "summoner" alone names two books'
avatar-of-death). No code changed. `ember-kennel.html` now holds, each recorded and named by a `CompanionsTest`: a companion whose paragraphs carry a `data-content-chunk-id` and a
class (`chunk-lantern`), hit points worded after the summoner alone (`summoner-s-shade`), caster words in capitals and a
speed label in lower case, which is not read (`shouting-spirit`), a second heading and an ability cell holding markup
(`gutter-hound`), a size word starting a later line only (`lantern-swarm`), an older block with two title paragraphs
(`flue-spirit`), one with markup in its title (`bellows-imp`) and one printing it twice (`small-echo`), and two blocks
that are not companions: an attack whose bonus is printed with a minus sign (`ash-archer`) and a heading worded like a
caster's attack (`mirror-shade`). The fixture guard now counts 14 companions.

Mutation pass after the fix: the review's 18 mutants, each run over all of `importer-dnd`'s tests: all 18
killed, the 12 the review left alive (J and K among them, a title paragraph printed twice and a speed label in lower
case) each by a test naming its behaviour as well as the whole-page YAML and parse tests.

Known gaps, kept and left to IR1 (#301): a size printed as a range ("X or smaller") is drafted as X, the
largest size allowed; and the errata pages reprint two companions in a stat block class `statBlocksIn`
does not match, so neither reads them, while their originals are drafted.

## The parse command: classes, origins, equipment, companions and monsters

`parse --plugin <id> --kind <folder> (--input <page> | --library <book>) [--requires <id>] [--books <folder>]` writes
the drafts D&D's parser for the folder reads from a book's page (`importParsed`) and prints
`Written: n`, `Invalid: <slugs>` (or `none`), `Duplicates: n` and `Abilities not automated: n`. The folders
it reads, `DndImportSystem`'s parsers: `classes`, `subclasses`, `features`, `species`, `backgrounds`, `feats`,
`equipment`, whose drafts hold the page's magic items too (D&D's reader has no folder of magic items
apart and reads them as equipment), `companions`, the seven folders of slice 20 (`tables`,
`lookups`, `bastions`, `traps`, `hazards`, `poisons`, `budgets`) and `monsters`, whose spells are read from
the rules (below, "Parse monsters"). `DndImportSystem` is now made with the ids the book can
name, read before the page: the `--requires` plugin (`srd52` by default) and every plugin it requires, out of
`plugins` and the books folder beside it, through `RulesRead.of` (IR2, `dnd-files`). Those two roots are always under
the `--books` folder's parent; `RE_ROLL_ROOTS`, which the game reads, is not read, as `approve`'s check does not read it
either. Each id is written as its file writes it (`srd52:spell/fireball`), and they are ranked as D&D ranks its plugins, then by id. Classes, subclasses and backgrounds read them.

Refused: no `--plugin`, no `--kind`, a `--plugin` that is not lower-case letters, digits and dashes, a `--requires`
that is no plugin id, a system but D&D, or neither `--input` nor a library print the usage and exit 2; any other folder with no parser (`curses`, …) prints `System dnd5.5e can't
parse "<folder>" yet`, exit 2. Rules that cannot be chosen (a plugin missing, a cycle, …) or read (an entry its reader
refuses) print each finding or issue on a line of the error stream and exit 1, writing nothing. A finding is told as
the game tells it (`RulesRead.Unchosen.issues`, content-yaml's `Selection.Refused.issues`, #299): a required plugin that is not installed as `[id]
missing plugin "id"`, one whose folder the scan could not read by what the scan found wrong with it (its manifest's
issues), and one installed twice by the scan's finding on its copies; the whole refusal in the game's order (what
following the requirements met, then what the scan found wrong with the plugins that load, then the rest), where the
importer once told each finding in turn by its own copy of that wording. A page that cannot be read prints `Can't read
<file>`, and a library that cannot be read `Can't read the library <folder>`, exit 1.

Also:

- Where the rules cannot be loaded the command tells each reason on a line and exits 1, and it refuses a folder with no
  parser with exit 2 before it reads the rules or the page, as it refuses other wrong arguments.
- A plugin id with a dot (`a.book`) prints the usage, as `library`'s does.
- A `--requires` that is no plugin id prints the usage and exits 2, as the other wrong arguments do.
- A library that cannot be read is told on a line, exit 1.
- Which drafts are written follows `DndImportSystem.accepts`, D&D's reader (slice 4).

Tests (`ParseCommandTest`): each wired folder through the command over the invented pages, beside a rules plugin made
for the test that holds the classes, spells and feats `classes/known-ids.json` and `origins/known-ids.json` name: the
drafts written are the recorded entries that D&D's reader takes, each printed as recorded, and the summary
counts them; classes (`ember-classes`), subclasses (`ember-options`), features (`ember-handbook`), species, backgrounds
and feats (`ember-origins`), equipment (`ember-armoury`), magic items read with equipment (`ember-hoard`) and companions (`ember-kennel`). Beside
them: a thrown weapon drafted with its range, rules read from a plugin in the books folder, a feat the book and the SRD
both hold named as the book's when the book's id sorts after `srd52` (so the rank, not the id, decides), and a library
parsed into drafts that match the page's. The refusals: rules not installed, a required plugin whose manifest cannot
be read and one installed twice (each told as the game tells it), rules that cannot be read, a `--requires` that is no
id, the usage cases, a page and a library that cannot be read; a folder with no parser in
`ImportCommandLineTest`.

## Parse monsters: the spells of the rules

`parse --kind monsters` is wired: `DndImportSystem` takes, beside the ids, the `SpellRules` a monster's spells are read
through (`null` plays no Spellcasting), and the command hands it `RulesSpells` over
the `--requires` rules.

- **The lookup** (`RulesSpells.spell`): the ids `RulesRead` lists (ranked as D&D ranks its
  plugins, then by id, an id another entry replaces left out), those of kind `spell` whose name is the slug of the name
  asked (`slugOf`), in that order; each printing as its file writes it, read through the spell schema (below); of
  those, the first with an `activation` set (an `activation: null` written is none),
  else the first; none, null. An entry of another kind by the name is no spell.
- **The defaults** (`OldSpellSchema`): each printing is read through the spell schema drafts were first written
  against, so a spell's activation comes to the monster with every default its file leaves out (`onHit: []`, `damage: []`, a DC's `base: 0`,
  `repeatSave: false`, …) and each map's keys in the schema's order. That schema is kept
  as data (`importer-dnd`'s resource `spell-schema.json`, 2,052 nodes: strict
  objects, arrays, unions, with a discriminating key or tried in order, optional, default, literal, enum, string,
  number, boolean, unknown, and the checks min and max length, greater and less than, inclusive or not, a safe integer
  and a pattern); `OldSpellSchema` reads a printing through it: a default filled where the
  key is missing, a key the object does not name refused, an optional key missing left out, a discriminated union
  reading only the option its key names, any other the first option that reads, a number refused unless finite, and a
  pattern read in JavaScript's flavour (`JsRegex`), so `$` is the end of the text, never before a last line break (a
  class id with a line break after it is refused); a pattern with flags fails the read loudly, since none of the
  schema's has any. The two refinements written as code (one on creature types, one the exhaustion check that a
  change gives either levels or a clear) are not data and not checked; the rules' reader has already read the spell.
- **The spell's file as written** (`RulesRead.Read.written`, #299): `SpellEntry` holds the played `Spell`, not the
  activation the spell book works on, so each spell is asked of the rules' read as its file writes it, a twin filled
  from the entry it plays as. The importer once read the plugins a second time for it (`writtenEntries`, a
  `shortcut:` now gone); over `monster-manual`, `monsters-of-the-multiverse` and `spelljammer-creatures` `parse --kind
  monsters` writes the same drafts and output through `RulesRead` as through that second read. `WrittenEntriesTest`'s
  five went with it (`dnd-files`' own tests of `written` cover them); `ParseCommandTest` and `DraftCommandTest` gained
  one each, rules that cannot be chosen told whole by `parse` and by `draft`. Mutation pass on the switch: 4 planted, 4
  killed (2 by the new tests).
- **The rules' answers**: `doesSomething` and `scaleActivation` are IR10's, in `dnd-files`, over the value turned into
  the content's YAML value and back (`YamlValues.kt`).

- **A printing `OldSpellSchema` refuses is kept as its file writes it.** Today's content, which D&D's reader takes,
  may hold what the frozen schema refuses (a key or a value added since): dropping it would lose a spell the game
  plays. Its own defaults then come from D&D's reader when the draft is read. No srd52 spell is refused by
  `OldSpellSchema` today.

Fixes to the monster parser (slices 14 to 16), found by the review of `parse --kind monsters`, where the book wins
(`SpellListFidelityTest`, on invented stat blocks over invented spells
read through `RulesSpells` with the rules' own answers):

- **(a) A spell list's lines printed after the paragraph's closing tag are read.** A page can close the Spellcasting
  list's paragraph after its first line and print "2/Day Each: …" and "1/Day Each: …" loose before the next heading.
  Read by paragraphs only, those tiers would be lost. A loose run starting with a `<strong>` label right after a
  `</p>`, up to the next block tag, is read as a paragraph of its own (`looseLinesWrapped`).
- **(b) A listed spell left out is told.** A spell the rules hold but play none of (no activation), or whose
  resolution does nothing in a fight, vanished with no note. It is now told among the notes, so the "Abilities not
  automated" count holds it: "no combat use: X" when the rules mark the spell `outOfCombat`, else "not automated: X".
  It is told only where the entry casts some other spell; an entry that casts none is already told whole by its
  reader ("no combat use: Spellcasting", or the option's name), so nothing is counted twice. A name the rules hold no
  spell for, a reaction spell listed where an action casts it, and a spell cast before the fight stay unnoted
  (a name read from prose can be no spell at all).
- **(c) A cantrip grows with the caster level a stat block prints.** "A 9th-level spellcaster" casts Ray of Frost at
  2d8, not 1d8: where the block prints the caster's level, a cantrip with a `cantrip.perTier` step is grown by the
  rules' `scaleActivation` once for each tier the rules' `CantripTier` gives that level (5, 11, 17). A block that
  prints no level casts the cantrip as written.

Tests of the fixes: `RulesSpellsTest` 17 (a null activation passed over for a later printing; an optional key written
null, a list written as one word, each refused and kept as written; a value the schema takes as anything kept within a
printing it reads; a class id with a line break after it refused), `WrittenEntriesTest` 5 (a twin kept filled from the
spell it plays as, a folder of a kind not played passed over, rules that cannot be chosen, a spell file the reader
refuses, a spell id with no entry as written), `SpellListFidelityTest` 3, and `ParseCommandTest`'s bestiary over rules
and an srd that both print Fire Bolt, cast as the rules print it. The bestiary's expected notes carry (b)'s one note
(the ember adept's Create or Destroy Water). importer-dnd: 320 tests.

Mutation pass (`<scratchpad>/fixpm/mut/run.py`): 23 defects, 22 killed: the review's survivors W2 (twins not kept), C2
(ids ranked backwards), O14, O15, O17, Y2 and Y5, and each new piece (the null activation, Java's `$`, each of the
guard's three refusals, the loose lines, the notes never told, always told, or always told from a cast, each word of the
notes, the cantrip not grown, the level not read, one tier only). One left alive: a pattern's flags ignored, since no
pattern of the schema has any and the tests cannot change the schema's data. The review's other survivors (O4, O16,
C3) were not part of this fix.

**Books check after the fixes** (`<scratchpad>/fixpm/`, today's srd52 in a real folder, against the review's drafts
over the same srd52 spells): 1,240 of the 1,514 drafts identical; 274 differ, on 15 pages, every one by (a), (b) or
(c). 269 differ only by (b)'s notes (529 in all, 458 "no combat use" and 71 "not automated": Mage Hand, Prestidigitation,
Plane Shift, Thaumaturgy, Teleport, Alter Self, Animate Dead, …). `arcana-unleashed:monster/baelnorn` differs by (a): three spells cast from its 2/Day and 1/Day tiers, its text
holding those lines, and (b)'s notes for the rest. Four `curse-of-strahd-rules` casters differ by (c), only in the
dice, beside (b)'s notes: `strahd-von-zarovich`'s Ray of Frost 2d8 at 9th level, `ezmerelda-d-avenir`'s Fire Bolt
2d10 at 7th, and `baba-lysaga`'s Acid Splash 3d6 and Fire Bolt 3d10 and `madam-eva`'s Sacred Flame 3d8 at 16th. Every
other summary line is identical on every page.

- **(d) A spell the rules mark for outside a fight is an action marked for one.** The rules mark a spell for outside a fight on the spell (`outOfCombat: castingTime` or
  `utility`) or on its activation (`activation.outOfCombat: scene` or `true`). Such a spell is still the monster's
  action, with `activation.outOfCombat` written: the activation's own mark where it has one,
  else `scene` (after its cost) for the spell's mark. D&D's reader tells a marked action not played, so fights do not
  change, and the data stays for scenes between fights (the rules session's ruling, D43, re-roll #312). A spell taken
  on a trigger is unmarked: the reader keeps such a spell only as a Reaction its trigger answers in a fight (Feather
  Fall's `utility` beside its falling trigger). No note tells a marked action, as the books' rules data carries none;
  a marked spell left out (no activation, or doing nothing in a fight) is told "no combat use: X", and an entry whose
  casts all are such spells "no combat use" whole. `SpellBook.marked` writes the mark; `outOfCombat` reads both marks
  for the notes.

Tests of (d): `SpellListFidelityTest` 3 (a list casting a spell marked on its activation, `true`, and one marked on the
spell, both actions, marked `true` and `scene` after their cost, with no note; a cast of only an activation-marked spell
an action with no note; a Reaction casting, on their triggers, a spell marked on the spell and one marked on its
activation, both unmarked), and the recorded fixtures read with (d) applied in the tests (`markedForScene`):
the invented Light (`outOfCombat: utility`) is the ember knight's and the "lists with uses per day and slots" cast's
action with `outOfCombat: scene`. importer-dnd: 323 tests. Mutation pass (`<scratchpad>/ooc2/mut.py`): 10 defects, 10
killed (either mark ignored, always `scene`, a trigger keeping the mark, the mark after the resolution, an activation's
own mark kept on a triggered spell, the marked spell dropped as before, a left-out marked spell told "not automated",
`nothingToCast` reading no mark, no mark at all).

**Books check of (d)** (`<scratchpad>/ooc2/`, `parse --kind monsters` over the 32 saved pages, the srd52 copy of the
first books check of (d) in a real folder). Against the books' rules data (re-roll-books d93690a4): every one of its 157
marked actions (154 `scene`, 3 `true`) is drafted identical, mark and key order included; the 5 Feather Fall reactions
(`monster-manual`'s `githzerai-monk`, `githzerai-psion`, `githzerai-zerth` and `aarakocra-aeromancer`,
`eberron-forge-of-the-artificer`'s `lyrandar-scion`) are not drafted, as D&D's `doesSomething` counts no `slowFall`
effect as acting, so the spell is left out, told "no combat use" (the first three) or its Reactions entry "not
automated" whole (the other two). The drafts hold 455 more marked actions the books' data does
not: 334 in 149 monsters it encodes without them (Detect Magic 81, Detect Thoughts 50, Scrying 26, Minor Illusion 26,
...), and 121 in 47 drafts with no rules file. Against the parser before (d) (`<scratchpad>/ooc/base`): 1,400 of 1,514
drafts identical; 114 differ, by 134 actions that gain `outOfCombat: scene` and nothing else (Minor Illusion 51, Major
Image 36, Disguise Self 32, Project Image 7, Silent Image 4, Seeming 3, Imprisonment 1), and 24 notes "not automated: X"
now "no combat use: X" (Animate Dead, Create Undead, Awaken and one Spellcasting entry, marked on their activations and
doing nothing in a fight). Against the first (d), 280 drafts regain its 612 actions and its notes.

Tests: `RulesSpellsTest` (12) over invented printings (`monsters/printings.content.json`, beside the lookups recorded
in `printings.json`): the printing with an activation read with its defaults in the
schema's order, a name finding its spell by slug, the first of two with an activation, the first of two with none, a
name no spell has, a feat by the name, a level past the ninth kept as written, the schema's edges taken (a cost of the list, the ninth level), and refused for
one flaw each (an item no option takes, a word no literal is, a number past any count, a level between two, a class by
no id, a name that is a number, a flag written as a word), one refused before a later printing, and the rules' answers
to every question recorded for the bestiary and the casts. `ParseCommandTest`: the bestiary (`ember-bestiary`) drafted
over a rules plugin holding the invented spells (all but the one D&D's reader refuses, which no monster casts), every
draft the recorded YAML, and again over rules that require a world plugin. The old refusal test is gone.

Mutation pass (`<scratchpad>/parsemon/mut/`, `mutants.py`, `run.py`): 30 defects, each run over all of `importer-dnd`'s
tests. The first run left 13 alive; the tests above (the edges, the refusals, the feat, the world) killed 9, two were
removed with the code they mutated (`writtenEntries` keeps every entry, by id, the last read, since a spell is only
asked for by a spell's id and no id is read twice). 26 of 30 killed; 4 equivalent: an array's item read as nothing
(an item present never reads as nothing), a non-discriminated union tried last option first and a discriminated union
tried in order (no value in this schema reads under two options with different results, checked over every union), and the entries read for every folder, not only monsters (slower only).

## Slice 7: the glossary

`importer.glossary` in `reroll-tools/importer` builds the glossary index, which book's entity explains each of a rule
system's terms and the library section it describes. It names no rule system: the system's id, its terms, its books (best first) and its glossary folders are
arguments.

- `glossaryEntities(rules, books, folders)` reads each book's rules plugin under `rules`, each folder named, each
  `.yaml` file in it (an entry or a list of them): an entry whose `id` is text, its file as `<folder>/<name>`, its
  library headings the texts its `library` lists (anything else there left out, a `library` that is no list read as
  none). Files are read by `readYamlValue` (slice 6).
- `buildGlossary(system, terms, books, entities)` takes each term from the first of its own books, or else of the
  books given, whose `<book>:<entity>` has a library heading; that heading's section (`<book>/<section>#…`) is the
  term's file, `<section>.md`, and a first heading that names none leaves the term missing, the later books not tried.
  Of two entities with one id the later read is kept; a term id given twice keeps its first place and its last
  value, as a JavaScript object does, and the terms are listed in such an object's order (ids that are array indexes
  first).
- `writeGlossary(books, system, terms, books, folders)` reads the given books and those a term names for itself,
  writes `library/glossary.json` (`glossaryJson`, `JSON.stringify` with two spaces and a line break after) and gives
  the summary line (`glossarySummary`: `glossary: N terms from <books>; none for <ids or ->`).

**A folder's files in name order.** A folder's files are read in name order, so which of two files giving one id wins
is the same on every machine. No book gives an id twice within a folder.

**The `glossary` command.** `import glossary [--books <folder>]` in `importer-dnd` is `writeGlossary(books, "dnd5.5e",
<terms>, <books>, <folders>)` over D&D's typed glossary in `dnd-files` (IR4 in #301): `GLOSSARY_TERMS`, each term's id,
entity and own books (its words are the game's, not the glossary's), `GLOSSARY_BOOKS` (`phb`, `dmg`, `basic-rules`,
`srd52`) and the ten folders of `GLOSSARY_KINDS`, in their order. It prints the summary line and exits 0. It takes no
option but `--books`.

Fixture: `testing/importer/glossary` (`before/rules`, a made-up shelf of five books; `terms.json`, invented terms
covering each branch: a term's own books, an empty, unlisted or mixed library, a heading with no section, no book or no
slash, a section in a subfolder, a heading with no anchor, two entities with one id, a folder and a book left out,
`.yml` and `.md` files and empty or comment-only files skipped, a null and a text item in a list, an id that is no text,
an index-like term id, a term id given twice), with the file and the summary line expected. The command's fixture,
`command/before/rules`, is a made-up shelf under D&D's book ids: a term from each of the four books, a condition two of
them explain, a creature type from the book its term names, a skill whose first book's entity lists no heading taken
from a later book, a heading with no section, a spell's folder and a book the terms do not name left out; its
`glossary.json` and `summary.txt` are what the command is expected to write over it.

**Checked over the books.** With the command wired, over a copy of the shelf: `glossary.json` with 115 terms from
`phb` and `monster-manual`, none missing, the same as the shelf's own, exit 0. A wider run read the glossary folders of
every book that has any (7 books, 473 files) with D&D's 115 terms, a term for each of the 220 entity ids found there
and one with its own books, the shelf reversed: 336 terms, none missing.

Mutation pass: all 22 planted defects killed (the library check, a term's own books, which of two ids is kept, the
section pattern's two counts, the object order, a library that is no list, `.yml` files, the term books' scan, the
summary's books and its `-`, a lone entry, the books' order, the entity's file, the missing list, the folders read,
the name order, `.md`, the first heading, the file's key order and its last line break). The command's wiring: the
control survived and all 13 planted defects were killed (a term's own books dropped, its entity given as its id, a
term left out, the terms reversed, another system id, the books reversed, a book left out, the folders' kinds read for
their names, a folder left out, the summary told on the error stream or with no line break, exit 1, and the command
still refused); the books reversed survived until the fixture gained the condition two books explain.

## Book wording out of the parsers' patterns

No change to what any book reads as. Some of the monster parsers'
patterns (one-off traits and actions, reactions, legendary actions, riders, defences, area traits, boons, slaying
saves, the older classes' title) and a few of their comments spelled out a book's sentence word for word. Each is cut
down to the game terms, numbers and structure it keys on, with the wording between them a free span (`[^.]*?`, `[^.]+`)
under the same captures and anchors; the comments tell the shape in made-up words.

Checked over every book in `books` with a saved page or library (32 pages, 33 libraries): `library`, `extract`, `parse`
of all nine kinds from each page and from each library, and `split` of each of the 10 spell texts, 659 steps a side on a copy of the
shelf, before and after: every exit code, message and file written byte-identical (21,882 files, manifests equal).

The fixtures that had to repeat those sentences (`oneoffs/`, `reactions/entries.json`, `monsters/traits.json`,
`readers/attacks.json`, `pages/ember-bestiary.html`, `shapes.json`'s inputs) are rewritten in made-up words that still
read the same, and a few book names in them (a feat, two spells, three monster traits) are made-up ones. Every Kotlin
read is unchanged but the renamed names and the rewritten text echoed in `monsters/ember-bestiary.*` and `shapes.json`.
Where an expected read was recorded keyed on the book's words, the expected value stays the Kotlin read. `shapes.json` and `monsters/printings.json` hold the same
made-up inputs (the made-up spell, the fixture's form labels, the ashwolf's rewritten sentence and an attack bonus
that no book prints with that label).

## Several rules plugins required (#387)

A book's manifest can require several rules plugins (a book of monsters that casts spells only the Player's Handbook
prints, beside the SRD; a book of spells whose classes include one only an add-on book holds). `parse`, `draft` and
`approve` take `--requires` as a comma-separated list, as `approve`'s `--slugs` is (`--requires srd52,phb`); one id
alone reads as before. `parse` and `draft` read each plugin named through `RulesRead.of`, with all it requires
(`RequiredRules`), and first the plugin being imported (`--plugin`), named or not: its own monsters and classes are read
where `--requires` leaves it out, its ids ranked first, ahead of every plugin named. Named too, it is read once; not
installed yet, before its first import, it reads nothing and tells nothing. The rest are ranked as D&D ranks plugins
(`precedence`: the Player's Handbook, the Monster Manual and the Dungeon Master's Guide first, every other book alike,
the SRD last), then in the order named, each plugin's in its own rank, an id met again left where first met; each entry
as written comes from the first plugin read that holds it. So `srd52,phb` resolves as the game does: a class, spell or
feat looked up among the ids is the Player's Handbook's where both hold it, and of two books ranked alike the first
named's. A monster's spell is the first printing with an activation in that order, or the first where none has one
(`RulesSpells`, unchanged), so a better-ranked printing without an activation gives way to a lower one with one. An SRD
monster that printing names (`monster:`, as a creature it raises) is named as the one monster of its slug the other
plugins read hold (the book's own, or one it requires through its manifest or `--requires`; a plugin not required is
never read), where its name is the SRD's but for case and punctuation and the CR its text prints is no higher, or, where
either prints no CR (the SRD's monsters print none), where the two have the same AC, HP and six abilities, the same
printed creature. Otherwise the SRD's, the weaker, is kept, and where another plugin holds one of that slug `parse`
tells why on a line of its own (two share the name, the name differs, the CR is higher, or one prints none and their AC,
HP or abilities differ), exit 0. Any other monster id is left as written. What the plugins that cannot be read find is
told once each, in the order named (a broken requirement two of them share told once), exit 1; an item that is no plugin
id, or a plugin named twice, prints the usage, exit 2, for `approve` too, which writes each plugin named into a manifest
it writes, in order. `eval` still takes one plugin, the one its spells encoded by hand are compared with.

So a spell or class only another required book holds is drafted, a monster's raised creature names the book's own
monster where it holds one, and a spell's class only the book holds is kept. Tests:
`ParseCommandTest` (a monster's spells only the second plugin named holds; a spell and a feat the SRD named first and
the book named after both hold, the book's; a feat two books ranked alike hold, the first named's; plugins not installed
told in order; a shared broken requirement told once; an item that is no id or a plugin twice; an SRD creature a
monster's spell raises is the book's own monster of that name and CR, and kept beside a plugin the book does not
require; the book's own rules named too read once to the same drafts, and their broken requirement told once; a book
with no rules of its own yet drafted as before, telling nothing), `DraftCommandTest` (a spell's class only the second
plugin named holds; a spell's class only the book's own rules hold, named in `--requires` or not; one the book's own
rules and the Player's Handbook both hold, the book's own), `RulesSpellsTest` (an SRD monster a spell names is another
plugin's at a lower or the same CR; kept and told where two share the name, the CR is higher or the name differs; with
no CR, the other's where AC, HP and abilities are the same, kept and told where HP differs; a monster not the SRD's left
as written), `ApproveCommandTest` (the manifest's requires in order, a bad list refused writing nothing), `ApproveTest`
(the manifest's requires in order). The single-plugin tests are unchanged.

## Slice 20: tables, lookups, Bastions, traps, hazards, poisons and budgets

In `reroll-tools/importer-dnd`, one file a parser, each reading a page with the kit (slice 9) and what `TableKit.kt`
shares: the page's title (`book` where it has none), a table's cells as plain text, a slug kept unique within the page
(`market`, `market-2`; an empty one `table`), the heading before a table, a line's labelled value and the DCs printed.
None needs the run's content. Every id is `<plugin>:<kind>/<slug>`.

- `parseTablesFromHtml` (`RollTables.kt`): each table whose first heading is a die (`d6`, `2d6`, `d100`, `d%`, spaces
  left out) and whose rows cover every result once from the dice's count to their top (`parseRollTable`, which tells
  why a table is none: a ragged row, a row with no roll, no rows, a gap or overlap, short of the die's top). A short row
  with no roll at the foot is a footnote; `00` on a d100 is 100; a range's dashes are any of `–—−-`. A table short of
  its top followed by one with the same heading row is joined to it, as a long table printed in halves. Named by its
  caption, else the heading before it, else `Table`; an unnamed column `Column N`; its source the title and that
  heading.
- `parseLookupsFromHtml` (`Lookups.kt`): a table looked up by its first column, where that column's heading is one of
  the keys books print (`CR`, `Theme`, `Check Total`, `Monster Size`, …, in any case), `Level` beside an XP column,
  `Item` beside `Attune?` or `Evolved Item`, `Name` beside `Represents`, a die in a spanning label over the key, or a
  die heading over a table that is no roll table (an open end such as "2 or lower"). A spanning label (`— … —`) puts
  the headings on the next row: the key's too where the label row leaves the key's cell empty or labels it. Rows of
  another length or with no key are left out; a table with no column or no row is none. The rows at its foot that
  open with a footnote's mark (`*`, `†`, `‡`, `§`) are drafted into `footnotes` as printed, each with its mark, several
  in one row each on its own, and the cells keep theirs; a library's cell keeps the star a note opens with, even before
  emphasis. Not drafted: the notes of a table this parser leaves out (no key it knows, or a roll table), and those a
  book prints as paragraphs after the table, as Xanathar's does; the books' files hold
  most of them by hand, and 8 are held in no file: dmg 3, basic-rules 2, phb 1, eberron 1 and xanathars-guide 1 (#276).
- `parseBastionsFromHtml` (`Bastions.kt`): the facilities a chapter whose title holds "Bastion" describes under level-3
  headings the Special Facilities table lists, with its level (a number only), prerequisite (not None, a dash or
  nothing) and order; a facility printed alone, its first line `Level N Bastion Facility` and its labelled lines
  giving its facts; then each level-4 heading under Event Descriptions, as an event.
- `parseTrapsFromHtml` and `parseHazardsFromHtml` (`Dangers.kt`): a heading whose first line is `Nuisance|Deadly
  Trap|Hazard (<levels>)`, with lines after it: its severity, its level bands (each range, or one number; where the line
  names two dangers, each band with its own severity), its trigger and duration, the rows of its `Levels` table
  (taken out of its text; another table, as one of effects, stays), and its DCs.
- `parsePoisonsFromHtml` (`Poisons.kt`): a heading `<name> (<price> GP)` whose first line is `Contact|Ingested|Inhaled|
  Injury Poison`, with lines after it: its price without commas, its delivery, its first DC.
- `parseBudgetsFromHtml` (`Budgets.kt`): a table captioned `XP Budget per Character`, its rows of four whole numbers
  after its first row headed level and low (an empty cell is 0).

D&D's reader reads all seven folders as kinds the rules do not play (`readUnplayed`), so every draft is written.

Wired to `parse`. Tested on two invented pages (`pages/ember-tables.html`: tables rolled on, looked up and budgets;
`pages/ember-dangers.html`: Bastions, traps, hazards and poisons; `pages/ember-untitled.html`, a page with no title), every parser over each, against the recorded reads
(`testing/importer/tables/`): `RollTablesTest`, `LookupsTest`, `BastionsTest`, `DangersTest`,
`PoisonsTest`, `BudgetsTest`, and each folder through the command in `ParseCommandTest`.

The validator's review (28 planted defects, 209 fuzzed pages, all seven parsers) found four defects that survived
for want of a case (a die heading in capitals, a page with no title, a heading
under an event, a listed facility whose first line is its level line), and the pages now hold each.

**Checked over the books.** Each of the seven parsers over the 32 saved pages, the page's name as the plugin: 224
reads, 1,217 entries (810 tables, 261 lookups, 75 Bastion entries, 16 traps, 21 hazards, 32 poisons, 2 budgets).

The rest of slices 9 and 10 is done: the kit and the skills reader landed with R5 (above), and what is left of them,
the family links' and the SRD originals' reader in main code, is the world step's (slice 11).

## Slice 8: the rulings index

`importer.rulings` in `reroll-tools/importer` finds what each Sage Advice answer or erratum rules on and builds the
reader's index of rulings beside each section they rule on. It names no rule system:
D&D's rules terms, glossary kinds, lower-case kinds and words come from the caller as `RulesTerms`. It reads library
coverage through `content-yaml`'s `Entity`, `EntityIndex` (its `match`), `Verdict`, `Heading`, `slug` and `singular`,
now a dependency of the importer (`api`). Its caller is the world step (slice 11).

- `mentions(index, text, edition, terms)`: the entities of an edition a question names: a run of capitalized words up
  to six (joiners inside), any words before a kind word (`spell`, `feat`, `weapon`, …), lower-case words that are a
  whole name, one lower-case spell of five letters or more after a word that introduces one, one lower-case word of a
  kind the glossary says books print that way (or a term the glossary's `words` list). A possessive ends a name; one
  capitalized word before another, or a sentence's first word, names nothing alone; a rules term's name names the
  term's entity, unless the next word says otherwise; a thing itself wins over its variants. Lore, tables, lookups,
  budgets, Bastion orders and rulings are no subjects. Every pattern goes through `JsRegex`.
- `subjectsOf(verdicts, at, edition, index, bookOf, terms)`: an erratum, under a top heading `bookOf` reads as a
  `TopHeading.Book`, rules on its entry in that book (`index.match`, by name, never a ruling or another book's entry; a
  rules term's erratum on its glossary entity, other lore only where nothing else has its name); under one the library
  lacks (`Unheld`) on nothing; a question (`NotABook`) on its linked section's class, subclass, feat, species or
  background and on what it mentions.
- `rulingIndex(rulings, verdicts, same)`: for each ruling book, the sections (`<book>/<file>`) linked to what its
  `Ruling`s are about, or to a copy `same` gives, never the ruling books' own; rulings in reading order, sections
  sorted; `rulingsJson` writes one book's `rulings.json` as `JSON.stringify` with two spaces and a line break after, the
  entries the game's `RulingRef`.

Section keys are sorted in code-unit order, the same as a locale's for the lower-case ASCII book ids and file names
a library has (a `shortcut:` comment marks it).

Two cases the books reach neither of:

- A word after a name that is a built-in member of a JavaScript object (`constructor`, `__proto__`) names no kind, so
  the name reads as with no word after it: `MentionsTest`'s case expects the read of the same question without the
  word.
- An edition's term names are read on each call, so a read with no kinds never takes the names of an earlier read with
  every lore kind as terms. The empty set's read is recorded on an index of its own (`fresh` in `cases.json`), and the
  Kotlin test expects it after a read with no kinds on the shared index.

Made public in `content-yaml` for it: `EntityIndex.bySlug` (the entities each key names) and `WORLD_KINDS`.

Tests: `MentionsTest` (21), `SubjectsOfTest` (10), `RulingIndexTest` (4) over invented entities, questions and headings
(`testing/importer/rulings/cases.json`, cases for each branch), expected values recorded
(`recorded.json`), the index compared as the files written, byte for byte.

**Checked over the books.** Over the Kotlin coverage (`dndCoverage`) of `plugins` and `books`: 1,073 ruling
entities, 473 of which rule on something, and both `rulings.json` files (`sage-advice-2014`, 193 sections;
`sage-advice-errata`, 513).

Mutation pass: all 38 planted defects killed, 12 of them only once the cases gained what they lacked (an item before
`weapon`, the cue `for`, a six-word name, lower-case words ending in a joiner or in the plural, a capitalized name of
other lore, a listed word of no term, a name that starts with `+`, two words parted by a no-break space, a question
under a feat's section, other lore's erratum outside the glossary's kinds, two subjects in one section). The others:
each subject kind left out, the hints and term hints, the cue length, the first word, the possessive's reach, the
clause marks, the term checks, the edition of the glossary names, the heading depth, the section kinds, the erratum's
book, ruling and label, the unheld book, the own books, the copies, the reading order and the sections' order.

The validator's review ran its own 38 mutants, 30 killed. The 8 left were closed with
new invented cases, each recorded, failing with its mutant and passing reverted: `of` dropped from
the joiners (other lore with `of` in its capitalized name), the possessive check inside a run dropped (a possessive
before a capitalized word), the rules-term filter after a word that allows terms dropped (a weapon property outside
the glossary's kinds before `weapon`), the `trait` hint (a name of a species and a spell before `trait`), the
one-lower-case-word check without `kinds == null` (a cued lower-case spell with the lower-case kinds set), the
erratum's lore-name check (other lore found by another name), the subjects' `distinct` (a question in a class's
section naming the class) and the erratum's two matches swapped (a spell and other lore of one name). Test names
that claimed more than their cases now have the cases or say less.

## Slice 11: the world step

`import world [--books <folder>]`, the last of #282's importer to be built. It reads the plugins and libraries of `plugins` and the books folder, as the glossary command reads its
roots: the books folder named and `plugins` beside it. With no shipped rules there (`plugins/rules/srd52`) it writes
nothing, says so and exits 1, as its indexes would silently lack every link to them (#276).

- `importer.world` in `reroll-tools/importer`, naming no rule system: `draftWorld(book, source, verdicts, taken, more,
  world)`, a `WorldDraft` (its file and `WorldEntry`) for each heading coverage says is missing an entity of a world
  kind or of the system's text kinds (`more`, id kind to folder), or linked only to another book's: its name the
  heading's (a text kind's label, price or `Variant:` left out), its id that name's slug with its marks taken off
  (`untitled` when nothing is left, a ruling's cut at a word near 60 letters, an area's after its place's, numbered past
  a file taken), its text its own and its structural parts' (`#` headings kept), and its place, pantheon and faction
  above it; an area with no place is `homeless`. `isLore(folder)`: every world kind but rulings. Lore goes in the
  `world` plugin, the rest in the book's.
- `writeWorld(books, warn)` in `importer-dnd`, the command's D&D wiring: D&D's coverage (`dndCoverage`), each book's
  title from its `index.json`, its rulings' top headings read as a book by title (an alias for the 2014 Player's
  Handbook, Sage Advice none), the in-Lair stat blocks, the SRD's copies (`srdOwners` over its classes and subclasses),
  each book's drafts (a heading linked to another edition's entity left out as a reprint), family links and the
  coverage file's `members`, a family whose name another family of the edition owns skipped and listed as that one,
  each book's `links.json` (another book's sections one way), `kinds.json` (`SHOWN_KINDS`), a new world plugin where
  lore needs one, the drafts written (`members`, `owners`, a ruling's `about` from `subjectsOf` with D&D's terms), the
  skills of the fullest table of skills not written before, each ruling book's `rulings.json`, and the summary line.
  The text kinds it drafts (the glossary's, monster families and lairs, the environment's, downtime's and options') have
  no grouped list on the Kotlin side, so `importer-dnd` owns them (`WORLD_TEXT_KINDS`).
- Made public in `content-yaml` for it: `CoverageReport.Book.members`, the coverage file's members by family.

**The manifest edited in place.** Making a world plugin, the command edits the book's manifest as text, every line it
does not add kept byte for byte. A block list gains `- plugin: <world>` and `version: ^1` after its last item, at its
items' own indent (comments, blank lines and quoting such as `version: '1.0.0'` and `sdk: "^1"` kept); a one-line flow
list, `requires: []` among them, gains `{ plugin: <world>, version: ^1 }` on its line, a comment after it kept. The
edited text is read back, and must hold the manifest's values with the
world added; where it does not, or the list is laid out so the edit cannot place the world (a flow list over several
lines, a list with no item on a line of its own), the manifest is written again from its values: valid, its layout
lost. A `shortcut:` comment marks that fallback. In layouts no book's manifest has: a block list at no indent or at four, a
comment at the margin between its items, CRLF lines, a missing final newline, a tight flow item (`{plugin: x}`) and
spaces after `requires:` are left as written; a several-line flow list is written as a block list; and a list under a
quoted name (`"requires": []`) has the manifest written from its values. Pinned by `WorldManifestTest`, over the 25
manifest layouts of the second review, none written invalid. Of 12 defects
planted in the edit, 10 killed; a check the read-back made needless was removed, and one is equivalent (an item's
indent taken from the list's last `-` line, not its first, which differ only in a manifest the game refuses).

**A required plugin the game refuses.** Where a rules plugin's manifest is refused (say `version: one`) and another
book requires it, coverage, the one `checkPack` reads, still reads the refused plugin's entities, so the command links
those headings to them (the fixture's `ashen` counts 10 missing entities), drafts no family the refused plugin holds
(no `gloom-hounds` family in `brine`), and writes the `about:` naming its entities and the `links.json` to its
sections. No book's manifest is refused (`checkPack` passes).

**A rules manifest with no `requires`.** The command appends `requires:` with the world plugin at the manifest's end, the rest kept byte for byte. Pinned by
`WorldCommandTest`'s manifest that requires nothing.

**A manifest the game refuses.** A rules plugin is one the game's own manifest reader (`scanPlugins`, the one
`checkPack` reads) accepts: a manifest with an unknown key or no `distribution` is no
plugin, its book told `no rules plugin for its N entities` and nothing written for it.

**A title that is no text.** A book's `index.json` title that is not text (`"title": 5`) is written as it stands as
the entries' `source` (`source: 5`), and read as naming no book for errata.

Tests: `DraftWorldTest` (3: cases of each branch, a long and an empty ruling's name and a name of exactly 61
letters among them) over `testing/importer/world/drafts/cases.json`, expected as recorded
(`recorded.json`); `WorldCommandTest` (11) over `testing/importer/world/command/before/content` (a books folder), an
invented shelf of ten books, one behaviour a test over the same recorded tree: lore into a world plugin that exists and
into four made, each manifest edited (a block list with comments and quoting, `requires: []` and a flow list with an
item); rulings (a book's questions, errata of a book by its title and by its alias and an unheld book) and
`rulings.json`; families with members by their stat blocks, their list or the coverage file (a book not required left
out), a family another book owns skipped, one with none told, and lairs by name and under a family narrowed to the
in-lair stat blocks; `links.json`, an entity's first own heading of two named; `kinds.json`; the skills of the later of
two tables of one size, a smaller after it, one written before kept, a text past 80 columns unfolded; the other text
kinds; nothing else written (a heading linked to the 2014 edition's place skipped as a reprint; a manifest with an
unknown key and one with no `distribution`, both no plugin; a title that is a number, and one that is null, read
as the book's id); the warnings and summary; and
a second run over what the first left, `Wrote nothing`. The tree and lines are recorded over the same shelf, run
twice. `WorldManifestTest` (13): each manifest layout above against its recorded output.

**Checked over the books.** The command over a fresh copy of the main
checkout's `plugins` and `books`, run twice: the first run wrote 3 entries (`Wrote rule-terms 2,
environmental-effects 1`), the second rewrote 35 indexes (13 `links.json`, 20 `kinds.json`, 2 `rulings.json`,
sage-advice-errata's among them, identically) and said `Wrote nothing`; no warnings, exit 0 each time.

Mutation pass: 40 of 44 planted defects killed, 9 of them only once the fixtures gained what they lacked (a ruling's
name between 61 and 70 letters, and one cut where a dash falls at the 61st, a labelled heading of a world kind, a
coverage member of a book not required, a lair narrowed to its in-lair stat block, a family listing another book's
stat block placed in a third book, a family another book drafted, an erratum under the 2014 Player's Handbook's alias,
a lair named for a monster outside any family, a skill's text past 80 columns). The others: the place and pantheon
search, the numbering past a file taken, lore's owner, a label left out of a text kind only, the placed kinds,
rulings out of lore, a part's text, the marks, another book's linked lore, the skip and its remapping, the kept skill,
the coverage members, the summary's kinds, the rules-plugin check, Sage Advice, an empty `about`, a world made only
once, the warnings, the draft's own id in the links, the manifest's list, the world's distribution and version, another
book's link, the shown kinds, the text kinds, the people a lair is named for, the drafts' folding and the titles'
quotes. The reprint skip was not among the killed: no fixture had a reprint until the validator's review. The 4
survivors cannot change what is written: the place search going on at depth 1 (no heading is shallower), a skipped
family's heading cleared in the links index (its id is in no link once remapped), another book's section asked for an
entity of this book (one this book places is found first), and a stat block named in another book's family list (the
links are narrowed to the books seen anyway).

Validator's review: it judged every test by name and planted 32 defects of its own, 25 killed; of the 7 that lived, 5
were closed by the cases above (the cut at exactly 61 letters, two skills tables of one size, the summary `Wrote
nothing`, the first of an entity's own headings, the reprint skip), each now killed and passing reverted, and 2 are
equivalent (the place search past depth 1, and the family skip's `other != entry.id`). The findings' own defects were
planted too, all 11 killed: the five above, the refused manifest left in, a non-text title read as none, and the
manifest edit's flow list, block list's last item and indentation.

## Spell text: table cells, a chapter's end, a last sentence, the next turn's end (#384)

Four parse gaps in `spellTextFromHtml` (`SpellText.kt`, `PageParts.kt`) and `parseDuration` (`SpellDuration.kt`),
each found by the books replay with `draft --no-own-reuse` (#384), now closed. Fixtures and expected text are invented;
the expected reads are written by hand from print and from srd52's rules.

- **A table's cells keep a space between them.** A row's cells printed with nothing between them ran together
  (`1–2Dawn`, and a saved page made again from a library always prints them so). Each cell now ends with a space before
  the row's text is run together, so cells printed with spaces between read as before. Both the 2024 and 2014 spell paths.
- **A chapter's last spell stops at the chapter's end.** A 2024 spell ran on to the next heading as high as its title,
  so where the next chapter opens with prose and lower headings, its text joined the spell. It now also stops where the
  innermost part of the page (`body`, `section`, `article`, `main`, `aside`, `div`) opened before the heading ahead of
  its title and still open at its block closes. The heading ahead is used, not the title, so a part holding only a
  spell's own heading and block is no chapter. A part never closed runs to the page's end, and a close that matches no
  part open is passed over. 2014 spells, with no block, are unchanged.
- **A last sentence after a list or a table is kept.** Only paragraphs, list items and table rows were read, so words
  left loose right after a closing `</ul>`, `</ol>` or `</table>` were dropped. This is the shape taken for phb Antimagic
  Field's lost last sentence, which no fixture here can confirm (the coordinator question on #384). They are now a line of their own. Only spaces there
  give nothing. Both paths.
- **"Until the end of your next turn" lasts to that turn's end.** "1 round" was always `yourNextTurnStart`. Where the
  spell's description says something lasts "until the end of your next turn" (any case), it is `yourNextTurnEnd`, as
  srd52 encodes Teleportation Circle. "Before the end of your next turn" stays at the start (srd52's Guiding Bolt). A
  Duration line saying "Until the end of your next turn" or "Until the start of your next turn" lasts to that turn's end
  or start; it read nothing before. No other line changed: every other phrase drafts no longer than printed ("up to N"
  as N, a special or dispelled duration as its words).

Tests: `SpellPageShapesTest` (one invented page per gap: `tallow-almanac.html`, `wax-chapters.html`,
`ember-litany.html`; and every fixture page from before, read as it was, `spells/page-texts.json`), `SplitSpellsTest`
(a single round to the next turn's end only where the description keeps it open so, in capitals too, not before it, and
not for a longer duration; a Duration line naming the next turn's start or end), `SpellDurationTest` unchanged.

## A re-import changes no file it need not (#384)

Two fixes, each found re-importing every book over a copy of the committed books.

- **One `world` run leaves what two would.** The entries a run writes are coverage the next run reads: a heading that
  was another book's entity is now this book's own, so the next run drops it from the ruling books' `rulings.json` and
  writes links it could not before. Left for the next run, they would make every run after one that wrote
  anything rewrite other books' indexes, so where a pass writes entries, `writeWorld` now passes again, writing the
  indexes from them, and tells the second pass's warnings (what a later run would tell) and the first pass's summary.
  A second pass that still writes entries is told as a warning. Over the test shelf one run now leaves dusk's
  `links.json`, which once took a second run, so the tests read `world/command/second`.
- **A `draft` run that writes nothing keeps its `report.md`.** A run over drafts all made from the same text wrote the
  report again as `Written this run: 0`, its lines gone. A run that writes no draft now leaves the report of the run
  that made them, so over unchanged text it changes no file; a report that is gone is written. A source newly
  unparsed or invalid while every other is already done is told only in the summary (a `shortcut:`).

What a re-import still changes, and why it should: `parse` hashes the whole page it reads, so a draft's `sourceHash`
moves whenever the page does, a library's page made again by `libraryHtml` among them (the captions of cb68c15b);
`parse` leaves the drafts of entries it no longer finds, so a re-import clears each `import/<plugin>/<folder>` first;
and a draft whose rules or `--requires` changed is drafted from them.

Tests: `WorldCommandTest`'s one run against two, the shelf copied in reverse order; `ScrollImportTest`'s run again
over its own drafts, every file byte for byte, and a report gone written again.

## Spell drafting: told-only status, weapon attacks, printings written since the schema (#384)

- **A draft whose mechanics tell only is `textOnly`.** A reviewed spell (or mechanics written by hand) lending nothing
  but `automation`, `outOfCombat` or `material` plays nothing, so its draft is `textOnly`; the entry still copies those
  keys, equal to its rules file. A `scene`, `companion` or any activation keeps it `encoded`. `Built.status` carries
  the kind's word, else the entry's automation decides as before.
- **An attack made with a weapon is no spell attack.** An encoding in the model's format whose attack the text makes
  with a weapon ("a melee attack with it", "one attack with the weapon") is rejected, so the spell stays text only, as
  the reviewed Booming Blade and Green-Flame Blade play nothing (their `weaponAttack` effect is told).
- **A printing written since `OldSpellSchema` still gets its defaults.** `OldSpellSchema.readPrinting` reads a
  rules printing the schema refuses again with each refused value, list item or field kept as written; an
  undiscriminated union's options stay strict, as the one that reads is the one meant. Chain Lightning's targets kept
  within some feet, Slow's and Mass Cure Wounds' creatures chosen in an area, Sleep's exhaustion edge and Ceremony's one
  shape no longer leave the rest unfilled. Encodings in the model's format still use `read`, kept as written.

Tests: `ReviewedSpellDraftTest`, `ProvidedSpellTest`, `RulesSpellsTest` (the refused printings now keep only the flaw
as written).

## A heading that states several entries (#276)

Coverage links a heading to every entry its links name, the first of them the one it is told as (`Verdict.Linked`'s
`entity`, then its `others`). Each use here takes what it asks:

- **All of them:** the rulings beside a section (`rulingIndex`); what a question in a section rules on, every class,
  subclass, feat, species or background the section states (`subjectsOf`); a family's members and a lair's owners
  (`familyLinks`); another book's stat blocks, for the families listing them; and the kinds a section is shown as
  (`kinds.json`).
- **The one told as first, else any other:** the section a link leads to, in the book (`linksIndex`) or another's
  (`sectionOf`), and the heading a family or a lair is read from, so a passing mention never stands for an entry's own
  section. Of several headings told as one family or lair, the first that holds any stat blocks: a history or lair
  actions printed under a heading of their own never empty it.
- **`draftWorld`:** a place, pantheon or faction a heading states beside another entry holds what is below it. A heading
  told as another book's lore is drafted unless the book's own entry of that kind is linked beside it. Another
  edition's entries are references wherever they stand in the list. A draft stands for the entry the heading was told
  as, not for those beside it. A skipped family's heading is no longer cleared for the links index: its id is in no
  link once remapped, and an entry stated beside it is found the same way on the next run.

Tests: `RulingIndexTest`, `SubjectsOfTest`, `DraftWorldTest`, `FamilyLinksTest`, `LinksIndexTest`, `WorldCommandTest`,
and `LookupsTest` for a lookup's footnotes.

## Next

- Every step of #282's importer runs in Kotlin.
