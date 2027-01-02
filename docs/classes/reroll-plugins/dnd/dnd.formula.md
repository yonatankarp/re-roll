# `dnd.formula`

The classes of `com.yonatankarp.reroll.dnd.formula`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Amount` {
        +adding(more: Formula) Amount
        +averageAt(numbers: Numbers, times: Int) Double
        +bonusFor(numbers: Numbers) Int
        +diceFor(numbers: Numbers) DiceExpression?
        +doubledAverage(numbers: Numbers) Int
        +growing(growth: Amount.Growth) Amount?
        +roll(numbers: Numbers, dice: Dice, times: Int) Int
    }
    class `Amount.Growth` {
        +dice: DiceExpression
        ~gained(numbers: Numbers) Int
    }
    class `Amount.Rolled` {
        ~averageAt(numbers: Numbers, times: Int) Double
        ~diceFor(numbers: Numbers) DiceExpression?
        ~doubledAverage(numbers: Numbers) Int
        ~growing(growth: Amount.Growth) Amount.Rolled?
        ~roll(numbers: Numbers, dice: Dice, times: Int) Int
    }
    class `Formula` {
        +evaluate(numbers: Numbers) Int
        +plus(other: Formula) Formula
    }
    class `Formula.Term` {
        <<sealed interface>>
        +valueFor(numbers: Numbers)* Int
    }
    class `Formula.Term.AbilityMod` {
        +valueFor(numbers: Numbers) Int
    }
    class `Formula.Term.ClassLevel` {
        +valueFor(numbers: Numbers) Int
    }
    class `Formula.Term.ClassLevel.Portion` {
        <<enum>>
        Whole
        HalfRoundedUp
        +of(level: Int)* Int
    }
    class `Formula.Term.ClassLevel.Portion.HalfRoundedUp` {
        +of(arg0: Int) Int
    }
    class `Formula.Term.ClassLevel.Portion.Whole` {
        +of(arg0: Int) Int
    }
    class `Formula.Term.Proficiency` {
        <<object>>
        +valueFor(numbers: Numbers) Int
    }
    class `Formula.Term.Scaling` {
        +valueFor(numbers: Numbers) Int
    }
    class `Formula.Term.SpellSaveDc` {
        <<object>>
        +valueFor(numbers: Numbers) Int
    }
    class `Numbers` {
        <<interface>>
        +abilities: AbilityScores
        +classLevel(characterClass: ContentId)* Int
        +level: Int
        +proficiency: Int
        +scaling(key: ScalingKey)* Int?
        +spellSaveDc: Int
    }
    class `ScalingKey` {
        <<value>>
        +of(text: String)$ ScalingKey
        +parse(text: String)$ ScalingKey?
    }
    `Formula.Term.ClassLevel.Portion` <|-- `Formula.Term.ClassLevel.Portion.HalfRoundedUp`
    `Formula.Term.ClassLevel.Portion` <|-- `Formula.Term.ClassLevel.Portion.Whole`
    `Formula.Term` <|.. `Formula.Term.AbilityMod`
    `Formula.Term` <|.. `Formula.Term.ClassLevel`
    `Formula.Term` <|.. `Formula.Term.Proficiency`
    `Formula.Term` <|.. `Formula.Term.Scaling`
    `Formula.Term` <|.. `Formula.Term.SpellSaveDc`
    `Amount.Rolled` --> `Amount.Growth` : growths
    `Amount.Rolled` --> `ScalingKey` : countFrom
    `Amount` *-- `Amount.Rolled` : rolled
    `Amount` --> `Formula` : bonus
    `Formula.Term.ClassLevel` *-- `Formula.Term.ClassLevel.Portion` : portion
    `Formula.Term.Scaling` --> `ScalingKey` : key
    `Formula` *-- `Formula.Term` : terms
```
