package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.NOON
import com.yonatankarp.reroll.application.fixtures.RefusingChest
import com.yonatankarp.reroll.application.fixtures.aCard
import com.yonatankarp.reroll.application.fixtures.aPlayersCard
import com.yonatankarp.reroll.application.fixtures.aShelfOfTitles
import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.play.SavedText
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.application.port.output.SaveStore
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

// The saves listed for the player to load: kept of the lighthouse and the goblin ambush on the shelf, and of the
// sunken keep, which is no longer installed.
class ListSavesTest {
    private val lighthouse = PluginId.of("lighthouse")
    private val ambush = PluginId.of("goblin-ambush")
    private val keep = PluginId.of("sunken-keep")
    private val shelf = aShelfOfTitles("lighthouse" to "The Lighthouse", "goblin-ambush" to "Goblin Ambush")

    private fun listed(vararg kept: SaveStore.Listed): List<ListedSave> = ListSavesService(shelf, RefusingChest(listed = kept.toList()))()

    /** What is listed of [kept] when each save's text reads as [read] says. */
    private fun listedReading(read: SaveStore.Read, vararg kept: SaveStore.Listed): List<ListedSave> =
        ListSavesService(shelf, RefusingChest(unread = read, listed = kept.toList()))()

    private fun carded(adventure: PluginId, name: String, minutesAfterNoon: Int) =
        SaveStore.Listed.Carded(SaveName(adventure, name), aPlayersCard(NOON + minutesAfterNoon.minutes))

    /** The card of the adventure a save is of, or none for a damaged save. */
    private val ListedSave.adventure: AdventureCard?
        get() = when (this) {
            is ListedSave.Kept -> adventure
            is ListedSave.Damaged -> null
        }

    @Test
    fun `with nothing kept nothing is listed`() {
        // Given
        val expected = emptyList<ListedSave>()

        // When
        val actual = listed()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with nothing kept the adventures are not read`() {
        // Given
        val expected = 0

        // When
        ListSavesService(shelf, RefusingChest())()
        val actual = shelf.listed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save is listed with its adventures card and its own`() {
        // Given
        val card = aPlayersCard()
        val expected = listOf(ListedSave.Kept(SaveName(lighthouse, "kept"), aCard(lighthouse, "The Lighthouse"), card))

        // When
        val actual = listed(SaveStore.Listed.Carded(SaveName(lighthouse, "kept"), card))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a runs earlier autosave is told as one and its own autosave is not`() {
        // Given
        val expected = listOf(true, false)

        // When
        val actual = listed(carded(lighthouse, "4f2a-earlier-autosave", 1), carded(lighthouse, "4f2a-autosave", 0)).map { save ->
            when (save) {
                is ListedSave.Kept -> save.earlierAutosave
                is ListedSave.Damaged -> null
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a players save is not told as an earlier autosave`() {
        // Given
        val expected = listOf(false)

        // When
        val actual = listed(carded(lighthouse, "earlier", 0)).map { save ->
            when (save) {
                is ListedSave.Kept -> save.earlierAutosave
                is ListedSave.Damaged -> null
            }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save of an adventure no longer installed is listed under its adventures id`() {
        // Given
        val expected: AdventureCard? = aCard(keep, "sunken-keep")

        // When
        val actual = listed(carded(keep, "kept", 0)).single().adventure

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the newest save is listed first whatever its adventure`() {
        // Given
        val expected = listOf(SaveName(ambush, "late"), SaveName(lighthouse, "middle"), SaveName(ambush, "early"))

        // When
        val actual = listed(carded(ambush, "early", 0), carded(ambush, "late", 30), carded(lighthouse, "middle", 15)).map { it.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save from a day before is listed after one from an hour before`() {
        // Given
        val expected = listOf(SaveName(lighthouse, "today"), SaveName(lighthouse, "yesterday"))

        // When
        val actual = listed(
            SaveStore.Listed.Carded(SaveName(lighthouse, "yesterday"), aPlayersCard(NOON - 24.hours)),
            SaveStore.Listed.Carded(SaveName(lighthouse, "today"), aPlayersCard(NOON - 1.hours)),
        ).map { it.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save kept with no card is listed after those with one and shows none`() {
        // Given
        val expected = listOf(
            ListedSave.Kept(SaveName(lighthouse, "kept"), aCard(lighthouse, "The Lighthouse"), aPlayersCard()),
            ListedSave.Kept(SaveName(lighthouse, "old"), aCard(lighthouse, "The Lighthouse"), null),
        )

        // When
        val actual = listed(SaveStore.Listed.Bare(SaveName(lighthouse, "old")), carded(lighthouse, "kept", 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose card cannot be read and whose text is gone is listed as damaged with what the saves said`() {
        // Given
        val expected = listOf(ListedSave.Damaged(SaveName(lighthouse, "torn"), "the card is cut short"))

        // When
        val actual = listed(SaveStore.Listed.Unreadable(SaveName(lighthouse, "torn"), "the card is cut short"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose card cannot be read but whose text reads is listed as kept with no card`() {
        // Given
        val expected = listOf(ListedSave.Kept(SaveName(lighthouse, "torn"), aCard(lighthouse, "The Lighthouse"), null))

        // When
        val actual = listedReading(
            SaveStore.Read.Found(SavedText("a run")),
            SaveStore.Listed.Unreadable(SaveName(lighthouse, "torn"), "the card is cut short"),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose card cannot be read nor its text is listed as damaged with why its text cannot be read`() {
        // Given
        val expected = listOf(ListedSave.Damaged(SaveName(lighthouse, "torn"), "Permission denied"))

        // When
        val actual = listedReading(
            SaveStore.Read.NotRead("Permission denied"),
            SaveStore.Listed.Unreadable(SaveName(lighthouse, "torn"), "the card is cut short"),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a damaged save is listed after every save with a card`() {
        // Given
        val expected = listOf(SaveName(lighthouse, "kept"), SaveName(lighthouse, "torn"))

        // When
        val actual = listed(SaveStore.Listed.Unreadable(SaveName(lighthouse, "torn"), "cut short"), carded(lighthouse, "kept", 0)).map { it.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saves kept at the same time are listed by their adventures ids the last first`() {
        // Given
        val expected = listOf(SaveName(lighthouse, "kept"), SaveName(ambush, "kept"))

        // When
        val actual = listed(carded(ambush, "kept", 0), carded(lighthouse, "kept", 0)).map { it.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saves of one adventure kept at the same time are listed by their names the last first`() {
        // Given
        val expected = listOf(SaveName(lighthouse, "b"), SaveName(lighthouse, "a"))

        // When
        val actual = listed(carded(lighthouse, "a", 0), carded(lighthouse, "b", 0)).map { it.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `saves with no time are listed by their adventures ids and names the last first`() {
        // Given
        val expected = listOf(SaveName(lighthouse, "old"), SaveName(ambush, "torn"), SaveName(ambush, "old"))

        // When
        val actual = listed(
            SaveStore.Listed.Bare(SaveName(ambush, "old")),
            SaveStore.Listed.Bare(SaveName(lighthouse, "old")),
            SaveStore.Listed.Unreadable(SaveName(ambush, "torn"), "cut short"),
        ).map { it.name }

        // Then
        assertEquals(expected, actual)
    }
}
