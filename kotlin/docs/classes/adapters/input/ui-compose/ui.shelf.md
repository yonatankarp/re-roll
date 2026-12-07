# `ui.shelf`

The classes of `com.yonatankarp.reroll.ui.shelf`, in `adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ShelfHolder` {
        +screen: StateFlow#lt;ShelfScreen#gt;
    }
    class `ShelfScreen` {
        <<sealed interface>>
    }
    class `ShelfScreen.Listed` {
        <<data>>
        +adventures: List#lt;PluginId#gt;
    }
    class `ShelfScreen.Listing` {
        <<data object>>
    }
    `ShelfScreen` <|.. `ShelfScreen.Listed`
    `ShelfScreen` <|.. `ShelfScreen.Listing`
    `ShelfHolder` --> `ShelfScreen` : screen, shown
```
