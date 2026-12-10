package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.application.port.input.play.Session
import com.yonatankarp.reroll.application.port.input.save.Saved
import com.yonatankarp.reroll.blackbox.fixtures.Autosaving
import com.yonatankarp.reroll.blackbox.fixtures.Opening
import com.yonatankarp.reroll.blackbox.fixtures.Visit
import com.yonatankarp.reroll.blackbox.fixtures.aBlackBox
import com.yonatankarp.reroll.blackbox.fixtures.place
import com.yonatankarp.reroll.blackbox.fixtures.playedAfterAStart
import com.yonatankarp.reroll.blackbox.fixtures.scene
import com.yonatankarp.reroll.blackbox.fixtures.theGate
import com.yonatankarp.reroll.run.start.Seed
import kotlin.test.Test
import kotlin.test.assertEquals

// As the game keeps a run while it is played: each start and each answer is autosaved, and nothing else is.
class AutosavingTest {
    private val gate = theGate()
    private val atTheGate = Visit(gate, Seed("gate-1"), "gate", listOf(scene("The gate stands open.")))
    private val onTheRoad = Visit(gate, Seed("gate-1"), "road", listOf(scene("The road winds on.")))

    private fun keptAfterAStart(vararg commands: Command): List<Session> {
        val kept = mutableListOf<Session>()
        aBlackBox(Opening(gate), autosaving = Autosaving(kept)).playedAfterAStart(*commands)
        return kept
    }

    @Test
    fun `a run started is kept as it starts`() {
        // Given
        val expected = listOf(atTheGate)

        // When
        val actual = keptAfterAStart()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each answer is kept after it is given`() {
        // Given
        val expected = listOf(atTheGate, onTheRoad, Visit(gate, Seed("gate-1"), "inn", listOf(scene("The inn is warm."))))

        // When
        val actual = keptAfterAStart(place(1), place(1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each answer of an act is kept in turn`() {
        // Given
        val expected = listOf(atTheGate, Visit(gate, Seed("gate-1"), "gate", listOf(scene("Dawn breaks."), scene("The gate stands open."))), onTheRoad)

        // When
        val actual = keptAfterAStart(Command.Act(listOf("1", "0")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run started again is kept as it starts`() {
        // Given
        val expected = listOf(atTheGate, onTheRoad, Visit(gate, Seed("dusk-1"), "gate", listOf(scene("The gate stands open."))))

        // When
        val actual = keptAfterAStart(place(1), Command.Restart("dusk-1"))

        // Then
        assertEquals(expected, actual)
    }

    // Saving, taking a save up, listing and deleting saves play nothing, nor does an answer refused.
    @Test
    fun `nothing is kept for a command that plays nothing`() {
        // Given
        val expected = listOf(atTheGate)

        // When
        val actual = keptAfterAStart(
            Command.Save("crossroads"), Command.Load("crossroads"), Command.ListSaves, Command.Delete("crossroads"), place(9),
            Command.Act(listOf("nowhere")),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run the game could not keep plays on all the same`() {
        // Given
        val expected = aBlackBox(Opening(gate)).playedAfterAStart(place(1))

        // When
        val actual = aBlackBox(Opening(gate), autosaving = Autosaving(saved = Saved.NotKept("The disk is full"))).playedAfterAStart(place(1))

        // Then
        assertEquals(expected, actual)
    }
}
