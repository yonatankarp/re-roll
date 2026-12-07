# `dnd.monster`

The classes of `com.yonatankarp.reroll.dnd.monster`, in `plugins/dnd`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Monster` {
        value Id(id: ContentId)
        +advantageDamage: DiceExpression?
        +bonusTactics: Set#lt;Tactic#gt;
        +damageResponse: DamageResponse
        +initiative: Int
        +senses() Senses
        +speed: Int
        +stats() Stats
    }
    class `Monster.Action` {
        +attack: Attack
        +name: String
    }
    `Monster` *-- `Monster.Action` : actions
```
