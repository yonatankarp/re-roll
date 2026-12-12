# `dnd.spellcasting`

The classes of `com.yonatankarp.reroll.dnd.spellcasting`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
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
    class `ListedSpell` {
        <<sealed interface>>
        +acts: Boolean
        +id: Spell.Id
        +level: Spell.Level
    }
    class `Spell` {
        value Id(id: ContentId)
        value Level(value: Int)
        +acts: Boolean
        +averageDamageAt(tier: CantripTier) Double
        +beamsAt(tier: CantripTier) Int
        +castingTime: Spell.CastingTime
        +concentration: Int?
        +damageAt(tier: CantripTier) Damage
        +damageWith(slot: Spell.Level) Damage
        +id: Spell.Id
        +isCantrip: Boolean
        +laterDamageWith(slot: Spell.Level) Spell.Resolution.Attack.OnHit.DamageAtItsTurnEnd?
        +level: Spell.Level
        +levelsAbove(slot: Spell.Level) Int
        +range: Int
        +resolves: Spell.Resolution
        +upcasts: Boolean
    }
    class `Spell.CastingTime` {
        <<enum>>
        Action
        BonusAction
        Reaction
    }
    class `Spell.Resolution` {
        <<sealed interface>>
    }
    class `Spell.Resolution.Attack` {
        ~average(times: Int) Double
        +beams: Int
        ~damage(times: Int, more: Function1#lt;Spell.Resolution.Attack, DiceExpression?#gt;) Damage
        +halvesOnAMiss: Boolean
        ~laterDamage(levelsAbove: Int) Spell.Resolution.Attack.OnHit.DamageAtItsTurnEnd?
        +moreBeams: Int
        +onHit: Spell.Resolution.Attack.OnHit?
        +upcast: DiceExpression?
        ~upgrade: DiceExpression?
    }
    class `Spell.Resolution.Attack.OnHit` {
        <<sealed interface>>
    }
    class `Spell.Resolution.Attack.OnHit.DamageAtItsTurnEnd` {
        <<data>>
        +dice: DiceExpression
        +type: DamageType
    }
    class `Spell.Resolution.Attack.OnHit.NoHealing` {
        <<data object>>
    }
    class `Spell.Resolution.Attack.OnHit.NoOpportunityAttacks` {
        <<data object>>
    }
    class `Spell.Resolution.Attack.OnHit.OpenToTheNextAttack` {
        <<data object>>
    }
    class `Spell.Resolution.Automatic` {
        +bonuses: List#lt;RollBonus#gt;
        +cure: Spell.Resolution.Automatic.Cure?
        +damage: Damage?
        +healing: Spell.Resolution.Automatic.Healing?
        +mark: Spell.Resolution.Automatic.Mark?
        +moreTargets: Int
        +side: Spell.Side
        +targets: Spell.Targets
        +targetsAbove(levelsAbove: Int) Spell.Targets
        +toughness: Spell.Resolution.Automatic.Toughness?
        +ward: Spell.Resolution.Automatic.Ward?
    }
    class `Spell.Resolution.Automatic.Cure` {
        +conditions: Set#lt;Condition#gt;
        +worstOf(has: Function1#lt;Condition, Boolean#gt;) Condition?
    }
    class `Spell.Resolution.Automatic.Healing` {
        +diceAbove(levelsAbove: Int) DiceExpression
        +upcast: DiceExpression
    }
    class `Spell.Resolution.Automatic.Mark` {
        <<data>>
        +dice: DiceExpression
        +type: DamageType
    }
    class `Spell.Resolution.Automatic.Toughness` {
        <<data>>
        +points: Int
    }
    class `Spell.Resolution.Automatic.Ward` {
        <<sealed interface>>
    }
    class `Spell.Resolution.Automatic.Ward.BaseArmorClass` {
        <<data>>
        +base: Int
    }
    class `Spell.Resolution.Automatic.Ward.HeldArmorClass` {
        <<data>>
        +bonus: Int
    }
    class `Spell.Resolution.Automatic.Ward.RaisedArmorClass` {
        <<data>>
        +bonus: Int
    }
    class `Spell.Resolution.Save` {
        value Sphere(radius: Int)
        +ability: Ability
        +area: Spell.Resolution.Save.Sphere?
        +onFail: Spell.Resolution.Save.OnFail
    }
    class `Spell.Resolution.Save.OnFail` {
        <<sealed interface>>
    }
    class `Spell.Resolution.Save.OnFail.Afflicts` {
        +conditions: List#lt;Condition#gt;
        +endsOnDamage: Boolean
        +savesOnDamage: Boolean
        +shaken: Boolean
        +worse: Condition?
    }
    class `Spell.Resolution.Save.OnFail.Commanded` {
        +commands: List#lt;Spell.Resolution.Save.OnFail.Commanded.Command#gt;
    }
    class `Spell.Resolution.Save.OnFail.Commanded.Command` {
        <<enum>>
        Halt
        Grovel
    }
    class `Spell.Resolution.Save.OnFail.Damages` {
        ~dice: DiceExpression
        ~type: DamageType
        ~upgrade: DiceExpression?
    }
    class `Spell.Side` {
        <<enum>>
        Foes
        Allies
    }
    class `Spell.Targets` {
        <<sealed interface>>
        +count: Int
    }
    class `Spell.Targets.Creatures` {
        <<data>>
        +count: Int
    }
    class `Spell.Targets.Darts` {
        <<data>>
        +count: Int
    }
    class `SpellSlots` {
        +None: SpellSlots$
        +countLeft(spent: Function1#lt;Spell.Level, Int#gt;) Int
        +counts: List#lt;Int#gt;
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
    class `StorySpell` {
        <<data>>
        +acts: Boolean
        +id: Spell.Id
        +level: Spell.Level
    }
    `ListedSpell` <|.. `Spell`
    `ListedSpell` <|.. `StorySpell`
    `Spell.Resolution.Attack.OnHit` <|.. `Spell.Resolution.Attack.OnHit.DamageAtItsTurnEnd`
    `Spell.Resolution.Attack.OnHit` <|.. `Spell.Resolution.Attack.OnHit.NoHealing`
    `Spell.Resolution.Attack.OnHit` <|.. `Spell.Resolution.Attack.OnHit.NoOpportunityAttacks`
    `Spell.Resolution.Attack.OnHit` <|.. `Spell.Resolution.Attack.OnHit.OpenToTheNextAttack`
    `Spell.Resolution.Automatic.Ward` <|.. `Spell.Resolution.Automatic.Ward.BaseArmorClass`
    `Spell.Resolution.Automatic.Ward` <|.. `Spell.Resolution.Automatic.Ward.HeldArmorClass`
    `Spell.Resolution.Automatic.Ward` <|.. `Spell.Resolution.Automatic.Ward.RaisedArmorClass`
    `Spell.Resolution.Save.OnFail` <|.. `Spell.Resolution.Save.OnFail.Afflicts`
    `Spell.Resolution.Save.OnFail` <|.. `Spell.Resolution.Save.OnFail.Commanded`
    `Spell.Resolution.Save.OnFail` <|.. `Spell.Resolution.Save.OnFail.Damages`
    `Spell.Resolution` <|.. `Spell.Resolution.Attack`
    `Spell.Resolution` <|.. `Spell.Resolution.Automatic`
    `Spell.Resolution` <|.. `Spell.Resolution.Save`
    `Spell.Targets` <|.. `Spell.Targets.Creatures`
    `Spell.Targets` <|.. `Spell.Targets.Darts`
    `ListedSpell` ..> `Spell` : id, level
    `Spell.Resolution.Attack` *-- `Spell.Resolution.Attack.OnHit` : onHit
    `Spell.Resolution.Automatic` *-- `Spell.Resolution.Automatic.Cure` : cure
    `Spell.Resolution.Automatic` *-- `Spell.Resolution.Automatic.Healing` : healing
    `Spell.Resolution.Automatic` *-- `Spell.Resolution.Automatic.Mark` : mark
    `Spell.Resolution.Automatic` *-- `Spell.Resolution.Automatic.Toughness` : toughness
    `Spell.Resolution.Automatic` *-- `Spell.Resolution.Automatic.Ward` : ward
    `Spell.Resolution.Automatic` --> `Spell.Side` : side
    `Spell.Resolution.Automatic` --> `Spell.Targets` : targets
    `Spell.Resolution.Save.OnFail.Commanded` *-- `Spell.Resolution.Save.OnFail.Commanded.Command` : commands
    `Spell.Resolution.Save` *-- `Spell.Resolution.Save.OnFail` : onFail
    `SpellSlots.Caster` --> `SpellSlots` : slots
    `Spell` *-- `Spell.CastingTime` : castingTime
    `Spell` *-- `Spell.Resolution` : resolves
    `StorySpell` ..> `Spell` : id, level
```
