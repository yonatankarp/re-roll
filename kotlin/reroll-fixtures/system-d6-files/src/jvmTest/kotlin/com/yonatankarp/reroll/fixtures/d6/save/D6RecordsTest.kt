package com.yonatankarp.reroll.fixtures.d6.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.fixtures.d6.ChooseCost
import com.yonatankarp.reroll.fixtures.d6.Cost
import com.yonatankarp.reroll.fixtures.d6.D6Frame
import com.yonatankarp.reroll.fixtures.d6.D6State
import com.yonatankarp.reroll.fixtures.d6.GainLuck
import com.yonatankarp.reroll.fixtures.d6.LuckChanged
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.save.record.Fields
import com.yonatankarp.reroll.save.record.Stored
import com.yonatankarp.reroll.save.record.Stored.Listed
import com.yonatankarp.reroll.save.record.Stored.Record
import com.yonatankarp.reroll.save.record.Stored.Text
import com.yonatankarp.reroll.save.record.Stored.Whole
import com.yonatankarp.reroll.save.run.StoredSaves
import com.yonatankarp.reroll.save.system.Kinded
import kotlin.test.Test
import kotlin.test.assertEquals

// d6's own things stored as records and read back, in no encoding: what d6 writes is stored values alone.
class D6RecordsTest {
    private val saves = StoredSaves(D6Records)
    private val roadside = Encounter.Id("roadside")
    private val theGoblin = requireNotNull(ContentId.parse("d6-base:foe/goblin"))
    private val theFightAtTheRoadside = mapOf("encounter" to Text("roadside"), "remaining" to Listed(listOf(Text("d6-base:foe/goblin"))))

    // A stored save of d6 whose log is the start with [event] alone.
    private fun aStoredSaveWith(event: Stored): Record = Record(
        mapOf(
            "system" to Text("d6"), "adventure" to Text("goblin-ambush"), "seed" to Text("s"),
            "log" to Listed(
                listOf(Record(mapOf("input" to Record(mapOf("kind" to Text("start"), "settings" to Record(emptyMap()))), "events" to Listed(listOf(event))))),
            ),
        ),
    )

    // d6's state as a save stores it, the luck held under each actor's name as in [luck].
    private fun aStoredStateWithLuck(vararg luck: Pair<String, Stored>) = Record(mapOf("luck" to Record(mapOf(*luck))))

    @Test
    fun `d6s state is stored as the luck each actor holds under the actors name`() {
        // Given
        val expected = Record(mapOf("luck" to Record(mapOf("player" to Whole(2), "ally" to Whole(2_147_483_648L)))))

        // When
        val actual = D6Records.writeState(D6State(mapOf(ActorId.PLAYER to 2, ActorId("ally") to 2_147_483_648L)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a round and a cost paid are stored as the fight they are of and the cost`() {
        // Given
        val expected = listOf(
            Kinded("round", theFightAtTheRoadside),
            Kinded("payCost", theFightAtTheRoadside + ("cost" to Text("takeTime"))),
        )

        // When
        val actual = listOf(D6Frame.Round(roadside, listOf(theGoblin)), D6Frame.PayCost(roadside, listOf(theGoblin), Cost.TakeTime))
            .map(D6Records::writeFrame)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cost decisions resume the luck an effect gains and luck changing are stored each under its own name`() {
        // Given
        val expected = listOf(
            Kinded("chooseCost", theFightAtTheRoadside),
            Kinded("gainLuck", mapOf("amount" to Whole(3))),
            Kinded("luckChanged", mapOf("actor" to Text("player"), "by" to Whole(-1))),
        )

        // When
        val actual = listOf(
            D6Records.writeResume(ChooseCost(roadside, listOf(theGoblin))),
            D6Records.writeEffect(GainLuck(3)),
            D6Records.writeEvent(LuckChanged(ActorId.PLAYER, -1)),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `luck changing for an ally is stored with the ally`() {
        // Given
        val expected = Kinded("luckChanged", mapOf("actor" to Text("ally"), "by" to Whole(2)))

        // When
        val actual = D6Records.writeEvent(LuckChanged(ActorId("ally"), 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save holding each of d6s things stored as records reads back as it was`() {
        // Given
        val expected = SaveFormat.Read.Saved(everyD6Kind)

        // When
        val actual = saves.read(saves.write(everyD6Kind))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a kind d6 has not among its events is refused as of an unknown kind`() {
        // Given
        val kinds = listOf("d6:round", "d6:chooseCost", "d6:gainLuck", "d6:madeUp")
        val expected = kinds.map { SaveFormat.Read.Unreadable(SaveFlaw.UnknownKind("save.log.0.events.0", it)) }

        // When
        val actual = kinds.map { kind ->
            saves.read(aStoredSaveWith(Record(mapOf("kind" to Text(kind), "actor" to Text("player"), "by" to Whole(1)))))
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `luck changing for an actor with no name or by no whole number is refused as malformed there`() {
        // Given
        val events = listOf(
            Record(mapOf("kind" to Text("d6:luckChanged"), "actor" to Text(" "), "by" to Whole(1))),
            Record(mapOf("kind" to Text("d6:luckChanged"), "actor" to Text("player"), "by" to Text("one"))),
        )
        val expected = listOf("actor", "by").map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.0.$it")) }

        // When
        val actual = events.map { saves.read(aStoredSaveWith(it)) }

        // Then
        assertEquals(expected, actual)
    }

    // How far from 0 a number is read is the encoding's to bound; stored, luck holds what a long holds.
    @Test
    fun `luck stored as far from 0 as a long holds is read`() {
        // Given
        val expected = Fields.Read.Value(D6State(mapOf(ActorId.PLAYER to Long.MAX_VALUE, ActorId("ally") to Long.MIN_VALUE)))

        // When
        val actual = Fields.read(aStoredStateWithLuck("player" to Whole(Long.MAX_VALUE), "ally" to Whole(Long.MIN_VALUE)), D6Records::readState)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `luck held by an actor with no name or as no whole number is refused as malformed at that name`() {
        // Given
        val lucks = listOf(arrayOf("player" to Whole(1), " " to Whole(2)), arrayOf("player" to Text("1")))
        val expected = listOf(" ", "player").map { Fields.Read.Refused(SaveFlaw.Malformed("save.luck.$it")) }

        // When
        val actual = lucks.map { luck -> Fields.read(aStoredStateWithLuck(*luck), D6Records::readState) }

        // Then
        assertEquals(expected, actual)
    }
}
