# Security review: Kotlin UI: rulings beside a section, chapter title pages, shortcuts named beside controls

| | |
|---|---|
| Ticket | `t-mxx2pl66-a34c` |
| Rounds | 3 |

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

## Round 1: passed

2026-12-21 22:38:04 UTC · strong (high), opus

I found nothing that blocks shipping. FolderRulingsSource normalizes each ruling's file path and checks it starts with the book folder, so `..` segments and absolute paths can't escape. It also isn't wired into the app yet. Chapter picture paths go through PicturePath.parse, which rejects `..`, backslashes, colons and control characters. The seen-chapters file is a fixed path next to the saves, and only presentation state goes into it.

### Trigger

- kotlin/docs/classes/reroll-adapters/input/ui-compose/ui.library.md: +[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).
- kotlin/docs/classes/reroll-application/port/application.port.input.library.md: +[architecture.md, section 5](../../../architecture.md#5-level-4-classes).
- reviewer: FolderRulingsSource builds file paths from each book's rulings.json and reads them; a guard (normalize plus startsWith) blocks paths that escape the book folder, and a new seen-chapters file is written next to the saves.

### Suggestions

- **The containment check is lexical, so a symlink inside a book folder can still point the ruling read outside it** (`kotlin/reroll-adapters/output/content-yaml/src/jvmMain/kotlin/com/yonatankarp/reroll/yaml/library/FolderRulingsSource.kt:24`): A book whose rulings.json names a file that is a symlink inside the book folder (for example `link.md -> ~/.ssh/config`) passes the normalize-and-startsWith check, because normalize() doesn't follow links. readText then follows the link, and the target's text could be shown in the Rulings drawer. The impact is small: the reader only shows the text locally to the same user, books are content the user installed themselves, and this class isn't wired into the app yet (U11 will place it). — Fix: Before reading, compare real paths: `path.toRealPath().startsWith(folder.toRealPath())`, and catch IOException. Or open the file with LinkOption.NOFOLLOW_LINKS. Do this when U11 wires the source in.

## Round 1: passed

2026-12-21 23:15:43 UTC · strong (high), opus

Nothing here blocks shipping. Ruling paths are joined to the book's folder, cleaned up and refused if they leave it. The seen-chapters file has one fixed path next to the saves, and chapter picture paths go through the existing path check that refuses `..` and other unsafe parts. The rest of the change only affects what the UI shows; it adds no new permissions, network access or commands.

### Trigger

- kotlin/docs/classes/reroll-adapters/input/ui-compose/ui.library.md: +[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).
- kotlin/docs/classes/reroll-application/port/application.port.input.library.md: +[architecture.md, section 5](../../../architecture.md#5-level-4-classes).
- reviewer: FolderRulingsSource reads book files by paths given in the content (guarded with normalize/startsWith), and SeenChaptersFile writes a new file next to the saves.

### Suggestions

- **The folder check doesn't follow symbolic links, so a link inside a book can reach files outside it** (`kotlin/reroll-adapters/output/content-yaml/src/jvmMain/kotlin/com/yonatankarp/reroll/yaml/library/FolderRulingsSource.kt:24`): An installed book's rulings.json names a file that is a symbolic link inside that book's folder, pointing elsewhere (for example ~/.ssh/config). The joined and cleaned-up path still starts with the book's folder, so read() follows the link and the rulings drawer would show that file. Impact is low: it only reads and displays the file, only from content the player installed, and nothing outside the tests creates this class yet. — Fix: Compare real paths: use folder.toRealPath() and path.toRealPath() (catching IOException) before the startsWith check, or open the file with LinkOption.NOFOLLOW_LINKS.
