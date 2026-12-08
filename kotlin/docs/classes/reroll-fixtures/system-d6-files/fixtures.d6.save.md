# `fixtures.d6.save`

The classes of `com.yonatankarp.reroll.fixtures.d6.save`, in `reroll-fixtures/system-d6-files`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `D6Records` {
        <<object>>
        +readEffect(name: String, fields: Fields) GainLuck?
        +readEvent(name: String, fields: Fields) LuckChanged?
        +readFrame(name: String, fields: Fields) D6Frame?
        +readResume(name: String, fields: Fields) ChooseCost?
        +readState(fields: Fields) D6State
        +system: PluginId
        +writeEffect(effect: GainLuck) Kinded
        +writeEvent(event: LuckChanged) Kinded
        +writeFrame(frame: D6Frame) Kinded
        +writeResume(resume: ChooseCost) Kinded
        +writeState(state: D6State) Stored.Record
    }
    `SystemRecords` <|.. `D6Records` : SystemRecords#lt;D6State, D6Frame, ChooseCost, GainLuck, LuckChanged#gt;
```
