# `application.port.input.content`

The classes of `com.yonatankarp.reroll.application.port.input.content`, in `application/port`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ListAdventures` {
        <<interface>>
        +invoke()* List#lt;PluginId#gt;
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
    `Started` <|.. `Started.Playing`
    `Started` <|.. `Started.Refused`
```
