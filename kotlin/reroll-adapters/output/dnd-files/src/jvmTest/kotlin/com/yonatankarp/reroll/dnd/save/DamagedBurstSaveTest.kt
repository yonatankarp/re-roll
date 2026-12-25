package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import kotlin.test.Test
import kotlin.test.assertEquals

// D&D saves holding a spell attack's burst that no run could have written: a burst catches someone, its action is one
// the rules know, and its damage rolled is never negative. Each is refused as malformed where it stands.

private const val THE_FRAME = "save.log.0.events.1.frame"

/** A goblin's burst of [action] with [rolled] Cold, [caught] still to save. */
private fun bursting(action: String = """{"is":"printed","index":0}""", rolled: Int = 7, caught: String = """["player"]""") = aSaveTextWith(
    pushed(
        """{"kind":"dnd5.5e:burst","attacker":"rearguard:goblin-warrior-1","action":$action,"target":"player",""" +
            """"rolled":{"Cold":$rolled},"caught":$caught,"released":[]}""",
    ),
)

class DamagedBurstSaveTest {
    @Test
    fun `a burst as a run writes it is read`() {
        // Given
        val expected: SaveFlaw? = null

        // When
        val actual = (dndJsonSaves.read(bursting()) as? SaveFormat.Read.Unreadable)?.flaw

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst that catches no one is malformed at its step`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_FRAME))

        // When
        val actual = dndJsonSaves.read(bursting(caught = "[]"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst of damage rolled below none is malformed at its step`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed(THE_FRAME))

        // When
        val actual = dndJsonSaves.read(bursting(rolled = -1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst of no damage rolled is read`() {
        // Given
        val expected: SaveFlaw? = null

        // When
        val actual = (dndJsonSaves.read(bursting(rolled = 0)) as? SaveFormat.Read.Unreadable)?.flaw

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst of an action the rules do not know is malformed at its action`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_FRAME.action.is"))

        // When
        val actual = dndJsonSaves.read(bursting(action = """{"is":"breathed"}"""))

        // Then
        assertEquals(expected, actual)
    }
}
