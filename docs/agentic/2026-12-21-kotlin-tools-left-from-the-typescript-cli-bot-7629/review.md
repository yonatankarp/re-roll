# Review: Kotlin tools left from the TypeScript CLI: bot --avoid-endings, the narration tool, store packing

| | |
|---|---|
| Ticket | `t-mxx2q9rx-7629` |
| Rounds | 2 |

## Round 1: 37 blocking, sent back to the build

2026-12-21 13:03:12 UTC · strong (high), opus

The change does part of the bot's `--avoid-endings` flag and most of store packing and publishing, but none of the narration tool (G6). There are no NarrationIndex, NarrationPlan, ModelFiles, Narrator, NarrateMain or encoder classes, no `narrate` Gradle task and none of their tests (`reroll-tools/cli` holds only the store files). The bot tests use a stubbed TryChoice, so the real `BoundSession.tried` is never exercised, and the no-trace, dice and fight-decision tests the plan names are missing. The store index is a separate model that nothing shows the Store client (U11) can read.

### Acceptance criteria

- ≠ **AC1**: BotCommandLine accepts --avoid-endings and passes TryChoiceService to RandomBot. No test runs it with --smart --difficulty=normal, and the refusal tests were rewritten to use --check.
- ≠ **AC2**: AvoidingEndingsTest 'an ending is taken only without the flag…' passes, but only with a stubbed TryChoice, not the real session trial.
- ≠ **AC3**: AvoidingEndingsTest 'an ending is taken when every choice ends…' uses the stubbed TryChoice.
- ≠ **AC4**: AvoidingEndingsTest loop test uses the stubbed TryChoice. It checks that every run ends at 'fell' but not the ≤21 visit bound.
- ✗ **AC5**: No test for identical inputs and outcomes or for replay equality. BoundSession.tried only has a comment claiming no trace.
- ✗ **AC6**: No test comparing fight-decision choices with and without the flag.
- ✗ **AC7**: No narrate task or NarrateMain.
- ✗ **AC8**: No Narrator or clip writing.
- ✗ **AC9**: No narration planning.
- ✗ **AC10**: No narration planning.
- ✗ **AC11**: No narration index reader.
- ✗ **AC12**: No ModelFiles.
- ✗ **AC13**: No Narrator.
- ✗ **AC14**: No ffmpeg encoder.
- ≠ **AC15**: packStore writes two zips and the index, and zipRefusal checks each zip. But store.json uses its own model, and no test parses it with the U11 Store client.
- ✓ **AC16**: StorePackTest first test: assertContentEquals on both packings. The sha256 comes from the same bytes.
- ✓ **AC17**: StorePackTest 'a bad manifest writes nothing' covers duplicate id, shared part and missing part, and checks --out isn't created.
- ≠ **AC18**: Tagged/untagged pictures, .DS_Store and the 'Left out 1 pictures' line are tested. The no-art-index case (both packed) isn't.
- ✓ **AC19**: StorePackTest 'a folder in no package is warned about'.
- ✓ **AC20**: StorePackTest private-plugins test with FakeGitHub(private=false): names the plugins a and r, no uploads.
- ✓ **AC21**: StorePackTest 'only changed zips are uploaded…': the unchanged zip is skipped, store.json goes last, two failures then success passes, three failures returns 1.
- ✓ **AC22**: StorePackTest: '--publish not-a-repo' returns 1 with calls == 0.
- ≠ **AC23**: The tests that exist need no books, network or gh, but the narration tests don't exist.
- ✗ **AC24**: No sign of the issue #293 edit. The narrate row can't be ticked.

### Planned tests

