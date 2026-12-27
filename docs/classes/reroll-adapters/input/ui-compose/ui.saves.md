# `ui.saves`

The classes of `com.yonatankarp.reroll.ui.saves`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `SaveEntry` {
        <<sealed interface>>
        +label: String
        +name: SaveName
        +shelf: String
    }
    class `SaveEntry.Damaged` {
        <<data>>
        +label: String
        +name: SaveName
        +shelf: String
        +why: String
    }
    class `SaveEntry.Loadable` {
        <<data>>
        +adventure: AdventureCard
        +adventureTitle: String?
        +current: Boolean
        +date: String?
        +heading: String
        +kept: String
        +label: String
        +name: SaveName
        +picture: PicturePath?
        +scene: String?
        +shelf: String
    }
    class `SavesHolder` {
        +askToDelete(save: SaveEntry) Unit
        +delete() Unit
        +keep() Unit
        +retry() Unit
        +screen: StateFlow#lt;SavesScreen#gt;
        +select(save: SaveEntry) Unit
    }
    class `SavesScreen` {
        <<sealed interface>>
    }
    class `SavesScreen.Failed` {
        <<data>>
        +attempt: Int
        +notice: Notice
    }
    class `SavesScreen.Listed` {
        <<data>>
        +busy: Boolean
        +deleted: SaveEntry?
        +deleting: SaveEntry?
        +pictures: Map#lt;PicturePath, ImageBitmap#gt;
        +refusal: Notice?
        +saves: List#lt;SaveEntry#gt;
        +selected: SaveName?
    }
    class `SavesScreen.Listing` {
        <<data object>>
    }
    `SaveEntry` <|.. `SaveEntry.Damaged`
    `SaveEntry` <|.. `SaveEntry.Loadable`
    `SavesScreen` <|.. `SavesScreen.Failed`
    `SavesScreen` <|.. `SavesScreen.Listed`
    `SavesScreen` <|.. `SavesScreen.Listing`
    `SavesHolder` --> `SavesScreen` : screen, shown
    `SavesScreen.Listed` --> `SaveEntry` : deleted, deleting, saves
```
