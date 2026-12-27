package com.yonatankarp.reroll.github.store

import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.input.store.TokenKept
import kotlin.test.Test
import kotlin.test.assertEquals

// A store's token kept in the keychain, or, on a system with none, until the game closes.
class KeptTokensTest {
    private val tales = StoreRepo.of("oldroad-press/tales")

    @Test
    fun `a token is kept in the keychain under its store's name`() {
        // Given
        val keychain = Vault()
        val expected = TokenKept.InKeychain to mapOf("oldroad-press/tales" to "ghp_secret")

        // When
        val kept = KeptTokens(keychain).keep(tales, "ghp_secret")
        val actual = kept to keychain.kept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no keychain a token is held until the game closes and still read`() {
        // Given
        val tokens = KeptTokens(Vault(locked = true))
        val expected = Triple(TokenKept.UntilClosed, TokenKept.UntilClosed, "ghp_secret")

        // When
        val kept = tokens.keep(tales, "ghp_secret")
        val actual = Triple(kept, tokens.kept(tales), tokens.token(tales))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token in the keychain is read from it in a later game`() {
        // Given
        val tokens = KeptTokens(Vault(false, "oldroad-press/tales" to "ghp_secret"))
        val expected = TokenKept.InKeychain to "ghp_secret"

        // When
        val actual = tokens.kept(tales) to tokens.token(tales)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store with no token has none`() {
        // Given
        val tokens = KeptTokens(Vault())
        val expected = TokenKept.None to null

        // When
        val actual = tokens.kept(tales) to tokens.token(tales)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token forgotten is gone from the keychain`() {
        // Given
        val keychain = Vault(false, "oldroad-press/tales" to "ghp_secret")
        val tokens = KeptTokens(keychain)
        val expected = TokenKept.None to emptyMap<String, String>()

        // When
        tokens.forget(tales)
        val actual = tokens.kept(tales) to keychain.kept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token held until the game closes is forgotten with no keychain to forget it in`() {
        // Given
        val tokens = KeptTokens(Vault(locked = true))
        tokens.keep(tales, "ghp_secret")
        val expected = TokenKept.None

        // When
        tokens.forget(tales)
        val actual = tokens.kept(tales)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `forgetting a store with no token forgets nothing and says nothing`() {
        // Given
        val keychain = Vault(false, "lantern-guild/maps" to "ghp_other")
        val expected = mapOf("lantern-guild/maps" to "ghp_other")

        // When
        KeptTokens(keychain).forget(tales)
        val actual = keychain.kept

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a keychain whose library cannot be loaded holds a token until the game closes`() {
        // Given
        val tokens = KeptTokens(Vault(unlinked = true))
        val expected = Triple(TokenKept.UntilClosed, TokenKept.UntilClosed, "ghp_secret")

        // When
        val kept = tokens.keep(tales, "ghp_secret")
        val actual = Triple(kept, tokens.kept(tales), tokens.token(tales))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token held is forgotten though the keychain's library cannot be loaded`() {
        // Given
        val tokens = KeptTokens(Vault(unlinked = true))
        tokens.keep(tales, "ghp_secret")
        val expected = TokenKept.None to null

        // When
        tokens.forget(tales)
        val actual = tokens.kept(tales) to tokens.token(tales)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token held until the game closes and then kept in the keychain is held no more`() {
        // Given
        val keychain = Vault(locked = true)
        val tokens = KeptTokens(keychain)
        tokens.keep(tales, "ghp_old")
        keychain.locked = false
        val expected = TokenKept.InKeychain to "ghp_new"

        // When
        tokens.keep(tales, "ghp_new")
        val actual = tokens.kept(tales) to tokens.token(tales)

        // Then
        assertEquals(expected, actual)
    }
}
