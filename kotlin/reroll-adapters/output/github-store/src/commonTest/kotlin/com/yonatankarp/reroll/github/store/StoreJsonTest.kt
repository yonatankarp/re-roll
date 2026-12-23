package com.yonatankarp.reroll.github.store

import com.yonatankarp.reroll.application.port.input.store.OfferedPackage
import com.yonatankarp.reroll.application.port.input.store.PackageKind
import com.yonatankarp.reroll.application.port.input.store.StoreOffer
import com.yonatankarp.reroll.application.port.input.store.StoreRepo
import kotlin.test.Test
import kotlin.test.assertEquals

// A store's store.json, as the store's packer writes it, read into what the store offers.
class StoreJsonTest {
    private val tales = StoreRepo.of("oldroad-press/tales")
    private val unread = StoreOffer.Unread("oldroad-press/tales's store.json isn't one this game can read.", tokenRefused = false)

    @Test
    fun `each package is offered with its title its size and the kinds of its parts each once`() {
        // Given
        val listing = """
            {"format": 1, "packages": [
              {"id": "lantern-road", "title": "The Lantern Road", "file": "lantern-road.zip", "size": 14000000,
               "sha256": "${"a".repeat(64)}", "parts": ["adventures/lantern-road", "assets/lantern-road", "assets/maps"],
               "plugins": []},
              {"id": "old-road-rules", "title": "Old Road Rules", "file": "old-road-rules.zip", "size": 1200000,
               "sha256": "${"b".repeat(64)}", "parts": ["rules/old-road", "worlds/old-road", "library/glossary.json"],
               "plugins": []}
            ]}
        """.trimIndent()
        val expected = StoreOffer.Read(
            listOf(
                OfferedPackage("The Lantern Road", listOf(PackageKind.Adventure, PackageKind.Art), 14000000),
                OfferedPackage("Old Road Rules", listOf(PackageKind.Rules, PackageKind.World, PackageKind.Library), 1200000),
            ),
        )

        // When
        val actual = offerOf(tales, listing)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store offering nothing yet offers no package`() {
        // Given
        val expected = StoreOffer.Read(emptyList())

        // When
        val actual = offerOf(tales, """{"format": 1, "packages": []}""")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a listing that is not json is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, "<html>Not Found</html>")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a listing of another format is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, """{"format": 2, "packages": []}""")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package with its size written as text is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, """{"format": 1, "packages": [{"title": "Maps", "size": "3", "parts": []}]}""")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package with no title is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, """{"format": 1, "packages": [{"title": " ", "size": 3, "parts": []}]}""")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part outside the content folder's folders is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, """{"format": 1, "packages": [{"title": "Maps", "size": 3, "parts": ["saves/x"]}]}""")

        // Then
        assertEquals(expected, actual)
    }
}
