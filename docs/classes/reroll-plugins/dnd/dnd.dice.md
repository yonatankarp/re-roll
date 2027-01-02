# `dnd.dice`

The classes of `com.yonatankarp.reroll.dnd.dice`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `D20Face` {
        <<value>>
        +ONE: D20Face$
        +TWENTY: D20Face$
        +compareTo(other: D20Face) Int
        +of(value: Int)$ D20Face
        +parse(value: Int)$ D20Face?
        +value: Int
    }
    class `D20Rolled` {
        <<data>>
        +counts: D20Face
        +higher: D20Face?
        +setAside: D20Face?
    }
    class `DiceExpression` {
        <<data>>
        +count: Int
        +die: Die
        +higherOfTwoAverage: Double
        +of(text: String)$ DiceExpression
        +parse(text: String)$ DiceExpression?
        +roll(dice: Dice, times: Int) Int
    }
    class `Die` {
        <<enum>>
        D4
        D6
        D8
        D10
        D12
        D20
        D100
        +sides: Int
    }
    class `Edge` {
        <<enum>>
        None
        Advantage
        Disadvantage
        +of(advantage: Boolean, disadvantage: Boolean)$ Edge
    }
    class `RollBonus` {
        <<data>>
        +dice: DiceExpression
        +skill: Skill?
        +subtracts: Boolean
        +to: RollBonus.Roll
    }
    class `RollBonus.Roll` {
        <<enum>>
        AttackRolls
        SavingThrows
        Checks
    }
    `D20Rolled` --> `D20Face` : counts, higher, setAside
    `DiceExpression` --> `Die` : die
    `RollBonus` *-- `RollBonus.Roll` : to
    `RollBonus` --> `DiceExpression` : dice
```
