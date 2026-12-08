package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals

// Each check is made in both schemes, the page by day and in the dark.
class ContrastTest {
    private val schemes = mapOf("by day" to Scheme.Light, "in the dark" to Scheme.Dark)

    private fun writingIn(scheme: Scheme) = listOf(
        "ink on the page" to (scheme.ink to scheme.parchment),
        "ink on a panel" to (scheme.ink to scheme.panel),
        "ink on a pressed panel" to (scheme.ink to scheme.pressed),
        "a hint on the page" to (scheme.muted to scheme.parchment),
        "a hint on a panel" to (scheme.muted to scheme.panel),
        "a heading on the page" to (scheme.accent to scheme.parchment),
        "a heading on a panel" to (scheme.accent to scheme.panel),
        "a heading on a pressed panel" to (scheme.accent to scheme.pressed),
        "a preferred button" to (scheme.accentInk to scheme.accent),
        "a preferred button pressed" to (scheme.accentInk to scheme.accentPressed),
        "the bar" to (scheme.leatherInk to scheme.leather),
        "the bar pressed" to (scheme.leatherInk to scheme.leatherPressed),
    )

    // What borders the ground is the ring, or, where the ring is drawn as a band inside it, the button around it.
    private fun ringsIn(scheme: Scheme) = listOf(
        "the preferred button's ring on its red" to contrast(ButtonLook.Filled.ring(scheme), ButtonLook.Filled.rest(scheme)),
        "the preferred button or its ring on the page" to bordering(ButtonLook.Filled, scheme, scheme.parchment),
        "the preferred button or its ring on a panel" to bordering(ButtonLook.Filled, scheme, scheme.panel),
        "a plain button's ring on the button" to contrast(ButtonLook.Plain.ring(scheme), ButtonLook.Plain.rest(scheme)),
        "a plain button's ring on the page" to contrast(ButtonLook.Plain.ring(scheme), scheme.parchment),
        "a plain button's ring on a panel" to contrast(ButtonLook.Plain.ring(scheme), scheme.panel),
        "a card's ring on a chosen card" to contrast(ButtonLook.Plain.ring(scheme), scheme.pressed),
        "a chosen card's red edge on its card" to contrast(scheme.accent, scheme.pressed),
        "a chosen card's red edge on the page" to contrast(scheme.accent, scheme.parchment),
        "a bar button's ring on the button" to contrast(ButtonLook.Leather.ring(scheme), ButtonLook.Leather.rest(scheme)),
        "a bar button's ring on the bar" to contrast(ButtonLook.Leather.ring(scheme), scheme.leather),
    )

    @Test
    fun `every text colour reads on the ground it is written on at AA contrast`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = schemes.flatMap { (light, scheme) ->
            writingIn(scheme).filter { (_, colours) -> contrast(colours.first, colours.second) < AA }.map { "${it.first} $light" }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every focus ring and chosen edge stands out from its control and the ground the control stands on at 3 to 1`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = schemes.flatMap { (light, scheme) ->
            ringsIn(scheme).filter { (_, ratio) -> ratio < NON_TEXT }.map { "${it.first} $light" }
        }

        // Then
        assertEquals(expected, actual)
    }

    /** The better contrast with [ground] of [look]'s ring and of the button it is drawn on. */
    private fun bordering(look: ButtonLook, scheme: Scheme, ground: Color): Float =
        maxOf(contrast(look.ring(scheme), ground), contrast(look.rest(scheme), ground))

    /** WCAG's contrast ratio between two colours, from 1 (none) to 21 (black on white). */
    private fun contrast(text: Color, ground: Color): Float {
        val (lighter, darker) = listOf(text.luminance(), ground.luminance()).sortedDescending()
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    private companion object {
        /** WCAG AA's least contrast for text. */
        const val AA = 4.5f

        /** WCAG's least contrast for what is not text, a control's outline among it. */
        const val NON_TEXT = 3f
    }
}
