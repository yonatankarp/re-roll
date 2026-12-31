package com.yonatankarp.reroll.desktop

import java.awt.image.BufferedImage
import kotlin.test.Test
import kotlin.test.assertEquals

// The game's icon as its window wears it, read from the desktop's own resources.
class WindowIconsTest {
    @Test
    fun `the window's icon is found and read at every size it is bundled at, each that size`() {
        // Given
        val expected = listOf(16 to 16, 32 to 32, 48 to 48, 256 to 256)

        // When
        val actual = WINDOW_ICON_SIZES.map(::windowIcon).filterIsInstance<BufferedImage>().map { it.width to it.height }

        // Then
        assertEquals(expected, actual)
    }
}
