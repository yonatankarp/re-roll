# Review: Kotlin tools left from the TypeScript CLI: bot --avoid-endings, the narration tool, store packing

| | |
|---|---|
| Ticket | `t-mxx2q9rx-7629` |
| Rounds | 9 |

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

## Round 1: 5 blocking, sent back to the build

2026-12-21 15:28:16 UTC · strong (high), opus

The bot's `--avoid-endings` flag and store packing and publishing are done as the spec asks, with tests for each, though under different test names than the plan gave. The narration tool goes against R18 and AC10 on purpose: when it runs for a voice, it keeps that voice's `.mp3` clips and index entries instead of deleting and replacing them, and its test checks that they stay. Issue #293's checklist (AC24) isn't ticked anywhere in the change.

### Acceptance criteria

- ✓ **AC1**: BotCommandLine now accepts AVOID_ENDINGS. AvoidEndingsOnDndTest 'the command line takes every flag together…' runs `3 goblin-ambush --avoid-endings --smart --rests --difficulty=normal` and gets exit 0 and '3 runs'.
- ✓ **AC2**: AvoidingEndingsTest 'an ending is taken only without the flag…' plays 50 runs: with the flag, none reach 'fell'; without it, some do.
- ✓ **AC3**: AvoidingEndingsTest 'an ending is taken when every choice ends the adventure' reports Failures: 0. RandomBot.carryingOn falls back to all choices with `.ifEmpty { choices }`.
- ✓ **AC4**: MAX_SCENE_VISITS = 20 in RandomBot. VisitLimitTest asserts 40 trials (20 visits × 2 options), and AvoidingEndingsTest's loop test ends all 50 runs at 'fell'.
- ✓ **AC5**: AvoidEndingsOnDndTest 'trials leave the run…' compares inputs, rolls and story with and without 5× trials, then replays. The CLI test also checks that two runs report the same.
- ✓ **AC6**: RandomBot calls the tactics before carryingOn. BoundSession.tried returns null for Pending.OfSystem, and AvoidEndingsOnDndTest asserts tried is null whenever tactics suggest an answer, and that the fights stay the same.
- ✓ **AC7**: NarrationTest 'no adventure lists them, and an unknown voice writes nothing': exit 0 and 'Adventures: x'; with `--voice=xx_none`, exit 1, 'Unknown voice xx_none', and no narration folder.
- ✓ **AC8**: NarrationFilesTest checks the three af_heart/<hash>.ogg clips and the index; NarrationTest checks seconds 1.0. SpeechTest runs the real ffmpeg Opus encoding where ffmpeg is installed.
- ✓ **AC9**: NarrationTest checks 'x, af_heart: 0 to read, 3 unchanged, 0 stale' on a second run, and then '1 to read, 2 unchanged, 1 stale' after a change. Narrator deletes stale files and their entries, though the test doesn't assert the deletion.
- ≠ **AC10**: planNarration excludes `.mp3` keys from stale, so the af_heart MP3 and its index entry stay. NarrationTest asserts `"af_heart/0a.mp3" in clips()`, the opposite of AC10.
- ✓ **AC11**: CLIP_KEY rejects '../escape.ogg'. NarrationTest 'a key that leaves the folder deletes nothing' gets exit 1 and finds the sentinel still there.
- ✓ **AC12**: ModelFiles.ensure; NarrationTest 'a cached model file that doesn't match is fetched again, and a bad download fails'.
- ✓ **AC13**: NarrationFilesTest 'a book adventure's clips…nothing is written outside its folder' checks every changed file is under books/adventures/x.
- ✓ **AC14**: NarrationTest 'a missing ffmpeg is named…': the message starts with 'ffmpeg is needed' and the index lists 1 clip.
- ✓ **AC15**: StorePackTest: one.zip and two.zip, each passing zipRefusal == null. StoreOutputTest checks store.json's fields. No Kotlin Store client parser exists to test against; the test uses the generic documentOf.
- ✓ **AC16**: StorePackTest compares two packStore runs with assertContentEquals.
- ✓ **AC17**: StorePackTest 'a bad manifest writes nothing' covers a duplicate id, a part in two packages and a missing part; the output folder doesn't exist afterwards.
- ✓ **AC18**: StorePackTest's entries exclude hidden.png and .DS_Store, with untagged == [hidden.png] and 'Left out 1 pictures'. StoreOutputTest covers the folder without an index.
- ✓ **AC19**: StorePackTest 'a folder in no package is warned about' sees 'In no package: adventures/z'.
- ✓ **AC20**: StorePackTest 'private plugins never go to a public repository…' names 'a, r' and records no uploads.
- ✓ **AC21**: StorePackTest 'only changed zips are uploaded, retried, with the index last': uploads are [two.zip, store.json] after two failures, and three failures give exit 1.
- ✓ **AC22**: The REPO check runs before packStore and GitHub. StorePackTest asserts 0 calls for 'not-a-repo'.
- ✓ **AC23**: The new tests use stubs and temp folders, and the ffmpeg test returns early when ffmpeg isn't on PATH. The reported checks pass.
- ✗ **AC24**: Nothing shows #293 edited.

### Planned tests

- ✓ **BotAvoidEndingsTest**: Split across AvoidingEndingsTest and VisitLimitTest (bot module, with a stub TryChoice) and AvoidEndingsOnDndTest (headless, real engine). Together they cover cliAcceptsAvoidEndings, never-takes-ending, all-end, loop, trialsLeaveNoTrace, trialDoesNotMoveDice and the fight case.
- ≠ **NarrationPlanTest**: Folded into NarrationTest. The AC10 case asserts the opposite of the plan: af_heart .mp3 keys are kept, not stale.
- ✓ **NarrationIndexTest**: NarrationFilesTest covers the round trip (with a legacy .mp3) and the non-hex key; NarrationTest covers '../escape.ogg'.
- ✓ **ModelFilesTest**: NarrationTest 'a cached model file that doesn't match is fetched again, and a bad download fails'.
- ✓ **NarratorTest**: NarrationTest and NarrationFilesTest cover three clips, a second run reading 0, the ffmpeg failure keeping earlier clips, the escaping key and the book-folder confinement.
- ✓ **NarrateMainTest**: NarrationTest 'no adventure lists them, and an unknown voice writes nothing', through runNarrate's return code.
- ✓ **FfmpegOpusEncoderTest**: SpeechTest 'ffmpeg writes Ogg Opus, where it is installed', which checks PATH instead of using @EnabledIf.
- ✓ **StorePackerTest**: StorePackTest and StoreOutputTest cover AC15 to AC19.
- ✓ **StorePublisherTest**: StorePackTest's publishing cases, with FakeGitHub, cover AC20 to AC22.

### Blocking

- **Narration keeps the chosen voice's .mp3 clips, which R18 and AC10 say to delete** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Narrator.kt`): `planNarration` filters out stale entries with `!file.endsWith(".mp3")`, with the comment "The TypeScript game still plays the .mp3 clips, so they and their entries stay". `NarrationTest` then asserts `"af_heart/0a.mp3" in clips()` and expects 5 clips. The spec says this voice's existing `.mp3` clips are stale: they must be deleted from disk and removed from the index (R18). AC10 says the `af_heart` MP3s are deleted and replaced by `.ogg` clips. The docs note in dnd-slices.md states the same departure. Neither the spec nor the plan agreed to it; the plan expected the `af_heart` `.mp3` keys to be stale. To fix: drop the `.mp3` exclusion, and change the test to assert that the `af_heart` `.mp3` file and its index entry are gone while the `bm_george` ones stay. If the owner wants to keep MP3s for the TypeScript game, that needs a change to the spec, not a quiet departure.
- **Issue #293's rows aren't ticked (AC24)**: Nothing in the change shows the three checklist rows of #293 ticked with the Gradle tasks that replace each tool: `:reroll-app:headless:dndBot`, `:reroll-tools:cli:narrate` and `:reroll-tools:cli:storePack`. The plan does put this after CI goes green, but it has to happen before the work counts as done.
- **AC10 is changed**: planNarration excludes `.mp3` keys from stale, so the af_heart MP3 and its index entry stay. NarrationTest asserts `"af_heart/0a.mp3" in clips()`, the opposite of AC10.
- **AC24 is missing**: Nothing shows #293 edited.
- **NarrationPlanTest is changed**: Folded into NarrationTest. The AC10 case asserts the opposite of the plan: af_heart .mp3 keys are kept, not stale.

### Suggestions

- **AC9's test checks only the printed counts, not that A's old clip is gone** (`kotlin/reroll-tools/cli/src/test/kotlin/com/yonatankarp/reroll/tools/NarrationTest.kt`): After the text changes, the test checks only the line "1 to read, 2 unchanged, 1 stale". It should also assert that the old `af_heart/<hash of First.>.ogg` file and its index entry are removed, and that the new clip is listed.
- **Scene ids are written to index.yaml without escaping** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Narrator.kt`): `writtenIndex` writes `scene: "${clip.scene}"` as it is. A scene id that holds `"` or `\` would make the index unreadable, and the next run would then refuse it. Escape the value, or write it through the YAML library.
- **store.json is checked with a generic parser, not the Store client's** (`kotlin/reroll-tools/cli/src/test/kotlin/com/yonatankarp/reroll/tools/StoreOutputTest.kt`): The repository has no Kotlin Store client that parses store.json yet, so the test only checks the key names through `documentOf`. When U11's client lands, its own parser should read this output in a test, so the two formats can't drift apart.

