# Black-box parity: contract `blackbox/1`

The same adventure, the same seed and the same commands must give the same screens as the recorded goldens. The
per-slice validators compare internals; this suite compares only what a player can observe. Its cases are kept as
data under `testing/blackbox/`, the Kotlin game's regression suite.

This file is the contract. Nothing here is bound to a shell's formatting: the recorded screens are mapped into the
contract, and the Kotlin game speaks the contract through a driving adapter of its own,
`BlackBox` in `reroll-adapters/input/blackbox` (engine slice 31, `engine-slices.md` section 39). The same adapter reads
the contract's commands and writes its screens as JSON (`commandOf`, `Screen.json()`), which the runner reads its
cases' commands with and `play --script` speaks, one command a line in and one screen a line out (T18,
`engine-slices.md` section 58).

## 1. The contract

### 1.1 A case

One file a case, `testing/blackbox/cases/<pack>/<adventure>/<case>.json`. The pack is part of the path
because the d6 fixtures and the shipped D&D adventures share their ids (`goblin-ambush`, `haunted-house`).

```json
{
  "contract": "blackbox/1",
  "recordedAt": "<the commit it was recorded at>",
  "pack": "d6",
  "adventure": "goblin-ambush",
  "name": "save-load",
  "milestone": "A",
  "purpose": "what the case is for",
  "steps": [
    {"command": {"start": {"adventure": "goblin-ambush", "seed": "bot-4"}}, "screen": {}},
    {"command": "0", "screen": {}},
    {"command": 9, "refused": "notAChoice", "screen": {}},
    {"command": {"saves": true}, "saves": [], "screen": {}}
  ]
}
```

One step a line, so a diff names the step that changed. `recordedAt` is the commit it was recorded at, with `+dirty` when its
code differed from that commit; goldens are committed only without `+dirty`.

| Pack | Content | System |
|---|---|---|
| `d6` | `testing/d6` (the d6 fixture packs) | the test system d6 |
| `dnd` | `plugins` (the shipped adventures and the SRD) | D&D 5.5e |
| `books` | `plugins` and `books`, recorded only into the private books repository (section 6) | D&D 5.5e |

### 1.2 Commands

The first step is always the start. Each later command is one of:

