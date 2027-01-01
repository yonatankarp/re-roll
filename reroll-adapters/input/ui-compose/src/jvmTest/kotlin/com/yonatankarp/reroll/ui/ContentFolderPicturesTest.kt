package com.yonatankarp.reroll.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.yonatankarp.reroll.application.port.input.content.InstallZip
import com.yonatankarp.reroll.application.port.input.content.ZipInstalled
import com.yonatankarp.reroll.application.port.input.save.SaveCard
import com.yonatankarp.reroll.ui.fixtures.CONTINUE
import com.yonatankarp.reroll.ui.fixtures.Chest
import com.yonatankarp.reroll.ui.fixtures.Cupboard
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.Opener
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.Shelving
import com.yonatankarp.reroll.ui.fixtures.THE_LIGHTHOUSE
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.aWalkOnTheOldRoad
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.coversDrawn
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.shelf.ContentCases
import com.yonatankarp.reroll.ui.shelf.INSTALL_ZIP
import com.yonatankarp.reroll.ui.shelf.OPEN_FOLDER
import kotlin.test.Test

// The shelf of a game with a content folder: its buttons, and what came of installing a zip in it.
@OptIn(ExperimentalTestApi::class)
class ContentFolderPicturesTest {
    private val refused = ZipInstalled.Refused("adventures/tale/plugin.yaml names adventures/other.")

    @Test
    fun `a shelf offering the content folder on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(Shelving(THE_OLD_ROAD, MERE_LANE), content = aFolder()) }
        settled(2)
        val expected = "shelf-folder-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a shelf offering the content folder on a phone`() = onAPhone {
        // Given
        setContent { TheGame(Shelving(THE_OLD_ROAD, MERE_LANE), content = aFolder()) }
        settled(2)
        val expected = "shelf-folder-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an empty shelf offering the content folder on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(Shelving(), content = aFolder()) }
        settled(0)
        val expected = "shelf-folder-empty-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `an empty shelf offering the content folder on a phone`() = onAPhone {
        // Given
        setContent { TheGame(Shelving(), content = aFolder()) }
        settled(0)
        val expected = "shelf-folder-empty-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a zip installed on a desktop with its adventure on the shelf`() = inADesktopWindow {
        // Given
        val shelf = Shelving(THE_OLD_ROAD)
        setContent { TheGame(shelf, content = aFolder(Cupboard(ZipInstalled.Installed(listOf(MERE_LANE)), shelf = shelf))) }
        settled(1)
        install("Installed $MERE_LANE.")
        coversDrawn(2)
        val expected = "shelf-folder-installed-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a zip installed on a phone with its adventure on the shelf`() = onAPhone {
        // Given
        val shelf = Shelving(THE_OLD_ROAD)
        setContent { TheGame(shelf, content = aFolder(Cupboard(ZipInstalled.Installed(listOf(MERE_LANE)), shelf = shelf))) }
        settled(1)
        install("Installed $MERE_LANE.")
        coversDrawn(2)
        val expected = "shelf-folder-installed-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a zip refused on a desktop`() = inADesktopWindow {
        // Given
        setContent { TheGame(Shelving(THE_OLD_ROAD, MERE_LANE), content = aFolder(Cupboard(refused))) }
        settled(2)
        install(refused.said)
        val expected = "shelf-folder-refused-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a zip refused on a phone`() = onAPhone {
        // Given
        setContent { TheGame(Shelving(THE_OLD_ROAD, MERE_LANE), content = aFolder(Cupboard(refused))) }
        settled(2)
        install(refused.said)
        val expected = "shelf-folder-refused-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a shelf with a save to continue offering the content folder on a desktop`() = inADesktopWindow {
        // Given
        val chest = Chest().apply { keep(aWalkOnTheOldRoad(), "autosave", SaveCard.Kind.Autosave) }
        setContent { TheGame(Shelving(THE_OLD_ROAD, MERE_LANE, THE_LIGHTHOUSE), chest = chest, content = aFolder()) }
        coversDrawn(3)
        waitUntil(timeoutMillis = PATIENCE) { shows(CONTINUE) }
        val expected = "shelf-folder-saves-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    private fun aFolder(install: InstallZip = Cupboard(ZipInstalled.NonePicked)) = ContentCases(Opener(), install)

    // The shelf listed with its buttons, and the [covers] of its adventures drawn.
    private fun ComposeUiTest.settled(covers: Int) {
        waitUntil(timeoutMillis = PATIENCE) { shows(OPEN_FOLDER) }
        coversDrawn(covers)
    }

    // A zip installed by its button, scrolled to where the page scrolls (a phone's, below its cards), and what came of
    // it, [told], on the shelf.
    private fun ComposeUiTest.install(told: String) {
        val button = onAllNodesWithText(INSTALL_ZIP).onFirst()
        if (onAllNodes(hasText(INSTALL_ZIP) and hasAnyAncestor(hasScrollAction())).fetchSemanticsNodes().isNotEmpty()) button.performScrollTo()
        button.performClick()
        waitUntil(timeoutMillis = PATIENCE) { shows(told) }
    }

    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()
}