## Round 1: 7 blocking, sent back to the build

2026-12-21 15:43:03 UTC · strong (high), opus

The bot's `--avoid-endings` flag (G1) and store packing and publishing (G9) are mostly done as the spec and plan ask. The narration tool (G6) does the opposite of R18 and AC10: it keeps the chosen voice's `.mp3` clips and their index entries, and its test checks that they stay. Two more criteria aren't met: AC15's "the Kotlin Store client parses store.json" can't be met because no Kotlin Store client exists yet, and AC24's issue update isn't done yet.

### Acceptance criteria

- ✓ **AC1**: `BotCommandLine` no longer refuses `--avoid-endings`, and `headless/Bot.kt` passes `TryChoiceService`. `AvoidEndingsOnDndTest` runs `3 goblin-ambush --avoid-endings --smart --rests --difficulty=normal`: exit 0 and '3 runs' reported.
- ✓ **AC2**: `AvoidingEndingsTest`, 'an ending is taken only without the flag…': 50 runs with the flag never reach 'fell'; without it, some do. The trial is a stand-in.
- ✓ **AC3**: `AvoidingEndingsTest`, 'an ending is taken when every choice ends the adventure': 'Failures: 0'. `carryingOn` falls back to all choices with `.ifEmpty { choices }`.
- ✓ **AC4**: `RandomBot` has `MAX_SCENE_VISITS = 20` and stops trying after the 20th visit. `VisitLimitTest` counts exactly 40 trials, which is 20 visits of 2 options. In `AvoidingEndingsTest`, the loop test has all 50 runs end at 'fell' with no failures, so none runs to the decision limit.
- ✓ **AC5**: `AvoidEndingsOnDndTest`, 'trials leave the run…': inputs, rolls and story are the same with and without 5 trials before each answer, and the replay is the same. The command-line test gives identical output twice.
- ✓ **AC6**: In `RandomBot`, the tactics answer before `carryingOn` is reached. `BoundSession.tried` returns null for `Pending.OfSystem`. `AvoidEndingsOnDndTest` asserts that trials are null wherever the tactics suggest an answer.
- ✓ **AC7**: `NarrationTest`, 'no adventure lists them, and an unknown voice writes nothing': exit 0 with 'Adventures: x'; exit 1 with 'Unknown voice xx_none'; no narration folder is made.
- ✓ **AC8**: `NarrationFilesTest` and `NarrationTest`: three `af_heart/<hash>.ogg` clips plus `index.yaml`, with 1.0 seconds, using the real planning and index writing and a stand-in encoder. `SpeechTest` checks the real ffmpeg output for OggS and OpusHead when ffmpeg is installed.
- ✓ **AC9**: `NarrationTest`: a second run reports '0 to read, 3 unchanged'; after A's text changes it reports '1 to read, 2 unchanged, 1 stale'. `narrate()` deletes stale files and removes their entries.
- ≠ **AC10**: `planNarration` never counts `.mp3` keys as stale. `NarrationTest` asserts that `af_heart/0a.mp3` stays in the index, the opposite of the criterion.
- ✓ **AC11**: `NarrationTest`, 'a key that leaves the folder deletes nothing': `CLIP_KEY` rejects the key, exit 1, and the sentinel `escape.ogg` still exists.
- ✓ **AC12**: `NarrationTest`: a corrupt cached file is fetched again, a good copy isn't fetched, and a bad download throws `ToolError` (`ModelFiles.ensure`).
- ✓ **AC13**: `NarrationFilesTest`: every file written to the temporary repository is under `books/adventures/x`.
- ✓ **AC14**: `NarrationTest`, 'a missing ffmpeg is named…': message starts 'ffmpeg is needed', and the index lists the 1 clip made before it.
- ≠ **AC15**: Two zips, `store.json` with all fields, and `zipRefusal` == null are checked (`StorePackTest`, `StoreOutputTest`). No Kotlin Store client exists to parse `store.json`; it is read only with the generic `documentOf`.
- ✓ **AC16**: `StorePackTest`: two packs give the same bytes (`assertContentEquals`). Entries are sorted and dated with `timeLocal` 2000-01-01.
- ✓ **AC17**: `StorePackTest`, 'a bad manifest writes nothing': covers a duplicate id, a part in two packages and a missing part, checks each message, and checks the out folder doesn't exist.
- ✓ **AC18**: `StorePackTest`: the zip holds only `shown.png`, untagged is `[hidden.png]`, 'Left out 1 pictures…', and `.DS_Store` is excluded. `StoreOutputTest`: with no index, nothing is untagged.
- ✓ **AC19**: `StorePackTest`, 'a folder in no package is warned about': 'In no package: adventures/z'.
- ✓ **AC20**: `StorePackTest`, 'private plugins never go…': the error names 'a, r', and `FakeGitHub` records no uploads.
- ✓ **AC21**: `StorePackTest`, 'only changed zips are uploaded…': uploads are [two.zip, store.json]; two failures then success passes; 3 failures exits 1.
- ✓ **AC22**: `runStorePack` checks the `REPO` regex before packing. The test with 'not-a-repo' has `FakeGitHub.calls == 0`.
- ✓ **AC23**: The new tests use temporary folders, stand-ins and shipped plugins only. The ffmpeg test returns early when ffmpeg isn't installed. The agreed checks pass; branch CI on all three OSes isn't visible in the diff.
- ✗ **AC24**: The issue #293 checklist update isn't part of the change. By the plan it comes after branch CI passes.

### Planned tests

- ✓ **BotAvoidEndingsTest.cliAcceptsAvoidEndings**: `AvoidEndingsOnDndTest`, 'the command line takes every flag together…'.
- ✓ **BotAvoidEndingsTest.neverTakesAnEndingWhileAnotherChoiceGoesOn**: `AvoidingEndingsTest`, first test (50 runs, with and without the flag).
- ✓ **BotAvoidEndingsTest.takesAnEndingWhenEveryChoiceEnds**: `AvoidingEndingsTest`, second test.
- ✓ **BotAvoidEndingsTest.loopMayEndAfterTwentyVisits**: `AvoidingEndingsTest`, third test, and `VisitLimitTest` (exactly 40 trials).
- ✓ **BotAvoidEndingsTest.trialsLeaveNoTrace**: `AvoidEndingsOnDndTest`: same inputs, rolls and story; the replay is the same.
- ✓ **BotAvoidEndingsTest.trialDoesNotMoveDice**: `AvoidEndingsOnDndTest`: 5 trials before every answer, with rolls compared against a walk with no trials.
- ✓ **BotAvoidEndingsTest.fightChoicesUnchanged**: `AvoidEndingsOnDndTest` asserts trials are null where the tactics answer, so fight choices aren't filtered.
- ≠ **NarrationPlanTest**: Folded into `NarrationTest`. The plan's case 'only the af_heart .mp3 keys are stale' is turned around: the test asserts the af_heart mp3 is kept.
- ✓ **NarrationIndexTest**: `NarrationFilesTest`: round trip including a legacy .mp3 key, and a non-hex key refused. `NarrationTest`: `../escape.ogg` refused.
- ✓ **ModelFilesTest**: `NarrationTest`, 'a cached model file that doesn't match is fetched again…'.
- ✓ **NarratorTest**: `NarrationTest` and `NarrationFilesTest`: three clips, rerun reads 0, encoder failure keeps clip 1, escape key, books root.
- ✓ **NarrateMainTest**: `NarrationTest`, 'no adventure lists them, and an unknown voice writes nothing' (`runNarrate` returns its exit code).
- ✓ **FfmpegOpusEncoderTest**: `SpeechTest`, 'ffmpeg writes Ogg Opus, where it is installed': skips by returning early instead of using `@EnabledIf`.
- ≠ **StorePackerTest**: `StorePackTest` and `StoreOutputTest` cover AC15 to AC19, except parsing with the U11 client's parser, which doesn't exist.
- ✓ **StorePublisherTest**: `StorePackTest`: tests for private plugins and a bad repo name, and for only changed zips being uploaded, retried, with the index last.

### Blocking

- **Narration keeps the chosen voice's .mp3 clips, which R18 and AC10 say must be deleted** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Narrator.kt`): `planNarration` leaves out `.mp3` keys on purpose (`&& !file.endsWith(".mp3")`, with the comment "The TypeScript game still plays the .mp3 clips"). The new Tools note in `dnd-slices.md` says the same. R18 says the voice's clips that are no longer wanted include "that voice's existing `.mp3` clips from the TypeScript tool". AC10 says the `af_heart` MP3s are deleted and replaced by `.ogg`. The plan's `NarrationPlanTest` was to check that only the `af_heart` `.mp3` keys are stale. Instead, `NarrationTest` asserts `"af_heart/0a.mp3" in clips()` and 5 index entries. This leaves the spec without a stated reason; if the owner wants the MP3s kept, that is a spec change for them to make. Fix: drop the `.mp3` exclusion so this voice's MP3s are deleted and removed from the index. Then change the test to assert that `af_heart/0a.mp3` and its file are gone and that `bm_george/0b.mp3` and its file are untouched. Also remove the doc line that says the MP3s are kept.
- **No Kotlin Store client reads store.json, so AC15 can't be checked** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/store/StorePacker.kt`): AC15 and R29 ask that the Kotlin Store client (U11) parse `store.json`. The plan was to reuse that client's `StoreIndex`/`StorePackage` model and serializer. No such client exists in `kotlin/`: a search for StoreIndex, store.json or a Store client finds nothing outside `reroll-tools/cli`. The change defines its own `StorePackage` and writes JSON with `jsonText`. `StoreOutputTest` reads the file back only with the generic `documentOf`, so nothing ties the format to what U11 will read. Either add a client-side reader for this format, shared with the packer and tested against its output, or ask the owner to record that this part of AC15 waits for U11.
- **AC10 is changed**: `planNarration` never counts `.mp3` keys as stale. `NarrationTest` asserts that `af_heart/0a.mp3` stays in the index, the opposite of the criterion.
- **AC15 is changed**: Two zips, `store.json` with all fields, and `zipRefusal` == null are checked (`StorePackTest`, `StoreOutputTest`). No Kotlin Store client exists to parse `store.json`; it is read only with the generic `documentOf`.
- **AC24 is missing**: The issue #293 checklist update isn't part of the change. By the plan it comes after branch CI passes.
- **NarrationPlanTest is changed**: Folded into `NarrationTest`. The plan's case 'only the af_heart .mp3 keys are stale' is turned around: the test asserts the af_heart mp3 is kept.
- **StorePackerTest is changed**: `StorePackTest` and `StoreOutputTest` cover AC15 to AC19, except parsing with the U11 client's parser, which doesn't exist.

