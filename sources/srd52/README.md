# SRD 5.2.1 source text

The text of the System Reference Document 5.2.1, kept so a checker can compare `plugins/rules/srd52` with the
rules it encodes, and so the importer can write the book library the game ships from it
(`./gradlew -q :reroll-tools:importer-dnd:import --args="srd"` from the repository root writes `plugins/rules/srd52/library`).
It lives here rather than inside `plugins/rules/` because that folder ships in the desktop installer and its loader
rejects `.txt` files and folders without a `plugin.yaml`. Nothing in the game reads it.

## Source

|             |                                                                         |
| ----------- | ----------------------------------------------------------------------- |
| Document    | System Reference Document 5.2.1, English, 364 pages                     |
| Page        | https://www.dndbeyond.com/srd                                           |
| PDF         | https://media.dndbeyond.com/compendium-images/srd/5.2/SRD_CC_v5.2.1.pdf |
| PDF size    | 6,031,375 bytes, served with Last-Modified 1 May 2025                   |
| PDF SHA-256 | `8974902d109d6e63672d7c490bde9ccf052410503d9cfa768237154fbc5e3d87`      |
| Fetched     | 14 December 2026                                                        |
| Licence     | CC BY 4.0, as stated on the PDF's Legal Information page                |

The PDF itself is not committed, since the repository has no Git LFS. Download it from the URL above and check its
hash. The earlier SRD 5.2 PDF, which `docs/technical-design.md` links, is at
https://media.dndbeyond.com/compendium-images/srd/5.2/SRD_CC_v5.2.pdf (361 pages, SHA-256
`cf18e1f88a360646940b6fada63fd1bd04c1c02581ca668a9115c2f4577bf8aa`). Against it, 5.2.1 adds the Running a
Monster pages (255 to 257, which moves every later page on by three) and the category and rarity lines that 5.2
left off about a dozen magic items, such as the Cape of the Mountebank and the Potion of Heroism. Most of the
other differences are page numbers and line breaks; the rest has not been compared line by line.

## Attribution

This work includes material from the System Reference Document 5.2.1 (“SRD 5.2.1”) by Wizards of the Coast LLC,
available at https://www.dndbeyond.com/srd. The SRD 5.2.1 is licensed under the Creative Commons Attribution 4.0
International License, available at https://creativecommons.org/licenses/by/4.0/legalcode.

Changes: the text was extracted from the PDF with `pdftotext` and split into one file per chapter. Layout, tables
and art are lost. The same notice is in `THIRD_PARTY_NOTICES.md`.

## Files

`text/` holds one file per chapter, cut at the page where the chapter starts:

| File                          | PDF pages  |
| ----------------------------- | ---------- |
| `00-legal-and-contents.txt`   | 1 to 4     |
| `01-playing-the-game.txt`     | 5 to 18    |
| `02-character-creation.txt`   | 19 to 27   |
| `03-classes.txt`              | 28 to 82   |
| `04-character-origins.txt`    | 83 to 86   |
| `05-feats.txt`                | 87 to 88   |
| `06-equipment.txt`            | 89 to 103  |
| `07-spells.txt`               | 104 to 175 |
| `08-rules-glossary.txt`       | 176 to 191 |
| `09-gameplay-toolbox.txt`     | 192 to 203 |
| `10-magic-items.txt`          | 204 to 253 |
| `11-monsters-and-animals.txt` | 254 to 364 |

Each page starts with a `=== page N ===` line, and N is also the number printed on the page. Pages 5 onward give the
left column and then the right, so a stat block or spell reads top to bottom. Pages 1 to 4 keep pdftotext's layout
mode, because the contents run in three columns.

## Finding an entry

A spell or stat block starts at a line holding only its name, exactly as `name:` spells it in srd52. For a spell
the next non-blank line is its level and school (`Level 3 Evocation (Sorcerer, Wizard)`, or `Evocation Cantrip (...)`); for a
monster it is its size, type and alignment (`Large Aberration, Lawful Evil`). Look the name up in
`07-spells.txt` or `11-monsters-and-animals.txt`, take the line that is followed by that pattern, and read until
the next such heading. Every one of srd52's 339 spells and 329 stat blocks matches exactly one heading this way.
Spell names also appear in the class spell lists and the contents, but those lines are never followed by a level or
size line. Magic items work the same way in `10-magic-items.txt`, with the category and rarity line
(`Wondrous Item, Rare`) after the name.

The text is raw. Before comparing it with srd52's `text:` fields, join wrapped lines with spaces and rejoin words
broken across a line end (`pro-` then `vided`). Curly quotes and the minus sign (`−`) are kept as printed.

A table or heading that spans the whole page is cut down the middle and appears as two halves. On pages 9, 28, 47,
50, 62, 65, 77, 85, 91, 101, 192 and 210 a word also crosses the gutter and is split; the weapon table on page 91
is the worst. Check those against the PDF.

## Regenerating

With poppler's `pdftotext` installed, run `sources/srd52/extract.sh path/to/SRD_CC_v5.2.1.pdf`. It checks the
PDF's hash and rewrites `text/`.

## Where srd52's text came from

srd52 names SRD 5.2 in its `plugin.yaml` attribution and in the commits that filled it out (#222, 18 and 19
November 2026), and nothing in its history or docs names the Basic Rules or Free Rules as a source; the one
mention of the free rules (e455dd5e) uses them only to confirm two spell lists. Its wording matches the SRD: the
spells carry the SRD's names without the wizards' names (Acid Arrow, Floating Disk, Hideous Laughter, Tiny Hut,
Arcane Hand), every spell and stat block name is found verbatim here, and spot checks of older entries such as the
Fighter's Indomitable and Tactical Master match word for word. The exact version is less clear. The labels say 5.2
and the technical design links the 5.2 PDF, but by November 2026 dndbeyond.com/srd served only 5.2.1, and the
magic items imported in abee6739 gave rarities for the items that 5.2 printed without them, which points to 5.2.1.
One slip: the adult and ancient black dragons in `monsters/srd.yaml` name an action Melf's Acid Arrow, which the
SRD never prints (it says Acid Arrow); the name came in with the import itself (2619600d). `equipment/magic-items.yaml` has been empty
since 0f58e4f2, which deleted the 228 items abee6739 added, so srd52 ships no SRD magic items today.
