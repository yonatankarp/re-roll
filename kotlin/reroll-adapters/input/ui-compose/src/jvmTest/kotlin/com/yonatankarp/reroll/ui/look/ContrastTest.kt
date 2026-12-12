package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlin.test.Test
import kotlin.test.assertEquals

// Each check is made in both schemes, the page by day and in the dark.
class ContrastTest {
    private val schemes = mapOf("by day" to Scheme.Light, "in the dark" to Scheme.Dark)

    private fun writingIn(scheme: Scheme) = listOf(
        "ink on the page" to (scheme.ink to scheme.parchment),
        "ink at the page's edge" to (scheme.ink to scheme.pageDeep),
        "ink on a panel" to (scheme.ink to scheme.panel),
        "ink on a slip" to (scheme.ink to scheme.vellum),
        "ink on a pressed slip" to (scheme.ink to scheme.band),
        "a hint on the page" to (scheme.muted to scheme.parchment),
        "a hint on a panel" to (scheme.muted to scheme.panel),
        "a hint on a slip" to (scheme.muted to scheme.vellum),
        "a label on the page" to (scheme.label to scheme.parchment),
        "a label on a panel" to (scheme.label to scheme.panel),
        "a hint at the page's edge" to (scheme.muted to scheme.pageDeep),
        "a label at the page's edge" to (scheme.label to scheme.pageDeep),
        "a heading on the page" to (scheme.accent to scheme.parchment),
        "a heading on a panel" to (scheme.accent to scheme.panel),
        "a heading on a slip" to (scheme.accent to scheme.vellum),
        "a heading on a pressed slip" to (scheme.accent to scheme.band),
        "a plain button pressed" to (ButtonLook.Plain.text(scheme) to scheme.band),
        "a preferred button" to (ButtonLook.Filled.text(scheme) to ButtonLook.Filled.rest(scheme)),
        "a preferred button pressed" to (ButtonLook.Filled.text(scheme) to ButtonLook.Filled.pressed(scheme)),
        "a seal's number" to (scheme.accentInk to scheme.wax),
        "a seal's number where the wax is lit" to (scheme.accentInk to scheme.waxLight),
        "the bar" to (scheme.leatherInk to scheme.leather),
        "a bar button" to (ButtonLook.Leather.text(scheme) to ButtonLook.Leather.rest(scheme)),
        "a bar button pressed" to (ButtonLook.Leather.text(scheme) to ButtonLook.Leather.pressed(scheme)),
        "the figures on the bar" to (scheme.leatherInk to scheme.leatherDeep),
        "a destructive button on the page" to (ButtonLook.Destructive.text(scheme) to scheme.parchment),
        "a destructive button in a letter" to (ButtonLook.Destructive.text(scheme) to scheme.vellum),
        "a destructive button at a letter's foot" to (ButtonLook.Destructive.text(scheme) to scheme.panel),
        "a destructive button pressed in a letter" to (ButtonLook.Destructive.text(scheme) to ButtonLook.Destructive.pressed(scheme).compositeOver(scheme.panel)),
        "a text button pressed on the page" to (ButtonLook.Text.text(scheme) to ButtonLook.Text.pressed(scheme).compositeOver(scheme.parchment)),
        "a chosen tile's words where its leather is lit" to (scheme.foil to scheme.selectedLight),
        "a chosen tile's words" to (scheme.foil to scheme.selected),
        "a chosen tile's words where its leather is deep" to (scheme.foil to scheme.selectedDeep),
        "a chosen save's small print where its leather is lit" to (scheme.accentInk to scheme.selectedLight),
        "a chosen save's small print" to (scheme.accentInk to scheme.selected),
        "an open ribbon" to (scheme.accentInk to scheme.fill),
        "a ribbon not open" to (scheme.accent to scheme.band),
        "a roll that succeeded in a folio" to (scheme.success to scheme.panel),
        "a cartouche's figure" to (scheme.ink to scheme.vellum),
    )

    // The ring is drawn outside its control, past a gap, so it is the ground around the control it must stand out from.
    private fun ringsIn(scheme: Scheme) = listOf(
        "the ring on the page" to contrast(ButtonLook.Plain.ring(scheme), scheme.parchment),
        "the ring at the page's edge" to contrast(ButtonLook.Plain.ring(scheme), scheme.pageDeep),
        "the ring on a panel" to contrast(ButtonLook.Plain.ring(scheme), scheme.panel),
        "the preferred button's ring on the page" to contrast(ButtonLook.Filled.ring(scheme), scheme.parchment),
        "a bar button's ring on the bar" to contrast(ButtonLook.Leather.ring(scheme), scheme.leather),
        "a preferred button on the page" to contrast(ButtonLook.Filled.rest(scheme), scheme.parchment),
        "a plain button's edge on the page" to contrast(ButtonLook.Plain.border(scheme), scheme.parchment),
        "a plain button's edge on a panel" to contrast(ButtonLook.Plain.border(scheme), scheme.panel),
        "a chosen slip's edge on its slip" to contrast(scheme.accent, scheme.band),
        "a chosen slip's edge on the page" to contrast(scheme.accent, scheme.parchment),
        "the saved check on the page" to contrast(scheme.success, scheme.parchment),
        "a destructive button's edge in a letter" to contrast(ButtonLook.Destructive.border(scheme), scheme.vellum),
        "a destructive button's edge at a letter's foot" to contrast(ButtonLook.Destructive.border(scheme), scheme.panel),
        "a chosen tile's edge on the page" to contrast(scheme.selectedEdge, scheme.parchment),
        "a chosen tile's edge on a panel" to contrast(scheme.selectedEdge, scheme.panel),
        "a chosen tile's check" to contrast(scheme.foil, scheme.selected),
        "a switch that is off on a panel" to contrast(scheme.trackOff, scheme.panel),
        "a switch that is on on a panel" to contrast(scheme.accent, scheme.panel),
        "a switch's knob on its track when off" to contrast(scheme.panel, scheme.trackOff),
        "a switch's check on its knob" to contrast(scheme.accent, scheme.panel),
        "a slider's thumb on a panel" to contrast(scheme.accent, scheme.panel),
        "a slider's filled track on a panel" to contrast(scheme.accent, scheme.panel),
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
    fun `every focus ring, control edge and chosen edge stands out from the ground it is drawn on at 3 to 1`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = schemes.flatMap { (light, scheme) ->
            ringsIn(scheme).filter { (_, ratio) -> ratio < NON_TEXT }.map { "${it.first} $light" }
        }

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

        /** WCAG's least contrast for what is not text, a control's outline among it. */
        const val NON_TEXT = 3f
    }
}
