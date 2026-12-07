# `ui.frame`

The classes of `com.yonatankarp.reroll.ui.frame`, in `adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Route` {
        <<sealed interface>>
    }
    class `Route.Shelf` {
        <<data object>>
    }
    class `TextSize` {
        <<enum>>
        Regular
        Large
        Larger
        Huge
        Largest
        +larger: TextSize?
        +percent: Int
        +smaller: TextSize?
    }
    class `WidthClass` {
        <<enum>>
        Phone
        Tablet
        Desktop
        +current()$ WidthClass
        +of(window: WindowSizeClass)$ WidthClass
    }
    `Route` <|.. `Route.Shelf`
```
