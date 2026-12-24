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

    // The Lantern Road as the packer lists it: one adventure needing the store's road rules, with its art.
    private val road = """
        {"id": "lantern-road", "title": "The Lantern Road", "file": "lantern-road.zip", "size": 3,
         "sha256": "${"a".repeat(64)}", "parts": ["adventures/lantern-road", "assets/lantern-road", "assets/maps"],
         "plugins": [{"id": "lantern-road", "kind": "adventure", "version": "1.0.0", "distribution": "shipped",
                      "requires": ["road-rules"]}]}
    """.trimIndent()

    private fun listing(vararg packages: String) = """{"format": 1, "packages": [${packages.joinToString(",")}]}"""

    @Test
    fun `each package is offered with its title its size and the kinds of its parts each once`() {
        // Given
        val rules = """
            {"id": "old-road-rules", "title": "Old Road Rules", "file": "old-road-rules.zip", "size": 1200000,
             "sha256": "${"b".repeat(64)}", "parts": ["rules/old-road", "worlds/old-road", "library/glossary.json"],
             "plugins": [{"id": "old-road", "kind": "rules", "version": "2.1.0", "distribution": "private", "requires": []},
                         {"id": "old-road-world", "kind": "world", "version": "1.0.0", "distribution": "private", "requires": []}]}
        """.trimIndent()
        val expected = StoreOffer.Read(
            listOf(
                OfferedPackage("The Lantern Road", listOf(PackageKind.Adventure, PackageKind.Art), 3),
                OfferedPackage("Old Road Rules", listOf(PackageKind.Rules, PackageKind.World, PackageKind.Library), 1200000),
            ),
        )

        // When
        val actual = offerOf(tales, listing(road, rules))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a store offering nothing yet offers no package`() {
        // Given
        val expected = StoreOffer.Read(emptyList())

        // When
        val actual = offerOf(tales, listing())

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
        val actual = offerOf(tales, listing(road.replace("\"size\": 3", "\"size\": \"3\"")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package with no title is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, listing(road.replace("\"The Lantern Road\"", "\" \"")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part outside the content folder's folders is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, listing(road.replace("assets/maps", "saves/x")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a part that climbs out of its folder is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, listing(road.replace("assets/maps", "adventures/../x")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package with no id is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, listing(road.replace("\"id\": \"lantern-road\", ", "")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package whose id is not an id is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, listing(road.replace("\"id\": \"lantern-road\"", "\"id\": \"Lantern Road\"")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package whose zip is not a zip's name is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, listing(road.replace("lantern-road.zip", "lantern-road.exe")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package whose sha256 is not 64 hex digits is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, listing(road.replace("a".repeat(64), "A".repeat(64))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package with no sha256 is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, listing(road.replace("\"sha256\": \"${"a".repeat(64)}\", ", "")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a package with no plugins listed is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, listing(road.substringBefore("\"plugins\"").trimEnd().removeSuffix(",") + "}"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin of a kind no store installs is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, listing(road.replace("\"kind\": \"adventure\"", "\"kind\": \"system\"")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin given out in no known way is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, listing(road.replace("\"shipped\"", "\"public\"")))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin requiring something that is not a plugin id is not one this game can read`() {
        // Given
        val expected = unread

        // When
        val actual = offerOf(tales, listing(road.replace("[\"road-rules\"]", "[\"Road Rules\"]")))

        // Then
        assertEquals(expected, actual)
    }
}
