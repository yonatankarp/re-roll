package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.fog.knownBy
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.RestOption
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SceneAction
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.kernel.system.SystemSetting
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

private typealias Result = SystemResult<DndEvent, DndFrame, DndResume>

/**
 * The D&D 5.5e rules, built for one run from that run's [rulebook]. So far a run is the player choosing a character,
 * that character making the scenes' checks, fights whose turns pass until something ends them, with attack rolls
 * between creatures, and between them treasure found, gold paid, potions drunk and shops visited.
 */
class DndSystem(private val rulebook: Rulebook) :
    GameSystem<DndState, DndCheck, DndEncounter, DndFrame, DndEffect, DndPredicate, DndEvent, DndResume>(DEFINITION) {
    /**
     * The party as it sets out, at the difficulty chosen, each under the name the party gave it: the player with no
     * character yet, at 1 Hit Point, and each companion made in the party's order, each with a class no companion
     * before it took while one is left.
     */
    override fun createRun(setup: RunSetup): DndState {
        val chosen = DIFFICULTY.resolve(setup.settings[DIFFICULTY.id])
        val difficulty = Difficulty.entries.first { DIFFICULTY_OPTIONS.getValue(it).id == chosen }
        val taken = mutableSetOf<CharacterClass.Id>()
        val party = setup.party.map { member ->
            when (member.role) {
                RunSetup.Member.Role.Player -> freshMember(member)
                RunSetup.Member.Role.Companion -> rulebook.companion(freshMember(member), taken, setup.dice)
                    .also { taken += checkNotNull(it.build).classes.first().id }
            }
        }
        return DndState(party, difficulty = difficulty)
    }

    /** A check of a scene is made by the player's character, which must have been chosen. */
    override fun decideCheck(
        asked: DndCheck,
        state: DndState,
        dice: Dice,
    ): CheckResult<DndEvent, DndFrame, DndResume> {
        val player = checkNotNull(state.actors[ActorId.PLAYER]) { "There is no player in the run" }
        checkNotNull(player.build) { "The player has no character yet" }
        val rolled = player.rollCheck(asked, state, rulebook, dice)
        if (rolled.report.success) return CheckResult(SUCCESS, rolled.events)
        return CheckResult(FAILURE, rolled.events + Occurrence.Told(NarrativeEvent.GmOpportunity))
    }

    /** The fight starts, and the player is then asked whether to swap Initiative with an ally, if it may. */
    override fun startEncounter(
        encounter: DndEncounter,
        options: Encounter.Options,
        state: DndState,
        dice: Dice,
    ): Result {
        val started = startFight(encounter, options, state, rulebook, dice)
        val swap = state.initiativeSwap()?.let { listOf(Next.Ask(it)) }.orEmpty()
        return state.revealing(SystemResult(events = started, next = swap), rulebook)
    }

    /** Each step ends by revealing what the party sees once its events land, so the fog lifts as it happens. */
    override fun runFrame(frame: DndFrame, state: DndState, dice: Dice): Result =
        state.revealing(ranFrame(frame, state, dice), rulebook)

    private fun ranFrame(frame: DndFrame, state: DndState, dice: Dice): Result = when (frame) {
        is DndFrame.CharacterChosen -> {
            val pregen = frame.pregen
            val chosen = DndEvent.CharacterChosen(
                ActorId.PLAYER, pregen.build, pregen.equipment, pregen.build.maxHp, pregen.id, pregen.hero ?: pregen.name,
            )
            SystemResult(events = listOf(Occurrence.Own(chosen)))
        }
        is DndFrame.TakeAction -> when (frame.choice) {
            TurnChoice.Pass -> SystemResult(next = listOf(Next.Run(DndFrame.EndTurn)))
            TurnChoice.DeathSave -> SystemResult(
                events = state.actors.getValue(frame.actor).deathSaving(dice, rulebook),
                next = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.EndTurn)),
            )
            is TurnChoice.Move -> SystemResult(next = listOf(Next.Ask(whereTo(state, frame.actor))))
            is TurnChoice.StandUp -> SystemResult(events = state.standUp(frame.actor, frame.choice.feet))
            is TurnChoice.Dash -> SystemResult(events = took(frame.actor, Tactic.Dash, frame.choice.spending))
            is TurnChoice.Disengage -> SystemResult(events = took(frame.actor, Tactic.Disengage, frame.choice.spending))
            is TurnChoice.Dodge -> {
                val dodged = took(frame.actor, Tactic.Dodge, frame.choice.spending)
                // Dodging with the action is done with it, as an attack is; with the Bonus Action the turn goes on.
                when (frame.choice.spending) {
                    TurnChoice.Spending.Action -> SystemResult(events = dodged, next = doneActing(frame.actor))
                    TurnChoice.Spending.BonusAction -> SystemResult(events = dodged)
                }
            }
            is TurnChoice.Hide -> SystemResult(
                events = listOf(Occurrence.Own(DndEvent.BudgetSpent(frame.actor, frame.choice.spending.part))) +
                    state.hidden(state.actors.getValue(frame.actor), rulebook, dice),
                next = doneActing(frame.actor),
            )
            TurnChoice.Search ->
                SystemResult(events = state.searched(frame.actor, rulebook, dice), next = doneActing(frame.actor))
            is TurnChoice.Study -> SystemResult(
                events = state.studied(frame.actor, frame.choice.foe, frame.choice.skill, rulebook, dice),
                next = doneActing(frame.actor),
            )
            is TurnChoice.HelpAttack -> SystemResult(
                events = listOf(
                    spentAction(frame.actor),
                    helped(frame.actor, frame.choice.foe, Modifier.OpenToTheNextAttack),
                ),
                next = doneActing(frame.actor),
            )
            is TurnChoice.HelpCheck -> SystemResult(
                events = listOf(
                    spentAction(frame.actor),
                    helped(frame.actor, frame.choice.ally, Modifier.AdvantageOnChecks),
                ),
                next = doneActing(frame.actor),
            )
            is TurnChoice.Shake -> SystemResult(
                events = listOf(spentAction(frame.actor)) + state.actors.getValue(frame.choice.ally).shakenAwake(),
                next = doneActing(frame.actor),
            )
            is TurnChoice.Stabilise -> SystemResult(
                events = listOf(spentAction(frame.actor)) +
                    state.stabilised(state.actors.getValue(frame.actor), frame.choice.ally, rulebook, dice),
                next = doneActing(frame.actor),
            )
            is TurnChoice.Grapple -> SystemResult(
                events = listOf(spentAction(frame.actor)) +
                    state.grappled(frame.actor, frame.choice.foe, frame.choice.dc, rulebook, dice).map { Occurrence.Own(it) },
                next = doneActing(frame.actor),
            )
            is TurnChoice.Shove -> SystemResult(
                events = listOf(spentAction(frame.actor)) + state.shoved(
                    frame.actor, frame.choice.foe, frame.choice.how, frame.choice.dc, rulebook, dice,
                ).map { Occurrence.Own(it) },
                next = doneActing(frame.actor),
            )
            is TurnChoice.Escape -> SystemResult(
                events = listOf(spentAction(frame.actor)) +
                    state.escaped(frame.actor, frame.choice.grappler, frame.choice.source, rulebook, dice),
                next = doneActing(frame.actor),
            )
            is TurnChoice.OffHand -> {
                val (paid, attack) = state.actors.getValue(frame.actor).offHand(frame.choice)
                SystemResult(events = paid.map { Occurrence.Own(it) }, next = listOf(Next.Run(attack)) + doneActing(frame.actor))
            }
            is TurnChoice.PickUp ->
                SystemResult(events = listOf(Occurrence.Own(DndEvent.ItemPickedUp(frame.actor, frame.choice.place))))
            is TurnChoice.Flee -> {
                val attacks = state.provokedByFleeing(state.actors.getValue(frame.actor), rulebook)
                SystemResult(
                    events = attacks.map { reactionSpent(it) },
                    next = attacks.map { Next.Run(DndFrame.AttackRoll(it.foe.id, it.action, frame.actor)) } +
                        Next.Run(DndFrame.CheckCombatEnd) + Next.Run(DndFrame.Escape(frame.actor)),
                )
            }
            is TurnChoice.Drink -> SystemResult(
                events = drunkInFight(frame.choice, state, rulebook, dice),
                next = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(frame.actor))),
            )
            is TurnChoice.Extend ->
                SystemResult(events = extended(frame.choice).map { Occurrence.Own(it) }, next = doneActing(frame.actor))
            is TurnChoice.UseFeature -> when (frame.choice.aim) {
                is TurnChoice.UseFeature.Aim.Choose -> SystemResult(
                    next = listOf(Next.Run(DndFrame.ChooseFeatureTargets(frame.actor, frame.choice.feature, frame.choice.activation, emptyList()))),
                )
                TurnChoice.UseFeature.Aim.Itself, is TurnChoice.UseFeature.Aim.At ->
                    SystemResult(events = featureUsed(frame.choice, state, rulebook, dice), next = doneActing(frame.actor))
            }
            is TurnChoice.Cast -> {
                val choice = frame.choice
                when (val aim = choice.aim) {
                    is TurnChoice.Cast.Aim.Choose ->
                        SystemResult(next = listOf(Next.Run(DndFrame.ChooseTargets(frame.actor, choice.spell, choice.slot, emptyList()))))
                    is TurnChoice.Cast.Aim.At ->
                        casting(state.cast(frame.actor, choice.spell, choice.slot, rulebook, dice, choice.free) { List(it) { DndFrame.Dart.Aimed.At(aim.target) } }, frame.actor)
                    TurnChoice.Cast.Aim.LowestHitPoints ->
                        casting(state.cast(frame.actor, choice.spell, choice.slot, rulebook, dice) { List(it) { DndFrame.Dart.Aimed.LowestHitPoints } }, frame.actor)
                    TurnChoice.Cast.Aim.Area ->
                        SystemResult(next = listOf(Next.Run(DndFrame.AimingArea(frame.actor, choice.spell, choice.slot))))
                }
            }
            is TurnChoice.Use -> {
                val attacker = state.actors.getValue(frame.actor)
                val routine = attacker.routineOf(frame.choice.action, rulebook)
                val slot = attacker.slotFor(frame.choice.action, frame.choice.slot)
                val paid = slot?.let { attacker.slotSpent(it, state) }.orEmpty().map { Occurrence.Own(it) }
                val rolls = routine.map {
                    Next.Run(DndFrame.AttackRoll(frame.actor, it, frame.choice.target, slot = slot))
                }
                // A thrown weapon leaves the hand once the rolls are made, landing hit or miss.
                val throws = routine.mapNotNull { it.thrownWeapon }
                    .map { Next.Run(DndFrame.ThrowWeapon(frame.actor, it, frame.choice.target)) }
                val marked = attacker.lightAttackMarks(frame.choice.action, rulebook).map { Occurrence.Own(it) }
                SystemResult(
                    events = listOf(spentAction(frame.actor)) + paid + marked,
                    next = rolls + throws + doneActing(frame.actor),
                )
            }
        }
        is DndFrame.ChooseTargets -> SystemResult(next = listOf(Next.Ask(state.targetsToPick(frame, rulebook))))
        is DndFrame.CastAt -> casting(state.cast(frame.actor, frame.spell, frame.slot, rulebook, dice) { frame.picked.map(DndFrame.Dart.Aimed::At) }, frame.actor)
        is DndFrame.ChooseFeatureTargets -> SystemResult(next = listOf(Next.Ask(state.featureTargetsToPick(frame, rulebook))))
        is DndFrame.UseFeatureOn -> SystemResult(events = featureUsedOn(frame, state, rulebook, dice), next = doneActing(frame.actor))
        is DndFrame.Dart -> SystemResult(events = state.dartStruck(frame, rulebook, dice))
        is DndFrame.AimingArea -> SystemResult(next = listOf(Next.Ask(state.aimToChoose(frame, rulebook))))
        is DndFrame.CastInArea -> SystemResult(events = state.castInArea(frame, rulebook, dice), next = doneActing(frame.actor))
        is DndFrame.GiveCommand -> SystemResult(events = state.commanded(frame))
        DndFrame.ChooseSomethingElse -> SystemResult()
        is DndFrame.ConcentrationSave -> SystemResult(events = state.concentrationSaved(frame, rulebook, dice))
        is DndFrame.Move -> {
            val mover = state.actors.getValue(frame.actor)
            val walk = checkNotNull(mover.squaresToMove(state, rulebook).find { it.reach.square == frame.to }) {
                "${frame.actor.value} can't reach ${frame.to}"
            }
            // The Opportunity Attacks come before the move, so one that drops the mover stops it where it stood.
            val attacks = state.provokedByWalking(mover, walk, rulebook)
            SystemResult(
                events = attacks.map { reactionSpent(it) },
                next = attacks.map { Next.Run(DndFrame.AttackRoll(it.foe.id, it.action, frame.actor)) } +
                    Next.Run(DndFrame.FinishMove(frame.actor, frame.to, walk.reach.feet, walk.dragged)) +
                    Next.Run(DndFrame.CheckCombatEnd),
            )
        }
        is DndFrame.FinishMove -> {
            val walker = state.actors[frame.actor]
            val stopped = state.combat == null || walker == null || walker.isDown || walker.isDead ||
                (frame.feet > 0 && walker.feetLeft(state, rulebook) <= 0)
            if (stopped) {
                SystemResult()
            } else {
                val moves = listOf(DndEvent.Moved(frame.actor, frame.to, frame.feet)) + state.draggedAlong(frame.dragged, frame.actor)
                SystemResult(events = moves.map { Occurrence.Own(it) })
            }
        }
        is DndFrame.Escape -> {
            val combat = state.combat
            val runner = state.actors[frame.actor]
            when {
                combat == null || runner == null -> SystemResult()
                runner.isDown -> SystemResult(next = listOf(Next.Run(DndFrame.EndTurn)))
                else -> SystemResult(events = fled(combat))
            }
        }
        is DndFrame.Stay -> SystemResult()
        is DndFrame.ThrowWeapon -> {
            val thrower = state.actors[frame.thrower]
            if (thrower == null) {
                SystemResult()
            } else {
                SystemResult(events = state.thrown(thrower, frame.weapon, frame.target).map { Occurrence.Own(it) })
            }
        }
        is DndFrame.AttackRoll -> attackRolled(state, frame, dice)
        is DndFrame.Reroll -> SystemResult(
            events = listOf(Occurrence.Own(DndEvent.InspirationSpent(frame.attacker))),
            next = listOf(
                Next.Run(DndFrame.AttackRoll(frame.attacker, frame.action, frame.target, frame.withoutModifier, frame.slot)),
            ),
        )
        // Keeping the miss spends what the attack roll would have: the attacker's next-attack effects and the target's
        // openings, though not the attacker's hiding.
        is DndFrame.KeepTheMiss -> {
            val spent = state.actors[frame.attacker]?.nextAttackSpent().orEmpty() +
                state.actors[frame.target]?.openingsSpent().orEmpty()
            SystemResult(events = spent.map { Occurrence.Own(it) })
        }
        is DndFrame.SwapInitiative ->
            SystemResult(events = listOf(Occurrence.Own(DndEvent.InitiativeSwapped(frame.actor, frame.ally))))
        DndFrame.KeepPlace -> SystemResult()
        is DndFrame.MasteryHit -> {
            val played = state.masteryHit(frame.attacker, frame.action, frame.target, frame.dealt, rulebook, dice)
            SystemResult(events = played.events.map { Occurrence.Own(it) }, next = played.next.map { Next.Run(it) })
        }
        is DndFrame.ApplyMiss -> SystemResult(
            events = state.missDealt(frame.attacker, frame.action, frame.target, frame.slot, rulebook, dice),
            next = listOf(Next.Run(DndFrame.CheckCombatEnd)),
        )
        is DndFrame.MasteryMiss -> {
            val grazed = state.masteryMiss(frame.attacker, frame.action, frame.target, rulebook, dice)
            if (grazed.isEmpty()) SystemResult() else SystemResult(events = grazed, next = listOf(Next.Run(DndFrame.CheckCombatEnd)))
        }
        // An action that ended the fight leaves nothing to do after it, and the monsters gone with the fight.
        is DndFrame.AfterAction -> when {
            state.combat == null || state.actors.getValue(frame.actor).keepsActing(state) -> SystemResult()
            else -> endTurn(state, dice)
        }
        is DndFrame.ApplyHit -> {
            val dealt = state.hit(
                frame.attacker, frame.action, frame.target, frame.critical, frame.edge, frame.withoutModifier, frame.slot,
                rulebook, dice,
            )
            val damage = dealt.damageTo(frame.target)
            val mastered = state.actors.getValue(frame.attacker).masteryOf(frame.action, rulebook) != null
            val mastery = if (mastered) {
                listOf(Next.Run(DndFrame.MasteryHit(frame.attacker, frame.action, frame.target, damage)))
            } else {
                emptyList()
            }
            // Keeping Concentration through the hit comes before the hit's mastery.
            val kept = listOfNotNull(state.concentrationTested(frame.target, damage)).map { Next.Run(it) }
            SystemResult(events = dealt, next = kept + mastery + Next.Run(DndFrame.CheckCombatEnd))
        }
        DndFrame.EndTurn -> endTurn(state, dice)
        is DndFrame.TurnEndDamage -> {
            val dealt = state.turnEndDamaged(frame, rulebook, dice)
            if (dealt.isEmpty()) SystemResult() else SystemResult(events = dealt, next = listOf(Next.Run(DndFrame.CheckCombatEnd)))
        }
        DndFrame.FinishTurn -> finishTurn(state, dice)
        // Grapples that no longer hold end first, as the fight is looked at, then what an Incapacitated creature can
        // no longer keep up.
        DndFrame.CheckCombatEnd -> {
            val over = fightOver(state, rulebook)
            val ended = state.releasedGrapples() + state.droppedWhenIncapacitated()
            SystemResult(events = ended.map { Occurrence.Own(it) } + over.events, next = over.next)
        }
        is DndFrame.ChoosingGear -> SystemResult(next = listOf(Next.Ask(gearStep(frame, state, rulebook))))
        is DndFrame.Equip -> changedGear(GearChoice.Change.Equip(frame.item, nameOf(frame.item)), frame.step, state, rulebook)
        is DndFrame.Stow -> changedGear(GearChoice.Change.Stow(frame.item, nameOf(frame.item)), frame.step, state, rulebook)
        is DndFrame.Attune -> changedGear(GearChoice.Change.Attune(frame.item, nameOf(frame.item)), frame.step, state, rulebook)
        is DndFrame.Unattune ->
            changedGear(GearChoice.Change.Unattune(frame.item, nameOf(frame.item)), frame.step, state, rulebook)
        DndFrame.CarryOn -> SystemResult()
        is DndFrame.ShopStep -> SystemResult(next = listOf(Next.Ask(shopStep(frame, state, rulebook))))
        is DndFrame.Buy -> bought(frame, state, rulebook)
        is DndFrame.Sell -> sold(frame, state, rulebook)
        DndFrame.LeaveShop -> SystemResult()
        DndFrame.ShortRestStep -> shortRestStep(state, rulebook)
        DndFrame.SpendHitDie -> hitDieSpent(state, rulebook, dice)
        DndFrame.GearWhileResting ->
            SystemResult(next = listOf(Next.Run(DndFrame.GearAtRest(0)), Next.Run(DndFrame.ShortRestStep)))
        DndFrame.CompanionsSpend -> companionsSpent(state, rulebook, dice)
        is DndFrame.FinishRest -> SystemResult(events = restFinished(frame.rest, state, rulebook))
        DndFrame.AdvanceParty -> state.partyAdvanced(rulebook, dice)
        is DndFrame.BuildStep -> state.buildStepped(frame, rulebook)
        is DndFrame.StartSheet -> rulebook.startedSheet(frame.ready)
        is DndFrame.ChangeSheet -> rulebook.sheetChanged(frame.sheet, frame.change)
    }

    override fun applyEffect(effect: DndEffect, state: DndState, dice: Dice): Result = when (effect) {
        DndEffect.GrantInspiration ->
            SystemResult(events = listOf(Occurrence.Own(DndEvent.InspirationGranted(ActorId.PLAYER))))
        is DndEffect.Treasure -> found(effect, state, rulebook)
        is DndEffect.SpendGold -> {
            val paid = minOf(effect.gold, state.gold)
            val spent = if (paid > Coins.None) listOf(Occurrence.Own(DndEvent.GoldSpent(paid))) else emptyList()
            SystemResult(events = spent)
        }
        is DndEffect.VisitShop -> SystemResult(next = listOf(Next.Run(DndFrame.ShopStep(0, effect.shop))))
        is DndEffect.Drink -> SystemResult(events = drunk(effect.potion, state, rulebook, dice))
        is DndEffect.ChangeGear -> changedGear(effect.change, state, rulebook)
        DndEffect.ShortRest -> SystemResult(next = listOf(Next.Run(DndFrame.ShortRestStep)))
        DndEffect.LongRest -> SystemResult(next = listOf(Next.Run(DndFrame.FinishRest(Rest.Long))))
        is DndEffect.Surprise -> SystemResult(events = listOf(Occurrence.Own(DndEvent.SurpriseSet(effect.caught))))
        is DndEffect.AwardXp -> state.xpAwarded(effect.amount)
        DndEffect.LevelUp -> state.levelledUp()
    }

    override fun rests(state: DndState): List<RestOption<DndEffect>> = state.restsBetweenChoices()

    /** What the player can do from its sheet between a scene's choices: change its gear and drink a potion. */
    override fun sceneActions(state: DndState): List<SceneAction<DndEffect>> = sceneGearActions(state, rulebook)

    private fun nameOf(item: ContentId): String = rulebook.itemNamed(item).name

    override fun holds(predicate: DndPredicate, state: DndState): Boolean = when (predicate) {
        DndPredicate.HasInspiration -> state.actors[ActorId.PLAYER]?.heroicInspiration ?: false
        is DndPredicate.HasGold -> state.gold >= predicate.atLeast
    }

    override fun applyEvent(state: DndState, event: DndEvent): DndState = state.apply(event)

    /**
     * The choice of character is never the policy's: only the player makes it. On the hero's sheet it begins the
     * adventure as the sheet stands, a sound build as offered. A monster plays its turn and its moves
     * by the monsters' rules ([monsterTurn], [monsterMove]); a party member, the player too when a bot plays it, by the
     * party's ([partyTurn], [partyMove]). A miss is kept or rerolled as first offered, and Initiative kept rather than swapped. After a find it puts on what
     * makes its character better, and at a shop it leaves; in a Short Rest it spends Hit Dice while hurt, then changes
     * gear when that makes its character better. Going up a level, it makes each pick as a companion makes it.
     * The policy draws no dice in a fight.
     * Choosing a spell's targets, it picks them one at a time as [pickPolicy] does, and aims an area as [aimPolicy] does.
     */
    override fun decidePolicy(decision: Decision<DndFrame, DndResume>, state: DndState, dice: Dice): Option.Id {
        val monster = state.actors[decision.actor]?.side == Actor.Side.Enemy
        return when (val asked = decision.resume) {
            is ChooseCharacter -> error("The player chooses their own character")
            is MakeHero -> SheetChange.Accept.option.id
            is TurnOf -> (if (monster) state.monsterTurn(asked, rulebook) else state.partyTurn(asked, rulebook)).option.id
            is MoveTo -> if (monster) state.monsterMove(asked, rulebook) else state.partyMove(asked, rulebook)
            is MissedAttack -> asked.options.first().id
            is InitiativeSwap -> asked.options.first().id
            is PickTargets -> state.pickPolicy(asked, rulebook)
            is AimArea -> state.aimPolicy(asked, rulebook)
            is ChooseCommand -> asked.options.first().id
            is GearChoice -> gearPolicy(asked, state, rulebook)
            is ShopChoice -> ShopChoice.LEAVE.id
            is ShortRestChoice -> shortRestPolicy(asked, state, rulebook)
            is LevelChoice -> state.levelPolicy(asked, rulebook, dice)
        }
    }

    /**
     * The policy's answer to [decision] where it plays well enough to stand in for the player, as a bot that plays
     * sensibly asks it to: the turns and moves of a fight, where an attack goes, the command a spell gives (the first
     * offered), a missed attack, swapping Initiative, the hero's sheet,
     * going up a level, the gear after a find and a Short Rest. None for the choice of character, which the policy
     * never makes, nor a shop, where it would only ever leave: those stay the player's.
     */
    override fun tactical(decision: Decision<DndFrame, DndResume>, state: DndState, dice: Dice): Option.Id? =
        if (isTactical(decision)) decidePolicy(decision, state, dice) else null

    /** Whether [decision] is one the policy answers when asked for its tactics. */
    internal fun isTactical(decision: Decision<DndFrame, DndResume>): Boolean = when (decision.resume) {
        is ChooseCharacter, is ShopChoice -> false
        is MakeHero, is TurnOf, is MoveTo, is MissedAttack, is InitiativeSwap, is PickTargets, is AimArea, is ChooseCommand, is GearChoice,
        is ShortRestChoice, is LevelChoice,
        -> true
    }

    /**
     * Until the player has a character, choosing one, a pregen or a hero the content makes, is all there is to do. In a fight, whoever's turn it is acts: a
     * dying creature rolls its Death Saving Throw, and any other may attack, drink a potion it has at hand while hurt,
     * use a feature or extend what one left, move while it has somewhere to go, stand up or take a tactic, run from a fight the story lets the party run from
     * (the player alone, and not while Incapacitated), or end its turn.
     */
    override fun nextDecision(state: DndState): Decision<DndFrame, DndResume>? {
        val player = state.actors[ActorId.PLAYER] ?: return null
        if (player.build == null) {
            val choice = ChooseCharacter(rulebook.pregens, if (rulebook.makesHeroes) rulebook.classes else emptyList())
            // A step that can be gone back over, so going back from making a hero returns here.
            return Decision(CHOOSE_CHARACTER, ActorId.PLAYER, "Choose your character.", choice.options, choice, revisable = true)
        }
        val combat = state.combat ?: return null
        val actor = state.actors.getValue(combat.current)
        val id = actor.id.value
        if (actor.isDown) {
            val turn = TurnOf(actor.id, listOf(TurnChoice.DeathSave))
            return Decision("dnd5.5e:deathSave:$id:${combat.round}", actor.id, "$id is dying.", options(turn), turn)
        }
        val moving = if (actor.squaresToMove(state, rulebook).isEmpty()) {
            emptyList()
        } else {
            listOf(TurnChoice.Move(actor.feetLeft(state, rulebook)))
        }
        val fleeing = if (actor.id == ActorId.PLAYER && combat.options.canFlee) {
            listOf(TurnChoice.Flee(state.provokedByFleeing(actor, rulebook).size))
        } else {
            emptyList()
        }
        // An Incapacitated or halted creature can only end its turn.
        val choices = if (actor.isIncapacitated || actor.isHalted) {
            emptyList()
        } else {
            val attacks = actor.attacks(state, rulebook)
            actor.withDrinks(attacks.filterNot { it.action.isSpell }, state, rulebook) + actor.extensions() +
                actor.spellChoices(attacks, state, rulebook) + actor.pickingUp(state) + moving +
                actor.tactics(state, rulebook) + fleeing
        }
        val turn = TurnOf(actor.id, choices + TurnChoice.Pass)
        // What is left of the turn tells one decision from the next.
        val left = (if (actor.budget.action) "a" else "") + (if (actor.budget.bonusAction) "b" else "") +
            combat.moved(actor.id)
        return Decision(
            "dnd5.5e:turn:$id:${combat.round}:$left",
            actor.id,
            "Round ${combat.round}: $id's turn (${actor.hp} HP).",
            options(turn),
            turn,
        )
    }

    private fun options(turn: TurnOf) = turn.choices.map { it.option }

    /**
     * Whether [this] creature's turn goes on after what it did: while it is up and not Incapacitated, and has an action
     * left with something that costs one, a spell it can cast now, its Bonus Action left with a tactic it may take with it
     * or a potion at hand, an off-hand attack to make, a feature it can use or what one left to extend, or somewhere to
     * move.
     */
    private fun Actor.keepsActing(state: DndState): Boolean {
        val canAct = budget.action && knownActions(rulebook).any(::canAfford) || spells(rulebook).any(::canCastNow)
        val canTakeTactic = budget.bonusAction && (bonusTactics(rulebook).isNotEmpty() || hasPotionAtHand(rulebook))
        val canAttackAgain = offHandAttacks(state, rulebook).isNotEmpty()
        val canUseFeature = featureUses(state, rulebook).isNotEmpty() || extensions().isNotEmpty()
        val canMove = squaresToMove(state, rulebook).isNotEmpty()
        return (canAct || canTakeTactic || canAttackAgain || canUseFeature || canMove) &&
            !isDown && !isIncapacitated
    }

    /** The Reaction a foe spends on its Opportunity [attack]. */
    private fun reactionSpent(attack: OpportunityAttack) =
        Occurrence.Own(DndEvent.BudgetSpent(attack.foe.id, Actor.Budget.Part.Reaction))

    /** The part of its turn [actor] spends on an action. */
    private fun spentAction(actor: ActorId) = Occurrence.Own(DndEvent.BudgetSpent(actor, Actor.Budget.Part.Action))

    /**
     * A spell [cast] by [actor]: what it does now, its darts one by one, the commands it picks, and then what follows
     * any action.
     */
    private fun casting(cast: SpellCast, actor: ActorId) = SystemResult(
        events = cast.events,
        next = cast.darts.map { Next.Run(it) } + cast.commands.map { Next.Ask(it) } + doneActing(actor),
    )

    /** What follows [actor] doing what it chose with its action: whether the fight is over, then what is left to do. */
    private fun doneActing(actor: ActorId) =
        listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(actor)))

    /**
     * The attack roll, reported. A hit is dealt next, at whoever the attack went to, unless the target wards itself
     * from it with its Reaction, when it misses after all; the player missing with Heroic Inspiration is asked whether
     * to spend it on a reroll.
     */
    private fun attackRolled(state: DndState, frame: DndFrame.AttackRoll, dice: Dice): Result {
        val rolled = state.attackRoll(frame.attacker, frame.action, frame.target, rulebook, dice)
            ?: return SystemResult()
        val report = rolled.report
        // An attack roll against a foe extends what the attacker keeps up turn by turn.
        val reported = (listOf(report) + state.extendedBy(frame.attacker, rolled.target)).map { Occurrence.Own(it) }
        val against = when (val against = report.against) {
            is DndEvent.RollReported.Against.Attack -> against
            is DndEvent.RollReported.Against.Check, is DndEvent.RollReported.Against.Save ->
                error("An attack roll is reported against its target")
        }
        val spent = reported + rolled.spent.map { Occurrence.Own(it) }
        val attacker = state.actors.getValue(frame.attacker)
        when (val outcome = against.outcome) {
            is AttackOutcome.Hit -> {
                val warded = state.actors.getValue(rolled.target)
                    .wardedFrom(report.total, against.armorClass, outcome.critical, rulebook)
                if (warded.isNotEmpty()) {
                    return SystemResult(events = spent + warded.map { Occurrence.Own(it) }, next = missed(attacker, frame, rolled.target))
                }
                val hit = DndFrame.ApplyHit(
                    frame.attacker, frame.action, rolled.target, outcome.critical, rolled.edge, frame.withoutModifier,
                    frame.slot,
                )
                return SystemResult(events = spent, next = listOf(Next.Run(hit)))
            }
            AttackOutcome.Miss -> Unit
        }
        if (attacker.id != ActorId.PLAYER || !attacker.heroicInspiration) {
            return SystemResult(events = spent, next = missed(attacker, frame, rolled.target))
        }
        // Asked whether to reroll, nothing the roll would spend is spent yet.
        // The reroll is at whoever the attack went to, which may not be the creature first aimed at.
        val missed = MissedAttack(frame.attacker, frame.action, rolled.target, frame.withoutModifier, frame.slot)
        val asked = Decision(
            "dnd5.5e:inspiration:${attacker.id.value}",
            attacker.id,
            "${attacker.id.value} misses. Spend Heroic Inspiration to reroll?",
            missed.options,
            missed,
        )
        return SystemResult(events = reported, next = listOf(Next.Ask(asked)))
    }

    /**
     * What [attacker]'s miss at [target] still sets off: half its damage when a miss deals that, then a mastered
     * weapon's mastery, as Graze's.
     */
    private fun missed(attacker: Actor, frame: DndFrame.AttackRoll, target: ActorId): List<Next.Run<DndFrame>> {
        val halved = if (attacker.halvesItsMiss(frame.action)) {
            listOf(Next.Run(DndFrame.ApplyMiss(frame.attacker, frame.action, target, frame.slot)))
        } else {
            emptyList()
        }
        val mastery = if (attacker.masteryOf(frame.action, rulebook) != null) {
            listOf(Next.Run(DndFrame.MasteryMiss(frame.attacker, frame.action, target)))
        } else {
            emptyList()
        }
        return halved + mastery
    }

    /**
     * Where [actor] moves: the squares beside its nearest standing foe its side knows of first, then the
     * cheapest, or nowhere. A foe with no square stands 0 feet from every square, so then the cheapest come first.
     */
    private fun whereTo(state: DndState, actor: ActorId): Decision<DndFrame, DndResume> {
        val mover = state.actors.getValue(actor)
        val combat = checkNotNull(state.combat) { "Moving outside a fight" }
        val known = state.knownBy(mover.side, rulebook)
        val foes = combat.order.map { state.actors.getValue(it) }.filter { it.side != mover.side && !it.isDown && known(it) }
            .map { combat.placement.positions[it.id] }
        val nearest = { square: Square -> foes.minOfOrNull { foe -> foe?.let { square.feetTo(it) } ?: 0 } ?: Int.MAX_VALUE }
        val walks = mover.squaresToMove(state, rulebook)
            .sortedWith(compareBy({ nearest(it.reach.square) }, { it.reach.feet }))
        val choice = MoveTo(actor, walks)
        return Decision(
            "dnd5.5e:moveTo:${actor.value}:${combat.moved(actor)}",
            actor,
            "Where does ${actor.value} move?",
            choice.options,
            choice,
        )
    }

    /**
     * The creature whose turn ends saves again against what holds it ([savedAgain]), then the turn passes on; a fight
     * whose tenth round in a row with no one hurt has just begun ends as a stand-off.
     */
    /**
     * The turn of whoever's turn it is ends: what the effects on it deal it then comes first, one source at a time with
     * a look at the fight after each, then the rest of the turn's end.
     */
    private fun endTurn(state: DndState, dice: Dice): Result {
        val combat = state.combat ?: return SystemResult()
        val ticks = state.actors.getValue(combat.current).turnEndDamage()
        if (ticks.isEmpty()) return finishTurn(state, dice)
        return SystemResult(next = ticks.map { Next.Run(it) } + Next.Run(DndFrame.FinishTurn))
    }

    /**
     * The rest of a turn's end: the saves its creature makes again, the halts that end with it, then the turn passes
     * on, and a fight with nothing done for long enough ends in a stand-off.
     */
    private fun finishTurn(state: DndState, dice: Dice): Result {
        val combat = state.combat ?: return SystemResult()
        val saved = (state.savedAgain(state.actors.getValue(combat.current), rulebook, dice) + state.haltsEnding()).map { Occurrence.Own(it) }
        val passed = Occurrence.Own(DndEvent.TurnAdvanced)
        val calm = state.apply(DndEvent.TurnAdvanced).combat?.calmRounds ?: 0
        if (calm < STAND_OFF_ROUNDS) return SystemResult(saved + passed)
        return SystemResult(saved + passed + standOff(combat))
    }

    companion object {
        private val SUCCESS = Outcomes.Key("success")
        private val FAILURE = Outcomes.Key("failure")

        private val DIFFICULTY_OPTIONS = mapOf(
            Difficulty.Story to Option(Option.Id("story"), "Story"),
            Difficulty.Normal to Option(Option.Id("normal"), "Normal"),
            Difficulty.Hard to Option(Option.Id("hard"), "Hard"),
        )

        private val DIFFICULTY = SystemSetting(
            SystemSetting.Id("difficulty"),
            "Difficulty",
            Difficulty.entries.map { DIFFICULTY_OPTIONS.getValue(it) },
            DIFFICULTY_OPTIONS.getValue(Difficulty.Normal).id,
            forgiving = setOf(DIFFICULTY_OPTIONS.getValue(Difficulty.Story).id),
        )

        /** What D&D is: its id and version, the SDK it plays, its outcomes, the kinds of content it reads and its settings. */
        val DEFINITION = SystemDefinition(
            id = PluginId.of("dnd5.5e"),
            version = Version.of("1.0.0"),
            sdk = CaretRange.of("^1"),
            outcomes = Outcomes(listOf(SUCCESS, FAILURE)),
            contentKinds = CONTENT_KINDS,
            settings = listOf(DIFFICULTY),
        )

        private const val CHOOSE_CHARACTER = "dnd5.5e:chooseCharacter"
    }
}

/**
 * A party member as the run starts, under the name the party gave it: no character, 1 Hit Point, a whole turn, and
 * nothing carried.
 */
private fun freshMember(member: RunSetup.Member) = Actor(
    id = member.id,
    side = Actor.Side.Party,
    hp = 1,
    tempHp = 0,
    deathSaves = Actor.DeathSaves.None,
    effects = emptyList(),
    exhaustion = Actor.Exhaustion.of(0),
    budget = Actor.Budget.Whole,
    usedThisTurn = emptyList(),
    spent = Actor.Spent.Nothing,
    inventory = Actor.Inventory(emptyList(), emptyList()),
    build = null,
    heroicInspiration = false,
    monster = null,
    name = member.name,
)
