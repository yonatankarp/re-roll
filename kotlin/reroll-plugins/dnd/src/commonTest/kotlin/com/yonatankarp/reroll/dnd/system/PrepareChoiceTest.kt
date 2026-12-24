package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.spellcasting.MAGIC_MISSILE
import com.yonatankarp.reroll.dnd.spellcasting.SHIELD
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// The player's answer to what to prepare of its spellbook: the spell picked prepared, as one more after a level or in
// place of another after a Long Rest; keeping what is prepared; or replacing a prepared spell, asked what goes in its
// place.
class PrepareChoiceTest {
    private val shield = Option.Id(SHIELD.id.toString())

    @Test
    fun `a spell picked after a level is prepared as one more, then the level asks again`() {
        // Given
        val choice = PrepareChoice(ActorId.PLAYER, PrepareChoice.Mode.Fill)
        val expected = DndFrame.PreparePick(ActorId.PLAYER, DndFrame.PrepareStep.Reason.Levelled, SHIELD.id, null)

        // When
        val actual = choice.answered(shield)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell picked in place of another is prepared in its place, then the long rest asks again`() {
        // Given
        val choice = PrepareChoice(ActorId.PLAYER, PrepareChoice.Mode.Replace(MAGIC_MISSILE.id))
        val expected = DndFrame.PreparePick(ActorId.PLAYER, DndFrame.PrepareStep.Reason.LongRest, SHIELD.id, MAGIC_MISSILE.id)

        // When
        val actual = choice.answered(shield)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeping the prepared spells after a long rest changes nothing`() {
        // Given
        val choice = PrepareChoice(ActorId.PLAYER, PrepareChoice.Mode.Change)
        val expected = DndFrame.CarryOn

        // When
        val actual = choice.answered(PrepareChoice.KEEP.id)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `replacing a prepared spell asks what to prepare in its place`() {
        // Given
        val choice = PrepareChoice(ActorId.PLAYER, PrepareChoice.Mode.Change)
        val expected = DndFrame.PrepareReplace(ActorId.PLAYER, MAGIC_MISSILE.id)

        // When
        val actual = choice.answered(Option.Id("replace:${MAGIC_MISSILE.id}"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the player replacing a prepared spell is asked what to prepare in place of it`() {
        // Given
        val choice = PrepareChoice(ActorId.PLAYER, PrepareChoice.Mode.Replace(MAGIC_MISSILE.id))
        val expected = "Prepare in place of srd52:spell/magic-missile."

        // When
        val actual = choice.prompt

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer naming no spell is refused`() {
        // Given
        val choice = PrepareChoice(ActorId.PLAYER, PrepareChoice.Mode.Fill)
        val expected = "Not a spell: shield"

        // When
        val actual = assertFailsWith<Refusal> { choice.answered(Option.Id("shield")) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each way of asking is told apart from the others and from another actor's`() {
        // Given
        val choices = listOf(PrepareChoice.Mode.Fill, PrepareChoice.Mode.Change, PrepareChoice.Mode.Replace(SHIELD.id))
            .flatMap { mode -> listOf(PrepareChoice(ActorId.PLAYER, mode), PrepareChoice(ActorId("ally"), mode)) }
        val expected = choices.size

        // When
        val actual = choices.map { it.key }.toSet().size

        // Then
        assertEquals(expected, actual)
    }
}
