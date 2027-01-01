# `ui.preferences`

The classes of `com.yonatankarp.reroll.ui.preferences`, in `reroll-adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Preferences` {
        <<data>>
        +oddsInWords: Boolean
        +read(text: String)$ Preferences
        +sound: SoundSettings
        +textSize: TextSize
        +window: Preferences.Window?
        +written() String
    }
    class `Preferences.Window` {
        <<data>>
        +NARROWEST: Int$
        +SHORTEST: Int$
        +TALLEST: Int$
        +WIDEST: Int$
        +height: Int
        +width: Int
        +within(width: Int, height: Int)$ Preferences.Window
    }
    `Preferences` *-- `Preferences.Window` : window
```