- ✗ **BotAvoidEndingsTest.cliAcceptsAvoidEndings**: No test parses or runs the full flag set.
- ≠ **BotAvoidEndingsTest.neverTakesAnEndingWhileAnotherChoiceGoesOn**: In AvoidingEndingsTest, with a stubbed TryChoice.
- ≠ **BotAvoidEndingsTest.takesAnEndingWhenEveryChoiceEnds**: In AvoidingEndingsTest, with a stubbed TryChoice.
- ≠ **BotAvoidEndingsTest.loopMayEndAfterTwentyVisits**: In AvoidingEndingsTest, with a stubbed TryChoice; the visit count isn't checked.
- ✗ **BotAvoidEndingsTest.trialsLeaveNoTrace**: Absent.
- ✗ **BotAvoidEndingsTest.trialDoesNotMoveDice**: Absent.
- ✗ **BotAvoidEndingsTest.fightChoicesUnchanged**: Absent.
- ✗ **NarrationPlanTest**: Absent.
- ✗ **NarrationIndexTest**: Absent.
- ✗ **ModelFilesTest**: Absent.
- ✗ **NarratorTest**: Absent.
- ✗ **NarrateMainTest**: Absent.
- ✗ **FfmpegOpusEncoderTest**: Absent.
- ≠ **StorePackerTest**: Merged into StorePackTest. It lacks the U11 parse of store.json and the no-art-index case.
- ✓ **StorePublisherTest**: Merged into StorePackTest, with FakeGitHub covering AC20–AC22.

### Blocking

