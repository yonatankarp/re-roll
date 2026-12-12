# `application.port.input.save`

The classes of `com.yonatankarp.reroll.application.port.input.save`, in `reroll-application/port`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Autosave` {
        <<interface>>
        +invoke(session: Session)* Saved
    }
    class `DeleteSave` {
        <<interface>>
        +invoke(name: SaveName)* Deleted
    }
    class `Deleted` {
        <<sealed interface>>
    }
    class `Deleted.Gone` {
        <<data object>>
    }
    class `Deleted.NotDeleted` {
        <<data>>
        +said: String
    }
    class `ListSaves` {
        <<interface>>
        +invoke(playing: Session?)* List#lt;ListedSave#gt;
    }
    class `ListedSave` {
        <<sealed interface>>
        +name: SaveName
    }
    class `ListedSave.Damaged` {
        <<data>>
        +name: SaveName
        +said: String
    }
    class `ListedSave.Kept` {
        <<data>>
        +adventure: AdventureCard
        +card: SaveCard?
        +current: Boolean
        +earlierAutosave: Boolean
        +name: SaveName
    }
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
        +changed: List#lt;Loaded.Changed#gt;
        +session: Session
    }
    class `Restored.Refused` {
        +findings: List#lt;Loaded.Finding#gt;
    }
    class `Restored.Unplayable` {
        +issues: List#lt;Issue#gt;
    }
    class `SaveCard` {
        <<data>>
        +ended: Boolean
        +hero: String?
        +kind: SaveCard.Kind
        +picture: PicturePath?
        +savedAt: Instant
        +scene: String?
        +steps: Int?
    }
    class `SaveCard.Kind` {
        <<enum>>
        Autosave
        Manual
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
    `Deleted` <|.. `Deleted.Gone`
    `Deleted` <|.. `Deleted.NotDeleted`
    `ListedSave` <|.. `ListedSave.Damaged`
    `ListedSave` <|.. `ListedSave.Kept`
    `Restored` <|.. `Restored.NoSuchSave`
    `Restored` <|.. `Restored.NotRead`
    `Restored` <|.. `Restored.Playing`
    `Restored` <|.. `Restored.Refused`
    `Restored` <|.. `Restored.Unplayable`
    `Saved` <|.. `Saved.Kept`
    `Saved` <|.. `Saved.NameTooLong`
    `Saved` <|.. `Saved.NotKept`
    `ListedSave.Damaged` --> `SaveName` : name
    `ListedSave.Kept` --> `SaveCard` : card
    `ListedSave.Kept` --> `SaveName` : name
    `ListedSave` --> `SaveName` : name
    `SaveCard` *-- `SaveCard.Kind` : kind
```
