# Plan: Kotlin tools left from the TypeScript CLI: bot --avoid-endings, the narration tool, store packing

| | |
|---|---|
| Ticket | `t-mxx2q9rx-7629` |
| State | approved |
| Checks | `npm run typecheck && npm run lint && npm run format:check && npm run check-pack && npm run check-pack:fixtures && npm run check-bundle && npm test && npm run ui:build && ./kotlin/gradlew -p kotlin check` |
| Versions | 1 |

## Plan

## Goal
Add Kotlin versions of three TypeScript CLI tools, each run as a Gradle task with tests that need no books, network, model, ffmpeg or gh: the bot's `--avoid-endings` flag (G1), the narration tool (G6), and store packing and publishing (G9). Then tick the three rows of issue #293.

**Base branch.** The owner chose `claude/kotlin-rewrite`. This worktree (main) has no `kotlin/` folder, so I couldn't read the Kotlin sources. The module, package and class names below follow the repo's conventions:
- packages under `com.yonatankarp.reroll`;
- a Gradle root at `kotlin/`;
- hexagonal layout: domain, application use cases, adapters;
- dependencies in the version catalog.

**Step 0 for the builder.** Before editing anything:
1. Check out `claude/kotlin-rewrite` into a new branch `claude/kotlin-cli-tools-293`.
2. `rg -n "avoid-endings" kotlin/` finds the existing bot entry point and its module, called `<botModule>` below.
3. `rg -n "store.json|StoreIndex|planInstall|install" kotlin/ --type kotlin` finds the U11 Store client's index model and install check.
4. `rg -n "class Session|SCENE_DECISION|scene:" kotlin/ --type kotlin` finds the session and the story-scene decision prefix.

Put every new tool class in `<botModule>`, the module that already holds the bot CLI, under the packages named below. If that module isn't a JVM module with an `application` or `JavaExec` setup, create `kotlin/tools/` (`:tools`) for all three tools and move nothing.

## Changes

### 1. Bot `--avoid-endings` (R5–R11)
- **Application layer, next to the existing use cases: new use case `TryChoice`** (`com.yonatankarp.reroll.application.TryChoice`).
  - Signature: `operator fun invoke(session: Session, optionId: String): TrialOutcome`.
  - `TrialOutcome` is a sealed interface with three cases: `Ends(ending: String)`, `GoesOn`, `Rejected(reason: String)`.
  - How it works: it copies the session's current state and **forks** the run's dice. It applies the answer through the same step function the real answer uses, then reads `story.ended` from the copy.
  - It never touches the real state, log, inputs or dice.
  - If the dice have no fork or copy yet, add `fun fork(): Dice` to the dice port. The fork returns a dice at the same position and leaves the original's position alone. Implement it in the seeded-RNG adapter by copying the RNG state.
  - Add `Session.tryChoice(optionId)` as a thin member that delegates to `TryChoice`. This is the "session member" the issue asks for, and actions still go only through use cases.
- **Bot player (the class that plays one run in `<botModule>`; TS equivalent `playRun`):**
  - Add `avoidEndings: Boolean = false` to its options data class.
  - Add `const val MAX_SCENE_VISITS = 20`.
  - Keep a `sceneVisits: MutableMap<String, Int>` for each run, incremented every time a decision is pending (as in TS).
  - When `avoidEndings` is on, the pending decision id starts with the story-scene prefix, and visits ≤ 20, set `candidates = choices.filter { session.tryChoice(it.id) !is TrialOutcome.Ends }`. If that list is empty, keep the original `choices`.
  - `Rejected` counts as not ending (R10).
  - The bot's own dice pick from `candidates` exactly as before. The smart/tactical policy path and the rest path are unchanged (R8).
  - With the flag off, the code path is byte-for-byte the current one (R11).
- **Bot CLI argument parser:**
  - Remove the refusal of `--avoid-endings`.
  - Parse it to `avoidEndings = true` and pass it through the test-adventure loop (the TS `testAdventure` equivalent) to each run.
  - Keep the usage line: `[runs] [adventure] [--smart] [--rests] [--avoid-endings] [--difficulty=story|normal|hard] [--seed-prefix=bot] [--check]`.
- **Test fixtures (new), in `<botModule>/src/test/resources/adventures/`:**
  - `avoid-endings-fork`: scene `start` has choices `end` (to ending scene `fell`) and `go` (to scene `road`, whose single choice ends at `home`).
  - `avoid-endings-all-end`: scene `start` has two choices, both endings.
  - `avoid-endings-loop`: scene `start` has `end` (an ending) and `loop` (back to `start`).
  - Use the same content format as the existing Kotlin test adventures. Copy the smallest one's manifest.
