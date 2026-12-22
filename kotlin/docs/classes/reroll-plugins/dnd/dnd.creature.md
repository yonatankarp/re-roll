# `dnd.creature`

The classes of `com.yonatankarp.reroll.dnd.creature`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Senses` {
        <<data>>
        +NONE: Senses$
        +blindsight: Int
        +blindsightReaches(feet: Int) Boolean
        +darkvision: Int
        +sees(feet: Int, light: Light) Boolean
        +seesInvisibleAt(feet: Int) Boolean
        +truesight: Int
    }
    class `Size` {
        <<enum>>
        Tiny
        Small
        Medium
        Large
        Huge
        Gargantuan
    }
    class `Stats` {
        +abilities: AbilityScores
        +actions: List#lt;KnownAction#gt;
        +armorClass: Int
        +classLevel(characterClass: ContentId) Int
        +maxHp: Int
        +multiattack: Int
        +proficiency: Int
        +routines: Map#lt;KnownAction.Id, List#lt;KnownAction.Id#gt;#gt;?
        +scaling(key: ScalingKey) Int?
        +spellSaveDc: Int
    }
    `Numbers` <|.. `Stats`
```
