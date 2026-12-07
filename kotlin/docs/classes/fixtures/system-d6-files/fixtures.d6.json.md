# `fixtures.d6.json`

The classes of `com.yonatankarp.reroll.fixtures.d6.json`, in `fixtures/system-d6-files`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `D6Json` {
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
        +writeState(state: D6State) JsonObject
    }
    `SystemJson` <|.. `D6Json` : SystemJson#lt;D6State, D6Frame, ChooseCost, GainLuck, LuckChanged#gt;
```
