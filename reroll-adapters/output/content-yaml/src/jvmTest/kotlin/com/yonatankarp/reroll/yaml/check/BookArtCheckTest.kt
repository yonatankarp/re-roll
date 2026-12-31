package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

private const val TOME = "main/assets/tome"
private const val INDEX = "$TOME/index.json"

// A book's own art index, beside the plugins under a root, names files beside it, each a picture; monsters, items and
// people any run loads, an npc among some adventure's npcs; and no id in two of its entries. Each finding is the book's.
class BookArtCheckTest {
    private fun aTomeWhoseIndexLists(vararg entries: String) = aStorage {
        tale()
        file("$TALE/npcs.yaml", "- { id: ada, name: Ada, pronouns: p, motive: m }\n")
        file("$TOME/ada.webp")
        file("$TOME/notes.txt")
        file(INDEX, entries.joinToString(", ", "[", "]"))
    }

    private fun ofTome(message: String) = Issue("tome", INDEX, message)

    @Test
    fun `an index whose pictures are there and show what there is finds nothing`() {
        // Given
        val storage = aTomeWhoseIndexLists("""{ "file": "ada.webp", "kind": "portrait", "monster": "tale:foe/x", "people": ["tale:npc/ada"] }""")
        val expected = emptyList<Issue>()

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a face of no size a book's index gives is told, and one in its picture is not`() {
        // Given
        val storage = aTomeWhoseIndexLists(
            """{ "file": "ada.webp", "face": { "x": 0.5, "y": 0.5, "size": 0.2 } }""",
            """{ "file": "ada.webp", "face": { "x": 0.5, "y": 0.5, "size": 0 } }""",
        )
        val expected = listOf(ofTome("ada.webp: its face isn't in the picture: x and y must be from 0 to 1, and size over 0 and at most 1"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's index that lists who borrows no picture is told`() {
        // Given
        val storage = aTomeWhoseIndexLists("""{ "noBorrowedPicture": ["tale:npc/ada"] }""")
        val expected = listOf(ofTome("noBorrowedPicture: only an adventure's own index may list who borrows no picture"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class or a species the index shows heroes of that names no loaded content of its kind is told`() {
        // Given
        val storage = aTomeWhoseIndexLists("""{ "file": "ada.webp", "classes": ["tale:class/figher"], "species": ["tale:foe/x"] }""")
        val expected = listOf(
            ofTome("ada.webp: \"tale:class/figher\" names no class loaded"),
            ofTome("ada.webp: \"tale:foe/x\" names no species loaded"),
        )

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture not beside the index, or named from outside its folder, is told`() {
        // Given
        val storage = aTomeWhoseIndexLists("""{ "file": "gone.webp" }""", """{ "file": "../tome/ada.webp" }""")
        val expected = listOf(
            ofTome("gone.webp: no such file beside the index"),
            ofTome("../tome/ada.webp: no such file beside the index"),
        )

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file the index lists that is no picture is told`() {
        // Given
        val storage = aTomeWhoseIndexLists("""{ "file": "notes.txt" }""")
        val expected = listOf(ofTome("notes.txt: isn't a picture"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster, an item or a pregen no run loads is told`() {
        // Given
        val storage = aTomeWhoseIndexLists(
            """{ "file": "ada.webp", "monster": "tale:foe/ghost", "items": ["tale:foe/x", "tale:item/gone"], "people": ["tome:pregen/gone"] }""",
        )
        val expected = listOf(
            ofTome("ada.webp: \"tale:foe/ghost\" isn't loaded content"),
            ofTome("ada.webp: \"tale:item/gone\" isn't loaded content"),
            ofTome("ada.webp: \"tome:pregen/gone\" isn't loaded content"),
        )

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an npc no adventure has is told`() {
        // Given
        val storage = aTomeWhoseIndexLists("""{ "file": "ada.webp", "people": ["tale:npc/ada", "tale:npc/bo", "other:npc/ada"] }""")
        val expected = listOf(
            ofTome("ada.webp: \"tale:npc/bo\" names no npc"),
            ofTome("ada.webp: \"other:npc/ada\" names no npc"),
        )

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id in two entries is told`() {
        // Given
        val storage = aTomeWhoseIndexLists("""{ "file": "ada.webp", "people": ["tale:npc/ada"] }""", """{ "file": "ada.webp", "people": ["tale:npc/ada"] }""")
        val expected = listOf(ofTome("\"tale:npc/ada\" is in more than one entry: ada.webp, ada.webp"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an index that is not a list of pictures is told`() {
        // Given
        val storage = aTomeWhoseIndexLists("""{ "file": "ada.webp", "people": "tale:npc/ada" }""")
        val expected = listOf(ofTome("isn't a list of pictures"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }
}
