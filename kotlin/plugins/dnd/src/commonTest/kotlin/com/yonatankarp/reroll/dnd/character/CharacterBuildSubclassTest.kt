package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.dice.face
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.rest.Rest
import kotlin.test.Test
import kotlin.test.assertEquals

// A subclass grants its features at each level of its class the character has reached, after what its feats give.

private fun criticalRangesOf(build: CharacterBuild) = build.passives.filterIsInstance<Passive.CriticalRange>()

class CharacterBuildSubclassTest {
    @Test
    fun `the champion at level 3 gains improved critical after what its feats give`() {
        // Given
        val expected = listOf(
            Passive.InspirationAfterRest(Rest.Long), Passive.SavageAttacker, Passive.ArmorClassInArmor(1),
            Passive.ProficiencyToInitiative, Passive.CriticalRange(face(19)),
        )

        // When
        val actual = fighterPregen(3).built().passives

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass grants its level 3 features in the order it lists them`() {
        // Given
        val expected = listOf(Passive.CriticalRange(face(19)), Passive.CriticalRange(face(18)))

        // When
        val actual = criticalRangesOf(fighterPregenWith(A_KEEN_SUBCLASS, fighterLevels = 3).built())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass grants its level 5 features at the class's level 5`() {
        // Given
        val expected = listOf(face(19), face(18), face(17)).map { Passive.CriticalRange(it) }

        // When
        val actual = criticalRangesOf(fighterPregenWith(A_KEEN_SUBCLASS, fighterLevels = 5).built())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass counts its own class's levels, not the character's`() {
        // Given: a fighter 3 and rogue 2, a character of level 5
        val expected = listOf(Passive.CriticalRange(face(19)), Passive.CriticalRange(face(18)))

        // When
        val actual = criticalRangesOf(fighterPregenWith(A_KEEN_SUBCLASS, fighterLevels = 3, rogueLevels = 2).built())

        // Then
        assertEquals(expected, actual)
    }
}
