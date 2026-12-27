package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.difficulty.Difficulty
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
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

    @Test
    fun `a goblin walled off from the wizard but not from the square it is aimed at is caught`() {
        // Given
        val walls = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(4, 4), Square(5, 4), Square(6, 4)))
        val fight = anArena(aThunderingWizard() to THE_WIZARDS_SQUARE, aGoblin() to Square(5, 2), terrain = walls)
        val expected = listOf(savingAgainstThunder(GOBLIN, 2), thundered(GOBLIN, 8), pushed(GOBLIN, Square(5, 0), path = through("5,2 5,1 5,0")))

        // When
        val actual = fight.thundering(NORTH, 3, 5, 2)

        // Then
        assertEquals(expected, actual)
    }
}
