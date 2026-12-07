package com.yonatankarp.reroll.run.fixtures

import com.yonatankarp.reroll.fixtures.d6.D6Check
import com.yonatankarp.reroll.fixtures.d6.D6Encounter
import com.yonatankarp.reroll.fixtures.d6.D6System
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.HasLuck
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.check.CheckResult
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.decision.Resume
import com.yonatankarp.reroll.kernel.dice.Dice
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.event.SystemEvent
import com.yonatankarp.reroll.kernel.frame.SystemFrame
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.system.GameSystem
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemDefinition
import com.yonatankarp.reroll.kernel.system.SystemResult
import com.yonatankarp.reroll.kernel.system.SystemState
import com.yonatankarp.reroll.kernel.version.CaretRange
import com.yonatankarp.reroll.kernel.version.Version

/** The one the player fights in a skirmish, whose every answer the rule system gives. */
internal val MONSTER = ActorId("monster")

internal val ACT = Option.Id("act")
internal val WAIT = Option.Id("wait")
internal val BLOCK = Option.Id("block")
internal val TAKE = Option.Id("take")

/**
 * A skirmish as it stands: who acts in what [order], whose turn it is ([index]), how many [rounds] are left, how
 * many blows were blocked and how many hit in it, and the player's [companions], who fight beside the player.
 */
internal data class Bout(
    val order: List<ActorId>,
    val index: Int,
    val rounds: Int,
    val blocks: Int,
    val hits: Int,
    val companions: List<ActorId> = emptyList(),
) : SystemState

internal sealed interface Fought : SystemEvent {
    /** The fight began: the player, then each companion, then the monster, for two rounds. */
    data object Began : Fought

    /** The turn passes to whoever acts next, and a new round begins after the last of them. */
    data object NextActor : Fought

    data object Blocked : Fought

    data object Hit : Fought
}

internal sealed interface Move : SystemFrame {
    /** [actor] takes their turn: attacks when [attacks], and lets it pass otherwise. */
    data class Act(val actor: ActorId, val attacks: Boolean) : Move

    /** [actor] meets a blow: blocks it when [blocks], and takes it otherwise. */
    data class Reacted(val actor: ActorId, val blocks: Boolean) : Move
}

/** What the skirmish asked about: whose turn it was, or who had a blow to meet. */
internal sealed interface Cue : Resume<Move> {
    data class Turn(val actor: ActorId) : Cue {
        override fun answered(answer: Option.Id): Move = Move.Act(actor, answer == ACT)
    }

    data class Reaction(val actor: ActorId) : Cue {
        override fun answered(answer: Option.Id): Move = Move.Reacted(actor, answer == BLOCK)
    }
}

/** [actor]'s turn with [rounds] rounds left. */
internal fun turnOf(actor: ActorId, rounds: Int) = Decision(
    "turns:turn:${actor.value}:$rounds", actor, "${actor.value}'s turn",
    listOf(Option(ACT, "Act"), Option(WAIT, "Wait")), Cue.Turn(actor),
)

/** A blow [actor] has to meet. */
internal fun reactionOf(actor: ActorId) = Decision(
    "turns:reaction:${actor.value}", actor, "Block?", listOf(Option(BLOCK, "Block"), Option(TAKE, "Take it")),
    Cue.Reaction(actor),
)

/** What the skirmish answered for an actor it plays: the decision's id, the fight as it stood, and the d6 it rolled. */
internal data class Policed(val decision: String, val bout: Bout, val rolled: Int?)

/**
 * A rule system for the run's tests that fights in turns, with d6's checks, encounters, effects and predicates for
 * its adventures. An encounter begins a fight of two rounds, the player's companions fighting beside the player; on
 * a turn the actor attacks or waits, an attack asks the other side how they meet it, and a blow met rolls a d6. The
 * answers of the monster and the companions are its policy: on its turn the monster attacks until two blows have
 * been blocked, and waits after; it rolls a d6 to meet a blow, and blocks it when it rolls above the blows that have
 * hit; a companion rolls a d6 on its turn, and attacks when it rolls above 3. It remembers each answer it gave. A skirmish that [routs] the party tells of
 * the party's defeat as an encounter starts, unless the adventure has planned for a defeat, when it ends the
 * encounter in one; a monster that [cheats] answers with none of the options.
 */
