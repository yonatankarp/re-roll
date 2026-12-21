# Review: Kotlin tools left from the TypeScript CLI: bot --avoid-endings, the narration tool, store packing

| | |
|---|---|
| Ticket | `t-mxx2q9rx-7629` |
| Rounds | 1 |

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
