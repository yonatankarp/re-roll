# `dnd.state`

The classes of `com.yonatankarp.reroll.dnd.state`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `ActiveEffect` {
        <<data>>
        value Source(name: String)
        +burning: Modifier.Lit?
        +caster: ActorId
        +endedBy: Set#lt;Deed#gt;
        +endsOnCasterSideDamage: Boolean
        +endsOnDamage: Boolean
        +endsWith: Condition?
        +escape: ActiveEffect.Escape?
        +extendable: Boolean
        +lasts: ActiveEffect.Lasts
        +lingers: ActiveEffect.Lingers?
        +modifier: Modifier?
        +repeats: ActiveEffect.RepeatedSave?
        +runsDownByTheHour: Boolean
        +runsOut: ActiveEffect.RunsOut?
        +savesOnDamage: Boolean
        +shaken: Boolean
        +source: ActiveEffect.Source
        +what: ActiveEffect.What
    }
    class `ActiveEffect.Escape` {
        <<data>>
        +dc: Dc
        +skill: Skill
    }
    class `ActiveEffect.Lasts` {
        <<enum>>
        UntilCastersNextTurn
        UntilCastersNextTurnEnds
        UntilCastersTurnEnds
        UntilEnded
        WhileConcentrating
    }
    class `ActiveEffect.Lingers` {
        <<sealed interface>>
        +runsDown: Boolean
    }
    class `ActiveEffect.Lingers.Hours` {
        <<data>>
        +hours: Int
    }
    class `ActiveEffect.Lingers.Lasting` {
        <<data>>
        +hours: Int
    }
    class `ActiveEffect.Lingers.UntilALongRest` {
        <<data object>>
    }
    class `ActiveEffect.Lingers.UntilCured` {
        <<data object>>
    }
    class `ActiveEffect.RepeatedSave` {
        <<data>>
        +ability: Ability
        +dc: Dc
        +worse: Condition?
    }
    class `ActiveEffect.RunsOut` {
        <<data>>
        +actor: ActorId
        +atItsTurnEnd: Boolean
        +round: Int
    }
    class `ActiveEffect.Source.Origin` {
        <<sealed interface>>
    }
    class `ActiveEffect.Source.Origin.Entry` {
        <<data>>
        +id: ContentId
    }
    class `ActiveEffect.Source.Origin.Mastery` {
        <<data>>
        +word: String
    }
    class `ActiveEffect.Source.Origin.Tactic` {
        <<data>>
        +word: String
    }
    class `ActiveEffect.Source.Origin.Unnamed` {
        <<data object>>
    }
    class `ActiveEffect.What` {
        <<sealed interface>>
    }
    class `ActiveEffect.What.Changes` {
        <<data>>
        +modifier: Modifier
    }
    class `ActiveEffect.What.Has` {
        <<data>>
        +condition: Condition
    }
    class `ActiveEffect.What.Hidden` {
        <<data>>
        +stealth: Dc
    }
    class `ActiveEffect.What.HoldingBreath` {
        <<data object>>
    }
    class `ActiveEffect.What.Suffocated` {
        <<data object>>
    }
    class `ActiveEffect.What.Took` {
        <<data>>
        +tactic: Tactic
    }
    class `Actor` {
        value Exhaustion(levels: Int)
        +attuned: List#lt;ContentId#gt;
        +budget: Actor.Budget
        +build: CharacterBuild?
        +cannotHeal: Boolean
        +concentratingOn: ActiveEffect.Source?
        +d20Penalty: Int
        +deathSaves: Actor.DeathSaves
        +diseases: List#lt;Actor.Infection#gt;
        +effects: List#lt;ActiveEffect#gt;
        +exhaustion: Actor.Exhaustion
        +fuelKept: Map#lt;ContentId, Int#gt;
        +granted: List#lt;ContentId#gt;
        +has(condition: Condition) Boolean
        +heroicInspiration: Boolean
        +hiddenAt: Dc?
        +hp: Int
        +id: ActorId
        +inventory: Actor.Inventory
        +isCompanion: Boolean
        +isDead: Boolean
        +isDown: Boolean
        +isHamperedInAttacks: Boolean
        +isHeldInPlace: Boolean
        ~isHidden: Boolean
        +isIncapacitated: Boolean
        +isOpenToAttacks: Boolean
        ~isOutlined: Boolean
        +isStable: Boolean
        +isUnconscious: Boolean
        ~leftAfter(part: Actor.Budget.Part) Actor.Budget
        +mayReact: Boolean
        +monster: Monster.Id?
        +name: String?
        +ordeal: Int
        +pregen: Pregen.Id?
        +prepared: List#lt;Spell.Id#gt;?
        +side: Actor.Side
        +spent: Actor.Spent
        ~takesOneOfTheTwo: Boolean
        +tempHp: Int
        +took(tactic: Tactic) Int
        +usedThisTurn: List#lt;Actor.TurnMark#gt;
    }
    class `Actor.Budget` {
        <<data>>
        +Whole: Actor.Budget$
        +action: Boolean
        +bonusAction: Boolean
        +reaction: Boolean
        ~without(part: Actor.Budget.Part) Actor.Budget
    }
    class `Actor.Budget.Part` {
        <<enum>>
        Action
        BonusAction
        Reaction
    }
    class `Actor.DeathSaves` {
        <<data>>
        +MOST: Int$
        +None: Actor.DeathSaves$
        +Stable: Actor.DeathSaves$
        +failures: Int
        ~plus(successes: Int, failures: Int) Actor.DeathSaves
        +successes: Int
    }
    class `Actor.Infection` {
        <<data>>
        +disease: ContentId
        +failed: Int
        +onset: Int
        +saved: Int
        +streak: Int
    }
    class `Actor.Inventory` {
        +items: List#lt;ContentId#gt;
        +stowed: List#lt;ContentId#gt;
    }
    class `Actor.Resource` {
        <<sealed interface>>
        +of(name: String)$ Actor.Resource
        +parse(name: String)$ Actor.Resource?
    }
    class `Actor.Resource.HitDice` {
        <<data object>>
    }
    class `Actor.Resource.Pool`
    class `Actor.Resource.SpellSlot` {
        <<data>>
        +level: Int
    }
    class `Actor.Side` {
        <<enum>>
        Party
        Enemy
    }
    class `Actor.Spent` {
        +Nothing: Actor.Spent$
        ~afterRest(rest: Rest, uses: List#lt;Feature.Uses#gt;) Actor.Spent
        +counts: Map#lt;Actor.Resource, Int#gt;
        +get(resource: Actor.Resource) Int
        ~plus(resource: Actor.Resource, amount: Int) Actor.Spent
        ~restored(resource: Actor.Resource, restoring: DndEvent.ResourceRestored.Restoring) Actor.Spent
    }
    class `Actor.TurnMark` {
        <<sealed interface>>
        value Named(name: String)
        +MARK_DROPPED: Actor.TurnMark$
        +of(name: String)$ Actor.TurnMark
        +parse(name: String)$ Actor.TurnMark?
    }
    class `Actor.TurnMark.LightAttack` {
        <<data>>
        +action: KnownAction.Id
    }
    class `AttackOutcome` {
        <<sealed interface>>
    }
    class `AttackOutcome.Hit` {
        <<data>>
        +critical: Boolean
    }
    class `AttackOutcome.Miss` {
        <<data object>>
    }
    class `Combat` {
        ~at(index: Int, round: Int) Combat
        +calmRounds: Int
        +current: ActorId
        ~damaged(id: MapObject.Id, amount: Int) Combat
        ~deathOf(actor: ActorId, dead: Boolean) Combat
        ~destroyed(id: MapObject.Id, opened: Set#lt;Square#gt;) Combat
        +died: Map#lt;ActorId, Int#gt;
        ~doorChanged(id: MapObject.Id, to: MapObject.Door) Combat
        +dropped: List#lt;Combat.Dropped#gt;
        +encounter: Encounter.Id
        ~hurt() Combat
        +index: Int
        ~joinedBy(arriving: List#lt;ActorId#gt;, at: Map#lt;ActorId, Square#gt;, aheadOf: ActorId?) Combat
        +lair: ActorId?
        ~landed(item: ContentId, at: Square, by: ActorId) Combat
        +loot: DndEncounter.Loot?
        +moved(actor: ActorId) Int
        +moved: Map#lt;ActorId, Int#gt;
        ~movedTo(actor: ActorId, square: Square, feet: Int) Combat
        +objects: List#lt;Combat.Thing#gt;
        +options: Encounter.Options
        +order: List#lt;ActorId#gt;
        +partyShare: PartyShare?
        ~pickedUp(place: Int) Combat
        +picture: Picture?
        +placement: Placement
        +plan: FightPlan
        +round: Int
        ~sharing(share: PartyShare?) Combat
        ~swapped(one: ActorId, other: ActorId) Combat
        +terrain: Terrain
        +thing(id: MapObject.Id) Combat.Thing?
        +underwater: Boolean
        ~without(actor: ActorId) Combat
    }
    class `Combat.Dropped` {
        <<data>>
        +at: Square
        +by: ActorId
        +item: ContentId
    }
    class `Combat.Thing` {
        <<data>>
        +destroyed: Boolean
        +door: MapObject.Door?
        +hp: Int
        +of: MapObject
    }
    class `DndEvent` {
        <<sealed interface>>
    }
    class `DndEvent.ActionRegained` {
        <<data>>
        +actor: ActorId
    }
    class `DndEvent.ApartChanged` {
        <<data>>
        +actor: ActorId
        +apart: Boolean
    }
    class `DndEvent.Approved` {
        <<data>>
        +by: Int
        +companion: ActorId
    }
    class `DndEvent.AttackLost` {
        <<data>>
        +action: KnownAction.Id
        +attacker: ActorId
        +target: ActorId
        +why: DndEvent.AttackLost.Why
    }
    class `DndEvent.AttackLost.Why` {
        <<enum>>
        Down
        OutOfReach
        Moved
    }
    class `DndEvent.BudgetSpent` {
        <<data>>
        +actor: ActorId
        +part: Actor.Budget.Part
        +place: Int?
        +spell: Spell.Id?
    }
    class `DndEvent.CharacterAdvanced` {
        <<data>>
        +actor: ActorId
        +entry: CharacterBuild.LevelEntry
        +hp: Int
    }
    class `DndEvent.CharacterChosen` {
        +actor: ActorId
        +build: CharacterBuild
        +hp: Int
        +inventory: List#lt;ContentId#gt;
        +name: String?
        +pregen: Pregen.Id?
    }
    class `DndEvent.CombatEnded` {
        <<data object>>
    }
    class `DndEvent.CombatStarted` {
        +encounter: Encounter.Id
        +lair: ActorId?
        +loot: DndEncounter.Loot?
        +monsters: List#lt;Actor#gt;
        +objects: List#lt;MapObject#gt;
        +options: Encounter.Options
        +order: List#lt;ActorId#gt;
        +partyShare: PartyShare?
        +picture: Picture?
        +placement: Placement
        +plan: FightPlan
        +terrain: Terrain
        +underwater: Boolean
    }
    class `DndEvent.ConcentrationEnded` {
        <<data>>
        +actor: ActorId
    }
    class `DndEvent.ConcentrationStarted` {
        <<data>>
        +actor: ActorId
        +source: ActiveEffect.Source
    }
    class `DndEvent.ConditionPending` {
        <<data>>
        +actor: ActorId
        +pending: PendingCondition
    }
    class `DndEvent.ConditionRemoved` {
        <<data>>
        +actor: ActorId
        +condition: Condition
    }
    class `DndEvent.DamageShareLowered` {
        <<data>>
        +share: PartyShare
    }
    class `DndEvent.Damaged` {
        <<data>>
        +actor: ActorId
        +amount: Int
        +critical: Boolean
        +deathSaves: Actor.DeathSaves?
        +held: Int
        +massive: Boolean
        +type: DamageType?
    }
    class `DndEvent.DeathSaveRolled` {
        <<data>>
        +actor: ActorId
        +counts: D20Face
        +setAside: D20Face?
        +total: Int
    }
    class `DndEvent.DieRolled` {
        <<data>>
        +actor: ActorId
        +bonus: Int
        +face: Int
        +sides: Int
        +total: Int
        +what: DndEvent.DieRolled.What
    }
    class `DndEvent.DieRolled.What` {
        <<enum>>
        HitDie
    }
    class `DndEvent.DiseaseCaught` {
        <<data>>
        +actor: ActorId
        +infection: Actor.Infection
    }
    class `DndEvent.DiseaseChanged` {
        <<data>>
        +actor: ActorId
        +infection: Actor.Infection
    }
    class `DndEvent.DiseaseCured` {
        <<data>>
        +actor: ActorId
        +disease: ContentId
    }
    class `DndEvent.DoorChanged` {
        <<data>>
        +thing: MapObject.Id
        +to: MapObject.Door
    }
    class `DndEvent.EffectAdded` {
        <<data>>
        +actor: ActorId
        +effect: ActiveEffect
    }
    class `DndEvent.EffectEnded` {
        <<data>>
        +actor: ActorId
        +caster: ActorId?
        +source: ActiveEffect.Source
    }
    class `DndEvent.EffectExtended` {
        <<data>>
        +actor: ActorId
        +source: ActiveEffect.Source
    }
    class `DndEvent.EffectNarrowed` {
        <<data>>
        +actor: ActorId
        +effect: ActiveEffect
    }
    class `DndEvent.EffectRanOut` {
        <<data>>
        +actor: ActorId
        +effect: ActiveEffect
    }
    class `DndEvent.EnvironmentEntered` {
        +effects: List#lt;ContentId#gt;
    }
    class `DndEvent.ExhaustedToDeath` {
        <<data>>
        +actor: ActorId
    }
    class `DndEvent.ExhaustionChanged` {
        <<data>>
        +actor: ActorId
        +levels: Int
    }
    class `DndEvent.FuelKept` {
        <<data>>
        +actor: ActorId
        +hours: Int?
        +item: ContentId
    }
    class `DndEvent.GearChanged` {
        +actor: ActorId
        +attuned: List#lt;ContentId#gt;
        +stowed: List#lt;ContentId#gt;
    }
    class `DndEvent.GoldSpent` {
        <<data>>
        +gold: Coins
    }
    class `DndEvent.HaltEnded` {
        <<data>>
        +actor: ActorId
        +caster: ActorId
    }
    class `DndEvent.Healed` {
        <<data>>
        +actor: ActorId
        +amount: Int
    }
    class `DndEvent.HitPointsLowered` {
        <<data>>
        +actor: ActorId
        +hp: Int
    }
    class `DndEvent.InitiativeSwapped` {
        <<data>>
        +actor: ActorId
        +ally: ActorId
    }
    class `DndEvent.InspirationGranted` {
        <<data>>
        +actor: ActorId
    }
    class `DndEvent.InspirationSpent` {
        <<data>>
        +actor: ActorId
    }
    class `DndEvent.ItemPickedUp` {
        <<data>>
        +MARK: Actor.TurnMark$
        +actor: ActorId
        +place: Int
    }
    class `DndEvent.ItemUsed` {
        <<data>>
        +actor: ActorId
        +item: ContentId
    }
    class `DndEvent.LeftFight` {
        <<data>>
        +actor: ActorId
        +way: DndEvent.LeftFight.Way
    }
    class `DndEvent.LeftFight.Way` {
        <<enum>>
        Fled
        Surrendered
    }
    class `DndEvent.MonstersArrived` {
        <<data>>
        +aheadOf: ActorId?
        +at: Map#lt;ActorId, Square#gt;
        +monsters: List#lt;Actor#gt;
    }
    class `DndEvent.Moved` {
        +actor: ActorId
        +feet: Int
        +path: List#lt;Square#gt;
        +to: Square
    }
    class `DndEvent.ObjectDamaged` {
        <<data>>
        +amount: Int
        +by: ActorId
        +thing: MapObject.Id
    }
    class `DndEvent.ObjectDestroyed` {
        +opened: Set#lt;Square#gt;
        +thing: MapObject.Id
    }
    class `DndEvent.OncePerTurnUsed` {
        <<data>>
        +actor: ActorId
        +mark: Actor.TurnMark
    }
    class `DndEvent.OptionGranted` {
        <<data>>
        +actor: ActorId
        +option: ContentId
    }
    class `DndEvent.OrdealChanged` {
        <<data>>
        +actor: ActorId
        +penalty: Int
    }
    class `DndEvent.ReactionRegained` {
        <<data>>
        +actor: ActorId
    }
    class `DndEvent.ResourceRestored` {
        <<data>>
        +actor: ActorId
        +resource: Actor.Resource
        +restoring: DndEvent.ResourceRestored.Restoring
    }
    class `DndEvent.ResourceRestored.Restoring` {
        <<sealed interface>>
    }
    class `DndEvent.ResourceRestored.Restoring.All` {
        <<data object>>
    }
    class `DndEvent.ResourceRestored.Restoring.Uses` {
        <<data>>
        +count: Int
    }
    class `DndEvent.ResourceSpent` {
        <<data>>
        +actor: ActorId
        +amount: Int
        +resource: Actor.Resource
    }
    class `DndEvent.RestFinished` {
        <<data>>
        +hours: Int
        +rest: Rest
    }
    class `DndEvent.Rested` {
        <<data>>
        +actor: ActorId
        +healed: Int
        +hitDiceSpent: Int
        +keepExhaustion: Boolean
        +keepHp: Boolean
        +maxHp: Int
        +rest: Rest
        +spent: Actor.Spent
    }
    class `DndEvent.Retreated` {
        <<data>>
        +encounter: Encounter.Id
        +retreat: Retreat
    }
    class `DndEvent.Revived` {
        <<data>>
        +actor: ActorId
        +hp: Int
    }
    class `DndEvent.RollReported` {
        <<data>>
        +actor: ActorId
        +against: DndEvent.RollReported.Against
        +natural: D20Face
        +setAside: D20Face?
        +success: Boolean
        +total: Int
    }
    class `DndEvent.RollReported.Against` {
        <<sealed interface>>
    }
    class `DndEvent.RollReported.Against.Attack` {
        <<data>>
        +action: KnownAction.Id?
        +armorClass: Int
        +outcome: AttackOutcome
        +target: ActorId
    }
    class `DndEvent.RollReported.Against.Check` {
        <<data>>
        +dc: Dc
        +made: DndEvent.RollReported.Against.Check.Made?
    }
    class `DndEvent.RollReported.Against.Check.Made` {
        <<sealed interface>>
    }
    class `DndEvent.RollReported.Against.Check.Made.OfAbility` {
        <<data>>
        +ability: Ability
    }
    class `DndEvent.RollReported.Against.Check.Made.ToEscape` {
        <<data>>
        +skill: Skill
    }
    class `DndEvent.RollReported.Against.Check.Made.ToStudy` {
        <<data>>
        +foe: ActorId
        +skill: Skill
    }
    class `DndEvent.RollReported.Against.Check.Made.WithSkill` {
        <<data>>
        +skill: Skill
    }
    class `DndEvent.RollReported.Against.Check.Made.WithTool` {
        <<data>>
        +skill: Skill?
        +tool: ContentId
    }
    class `DndEvent.RollReported.Against.Object` {
        <<data>>
        +action: KnownAction.Id
        +armorClass: Int
        +outcome: AttackOutcome
        +thing: MapObject.Id
    }
    class `DndEvent.RollReported.Against.Save` {
        <<data>>
        +ability: Ability
        +dc: Dc
    }
    class `DndEvent.SearchedBlind` {
        <<data>>
        +searcher: ActorId
    }
    class `DndEvent.SpellsPrepared` {
        +actor: ActorId
        +spells: List#lt;Spell.Id#gt;
    }
    class `DndEvent.SquaresSeen` {
        +cells: Set#lt;Square#gt;
        +picture: Picture.Id
    }
    class `DndEvent.Stabilized` {
        <<data>>
        +actor: ActorId
    }
    class `DndEvent.SurpriseSet` {
        <<data>>
        +caught: Actor.Side
    }
    class `DndEvent.TempHpGained` {
        <<data>>
        +actor: ActorId
        +amount: Int
    }
    class `DndEvent.TimePassed` {
        <<data>>
        +hours: Int
    }
    class `DndEvent.ToActor` {
        <<sealed interface>>
        +actor: ActorId
    }
    class `DndEvent.ToolMissing` {
        <<data>>
        +actor: ActorId
        +tool: ContentId
    }
    class `DndEvent.Traded` {
        <<data>>
        +actor: ActorId
        +bought: Boolean
        +item: ContentId
        +merchant: Merchant
        +price: Coins
        +stowed: Boolean
    }
    class `DndEvent.TreasureFound` {
        +actor: ActorId
        +gold: Coins
        +held: Boolean
        +items: List#lt;ContentId#gt;
        +stowed: List#lt;ContentId#gt;
    }
    class `DndEvent.TurnAdvanced` {
        <<data object>>
    }
    class `DndEvent.Warded` {
        <<data>>
        +spell: Spell.Id
        +target: ActorId
    }
    class `DndEvent.WeaponThrown` {
        <<data>>
        +at: Square
        +by: ActorId
        +item: ContentId
    }
    class `DndEvent.XpAwarded` {
        <<data>>
        +amount: Int
    }
    class `DndState` {
        +actors: Map#lt;ActorId, Actor#gt;
        +ambient: List#lt;ContentId#gt;
        +apart: Set#lt;ActorId#gt;
        +apartOnlyTheParty: Boolean
        +apply(event: DndEvent) DndState
        +approval: Map#lt;ActorId, Int#gt;
        +approvesOnlyCompanions: Boolean
        +combat: Combat?
        +diedOnlyTheDead: Boolean
        +difficulty: Difficulty
        +fightsOnlyCharactersAndMonsters: Boolean
        +foughtSinceSceneStep: Boolean
        +gold: Coins
        +held: DndState.Held?
        +holdsOnlyWhileApart: Boolean
        +levelUpHp: LevelUpHp
        +ordersEveryoneInItsFight: Boolean
        ~outlasts(effect: ActiveEffect, bearer: Actor) Boolean
        +pending: List#lt;PendingCondition#gt;
        +plansOnlyItsMonsters: Boolean
        +retreats: Map#lt;Encounter.Id, Retreat#gt;
        +revealed: Map#lt;Picture.Id, Set#lt;Square#gt;#gt;
        +shopBought: Map#lt;Merchant, List#lt;ContentId#gt;#gt;
        +sinceLongRest: Int?
        +surprise: Actor.Side?
        ~unweighed() DndState
        +xp: Xp
    }
    class `DndState.Held` {
        +gold: Coins
        +items: List#lt;ContentId#gt;
        +stowed: List#lt;ContentId#gt;
    }
    class `FightPlan` {
        +NONE: FightPlan$
        +arrivals: List#lt;FightPlan.Arrival#gt;
        +breaks: Map#lt;ActorId, FightPlan.Breaks#gt;
        +endings: List#lt;FightPlan.Ending#gt;
        +isEmpty: Boolean
    }
    class `FightPlan.Arrival` {
        +actor: ActorId
        +arrives: Arrives
        +at: Square?
        +behind: Set#lt;ActorId#gt;
        +monster: Monster.Id
        ~swapped(one: ActorId, other: ActorId) FightPlan.Arrival
    }
    class `FightPlan.Breaks` {
        <<data>>
        +flees: Break?
        +surrenders: Break?
    }
    class `FightPlan.Ending` {
        +actors: List#lt;ActorId#gt;
        +falls: Int
    }
    class `Modifier` {
        <<sealed interface>>
        +summary: ModifierSummary
    }
    class `Modifier.Adds` {
        <<data>>
        +bonus: RollBonus
        +summary: ModifierSummary
    }
    class `Modifier.AdvantageOnChecks` {
        <<data object>>
        +summary: ModifierSummary
    }
    class `Modifier.AdvantageOnChecksWith` {
        <<data>>
        +ability: Ability
        +summary: ModifierSummary
    }
    class `Modifier.AdvantageOnItsNextAttack` {
        <<data object>>
        +summary: ModifierSummary
    }
    class `Modifier.AdvantageOnSavesWith` {
        <<data>>
        +ability: Ability
        +summary: ModifierSummary
    }
    class `Modifier.AdvantageOnSpellAttacksOf` {
        <<data>>
        +characterClass: CharacterClass.Id
        +summary: ModifierSummary
    }
    class `Modifier.ArmorClassBase` {
        <<data>>
        +base: Int
        +summary: ModifierSummary
    }
    class `Modifier.ArmorClassBonus` {
        <<data>>
        +bonus: Int
        +summary: ModifierSummary
    }
    class `Modifier.CannotMove` {
        <<data object>>
        +summary: ModifierSummary
    }
    class `Modifier.DamageAtTurnEnd` {
        <<data>>
        +dice: DiceExpression
        +summary: ModifierSummary
        +type: DamageType
    }
    class `Modifier.DamageBonus` {
        <<data>>
        +ability: Ability
        +bonus: Int
        +summary: ModifierSummary
    }
    class `Modifier.DisadvantageOnChecksWith` {
        <<data>>
        +ability: Ability
        +summary: ModifierSummary
    }
    class `Modifier.DisadvantageOnItsNextAttack` {
        <<data object>>
        +summary: ModifierSummary
    }
    class `Modifier.Favored` {
        <<data>>
        +dice: DiceExpression
        +summary: ModifierSummary
        +type: DamageType
    }
    class `Modifier.Form` {
        +keeps: Set#lt;Kept#gt;
        +monster: Monster.Id
        +summary: ModifierSummary
        +tempHpVanish: Boolean
        +untilIncapacitated: Boolean
        +untilNoTempHp: Boolean
    }
    class `Modifier.HalfSpeed` {
        <<data object>>
        +summary: ModifierSummary
    }
    class `Modifier.Halted` {
        <<data object>>
        +summary: ModifierSummary
    }
    class `Modifier.ImmuneAfterSave` {
        <<data>>
        +of: Modifier.ImmuneAfterSave.Of
        +summary: ModifierSummary
    }
    class `Modifier.ImmuneAfterSave.Of` {
        <<sealed interface>>
    }
    class `Modifier.ImmuneAfterSave.Of.Giver` {
        <<data>>
        +place: Int
    }
    class `Modifier.ImmuneAfterSave.Of.Kin` {
        <<data>>
        +monster: Monster.Id
        +place: Int
    }
    class `Modifier.ImmuneAfterSave.Of.Spell` {
        <<data>>
        +spell: Spell.Id
    }
    class `Modifier.Lit` {
        <<data>>
        +at: Square?
        +fuelLeft: Int?
        +glow: Glow
        +level: Spell.Level?
        +summary: ModifierSummary
    }
    class `Modifier.Marked` {
        <<data>>
        +dice: DiceExpression
        +summary: ModifierSummary
        +type: DamageType
    }
    class `Modifier.MaxHpBonus` {
        <<data>>
        +bonus: Int
        +summary: ModifierSummary
    }
    class `Modifier.NoHealing` {
        <<data object>>
        +summary: ModifierSummary
    }
    class `Modifier.NoOpportunityAttacks` {
        <<data object>>
        +summary: ModifierSummary
    }
    class `Modifier.NoReactions` {
        <<data object>>
        +summary: ModifierSummary
    }
    class `Modifier.NoSpells` {
        <<data object>>
        +summary: ModifierSummary
    }
    class `Modifier.OneActionOrBonusAction` {
        <<data object>>
        +summary: ModifierSummary
    }
    class `Modifier.OpenToTheNextAttack` {
        <<data object>>
        +summary: ModifierSummary
    }
    class `Modifier.Outlined` {
        <<data object>>
        +summary: ModifierSummary
    }
    class `Modifier.Resists` {
        <<data>>
        +summary: ModifierSummary
        +type: DamageType
    }
    class `Modifier.RoughGround` {
        <<data>>
        +at: Square
        +side: Int
        +summary: ModifierSummary
    }
    class `Modifier.Slowed` {
        <<data object>>
        +summary: ModifierSummary
    }
    class `Modifier.SpellSaveDcBonusFor` {
        <<data>>
        +bonus: Int
        +characterClass: CharacterClass.Id
        +summary: ModifierSummary
    }
    class `Modifier.Vexed` {
        <<data object>>
        +summary: ModifierSummary
    }
    class `ModifierSummary` {
        <<data>>
        +NOTHING: ModifierSummary$
        +armorClassBase: Int?
        +armorClassBonus: Int?
        +maxHpBonus: Int?
        +resists: DamageType?
        +rolls: RollBonus?
    }
    class `PendingCondition` {
        <<data>>
        +actor: ActorId
        +condition: Condition
        +of: Monster.Id?
        +repeats: ActiveEffect.RepeatedSave?
        +rounds: Int?
    }
    class `Retreat` {
        +standing: Map#lt;ActorId, Retreat.Foe#gt;
        +toArrive: Set#lt;ActorId#gt;
        ~withEffects(change: Function1#lt;List#lt;ActiveEffect#gt;, List#lt;ActiveEffect#gt;#gt;) Retreat
    }
    class `Retreat.Foe` {
        +effects: List#lt;ActiveEffect#gt;
        +exhaustion: Actor.Exhaustion
        +hp: Int
        +spent: Actor.Spent
        +tempHp: Int
        ~with(effects: List#lt;ActiveEffect#gt;) Retreat.Foe
    }
    `ActiveEffect.Lingers` <|.. `ActiveEffect.Lingers.Hours`
    `ActiveEffect.Lingers` <|.. `ActiveEffect.Lingers.Lasting`
    `ActiveEffect.Lingers` <|.. `ActiveEffect.Lingers.UntilALongRest`
    `ActiveEffect.Lingers` <|.. `ActiveEffect.Lingers.UntilCured`
    `ActiveEffect.Source.Origin` <|.. `ActiveEffect.Source.Origin.Entry`
    `ActiveEffect.Source.Origin` <|.. `ActiveEffect.Source.Origin.Mastery`
    `ActiveEffect.Source.Origin` <|.. `ActiveEffect.Source.Origin.Tactic`
    `ActiveEffect.Source.Origin` <|.. `ActiveEffect.Source.Origin.Unnamed`
    `ActiveEffect.What` <|.. `ActiveEffect.What.Changes`
    `ActiveEffect.What` <|.. `ActiveEffect.What.Has`
    `ActiveEffect.What` <|.. `ActiveEffect.What.Hidden`
    `ActiveEffect.What` <|.. `ActiveEffect.What.HoldingBreath`
    `ActiveEffect.What` <|.. `ActiveEffect.What.Suffocated`
    `ActiveEffect.What` <|.. `ActiveEffect.What.Took`
    `Actor.Resource` <|.. `Actor.Resource.HitDice`
    `Actor.Resource` <|.. `Actor.Resource.Pool`
    `Actor.Resource` <|.. `Actor.Resource.SpellSlot`
    `Actor.TurnMark` <|.. `Actor.TurnMark.LightAttack`
    `AttackOutcome` <|.. `AttackOutcome.Hit`
    `AttackOutcome` <|.. `AttackOutcome.Miss`
    `DndEvent.ResourceRestored.Restoring` <|.. `DndEvent.ResourceRestored.Restoring.All`
    `DndEvent.ResourceRestored.Restoring` <|.. `DndEvent.ResourceRestored.Restoring.Uses`
    `DndEvent.RollReported.Against.Check.Made` <|.. `DndEvent.RollReported.Against.Check.Made.OfAbility`
    `DndEvent.RollReported.Against.Check.Made` <|.. `DndEvent.RollReported.Against.Check.Made.ToEscape`
    `DndEvent.RollReported.Against.Check.Made` <|.. `DndEvent.RollReported.Against.Check.Made.ToStudy`
    `DndEvent.RollReported.Against.Check.Made` <|.. `DndEvent.RollReported.Against.Check.Made.WithSkill`
    `DndEvent.RollReported.Against.Check.Made` <|.. `DndEvent.RollReported.Against.Check.Made.WithTool`
    `DndEvent.RollReported.Against` <|.. `DndEvent.RollReported.Against.Attack`
    `DndEvent.RollReported.Against` <|.. `DndEvent.RollReported.Against.Check`
    `DndEvent.RollReported.Against` <|.. `DndEvent.RollReported.Against.Object`
    `DndEvent.RollReported.Against` <|.. `DndEvent.RollReported.Against.Save`
    `DndEvent.ToActor` <|.. `DndEvent.ActionRegained`
    `DndEvent.ToActor` <|.. `DndEvent.ApartChanged`
    `DndEvent.ToActor` <|.. `DndEvent.BudgetSpent`
    `DndEvent.ToActor` <|.. `DndEvent.CharacterAdvanced`
    `DndEvent.ToActor` <|.. `DndEvent.CharacterChosen`
    `DndEvent.ToActor` <|.. `DndEvent.ConcentrationStarted`
    `DndEvent.ToActor` <|.. `DndEvent.ConditionPending`
    `DndEvent.ToActor` <|.. `DndEvent.ConditionRemoved`
    `DndEvent.ToActor` <|.. `DndEvent.Damaged`
    `DndEvent.ToActor` <|.. `DndEvent.DeathSaveRolled`
    `DndEvent.ToActor` <|.. `DndEvent.DiseaseCaught`
    `DndEvent.ToActor` <|.. `DndEvent.DiseaseChanged`
    `DndEvent.ToActor` <|.. `DndEvent.DiseaseCured`
    `DndEvent.ToActor` <|.. `DndEvent.EffectAdded`
    `DndEvent.ToActor` <|.. `DndEvent.EffectEnded`
    `DndEvent.ToActor` <|.. `DndEvent.EffectExtended`
    `DndEvent.ToActor` <|.. `DndEvent.EffectNarrowed`
    `DndEvent.ToActor` <|.. `DndEvent.EffectRanOut`
    `DndEvent.ToActor` <|.. `DndEvent.ExhaustedToDeath`
    `DndEvent.ToActor` <|.. `DndEvent.ExhaustionChanged`
    `DndEvent.ToActor` <|.. `DndEvent.FuelKept`
    `DndEvent.ToActor` <|.. `DndEvent.GearChanged`
    `DndEvent.ToActor` <|.. `DndEvent.HaltEnded`
    `DndEvent.ToActor` <|.. `DndEvent.Healed`
    `DndEvent.ToActor` <|.. `DndEvent.HitPointsLowered`
    `DndEvent.ToActor` <|.. `DndEvent.InspirationGranted`
    `DndEvent.ToActor` <|.. `DndEvent.InspirationSpent`
    `DndEvent.ToActor` <|.. `DndEvent.ItemUsed`
    `DndEvent.ToActor` <|.. `DndEvent.OncePerTurnUsed`
    `DndEvent.ToActor` <|.. `DndEvent.OptionGranted`
    `DndEvent.ToActor` <|.. `DndEvent.OrdealChanged`
    `DndEvent.ToActor` <|.. `DndEvent.ReactionRegained`
    `DndEvent.ToActor` <|.. `DndEvent.ResourceRestored`
    `DndEvent.ToActor` <|.. `DndEvent.ResourceSpent`
    `DndEvent.ToActor` <|.. `DndEvent.Rested`
    `DndEvent.ToActor` <|.. `DndEvent.Revived`
    `DndEvent.ToActor` <|.. `DndEvent.SpellsPrepared`
    `DndEvent.ToActor` <|.. `DndEvent.Stabilized`
    `DndEvent.ToActor` <|.. `DndEvent.TempHpGained`
    `DndEvent.ToActor` <|.. `DndEvent.ToolMissing`
    `DndEvent.ToActor` <|.. `DndEvent.Traded`
    `DndEvent.ToActor` <|.. `DndEvent.TreasureFound`
    `DndEvent` <|.. `DndEvent.Approved`
    `DndEvent` <|.. `DndEvent.AttackLost`
    `DndEvent` <|.. `DndEvent.CombatEnded`
    `DndEvent` <|.. `DndEvent.CombatStarted`
    `DndEvent` <|.. `DndEvent.ConcentrationEnded`
    `DndEvent` <|.. `DndEvent.DamageShareLowered`
    `DndEvent` <|.. `DndEvent.DieRolled`
    `DndEvent` <|.. `DndEvent.DoorChanged`
    `DndEvent` <|.. `DndEvent.EnvironmentEntered`
    `DndEvent` <|.. `DndEvent.GoldSpent`
    `DndEvent` <|.. `DndEvent.InitiativeSwapped`
    `DndEvent` <|.. `DndEvent.ItemPickedUp`
    `DndEvent` <|.. `DndEvent.LeftFight`
    `DndEvent` <|.. `DndEvent.MonstersArrived`
    `DndEvent` <|.. `DndEvent.Moved`
    `DndEvent` <|.. `DndEvent.ObjectDamaged`
    `DndEvent` <|.. `DndEvent.ObjectDestroyed`
    `DndEvent` <|.. `DndEvent.RestFinished`
    `DndEvent` <|.. `DndEvent.Retreated`
    `DndEvent` <|.. `DndEvent.RollReported`
    `DndEvent` <|.. `DndEvent.SearchedBlind`
    `DndEvent` <|.. `DndEvent.SquaresSeen`
    `DndEvent` <|.. `DndEvent.SurpriseSet`
    `DndEvent` <|.. `DndEvent.TimePassed`
    `DndEvent` <|.. `DndEvent.ToActor`
    `DndEvent` <|.. `DndEvent.TurnAdvanced`
    `DndEvent` <|.. `DndEvent.Warded`
    `DndEvent` <|.. `DndEvent.WeaponThrown`
    `DndEvent` <|.. `DndEvent.XpAwarded`
    `Modifier.ImmuneAfterSave.Of` <|.. `Modifier.ImmuneAfterSave.Of.Giver`
    `Modifier.ImmuneAfterSave.Of` <|.. `Modifier.ImmuneAfterSave.Of.Kin`
    `Modifier.ImmuneAfterSave.Of` <|.. `Modifier.ImmuneAfterSave.Of.Spell`
    `Modifier` <|.. `Modifier.Adds`
    `Modifier` <|.. `Modifier.AdvantageOnChecksWith`
    `Modifier` <|.. `Modifier.AdvantageOnChecks`
    `Modifier` <|.. `Modifier.AdvantageOnItsNextAttack`
    `Modifier` <|.. `Modifier.AdvantageOnSavesWith`
    `Modifier` <|.. `Modifier.AdvantageOnSpellAttacksOf`
    `Modifier` <|.. `Modifier.ArmorClassBase`
    `Modifier` <|.. `Modifier.ArmorClassBonus`
    `Modifier` <|.. `Modifier.CannotMove`
    `Modifier` <|.. `Modifier.DamageAtTurnEnd`
    `Modifier` <|.. `Modifier.DamageBonus`
    `Modifier` <|.. `Modifier.DisadvantageOnChecksWith`
    `Modifier` <|.. `Modifier.DisadvantageOnItsNextAttack`
    `Modifier` <|.. `Modifier.Favored`
    `Modifier` <|.. `Modifier.Form`
    `Modifier` <|.. `Modifier.HalfSpeed`
    `Modifier` <|.. `Modifier.Halted`
    `Modifier` <|.. `Modifier.ImmuneAfterSave`
    `Modifier` <|.. `Modifier.Lit`
    `Modifier` <|.. `Modifier.Marked`
    `Modifier` <|.. `Modifier.MaxHpBonus`
    `Modifier` <|.. `Modifier.NoHealing`
    `Modifier` <|.. `Modifier.NoOpportunityAttacks`
    `Modifier` <|.. `Modifier.NoReactions`
    `Modifier` <|.. `Modifier.NoSpells`
    `Modifier` <|.. `Modifier.OneActionOrBonusAction`
    `Modifier` <|.. `Modifier.OpenToTheNextAttack`
    `Modifier` <|.. `Modifier.Outlined`
    `Modifier` <|.. `Modifier.Resists`
    `Modifier` <|.. `Modifier.RoughGround`
    `Modifier` <|.. `Modifier.Slowed`
    `Modifier` <|.. `Modifier.SpellSaveDcBonusFor`
    `Modifier` <|.. `Modifier.Vexed`
    `SystemEvent` <|.. `DndEvent`
    `SystemState` <|.. `DndState`
    `ActiveEffect.What.Changes` --> `Modifier` : modifier
    `ActiveEffect` *-- `ActiveEffect.Escape` : escape
    `ActiveEffect` *-- `ActiveEffect.Lasts` : lasts
    `ActiveEffect` *-- `ActiveEffect.Lingers` : lingers
    `ActiveEffect` *-- `ActiveEffect.RepeatedSave` : repeats
    `ActiveEffect` *-- `ActiveEffect.RunsOut` : runsOut
    `ActiveEffect` *-- `ActiveEffect.What` : what
    `ActiveEffect` --> `Modifier.Lit` : burning
    `ActiveEffect` --> `Modifier` : modifier
    `Actor.Spent` --> `Actor.Resource` : counts
    `Actor` *-- `Actor.Budget` : budget
    `Actor` *-- `Actor.DeathSaves` : deathSaves
    `Actor` *-- `Actor.Infection` : diseases
    `Actor` *-- `Actor.Inventory` : inventory
    `Actor` *-- `Actor.Side` : side
    `Actor` *-- `Actor.Spent` : spent
    `Actor` *-- `Actor.TurnMark` : usedThisTurn
    `Actor` --> `ActiveEffect` : effects
    `Actor` ..> `ActiveEffect` : concentratingOn
    `Combat` *-- `Combat.Dropped` : dropped
    `Combat` *-- `Combat.Thing` : objects
    `Combat` --> `FightPlan` : plan
    `DndEvent.AttackLost` *-- `DndEvent.AttackLost.Why` : why
    `DndEvent.BudgetSpent` --> `Actor.Budget.Part` : part
    `DndEvent.CombatStarted` --> `Actor` : monsters
    `DndEvent.CombatStarted` --> `FightPlan` : plan
    `DndEvent.ConcentrationStarted` ..> `ActiveEffect` : source
    `DndEvent.ConditionPending` --> `PendingCondition` : pending
    `DndEvent.Damaged` --> `Actor.DeathSaves` : deathSaves
    `DndEvent.DieRolled` *-- `DndEvent.DieRolled.What` : what
    `DndEvent.DiseaseCaught` --> `Actor.Infection` : infection
    `DndEvent.DiseaseChanged` --> `Actor.Infection` : infection
    `DndEvent.EffectAdded` --> `ActiveEffect` : effect
    `DndEvent.EffectEnded` ..> `ActiveEffect` : source
    `DndEvent.EffectExtended` ..> `ActiveEffect` : source
    `DndEvent.EffectNarrowed` --> `ActiveEffect` : effect
    `DndEvent.EffectRanOut` --> `ActiveEffect` : effect
    `DndEvent.LeftFight` *-- `DndEvent.LeftFight.Way` : way
    `DndEvent.MonstersArrived` --> `Actor` : monsters
    `DndEvent.OncePerTurnUsed` --> `Actor.TurnMark` : mark
    `DndEvent.ResourceRestored` *-- `DndEvent.ResourceRestored.Restoring` : restoring
    `DndEvent.ResourceRestored` --> `Actor.Resource` : resource
    `DndEvent.ResourceSpent` --> `Actor.Resource` : resource
    `DndEvent.Rested` --> `Actor.Spent` : spent
    `DndEvent.Retreated` --> `Retreat` : retreat
    `DndEvent.RollReported.Against.Attack` --> `AttackOutcome` : outcome
    `DndEvent.RollReported.Against.Check` *-- `DndEvent.RollReported.Against.Check.Made` : made
    `DndEvent.RollReported.Against.Object` --> `AttackOutcome` : outcome
    `DndEvent.RollReported` *-- `DndEvent.RollReported.Against` : against
    `DndEvent.SurpriseSet` --> `Actor.Side` : caught
    `DndState` *-- `DndState.Held` : held
    `DndState` --> `Actor.Side` : surprise
    `DndState` --> `Actor` : actors
    `DndState` --> `Combat` : combat
    `DndState` --> `PendingCondition` : pending
    `DndState` --> `Retreat` : retreats
    `FightPlan` *-- `FightPlan.Arrival` : arrivals
    `FightPlan` *-- `FightPlan.Breaks` : breaks
    `FightPlan` *-- `FightPlan.Ending` : endings
    `Modifier.Adds` --> `ModifierSummary` : summary
    `Modifier.AdvantageOnChecksWith` --> `ModifierSummary` : summary
    `Modifier.AdvantageOnChecks` --> `ModifierSummary` : summary
    `Modifier.AdvantageOnItsNextAttack` --> `ModifierSummary` : summary
    `Modifier.AdvantageOnSavesWith` --> `ModifierSummary` : summary
    `Modifier.AdvantageOnSpellAttacksOf` --> `ModifierSummary` : summary
    `Modifier.ArmorClassBase` --> `ModifierSummary` : summary
    `Modifier.ArmorClassBonus` --> `ModifierSummary` : summary
    `Modifier.CannotMove` --> `ModifierSummary` : summary
    `Modifier.DamageAtTurnEnd` --> `ModifierSummary` : summary
    `Modifier.DamageBonus` --> `ModifierSummary` : summary
    `Modifier.DisadvantageOnChecksWith` --> `ModifierSummary` : summary
    `Modifier.DisadvantageOnItsNextAttack` --> `ModifierSummary` : summary
    `Modifier.Favored` --> `ModifierSummary` : summary
    `Modifier.Form` --> `ModifierSummary` : summary
    `Modifier.HalfSpeed` --> `ModifierSummary` : summary
    `Modifier.Halted` --> `ModifierSummary` : summary
    `Modifier.ImmuneAfterSave` *-- `Modifier.ImmuneAfterSave.Of` : of
    `Modifier.ImmuneAfterSave` --> `ModifierSummary` : summary
    `Modifier.Lit` --> `ModifierSummary` : summary
    `Modifier.Marked` --> `ModifierSummary` : summary
    `Modifier.MaxHpBonus` --> `ModifierSummary` : summary
    `Modifier.NoHealing` --> `ModifierSummary` : summary
    `Modifier.NoOpportunityAttacks` --> `ModifierSummary` : summary
    `Modifier.NoReactions` --> `ModifierSummary` : summary
    `Modifier.NoSpells` --> `ModifierSummary` : summary
    `Modifier.OneActionOrBonusAction` --> `ModifierSummary` : summary
    `Modifier.OpenToTheNextAttack` --> `ModifierSummary` : summary
    `Modifier.Outlined` --> `ModifierSummary` : summary
    `Modifier.Resists` --> `ModifierSummary` : summary
    `Modifier.RoughGround` --> `ModifierSummary` : summary
    `Modifier.Slowed` --> `ModifierSummary` : summary
    `Modifier.SpellSaveDcBonusFor` --> `ModifierSummary` : summary
    `Modifier.Vexed` --> `ModifierSummary` : summary
    `Modifier` --> `ModifierSummary` : summary
    `PendingCondition` --> `ActiveEffect.RepeatedSave` : repeats
    `Retreat.Foe` --> `ActiveEffect` : effects
    `Retreat.Foe` --> `Actor.Spent` : spent
    `Retreat.Foe` ..> `Actor` : exhaustion
    `Retreat` *-- `Retreat.Foe` : standing
```
