package com.yonatankarp.reroll.ui.table

import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Scheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals

// A read-aloud box drawn alone, its pixels read: the gold rule stands whole on the side its words start from, and not
// on the other. Invented words only.
@OptIn(ExperimentalTestApi::class)
class ReadAloudRuleTest {
    // Whether the box's first and last four columns (the rule's whole width), at half its height, are all the gold
    // rule's colour, in [direction].
    private fun ruled(direction: LayoutDirection): Pair<Boolean, Boolean> {
        var edges = false to false
        inADesktopWindow {
            setContent {
                CompositionLocalProvider(LocalDensity provides Density(1f), LocalLayoutDirection provides direction) {
                    BookTheme { ReadAloud("A gate of rusted iron hangs open.", Modifier.width(300.dp).testTag(BOX)) }
                }
            }
            val pixels = onNodeWithTag(BOX).captureToImage().toPixelMap()
            val middle = pixels.height / 2
            val start = (0 until RULE).all { pixels[it, middle].near(GOLD) }
            val end = (0 until RULE).all { pixels[pixels.width - 1 - it, middle].near(GOLD) }
            edges = start to end
        }
        return edges
    }

    @Test
    fun `left to right, the rule is at the left edge and not the right`() {
        assertEquals(true to false, ruled(LayoutDirection.Ltr))
    }

    @Test
    fun `right to left, the rule is at the right edge and not the left`() {
        assertEquals(false to true, ruled(LayoutDirection.Rtl))
    }

    private fun Color.near(other: Color) = abs(red - other.red) + abs(green - other.green) + abs(blue - other.blue) < TOLERANCE

    private companion object {
        const val BOX = "read-aloud box"
        const val TOLERANCE = 0.06f

        // The rule's width in pixels at a density of 1: twice the rule size, 2dp.
        const val RULE = 4
        val GOLD = Scheme.Light.edge
    }
}
