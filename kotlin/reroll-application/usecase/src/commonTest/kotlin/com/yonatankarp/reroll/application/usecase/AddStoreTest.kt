package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.Keyring
import com.yonatankarp.reroll.application.fixtures.StoreLedger
import com.yonatankarp.reroll.application.port.input.store.StoreAdded
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.input.store.TokenKept
import kotlin.test.Test
import kotlin.test.assertEquals

// The player adds a store, with a token for a private one or none.
class AddStoreTest {
    private val tales = StoreRepo.of("oldroad-press/tales")
    private val maps = StoreRepo.of("lantern-guild/maps")

    @Test
    fun `a store written as a link is added after the stores there are`() {
        // Given
        val list = StoreLedger(listOf(maps))
        val expected = listOf(maps, tales)

        // When
        AddStoreService(list, Keyring())("https://github.com/oldroad-press/tales", "")
        val actual = list.kept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store with no token written says it has none`() {
        // Given
        val expected = StoreAdded.Added(tales, TokenKept.None)

        // When
        val actual = AddStoreService(StoreLedger(), Keyring())("oldroad-press/tales", "  ")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token written is kept without the spaces around it`() {
        // Given
        val tokens = Keyring()
        val expected = mapOf(tales to "ghp_secret")

        // When
        AddStoreService(StoreLedger(), tokens)("oldroad-press/tales", " ghp_secret\n")
        val actual = tokens.held

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token kept only until the game closes is told so`() {
        // Given
        val expected = StoreAdded.Added(tales, TokenKept.UntilClosed)

        // When
        val actual = AddStoreService(StoreLedger(), Keyring(TokenKept.UntilClosed))("oldroad-press/tales", "ghp_secret")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `adding a store already there keeps its new token and lists it once`() {
        // Given
        val list = StoreLedger(listOf(tales, maps))
        val tokens = Keyring(TokenKept.InKeychain, tales to "old")
        val expected = listOf(tales, maps) to mapOf(tales to "new")

        // When
        AddStoreService(list, tokens)("oldroad-press/tales", "new")
        val actual = list.kept to tokens.held

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `adding a store already there with no token written keeps the one it has`() {
        // Given
        val tokens = Keyring(TokenKept.InKeychain, tales to "old")
        val expected = StoreAdded.Added(tales, TokenKept.InKeychain) to mapOf(tales to "old")

        // When
        val added = AddStoreService(StoreLedger(listOf(tales)), tokens)("oldroad-press/tales", "")
        val actual = added to tokens.held

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what names no repository adds nothing and keeps no token`() {
        // Given
        val list = StoreLedger()
        val tokens = Keyring()
        val expected = Triple(StoreAdded.NotARepo, emptyList<StoreRepo>(), emptyMap<StoreRepo, String>())

        // When
        val added = AddStoreService(list, tokens)("not a repo", "ghp_secret")
        val actual = Triple(added, list.kept, tokens.held)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token with a space inside adds nothing`() {
        // Given
        val list = StoreLedger()
        val expected = StoreAdded.NotAToken to emptyList<StoreRepo>()

        // When
        val added = AddStoreService(list, Keyring())("oldroad-press/tales", "ghp secret")
        val actual = added to list.kept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token beyond ascii is refused`() {
        // Given
        val expected = StoreAdded.NotAToken

        // When
        val actual = AddStoreService(StoreLedger(), Keyring())("oldroad-press/tales", "ghp_sécret")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token is at most two hundred and fifty five characters long`() {
        // Given
        val longest = "t".repeat(255)
        val tooLong = "t".repeat(256)
        val expected = listOf<StoreAdded>(StoreAdded.Added(tales, TokenKept.InKeychain), StoreAdded.NotAToken)

        // When
        val actual = listOf(longest, tooLong).map { AddStoreService(StoreLedger(), Keyring())("oldroad-press/tales", it) }

        // Then
        assertEquals(expected, actual)
    }
}
