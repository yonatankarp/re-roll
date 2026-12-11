package com.yonatankarp.reroll.ui.look

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import kotlin.test.Test
import kotlin.test.assertEquals

// A seal's size as what holds it asks for it.
@OptIn(ExperimentalTestApi::class)
class SealTest {
    @Test
    fun `a seal asked how tall it wants to be in a wide row answers its own side`() = inADesktopWindow {
        // Given
        setContent { BookTheme { Box(Modifier.width(WIDE_ROW).height(IntrinsicSize.Max).testTag(ROW)) { Seal(1) } } }
        val expected = Sizes.seal

        // When
        val actual = onNodeWithTag(ROW).getUnclippedBoundsInRoot().let { it.bottom - it.top }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val ROW = "row"
        val WIDE_ROW = 600.dp
    }
}
