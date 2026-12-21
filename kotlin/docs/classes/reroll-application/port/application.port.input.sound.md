# `application.port.input.sound`

The classes of `com.yonatankarp.reroll.application.port.input.sound`, in `reroll-application/port`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Ambience` {
        <<enum>>
        Wind
        Cave
        Town
        Rain
        Storm
        Campfire
        Sea
        Swamp
        Temple
        Interior
        None
    }
    class `ReadSound` {
        <<interface>>
        +invoke(path: SoundPath)* Sound
    }
    class `Sound` {
        <<sealed interface>>
    }
    class `Sound.Found` {
        +bytes: ByteArray
    }
    class `Sound.Missing` {
        <<data object>>
    }
    class `SoundPath` {
        <<value>>
        +of(value: String)$ SoundPath
        +parse(value: String)$ SoundPath?
        +value: String
    }
    `Sound` <|.. `Sound.Found`
    `Sound` <|.. `Sound.Missing`
```
