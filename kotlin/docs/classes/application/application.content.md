# `application.content`

The classes of `com.yonatankarp.reroll.application.content`, in `application`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ContentSource` {
        <<interface>>
        +adventures()* List#lt;PluginId#gt;
        +open(adventure: PluginId)* Opened
    }
    class `ListAdventures` {
        +invoke() List#lt;PluginId#gt;
    }
    class `Opened` {
        <<sealed interface>>
    }
    class `Opened.Ready` {
        +table: Table
    }
    class `Opened.Refused` {
        +issues: List#lt;Issue#gt;
    }
    class `StartRun` {
        +invoke(adventure: PluginId, settings: Map#lt;SystemSetting.Id, Option.Id#gt;) Started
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
    `Opened` <|.. `Opened.Ready`
    `Opened` <|.. `Opened.Refused`
    `Started` <|.. `Started.Playing`
    `Started` <|.. `Started.Refused`
    `ListAdventures` --> `ContentSource` : content
    `StartRun` --> `ContentSource` : content
```