- **New test `BotAvoidEndingsTest`:**
  - `cliAcceptsAvoidEndings`: parsing `3 avoid-endings-fork --avoid-endings --smart --rests --difficulty=normal` gives options with every flag set and no error. Running it reports 3 runs (AC1).
  - `neverTakesAnEndingWhileAnotherChoiceGoesOn`: 50 seeds with the flag; none ends at `fell`. Without the flag, at least one does (AC2).
  - `takesAnEndingWhenEveryChoiceEnds`: on `avoid-endings-all-end`, every run ends normally, with no failure (AC3).
  - `loopMayEndAfterTwentyVisits`: on `avoid-endings-loop`, every run ends with `start` visited ≤ 21 times. The outcome isn't `tooLong` with `maxDecisions = 200` (AC4).
  - `trialsLeaveNoTrace`: the same seed twice gives equal inputs and outcome. Replaying the inputs through the save loader gives a state equal to the run's final state (AC5).
  - `trialDoesNotMoveDice`: call `session.tryChoice` 5 times, then answer. The state matches a session that only answered (AC5).
  - `fightChoicesUnchanged`: on an existing Kotlin test adventure with a fight, `--smart` with and without `--avoid-endings` on the same seed. The inputs answered at the fight's tactical decisions are equal up to the first story-scene decision where the filter removed an option. To keep this simple, use an adventure whose fight comes before any branching scene (AC6).
- **Docs:** in `kotlin/docs/dnd-slices.md`, D30's bot notes, replace "refuses `--avoid-endings`" with a line saying it is supported through `Session.tryChoice`.

### 2. Narration core (R12, R14, R17, R18, R21)
New package `com.yonatankarp.reroll.tools.narration`:
- **`NarrationIndex.kt`:**
  - `data class NarrationClip(scene: String, voice: String, seconds: Double)`.
  - `data class NarrationIndex(version: Int = 1, clips: Map<String, NarrationClip>)`.
  - `fun readNarrationIndex(yaml: String): NarrationIndex` throws `ToolError("<path> isn't a valid narration index")` when:
    - it doesn't parse;
    - the version isn't 1;
    - any key fails `CLIP_KEY = Regex("^[a-z]{2}_[a-z]+/[0-9a-f]+\\.(ogg|mp3)$")`.
  - `fun writeNarrationIndex(index): String` writes the same YAML shape as TS: `version: 1` and `clips:` keyed by file.
  - Use the YAML library the Kotlin project already depends on. Don't add a new one.
- **`NarrationPlan.kt`:**
  - `val NARRATOR_VOICES = listOf("af_heart","bm_george","bf_emma")`, `DEFAULT_VOICE = "af_heart"`, `NARRATION_FOLDER = "narration"`, `NARRATION_INDEX = "narration/index.yaml"`, `KOKORO_MODEL = "onnx-community/Kokoro-82M-v1.0-ONNX"`.
  - `fun textHash(text: String): String` is ported exactly from `engine/story/narration.ts` (read its `textHash`).
  - `fun clipFile(voice, text) = "$voice/${textHash(text)}.ogg"`.
  - `fun narratedTexts(adventure): List<NarratedText>`: each scene's text, then each of its text variants.
  - `fun planNarration(index, texts, voice, exists: (String) -> Boolean): NarrationPlan(make, keep, stale)` works exactly as the TS one:
    - repeated texts are made only once per file;
    - `stale` is every index key whose clip voice is `voice` and which isn't wanted, so this voice's `.mp3` keys are stale.
- **`ModelFiles.kt`** (R15):
  - Port `KOKORO_FILES` (file → sha256) and the pinned commit from `engine/shell/kokoro-files.ts` as constants.
  - `interface ModelFetcher { fun fetch(file: String): ByteArray }`.
  - `class ModelFiles(cacheDir: Path, fetcher: ModelFetcher)` with `fun ensure(): Path`. For each file:
    - if the cached copy exists and its sha256 differs, print `Dropping <path>, which doesn't match its pinned hash`, delete it, and fetch it again;
    - after fetching, check the hash; on a mismatch throw `ToolError("<file> doesn't match its pinned hash")`.
  - `HttpModelFetcher` uses `java.net.http.HttpClient` with the URL template from `KOKORO_PATH_TEMPLATE`.
  - The cache is `<user home>/.cache/re-roll/kokoro/<commit>/`.
