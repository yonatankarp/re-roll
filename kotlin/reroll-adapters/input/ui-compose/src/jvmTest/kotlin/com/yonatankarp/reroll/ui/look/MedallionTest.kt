package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import kotlin.test.Test
import kotlin.test.assertEquals

// A medallion shows its person's picture where they have one, inside its rim, and their initial where they have none.
@OptIn(ExperimentalTestApi::class)
class MedallionTest {
    private val red = ImageBitmap(40, 40).also { Canvas(it).drawRect(0f, 0f, 40f, 40f, Paint().apply { color = Color.Red }) }

    private fun reds(picture: ImageBitmap?, name: String = "Hollis"): Pair<Boolean, Int> {
        var found = false to 0
        inADesktopWindow {
            setContent { BookTheme { Box(Modifier.testTag(MEDALLION)) { Medallion(name, Sizes.heroMedallion, picture = picture) } } }
            val drawn = onNodeWithTag(MEDALLION).captureToImage().toPixelMap()
            val all = (0 until drawn.width).flatMap { x -> (0 until drawn.height).map { y -> drawn[x, y] } }
            found = (drawn[drawn.width / 2, drawn.height / 2] == Color.Red) to all.count { it == Color.Red }
        }
        return found
    }

    @Test
    fun `a person with a picture is drawn by it, at the medallion's centre`() {
        // Given
        val expected = true

        // When
        val actual = reds(red).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a person with no picture is drawn by their initial, as before, with no picture in it`() {
        // Given
        val expected = 0

        // When
        val actual = reds(null).second

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the picture stays inside the rim, its corners left the page's`() {
        // Given
        val expected = false

        // When
        val actual = inCorner(red)

        // Then
        assertEquals(expected, actual)
    }

    private fun inCorner(picture: ImageBitmap): Boolean {
        var red = false
        inADesktopWindow {
            setContent { BookTheme { Box(Modifier.testTag(MEDALLION)) { Medallion("Hollis", Sizes.heroMedallion, picture = picture) } } }
            val drawn = onNodeWithTag(MEDALLION).captureToImage().toPixelMap()
            red = drawn[1, 1] == Color.Red
        }
        return red
    }

    private companion object {
        const val MEDALLION = "medallion"
    }
}