- **The narration tool (G6) isn't implemented at all** (`kotlin/reroll-tools/cli`): R12–R22 and AC7–AC14 have no code. There is no NarrationIndex/NarrationPlan/ModelFiles/KokoroSynthesizer/FfmpegOpusEncoder/Narrator/NarrateMain and no `narrate` JavaExec task in reroll-tools/cli/build.gradle.kts, which registers only `storePack`. The owner chose to port all three tools, so section 2 and section 3 of the plan need to be built with their tests.
- **The bot tests stub TryChoice; the real trial and the no-trace guarantees are untested** (`kotlin/reroll-adapters/input/bot/src/commonTest/kotlin/com/yonatankarp/reroll/bot/AvoidingEndingsTest.kt`): AvoidingEndingsTest supplies a fake `TryChoice` that decides by the option's name, so `BoundSession.tried` and `TryChoiceService` never run in a test. The plan's `trialsLeaveNoTrace`, `trialDoesNotMoveDice` (AC5) and `fightChoicesUnchanged` (AC6) are missing. `cliAcceptsAvoidEndings` (AC1: the flag combined with `--smart --rests --difficulty=normal`) is missing too; the tests pass only `--avoid-endings --rests`. Add tests over a real session (StartRunService/AnswerDecisionService with TryChoiceService) for no trace, unchanged dice and fight choices.
- **store.json has its own model, and nothing shows the U11 Store client can read it** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/store/StorePacker.kt`): R29 and AC15 require the Kotlin Store client to parse store.json. The plan says to write it with the U11 client's own StoreIndex/StorePackage serializer and to test that it parses back. Here it is a hand-built map (`format`, `packages`) with a separate StorePackage class, and the test only looks for a `sha256` substring. Write it with the U11 model, or at least parse it with the client's reader in a test.
- **Store tests cover less than the plan's StorePackerTest/StorePublisherTest** (`kotlin/reroll-tools/cli/src/test/kotlin/com/yonatankarp/reroll/tools/StorePackTest.kt`): Untested cases: a folder with no art index packs both pictures (AC18), `store.json` written to `--out` with every field, and the usage message when the root or `--out` is missing (R23). The rest is there but merged into one StorePackTest instead of the plan's StorePackerTest/StorePublisherTest, which is fine.
- **Issue #293's rows aren't ticked, and there are no tools docs**: AC24 isn't done: there's no sign the issue was edited, and the narrate row can't be ticked anyway. The plan's docs changes are also absent: no update to D30 in kotlin/docs/dnd-slices.md and no 'Tools' section listing the tasks and the programs they need.
- **AC1 is changed**: BotCommandLine accepts --avoid-endings and passes TryChoiceService to RandomBot. No test runs it with --smart --difficulty=normal, and the refusal tests were rewritten to use --check.
- **AC2 is changed**: AvoidingEndingsTest 'an ending is taken only without the flag…' passes, but only with a stubbed TryChoice, not the real session trial.
- **AC3 is changed**: AvoidingEndingsTest 'an ending is taken when every choice ends…' uses the stubbed TryChoice.
- **AC4 is changed**: AvoidingEndingsTest loop test uses the stubbed TryChoice. It checks that every run ends at 'fell' but not the ≤21 visit bound.
- **AC5 is missing**: No test for identical inputs and outcomes or for replay equality. BoundSession.tried only has a comment claiming no trace.
- **AC6 is missing**: No test comparing fight-decision choices with and without the flag.
- **AC7 is missing**: No narrate task or NarrateMain.
- **AC8 is missing**: No Narrator or clip writing.
- **AC9 is missing**: No narration planning.
- **AC10 is missing**: No narration planning.
- **AC11 is missing**: No narration index reader.
- **AC12 is missing**: No ModelFiles.
- **AC13 is missing**: No Narrator.
- **AC14 is missing**: No ffmpeg encoder.
- **AC15 is changed**: packStore writes two zips and the index, and zipRefusal checks each zip. But store.json uses its own model, and no test parses it with the U11 Store client.
- **AC18 is changed**: Tagged/untagged pictures, .DS_Store and the 'Left out 1 pictures' line are tested. The no-art-index case (both packed) isn't.
- **AC23 is changed**: The tests that exist need no books, network or gh, but the narration tests don't exist.
- **AC24 is missing**: No sign of the issue #293 edit. The narrate row can't be ticked.
- **BotAvoidEndingsTest.cliAcceptsAvoidEndings is missing**: No test parses or runs the full flag set.
- **BotAvoidEndingsTest.neverTakesAnEndingWhileAnotherChoiceGoesOn is changed**: In AvoidingEndingsTest, with a stubbed TryChoice.
- **BotAvoidEndingsTest.takesAnEndingWhenEveryChoiceEnds is changed**: In AvoidingEndingsTest, with a stubbed TryChoice.
- **BotAvoidEndingsTest.loopMayEndAfterTwentyVisits is changed**: In AvoidingEndingsTest, with a stubbed TryChoice; the visit count isn't checked.
- **BotAvoidEndingsTest.trialsLeaveNoTrace is missing**: Absent.
- **BotAvoidEndingsTest.trialDoesNotMoveDice is missing**: Absent.
- **BotAvoidEndingsTest.fightChoicesUnchanged is missing**: Absent.
- **NarrationPlanTest is missing**: Absent.
- **NarrationIndexTest is missing**: Absent.
- **ModelFilesTest is missing**: Absent.
- **NarratorTest is missing**: Absent.
- **NarrateMainTest is missing**: Absent.
- **FfmpegOpusEncoderTest is missing**: Absent.
- **StorePackerTest is changed**: Merged into StorePackTest. It lacks the U11 parse of store.json and the no-art-index case.

### Suggestions

- **Visits are counted at every pending decision, fights included** (`kotlin/reroll-adapters/input/bot/src/commonMain/kotlin/com/yonatankarp/reroll/bot/RandomBot.kt`): `sceneVisits` goes up for every decision while the run stands in a scene, so a long fight inside a scene can use up its 20 visits before the scene's choice comes. The TS bot also counted pending decisions, but it's worth checking that `standsIn` gives the same keys as TS. A smaller point: `carryingOn` calls `tried` for every option of system decisions too, gets back null and filters nothing. That's harmless but wasted work.

## Round 1: 12 blocking, sent back to the build

2026-12-21 14:54:41 UTC · strong (high), opus

I found four blocking gaps. The three tools are in place: `--avoid-endings` through `Session.tried` and `TryChoiceService`, and narration and store packing/publishing in a new `:reroll-tools:cli` module with the `narrate` and `storePack` tasks. Most criteria are met. The blocking gaps: AC15's "the Kotlin Store client parses it" is never tested (I found no U11 client in this tree). AC4's "at most 21 visits" is neither guaranteed by the code nor asserted. AC13 has no test. AC24 (ticking the rows in issue #293) isn't done yet.

### Acceptance criteria

- ✓ **AC1**: BotCommandLine no longer refuses AVOID_ENDINGS; AvoidEndingsOnDndTest 'the command line takes every flag together' runs `3 goblin-ambush --avoid-endings --smart --rests --difficulty=normal` and gets exit 0 and '3 runs'.
- ✓ **AC2**: AvoidingEndingsTest 'an ending is taken only without the flag…': 50 runs. With the flag, all 50 end at home and none at fell; without it, some end at fell (TryChoice stubbed).
- ✓ **AC3**: AvoidingEndingsTest 'an ending is taken when every choice ends the adventure': Failures 0. RandomBot.carryingOn falls back with `.ifEmpty { choices }`.
- ≠ **AC4**: Filtering stops after MAX_SCENE_VISITS=20 (VisitLimitTest counts 40 trials). After that the pick is random, so the run isn't guaranteed to end by visit 21, and no test asserts at most 21 visits.
- ✓ **AC5**: AvoidEndingsOnDndTest 'trials leave the run…' compares inputs, rolls and story with and without five trials per decision, and replays the run. The command-line test runs twice and gets the same output. BoundSession.tried uses a pure game.step.
- ✓ **AC6**: In RandomBot, tactics answer before carryingOn is reached. BoundSession.tried returns null for Pending.OfSystem. The walk test asserts trials are null wherever tactics suggest an answer.
- ✓ **AC7**: NarrationTest 'no adventure lists them, and an unknown voice writes nothing': exit 0 with 'Adventures: x'; exit 1 with 'Unknown voice xx_none' and no narration folder.
- ✓ **AC8**: NarrationTest 'clips are made once…' uses a stub synth and encoder with the real planning and index writing. Clips are written and listed with 1.0 s. The key format and OggS bytes are only loosely asserted. SpeechTest covers real ffmpeg when it is installed.
- ✓ **AC9**: The same test: the second run reports '0 to read, 3 unchanged, 0 stale'; after A changes, '1 to read, 2 unchanged, 1 stale'. planNarration marks the old key stale and narrate deletes it.
- ✓ **AC10**: The same test seeds af_heart/0a.mp3 and bm_george/0b.mp3. The af_heart MP3 is deleted; the bm_george entry and file remain (4 clips, all existing).
- ✓ **AC11**: NarrationTest 'a key that leaves the folder deletes nothing': `../escape.ogg` is rejected by the CLIP_KEY regex, exit 1, and the sentinel survives.
- ✓ **AC12**: NarrationTest 'a cached model file that doesn't match…': a corrupt cached file is refetched, a good copy isn't fetched, and a bad download throws ToolError (ModelFiles.ensure).
- ≠ **AC13**: Narrator writes only under `root/narration`, and NarrationTest uses a books/adventures/x root, but no test asserts that nothing is written outside it.
- ✓ **AC14**: NarrationTest 'a missing ffmpeg is named…': the second clip uses FfmpegOpusEncoder("no-such-ffmpeg"). The message starts 'ffmpeg is needed' and the index keeps 1 clip.
- ≠ **AC15**: StorePackTest packs an adventure plugin and a rules plugin into two zips, each passing zipRefusal, and StoreOutputTest checks the store.json fields. No Kotlin Store client parses store.json; it is read only with generic documentOf.
- ✓ **AC16**: StorePackTest compares the zips of two packStore runs with assertContentEquals. sha256 is derived from the zip bytes.
- ✓ **AC17**: StorePackTest 'a bad manifest writes nothing': duplicate id, part in two packages, and missing part each give the right message, and the out folder doesn't exist.
- ✓ **AC18**: StorePackTest: only shown.png is packed, untagged = [hidden.png], 'Left out 1 pictures…' is printed, and .DS_Store is excluded. StoreOutputTest: with no index, untagged is empty.
- ✓ **AC19**: StorePackTest 'a folder in no package is warned about': 'In no package: adventures/z'.
- ✓ **AC20**: StorePackTest: a public FakeGitHub refuses, naming 'a, r are marked distribution: private', with no uploads.
- ✓ **AC21**: StorePackTest 'only changed zips are uploaded…': uploads are [two.zip, store.json]; two failures then success passes; three failures gives exit 1.
- ✓ **AC22**: StorePackTest: `--publish not-a-repo` gives exit 1 and FakeGitHub.calls == 0. runStorePack checks REPO before packing.
- ✓ **AC23**: The agreed checks, including Kotlin `check`, pass. The tests use stubs and temp folders and need no books, network, model or gh; the ffmpeg test skips when ffmpeg is absent.
- ✗ **AC24**: Nothing in the change or its evidence shows #293's rows ticked.

### Planned tests

- ✓ **BotAvoidEndingsTest.cliAcceptsAvoidEndings**: AvoidEndingsOnDndTest 'the command line takes every flag together…'
- ✓ **BotAvoidEndingsTest.neverTakesAnEndingWhileAnotherChoiceGoesOn**: AvoidingEndingsTest 'an ending is taken only without the flag…' (Trail fixture, not resource adventures)
- ✓ **BotAvoidEndingsTest.takesAnEndingWhenEveryChoiceEnds**: AvoidingEndingsTest 'an ending is taken when every choice ends the adventure'
- ≠ **BotAvoidEndingsTest.loopMayEndAfterTwentyVisits**: AvoidingEndingsTest's loop test and VisitLimitTest check that runs end and the trial count is 40, but not that start is visited at most 21 times.
- ✓ **BotAvoidEndingsTest.trialsLeaveNoTrace**: AvoidEndingsOnDndTest 'trials leave the run…' (replay is same) and the command line run twice gives the same output.
- ✓ **BotAvoidEndingsTest.trialDoesNotMoveDice**: AvoidEndingsOnDndTest walk with 5 trials per decision; rolls equal.
- ✓ **BotAvoidEndingsTest.fightChoicesUnchanged**: AvoidEndingsOnDndTest asserts trials are null on tactical decisions, so the filter can't change them.
- ✓ **NarrationPlanTest**: Covered through NarrationTest 'clips are made once…' (3 to make, 0/3 unchanged, 1/2/1 after a change, af_heart MP3s stale and bm_george kept).
- ≠ **NarrationIndexTest**: Only the `../escape.ogg` rejection (NarrationTest) and legacy .mp3 acceptance are tested. There is no round trip and no non-hex key case.
- ✓ **ModelFilesTest**: NarrationTest 'a cached model file that doesn't match…'
- ≠ **NarratorTest**: NarrationTest covers AC8, AC9, AC11 and AC14 but has no AC13 check that every written file is under the book adventure root. AC8 assertions on key naming and OggS bytes are absent.
- ✓ **NarrateMainTest**: NarrationTest 'no adventure lists them, and an unknown voice writes nothing' via runNarrate.
- ✓ **FfmpegOpusEncoderTest**: SpeechTest 'ffmpeg writes Ogg Opus, where it is installed' (returns early instead of @EnabledIf).
- ≠ **StorePackerTest**: StorePackTest and StoreOutputTest cover AC16–AC19 and the install check. Parsing store.json with the U11 client's parser is missing.
- ✓ **StorePublisherTest**: StorePackTest's private-plugin, bad-name and upload/retry tests with FakeGitHub.

### Blocking

- **store.json is never parsed by the Kotlin Store client (AC15)** (`kotlin/reroll-tools/cli/src/test/kotlin/com/yonatankarp/reroll/tools/StoreOutputTest.kt`): AC15 requires that the Kotlin Store client (U11) parses store.json. The plan said to reuse U11's own `StoreIndex`/`StorePackage` classes. Instead, `StorePacker.kt` defines its own `StorePackage`/`Plugin` and writes them with `jsonText`. The test only reads the file back with the generic `documentOf` and checks its keys. I found no Store client model that reads store.json under `kotlin/reroll-adapters`; `github-releases` only reads `LatestJson`. Either add a test that runs U11's parser on the output, or, if U11 has no client yet, record that with the owner. Leaving the criterion silently unchecked isn't enough.
- **Loop is not guaranteed to end by the 21st visit, and the test doesn't check it (AC4)** (`kotlin/reroll-adapters/input/bot/src/commonMain/kotlin/com/yonatankarp/reroll/bot/RandomBot.kt`): After 20 visits, `carryingOn` returns every choice and the bot picks at random, so the `loop` choice can still be drawn again and again. The run is not guaranteed to end by the 21st visit, as AC4 requires. `AvoidingEndingsTest`'s loop test only checks that every run ended at `fell` with no failures. `VisitLimitTest` checks the trial count (40), not the visit count. The plan's `loopMayEndAfterTwentyVisits` asserted that `start` is visited at most 21 times. That assertion is missing. Note that R9 (the filter just stops applying) and AC4 (at most 21 visits) disagree. Settle which one holds, then assert it.
- **No test that a book adventure's narration writes only inside its folder (AC13)** (`kotlin/reroll-tools/cli/src/test/kotlin/com/yonatankarp/reroll/tools/NarrationTest.kt`): The plan's NarratorTest was to run narration on a temp `books/adventures/x` root and check that every file written is under that root. `NarrationTest` does use that layout, but no test asserts it. The code writes only under `root/narration`, so this is a missing test, not a bug. Add the check, for example by listing every file under `repository` after a run and asserting each one starts with `root`.
- **Issue #293's rows are not ticked (AC24)**: AC24 requires the three checklist rows in #293 to be ticked, each naming its Gradle task (`:reroll-app:headless:dndBot`, `:reroll-tools:cli:narrate`, `:reroll-tools:cli:storePack`). The plan does this after branch CI is green, and nothing shows it has been done.
- **AC4 is changed**: Filtering stops after MAX_SCENE_VISITS=20 (VisitLimitTest counts 40 trials). After that the pick is random, so the run isn't guaranteed to end by visit 21, and no test asserts at most 21 visits.
- **AC13 is changed**: Narrator writes only under `root/narration`, and NarrationTest uses a books/adventures/x root, but no test asserts that nothing is written outside it.
- **AC15 is changed**: StorePackTest packs an adventure plugin and a rules plugin into two zips, each passing zipRefusal, and StoreOutputTest checks the store.json fields. No Kotlin Store client parses store.json; it is read only with generic documentOf.
- **AC24 is missing**: Nothing in the change or its evidence shows #293's rows ticked.
- **BotAvoidEndingsTest.loopMayEndAfterTwentyVisits is changed**: AvoidingEndingsTest's loop test and VisitLimitTest check that runs end and the trial count is 40, but not that start is visited at most 21 times.
- **NarrationIndexTest is changed**: Only the `../escape.ogg` rejection (NarrationTest) and legacy .mp3 acceptance are tested. There is no round trip and no non-hex key case.
- **NarratorTest is changed**: NarrationTest covers AC8, AC9, AC11 and AC14 but has no AC13 check that every written file is under the book adventure root. AC8 assertions on key naming and OggS bytes are absent.
- **StorePackerTest is changed**: StorePackTest and StoreOutputTest cover AC16–AC19 and the install check. Parsing store.json with the U11 client's parser is missing.

### Suggestions

- **The AC8 test asserts less than the plan's NarratorTest** (`kotlin/reroll-tools/cli/src/test/kotlin/com/yonatankarp/reroll/tools/NarrationTest.kt`): The test checks the clip count (4, including the kept bm_george clip), that the files exist, and one clip's seconds. It doesn't assert that the three new keys are `af_heart/<hex>.ogg`, that each file starts with `OggS`, or that each index entry has the right scene. Asserting the exact key set (`clipFile` of each text) and the scenes would pin AC8 down.
- **No check that the Kotlin game plays `.ogg` clips through this index (R17)** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Narrator.kt`): R17 requires the game to find and play clips through `narration/index.yaml`. An existing test, `PluginStampsTest`, uses a different index shape (`start: 1a2b.ogg`). Nothing in this change shows the game reading the `version`/`clips` shape that narration writes. Either add a test in which the game's reader loads an index this tool wrote, or confirm the game's reader already accepts this shape.