- **New test `NarrationPlanTest`:**
  - two scenes plus one variant give 3 to make;
  - unchanged gives 0 to make and 3 to keep;
  - a changed text gives 1 to make and its old file stale (AC9);
  - `af_heart` and `bm_george` `.mp3` keys: only the `af_heart` ones are stale (AC10).
- **New test `NarrationIndexTest`:**
  - a round trip;
  - the key `../escape.ogg` throws;
  - a non-hex key throws;
  - a legacy `.mp3` key is accepted.
- **New test `ModelFilesTest`** with a fake fetcher and a temp cache:
  - a corrupt cached file is replaced and fetched once;
  - a good cache isn't fetched;
  - a bad download throws (AC12).

### 3. Narration runner and Gradle task (R12, R13, R15, R16, R19, R20, R22)
- **`Speech.kt`:**
  - `interface SpeechSynthesizer { fun read(text: String, voice: String): FloatArray }` returns 24 kHz mono.
  - `interface ClipEncoder { fun encode(samples: FloatArray, sampleRate: Int, out: Path) }`.
- **`KokoroSynthesizer.kt`**, using ONNX Runtime Java (`com.microsoft.onnxruntime:onnxruntime`, added to the version catalog). It loads `onnx/model_quantized.onnx` and `voices/<voice>.bin` from `ModelFiles.ensure()`.
  - **Phonemes:** pipe the text to `espeak-ng -q --ipa=3 -v en-us` for `a*` voices and `-v en-gb` for `b*` voices.
  - Port kokoro-js's phoneme post-processing from `node_modules/kokoro-js` (its `phonemize` normalisation) and the token vocabulary from the model's `tokenizer.json`.
  - **Splitting:** split into sentences as `readAloud` and `TextSplitterStream` do, with at most 510 tokens per chunk.
  - **Synthesis:** for each chunk, the style is row `tokens.size` of the voice tensor `[510][256]`, speed 1.0. Concatenate the outputs.
  - If `espeak-ng` is missing, throw `ToolError("espeak-ng is needed to read text aloud")`.
- **`FfmpegOpusEncoder.kt`:**
  - Runs `ffmpeg -hide_banner -loglevel error -y -f f32le -ar 24000 -ac 1 -i pipe:0 -c:a libopus -b:a 32k <out>`, writing the samples little-endian to stdin.
  - An `IOException` on start throws `ToolError("ffmpeg is needed to compress clips: <message>")`.
  - A non-zero exit throws `ToolError("ffmpeg exited with <code>")`.
- **`Narrator.kt`:** `class Narrator(adventureRoot: Path, synth, encoder, out: PrintStream)` with `fun run(adventureId, story, voice)`. In order:
  1. Read the index if present (an error here deletes nothing).
  2. Stat the files.
  3. Plan, and print `<adv>, <voice>: N to read, K unchanged, S stale`.
  4. Delete the stale files and remove their index entries.
  5. For each clip to make: mkdirs, `encoder.encode`, record `seconds = round(n / 24000 * 10) / 10`, save the index, and print `i/N <scene>: <chars> chars, <s>s of audio in <t>s`.
  6. Make the folder, save the index, and print `<count> clips, <MB> MB in <root>/narration`.

  Every write path is `adventureRoot.resolve("narration").resolve(key)`. Check that `normalize()` keeps it under the narration folder, and otherwise throw.
- **`NarrateMain.kt`:**
  - `fun main(args)` parses `<adventure> [--voice=<id>]`.
  - With no adventure, it prints `Adventures: …` and `Usage: ./gradlew :<module>:narrate --args="<adventure> [--voice=af_heart|bm_george|bf_emma]"`, then exits 0.
  - An unknown voice gives `Unknown voice <v>`, exit 1, and nothing written.
  - It resolves the adventure root through the Kotlin plugin catalog, the same loader the bot uses, which covers `plugins/` and `books/`. An unknown adventure gives `<id> isn't an adventure here`. No scenes gives `<id> has no scenes`.
  - It catches `ToolError` (a new `class ToolError(message): Exception(message)` in `com.yonatankarp.reroll.tools`), prints its message to stderr and exits 1, with no stack trace (R3).
- **Gradle task:** in the module's `build.gradle.kts`, `tasks.register<JavaExec>("narrate")`:
  - `mainClass` is `...tools.narration.NarrateMainKt`;
  - `classpath` is `sourceSets.main.runtimeClasspath`;
  - `workingDir` is the repo root (`rootProject.projectDir.parentFile`).

  Arguments are passed with `--args`.
