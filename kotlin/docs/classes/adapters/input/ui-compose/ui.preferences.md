# `ui.preferences`

The classes of `com.yonatankarp.reroll.ui.preferences`, in `adapters/input/ui-compose`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Preferences` {
        <<data>>
        +read(text: String)$ Preferences
        +sound: SoundSettings
        +textSize: TextSize
        +window: Preferences.Window?
        +written() String
    }
    class `Preferences.Window` {
        <<data>>
        +MOST: Int$
        +height: Int
        +width: Int
    }
    `Preferences` *-- `Preferences.Window` : window
```
