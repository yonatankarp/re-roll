# Security review: Kotlin UI: rulings beside a section, chapter title pages, shortcuts named beside controls

| | |
|---|---|
| Ticket | `t-mxx2pl66-a34c` |
| Rounds | 1 |

## Round 1: passed

2026-12-21 19:09:29 UTC · strong (high), opus

Security-wise, this change is safe to ship. Both paths the general reviewer pointed to are contained. SeenChaptersFile always writes one fixed file next to the saves (`saves.resolveSibling("seen-chapters")`), and run and chapter ids only go into that file's text, never into a file path. FolderRulingsSource normalises each path from rulings.json and refuses any that leaves its book's folder. It also has no production caller yet: only its own tests and RulingsService refer to it. Chapter picture paths built from an art index go through PicturePath.parse, which rejects `..`, `.`, empty parts, backslashes and colons. The BotProgramTest change only removes JVM option variables from a test's child process.

### Trigger

- kotlin/reroll-app/headless/src/jvmTest/kotlin/com/yonatankarp/reroll/headless/BotProgramTest.kt: +        // Java notes these on the error stream ("Picked up ..."): a sandbox or IDE that sets them would fail the test.
- kotlin/docs/classes/reroll-adapters/input/ui-compose/ui.library.md: +[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).
- kotlin/docs/classes/reroll-application/port/application.port.input.library.md: +[architecture.md, section 5](../../../architecture.md#5-level-4-classes).
- reviewer: SeenChaptersFile writes run and chapter ids under a file path beside the saves, and FolderRulingsSource reads book files at paths taken from rulings.json.

### Suggestions

- **Ruling file containment is lexical only, so a symlink inside a book folder could point outside it** (`kotlin/reroll-adapters/output/content-yaml/src/jvmMain/kotlin/com/yonatankarp/reroll/yaml/library/FolderRulingsSource.kt:20`): The check at lines 18–24 normalises the path and tests `startsWith(folder)`, but it never resolves symlinks. Suppose a book folder contains a symlink, either placed there by hand or carried in an archive by an installer that keeps symlinks. A rulings.json entry whose `file` goes through that symlink would then pass the check, and the reader would show text from outside the book. The only harm is local reading and display of text, and no production code calls FolderRulingsSource yet (U11 will wire it up), so nothing can reach this today. — Fix: When U11 wires this in, compare real paths: call `toRealPath()` on the folder and on the resolved file, then check `startsWith`, and return null if the file is missing.