- **New test `NarratorTest`**, with `FakeSynth` (returns 24,000 zero samples) and `FakeEncoder` (writes `"OggS"` + padding + `"OpusHead"`, and can fail on call N):
  - three clips are written as `af_heart/<hex>.ogg`, each starting with `OggS` and holding `OpusHead`, and the index lists the three with scene, voice and `1.0` seconds (AC8);
  - a second run makes 0 (AC9);
  - the encoder fails on clip 2: a `ToolError` mentioning ffmpeg, and the index on disk lists clip 1 (AC14);
  - the index has the key `../escape.ogg`: it throws, and a sentinel file next to the folder still exists (AC11);
  - run on a temp `books/adventures/x` root: every file under the temp dir modified afterwards is under that root (AC13).
- **New test `NarrateMainTest`:**
  - no args: the output lists adventures and exit code 0;
  - `--voice=xx_none`: `Unknown voice xx_none`, exit 1, no `narration/` created (AC7).

  Make `main` call `fun runNarrate(args, out, err): Int` so tests check the return code instead of exiting.
- **New test `FfmpegOpusEncoderTest`:** it encodes 1 s of silence and checks the `OggS` and `OpusHead` bytes, using `@EnabledIf("ffmpegOnPath")`. It's skipped in CI if ffmpeg is absent (AC8, real path).

### 4. Store packing (R23–R30)
New package `com.yonatankarp.reroll.tools.store`:
- **`StorePacker.kt`:** port `engine/tools/store-pack.ts` as `class StorePacker(installCheck: (ByteArray) -> Unit)` with `fun pack(root: Path): PackedStore(index: StoreIndex, zips: Map<String, ByteArray>, unpacked: List<String>, untagged: List<String>)`.
  - **Constants**, copied from TS:
    - `STORED = (png|jpe?g|webp|gif|mp3|ogg)`, case-insensitive;
    - `PICTURE`;
    - `TAGS = monster, subjects, cover, chapter, items, treasure`;
    - `PART_FOLDERS` and `SHARED_FILES` from the Kotlin install code if they exist there, otherwise from `engine/platform/tauri/install.ts`.
  - **Manifest checks** run before anything is read or written:
    - `Two packages are called <id>.`;
    - `<part> is in both <a> and <b>.`;
    - `<part>, in <id>, isn't a file|folder in <root>.`
  - **File list:** `filesUnder` skips hidden names (starting with `.`). `taggedPictures` ports the art index tag rule: it returns `null` when the folder has no index, which means everything is packed.
  - **Zip:** `java.util.zip.ZipOutputStream` with entries sorted by path. Each entry gets `setTimeLocal(LocalDateTime.of(2000,1,1,0,0))`.
    - Files matching `STORED` are written with method STORED, with CRC and sizes set beforehand.
    - All other files use DEFLATED at level 6.
  - **Plugins:** for `adventures/|rules/|worlds/` parts, read `plugin.yaml` with the Kotlin plugin manifest parser, giving id, kind, version, distribution and the required plugin ids.
  - **Install check:** call `installCheck(zip)` and wrap any failure as `ToolError("<id> wouldn't install: <message>")`. In production this is the U11 install planner with an empty set of installed plugins.
  - **Index:** `size` and `sha256` (hex, from `MessageDigest`). `StoreIndex` and `StorePackage` are the U11 client's own model classes, so `store.json` is written and read by the same serializer (AC15). Add the plugin fields to `StorePackage` as optional fields with defaults if they're missing.
  - `unpacked` holds each `PART_FOLDERS/*` child that no package lists.
- **`StorePackMain.kt`:**
  - `fun runStorePack(args, gh: GitHub, out, err): Int` parses `<root> --out <dir> [--publish <owner/repo>]`.
  - If the root or `--out` is missing, it prints `Usage: ./gradlew :<module>:storePack --args="<root> --out <dir> [--publish <owner/repo>]"` and returns 1.
  - It packs first, so a failure writes nothing. Then it creates `--out`, writes the zips and `store.json` (pretty-printed, with a trailing newline), and prints:
    - `<id>: <x.y> MB[, plugins a, b]` for each package;
    - `In no package: …` to stderr, when any folder is unpacked;
    - `Left out N pictures no art index tag shows.`;
    - `Wrote N packages and store.json to <out>`.
  - `main` calls it with `GhCli()` and exits with its code.
