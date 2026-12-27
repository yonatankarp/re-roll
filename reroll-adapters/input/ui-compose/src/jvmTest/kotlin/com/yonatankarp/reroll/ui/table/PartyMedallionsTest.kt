package com.yonatankarp.reroll.ui.table

import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import com.yonatankarp.reroll.application.port.input.shown.Sheet
import com.yonatankarp.reroll.ui.fixtures.ASH
import com.yonatankarp.reroll.ui.fixtures.WARRIOR_TOKEN
import com.yonatankarp.reroll.ui.fixtures.WREN
import com.yonatankarp.reroll.ui.fixtures.aPlay
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theOldRoadOn
import kotlin.test.Test
import kotlin.test.assertEquals

// On the desktop the player's portrait, read, shows in the bar's medallion and in the party row under the painting.
@OptIn(ExperimentalTestApi::class)
class PartyMedallionsTest {
    // Made inside the window, once Compose's graphics are there.
    private fun red() = ImageBitmap(40, 40).also { Canvas(it).drawRect(0f, 0f, 40f, 40f, Paint().apply { color = Color.Red }) }
    private val pictured = Sheet(ASH.actor, ASH.title, ASH.subtitle, ASH.summary, ASH.tags, picture = WARRIOR_TOKEN)

    // Whether the red portrait shows in the bar (the window's top) and on the page under it.
    private fun redIn(party: List<Sheet>): Pair<Boolean, Boolean> {
        var found = false to false
        inADesktopWindow {
            val screen = theOldRoadOn(Page.of(aWalkOnTheOldRoad(party = party))).copy(pieces = mapOf(WARRIOR_TOKEN to red()))
            setContent { aPlay(screen) }
            waitForIdle()
            val drawn = onRoot().captureToImage().toPixelMap()
            fun any(rows: IntRange) = rows.any { y -> (0 until drawn.width).any { x -> drawn[x, y] == Color.Red } }
            found = any(0 until BAR) to any(BAR until drawn.height)
        }
        return found
    }

    @Test
    fun `the player's portrait shows in the bar and in the party row`() {
        // Given
        val expected = true to true

        // When
        val actual = redIn(listOf(pictured, WREN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a party with no pictures shows none, the medallions keeping their initials`() {
        // Given
        val expected = false to false

        // When
        val actual = redIn(listOf(ASH, WREN))

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        // The bar's band at the window's top, in pixels, short of the page.
        const val BAR = 60
    }
}
