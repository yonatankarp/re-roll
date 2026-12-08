package com.yonatankarp.reroll.save.record

import com.yonatankarp.reroll.save.record.Stored.Listed
import com.yonatankarp.reroll.save.record.Stored.Record
import com.yonatankarp.reroll.save.record.Stored.Text
import com.yonatankarp.reroll.save.record.Stored.Whole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// Stored values as a save keeps them: a list and a record hold what they were given then, a record in its order, and
// two are alike only when they hold the same.
class StoredTest {
    @Test
    fun `a list keeps its items when the callers list changes`() {
        // Given
        val rounds = mutableListOf<Stored>(Whole(1))
        val expected = listOf<Stored>(Whole(1))

        // When
        val listed = Listed(rounds)
        rounds += Whole(2)
        val actual = listed.items

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a record keeps its fields when the callers map changes`() {
        // Given
        val corner = mutableMapOf<String, Stored>("breath" to Whole(3))
        val expected = mapOf<String, Stored>("breath" to Whole(3))

        // When
        val record = Record(corner)
        corner["breath"] = Whole(2)
        val actual = record.fields

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a record keeps its fields in the order given`() {
        // Given
        val expected = listOf("second", "breath", "fresh")

        // When
        val actual = Record(mapOf("second" to Text("trainer"), "breath" to Whole(3), "fresh" to Stored.None)).fields.keys.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `records holding the same fields in another order are alike`() {
        // Given
        val expected = Record(mapOf("second" to Text("trainer"), "breath" to Whole(3)))

        // When
        val actual = Record(mapOf("breath" to Whole(3), "second" to Text("trainer")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `records holding the same names with another value under one are not alike`() {
        // Given
        val expected = Record(mapOf("second" to Text("trainer"), "breath" to Whole(3)))

        // When
        val actual = Record(mapOf("second" to Text("trainer"), "breath" to Whole(2)))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `lists of as many items with another item in one are not alike`() {
        // Given
        val expected = Listed(listOf(Text("trainer"), Text("cutman")))

        // When
        val actual = Listed(listOf(Text("trainer"), Text("referee")))

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a whole number given as an int is the same whole number given as a long`() {
        // Given
        val expected = Whole(3L)

        // When
        val actual = Whole(3)

        // Then
        assertEquals(expected, actual)
    }
}
