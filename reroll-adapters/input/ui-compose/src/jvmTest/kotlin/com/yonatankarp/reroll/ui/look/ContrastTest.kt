package com.yonatankarp.reroll.ui.look

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.yonatankarp.reroll.ui.look.Battle.riskyRoute
import com.yonatankarp.reroll.ui.look.Battle.routeHalo
import kotlin.test.Test
import kotlin.test.assertEquals

// Each check is made in both schemes, the page by day and in the dark.
class ContrastTest {
    private val schemes = mapOf("by day" to Scheme.Light, "in the dark" to Scheme.Dark)

    private fun writingIn(scheme: Scheme) = listOf(
        "ink on the page" to (scheme.ink to scheme.parchment),
        "ink where the light falls on the page" to (scheme.ink to scheme.pageCentre),
        "ink at the page's edge" to (scheme.ink to scheme.pageDeep),
        "ink on a panel" to (scheme.ink to scheme.panel),
        "ink on a slip" to (scheme.ink to scheme.vellum),
        "ink on a pressed slip" to (scheme.ink to scheme.band),
        "ink on a chosen slip" to (scheme.ink to scheme.wash.compositeOver(scheme.vellum)),
        "ink at a chosen slip's foot" to (scheme.ink to scheme.wash.compositeOver(scheme.panel)),
        "a hint on the page" to (scheme.muted to scheme.parchment),
        "a hint on a panel" to (scheme.muted to scheme.panel),
        "a hint on a slip" to (scheme.muted to scheme.vellum),
        "a hint at the page's edge" to (scheme.muted to scheme.pageDeep),
        "a hint on a chosen slip" to (scheme.muted to scheme.wash.compositeOver(scheme.vellum)),
        "danger on the page" to (scheme.danger to scheme.parchment),
        "danger on a slip" to (scheme.danger to scheme.vellum),
        "danger on a panel" to (scheme.danger to scheme.panel),
        "danger at the page's edge" to (scheme.danger to scheme.pageDeep),
        "a primary button" to (ButtonLook.Primary.text(scheme) to ButtonLook.Primary.rest(scheme)),
        "a primary button pressed" to (ButtonLook.Primary.text(scheme) to ButtonLook.Primary.pressed(scheme)),
        "a quiet button on the page" to (ButtonLook.Quiet.text(scheme) to scheme.parchment),
        "a quiet button pressed on the page" to (ButtonLook.Quiet.text(scheme) to ButtonLook.Quiet.pressed(scheme).compositeOver(scheme.parchment)),
        "a quiet button pressed in a letter" to (ButtonLook.Quiet.text(scheme) to ButtonLook.Quiet.pressed(scheme).compositeOver(scheme.panel)),
        "a destructive quiet button on the page" to (ButtonLook.Quiet.text(scheme, destructive = true) to scheme.parchment),
        "a destructive quiet button at the page's edge" to (ButtonLook.Quiet.text(scheme, destructive = true) to scheme.pageDeep),
        "a destructive quiet button in a letter" to (ButtonLook.Quiet.text(scheme, destructive = true) to scheme.panel),
        "a destructive quiet button pressed on the page" to (ButtonLook.Quiet.text(scheme, destructive = true) to ButtonLook.Quiet.pressed(scheme).compositeOver(scheme.parchment)),
        "a destructive quiet button pressed in a letter" to (ButtonLook.Quiet.text(scheme, destructive = true) to ButtonLook.Quiet.pressed(scheme).compositeOver(scheme.panel)),
        "a destructive quiet button where the light falls on the page" to (ButtonLook.Quiet.text(scheme, destructive = true) to scheme.pageCentre),
        "a destructive quiet button pressed where the light falls on the page" to
            (ButtonLook.Quiet.text(scheme, destructive = true) to ButtonLook.Quiet.pressed(scheme).compositeOver(scheme.pageCentre)),
        "a destructive quiet button pressed at the page's edge" to (ButtonLook.Quiet.text(scheme, destructive = true) to ButtonLook.Quiet.pressed(scheme).compositeOver(scheme.pageDeep)),
        "a destructive quiet button pressed on a slip" to (ButtonLook.Quiet.text(scheme, destructive = true) to ButtonLook.Quiet.pressed(scheme).compositeOver(scheme.vellum)),
        "a destructive quiet button pressed on a pressed slip" to (ButtonLook.Quiet.text(scheme, destructive = true) to ButtonLook.Quiet.pressed(scheme).compositeOver(scheme.band)),
        "a quiet button pressed where the light falls on the page" to (ButtonLook.Quiet.text(scheme) to ButtonLook.Quiet.pressed(scheme).compositeOver(scheme.pageCentre)),
        "a seal's number" to (scheme.parchment to scheme.ink),
        "an open ribbon" to (scheme.parchment to scheme.ink),
        "a ribbon not open" to (scheme.ink to scheme.band),
        "the bar" to (scheme.leatherInk to scheme.leather),
        "the figures on the bar" to (scheme.leatherInk to scheme.leatherDeep),
        "a cartouche's figure" to (scheme.ink to scheme.vellum),
        "ink on a square in bright light" to (scheme.ink to Battle.lit.compositeOver(scheme.parchment)),
        "a roll gained on its pill" to with(Dice) { scheme.gained.words to scheme.panel },
        "a critical hit on its pill" to with(Dice) { scheme.perfect.words to scheme.panel },
        "a roll lost on its pill" to with(Dice) { scheme.lost.words to scheme.panel },
        "harm on its pill" to with(Dice) { scheme.harm.words to scheme.panel },
        "a roll told on its pill" to with(Dice) { scheme.told.words to scheme.panel },
    ) + COVERS.flatMap { (cover, painting) ->
        listOf(
            "a card's title on its veil over $cover" to (scheme.ink to scheme.scrim.compositeOver(painting)),
            "a card's levels on its veil over $cover" to (scheme.muted to scheme.scrim.compositeOver(painting)),
        )
    }

