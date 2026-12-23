# `application.port.input.print`

The classes of `com.yonatankarp.reroll.application.port.input.print`, in `reroll-application/port`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `FillOfficialSheet` {
        <<interface>>
        +invoke(sheet: Sheet)* Unit
    }
    class `FindOfficialSheet` {
        <<interface>>
        +invoke()* Boolean
    }
    class `PrintSheet` {
        <<interface>>
        +invoke(sheet: Sheet, adventure: String)* Unit
    }
```
