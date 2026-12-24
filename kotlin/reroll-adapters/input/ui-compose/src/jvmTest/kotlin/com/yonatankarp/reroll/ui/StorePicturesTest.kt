package com.yonatankarp.reroll.ui

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.yonatankarp.reroll.application.port.input.content.ZipInstalled
import com.yonatankarp.reroll.ui.fixtures.Cupboard
import com.yonatankarp.reroll.ui.fixtures.MERE_LANE
import com.yonatankarp.reroll.ui.fixtures.Opener
import com.yonatankarp.reroll.ui.fixtures.PATIENCE
import com.yonatankarp.reroll.ui.fixtures.PRIVATE_TALES
import com.yonatankarp.reroll.ui.fixtures.Shelving
import com.yonatankarp.reroll.ui.fixtures.Storeroom
import com.yonatankarp.reroll.ui.fixtures.TALES
import com.yonatankarp.reroll.ui.fixtures.THE_OLD_ROAD
import com.yonatankarp.reroll.ui.fixtures.TheGame
import com.yonatankarp.reroll.ui.fixtures.assertPicture
import com.yonatankarp.reroll.ui.fixtures.coversDrawn
import com.yonatankarp.reroll.ui.fixtures.inADesktopWindow
import com.yonatankarp.reroll.ui.fixtures.mapsListed
import com.yonatankarp.reroll.ui.fixtures.onAPhone
import com.yonatankarp.reroll.ui.fixtures.privateTalesListed
import com.yonatankarp.reroll.ui.fixtures.talesListed
import com.yonatankarp.reroll.ui.fixtures.window
import com.yonatankarp.reroll.ui.shelf.ContentCases
import com.yonatankarp.reroll.ui.shelf.STORE
import com.yonatankarp.reroll.ui.store.ADD_A_STORE
import com.yonatankarp.reroll.ui.store.ADD_STORE
import com.yonatankarp.reroll.ui.store.FieldRefusal
import com.yonatankarp.reroll.ui.store.INSTALLING
import com.yonatankarp.reroll.ui.store.NO_STORES
import com.yonatankarp.reroll.ui.store.REMOVE_STORE
import com.yonatankarp.reroll.ui.store.REPOSITORY
import com.yonatankarp.reroll.ui.store.TOKEN_REFUSED
import com.yonatankarp.reroll.ui.store.UNREAD
import kotlinx.coroutines.Dispatchers
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test

