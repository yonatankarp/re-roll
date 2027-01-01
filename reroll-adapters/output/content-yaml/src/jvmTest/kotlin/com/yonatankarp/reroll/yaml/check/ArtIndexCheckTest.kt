package com.yonatankarp.reroll.yaml.check

import com.yonatankarp.reroll.yaml.plugin.aStorage
import com.yonatankarp.reroll.yaml.run.manifest
import com.yonatankarp.reroll.yaml.run.story
import kotlin.test.Test
import kotlin.test.assertEquals

// A plugin's art index names files it holds, each a picture, and plugins, scenes and content there are.
class ArtIndexCheckTest {
    private val index = "assets/index.json"

    private fun aTaleWhoseIndexLists(vararg entries: String) = aStorage {
        tale()
        file("$TALE/assets/road.webp")
        file("$TALE/assets/notes.txt")
        credits("road.webp", "notes.txt")
        file("$TALE/$index", entries.joinToString(", ", "[", "]"))
    }

    @Test
    fun `an index whose pictures are there and name what there is finds nothing`() {
        // Given
        val storage = aTaleWhoseIndexLists("""{ "file": "road.webp", "cover": ["tale"], "chapter": ["tale:start"], "items": ["tale:foe/x"] }""")
        val expected = emptyList<Any>()

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class or a species the index shows heroes of that names no loaded content of its kind is told`() {
        // Given
        val storage = aTaleWhoseIndexLists("""{ "file": "road.webp", "classes": ["tale:class/figher", "tale:foe/x"], "species": ["tale:species/elf"] }""")
        val expected = listOf(
            ofTale(index, "road.webp: \"tale:class/figher\" names no class loaded"),
            ofTale(index, "road.webp: \"tale:foe/x\" names no class loaded"),
            ofTale(index, "road.webp: \"tale:species/elf\" names no species loaded"),
        )

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a face the index gives outside its picture is told, and one at the picture's edge is not`() {
        // Given
        val storage = aTaleWhoseIndexLists(
            """{ "file": "road.webp", "face": { "x": 0, "y": 1, "size": 1 } }""",
            """{ "file": "road.webp", "face": { "x": 0.5, "y": 1.2, "size": 0.5 } }""",
        )
        val expected = listOf(ofTale(index, "road.webp: its face isn't in the picture: x and y must be from 0 to 1, and size over 0 and at most 1"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a picture the index lists that is not in the assets is told`() {
        // Given
        val storage = aTaleWhoseIndexLists("""{ "file": "missing.webp" }""")
        val expected = listOf(ofTale(index, "missing.webp: no such file in assets/"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file the index lists that is no picture is told`() {
        // Given
        val storage = aTaleWhoseIndexLists("""{ "file": "notes.txt" }""")
        val expected = listOf(ofTale(index, "notes.txt: isn't a picture"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cover of something that is no plugin is told`() {
        // Given
        val storage = aTaleWhoseIndexLists("""{ "file": "road.webp", "cover": ["tale", "nobody"] }""")
        val expected = listOf(ofTale(index, "road.webp: cover of \"nobody\", which isn't a plugin"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cover of a world plugin is a cover of a plugin`() {
        // Given
        val storage = aTaleWhoseIndexLists("""{ "file": "road.webp", "cover": ["lore"] }""").apply {
            world("main/worlds/lore")
        }
        val expected = emptyList<PackFinding>()

        // When
        val actual = storage.checked().findings

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a chapter that names no scene loaded is told`() {
        // Given
        val storage = aTaleWhoseIndexLists("""{ "file": "road.webp", "chapter": ["tale:start", "tale:nowhere", "other:start"] }""")
        val expected = listOf(
            ofTale(index, "road.webp: chapter \"tale:nowhere\" names no scene"),
            ofTale(index, "road.webp: chapter \"other:start\" names no scene"),
        )

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster or an item shown that is no content loaded is told`() {
        // Given
        val storage = aTaleWhoseIndexLists("""{ "file": "road.webp", "monster": "tale:foe/ghost", "items": ["tale:foe/x", "tale:foe/gone"] }""")
        val expected = listOf(
            ofTale(index, "road.webp: \"tale:foe/ghost\" isn't loaded content"),
            ofTale(index, "road.webp: \"tale:foe/gone\" isn't loaded content"),
        )

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an index that is not a list of pictures is told`() {
        // Given
        val storage = aStorage {
            tale(private = true)
            file("$TALE/$index", "{}")
        }
        val expected = listOf(ofTale(index, "isn't a list of pictures"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `people that are an npc no adventure has, or no content loaded, are told, and those there are not`() {
        // Given
        val storage = aTaleWhoseIndexLists("""{ "file": "road.webp", "kind": "portrait", "people": ["tale:npc/ada", "tale:npc/nobody", "tale:foe/x", "tale:pregen/gone"] }""").apply {
            file("$TALE/npcs.yaml", "- { id: ada, name: Ada, pronouns: p, motive: m }\n")
        }
        val expected = listOf(
            ofTale(index, "road.webp: \"tale:npc/nobody\" names no npc"),
            ofTale(index, "road.webp: \"tale:pregen/gone\" isn't loaded content"),
        )

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id two entries show is told once, with both pictures, and one entry naming it twice is not`() {
        // Given
        val storage = aTaleWhoseIndexLists(
            """{ "file": "road.webp", "people": ["tale:foe/x"], "items": ["tale:foe/x"] }""",
            """{ "file": "road.webp", "monster": "tale:foe/x" }""",
        )
        val expected = listOf(ofTale(index, "\"tale:foe/x\" is in more than one entry: road.webp, road.webp"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `those listed as borrowing no picture who are no npc of the tale, or no fighter it fields, are told, and the rest are not`() {
        // Given
        val storage = aTaleWhoseIndexLists("""{ "noBorrowedPicture": ["tale:npc/ada", "bridge:ogre-1", "tale:npc/nobody", "bridge:ogre-2", "tale:foe/x"] }""").apply {
            file("$TALE/npcs.yaml", "- { id: ada, name: Ada, pronouns: p, motive: m }\n")
        }
        val expected = listOf(
            ofTale(index, "noBorrowedPicture: \"tale:npc/nobody\" names no npc"),
            ofTale(index, "noBorrowedPicture: \"bridge:ogre-2\" names no fighter of the adventure's encounters"),
            ofTale(index, "noBorrowedPicture: \"tale:foe/x\" names no fighter of the adventure's encounters"),
        )

        // When
        val actual = storage.checked(fighters = setOf("bridge:ogre-1")).findings.map { it.issue }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `another adventure's npc listed as borrowing no picture is told, as the list is read for the tale alone`() {
        // Given
        val storage = aTaleWhoseIndexLists("""{ "noBorrowedPicture": ["saga:npc/bo"] }""").apply {
            manifest("main/adventures/saga", licence = "GPL-3.0-or-later")
            story("main/adventures/saga")
            file("main/adventures/saga/npcs.yaml", "- { id: bo, name: Bo, pronouns: p, motive: m }\n")
        }
        val expected = listOf(ofTale(index, "noBorrowedPicture: \"saga:npc/bo\" names no npc"))

        // When
        val actual = storage.issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an index whose list of those borrowing no picture also shows a picture, or is no list of names, is no list of pictures`() {
        // Given
        val damaged = listOf("""{ "file": "road.webp", "noBorrowedPicture": [] }""", """{ "noBorrowedPicture": "tale:npc/ada" }""", """{ "noBorrowedPicture": [1] }""")
        val expected = damaged.map { listOf(ofTale(index, "isn't a list of pictures")) }

        // When
        val actual = damaged.map { aTaleWhoseIndexLists(it).issues() }

        // Then
        assertEquals(expected, actual)
    }
}
