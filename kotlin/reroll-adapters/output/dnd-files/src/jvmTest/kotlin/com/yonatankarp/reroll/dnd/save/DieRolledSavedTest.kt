package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A Hit Die rolled for the log, as a save keeps it: read back as it was, and refused where its record can't be a die
// roll: a name it doesn't know, a face its die can't show, a total that isn't the face and bonus, a field missing.

private const val THE_EVENT = "save.log.0.events.1"

/** The player's d10 Hit Die showing 7, with Constitution +2, for 9. */
private val A_HIT_DIE = DndEvent.DieRolled(ActorId.PLAYER, DndEvent.DieRolled.What.HitDie, 10, 7, 2, 9)

private const val A_HIT_DIE_AS_JSON = """{"kind":"dnd5.5e:dieRolled","actor":"player","what":"hitDie","sides":10,"face":7,"bonus":2,"total":9}"""

class DieRolledSavedTest {
    @Test
    fun `a hit die rolled reads back as it was rolled`() {
        // Given
        val save = aSaveHolding(events = listOf(A_HIT_DIE, A_HIT_DIE.copy(face = 1, bonus = -3, total = -2)))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit die rolled writes its die, face, bonus and total`() {
        // Given
        val expected = A_HIT_DIE_AS_JSON

        // When
        val actual = theJsonOfTheOneIn(aSaveHolding(events = listOf(A_HIT_DIE)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a die roll that is no hit die, shows a face its die can't, or totals wrong is refused as malformed`() {
        // Given: each record breaks one rule, its total kept as its face and bonus where the face changes
        val broken = listOf(
            "\"what\":\"hitDie\"" to "\"what\":\"HitDie\"",
            "\"what\":\"hitDie\"" to "\"what\":\"damage\"",
            "\"face\":7,\"bonus\":2,\"total\":9" to "\"face\":11,\"bonus\":2,\"total\":13",
            "\"face\":7,\"bonus\":2,\"total\":9" to "\"face\":0,\"bonus\":2,\"total\":2",
            "\"sides\":10,\"face\":7,\"bonus\":2,\"total\":9" to "\"sides\":1,\"face\":1,\"bonus\":2,\"total\":3",
            "\"total\":9" to "\"total\":10",
            "\"bonus\":2" to "\"bonus\":3",
        )
        val expected = listOf("$THE_EVENT.what", "$THE_EVENT.what", THE_EVENT, THE_EVENT, THE_EVENT, THE_EVENT, THE_EVENT)
            .map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed(it)) }

        // When
        val actual = broken.map { (field, wrong) -> dndJsonSaves.read(aSaveTextWith(A_HIT_DIE_AS_JSON.replace(field, wrong))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a die roll missing any of its fields is refused as malformed at that field`() {
        // Given
        val fields = listOf("\"what\":\"hitDie\",", "\"sides\":10,", "\"face\":7,", "\"bonus\":2,", ",\"total\":9")
        val expected = listOf("what", "sides", "face", "bonus", "total").map { SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_EVENT.$it")) }

        // When
        val actual = fields.map { dndJsonSaves.read(aSaveTextWith(A_HIT_DIE_AS_JSON.replace(it, ""))) }

        // Then
        assertEquals(expected, actual)
    }
}
