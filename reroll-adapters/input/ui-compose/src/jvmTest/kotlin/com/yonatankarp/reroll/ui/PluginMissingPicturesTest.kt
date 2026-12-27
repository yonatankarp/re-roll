package com.yonatankarp.reroll.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import com.yonatankarp.reroll.application.port.input.play.Loaded
import com.yonatankarp.reroll.application.port.input.save.ListedSave
import com.yonatankarp.reroll.application.port.input.save.Restored
import com.yonatankarp.reroll.application.port.input.save.SaveName
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.LOAD_A_GAME
import com.yonatankarp.reroll.ui.fixtures.LOAD_THIS_GAME
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TRY_AGAIN
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.window
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A save of the old road played with the lost lanterns, which the game no longer has, taken up from the saved games:
 * refused, with the plugin it needs told under Details and no Try again, which could not help, at a desktop's 1280 by 800 and a phone's 400 by 860. Each
 * picture is compared with its committed one when CI verifies; the pictures are made on Linux by CI only.
 */
@OptIn(ExperimentalTestApi::class)
class PluginMissingPicturesTest {
    private val lanterns = Loaded.Finding.MissingPlugin(PluginId.of("lost-lanterns"))

    private fun aChestOfASaveNeedingTheLanterns() = Chest(
        alsoListed = listOf(ListedSave.Kept(SaveName(PluginId.of(THE_OLD_ROAD), "lit"), cardOf(THE_OLD_ROAD), null)),
        restored = Restored.Refused(listOf(lanterns)),
    )

    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    // The save taken up from the saved games, and the refusal's details opened.
    private fun ComposeUiTest.takingUpTheSave() {
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = aChestOfASaveNeedingTheLanterns()) }
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_A_GAME) }
        onAllNodesWithText(LOAD_A_GAME, substring = true).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_THIS_GAME) }
        onAllNodesWithText(LOAD_THIS_GAME).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows("Details") }
        onAllNodesWithText("Details").onFirst().performClick()
    }

    @Test
    fun `a save needing a plugin the game lacks tells the plugin it needs`() = inADesktopWindow {
        // Given
        val expected = 1

        // When
        takingUpTheSave()
        waitUntil(timeoutMillis = PATIENCE) { shows(lanterns.said) }
        val actual = onAllNodesWithText(lanterns.said).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save needing a plugin the game lacks offers no try again on a desktop`() = inADesktopWindow {
        // Given
        val expected = 0

        // When
        takingUpTheSave()
        waitUntil(timeoutMillis = PATIENCE) { shows(lanterns.said) }
        val actual = onAllNodesWithText(TRY_AGAIN).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save needing a plugin the game lacks offers no try again on a phone`() = onAPhone {
        // Given
        val expected = 0

        // When
        takingUpTheSave()
        waitUntil(timeoutMillis = PATIENCE) { shows(lanterns.said) }
        val actual = onAllNodesWithText(TRY_AGAIN).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save needing a plugin the game lacks on a desktop`() = inADesktopWindow {
        // Given
        val expected = "play-plugin-missing-desktop"

        // When
        takingUpTheSave()
        waitUntil(timeoutMillis = PATIENCE) { shows(lanterns.said) }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a save needing a plugin the game lacks on a phone`() = onAPhone {
        // Given
        val expected = "play-plugin-missing-phone"

        // When
        takingUpTheSave()
        waitUntil(timeoutMillis = PATIENCE) { shows(lanterns.said) }
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }
}
