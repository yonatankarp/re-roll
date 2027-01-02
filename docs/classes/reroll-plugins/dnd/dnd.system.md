# `dnd.system`

The classes of `com.yonatankarp.reroll.dnd.system`, in `reroll-plugins/dnd`. Generated from the compiled classes by `./gradlew :reroll-tools:architecture:generate`, and checked by
`./gradlew check`; do not edit. How to read it:
[architecture.md, section 5](../../../architecture.md#5-level-4-classes).

```mermaid
classDiagram
    class `AimArea` {
        +BACK: Option$
        +actor: ActorId
        +answered(answer: Option.Id) DndFrame
        +offered: List#lt;Offering#lt;AimArea.Aimed#gt;#gt;
        +options: List#lt;Option#gt;
        +slot: Spell.Level?
        +spell: Spell.Id
        +squares: List#lt;AimArea.Aim#gt;
    }
    class `AimArea.Aim` {
        +caught: List#lt;ActorId#gt;
        +square: Square
    }
    class `AimArea.Aimed` {
        <<sealed interface>>
    }
    class `AimArea.Aimed.At` {
        <<data>>
        +aim: AimArea.Aim
    }
    class `AimArea.Aimed.Back` {
        <<data object>>
    }
    class `AreaAim` {
        +caught: List#lt;Actor#gt;
        +score: Int
        +square: Square
    }
    class `AreaSpell` {
        +ability: Ability
        +area: Spell.Resolution.Save.Area
        +onFail: Spell.Resolution.Save.OnFail
        +spell: Spell
    }
    class `AttackAim` {
        <<sealed interface>>
    }
    class `AttackAim.Among` {
        <<data>>
        +foes: List#lt;ActorId#gt;
    }
    class `AttackAim.At` {
        <<data>>
        +target: ActorId
    }
    class `AttackAim.Lost` {
        <<data>>
        +why: DndEvent.AttackLost.Why
    }
    class `AttackAim.Unmade` {
        <<data object>>
    }
    class `AttackAimed` {
        +attacking: Actor
        +known: KnownAction
        +roll: EdgeRule.Roll
        +target: Actor
    }
    class `AttackRolled` {
        +edge: Edge
        +held: D20Test.Again
        +report: DndEvent.RollReported
        +spent: List#lt;DndEvent#gt;
        +target: ActorId
    }
    class `CastBetweenFights` {
        +caster: ActorId
        +effect: DndEffect.CastBetween
        +option: Option
        +ritual: Boolean
        +spell: Spell
        +targets: List#lt;ActorId#gt;
    }
    class `CastOn` {
        +NEVER_MIND: Option$
        +answered(answer: Option.Id) DndFrame
        +caster: ActorId
        +options: List#lt;Option#gt;
        +ritual: Boolean
        +spell: Spell.Id
        +targets: List#lt;ActorId#gt;
    }
    class `CertainCritical` {
        <<object>>
        +estimate(roll: EdgeRule.Roll) Boolean
        +exact(roll: EdgeRule.Roll) Boolean
    }
    class `CheckInAFight` {
        +events: List#lt;Occurrence#lt;DndEvent#gt;#gt;
        +success: Boolean
        +total: Int
    }
    class `ChoiceKind` {
        <<enum>>
        StandUp
        Move
        Dash
        Hide
        Dodge
        Escape
        Flee
        PickUp
        Other
    }
    class `ChooseCharacter` {
        +answered(answer: Option.Id) DndFrame
        +classes: List#lt;CharacterClass#gt;
        +offered: List#lt;Offering#lt;ChooseCharacter.Way#gt;#gt;
        +options: List#lt;Option#gt;
        +pregens: List#lt;Pregen#gt;
    }
    class `ChooseCharacter.Way` {
        <<sealed interface>>
    }
    class `ChooseCharacter.Way.Build` {
        <<data object>>
    }
    class `ChooseCharacter.Way.OfPregen` {
        <<data>>
        +pregen: Pregen
    }
    class `ChooseCharacter.Way.Ready` {
        <<data>>
        +characterClass: CharacterClass
    }
    class `ChooseCommand` {
        +answered(answer: Option.Id) DndFrame
        +caster: ActorId
        +commands: List#lt;Spell.Resolution.Save.OnFail.Commanded.Command#gt;
        +offered: List#lt;Offering#lt;Spell.Resolution.Save.OnFail.Commanded.Command#gt;#gt;
        +options: List#lt;Option#gt;
        +spell: Spell.Id
        +target: ActorId
    }
    class `ChooseCondition` {
        +answered(answer: Option.Id) DndFrame
        +caster: ActorId
        +conditions: List#lt;Condition#gt;
        +offered: List#lt;Offering#lt;Condition#gt;#gt;
        +options: List#lt;Option#gt;
        +spell: Spell.Id
        +target: ActorId
    }
    class `ChooseForm` {
        +answered(answer: Option.Id) DndFrame
        +chooser: ActorId
        +forms: List#lt;Monster.Id#gt;
        +offered: List#lt;Offering#lt;Monster.Id#gt;#gt;
        +options: List#lt;Option#gt;
        +source: ActiveEffect.Source
        +target: ActorId
    }
    class `ChooseHindrance` {
        +abilities: List#lt;Ability#gt;
        +answered(answer: Option.Id) DndFrame
        +caster: ActorId
        +offered: List#lt;Offering#lt;Ability#gt;#gt;
        +options: List#lt;Option#gt;
        +source: ActiveEffect.Source
        +target: ActorId
    }
    class `ChooseLeap` {
        <<data>>
        +action: KnownAction.Id
        +answered(answer: Option.Id) DndFrame
        +attacker: ActorId
        +candidates: List#lt;ActorId#gt;
        ~leapingTo(target: ActorId) DndFrame.AttackRoll
        +leapt: List#lt;ActorId#gt;
        +offered: List#lt;Offering#lt;ActorId#gt;#gt;
        +options: List#lt;Option#gt;
        +slot: Spell.Level?
        +type: DamageType?
    }
    class `ChooseOrbType` {
        <<data>>
        +action: KnownAction.Id
        +answered(answer: Option.Id) DndFrame
        +attacker: ActorId
        +offered: List#lt;Offering#lt;DamageType#gt;#gt;
        +options: List#lt;Option#gt;
        +slot: Spell.Level?
        +target: ActorId
        +types: List#lt;DamageType#gt;
    }
    class `ChooseRetarget` {
        <<data>>
        +action: KnownAction.Id
        +answered(answer: Option.Id) DndFrame
        +attacker: ActorId
        +candidates: List#lt;ActorId#gt;
        +offered: List#lt;Offering#lt;ActorId#gt;#gt;
        +options: List#lt;Option#gt;
        +slot: Spell.Level?
        +type: DamageType?
        +withoutModifier: Boolean
    }
    class `Cut` {
        +parts: List#lt;Map#lt;DamageType, Int#gt;#gt;
        +spent: List#lt;DndEvent#gt;
    }
    class `D20Test` {
        <<data>>
        +added: Int
        +kept: D20Face?
        +natural: D20Face
        +setAside: D20Face?
        +total: Int
    }
    class `D20Test.Again` {
        <<data>>
        +added: Int
        +kept: D20Face?
    }
    class `DndEffect` {
        <<sealed interface>>
    }
    class `DndEffect.Approval` {
        <<data>>
        +by: Int
        +references: List#lt;ContentId#gt;
    }
    class `DndEffect.AwardXp` {
        <<data>>
        +amount: Int
        +references: List#lt;ContentId#gt;
    }
    class `DndEffect.CastBetween` {
        <<data>>
        +caster: ActorId
        +references: List#lt;ContentId#gt;
        +ritual: Boolean
        +spell: Spell.Id
    }
    class `DndEffect.ChangeGear` {
        <<data>>
        +change: GearChoice.Change
        +references: List#lt;ContentId#gt;
    }
    class `DndEffect.Contagion` {
        <<data>>
        +disease: ContentId
        +references: List#lt;ContentId#gt;
        +save: Disease.Save?
        +who: DndEffect.Contagion.Who
    }
    class `DndEffect.Contagion.Who` {
        <<enum>>
        Player
        Companions
        Party
        +reaches(id: ActorId) Boolean
    }
    class `DndEffect.Douse` {
        <<data>>
        +bearer: ActorId
        +references: List#lt;ContentId#gt;
    }
    class `DndEffect.Drink` {
        <<data>>
        +potion: ContentId
        +references: List#lt;ContentId#gt;
    }
    class `DndEffect.Environment` {
        +effects: List#lt;ContentId#gt;
        +hours: Int
        +minutes: Int
        +references: List#lt;ContentId#gt;
    }
    class `DndEffect.GrantInspiration` {
        <<data object>>
        +references: List#lt;ContentId#gt;
    }
    class `DndEffect.GrantOption` {
        <<data>>
        +option: ContentId
        +references: List#lt;ContentId#gt;
    }
    class `DndEffect.LevelUp` {
        <<data object>>
        +references: List#lt;ContentId#gt;
    }
    class `DndEffect.LongRest` {
        <<data object>>
        +references: List#lt;ContentId#gt;
    }
    class `DndEffect.Rejoin` {
        <<data>>
        +references: List#lt;ContentId#gt;
        +who: ActorId
    }
    class `DndEffect.SceneDamage` {
        <<data>>
        +bonus: Int
        +dice: DiceExpression
        +hits: DndEffect.SceneDamage.Hits
        +references: List#lt;ContentId#gt;
        +save: DndEffect.SceneDamage.Save?
        +type: DamageType
        +whom: DndEffect.SceneDamage.Whom
    }
    class `DndEffect.SceneDamage.Hits` {
        <<sealed interface>>
        +count(dice: Dice)* Int
    }
    class `DndEffect.SceneDamage.Hits.Fixed` {
        <<data>>
        +count(dice: Dice) Int
        +count: Int
    }
    class `DndEffect.SceneDamage.Hits.Rolled` {
        <<data>>
        +count(dice: Dice) Int
        +count: Int
        +sides: Int
    }
    class `DndEffect.SceneDamage.Save` {
        <<data>>
        +ability: Ability
        +dc: Dc
        +half: Boolean
    }
    class `DndEffect.SceneDamage.Whom` {
        <<enum>>
        Player
        Party
    }
    class `DndEffect.SetApart` {
        <<data>>
        +references: List#lt;ContentId#gt;
        +who: ActorId
    }
    class `DndEffect.ShortRest` {
        <<data object>>
        +references: List#lt;ContentId#gt;
    }
    class `DndEffect.SpendGold` {
        <<data>>
        +gold: Coins
        +references: List#lt;ContentId#gt;
    }
    class `DndEffect.StoryCondition` {
        <<data>>
        +condition: Condition
        +of: Monster.Id?
        +plays: Boolean
        +references: List#lt;ContentId#gt;
        +repeats: ActiveEffect.RepeatedSave?
        +rounds: Int?
        +save: Disease.Save?
        +who: DndEffect.Contagion.Who
    }
    class `DndEffect.Surprise` {
        <<data>>
        +caught: Actor.Side
        +references: List#lt;ContentId#gt;
    }
    class `DndEffect.Treasure` {
        +gold: Coins
        +goldEach: Coins
        +items: List#lt;ContentId#gt;
        +references: List#lt;ContentId#gt;
    }
    class `DndEffect.VisitShop` {
        <<data>>
        +references: List#lt;ContentId#gt;
        +shop: Shop
    }
    class `DndFrame` {
        <<sealed interface>>
    }
    class `DndFrame.AdvanceParty` {
        <<data object>>
    }
    class `DndFrame.AfterAction` {
        <<data>>
        +actor: ActorId
    }
    class `DndFrame.AimingArea` {
        <<data>>
        +actor: ActorId
        +slot: Spell.Level?
        +spell: Spell.Id
    }
    class `DndFrame.ApplyHit` {
        <<data>>
        +action: KnownAction.Id
        +attacker: ActorId
        +critical: Boolean
        +edge: Edge
        +leapt: List#lt;ActorId#gt;
        +riding: List#lt;Feature.Id#gt;
        +settled: Boolean
        +slot: Spell.Level?
        +target: ActorId
        +type: DamageType?
        +withoutModifier: Boolean
    }
    class `DndFrame.ApplyMiss` {
        <<data>>
        +action: KnownAction.Id
        +attacker: ActorId
        +slot: Spell.Level?
        +target: ActorId
        +type: DamageType?
    }
    class `DndFrame.AttackRoll` {
        <<data>>
        +action: KnownAction.Id
        +again: Boolean
        +attacker: ActorId
        +leapt: List#lt;ActorId#gt;
        +luck: Luck?
        +lucked(luck: Luck) DndFrame.AttackRoll
        +opportunity: Boolean
        +provokedFrom: Square?
        +slot: Spell.Level?
        +target: ActorId
        +type: DamageType?
        +withoutModifier: Boolean
    }
    class `DndFrame.Attune` {
        <<data>>
        +item: ContentId
        +step: DndFrame.ChoosingGear
    }
    class `DndFrame.BuildStep` {
        +actor: ActorId
        +answered: List#lt;CharacterBuild.Answer#gt;
        +hitPoints: DndFrame.BuildStep.HitPointsPick?
    }
    class `DndFrame.BuildStep.HitPointsPick` {
        <<enum>>
        Average
        Roll
    }
    class `DndFrame.Burst` {
        +action: KnownAction.Id
        +attacker: ActorId
        +caught: List#lt;ActorId#gt;
        +luck: Luck?
        +lucked(luck: Luck) DndFrame.Burst
        +released: List#lt;DndFrame#gt;
        +rolled: Map#lt;DamageType, Int#gt;
        +target: ActorId
    }
    class `DndFrame.Buy` {
        <<data>>
        +item: ContentId
        +step: DndFrame.ShopStep
    }
    class `DndFrame.CarryOn` {
        <<data object>>
    }
    class `DndFrame.CastAt` {
        +actor: ActorId
        +picked: List#lt;ActorId#gt;
        +slot: Spell.Level?
        +spell: Spell.Id
    }
    class `DndFrame.CastBetween` {
        <<data>>
        +caster: ActorId
        +ritual: Boolean
        +spell: Spell.Id
        +target: ActorId
    }
    class `DndFrame.CastInArea` {
        <<data>>
        +actor: ActorId
        +slot: Spell.Level?
        +spell: Spell.Id
        +square: Square
    }
    class `DndFrame.ChangeSheet` {
        <<data>>
        +change: SheetChange
        +sheet: Sheet
    }
    class `DndFrame.CharacterChosen` {
        <<data>>
        +pregen: Pregen
    }
    class `DndFrame.CheckCombatEnd` {
        <<data object>>
    }
    class `DndFrame.ChooseFeatureTargets` {
        +activation: Int
        +actor: ActorId
        +feature: Feature.Id
        +picked: List#lt;ActorId#gt;
    }
    class `DndFrame.ChooseReadTargets` {
        +actor: ActorId
        +picked: List#lt;ActorId#gt;
        +scroll: ContentId
    }
    class `DndFrame.ChooseSomethingElse` {
        <<data object>>
    }
    class `DndFrame.ChooseTargets` {
        +actor: ActorId
        +picked: List#lt;ActorId#gt;
        +slot: Spell.Level?
        +spell: Spell.Id
    }
    class `DndFrame.ChoosingGear` {
        <<sealed interface>>
        +step: Int
    }
    class `DndFrame.CompanionsSpend` {
        <<data>>
        +start: RestStart
    }
    class `DndFrame.ConcentrationSave` {
        <<data>>
        +actor: ActorId
        +dc: Dc
        +luck: Luck?
        +lucked(luck: Luck) DndFrame.ConcentrationSave
    }
    class `DndFrame.Dart` {
        <<data>>
        +aimed: DndFrame.Dart.Aimed
        +caster: ActorId
        +spell: Spell.Id
    }
    class `DndFrame.Dart.Aimed` {
        <<sealed interface>>
    }
    class `DndFrame.Dart.Aimed.At` {
        <<data>>
        +target: ActorId
    }
    class `DndFrame.EndTurn` {
        <<data object>>
    }
    class `DndFrame.Equip` {
        <<data>>
        +item: ContentId
        +step: DndFrame.ChoosingGear
    }
    class `DndFrame.Escape` {
        <<data>>
        +actor: ActorId
    }
    class `DndFrame.FinishMove` {
        +actor: ActorId
        +dragged: List#lt;Walk.Dragged#gt;
        +feet: Int
        +path: List#lt;Square#gt;
        +to: Square
    }
    class `DndFrame.FinishRest` {
        <<data>>
        +rest: Rest
        +start: RestStart
    }
    class `DndFrame.FinishTurn` {
        <<data object>>
    }
    class `DndFrame.FleeFrom` {
        <<data>>
        +actor: ActorId
        +from: ActorId
    }
    class `DndFrame.GearAtRest` {
        <<data>>
        +step: Int
    }
    class `DndFrame.GearStep` {
        +gold: Coins
        +items: List#lt;ContentId#gt;
        +step: Int
    }
    class `DndFrame.GearWhileResting` {
        <<data>>
        +start: RestStart
    }
    class `DndFrame.GiveCommand` {
        <<data>>
        +caster: ActorId
        +command: Spell.Resolution.Save.OnFail.Commanded.Command
        +spell: Spell.Id
        +target: ActorId
    }
    class `DndFrame.GiveCondition` {
        <<data>>
        +caster: ActorId
        +condition: Condition
        +spell: Spell.Id
        +target: ActorId
    }
    class `DndFrame.Hinder` {
        <<data>>
        +ability: Ability
        +caster: ActorId
        +source: ActiveEffect.Source
        +target: ActorId
    }
    class `DndFrame.KeepPlace` {
        <<data object>>
    }
    class `DndFrame.KeepTheMiss` {
        <<data>>
        +action: KnownAction.Id
        +attacker: ActorId
        +target: ActorId
    }
    class `DndFrame.Leap` {
        <<data>>
        +action: KnownAction.Id
        +attacker: ActorId
        +from: ActorId
        +leapt: List#lt;ActorId#gt;
        +slot: Spell.Level?
        +type: DamageType?
    }
    class `DndFrame.LeaveShop` {
        <<data object>>
    }
    class `DndFrame.LegendaryMoment` {
        <<data>>
        +after: ActorId
        +luck: Luck?
        +lucked(luck: Luck) DndFrame.LegendaryMoment
    }
    class `DndFrame.LetPass` {
        <<data>>
        +reactor: ActorId
        +trigger: Trigger
    }
    class `DndFrame.Lucked` {
        <<sealed interface>>
        +luck: Luck?
        +lucked(luck: Luck)* DndFrame.Lucked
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
        +shorter: Boolean
        +to: Square
    }
    class `DndFrame.OfferReaction` {
        <<data>>
        +trigger: Trigger.Queued
    }
    class `DndFrame.PassTurn` {
        <<data object>>
    }
    class `DndFrame.PreparePick` {
        <<data>>
        +actor: ActorId
        +reason: DndFrame.PrepareStep.Reason
        +replacing: Spell.Id?
        +spell: Spell.Id
    }
    class `DndFrame.PrepareReplace` {
        <<data>>
        +actor: ActorId
        +replacing: Spell.Id
    }
    class `DndFrame.PrepareStep` {
        <<data>>
        +actor: ActorId
        +reason: DndFrame.PrepareStep.Reason
    }
    class `DndFrame.PrepareStep.Reason` {
        <<enum>>
        Levelled
        LongRest
    }
    class `DndFrame.React` {
        <<data>>
        +reaction: Reaction
        +reactor: ActorId
        +trigger: Trigger
    }
    class `DndFrame.ReadAt` {
        +actor: ActorId
        +picked: List#lt;ActorId#gt;
        +scroll: ContentId
    }
    class `DndFrame.Reroll` {
        <<data>>
        +action: KnownAction.Id
        +added: Int
        +attacker: ActorId
        +kept: D20Face?
        +leapt: List#lt;ActorId#gt;
        +luck: Luck?
        +opportunity: Boolean
        +provokedFrom: Square?
        +slot: Spell.Level?
        +target: ActorId
        +type: DamageType?
        +withoutModifier: Boolean
    }
    class `DndFrame.SavesAgainst` {
        +caster: ActorId
        +luck: Luck?
        +lucked(luck: Luck) DndFrame.SavesAgainst
        +released: List#lt;DndFrame#gt;
        +rolled: Map#lt;DamageType, Int#gt;
        +spell: Spell.Id
        +targets: List#lt;ActorId#gt;
    }
    class `DndFrame.SavesAgainstAction` {
        +actor: ActorId
        +luck: Luck?
        +lucked(luck: Luck) DndFrame.SavesAgainstAction
        +place: Int
        +released: List#lt;DndFrame#gt;
        +rolled: Map#lt;DamageType, Int#gt;
        +targets: List#lt;ActorId#gt;
    }
    class `DndFrame.Sell` {
        <<data>>
        +item: ContentId
        +step: DndFrame.ShopStep
    }
    class `DndFrame.ShopStep` {
        <<data>>
        +shop: Shop
        +step: Int
    }
    class `DndFrame.ShortRestStep` {
        <<data>>
        +start: RestStart
    }
    class `DndFrame.SpendHitDie` {
        <<data>>
        +start: RestStart
    }
    class `DndFrame.StartSheet` {
        <<data>>
        +ready: CharacterClass?
    }
    class `DndFrame.Stay` {
        <<data>>
        +actor: ActorId
    }
    class `DndFrame.Stow` {
        <<data>>
        +item: ContentId
        +step: DndFrame.ChoosingGear
    }
    class `DndFrame.SureDone` {
        <<data>>
        +action: KnownAction.Id.Printed
        +actor: ActorId
        +target: ActorId
    }
    class `DndFrame.SwapInitiative` {
        <<data>>
        +actor: ActorId
        +ally: ActorId
    }
    class `DndFrame.TakeAction` {
        <<data>>
        +actor: ActorId
        +choice: TurnChoice
        +luck: Luck?
        +lucked(luck: Luck) DndFrame.TakeAction
    }
    class `DndFrame.TakeForm` {
        <<data>>
        +chooser: ActorId
        +form: Monster.Id
        +source: ActiveEffect.Source
        +target: ActorId
    }
    class `DndFrame.ThrowWeapon` {
        <<data>>
        +target: ActorId
        +thrower: ActorId
        +weapon: ContentId
    }
    class `DndFrame.TurnEndDamage` {
        <<data>>
        +actor: ActorId
        +source: ActiveEffect.Source
    }
    class `DndFrame.Unattune` {
        <<data>>
        +item: ContentId
        +step: DndFrame.ChoosingGear
    }
    class `DndFrame.UseFeatureOn` {
        +activation: Int
        +actor: ActorId
        +feature: Feature.Id
        +picked: List#lt;ActorId#gt;
    }
    class `DndFrame.UsedUp` {
        <<data>>
        +actor: ActorId
        +item: ContentId
    }
    class `DndPredicate` {
        <<sealed interface>>
    }
    class `DndPredicate.HasGold` {
        <<data>>
        +atLeast: Coins
    }
    class `DndPredicate.HasInspiration` {
        <<data object>>
    }
    class `DndResume` {
        <<sealed interface>>
    }
    class `DndSystem` {
        +DEFINITION: SystemDefinition$
        +applyEffect(effect: DndEffect, state: DndState, dice: Dice) SystemResult#lt;DndEvent, DndFrame, DndResume#gt;
        +applyEvent(state: DndState, event: DndEvent) DndState
        +createRun(setup: RunSetup) DndState
        #decideCheck(asked: DndCheck, state: DndState, dice: Dice) CheckResult#lt;DndEvent, DndFrame, DndResume#gt;
        #decidePolicy(decision: Decision#lt;DndFrame, DndResume#gt;, state: DndState, dice: Dice) Option.Id
        +holds(predicate: DndPredicate, state: DndState) Boolean
        ~isTactical(decision: Decision#lt;DndFrame, DndResume#gt;) Boolean
        +nextDecision(state: DndState) Decision#lt;DndFrame, DndResume#gt;?
        +rests(state: DndState) List#lt;RestOption#lt;DndEffect#gt;#gt;
        +runFrame(frame: DndFrame, state: DndState, dice: Dice) SystemResult#lt;DndEvent, DndFrame, DndResume#gt;
        +sceneActions(state: DndState) List#lt;SceneAction#lt;DndEffect#gt;#gt;
        +sceneEntered(state: DndState) List#lt;DndEvent#gt;
        +stands(frame: DndFrame, state: DndState) Boolean
        +startEncounter(encounter: DndEncounter, options: Encounter.Options, state: DndState, dice: Dice) SystemResult#lt;DndEvent, DndFrame, DndResume#gt;
        +tactical(decision: Decision#lt;DndFrame, DndResume#gt;, state: DndState, dice: Dice) Option.Id?
    }
    class `Draft` {
        <<data>>
        +background: Background?
        +base: AbilityScores?
        +characterClass: CharacterClass?
        +increase: Map#lt;Ability, Int#gt;?
        +name: String?
        +originPicks: Map#lt;String, List#lt;OriginPick#gt;#gt;
        +picks: Map#lt;String, List#lt;Pick#gt;#gt;
        +species: Species?
    }
    class `EdgeRule` {
        <<enum>>
        Opened
        Emboldened
        UnseenInTheDark
        UnseenInvisible
        TargetBlinded
        TargetOpen
        ProneBeside
        PackTactics
        FavouredSpell
        Reckless
        TargetReckless
        Crowded
        LongRange
        Underwater
        ProneAway
        TooHeavy
        GrappledElsewhere
        Hampered
        InHarmfulLight
        Frightened
        TargetInTheDark
        AttackerBlinded
        TargetInvisible
        Dodged
        Sapped
        +estimate(roll: EdgeRule.Roll) Boolean
        +estimate(roll: EdgeRule.Roll)$ Edge
        +exact(roll: EdgeRule.Roll)* Boolean
        +exact(roll: EdgeRule.Roll, plus: Edge)$ Edge
        +favoured(roll: EdgeRule.Roll)$ Boolean
        +gives: Edge
        +hampered(roll: EdgeRule.Roll)$ Boolean
    }
    class `EdgeRule.AttackerBlinded` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.Crowded` {
        +estimate(arg0: EdgeRule.Roll) Boolean
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.Dodged` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.Emboldened` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.FavouredSpell` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.Frightened` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.GrappledElsewhere` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.Hampered` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.InHarmfulLight` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.LongRange` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.Opened` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.PackTactics` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.ProneAway` {
        +estimate(arg0: EdgeRule.Roll) Boolean
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.ProneBeside` {
        +estimate(arg0: EdgeRule.Roll) Boolean
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.Reckless` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.Roll` {
        +action: KnownAction
        +attacker: Actor
        +beside: Boolean
        +crowdedAmong(foes: List#lt;Actor#gt;) Boolean
        +feet: Int
        +likelyBeside: Boolean
        +rulebook: Rulebook
        +state: DndState
        +target: Actor
    }
    class `EdgeRule.Sapped` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.TargetBlinded` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.TargetInTheDark` {
        +estimate(arg0: EdgeRule.Roll) Boolean
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.TargetInvisible` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.TargetOpen` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.TargetReckless` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.TooHeavy` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.Underwater` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.UnseenInTheDark` {
        +estimate(arg0: EdgeRule.Roll) Boolean
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `EdgeRule.UnseenInvisible` {
        +exact(arg0: EdgeRule.Roll) Boolean
    }
    class `FightReads` {
        <<interface>>
        +areaSquares(state: DndState, caster: Actor, spell: Spell.Id, square: Square)* Set#lt;Square#gt;
        +coverAgainst(state: DndState, from: Actor, target: Actor)* Cover
        +feetLeft(state: DndState, actor: Actor)* Int
        +meleeReach(actor: Actor)* Int?
        +of(rulebook: Rulebook)$ FightReads
        +provokedBy(state: DndState, mover: Actor, walk: Walk)* List#lt;ActorId#gt;
        +seenNow(state: DndState)* Set#lt;Square#gt;
        +squaresToMove(state: DndState, actor: Actor)* List#lt;Walk#gt;
    }
    class `FormNumbers` {
        +abilities: AbilityScores
        +classLevel(characterClass: ContentId) Int
        +proficiency: Int
        +scaling(key: ScalingKey) Int?
        +spellSaveDc: Int
    }
    class `GearChoice` {
        ~CARRY_ON: Option$
        ~DONE: Option$
        +answered(answer: Option.Id) DndFrame
        +attuning(item: ContentId)$ Option.Id
        +changes: List#lt;GearChoice.Change#gt;
        +done: Option
        +equipping(item: ContentId)$ Option.Id
        +options: List#lt;Option#gt;
        +step: DndFrame.ChoosingGear
        +stowing(item: ContentId)$ Option.Id
        +unattuning(item: ContentId)$ Option.Id
    }
    class `GearChoice.Change` {
        <<sealed interface>>
        +item: ContentId
        +name: String
        +option: Option
        +takesARest: Boolean
    }
    class `GearChoice.Change.Attune` {
        <<data>>
        +item: ContentId
        +name: String
        +option: Option
        +takesARest: Boolean
    }
    class `GearChoice.Change.Equip` {
        <<data>>
        +item: ContentId
        +name: String
        +option: Option
        +takesARest: Boolean
    }
    class `GearChoice.Change.Stow` {
        <<data>>
        +item: ContentId
        +name: String
        +option: Option
        +takesARest: Boolean
    }
    class `GearChoice.Change.Unattune` {
        <<data>>
        +item: ContentId
        +name: String
        +option: Option
        +takesARest: Boolean
    }
    class `HeroOptions` {
        +choices: List#lt;CharacterClass.Choice#gt;
        +feats: List#lt;Feat#gt;
        +feature(id: Feature.Id) Feature?
        +invocations: List#lt;Invocation#gt;
        +lineages: List#lt;Feature#gt;
        +subclasses: List#lt;Subclass#gt;
        +thenAsked: List#lt;CharacterClass.Choice#gt;
    }
    class `HitOffer` {
        <<data>>
        +DECLINE: Option.Id$
        +answered(answer: Option.Id) DndFrame
        +attacker: ActorId
        +features: List#lt;Feature.Id#gt;
        +hit: DndFrame.ApplyHit
        +offered: List#lt;Offering#lt;HitOffer.Answer#gt;#gt;
        +options: List#lt;Option#gt;
    }
    class `HitOffer.Answer` {
        <<sealed interface>>
    }
    class `HitOffer.Answer.Decline` {
        <<data object>>
    }
    class `HitOffer.Answer.Use` {
        <<data>>
        +feature: Feature.Id
    }
    class `HitPointsChoice` {
        +AVERAGE: Option.Id$
        +ROLL: Option$
        +actor: ActorId
        +answered(answer: Option.Id) DndFrame
        +answered: List#lt;CharacterBuild.Answer#gt;
        +options(average: Int)$ List#lt;Option#gt;
    }
    class `InitiativeSwap` {
        +KEEP: Option$
        +actor: ActorId
        +allies: List#lt;ActorId#gt;
        +answered(answer: Option.Id) DndFrame
        +offered: List#lt;Offering#lt;InitiativeSwap.Place#gt;#gt;
        +options: List#lt;Option#gt;
    }
    class `InitiativeSwap.Place` {
        <<sealed interface>>
    }
    class `InitiativeSwap.Place.Keep` {
        <<data object>>
    }
    class `InitiativeSwap.Place.SwapWith` {
        <<data>>
        +ally: ActorId
    }
    class `Judge` {
        +AN_ITEM: Double$
        +A_USE: Double$
        +BARE_HANDED: Double$
        +CHEAPEST_SLOT: Double$
        +DEAREST_SLOT: Double$
        +DODGED: Double$
        +EXPOSED: Double$
        +FRIENDLY_FIRE: Double$
        +HALF: Double$
        +HARDER_HITTING: Double$
        +KEPT_ANYWAY: Double$
        +MOST_ROUNDS: Double$
        +PLAYER_WEIGHT: Double$
        +QUARTER: Double$
        +RISKIEST: Double$
        +SLOT_PRICE: Double$
        +THROWN_ONE_OF_MORE: Double$
        +THROWN_THE_LAST: Double$
        +attackWorth(actor: Actor, actionId: KnownAction.Id, target: Actor, slot: Spell.Level?) Double
        +dodgeWorth(actor: Actor) Double
        ~friendHurtWorth(friend: Actor, dealt: Double) Double
        ~healWorth(target: Actor, amount: Amount) Double
        ~healWorth(target: Actor, healed: Double) Double
        ~horizon: Double
        ~hurtWorth(target: Actor, dealt: Double) Double
        ~keepUpWorth(target: Actor, kept: Double) Double
        ~meanFoeThreat: Double
        ~rate: Double
        +recklessWorth(actor: Actor, use: TurnChoice.UseFeature) Double
        ~reference(actor: Actor) Double
        ~rulebook: Rulebook
        ~slotPrice: Double
        ~slotsPrice(actor: Actor, spell: Spell, level: Spell.Level?) Double
        ~state: DndState
        ~threat(actor: Actor) Double
        +worth(actor: Actor, choice: TurnChoice) Double?
    }
    class `Kept` {
        <<data>>
        +exhaustion: Boolean
        +hp: Boolean
    }
    class `LevelChoice` {
        +actor: ActorId
        +answered(answer: Option.Id) DndFrame
        +answered: List#lt;CharacterBuild.Answer#gt;
        +choice: CharacterClass.Choice
        +key: String
        +level: Level
        +nth: Int
        +offered: List#lt;Offering#lt;Pick#gt;#gt;
        +options: List#lt;Option#gt;
        +picks: List#lt;Pick#gt;
        +prompt: String
    }
    class `Luck` {
        <<enum>>
        Spent
        Declined
        Imposed
    }
    class `LuckOffer` {
        <<data>>
        +DECLINE: Option$
        +LET_IT_ROLL: Option$
        +SPEND: Option$
        +answered(answer: Option.Id) DndFrame
        +bearer: ActorId
        +left: Int
        +options: List#lt;Option#gt;
        +roll: DndFrame.Lucked
        +test: Passive.Lucky.Test
    }
    class `MakeHero` {
        +answered(answer: Option.Id) DndFrame
        +changes: List#lt;SheetChange#gt;
        +options: List#lt;Option#gt;
        +sheet: Sheet
    }
    class `MasteryPlayed` {
        +events: List#lt;DndEvent#gt;
        +next: List#lt;DndFrame#gt;
    }
    class `MissedAttack` {
        <<data>>
        +KEEP: Option$
        +REROLL: Option$
        +action: KnownAction.Id
        +added: Int
        +answered(answer: Option.Id) DndFrame
        +attacker: ActorId
        +kept: D20Face?
        +leapt: List#lt;ActorId#gt;
        +luck: Luck?
        +offered: List#lt;Offering#lt;MissedAttack.Answer#gt;#gt;
        +opportunity: Boolean
        +options: List#lt;Option#gt;
        +provokedFrom: Square?
        +slot: Spell.Level?
        +target: ActorId
        +type: DamageType?
        +withoutModifier: Boolean
    }
    class `MissedAttack.Answer` {
        <<enum>>
        Reroll
        Keep
    }
    class `MoveTo` {
        +actor: ActorId
        +answered(answer: Option.Id) DndFrame
        +offered: List#lt;Offering#lt;MoveTo.Step#gt;#gt;
        +options: List#lt;Option#gt;
        ~toward(square: Square?) Option.Id
        +walks: List#lt;Walk#gt;
    }
    class `MoveTo.Step` {
        <<sealed interface>>
    }
    class `MoveTo.Step.Stay` {
        <<data object>>
    }
    class `MoveTo.Step.Walking` {
        <<data>>
        +shorter: Boolean
        +walk: Walk
    }
    class `Odds` {
        <<enum>>
        Likely
        EvenOdds
        LongShot
        +of(chance: Double)$ Odds
    }
    class `Offering`~out T~ {
        <<data>>
        +option: Option
        +what: T
    }
    class `OpportunityAttack` {
        +action: KnownAction.Id
        +foe: Actor
    }
    class `Parried` {
        +report: DndEvent.RollReported
        +spent: List#lt;DndEvent#gt;
        +strikesBack: KnownAction.Id.Printed?
    }
    class `PickAhead` {
        +character: CharacterBuild
        +choice: CharacterClass.Choice
        +level: Level
        +nth: Int
        +picks: List#lt;Pick#gt;
    }
    class `PickTargets` {
        +BACK: Option$
        +CAST: Option.Id$
        +actor: ActorId
        +adding(target: ActorId)$ Option.Id
        +answered(answer: Option.Id) DndFrame
        +candidates: List#lt;PickTargets.Candidate#gt;
        +count: Int
        +darts: Boolean
        +offered: List#lt;Offering#lt;PickTargets.Offered#gt;#gt;
        +options: List#lt;Option#gt;
        +picked: List#lt;ActorId#gt;
        +picking: Picking
        +takingBack(target: ActorId)$ Option.Id
    }
    class `PickTargets.Candidate` {
        <<data>>
        +hp: Int
        +id: ActorId
    }
    class `PickTargets.Offered` {
        <<sealed interface>>
    }
    class `PickTargets.Offered.Add` {
        <<data>>
        +aimed: Int
        +candidate: PickTargets.Candidate
    }
    class `PickTargets.Offered.Back` {
        <<data object>>
    }
    class `PickTargets.Offered.Done` {
        <<data object>>
    }
    class `PickTargets.Offered.TakeBack` {
        <<data>>
        +candidate: PickTargets.Candidate
    }
    class `PickedSpell` {
        +ability: Ability
        +picked: Spell.Resolution.Save.OnFail.Picked
        +spell: Spell
    }
    class `Picking` {
        <<sealed interface>>
        +again(actor: ActorId, picked: List#lt;ActorId#gt;)* DndFrame
        +done(actor: ActorId, picked: List#lt;ActorId#gt;)* DndFrame
        +key: String
        +name: String
    }
    class `Picking.OfFeature` {
        <<data>>
        +activation: Int
        +again(actor: ActorId, picked: List#lt;ActorId#gt;) DndFrame
        +done(actor: ActorId, picked: List#lt;ActorId#gt;) DndFrame
        +feature: Feature.Id
        +key: String
        +name: String
    }
    class `Picking.OfScroll` {
        <<data>>
        +again(actor: ActorId, picked: List#lt;ActorId#gt;) DndFrame
        +done(actor: ActorId, picked: List#lt;ActorId#gt;) DndFrame
        +key: String
        +name: String
        +scroll: ContentId
    }
    class `Picking.OfSpell` {
        <<data>>
        +again(actor: ActorId, picked: List#lt;ActorId#gt;) DndFrame
        +done(actor: ActorId, picked: List#lt;ActorId#gt;) DndFrame
        +key: String
        +name: String
        +slot: Spell.Level?
        +spell: Spell.Id
    }
    class `PrepareChoice` {
        <<data>>
        +KEEP: Option$
        +actor: ActorId
        +answered(answer: Option.Id) DndFrame
        ~changeOptions(prepared: List#lt;Spell.Id#gt;)$ List#lt;Option#gt;
        +key: String
        +mode: PrepareChoice.Mode
        +prompt: String
        +replaced(answer: Option.Id)$ Spell.Id?
        ~spellOptions(spells: List#lt;Spell.Id#gt;)$ List#lt;Option#gt;
    }
    class `PrepareChoice.Mode` {
        <<sealed interface>>
    }
    class `PrepareChoice.Mode.Change` {
        <<data object>>
    }
    class `PrepareChoice.Mode.Fill` {
        <<data object>>
    }
    class `PrepareChoice.Mode.Replace` {
        <<data>>
        +replacing: Spell.Id
    }
    class `Reaction` {
        <<sealed interface>>
        +key: String
        +label: String
    }
    class `Reaction.Cast` {
        <<data>>
        +key: String
        +label: String
        +slot: Spell.Level
        +spell: Spell.Id
    }
    class `Reaction.Feature` {
        <<data>>
        +feature: Feature.Id
        +key: String
        +label: String
    }
    class `ReactionOffer` {
        <<data>>
        +DECLINE: Option.Id$
        +answered(answer: Option.Id) DndFrame
        +offered: List#lt;Offering#lt;ReactionOffer.Answer#gt;#gt;
        +options: List#lt;Option#gt;
        +reactions: List#lt;Reaction#gt;
        +reactor: ActorId
        +trigger: Trigger
    }
    class `ReactionOffer.Answer` {
        <<sealed interface>>
    }
    class `ReactionOffer.Answer.Decline` {
        <<data object>>
    }
    class `ReactionOffer.Answer.Take` {
        <<data>>
        +reaction: Reaction
    }
    class `Reckoning` {
        <<enum>>
        Likely
        Free
        Sure
        +counts(action: KnownAction) Boolean
        +counts(activation: Feature.Activation) Boolean
        +counts(spell: Spell) Boolean
    }
    class `RestStanding` {
        <<data>>
        +dice: List#lt;CharacterClass.HitDie#gt;
        +hitDice: RestStanding.Left
        +hp: RestStanding.Left
        +member: ActorId
        +spellSlots: RestStanding.Left
    }
    class `RestStanding.Left` {
        <<data>>
        +left: Int
        +most: Int
    }
    class `RolledCheck` {
        +events: List#lt;Occurrence#lt;DndEvent#gt;#gt;
        +report: DndEvent.RollReported
        +spent: DndEvent.ResourceSpent?
    }
    class `RolledHit` {
        +events: List#lt;Occurrence#lt;DndEvent#gt;#gt;
        +leaps: Boolean
        +parts: List#lt;Map#lt;DamageType, Int#gt;#gt;
        +riders: Int
    }
    class `Rulebook` {
        +armor(item: ContentId) Armor?
        ~armour: Map#lt;ContentId, Armor#gt;
        +background(id: ContentId) Background?
        +backgrounds: List#lt;Background#gt;
        +characterClass(id: CharacterClass.Id) CharacterClass?
        +classes: List#lt;CharacterClass#gt;
        +disease(id: ContentId) Disease?
        ~environment(id: ContentId) Environment
        +everyBackground: List#lt;Background#gt;
        +everyClass: List#lt;CharacterClass#gt;
        +everySpecies: List#lt;Species#gt;
        +feature(id: Feature.Id) Feature?
        ~firstFocus(kind: Item.Focus) ContentId?
        +heroOptions: HeroOptions
        +isGear(item: ContentId) Boolean
        +item(item: ContentId) Item?
        ~listed(item: ContentId) Boolean
        ~makesHeroes: Boolean
        +monster(monster: Monster.Id) Monster?
        +of(pregens: List#lt;Pregen#gt;, armour: Map#lt;ContentId, Armor#gt;, weapons: Map#lt;ContentId, Weapon#gt;, shields: Map#lt;ContentId, Shield#gt;, monsters: Map#lt;Monster.Id, Monster#gt;, items: Map#lt;ContentId, Item#gt;, classes: List#lt;CharacterClass#gt;, species: List#lt;Species#gt;, backgrounds: List#lt;Background#gt;, everyClass: List#lt;CharacterClass#gt;, everySpecies: List#lt;Species#gt;, everyBackground: List#lt;Background#gt;, featureChecks: Map#lt;ContentId, FeatureCheck#gt;, unlisted: Set#lt;ContentId#gt;, environments: Map#lt;ContentId, Environment#gt;, diseases: Map#lt;ContentId, Disease#gt;)$ Rulebook.Result
        +pregens: List#lt;Pregen#gt;
        ~rolled(check: DndCheck) DndCheck.Rolled
        ~scrollSpell(spell: Spell.Id) Spell?
        +sensesOf(actor: Actor) Senses
        +shield(item: ContentId) Shield?
        ~shields: Map#lt;ContentId, Shield#gt;
        +species(id: ContentId) Species?
        +species: List#lt;Species#gt;
        +statBlocks: Map#lt;Monster.Id, Monster#gt;
        ~toolFor(check: DndCheck) ContentId?
        +weapon(item: ContentId) Weapon?
        ~weapons: Map#lt;ContentId, Weapon#gt;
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
    class `RulesFightReads` {
        +areaSquares(state: DndState, caster: Actor, spell: Spell.Id, square: Square) Set#lt;Square#gt;
        +coverAgainst(state: DndState, from: Actor, target: Actor) Cover
        +feetLeft(state: DndState, actor: Actor) Int
        +meleeReach(actor: Actor) Int?
        +provokedBy(state: DndState, mover: Actor, walk: Walk) List#lt;ActorId#gt;
        +seenNow(state: DndState) Set#lt;Square#gt;
        +squaresToMove(state: DndState, actor: Actor) List#lt;Walk#gt;
    }
    class `SavageDamage` {
        <<object>>
        +estimate(amount: Amount, numbers: Numbers, times: Int) Double
        +exact(roll: Function0#lt;Int#gt;) Int
        +strikes(attacker: Actor, action: KnownAction.Id) Boolean
        +used: Actor.TurnMark
    }
    class `SavedDamage` {
        <<enum>>
        None
        Half
        +kept(rolled: Int)* Int
        +keptOnAverage(average: Double)* Double
    }
    class `SavedDamage.Half` {
        +kept(arg0: Int) Int
        +keptOnAverage(arg0: Double) Double
    }
    class `SavedDamage.None` {
        +kept(arg0: Int) Int
        +keptOnAverage(arg0: Double) Double
    }
    class `SavingThrow` {
        +events: List#lt;DndEvent#gt;
        +rolled: DndEvent.RollReported?
        +saved: Boolean
        +spent: DndEvent.ResourceSpent?
    }
    class `Sheet` {
        ~answers: List#lt;CharacterBuild.Answer#gt;
        +at: Sheet.Section
        +background: Background
        +base: AbilityScores
        +characterClass: CharacterClass
        ~draft() Draft
        +increase: Map#lt;Ability, Int#gt;
        ~lookingAt(section: Sheet.Section) Sheet
        +method: ScoreMethod
        +name: String?
        +offers: Map#lt;String, List#lt;Pick#gt;#gt;
        +originOffers: Map#lt;String, List#lt;OriginPick#gt;#gt;
        +originOwners: Map#lt;String, ContentId#gt;
        +originPicks: Map#lt;String, List#lt;OriginPick#gt;#gt;
        +picks: Map#lt;String, List#lt;Pick#gt;#gt;
        +species: Species
    }
    class `Sheet.Section` {
        <<enum>>
        Species
        Class
        Background
        Abilities
        Skills
        Name
        Review
        +label: String
        +next: Sheet.Section?
    }
    class `SheetChange` {
        <<sealed interface>>
        +option: Option
    }
    class `SheetChange.Accept` {
        <<data object>>
        +option: Option
    }
    class `SheetChange.ChooseBackground` {
        <<data>>
        +background: Background
        +option: Option
    }
    class `SheetChange.ChooseClass` {
        <<data>>
        +characterClass: CharacterClass
        +option: Option
    }
    class `SheetChange.ChooseIncrease` {
        <<data>>
        +increase: Map#lt;Ability, Int#gt;
        +option: Option
    }
    class `SheetChange.ChooseMethod` {
        <<data>>
        +method: ScoreMethod
        +option: Option
    }
    class `SheetChange.ChooseOriginPicks` {
        <<data>>
        +option: Option
        +picks: List#lt;OriginPick#gt;
        +slot: String
    }
    class `SheetChange.ChoosePicks` {
        <<data>>
        +option: Option
        +picks: List#lt;Pick#gt;
        +slot: String
    }
    class `SheetChange.ChooseScores` {
        <<data>>
        +option: Option
        +scores: AbilityScores
    }
    class `SheetChange.ChooseSpecies` {
        <<data>>
        +option: Option
        +species: Species
    }
    class `SheetChange.Look` {
        <<data>>
        +option: Option
        +section: Sheet.Section
    }
    class `SheetChange.Name` {
        <<data>>
        +PREFIX: String$
        +TYPED: TextAnswer$
        +name: String
        +option: Option
    }
    class `SheetChange.Next` {
        <<data>>
        +option: Option
        +section: Sheet.Section
    }
    class `ShopChoice` {
        +LEAVE: Option$
        +answered(answer: Option.Id) DndFrame
        +buys: List#lt;ShopChoice.Offer#gt;
        +offered: List#lt;Offering#lt;ShopChoice.Trade#gt;#gt;
        +options: List#lt;Option#gt;
        +sells: List#lt;ShopChoice.Offer#gt;
        +step: DndFrame.ShopStep
    }
    class `ShopChoice.Offer` {
        <<data>>
        +item: ContentId
        +name: String
        +price: Coins
    }
    class `ShopChoice.Trade` {
        <<sealed interface>>
    }
    class `ShopChoice.Trade.Buy` {
        <<data>>
        +offer: ShopChoice.Offer
    }
    class `ShopChoice.Trade.Leave` {
        <<data object>>
    }
    class `ShopChoice.Trade.Sell` {
        <<data>>
        +offer: ShopChoice.Offer
    }
    class `ShortRestChoice` {
        <<data>>
        +CHANGE_GEAR: Option$
        +FINISH: Option$
        +SPEND: Option.Id$
        +answered(answer: Option.Id) DndFrame
        +die: CharacterClass.HitDie?
        +gear: Boolean
        +offered: List#lt;Offering#lt;ShortRestChoice.Next#gt;#gt;
        +options: List#lt;Option#gt;
        +start: RestStart
    }
    class `ShortRestChoice.Next` {
        <<sealed interface>>
    }
    class `ShortRestChoice.Next.ChangeGear` {
        <<data object>>
    }
    class `ShortRestChoice.Next.Finish` {
        <<data object>>
    }
    class `ShortRestChoice.Next.Spend` {
        <<data>>
        +die: CharacterClass.HitDie
    }
    class `Stakes` {
        <<sealed interface>>
    }
    class `Stakes.Damage` {
        +failure: Map#lt;DamageType, Int#gt;
        +success: Map#lt;DamageType, Int#gt;
    }
    class `Stakes.Harmless` {
        <<data object>>
    }
    class `Stakes.Lasting` {
        <<data object>>
    }
    class `Stride` {
        <<data>>
        +half() Stride
        +most: Int
        +swim: Int?
        +walk: Int
    }
    class `Struck` {
        +events: List#lt;Occurrence#lt;DndEvent#gt;#gt;
        +leaps: Boolean
    }
    class `Toward` {
        <<data>>
        +foe: Actor
        +reach: Int
    }
    class `Trigger` {
        <<sealed interface>>
        +letPass: String
        +source: ActorId?
    }
    class `Trigger.DamageRolled` {
        <<data>>
        +bearer: ActorId
        +hit: DndFrame.ApplyHit
        +letPass: String
        +parts: List#lt;Trigger.DamageRolled.Part#gt;
        +source: ActorId
    }
    class `Trigger.DamageRolled.Part` {
        <<data>>
        +amount: Int
        +type: DamageType
    }
    class `Trigger.Damaged` {
        <<data>>
        +amount: Int
        +bearer: ActorId
        +letPass: String
        +source: ActorId
    }
    class `Trigger.Hit` {
        <<data>>
        +armorClass: Int
        +hit: DndFrame.ApplyHit
        +letPass: String
        +source: ActorId
        +total: Int
    }
    class `Trigger.Queued` {
        <<sealed interface>>
    }
    class `Trigger.Targeted` {
        <<data>>
        +letPass: String
        +source: ActorId
        +spell: Spell.Id
        +target: ActorId
    }
    class `TurnChoice` {
        <<sealed interface>>
        +option: Option
    }
    class `TurnChoice.BreakFree` {
        <<data>>
        +caster: ActorId
        +dc: Dc
        +option: Option
        +skill: Skill
        +source: ActiveEffect.Source
    }
    class `TurnChoice.Cast` {
        <<data>>
        +aim: TurnChoice.Cast.Aim
        +free: Boolean
        +key: String
        +option: Option
        +slot: Spell.Level?
        +spell: Spell.Id
    }
    class `TurnChoice.Cast.Aim` {
        <<sealed interface>>
        +id: String
        +words: String
    }
    class `TurnChoice.Cast.Aim.Area` {
        <<data object>>
        +id: String
        +words: String
    }
    class `TurnChoice.Cast.Aim.At` {
        <<data>>
        +id: String
        +looks: TurnChoice.Use.Looks
        +target: ActorId
        +words: String
    }
    class `TurnChoice.Cast.Aim.Choose` {
        <<data>>
        +id: String
        +targets: Spell.Targets
        +words: String
    }
    class `TurnChoice.Cast.Aim.LowestHitPoints` {
        <<data object>>
        +id: String
        +words: String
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
    class `TurnChoice.Door` {
        <<data>>
        +how: TurnChoice.Door.How
        +option: Option
        +thing: MapObject.Id
    }
    class `TurnChoice.Door.How` {
        <<enum>>
        Open
        Close
        Force
        +id: String
    }
    class `TurnChoice.Douse` {
        <<data object>>
        +option: Option
    }
    class `TurnChoice.Drink` {
        <<data>>
        +drinker: ActorId
        +name: String
        +option: Option
        +potion: ContentId
    }
    class `TurnChoice.Escape` {
        <<data>>
        +dc: Dc
        +grappler: ActorId
        +option: Option
        +present: Boolean
        +source: ActiveEffect.Source
    }
    class `TurnChoice.Extend` {
        <<data>>
        +activation: Int
        +feature: Feature.Id
        +name: String
        +option: Option
        +user: ActorId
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
    class `TurnChoice.LightUp` {
        <<data>>
        +glow: Glow.Shining
        +item: ContentId
        +name: String
        +of(item: ContentId, rulebook: Rulebook)$ TurnChoice.LightUp?
        +option: Option
    }
    class `TurnChoice.Move` {
        <<data>>
        +feetLeft: Int
        +option: Option
    }
    class `TurnChoice.MoveMark` {
        <<data>>
        +looks: TurnChoice.Use.Looks
        +option: Option
        +spell: Spell.Id
        +target: ActorId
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
    class `TurnChoice.Read` {
        <<data>>
        +aim: TurnChoice.Cast.Aim
        +copy: Int
        +name: String
        +option: Option
        +scroll: ContentId
    }
    class `TurnChoice.Search` {
        <<data object>>
        +option: Option
    }
    class `TurnChoice.Shake` {
        <<data>>
        +ally: ActorId
        +option: Option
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
    class `TurnChoice.Smash` {
        <<data>>
        +action: KnownAction.Id
        +option: Option
        +thing: MapObject.Id
    }
    class `TurnChoice.Spending` {
        <<enum>>
        Action
        BonusAction
        ~id(tactic: Tactic) Option.Id
        ~label(tactic: Tactic, what: String) String
        +part: Actor.Budget.Part
        ~word(tactic: Tactic) String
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
    class `TurnChoice.Study` {
        <<data>>
        +foe: ActorId
        +option: Option
        +skill: Skill
    }
    class `TurnChoice.Use` {
        <<data>>
        +action: KnownAction.Id
        +looks: TurnChoice.Use.Looks
        +option: Option
        +slot: Spell.Level?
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
    class `TurnChoice.UseFeature` {
        <<data>>
        +activation: Int
        +aim: TurnChoice.UseFeature.Aim
        +feature: Feature.Id
        +name: String
        +option: Option
        +user: ActorId
    }
    class `TurnChoice.UseFeature.Aim` {
        <<sealed interface>>
    }
    class `TurnChoice.UseFeature.Aim.At` {
        <<data>>
        +id: ActorId
        +looks: TurnChoice.Use.Looks
    }
    class `TurnChoice.UseFeature.Aim.Choose` {
        <<data>>
        +count: Int
    }
    class `TurnChoice.UseFeature.Aim.Itself` {
        <<data object>>
    }
    class `TurnChoice.UseItem` {
        <<data>>
        +aim: TurnChoice.Cast.Aim.At
        +item: ContentId
        +name: String
        +option: Option
        +user: ActorId
    }
    class `TurnCost` {
        <<sealed interface>>
        +paidAround(payer: ActorId, state: DndState, done: SystemResult#lt;DndEvent, DndFrame, DndResume#gt;) SystemResult#lt;DndEvent, DndFrame, DndResume#gt;
    }
    class `TurnCost.Free` {
        <<data object>>
    }
    class `TurnCost.Movement` {
        <<data>>
        +feet: Int
    }
    class `TurnCost.Part` {
        <<data>>
        +part: Actor.Budget.Part
    }
    class `TurnOf` {
        +actor: ActorId
        +answered(answer: Option.Id) DndFrame
        +choices: List#lt;TurnChoice#gt;
    }
    class `Walk` {
        +dragged: List#lt;Walk.Dragged#gt;
        +pathFrom(start: Square) List#lt;Square#gt;
        +reach: Terrain.Reach
        +shorter: Walk?
    }
    class `Walk.Dragged` {
        <<data>>
        +actor: ActorId
        +to: Square
    }
    class `Walked`~out C, out P~ {
        <<sealed interface>>
    }
    class `Walked.Ahead`~out C, out P~ {
        +character: CharacterBuild
        +choice: C
        +nth: Int
        +picks: List#lt;P#gt;
    }
    class `Walked.Through` {
        +taken: Int
    }
    `AimArea.Aimed` <|.. `AimArea.Aimed.At`
    `AimArea.Aimed` <|.. `AimArea.Aimed.Back`
    `AttackAim` <|.. `AttackAim.Among`
    `AttackAim` <|.. `AttackAim.At`
    `AttackAim` <|.. `AttackAim.Lost`
    `AttackAim` <|.. `AttackAim.Unmade`
    `ChooseCharacter.Way` <|.. `ChooseCharacter.Way.Build`
    `ChooseCharacter.Way` <|.. `ChooseCharacter.Way.OfPregen`
    `ChooseCharacter.Way` <|.. `ChooseCharacter.Way.Ready`
    `DndEffect.SceneDamage.Hits` <|.. `DndEffect.SceneDamage.Hits.Fixed`
    `DndEffect.SceneDamage.Hits` <|.. `DndEffect.SceneDamage.Hits.Rolled`
    `DndEffect` <|.. `DndEffect.Approval`
    `DndEffect` <|.. `DndEffect.AwardXp`
    `DndEffect` <|.. `DndEffect.CastBetween`
    `DndEffect` <|.. `DndEffect.ChangeGear`
    `DndEffect` <|.. `DndEffect.Contagion`
    `DndEffect` <|.. `DndEffect.Douse`
    `DndEffect` <|.. `DndEffect.Drink`
    `DndEffect` <|.. `DndEffect.Environment`
    `DndEffect` <|.. `DndEffect.GrantInspiration`
    `DndEffect` <|.. `DndEffect.GrantOption`
    `DndEffect` <|.. `DndEffect.LevelUp`
    `DndEffect` <|.. `DndEffect.LongRest`
    `DndEffect` <|.. `DndEffect.Rejoin`
    `DndEffect` <|.. `DndEffect.SceneDamage`
    `DndEffect` <|.. `DndEffect.SetApart`
    `DndEffect` <|.. `DndEffect.ShortRest`
    `DndEffect` <|.. `DndEffect.SpendGold`
    `DndEffect` <|.. `DndEffect.StoryCondition`
    `DndEffect` <|.. `DndEffect.Surprise`
    `DndEffect` <|.. `DndEffect.Treasure`
    `DndEffect` <|.. `DndEffect.VisitShop`
    `DndFrame.ChoosingGear` <|.. `DndFrame.GearAtRest`
    `DndFrame.ChoosingGear` <|.. `DndFrame.GearStep`
    `DndFrame.Dart.Aimed` <|.. `DndFrame.Dart.Aimed.At`
    `DndFrame.Lucked` <|.. `DndFrame.AttackRoll`
    `DndFrame.Lucked` <|.. `DndFrame.Burst`
    `DndFrame.Lucked` <|.. `DndFrame.ConcentrationSave`
    `DndFrame.Lucked` <|.. `DndFrame.LegendaryMoment`
    `DndFrame.Lucked` <|.. `DndFrame.SavesAgainstAction`
    `DndFrame.Lucked` <|.. `DndFrame.SavesAgainst`
    `DndFrame.Lucked` <|.. `DndFrame.TakeAction`
    `DndFrame` <|.. `DndFrame.AdvanceParty`
    `DndFrame` <|.. `DndFrame.AfterAction`
    `DndFrame` <|.. `DndFrame.AimingArea`
    `DndFrame` <|.. `DndFrame.ApplyHit`
    `DndFrame` <|.. `DndFrame.ApplyMiss`
    `DndFrame` <|.. `DndFrame.Attune`
    `DndFrame` <|.. `DndFrame.BuildStep`
    `DndFrame` <|.. `DndFrame.Buy`
    `DndFrame` <|.. `DndFrame.CarryOn`
    `DndFrame` <|.. `DndFrame.CastAt`
    `DndFrame` <|.. `DndFrame.CastBetween`
    `DndFrame` <|.. `DndFrame.CastInArea`
    `DndFrame` <|.. `DndFrame.ChangeSheet`
    `DndFrame` <|.. `DndFrame.CharacterChosen`
    `DndFrame` <|.. `DndFrame.CheckCombatEnd`
    `DndFrame` <|.. `DndFrame.ChooseFeatureTargets`
    `DndFrame` <|.. `DndFrame.ChooseReadTargets`
    `DndFrame` <|.. `DndFrame.ChooseSomethingElse`
    `DndFrame` <|.. `DndFrame.ChooseTargets`
    `DndFrame` <|.. `DndFrame.ChoosingGear`
    `DndFrame` <|.. `DndFrame.CompanionsSpend`
    `DndFrame` <|.. `DndFrame.Dart`
    `DndFrame` <|.. `DndFrame.EndTurn`
    `DndFrame` <|.. `DndFrame.Equip`
    `DndFrame` <|.. `DndFrame.Escape`
    `DndFrame` <|.. `DndFrame.FinishMove`
    `DndFrame` <|.. `DndFrame.FinishRest`
    `DndFrame` <|.. `DndFrame.FinishTurn`
    `DndFrame` <|.. `DndFrame.FleeFrom`
    `DndFrame` <|.. `DndFrame.GearWhileResting`
    `DndFrame` <|.. `DndFrame.GiveCommand`
    `DndFrame` <|.. `DndFrame.GiveCondition`
    `DndFrame` <|.. `DndFrame.Hinder`
    `DndFrame` <|.. `DndFrame.KeepPlace`
    `DndFrame` <|.. `DndFrame.KeepTheMiss`
    `DndFrame` <|.. `DndFrame.Leap`
    `DndFrame` <|.. `DndFrame.LeaveShop`
    `DndFrame` <|.. `DndFrame.LetPass`
    `DndFrame` <|.. `DndFrame.Lucked`
    `DndFrame` <|.. `DndFrame.MasteryHit`
    `DndFrame` <|.. `DndFrame.MasteryMiss`
    `DndFrame` <|.. `DndFrame.Move`
    `DndFrame` <|.. `DndFrame.OfferReaction`
    `DndFrame` <|.. `DndFrame.PassTurn`
    `DndFrame` <|.. `DndFrame.PreparePick`
    `DndFrame` <|.. `DndFrame.PrepareReplace`
    `DndFrame` <|.. `DndFrame.PrepareStep`
    `DndFrame` <|.. `DndFrame.React`
    `DndFrame` <|.. `DndFrame.ReadAt`
    `DndFrame` <|.. `DndFrame.Reroll`
    `DndFrame` <|.. `DndFrame.Sell`
    `DndFrame` <|.. `DndFrame.ShopStep`
    `DndFrame` <|.. `DndFrame.ShortRestStep`
    `DndFrame` <|.. `DndFrame.SpendHitDie`
    `DndFrame` <|.. `DndFrame.StartSheet`
    `DndFrame` <|.. `DndFrame.Stay`
    `DndFrame` <|.. `DndFrame.Stow`
    `DndFrame` <|.. `DndFrame.SureDone`
    `DndFrame` <|.. `DndFrame.SwapInitiative`
    `DndFrame` <|.. `DndFrame.TakeForm`
    `DndFrame` <|.. `DndFrame.ThrowWeapon`
    `DndFrame` <|.. `DndFrame.TurnEndDamage`
    `DndFrame` <|.. `DndFrame.Unattune`
    `DndFrame` <|.. `DndFrame.UseFeatureOn`
    `DndFrame` <|.. `DndFrame.UsedUp`
    `DndPredicate` <|.. `DndPredicate.HasGold`
    `DndPredicate` <|.. `DndPredicate.HasInspiration`
    `DndResume` <|.. `AimArea`
    `DndResume` <|.. `CastOn`
    `DndResume` <|.. `ChooseCharacter`
    `DndResume` <|.. `ChooseCommand`
    `DndResume` <|.. `ChooseCondition`
    `DndResume` <|.. `ChooseForm`
    `DndResume` <|.. `ChooseHindrance`
    `DndResume` <|.. `ChooseLeap`
    `DndResume` <|.. `ChooseOrbType`
    `DndResume` <|.. `ChooseRetarget`
    `DndResume` <|.. `GearChoice`
    `DndResume` <|.. `HitOffer`
    `DndResume` <|.. `HitPointsChoice`
    `DndResume` <|.. `InitiativeSwap`
    `DndResume` <|.. `LevelChoice`
    `DndResume` <|.. `LuckOffer`
    `DndResume` <|.. `MakeHero`
    `DndResume` <|.. `MissedAttack`
    `DndResume` <|.. `MoveTo`
    `DndResume` <|.. `PickTargets`
    `DndResume` <|.. `PrepareChoice`
    `DndResume` <|.. `ReactionOffer`
    `DndResume` <|.. `ShopChoice`
    `DndResume` <|.. `ShortRestChoice`
    `DndResume` <|.. `TurnOf`
    `EdgeRule` <|-- `EdgeRule.AttackerBlinded`
    `EdgeRule` <|-- `EdgeRule.Crowded`
    `EdgeRule` <|-- `EdgeRule.Dodged`
    `EdgeRule` <|-- `EdgeRule.Emboldened`
    `EdgeRule` <|-- `EdgeRule.FavouredSpell`
    `EdgeRule` <|-- `EdgeRule.Frightened`
    `EdgeRule` <|-- `EdgeRule.GrappledElsewhere`
    `EdgeRule` <|-- `EdgeRule.Hampered`
    `EdgeRule` <|-- `EdgeRule.InHarmfulLight`
    `EdgeRule` <|-- `EdgeRule.LongRange`
    `EdgeRule` <|-- `EdgeRule.Opened`
    `EdgeRule` <|-- `EdgeRule.PackTactics`
    `EdgeRule` <|-- `EdgeRule.ProneAway`
    `EdgeRule` <|-- `EdgeRule.ProneBeside`
    `EdgeRule` <|-- `EdgeRule.Reckless`
    `EdgeRule` <|-- `EdgeRule.Sapped`
    `EdgeRule` <|-- `EdgeRule.TargetBlinded`
    `EdgeRule` <|-- `EdgeRule.TargetInTheDark`
    `EdgeRule` <|-- `EdgeRule.TargetInvisible`
    `EdgeRule` <|-- `EdgeRule.TargetOpen`
    `EdgeRule` <|-- `EdgeRule.TargetReckless`
    `EdgeRule` <|-- `EdgeRule.TooHeavy`
    `EdgeRule` <|-- `EdgeRule.Underwater`
    `EdgeRule` <|-- `EdgeRule.UnseenInTheDark`
    `EdgeRule` <|-- `EdgeRule.UnseenInvisible`
    `FightReads` <|.. `RulesFightReads`
    `GameSystem` <|-- `DndSystem` : GameSystem#lt;DndState, DndCheck, DndEncounter, DndFrame, DndEffect, DndPredicate, DndEvent, DndResume#gt;
    `GearChoice.Change` <|.. `GearChoice.Change.Attune`
    `GearChoice.Change` <|.. `GearChoice.Change.Equip`
    `GearChoice.Change` <|.. `GearChoice.Change.Stow`
    `GearChoice.Change` <|.. `GearChoice.Change.Unattune`
    `HitOffer.Answer` <|.. `HitOffer.Answer.Decline`
    `HitOffer.Answer` <|.. `HitOffer.Answer.Use`
    `InitiativeSwap.Place` <|.. `InitiativeSwap.Place.Keep`
    `InitiativeSwap.Place` <|.. `InitiativeSwap.Place.SwapWith`
    `MoveTo.Step` <|.. `MoveTo.Step.Stay`
    `MoveTo.Step` <|.. `MoveTo.Step.Walking`
    `Numbers` <|.. `FormNumbers`
    `PickTargets.Offered` <|.. `PickTargets.Offered.Add`
    `PickTargets.Offered` <|.. `PickTargets.Offered.Back`
    `PickTargets.Offered` <|.. `PickTargets.Offered.Done`
    `PickTargets.Offered` <|.. `PickTargets.Offered.TakeBack`
    `Picking` <|.. `Picking.OfFeature`
    `Picking` <|.. `Picking.OfScroll`
    `Picking` <|.. `Picking.OfSpell`
    `PrepareChoice.Mode` <|.. `PrepareChoice.Mode.Change`
    `PrepareChoice.Mode` <|.. `PrepareChoice.Mode.Fill`
    `PrepareChoice.Mode` <|.. `PrepareChoice.Mode.Replace`
    `ReactionOffer.Answer` <|.. `ReactionOffer.Answer.Decline`
    `ReactionOffer.Answer` <|.. `ReactionOffer.Answer.Take`
    `Reaction` <|.. `Reaction.Cast`
    `Reaction` <|.. `Reaction.Feature`
    `Resume` <|.. `DndResume` : Resume#lt;DndFrame#gt;
    `Rulebook.Finding` <|.. `Rulebook.Finding.NoPregen`
    `Rulebook.Finding` <|.. `Rulebook.Finding.PregenTwice`
    `Rulebook.Result` <|.. `Rulebook.Result.Built`
    `Rulebook.Result` <|.. `Rulebook.Result.Refused`
    `SavedDamage` <|-- `SavedDamage.Half`
    `SavedDamage` <|-- `SavedDamage.None`
    `SensesOf` <|.. `Rulebook`
    `SheetChange` <|.. `SheetChange.Accept`
    `SheetChange` <|.. `SheetChange.ChooseBackground`
    `SheetChange` <|.. `SheetChange.ChooseClass`
    `SheetChange` <|.. `SheetChange.ChooseIncrease`
    `SheetChange` <|.. `SheetChange.ChooseMethod`
    `SheetChange` <|.. `SheetChange.ChooseOriginPicks`
    `SheetChange` <|.. `SheetChange.ChoosePicks`
    `SheetChange` <|.. `SheetChange.ChooseScores`
    `SheetChange` <|.. `SheetChange.ChooseSpecies`
    `SheetChange` <|.. `SheetChange.Look`
    `SheetChange` <|.. `SheetChange.Name`
    `SheetChange` <|.. `SheetChange.Next`
    `ShopChoice.Trade` <|.. `ShopChoice.Trade.Buy`
    `ShopChoice.Trade` <|.. `ShopChoice.Trade.Leave`
    `ShopChoice.Trade` <|.. `ShopChoice.Trade.Sell`
    `ShortRestChoice.Next` <|.. `ShortRestChoice.Next.ChangeGear`
    `ShortRestChoice.Next` <|.. `ShortRestChoice.Next.Finish`
    `ShortRestChoice.Next` <|.. `ShortRestChoice.Next.Spend`
    `Stakes` <|.. `Stakes.Damage`
    `Stakes` <|.. `Stakes.Harmless`
    `Stakes` <|.. `Stakes.Lasting`
    `SystemEffect` <|.. `DndEffect`
    `SystemFrame` <|.. `DndFrame`
    `SystemPredicate` <|.. `DndPredicate`
    `Trigger.Queued` <|.. `Trigger.DamageRolled`
    `Trigger.Queued` <|.. `Trigger.Damaged`
    `Trigger.Queued` <|.. `Trigger.Targeted`
    `Trigger` <|.. `Trigger.Hit`
    `Trigger` <|.. `Trigger.Queued`
    `TurnChoice.Cast.Aim` <|.. `TurnChoice.Cast.Aim.Area`
    `TurnChoice.Cast.Aim` <|.. `TurnChoice.Cast.Aim.At`
    `TurnChoice.Cast.Aim` <|.. `TurnChoice.Cast.Aim.Choose`
    `TurnChoice.Cast.Aim` <|.. `TurnChoice.Cast.Aim.LowestHitPoints`
    `TurnChoice.Use.Looks` <|.. `TurnChoice.Use.Looks.HitPoints`
    `TurnChoice.Use.Looks` <|.. `TurnChoice.Use.Looks.Hurt`
    `TurnChoice.UseFeature.Aim` <|.. `TurnChoice.UseFeature.Aim.At`
    `TurnChoice.UseFeature.Aim` <|.. `TurnChoice.UseFeature.Aim.Choose`
    `TurnChoice.UseFeature.Aim` <|.. `TurnChoice.UseFeature.Aim.Itself`
    `TurnChoice` <|.. `TurnChoice.BreakFree`
    `TurnChoice` <|.. `TurnChoice.Cast`
    `TurnChoice` <|.. `TurnChoice.Dash`
    `TurnChoice` <|.. `TurnChoice.DeathSave`
    `TurnChoice` <|.. `TurnChoice.Disengage`
    `TurnChoice` <|.. `TurnChoice.Dodge`
    `TurnChoice` <|.. `TurnChoice.Door`
    `TurnChoice` <|.. `TurnChoice.Douse`
    `TurnChoice` <|.. `TurnChoice.Drink`
    `TurnChoice` <|.. `TurnChoice.Escape`
    `TurnChoice` <|.. `TurnChoice.Extend`
    `TurnChoice` <|.. `TurnChoice.Flee`
    `TurnChoice` <|.. `TurnChoice.Grapple`
    `TurnChoice` <|.. `TurnChoice.HelpAttack`
    `TurnChoice` <|.. `TurnChoice.HelpCheck`
    `TurnChoice` <|.. `TurnChoice.Hide`
    `TurnChoice` <|.. `TurnChoice.LightUp`
    `TurnChoice` <|.. `TurnChoice.MoveMark`
    `TurnChoice` <|.. `TurnChoice.Move`
    `TurnChoice` <|.. `TurnChoice.OffHand`
    `TurnChoice` <|.. `TurnChoice.Pass`
    `TurnChoice` <|.. `TurnChoice.PickUp`
    `TurnChoice` <|.. `TurnChoice.Read`
    `TurnChoice` <|.. `TurnChoice.Search`
    `TurnChoice` <|.. `TurnChoice.Shake`
    `TurnChoice` <|.. `TurnChoice.Shove`
    `TurnChoice` <|.. `TurnChoice.Smash`
    `TurnChoice` <|.. `TurnChoice.Stabilise`
    `TurnChoice` <|.. `TurnChoice.StandUp`
    `TurnChoice` <|.. `TurnChoice.Study`
    `TurnChoice` <|.. `TurnChoice.UseFeature`
    `TurnChoice` <|.. `TurnChoice.UseItem`
    `TurnChoice` <|.. `TurnChoice.Use`
    `TurnCost` <|.. `TurnCost.Free`
    `TurnCost` <|.. `TurnCost.Movement`
    `TurnCost` <|.. `TurnCost.Part`
    `Walked` <|.. `Walked.Ahead` : Walked#lt;C, P#gt;
    `Walked` <|.. `Walked.Through` : Walked#lt;Nothing, Nothing#gt;
    `AimArea.Aimed.At` --> `AimArea.Aim` : aim
    `AimArea` *-- `AimArea.Aim` : squares
    `AimArea` *-- `AimArea.Aimed` : offered
    `AimArea` --> `Offering` : offered
    `AttackAimed` --> `EdgeRule.Roll` : roll
    `AttackRolled` --> `D20Test.Again` : held
    `CastBetweenFights` --> `DndEffect.CastBetween` : effect
    `ChooseCharacter` *-- `ChooseCharacter.Way` : offered
    `ChooseCharacter` --> `Offering` : offered
    `ChooseCommand` --> `Offering` : offered
    `ChooseCondition` --> `Offering` : offered
    `ChooseForm` --> `Offering` : offered
    `ChooseHindrance` --> `Offering` : offered
    `ChooseLeap` --> `Offering` : offered
    `ChooseOrbType` --> `Offering` : offered
    `ChooseRetarget` --> `Offering` : offered
    `DndEffect.ChangeGear` --> `GearChoice.Change` : change
    `DndEffect.Contagion` *-- `DndEffect.Contagion.Who` : who
    `DndEffect.SceneDamage` *-- `DndEffect.SceneDamage.Hits` : hits
    `DndEffect.SceneDamage` *-- `DndEffect.SceneDamage.Save` : save
    `DndEffect.SceneDamage` *-- `DndEffect.SceneDamage.Whom` : whom
    `DndEffect.StoryCondition` --> `DndEffect.Contagion.Who` : who
    `DndFrame.AttackRoll` --> `Luck` : luck
    `DndFrame.Attune` --> `DndFrame.ChoosingGear` : step
    `DndFrame.BuildStep` *-- `DndFrame.BuildStep.HitPointsPick` : hitPoints
    `DndFrame.Burst` --> `DndFrame` : released
    `DndFrame.Burst` --> `Luck` : luck
    `DndFrame.Buy` --> `DndFrame.ShopStep` : step
    `DndFrame.ChangeSheet` --> `SheetChange` : change
    `DndFrame.ChangeSheet` --> `Sheet` : sheet
    `DndFrame.ConcentrationSave` --> `Luck` : luck
    `DndFrame.Dart` *-- `DndFrame.Dart.Aimed` : aimed
    `DndFrame.Equip` --> `DndFrame.ChoosingGear` : step
    `DndFrame.FinishMove` --> `Walk.Dragged` : dragged
    `DndFrame.LegendaryMoment` --> `Luck` : luck
    `DndFrame.LetPass` --> `Trigger` : trigger
    `DndFrame.Lucked` --> `Luck` : luck
    `DndFrame.OfferReaction` --> `Trigger.Queued` : trigger
    `DndFrame.PreparePick` --> `DndFrame.PrepareStep.Reason` : reason
    `DndFrame.PrepareStep` *-- `DndFrame.PrepareStep.Reason` : reason
    `DndFrame.React` --> `Reaction` : reaction
    `DndFrame.React` --> `Trigger` : trigger
    `DndFrame.Reroll` --> `Luck` : luck
    `DndFrame.SavesAgainstAction` --> `DndFrame` : released
    `DndFrame.SavesAgainstAction` --> `Luck` : luck
    `DndFrame.SavesAgainst` --> `DndFrame` : released
    `DndFrame.SavesAgainst` --> `Luck` : luck
    `DndFrame.Sell` --> `DndFrame.ShopStep` : step
    `DndFrame.Stow` --> `DndFrame.ChoosingGear` : step
    `DndFrame.TakeAction` --> `Luck` : luck
    `DndFrame.TakeAction` --> `TurnChoice` : choice
    `DndFrame.Unattune` --> `DndFrame.ChoosingGear` : step
    `DndSystem` --> `Rulebook` : rulebook
    `EdgeRule.Roll` --> `Rulebook` : rulebook
    `GearChoice` *-- `GearChoice.Change` : changes
    `GearChoice` --> `DndFrame.ChoosingGear` : step
    `HitOffer` *-- `HitOffer.Answer` : offered
    `HitOffer` --> `DndFrame.ApplyHit` : hit
    `HitOffer` --> `Offering` : offered
    `InitiativeSwap` *-- `InitiativeSwap.Place` : offered
    `InitiativeSwap` --> `Offering` : offered
    `Judge` --> `Rulebook` : rulebook
    `LevelChoice` --> `Offering` : offered
    `LuckOffer` --> `DndFrame.Lucked` : roll
    `MakeHero` --> `SheetChange` : changes
    `MakeHero` --> `Sheet` : sheet
    `MasteryPlayed` --> `DndFrame` : next
    `MissedAttack` *-- `MissedAttack.Answer` : offered
    `MissedAttack` --> `Luck` : luck
    `MissedAttack` --> `Offering` : offered
    `MoveTo.Step.Walking` --> `Walk` : walk
    `MoveTo` *-- `MoveTo.Step` : offered
    `MoveTo` --> `Offering` : offered
    `MoveTo` --> `Walk` : walks
    `PickTargets.Offered.Add` --> `PickTargets.Candidate` : candidate
    `PickTargets.Offered.TakeBack` --> `PickTargets.Candidate` : candidate
    `PickTargets` *-- `PickTargets.Candidate` : candidates
    `PickTargets` *-- `PickTargets.Offered` : choices, offered
    `PickTargets` --> `Offering` : offered
    `PickTargets` --> `Picking` : picking
    `PrepareChoice` *-- `PrepareChoice.Mode` : mode
    `ReactionOffer.Answer.Take` --> `Reaction` : reaction
    `ReactionOffer` *-- `ReactionOffer.Answer` : offered
    `ReactionOffer` --> `Offering` : offered
    `ReactionOffer` --> `Reaction` : reactions
    `ReactionOffer` --> `Trigger` : trigger
    `RestStanding` *-- `RestStanding.Left` : hitDice, hp, spellSlots
    `Rulebook.Result.Built` --> `Rulebook` : rulebook
    `Rulebook.Result.Refused` --> `Rulebook.Finding` : findings
    `Rulebook` --> `HeroOptions` : heroOptions
    `RulesFightReads` --> `Rulebook` : rulebook
    `SheetChange.Look` --> `Sheet.Section` : section
    `SheetChange.Next` --> `Sheet.Section` : section
    `Sheet` *-- `Sheet.Section` : at
    `ShopChoice.Trade.Buy` --> `ShopChoice.Offer` : offer
    `ShopChoice.Trade.Sell` --> `ShopChoice.Offer` : offer
    `ShopChoice` *-- `ShopChoice.Offer` : buys, sells
    `ShopChoice` *-- `ShopChoice.Trade` : offered
    `ShopChoice` --> `DndFrame.ShopStep` : step
    `ShopChoice` --> `Offering` : offered
    `ShortRestChoice` *-- `ShortRestChoice.Next` : offered
    `ShortRestChoice` --> `Offering` : offered
    `Trigger.DamageRolled` *-- `Trigger.DamageRolled.Part` : parts
    `Trigger.DamageRolled` --> `DndFrame.ApplyHit` : hit
    `Trigger.Hit` --> `DndFrame.ApplyHit` : hit
    `TurnChoice.Cast.Aim.At` --> `TurnChoice.Use.Looks` : looks
    `TurnChoice.Cast` *-- `TurnChoice.Cast.Aim` : aim
    `TurnChoice.Dash` --> `TurnChoice.Spending` : spending
    `TurnChoice.Disengage` --> `TurnChoice.Spending` : spending
    `TurnChoice.Dodge` --> `TurnChoice.Spending` : spending
    `TurnChoice.Door` *-- `TurnChoice.Door.How` : how
    `TurnChoice.Hide` --> `TurnChoice.Spending` : spending
    `TurnChoice.MoveMark` --> `TurnChoice.Use.Looks` : looks
    `TurnChoice.OffHand` --> `TurnChoice.Use.Looks` : looks
    `TurnChoice.Read` --> `TurnChoice.Cast.Aim` : aim
    `TurnChoice.Shove` *-- `TurnChoice.Shove.How` : how
    `TurnChoice.UseFeature.Aim.At` --> `TurnChoice.Use.Looks` : looks
    `TurnChoice.UseFeature` *-- `TurnChoice.UseFeature.Aim` : aim
    `TurnChoice.UseItem` --> `TurnChoice.Cast.Aim.At` : aim
    `TurnChoice.Use` *-- `TurnChoice.Use.Looks` : looks
    `TurnOf` --> `TurnChoice` : choices
    `Walk` *-- `Walk.Dragged` : dragged
```