// The Store's screens: the shelf's button to it, the stores listed, a store added, a store whose token was refused,
// the letter asking before one is removed and a package going in, each on a desktop and a phone, and a package
// installed.
@OptIn(ExperimentalTestApi::class)
class StorePicturesTest {
    @Test
    fun `the shelf with its Store button on a desktop`() = inADesktopWindow {
        // Given
        theShelf()
        val expected = "shelf-store-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the shelf with its Store button on a phone`() = onAPhone {
        // Given
        theShelf()
        val expected = "shelf-store-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the stores listed and the first opened on a desktop`() = inADesktopWindow {
        // Given
        theStore()
        val expected = "store-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the stores listed on a phone`() = onAPhone {
        // Given
        theStore()
        val expected = "store-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a store's page on a phone`() = onAPhone {
        // Given
        theStore()
        onNodeWithText(TALES.value).performClick()
        waitFor(REMOVE_STORE)
        val expected = "store-opened-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `no stores yet on a desktop`() = inADesktopWindow {
        // Given
        theStore(Storeroom(), shown = NO_STORES)
        val expected = "store-empty-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a repository refused in the form on a desktop`() = inADesktopWindow {
        // Given
        theStore()
        refused()
        val expected = "store-add-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a repository refused in the form on a phone`() = onAPhone {
        // Given
        theStore()
        refused()
        val expected = "store-add-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a store whose token was refused on a desktop`() = inADesktopWindow {
        // Given
        theStore()
        onNodeWithText(PRIVATE_TALES.value).performClick()
        waitFor(TOKEN_REFUSED)
        val expected = "store-errors-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a store whose token was refused on a phone`() = onAPhone {
        // Given
        theStore()
        onNodeWithText(PRIVATE_TALES.value).performClick()
        waitFor(TOKEN_REFUSED)
        val expected = "store-errors-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the letter asking before a store is removed on a desktop`() = inADesktopWindow {
        // Given
        theStore()
        asked()
        val expected = "store-remove-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `the letter asking before a store is removed on a phone`() = onAPhone {
        // Given
        theStore()
        onNodeWithText(TALES.value).performClick()
        asked()
        val expected = "store-remove-phone"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a package being installed on a desktop`() = inADesktopWindow {
        // Given
        val room = Storeroom(talesListed, mapsListed, privateTalesListed).apply { holding = true }
        // The install held waits off the thread that draws, so the row going in can be drawn meanwhile.
        theStore(room, worker = Dispatchers.Default)
        installing()
        val expected = "store-installing-desktop"

        // When
        val actual = try {
            window()
        } finally {
            room.letGo()
        }

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a package being installed on a phone`() = onAPhone {
        // Given
        val room = Storeroom(talesListed, mapsListed, privateTalesListed).apply { holding = true }
        // The install held waits off the thread that draws, so the row going in can be drawn meanwhile.
        theStore(room, worker = Dispatchers.Default)
        onNodeWithText(TALES.value).performClick()
        installing()
        val expected = "store-installing-phone"

        // When
        val actual = try {
            window()
        } finally {
            room.letGo()
        }

        // Then
        assertPicture(expected, actual)
    }

    @Test
    fun `a package installed on a desktop`() = inADesktopWindow {
        // Given
        theStore()
        waitFor("The Lantern Road")
        onNodeWithContentDescription("Install The Lantern Road").performClick()
        waitFor("The Lantern Road installed.")
        val expected = "store-installed-desktop"

        // When
        val actual = window()

        // Then
        assertPicture(expected, actual)
    }

    // Install pressed on the Lantern Road's row, and the row shown going in.
    private fun ComposeUiTest.installing() {
        waitFor("The Lantern Road")
        onNodeWithContentDescription("Install The Lantern Road").performClick()
        waitFor(INSTALLING)
    }

    // The game's shelf over two adventures, with its content folder and the Store over [room], its covers drawn, the
    // screens' work done on [worker].
    private fun ComposeUiTest.theShelf(room: Storeroom = Storeroom(talesListed, mapsListed, privateTalesListed), worker: CoroutineContext = EmptyCoroutineContext) {
        setContent {
            TheGame(
                Shelving(THE_OLD_ROAD, MERE_LANE),
                content = ContentCases(Opener(), Cupboard(ZipInstalled.NonePicked)),
                store = room.cases,
                worker = worker,
            )
        }
        waitFor(STORE)
        coversDrawn(2)
    }

    // The Store over [room], opened from the shelf, showing [shown], its work done on [worker].
    private fun ComposeUiTest.theStore(
        room: Storeroom = Storeroom(talesListed, mapsListed, privateTalesListed),
        shown: String = UNREAD,
        worker: CoroutineContext = EmptyCoroutineContext,
    ) {
        theShelf(room, worker)
        onNodeWithText(STORE).performClick()
        waitFor(shown)
    }

    // The form opened and a repository written that names none, refused.
    private fun ComposeUiTest.refused() {
        onNodeWithText(ADD_A_STORE).performClick()
        waitFor(REPOSITORY)
        onAllNodes(hasSetTextAction()).onFirst().performTextInput("oldroad press")
        onNodeWithText(ADD_STORE).performClick()
        waitFor(FieldRefusal.NotARepo.words)
    }

    // Remove store pressed on the store opened, and its letter shown.
    private fun ComposeUiTest.asked() {
        waitFor(REMOVE_STORE)
        onNodeWithText(REMOVE_STORE).performClick()
        waitFor("Remove ${TALES.value}?")
    }

    private fun ComposeUiTest.waitFor(text: String) =
        waitUntil(timeoutMillis = PATIENCE) { onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }
}
