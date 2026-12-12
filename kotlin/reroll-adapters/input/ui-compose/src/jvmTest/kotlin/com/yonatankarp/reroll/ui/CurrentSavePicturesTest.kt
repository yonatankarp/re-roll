package com.yonatankarp.reroll.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.navigation.compose.composable
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.ui.audio.SoundSettings
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.StoppedClock
import com.yonatankarp.reroll.ui.fixtures.aWalkIntoTheFight
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.thePictures
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.frame.Frame
import com.yonatankarp.reroll.ui.frame.Route
import com.yonatankarp.reroll.ui.frame.TextSize
import com.yonatankarp.reroll.ui.look.BookTheme
import com.yonatankarp.reroll.ui.saves.SAVE_PAINTING
import com.yonatankarp.reroll.ui.saves.SavesRoute
import kotlinx.datetime.TimeZone
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The saves opened from the old road walked from seed 1, its autosave marked Current, at a desktop's 1280 by 800 and
 * a phone's 400 by 860, the latter also at the largest text. Each is compared with its committed picture when CI
 * verifies; the pictures are made on Linux by CI only, since fonts render differently on each system.
 */
@OptIn(ExperimentalTestApi::class)
class CurrentSavePicturesTest {
    private val walking = aWalkOnTheOldRoad("1")

    /** A walk from seed 2's autosave, the walk's own, then Ash's save at the ambush, the newest, its scene unpainted. */
    private fun aChestOfSaves() = Chest().apply {
        keep(aWalkOnTheOldRoad("2"), "2-autosave", SaveCard.Kind.Autosave)
        this(walking)
        keep(aWalkIntoTheFight(), "at the ambush", hero = "Ash, Human fighter · 9 of 12 Hit points")
    }

    /** The saves in the frame at [textSize], opened from the walk. */
    @Composable
    private fun theSavesFromTheWalk(textSize: TextSize = TextSize.Regular) {
        val chest = aChestOfSaves()
        BookTheme(false) {
            Frame(Route.Saves, textSize, {}, SoundSettings(), {}) {
                composable<Route.Saves> {
                    SavesRoute(chest, chest.deleteSave, thePictures(), StoppedClock(), TimeZone.UTC, EmptyCoroutineContext, {}, {}, walking)
                }
            }
        }
    }

    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.listed() {
        waitUntil { shows("Current") }
        waitUntil { onAllNodesWithTag(SAVE_PAINTING, useUnmergedTree = true).fetchSemanticsNodes().size == 2 }
    }

    @Test
    fun `the current save is marked on its card`() = inADesktopWindow {
        // Given
        setContent { theSavesFromTheWalk() }
        waitUntil { shows("Load a game") }
        val expected = 1

        // When
        waitUntil { shows("Current") }
        val actual = onAllNodesWithText("Current", useUnmergedTree = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the current save among others on a desktop`() = inADesktopWindow {
        // Given
        setContent { theSavesFromTheWalk() }
        listed()
        val expected = "saves-current-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the current save among others on a phone`() = onAPhone {
        // Given
        setContent { theSavesFromTheWalk() }
        listed()
        val expected = "saves-current-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the current save selected on a phone at the largest text`() = onAPhone {
        // Given
        setContent { theSavesFromTheWalk(TextSize.Largest) }
        listed()
        val expected = "saves-current-selected-phone-largest-text"

        // When
        onAllNodesWithText("Current", substring = true).onFirst().performClick()
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }
}
