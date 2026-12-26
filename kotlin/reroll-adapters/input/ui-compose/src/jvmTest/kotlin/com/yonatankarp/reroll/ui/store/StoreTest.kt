package com.yonatankarp.reroll.ui.store

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import com.yonatankarp.reroll.application.port.input.content.ZipInstalled
import com.yonatankarp.reroll.ui.fixtures.Cupboard
import com.yonatankarp.reroll.ui.fixtures.MAPS
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.OLD_ROAD_RULES
import com.yonatankarp.reroll.ui.fixtures.Opener
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PRIVATE_TALES
import com.yonatankarp.reroll.ui.fixtures.Shelving
import com.yonatankarp.reroll.ui.fixtures.Storeroom
import com.yonatankarp.reroll.ui.fixtures.TALES
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.mapsListed
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.talesListed
import com.yonatankarp.reroll.ui.fixtures.titleOf
import com.yonatankarp.reroll.ui.frame.ESC
import com.yonatankarp.reroll.ui.look.KeyNames
import com.yonatankarp.reroll.ui.look.LocalKeyNames
import com.yonatankarp.reroll.ui.look.Sizes
import com.yonatankarp.reroll.ui.shelf.ContentCases
import com.yonatankarp.reroll.ui.shelf.STORE
import kotlin.test.Test
import kotlin.test.assertEquals

// The Store reached from the shelf, over the tales' and the maps' stores: adding one, and removing one once asked.
@OptIn(ExperimentalTestApi::class)
class StoreTest {
    private val room = Storeroom(talesListed, mapsListed)

    private fun ComposeUiTest.theShelf(store: StoreCases? = room.cases, names: KeyNames? = KeyNames(mac = false)) = setContent {
        CompositionLocalProvider(LocalKeyNames provides names) {
            TheGame(Shelving(THE_OLD_ROAD, MERE_LANE), content = ContentCases(Opener(), Cupboard(ZipInstalled.NonePicked)), store = store)
        }
    }

