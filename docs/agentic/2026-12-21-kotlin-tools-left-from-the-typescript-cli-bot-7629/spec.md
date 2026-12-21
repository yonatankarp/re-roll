# Spec: Kotlin tools left from the TypeScript CLI: bot --avoid-endings, the narration tool, store packing

| | |
|---|---|
| Ticket | `t-mxx2q9rx-7629` |
| State | approved |
| Versions | 1 |

## Spec

## Problem
The owner is moving Re-roll from TypeScript to Kotlin. Three developer tools from the TypeScript CLI have no Kotlin version yet (parity audit rows G1, G6 and G9). Without them the owner can't measure long adventures with the Kotlin bot, can't make scene narration clips for the Kotlin game, and can't build or publish Store packages for the Kotlin Store client (U11). Issue #293 asks that each tool run from Gradle with a test, or be recorded as dropped. The owner chose to port all three.

## Requirements

### General
- R1. Each of the three tools runs as a Gradle task, on macOS, Windows and Linux. Their options and usage messages match the TypeScript tools.
- R2. Each tool has automated tests that run in this repository's CI. Those tests need none of: `books/`, network access, the Kokoro model, `ffmpeg`, or the `gh` CLI.
- R3. When a tool fails because of a usage error, missing input, invalid input, or a missing external program, it prints a plain message naming the problem and exits non-zero. It must not print a stack trace for these cases.
- R4. The TypeScript tools (`npm run bot`, `npm run narrate`, `npm run store:pack`) are not changed.

### Bot `--avoid-endings` (G1)
- R5. The Kotlin bot accepts `--avoid-endings` instead of refusing it. It combines with `--smart`, `--rests`, `--difficulty=…`, a run count and an adventure, as in TypeScript.
- R6. With the flag on, at a story-scene decision the bot tries each option it could pick. A trial uses the dice the real choice would see. Any option whose trial ends the adventure is removed from the candidates, as long as at least one option that doesn't end it remains. If every option ends the adventure, the bot picks from all of them as usual.
- R7. Trials never change the real run. They don't change its state, its log, its saved inputs, the game's dice, or the bot's own dice used for picking. Two runs with the same seed and flags play the same.
- R8. The filter applies only to story-scene decisions. Fights, character building, rests and other decisions behave as they would without the flag.
- R9. The bot counts visits per scene within a run. Once a scene has been visited more than 20 times, the filter no longer applies there, so a loop that only an ending leaves can end.
- R10. If the engine rejects an option during a trial, that doesn't count as an ending: the option stays a candidate. If the bot then picks it, the run fails the way any other failing step does today.
- R11. Without the flag, the bot behaves exactly as it does today.

### Narration tool (G6)
- R12. The narration task takes an adventure id and an optional voice. The voices are `af_heart` (the default), `bm_george` and `bf_emma`.
  - With no adventure given, it lists the available adventures and the usage, and exits successfully.
  - If the adventure is unknown, has no scenes, or the voice is unknown, it fails per R3 and writes nothing.
- R13. It works for shipped adventures and book adventures. A book adventure's clips and index are written only inside that adventure's folder under `books/`, never into this repository.
- R14. The texts read are each scene's own text and each of its text variants. Identical texts share one clip per voice.
- R15. Speech comes from Kokoro-82M, using the same model and the same pinned revision that the TypeScript tool uses.
  - Every model file is checked against its pinned hash.
  - A cached copy that doesn't match is discarded and fetched again.
  - A download that doesn't match its hash fails the run.
- R16. Each clip is an Ogg Opus file, made from mono audio at Kokoro's native 24 kHz sample rate and compressed with `ffmpeg`. It is stored in the adventure's `narration/` folder as `<voice>/<text hash>.ogg`.
- R17. `narration/index.yaml` keeps its current shape: a version and a map from clip file to scene, voice, and length in seconds rounded to one decimal. Its clip keys now end in `.ogg`. The Kotlin game must be able to find and play clips through this index.
- R18. The task works incrementally, for the chosen voice only:
  - A text whose clip is listed in the index and present on disk is skipped.
  - A text that is new, changed, or whose file is missing is read.
  - Clips of that voice that are no longer wanted are deleted and removed from the index. This includes that voice's existing `.mp3` clips from the TypeScript tool.
  - Clips of other voices are left alone.
