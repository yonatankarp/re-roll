package com.yonatankarp.reroll.importer.dnd

import com.yonatankarp.reroll.importer.value.Value
import kotlin.test.Test
import kotlin.test.assertEquals

// What a failed save or a hit brings beyond what the general readers take, and what either result of a save does.
class RiderEffectsTest {
    private val entries = OneOffEntries("riders")

    @Test
    fun `exhaustion levels are read in digits or as one`() {
        // Given
        val names = listOf("exhaustion in digits", "one exhaustion level", "capitalised exhaustion count")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readTexts(names) { text ->
            Value.Mapping(listOf("riders" to Value.Sequence(riderEffects(text)), "either" to Value.Sequence(eitherEffects(text))))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a curse marks the target until the turn it names`() {
        // Given
        val names = listOf("curse until its own turn", "curse until the target's turn", "curse with no end")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readTexts(names) { text ->
            Value.Mapping(listOf("riders" to Value.Sequence(riderEffects(text)), "either" to Value.Sequence(eitherEffects(text))))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a confused target also loses its reactions where the text says so`() {
        // Given
        val names = listOf(
            "confused",
            "confused with no reactions until a turn",
            "confused with no reactions",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readTexts(names) { text ->
            Value.Mapping(listOf("riders" to Value.Sequence(riderEffects(text)), "either" to Value.Sequence(eitherEffects(text))))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `advantage against the target comes on either result of a save`() {
        // Given
        val names = listOf(
            "marked as prey",
            "marked as prey until the target's turn",
            "marked as prey and exhausted",
        )
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readTexts(names) { text ->
            Value.Mapping(listOf("riders" to Value.Sequence(riderEffects(text)), "either" to Value.Sequence(eitherEffects(text))))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `text with no rider brings none`() {
        // Given
        val names = listOf("nothing", "empty")
        val expected = entries.expectedFor(names)

        // When
        val actual = entries.readTexts(names) { text ->
            Value.Mapping(listOf("riders" to Value.Sequence(riderEffects(text)), "either" to Value.Sequence(eitherEffects(text))))
        }

        // Then
        assertEquals(expected, actual)
    }
}
