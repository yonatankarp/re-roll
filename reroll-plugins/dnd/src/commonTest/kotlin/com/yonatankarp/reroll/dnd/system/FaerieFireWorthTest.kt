package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.FAERIE_FIRE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A wizard companion on 5,5 weighing Faerie Fire, aimed where the rules aim it: each goblin caught worth the chance its
// Dexterity save fails times a fifth of its round, nothing where it is outlined already; a friend caught as much
// against; less the slot's price. The cleric player far off on 20,20.

private val AIMED = TurnChoice.Cast(FAERIE_FIRE.id, TurnChoice.Cast.Aim.Area)

/** The wizard companion's turn on 5,5, knowing Faerie Fire, among [others]. */
private fun theWizardAmong(vararg others: Pair<Actor, Square>) =
    anArena(aCompanion(pregen = SRD_WIZARD, build = anOutliningWizardsBuild()) to Square(5, 5), *others, thePlayer(SRD_CLERIC) to Square(20, 20))

private fun goblin(number: Int, square: Square, outlined: Boolean = false) =
    aGoblin(goblinNumbered(number), effects = if (outlined) outlinedBy() else emptyList()) to square

class FaerieFireWorthTest {
    @Test
    fun `a lone goblin is worth its likely outline, less the slot`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(12, 5)))
        val expected = -0.1868032031250001

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin outlined already is worth nothing`() {
        // Given
        val fight = theWizardAmong(goblin(1, Square(12, 5), outlined = true))
        val expected = 0.0

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a friend that can't be aimed clear of costs its own outline`() {
        // Given
        val ring = listOf(Square(11, 4), Square(12, 4), Square(13, 4), Square(11, 5), Square(13, 5), Square(11, 6), Square(12, 6), Square(13, 6))
        val goblins = ring.mapIndexed { index, square -> goblin(index + 1, square) }.toTypedArray()
        val fight = theWizardAmong(aCompanion(ActorId("f2"), pregen = SRD_CLERIC) to Square(12, 5), *goblins)
        val expected = 1.8249585921875005

        // When
        val actual = fight.worthOfTheTurns(AIMED)

        // Then
        assertEquals(expected, actual)
    }
}
