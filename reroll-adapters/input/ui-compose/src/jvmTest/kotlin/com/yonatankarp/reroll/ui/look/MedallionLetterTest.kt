package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import com.yonatankarp.reroll.ui.fixtures.AtTextSize
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.frame.TextSize
import kotlin.test.Test
import kotlin.test.assertEquals

// A medallion's initial stands in for a picture, so it is sized to the disc: the player's text size leaves it as it is.
@OptIn(ExperimentalTestApi::class)
class MedallionLetterTest {
    @Test
    fun `a medallion's initial is as tall at the largest text as at the regular text`() {
        // Given
        val expected = inkRows(TextSize.Regular)

        // When
        val actual = inkRows(TextSize.Largest)

        // Then
        assertEquals(expected, actual)
    }

    /** The rows of the medallion's disc, inside its rim, that the initial's ink reaches, drawn at [size]. */
    private fun inkRows(size: TextSize): Int {
        var rows = 0
        inADesktopWindow {
            var ink = Color.Unspecified
            setContent {
                AtTextSize(size) {
                    BookTheme {
                        ink = Palette.ink
                        Box(Modifier.testTag(MEDALLION)) { Medallion("Hollis", Sizes.heroMedallion) }
                    }
                }
            }
            waitForIdle()
            val drawn = onNodeWithTag(MEDALLION).captureToImage().toPixelMap()
            val rim = drawn.height / RIM_SHARE
            val inked = { x: Int, y: Int -> drawn[x, y].let { kotlin.math.abs(it.red - ink.red) + kotlin.math.abs(it.green - ink.green) + kotlin.math.abs(it.blue - ink.blue) < NEAR_INK } }
            rows = (rim until drawn.height - rim).count { y -> (rim until drawn.width - rim).any { x -> inked(x, y) } }
        }
        return rows
    }

    private companion object {
        const val MEDALLION = "medallion"

        /** The edge of the drawn medallion left out, as a share of its side, so the brass rim is never read as ink. */
        const val RIM_SHARE = 8

        /** How near a pixel's colour is to the ink's, summed over its channels, to be read as the initial's ink. */
        const val NEAR_INK = 0.3f
    }
}
