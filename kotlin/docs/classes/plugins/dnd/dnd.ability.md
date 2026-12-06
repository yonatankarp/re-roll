# `dnd.ability`

The classes of `com.yonatankarp.reroll.dnd.ability`, in `plugins/dnd`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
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
    `AbilityScores` ..> `Ability` : charisma, constitution, dexterity, intelligence, strength, wisdom
    `Skill` --> `Ability` : ability
```