### Suggestions

- **The index writer puts scene ids in quotes without escaping them** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Narrator.kt`): `writtenIndex` writes `scene: "${clip.scene}"` as is. A scene id that holds a `"` or a `\` would make an index that doesn't parse, and the next run would then refuse it. Scene ids are simple today, but escaping them, or writing the index with the YAML library, would remove the risk.
- **No test checks with the real engine that a choice into an ending is reported as Ends** (`kotlin/reroll-adapters/input/bot/src/commonTest/kotlin/com/yonatankarp/reroll/bot/AvoidingEndingsTest.kt`): `AvoidingEndingsTest` and `VisitLimitTest` use a stand-in `TryChoice` that answers by option name. `AvoidEndingsOnDndTest` checks only that trials leave no trace and return null on decisions the tactics answer. Nothing runs `BoundSession.tried` on a real story choice that ends the adventure and expects `Trial.Ends`, or on one that goes on and expects `GoesOn`. A small test on a shipped or fixture adventure would cover the real way `tried` decides.
- **--avoid-endings is accepted and does nothing when no TryChoice is wired in** (`kotlin/reroll-adapters/input/bot/src/commonMain/kotlin/com/yonatankarp/reroll/bot/BotCommandLine.kt`): `tryChoice` defaults to null. A `BotCommandLine` built without it accepts the flag and plays as if it weren't given. `headless/Bot.kt` passes `TryChoiceService`, so today's program works. Refusing the flag when `tryChoice` is null, as `--check` is refused when no bands are set, would stop the flag being silently ignored.

## Round 1: 6 blocking, sent back to the build

2026-12-21 18:39:59 UTC · strong (high), opus

The change adds all three tools. Store packing and publishing follow the TypeScript tool closely and are well tested, and the bot's `--avoid-endings` goes through a new `Session.tried`/`TryChoice` use case that calls the same `game.step` as a real answer. One blocking bug: narration reads scene variants from a `variants` key, but adventures write them as `textVariants`, so no variant text of a real adventure is ever narrated (R14). The test fixtures use the same wrong key, so the tests pass anyway. Also, the bot's ending filter is tested only against a stubbed trial, never the engine's own, and issue #293's rows aren't ticked yet.

### Acceptance criteria

- ✓ **AC1**: BotCommandLine no longer refuses `--avoid-endings`. AvoidEndingsOnDndTest's 'the command line takes every flag together…' runs `3 goblin-ambush --avoid-endings --smart --rests --difficulty=normal`, exits 0 and reports '3 runs'.
- ≠ **AC2**: AvoidingEndingsTest's 'an ending is taken only without the flag…' shows the bot's filter over 50 seeds, but with a stub TryChoice. The engine's `BoundSession.tried`, which must find the ending, is never exercised against a real ending choice.
- ✓ **AC3**: AvoidingEndingsTest 'an ending is taken when every choice ends the adventure': Failures: 0. RandomBot.carryingOn falls back to all choices through `ifEmpty { choices }`.
- ✓ **AC4**: Done the way decision 1 says (R9 kept, AC4 reworded): MAX_SCENE_VISITS = 20 in RandomBot. VisitLimitTest counts exactly 40 trials (2 options × 20 visits). The loop test ends every run at 'fell' with 0 failures.
- ✓ **AC5**: AvoidEndingsOnDndTest 'trials leave the run, its dice and its fights as they were…' compares inputs, rolls and story with and without 5× trials, and checks the replay. The command-line run twice gives identical output.
- ✓ **AC6**: RandomBot asks the tactics before the filter. AvoidEndingsOnDndTest asserts that `TryChoiceService` returns null on every decision the tactics answer, so fights are never filtered.
- ✓ **AC7**: NarrationTest 'no adventure lists them, and an unknown voice writes nothing': exit 0 with 'Adventures: x', then 'Unknown voice xx_none' with exit 1 and no narration folder.
- ≠ **AC8**: NarrationFilesTest and NarrationTest check three `af_heart/<hash>.ogg` clips and the index fields, with stubbed speech and encoding, and SpeechTest covers ffmpeg where it is installed. But the variant is read from a `variants` key that real adventures don't use (`textVariants`), so a real scene's variant gets no clip.
- ✓ **AC9**: NarrationTest checks '0 to read, 3 unchanged, 0 stale', then after a change '1 to read, 2 unchanged, 1 stale'. `narrate` deletes stale files and their index entries. The test asserts the counts, not the old file's absence.
- ✓ **AC10**: Per decision 1 (keep the TypeScript .mp3 clips): `planNarration` excludes `.mp3` from stale. NarrationTest asserts `af_heart/0a.mp3` stays, and that `bm_george` is untouched.
- ✓ **AC11**: CLIP_KEY rejects `../escape.ogg`. NarrationTest 'a key that leaves the folder deletes nothing': exit 1 and the sentinel survives.
- ✓ **AC12**: ModelFiles.ensure drops a mismatched cache file and fetches it again, and throws on a bad download. Tested in NarrationTest 'a cached model file that doesn't match…'.
- ✓ **AC13**: NarrationFilesTest 'a book adventure's clips…': every changed file is under `books/adventures/x/narration`.
- ✓ **AC14**: NarrationTest 'a missing ffmpeg is named…': the second clip uses `FfmpegOpusEncoder("no-such-ffmpeg")`; the message starts 'ffmpeg is needed' and the index keeps clip 1.
- ✓ **AC15**: Done the way decision 1 says (parsing check moved to U11). StorePackTest checks two zips, each passing `zipRefusal`. StoreOutputTest checks store.json's id, title, file, size, sha256, parts and plugins.
- ✓ **AC16**: StorePackTest: `assertContentEquals` on two packs; fixed `timeLocal` and sorted entries.
- ✓ **AC17**: StorePackTest 'a bad manifest writes nothing': a duplicate id, a part in two packages and a missing part each give their message, and `--out` doesn't exist afterwards.
- ✓ **AC18**: StorePackTest: the zip holds only shown.png, `untagged` is [hidden.png], and .DS_Store is left out. 'Left out 1 pictures…' is asserted in the in-no-package test. StoreOutputTest: with no index, nothing is untagged.
- ✓ **AC19**: StorePackTest 'a folder in no package is warned about': 'In no package: adventures/z'.
- ✓ **AC20**: StorePackTest 'private plugins never go to a public repository…': the message names 'a, r' and FakeGitHub records no uploads.
- ✓ **AC21**: StorePackTest 'only changed zips are uploaded, retried, with the index last': uploads == [two.zip, store.json] after 2 failures, and 3 failures exit 1.
- ✓ **AC22**: The REPO regex is checked in `runStorePack` before packing. The test asserts `FakeGitHub.calls == 0`.
- ✓ **AC23**: The tests need no books, network, model, gh, or ffmpeg (the ffmpeg test returns early without it), and the agreed checks pass. The three-OS run is CI's to confirm.
- ✗ **AC24**: Issue #293 as read shows only the start comment; nothing shows its three rows ticked with the Gradle task names (`:reroll-app:headless:dndBot`, `:reroll-tools:cli:narrate`, `:reroll-tools:cli:storePack`).

### Planned tests

- ≠ **BotAvoidEndingsTest**: Split into AvoidingEndingsTest, VisitLimitTest and AvoidEndingsOnDndTest. The fork, all-end and loop cases use a stub TryChoice over Trail fixtures, instead of the planned fixture adventures through the real session, so `Session.tried`'s Ends, GoesOn and Rejected are never checked. cliAcceptsAvoidEndings, trialsLeaveNoTrace, trialDoesNotMoveDice and fightChoicesUnchanged are covered in AvoidEndingsOnDndTest.
- ✓ **NarrationPlanTest**: Covered by NarrationTest 'clips are made once…' (3, then 0, then 1 to read with 1 stale). AC10 follows decision 1: mp3s kept.
- ✓ **NarrationIndexTest**: NarrationFilesTest covers the round trip (including a legacy .mp3 key) and refuses a non-hex key. `../escape.ogg` is tested in NarrationTest.
- ✓ **ModelFilesTest**: NarrationTest 'a cached model file that doesn't match is fetched again, and a bad download fails'.
- ✓ **NarratorTest**: NarrationTest and NarrationFilesTest cover three clips, the rerun, the ffmpeg failure keeping clip 1, the escape key, and book-folder confinement. Their fixtures use the wrong `variants` key (see finding).
- ✓ **NarrateMainTest**: NarrationTest 'no adventure lists them, and an unknown voice writes nothing' through `runNarrate`'s return code.
- ✓ **FfmpegOpusEncoderTest**: SpeechTest 'ffmpeg writes Ogg Opus, where it is installed' returns early without ffmpeg instead of @EnabledIf.
- ✓ **StorePackerTest**: StorePackTest and StoreOutputTest. The U11 parse-back is waived by decision 1.
- ✓ **StorePublisherTest**: StorePackTest's publish tests with FakeGitHub cover AC20, AC21 and AC22.

