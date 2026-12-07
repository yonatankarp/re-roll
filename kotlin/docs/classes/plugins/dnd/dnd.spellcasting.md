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
        +range: Int
        +upcast: DiceExpression?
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
    `SpellSlots.Caster` --> `SpellSlots` : slots
```
