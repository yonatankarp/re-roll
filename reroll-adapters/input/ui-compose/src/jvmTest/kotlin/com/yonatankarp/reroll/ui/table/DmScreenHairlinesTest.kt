package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.frame.WidthClass
import com.yonatankarp.reroll.ui.look.Battle
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Scheme
import com.yonatankarp.reroll.ui.look.Sizes
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals

// The DM's screen drawn bare, at a pixel to a dp: a white board, no actions, and the turn's end a black bar, so the
// hairlines that set the panel and the sheet off from the board, and the sheet's foot, are read from the pixels. The
// screenshots show the same, but they are compared only on CI, so these pin the hairlines on every machine.
@OptIn(ExperimentalTestApi::class)
class DmScreenHairlinesTest {
    private fun ComposeUiTest.drawn(width: WidthClass): PixelMap {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                BookTheme {
                    Battlefield(
                        width, mapped = false, picked = null, tapped = null, onConfirm = {},
                        endTurn = { Box(Modifier.fillMaxWidth().height(BAR).background(Color.Black)) },
                        board = { Box(it.background(Color.White)) },
                        actions = {},
                    )
                }
            }
        }
        return onRoot().captureToImage().toPixelMap()
    }

    private fun PixelMap.hairline(x: Int, y: Int) = this[x, y].near(Scheme.Light.cardEdge)

    @Test
    fun `on a desktop a hairline sets the panel off from the board`() = inADesktopWindow {
        // Given
        val pixels = drawn(WidthClass.Desktop)
        val expected = listOf(pixels.width - Battle.panel.value.toInt() - 1)

        // When
        val actual = (0 until pixels.width).filter { pixels.hairline(it, pixels.height / 2) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a phone a hairline tops the sheet and another tops its foot, the foot's step a margin inside it`() = onAPhone {
        // Given
        val pixels = drawn(WidthClass.Phone)
        val margin = Sizes.margin.value.toInt()
        val bar = (0 until pixels.height).filter { pixels[pixels.width / 2, it].near(Color.Black) }
        val expected = Triple(2, bar.first() - margin - 1, pixels.height - margin - 1)

        // When
        val lines = (0 until pixels.height).filter { pixels.hairline(EDGE, it) }
        val actual = Triple(lines.size, lines.last(), bar.last())

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        val BAR = 40.dp

        /** A column in the sheet's side margin, clear of the handle and the foot's step. */
        const val EDGE = 4

        fun Color.near(other: Color) = listOf(red - other.red, green - other.green, blue - other.blue, alpha - other.alpha).all { abs(it) < 0.03f }
    }
}
