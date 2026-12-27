package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.save.record.Stored
import com.yonatankarp.reroll.save.record.Stored.Listed
import com.yonatankarp.reroll.save.record.Stored.Record
import com.yonatankarp.reroll.save.record.Stored.Text
import com.yonatankarp.reroll.save.record.Stored.Truth
import com.yonatankarp.reroll.save.record.Stored.Whole
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

// Stored values written as JSON and JSON read as stored values: each kind as JSON has it, a record in its order, and
// whatever JSON holds that no save writes read as what no reader takes, never refused while reading.
class JsonValuesTest {
    /** A boxer's corner as a save stores it, one field of each kind a save writes, and nothing. */
    private val theCorner = Record(
        mapOf(
            "second" to Text("trainer \"Mick\""),
            "breath" to Whole(-3),
            "purse" to Whole(9_007_199_254_740_991L),
            "fresh" to Truth(true),
            "rounds" to Listed(listOf(Whole(1), Truth(false))),
            "bell" to Record(mapOf("round" to Whole(2))),
            "cut" to Stored.None,
        ),
    )

    private val theCornerAsJson =
        """{"second":"trainer \"Mick\"","breath":-3,"purse":9007199254740991,"fresh":true,"rounds":[1,false],""" +
            """"bell":{"round":2},"cut":null}"""

    private fun read(json: String): Stored.Record = JsonValues.read(Json.parseToJsonElement(json).jsonObject)

    // The number under "breath" in a corner, as JSON writes it.
    private fun aBreathOf(number: String): Stored? = read("""{"breath":$number}""").fields["breath"]

    @Test
    fun `a record is written as the json object holding each field as json has it in the order given`() {
        // Given
        val expected = theCornerAsJson

        // When
        val actual = JsonValues.write(theCorner).toString()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the json object is read as the record it was written from in its order`() {
        // Given
        val expected = theCorner.fields.toList()

        // When
        val actual = read(theCornerAsJson).fields.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a whole number written with a point or an exponent is read as the whole number it is`() {
        // Given
        val numbers = listOf("1.0", "1e3", "-2.0", "2.147483648e9")
        val expected = listOf(1L, 1000L, -2L, 2_147_483_648L).map { Whole(it) }

        // When
        val actual = numbers.map(::aBreathOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a whole number as far from 0 as 2 to the 53rd less 1 is read and one further is no whole number`() {
        // Given
        val numbers = listOf("9007199254740991", "-9007199254740991", "9007199254740992", "-9007199254740992", "1e16", "9223372036854775808")
        val expected = listOf(Whole(9_007_199_254_740_991L), Whole(-9_007_199_254_740_991L)) + List(4) { Stored.Unreadable }

        // When
        val actual = numbers.map(::aBreathOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a number with a fraction or past what a double holds is read as what no reader takes`() {
        // Given
        val numbers = listOf("2.5", "1e-1", "1e400", "-1e400")
        val expected = numbers.map { Stored.Unreadable }

        // When
        val actual = numbers.map(::aBreathOf)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `null is read as nothing in a record a list and a record of names alike`() {
        // Given
        val expected = Record(mapOf("cut" to Stored.None, "rounds" to Listed(listOf(Stored.None)), "cheers" to Record(mapOf("trainer" to Stored.None))))

        // When
        val actual = read("""{"cut":null,"rounds":[null],"cheers":{"trainer":null}}""")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `text that reads as a number or as true stays text`() {
        // Given
        val expected = Record(mapOf("breath" to Text("3"), "fresh" to Text("true")))

        // When
        val actual = read("""{"breath":"3","fresh":"true"}""")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing and what no reader takes are written as null`() {
        // Given
        val expected = """{"cut":null,"breath":null}"""

        // When
        val actual = JsonValues.write(Record(mapOf("cut" to Stored.None, "breath" to Stored.Unreadable))).toString()

        // Then
        assertEquals(expected, actual)
    }
}
