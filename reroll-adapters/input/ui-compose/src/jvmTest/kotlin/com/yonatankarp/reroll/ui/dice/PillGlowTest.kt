package com.yonatankarp.reroll.ui.dice

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onRoot
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.ui.fixtures.A_CRITICAL_DAGGER
import com.yonatankarp.reroll.ui.fixtures.THE_DAGGER_THROWN
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.look.Scheme
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals

// The glow round a Critical Hit's pill, as drawn: a gilt ring wide enough to be seen, which no other pill wears.
@OptIn(ExperimentalTestApi::class)
class PillGlowTest {
    /** How many pixels of [roll]'s pill, drawn alone, are the gilt of the ring round a celebrated one. */
    private fun ComposeUiTest.giltOf(roll: Roll): Int {
        setContent { BookTheme { Pill(roll) } }
        val pixels = onRoot().captureToImage().toPixelMap()
        return (0 until pixels.height).sumOf { y -> (0 until pixels.width).count { x -> pixels[x, y].near(Scheme.Light.giltLight) } }
    }

    private fun Color.near(other: Color): Boolean =
        abs(red - other.red) < CLOSE && abs(green - other.green) < CLOSE && abs(blue - other.blue) < CLOSE && alpha > OPAQUE

    @Test
    fun `a critical hit's pill is ringed in gilt all round`() = inADesktopWindow {
        // Given
        val expected = true

        // When
        val actual = giltOf(A_CRITICAL_DAGGER) >= LEAST_RING

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plain hit's pill wears no gilt`() = inADesktopWindow {
        // Given
        val expected = 0

        // When
        val actual = giltOf(THE_DAGGER_THROWN)

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        /** Colours this close in each channel are the same gilt, as drawn. */
        const val CLOSE = 0.03f

        /** Drawn over this, a pixel is not see-through. */
        const val OPAQUE = 0.9f

        /** A 3dp ring round a pill some 400 by 40: well over a thousand pixels; a hairline would give a few hundred. */
        const val LEAST_RING = 1_500
    }
}
