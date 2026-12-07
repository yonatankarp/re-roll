# `application.port.input.content`

The classes of `com.yonatankarp.reroll.application.port.input.content`, in `application/port`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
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
    class `ListAdventures` {
        <<interface>>
        +invoke()* List#lt;AdventureCard#gt;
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
    class `Picture` {
        <<sealed interface>>
    }
    class `Picture.Found` {
        +bytes: ByteArray
    }
    class `Picture.Missing` {
        <<data object>>
    }
    class `PicturePath` {
        <<value>>
        +of(value: String)$ PicturePath
        +parse(value: String)$ PicturePath?
        +value: String
    }
    class `ReadPicture` {
        <<interface>>
        +invoke(path: PicturePath)* Picture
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
    `Offered` <|.. `Offered.Refused`
    `Offered` <|.. `Offered.Settings`
    `Picture` <|.. `Picture.Found`
    `Picture` <|.. `Picture.Missing`
    `Started` <|.. `Started.Playing`
    `Started` <|.. `Started.Refused`
    `AdventureCard` --> `PicturePath` : cover
```
