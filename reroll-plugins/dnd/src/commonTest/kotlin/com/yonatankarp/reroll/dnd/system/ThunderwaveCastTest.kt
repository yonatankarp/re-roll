package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Casting Thunderwave north of the wizard on 5,5: the cube covers columns 4 to 6 of rows 2 to 4. Its 2d8 are rolled
// once, then each creature caught saves in the Initiative order.

private val NORTH = Square(5, 4)

/** A goblin beside the wizard, one of 20 Hit Points behind it, and one at the cube's far corner; a friend far off. */
private fun threeGoblinsNorth() = theThunderingWizardAmong(
    aGoblin() to Square(5, 4), aGoblin(GOBLIN_2, hp = 20) to Square(5, 3), aGoblin(GOBLIN_3) to Square(6, 2), anAlly() to Square(9, 9),
)

/** A goblin north of the wizard with its friend between them. */
private fun aGoblinBehindAFriend() = theThunderingWizardAmong(aGoblin() to Square(5, 3), anAlly() to Square(5, 4))

class ThunderwaveCastTest {
    @Test
    fun `aimed north it spends the slot and each goblin in the cube saves, a failure taking all and pushed, a success half`() {
        // Given
        val fight = threeGoblinsNorth()
        val expected = thunderwavePaid() + savingAgainstThunder(GOBLIN, 4) + thundered(GOBLIN, 8) + savingAgainstThunder(GOBLIN_2, 6) +
            thundered(GOBLIN_2, 8) + pushed(GOBLIN_2, Square(5, 1), path = through("5,3 5,2 5,1")) + savingAgainstThunder(GOBLIN_3, 18) + thundered(GOBLIN_3, 4)

        // When
        val actual = fight.played(thunderwaveAimedAt(NORTH), 3, 5, 4, 6, 18).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every goblin saving takes half the one roll and stays where it is`() {
        // Given
        val fight = threeGoblinsNorth()
        val expected = listOf(
            savingAgainstThunder(GOBLIN, 19), thundered(GOBLIN, 4), savingAgainstThunder(GOBLIN_2, 18), thundered(GOBLIN_2, 4),
            savingAgainstThunder(GOBLIN_3, 17), thundered(GOBLIN_3, 4),
        )

        // When
        val actual = fight.thundering(NORTH, 3, 5, 19, 18, 17)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every goblin failing is pushed straight away from the wizard, the corner one diagonally`() {
        // Given
        val fight = threeGoblinsNorth()
        val expected = listOf(
            savingAgainstThunder(GOBLIN, 2), thundered(GOBLIN, 8), savingAgainstThunder(GOBLIN_2, 2), thundered(GOBLIN_2, 8),
            pushed(GOBLIN_2, Square(5, 1), path = through("5,3 5,2 5,1")), savingAgainstThunder(GOBLIN_3, 2), thundered(GOBLIN_3, 8), pushed(GOBLIN_3, Square(8, 0), path = through("6,2 7,1 8,0")),
        )

        // When
        val actual = fight.thundering(NORTH, 3, 5, 2, 2, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a higher slot adds a d8, rolled with the rest before any save`() {
        // Given
        val fight = theThunderingWizardAmong(aGoblin(hp = 20) to Square(5, 3), wizard = aThunderingWizard(level = 3))
        val expected = thunderwavePaid(level = 2) + savingAgainstThunder(GOBLIN, 2) + thundered(GOBLIN, 14) + pushed(GOBLIN, Square(5, 1), path = through("5,3 5,2 5,1"))

        // When
        val actual = fight.played(thunderwaveAimedAt(NORTH, slot = 2), 3, 5, 6, 2).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend in the cube saves and takes the damage too`() {
        // Given
        val fight = aGoblinBehindAFriend()
        val expected = listOf(savingAgainstThunder(GOBLIN, 2), thundered(GOBLIN, 8), savingAgainstThunder(ALLY, 3, 7), thundered(ALLY, 8))

        // When
        val actual = fight.thundering(NORTH, 3, 5, 2, 3).filterNot { it is Occurrence.Own && it.event is DndEvent.Moved }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend caught on story takes the party's third of it`() {
        // Given
        val fight = aGoblinBehindAFriend().at(Difficulty.Story)
        val expected = thundered(ALLY, 3)

        // When
        val actual = fight.thundering(NORTH, 3, 5, 2, 3).last { it is Occurrence.Own && it.event is DndEvent.Damaged }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin walled off from the square it is aimed at is not caught though the dice are rolled`() {
        // Given
        val walls = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(4, 3), Square(5, 3), Square(6, 3)))
        val fight = anArena(aThunderingWizard() to THE_WIZARDS_SQUARE, aGoblin() to Square(5, 2), terrain = walls)
        val dice = ScriptedDice(listOf(3, 5, 2))
        val expected = thunderwavePaid() to listOf(2)

        // When
        val actual = ARENA_RULES.runFrame(thunderwaveAimedAt(NORTH), fight, dice).events to dice.left

        // Then
        assertEquals(expected, actual)
    }

    // #285: the cube spreads from a corner of the wizard's square on the face it touches (owner ruling 2026-12-27).
    @Test
    fun `a goblin behind a wall along the face the cube touches the wizard on is not caught though the dice are rolled`() {
        // Given
        val walls = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(4, 4), Square(5, 4), Square(6, 4)))
        val fight = anArena(aThunderingWizard() to THE_WIZARDS_SQUARE, aGoblin() to Square(5, 2), terrain = walls)
        val dice = ScriptedDice(listOf(3, 5, 2))
        val expected = thunderwavePaid() to listOf(2)

        // When
        val actual = ARENA_RULES.runFrame(thunderwaveAimedAt(NORTH), fight, dice).events to dice.left

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cube spreads from the one corner of the wizard's square that catches the most, for every goblin alike`() {
        // Given: a wall on 5,4 in front of the wizard; from the square's north-west corner, 5,5, only a goblin on 4,3
        // is in sight, and from its north-east corner, 6,5, only goblins on 6,3 and 6,2
        val walls = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(5, 4)))
        val fight = anArena(
            aThunderingWizard() to THE_WIZARDS_SQUARE, aGoblin() to Square(4, 3), aGoblin(GOBLIN_2) to Square(6, 3), aGoblin(GOBLIN_3) to Square(6, 2),
            terrain = walls,
        )
        val wizard = fight.actors.getValue(ActorId.PLAYER)
        val expected = listOf(GOBLIN_2, GOBLIN_3)

        // When
        val actual = fight.caughtBy(wizard, THUNDERWAVE, wizard.areaSpell(THUNDERWAVE.id).area, NORTH, ARENA_RULEBOOK).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two corners of the wizard's square that catch as many, the cube spreads from the first, its north-west`() {
        // Given: a wall on 5,4 in front of the wizard; from 5,5 only a goblin on 4,3 is in sight, from 6,5 only one on 6,3
        val walls = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(5, 4)))
        val fight = anArena(aThunderingWizard() to THE_WIZARDS_SQUARE, aGoblin() to Square(4, 3), aGoblin(GOBLIN_2) to Square(6, 3), terrain = walls)
        val wizard = fight.actors.getValue(ActorId.PLAYER)
        val expected = listOf(GOBLIN)

        // When
        val actual = fight.caughtBy(wizard, THUNDERWAVE, wizard.areaSpell(THUNDERWAVE.id).area, NORTH, ARENA_RULEBOOK).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `in fog the corner the cube spreads from is weighed only on the goblins the party sees`() {
        // Given: as above with a third goblin on 6,2, but the two the north-east corner would catch stand in Darkness the
        // party does not see into, so the north-west corner, catching the one goblin it sees, is taken
        val rows = listOf(
            "............",
            "............",
            "......x.....",
            "......x.....",
            ".....#......",
            "............",
            "............",
        )
        val fight = aFoggedFight(
            aThunderingWizard() to THE_WIZARDS_SQUARE, aGoblin() to Square(4, 3), aGoblin(GOBLIN_2) to Square(6, 3), aGoblin(GOBLIN_3) to Square(6, 2),
            rows = rows,
        )
        val wizard = fight.actors.getValue(ActorId.PLAYER)
        val expected = listOf(GOBLIN)

        // When
        val actual = fight.caughtBy(wizard, THUNDERWAVE, wizard.areaSpell(THUNDERWAVE.id).area, NORTH, ARENA_RULEBOOK).map { it.id }

        // Then
        assertEquals(expected, actual)
    }
}