| Command | Meaning | Kotlin needs |
|---|---|---|
| `{"start": {"adventure", "seed", "settings"?}}` | start a run; `seed` is never empty, `settings` such as `{"difficulty": "normal"}` | `StartRun` (22) |
| a number `n` | the `n`th choice on screen, counted from 1 | `AnswerDecision` (22) |
| a string | the choice with that id, else the one with that label, ignoring case; never read as a number, since story options have ids such as `"0"` | `AnswerDecision` |
| `{"choose": n or "text"}` | the same as the bare number or string | `AnswerDecision` |
| `{"act": ["id", ...]}` | ids answered in turn, as the map sends them (Move, then a square); each must be on screen when its turn comes. A refused id keeps the answers before it | `AnswerDecision` |
| `{"save": "name"}` | save the run under a name | `SaveRun` (23) |
| `{"load": "name"}` | load the save of that name for this adventure | `LoadRun` (23) |
| `{"restart": "seed"}` | start this adventure afresh with the same settings and a new seed | `StartRun` (31: a start from the new seed with the first start's settings) |
| `{"saves": true}` | list the saves | `ListSaves` (U3), played by the session layer (`engine-slices.md` 52) |
| `{"delete": "name"}` | delete the save of that name | `DeleteSave` (U3), played by the session layer (52) |

A typed text answer (S8: a hero's name, `name:` and the text) has no command. The recordings
sent option ids only, and no case types one, so a string is always read as a choice on screen and text that
is not one is `notAChoice`, as it was recorded. A case that types a name would need a command of the Kotlin game's own,
with no recording to compare it against; none is added.

A command the game will not take is a refusal. The step records its code and the screen as it now stands:

| `refused` | When |
|---|---|
| `notAChoice` | no choice of that number, id or label is on screen (also after the story has ended) |
| `ambiguous` | a label that names two choices with different ids |
| `noSuchSave` | no save of that name |

Refusal words are the game's own; only the code is compared.

### 1.3 The screen

What the player can observe after the command, in two parts:

```json
{
  "scene": "the text of the scene the party is in, empty where it has none, or null before the first",
  "told": ["the text of each scene entered since the last command, in order"],
  "decision": "the id of the decision waited on, or null",
  "actor": "who decides it, such as player, or null",
  "prompt": "its prompt, or null",
  "choices": [{"id": "0", "label": "Check the treeline"}],
  "ended": "null, ending, deadEnd or defeat",
  "shown": {
    "ending": "the ending's name, or null",
    "log": [{"kind": "scene or event", "text": "every line told since the last command"}],
    "details": {"<choice id>": "a choice's small print, such as a rest's or a price"},
    "endsEarly": ["ids of story choices that end the adventure while another goes on"],
    "card": {"title": "", "lines": [], "footer": null},
    "combat": {"title": "Initiative, round 2", "combatants": [{"name": "", "side": "", "active": false, "details": [], "status": null}]},
    "party": [{"id": "player", "title": "", "subtitle": null, "summary": [{"label": "HP", "value": "12/12"}], "tags": []}],
    "playerDied": false
  }
}
```

- **Core** (every field outside `shown`) is the story and the rules: what is decided, by whom, between which choices,
  and where the story went. The choices are in the order they are numbered; their ids are what a command by id
  names, so they are part of the contract. Each is labelled in the words the system's view draws it in, the scene's
  rests and the actions a sheet's row answers (a cast between fights, a change of gear) among them, else by the
  rules' own label: a cast between fights, which the rules label by its ids, reads "Tobin: cast Cure Wounds" (the
  session's `actions` carry the view's words since #464; before, from #312 D43a on, such a cast
  read "Cast srd52:spell/cure-wounds"). The prompt too is in the view's words where it draws one (`Session.prompt`),
  else the rules' own: a fight's turn names its actor ("Round 1: Hollis Brand's turn (12 HP)."), which the rules ask
  by its id.
- **`shown`** is what the system's UI and the shell draw around it: the words for a system's events, the ending's
  title, the sheets, the board's turn order, the treasure card. The Kotlin game draws it only once it has a UI layer.
- `told` is reset by `load` and `restart` (the screen after either tells nothing new) and is empty after a command
  that plays nothing (`save`, `saves`, `delete`, a refusal).
- `{"saves": true}` also records `saves`: `[{"kind": "manual or autosave", "name", "adventure", "steps", "ended"}]`,
  with `name` null for an autosave, sorted by the code points of each entry's JSON as written here (so by kind, then
  name).

### 1.4 What is normalised away, and why

| Left out | Why |
|---|---|
| the shell's version, the step number, a command's echo of the choice taken | the contract has its own version; the rest repeats the command |
| the number of each choice, its tab (`group`), where it is drawn (`list`, `rest`, `sheet`, `shop`, `creation`) and the sheet it sits on | layout. The order stays, since a number answers by place |
| the adventure's title | the menu's, constant over a case |
| pictures, sound, art paths, a combatant's picture names, the map's board data, the turn order's list name | presentation that is not text; the squares a player can move to are choices already |
| who a log line belongs to (`actor`) and its moment (level up, foe defeated) | they pick a portrait and an animation |
| warnings | the shell's own (a failed autosave), not the game's |
| `problems` | a screen that leaves the player stuck failed its recording |
| save paths, save times, the save list's order, the save files themselves | nondeterministic, or not on the screen. After `save` and `load` only the screens that follow are compared |
| rolls history, clues found, the ending's tally | not on the recorded screen; a later version may add them |

### 1.5 Versions

`blackbox/1` is this file. A change that would make an old golden wrong (a field renamed, moved between core and
`shown`, or read differently) is `blackbox/2`, recorded afresh; adding a field to `shown` is not.

## 2. How a case is run

The Kotlin runner, `BlackBoxCorpusTest` in `reroll-app/headless`'s tests (engine slice 31, `engine-slices.md` section 39;
`./gradlew :reroll-app:headless:jvmTest`), reads the corpus and plays the cases it lists, by their names and milestones. It
refuses a corpus or a case written under another contract than `blackbox/1`, a case file that names another pack,
adventure, name or milestone than the corpus does, and a case file the corpus does not list. For each case file, it:

1. Opens a fresh game with an empty save store, the case's pack as its only content (`testing/d6` for `d6`,
   the Kotlin side's own copy of the packs since #244, open question 4 of 14.7; `../plugins` for `dnd`).
