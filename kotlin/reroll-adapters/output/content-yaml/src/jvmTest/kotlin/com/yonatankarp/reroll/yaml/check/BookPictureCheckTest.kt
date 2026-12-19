package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.aStorage
import com.yonatankarp.reroll.yaml.run.manifest
import kotlin.test.Test
import kotlin.test.assertEquals

// Each picture of the books a plugin's own entry names, as a lookup's card back or a row's art, is there.
class BookPictureCheckTest {
    @Test
    fun `a card a lookup row shows that the books do not hold is told and the back they hold is not`() {
        // Given
        val storage = aStorage {
            aDeck(back = "books/assets/cards/back.webp", art = "books/assets/cards/fool.webp")
            file("books/assets/cards/back.webp")
        }
        val expected = listOf(Issue("deck", null, "deck:lookup/cards: names the picture books/assets/cards/fool.webp, which isn't there"))

        // When
        val actual = storage.lookupsChecked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `pictures in a folder the books do not have are each told`() {
        // Given
        val storage = aStorage {
            aDeck(back = "books/assets/lost/back.webp", art = "books/assets/lost/fool.webp")
            file("books/assets/cards/back.webp")
        }
        val expected = listOf(
            Issue("deck", null, "deck:lookup/cards: names the picture books/assets/lost/back.webp, which isn't there"),
            Issue("deck", null, "deck:lookup/cards: names the picture books/assets/lost/fool.webp, which isn't there"),
        )

        // When
        val actual = storage.lookupsChecked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture another plugin's entry names is that plugin's to hold`() {
        // Given
        val storage = aStorage {
            manifest(DECK)
            file("$DECK/lookups/cards.yaml", "- { id: other:lookup/cards, back: books/assets/cards/back.webp }\n")
        }
        val expected = emptyList<Issue>()

        // When
        val actual = storage.lookupsChecked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture is looked for in a plugin whose run is not read for needing a world plugin`() {
        // Given
        val storage = aStorage {
            manifest(DECK, requires = listOf("lore" to "^1"))
            file("$DECK/lookups/cards.yaml", "- { id: deck:lookup/cards, back: books/assets/cards/back.webp }\n")
            file("main/worlds/lore/plugin.yaml", "id: lore\nkind: world\n")
        }
        val expected = listOf(Issue("deck", null, "deck:lookup/cards: names the picture books/assets/cards/back.webp, which isn't there"))

        // When
        val actual = storage.lookupsChecked()

        // Then
        assertEquals(expected, actual)
    }

    // A rules plugin of one lookup, a deck of cards with its [back] and one row showing [art].
    private fun Storage.aDeck(back: String, art: String) {
        manifest(DECK)
        file("$DECK/lookups/cards.yaml", "- { id: deck:lookup/cards, back: $back, rows: [{ card: Fool, art: $art }] }\n")
    }

    // The issues found with lookups a folder of a kind not played, leaving out the telling of that folder.
    private fun Storage.lookupsChecked(): List<Issue> =
        checked(unplayed = setOf("lookups")).findings.filterIsInstance<PackFinding.Broken>().map { it.issue }

    private companion object {
        const val DECK = "main/rules/deck"
    }
}
