package com.yonatankarp.reroll.ui.saves

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.CoverAtEveryPath
import com.yonatankarp.reroll.ui.fixtures.Gallery
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.NOON
import com.yonatankarp.reroll.ui.fixtures.ROAD_PAINTED
import com.yonatankarp.reroll.ui.fixtures.StoppedClock
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.THE_ROAD_TITLE
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.thePictures
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.PICTURES_KEPT
import com.yonatankarp.reroll.ui.frame.PictureCache
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days

// The saves screen's holder at an hour past noon in UTC, over saves of the old road kept from noon.
class SavesHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)
    private val oldRoad = PluginId.of(THE_OLD_ROAD)
    private val onTheRoad = aWalkOnTheOldRoad()

    private fun theSaves(chest: Chest, clock: StoppedClock = StoppedClock(), gallery: Gallery = Gallery()) =
        SavesHolder(chest, chest.deleteSave, thePictures(gallery), table, worker, clock, TimeZone.UTC)

    private fun SavesHolder.listed(): SavesScreen.Listed {
        table.advanceUntilIdle()
        return when (val screen = screen.value) {
            SavesScreen.Listing, is SavesScreen.Failed -> error("The saves are not listed")
            is SavesScreen.Listed -> screen
        }
    }

    private fun SaveEntry.loadable(): SaveEntry.Loadable = when (this) {
        is SaveEntry.Loadable -> this
        is SaveEntry.Damaged -> error("A damaged save cannot be loaded")
    }

    private fun aChestHolding(vararg names: String) = Chest().apply { names.forEach { keep(onTheRoad, it) } }

    @Test
    fun `the saves are being listed until the game has listed them`() {
        // Given
        val expected = SavesScreen.Listing

        // When
        val actual = theSaves(aChestHolding("first")).screen.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save showing no hero is headed by its adventure with its scene and when the player kept it`() {
        // Given
        val expected = listOf(
            SaveEntry.Loadable(
                SaveName(oldRoad, "first"), cardOf(THE_OLD_ROAD), titleOf(THE_OLD_ROAD), null, THE_ROAD_TITLE,
                "Saved · 1 hr. ago", "Dec 8, 2026, 12:00 PM", ROAD_PAINTED,
            ),
        )

        // When
        val actual = theSaves(aChestHolding("first")).listed().saves

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save naming its hero is headed by the hero with the adventure under it`() {
        // Given
        val chest = Chest().apply { keep(onTheRoad, "first", hero = "Ash, Human fighter · 9 of 12 Hit points") }
        val expected = "Ash, Human fighter · 9 of 12 Hit points" to titleOf(THE_OLD_ROAD)

        // When
        val actual = theSaves(chest).listed().saves.single().loadable().let { it.heading to it.adventureTitle }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save the game kept is told as its autosave`() {
        // Given
        val chest = Chest().apply { keep(onTheRoad, "autosave", SaveCard.Kind.Autosave) }
        val expected = "Autosave · 1 hr. ago"

        // When
        val actual = theSaves(chest).listed().saves.single().loadable().kept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a runs earlier autosave is told as its earlier autosave`() {
        // Given
        val chest = Chest().apply { keepAsTheEarlierAutosave(onTheRoad, "4f2a-earlier-autosave") }
        val expected = "Earlier autosave · 1 hr. ago"

        // When
        val actual = theSaves(chest).listed().saves.single().loadable().kept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save a week old is told by its date`() {
        // Given
        val expected = "Saved · Dec 8, 2026, 12:00 PM"

        // When
        val actual = theSaves(aChestHolding("first"), StoppedClock(NOON + 8.days)).listed().saves.single().loadable().kept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save kept with no card is headed by its adventure and told only as saved`() {
        // Given
        val bare = ListedSave.Kept(SaveName(oldRoad, "old"), cardOf(THE_OLD_ROAD), null)
        val expected = listOf(SaveEntry.Loadable(SaveName(oldRoad, "old"), cardOf(THE_OLD_ROAD), titleOf(THE_OLD_ROAD), null, null, "Saved", null, null))

        // When
        val actual = theSaves(Chest(alsoListed = listOf(bare))).listed().saves

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save whose card cannot be read is listed as damaged by its adventure and name with why`() {
        // Given
        val torn = ListedSave.Damaged(SaveName(oldRoad, "torn"), "the card is cut short")
        val expected = listOf(SaveEntry.Damaged(SaveName(oldRoad, "torn"), "$THE_OLD_ROAD, torn", "the card is cut short"))

        // When
        val actual = theSaves(Chest(alsoListed = listOf(torn))).listed().saves

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the saves are listed newest first`() {
        // Given
        val expected = listOf("third", "second", "first")

        // When
        val actual = theSaves(aChestHolding("first", "second", "third")).listed().saves.map { it.name.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each scenes painting is read once the saves are listed`() {
        // Given
        val gallery = Gallery()
        val expected = listOf(ROAD_PAINTED)

        // When
        val actual = theSaves(aChestHolding("first", "second"), gallery = gallery).listed().pictures.keys.toList() to gallery.asked.map { it.first }

        // Then
        assertEquals(expected to expected, actual)
    }

    @Test
    fun `a save asked about is kept when the player says keep it`() {
        // Given
        val chest = aChestHolding("first")
        val holder = theSaves(chest)
        holder.askToDelete(holder.listed().saves.single())
        val expected = Pair<SaveEntry?, List<SaveName>>(null, emptyList())

        // When
        holder.keep()
        holder.delete()
        val actual = holder.listed().deleting to chest.deleted.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asking to delete a save puts the question about it`() {
        // Given
        val holder = theSaves(aChestHolding("first"))
        val save = holder.listed().saves.single()
        val expected: SaveEntry? = save

        // When
        holder.askToDelete(save)
        val actual = holder.listed().deleting

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save deleted as asked is thrown away and gone from the list`() {
        // Given
        val chest = aChestHolding("first", "second")
        val holder = theSaves(chest)
        holder.askToDelete(holder.listed().saves.first { it.name.name == "first" })
        val expected = listOf(SaveName(oldRoad, "first")) to listOf("second")

        // When
        holder.delete()
        val left = holder.listed().saves.map { it.name.name }
        val actual = chest.deleted.toList() to left

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the paintings shown stay shown while the saves are listed again after one is deleted`() {
        // Given
        val holder = theSaves(aChestHolding("first", "second"))
        holder.askToDelete(holder.listed().saves.first { it.name.name == "first" })
        val seen = mutableListOf<SavesScreen>()
        table.backgroundScope.launch(UnconfinedTestDispatcher(table.testScheduler)) { holder.screen.collect { seen += it } }
        val expected = listOf(listOf(ROAD_PAINTED))

        // When
        holder.delete()
        table.advanceUntilIdle()
        val actual = seen.filterIsInstance<SavesScreen.Listed>().map { it.pictures.keys.toList() }.distinct()

        // Then
        assertEquals(expected, actual)
    }

    // The cache lets the painting go while the saves are shown, so only the saves' own pictures keep it from being read.
    @Test
    fun `a painting shown is not asked for again when the saves are listed again after one is deleted`() {
        // Given
        val covers = CoverAtEveryPath()
        val pictures = PictureCache(covers)
        val chest = aChestHolding("first", "second")
        val holder = SavesHolder(chest, chest.deleteSave, pictures, table, worker, StoppedClock(), TimeZone.UTC)
        holder.askToDelete(holder.listed().saves.first { it.name.name == "first" })
        val others = (0 until PICTURES_KEPT).map { PicturePath.of("scenes/$it.webp") }
        runBlocking { others.forEach { pictures.bitmap(it) } }
        val expected = listOf(ROAD_PAINTED) + others

        // When
        holder.delete()
        holder.listed()
        val actual = covers.asked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a deleted save's painting is no longer held once the saves are listed again`() {
        // Given
        val chest = aChestHolding("on the road").apply { keep(aWalkOnTheOldRoad(at = "safe-road"), "safe") }
        val holder = theSaves(chest)
        holder.askToDelete(holder.listed().saves.first { it.name.name == "safe" })
        val expected = setOf(ROAD_PAINTED)

        // When
        holder.delete()
        val actual = holder.listed().pictures.keys

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save deleted as asked is told as deleted`() {
        // Given
        val chest = aChestHolding("first", "second")
        val holder = theSaves(chest)
        val asked = holder.listed().saves.first { it.name.name == "first" }
        holder.askToDelete(asked)
        val expected = asked

        // When
        holder.delete()
        val actual = holder.listed().deleted

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nothing is thrown away unless asked about first`() {
        // Given
        val chest = aChestHolding("first")
        val holder = theSaves(chest)
        holder.listed()
        val expected = emptyList<SaveName>()

        // When
        holder.delete()
        table.advanceUntilIdle()
        val actual = chest.deleted.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that cannot be deleted stays listed and the player is told why`() {
        // Given
        val chest = Chest(undeletable = "the disk is read only").apply { keep(onTheRoad, "first") }
        val holder = theSaves(chest)
        holder.askToDelete(holder.listed().saves.single())
        val expected = Notice("${titleOf(THE_OLD_ROAD)}, Saved · 1 hr. ago couldn't be deleted.", listOf("the disk is read only")) to 1

        // When
        holder.delete()
        val actual = holder.listed().let { it.refusal to it.saves.size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save that cannot be deleted puts the question away`() {
        // Given
        val chest = Chest(undeletable = "the disk is read only").apply { keep(onTheRoad, "first") }
        val holder = theSaves(chest)
        holder.askToDelete(holder.listed().saves.single())
        val expected: SaveEntry? = null

        // When
        holder.delete()
        val actual = holder.listed().deleting

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the saves are shelved under their adventures each in the order its newest save was kept`() {
        // Given
        val bare = SaveCard(SaveCard.Kind.Manual, NOON, null, null, null, false)
        val chest = Chest(
            alsoListed = listOf(
                ListedSave.Kept(SaveName(PluginId.of(MERE_LANE), "at the door"), cardOf(MERE_LANE), bare),
                ListedSave.Damaged(SaveName(oldRoad, "torn"), "the card is cut short"),
            ),
        ).apply { keep(onTheRoad, "first") }
        val expected = listOf(oldRoad to "first", oldRoad to "torn", PluginId.of(MERE_LANE) to "at the door")

        // When
        val actual = theSaves(chest).listed().saves.map { it.name.adventure to it.name.name }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the newest save is selected once the saves are listed`() {
        // Given
        val expected: SaveName? = SaveName(oldRoad, "second")

        // When
        val actual = theSaves(aChestHolding("first", "second")).listed().selected

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save the player selects is selected`() {
        // Given
        val holder = theSaves(aChestHolding("first", "second"))
        val first = holder.listed().saves.last()
        val expected: SaveName? = first.name

        // When
        holder.select(first)
        val actual = holder.listed().selected

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the save selected stays selected when another is deleted`() {
        // Given
        val holder = theSaves(aChestHolding("first", "second", "third"))
        val saves = holder.listed().saves
        holder.select(saves.last())
        holder.askToDelete(saves.first())
        val expected: SaveName? = SaveName(oldRoad, "first")

        // When
        holder.delete()
        val actual = holder.listed().selected

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the save selected is deleted the save after it is selected`() {
        // Given
        val holder = theSaves(aChestHolding("first", "second", "third"))
        val second = holder.listed().saves[1]
        holder.select(second)
        holder.askToDelete(second)
        val expected: SaveName? = SaveName(oldRoad, "first")

        // When
        holder.delete()
        val actual = holder.listed().selected

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the last save listed is deleted while selected the save before it is selected`() {
        // Given
        val holder = theSaves(aChestHolding("first", "second", "third"))
        val first = holder.listed().saves.last()
        holder.select(first)
        holder.askToDelete(first)
        val expected: SaveName? = SaveName(oldRoad, "second")

        // When
        holder.delete()
        val actual = holder.listed().selected

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `once the only save is deleted none is selected`() {
        // Given
        val holder = theSaves(aChestHolding("first"))
        holder.askToDelete(holder.listed().saves.single())
        val expected: SaveName? = null

        // When
        holder.delete()
        val actual = holder.listed().selected

        // Then
        assertEquals(expected, actual)
    }
}