2. Plays each step's command through the black-box adapter, which calls only use cases, and maps the session it gets
   back to the screen of section 1.3. The adapter keeps a run while it is played: it autosaves after
   each start (a restart too) and each answer, never after a load, so a listing holds the run's autosave beside the
   player's saves. Since `engine-slices.md` 55, loading a save that is not the run's own autosave first copies that
   autosave to `<seed>-earlier-autosave` when it holds the run elsewhere, and a save named to end in `-autosave` is
   not kept; no case lists the saves after such a load or saves under such a name, so the corpus does not meet either.
3. Compares each step: the refusal code, the screen's core fields, and of `shown` the `log`, `details`, `party` and
   `playerDied`, which the black box fills from the session's `lines`, `choices`, `party` and `playerDied` (U7,
   `engine-slices.md` section 42), and a listing's `saves`. From the gate on, also the rest of `shown`.
4. Tolerates only what `testing/blackbox/differences.json` lists, as each entry says. Anything else fails the
   case at its first differing step. No entry there tolerates anything yet, so the runner compares every step whole.

The milestone a case is marked with says when it must pass:

| Milestone | Cases | Compared |
|---|---|---|
| A: engine slice 31 | every `d6` case marked `A` | core and refusals; since U7 also `shown`'s `log`, `details`, `party` and `playerDied` |
| B: D30 | every `dnd/goblin-ambush` case marked `B` | core and refusals |
| gate: the whole contract (#240) | the whole corpus, and the book goldens (section 6) | everything |

A case marked `gate` needs something Later in the plan: rests and scene actions (S10), or the D&D haunted house.
`restart` is played by a start from the new seed (slice 31), so the d6 `restart` case passes in full. The session
layer (`engine-slices.md` 52) plays `saves` and `delete`, so the d6 `saves-listing` case passes whole, all ten steps:
the two saves and the autosave listed (an autosave and the player's own, each with its name, adventure, the steps
played and whether it ended, no paths or times), the first deleted so that loading it is `noSuchSave`, and the second
taken up.

**Milestone A is reached** (slice 31): all 17 d6 cases marked `A`, 11 of `goblin-ambush` and 6 of `haunted-house`,
show every recorded core screen and refusal. Since U7 they also show every recorded `log`, `details`, `party` and
`playerDied`: for d6 the log is the scenes told, with no words of d6's own, no small print, no sheets and no death.

## 3. The corpus

`testing/blackbox/corpus.json` lists each case: its pack, adventure, seed, settings, milestone and purpose,
and either its commands or `bot` for a recorded bot run. Every case file repeats its purpose.

| Pack, adventure | Cases | What they are for |
|---|---|---|
| d6 `goblin-ambush` (A) | 11 | the random bot from seeds `bot-0`, `bot-1`, `bot-3`, `bot-4` (both endings; `bot-4` meets d6's cost decision twice); answers by number, by id (bare and `choose`) and by label in another case; refusals of numbers past either end, a string that is no id, unknown labels, an unknown `act`, and any answer after the ending; one `act` across two decisions; an `act` refused half way; save while d6 waits on its cost decision, play on, load and play on the same way, and loading a save that does not exist |
| d6 `haunted-house` (A) | 6 | the random bot from `bot-0`, `bot-2`, `bot-3`, `bot-5` (both endings; `bot-3` passes through the beat's scene); answers by label through the caretaker and a hard check; save in the hallway, play to an ending, load and play on another way |
| d6 `goblin-ambush` (gate) | 2 | `restart` with a new seed mid-run; the save list through two saves, a delete, and loading a deleted and a kept save |
| D&D `goblin-ambush` (B) | 12 | the smart bot at story, normal and hard from `bot-0`, and at normal from `bot-1`; the random bot ending early (`bot-1`, story), playing through (`bot-2`, normal), and defeated (`bot-45` hard, `bot-21` normal); answers by number at the character choice, by label at a check and by id at the treasure card; refusals at the character choice and in a scene, and an `act` refused half way; a map move as one `act`; save on the player's turn in a fight, play on, load and play the same way |
| D&D `goblin-ambush` (gate) | 1 | a short rest and a sheet action (stowing the shield), which the bot never takes |
| D&D `haunted-house` (gate) | 4 | the smart bot at normal (`bot-0`), the random bot at story (`bot-1`) and hard (`bot-2`); `restart` after choosing a hero |

36 cases, 840 commands, 876 screens (with the starts), about 5.9 MB, and the earlier game's recordings of the 15 D&D cases
recorded afresh under `earlier/`, about 640 KB.

- Seeds are always explicit; no case restarts with `null` or `""` (the empty seed is a recorded difference).
- A bot case was generated by a bot run (random or smart, its own dice `<seed>:bot`) and saved as the commands it
  sent, each an option id. The Kotlin runner replays commands and never runs a bot; the recorder (section 4) runs it
  to record a bot case afresh.
- No shipped scene can dead-end (every scene with choices has one without a condition), so the corpus has no dead
  end; the first content that can dead-end adds a case.
- Book content is never read for this corpus.

## 4. Recording

The goldens under `cases/` were first recorded by the earlier game, each screen mapped to the contract, with each
pack's own content root and a fresh temporary save folder. d6 has no UI plugin; its screens list each decision's
options unchanged, with no words for d6's events, no sheets and no board, so every d6 screen is the engine's own.

The Kotlin recorder records them afresh from the same starting inputs: `./gradlew :reroll-app:headless:recordBlackBox`
from the repository root (`RecordBlackBox.kt`, over the black-box adapter's `Recorder`, `corpusOf` and `ListedCase`). For each
case the corpus lists it opens a black box over the case's pack as it ships, with a save folder of its own, plays the
start (`adventure`, `seed`, and `settings` where the corpus gives them), then the case's commands as the corpus writes
them, or, for a bot case, the answers of the Kotlin bot's run from the case's seed and settings (the random bot, with
the rule system's tactics when `smart`, at most 600 decisions, refused when it takes more or breaks), each checked to
answer the decision on screen and to be taken. Each step is written as the contract writes it (section 1), one step a
line after the case's indented head, so a diff names the step that changed.

- A case that records the same as its file is left as it is, its `recordedAt` too; a case that records otherwise,
  or has no file yet, is written afresh, stamped with the commit checked out (`+dirty` where the repository
  differs from it, the cases themselves aside); a case file the corpus does not list is removed.
- `--check` writes nothing: it tells each case that would change, by the first line it would change, and each case
  file the corpus does not list, and exits 1 when there is one. `--cases=<folder>` records a folder holding
  `corpus.json` and `cases/` in place of `testing/blackbox`.
- The black box shows the card above the choices (its title, lines and footer) and the fight's turn order (each
  combatant's name, side, whether it is its turn, its details and its status) under `shown`, as the earlier game's
  goldens hold them. The Kotlin fight tells apart from its words only that a fighter is dying, so a Kotlin recording's
  status is `dying` or null, with dying, stable or dead among the details (`differences.json`, `combatant-status`).
- `RecordedAfreshTest`, in `check`, records every case afresh and holds each to its file byte for byte. Every case
  records the same: the d6 cases, their bot runs too, the D&D `answer-forms` and `not-a-choice`, still as the earlier
  game recorded them, which proves the recorder faithful to the format and the inputs, and the D&D cases this game has
  recorded afresh on purpose (below). `--check` is clean. A case that records otherwise is recorded afresh only on
  purpose, by a change of play that needs it so, which then explains each case it changes here.
- The earlier game's recordings of the D&D cases recorded afresh are kept under `testing/blackbox/earlier/`, laid out
  as `cases/` is (`earlier/dnd/<adventure>/<case>.json`): all 15, the 11 bot cases and the 4 command cases, each as
  the earlier game recorded it, and no recorder or `--check` reads them. `EarlierKeptTest` fails when one is missing. They are the oracle
  for whole D&D runs: `DndBlackBoxPartsTest` plays each D&D case's commands as the earlier game recorded them (its
  file under `earlier/` where there is one, its own file otherwise) and compares the log, small print, party and death
  with the earlier game's, step by step, pinning where each first differs; `RecordedSmallPrintTest` and `DndTallyTest`
  read the same recordings. So `cases/` is the Kotlin game's own recording, its regression suite, and `earlier/` the
  earlier game's, kept so the Kotlin runs are still compared with a game that is not this one.
  They are kept as the earlier game wrote them, a foe's Armor Class and a check's DC included. This game keeps those
  behind the DM's screen (#416 slice 6, D6 in `docs/ui-slices.md`'s N6), so `DndBlackBoxPartsTest` compares the
  recorded log and small print without that wording alone (`behindTheScreen`: " against AC 15", " against DC 12",
  and "a DC N " in the small print, as in the Stabilize check's "a DC 10 " and the Study text's "On a DC 15 success"),
  and every other word and number still counts. Today only the log's AC and DC wording moves a pin: the small print
  first carries a DC at steps where the details are already pinned for other reasons.
- Recorded afresh on purpose (#464): the D&D command cases, whose commands are the corpus's and so
  unchanged, from the first step each differed at. `map-move` and `save-load-in-combat` at the fight's first turn
  (line 15): the companions are made and fight as this game makes them (D26a1, D30d: the barbarian companion swings
  its Battleaxe and knocks the chief Prone where the earlier one shot its Heavy Crossbow), the turn offers no Ready
  and no Help on a check (D31, #308 R9c), a feature's small print is its rules text (D29d), the options come in this
  game's order, and a dead fighter's status is null (`combatant-status`). Their turn's prompt names the actor as the
  earlier game did ("Round 1: Hollis Brand's turn (12 HP)."), since the view words it (`Session.prompt`, D14a's
  deviation in `docs/dnd-slices.md`); recorded at 7d6f65a2 it named the actor by its id.
  `rest-and-sheet` at the short rest (line 12): the rest taken is shown as a card above the choices (#284, Rested).
  `restart` after the restart (line 14): a companion's Mage Armor is offered between the scene's choices
  (`cast-between-fights`, #312 D43a), in the view's words. Each agreed with the earlier game on every part
  `DndBlackBoxPartsTest` compares up to that step, and `rest-and-sheet` and `restart` to their last. Their earlier
  recordings are kept under `earlier/`, so `map-move` and `save-load-in-combat` are still compared with the earlier
  game's runs and pinned where they differ (the log at step 5, line 14, the companions' tactics).
- Recorded afresh on purpose (#464, option B): the 11 D&D bot cases (goblin-ambush
  `smart-story-bot-0`, `smart-normal-bot-0`, `smart-hard-bot-0`, `smart-normal-bot-1`, `random-story-bot-1`,
  `random-normal-bot-2`, `random-hard-bot-45`, `random-normal-bot-21`; haunted-house `smart-normal-bot-0`,
  `random-story-bot-1`, `random-hard-bot-2`), as the Kotlin bot's runs from the same seeds and settings. Each differed
  from line 11, the first answer: the earlier game's choice of hero held a hidden "Create a new character" its bot drew
  among (18 options against 17 here, since D26b, `dnd-slices.md` D30c, gap 5), so the same `<seed>:bot` dice pick
  another hero here and the run is one of its own from there. The bot and its dice are the same, so nothing had
  regressed, and a case that stays the earlier game's would keep `--check` failing and hide any new drift behind it.
  Their earlier recordings were moved, as they were, to `earlier/`, so the comparison with the earlier game, the only
  independent oracle for whole D&D runs, is kept with its pins unchanged.
- Recorded afresh on purpose (#464, the turn's prompt by name): the seven of those bot cases whose fights ask a turn,
  a dying hero's turn or the effect Hex gives a goblin, and `map-move` and `save-load-in-combat`, once the view words
  those prompts (`Session.prompt`): "Round 1: Kallista Vex's turn (10 HP).", "Kallista Vex is dying.", "Which effect
  on Goblin Warrior 1?", where they named each creature by its id. Nothing else in them changed.

## 5. Drift on `main`

The goldens are fixed, so they do not drift: the Kotlin runner reads `corpus.json` and `cases/` and
compares the Kotlin game's screens against them, and the D&D comparison with the earlier game reads `earlier/` where
a case has been recorded afresh.

## 6. Book adventures (not run here)

Book goldens would hold book text, so they would live only in the private books repository
(`books/blackbox/`, `"contract": "blackbox/1"`, cases whose `pack` is `books`), never in this one. The pre-commit
hook here refuses staged `books/` paths. No book goldens exist, and nothing records them.

The Kotlin runner does not read book cases yet: it plays only the cases under `testing/blackbox`, and no
Kotlin test or runner reads `books/blackbox`. Reading them from that folder when `books/` is present, and skipping
them when it is not, as the book-gated tests do, is owed to the #240 gate.

## 7. Allowed differences

`testing/blackbox/differences.json` registers the deliberate differences a screen could show, each linked to
the plan section that records it (`engine-slices.md`; `dnd-slices.md` on `claude/kotlin-dnd`), with whether it is
visible: `yes`, `no`, `notWithShippedContent` or `undetermined`. Differences that are only internal (typed findings,
event names, save formats) are not listed. Neither are things the plan stages for later (rests before S10,
companions before D26): they are why a case is marked for a later milestone, not differences.
