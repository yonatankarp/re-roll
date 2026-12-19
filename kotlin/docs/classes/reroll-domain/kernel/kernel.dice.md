# `kernel.dice`

The classes of `com.yonatankarp.reroll.kernel.dice`, in `reroll-domain/kernel`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Dice` {
        <<interface>>
        +below(count: Int)* Int
        +roll(sides: Int) Int
    }
    class `Dice.Roll` {
        <<data>>
        +below: Int
        +value: Int
    }
    class `RngState` {
        <<data>>
        +a: Int
        +b: Int
        +c: Int
        +d: Int
        +fromSeed(seed: String)$ RngState
        ~next() Pair#lt;RngState, UInt#gt;
    }
    class `SeededDice` {
        +below(count: Int) Int
        +rolls: List#lt;Dice.Roll#gt;
        +state: RngState
    }
    `Dice` <|.. `SeededDice`
    `SeededDice` --> `Dice.Roll` : recorded, rolls
    `SeededDice` --> `RngState` : state
```
