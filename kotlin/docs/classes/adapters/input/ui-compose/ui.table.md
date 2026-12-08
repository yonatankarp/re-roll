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
    class `Page` {
        <<data>>
        +choices: List#lt;ChoiceGroup#gt;
        +closing: Closing?
        +endsEarly: Set#lt;Option.Id#gt;
        +lines: List#lt;Line#gt;
        +numbered: List#lt;ChoiceGroup.Choice#gt;
        +of(session: Session)$ Page
        +party: List#lt;Sheet#gt;
        +title: String?
    }
    class `PlayHolder` {
        +choose(choice: ChoiceGroup.Choice) Unit
        +close() Unit
        +endHere() Unit
        +leave() Unit
        +openParty() Unit
        +playAgain() Unit
        +screen: StateFlow#lt;PlayScreen#gt;
    }
    class `PlayIntents` {
        <<interface>>
        +choose(choice: ChoiceGroup.Choice)* Unit
        +close()* Unit
        +endHere()* Unit
        +openParty()* Unit
        +playAgain()* Unit
    }
    class `PlayScreen` {
        <<data>>
        +adventure: AdventureCard
        +open: PlayScreen.Open?
        +page: Page?
        +picture: ImageBitmap?
        +refusal: String?
        +run: PlayScreen.Run
        +underWay: Boolean
    }
    class `PlayScreen.Open` {
        <<sealed interface>>
    }
    class `PlayScreen.Open.EndingEarly` {
        <<data>>
        +choice: ChoiceGroup.Choice
    }
    class `PlayScreen.Open.Leaving` {
        <<data object>>
    }
    class `PlayScreen.Open.Party` {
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
    `PlayIntents` <|.. `PlayHolder`
    `PlayScreen.Open` <|.. `PlayScreen.Open.EndingEarly`
    `PlayScreen.Open` <|.. `PlayScreen.Open.Leaving`
    `PlayScreen.Open` <|.. `PlayScreen.Open.Party`
    `PlayScreen.Run` <|.. `PlayScreen.Run.Opening`
    `PlayScreen.Run` <|.. `PlayScreen.Run.Playing`
    `PlayScreen.Run` <|.. `PlayScreen.Run.Refused`
    `Page` --> `Closing` : closing
    `PlayHolder` --> `PlayScreen` : screen, shown
    `PlayScreen.Run.Playing` --> `Page` : page
    `PlayScreen` *-- `PlayScreen.Open` : open
    `PlayScreen` *-- `PlayScreen.Run` : run
    `PlayScreen` --> `Page` : page
```
