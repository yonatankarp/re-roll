package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.spellcasting.HIDEOUS_LAUGHTER
import com.yonatankarp.reroll.dnd.spellcasting.Spell
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The wizard at level 3 (24 Hit Points), weighing a save at foes chosen one by one from a higher slot: the foes it would pick worth most, each what the save at it alone is worth, less the higher slot's price.
// Goblins on 5,1 and 9,1 and one of 4 Hit Points on 7,1.

private val TWO_CHOSEN = TurnChoice.Cast.Aim.Choose(Spell.Targets.Creatures(2))

private fun castAtOne(spell: Spell) = TurnChoice.Cast(spell.id, TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt)))

private fun castAtTwo(spell: Spell) = TurnChoice.Cast(spell.id, TWO_CHOSEN, Spell.Level.of(2))

class SaveAtMoreFoesWorthTest {
    @Test
    fun `hideous laughter at one goblin is worth its likely fit, less the level 1 slot`() {
        // Given
        val fight = threeGoblinsBefore(aWizardOnlyKnowing(HIDEOUS_LAUGHTER, 3, 24))
        val expected = 1.7852424433593748

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(castAtOne(HIDEOUS_LAUGHTER)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `at two goblins from the level 2 slot it is worth both fits, less that slot`() {
        // Given
        val fight = threeGoblinsBefore(aWizardOnlyKnowing(HIDEOUS_LAUGHTER, 3, 24))
        val expected = 3.5704848867187495

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(castAtTwo(HIDEOUS_LAUGHTER)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `of goblins worth unequal it is worth the two it would pick`() {
        // Given
        val fight = anArena(
            aWizardOnlyKnowing(HIDEOUS_LAUGHTER, 3, 24) to Square(5, 5), aGoblin() to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1),
            aGoblin(GOBLIN_3, hp = 4, effects = listOf(given(Condition.Prone, by = GOBLIN))) to Square(7, 1),
        )
        val expected = 3.591362188476562

        // When
        val actual = checkNotNull(fight.worthOfTheTurns(castAtTwo(HIDEOUS_LAUGHTER)))

        // Then
        assertEquals(expected, actual, 1e-9)
    }

    @Test
    fun `with the only goblin in reach laughing already, choosing whom it strikes is not weighed`() {
        // Given
        val fight = anArena(aWizardOnlyKnowing(HIDEOUS_LAUGHTER, 3, 24) to Square(5, 5), aGoblin(effects = LAUGHING_FIT) to Square(5, 1))
        val expected: Double? = null

        // When
        val actual = fight.worthOfTheTurns(castAtTwo(HIDEOUS_LAUGHTER))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the wizard at level 3 casts hideous laughter at two goblins with its level 2 slot`() {
        // Given
        val fight = threeGoblinsBefore(aWizardOnlyKnowing(HIDEOUS_LAUGHTER, 3, 24))
        val expected = Option.Id("spell:srd52:spell/hideous-laughter|pick|2")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at level 1 the wizard finishes the bloodied goblin with fire bolt`() {
        // Given
        val fight = threeGoblinsBefore(aWizardOnlyKnowing(HIDEOUS_LAUGHTER, 1, 8))
        val expected = Option.Id("spell:srd52:spell/fire-bolt|goblin-3")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
