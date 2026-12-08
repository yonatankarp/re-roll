package com.yonatankarp.reroll.dnd.character

import com.yonatankarp.reroll.dnd.feature.ELDRITCH_MIND
import kotlin.test.Test
import kotlin.test.assertEquals

// An Eldritch Invocation taken at a level gives the character its feature.
class InvocationTakenTest {
    @Test
    fun `a warlock that took eldritch mind has its feature`() {
        // Given
        val warlock = buildOf(levels = listOf(level(WARLOCK, CharacterBuild.Answer.Invocation(TAKING_ELDRITCH_MIND)))).built()
        val expected = true

        // When
        val actual = ELDRITCH_MIND in warlock.features

        // Then
        assertEquals(expected, actual)
    }
}
