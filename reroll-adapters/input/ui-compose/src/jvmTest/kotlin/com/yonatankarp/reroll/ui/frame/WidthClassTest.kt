package com.yonatankarp.reroll.ui.frame

import androidx.window.core.layout.WindowSizeClass
import androidx.window.core.layout.computeWindowSizeClass
import kotlin.test.Test
import kotlin.test.assertEquals

class WidthClassTest {
    @Test
    fun `a window's width picks its width class at the phone's and the desktop's edges`() {
        // Given
        val windows = listOf(
            360 to WidthClass.Phone,
            599 to WidthClass.Phone,
            600 to WidthClass.Tablet,
            839 to WidthClass.Tablet,
            840 to WidthClass.Desktop,
            1280 to WidthClass.Desktop,
        )
        val expected = windows.map { it.second }

        // When
        val actual = windows.map { (width, _) -> WidthClass.of(WindowSizeClass.BREAKPOINTS_V1.computeWindowSizeClass(width.toFloat(), TALL)) }

        // Then
        assertEquals(expected, actual)
    }

    private companion object {
        const val TALL = 900f
    }
}
