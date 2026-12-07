# `application.port.input.save`

The classes of `com.yonatankarp.reroll.application.port.input.save`, in `application/port`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `LoadRun` {
        <<interface>>
        +invoke(name: SaveName)* Restored
    }
    class `Restored` {
        <<sealed interface>>
    }
    class `Restored.NoSuchSave` {
        <<data object>>
    }
    class `Restored.NotRead` {
        <<data>>
        +said: String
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
        <<interface>>
        +invoke(session: Session, name: String)* Saved
    }
    class `Saved` {
        <<sealed interface>>
    }
    class `Saved.Kept` {
        <<data object>>
    }
    class `Saved.NameTooLong` {
        <<data object>>
    }
    class `Saved.NotKept` {
        <<data>>
        +said: String
    }
    `Restored` <|.. `Restored.NoSuchSave`
    `Restored` <|.. `Restored.NotRead`
    `Restored` <|.. `Restored.Playing`
    `Restored` <|.. `Restored.Refused`
    `Restored` <|.. `Restored.Unplayable`
    `Saved` <|.. `Saved.Kept`
    `Saved` <|.. `Saved.NameTooLong`
    `Saved` <|.. `Saved.NotKept`
```
