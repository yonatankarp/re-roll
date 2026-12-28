package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.spellcasting.ENTANGLE
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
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
    fun `a goblin behind a wall from the cube's face toward the wizard is not caught`() {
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

    // #285: a cube of rough ground spreads from its face toward the caster, not from the square aimed at.
    @Test
    fun `it spreads from its face toward the wizard, so a goblin walled off from that face is spared though the square aimed at sees it`() {
        // Given: aimed at 13,5, the ground spans columns 12 to 15 of rows 4 to 7 and spreads from 12,5 or 12,6 on its
        // west face; walls on 12,4, 12,5 and 12,6 stand in the way of every line from either to a goblin on 14,5, a
        // corner of the square aimed at; a second goblin on 12,7 is in sight of 12,6
        val walls = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(12, 4), Square(12, 5), Square(12, 6)))
        val fight = anArena(
            anEntanglingWizard() to THE_WIZARDS_SQUARE, aGoblin(goblinNumbered(1)) to Square(14, 5),
            aGoblin(goblinNumbered(2)) to Square(12, 7), terrain = walls,
        )
        val wizard = fight.actors.getValue(ActorId.PLAYER)
        val expected = listOf(goblinNumbered(2))

        // When
        val actual = fight.caughtBy(wizard, ENTANGLE, wizard.areaSpell(ENTANGLE.id).area, Square(13, 5), ARENA_RULEBOOK).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    // #285: a cube round its caster spreads from a point on one of its faces, never from inside it, so it catches no
    // more than the best point of any face would.
    @Test
    fun `aimed round the wizard it catches the six the best point on its faces sees, not all seven`() {
        // Given: the wizard on 5,4 aims at 4,4, so the ground spans columns and rows 3 to 6; walls on 3,3, 5,3, 6,4, 5,5,
        // 5,6 and 4,6 and seven goblins among them, of whom no point on the cube's faces sees more than six, though
        // the corner 6,4 inside it sees all seven; the best of them leaves out the seventh, on 6,6
        val walls = terrainOf(
            List(30) { ".".repeat(30) }.marked('#', Square(3, 3), Square(5, 3), Square(6, 4), Square(5, 5), Square(5, 6), Square(4, 6)),
        )
        val goblins = listOf(Square(4, 4), Square(3, 4), Square(3, 5), Square(4, 3), Square(6, 3), Square(6, 5), Square(6, 6))
        val fight = anArena(
            anEntanglingWizard() to Square(5, 4), *goblins.mapIndexed { i, at -> aGoblin(goblinNumbered(i + 1)) to at }.toTypedArray(),
            terrain = walls,
        )
        val wizard = fight.actors.getValue(ActorId.PLAYER)
        val expected = (1..6).map(::goblinNumbered)

        // When
        val actual = fight.caughtBy(wizard, ENTANGLE, wizard.areaSpell(ENTANGLE.id).area, Square(4, 4), ARENA_RULEBOOK).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wall on the square aimed at stands in the way of the lines from the face toward the wizard`() {
        // Given: aimed at 13,5, a wall down column 13 of the ground, the square aimed at among it; every line from 12,5
        // or 12,6 to a goblin on 14,5 meets the wall, those along row 5 or 6 between two of its squares and the rest
        // through 13,5 itself; a second goblin on 12,7 is in sight of 12,6
        val walls = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(13, 4), Square(13, 5), Square(13, 6), Square(13, 7)))
        val fight = anArena(
            anEntanglingWizard() to THE_WIZARDS_SQUARE, aGoblin(goblinNumbered(1)) to Square(14, 5),
            aGoblin(goblinNumbered(2)) to Square(12, 7), terrain = walls,
        )
        val wizard = fight.actors.getValue(ActorId.PLAYER)
        val expected = listOf(goblinNumbered(2))

        // When
        val actual = fight.caughtBy(wizard, ENTANGLE, wizard.areaSpell(ENTANGLE.id).area, Square(13, 5), ARENA_RULEBOOK).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aimed round the wizard in the map's corner it spreads from the faces on the map and catches the goblin beside it`() {
        // Given: the wizard on 0,0 aims at its own square, so the ground spans columns and rows -1 to 2, its west and
        // north faces off the map
        val fight = anArena(anEntanglingWizard() to Square(0, 0), aGoblin(goblinNumbered(1)) to Square(1, 1))
        val wizard = fight.actors.getValue(ActorId.PLAYER)
        val expected = listOf(goblinNumbered(1))

        // When
        val actual = fight.caughtBy(wizard, ENTANGLE, wizard.areaSpell(ENTANGLE.id).area, Square(0, 0), ARENA_RULEBOOK).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `aimed round the wizard on a map smaller than the ground every way it catches no one, having no face on the map to spread from`() {
        // Given: on a map of 2 by 2, the ground round 0,0 spans columns and rows -1 to 2, every face off the map
        val fight = anArena(anEntanglingWizard() to Square(0, 0), aGoblin(goblinNumbered(1)) to Square(1, 1), terrain = openGround(2, 2))
        val wizard = fight.actors.getValue(ActorId.PLAYER)
        val expected = emptyList<ActorId>()

        // When
        val actual = fight.caughtBy(wizard, ENTANGLE, wizard.areaSpell(ENTANGLE.id).area, Square(0, 0), ARENA_RULEBOOK).map { it.id }

        // Then
        assertEquals(expected, actual)
    }
}
