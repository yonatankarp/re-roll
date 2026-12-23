package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.spellcasting.CHILL_TOUCH
import com.yonatankarp.reroll.dnd.spellcasting.SLEEP
import com.yonatankarp.reroll.dnd.spellcasting.THUNDERWAVE
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import kotlin.test.Test
import kotlin.test.assertEquals

// Where a battle board reads an area to be, at the edges of the map and where no area can be aimed, and the attacks a
// creature strikes with as one walks off. On open ground of 30 by 30.

private val THE_WIZARD = aWizard(1)

class FightReadsAreaTest {
    @Test
    fun `sleep aimed at the map's last corner spans only the squares on the map`() {
        // Given
        val fight = anArena(THE_WIZARD to Square(29, 20))
        val expected = setOf(Square(28, 28), Square(29, 28), Square(28, 29), Square(29, 29))

        // When
        val actual = READS.areaSquares(fight, THE_WIZARD, SLEEP.id, Square(29, 29))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `sleep aimed at the map's last corner catches the goblin standing in it`() {
        // Given
        val fight = anArena(THE_WIZARD to Square(29, 20), aGoblin() to Square(29, 29))
        val sleep = THE_WIZARD.areaSpell(SLEEP.id)
        val expected = listOf(GOBLIN)

        // When
        val actual = fight.caughtBy(THE_WIZARD, sleep.spell, sleep.area, Square(29, 29), READS_RULEBOOK).map { it.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `out of a fight an area spans nothing`() {
        // Given
        val expected = emptySet<Square>()

        // When
        val actual = READS.areaSquares(DndState(listOf(THE_WIZARD)), THE_WIZARD, SLEEP.id, Square(5, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell its caster does not know spans nothing`() {
        // Given
        val fighter = thePlayer(SRD_FIGHTER)
        val expected = emptySet<Square>()

        // When
        val actual = READS.areaSquares(anArena(fighter to Square(5, 5)), fighter, THUNDERWAVE.id, Square(5, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a spell attack spans nothing`() {
        // Given
        val wizard = aTouchingWizard()
        val expected = emptySet<Square>()

        // When
        val actual = READS.areaSquares(anArena(wizard to Square(5, 5)), wizard, CHILL_TOUCH.id, Square(5, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `thunderwave aimed at a square not beside the wizard spans nothing`() {
        // Given
        val wizard = aThunderingWizard()
        val expected = emptySet<Square>()

        // When
        val actual = READS.areaSquares(anArena(wizard to Square(5, 5)), wizard, THUNDERWAVE.id, Square(5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wizard keeping its reaction for shield with only touch spells to strike with lets a goblin walk off`() {
        // Given
        val goblin = aGoblin()
        val emptyHanded = aTouchingWizard().copy(inventory = Actor.Inventory(emptyList(), emptyList()))
        val fight = anArena(goblin to Square(5, 4), emptyHanded to Square(5, 5))
        val expected = emptyList<KnownAction.Id>()

        // When
        val actual = fight.provokedByWalking(goblin, aWalk(10, Square(5, 3), Square(5, 2)), READS_RULEBOOK).map { it.action }

        // Then
        assertEquals(expected, actual)
    }
}