- R19. Before reading anything, the task prints how many clips it will read, keep and remove. After each clip it prints the scene, the text length, the audio length and the time taken. At the end it prints the clip count and total size.
- R20. The index is saved after each clip, so an interrupted run keeps the clips it finished.
- R21. If the existing index doesn't parse, or any key isn't a well-formed clip path (`<voice>/<hex hash>.ogg`, or a legacy `.mp3`, with nothing that could leave the narration folder), the task fails per R3. In that case it deletes nothing.
- R22. If `ffmpeg` is missing or fails, the task fails per R3. Its message says that `ffmpeg` is needed to compress clips.

### Store packing (G9)
- R23. The task takes a content root and `--out <dir>`, plus an optional `--publish <owner/repo>`. If the root or `--out` is missing, it prints the usage and fails.
- R24. It reads `store.yaml` in the root and writes one `<package id>.zip` per package, plus `store.json`, into the output folder. It creates the folder if needed.
- R25. It refuses the manifest, writing nothing, when:
  - two packages share an id;
  - one part belongs to two packages;
  - a part doesn't exist, or a part that should be a shared file is a folder, or the other way round.

  The error names the package and the part.
- R26. Packages include every file under each part, except:
  - hidden files, which the game ignores;
  - pictures in a folder with an art index that no index tag lets the game show. When a folder has no art index, all of its pictures are packed.

  Files that are already compressed are stored without further compression.
- R27. Zips are reproducible. The same input files always produce byte-identical zips and the same SHA-256, because entries use fixed timestamps and a stable order.
- R28. Each zip must pass the Kotlin app's own install check before anything is written. If one would fail, the run fails and names the package and the reason.
- R29. `store.json` lists each package, and the Kotlin Store client (U11) reads it. Each package entry gives:
  - id, title, file name, size in bytes, SHA-256 and parts;
  - for each plugin part (`adventures/`, `rules/`, `worlds/`): the plugin's id, kind, version, distribution, and the plugins it requires.
- R30. The task prints each package's size in MB and its plugins. It warns about content folders that no package includes, and reports how many untagged pictures it left out.
- R31. With `--publish`:
  - The value must look like `owner/repo`. Otherwise the task fails before uploading anything.
  - If the repository is public and any packed plugin is marked `distribution: private`, the task refuses before uploading anything and names those plugins.
  - It creates the repository's `store` release if it doesn't exist yet.
  - It uploads only the zips whose SHA-256 differs from the copy already on the release.
  - Each upload is tried up to 3 times before the run fails.
  - `store.json` is uploaded last, so it never lists a zip that isn't uploaded yet.
  - At the end it reports how many packages changed out of the total.
  - It uses the `gh` CLI. If `gh` is missing or not signed in, the task fails per R3.

