# `ui.shelf`

The classes of `com.yonatankarp.reroll.ui.shelf`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ContentCases` {
        +install: InstallZip
        +open: OpenContentFolder
    }
    class `Paging` {
        +cardsGone: Int
        +count: Int
        +counted(pages: Int) Unit
        +focusedRow: Int?
        +open: Int
        +openRows: IntRange
        +turn(by: Int, byKey: Boolean) Unit
    }
    class `SetupHolder` {
        +choose(setting: SystemSetting.Id, option: Option.Id) Unit
        +retry() Unit
        +screen: StateFlow#lt;SetupScreen#gt;
    }
    class `SetupScreen` {
        <<data>>
        +adventure: AdventureCard
        +cover: ImageBitmap?
        +offer: SetupScreen.Offer
    }
    class `SetupScreen.Offer` {
        <<sealed interface>>
    }
    class `SetupScreen.Offer.Failed` {
        <<data>>
        +attempt: Int
        +notice: Notice
    }
    class `SetupScreen.Offer.Opening` {
        <<data object>>
    }
    class `SetupScreen.Offer.Refused` {
        <<data>>
        +notice: Notice
    }
    class `SetupScreen.Offer.Settings` {
        <<data>>
        +chosen: Map#lt;SystemSetting.Id, Option.Id#gt;
        +settings: List#lt;SystemSetting#gt;
    }
    class `ShelfHolder` {
        +filter(text: String) Unit
        +installZip() Unit
        +openFolder() Unit
        +retry() Unit
        +screen: StateFlow#lt;ShelfScreen#gt;
        +showSaves() Unit
        +storeLeft(times: Int) Unit
        +windowFocused(focused: Boolean) Unit
    }
    class `ShelfScreen` {
        <<sealed interface>>
    }
    class `ShelfScreen.Continuing` {
        <<data>>
        +kept: String
        +painting: ImageBitmap?
        +save: ListedSave.Kept
        +where: String?
    }
    class `ShelfScreen.Failed` {
        <<data>>
        +attempt: Int
        +notice: Notice
    }
    class `ShelfScreen.Install` {
        <<sealed interface>>
    }
    class `ShelfScreen.Install.Failed` {
        <<data>>
        +notice: Notice
    }
    class `ShelfScreen.Install.Installed` {
        <<data>>
        +said: String
    }
    class `ShelfScreen.Install.Offered` {
        <<data object>>
    }
    class `ShelfScreen.Install.Working` {
        <<data object>>
    }
    class `ShelfScreen.Listed` {
        <<data>>
        +adventures: List#lt;AdventureCard#gt;
        +continuing: ShelfScreen.Continuing?
        +covers: Map#lt;PluginId, ImageBitmap#gt;
        +filter: String
        +filterable: Boolean
        +install: ShelfScreen.Install?
        +saves: List#lt;ListedSave#gt;
        +shown: List#lt;AdventureCard#gt;
        +unread: List#lt;Notice#gt;
        +wanted: String
    }
    class `ShelfScreen.Listing` {
        <<data object>>
    }
    `SetupScreen.Offer` <|.. `SetupScreen.Offer.Failed`
    `SetupScreen.Offer` <|.. `SetupScreen.Offer.Opening`
    `SetupScreen.Offer` <|.. `SetupScreen.Offer.Refused`
    `SetupScreen.Offer` <|.. `SetupScreen.Offer.Settings`
    `ShelfScreen.Install` <|.. `ShelfScreen.Install.Failed`
    `ShelfScreen.Install` <|.. `ShelfScreen.Install.Installed`
    `ShelfScreen.Install` <|.. `ShelfScreen.Install.Offered`
    `ShelfScreen.Install` <|.. `ShelfScreen.Install.Working`
    `ShelfScreen` <|.. `ShelfScreen.Failed`
    `ShelfScreen` <|.. `ShelfScreen.Listed`
    `ShelfScreen` <|.. `ShelfScreen.Listing`
    `SetupHolder` --> `SetupScreen` : screen, shown
    `SetupScreen` *-- `SetupScreen.Offer` : offer
    `ShelfHolder` --> `ContentCases` : content
    `ShelfHolder` --> `ShelfScreen.Continuing` : continuing
    `ShelfHolder` --> `ShelfScreen` : screen, shown
    `ShelfScreen.Listed` --> `ShelfScreen.Continuing` : continuing
    `ShelfScreen.Listed` --> `ShelfScreen.Install` : install
```
