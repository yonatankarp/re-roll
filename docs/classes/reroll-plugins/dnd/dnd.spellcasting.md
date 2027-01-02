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
        +alsoSpends: Spell.Level?
        +averageDamageAt(tier: CantripTier) Double
        +beamsAt(tier: CantripTier) Int
        +beamsAt(tier: CantripTier, levelsAbove: Int) Int
        +castingTime: Spell.CastingTime
        +concentration: Int?
        +creatureTypes: Set#lt;CreatureType#gt;
        +doublesRange: Boolean
        +id: Spell.Id
        +isCantrip: Boolean
        +level: Spell.Level
        +levelsAbove(slot: Spell.Level) Int
        +material: Spell.Material?
        +materialComponent: Boolean
        +onlyBetweenFights: Boolean
        +range: Int
        +rangeAt(tier: CantripTier) Int
        +resolves: Spell.Resolution
        +ritual: Boolean
        +seen: Boolean
        +takesAHand: Boolean
        +trigger: Spell.Trigger?
        +upcasts: Boolean
    }
    class `Spell.CastingTime` {
        <<enum>>
        Action
        BonusAction
        Reaction
    }
    class `Spell.Material` {
        <<data>>
        +consumes: Coins
        +items: Set#lt;ContentId#gt;
        +worth: Coins
    }
    class `Spell.Resolution` {
        <<sealed interface>>
    }
    class `Spell.Resolution.Attack` {
        ~average(times: Int) Double
        +beams: Int
        +damageAt(tier: CantripTier) Damage
        +damageWith(levelsAbove: Int) Damage
        +halvesOnAMiss: Boolean
        +laterDamageWith(levelsAbove: Int) Spell.Resolution.Attack.OnHit.DamageAtItsTurnEnd?
        +leap: Spell.Resolution.Attack.Leap?
        +moreBeams: Int
        +onHit: Spell.Resolution.Attack.OnHit?
        +types: List#lt;DamageType#gt;
        +upcast: DiceExpression?
        +upcastBeams: Int
        ~upgrade: DiceExpression?
    }
    class `Spell.Resolution.Attack.Leap` {
        <<data>>
        +feet: Int
    }
    class `Spell.Resolution.Attack.OnHit` {
        <<sealed interface>>
    }
    class `Spell.Resolution.Attack.OnHit.Afflicts` {
        <<data>>
        +condition: Condition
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
        <<sealed interface>>
        +lingers: Boolean
        +moreTargets: Int
        +side: Spell.Side
        +targets: Spell.Targets
        +targetsAbove(levelsAbove: Int)* Spell.Targets
    }
    class `Spell.Resolution.Automatic.Bonuses` {
        +bonuses: List#lt;RollBonus#gt;
        +lingers: Boolean
    }
    class `Spell.Resolution.Automatic.Cure` {
        +conditions: Set#lt;Condition#gt;
        +lingers: Boolean
        +worstOf(has: Function1#lt;Condition, Boolean#gt;) Condition?
    }
    class `Spell.Resolution.Automatic.Darts` {
        +damage: Damage
        +lingers: Boolean
        +moreTargets: Int
        +side: Spell.Side
        +targets: Spell.Targets.Darts
        +targetsAbove(levelsAbove: Int) Spell.Targets.Darts
    }
    class `Spell.Resolution.Automatic.Favor` {
        <<data>>
        +dice: DiceExpression
        +lingers: Boolean
        +minutes: Int
        +type: DamageType
    }
    class `Spell.Resolution.Automatic.Gift` {
        <<sealed interface>>
        +lingers: Boolean
    }
    class `Spell.Resolution.Automatic.Gives` {
        +gift: Spell.Resolution.Automatic.Gift
        +lingers: Boolean
        +moreTargets: Int
        +side: Spell.Side
        +targets: Spell.Targets.Creatures
        +targetsAbove(levelsAbove: Int) Spell.Targets.Creatures
    }
    class `Spell.Resolution.Automatic.Glows` {
        <<data>>
        +follows: Boolean
        +glow: Glow
        +lingers: Boolean
    }
    class `Spell.Resolution.Automatic.Healing` {
        +diceAbove(levelsAbove: Int) DiceExpression
        +lingers: Boolean
        +upcast: DiceExpression
    }
    class `Spell.Resolution.Automatic.Mark` {
        <<data>>
        +dice: DiceExpression
        +hinders: List#lt;Ability#gt;
        +laterTurn: Boolean
        +lingers: Boolean
        +moves: Boolean
        +type: DamageType
    }
    class `Spell.Resolution.Automatic.Revival` {
        <<data>>
        +hp: Int
        +lingers: Boolean
        +withinRounds: Int
    }
    class `Spell.Resolution.Automatic.Stabilize` {
        <<data object>>
        +lingers: Boolean
    }
    class `Spell.Resolution.Automatic.Toughness` {
        <<data>>
        +lingers: Boolean
        +points: Int
        +pointsAbove(levelsAbove: Int) Int
        +upcast: Int
    }
    class `Spell.Resolution.Automatic.Ward` {
        <<sealed interface>>
    }
    class `Spell.Resolution.Automatic.Ward.BaseArmorClass` {
        <<data>>
        +base: Int
        +lingers: Boolean
        +minutes: Int
    }
    class `Spell.Resolution.Automatic.Ward.HeldArmorClass` {
        <<data>>
        +bonus: Int
        +lingers: Boolean
    }
    class `Spell.Resolution.Automatic.Ward.RaisedArmorClass` {
        <<data>>
        +bonus: Int
        +lingers: Boolean
    }
    class `Spell.Resolution.Save` {
        value Cube(side: Int)
        value PlacedCube(side: Int)
        value RoughCube(side: Int)
        +ability: Ability
        +advantage: Boolean
        +area: Spell.Resolution.Save.Area?
        +edges: List#lt;SaveEdge#gt;
        +moreTargets: Int
        +onFail: Spell.Resolution.Save.OnFail
        +targets: Int
        +targetsAbove(levelsAbove: Int) Spell.Targets.Creatures
        +together: Spell.Resolution.Save.Together?
    }
    class `Spell.Resolution.Save.Area` {
        <<sealed interface>>
    }
    class `Spell.Resolution.Save.OnFail` {
        <<sealed interface>>
    }
    class `Spell.Resolution.Save.OnFail.Afflicts` {
        +breaksFree: Skill?
        +conditions: List#lt;Condition#gt;
        +endsOnCasterSideDamage: Boolean
        +endsOnDamage: Boolean
        +endsWith: Map#lt;Condition, Condition#gt;
        +immuneWith: Map#lt;Condition, Condition#gt;
        +minutes: Int?
        +savesAgain: Boolean
        +savesOnDamage: Boolean
        +shaken: Boolean
        +sparedPeoples: Set#lt;String#gt;
        +sparedTypes: Set#lt;CreatureType#gt;
        +sparesExhaustionImmune: Boolean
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
        +damageAt(tier: CantripTier) Damage
        +damageWith(levelsAbove: Int) Damage
        ~dice: DiceExpression
        +halved: Boolean
        +rider: Spell.Resolution.Save.OnFail.Damages.Rider?
        ~type: DamageType
        +upcast: DiceExpression?
        ~upgrade: DiceExpression?
    }
    class `Spell.Resolution.Save.OnFail.Damages.Rider` {
        <<sealed interface>>
    }
    class `Spell.Resolution.Save.OnFail.Damages.Rider.DamageAtItsTurnEnd` {
        <<data>>
        +dice: DiceExpression
        +type: DamageType
    }
    class `Spell.Resolution.Save.OnFail.Damages.Rider.DisadvantageOnItsNextAttack` {
        <<data object>>
    }
    class `Spell.Resolution.Save.OnFail.Damages.Rider.FleesWithItsReaction` {
        <<data object>>
    }
    class `Spell.Resolution.Save.OnFail.Damages.Rider.Gives` {
        <<data>>
        +condition: Condition
        +minutes: Int
    }
    class `Spell.Resolution.Save.OnFail.Damages.Rider.LowersItsMaxHp` {
        <<data object>>
    }
    class `Spell.Resolution.Save.OnFail.Damages.Rider.PushedAway` {
        <<data>>
        +feet: Int
        +largest: Size?
    }
    class `Spell.Resolution.Save.OnFail.Modifies` {
        +bonuses: List#lt;RollBonus#gt;
    }
    class `Spell.Resolution.Save.OnFail.Outlines` {
        <<data>>
        +sheds: Glow.Shining
    }
    class `Spell.Resolution.Save.OnFail.Picked` {
        +of(condition: Condition) Spell.Resolution.Save.OnFail.Afflicts?
        +options: List#lt;Spell.Resolution.Save.OnFail.Afflicts#gt;
    }
    class `Spell.Resolution.Save.OnFail.Polymorphs` {
        +keeps: Set#lt;Kept#gt;
        +types: Set#lt;CreatureType#gt;
    }
    class `Spell.Resolution.Save.Sphere` {
        <<data>>
        +chosen: Boolean
        +radius: Int
    }
    class `Spell.Resolution.Save.Together` {
        <<sealed interface>>
    }
    class `Spell.Resolution.Save.Together.InACube` {
        <<data>>
        +side: Int
    }
    class `Spell.Resolution.Save.Together.NearTheFirst` {
        <<data>>
        +feet: Int
    }
    class `Spell.Resolution.Save.Together.WithinEachOther` {
        <<data>>
        +feet: Int
    }
    class `Spell.Side` {
        <<enum>>
        Foes
        Allies
        OtherAllies
        Itself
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
    class `Spell.Trigger` {
        <<data>>
        +HIT: Spell.Trigger$
        +on: Spell.Trigger.On
        +seen: Boolean
        +targetedBy: Spell.Id?
    }
    class `Spell.Trigger.On` {
        <<enum>>
        Hit
        Damaged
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
    `Spell.Resolution.Attack.OnHit` <|.. `Spell.Resolution.Attack.OnHit.Afflicts`
    `Spell.Resolution.Attack.OnHit` <|.. `Spell.Resolution.Attack.OnHit.DamageAtItsTurnEnd`
    `Spell.Resolution.Attack.OnHit` <|.. `Spell.Resolution.Attack.OnHit.NoHealing`
    `Spell.Resolution.Attack.OnHit` <|.. `Spell.Resolution.Attack.OnHit.NoOpportunityAttacks`
    `Spell.Resolution.Attack.OnHit` <|.. `Spell.Resolution.Attack.OnHit.OpenToTheNextAttack`
    `Spell.Resolution.Automatic.Gift` <|.. `Spell.Resolution.Automatic.Bonuses`
    `Spell.Resolution.Automatic.Gift` <|.. `Spell.Resolution.Automatic.Cure`
    `Spell.Resolution.Automatic.Gift` <|.. `Spell.Resolution.Automatic.Favor`
    `Spell.Resolution.Automatic.Gift` <|.. `Spell.Resolution.Automatic.Glows`
    `Spell.Resolution.Automatic.Gift` <|.. `Spell.Resolution.Automatic.Healing`
    `Spell.Resolution.Automatic.Gift` <|.. `Spell.Resolution.Automatic.Mark`
    `Spell.Resolution.Automatic.Gift` <|.. `Spell.Resolution.Automatic.Revival`
    `Spell.Resolution.Automatic.Gift` <|.. `Spell.Resolution.Automatic.Stabilize`
    `Spell.Resolution.Automatic.Gift` <|.. `Spell.Resolution.Automatic.Toughness`
    `Spell.Resolution.Automatic.Gift` <|.. `Spell.Resolution.Automatic.Ward`
    `Spell.Resolution.Automatic.Ward` <|.. `Spell.Resolution.Automatic.Ward.BaseArmorClass`
    `Spell.Resolution.Automatic.Ward` <|.. `Spell.Resolution.Automatic.Ward.HeldArmorClass`
    `Spell.Resolution.Automatic.Ward` <|.. `Spell.Resolution.Automatic.Ward.RaisedArmorClass`
    `Spell.Resolution.Automatic` <|.. `Spell.Resolution.Automatic.Darts`
    `Spell.Resolution.Automatic` <|.. `Spell.Resolution.Automatic.Gives`
    `Spell.Resolution.Save.Area` <|.. `Spell.Resolution.Save.Sphere`
    `Spell.Resolution.Save.OnFail.Damages.Rider` <|.. `Spell.Resolution.Save.OnFail.Damages.Rider.DamageAtItsTurnEnd`
    `Spell.Resolution.Save.OnFail.Damages.Rider` <|.. `Spell.Resolution.Save.OnFail.Damages.Rider.DisadvantageOnItsNextAttack`
    `Spell.Resolution.Save.OnFail.Damages.Rider` <|.. `Spell.Resolution.Save.OnFail.Damages.Rider.FleesWithItsReaction`
    `Spell.Resolution.Save.OnFail.Damages.Rider` <|.. `Spell.Resolution.Save.OnFail.Damages.Rider.Gives`
    `Spell.Resolution.Save.OnFail.Damages.Rider` <|.. `Spell.Resolution.Save.OnFail.Damages.Rider.LowersItsMaxHp`
    `Spell.Resolution.Save.OnFail.Damages.Rider` <|.. `Spell.Resolution.Save.OnFail.Damages.Rider.PushedAway`
    `Spell.Resolution.Save.OnFail` <|.. `Spell.Resolution.Save.OnFail.Afflicts`
    `Spell.Resolution.Save.OnFail` <|.. `Spell.Resolution.Save.OnFail.Commanded`
    `Spell.Resolution.Save.OnFail` <|.. `Spell.Resolution.Save.OnFail.Damages`
    `Spell.Resolution.Save.OnFail` <|.. `Spell.Resolution.Save.OnFail.Modifies`
    `Spell.Resolution.Save.OnFail` <|.. `Spell.Resolution.Save.OnFail.Outlines`
    `Spell.Resolution.Save.OnFail` <|.. `Spell.Resolution.Save.OnFail.Picked`
    `Spell.Resolution.Save.OnFail` <|.. `Spell.Resolution.Save.OnFail.Polymorphs`
    `Spell.Resolution.Save.Together` <|.. `Spell.Resolution.Save.Together.InACube`
    `Spell.Resolution.Save.Together` <|.. `Spell.Resolution.Save.Together.NearTheFirst`
    `Spell.Resolution.Save.Together` <|.. `Spell.Resolution.Save.Together.WithinEachOther`
    `Spell.Resolution` <|.. `Spell.Resolution.Attack`
    `Spell.Resolution` <|.. `Spell.Resolution.Automatic`
    `Spell.Resolution` <|.. `Spell.Resolution.Save`
    `Spell.Targets` <|.. `Spell.Targets.Creatures`
    `Spell.Targets` <|.. `Spell.Targets.Darts`
    `ListedSpell` ..> `Spell` : id, level
    `Spell.Resolution.Attack` *-- `Spell.Resolution.Attack.Leap` : leap
    `Spell.Resolution.Attack` *-- `Spell.Resolution.Attack.OnHit` : onHit
    `Spell.Resolution.Automatic.Darts` --> `Spell.Side` : side
    `Spell.Resolution.Automatic.Darts` --> `Spell.Targets.Darts` : targets
    `Spell.Resolution.Automatic.Gives` --> `Spell.Resolution.Automatic.Gift` : gift
    `Spell.Resolution.Automatic.Gives` --> `Spell.Side` : side
    `Spell.Resolution.Automatic.Gives` --> `Spell.Targets.Creatures` : targets
    `Spell.Resolution.Automatic` --> `Spell.Side` : side
    `Spell.Resolution.Automatic` --> `Spell.Targets` : targets
    `Spell.Resolution.Save.OnFail.Commanded` *-- `Spell.Resolution.Save.OnFail.Commanded.Command` : commands
    `Spell.Resolution.Save.OnFail.Damages` *-- `Spell.Resolution.Save.OnFail.Damages.Rider` : rider
    `Spell.Resolution.Save.OnFail.Picked` --> `Spell.Resolution.Save.OnFail.Afflicts` : options
    `Spell.Resolution.Save` *-- `Spell.Resolution.Save.Area` : area
    `Spell.Resolution.Save` *-- `Spell.Resolution.Save.OnFail` : onFail
    `Spell.Resolution.Save` *-- `Spell.Resolution.Save.Together` : together
    `Spell.Trigger` *-- `Spell.Trigger.On` : on
    `Spell.Trigger` ..> `Spell` : targetedBy
    `SpellSlots.Caster` --> `SpellSlots` : slots
    `Spell` *-- `Spell.CastingTime` : castingTime
    `Spell` *-- `Spell.Material` : material
    `Spell` *-- `Spell.Resolution` : resolves
    `Spell` *-- `Spell.Trigger` : trigger
    `StorySpell` ..> `Spell` : id, level
```
