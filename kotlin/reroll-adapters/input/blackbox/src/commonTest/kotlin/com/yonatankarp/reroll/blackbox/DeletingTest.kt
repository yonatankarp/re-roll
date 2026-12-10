package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.application.port.input.save.Deleted
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.blackbox.fixtures.Deleting
import com.yonatankarp.reroll.blackbox.fixtures.LANDS
import com.yonatankarp.reroll.blackbox.fixtures.Listing
import com.yonatankarp.reroll.blackbox.fixtures.Opening
import com.yonatankarp.reroll.blackbox.fixtures.aBlackBox
import com.yonatankarp.reroll.blackbox.fixtures.aKeptSave
import com.yonatankarp.reroll.blackbox.fixtures.place
import com.yonatankarp.reroll.blackbox.fixtures.playedAfterAStart
import com.yonatankarp.reroll.blackbox.fixtures.theGate
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals

// A save of the adventure played is deleted by its name, while the run stands as it was; one not kept, damaged or not,
// is refused as no such save (engine-slices.md 52).
class DeletingTest {
    private val gate = theGate()
    private val crossroads = Listing(listOf(aKeptSave("crossroads")))

    @Test
    fun `a delete shows the run as it stands and tells nothing`() {
        // Given
        val expected = Played.Shown(gate.screenAt("road", emptyList()), null)

        // When
        val actual = aBlackBox(Opening(gate), listing = crossroads).playedAfterAStart(place(1), Command.Delete("crossroads")).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the save deleted is the one of the adventure played under the name`() {
        // Given
        val asked = mutableListOf<SaveName>()
        val expected = listOf(SaveName(LANDS, "crossroads"))

        // When
        aBlackBox(Opening(gate), listing = crossroads, deleting = Deleting(asked = asked)).playedAfterAStart(Command.Delete("crossroads"))
        val actual = asked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save the saves could not delete stops the command with what they said`() {
        // Given
        val expected = Played.Stopped("The disk is read-only")

        // When
        val actual = aBlackBox(Opening(gate), listing = crossroads, deleting = Deleting(Deleted.NotDeleted("The disk is read-only")))
            .playedAfterAStart(Command.Delete("crossroads")).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save not kept is refused as no such save and nothing is deleted`() {
        // Given
        val asked = mutableListOf<SaveName>()
        val expected = Played.Shown(gate.screenAt("road", emptyList()), Refusal.NoSuchSave) to emptyList<SaveName>()

        // When
        val played = aBlackBox(Opening(gate), listing = crossroads, deleting = Deleting(asked = asked))
            .playedAfterAStart(place(1), Command.Delete("nope")).last()
        val actual = played to asked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save of that name kept for another adventure is no such save`() {
        // Given
        val expected = Played.Shown(gate.screenAt("road", emptyList()), Refusal.NoSuchSave)

        // When
        val actual = aBlackBox(Opening(gate), listing = Listing(listOf(aKeptSave("crossroads", adventure = PluginId.of("elsewhere")))))
            .playedAfterAStart(place(1), Command.Delete("crossroads")).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damaged save is deleted all the same`() {
        // Given
        val asked = mutableListOf<SaveName>()
        val expected = listOf(SaveName(LANDS, "crossroads"))

        // When
        aBlackBox(Opening(gate), listing = Listing(listOf(ListedSave.Damaged(SaveName(LANDS, "crossroads"), "not a save"))), deleting = Deleting(asked = asked))
            .playedAfterAStart(Command.Delete("crossroads"))
        val actual = asked.toList()

        // Then
        assertEquals(expected, actual)
    }
}
