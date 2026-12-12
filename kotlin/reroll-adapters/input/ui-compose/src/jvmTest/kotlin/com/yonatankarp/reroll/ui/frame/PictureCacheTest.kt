package com.yonatankarp.reroll.ui.frame

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.picture.Picture
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.application.port.input.picture.ReadPicture
import com.yonatankarp.reroll.ui.fixtures.BEGIN
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.Gallery
import com.yonatankarp.reroll.ui.fixtures.JAMMED_COVER
import com.yonatankarp.reroll.ui.fixtures.LOST_COVER
import com.yonatankarp.reroll.ui.fixtures.OLD_ROAD_COVER
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TORN_COVER
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theGallery
import com.yonatankarp.reroll.ui.fixtures.thePictures
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.shelf.SetupHolder
import com.yonatankarp.reroll.ui.shelf.ShelfHolder
import com.yonatankarp.reroll.ui.shelf.ShelfScreen
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals

class PictureCacheTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    /** The old road's cover, a real picture, at whatever path is asked; every path asked for is kept, in order. */
    private class Copies : ReadPicture {
        private val cover = Gallery().read(OLD_ROAD_COVER)
        val asked = mutableListOf<PicturePath>()

        override fun invoke(path: PicturePath): Picture = cover.also { asked += path }
    }

    private fun scene(number: Int) = PicturePath.of("scenes/$number.webp")

    @Test
    fun `a cover the shelf decoded is not decoded again for the setup or the shelf shown again`() {
        // Given
        val gallery = Gallery()
        val pictures = thePictures(gallery)
        val expected = listOf(OLD_ROAD_COVER) to true

        // When
        ShelfHolder(aShelfOf(THE_OLD_ROAD), pictures, Chest(), table, worker)
        table.advanceUntilIdle()
        val setup = SetupHolder(cardOf(THE_OLD_ROAD), theSettings(), pictures, table, worker)
        table.advanceUntilIdle()
        val shelf = ShelfHolder(aShelfOf(THE_OLD_ROAD), pictures, Chest(), table, worker)
        table.advanceUntilIdle()
        val shown = setup.screen.value.cover != null && (shelf.screen.value as? ShelfScreen.Listed)?.covers?.isNotEmpty() == true
        val actual = gallery.asked.map { (path) -> path } to shown

        // Then
        assertEquals(expected, actual)
    }

    // The first is drawn again once all are kept, so the second is the one drawn least recently when one more comes.
    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `in the game the cover the shelf drew is not decoded again for the setup`() = inADesktopWindow {
        // Given
        val gallery = Gallery()
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), theSettings(), pictures = theGallery(gallery)) }
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(titleOf(THE_OLD_ROAD)).fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
        val expected = listOf(OLD_ROAD_COVER)

        // When
        onAllNodesWithText(titleOf(THE_OLD_ROAD)).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(BEGIN).fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
        val actual = gallery.asked.map { (path) -> path }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `past its room the picture drawn least recently is let go and the rest are kept`() {
        // Given
        val copies = Copies()
        val pictures = PictureCache(copies)
        runBlocking {
            (0 until PICTURES_KEPT).forEach { pictures.bitmap(scene(it)) }
            pictures.bitmap(scene(0))
            pictures.bitmap(scene(PICTURES_KEPT))
        }
        val expected = (0..PICTURES_KEPT).map(::scene) + scene(1)

        // When
        runBlocking {
            pictures.bitmap(scene(1))
            pictures.bitmap(scene(0))
            pictures.bitmap(scene(PICTURES_KEPT))
        }
        val actual = copies.asked.toList()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture that is no picture, missing or unreadable is not kept and is read again when asked again`() {
        // Given
        val gallery = Gallery()
        val pictures = thePictures(gallery)
        val asked = listOf(TORN_COVER, LOST_COVER, JAMMED_COVER)
        val expected = asked + asked to listOf(null, null, null)

        // When
        val drawn = runBlocking {
            asked.forEach { pictures.bitmap(it) }
            asked.map { pictures.bitmap(it) }
        }
        val actual = gallery.asked.map { (path) -> path } to drawn

        // Then
        assertEquals(expected, actual)
    }
}
