package com.yonatankarp.reroll.dnd.spellcasting

import com.yonatankarp.reroll.dnd.condition.Condition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A failed save's conditions, one of them lasting only while the creature has another of them: the one it ends with is
// another condition the same save gives.

private fun aVenom(endsWith: Map<Condition, Condition>) =
    Spell.Resolution.Save.OnFail.Afflicts(listOf(Condition.Poisoned, Condition.Unconscious), endsWith = endsWith)

private const val REFUSED = "A condition the save gives ends only with another it gives"

class TiedAfflictsTest {
    @Test
    fun `a sleep may end with the poison the same save gives`() {
        // Given
        val expected = mapOf(Condition.Unconscious to Condition.Poisoned)

        // When
        val actual = aVenom(endsWith = mapOf(Condition.Unconscious to Condition.Poisoned)).endsWith

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sleep can't end with a charm the save doesn't give`() {
        // Given
        val expected = REFUSED

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aVenom(endsWith = mapOf(Condition.Unconscious to Condition.Charmed)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a blindness the save doesn't give can't end with its poison`() {
        // Given
        val expected = REFUSED

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aVenom(endsWith = mapOf(Condition.Blinded to Condition.Poisoned)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a poison can't end with itself`() {
        // Given
        val expected = REFUSED

        // When
        val actual = assertFailsWith<IllegalArgumentException> { aVenom(endsWith = mapOf(Condition.Poisoned to Condition.Poisoned)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a venom whose sleep ends with its poison differs from one whose sleep doesn't, and equals one tied alike`() {
        // Given
        val tied = aVenom(endsWith = mapOf(Condition.Unconscious to Condition.Poisoned))
        val expected = listOf(true, false)

        // When
        val actual = listOf(aVenom(endsWith = mapOf(Condition.Unconscious to Condition.Poisoned)), aVenom(endsWith = emptyMap()))
            .map { it == tied }

        // Then
        assertEquals(expected, actual)
    }
}
