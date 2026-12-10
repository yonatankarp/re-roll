package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.blackbox.fixtures.Deleting
import com.yonatankarp.reroll.blackbox.fixtures.LANDS
import com.yonatankarp.reroll.blackbox.fixtures.Opening
import com.yonatankarp.reroll.blackbox.fixtures.aBlackBox
import com.yonatankarp.reroll.blackbox.fixtures.place
import com.yonatankarp.reroll.blackbox.fixtures.playedAfterAStart
import com.yonatankarp.reroll.blackbox.fixtures.theGate
import kotlin.test.Test
import kotlin.test.assertEquals

// A save of the adventure played is deleted by its name, while the run stands as it was.
class DeletingTest {
    private val gate = theGate()

    @Test
    fun `a delete shows the run as it stands and tells nothing`() {
        // Given
        val expected = Played.Shown(gate.screenAt("road", emptyList()), null)

        // When
        val actual = aBlackBox(Opening(gate)).playedAfterAStart(place(1), Command.Delete("crossroads")).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the save deleted is the one of the adventure played under the name`() {
        // Given
        val asked = mutableListOf<SaveName>()
        val expected = listOf(SaveName(LANDS, "crossroads"))

        // When
        aBlackBox(Opening(gate), deleting = Deleting(asked = asked)).playedAfterAStart(Command.Delete("crossroads"))
        val actual = asked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save the saves could not delete stops the command with what they said`() {
        // Given
        val expected = Played.Stopped("The disk is read-only")

        // When
        val actual = aBlackBox(Opening(gate), deleting = Deleting(Deleted.NotDeleted("The disk is read-only")))
            .playedAfterAStart(Command.Delete("crossroads")).last()

        // Then
        assertEquals(expected, actual)
    }
}