internal class Skirmish(
    private val routs: Boolean = false,
    private val cheats: Boolean = false,
) : GameSystem<Bout, D6Check, D6Encounter, Move, GainLuck, HasLuck, Fought, Cue>(
    SystemDefinition(
        PluginId.of("turns"), Version.of("1.0.0"), CaretRange.of("^1"), D6System.definition.outcomes, emptyMap(),
    ),
) {
    private val answered = mutableListOf<Policed>()

    /** Each answer the skirmish gave for the actors it plays, in turn. */
    val policed: List<Policed> get() = answered.toList()

    override fun createRun(setup: RunSetup) = Bout(
        emptyList(), 0, 0, 0, 0,
        setup.party.filter { it.role == RunSetup.Member.Role.Companion }.map { it.id },
    )

    override fun decideCheck(asked: D6Check, state: Bout, dice: Dice): CheckResult<Fought, Move, Cue> =
        error("A skirmish has no checks")

    override fun applyEffect(effect: GainLuck, state: Bout, dice: Dice): SystemResult<Fought, Move, Cue> =
        error("A skirmish has no effects")

    override fun holds(predicate: HasLuck, state: Bout): Boolean = error("A skirmish has no conditions")

    override fun startEncounter(encounter: D6Encounter, options: Encounter.Options, state: Bout, dice: Dice):
        SystemResult<Fought, Move, Cue> = when {
        !routs -> SystemResult(listOf(Occurrence.Own(Fought.Began)))
        options.defeatContinues ->
            SystemResult(listOf(Occurrence.Told(NarrativeEvent.EncounterEnded(encounter.id, Encounter.Outcome.Defeat))))
        else -> SystemResult(listOf(Occurrence.Told(NarrativeEvent.PartyDefeated)))
    }

    override fun runFrame(frame: Move, state: Bout, dice: Dice): SystemResult<Fought, Move, Cue> = when (frame) {
        is Move.Act -> if (frame.attacks) {
            SystemResult(next = listOf(Next.Ask(reactionOf(if (frame.actor == MONSTER) ActorId.PLAYER else MONSTER))))
        } else {
            SystemResult(listOf(Occurrence.Own(Fought.NextActor)))
        }
        is Move.Reacted -> {
            dice.roll(6)
            val met = if (frame.blocks) Fought.Blocked else Fought.Hit
            SystemResult(listOf(Occurrence.Own(met), Occurrence.Own(Fought.NextActor)))
        }
    }

    override fun applyEvent(state: Bout, event: Fought): Bout = when (event) {
        Fought.Began ->
            Bout(listOf(ActorId.PLAYER) + state.companions + MONSTER, 0, 2, state.blocks, state.hits, state.companions)
        Fought.NextActor -> if (state.index + 1 >= state.order.size) {
            state.copy(index = 0, rounds = state.rounds - 1)
        } else {
            state.copy(index = state.index + 1)
        }
        Fought.Blocked -> state.copy(blocks = state.blocks + 1)
        Fought.Hit -> state.copy(hits = state.hits + 1)
    }

    override fun nextDecision(state: Bout): Decision<Move, Cue>? =
        state.order.getOrNull(state.index)?.takeIf { state.rounds > 0 }?.let { turnOf(it, state.rounds) }

    override fun decidePolicy(decision: Decision<Move, Cue>, state: Bout, dice: Dice): Option.Id {
        val (answer, rolled) = when (decision.resume) {
            is Cue.Turn -> if (decision.actor == MONSTER) {
                (if (state.blocks < 2) ACT else WAIT) to null
            } else {
                dice.roll(6).let { (if (it > 3) ACT else WAIT) to it }
            }
            is Cue.Reaction -> dice.roll(6).let { (if (it > state.hits) BLOCK else TAKE) to it }
        }
        answered += Policed(decision.id, state, rolled)
        return if (cheats) CHEAT else answer
    }
}

// An answer no decision of the skirmish offers.
private val CHEAT = Option.Id("flee")
