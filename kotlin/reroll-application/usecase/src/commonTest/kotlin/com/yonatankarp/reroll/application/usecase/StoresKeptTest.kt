package com.yonatankarp.reroll.application.usecase

import com.yonatankarp.reroll.application.fixtures.InstallLog
import com.yonatankarp.reroll.application.fixtures.Keyring
import com.yonatankarp.reroll.application.fixtures.Shelf
import com.yonatankarp.reroll.application.fixtures.StoreLedger
import com.yonatankarp.reroll.application.fixtures.Storefronts
import com.yonatankarp.reroll.application.port.input.store.ListedStore
import com.yonatankarp.reroll.application.port.input.store.OfferedPackage
import com.yonatankarp.reroll.application.port.input.store.PackageId
import com.yonatankarp.reroll.application.port.input.store.PackageKind
import com.yonatankarp.reroll.application.port.input.store.PackageStatus
import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import com.yonatankarp.reroll.application.port.input.store.TokenKept
import kotlin.test.Test
import kotlin.test.assertEquals

// The player's stores listed, a token forgotten, and a store removed.
class StoresKeptTest {
    private val tales = StoreRepo.of("oldroad-press/tales")
    private val maps = StoreRepo.of("lantern-guild/maps")

    @Test
    fun `each store is listed in the order added and read with its own token`() {
        // Given
        val tokens = Keyring(TokenKept.InKeychain, tales to "ghp_secret")
        val expected = listOf(
            ListedStore(tales, TokenKept.InKeychain, offering("oldroad-press/tales with ghp_secret")),
            ListedStore(maps, TokenKept.None, offering("lantern-guild/maps with no token")),
        )

        // When
        val actual = ListStoresService(StoreLedger(listOf(tales, maps)), tokens, Storefronts(), InstallLog(), Shelf())()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a token forgotten leaves its store listed`() {
        // Given
        val list = StoreLedger(listOf(tales))
        val tokens = Keyring(TokenKept.InKeychain, tales to "ghp_secret")
        val expected = listOf(tales) to emptyMap<StoreRepo, String>()

        // When
        ForgetTokenService(tokens)(tales)
        val actual = list.kept to tokens.held

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store removed is taken from the list with its token and the others stay`() {
        // Given
        val list = StoreLedger(listOf(tales, maps))
        val tokens = Keyring(TokenKept.InKeychain, tales to "ghp_secret", maps to "ghp_other")
        val expected = listOf(maps) to mapOf(maps to "ghp_other")

        // When
        RemoveStoreService(list, tokens)(tales)
        val actual = list.kept to tokens.held

        // Then
        assertEquals(expected, actual)
    }

    private fun offering(title: String) =
        StoreOffer.Read(listOf(OfferedPackage(PackageId.of("named"), title, listOf(PackageKind.Adventure), 0, PackageStatus.Install)))
}
