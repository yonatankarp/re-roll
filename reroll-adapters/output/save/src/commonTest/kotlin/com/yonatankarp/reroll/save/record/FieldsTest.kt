package com.yonatankarp.reroll.save.record

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.system.Refusal
import com.yonatankarp.reroll.save.record.Stored.Listed
import com.yonatankarp.reroll.save.record.Stored.Record
import com.yonatankarp.reroll.save.record.Stored.Text
import com.yonatankarp.reroll.save.record.Stored.Whole
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A stored record's fields, each read as the value it holds, or the save refused as malformed where one does not read.
class FieldsTest {
    @Test
    fun `text whole numbers and truth are read as the corner holds them`() {
        // Given
        val expected = Fields.Read.Value(listOf("trainer", 3, 9_007_199_254_740_991L, true))

        // When
        val actual = Fields.read(theCorner) { listOf(it.text("second"), it.whole("breath"), it.longWhole("purse"), it.truth("fresh")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a whole number is read as far from 0 as an int holds and refused past it`() {
        // Given
        val wholes = listOf(2_147_483_647L, -2_147_483_648L, 2_147_483_648L, -2_147_483_649L)
        val malformed = Fields.Read.Refused(SaveFlaw.Malformed("save.breath"))
        val expected = listOf(Fields.Read.Value(2_147_483_647), Fields.Read.Value(-2_147_483_648), malformed, malformed)

        // When
        val actual = wholes.map { whole -> Fields.read(theCornerWith("breath", Whole(whole))) { it.whole("breath") } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a value is read from its text as what the text names`() {
        // Given
        val expected = Fields.Read.Value(ActorId("trainer"))

        // When
        val actual = Fields.read(theCorner) { it.value("second", ::actor) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a text that names nothing or that its value refuses is refused as malformed at its field`() {
        // Given
        val reads = listOf<(String) -> ActorId?>({ null }, ::ActorId)
        val expected = reads.map { Fields.Read.Refused(SaveFlaw.Malformed("save.second")) }

        // When
        val actual = reads.map { read -> Fields.read(theCornerWith("second", Text(" "))) { it.value("second", read) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a record is read by its own reader`() {
        // Given
        val expected = Fields.Read.Value(Bell(2))

        // When
        val actual = Fields.read(theCorner) { it.record("bell", ::bell) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a field of a record that does not read is refused at its place under the record`() {
        // Given
        val expected = Fields.Read.Refused(SaveFlaw.Malformed("save.bell.round"))

        // When
        val actual = Fields.read(theCornerWith("bell", Record(mapOf("round" to Text("2"))))) { it.record("bell", ::bell) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a record that its value refuses is refused as malformed at the record`() {
        // Given
        val expected = Fields.Read.Refused(SaveFlaw.Malformed("save.bell"))

        // When
        val actual = Fields.read(theCornerWith("bell", Record(mapOf("round" to Whole(0))))) { it.record("bell", ::bell) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a list is read item by item in its order`() {
        // Given
        val expected = Fields.Read.Value(listOf(ActorId("trainer"), ActorId("cutman"), ActorId("trainer")))

        // When
        val actual = Fields.read(theCorner) { it.list("rounds", Fields.Item.value(::actor)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item of a list that does not read is refused at its index first in the middle or last`() {
        // Given
        val lists = listOf(
            listOf(Text(" "), Text("trainer"), Text("cutman")),
            listOf(Text("trainer"), Whole(1), Text("cutman")),
            listOf(Text("trainer"), Text("cutman"), Stored.None),
        )
        val expected = listOf("0", "1", "2").map { Fields.Read.Refused(SaveFlaw.Malformed("save.rounds.$it")) }

        // When
        val actual = lists.map { items ->
            Fields.read(theCornerWith("rounds", Listed(items))) { it.list("rounds", Fields.Item.value(::actor)) }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `lists of lists and of records are read item by item`() {
        // Given
        val rounds = Listed(listOf(Listed(listOf(Record(mapOf("round" to Whole(1))))), Listed(emptyList())))
        val expected = Fields.Read.Value(listOf(listOf(Bell(1)), emptyList()))

        // When
        val actual = Fields.read(theCornerWith("rounds", rounds)) { it.list("rounds", Fields.Item.list(Fields.Item.record(::bell))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a map is read name by name in its order`() {
        // Given
        val expected = Fields.Read.Value(listOf(ActorId("trainer") to 2, ActorId("cutman") to -1))

        // When
        val actual = Fields.read(theCorner) { it.map("cheers", ::actor, Fields.Item.whole).toList() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name of a map that names nothing is refused at that name and a value that does not read at its name`() {
        // Given
        val cheers = listOf(
            mapOf("trainer" to Whole(2), " " to Whole(1)),
            mapOf("trainer" to Text("loud"), "cutman" to Whole(1)),
        )
        val expected = listOf(" ", "trainer").map { Fields.Read.Refused(SaveFlaw.Malformed("save.cheers.$it")) }

        // When
        val actual = cheers.map { map -> Fields.read(theCornerWith("cheers", Record(map))) { it.map("cheers", ::actor, Fields.Item.whole) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a record with several fields that do not read is refused at the first one read`() {
        // Given
        val corner = Record(mapOf("second" to Whole(1), "breath" to Text("three")))
        val expected = Fields.Read.Refused(SaveFlaw.Malformed("save.breath"))

        // When
        val actual = Fields.read(corner) { it.whole("breath") to it.text("second") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a corner its reader refuses as a whole is refused as malformed at the top of the save`() {
        // Given
        val expected = Fields.Read.Refused(SaveFlaw.Malformed("save"))

        // When
        val actual = Fields.read(theCornerWith("breath", Whole(0))) { Bell(it.whole("breath")) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a corner the rules refuse while it is read is refused as malformed where it stands`() {
        // Given
        val expected = Fields.Read.Refused(SaveFlaw.Malformed("save"))

        // When
        val actual = Fields.read(theCorner) { fields -> fields.text("second").also { throw Refusal("No such second: $it") } }

        // Then
        assertEquals(expected, actual)
    }

    // Only a value refused is a malformed save; a reader that breaks otherwise has a bug of its own, never hidden.
    @Test
    fun `a reader that breaks otherwise than by refusing a value is thrown on and not taken for a malformed save`() {
        // Given
        val lostCount = "The corner's reader lost count of its rounds"
        val expected = lostCount

        // When
        val actual = assertFailsWith<IllegalStateException> {
            Fields.read(theCorner) { fields -> fields.list("rounds", Fields.Item.text).also { error(lostCount) } }
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
