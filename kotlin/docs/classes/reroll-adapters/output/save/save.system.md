# `save.system`

The classes of `com.yonatankarp.reroll.save.system`, in `reroll-adapters/output/save`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Kinded` {
        <<data>>
        +fields: Stored.Record
        +invoke(name: String, fields: Map#lt;String, Stored#gt;)$ Kinded
        +name: String
    }
    class `OwnKinds`~T~ {
        +read(kind: String, fields: Fields) T?
        +write(own: T) Stored.Record
    }
    class `SystemRecords`~S : SystemState, F : SystemFrame, R : Resume#lt;F#gt;, E : SystemEffect, V : SystemEvent~ {
        <<interface>>
        +readEffect(name: String, fields: Fields)* E?
        +readEvent(name: String, fields: Fields)* V?
        +readFrame(name: String, fields: Fields)* F?
        +readResume(name: String, fields: Fields)* R?
        +readState(fields: Fields)* S
        +system: PluginId
        +writeEffect(effect: E)* Kinded
        +writeEvent(event: V)* Kinded
        +writeFrame(frame: F)* Kinded
        +writeResume(resume: R)* Kinded
        +writeState(state: S)* Stored.Record
    }
    `OwnKinds` --> `Kinded` : write
```