### Blocking

- **narratedTexts reads `variants`, but scenes write their text variants as `textVariants`** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Narrator.kt`): `narratedTexts` takes `scene["variants"]`. The adventure format uses `textVariants` (see `plugins/adventures/haunted-house/scenes.yaml` line 20, and `SceneDraft.kt`'s `defaulted("textVariants", …)`). A real adventure's variant texts are therefore never narrated, which breaks R14, while the game's `presentationOf` still looks up `narration/af_heart/<hash>.ogg` for every variant. NarrationTest and NarrationFilesTest pass only because their fixtures write `variants:` too. Fix: read `textVariants`, or better, read scenes through the Kotlin adventure loader the game uses. Change the fixtures to the real key, so the AC8 test (two scenes plus one variant gives three clips) checks the real format.
- **The engine's trial (`BoundSession.tried`) is never tested for Ends, GoesOn or Rejected** (`kotlin/reroll-adapters/input/bot/src/commonTest/kotlin/com/yonatankarp/reroll/bot/AvoidingEndingsTest.kt`): The plan's BotAvoidEndingsTest was to run fixture adventures (`avoid-endings-fork`, `-all-end`, `-loop`) through the real session. AvoidingEndingsTest and VisitLimitTest instead pass a stub `TryChoice` that calls any option whose id starts with `end` an ending. AvoidEndingsOnDndTest checks only that trials leave no trace, and that they return null on decisions the tactics answer. No test shows that `Session.tried` reports `Ends` for a choice that ends the story, `GoesOn` for one that doesn't, or `Rejected` for a refused answer (R6, R10, AC2). If `story.ended` were read from the wrong state, every test would still pass. Fix: add a test that runs `TryChoiceService` on a real session with a known ending choice and a known going-on choice, for example on a test-kit or d6 adventure, or the plan's fixture adventures.
- **AC2 is changed**: AvoidingEndingsTest's 'an ending is taken only without the flag…' shows the bot's filter over 50 seeds, but with a stub TryChoice. The engine's `BoundSession.tried`, which must find the ending, is never exercised against a real ending choice.
- **AC8 is changed**: NarrationFilesTest and NarrationTest check three `af_heart/<hash>.ogg` clips and the index fields, with stubbed speech and encoding, and SpeechTest covers ffmpeg where it is installed. But the variant is read from a `variants` key that real adventures don't use (`textVariants`), so a real scene's variant gets no clip.
- **AC24 is missing**: Issue #293 as read shows only the start comment; nothing shows its three rows ticked with the Gradle task names (`:reroll-app:headless:dndBot`, `:reroll-tools:cli:narrate`, `:reroll-tools:cli:storePack`).
- **BotAvoidEndingsTest is changed**: Split into AvoidingEndingsTest, VisitLimitTest and AvoidEndingsOnDndTest. The fork, all-end and loop cases use a stub TryChoice over Trail fixtures, instead of the planned fixture adventures through the real session, so `Session.tried`'s Ends, GoesOn and Rejected are never checked. cliAcceptsAvoidEndings, trialsLeaveNoTrace, trialDoesNotMoveDice and fightChoicesUnchanged are covered in AvoidEndingsOnDndTest.

### Suggestions

- **A malformed scenes.yaml escapes as a stack trace** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Narrator.kt`): `narratedTexts` calls `documentOf(file.readText())` directly. A YAML parse error is neither a `ToolError` nor an `IOException`, so `runNarrate` doesn't catch it and the tool prints a stack trace, against R3. Wrap it the way `yamlMap` does.
- **Every package is zipped in memory at once** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/store/StorePacker.kt`): `packStore` keeps every zip as a `ByteArray` in `zips` until all are written, and `size` is an `Int`. A real book store several GB in total could exhaust the JavaExec heap. A single package over 2 GB can't fit in a ByteArray at all. Either failure would show as a JVM error with a stack trace rather than a plain message. Consider zipping each package to a temp file under `--out` that is moved into place only after every check passes, or at least catch `OutOfMemoryError` and give a plain message.

## Round 2: 1 blocking, sent back to the build

2026-12-21 18:52:23 UTC · strong (high), opus

The change now does what the spec, plan and decisions ask for all three tools. Narration reads `textVariants`, and the new TrialOnFixturesTest runs `Session.tried` and the bot on real d6 fixture adventures (fork, all-end, loop) for Ends, GoesOn and Rejected. The one remaining block is AC24: issue #293 still shows only the start comment, so its three rows aren't ticked yet.

### Acceptance criteria

- ✓ **AC1**: BotCommandLine accepts `--avoid-endings` and passes TryChoiceService through `botCommandLine`. AvoidEndingsOnDndTest 'the command line takes every flag together…' runs `3 goblin-ambush --avoid-endings --smart --rests --difficulty=normal`: exit 0 and '3 runs'.
- ✓ **AC2**: TrialOnFixturesTest 'the bot takes an ending beside a way on only without the flag': 50 runs on the real `fork` adventure give `{"home":50}` with the flag and some `fell` without it. 'a trial tells an ending from going on…' checks that `TryChoiceService` returns Ends for the ending choice and GoesOn for the other.
- ✓ **AC3**: TrialOnFixturesTest: `all-end` with `--avoid-endings` reports 'Failures: 0'. `RandomBot.carryingOn` falls back with `.ifEmpty { choices }`.
- ✓ **AC4**: Reworded per decision 1 (R9 kept). TrialOnFixturesTest: `loop` with the flag gives `{"fell":50}` and no tooLong. VisitLimitTest shows trials stop after 20 visits (40 trials).
- ✓ **AC5**: AvoidEndingsOnDndTest 'trials leave the run…': inputs, rolls and story match a walk without trials, and the replay is `same`. The command-line test checks two runs report identically. `tried` uses the same `game.step(state, Input.Answer…)` as `answer` and keeps no result.
- ✓ **AC6**: `tried` returns null for Pending.OfSystem, so tactical decisions are never filtered. The tactics answer before `carryingOn`. AvoidEndingsOnDndTest asserts null trials wherever the tactics suggest.
- ✓ **AC7**: NarrationTest 'no adventure lists them, and an unknown voice writes nothing': 'Adventures: x' and exit 0, then 'Unknown voice xx_none', exit 1 and no narration folder.
- ✓ **AC8**: `narratedTexts` now reads `textVariants`. NarrationFilesTest uses `textVariants` and checks three `af_heart/<hash>.ogg` clips plus index.yaml, with the index read back (scene, voice and seconds are required by `readNarrationIndex`). NarrationTest checks seconds 1.0. SpeechTest covers real ffmpeg where it is installed.
- ✓ **AC9**: NarrationTest 'clips are made once…': the rerun gives '0 to read, 3 unchanged, 0 stale', and the changed text gives '1 to read, 2 unchanged, 1 stale'.
- ✓ **AC10**: Done per decision 1: `.mp3` clips are kept while TypeScript reads them. `planNarration` excludes `.mp3` from stale. NarrationTest checks that `af_heart/0a.mp3` and the bm_george entries remain.
- ✓ **AC11**: CLIP_KEY full-match refuses `../escape.ogg`. NarrationTest 'a key that leaves the folder deletes nothing': exit 1 and the sentinel survives.
- ✓ **AC12**: `ModelFiles.ensure` drops and refetches a mismatched cached file and throws on a bad download. NarrationTest 'a cached model file that doesn't match…'.
- ✓ **AC13**: NarrationFilesTest 'a book adventure's clips…' checks every changed file is under `books/adventures/x`.
- ✓ **AC14**: NarrationTest 'a missing ffmpeg is named…' uses `FfmpegOpusEncoder("no-such-ffmpeg")` on the second clip: the message starts 'ffmpeg is needed' and the index keeps 1 clip.
- ✓ **AC15**: StorePackTest: an adventure and a rules plugin give one.zip and two.zip, each passing `zipRefusal`. StoreOutputTest checks store.json's keys (id, title, file, size, sha256, parts, plugins). Decision 1 waives the U11 parse check.
- ✓ **AC16**: StorePackTest packs twice; `assertContentEquals` on each zip, with fixed `timeLocal` and sorted entries.
- ✓ **AC17**: StorePackTest 'a bad manifest writes nothing': duplicate id, a part in two packages and a missing part each give the named message, exit 1 and no `--out`.
- ✓ **AC18**: StorePackTest packs only shown.png, leaves hidden.png untagged and never packs `.DS_Store`. 'Left out 1 pictures…' is printed. StoreOutputTest packs both pictures when there is no index.
- ✓ **AC19**: StorePackTest 'a folder in no package is warned about': 'In no package: adventures/z'.
- ✓ **AC20**: StorePackTest: a public FakeGitHub refuses with 'a, r are marked distribution: private' and records no uploads.
- ✓ **AC21**: StorePackTest 'only changed zips are uploaded…': uploads are [two.zip, store.json], two failures then success passes, and three failures give exit 1.
- ✓ **AC22**: StorePackTest: `--publish not-a-repo` gives exit 1 and `calls == 0`. The REPO check runs before `packStore`.
- ✓ **AC23**: All new tests use temp dirs and fakes, and the ffmpeg test returns early without ffmpeg. The agreed checks, including Kotlin `check`, pass.
- ✗ **AC24**: Issue #293 as read shows only the agent-start comment. The three rows aren't ticked with `:reroll-app:headless:dndBot`, `:reroll-tools:cli:narrate` and `:reroll-tools:cli:storePack`.

### Planned tests

- ✓ **BotAvoidEndingsTest**: Split across AvoidingEndingsTest, VisitLimitTest, AvoidEndingsOnDndTest and the new TrialOnFixturesTest. TrialOnFixturesTest builds the fork, all-end and loop fixture adventures on the d6 rules and runs them through the real session and bot. It also checks TryChoiceService's Ends, GoesOn and Rejected directly. cliAcceptsAvoidEndings, trialsLeaveNoTrace, trialDoesNotMoveDice and fightChoicesUnchanged are covered in AvoidEndingsOnDndTest.
- ✓ **NarrationPlanTest**: Covered by NarrationTest 'clips are made once…' (3, then 0, then 1 to read with 1 stale). AC10 follows decision 1: mp3s kept.
- ✓ **NarrationIndexTest**: NarrationFilesTest covers the round trip (including a legacy .mp3 key) and refuses a non-hex key. `../escape.ogg` is tested in NarrationTest.
- ✓ **ModelFilesTest**: NarrationTest 'a cached model file that doesn't match is fetched again, and a bad download fails'.
- ✓ **NarratorTest**: NarrationTest and NarrationFilesTest cover three clips, the rerun, the ffmpeg failure keeping clip 1, the escape key and book-folder confinement. Their fixtures now use the real `textVariants` key.
- ✓ **NarrateMainTest**: NarrationTest 'no adventure lists them, and an unknown voice writes nothing' checks `runNarrate`'s return code.
- ✓ **FfmpegOpusEncoderTest**: SpeechTest 'ffmpeg writes Ogg Opus, where it is installed' returns early without ffmpeg instead of using @EnabledIf.
- ✓ **StorePackerTest**: StorePackTest and StoreOutputTest. The U11 parse-back is waived by decision 1.
- ✓ **StorePublisherTest**: StorePackTest's publish tests with FakeGitHub cover AC20, AC21 and AC22.

### Previous round

- ✓ fixed: **narratedTexts reads `variants`, but scenes write their text variants as `textVariants`**: `narratedTexts` now reads `scene["textVariants"]`, and NarrationTest and NarrationFilesTest write `textVariants:` with a `when:`, as real adventures do.
- ✓ fixed: **The engine's trial (`BoundSession.tried`) is never tested for Ends, GoesOn or Rejected**: TrialOnFixturesTest 'a trial tells an ending from going on, and a refused answer from both' runs TryChoiceService on a real d6 session and checks Ends, GoesOn, Rejected and unchanged inputs.
- ● still open (suggestion): **A malformed scenes.yaml escapes as a stack trace**: `narratedTexts` still calls `documentOf(file.readText())` directly. A YAML parse error is neither ToolError nor IOException, so `runNarrate` doesn't catch it.
- ● still open (suggestion): **Every package is zipped in memory at once**: `packStore` still keeps every zip as a ByteArray in `zips`, and `StorePackage.size` is still an Int.
- ✓ fixed: **AC2 is changed**: TrialOnFixturesTest runs 50 seeds on the real `fork` adventure with and without the flag through `botCommandLine` and TryChoiceService.
- ✓ fixed: **AC8 is changed**: Variants are read from `textVariants`, and the three-clip test uses that key.
- ● still open (blocking): **AC24 is missing**: Issue #293 still shows only the start comment, with no ticked rows naming the Gradle tasks.
- ✓ fixed: **BotAvoidEndingsTest is changed**: TrialOnFixturesTest adds the planned fork, all-end and loop fixture adventures through the real session, including Ends, GoesOn and Rejected.

### Blocking

- **AC24 is missing**: Issue #293 as read shows only the start comment; nothing shows its three rows ticked with the Gradle task names (`:reroll-app:headless:dndBot`, `:reroll-tools:cli:narrate`, `:reroll-tools:cli:storePack`).

### Suggestions

- **Stale clips are picked by the entry's voice field, not by the voice in the key** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Narrator.kt`): `planNarration` treats an entry as stale when `clip.voice == voice`, and `narrate` then deletes `folder.resolve(file)`. If a hand-edited or corrupted index has a key like `bm_george/<hash>.ogg` whose `voice:` says `af_heart`, an `af_heart` run deletes another voice's file. That goes against R18's rule that other voices are left alone. Reading the voice from the key (`file.substringBefore('/') == voice`), or refusing an index whose key and voice disagree in `readNarrationIndex`, would close this.
- **A malformed scenes.yaml escapes as a stack trace** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Narrator.kt`): `narratedTexts` calls `documentOf(file.readText())` directly. A YAML parse error is neither a `ToolError` nor an `IOException`, so `runNarrate` doesn't catch it and the tool prints a stack trace, against R3. Wrap it the way `yamlMap` does.
- **Every package is zipped in memory at once** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/store/StorePacker.kt`): `packStore` keeps every zip as a `ByteArray` in `zips` until all are written, and `size` is an `Int`. A real book store several GB in total could exhaust the JavaExec heap. A single package over 2 GB can't fit in a ByteArray at all. Either failure would show as a JVM error with a stack trace rather than a plain message. Consider zipping each package to a temp file under `--out` that is moved into place only after every check passes, or at least catch `OutOfMemoryError` and give a plain message.