- **Gradle task:** `tasks.register<JavaExec>("storePack")`, set up the same way as `narrate`.
- **New test `StorePackerTest`**, using temp roots built in the test with `store.yaml`, an `adventures/a` plugin and a `rules/r` plugin:
  - two zips and `store.json`, with every field present, parsed back by the U11 client's parser, and each zip passing the real install check (AC15);
  - packing twice gives byte-equal zips and equal sha256 (AC16);
  - a duplicate id, a part in two packages, or a missing part: each throws with the right message, and the `--out` dir doesn't exist after `runStorePack` (AC17);
  - an art index tags one of two pictures: the zip holds one picture and the output contains `Left out 1 pictures`. Without an index, both are packed. `.DS_Store` is never packed (AC18);
  - an extra `adventures/z` that no package lists: stderr contains `In no package: adventures/z` (AC19).

### 5. Store publishing (R31)
- **`GitHub.kt`:** `interface GitHub` with:
  - `fun isPrivate(repo): Boolean`;
  - `fun releaseExists(repo, tag): Boolean`;
  - `fun createRelease(repo, tag)` (title `Store`, notes `Content packages for the Re-roll Store, made by the storePack task.`);
  - `fun assetDigests(repo, tag): Map<String, String>` (uploaded assets only, `name -> "sha256:<hex>"`);
  - `fun upload(repo, tag, file: Path)`.
- **`GhCli`** implements `GitHub` with `ProcessBuilder("gh", …)`, using the same `gh` arguments as `app/cli/store-pack.ts`.
  - A missing `gh` throws `ToolError("gh is needed to publish: <message>")`.
  - A non-zero exit throws `ToolError("gh <args> failed: <stderr first line>")`.
- **`StorePublisher.kt`:** `fun publish(index, outDir, repo, gh, out)`, in this order:
  1. Check `repo` against `^[A-Za-z0-9-]+/[A-Za-z0-9._-]+$`, else `ToolError("<repo> isn't owner/repo")`. This runs in `runStorePack` before packing, so no GitHub call happens.
  2. If the repo isn't private and any plugin has `distribution == "private"`, throw `"<repo> is public, and <ids> is|are marked distribution: private. Publish those to a private repo."`.
  3. Create the `store` release if it doesn't exist.
  4. Upload each changed zip, meaning one whose digest isn't `sha256:<sha>`. Each upload gets up to 3 attempts, and each retry warns `Retrying <file> after: …`.
  5. Upload `store.json` last.
  6. Print `Published to <repo>'s store release: C of N packages changed`.
- **New test `StorePublisherTest`** with `FakeGitHub`, which records calls and can be scripted with failures:
  - public repo plus a private plugin: throws, names the plugin, and records no upload (AC20);
  - an unchanged zip isn't uploaded, and `store.json` is the last upload (AC21);
  - two failures then success counts as uploaded, and three failures throws (AC21);
  - `--publish not-a-repo` through `runStorePack`: exit 1, and `FakeGitHub` recorded no calls (AC22).

### 6. Wrap-up
- **`kotlin/docs/`:** add a short "Tools" section to the existing tools or bot doc, listing `./gradlew :<module>:bot|narrate|storePack --args=…` and the external programs each needs: narrate needs `ffmpeg` and `espeak-ng`, publish needs `gh`.
- **After CI is green on the branch:** `gh issue edit 293` to tick the three rows, each naming its Gradle task (AC24).

## Verification
- `./kotlin/gradlew -p kotlin check` runs every new test. CI's Kotlin job on `claude/kotlin-rewrite` runs them on Linux, Windows and macOS (AC23). No test touches `books/`, the network, the model, `gh`, or (except the `@EnabledIf` encoder test) `ffmpeg`.
- **AC to test:**

  | Criteria | Test |
  |---|---|
  | AC1–AC6 | `BotAvoidEndingsTest` |
  | AC7 | `NarrateMainTest` |
  | AC8 | `NarratorTest` and `FfmpegOpusEncoderTest` |
  | AC9, AC10 | `NarrationPlanTest` and `NarratorTest` |
  | AC11 | `NarrationIndexTest` and `NarratorTest` |
  | AC12 | `ModelFilesTest` |
  | AC13, AC14 | `NarratorTest` |
  | AC15–AC19 | `StorePackerTest` |
  | AC20–AC22 | `StorePublisherTest` |
  | AC23 | branch CI (`gh workflow run ci.yml --ref claude/kotlin-cli-tools-293`) |
  | AC24 | the issue edit |

- **Manual check, local only:** `./kotlin/gradlew -p kotlin :<module>:narrate --args="<shipped adventure>"` with ffmpeg and espeak-ng installed. Listen to one clip.
- **TS side:** this change doesn't touch TS. The `npm` checks in `checkCommand` show it still passes (R4).

