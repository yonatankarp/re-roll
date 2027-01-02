# `dnd.monster`

The classes of `com.yonatankarp.reroll.dnd.monster`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `Challenge` {
        <<value>>
        +BELOW_ONE: List#lt;Double#gt;$
        +HIGHEST: Int$
        +rating: Double
    }
    class `Monster` {
        value Id(id: ContentId)
        +action(place: Int) Monster.Action?
        +actionSpending(counts: Function1#lt;Pool, Boolean#gt;) String?
        +actions: List#lt;Monster.Action#gt;
        +actionsAt(current: Int, maximum: Int) List#lt;KnownAction#gt;
        +advantageDamage: DiceExpression?
        +bonusTactics: Set#lt;Tactic#gt;
        +breathesWater: Boolean
        +challenge: Challenge?
        +creatureType: CreatureType?
        +damageCuts: Map#lt;Int, Monster.DamageCut#gt;
        +damageResponse: DamageResponse
        +holdBreath: Int?
        +immuneTo(condition: Condition) Boolean
        +immuneToExhaustion: Boolean
        +inShape(name: String) Monster?
        +initiative: Int
        +isLegendary: Boolean
        +leavingOut(places: Set#lt;Int#gt;) Monster
        +legendary: Monster.Legendary?
        +legendaryResistance: Monster.LegendaryResistance?
        +lightSensitivity: LightSensitivity?
        +magicResistance: Boolean
        +nameAt(place: Int) String?
        +packTactics: Boolean
        +parries: Map#lt;Int, Monster.Parry#gt;
        +passage: Passage?
        +placeOf(name: String) Int?
        +poolsBackAfter(rest: Rest) List#lt;Pool#gt;
        +rampage: Rampage?
        +recharges: List#lt;Monster.Action.Uses.Recharge#gt;
        +redirects: Map#lt;Int, Monster.Redirect#gt;
        +regeneration: Monster.Regeneration?
        +saveAction(place: Int) Monster.SaveAction?
        +saveActions: Map#lt;Int, Monster.SaveAction#gt;
        +saveModifier(ability: Ability) Int
        +saveReactions: Map#lt;Int, Monster.SaveAction#gt;
        +senses() Senses
        +shape: Monster.Shape?
        +shapes: List#lt;Monster.Shape#gt;
        +size: Size?
        +speed: Int
        +speeds: Map#lt;Monster.Movement, Int#gt;
        +stats() Stats
        +sureAction(place: Int) Monster.SureAction?
        +sureActions: Map#lt;Int, Monster.SureAction#gt;
        +undeadFortitude: Boolean
        +usesAt(place: Int) Monster.Action.Uses?
        +waterSusceptible: Boolean
        +wholly: Boolean
    }
    class `Monster.Action` {
        +attack: Attack
        +burst: Monster.Action.Burst?
        +grapple: Monster.Action.Grapple?
        +name: String
        +occasional: Monster.Action.Occasional?
        +onHit: List#lt;Monster.Action.OnHit#gt;
        +projectiles: Int
        +seen: Boolean
        +sparesItsGrappled: Boolean
        +spell: Boolean
        +stabilizes: Boolean
        +unbloodiedDamage: List#lt;Damage#gt;?
        +uses: Monster.Action.Uses?
    }
    class `Monster.Action.Burst` {
        +ability: Ability
        +damage: List#lt;Damage#gt;
        +dc: Dc
        +radius: Int
    }
    class `Monster.Action.Grapple` {
        <<data>>
        +escape: Dc
        +largest: Size?
        +whileHeld: Set#lt;Condition#gt;
    }
    class `Monster.Action.Occasional` {
        +damage: List#lt;Damage#gt;
        +on: Monster.Action.Occasional.On
    }
    class `Monster.Action.Occasional.On` {
        <<enum>>
        BloodiedTarget
        Advantage
    }
    class `Monster.Action.OnHit` {
        <<sealed interface>>
    }
    class `Monster.Action.OnHit.Afflicted` {
        <<data>>
        +condition: Condition
        +lasts: Monster.Lasting
    }
    class `Monster.Action.OnHit.DamageAtItsTurnEnd` {
        <<data>>
        +dice: DiceExpression
        +type: DamageType
    }
    class `Monster.Action.OnHit.HampersItsNextAttack` {
        <<data>>
        +lasts: Monster.Lasting
    }
    class `Monster.Action.OnHit.KnockedProne` {
        <<data>>
        +largest: Size?
    }
    class `Monster.Action.OnHit.OpenToTheNextAttack` {
        <<data>>
        +lasts: Monster.Lasting
    }
    class `Monster.Action.OnHit.PushedAway` {
        <<data>>
        +feet: Int
        +largest: Size?
    }
    class `Monster.Action.Uses` {
        <<sealed interface>>
        +most: Int
        +pool: Pool
    }
    class `Monster.Action.Uses.PerDay` {
        <<data>>
        +most: Int
        +pool: Pool
    }
    class `Monster.Action.Uses.Recharge` {
        <<data>>
        +least: Int
        +most: Int
        +pool: Pool
    }
    class `Monster.Afflict` {
        <<data>>
        +condition: Condition
        +endsOnDamage: Boolean
        +endsWith: Condition?
        +failedBy: Int?
        +lasts: Monster.Lasting
        +repeats: Boolean
        +shaken: Boolean
    }
    class `Monster.DamageCut` {
        +against: Set#lt;DamageType#gt;
        +amount: Amount
        +name: String
        +ranged: Boolean
        +uses: Monster.Action.Uses?
    }
    class `Monster.Immunity` {
        <<data>>
        +kin: Boolean
        +minutes: Int
    }
    class `Monster.Lasting` {
        <<sealed interface>>
    }
    class `Monster.Lasting.Minutes` {
        <<data>>
        +concentration: Boolean
        +minutes: Int
    }
    class `Monster.Lasting.UntilItsNextTurnEnds` {
        <<data object>>
    }
    class `Monster.Lasting.UntilItsNextTurnStarts` {
        <<data object>>
    }
    class `Monster.Lasting.UntilTheTargetsNextTurnEnds` {
        <<data object>>
    }
    class `Monster.Lasting.UntilTheTurnEnds` {
        <<data object>>
    }
    class `Monster.Legendary` {
        +leavingOut(places: Set#lt;Int#gt;) Monster.Legendary?
        +most(inItsLair: Boolean) Int
        +options: List#lt;Monster.Legendary.Option#gt;
        +played: List#lt;Pair#lt;Int, Monster.Legendary.Option.Makes#gt;#gt;
        +uses: Int
        +usesInLair: Int?
    }
    class `Monster.Legendary.Option` {
        <<sealed interface>>
    }
    class `Monster.Legendary.Option.Makes` {
        <<data>>
        +makes: Int
        +moves: Boolean
        +name: String
        +oncePerRound: Boolean
    }
    class `Monster.Legendary.Option.Told` {
        <<data object>>
    }
    class `Monster.LegendaryResistance` {
        <<data>>
        +inLair: Int?
        +most(inItsLair: Boolean) Int
        +perDay: Int
    }
    class `Monster.Movement` {
        <<enum>>
        Fly
        Swim
        Climb
        Burrow
    }
    class `Monster.Parry` {
        <<data>>
        +bonus: Int
        +lasts: Boolean
        +melee: Boolean
        +name: String
        +strikesWith: Int?
        +uses: Monster.Action.Uses?
    }
    class `Monster.Printed` {
        <<sealed interface>>
        +name: String
    }
    class `Monster.Redirect` {
        <<data>>
        +name: String
    }
    class `Monster.Regeneration` {
        +hp: Int
        +stoppedBy: Set#lt;DamageType#gt;
    }
    class `Monster.Save` {
        +ability: Ability
        +afflicts: List#lt;Monster.Afflict#gt;
        +damage: List#lt;Damage#gt;
        +dc: Dc
        +halved: Boolean
        +immunity: Monster.Immunity?
    }
    class `Monster.SaveAction` {
        +area: Monster.SaveAction.Area?
        +count: Int
        +feet: Int
        +name: String
        +reaction: Monster.SaveAction.Reaction?
        +save: Monster.Save
        +seen: Boolean
        +spell: Boolean
        +uses: Monster.Action.Uses?
        +within: Int?
    }
    class `Monster.SaveAction.Area` {
        <<sealed interface>>
        +fromItself: Boolean
        +shape: Area.Shape
    }
    class `Monster.SaveAction.Area.Cone` {
        <<data>>
        +fromItself: Boolean
        +length: Int
        +shape: Area.Shape.Cone
    }
    class `Monster.SaveAction.Area.Cube` {
        <<data>>
        +fromItself: Boolean
        +shape: Area.Shape.Cube
        +side: Int
    }
    class `Monster.SaveAction.Area.Emanation` {
        <<data>>
        +fromItself: Boolean
        +radius: Int
        +seeing: Boolean
        +shape: Area.Shape.Emanation
    }
    class `Monster.SaveAction.Area.Line` {
        <<data>>
        +fromItself: Boolean
        +length: Int
        +shape: Area.Shape.Line
        +width: Int
    }
    class `Monster.SaveAction.Area.Sphere` {
        <<data>>
        +fromItself: Boolean
        +radius: Int
        +shape: Area.Shape.Sphere
    }
    class `Monster.SaveAction.Reaction` {
        <<sealed interface>>
        +within: Int
    }
    class `Monster.SaveAction.Reaction.Damaged` {
        <<data>>
        +within: Int
    }
    class `Monster.SaveAction.Reaction.TurnStart` {
        <<data>>
        +within: Int
    }
    class `Monster.Shape` {
        +multiattack: Boolean
        +name: String
        +size: Size?
        +speed: Int?
        +speeds: Map#lt;Monster.Movement, Int#gt;?
    }
    class `Monster.SureAction` {
        +bonusAction: Boolean
        +does: Monster.SureAction.Does
        +name: String
        +spell: Spell.Id?
        +uses: Monster.Action.Uses?
    }
    class `Monster.SureAction.Does` {
        <<sealed interface>>
    }
    class `Monster.SureAction.Does.Deals` {
        +damage: List#lt;Damage#gt;
        +feet: Int
        +projectiles: Int
    }
    class `Monster.SureAction.Does.Gives` {
        +condition: Condition
        +endedBy: Set#lt;Deed#gt;
        +feet: Int?
        +minutes: Int
    }
    class `Monster.SureAction.Does.Heal` {
        +amount: Amount
        +feet: Int
        +notSelf: Boolean
    }
    class `Monster.SureAction.Does.Pull` {
        <<data>>
        +feet: Int
        +heldBy: String
        +pulls: Int
    }
    class `Monster.SureAction.Does.ShapeShift` {
        <<data>>
        +shape: String
    }
    class `Monster.Told` {
        +attackWithTheAction: Boolean
        +name: String
    }
    class `Rampage` {
        <<data>>
        +attack: Int
        +uses: Monster.Action.Uses.PerDay
    }
    `Monster.Action.OnHit` <|.. `Monster.Action.OnHit.Afflicted`
    `Monster.Action.OnHit` <|.. `Monster.Action.OnHit.DamageAtItsTurnEnd`
    `Monster.Action.OnHit` <|.. `Monster.Action.OnHit.HampersItsNextAttack`
    `Monster.Action.OnHit` <|.. `Monster.Action.OnHit.KnockedProne`
    `Monster.Action.OnHit` <|.. `Monster.Action.OnHit.OpenToTheNextAttack`
    `Monster.Action.OnHit` <|.. `Monster.Action.OnHit.PushedAway`
    `Monster.Action.Uses` <|.. `Monster.Action.Uses.PerDay`
    `Monster.Action.Uses` <|.. `Monster.Action.Uses.Recharge`
    `Monster.Lasting` <|.. `Monster.Lasting.Minutes`
    `Monster.Lasting` <|.. `Monster.Lasting.UntilItsNextTurnEnds`
    `Monster.Lasting` <|.. `Monster.Lasting.UntilItsNextTurnStarts`
    `Monster.Lasting` <|.. `Monster.Lasting.UntilTheTargetsNextTurnEnds`
    `Monster.Lasting` <|.. `Monster.Lasting.UntilTheTurnEnds`
    `Monster.Legendary.Option` <|.. `Monster.Legendary.Option.Makes`
    `Monster.Legendary.Option` <|.. `Monster.Legendary.Option.Told`
    `Monster.Printed` <|.. `Monster.Action`
    `Monster.Printed` <|.. `Monster.DamageCut`
    `Monster.Printed` <|.. `Monster.Parry`
    `Monster.Printed` <|.. `Monster.Redirect`
    `Monster.Printed` <|.. `Monster.SaveAction`
    `Monster.Printed` <|.. `Monster.SureAction`
    `Monster.Printed` <|.. `Monster.Told`
    `Monster.SaveAction.Area` <|.. `Monster.SaveAction.Area.Cone`
    `Monster.SaveAction.Area` <|.. `Monster.SaveAction.Area.Cube`
    `Monster.SaveAction.Area` <|.. `Monster.SaveAction.Area.Emanation`
    `Monster.SaveAction.Area` <|.. `Monster.SaveAction.Area.Line`
    `Monster.SaveAction.Area` <|.. `Monster.SaveAction.Area.Sphere`
    `Monster.SaveAction.Reaction` <|.. `Monster.SaveAction.Reaction.Damaged`
    `Monster.SaveAction.Reaction` <|.. `Monster.SaveAction.Reaction.TurnStart`
    `Monster.SureAction.Does` <|.. `Monster.SureAction.Does.Deals`
    `Monster.SureAction.Does` <|.. `Monster.SureAction.Does.Gives`
    `Monster.SureAction.Does` <|.. `Monster.SureAction.Does.Heal`
    `Monster.SureAction.Does` <|.. `Monster.SureAction.Does.Pull`
    `Monster.SureAction.Does` <|.. `Monster.SureAction.Does.ShapeShift`
    `Monster.Action.Occasional` *-- `Monster.Action.Occasional.On` : on
    `Monster.Action.OnHit.Afflicted` --> `Monster.Lasting` : lasts
    `Monster.Action.OnHit.HampersItsNextAttack` --> `Monster.Lasting` : lasts
    `Monster.Action.OnHit.OpenToTheNextAttack` --> `Monster.Lasting` : lasts
    `Monster.Action` *-- `Monster.Action.Burst` : burst
    `Monster.Action` *-- `Monster.Action.Grapple` : grapple
    `Monster.Action` *-- `Monster.Action.Occasional` : occasional
    `Monster.Action` *-- `Monster.Action.OnHit` : onHit
    `Monster.Action` *-- `Monster.Action.Uses` : uses
    `Monster.Afflict` --> `Monster.Lasting` : lasts
    `Monster.DamageCut` --> `Monster.Action.Uses` : uses
    `Monster.Legendary` *-- `Monster.Legendary.Option.Makes` : played
    `Monster.Legendary` *-- `Monster.Legendary.Option` : options
    `Monster.Parry` --> `Monster.Action.Uses` : uses
    `Monster.SaveAction` *-- `Monster.SaveAction.Area` : area
    `Monster.SaveAction` *-- `Monster.SaveAction.Reaction` : reaction
    `Monster.SaveAction` --> `Monster.Action.Uses` : uses
    `Monster.SaveAction` --> `Monster.Save` : save
    `Monster.Save` --> `Monster.Afflict` : afflicts
    `Monster.Save` --> `Monster.Immunity` : immunity
    `Monster.Shape` --> `Monster.Movement` : speeds
    `Monster.SureAction` *-- `Monster.SureAction.Does` : does
    `Monster.SureAction` --> `Monster.Action.Uses` : uses
    `Monster` *-- `Monster.Action.Uses.Recharge` : recharges
    `Monster` *-- `Monster.Action` : actions
    `Monster` *-- `Monster.DamageCut` : damageCuts
    `Monster` *-- `Monster.LegendaryResistance` : legendaryResistance
    `Monster` *-- `Monster.Legendary` : legendary, ownLegendary
    `Monster` *-- `Monster.Movement` : ownSpeeds, speeds
    `Monster` *-- `Monster.Parry` : parries
    `Monster` *-- `Monster.Printed` : printed, whole
    `Monster` *-- `Monster.Redirect` : redirects
    `Monster` *-- `Monster.Regeneration` : regeneration
    `Monster` *-- `Monster.SaveAction` : saveActions, saveReactions
    `Monster` *-- `Monster.Shape` : other, shape, shapes
    `Monster` *-- `Monster.SureAction` : sureActions
    `Monster` --> `Challenge` : challenge
    `Monster` --> `Rampage` : ownRampage, rampage
    `Rampage` --> `Monster.Action.Uses.PerDay` : uses
```
