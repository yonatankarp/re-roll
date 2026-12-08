package com.yonatankarp.reroll.json.save

import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.json.fixtures.Bout
import com.yonatankarp.reroll.json.fixtures.BoutSave
import com.yonatankarp.reroll.json.fixtures.THE_RING
import com.yonatankarp.reroll.json.fixtures.aSaveTextWith
import com.yonatankarp.reroll.json.fixtures.boutSaves
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.run.log.LogEntry
import com.yonatankarp.reroll.run.log.Save
import com.yonatankarp.reroll.run.start.Seed
import com.yonatankarp.reroll.run.state.Happened
import com.yonatankarp.reroll.run.turn.Input
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A save of the ring from the seed s whose start told that the brawler went down, then that the player gained a
 * level.
 */
private val downedThenLevelled: BoutSave = Save(
    Save.Header(Bout.definition.id, THE_RING, Seed("s")),
    listOf(
        LogEntry(
            Input.Start(emptyMap()),
            listOf(
                Happened.OfSystem(Occurrence.Told(NarrativeEvent.ActorDowned(ActorId("brawler")))),
                Happened.OfSystem(Occurrence.Told(NarrativeEvent.LevelGained(ActorId("player")))),
            ),
        ),
    ),
)

/** The same save as its JSON says it. */
private val DOWNED_THEN_LEVELLED = aSaveTextWith(
    listOf("""{"kind":"actorDowned","actor":"brawler"}""", """{"kind":"levelGained","actor":"player"}"""),
)

// A creature going down and a party member gaining a level, as a rule system tells them, each under its own name with
// whose it is.
class DownedAndLevelledTest {
    @Test
    fun `a creature downed and a level gained are written each under its own name with whose it is`() {
        // Given
        val expected = Json.parseToJsonElement(DOWNED_THEN_LEVELLED.text)

        // When
        val actual = Json.parseToJsonElement(boutSaves.write(downedThenLevelled).text)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the json naming a creature downed and a level gained reads as the save it says`() {
        // Given
        val expected = SaveFormat.Read.Saved(downedThenLevelled)

        // When
        val actual = boutSaves.read(DOWNED_THEN_LEVELLED)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save telling a creature downed and a level gained reads back as it was written`() {
        // Given
        val expected = SaveFormat.Read.Saved(downedThenLevelled)

        // When
        val actual = boutSaves.read(boutSaves.write(downedThenLevelled))

        // Then
        assertEquals(expected, actual)
    }
}
