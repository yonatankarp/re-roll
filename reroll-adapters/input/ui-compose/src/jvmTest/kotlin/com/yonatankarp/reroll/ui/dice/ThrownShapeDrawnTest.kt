package com.yonatankarp.reroll.ui.dice

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import com.yonatankarp.reroll.application.port.input.shown.Roll
import com.yonatankarp.reroll.ui.fixtures.THE_DAGGER_THROWN
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// The thrown die is drawn in the shape of its own sides: the same roll on a d6 to a d20, at rest on the same face with
// the same note, draws five different dice. Only the shape differs between them, so a table that drew every die as a
// d20 would draw five alike (#416, 5b).
@OptIn(ExperimentalTestApi::class)
class ThrownShapeDrawnTest {
    @Test
    fun `the same roll thrown on a d6, d8, d10, d12 and d20 is drawn as five different dice`() = inADesktopWindow {
        // Given
        var sides by mutableIntStateOf(SIDES.first())
        setContent {
            BookTheme(still = true) {
                Box(Modifier.testTag(TAG)) {
                    ThrownDice(listOf(THE_DAGGER_THROWN.copy(kept = Roll.Kept(sides, FACE))), onDone = {})
                }
            }
        }
        val expected = SIDES.size

        // When
        val drawn = SIDES.map { each ->
            sides = each
            waitForIdle()
            onNodeWithTag(TAG).captureToImage().toPixelMap().let { map -> (0 until map.height).flatMap { y -> (0 until map.width).map { x -> map[x, y] } } }
        }
        val actual = drawn.distinct().size

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val TAG = "thrown"
        val SIDES = listOf(6, 8, 10, 12, 20)

        /** A face every one of the five dice has, neither its highest nor its lowest, so each is drawn in the same colours. */
        const val FACE = 4
    }
}
