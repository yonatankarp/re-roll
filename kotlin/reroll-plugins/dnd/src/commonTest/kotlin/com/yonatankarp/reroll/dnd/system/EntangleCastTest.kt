package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Casting Entangle at 12,5 from the wizard on 5,5: its ground spans columns 11 to 14 of rows 4 to 7 and is roughened
// first, then each creature in it saves in the Initiative order.

private val AIMED = Square(12, 5)

/** Two goblins in the cube, `g1` on 12,5 and `g2` on 13,6. */
private fun twoGoblinsInIt() = theEntanglingWizardAmong(aGoblin(goblinNumbered(1)) to Square(12, 5), aGoblin(goblinNumbered(2)) to Square(13, 6))

/** Entangle aimed at [square] on d20s showing [faces]: its saves, and what it leaves. */
private fun DndState.entangling(square: Square, vararg faces: Int): List<Occurrence<DndEvent>> =
    played(entangleAimedAt(square), *faces).events.filter {
        it is Occurrence.Own && (it.event is DndEvent.RollReported || it.event is DndEvent.EffectAdded)
    }

class EntangleCastTest {
    @Test
    fun `it spends the slot, holds the wizard's concentration, roughens the ground, and each goblin saves, one failing restrained`() {
        // Given
        val fight = twoGoblinsInIt()
        val expected = ENTANGLE_PAID + ENTANGLE_HELD + roughened(AIMED) + savingAgainstEntangle(goblinNumbered(1), 5, 4) +
            entangled(goblinNumbered(1)) + savingAgainstEntangle(goblinNumbered(2), 15, 14)

        // When
        val actual = fight.played(entangleAimedAt(AIMED), 5, 15).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every goblin saving leaves the ground roughened and no one held`() {
        // Given
        val fight = twoGoblinsInIt()
        val expected = listOf(
            roughened(AIMED), savingAgainstEntangle(goblinNumbered(1), 19, 18), savingAgainstEntangle(goblinNumbered(2), 18, 17),
        )

        // When
        val actual = fight.entangling(AIMED, 19, 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend in the cube saves too and is held on a failure`() {
        // Given
        val fight = theEntanglingWizardAmong(aGoblin(goblinNumbered(1)) to Square(12, 5), anAlly() to Square(13, 5))
        val expected = listOf(
            roughened(AIMED), savingAgainstEntangle(goblinNumbered(1), 2, 1), entangled(goblinNumbered(1)),
            savingAgainstEntangle(ALLY, 2, 7), entangled(ALLY),
        )

        // When
        val actual = fight.entangling(AIMED, 2, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aimed over the wizard itself it catches only the goblin, never its caster`() {
        // Given
        val fight = theEntanglingWizardAmong(aGoblin(goblinNumbered(1)) to Square(6, 5))
        val expected = listOf(roughened(THE_WIZARDS_SQUARE), savingAgainstEntangle(goblinNumbered(1), 2, 1), entangled(goblinNumbered(1)))

        // When
        val actual = fight.entangling(THE_WIZARDS_SQUARE, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin on the cube's south-east corner is caught and one a square past it is not`() {
        // Given
        val fight = theEntanglingWizardAmong(aGoblin(goblinNumbered(1)) to Square(14, 7), aGoblin(goblinNumbered(2)) to Square(15, 7))
        val expected = listOf(roughened(AIMED), savingAgainstEntangle(goblinNumbered(1), 2, 1), entangled(goblinNumbered(1)))

        // When
        val actual = fight.entangling(AIMED, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin on the cube's north-west corner is caught and one a square past it is not`() {
        // Given
        val fight = theEntanglingWizardAmong(aGoblin(goblinNumbered(1)) to Square(11, 4), aGoblin(goblinNumbered(2)) to Square(10, 4))
        val expected = listOf(roughened(AIMED), savingAgainstEntangle(goblinNumbered(1), 2, 1), entangled(goblinNumbered(1)))

        // When
        val actual = fight.entangling(AIMED, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin behind a wall from the square aimed at is not caught`() {
        // Given
        val walls = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(11, 6), Square(12, 6), Square(13, 6)))
        val fight = anArena(
            anEntanglingWizard() to THE_WIZARDS_SQUARE, aGoblin(goblinNumbered(1)) to Square(12, 7),
            aGoblin(goblinNumbered(2)) to Square(14, 5), terrain = walls,
        )
        val expected = listOf(roughened(AIMED), savingAgainstEntangle(goblinNumbered(2), 2, 1), entangled(goblinNumbered(2)))

        // When
        val actual = fight.entangling(AIMED, 2)

        // Then
        assertEquals(expected, actual)
    }
}
