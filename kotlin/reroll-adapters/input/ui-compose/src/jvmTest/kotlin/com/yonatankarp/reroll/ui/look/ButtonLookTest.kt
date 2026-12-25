package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals

// Each check is made in both schemes, the page by day and in the dark.
class ButtonLookTest {
    @Test
    fun `the book has two looks of button, one filled with ink and one outlined in the gold rule`() {
        // Given
        val expected = listOf(Scheme.Light, Scheme.Dark).map { scheme ->
            listOf(
                Triple(scheme.ink, scheme.ink, scheme.parchment),
                Triple(Color.Transparent, scheme.edge, scheme.ink),
            )
        }

        // When
        val actual = listOf(Scheme.Light, Scheme.Dark).map { scheme ->
            ButtonLook.entries.map { Triple(it.rest(scheme), it.border(scheme), it.text(scheme)) }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a destructive quiet button writes its words in danger's red, an ordinary one in ink`() {
        // Given
        val expected = listOf(Scheme.Light, Scheme.Dark).map { scheme -> scheme.danger to scheme.ink }

        // When
        val actual = listOf(Scheme.Light, Scheme.Dark).map { scheme ->
            ButtonLook.Quiet.text(scheme, destructive = true) to ButtonLook.Quiet.text(scheme, destructive = false)
        }

        // Then
        assertEquals(expected, actual)
    }
}
