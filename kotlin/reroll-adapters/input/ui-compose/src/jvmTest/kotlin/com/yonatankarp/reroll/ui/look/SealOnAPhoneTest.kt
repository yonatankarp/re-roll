package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import kotlin.test.Test
import kotlin.test.assertEquals

// What a seal leaves behind where no key is named: no room and no mark, for every number it could carry.
@OptIn(ExperimentalTestApi::class)
class SealOnAPhoneTest {
    private fun ComposeUiTest.sideOf(number: Int?, small: Boolean): Pair<Dp, Dp> {
        setContent { BookTheme { Row(Modifier.testTag(HOST)) { Seal(number, small = small) } } }
        val bounds = onNodeWithTag(HOST).getUnclippedBoundsInRoot()
        return bounds.width to bounds.height
    }

    @Test
    fun `on a phone a seal takes no room whatever its number, even none, and at either size`() = onAPhone {
        // Given
        val expected = List(NUMBERS.size * 2) { 0.dp to 0.dp }

        // When
        val actual = NUMBERS.flatMap { number -> listOf(false, true).map { sideOf(number, it) } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop a seal takes its own room whatever its number, even none, and at either size`() = inADesktopWindow {
        // Given
        val expected = NUMBERS.flatMap { listOf(Sizes.seal to Sizes.seal, Sizes.tileSeal to Sizes.tileSeal) }

        // When
        val actual = NUMBERS.flatMap { number -> listOf(false, true).map { sideOf(number, it) } }

        // Then
        assertEquals(expected, actual)
    }

    // A card drawn bare on white at a pixel to a dp, at 20 dp in, so the seal's corner (8 dp out, 24 dp across) is read from the pixels.
    private fun ComposeUiTest.cornerOfACard(): PixelMap {
        setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                BookTheme { Box(Modifier.background(Color.White).padding(CARD_IN)) { BookCard({}, number = 3) { Box(Modifier.padding(PAD)) } } }
            }
        }
        return onRoot().captureToImage().toPixelMap()
    }

    private fun PixelMap.bare(): Boolean =
        (CORNER_X).all { x -> (CORNER_Y).all { y -> this[x, y] == Color.White } }

    @Test
    fun `on a phone nothing is drawn out past a numbered card's corner`() = onAPhone {
        // Given
        val expected = true

        // When
        val actual = cornerOfACard().bare()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a desktop the seal is drawn out past a numbered card's corner`() = inADesktopWindow {
        // Given
        val expected = false

        // When
        val actual = cornerOfACard().bare()

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val HOST = "host"
        val NUMBERS = listOf(1, 3, 9, 10, 11, 12, 13, null)
        val CARD_IN = 20.dp
        val PAD = 20.dp
        val CORNER_X = 12..15
        val CORNER_Y = 18..30
    }
}
