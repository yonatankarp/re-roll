package com.yonatankarp.reroll.ui.frame

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.filterToOne
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.LinkAnnotation
import com.yonatankarp.reroll.ui.fixtures.OpenedAddresses
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROADS_CREDITS
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.look.BookTheme
import kotlin.test.Test
import kotlin.test.assertEquals

// About's credits drawn with their addresses as links a player opens by pointer, by touch or from the keyboard, each
// read out as a link to its address.
@OptIn(ExperimentalTestApi::class)
class AboutLinksTest {
    @Test
    fun `a picture's credit is read with its site's name in place of its address and as a link to the address`() = inADesktopWindow {
        // Given
        aboutOpening(OpenedAddresses())
        val expected = listOf(
            "“A Road at Dusk” by Ben Hollow (public domain), example.org; cropped, WebP",
            "https://example.org/road.webp",
        )

        // When
        val text = roadAtDusk().fetchSemanticsNode().config[SemanticsProperties.Text].single()
        val actual = listOf(text.text) + text.getLinkAnnotations(0, text.length).map { (it.item as LinkAnnotation.Url).url }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pressing a picture's source opens its address`() = inADesktopWindow {
        // Given
        val addresses = OpenedAddresses()
        aboutOpening(addresses)
        val expected = listOf("https://example.org/road.webp")

        // When
        roadAtDusk().link().performClick()
        waitForIdle()
        val actual = addresses.opened

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture's source takes the keyboard's focus and enter opens its address`() = inADesktopWindow {
        // Given
        val addresses = OpenedAddresses()
        aboutOpening(addresses)
        val expected = listOf("https://example.org/road.webp")

        // When
        roadAtDusk().link().performSemanticsAction(SemanticsActions.RequestFocus)
        waitForIdle()
        onNode(isFocused()).performKeyInput { pressKey(Key.Enter) }
        waitForIdle()
        val actual = addresses.opened

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture's source is announced as a link`() = inADesktopWindow {
        // Given
        aboutOpening(OpenedAddresses())
        val expected = true

        // When
        val actual = SemanticsProperties.LinkTestMarker in roadAtDusk().link().fetchSemanticsNode().config

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the game's own sound and code credits are drawn with their sites' names linking each work's page and licence`() = inADesktopWindow {
        // Given
        aboutOpening(OpenedAddresses())
        val expected = GAMES_OWN_CREDITS

        // When
        val actual = GAMES_OWN_CREDITS.map { (words, _) ->
            val text = onNodeWithText(words).fetchSemanticsNode().config[SemanticsProperties.Text].single()
            text.text to text.getLinkAnnotations(0, text.length).map { (it.item as LinkAnnotation.Url).url }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `incompetech's name in Suonatore di Liuto's credit opens that track's own page`() = inADesktopWindow {
        assertEquals(track("USUAN1400023"), incompetechLink("Suonatore di Liuto"))
    }

    @Test
    fun `incompetech's name in Gathering Darkness's credit opens that track's own page`() = inADesktopWindow {
        assertEquals(track("USUAN1100849"), incompetechLink("Gathering Darkness"))
    }

    @Test
    fun `incompetech's name in Five Armies's credit opens that track's own page`() = inADesktopWindow {
        assertEquals(track("USUAN1100875"), incompetechLink("Five Armies"))
    }

    /** The address the words "incompetech.com" link to in the credit of Kevin MacLeod's track [title]. */
    private fun ComposeUiTest.incompetechLink(title: String): String {
        aboutOpening(OpenedAddresses())
        val text = onNodeWithText("“$title”", substring = true).fetchSemanticsNode().config[SemanticsProperties.Text].single()
        val at = text.text.indexOf(INCOMPETECH)
        return text.getLinkAnnotations(at, at + INCOMPETECH.length)
            .single { it.start == at && it.end == at + INCOMPETECH.length }
            .let { (it.item as LinkAnnotation.Url).url }
    }

    /** About over the old road's credits, its links opened through [addresses]. */
    private fun ComposeUiTest.aboutOpening(addresses: OpenedAddresses) {
        setContent { BookTheme { CompositionLocalProvider(LocalUriHandler provides addresses) { About(THE_OLD_ROADS_CREDITS) } } }
        waitForIdle()
    }

    /** The credit of the old road's picture of a road at dusk. */
    private fun ComposeUiTest.roadAtDusk(): SemanticsNodeInteraction = onNodeWithText("A Road at Dusk", substring = true)

    /** The one link in a line of credit. */
    private fun SemanticsNodeInteraction.link(): SemanticsNodeInteraction = onChildren().filterToOne(hasClickAction())

    private companion object {
        const val CC_BY_4 = "https://creativecommons.org/licenses/by/4.0/legalcode"
        const val CC0 = "https://creativecommons.org/publicdomain/zero/1.0/legalcode"
        const val INCOMPETECH = "incompetech.com"

        /** Kevin MacLeod's track at incompetech by its recording code. */
        fun track(isrc: String) = "https://incompetech.com/music/royalty-free/index.html?isrc=$isrc"

        /** The words of a track's credit as drawn. */
        fun macLeod(title: String) = "Audio: “$title” by Kevin MacLeod (incompetech.com), under the Creative Commons " +
            "Attribution 4.0 licence; the first 100 seconds, loudness-normalised and faded in and out, " +
            "re-encoded to Opus."

        /** Each of the game's own sound and code credits as drawn, with the address of each of its links in order. */
        val GAMES_OWN_CREDITS = listOf(
            macLeod("Suonatore di Liuto") to listOf(track("USUAN1400023"), CC_BY_4),
            macLeod("Gathering Darkness") to listOf(track("USUAN1100849"), CC_BY_4),
            macLeod("Five Armies") to listOf(track("USUAN1100875"), CC_BY_4),
            "Sounds from Kenney's Music Jingles (kenney.nl), under CC0 1.0 (public domain)." to
                listOf("https://kenney.nl/assets/music-jingles", CC0),
            "Sounds from Kenney's RPG Audio (kenney.nl), under CC0 1.0 (public domain)." to
                listOf("https://kenney.nl/assets/rpg-audio", CC0),
            "Sounds from Kenney's Casino Audio (kenney.nl), under CC0 1.0 (public domain)." to
                listOf("https://kenney.nl/assets/casino-audio", CC0),
            "Sounds from Kenney's Impact Sounds (kenney.nl), under CC0 1.0 (public domain)." to
                listOf("https://kenney.nl/assets/impact-sounds", CC0),
            "Sounds from Kenney's Interface Sounds (kenney.nl), under CC0 1.0 (public domain)." to
                listOf("https://kenney.nl/assets/interface-sounds", CC0),
            "Sound: “Just a random fanfare” by Spring Spring (opengameart.org), under CC0 1.0 (public domain)." to
                listOf("https://opengameart.org/node/78965", CC0),
            "Sound: “Triumphant” by Emma_MA (opengameart.org), under CC0 1.0 (public domain)." to
                listOf("https://opengameart.org/node/69666", CC0),
            "The game's sounds are decoded with Concentus (github.com), Logan Stromberg's Java port of the Opus reference " +
                "library, under this licence:" to listOf("https://github.com/lostromb/concentus"),
            "Portions of this software are copyright © 1996-2026 The FreeType Project (freetype.org). All rights reserved." to
                listOf("https://freetype.org"),
        )
    }
}
