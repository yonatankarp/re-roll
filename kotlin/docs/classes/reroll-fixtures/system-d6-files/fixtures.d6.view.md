# `fixtures.d6.view`

The classes of `com.yonatankarp.reroll.fixtures.d6.view`, in `reroll-fixtures/system-d6-files`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `D6View` {
        <<object>>
        +choices(pending: Pending#lt;D6Frame, ChooseCost#gt;, state: D6State) List#lt;ChoiceGroup#gt;
        +line(occurrence: Occurrence#lt;LuckChanged#gt;, before: D6State) String?
        +party(state: D6State) List#lt;Sheet#gt;
        +playerDied(state: D6State) Boolean
    }
    `SystemView` <|.. `D6View` : SystemView#lt;D6State, D6Frame, ChooseCost, LuckChanged#gt;
```