    // The ring is drawn outside its control, past a gap, so it is the ground around the control it must stand out from.
    private fun ringsIn(scheme: Scheme) = listOf(
        "the ring on the page" to contrast(ButtonLook.Quiet.ring(scheme), scheme.parchment),
        "the ring at the page's edge" to contrast(ButtonLook.Quiet.ring(scheme), scheme.pageDeep),
        "the ring on a panel" to contrast(ButtonLook.Quiet.ring(scheme), scheme.panel),
        "a primary button on the page" to contrast(ButtonLook.Primary.rest(scheme), scheme.parchment),
        "a primary button on a panel" to contrast(ButtonLook.Primary.rest(scheme), scheme.panel),
        "a quiet button's edge on the page" to contrast(ButtonLook.Quiet.border(scheme), scheme.parchment),
        "a quiet button's edge at the page's edge" to contrast(ButtonLook.Quiet.border(scheme), scheme.pageDeep),
        "a quiet button's edge on a panel" to contrast(ButtonLook.Quiet.border(scheme), scheme.panel),
        "a quiet button's edge on a slip" to contrast(ButtonLook.Quiet.border(scheme), scheme.vellum),
        "a slip's cut edge on the page" to contrast(scheme.cardEdge, scheme.parchment),
        "a slip's cut edge on its slip" to contrast(scheme.cardEdge, scheme.vellum),
        "a slip's cut edge on a panel" to contrast(scheme.cardEdge, scheme.panel),
        "a slip's cut edge at the page's edge" to contrast(scheme.cardEdge, scheme.pageDeep),
        "a row's hairline where the light falls on the page" to contrast(scheme.cardEdge, scheme.pageCentre),
        "a chosen slip's gold edge on the page" to contrast(scheme.edge, scheme.parchment),
        "a chosen slip's gold edge on a panel" to contrast(scheme.edge, scheme.panel),
        "a chosen slip's gold check on its slip" to contrast(scheme.edge, scheme.wash.compositeOver(scheme.vellum)),
        "a gold check on the page" to contrast(scheme.edge, scheme.pageCentre),
        "danger's edge on the page" to contrast(scheme.danger, scheme.parchment),
        "a switch that is off on a panel" to contrast(scheme.trackOff, scheme.panel),
        "a switch that is on on a panel" to contrast(scheme.edge, scheme.panel),
        "a switch's knob on its track when off" to contrast(scheme.panel, scheme.trackOff),
        "a switch's check on its knob" to contrast(scheme.edge, scheme.panel),
        "a slider's thumb on a panel" to contrast(scheme.ink, scheme.panel),
        "a slider's filled track on a panel" to contrast(scheme.edge, scheme.panel),
        "a seal on a slip" to contrast(scheme.ink, scheme.vellum),
        "a bar button's ring on the bar" to contrast(scheme.focusDark, scheme.leather),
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

    @Test
    fun `a shorter way's red dots stand out at 3 to 1 from what is beside them on the map, by day and in the dark`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = schemes.flatMap { (light, scheme) ->
            MAP.filter { ground ->
                val beside = scheme.routeHalo?.compositeOver(ground) ?: ground
                contrast(scheme.riskyRoute, beside) < NON_TEXT
            }.map { "the dots on $it $light" }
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

        /** The light paper of a map at its lightest and darkest, as the parchment over squares never seen is mottled. */
        val MAP = listOf(Battle.unseen(0, 7), Battle.unseen(0, 0))

        /**
         * The darkest, a middling and the lightest a cover can be under a card's veil: the veil's blend runs evenly
         * between its blends over black and white, so between them lies every cover.
         */
        val COVERS = listOf("a black cover" to Color.Black, "a grey cover" to Color.Gray, "a white cover" to Color.White)
    }
}
