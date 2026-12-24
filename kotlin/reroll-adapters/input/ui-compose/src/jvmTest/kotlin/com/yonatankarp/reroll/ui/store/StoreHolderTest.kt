package com.yonatankarp.reroll.ui.store

import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.application.port.input.store.TokenKept
import com.yonatankarp.reroll.ui.fixtures.MAPS
import com.yonatankarp.reroll.ui.fixtures.PRIVATE_TALES
import com.yonatankarp.reroll.ui.fixtures.Storeroom
import com.yonatankarp.reroll.ui.fixtures.TALES
import com.yonatankarp.reroll.ui.fixtures.mapsListed
import com.yonatankarp.reroll.ui.fixtures.privateTalesListed
import com.yonatankarp.reroll.ui.fixtures.talesListed
import com.yonatankarp.reroll.ui.frame.Notice
import com.yonatankarp.reroll.ui.frame.SOMETHING_WRONG
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle

// The Store's holder over the player's stores: the tales', the maps', and a private one whose token is refused.
class StoreHolderTest {
    private val table = TestScope()
    private val worker = StandardTestDispatcher(table.testScheduler)

    private fun theStore(room: Storeroom = Storeroom(talesListed, mapsListed)) = StoreHolder(room.cases, table, worker)

    private fun StoreHolder.listed(): StoreScreen.Listed {
        table.advanceUntilIdle()
        return when (val screen = screen.value) {
            StoreScreen.Listing, is StoreScreen.Failed -> error("The stores are not listed")
            is StoreScreen.Listed -> screen
        }
    }

    @Test
    fun `the stores are being read until the game has read them`() {
        // Given
        val expected = StoreScreen.Listing

        // When
        val actual = theStore().screen.value

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the stores are listed in the order added with the first shown beside them`() {
        // Given
        val expected = listOf(talesListed, mapsListed) to StorePage.Opened(TALES)

        // When
        val listed = theStore().listed()
        val actual = listed.stores to listed.shown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no stores the form to add one is shown`() {
        // Given
        val expected = StorePage.Adding

        // When
        val actual = theStore(Storeroom()).listed().shown

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store added is opened and its fields emptied`() {
        // Given
        val holder = theStore()
        holder.listed()
        holder.openAdding()
        holder.writeRepo("https://github.com/mere-press/private-tales")
        holder.writeToken("ghp_secret")
        val expected = Triple(StorePage.Opened(PRIVATE_TALES), "", "")

        // When
        holder.add()
        val listed = holder.listed()
        val actual = Triple(listed.page, listed.repo, listed.token)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what names no repository is refused under its field and adds nothing`() {
        // Given
        val holder = theStore()
        holder.listed()
        holder.openAdding()
        holder.writeRepo("not a repo")
        val expected = Triple(FieldRefusal.NotARepo, 2, StorePage.Adding)

        // When
        holder.add()
        val listed = holder.listed()
        val actual = Triple(listed.refusal, listed.stores.size, listed.page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `writing in the repository's field again takes its refusal away`() {
        // Given
        val holder = theStore()
        holder.listed()
        holder.openAdding()
        holder.writeRepo("not a repo")
        holder.add()
        holder.listed()
        val expected = null

        // When
        holder.writeRepo("not a repo/")
        val actual = holder.listed().refusal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token that cannot be one is refused under its field`() {
        // Given
        val holder = theStore()
        holder.listed()
        holder.openAdding()
        holder.writeRepo("mere-press/private-tales")
        holder.writeToken("ghp secret")
        val expected = FieldRefusal.NotAToken

        // When
        holder.add()
        val actual = holder.listed().refusal

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token kept only until the game closes is told so of the device the store runs on`() {
        // Given
        val holder = StoreHolder(Storeroom(keptAs = TokenKept.UntilClosed).cases, table, worker, device = "device")
        holder.listed()
        holder.writeRepo("mere-press/private-tales")
        holder.writeToken("ghp_secret")
        val expected = "This device has no keychain the game can use, so the token is kept only until the game closes."

        // When
        holder.add()
        val actual = holder.listed().told

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a new token for a store whose token was refused reads it again`() {
        // Given
        val read = StoreOffer.Read(emptyList())
        val holder = theStore(Storeroom(talesListed, privateTalesListed, offers = mapOf(PRIVATE_TALES to read)))
        holder.listed()
        holder.open(PRIVATE_TALES)
        holder.writeToken("ghp_new")
        val expected = read

        // When
        holder.useToken(PRIVATE_TALES)
        val actual = holder.listed().opened?.offer

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no new token written the store is left as it was`() {
        // Given
        val room = Storeroom(privateTalesListed, offers = mapOf(PRIVATE_TALES to StoreOffer.Read(emptyList())))
        val holder = theStore(room)
        holder.listed()
        val expected = listOf(privateTalesListed)

        // When
        holder.useToken(PRIVATE_TALES)
        holder.listed()
        val actual = room.stores

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store's token forgotten is told and its store listed again with none`() {
        // Given
        val holder = theStore()
        holder.listed()
        val expected = TOKEN_FORGOTTEN to TokenKept.None

        // When
        holder.forgetToken(TALES)
        val listed = holder.listed()
        val actual = listed.told to listed.stores.first().token

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store is asked about before it is removed`() {
        // Given
        val room = Storeroom(talesListed, mapsListed)
        val holder = theStore(room)
        holder.listed()
        val expected = TALES to 2

        // When
        holder.askToRemove(TALES)
        val actual = holder.listed().removing to room.stores.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store kept when asked stays`() {
        // Given
        val holder = theStore()
        holder.listed()
        holder.askToRemove(TALES)
        val expected = null to 2

        // When
        holder.keep()
        val listed = holder.listed()
        val actual = listed.removing to listed.stores.size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store removed is gone and told, and the list shown again`() {
        // Given
        val holder = theStore()
        holder.listed()
        holder.open(MAPS)
        holder.listed()
        holder.askToRemove(MAPS)
        val expected = Triple(listOf(talesListed), "lantern-guild/maps removed.", null)

        // When
        holder.remove()
        val listed = holder.listed()
        val actual = Triple(listed.stores, listed.told, listed.page)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stores that cannot be listed fail until the player tries again`() {
        // Given
        val room = Storeroom(talesListed).apply { broken = true }
        val holder = theStore(room)
        table.advanceUntilIdle()
        val failed = holder.screen.value
        room.broken = false
        val expected = StoreScreen.Failed(Notice(SOMETHING_WRONG, listOf("The stores' file can't be read"))) to listOf(talesListed)

        // When
        holder.retry()
        val actual = failed to holder.listed().stores

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a change that throws is told as gone wrong and the stores are kept`() {
        // Given
        val room = Storeroom(talesListed)
        val holder = theStore(room)
        holder.listed()
        room.refusing = true
        val expected = Notice(SOMETHING_WRONG, listOf("The keychain refused")) to listOf(talesListed)

        // When
        holder.forgetToken(TALES)
        val listed = holder.listed()
        val actual = listed.failure to listed.stores

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second press while a change is made does nothing`() {
        // Given
        val room = Storeroom(talesListed, mapsListed)
        val holder = theStore(room)
        holder.listed()
        holder.forgetToken(TALES)
        val expected = null

        // When
        holder.askToRemove(MAPS)
        val actual = holder.listed().removing

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `turning to another page empties the token written`() {
        // Given
        val holder = theStore()
        holder.listed()
        holder.writeToken("ghp_half")
        val expected = ""

        // When
        holder.open(MAPS)
        val actual = holder.listed().token

        // Then
        assertEquals(expected, actual)
    }
}