## Risks and open questions
- **No Kotlin sources here.** This worktree has none. Module and class names that already exist (bot, Session, dice, Store client, install check) must be confirmed on `claude/kotlin-rewrite` in Step 0, and the builder adapts the names, not the design.
- **Kokoro on the JVM needs `espeak-ng`.** kokoro-js uses espeak-ng compiled to WASM, and there's no JVM equivalent. The narration tool therefore requires `espeak-ng` on PATH, alongside `ffmpeg`, which it already needs. Both exist for macOS, Windows and Linux.
  - The reviewer may instead prefer sherpa-onnx's Kotlin bindings, which bundle espeak data. That would break R15's "same pinned model files", because sherpa uses its own Kokoro export.
  - Matching kokoro-js's phoneme post-processing exactly is the riskiest port. Listening to a clip is the only real check.
- **Opus bitrate.** It's 32 kbps (speech). The TS tool's MP3s were 48 kbps.
- **The Kotlin game must play `.ogg` clips from the index (R17).** If its player can't yet play them, that's a follow-up for the app, outside this ticket.
- **Platform-dependent ZIP timestamps.** Zip determinism uses `setTimeLocal` so timestamps don't depend on the machine's time zone. The byte-equality test runs on all three OSes in CI.

### CI only

- `npm run typecheck, lint, format:check, check-pack, check-pack:fixtures, check-bundle, npm test` (ci.yml / check (ubuntu-latest); push to main, pull request, manual): different OS, Linux matrix entry; checks run on macOS
- `npm run typecheck, lint, format:check, check-pack, check-pack:fixtures, check-bundle, npm test` (ci.yml / check (windows-latest); push to main, pull request, manual): different OS, Windows matrix entry
- `npm run test:coverage` (ci.yml / coverage; push to main, pull request, manual): different OS, pinned to ubuntu-latest
- `cargo clippy --locked --all-targets -- -D warnings && cargo test --locked` (ci.yml / tauri (macos-latest); push to main, pull request, manual): network, fetches crates from crates.io / static.crates.io, not reachable
- `npm run notices -- --check, npm run ui:build, cargo clippy, cargo test` (ci.yml / tauri (ubuntu-latest, windows-latest); push to main, pull request, manual): different OS, Linux and Windows matrix entries
- `npm run test:ui -- --project=chromium|webkit` (ci.yml / ui (chromium, webkit); push to main, pull request, manual): different OS, pinned to ubuntu-latest; Playwright browsers download from hosts not allowed
- `npm run test:soak && npm run bot:check` (ci.yml / nightly; nightly schedule, manual (nightly input)): different OS, pinned to ubuntu-latest, scheduled
- `npx tauri build --debug` (ci.yml / bundle (ubuntu-latest, windows-latest, macos-latest); weekly schedule, manual (bundle input)): network, needs crates.io; Linux/Windows entries are also other OSes
- `signed Tauri release build and upload` (release.yml / all jobs; push of v* tag): needs secrets, uses Apple and Windows signing secrets

## Visual check

Skipped: The ticket adds developer CLI tools run from Gradle (bot flag, narration, store packing); it changes no UI screen.

## Task list

1. **Bot --avoid-endings via Session.tryChoice**: Changes §1: TryChoice use case + Dice.fork, Session.tryChoice, bot filter with MAX_SCENE_VISITS, CLI flag, three fixture adventures, BotAvoidEndingsTest, dnd-slices.md note. (AC1, AC2, AC3, AC4, AC5, AC6) Check: `./kotlin/gradlew -p kotlin check`
2. **Narration index, plan and model files**: Changes §2: ToolError, NarrationIndex read/write with key validation, textHash/clipFile/narratedTexts/planNarration, ModelFiles with hash checks; NarrationPlanTest, NarrationIndexTest, ModelFilesTest. (AC9, AC10, AC11, AC12) Check: `./kotlin/gradlew -p kotlin check`
3. **Narrator, Kokoro, ffmpeg Opus and narrate task**: Changes §3: SpeechSynthesizer/ClipEncoder ports, KokoroSynthesizer (ONNX Runtime + espeak-ng), FfmpegOpusEncoder, Narrator, NarrateMain/runNarrate, Gradle `narrate` JavaExec; NarratorTest, NarrateMainTest, FfmpegOpusEncoderTest. (AC7, AC8, AC11, AC13, AC14) Check: `./kotlin/gradlew -p kotlin check`
4. **Store packing and storePack task**: Changes §4: StorePacker (manifest checks, hidden/untagged filtering, deterministic zips, plugins, install check, StoreIndex), StorePackMain/runStorePack, Gradle `storePack` JavaExec; StorePackerTest. (AC15, AC16, AC17, AC18, AC19) Check: `./kotlin/gradlew -p kotlin check`
5. **Store publishing through gh**: Changes §5: GitHub port, GhCli, StorePublisher (repo check, private guard, release create, digest skip, 3 retries, index last), --publish wiring; StorePublisherTest. (AC20, AC21, AC22) Check: `./kotlin/gradlew -p kotlin check`
6. **Docs, full check, CI and issue rows**: Changes §6: tools doc section; run the full check; dispatch CI on the branch until green on all OSes; tick the three rows of #293 naming the Gradle tasks. (AC23, AC24) Check: `npm run typecheck && npm run lint && npm run format:check && npm run check-pack && npm run check-pack:fixtures && npm run check-bundle && npm test && npm run ui:build && ./kotlin/gradlew -p kotlin check`

