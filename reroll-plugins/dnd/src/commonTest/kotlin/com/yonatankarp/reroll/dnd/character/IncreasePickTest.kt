package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.ability.Ability
import kotlin.test.Test
import kotlin.test.assertEquals

// A feat's increase picked: +1 to its ability, never past 20.
class IncreasePickTest {
    @Test
    fun `an increase picked is plus one to its ability, capped at 20`() {
        // Given
        val expected = CharacterBuild.Answer.Abilities(mapOf(Ability.Wisdom to 1), CharacterBuild.Answer.Abilities.Cap.Twenty)

        // When
        val actual = Pick.Increase(Ability.Wisdom).answer

        // Then
        assertEquals(expected, actual)
    }
}
