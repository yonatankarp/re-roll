package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.encounter.DndEncounter
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.AttackOutcome
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.treasure.Coins
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.check.Outcomes
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.RunSetup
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
     * The party as it sets out: the player with no character yet, at 1 Hit Point, at the difficulty chosen.
     *
     * Throws for a party with a companion. Companions are built with a class of their own only once characters can be
     * made; until then such a party is a run these rules can't start, never one started without them, and the kernel
     * has no typed way yet for a system to refuse a run.
     */
    override fun createRun(setup: RunSetup): DndState {
        require(setup.party.none { it.role == RunSetup.Member.Role.Companion }) {
            "These rules can't build a companion yet"
        }
        val chosen = DIFFICULTY.resolve(setup.settings[DIFFICULTY.id])
        val difficulty = Difficulty.entries.first { DIFFICULTY_OPTIONS.getValue(it).id == chosen }
        return DndState(setup.party.map { freshPlayer(it.id) }, difficulty = difficulty)
    }

    /** A check of a scene is made by the player's character, which must have been chosen. */
    override fun decideCheck(
        asked: DndCheck,
        state: DndState,
        dice: Dice,
    ): CheckResult<DndEvent, DndFrame, DndResume> {
        val player = checkNotNull(state.actors[ActorId.PLAYER]) { "There is no player in the run" }
        val build = checkNotNull(player.build) { "The player has no character yet" }
        val rolled = player.rollCheck(build, player.armourWorn(rulebook), asked, state, dice)
        if (rolled.success) return CheckResult(SUCCESS, listOf(Occurrence.Own(rolled)))
        return CheckResult(FAILURE, listOf(Occurrence.Own(rolled), Occurrence.Told(NarrativeEvent.GmOpportunity)))
    }

    override fun startEncounter(
        encounter: DndEncounter,
        options: Encounter.Options,
        state: DndState,
        dice: Dice,
    ): Result = SystemResult(events = startFight(encounter, options, state, rulebook, dice))

    override fun runFrame(frame: DndFrame, state: DndState, dice: Dice): Result = when (frame) {
        is DndFrame.CharacterChosen -> {
            val pregen = frame.pregen
            val chosen = DndEvent.CharacterChosen(ActorId.PLAYER, pregen.build, pregen.equipment, pregen.build.maxHp)
            SystemResult(events = listOf(Occurrence.Own(chosen)))
        }
        is DndFrame.TakeAction -> when (frame.choice) {
            TurnChoice.Pass -> SystemResult(next = listOf(Next.Run(DndFrame.EndTurn)))
            TurnChoice.DeathSave -> SystemResult(
                events = state.actors.getValue(frame.actor).deathSaving(dice),
                next = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.EndTurn)),
            )
            is TurnChoice.Move -> SystemResult(next = listOf(Next.Ask(whereTo(state, frame.actor))))
            is TurnChoice.StandUp -> SystemResult(events = state.standUp(frame.actor, frame.choice.feet))
            is TurnChoice.Dash -> SystemResult(events = took(frame.actor, Tactic.Dash, frame.choice.spending))
            is TurnChoice.Disengage -> SystemResult(events = took(frame.actor, Tactic.Disengage, frame.choice.spending))
            is TurnChoice.Dodge -> {
                val dodged = took(frame.actor, Tactic.Dodge, frame.choice.spending)
                // Dodging with the action is done with it, as an attack is; with the Bonus Action the turn simply goes on.
                when (frame.choice.spending) {
                    TurnChoice.Spending.Action -> SystemResult(
                        events = dodged,
                        next = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(frame.actor))),
                    )
                    TurnChoice.Spending.BonusAction -> SystemResult(events = dodged)
                }
            }
            is TurnChoice.Flee -> {
                val attacks = state.provokedByFleeing(state.actors.getValue(frame.actor), rulebook)
                SystemResult(
                    events = attacks.map { Occurrence.Own(DndEvent.BudgetSpent(it.foe.id, Actor.Budget.Part.Reaction)) },
                    next = attacks.map { Next.Run(DndFrame.AttackRoll(it.foe.id, it.action, frame.actor)) } +
                        Next.Run(DndFrame.CheckCombatEnd) + Next.Run(DndFrame.Escape(frame.actor)),
                )
            }
            is TurnChoice.Drink -> SystemResult(
                events = drunkInFight(frame.choice, state, rulebook, dice),
                next = listOf(Next.Run(DndFrame.CheckCombatEnd), Next.Run(DndFrame.AfterAction(frame.actor))),
            )
            is TurnChoice.Use -> {
                val attacker = state.actors.getValue(frame.actor)
                val rolls = attacker.routineOf(frame.choice.action, rulebook)
                    .map { Next.Run(DndFrame.AttackRoll(frame.actor, it, frame.choice.target)) }
                SystemResult(
                    events = listOf(Occurrence.Own(DndEvent.BudgetSpent(frame.actor, Actor.Budget.Part.Action))),
                    next = rolls + Next.Run(DndFrame.CheckCombatEnd) + Next.Run(DndFrame.AfterAction(frame.actor)),
                )
            }
        }
        is DndFrame.Move -> {
            val mover = state.actors.getValue(frame.actor)
            val reach = checkNotNull(mover.squaresToMove(state, rulebook).find { it.square == frame.to }) {
                "${frame.actor.value} can't reach ${frame.to}"
            }
            // The Opportunity Attacks come before the move, so one that drops the mover stops it where it stood.
            val attacks = state.provokedByWalking(mover, reach.path, rulebook)
            SystemResult(
                events = attacks.map { Occurrence.Own(DndEvent.BudgetSpent(it.foe.id, Actor.Budget.Part.Reaction)) },
                next = attacks.map { Next.Run(DndFrame.AttackRoll(it.foe.id, it.action, frame.actor)) } +
                    Next.Run(DndFrame.FinishMove(frame.actor, frame.to, reach.feet)) + Next.Run(DndFrame.CheckCombatEnd),
            )
        }
        is DndFrame.FinishMove -> {
            val walker = state.actors[frame.actor]
            val stopped = state.combat == null || walker == null || walker.isDown || walker.isDead ||
                (frame.feet > 0 && walker.feetLeft(state, rulebook) <= 0)
            if (stopped) {
                SystemResult()
            } else {
                SystemResult(events = listOf(Occurrence.Own(DndEvent.Moved(frame.actor, frame.to, frame.feet))))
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
        is DndFrame.AttackRoll -> attackRolled(state, frame, dice)
        is DndFrame.Reroll -> SystemResult(
            events = listOf(Occurrence.Own(DndEvent.InspirationSpent(frame.attacker))),
            next = listOf(Next.Run(DndFrame.AttackRoll(frame.attacker, frame.action, frame.target))),
        )
        is DndFrame.KeepTheMiss -> SystemResult()
        is DndFrame.AfterAction -> if (state.actors.getValue(frame.actor).keepsActing(state)) SystemResult() else endTurn(state)
        is DndFrame.ApplyHit -> SystemResult(
            events = state.hit(frame.attacker, frame.action, frame.target, frame.critical, frame.edge, rulebook, dice),
            next = listOf(Next.Run(DndFrame.CheckCombatEnd)),
        )
        DndFrame.EndTurn -> endTurn(state)
        DndFrame.CheckCombatEnd -> fightOver(state, rulebook)
        is DndFrame.ChoosingGear -> SystemResult(next = listOf(Next.Ask(gearStep(frame, state, rulebook))))
        is DndFrame.Equip -> equipped(frame, state, rulebook)
        is DndFrame.Stow -> stowed(frame, state)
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
        DndEffect.ShortRest -> SystemResult(next = listOf(Next.Run(DndFrame.ShortRestStep)))
        DndEffect.LongRest -> SystemResult(next = listOf(Next.Run(DndFrame.FinishRest(Rest.Long))))
    }

    override fun holds(predicate: DndPredicate, state: DndState): Boolean = when (predicate) {
        DndPredicate.HasInspiration -> state.actors[ActorId.PLAYER]?.heroicInspiration ?: false
        is DndPredicate.HasGold -> state.gold >= predicate.atLeast
    }

    override fun applyEvent(state: DndState, event: DndEvent): DndState = state.apply(event)

    /**
     * The choice of character is never the policy's: only the player chooses one. A creature the player doesn't control
     * ends its turn where it may, and otherwise does the first thing it can; where to move is the tactics' to choose,
     * so until then it takes the first square offered. After a find it puts on what makes its character better, and at
     * a shop it leaves; in a Short Rest it spends Hit Dice while hurt, then changes gear when that makes its character
     * better.
     */
    override fun decidePolicy(decision: Decision<DndFrame, DndResume>, state: DndState, dice: Dice): Option.Id =
        when (val asked = decision.resume) {
            is ChooseCharacter -> error("The player chooses their own character")
            is TurnOf -> (asked.choices.find { it == TurnChoice.Pass } ?: asked.choices.first()).option.id
            is MoveTo -> asked.options.first().id
            is MissedAttack -> asked.options.first().id
            is GearChoice -> gearPolicy(asked, state, rulebook)
            is ShopChoice -> ShopChoice.LEAVE.id
            is ShortRestChoice -> shortRestPolicy(asked, state, rulebook)
        }

    /**
     * Until the player has a character, choosing one is all there is to do. In a fight, whoever's turn it is acts: a
     * dying creature rolls its Death Saving Throw, and any other may attack, drink a potion it has at hand while hurt,
     * move while it has somewhere to go, stand up or take a tactic, run from a fight the story lets the party run from
     * (the player alone, and not while Incapacitated), or end its turn.
     */
    override fun nextDecision(state: DndState): Decision<DndFrame, DndResume>? {
        val player = state.actors[ActorId.PLAYER] ?: return null
        if (player.build == null) {
            val choice = ChooseCharacter(rulebook.pregens)
            return Decision(CHOOSE_CHARACTER, ActorId.PLAYER, "Choose your character.", choice.options, choice)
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
        val fleeing = if (actor.id == ActorId.PLAYER && combat.options.canFlee && !actor.isIncapacitated) {
            listOf(TurnChoice.Flee(state.provokedByFleeing(actor, rulebook).size))
        } else {
            emptyList()
        }
        val turn = TurnOf(
            actor.id,
            actor.withDrinks(attacking(actor, state), rulebook) + moving + actor.tactics(state, rulebook) + fleeing +
                TurnChoice.Pass,
        )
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
     * left with something that costs one, its Bonus Action left with a tactic it may take with it or a potion at hand,
     * or somewhere to move.
     */
    private fun Actor.keepsActing(state: DndState): Boolean {
        val canAct = budget.action && knownActions(rulebook).any { it.cost == KnownAction.Cost.Action }
        val canTakeTactic = budget.bonusAction && (bonusTactics(rulebook).isNotEmpty() || hasPotionAtHand(rulebook))
        return (canAct || canTakeTactic || squaresToMove(state, rulebook).isNotEmpty()) && !isDown && !isIncapacitated
    }

    /** The attacks [actor] can make: none while it is Incapacitated. */
    private fun attacking(actor: Actor, state: DndState): List<TurnChoice.Use> =
        if (actor.isIncapacitated) emptyList() else actor.attacks(state, rulebook)

    /**
     * The attack roll, reported. A hit is dealt next, at whoever the attack went to; the player missing with Heroic
     * Inspiration is asked whether to spend it on a reroll.
     */
    private fun attackRolled(state: DndState, frame: DndFrame.AttackRoll, dice: Dice): Result {
        val rolled = state.attackRoll(frame.attacker, frame.action, frame.target, rulebook, dice)
            ?: return SystemResult()
        val report = rolled.report
        val reported = listOf(Occurrence.Own(report))
        val outcome = when (val against = report.against) {
            is DndEvent.RollReported.Against.Attack -> against.outcome
            is DndEvent.RollReported.Against.Check -> error("An attack roll is reported against its target")
        }
        when (outcome) {
            is AttackOutcome.Hit -> {
                val hit = DndFrame.ApplyHit(frame.attacker, frame.action, rolled.target, outcome.critical, rolled.edge)
                return SystemResult(events = reported, next = listOf(Next.Run(hit)))
            }
            AttackOutcome.Miss -> Unit
        }
        val attacker = state.actors.getValue(frame.attacker)
        if (attacker.id != ActorId.PLAYER || !attacker.heroicInspiration) return SystemResult(events = reported)
        // The reroll is at whoever the attack went to, which may not be the creature first aimed at.
        val missed = MissedAttack(frame.attacker, frame.action, rolled.target)
        val asked = Decision(
            "dnd5.5e:inspiration:${attacker.id.value}",
            attacker.id,
            "${attacker.id.value} misses. Spend Heroic Inspiration to reroll?",
            missed.options,
            missed,
        )
        return SystemResult(events = reported, next = listOf(Next.Ask(asked)))
    }

    /** Where [actor] moves: the squares beside its nearest standing foe first, then the cheapest, or nowhere. */
    private fun whereTo(state: DndState, actor: ActorId): Decision<DndFrame, DndResume> {
        val mover = state.actors.getValue(actor)
        val combat = checkNotNull(state.combat) { "Moving outside a fight" }
        val foes = state.actors.values.filter { it.side != mover.side && !it.isDown }
            .mapNotNull { combat.placement.positions[it.id] }
        val nearest = { square: Square -> foes.minOfOrNull { square.feetTo(it) } ?: Int.MAX_VALUE }
        val reaches = mover.squaresToMove(state, rulebook).sortedWith(compareBy({ nearest(it.square) }, { it.feet }))
        val choice = MoveTo(actor, reaches)
        return Decision(
            "dnd5.5e:moveTo:${actor.value}:${combat.moved(actor)}",
            actor,
            "Where does ${actor.value} move?",
            choice.options,
            choice,
        )
    }

    /** The turn passes on; a fight whose tenth round in a row with no one hurt has just begun ends as a stand-off. */
    private fun endTurn(state: DndState): Result {
        val combat = state.combat ?: return SystemResult()
        val passed = Occurrence.Own(DndEvent.TurnAdvanced)
        val calm = state.apply(DndEvent.TurnAdvanced).combat?.calmRounds ?: 0
        if (calm < STAND_OFF_ROUNDS) return SystemResult(listOf(passed))
        return SystemResult(listOf(passed) + standOff(combat))
    }

    private companion object {
        val SUCCESS = Outcomes.Key("success")
        val FAILURE = Outcomes.Key("failure")

        val DIFFICULTY_OPTIONS = mapOf(
            Difficulty.Story to Option(Option.Id("story"), "Story"),
            Difficulty.Normal to Option(Option.Id("normal"), "Normal"),
            Difficulty.Hard to Option(Option.Id("hard"), "Hard"),
        )

        val DIFFICULTY = SystemSetting(
            SystemSetting.Id("difficulty"),
            "Difficulty",
            Difficulty.entries.map { DIFFICULTY_OPTIONS.getValue(it) },
            DIFFICULTY_OPTIONS.getValue(Difficulty.Normal).id,
        )

        val DEFINITION = SystemDefinition(
            id = PluginId.of("dnd5.5e"),
            version = Version.of("1.0.0"),
            sdk = CaretRange.of("^1"),
            outcomes = Outcomes(listOf(SUCCESS, FAILURE)),
            // Nothing reads the content kinds yet: the content adapter that will is still to come.
            contentKinds = emptyMap(),
            settings = listOf(DIFFICULTY),
        )

        const val CHOOSE_CHARACTER = "dnd5.5e:chooseCharacter"
    }
}

/** A party member as the run starts: no character, 1 Hit Point, a whole turn, and nothing carried. */
private fun freshPlayer(id: ActorId) = Actor(
    id = id,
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
)
