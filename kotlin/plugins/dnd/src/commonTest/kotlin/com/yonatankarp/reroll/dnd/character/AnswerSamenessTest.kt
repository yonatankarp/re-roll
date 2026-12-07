package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.feature.DEFENSE
import com.yonatankarp.reroll.dnd.feature.TWO_WEAPON_FIGHTING
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// Answers are the same when they pick the same, so two characters made alike compare equal, and two made apart do not.
class AnswerSamenessTest {
    @Test
    fun `two answers of the same skills are the same`() {
        // Given
        val expected = skills(Skill.Stealth, Skill.Insight)

        // When
        val actual = skills(Skill.Stealth, Skill.Insight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `answers of different skills are not the same`() {
        // Given
        val expected = skills(Skill.Stealth)

        // When
        val actual = skills(Skill.Insight)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `masteries of different weapons are not the same`() {
        // Given
        val expected = weaponMastery("rapier")

        // When
        val actual = weaponMastery("dagger")

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `different fighting styles taken are not the same`() {
        // Given
        val expected = feats(DEFENSE)

        // When
        val actual = feats(TWO_WEAPON_FIGHTING)

        // Then
        assertNotEquals(expected, actual)
    }
}
