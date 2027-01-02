package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.rest.Rest
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A wand regains 1d6 + 1 of its spent charges at dawn, which comes as a Long Rest ends: copy by copy in the order the
// fighter carries them, each rolling its own die, and never more than it spent.

private val PLAYER = ActorId.PLAYER

// A run as the fighter carrying two humming wands, having spent [spent] charges from each in turn.
private fun carryingWands(vararg spent: Int, hp: Int? = null): DndState = aRunAs(SRD_FIGHTER, WAND_RULES).withPlayer {
    val carrying = it.copy(inventory = Actor.Inventory(spent.map { A_HUMMING_WAND }, emptyList()), chargesSpent = mapOf(A_HUMMING_WAND to spent.toList()))
    if (hp == null) carrying else carrying.copy(hp = hp, deathSaves = Actor.DeathSaves(0, 3))
}

private fun List<Occurrence<DndEvent>>.owned(): List<DndEvent> = filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }

private fun DndState.regained(rest: Rest, vararg faces: Int): List<DndEvent> =
    restEnded(rest, restStart(), this, WAND_RULEBOOK, ScriptedDice(faces.toList())).owned().filterIsInstance<DndEvent.ChargesRegained>()

class ChargesAtDawnTest {
    @Test
    fun `each copy rolls in the order carried, the first kept to the five it spent`() {
        // Given
        val expected = listOf(DndEvent.ChargesRegained(PLAYER, A_HUMMING_WAND, 0, 5), DndEvent.ChargesRegained(PLAYER, A_HUMMING_WAND, 1, 2))

        // When
        val actual = carryingWands(5, 2).chargesRegainedAtDawn(WAND_RULEBOOK, ScriptedDice(listOf(6, 1))).owned()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each copy rolls its own die, a 1 regaining two and a 4 five`() {
        // Given
        val expected = listOf(DndEvent.ChargesRegained(PLAYER, A_HUMMING_WAND, 0, 2), DndEvent.ChargesRegained(PLAYER, A_HUMMING_WAND, 1, 5))

        // When
        val actual = carryingWands(6, 6).chargesRegainedAtDawn(WAND_RULEBOOK, ScriptedDice(listOf(1, 4))).owned()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a copy that spent none rolls no die`() {
        // Given
        val expected = listOf(DndEvent.ChargesRegained(PLAYER, A_HUMMING_WAND, 1, 3))

        // When
        val actual = carryingWands(0, 4).chargesRegainedAtDawn(WAND_RULEBOOK, ScriptedDice(listOf(2))).owned()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the end of a long rest regains a wand's charges`() {
        // Given
        val expected = listOf(DndEvent.ChargesRegained(PLAYER, A_HUMMING_WAND, 0, 3))

        // When
        val actual = carryingWands(4).regained(Rest.Long, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the end of a short rest regains none`() {
        // Given
        val expected = emptyList<DndEvent>()

        // When
        val actual = carryingWands(4).regained(Rest.Short)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead fighter's wand regains none`() {
        // Given
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = carryingWands(4, hp = 0).chargesRegainedAtDawn(WAND_RULEBOOK, ScriptedDice(listOf(2)))

        // Then
        assertEquals(expected, actual)
    }
}
