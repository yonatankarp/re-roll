package com.yonatankarp.reroll.ui.shelf

import com.yonatankarp.reroll.application.port.input.content.InstallZip
import com.yonatankarp.reroll.application.port.input.content.ZipInstalled
import com.yonatankarp.reroll.ui.fixtures.BrokenInstalls
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.Cupboard
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.Opener
import com.yonatankarp.reroll.ui.fixtures.Shelving
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.thePictures
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.SOMETHING_WRONG
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

// A game with a content folder offers it on the shelf: shown, and a zip the player picks installed in it.
class ShelfContentFolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private fun aShelf(install: InstallZip = Cupboard(ZipInstalled.NonePicked), open: Opener = Opener(), listing: Shelving = Shelving(THE_OLD_ROAD)) =
        ShelfHolder(listing, thePictures(), Chest(), table, worker, content = ContentCases(open, install)).also { table.advanceUntilIdle() }

    @Test
    fun `a game with a content folder offers it once the adventures are listed`() {
        // Given
        val expected = ShelfScreen.Install.Offered

        // When
        val actual = aShelf().screen.value.install

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a game with no content folder offers none`() {
        // Given
        val expected = null

        // When
        val actual = ShelfHolder(aShelfOf(THE_OLD_ROAD), thePictures(), Chest(), table, worker).also { table.advanceUntilIdle() }.screen.value.install

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `showing the content folder shows it once`() {
        // Given
        val opener = Opener()
        val holder = aShelf(open = opener)
        val expected = 1

        // When
        holder.openFolder()
        table.advanceUntilIdle()
        val actual = opener.shown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a content folder that cannot be shown is told with what went wrong`() {
        // Given
        val holder = aShelf(open = Opener("no file manager"))
        val expected = ShelfScreen.Install.Failed(Notice(CANT_SHOW_FOLDER, listOf("no file manager")))

        // When
        holder.openFolder()
        table.advanceUntilIdle()
        val actual = holder.screen.value.install

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zip installed is told by what it held`() {
        // Given
        val holder = aShelf(Cupboard(ZipInstalled.Installed(listOf("tale", "realm"))))
        val expected = ShelfScreen.Install.Installed("Installed tale, realm.")

        // When
        holder.installZip()
        table.advanceUntilIdle()
        val actual = holder.screen.value.install

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the adventures a zip installs are on the shelf once it is installed`() {
        // Given
        val listing = Shelving(THE_OLD_ROAD)
        val holder = aShelf(Cupboard(ZipInstalled.Installed(listOf(MERE_LANE)), shelf = listing), listing = listing)
        val expected = listOf(THE_OLD_ROAD, MERE_LANE)

        // When
        holder.installZip()
        table.advanceUntilIdle()
        val actual = holder.screen.value.adventures.map { it.id.value }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a zip refused is told in the words the game gives`() {
        // Given
        val holder = aShelf(Cupboard(ZipInstalled.Refused("The zip is empty.")))
        val expected = ShelfScreen.Install.Failed(Notice("The zip is empty."))

        // When
        holder.installZip()
        table.advanceUntilIdle()
        val actual = holder.screen.value.install

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no zip picked after a refusal leaves nothing told and lists nothing again`() {
        // Given
        val listing = Shelving(THE_OLD_ROAD)
        val holder = aShelf(Cupboard(ZipInstalled.Refused("The zip is empty."), ZipInstalled.NonePicked), listing = listing)
        holder.installZip()
        table.advanceUntilIdle()
        val expected = ShelfScreen.Install.Offered to 1

        // When
        holder.installZip()
        table.advanceUntilIdle()
        val actual = holder.screen.value.install to listing.listed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an install that throws is told with what went wrong`() {
        // Given
        val holder = aShelf(BrokenInstalls("the disk is full"))
        val expected = ShelfScreen.Install.Failed(Notice(SOMETHING_WRONG, listOf("the disk is full")))

        // When
        holder.installZip()
        table.advanceUntilIdle()
        val actual = holder.screen.value.install

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `while a zip is installed its buttons take no press and a second press installs nothing more`() {
        // Given
        val installs = Cupboard(ZipInstalled.Installed(listOf("tale")))
        val holder = aShelf(installs)
        val expected = ShelfScreen.Install.Working to 1

        // When
        holder.installZip()
        val working = holder.screen.value.install
        holder.installZip()
        table.advanceUntilIdle()
        val actual = working to installs.installs

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the adventures are listed again when the window comes back to the player and not before`() {
        // Given
        val listing = Shelving(THE_OLD_ROAD)
        val holder = aShelf(listing = listing)
        val expected = listOf(1, 2)

        // When
        holder.windowFocused(true)
        table.advanceUntilIdle()
        val before = listing.listed
        holder.windowFocused(false)
        holder.windowFocused(true)
        table.advanceUntilIdle()
        val actual = listOf(before, listing.listed)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the adventures are listed again once for each time the store is left`() {
        // Given
        val listing = Shelving(THE_OLD_ROAD)
        val holder = aShelf(listing = listing)
        table.advanceUntilIdle()
        val expected = listOf(2, 2)

        // When
        holder.storeLeft(1)
        table.advanceUntilIdle()
        val once = listing.listed
        holder.storeLeft(1)
        table.advanceUntilIdle()
        val actual = listOf(once, listing.listed)

        // Then
        assertEquals(expected, actual)
    }

    /** Where installing stands, none while the shelf is listing. */
    private val ShelfScreen.install
        get() = when (this) {
            ShelfScreen.Listing, is ShelfScreen.Failed -> null
            is ShelfScreen.Listed -> install
        }

    /** The adventures the shelf shows, none while it is listing. */
    private val ShelfScreen.adventures
        get() = when (this) {
            ShelfScreen.Listing, is ShelfScreen.Failed -> emptyList()
            is ShelfScreen.Listed -> adventures
        }
}
