package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Answering Alert's question: keeping its place changes nothing, and a swap with an ally trades their places in the
// Initiative order.

private val FIRST = ActorId("companion-1")
private val SECOND = ActorId("companion-2")
private val THIRD = ActorId("companion-3")

private val THE_QUESTION = InitiativeSwap(ActorId.PLAYER, listOf(FIRST, SECOND, THIRD))

class InitiativeSwapAnsweredTest {
    @Test
    fun `keeping its place runs keeping its place`() {
        // Given
        val expected = DndFrame.KeepPlace

        // When
        val actual = THE_QUESTION.answered(Option.Id("decline"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `choosing an ally runs a swap with that ally`() {
        // Given
        val expected = DndFrame.SwapInitiative(ActorId.PLAYER, SECOND)

        // When
        val actual = THE_QUESTION.answered(Option.Id("companion-2"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally not offered is no answer`() {
        // Given
        val expected = "Not an ally to swap Initiative with: goblin"

        // When
        val actual = assertFailsWith<IllegalArgumentException> { THE_QUESTION.answered(Option.Id("goblin")) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a swap tells that the two traded places`() {
        // Given
        val fight = aFight(fighter(ActorId.PLAYER), fighter(FIRST))
        val expected = listOf(Occurrence.Own(DndEvent.InitiativeSwapped(ActorId.PLAYER, FIRST)))

        // When
        val actual = THE_RULES.runFrame(DndFrame.SwapInitiative(ActorId.PLAYER, FIRST), fight, noDice()).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeping its place tells nothing`() {
        // Given
        val fight = aFight(fighter(ActorId.PLAYER), fighter(FIRST))
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = THE_RULES.runFrame(DndFrame.KeepPlace, fight, noDice()).events

        // Then
        assertEquals(expected, actual)
    }
}
