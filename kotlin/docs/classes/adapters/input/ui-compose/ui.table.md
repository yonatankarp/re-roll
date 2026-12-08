# `ui.table`

The classes of `com.yonatankarp.reroll.ui.table`, in `adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Closing` {
        <<data>>
        +of(ended: EndReason, ending: String?, playerDied: Boolean)$ Closing
        +text: String?
        +title: String
    }
    class `NumberKeys` {
        +picked(event: KeyEvent) Int?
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
        +STORY_KEPT: Int$
        +choices: List#lt;ChoiceGroup#gt;
        +closing: Closing?
        +endsEarly: Set#lt;Option.Id#gt;
        +leads: List#lt;Lead#gt;
        +lines: List#lt;Line#gt;
        +numbered: List#lt;ChoiceGroup.Choice#gt;
        +of(session: Session)$ Page
        +party: List#lt;Sheet#gt;
        +story: List#lt;Line#gt;
        +title: String?
    }
    class `PlayHolder` {
        +choose(choice: ChoiceGroup.Choice) Unit
        +close() Unit
        +endHere() Unit
        +leave() Unit
        +openParty() Unit
        +playAgain() Unit
        +restart() Unit
        +save() Unit
        +screen: StateFlow#lt;PlayScreen#gt;
        +showTab(tab: PlayScreen.JournalTab) Unit
        +startAgain() Unit
        +toggleJournal() Unit
    }
    class `PlayIntents` {
        <<interface>>
        +choose(choice: ChoiceGroup.Choice)* Unit
        +close()* Unit
        +endHere()* Unit
        +openParty()* Unit
        +playAgain()* Unit
        +restart()* Unit
        +save()* Unit
        +showTab(tab: PlayScreen.JournalTab)* Unit
        +startAgain()* Unit
        +toggleJournal()* Unit
    }
    class `PlayScreen` {
        <<data>>
        +adventure: AdventureCard
        +isNew(clue: Lead.Clue) Boolean
        +kept: Boolean
        +leadsSeen: Int
        +newLeads: Boolean
        +note: PlayScreen.Note?
        +open: PlayScreen.Open?
        +page: Page?
        +picture: ImageBitmap?
        +refusal: String?
        +run: PlayScreen.Run
        +tab: PlayScreen.JournalTab
        +underWay: Boolean
    }
    class `PlayScreen.JournalTab` {
        <<enum>>
        Story
        Leads
        +label: String
    }
    class `PlayScreen.Note` {
        <<sealed interface>>
    }
    class `PlayScreen.Note.AutosaveFailed` {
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
    class `PlayScreen.Open` {
        <<sealed interface>>
    }
    class `PlayScreen.Open.EndingEarly` {
        <<data>>
        +choice: ChoiceGroup.Choice
    }
    class `PlayScreen.Open.Journal` {
        <<data object>>
    }
    class `PlayScreen.Open.Leaving` {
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
        <<data object>>
    }
    class `PlayScreen.Run.Unloaded` {
        <<data>>
        +why: String
    }
    class `RunCases` {
        +answerDecision: AnswerDecision
        +autosave: Autosave
        +loadRun: LoadRun
        +readPicture: ReadPicture
        +restartRun: RestartRun
        +saveRun: SaveRun
        +startRun: StartRun
    }
    `Opening` <|.. `Opening.Load`
    `Opening` <|.. `Opening.New`
    `PlayIntents` <|.. `PlayHolder`
    `PlayScreen.Note` <|.. `PlayScreen.Note.AutosaveFailed`
    `PlayScreen.Note` <|.. `PlayScreen.Note.NotSaved`
    `PlayScreen.Note` <|.. `PlayScreen.Note.Saved`
    `PlayScreen.Open` <|.. `PlayScreen.Open.EndingEarly`
    `PlayScreen.Open` <|.. `PlayScreen.Open.Journal`
    `PlayScreen.Open` <|.. `PlayScreen.Open.Leaving`
    `PlayScreen.Open` <|.. `PlayScreen.Open.Party`
    `PlayScreen.Open` <|.. `PlayScreen.Open.Restarting`
    `PlayScreen.Run` <|.. `PlayScreen.Run.Opening`
    `PlayScreen.Run` <|.. `PlayScreen.Run.Playing`
    `PlayScreen.Run` <|.. `PlayScreen.Run.Refused`
    `PlayScreen.Run` <|.. `PlayScreen.Run.Unloaded`
    `Page` --> `Closing` : closing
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
