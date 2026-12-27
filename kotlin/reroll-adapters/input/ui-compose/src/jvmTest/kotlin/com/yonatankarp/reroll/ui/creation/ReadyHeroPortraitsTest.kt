package com.yonatankarp.reroll.ui.creation

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.ui.fixtures.WARRIOR_TOKEN
import com.yonatankarp.reroll.ui.fixtures.aCreationStep
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.theWaysInWithAPortrait
import com.yonatankarp.reroll.ui.frame.WidthClass
import kotlin.test.Test
import kotlin.test.assertEquals

// A ready hero whose portrait is read is drawn by it in a medallion, in place of its class's picture; one with none, or
// whose portrait cannot be read, keeps its class's picture; and either is read out by its name, as before.
@OptIn(ExperimentalTestApi::class)
class ReadyHeroPortraitsTest {
    private val theWaysIn = theWaysInWithAPortrait(WARRIOR_TOKEN)
    private val readyHeroes = theWaysIn.doors[0]
    private val pictured = readyHeroes.choices[0]

    // Made inside the window, once Compose's graphics are there.
    private fun red() = ImageBitmap(40, 40).also { Canvas(it).drawRect(0f, 0f, 40f, 40f, Paint().apply { color = Color.Red }) }

    /** How many portraits and class pictures the ready heroes show, and the red the portraits paint, the portrait read from [read]. */
    private fun drawn(width: WidthClass, read: (ImageBitmap) -> Map<PicturePath, ImageBitmap>): Triple<Int, Int, Int> {
        var found = Triple(0, 0, 0)
        val look: ComposeUiTest.() -> Unit = {
            val pictures = read(red())
            setContent { aCreationStep(theWaysIn, Making.Through(readyHeroes), width, pictures = pictures) }
            val portraits = onAllNodesWithTag(TILE_PORTRAIT, useUnmergedTree = true)
            val reds = portraits.fetchSemanticsNodes().indices.sumOf { at ->
                portraits[at].captureToImage().toPixelMap().let { map -> (0 until map.width).sumOf { x -> (0 until map.height).count { y -> map[x, y] == Color.Red } } }
            }
            found = Triple(portraits.fetchSemanticsNodes().size, onAllNodesWithTag(TILE_PICTURE, useUnmergedTree = true).fetchSemanticsNodes().size, reds)
        }
        if (width == WidthClass.Phone) onAPhone { look() } else inADesktopWindow { look() }
        return found
    }

    @Test
    fun `a ready hero with a portrait is drawn by it, the others by their class`() {
        // Given
        val heroes = readyHeroes.choices.size
        val expected = listOf(1, heroes - 1, true)

        // When
        val actual = drawn(WidthClass.Desktop) { mapOf(WARRIOR_TOKEN to it) }.let { (portraits, glyphs, reds) -> listOf(portraits, glyphs, reds > 0) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone too, the ready hero with a portrait is drawn by it`() {
        // Given
        val expected = listOf(1, true)

        // When
        val actual = drawn(WidthClass.Phone) { mapOf(WARRIOR_TOKEN to it) }.let { (portraits, _, reds) -> listOf(portraits, reds > 0) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a portrait not read leaves every ready hero its class's picture`() {
        // Given
        val expected = Triple(0, readyHeroes.choices.size, 0)

        // When
        val actual = drawn(WidthClass.Desktop) { emptyMap() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ready hero drawn by its portrait is read out by its name`() = inADesktopWindow {
        // Given
        val picture = red()
        setContent { aCreationStep(theWaysIn, Making.Through(readyHeroes), pictures = mapOf(WARRIOR_TOKEN to picture)) }
        val expected = 1

        // When
        val actual = onAllNodes(hasClickAction() and hasText(pictured.label)).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }
}
