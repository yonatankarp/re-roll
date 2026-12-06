# `application.save`

The classes of `com.yonatankarp.reroll.application.save`, in `application`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `LoadRun` {
        +invoke(name: SaveName) Restored
    }
    class `Restored` {
        <<sealed interface>>
    }
    class `Restored.NoSuchSave` {
        <<data object>>
    }
    class `Restored.Playing` {
        +session: Session
    }
    class `Restored.Refused` {
        +findings: List#lt;Loaded.Finding#gt;
    }
    class `Restored.Unplayable` {
        +issues: List#lt;Issue#gt;
    }
    class `SaveName` {
        <<data>>
        +adventure: PluginId
        +name: String
    }
    class `SaveRun` {
        +invoke(session: Session, name: String) Unit
    }
    class `SaveStore` {
        <<interface>>
        +read(name: SaveName)* SavedText?
        +write(name: SaveName, text: SavedText)* Unit
    }
    `Restored` <|.. `Restored.NoSuchSave`
    `Restored` <|.. `Restored.Playing`
    `Restored` <|.. `Restored.Refused`
    `Restored` <|.. `Restored.Unplayable`
    `LoadRun` --> `SaveStore` : saves
    `SaveRun` --> `SaveStore` : saves
```