## Plan check: handed to you

Not as written. The design covers most of the spec, but four things need fixing first. The AC4 design and its test contradict each other. The ffmpeg-failure message breaks R22. Several "CI only" reasons are wrong. Task 6 acts outside the worktree (CI dispatch, editing #293), so the person has to approve it or the plan drops it. I couldn't check any Kotlin names: this worktree has no `kotlin/` folder, and they all exist only on `claude/kotlin-rewrite`.

- ✓ **AC1**: Task 1: the CLI parser stops refusing `--avoid-endings`. Test: `BotAvoidEndingsTest.cliAcceptsAvoidEndings` parses the full flag set and runs 3 runs.
- ✓ **AC2**: Task 1: the story-scene filter goes through `Session.tryChoice` / `TryChoice`, with the `avoid-endings-fork` fixture. Test: `neverTakesAnEndingWhileAnotherChoiceGoesOn` checks 50 seeds with the flag and some seed taking the ending without it.
- ✓ **AC3**: Task 1: falls back to every choice when the filter empties the list, with the `avoid-endings-all-end` fixture. Test: `takesAnEndingWhenEveryChoiceEnds`.
- ✓ **AC4**: Task 1: `MAX_SCENE_VISITS = 20` with the `avoid-endings-loop` fixture. Test: `loopMayEndAfterTwentyVisits`. The design can't guarantee 21 visits at most, though; see problems.
- ✓ **AC5**: Task 1: `TryChoice` works on a copied state and a forked dice. Tests: `trialsLeaveNoTrace` (same seed twice, then replay through the save loader) and `trialDoesNotMoveDice`.
- ✓ **AC6**: Task 1: the smart/tactical path is unchanged. Test: `fightChoicesUnchanged` compares fight inputs with and without the flag. It assumes an existing Kotlin test adventure with a fight before any branching scene.
- ✓ **AC7**: Task 3: `runNarrate` returns a code. Test: `NarrateMainTest` checks the no-args listing and exit 0, and that `--voice=xx_none` gives 'Unknown voice xx_none', exit 1 and no `narration/` folder.
- ✓ **AC8**: Task 3: Narrator with a fake synthesizer and encoder, real planning, naming and index. Test: `NarratorTest` checks 3 `af_heart/<hex>.ogg` files with OggS and OpusHead, and index entries. `FfmpegOpusEncoderTest` covers the real encoder, gated on ffmpeg being on PATH.
- ✓ **AC9**: Task 2: `NarrationPlanTest` checks that a changed text gives 1 to make and marks its old file stale. `NarratorTest` checks that a second run makes 0. No test checks that A's old clip file is gone from disk; see problems.
- ✓ **AC10**: Task 2: `NarrationPlanTest` checks that only the `af_heart` .mp3 keys are stale. Narrator step 4 deletes stale files, but no test checks the files on disk; see problems.
- ✓ **AC11**: Tasks 2 and 3: the `CLIP_KEY` regex check. Tests: `NarrationIndexTest` rejects `../escape.ogg`, and `NarratorTest` checks that a sentinel file survives.
- ✓ **AC12**: Task 2: `ModelFiles.ensure()` with a fake fetcher. Test: `ModelFilesTest` checks that a corrupt cached file is replaced, a good cache isn't fetched, and a bad download throws.
- ✓ **AC13**: Task 3: Narrator write paths are normalised under the adventure root. Test: `NarratorTest` runs on a temp `books/adventures/x` root and checks that every modified file is under it.
- ✓ **AC14**: Task 3: `NarratorTest` makes the fake encoder fail on clip 2 and checks for a `ToolError` that mentions ffmpeg and an index that lists clip 1. The real 'ffmpeg not on PATH' path isn't tested; see problems.
- ✓ **AC15**: Task 4: StorePacker uses the U11 `StoreIndex` / `StorePackage` model. Test: `StorePackerTest` checks the two zips, `store.json` fields, parsing back with the U11 parser, and the real install check.
- ✓ **AC16**: Task 4: sorted entries with a fixed `setTimeLocal`. Test: `StorePackerTest` packs twice and compares bytes and SHA-256.
- ✓ **AC17**: Task 4: manifest checks run before packing. Test: `StorePackerTest` covers a duplicate id, a part in two packages and a missing part, and checks that the `--out` folder doesn't exist.
- ✓ **AC18**: Task 4: `taggedPictures` and the hidden-file skip. Test: `StorePackerTest` covers tagged versus untagged pictures, 'Left out 1 pictures', a folder with no art index, and `.DS_Store`.
- ✓ **AC19**: Task 4: the list of unpacked folders. Test: `StorePackerTest` checks that stderr contains 'In no package: adventures/z'.
- ✓ **AC20**: Task 5: StorePublisher's private-plugin guard. Test: `StorePublisherTest` with `FakeGitHub` checks that it throws, names the plugin and uploads nothing.
- ✓ **AC21**: Task 5: digest skip, 3 attempts per upload, `store.json` last. Test: `StorePublisherTest` with scripted failures.
- ✓ **AC22**: Task 5: the repo check runs in `runStorePack` before packing. Test: `StorePublisherTest` checks exit 1 and no calls recorded on `FakeGitHub`.
- ✓ **AC23**: Task 6: dispatches CI on the branch. This depends on a Kotlin CI job on `claude/kotlin-rewrite` that I couldn't check (main's `ci.yml` has no Kotlin job), and the dispatch acts outside the worktree.
- ✓ **AC24**: Task 6: `gh issue edit 293` ticks the three rows. This acts outside the worktree and needs the person's approval.

