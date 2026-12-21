package com.yonatankarp.reroll.save.system

import com.yonatankarp.reroll.save.record.Stored
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A rule system's own thing as it is saved: a lower camel case name, which the save namespaces, and its fields.
class KindedTest {
    @Test
    fun `a name that is not one lower camel case word is refused`() {
        // Given
        val names = listOf("", "Winded", "out-of-breath", "bout:winded", "1st", "winded now")
        val expected = names.map { "A kind's name is a lower camel case word, not \"$it\"" }

        // When
        val actual = names.map { name -> assertFailsWith<IllegalArgumentException> { Kinded(name, emptyMap()) }.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `names of one letter or of several words run together are taken`() {
        // Given
        val expected = listOf("w", "outOfBreath2")

        // When
        val actual = expected.map { Kinded(it, emptyMap()).name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `fields that hold a kind of their own are refused`() {
        // Given
        val expected = "The save writes the kind of winded: its fields can't hold one"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            Kinded("winded", mapOf("kind" to Stored.Text("bout:winded")))
        }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `keeps its fields when the callers map changes`() {
        // Given
        val fields = mutableMapOf<String, Stored>("by" to Stored.Whole(1))
        val expected = Stored.Record(mapOf("by" to Stored.Whole(1)))

        // When
        val kinded = Kinded("winded", fields)
        fields["by"] = Stored.Whole(2)
        val actual = kinded.fields

        // Then
        assertEquals(expected, actual)
    }
}
