package com.yonatankarp.reroll.save.record

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.save.record.Stored.Listed
import com.yonatankarp.reroll.save.record.Stored.Record
import com.yonatankarp.reroll.save.record.Stored.Text
import com.yonatankarp.reroll.save.record.Stored.Truth
import com.yonatankarp.reroll.save.record.Stored.Whole
import kotlin.test.Test
import kotlin.test.assertEquals

// A field a save may leave out, as a field added after saves exist is left out of those before it: missing or nothing,
// it reads as absent; holding what its reader reads, as that; holding anything else, the save is refused there.
class OptionalFieldsTest {
    // What each optional reader gives for the corner, one for each kind, in this order.
    private fun readEachOptional(corner: Record): Fields.Read<List<Any?>> = Fields.read(corner) {
        listOf(
            it.textOrNull("second"),
            it.wholeOrNull("breath"),
            it.longWholeOrNull("purse"),
            it.truthOrNull("fresh"),
            it.valueOrNull("second", ::actor),
            it.recordOrNull("bell", ::bell),
            it.listOrNull("rounds", Fields.Item.value(::actor)),
            it.mapOrNull("cheers", ::actor, Fields.Item.whole),
        )
    }

    private val everyField = listOf("second", "breath", "purse", "fresh", "bell", "rounds", "cheers")

    @Test
    fun `each optional field is read as the value it holds`() {
        // Given
        val trainer = ActorId("trainer")
        val expected = Fields.Read.Value(
            listOf(
                "trainer", 3, 9_007_199_254_740_991L, true, trainer, Bell(2), listOf(trainer, ActorId("cutman"), trainer),
                mapOf(trainer to 2, ActorId("cutman") to -1),
            ),
        )

        // When
        val actual = readEachOptional(theCorner)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each optional field that is missing reads as absent`() {
        // Given
        val corner = Record(emptyMap())
        val expected = Fields.Read.Value(List(8) { null })

        // When
        val actual = readEachOptional(corner)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each optional field holding nothing reads as absent`() {
        // Given
        val corner = Record(everyField.associateWith { Stored.None })
        val expected = Fields.Read.Value(List(8) { null })

        // When
        val actual = readEachOptional(corner)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an optional field holding another kind of value is refused as malformed at that field`() {
        // Given
        val wrong = listOf(
            "second" to Whole(1), "breath" to Text("3"), "purse" to Truth(true), "fresh" to Text("true"),
            "bell" to Listed(emptyList()), "rounds" to Record(emptyMap()), "cheers" to Listed(emptyList()),
        )
        val expected = wrong.map { (key, _) -> Fields.Read.Refused(SaveFlaw.Malformed("save.$key")) }

        // When
        val actual = wrong.map { (key, held) -> readEachOptional(theCornerWith(key, held)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an optional field holding a value no reader takes is refused as malformed at that field`() {
        // Given
        val expected = everyField.map { Fields.Read.Refused(SaveFlaw.Malformed("save.$it")) }

        // When
        val actual = everyField.map { readEachOptional(theCornerWith(it, Stored.Unreadable)) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an optional value whose text names nothing is refused as malformed at that field`() {
        // Given
        val expected = Fields.Read.Refused(SaveFlaw.Malformed("save.second"))

        // When
        val actual = Fields.read(theCornerWith("second", Text(" "))) { it.valueOrNull("second", ::actor) }

        // Then
        assertEquals(expected, actual)
    }
}
