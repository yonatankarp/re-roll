package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import kotlin.test.Test
import kotlin.test.assertEquals

// D&D saves holding a spell attack's burst, or a save action's area going off as one, that no run could have written: a burst catches someone, its action is one
// the rules know, it names its target, and its damage rolled is never negative. Each is refused as malformed where it
// stands.

private const val THE_FRAME = "save.log.0.events.1.frame"

/** A goblin's burst of [action] with [rolled] Cold, [caught] still to save. */
private fun bursting(
    action: String = """{"is":"printed","index":0}""",
    rolled: String = """{"Cold":7}""",
    caught: String = """["player"]""",
    target: String = """"target":"player",""",
) = aSaveTextWith(
    pushed(
        """{"kind":"dnd5.5e:burst","attacker":"rearguard:goblin-warrior-1","action":$action,$target""" +
            """"rolled":$rolled,"caught":$caught,"released":[]}""",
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
        val actual = dndJsonSaves.read(bursting(rolled = """{"Cold":-1}"""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the burst of an area that deals no damage, only conditions, is read`() {
        // Given
        val expected: SaveFlaw? = null

        // When
        val actual = (dndJsonSaves.read(bursting(rolled = "{}")) as? SaveFormat.Read.Unreadable)?.flaw

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst of no damage rolled is read`() {
        // Given
        val expected: SaveFlaw? = null

        // When
        val actual = (dndJsonSaves.read(bursting(rolled = """{"Cold":0}""")) as? SaveFormat.Read.Unreadable)?.flaw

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

    @Test
    fun `a burst with no target is malformed at its target`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_FRAME.target"))

        // When
        val actual = dndJsonSaves.read(bursting(target = ""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst whose target is no creature's id is malformed at its target`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("$THE_FRAME.target"))

        // When
        val actual = dndJsonSaves.read(bursting(target = """"target":"","""))

        // Then
        assertEquals(expected, actual)
    }
}