## Round 1: 1 blocking, sent back to the build

2026-12-21 18:59:45 UTC · strong (high), opus

The change ports all three tools. The bot now accepts `--avoid-endings`, trying each option through `Session.tried`/`TryChoiceService` with a 20-visit cap. The `:reroll-tools:cli` module adds the `narrate` and `storePack` Gradle tasks, with stubbed tests covering nearly every criterion. The owner's decisions are followed (`.mp3` clips are kept, no Store client parse check, AC24 left for after the merge). One R3 gap blocks: a malformed `scenes.yaml` crashes narration with a stack trace.

### Acceptance criteria

- ✓ **AC1**: BotCommandLine accepts AVOID_ENDINGS and passes `tryChoice` to RandomBot. AvoidEndingsOnDndTest's command-line test runs `3 goblin-ambush --avoid-endings --smart --rests --difficulty=normal` and gets exit 0 and 'goblin-ambush: 3 runs'.
- ✓ **AC2**: TrialOnFixturesTest 'the bot takes an ending beside a way on only without the flag' runs 50 seeds on fork: `{"home":50}` with the flag, and 'fell' appears without it. AvoidingEndingsTest checks the same with a stub TryChoice.
- ✓ **AC3**: `RandomBot.carryingOn` falls back with `.ifEmpty { choices }`. TrialOnFixturesTest all-end and AvoidingEndingsTest both report 'Failures: 0'.
- ✓ **AC4**: MAX_SCENE_VISITS = 20, counted per `standsIn`. VisitLimitTest asserts exactly 40 trials (20 visits × 2 options). The loop fixture ends at fell for all 50 runs, never too long. AC4's rewording is per decision 1.
- ✓ **AC5**: BoundSession.tried steps a copy of the state. AvoidEndingsOnDndTest walks goblin-ambush with 5 trials per decision: inputs, rolls and story are equal and the replay is the same. The command line run twice gives identical reports. TrialOnFixturesTest checks that inputs stay at 1 after trials.
- ✓ **AC6**: RandomBot asks `tactics` before `carryingOn` (lazy elvis). `tried` returns null for Pending.OfSystem, and AvoidEndingsOnDndTest asserts null trials wherever the tactics suggest an answer. There is no bot-level with/without comparison (see suggestion).
- ✓ **AC7**: NarrationTest 'no adventure lists them, and an unknown voice writes nothing': exit 0 with 'Adventures: x'; then exit 1, 'Unknown voice xx_none', and no narration folder.
- ✓ **AC8**: NarrationFilesTest checks three af_heart/<textHash>.ogg files and the index keys. NarrationTest checks seconds of 1.0. The stub encoder writes OggS/OpusHead, and SpeechTest's ffmpeg test runs when ffmpeg is installed.
- ✓ **AC9**: NarrationTest checks '0 to read, 3 unchanged, 0 stale' on the second run and '1 to read, 2 unchanged, 1 stale' after A changes. `narrate` deletes the stale file and its index entry.
- ✓ **AC10**: Per decision 1, `.mp3` clips are kept: `planNarration` excludes them from stale. NarrationTest asserts af_heart/0a.mp3 is still listed, the bm_george entry is left alone, and the .ogg clips are added (5 entries).
- ✓ **AC11**: `CLIP_KEY` rejects `../escape.ogg` while the index is read, before any delete. NarrationTest checks exit 1 and that the sentinel at root/escape.ogg survives.
- ✓ **AC12**: ModelFiles.ensure drops a mismatching cached file and fetches it again, and throws a ToolError on a bad download. Covered by NarrationTest's model-file test. KokoroSynthesizer calls ensure before any synthesis.
- ✓ **AC13**: NarrationFilesTest checks that every changed file under the temp repo is under books/adventures/x/narration.
- ✓ **AC14**: NarrationTest 'a missing ffmpeg is named…': exit 1, the message starts 'ffmpeg is needed', and the index still lists 1 clip, because it is saved after each clip.
- ✓ **AC15**: StorePackTest: one.zip and two.zip, each with a null `zipRefusal`. StoreOutputTest: store.json has format and id/title/file/size/sha256/parts/plugins. Per decision 1, the Store client parse check is left to U11.
- ✓ **AC16**: StorePackTest packs twice and checks `assertContentEquals` on each zip. Entries are sorted and timeLocal is fixed.
- ✓ **AC17**: StorePackTest 'a bad manifest writes nothing' covers a duplicate id, a part in two packages and a missing part, each with its message and no --out folder.
- ✓ **AC18**: StorePackTest: the zip holds only shown.png, untagged lists hidden.png, the output says 'Left out 1 pictures…', and .DS_Store isn't packed. StoreOutputTest: with no index, both pictures are packed.
- ✓ **AC19**: StorePackTest 'a folder in no package is warned about' checks 'In no package: adventures/z'.
- ✓ **AC20**: StorePackTest with a public FakeGitHub: exit 1, the message names 'a, r are marked distribution: private', and nothing is uploaded.
- ✓ **AC21**: StorePackTest 'only changed zips are uploaded, retried, with the index last': uploads are [two.zip, store.json] after 2 failures, and 3 failures give exit 1.
- ✓ **AC22**: runStorePack checks REPO before packing. StorePackTest checks that 'not-a-repo' gives exit 1 with 0 FakeGitHub calls.
- ✓ **AC23**: The agreed checks, including `gradlew check`, pass. The tests use temp dirs, stubs for speech, ffmpeg and gh, and a ffmpeg-gated real-encoder test.
- ✓ **AC24**: Per decision 3, the owner ticks the #293 rows after merge; not blocking.

