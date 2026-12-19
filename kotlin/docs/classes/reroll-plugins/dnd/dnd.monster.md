# `dnd.monster`

The classes of `com.yonatankarp.reroll.dnd.monster`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Monster` {
        value Id(id: ContentId)
        +actions: List#lt;Monster.Action#gt;
        +advantageDamage: DiceExpression?
        +bonusTactics: Set#lt;Tactic#gt;
        +creatureType: Monster.CreatureType?
        +damageResponse: DamageResponse
        +immuneTo(condition: Condition) Boolean
        +initiative: Int
        +saveModifier(ability: Ability) Int
        +senses() Senses
        +speed: Int
        +stats() Stats
    }
    class `Monster.Action` {
        +attack: Attack
        +name: String
    }
    class `Monster.CreatureType` {
        <<enum>>
        Aberration
        Beast
        Celestial
        Construct
        Dragon
        Elemental
        Fey
        Fiend
        Giant
        Humanoid
        Monstrosity
        Ooze
        Plant
        Undead
        +studiedWith: Skill
    }
    `Monster` *-- `Monster.Action` : actions
    `Monster` *-- `Monster.CreatureType` : creatureType
```
