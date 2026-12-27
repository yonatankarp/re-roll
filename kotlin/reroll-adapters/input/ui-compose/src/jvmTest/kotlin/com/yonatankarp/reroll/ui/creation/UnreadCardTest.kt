package com.yonatankarp.reroll.ui.creation

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import com.yonatankarp.reroll.application.port.input.picture.PicturePath
import com.yonatankarp.reroll.ui.fixtures.WARRIOR_TOKEN
import com.yonatankarp.reroll.ui.fixtures.aCreationStep
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.theClassStepPictured
import kotlin.test.Test
import kotlin.test.assertEquals

// A class card whose picture was not read keeps its glyph, though other pictures were read.
@OptIn(ExperimentalTestApi::class)
class UnreadCardTest {
    @Test
    fun `a card whose picture is unread keeps its glyph beside other pictures read`() {
        // Given
        val step = theClassStepPictured(card = WARRIOR_TOKEN)
        var actual = -1
        val expected = 0

        // When
        inADesktopWindow {
            setContent { aCreationStep(step, pictures = mapOf(PicturePath.of("someone-else.webp") to ImageBitmap(4, 4))) }
            actual = onAllNodesWithTag(TILE_PORTRAIT, useUnmergedTree = true).fetchSemanticsNodes().size
        }

        // Then
        assertEquals(expected, actual)
    }
}
