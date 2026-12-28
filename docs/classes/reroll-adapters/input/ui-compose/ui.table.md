# `ui.table`

The classes of `com.yonatankarp.reroll.ui.table`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Closing` {
        <<data>>
        +fallen: Boolean
        +of(ended: EndReason, ending: String?, playerDied: Boolean, tally: List#lt;String#gt;)$ Closing
        +tally: String?
        +text: String?
        +title: String
    }
    class `Opening` {
        <<sealed interface>>
    }
    class `Opening.Load` {
        <<data>>
        +name: SaveName
    }
    class `Opening.New` {
        <<data>>
        +settings: Map#lt;SystemSetting.Id, Option.Id#gt;
    }
    class `Page` {
        <<data>>
        +ROLLS_KEPT: Int$
        +STORY_KEPT: Int$
        +camp: Map#lt;Option.Id, Rest#gt;
        +card: Card?
        +choiceOf(option: Option.Id) ChoiceGroup.Choice?
        +choices: List#lt;ChoiceGroup#gt;
        +closing: Closing?
        +combat: Combat?
        +creation: Creation?
        +credits: List#lt;String#gt;
        +endsEarly: Set#lt;Option.Id#gt;
        +journalTabs: List#lt;PlayScreen.JournalTab#gt;
        +leads: List#lt;Lead#gt;
        +levelUp: Creation?
        +lines: List#lt;Line#gt;
        +making: Creation?
        +map: AdventureMap?
        +numbered: List#lt;ChoiceGroup.Choice#gt;
        +of(session: Session)$ Page
        +offered: List#lt;Sheet.Answer#gt;
        +offers(choice: ChoiceGroup.Choice) Boolean
        +party: List#lt;Sheet#gt;
        +prompt: String?
        +rests: List#lt;ChoiceGroup.Choice#gt;
        +rolls: List#lt;List#lt;Roll#gt;#gt;
        +shop: Shop?
        +story: List#lt;Line#gt;
        +title: String?
        +undoable: Boolean
        +unforgiving: Boolean
    }
    class `PlayHolder` {
        +beginCue(place: Int) Unit
        +camp() Unit
        +choose(choice: ChoiceGroup.Choice) Unit
        +close() Unit
        +endHere() Unit
        +giveAnswer(answer: Sheet.Answer) Unit
        +leave() Unit
        +lookAt(making: Making) Unit
        +name(text: String, then: Option.Id?) Unit
        #onCleared() Unit
        +pick(option: Option.Id) Unit
        +pickFighter(fighter: ActorId?) Unit
        +pickPin(scene: Scene.Id) Unit
        +playAgain() Unit
        +putAwayTheChapter() Unit
        +putAwayTheCues() Unit
        +putAwayTheDice() Unit
        +putAwayTheSight() Unit
        +restart() Unit
        +save() Unit
        +screen: StateFlow#lt;PlayScreen#gt;
        +showDetails(choice: Creation.Choice) Unit
        +showMap() Unit
        +showSheet(actor: ActorId) Unit
        +showTab(tab: PlayScreen.JournalTab) Unit
        +showWares(tab: ShopTab) Unit
        +startAgain() Unit
        +takeRest(rest: ChoiceGroup.Choice) Unit
        +toTheSaves() Session?
        +toggleFromTheBook() Unit
        +toggleJournal() Unit
        +toggleMenu() Unit
        +toggleMore() Unit
        +toggleParty() Unit
        +type(text: String) Unit
        +undo() Unit
        +walk(spot: Combat.Board.Spot) Unit
    }
    class `PlayHolder.Work.Answer` {
        <<data object>>
    }
    class `PlayHolder.Work.AnswerThen` {
        +next: Function1#lt;Unit#gt;
    }
    class `PlayHolder.Work.Idle` {
        <<data object>>
    }
    class `PlayHolder.Work.Other` {
        <<data object>>
    }
    class `PlayIntents` {
        <<interface>>
        +beginCue(place: Int)* Unit
        +choose(choice: ChoiceGroup.Choice)* Unit
        +endHere()* Unit
        +giveAnswer(answer: Sheet.Answer)* Unit
        +pickFighter(fighter: ActorId?)* Unit
        +pickPin(scene: Scene.Id)* Unit
        +playAgain()* Unit
        +putAwayTheChapter() Unit
        +putAwayTheCues()* Unit
        +putAwayTheDice()* Unit
        +putAwayTheSight()* Unit
        +showSheet(actor: ActorId)* Unit
        +showTab(tab: PlayScreen.JournalTab)* Unit
        +showWares(tab: ShopTab)* Unit
        +startAgain()* Unit
        +takeRest(rest: ChoiceGroup.Choice)* Unit
        +toggleFromTheBook() Unit
        +walk(spot: Combat.Board.Spot)* Unit
    }
    class `PlayScreen` {
        <<data>>
        +acting: Combat.Fighter?
        +adventure: AdventureCard
        +aimed: List#lt;ChoiceGroup#gt;?
        +asking: Boolean
        +busy: Boolean
        +chapter: ChapterOpening?
        +cues: List#lt;Cue#gt;
        +endTurn: ChoiceGroup.Choice?
        +endTurnKey: Int?
        +fromTheBook: List#lt;String#gt;
        +held: Combat?
        +isNew(clue: Lead.Clue) Boolean
        +kept: Boolean
        +leadsSeen: Int
        +listed: List#lt;ChoiceGroup#gt;
        +making: Making
        +mapped: Boolean
        +newLeads: Boolean
        +note: PlayScreen.Note?
        +numbered: List#lt;ChoiceGroup.Choice#gt;
        +open: PlayScreen.Open?
        +page: Page?
        +picked: ActorId?
        +pickedFighter: Combat.Fighter?
        +picture: ImageBitmap?
        +pieces: Map#lt;PicturePath, ImageBitmap#gt;
        +pin: Scene.Id?
        +pinned: AdventureMap.Pin?
        +playing: Int?
        +prompt: String?
        +refusal: String?
        +run: PlayScreen.Run
        +sheet: ActorId?
        +sighted: List#lt;Combat.Fighter.Kind#gt;
        +tab: PlayScreen.JournalTab
        +takes(option: Option.Id) Boolean
        +thrown: List#lt;Roll#gt;
        +turnLeft: Combat.Turn?
        +typed: String?
        +underWay: Boolean
        +unkept: Boolean
        +wares: ShopTab
    }
    class `PlayScreen.JournalTab` {
        <<enum>>
        Story
        Rolls
        Leads
        Map
        +label: String
    }
    class `PlayScreen.Note` {
        <<sealed interface>>
    }
    class `PlayScreen.Note.AutosaveFailed` {
        <<data>>
        +why: String
    }
    class `PlayScreen.Note.Changed` {
        <<data>>
        +said: List#lt;String#gt;
    }
    class `PlayScreen.Note.Failed` {
        <<data>>
        +why: String
    }
    class `PlayScreen.Note.NotSaved` {
        <<data>>
        +why: String
    }
    class `PlayScreen.Note.Saved` {
        <<data object>>
    }
    class `PlayScreen.Note.Traded` {
        <<data>>
        +said: String
    }
    class `PlayScreen.Note.Undone` {
        <<data object>>
    }
    class `PlayScreen.Open` {
        <<sealed interface>>
    }
    class `PlayScreen.Open.Camp` {
        <<data object>>
    }
    class `PlayScreen.Open.Details` {
        <<data>>
        +choice: Creation.Choice
    }
    class `PlayScreen.Open.EndingEarly` {
        <<data>>
        +choice: ChoiceGroup.Choice
    }
    class `PlayScreen.Open.FromTheBook` {
        <<data object>>
    }
    class `PlayScreen.Open.Journal` {
        <<data object>>
    }
    class `PlayScreen.Open.Leaving` {
        <<data object>>
    }
    class `PlayScreen.Open.Menu` {
        <<data object>>
    }
    class `PlayScreen.Open.More` {
        <<data object>>
    }
    class `PlayScreen.Open.Party` {
        <<data object>>
    }
    class `PlayScreen.Open.Restarting` {
        <<data object>>
    }
    class `PlayScreen.Run` {
        <<sealed interface>>
    }
    class `PlayScreen.Run.Opening` {
        <<data object>>
    }
    class `PlayScreen.Run.Playing` {
        <<data>>
        +page: Page
    }
    class `PlayScreen.Run.Refused` {
        <<data>>
        +notice: Notice
        +retries: Boolean
    }
    class `RunCases` {
        +answerDecision: AnswerDecision
        +chapters: ChapterOpenings?
        +loadRun: LoadRun
        +readPicture: ReadPicture
        +readSection: ReadSection?
        +readSound: ReadSound
        +restartRun: RestartRun
        +saveRun: SaveRun
        +startRun: StartRun
        +undoAnswer: UndoAnswer
    }
    `BarIntents` <|.. `PlayIntents`
    `CreationIntents` <|.. `PlayIntents`
    `Opening` <|.. `Opening.Load`
    `Opening` <|.. `Opening.New`
    `PlayHolder.Work` <|.. `PlayHolder.Work.AnswerThen`
    `PlayHolder.Work` <|.. `PlayHolder.Work.Answer`
    `PlayHolder.Work` <|.. `PlayHolder.Work.Idle`
    `PlayHolder.Work` <|.. `PlayHolder.Work.Other`
    `PlayIntents` <|.. `PlayHolder`
    `PlayScreen.Note` <|.. `PlayScreen.Note.AutosaveFailed`
    `PlayScreen.Note` <|.. `PlayScreen.Note.Changed`
    `PlayScreen.Note` <|.. `PlayScreen.Note.Failed`
    `PlayScreen.Note` <|.. `PlayScreen.Note.NotSaved`
    `PlayScreen.Note` <|.. `PlayScreen.Note.Saved`
    `PlayScreen.Note` <|.. `PlayScreen.Note.Traded`
    `PlayScreen.Note` <|.. `PlayScreen.Note.Undone`
    `PlayScreen.Open` <|.. `PlayScreen.Open.Camp`
    `PlayScreen.Open` <|.. `PlayScreen.Open.Details`
    `PlayScreen.Open` <|.. `PlayScreen.Open.EndingEarly`
    `PlayScreen.Open` <|.. `PlayScreen.Open.FromTheBook`
    `PlayScreen.Open` <|.. `PlayScreen.Open.Journal`
    `PlayScreen.Open` <|.. `PlayScreen.Open.Leaving`
    `PlayScreen.Open` <|.. `PlayScreen.Open.Menu`
    `PlayScreen.Open` <|.. `PlayScreen.Open.More`
    `PlayScreen.Open` <|.. `PlayScreen.Open.Party`
    `PlayScreen.Open` <|.. `PlayScreen.Open.Restarting`
    `PlayScreen.Run` <|.. `PlayScreen.Run.Opening`
    `PlayScreen.Run` <|.. `PlayScreen.Run.Playing`
    `PlayScreen.Run` <|.. `PlayScreen.Run.Refused`
    `Page` --> `Closing` : closing
    `Page` --> `PlayScreen.JournalTab` : journalTabs
    `PlayHolder` --> `Opening` : opening
    `PlayHolder` --> `PlayScreen` : screen, shown
    `PlayHolder` --> `RunCases` : cases
    `PlayScreen.Run.Playing` --> `Page` : page
    `PlayScreen` *-- `PlayScreen.JournalTab` : tab
    `PlayScreen` *-- `PlayScreen.Note` : note
    `PlayScreen` *-- `PlayScreen.Open` : open
    `PlayScreen` *-- `PlayScreen.Run` : run
    `PlayScreen` --> `Page` : page
```
