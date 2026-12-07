# `dnd.spellcasting`

The classes of `com.yonatankarp.reroll.dnd.spellcasting`, in `plugins/dnd`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `CantripTier` {
        <<enum>>
        BelowFive
        FromFive
        FromEleven
        FromSeventeen
        +at(level: Level)$ CantripTier
        +upgrades: Int
    }
    class `Spell` {
        value Id(id: ContentId)
        value Level(value: Int)
        +damageAt(tier: CantripTier) Damage
        +damageWith(slot: Spell.Level) Damage
        +id: Spell.Id
        +isCantrip: Boolean
        +level: Spell.Level
        +levelsAbove(slot: Spell.Level) Int
        +range: Int
        +resolves: Spell.Resolution
        +upcasts: Boolean
    }
    class `Spell.Resolution` {
        <<sealed interface>>
    }
    class `Spell.Resolution.Attack` {
        ~damage(times: Int, more: Function1#lt;Spell.Resolution.Attack, DiceExpression?#gt;) Damage
        ~upcast: DiceExpression?
        ~upgrade: DiceExpression?
    }
    class `Spell.Resolution.Automatic` {
        +bonuses: List#lt;RollBonus#gt;
        +damage: Damage?
        +moreTargets: Int
        +side: Spell.Resolution.Automatic.Side
        +targets: Spell.Resolution.Automatic.Targets
        +targetsAbove(levelsAbove: Int) Spell.Resolution.Automatic.Targets
    }
    class `Spell.Resolution.Automatic.Side` {
        <<enum>>
        Foes
        Allies
    }
    class `Spell.Resolution.Automatic.Targets` {
        <<sealed interface>>
        +count: Int
    }
    class `Spell.Resolution.Automatic.Targets.Creatures` {
        <<data>>
        +count: Int
    }
    class `Spell.Resolution.Automatic.Targets.Darts` {
        <<data>>
        +count: Int
    }
    class `SpellSlots` {
        +None: SpellSlots$
        +isEmpty: Boolean
        +levelsLeft(spent: Function1#lt;Spell.Level, Int#gt;) List#lt;Spell.Level#gt;
        +multiclass(casters: List#lt;SpellSlots.Caster#gt;)$ SpellSlots?
        +of(counts: List#lt;Int#gt;)$ SpellSlots
        +parse(counts: List#lt;Int#gt;)$ SpellSlots?
    }
    class `SpellSlots.Caster` {
        +level: Level
        +slots: SpellSlots
    }
    `Spell.Resolution.Automatic.Targets` <|.. `Spell.Resolution.Automatic.Targets.Creatures`
    `Spell.Resolution.Automatic.Targets` <|.. `Spell.Resolution.Automatic.Targets.Darts`
    `Spell.Resolution` <|.. `Spell.Resolution.Attack`
    `Spell.Resolution` <|.. `Spell.Resolution.Automatic`
    `Spell.Resolution.Automatic` *-- `Spell.Resolution.Automatic.Side` : side
    `Spell.Resolution.Automatic` *-- `Spell.Resolution.Automatic.Targets` : targets
    `SpellSlots.Caster` --> `SpellSlots` : slots
    `Spell` *-- `Spell.Resolution` : resolves
```
