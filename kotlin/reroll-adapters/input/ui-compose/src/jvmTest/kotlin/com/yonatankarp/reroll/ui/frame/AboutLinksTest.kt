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

    /** About over the old road's credits, its links opened through [addresses]. */
    private fun ComposeUiTest.aboutOpening(addresses: OpenedAddresses) {
        setContent { BookTheme { CompositionLocalProvider(LocalUriHandler provides addresses) { About(THE_OLD_ROADS_CREDITS) } } }
        waitForIdle()
    }

    /** The credit of the old road's picture of a road at dusk. */
    private fun ComposeUiTest.roadAtDusk(): SemanticsNodeInteraction = onNodeWithText("A Road at Dusk", substring = true)

    /** The one link in a line of credit. */
    private fun SemanticsNodeInteraction.link(): SemanticsNodeInteraction = onChildren().filterToOne(hasClickAction())
}
