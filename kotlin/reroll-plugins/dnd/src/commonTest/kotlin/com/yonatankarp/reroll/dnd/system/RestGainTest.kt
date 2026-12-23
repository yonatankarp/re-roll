package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What each member gained over a whole rest, as the rest's frames carry how it began: the player at level 3 of
// fighter (three d10 Hit Dice, Constitution +2, 28 HP) spending over several answers, a companion in the closing one.

private val SPEND = Option.Id("spend")
private val FINISH = Option.Id("finish")
private val GEAR = Option.Id("gear")
private val DONE = Option.Id("done")

/**
 * The rest [effect] begins, played frame by frame as the engine plays it, the player giving [answers] in turn and the
 * dice showing [faces]: what each member healed and the Hit Dice it spent, as its Rested says.
 */
private fun DndState.rested(effect: DndEffect, answers: List<Option.Id>, faces: List<Int>): Map<ActorId, Pair<Int, Int>> {
    val dice = ScriptedDice(faces)
    val left = answers.toMutableList()
    val rested = mutableListOf<DndEvent.Rested>()
    var state = this
    val frames = ArrayDeque<Next<DndFrame, DndResume>>(applying(effect).next)
    while (frames.isNotEmpty()) {
        val frame = when (val next = frames.removeFirst()) {
            is Next.Run -> next.frame
            is Next.Ask -> next.decision.answered(left.removeFirst())
        }
        val result = state.running(frame, dice)
        state = state.after(result.events)
        rested += result.events.mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.Rested }
        result.next.reversed().forEach(frames::addFirst)
    }
    assertEquals(emptyList(), left, "Answers left over")
    return rested.associate { it.actor to (it.healed to it.hitDiceSpent) }
}

class RestGainTest {
    @Test
    fun `the player's hit dice spent over several answers, a gear change between them, count to its short rest`() {
        // Given
        val scaleMail = listOf(SrdItems.scaleMail)
        val run = aRunAs(SRD_FIGHTER).withFound(scaleMail, stowed = scaleMail).withPlayerAt(5, build = A_LEVEL_THREE_FIGHTER)
        val expected = mapOf(ActorId.PLAYER to (9 to 2))

        // When
        val actual = run.rested(DndEffect.ShortRest, listOf(SPEND, GEAR, DONE, SPEND, FINISH), faces = listOf(2, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion's hit dice spent in the closing answer count to its short rest, beside the player's`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(5, build = A_LEVEL_THREE_FIGHTER)
            .joinedBy(aCompanion("ally", A_LEVEL_THREE_FIGHTER, hp = 4, spent = hitDiceSpent(1)))
        val expected = mapOf(ActorId.PLAYER to (4 to 1), ActorId("ally") to (16 to 2))

        // When
        val actual = run.rested(DndEffect.ShortRest, listOf(SPEND, FINISH), faces = listOf(2, 3, 9))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a short rest that spends nothing gains nothing, though dice were spent before it`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(5, hitDiceSpent(1), A_LEVEL_THREE_FIGHTER)
        val expected = mapOf(ActorId.PLAYER to (0 to 0))

        // When
        val actual = run.rested(DndEffect.ShortRest, listOf(FINISH), faces = emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long rest heals each member up to its most and spends no hit die`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(5, hitDiceSpent(2), A_LEVEL_THREE_FIGHTER)
            .joinedBy(aCompanion("ally", A_LEVEL_THREE_FIGHTER, hp = 28))
        val expected = mapOf(ActorId.PLAYER to (23 to 0), ActorId("ally") to (0 to 0))

        // When
        val actual = run.rested(DndEffect.LongRest, emptyList(), faces = emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player's last hit die counts though the rest then goes on to the others without asking`() {
        // Given
        val run = aRunAs(SRD_FIGHTER).withPlayerAt(5, hitDiceSpent(2), A_LEVEL_THREE_FIGHTER)
        val expected = mapOf(ActorId.PLAYER to (4 to 1))

        // When
        val actual = run.rested(DndEffect.ShortRest, listOf(SPEND), faces = listOf(2))

        // Then
        assertEquals(expected, actual)
    }
}
