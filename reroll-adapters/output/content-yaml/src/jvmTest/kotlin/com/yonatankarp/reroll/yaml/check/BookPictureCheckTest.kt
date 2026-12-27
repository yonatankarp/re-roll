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
            world("main/worlds/lore")
        }
        val expected = listOf(Issue("deck", null, "deck:lookup/cards: names the picture books/assets/cards/back.webp, which isn't there"))

        // When
        val actual = storage.lookupsChecked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture a world plugin's entry names is looked for`() {
        // Given
        val storage = aStorage {
            file("main/worlds/lore/plugin.yaml", "id: lore\nkind: world\nversion: 1.0.0\nsdk: ^1\ndistribution: private\n")
            file("main/worlds/lore/places/a.yaml", "- { id: lore:place/keep, art: books/assets/lore/keep.webp }\n")
        }
        val expected = listOf(Issue("lore", null, "lore:place/keep: names the picture books/assets/lore/keep.webp, which isn't there"))

        // When
        val actual = storage.lookupsChecked()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture an entry of a world kind's folder in a rules plugin names is looked for`() {
        // Given
        val storage = aStorage {
            manifest(DECK)
            file("$DECK/rulings/a.yaml", "- { id: deck:ruling/odd, art: books/assets/cards/odd.webp }\n")
        }
        val expected = listOf(Issue("deck", null, "deck:ruling/odd: names the picture books/assets/cards/odd.webp, which isn't there"))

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

    // The issues found with lookups a folder of a kind not played, leaving out the telling of that folder and what
    // their shapes break.
    private fun Storage.lookupsChecked(): List<Issue> =
        checked(unread = mapOf("lookups" to "lookup")).findings.filterIsInstance<PackFinding.Broken>()
            .filter { it !is PackFinding.Misshapen }.map { it.issue }

    private companion object {
        const val DECK = "main/rules/deck"
    }
}
