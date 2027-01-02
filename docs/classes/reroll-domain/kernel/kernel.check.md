# `kernel.check`

The classes of `com.yonatankarp.reroll.kernel.check`, in `reroll-domain/kernel`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Check` {
        <<interface>>
        +references: List#lt;ContentId#gt;
    }
    class `CheckResult`~out V : SystemEvent, out F : SystemFrame, out R : Resume#lt;F#gt;~ {
        +events: List#lt;Occurrence#lt;V#gt;#gt;
        +next: List#lt;Next#lt;F, R#gt;#gt;
        +outcome: Outcomes.Key
    }
    class `Outcomes` {
        value Key(value: String)
        value Name(value: String)
        +keys: List#lt;Outcomes.Key#gt;
        +named(name: Outcomes.Name) List#lt;Outcomes.Key#gt;?
    }
    `CheckResult` ..> `Outcomes` : outcome
```