### Planned tests

- ✓ **BotAvoidEndingsTest.cliAcceptsAvoidEndings**: AvoidEndingsOnDndTest 'the command line takes every flag together…' (3 runs, exit 0). CommandLineArgumentsTest and BotProgramTest no longer expect a refusal.
- ✓ **BotAvoidEndingsTest.neverTakesAnEndingWhileAnotherChoiceGoesOn**: TrialOnFixturesTest 'the bot takes an ending beside a way on only without the flag' and AvoidingEndingsTest 'an ending is taken only without the flag…' (50 runs).
- ✓ **BotAvoidEndingsTest.takesAnEndingWhenEveryChoiceEnds**: TrialOnFixturesTest (all-end) and AvoidingEndingsTest 'an ending is taken when every choice ends the adventure'.
- ✓ **BotAvoidEndingsTest.loopMayEndAfterTwentyVisits**: VisitLimitTest (exactly 40 trials), TrialOnFixturesTest loop → fell:50, and AvoidingEndingsTest loop with Failures: 0.
- ✓ **BotAvoidEndingsTest.trialsLeaveNoTrace**: AvoidEndingsOnDndTest: inputs, rolls and story are equal with and without trials, the replay is the same, and the command-line report is the same twice.
- ✓ **BotAvoidEndingsTest.trialDoesNotMoveDice**: AvoidEndingsOnDndTest walks with 5 trials per decision and compares rolls and state with a plain walk. TrialOnFixturesTest checks that inputs are unchanged.
- ✓ **BotAvoidEndingsTest.fightChoicesUnchanged**: AvoidEndingsOnDndTest asserts that every tactically suggested decision gives null trials (never filtered) and that trials don't alter the walk on goblin-ambush. A session-level form of the comparison.
- ✓ **NarrationPlanTest**: In NarrationTest: 3 to make, 0 to read and 3 unchanged on rerun, 1 to read and 1 stale after a change. The mp3 case follows decision 1: af_heart and bm_george .mp3 files are both kept.
- ✓ **NarrationIndexTest**: NarrationFilesTest: a round trip including a legacy .mp3 key, the non-hex key 'af_heart/road.ogg' refused, and `../escape.ogg` refused in NarrationTest.
- ✓ **ModelFilesTest**: NarrationTest 'a cached model file that doesn't match is fetched again, and a bad download fails'.
- ✓ **NarratorTest**: NarrationTest and NarrationFilesTest cover three clips with OggS/OpusHead and 1.0 seconds, a rerun with 0 to read, the ffmpeg failure keeping clip 1, the ../escape.ogg sentinel, and the books root (AC13).
- ✓ **NarrateMainTest**: NarrationTest 'no adventure lists them, and an unknown voice writes nothing' through `runNarrate`, which returns a code.
- ✓ **FfmpegOpusEncoderTest**: SpeechTest 'ffmpeg writes Ogg Opus, where it is installed' (PATH check instead of @EnabledIf).
- ✓ **StorePackerTest**: StorePackTest and StoreOutputTest cover AC15–AC19: install check, byte-equal zips, the three manifest errors with no --out, the tagged/untagged/hidden cases, and the warning for a folder in no package.
- ✓ **StorePublisherTest**: StorePackTest with FakeGitHub: public repo with private plugins, unchanged zip skipped with store.json last, 2 failures then success, 3 failures, and not-a-repo with no calls.

### Blocking

- **A malformed scenes.yaml ends narration with a stack trace, against R3** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Narrator.kt`): `narratedTexts` calls `documentOf(file.readText())` directly. snakeyaml's parse exception is a RuntimeException, so `runNarrate` doesn't catch it: it only catches `ToolError` and `IOException`. A scenes file that doesn't parse therefore escapes `main` with a stack trace. R3 requires a plain message and a non-zero exit for invalid input. The fix is to read the file through the same wrapper `yamlMap` uses (catch `Exception`, throw `ToolError("$file can't be read: …")`), or to add a list-returning sibling of `yamlMap` and use it here.

### Suggestions

- **Every zip is built and held in memory at once** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/store/StorePacker.kt`): `packStore` keeps each package as a `ByteArray` in `zips` until all of them are written. A book store with a lot of art needs heap for the sum of all packages. A single package over 2 GB can't be built at all, because a `ByteArray` can't hold it, even though the install check allows up to 4 GB. Writing each zip to a temp file and checking and hashing it from there would remove both limits while keeping 'nothing written to --out on failure'.
- **AC6 is shown at the session level, not by running the bot with and without the flag** (`kotlin/reroll-app/headless/src/jvmTest/kotlin/com/yonatankarp/reroll/headless/AvoidEndingsOnDndTest.kt`): The test checks that trials return null wherever the tactics suggest an answer, and that trials don't change the run. Together with `RandomBot` asking the tactics before it filters, this gives AC6. But no test runs `RandomBot` with `--smart` both with and without `--avoid-endings` and compares the fight answers. If the order in `RandomBot` were ever changed, nothing would catch it. A short comparison like the plan's `fightChoicesUnchanged` would close that gap.

## Round 2: passed

2026-12-21 19:04:32 UTC · strong (high), opus

The change does what the spec and plan ask, with the owner's decisions applied: .mp3 clips are kept (decision 1), AC15 has no U11 parsing check (decision 1), and AC24 is ticked after the merge (decision 3). Last round's blocking finding is fixed: `narratedTexts` now reads through `yamlDocument`, which wraps parse failures in `ToolError`, and `NarrationBadInputTest` covers this. The two suggestions from last round are still open. I found nothing new that blocks.

### Acceptance criteria

