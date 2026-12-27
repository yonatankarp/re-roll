package com.yonatankarp.reroll.dnd.rulebook

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.DndSystem
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.dice.RngState
import com.yonatankarp.reroll.kernel.dice.SeededDice
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.RunSetup
import com.yonatankarp.reroll.kernel.system.SystemResult

// The shipped wizard pregen played as the engine plays it: a story's effect applied, then the frames it gives run off
// a stack, each decision answered as the test says, by the rules' policy unless it says otherwise.

val SHIPPED_RULES = DndSystem(goblinAmbushRulebook)

val SHIPPED_WIZARD: Pregen = goblinAmbushRulebook.pregens.single { it.id.toString() == "srd52:pregen/wizard" }

val SHIPPED_FIGHTER: Pregen = goblinAmbushRulebook.pregens.single { it.id.toString() == "srd52:pregen/fighter" }

/** The shipped Wizard class, the one the wizard pregen takes. */
val WIZARD_CLASS: CharacterClass = SHIPPED_WIZARD.build.levels.first().characterClass

/** How a test answers a decision, in the state it is asked in. */
typealias Answering = (Decision<DndFrame, DndResume>, DndState) -> Option.Id?

/** What playing an effect out gave: the state after, each decision asked with the answer given, and the events. */
class Played(val state: DndState, val asked: List<Pair<Decision<DndFrame, DndResume>, Option.Id>>, val events: List<DndEvent>)

/** A run with the player as [player] and a companion as each of [companions], in that order. */
fun aRunAs(player: Pregen, vararg companions: Pregen): DndState {
    val dice = SeededDice(RngState.fromSeed("312"))
    val members = listOf(RunSetup.Member(ActorId.PLAYER, "You", RunSetup.Member.Role.Player)) +
        companions.mapIndexed { index, _ -> RunSetup.Member(ActorId("ally-$index"), "Ally $index", RunSetup.Member.Role.Companion) }
    val run = SHIPPED_RULES.createRun(RunSetup(emptyMap(), members, dice))
    return (listOf(player) + companions).zip(members).fold(run) { state, (pregen, member) ->
        SHIPPED_RULES.applyEvent(state, DndEvent.CharacterChosen(member.id, pregen.build, emptyList(), pregen.build.maxHp, pregen.id))
    }
}

/** [effect] played out from this state, each decision answered by [answer], or where it gives none, by the policy. */
fun DndState.playing(effect: DndEffect, answer: Answering = { _, _ -> null }): Played {
    val dice = SeededDice(RngState.fromSeed("312"))
    return played(SHIPPED_RULES.applyEffect(effect, this, dice), dice, answer)
}

/** [effect] played out [times] times in turn, each decision answered by the policy. */
fun DndState.playing(effect: DndEffect, times: Int): DndState = (1..times).fold(this) { state, _ -> state.playing(effect).state }

private fun DndState.played(
    result: SystemResult<DndEvent, DndFrame, DndResume>,
    dice: SeededDice,
    answer: Answering,
): Played {
    val events = result.events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.toMutableList()
    var state = events.fold(this) { state, event -> SHIPPED_RULES.applyEvent(state, event) }
    val asked = mutableListOf<Pair<Decision<DndFrame, DndResume>, Option.Id>>()
    val stack = ArrayDeque(result.next.reversed())
    while (stack.isNotEmpty()) {
        when (val step = stack.removeLast()) {
            is Next.Run -> {
                val ran = SHIPPED_RULES.runFrame(step.frame, state, dice)
                val own = ran.events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }
                events += own
                state = own.fold(state) { before, event -> SHIPPED_RULES.applyEvent(before, event) }
                stack.addAll(ran.next.reversed())
            }
            is Next.Ask -> {
                val given = answer(step.decision, state) ?: SHIPPED_RULES.policy(step.decision, state, dice)
                asked += step.decision to given
                stack.addLast(Next.Run(step.decision.answered(given)))
            }
        }
    }
    return Played(state, asked, events)
}

/** The player's character. */
val DndState.player: CharacterBuild get() = checkNotNull(actors.getValue(ActorId.PLAYER).build)
