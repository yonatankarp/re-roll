package com.yonatankarp.reroll.save.record

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.save.record.Stored.Listed
import com.yonatankarp.reroll.save.record.Stored.Record
import com.yonatankarp.reroll.save.record.Stored.Text
import com.yonatankarp.reroll.save.record.Stored.Truth
import com.yonatankarp.reroll.save.record.Stored.Whole
import kotlin.test.Test
import kotlin.test.assertEquals

// Each reader given a field that is missing, holds another kind of value, nothing, or a value no reader takes: the
// save is refused as malformed at that field, whatever else the corner holds.
class FieldsRefusedTest {
    private fun refusedAt(key: String, held: List<Stored?>) = held.map { Fields.Read.Refused(SaveFlaw.Malformed("save.$key")) }

    private fun <T> readEach(key: String, held: List<Stored?>, read: (Fields) -> T) =
        held.map { Fields.read(theCornerWith(key, it), read) }

    @Test
    fun `text is refused unless the field holds text`() {
        // Given
        val held = everyValueBut(Text(""))
        val expected = refusedAt("second", held)

        // When
        val actual = readEach("second", held) { it.text("second") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a value is refused unless the field holds text`() {
        // Given
        val held = everyValueBut(Text(""))
        val expected = refusedAt("second", held)

        // When
        val actual = readEach("second", held) { it.value("second", ::actor) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a whole number is refused unless the field holds one`() {
        // Given
        val held = everyValueBut(Whole(0))
        val expected = refusedAt("breath", held)

        // When
        val actual = readEach("breath", held) { it.whole("breath") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a long whole number is refused unless the field holds a whole number`() {
        // Given
        val held = everyValueBut(Whole(0))
        val expected = refusedAt("purse", held)

        // When
        val actual = readEach("purse", held) { it.longWhole("purse") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `truth is refused unless the field holds true or false`() {
        // Given
        val held = everyValueBut(Truth(false))
        val expected = refusedAt("fresh", held)

        // When
        val actual = readEach("fresh", held) { it.truth("fresh") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a record is refused unless the field holds one`() {
        // Given
        val held = everyValueBut(Record(emptyMap()))
        val expected = refusedAt("bell", held)

        // When
        val actual = readEach("bell", held) { it.record("bell", ::bell) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a list is refused unless the field holds one`() {
        // Given
        val held = everyValueBut(Listed(emptyList()))
        val expected = refusedAt("rounds", held)

        // When
        val actual = readEach("rounds", held) { it.list("rounds", Fields.Item.value(::actor)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map is refused unless the field holds a record`() {
        // Given
        val held = everyValueBut(Record(emptyMap()))
        val expected = refusedAt("cheers", held)

        // When
        val actual = readEach("cheers", held) { it.map("cheers", ::actor, Fields.Item.whole) }

        // Then
        assertEquals(expected, actual)
    }
}
