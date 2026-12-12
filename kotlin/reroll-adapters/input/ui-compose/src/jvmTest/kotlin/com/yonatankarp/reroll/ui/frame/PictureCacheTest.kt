package com.yonatankarp.reroll.ui.frame

import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.CoverAtEveryPath
import com.yonatankarp.reroll.ui.fixtures.Gallery
import com.yonatankarp.reroll.ui.fixtures.LOST_COVER
import com.yonatankarp.reroll.ui.fixtures.OLD_ROAD_COVER
import com.yonatankarp.reroll.ui.fixtures.OverlappingReads
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.thePictures
import com.yonatankarp.reroll.ui.fixtures.theSettings
import com.yonatankarp.reroll.ui.shelf.SetupHolder
import com.yonatankarp.reroll.ui.shelf.ShelfHolder
import com.yonatankarp.reroll.ui.shelf.ShelfScreen
import kotlinx.coroutines.async
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals

class PictureCacheTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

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

    // The first is asked for again once all are kept, so the second is the one asked for least recently when one more
    // comes.
    @Test
    fun `past its room the picture asked for least recently is let go and the rest are kept`() {
        // Given
        val covers = CoverAtEveryPath()
        val pictures = PictureCache(covers)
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
        val actual = covers.asked.toList()

        // Then
        assertEquals(expected, actual)
    }

    // A missing picture, one that is no picture and one whose reading throws all reach the cache as no picture to
    // draw, so one of them stands for all three.
    @Test
    fun `a missing picture is not kept and is read again when asked again`() {
        // Given
        val gallery = Gallery()
        val pictures = thePictures(gallery)
        val expected = listOf(LOST_COVER, LOST_COVER)

        // When
        runBlocking { repeat(expected.size) { pictures.bitmap(LOST_COVER) } }
        val actual = gallery.asked.map { (path) -> path }

        // Then
        assertEquals(expected, actual)
    }

    // The first read waits for a second to begin, half a second at most: only a second read let in meanwhile ends it.
    @Test
    fun `a picture asked for on two threads at once is decoded once`() {
        // Given
        val reads = OverlappingReads()
        val pictures = PictureCache(reads)
        val expected = 1

        // When
        Executors.newFixedThreadPool(2).asCoroutineDispatcher().use { threads ->
            runBlocking { List(2) { async(threads) { pictures.bitmap(scene(0)) } }.awaitAll() }
        }
        val actual = reads.reads

        // Then
        assertEquals(expected, actual)
    }
}
