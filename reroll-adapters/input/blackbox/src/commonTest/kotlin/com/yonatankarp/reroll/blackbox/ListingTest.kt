package com.yonatankarp.reroll.blackbox

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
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

// The saves listed with no time or place, each by who kept it, its name, its adventure, the steps played and whether
// its story ended, in the order their entries are written in, while the run stands as it was.
class ListingTest {
    private val gate = theGate()
    private val moors = PluginId.of("moors")

    private fun listedAfterTheRoad(vararg saves: ListedSave): Played =
        aBlackBox(Opening(gate), listing = Listing(saves.toList())).playedAfterAStart(place(1), Command.ListSaves).last()

    private fun savesListed(vararg saves: ListedSave): List<KeptSave>? = when (val listed = listedAfterTheRoad(*saves)) {
        is Played.Shown -> listed.saves
        is Played.Stopped -> error("Stopped: ${listed.said}")
    }

    private fun namesListed(vararg saves: ListedSave): List<String?>? = savesListed(*saves)?.map { it.name }

    @Test
    fun `a listing shows the run as it stands and tells nothing`() {
        // Given
        val expected = Played.Shown(gate.screenAt("road", emptyList()), null, emptyList())

        // When
        val actual = listedAfterTheRoad()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each save is listed by who kept it its name its adventure its steps and whether it ended`() {
        // Given
        val expected = listOf(KeptSave(SaveCard.Kind.Manual, "crossroads", LANDS, 3, true))

        // When
        val actual = savesListed(aKeptSave("crossroads", steps = 3, ended = true))

        // Then
        assertEquals(expected, actual)
    }

    // An autosave's name is the game's, and a save of another adventure is not one this adventure loads by name.
    @Test
    fun `an autosave and a save of another adventure are listed without their names`() {
        // Given
        val expected = listOf(
            KeptSave(SaveCard.Kind.Autosave, null, LANDS, 2, false),
            KeptSave(SaveCard.Kind.Manual, null, moors, 2, false),
        )

        // When
        val actual = savesListed(aKeptSave("gate-1-autosave", SaveCard.Kind.Autosave), aKeptSave("bog", adventure = moors))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the autosaves come first and the players saves after them by name as written`() {
        // Given
        val expected = listOf(null, "Zed", "first", "second")

        // When
        val actual = namesListed(aKeptSave("second"), aKeptSave("first"), aKeptSave("gate-1-autosave", SaveCard.Kind.Autosave), aKeptSave("Zed"))

        // Then
        assertEquals(expected, actual)
    }

    // A quote and a backslash are written after a backslash, which comes after the hash, the quote before the backslash;
    // a control character is written as a code.
    @Test
    fun `names are in the order of their names as written in quotes`() {
        // Given
        val expected = listOf("a!", "a#b", "a\"b", "a\\!", "a\u0001")

        // When
        val actual = namesListed(aKeptSave("a\u0001"), aKeptSave("a\\!"), aKeptSave("a\"b"), aKeptSave("a#b"), aKeptSave("a!"))

        // Then
        assertEquals(expected, actual)
    }

    // Autosaves have no name, so they go by adventure, and then by their steps as the digits are written: 10 before 9.
    @Test
    fun `autosaves are in the order of their adventures and then of their steps as written`() {
        // Given
        val expected = listOf(LANDS to 10, LANDS to 9, moors to 1)
        val autosaves = listOf(moors to 1, LANDS to 9, LANDS to 10).map { (adventure, steps) ->
            aKeptSave("$steps-autosave", SaveCard.Kind.Autosave, adventure, steps)
        }

        // When
        val actual = savesListed(*autosaves.toTypedArray())?.map { it.adventure to it.steps }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saves alike but for whether they ended list the one under way first`() {
        // Given
        val expected = listOf(false, true)

        // When
        val actual = savesListed(aKeptSave("x", SaveCard.Kind.Autosave, ended = true), aKeptSave("y", SaveCard.Kind.Autosave))?.map { it.ended }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that shows no card cannot be listed`() {
        // Given
        val bare = ListedSave.Kept(SaveName(LANDS, "torn"), AdventureCard(LANDS, "lands", null, null, null), null)
        val expected = Played.Stopped("The save torn of lands shows no card to list it by")

        // When
        val actual = listedAfterTheRoad(aKeptSave("first"), bare)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save kept before its steps were counted cannot be listed`() {
        // Given
        val expected = Played.Stopped("The save old of lands shows no card to list it by")

        // When
        val actual = listedAfterTheRoad(aKeptSave("old", steps = null))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damaged save cannot be listed`() {
        // Given
        val expected = Played.Stopped("The save bog of moors is damaged: not a save")

        // When
        val actual = listedAfterTheRoad(ListedSave.Damaged(SaveName(moors, "bog"), "not a save"))

        // Then
        assertEquals(expected, actual)
    }
}
