package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals

class ContrastTest {
    @Test
    fun `every text colour reads on the ground it is written on at AA contrast`() {
        // Given
        val writing = listOf(
            "ink on the page" to (Palette.ink to Palette.parchment),
            "ink on a panel" to (Palette.ink to Palette.panel),
            "ink on a pressed panel" to (Palette.ink to Palette.pressed),
            "a hint on the page" to (Palette.muted to Palette.parchment),
            "a hint on a panel" to (Palette.muted to Palette.panel),
            "a heading on the page" to (Palette.accent to Palette.parchment),
            "a heading on a panel" to (Palette.accent to Palette.panel),
            "a preferred button" to (Palette.accentInk to Palette.accent),
            "a preferred button pressed" to (Palette.accentInk to Palette.accentPressed),
            "the bar" to (Palette.leatherInk to Palette.leather),
            "the bar pressed" to (Palette.leatherInk to Palette.leatherPressed),
        )
        val expected = emptyList<String>()

        // When
        val actual = writing.filter { (_, colours) -> contrast(colours.first, colours.second) < AA }.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    /** WCAG's contrast ratio between two colours, from 1 (none) to 21 (black on white). */
    private fun contrast(text: Color, ground: Color): Float {
        val (lighter, darker) = listOf(text.luminance(), ground.luminance()).sortedDescending()
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private companion object {
        /** WCAG AA's least contrast for text. */
        const val AA = 4.5f
    }
}
