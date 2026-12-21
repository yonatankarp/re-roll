# `kernel.encounter`

The classes of `com.yonatankarp.reroll.kernel.encounter`, in `reroll-domain/kernel`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Encounter` {
        <<interface>>
        value Id(value: String)
        +id: Encounter.Id
        +references: List#lt;ContentId#gt;
    }
    class `Encounter.Options` {
        <<data>>
        +canFlee: Boolean
        +defeatContinues: Boolean
        +standOffWins: Boolean
    }
    class `Encounter.Outcome` {
        <<enum>>
        Victory
        Defeat
        Flee
    }
```
