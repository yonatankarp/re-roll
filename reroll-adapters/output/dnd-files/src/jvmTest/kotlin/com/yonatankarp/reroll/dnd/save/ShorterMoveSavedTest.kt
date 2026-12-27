package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

// A saved move marks the shorter way only where the player chose it (#416), so a mark no run writes is refused where it
// stands, and the move read back walks the way it was saved with.

private const val THE_FRAME = "save.log.0.events.1.frame"

private val THE_MOVE = DndFrame.Move(ActorId.PLAYER, Square(3, 6))

/** The JSON [frame] is saved as, alone in a save. */
private fun savedAsJson(frame: DndFrame): JsonObject {
    val save = Json.parseToJsonElement(dndJsonSaves.write(aSaveHolding(frames = listOf(frame))).text).jsonObject
    return save.getValue("log").jsonArray.single().jsonObject.getValue("events").jsonArray[1].jsonObject.getValue("frame").jsonObject
}

private fun aMoveMarked(mark: String) =
    aSaveTextWith(pushed("""{"kind":"dnd5.5e:move","actor":"player","to":{"x":3,"y":6},"shorter":$mark}"""))

class ShorterMoveSavedTest {
    @Test
    fun `a move by the safe way is saved with no mark`() {
        // Given
        val expected = null

        // When
        val actual = savedAsJson(THE_MOVE)["shorter"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move by the shorter way is saved marked as one`() {
        // Given
        val expected = Json.parseToJsonElement("true")

        // When
        val actual = savedAsJson(THE_MOVE.copy(shorter = true))["shorter"]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move marked as by no shorter way, which no run writes, is malformed at its step`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_FRAME))

        // When
        val actual = dndJsonSaves.read(aMoveMarked("false"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move whose mark is no truth is malformed at its mark, refused and not thrown`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_FRAME.shorter"))

        // When
        val actual = dndJsonSaves.read(aMoveMarked("\"yes\""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move marked as by the shorter way is read back as one`() {
        // Given
        val expected: SaveFlaw? = null

        // When
        val actual = (dndJsonSaves.read(aMoveMarked("true")) as? SaveFormat.Read.Unreadable)?.flaw

        // Then
        assertEquals(expected, actual)
    }
}
