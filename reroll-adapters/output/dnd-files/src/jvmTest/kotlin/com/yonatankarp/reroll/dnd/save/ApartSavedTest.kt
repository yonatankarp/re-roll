package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

// The members of the party the story set apart, as a save keeps them: their ids in the order set apart, under "apart"
// on the state, written only when there are any, and none when the key is not there.

private const val THE_STATE = "save.log.0.events.0.state.system"

/** The "apart" the state of a save holding [state] is written with, if any. */
private fun apartWrittenFor(state: DndState): JsonElement? =
    Json.parseToJsonElement(dndJsonSaves.write(aSaveHolding(state = state)).text).jsonObject.getValue("log").jsonArray.single()
        .jsonObject.getValue("events").jsonArray.single().jsonObject.getValue("state").jsonObject.getValue("system").jsonObject["apart"]

class ApartSavedTest {
    @Test
    fun `a state with no one apart writes no apart`() {
        // Given
        val expected = null

        // When
        val actual = apartWrittenFor(DndState(listOf(THE_DYING_CLERIC, THE_THIEF)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `those apart are written by their ids in the order set apart`() {
        // Given
        val expected = JsonArray(listOf(JsonPrimitive("ally"), JsonPrimitive("player")))

        // When
        val actual = apartWrittenFor(DndState(listOf(THE_DYING_CLERIC, THE_THIEF), apart = setOf(THE_ROGUE, ActorId.PLAYER)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `those apart read back as they were`() {
        // Given
        val save = aSaveHolding(state = DndState(listOf(THE_DYING_CLERIC, THE_THIEF), apart = setOf(THE_ROGUE)))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe set apart from the party is malformed at the state`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = DndState(listOf(THE_THIEF, THE_GOBLIN_WARRIOR), apart = setOf(THE_GOBLIN)))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `someone the run does not hold set apart is malformed at the state`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_STATE))

        // When
        val actual = dndJsonSaves.read(dndJsonSaves.write(aSaveHolding(state = DndState(listOf(THE_DYING_CLERIC, THE_THIEF), apart = setOf(ActorId("companion-5"))))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `those apart read back in the order set apart, so the save is written again as it was`() {
        // Given
        val written = dndJsonSaves.write(aSaveHolding(state = DndState(listOf(THE_DYING_CLERIC, THE_THIEF), apart = setOf(THE_ROGUE, ActorId.PLAYER))))
        val expected = written.text

        // When
        val actual = (dndJsonSaves.read(written) as? SaveFormat.Read.Saved)?.save?.let { dndJsonSaves.write(it).text }

        // Then
        assertEquals(expected, actual)
    }
}
