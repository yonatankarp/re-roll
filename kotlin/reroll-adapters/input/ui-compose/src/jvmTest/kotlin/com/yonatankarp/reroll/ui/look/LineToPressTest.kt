package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

// A line of the page to press: read out as a button, ringed with the keyboard's focus, darkened to the band while pressed.
@OptIn(ExperimentalTestApi::class)
class LineToPressTest {
    @Test
    fun `a line to press is read out as a button`() = inADesktopWindow {
        // Given
        aLine()
        val expected = Role.Button

        // When
        // The line merges its words into one node: the one that is pressed.
        val actual = onNodeWithText(WORDS).fetchSemanticsNode().config[SemanticsProperties.Role]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line with the keyboard's focus wears a ring it does not wear at rest`() = inADesktopWindow {
        // Given
        aLine()
        val atRest = picture()

        // When
        onNodeWithText(WORDS).requestFocus()
        val actual = picture()

        // Then
        assertNotEquals(atRest, actual)
    }

    @Test
    fun `a line held down darkens to the band`() = inADesktopWindow {
        // Given: pressing a line gives it the keyboard's focus too, so its ring alone would tell a press from rest.
        aLine()
        val atRest = picture()

        // When
        onNodeWithText(WORDS).performMouseInput {
            moveTo(center)
            press()
        }
        val actual = band in picture()

        // Then
        assertFalse(band in atRest, "the band is not on the line at rest")
        assertTrue(actual, "the band is on the line held down")
    }

    private var band = Color.Unspecified

    private fun ComposeUiTest.aLine() = setContent {
        BookTheme {
            band = Palette.band
            // Room around the line, so the ring drawn outside it is in the picture.
            Box(Modifier.testTag(AROUND).padding(SPACE)) {
                LineToPress({}, Modifier.width(WIDE)) { Text(WORDS, Modifier.padding(SPACE)) }
            }
        }
    }

    /** What the line and the room around it look like, every pixel. */
    private fun ComposeUiTest.picture(): List<Color> =
        onNodeWithTag(AROUND).captureToImage().toPixelMap().let { map -> (0 until map.height).flatMap { y -> (0 until map.width).map { x -> map[x, y] } } }

    private companion object {
        const val WORDS = "Take the hill path"
        const val AROUND = "around"
        val SPACE = 16.dp
        val WIDE = 300.dp
    }
}
