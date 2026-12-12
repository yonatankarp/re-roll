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
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aShelfOf
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.cardOf
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.window
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * A save of the old road kept before its adventure changed, taken up from the saved games: played on, with the change
 * told above the story, at a desktop's 1280 by 800 and a phone's 400 by 860. Each picture is compared with its
 * committed one when CI verifies; the pictures are made on Linux by CI only.
 */
@OptIn(ExperimentalTestApi::class)
class PluginChangedPicturesTest {
    private val changed = Loaded.Changed(PluginId.of(THE_OLD_ROAD))

    private fun aChestOfASaveKeptBeforeTheRoadChanged() = Chest(
        alsoListed = listOf(ListedSave.Kept(SaveName(PluginId.of(THE_OLD_ROAD), "lit"), cardOf(THE_OLD_ROAD), null)),
        restored = Restored.Playing(aWalkOnTheOldRoad(), listOf(changed)),
    )

    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.takingUpTheSave() {
        setContent { TheGame(aShelfOf(THE_OLD_ROAD), chest = aChestOfASaveKeptBeforeTheRoadChanged()) }
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_A_GAME) }
        onAllNodesWithText(LOAD_A_GAME, substring = true).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(LOAD_THIS_GAME) }
        onAllNodesWithText(LOAD_THIS_GAME).onFirst().performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(changed.said) }
    }

    @Test
    fun `a save taken up under an adventure changed since tells the change once`() = inADesktopWindow {
        // Given
        val expected = 1

        // When
        takingUpTheSave()
        val actual = onAllNodesWithText(changed.said).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a save taken up under an adventure changed since on a desktop`() = inADesktopWindow {
        // Given
        val expected = "play-plugin-changed-desktop"

        // When
        takingUpTheSave()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a save taken up under an adventure changed since on a phone`() = onAPhone {
        // Given
        val expected = "play-plugin-changed-phone"

        // When
        takingUpTheSave()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }
}