    private fun ComposeUiTest.shows(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.waitFor(text: String) = waitUntil(timeoutMillis = PATIENCE) { shows(text) }

    // The Store opened by its button on the shelf, its stores listed.
    private fun ComposeUiTest.theStore() {
        waitFor(STORE)
        onNodeWithText(STORE).performClick()
        waitFor(TALES.value)
    }

    @Test
    fun `the shelf's Store button says what the Store is for`() = onAPhone {
        // Given
        theShelf()
        waitFor(STORE)
        val expected = listOf("Store: add books and adventures from a GitHub repository")

        // When
        val actual = onNodeWithText(STORE).fetchSemanticsNode().config[SemanticsProperties.ContentDescription]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a game with no store has no Store button`() = inADesktopWindow {
        // Given
        theShelf(store = null)
        waitFor(titleOf(THE_OLD_ROAD))
        val expected = false

        // When
        val actual = shows(STORE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a touch on the Store button lists the stores`() = onAPhone {
        // Given
        theShelf()
        val expected = true

        // When
        theStore()
        val actual = shows(MAPS.value)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store written in the form is added and its page opened`() = onAPhone {
        // Given
        theShelf()
        theStore()
        onNodeWithText(ADD_A_STORE).performClick()
        waitFor(REPOSITORY)
        onAllNodes(hasSetTextAction()).onFirst().performTextInput("https://github.com/${PRIVATE_TALES.value}")
        val expected = listOf(talesListed.repo, mapsListed.repo, PRIVATE_TALES)

        // When
        onNodeWithText(ADD_STORE).performClick()
        waitFor(REMOVE_STORE)
        val actual = room.stores.map { it.repo }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what names no repository is refused under its field`() = inADesktopWindow {
        // Given
        theShelf()
        theStore()
        onNodeWithText(ADD_A_STORE).performClick()
        waitFor(REPOSITORY)
        onAllNodes(hasSetTextAction()).onFirst().performTextInput("not a repo")
        val expected = true

        // When
        onNodeWithText(ADD_STORE).performClick()
        waitFor(FieldRefusal.NotARepo.words)
        val actual = shows(FieldRefusal.NotARepo.words)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a digit typed in the form's field stays there and opens no store`() = inADesktopWindow {
        // Given
        theShelf()
        theStore()
        onNodeWithText(ADD_A_STORE).performClick()
        waitFor(REPOSITORY)
        val field = onAllNodes(hasSetTextAction()).onFirst()
        field.performTextInput("tales")
        val expected = true

        // When
        field.apply { requestFocus() }.performKeyInput { pressKey(Key.Two) }
        waitForIdle()
        val actual = shows(ADD_STORE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store's removal is asked about and kept on Cancel`() = onAPhone {
        // Given
        theShelf()
        theStore()
        onNodeWithText(TALES.value).performClick()
        onNodeWithText(REMOVE_STORE).performClick()
        waitFor("Remove ${TALES.value}?")
        val expected = 2

        // When
        onNodeWithText("Cancel").performClick()
        waitForIdle()
        val actual = room.stores.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store's removal once asked takes it from the list`() = inADesktopWindow {
        // Given
        theShelf()
        theStore()
        onNodeWithText(MAPS.value).performClick()
        onNodeWithText(REMOVE_STORE).performClick()
        waitFor("Remove ${MAPS.value}?")
        val expected = listOf(talesListed)

        // When
        onNodeWithText("Remove").performClick()
        waitFor("${MAPS.value} removed.")
        val actual = room.stores

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the letter's Cancel names Esc where keys are named`() = inADesktopWindow {
        // Given
        theShelf()
        theStore()
        onNodeWithText(REMOVE_STORE).performClick()
        waitFor("Remove ${TALES.value}?")
        val expected = listOf("Cancel", ESC)

        // When
        val actual = onNodeWithContentDescription("Cancel").fetchSemanticsNode().config[SemanticsProperties.ContentDescription]

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the Store names no key where no key is named`() = inADesktopWindow {
        // Given
        theShelf(names = null)
        theStore()
        onNodeWithText(REMOVE_STORE).performClick()
        waitFor("Remove ${TALES.value}?")
        val expected = listOf(0, 0)

        // When
        val actual = listOf(
            onAllNodesWithContentDescription("Arrow keys", substring = true).fetchSemanticsNodes().size,
            onAllNodesWithText(ESC).fetchSemanticsNodes().size + onAllNodesWithContentDescription(ESC, substring = true).fetchSemanticsNodes().size,
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the arrows' hint is shown where keys are named`() = inADesktopWindow {
        // Given
        theShelf()
        val expected = 1

        // When
        theStore()
        val actual = onAllNodesWithContentDescription("Arrow keys", substring = true).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each package's row offers what it needs by name`() = inADesktopWindow {
        // Given
        theShelf()
        theStore()
        waitFor("The Lantern Road")
        val expected = listOf(1, 1, 1)

        // When
        val actual = listOf("Install The Lantern Road", "Update Old Road Rules").map {
            onAllNodesWithContentDescription(it).fetchSemanticsNodes().size
        } + onAllNodesWithText(INSTALLED).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package installed by its button is told and then shown installed`() = inADesktopWindow {
        // Given
        theShelf()
        theStore()
        waitFor("The Lantern Road")
        val expected = 2

        // When
        onNodeWithContentDescription("Install The Lantern Road").performClick()
        waitFor("The Lantern Road installed.")
        val actual = onAllNodesWithText(INSTALLED).fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package updated by its button is installed again and then shown installed`() = inADesktopWindow {
        // Given
        theShelf()
        theStore()
        waitFor("Old Road Rules")
        val expected = listOf(TALES to OLD_ROAD_RULES) to 0

        // When
        onNodeWithContentDescription("Update Old Road Rules").performClick()
        waitFor("Old Road Rules installed.")
        val actual = room.installed to onAllNodesWithContentDescription("Update Old Road Rules").fetchSemanticsNodes().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each store carries its number key's seal where keys are named`() = inADesktopWindow {
        // Given
        theShelf()
        theStore()
        val expected = listOf(1, 1)

        // When
        val actual = listOf("1", "2").map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no store carries a seal where no key is named`() = inADesktopWindow {
        // Given
        theShelf(names = null)
        theStore()
        val expected = listOf(0, 0)

        // When
        val actual = listOf("1", "2").map { onAllNodesWithText(it).fetchSemanticsNodes().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where no key is named a store's words start where its padding does, with no room kept for a seal`() = inADesktopWindow {
        // Given
        theShelf(names = null)
        theStore()
        val expected = Sizes.apart

        // When
        val card = onAllNodesWithText(TALES.value, substring = true).onFirst().getUnclippedBoundsInRoot()
        val words = onAllNodesWithText(TALES.value, useUnmergedTree = true).onFirst().getUnclippedBoundsInRoot()
        val actual = words.left - card.left

        // Then
        assertEquals(expected, actual)
    }
}
