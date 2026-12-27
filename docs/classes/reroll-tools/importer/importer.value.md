# `importer.value`

The classes of `com.yonatankarp.reroll.importer.value`, in `reroll-tools/importer`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Value` {
        <<sealed interface>>
    }
    class `Value.Flag` {
        <<data>>
        +flag: Boolean
    }
    class `Value.Mapping` {
        +entries: List#lt;Pair#lt;String, Value#gt;#gt;
        +get(name: String) Value?
    }
    class `Value.Null` {
        <<data object>>
    }
    class `Value.Number` {
        <<data>>
        +number: Double
    }
    class `Value.Sequence` {
        +items: List#lt;Value#gt;
    }
    class `Value.Text` {
        <<data>>
        +text: String
    }
    `Value` <|.. `Value.Flag`
    `Value` <|.. `Value.Mapping`
    `Value` <|.. `Value.Null`
    `Value` <|.. `Value.Number`
    `Value` <|.. `Value.Sequence`
    `Value` <|.. `Value.Text`
    `Value.Mapping` --> `Value` : entries
    `Value.Sequence` --> `Value` : items
```
