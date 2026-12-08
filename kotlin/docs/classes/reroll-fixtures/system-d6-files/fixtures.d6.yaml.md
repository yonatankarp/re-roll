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
        +predicate(name: String, args: Yaml) Decoded#lt;HasLuck#gt;?
    }
    class `Item` {
        +notPlayed(key: String, reads: Function3#lt;Yaml?, String, List#lt;Flaw#gt;, T?#gt;) Unit
        +optional(key: String, reads: Function3#lt;Yaml?, String, List#lt;Flaw#gt;, T?#gt;) T?
        +read(value: Yaml, strict: Boolean, keys: Function1#lt;Item, T?#gt;)$ Decoded#lt;T#gt;
        +refuse(key: String, problem: Problem) Nothing?
        +required(key: String, reads: Function3#lt;Yaml?, String, List#lt;Flaw#gt;, T?#gt;) T?
    }
    class `Values` {
        <<object>>
        +contentId: Function3#lt;Yaml?, String, List#lt;Flaw#gt;, ContentId?#gt;
        +list(item: Function3#lt;Yaml?, String, List#lt;Flaw#gt;, T?#gt;, atLeastOne: Boolean) Function3#lt;Yaml?, String, List#lt;Flaw#gt;, List#lt;T#gt;?#gt;
        +oneOf(options: Map#lt;String, T#gt;) Function3#lt;Yaml?, String, List#lt;Flaw#gt;, T?#gt;
        +text: Function3#lt;Yaml?, String, List#lt;Flaw#gt;, String?#gt;
        +whole(least: Int, most: Int?) Function3#lt;Yaml?, String, List#lt;Flaw#gt;, Int?#gt;
    }
    `StoryFiles` <|.. `D6Files` : StoryFiles#lt;GainLuck, HasLuck, D6Check, D6Encounter#gt;
    `SystemFiles` <|.. `D6Files` : SystemFiles#lt;D6Entry#gt;
```