## Acceptance criteria
- AC1. Given the Kotlin bot, when it runs `<runs> <adventure> --avoid-endings --smart --rests --difficulty=normal`, then it plays and reports as it does without the flag, instead of refusing the flag.
- AC2. Given a test adventure whose first scene has two choices, one going straight to an ending and one going on: with `--avoid-endings`, no run across many seeds takes the ending choice at that scene. Without the flag, some seeds take it.
- AC3. Given a scene whose only options all end the adventure, when the bot reaches it with `--avoid-endings`, then it picks one of them and the run ends normally.
- AC4. Given a test adventure that loops back to the same scene, where the only non-ending choice loops, when the bot runs with `--avoid-endings`, then the run ends after that scene's 21st visit at the latest. It doesn't run until it hits the decision limit.
- AC5. Given the same seed and flags, when the bot runs twice with `--avoid-endings`, then the saved inputs and outcomes are identical. Replaying those inputs gives the same final state: trials left no trace.
- AC6. Given a fight decision under `--avoid-endings --smart`, the option chosen is the same as the one chosen without `--avoid-endings`, for the same seed and state.
- AC7. Given no arguments, the narration task lists the adventures and the usage, and exits 0. Given `--voice=xx_none`, it fails with "Unknown voice xx_none" and writes nothing.
- AC8. Given an adventure with scenes A and B, where B has one text variant, and an empty narration folder: when narration runs with `af_heart`, then three `af_heart/<hash>.ogg` clips exist, each a valid Ogg Opus file, and `index.yaml` lists the three with scene, voice and seconds.
  - In CI, speech and encoding may be replaced by a test stand-in, but planning, file naming and index writing are the real ones.
- AC9. Given AC8's result: when A's text changes and the task runs again, then only A's clip is read again and A's old clip file and index entry are gone. When nothing changes, it reports 0 to read.
- AC10. Given an index holding `af_heart/<hash>.mp3` and `bm_george/<hash>.mp3` entries: when narration runs with `af_heart`, then the `af_heart` MP3s are deleted and replaced by `.ogg` clips, and the `bm_george` entries and files are untouched.
- AC11. Given an index with the key `../escape.ogg`, the narration task fails and deletes no file.
- AC12. Given a cached model file whose hash doesn't match its pin, when narration needs the model, then that file is discarded and fetched again before any reading.
- AC13. Given a book adventure, when narration runs, then every file it writes is under that adventure's folder in `books/`.
- AC14. Given `ffmpeg` isn't on PATH and there are clips to make, narration fails with a message saying `ffmpeg` is needed. The index still lists the clips it made before that.
- AC15. Given a test store root with two packages, one with an adventure plugin and one with a rules plugin, when store packing runs with `--out <tmp>`:
  - two zips and `store.json` are written;
  - `store.json` has each package's id, title, file, size, SHA-256, parts and plugins;
  - the Kotlin Store client parses it;
  - each zip passes the app's install check.
- AC16. Given the same root packed twice, the zips are byte-identical and their SHA-256 values match.
- AC17. Given a `store.yaml` where two packages share an id, or one part sits in two packages, or a part is missing, packing fails with a message naming them, and nothing is written to `--out`.
- AC18. Given a book folder with an art index that tags one of two pictures, the zip holds only the tagged picture and the run reports "1" untagged picture left out. Given a folder with no art index, both pictures are packed. Hidden files are never packed.
- AC19. Given a content folder that no package lists, packing warns that it is in no package.
- AC20. Given `--publish` against a public repository and a plugin with `distribution: private`, packing refuses, names the plugin, and uploads nothing. This is tested with the GitHub calls stubbed.
- AC21. Given `--publish` where the release already holds a zip with the same SHA-256, that zip isn't uploaded again, and `store.json` is uploaded after every changed zip. An upload that fails twice and then succeeds counts as a success. One that fails 3 times fails the run. This is tested with stubs.
- AC22. Given `--publish not-a-repo`, packing fails before any GitHub call.
- AC23. All the tests above pass in this repository's CI on Linux, Windows and macOS, with no `books/`, network, model, `ffmpeg` or `gh`.
- AC24. Issue #293's three checklist rows are ticked, each naming the Gradle task that replaces its TypeScript tool.

## Non-goals
- Changing the TypeScript tools or the TypeScript game.
- How the Kotlin game plays narration, or reads text aloud on its own when a clip is missing, beyond being able to read the `.ogg` index entries (R17).
- Converting existing MP3 clips in place. They are only replaced when narration runs again for that voice.
- Changes to the Kotlin Store client (U11) beyond reading what this tool writes.
- Balance tuning, or changing book content.
- Book-gated runs of these tools, for example narrating every book adventure or publishing the real store. The owner runs those locally.

## Open questions
None
