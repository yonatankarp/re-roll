# `application.port.input.content`

The classes of `com.yonatankarp.reroll.application.port.input.content`, in `reroll-application/port`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `AdventureCard` {
        <<data>>
        +blurb: String?
        +cover: PicturePath?
        +id: PluginId
        +levels: String?
        +title: String
    }
    class `InstallZip` {
        <<interface>>
        +invoke()* ZipInstalled
    }
    class `ListAdventures` {
        <<interface>>
        +invoke()* List#lt;AdventureCard#gt;
        +rootsOutside()* List#lt;String#gt;
    }
    class `Offered` {
        <<sealed interface>>
    }
    class `Offered.Refused` {
        +issues: List#lt;Issue#gt;
    }
    class `Offered.Settings` {
        +settings: List#lt;SystemSetting#gt;
    }
    class `OpenContentFolder` {
        <<interface>>
        +invoke()* Unit
    }
    class `RestartRun` {
        <<interface>>
        +invoke(session: Session)* Started
    }
    class `SettingsFor` {
        <<interface>>
        +invoke(adventure: PluginId)* Offered
    }
    class `StartRun` {
        <<interface>>
        +invoke(adventure: PluginId, settings: Map#lt;SystemSetting.Id, Option.Id#gt;)* Started
    }
    class `Started` {
        <<sealed interface>>
    }
    class `Started.Playing` {
        +session: Session
    }
    class `Started.Refused` {
        +issues: List#lt;Issue#gt;
    }
    class `ZipInstalled` {
        <<sealed interface>>
    }
    class `ZipInstalled.Installed` {
        <<data>>
        +names: List#lt;String#gt;
    }
    class `ZipInstalled.NonePicked` {
        <<data object>>
    }
    class `ZipInstalled.Refused` {
        <<data>>
        +said: String
    }
    `Offered` <|.. `Offered.Refused`
    `Offered` <|.. `Offered.Settings`
    `Started` <|.. `Started.Playing`
    `Started` <|.. `Started.Refused`
    `ZipInstalled` <|.. `ZipInstalled.Installed`
    `ZipInstalled` <|.. `ZipInstalled.NonePicked`
    `ZipInstalled` <|.. `ZipInstalled.Refused`
```
