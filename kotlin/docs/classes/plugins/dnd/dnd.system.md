# `dnd.system`

The classes of `com.yonatankarp.reroll.dnd.system`, in `plugins/dnd`. Generated from the compiled classes by `./gradlew :tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `AttackRolled` {
        +edge: Edge
        +report: DndEvent.RollReported
        +spent: List#lt;DndEvent#gt;
        +target: ActorId
    }
    class `CheckInAFight` {
        +events: List#lt;Occurrence#lt;DndEvent#gt;#gt;
        +success: Boolean
    }
    class `ChooseCharacter` {
        +answered(answer: Option.Id) DndFrame
        +options: List#lt;Option#gt;
    }
    class `DndEffect` {
        <<sealed interface>>
    }
    class `DndEffect.GrantInspiration` {
        <<data object>>
        +references: List#lt;ContentId#gt;
    }
    class `DndFrame` {
        <<sealed interface>>
    }
    class `DndFrame.AfterAction` {
        <<data>>
        +actor: ActorId
    }
    class `DndFrame.ApplyHit` {
        <<data>>
        +action: KnownAction.Id
        +attacker: ActorId
        +critical: Boolean
        +edge: Edge
        +target: ActorId
        +withoutModifier: Boolean
    }
    class `DndFrame.AttackRoll` {
        <<data>>
        +action: KnownAction.Id
        +attacker: ActorId
        +target: ActorId
        +withoutModifier: Boolean
    }
    class `DndFrame.CharacterChosen` {
        +pregen: Pregen
    }
    class `DndFrame.CheckCombatEnd` {
        <<data object>>
    }
    class `DndFrame.EndTurn` {
        <<data object>>
    }
    class `DndFrame.Escape` {
        <<data>>
        +actor: ActorId
    }
    class `DndFrame.FinishMove` {
        <<data>>
        +actor: ActorId
        +feet: Int
        +to: Square
    }
    class `DndFrame.KeepTheMiss` {
        <<data>>
        +attacker: ActorId
        +target: ActorId
    }
    class `DndFrame.MasteryHit` {
        <<data>>
        +action: KnownAction.Id
        +attacker: ActorId
        +dealt: Int
        +target: ActorId
    }
    class `DndFrame.MasteryMiss` {
        <<data>>
        +action: KnownAction.Id
        +attacker: ActorId
        +target: ActorId
    }
    class `DndFrame.Move` {
        <<data>>
        +actor: ActorId
        +to: Square
    }
    class `DndFrame.Reroll` {
        <<data>>
        +action: KnownAction.Id
        +attacker: ActorId
        +target: ActorId
        +withoutModifier: Boolean
    }
    class `DndFrame.Stay` {
        <<data>>
        +actor: ActorId
    }
    class `DndFrame.TakeAction` {
        <<data>>
        +actor: ActorId
        +choice: TurnChoice
    }
    class `DndFrame.ThrowWeapon` {
        <<data>>
        +target: ActorId
        +thrower: ActorId
        +weapon: ContentId
    }
    class `DndPredicate` {
        <<sealed interface>>
    }
    class `DndPredicate.HasInspiration` {
        <<data object>>
    }
    class `DndResume` {
        <<sealed interface>>
    }
    class `DndSystem` {
        +applyEffect(effect: DndEffect, state: DndState, dice: Dice) SystemResult#lt;DndEvent, DndFrame, DndResume#gt;
        +applyEvent(state: DndState, event: DndEvent) DndState
        +createRun(setup: RunSetup) DndState
        #decideCheck(asked: DndCheck, state: DndState, dice: Dice) CheckResult#lt;DndEvent, DndFrame, DndResume#gt;
        +decidePolicy(decision: Decision#lt;DndFrame, DndResume#gt;, state: DndState, dice: Dice) Option.Id
        +holds(predicate: DndPredicate, state: DndState) Boolean
        +nextDecision(state: DndState) Decision#lt;DndFrame, DndResume#gt;?
        +runFrame(frame: DndFrame, state: DndState, dice: Dice) SystemResult#lt;DndEvent, DndFrame, DndResume#gt;
        +startEncounter(encounter: DndEncounter, options: Encounter.Options, state: DndState, dice: Dice) SystemResult#lt;DndEvent, DndFrame, DndResume#gt;
    }
    class `MasteryPlayed` {
        +events: List#lt;DndEvent#gt;
        +next: List#lt;DndFrame#gt;
    }
    class `MissedAttack` {
        +action: KnownAction.Id
        +answered(answer: Option.Id) DndFrame
        +attacker: ActorId
        +options: List#lt;Option#gt;
        +target: ActorId
        +withoutModifier: Boolean
    }
    class `MoveTo` {
        +actor: ActorId
        +answered(answer: Option.Id) DndFrame
        +options: List#lt;Option#gt;
        +reaches: List#lt;Terrain.Reach#gt;
        ~toward(square: Square?) Option.Id
    }
    class `OpportunityAttack` {
        +action: KnownAction.Id
        +foe: Actor
    }
    class `Rulebook` {
        +armor(item: ContentId) Armor?
        +isGear(item: ContentId) Boolean
        +monster(monster: Monster.Id) Monster?
        +of(pregens: List#lt;Pregen#gt;, armour: Map#lt;ContentId, Armor#gt;, weapons: Map#lt;ContentId, Weapon#gt;, shields: Map#lt;ContentId, Shield#gt;, monsters: Map#lt;Monster.Id, Monster#gt;)$ Rulebook.Result
        +pregens: List#lt;Pregen#gt;
        +shield(item: ContentId) Shield?
        +weapon(item: ContentId) Weapon?
    }
    class `Rulebook.Finding` {
        <<sealed interface>>
    }
    class `Rulebook.Finding.NoPregen` {
        <<data object>>
    }
    class `Rulebook.Finding.PregenTwice` {
        <<data>>
        +pregen: Pregen.Id
    }
    class `Rulebook.Result` {
        <<sealed interface>>
    }
    class `Rulebook.Result.Built` {
        +rulebook: Rulebook
    }
    class `Rulebook.Result.Refused` {
        +findings: List#lt;Rulebook.Finding#gt;
    }
    class `SavingThrow` {
        +rolled: DndEvent.RollReported?
        +saved: Boolean
    }
    class `TurnChoice` {
        <<sealed interface>>
        +option: Option
    }
    class `TurnChoice.Dash` {
        <<data>>
        +feet: Int
        +option: Option
        +spending: TurnChoice.Spending
    }
    class `TurnChoice.DeathSave` {
        <<data object>>
        +option: Option
    }
    class `TurnChoice.Disengage` {
        <<data>>
        +option: Option
        +spending: TurnChoice.Spending
    }
    class `TurnChoice.Dodge` {
        <<data>>
        +option: Option
        +spending: TurnChoice.Spending
    }
    class `TurnChoice.Escape` {
        <<data>>
        +dc: Dc
        +grappler: ActorId
        +option: Option
        +source: ActiveEffect.Source
    }
    class `TurnChoice.Flee` {
        <<data>>
        +attacks: Int
        +option: Option
    }
    class `TurnChoice.Grapple` {
        <<data>>
        +dc: Dc
        +foe: ActorId
        +option: Option
    }
    class `TurnChoice.HelpAttack` {
        <<data>>
        +foe: ActorId
        +option: Option
    }
    class `TurnChoice.HelpCheck` {
        <<data>>
        +ally: ActorId
        +option: Option
    }
    class `TurnChoice.Hide` {
        <<data>>
        +option: Option
        +spending: TurnChoice.Spending
    }
    class `TurnChoice.Move` {
        <<data>>
        +feetLeft: Int
        +option: Option
    }
    class `TurnChoice.OffHand` {
        <<data>>
        +action: KnownAction.Id
        +looks: TurnChoice.Use.Looks
        +nick: Boolean
        +option: Option
        +target: ActorId
    }
    class `TurnChoice.Pass` {
        <<data object>>
        +option: Option
    }
    class `TurnChoice.PickUp` {
        <<data>>
        +item: ContentId
        +option: Option
        +place: Int
    }
    class `TurnChoice.Shove` {
        <<data>>
        +dc: Dc
        +foe: ActorId
        +how: TurnChoice.Shove.How
        +option: Option
    }
    class `TurnChoice.Shove.How` {
        <<enum>>
        Prone
        Away
        +id: String
        +words: String
    }
    class `TurnChoice.Spending` {
        <<enum>>
        Action
        BonusAction
        ~id(tactic: Tactic) Option.Id
        ~label(tactic: Tactic, what: String) String
        +part: Actor.Budget.Part
    }
    class `TurnChoice.Stabilise` {
        <<data>>
        +ally: ActorId
        +option: Option
    }
    class `TurnChoice.StandUp` {
        <<data>>
        +feet: Int
        +option: Option
    }
    class `TurnChoice.Use` {
        <<data>>
        +action: KnownAction.Id
        +looks: TurnChoice.Use.Looks
        +option: Option
        +target: ActorId
    }
    class `TurnChoice.Use.Looks` {
        <<sealed interface>>
        +text: String
    }
    class `TurnChoice.Use.Looks.HitPoints` {
        <<data>>
        +hp: Int
        +text: String
    }
    class `TurnChoice.Use.Looks.Hurt` {
        <<data>>
        +text: String
        +wounds: Wounds
    }
    class `TurnOf` {
        +actor: ActorId
        +answered(answer: Option.Id) DndFrame
        +choices: List#lt;TurnChoice#gt;
    }
    `DndEffect` <|.. `DndEffect.GrantInspiration`
    `DndFrame` <|.. `DndFrame.AfterAction`
    `DndFrame` <|.. `DndFrame.ApplyHit`
    `DndFrame` <|.. `DndFrame.AttackRoll`
    `DndFrame` <|.. `DndFrame.CharacterChosen`
    `DndFrame` <|.. `DndFrame.CheckCombatEnd`
    `DndFrame` <|.. `DndFrame.EndTurn`
    `DndFrame` <|.. `DndFrame.Escape`
    `DndFrame` <|.. `DndFrame.FinishMove`
    `DndFrame` <|.. `DndFrame.KeepTheMiss`
    `DndFrame` <|.. `DndFrame.MasteryHit`
    `DndFrame` <|.. `DndFrame.MasteryMiss`
    `DndFrame` <|.. `DndFrame.Move`
    `DndFrame` <|.. `DndFrame.Reroll`
    `DndFrame` <|.. `DndFrame.Stay`
    `DndFrame` <|.. `DndFrame.TakeAction`
    `DndFrame` <|.. `DndFrame.ThrowWeapon`
    `DndPredicate` <|.. `DndPredicate.HasInspiration`
    `DndResume` <|.. `ChooseCharacter`
    `DndResume` <|.. `MissedAttack`
    `DndResume` <|.. `MoveTo`
    `DndResume` <|.. `TurnOf`
    `GameSystem` <|-- `DndSystem` : GameSystem#lt;DndState, DndCheck, DndEncounter, DndFrame, DndEffect, DndPredicate, DndEvent, DndResume#gt;
    `Resume` <|.. `DndResume` : Resume#lt;DndFrame#gt;
    `Rulebook.Finding` <|.. `Rulebook.Finding.NoPregen`
    `Rulebook.Finding` <|.. `Rulebook.Finding.PregenTwice`
    `Rulebook.Result` <|.. `Rulebook.Result.Built`
    `Rulebook.Result` <|.. `Rulebook.Result.Refused`
    `SystemEffect` <|.. `DndEffect`
    `SystemFrame` <|.. `DndFrame`
    `SystemPredicate` <|.. `DndPredicate`
    `TurnChoice.Use.Looks` <|.. `TurnChoice.Use.Looks.HitPoints`
    `TurnChoice.Use.Looks` <|.. `TurnChoice.Use.Looks.Hurt`
    `TurnChoice` <|.. `TurnChoice.Dash`
    `TurnChoice` <|.. `TurnChoice.DeathSave`
    `TurnChoice` <|.. `TurnChoice.Disengage`
    `TurnChoice` <|.. `TurnChoice.Dodge`
    `TurnChoice` <|.. `TurnChoice.Escape`
    `TurnChoice` <|.. `TurnChoice.Flee`
    `TurnChoice` <|.. `TurnChoice.Grapple`
    `TurnChoice` <|.. `TurnChoice.HelpAttack`
    `TurnChoice` <|.. `TurnChoice.HelpCheck`
    `TurnChoice` <|.. `TurnChoice.Hide`
    `TurnChoice` <|.. `TurnChoice.Move`
    `TurnChoice` <|.. `TurnChoice.OffHand`
    `TurnChoice` <|.. `TurnChoice.Pass`
    `TurnChoice` <|.. `TurnChoice.PickUp`
    `TurnChoice` <|.. `TurnChoice.Shove`
    `TurnChoice` <|.. `TurnChoice.Stabilise`
    `TurnChoice` <|.. `TurnChoice.StandUp`
    `TurnChoice` <|.. `TurnChoice.Use`
    `DndFrame.TakeAction` --> `TurnChoice` : choice
    `DndSystem` --> `Rulebook` : rulebook
    `MasteryPlayed` --> `DndFrame` : next
    `Rulebook.Result.Built` --> `Rulebook` : rulebook
    `Rulebook.Result.Refused` --> `Rulebook.Finding` : findings
    `TurnChoice.Dash` --> `TurnChoice.Spending` : spending
    `TurnChoice.Disengage` --> `TurnChoice.Spending` : spending
    `TurnChoice.Dodge` --> `TurnChoice.Spending` : spending
    `TurnChoice.Hide` --> `TurnChoice.Spending` : spending
    `TurnChoice.OffHand` --> `TurnChoice.Use.Looks` : looks
    `TurnChoice.Shove` *-- `TurnChoice.Shove.How` : how
    `TurnChoice.Use` *-- `TurnChoice.Use.Looks` : looks
    `TurnOf` --> `TurnChoice` : choices
```
