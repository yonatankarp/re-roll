package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.CharacterBuild
import com.yonatankarp.reroll.dnd.character.CharacterClass
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.rest.RestStart
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.SystemResult

// Preparing spells from a spellbook: the player's character chooses which of its book's spells it has ready, a spell
// for each one more it prepares after a level, and may change them after a Long Rest. A companion keeps the book's
// first so many, which it learned in the order it rates them.

private typealias Prepared = SystemResult<DndEvent, DndFrame, DndResume>

/**
 * What [step] asks the player's character: after a level, a spell of its book to prepare while it prepares fewer than
 * its classes' tables say; after a Long Rest, whether to change its prepared spells while its book holds more. Nothing
 * for a character with no spellbook, nor for a creature no longer in the run.
 */
internal fun DndState.prepareStepped(step: DndFrame.PrepareStep): Prepared {
    val actor = actors[step.actor] ?: return SystemResult()
    val build = actor.build ?: return SystemResult()
    val prepared = build.preparedWith(actor.prepared)
    val unprepared = build.book().filter { it !in prepared }
    if (unprepared.isEmpty()) return SystemResult()
    val asked = when (step.reason) {
        DndFrame.PrepareStep.Reason.Levelled -> {
            val count = build.classes.sumOf(build::preparedCount)
            if (prepared.size >= count) return SystemResult()
            PrepareChoice(actor.id, PrepareChoice.Mode.Fill) to PrepareChoice.spellOptions(unprepared)
        }
        DndFrame.PrepareStep.Reason.LongRest ->
            PrepareChoice(actor.id, PrepareChoice.Mode.Change) to PrepareChoice.changeOptions(prepared)
    }
    val (choice, options) = asked
    return SystemResult(next = listOf(Next.Ask(Decision(choice.key, actor.id, choice.prompt, options, choice))))
}

/**
 * The player's character is asked which spell of its book it does not have prepared goes in place of [step]'s.
 * Nothing, as a damaged save could ask, for a creature no longer in the run, one with no character, a spell it has
 * not prepared, or a book holding nothing more to prepare.
 */
internal fun DndState.prepareReplaced(step: DndFrame.PrepareReplace): Prepared {
    val actor = actors[step.actor] ?: return SystemResult()
    val build = actor.build ?: return SystemResult()
    val prepared = build.preparedWith(actor.prepared)
    val unprepared = build.book().filter { it !in prepared }
    if (step.replacing !in prepared || unprepared.isEmpty()) return SystemResult()
    val choice = PrepareChoice(actor.id, PrepareChoice.Mode.Replace(step.replacing))
    val options = PrepareChoice.spellOptions(unprepared)
    return SystemResult(next = listOf(Next.Ask(Decision(choice.key, actor.id, choice.prompt, options, choice))))
}

/**
 * The spell of [pick] prepared, in place of the one it replaces or as one more, told with all the character now has
 * prepared; then it is asked again for the same reason. Nothing, as a damaged save could ask, for a creature no longer
 * in the run, one with no character, or a pick its book can't have ready: a spell it does not hold or has prepared,
 * one more than its tables prepare, or one more after a Long Rest, which only swaps.
 */
internal fun DndState.preparePicked(pick: DndFrame.PreparePick): Prepared {
    val actor = actors[pick.actor] ?: return SystemResult()
    val build = actor.build ?: return SystemResult()
    val prepared = build.preparedWith(actor.prepared)
    val now = when (pick.reason) {
        DndFrame.PrepareStep.Reason.Levelled -> if (pick.replacing == null) prepared + pick.spell else null
        DndFrame.PrepareStep.Reason.LongRest ->
            pick.replacing?.takeIf { it in prepared }?.let { replacing -> prepared.map { if (it == replacing) pick.spell else it } }
    }
    if (now == null || !build.prepares(now)) return SystemResult()
    return SystemResult(
        events = listOf(Occurrence.Own(DndEvent.SpellsPrepared(actor.id, now))),
        next = listOf(Next.Run(DndFrame.PrepareStep(actor.id, pick.reason))),
    )
}

/**
 * What the player's character prepares before taking a level of [taken], a class with a spellbook, told so the level's
 * new spells are its to prepare: those its [build] prepares by default, none for a first level in the class, the first
 * time; nothing once it has chosen.
 */
internal fun Actor.preparedBeforeLevel(build: CharacterBuild, taken: CharacterClass): List<Occurrence<DndEvent>> =
    if (prepared != null || taken.spellbook.isEmpty()) {
        emptyList()
    } else {
        listOf(Occurrence.Own(DndEvent.SpellsPrepared(id, build.preparedWith(null))))
    }

/**
 * After a Long Rest the player's character began, it is asked whether to change its prepared spells; one that began no
 * rest, set apart or at 0 Hit Points, finished none and is asked nothing. After a Short Rest, nothing.
 */
internal fun preparingAfter(rest: Rest, start: RestStart): List<Next<DndFrame, DndResume>> = when (rest) {
    Rest.Long -> listOfNotNull(
        ActorId.PLAYER.takeIf { it in start.members }
            ?.let { Next.Run(DndFrame.PrepareStep(it, DndFrame.PrepareStep.Reason.LongRest)) },
    )
    Rest.Short -> emptyList()
}

/** The policy's answer: the first spell offered to prepare, and keeping the prepared spells after a Long Rest. */
internal fun preparePolicy(asked: PrepareChoice, options: List<Option>): Option.Id = when (asked.mode) {
    PrepareChoice.Mode.Fill, is PrepareChoice.Mode.Replace -> options.first().id
    PrepareChoice.Mode.Change -> PrepareChoice.KEEP.id
}

/** Every spell its classes' spellbooks hold, in the order learned. */
private fun CharacterBuild.book(): List<Spell.Id> = classes.flatMap(::bookOf).map { it.id }
