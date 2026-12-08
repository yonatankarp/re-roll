# `dnd.ability`

The classes of `com.yonatankarp.reroll.dnd.ability`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Ability` {
        <<enum>>
        Strength
        Dexterity
        Constitution
        Intelligence
        Wisdom
        Charisma
        value Score(value: Int)
    }
    class `AbilityScores` {
        +bestMental() Ability
        +get(ability: Ability) Ability.Score
    }
    class `ScoreMethod` {
        <<enum>>
        Standard
        PointBuy
        +POINT_BUY_BUDGET: Int$
        +STANDARD_ARRAY: List#lt;Int#gt;$
        +allows(scores: AbilityScores)* Boolean
        +pointsSpent(scores: AbilityScores)$ Int?
    }
    class `ScoreMethod.PointBuy` {
        +allows(arg0: AbilityScores) Boolean
    }
    class `ScoreMethod.Standard` {
        +allows(arg0: AbilityScores) Boolean
    }
    class `Skill` {
        <<enum>>
        Acrobatics
        AnimalHandling
        Arcana
        Athletics
        Deception
        History
        Insight
        Intimidation
        Investigation
        Medicine
        Nature
        Perception
        Performance
        Persuasion
        Religion
        SleightOfHand
        Stealth
        Survival
        +ability: Ability
    }
    `ScoreMethod` <|-- `ScoreMethod.PointBuy`
    `ScoreMethod` <|-- `ScoreMethod.Standard`
    `AbilityScores` ..> `Ability` : charisma, constitution, dexterity, intelligence, strength, wisdom
    `Skill` --> `Ability` : ability
```