### Problems

- AC4 / R9 (Task 1): once the filter is off after 20 visits, the bot picks at random between `end` and `loop`, so it can pick `loop` again on visit 21, 22 and so on. AC4 requires the run to end after the 21st visit at the latest. As designed, `loopMayEndAfterTwentyVisits` (start visited 21 times or fewer) fails for about half the seeds. The design needs a guarantee, or the test needs a bound that matches the design.
- R22 (Task 3, FfmpegOpusEncoder): when ffmpeg exits non-zero, the message is 'ffmpeg exited with <code>'. R22 requires the message to say ffmpeg is needed to compress clips whenever ffmpeg is missing or fails.
- AC14 (Task 3): only a fake encoder that throws is tested. No test runs the real FfmpegOpusEncoder with ffmpeg missing, for example with an injectable binary name that doesn't exist, to prove the 'ffmpeg is needed to compress clips' message.
- AC9 / AC10 (Tasks 2–3): the file-level outcomes are only checked through the planner. No NarratorTest checks that A's old .ogg file is deleted from disk, that the `af_heart` .mp3 files are deleted and replaced by .ogg files, or that the `bm_george` files and index entries are untouched on disk.
- Task 6 acts outside the worktree twice: it dispatches CI with `gh workflow run ci.yml --ref claude/kotlin-cli-tools-293`, which also needs the branch pushed, and it edits issue #293 with `gh issue edit 293`. The person has to approve these now or the plan drops them.
- 'CI only' entry `npm run test:coverage` (ci.yml / coverage): 'different OS, pinned to ubuntu-latest' doesn't hold. It is a plain vitest run that can run on macOS, so it belongs in the check command.
- 'CI only' entry for the tauri job (ubuntu-latest, windows-latest): `npm run notices -- --check` is listed as 'different OS', but the workflow notes it reads no OS. It can run here and isn't in the check command.
- 'CI only' entry for the nightly job (`npm run test:soak && npm run bot:check`): 'different OS, pinned to ubuntu-latest' doesn't hold. Both are Node commands that can run on macOS, so they aren't covered.
- Task 6's check command, and every task's check (`./kotlin/gradlew -p kotlin check`), only works after Step 0 switches this worktree to `claude/kotlin-rewrite`. This worktree has no `kotlin/` folder. If Step 0 is skipped or the branch is missing, every task check fails. None of the Kotlin names the plan relies on could be confirmed: Session, the dice port, the bot module, the U11 StoreIndex and install check, the plugin catalog, `kotlin/docs/dnd-slices.md`, and the Kotlin CI job on three OSes.
- `FfmpegOpusEncoderTest` runs whenever ffmpeg is on PATH, and GitHub-hosted runners may have ffmpeg installed. If a runner's ffmpeg has no libopus, the test fails in CI. That conflicts with AC23's 'no ffmpeg' intent unless the test also checks that the libopus encoder is available.
