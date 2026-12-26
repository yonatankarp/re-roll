package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import com.yonatankarp.reroll.ui.creation.Making
import com.yonatankarp.reroll.ui.fixtures.WARRIOR_TOKEN
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theClassStepPictured
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import com.yonatankarp.reroll.ui.fixtures.theWaysInWithAPortrait
import kotlin.test.Test
import kotlin.test.assertEquals

// The game page hands the pieces read to the ready heroes and to the hero being made, so their pictures, read, show
// on the page.
@OptIn(ExperimentalTestApi::class)
class ReadyHeroPortraitOnThePageTest {
    // Made inside the window, once Compose's graphics are there.
    private fun red() = ImageBitmap(40, 40).also { Canvas(it).drawRect(0f, 0f, 40f, 40f, Paint().apply { color = Color.Red }) }

    private fun redShown(read: Boolean): Boolean {
        var found = false
        inADesktopWindow {
            val waysIn = theWaysInWithAPortrait(WARRIOR_TOKEN)
            val pieces = if (read) mapOf(WARRIOR_TOKEN to red()) else emptyMap()
            val screen = theOldRoadOn(Page.of(aWalkOnTheOldRoad(party = emptyList()).copy(creation = waysIn)))
                .copy(pieces = pieces, making = Making.Through(waysIn.doors[0]))
            setContent { aPlay(screen) }
            waitForIdle()
            val drawn = onRoot().captureToImage().toPixelMap()
            found = (0 until drawn.height).any { y -> (0 until drawn.width).any { x -> drawn[x, y] == Color.Red } }
        }
        return found
    }

    @Test
    fun `a ready hero's portrait, read, shows on the page`() {
        // Given
        val expected = true

        // When
        val actual = redShown(read = true)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a ready hero's portrait not read shows nothing of it`() {
        // Given
        val expected = false

        // When
        val actual = redShown(read = false)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the desktop the hero being made shows its picture, read, on its own page`() {
        // Given
        var actual = false
        val expected = true

        // When
        inADesktopWindow {
            val step = theClassStepPictured(hero = WARRIOR_TOKEN)
            val screen = theOldRoadOn(Page.of(aWalkOnTheOldRoad(party = emptyList()).copy(creation = step))).copy(pieces = mapOf(WARRIOR_TOKEN to red()))
            setContent { aPlay(screen) }
            waitForIdle()
            val drawn = onRoot().captureToImage().toPixelMap()
            actual = (0 until drawn.height).any { y -> (0 until drawn.width).any { x -> drawn[x, y] == Color.Red } }
        }

        // Then
        assertEquals(expected, actual)
    }
}