- ✓ **AC1**: BotCommandLine now accepts AVOID_ENDINGS and passes it on as `tryChoice` to RandomBot. AvoidEndingsOnDndTest 'the command line takes every flag together…' runs `3 goblin-ambush --avoid-endings --smart --rests --difficulty=normal` and gets exit 0 and '3 runs'.
- ✓ **AC2**: TrialOnFixturesTest 'the bot takes an ending beside a way on only without the flag' (50 runs: home:50 with the flag, some fell without it), and AvoidingEndingsTest 'an ending is taken only without the flag…'.
- ✓ **AC3**: `RandomBot.carryingOn` uses `.ifEmpty { choices }`. TrialOnFixturesTest checks all-end gives 'Failures: 0', and so does AvoidingEndingsTest 'an ending is taken when every choice ends the adventure'.
- ✓ **AC4**: MAX_SCENE_VISITS = 20, keyed on `standsIn`. VisitLimitTest checks exactly 40 trials (20 visits × 2 options). The loop fixture ends at fell:50 with no failures. AC4's wording was changed by decision 1.
- ✓ **AC5**: `BoundSession.tried` steps a copy through `game.step` and doesn't keep the result. AvoidEndingsOnDndTest compares inputs, rolls and story with and without 5 trials per decision, checks that `replayed()` is the same, and runs the command line twice with identical reports.
- ✓ **AC6**: `tried` returns null for Pending.OfSystem, and the tactics answer before `carryingOn` is called. AvoidEndingsOnDndTest asserts null trials wherever the tactics suggest an answer. This is shown at the session level only (see the open suggestion).
- ✓ **AC7**: NarrationTest 'no adventure lists them, and an unknown voice writes nothing': exit 0 with 'Adventures: x', then 'Unknown voice xx_none', exit 1, and no narration folder.
- ✓ **AC8**: NarrationFilesTest and NarrationTest use a stand-in encoder that writes OggS/OpusHead. Three af_heart/<hash>.ogg clips are written, the index lists them with 1.0 seconds, and the real planning, naming and index code runs. SpeechTest runs real ffmpeg where it is installed.
- ✓ **AC9**: NarrationTest: a rerun reports '0 to read, 3 unchanged'. After a change it reports '1 to read, 2 unchanged, 1 stale', and the stale file and its entry are removed in `narrate`.
- ✓ **AC10**: Done as decision 1 asks: `planNarration` excludes .mp3 from stale, so af_heart and bm_george .mp3 files and entries stay, and new .ogg clips are added. NarrationTest checks this.
- ✓ **AC11**: CLIP_KEY rejects `../escape.ogg` in `readNarrationIndex` before anything is deleted. NarrationTest 'a key that leaves the folder deletes nothing' checks that the sentinel survives.
- ✓ **AC12**: `ModelFiles.ensure` drops a cached file that doesn't match and fetches it again, and throws on a bad download. NarrationTest 'a cached model file that doesn't match…' checks all three cases.
- ✓ **AC13**: NarrationFilesTest 'a book adventure's clips…' checks that every changed file is under books/adventures/x.
- ✓ **AC14**: NarrationTest 'a missing ffmpeg is named…' uses FfmpegOpusEncoder('no-such-ffmpeg'). The message starts 'ffmpeg is needed' and the index keeps 1 clip.
- ✓ **AC15**: StorePackTest and StoreOutputTest check two zips, every store.json field and `zipRefusal` == null. Per decision 1 there is no U11 parsing check.
- ✓ **AC16**: StorePackTest compares two packs with assertContentEquals. Zips use a fixed `timeLocal` and sorted entries.
- ✓ **AC17**: StorePackTest 'a bad manifest writes nothing' covers the three messages and checks that --out doesn't exist.
- ✓ **AC18**: StorePackTest checks that only shown.png is packed, untagged == [hidden.png], 'Left out 1 pictures…' is printed and .DS_Store is excluded. StoreOutputTest checks that with no index both pictures are packed.
- ✓ **AC19**: StorePackTest 'a folder in no package is warned about' gets 'In no package: adventures/z'.
- ✓ **AC20**: StorePackTest with FakeGitHub(private=false) names a and r, and no upload happens.
- ✓ **AC21**: StorePackTest 'only changed zips are uploaded…': the uploads are [two.zip, store.json], 2 failures then success passes, and 3 failures exit 1.
- ✓ **AC22**: StorePackTest: `not-a-repo` gives exit 1 with FakeGitHub.calls == 0. The REPO regex is checked before packing.
- ✓ **AC23**: No test needs books, network, the model, gh or ffmpeg (the ffmpeg test returns early without it). The agreed checks pass.
- ✓ **AC24**: Post-merge step per decision 3: the owner ticks the three rows after the merge, and the review isn't blocked on it.

### Planned tests

- ✓ **BotAvoidEndingsTest.cliAcceptsAvoidEndings**: AvoidEndingsOnDndTest 'the command line takes every flag together…' (3 runs, exit 0). CommandLineArgumentsTest and BotProgramTest no longer expect the refusal.
- ✓ **BotAvoidEndingsTest.neverTakesAnEndingWhileAnotherChoiceGoesOn**: TrialOnFixturesTest 'the bot takes an ending beside a way on only without the flag' and AvoidingEndingsTest 'an ending is taken only without the flag…' (50 runs).
- ✓ **BotAvoidEndingsTest.takesAnEndingWhenEveryChoiceEnds**: TrialOnFixturesTest (all-end) and AvoidingEndingsTest 'an ending is taken when every choice ends the adventure'.
- ✓ **BotAvoidEndingsTest.loopMayEndAfterTwentyVisits**: VisitLimitTest (exactly 40 trials), TrialOnFixturesTest loop → fell:50, and AvoidingEndingsTest loop with Failures: 0.
- ✓ **BotAvoidEndingsTest.trialsLeaveNoTrace**: AvoidEndingsOnDndTest: inputs, rolls and story are equal with and without trials, the replay is the same, and the command-line report is the same twice.
- ✓ **BotAvoidEndingsTest.trialDoesNotMoveDice**: AvoidEndingsOnDndTest walks with 5 trials per decision and compares rolls and state with a plain walk. TrialOnFixturesTest checks that inputs are unchanged after trials.
- ✓ **BotAvoidEndingsTest.fightChoicesUnchanged**: AvoidEndingsOnDndTest asserts that every tactically suggested decision gives null trials, so it is never filtered, and that trials don't alter the walk on goblin-ambush. This is a session-level form of the comparison.
- ✓ **NarrationPlanTest**: NarrationTest: 3 made, then '0 to read, 3 unchanged' on a rerun, then '1 to read … 1 stale' after a change. The mp3 case follows decision 1: af_heart and bm_george .mp3 files are both kept.
- ✓ **NarrationIndexTest**: NarrationFilesTest: a round trip including a legacy .mp3 key, and the non-hex key 'af_heart/road.ogg' refused. NarrationTest refuses `../escape.ogg`.
- ✓ **ModelFilesTest**: NarrationTest 'a cached model file that doesn't match is fetched again, and a bad download fails'.
- ✓ **NarratorTest**: NarrationTest and NarrationFilesTest cover three clips with OggS/OpusHead and 1.0 seconds, a rerun with 0 to read, the ffmpeg failure keeping clip 1, the ../escape.ogg sentinel and the books root (AC13). NarrationBadInputTest adds the bad scenes.yaml case.
- ✓ **NarrateMainTest**: NarrationTest 'no adventure lists them, and an unknown voice writes nothing', through `runNarrate`, which returns a code.
- ✓ **FfmpegOpusEncoderTest**: SpeechTest 'ffmpeg writes Ogg Opus, where it is installed' (a PATH check instead of @EnabledIf).
- ✓ **StorePackerTest**: StorePackTest and StoreOutputTest cover AC15–AC19: the install check, byte-equal zips, the three manifest errors with no --out, the tagged, untagged and hidden cases, and the warning for a folder in no package.
- ✓ **StorePublisherTest**: StorePackTest with FakeGitHub: a public repo with private plugins, an unchanged zip skipped with store.json last, 2 failures then success, 3 failures, and not-a-repo with no calls.

### Previous round

- ✓ fixed: **A malformed scenes.yaml ends narration with a stack trace, against R3**: `narratedTexts` now calls `yamlDocument(file)`, which catches any exception and throws ToolError("$file can't be read: …"). NarrationBadInputTest checks for exit 1, a plain message and no narration folder.
- ● still open (suggestion): **Every zip is built and held in memory at once**
- ● still open (suggestion): **AC6 is shown at the session level, not by running the bot with and without the flag**

### Suggestions

