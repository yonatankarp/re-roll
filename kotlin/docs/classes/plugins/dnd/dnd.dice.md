# `dnd.dice`

The classes of `com.yonatankarp.reroll.dnd.dice`, in `plugins/dnd`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `D20Roll` {
        +natural: Int
        +rolls: List#lt;Int#gt;
    }
    class `DiceExpression` {
        <<data>>
        +count: Int
        +die: Die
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
    `DiceExpression` --> `Die` : die
```
