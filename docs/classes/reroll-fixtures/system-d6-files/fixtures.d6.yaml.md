# `fixtures.d6.yaml`

The classes of `com.yonatankarp.reroll.fixtures.d6.yaml`, in `reroll-fixtures/system-d6-files`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `D6Files` {
        <<object>>
        +check(check: Yaml) Decoded#lt;D6Check#gt;
        +effect(name: String, args: Yaml) Decoded#lt;GainLuck#gt;?
        +encounter(encounter: Yaml.Mapping) Decoded#lt;D6Encounter#gt;
        +entry(folder: String, item: Yaml) Decoded#lt;D6Entry#gt;
        +leftUnread: Set#lt;String#gt;
        +predicate(name: String, args: Yaml) Decoded#lt;HasLuck#gt;?
    }
    `StoryFiles` <|.. `D6Files` : StoryFiles#lt;GainLuck, HasLuck, D6Check, D6Encounter#gt;
    `SystemFiles` <|.. `D6Files` : SystemFiles#lt;D6Entry#gt;
```