- **Every zip is built and held in memory at once** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/store/StorePacker.kt`): `packStore` keeps each package as a `ByteArray` in `zips` until all of them are written. A book store with a lot of art needs heap for the sum of all packages. A single package over 2 GB can't be built at all, because a `ByteArray` can't hold it, even though the install check allows up to 4 GB. Writing each zip to a temp file and checking and hashing it from there would remove both limits while keeping 'nothing written to --out on failure'.
- **AC6 is shown at the session level, not by running the bot with and without the flag** (`kotlin/reroll-app/headless/src/jvmTest/kotlin/com/yonatankarp/reroll/headless/AvoidEndingsOnDndTest.kt`): The test checks that trials return null wherever the tactics suggest an answer, and that trials don't change the run. Together with `RandomBot` asking the tactics before it filters, this gives AC6. But no test runs `RandomBot` with `--smart` both with and without `--avoid-endings` and compares the fight answers. If the order in `RandomBot` were ever changed, nothing would catch it. A short comparison like the plan's `fightChoicesUnchanged` would close that gap.

## Round 1: passed

2026-12-21 19:44:02 UTC · strong (high), opus

The change does what the spec, plan and your decisions ask. All three tools are in place: the bot's `--avoid-endings` (through `Session.tried` and `TryChoiceService`, filtering story scenes only, with a 20-visit cap per scene), the `:reroll-tools:cli:narrate` task, and the `:reroll-tools:cli:storePack` task with publishing. Each has stubbed tests that need no books, network, model, ffmpeg or gh. The tests have different names from the plan's (AvoidingEndingsTest, VisitLimitTest, AvoidEndingsOnDndTest, TrialOnFixturesTest, NarrationTest, NarrationFilesTest, SpeechTest, StorePackTest, StoreOutputTest), but every case the plan names is covered. Per decision 1, `.mp3` clips are kept and AC15's parsing check is left out; per decision 3, ticking AC24 waits until after the merge.

### Acceptance criteria

- ✓ **AC1**: BotCommandLine accepts AVOID_ENDINGS and the refusal was removed. AvoidEndingsOnDndTest `the command line takes every flag together...` runs `3 goblin-ambush --avoid-endings --smart --rests --difficulty=normal` and gets exit 0 and "goblin-ambush: 3 runs".
- ✓ **AC2**: TrialOnFixturesTest `the bot takes an ending beside a way on only without the flag` runs a real d6 fixture over 50 seeds (Final scenes {"home":50} with the flag, "fell" seen without it). AvoidingEndingsTest has the same check with a stub TryChoice.
- ✓ **AC3**: RandomBot.carryingOn falls back to all choices with `.ifEmpty { choices }`. TrialOnFixturesTest `all-end` run and AvoidingEndingsTest both report "Failures: 0".
- ✓ **AC4**: MAX_SCENE_VISITS = 20, with visits counted per `standsIn`. VisitLimitTest asserts exactly 40 trials (20 visits × 2 options). The TrialOnFixturesTest loop run ends at {"fell":50}, so it isn't TooLong. Matches R9 as decision 1 keeps it.
- ✓ **AC5**: AvoidEndingsOnDndTest `trials leave the run...` compares inputs, rolls and story between walks with and without 5 trials per decision, and checks `replayed().same`. The command-line test checks that two runs with the same flags give identical reports. TrialOnFixturesTest checks that a trial leaves `inputs.size` unchanged.
- ✓ **AC6**: The bot asks tactics before calling carryingOn, and BoundSession.tried returns null for Pending.OfSystem, so fight decisions are never filtered. AvoidEndingsOnDndTest checks that trials at decisions the tactics answer are null, and that a walk with trials equals one without on goblin-ambush.
- ✓ **AC7**: NarrationTest `no adventure lists them, and an unknown voice writes nothing`: no arguments give exit 0 and "Adventures: x". `--voice=xx_none` gives "Unknown voice xx_none", exit 1, and no narration folder.
- ✓ **AC8**: NarrationFilesTest makes three `af_heart/<textHash>.ogg` clips plus index.yaml with stand-in speech and encoding, and the index lists the three. NarrationTest checks seconds = 1.0. The real ffmpeg path is tested in SpeechTest `ffmpeg writes Ogg Opus` (OggS/OpusHead) when ffmpeg is installed.
- ✓ **AC9**: NarrationTest: the second run gives "0 to read, 3 unchanged, 0 stale". After the change: "1 to read, 2 unchanged, 1 stale". The stale file and its entry are deleted in `narrate`.
- ✓ **AC10**: Per decision 1, `.mp3` clips are kept. planNarration leaves `.mp3` out of `stale`. NarrationTest checks that `af_heart/0a.mp3` stays, the `bm_george` entry stays, and all 5 indexed files exist.
- ✓ **AC11**: CLIP_KEY regex in readNarrationIndex. NarrationTest `a key that leaves the folder deletes nothing` gives exit 1 and the sentinel `escape.ogg` still exists. NarrationFilesTest also refuses a key that isn't a hex hash.
- ✓ **AC12**: ModelFiles.ensure drops a cached copy that doesn't match and fetches it again, and throws on a bad download. NarrationTest `a cached model file that doesn't match is fetched again...` covers the corrupt, good and bad-download cases. The hashes and revision match engine/shell/kokoro-files.ts, including voices from `main` as in the TypeScript tool.
- ✓ **AC13**: NarrationFilesTest `a book adventure's clips...` checks that every file written is under `books/adventures/x` and is exactly the 3 clips plus index.yaml.
- ✓ **AC14**: NarrationTest `a missing ffmpeg is named...` uses FfmpegOpusEncoder("no-such-ffmpeg") on clip 2: exit 1, the message starts "ffmpeg is needed", and the index lists 1 clip.
- ✓ **AC15**: StorePackTest writes one.zip and two.zip (adventure and rules plugins), and each passes zipRefusal (planInstall). StoreOutputTest checks store.json has id, title, file, size, sha256, parts and plugins. Decision 1 moved the Store client parsing check to U11.
- ✓ **AC16**: StorePackTest packs twice and checks with assertContentEquals. Entries are sorted and use fixed `timeLocal` timestamps.
- ✓ **AC17**: StorePackTest `a bad manifest writes nothing` covers a duplicate id, a part in two packages and a missing part. Each gets the named message, exit 1, and `--out` isn't created.
- ✓ **AC18**: StorePackTest: the zip holds only shown.png, `untagged` = [hidden.png], "Left out 1 pictures..." is printed, and .DS_Store is left out. StoreOutputTest: with no index, untagged is empty, so both pictures are packed.
- ✓ **AC19**: StorePackTest `a folder in no package is warned about` prints "In no package: adventures/z".
- ✓ **AC20**: StorePackTest with FakeGitHub(private=false): exit 1, the message names "a, r are marked distribution: private", and nothing is uploaded.
- ✓ **AC21**: StorePackTest `only changed zips are uploaded...`: the unchanged one.zip is skipped, uploads are [two.zip, store.json], 2 failures then success passes, and 3 failures give exit 1.
- ✓ **AC22**: runStorePack checks the REPO regex before packStore. StorePackTest: `--publish not-a-repo` gives exit 1 and FakeGitHub.calls == 0.
- ✓ **AC23**: All new tests use temp dirs and stubs. The ffmpeg test returns early when ffmpeg is missing, and the missing-program cases use names that don't exist. The agreed checks pass. CI on the three OSes runs as part of merging.
- ✓ **AC24**: Per decision 3, the rows are ticked after merging, so this doesn't block the review. The diff's docs name the tasks (`:reroll-app:headless:dndBot`, `:reroll-tools:cli:narrate`, `:reroll-tools:cli:storePack`).

### Planned tests

- ✓ **BotAvoidEndingsTest.cliAcceptsAvoidEndings**: AvoidEndingsOnDndTest `the command line takes every flag together, and the same seeds report the same twice`
- ✓ **BotAvoidEndingsTest.neverTakesAnEndingWhileAnotherChoiceGoesOn**: TrialOnFixturesTest `the bot takes an ending beside a way on only without the flag`; AvoidingEndingsTest `an ending is taken only without the flag...`
- ✓ **BotAvoidEndingsTest.takesAnEndingWhenEveryChoiceEnds**: TrialOnFixturesTest `...where every choice is one...`; AvoidingEndingsTest `an ending is taken when every choice ends the adventure`
- ✓ **BotAvoidEndingsTest.loopMayEndAfterTwentyVisits**: VisitLimitTest (40 trials = 20 visits); TrialOnFixturesTest loop ends at fell for all 50 runs
- ✓ **BotAvoidEndingsTest.trialsLeaveNoTrace**: AvoidEndingsOnDndTest `trials leave the run...` (inputs, rolls, story equal; replayed same) and the command line run twice
- ✓ **BotAvoidEndingsTest.trialDoesNotMoveDice**: AvoidEndingsOnDndTest walks with 5 trials per option before each answer and compares rolls with a plain walk
- ✓ **BotAvoidEndingsTest.fightChoicesUnchanged**: AvoidEndingsOnDndTest checks that decisions the tactics answer get a null trial (never filtered) and that the run equals one without trials on goblin-ambush
- ✓ **NarrationPlanTest**: NarrationTest covers 3 to make, 0 to read when nothing changed, and 1 to read and 1 stale after a change. Per decision 1, the mp3 case now checks that mp3s are kept.
- ✓ **NarrationIndexTest**: NarrationFilesTest round trip (including a legacy `.mp3` key) and the non-hex key refusal; NarrationTest `../escape.ogg`
- ✓ **ModelFilesTest**: NarrationTest `a cached model file that doesn't match is fetched again, and a bad download fails`
- ✓ **NarratorTest**: NarrationTest (second run, ffmpeg failing on clip 2, escape key) and NarrationFilesTest (three clips, books root confinement)
- ✓ **NarrateMainTest**: NarrationTest `no adventure lists them, and an unknown voice writes nothing` through runNarrate's return code
- ✓ **FfmpegOpusEncoderTest**: SpeechTest `ffmpeg writes Ogg Opus, where it is installed` (skipped when ffmpeg isn't on PATH)
- ✓ **StorePackerTest**: StorePackTest (install check, repeat packing, hidden files and untagged pictures, bad manifest, folder in no package) and StoreOutputTest (store.json fields, no art index)
- ✓ **StorePublisherTest**: StorePackTest `private plugins never go to a public repository...` and `only changed zips are uploaded, retried, with the index last`

### Suggestions

- **AC9 checks the stale count but never checks the old clip is gone** (`kotlin/reroll-tools/cli/src/test/kotlin/com/yonatankarp/reroll/tools/NarrationTest.kt`): After `scenes("Changed.")` the test only checks the line "1 to read, 2 unchanged, 1 stale". AC9 also says A's old `.ogg` file and its index entry are gone. Two more checks would prove it: that the old `af_heart/<hash of First.>.ogg` file doesn't exist, and that its key isn't in `clips()`. Right now only the code's deletion loop shows it.
- **AC8 checks the index keys but not each entry's scene and voice** (`kotlin/reroll-tools/cli/src/test/kotlin/com/yonatankarp/reroll/tools/NarrationFilesTest.kt`): The book-adventure test compares `readNarrationIndex(...).keys` with the expected clip files. It doesn't check that each entry has the right scene (a, b, b) and voice. Comparing the whole map would cover that, for example `NarrationClip("a","af_heart",1.0)` and so on.
- **Narration finds adventures by folder name, not by manifest id and kind** (`kotlin/reroll-tools/cli/src/main/kotlin/com/yonatankarp/reroll/tools/narration/Narrate.kt`): `runNarrate` treats every `plugins|books/adventures/*` folder that has a `plugin.yaml` as an adventure, keyed by the folder's name. The TypeScript tool lists plugins whose manifest says `kind: adventure`, keyed by their manifest id. The two agree while folders are named for their ids, which is the repository's convention. Reading the manifest's `id` and `kind` would keep them in step if that ever changes.
