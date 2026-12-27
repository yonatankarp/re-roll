package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.adventure.D6Entries
import com.yonatankarp.reroll.yaml.adventure.read
import kotlin.test.Test
import kotlin.test.assertEquals

// A run's entries come by the precedence of their plugins, then by id: the adventure played, the plugins its
// manifest's precedence names, then the rest by the rule system's rank and by id. Only entries that play under their
// own ids are listed. Tale loads after amber and zed, which load by id.
class ContentPrecedenceTest {
    @Test
    fun `the adventure's entries come first then each book's by id and none another replaces`() {
        // Given
        val storage = aShelfOfBooks()
        val expected = listOf(
            "tale:trick/x", "tale:trick/y", "amber:trick/c", "amber:trick/z", "zed:foe/m", "zed:trick/a",
        )

        // When
        val actual = storage.read("tale").entryIds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the books the adventure's precedence names come next in the order it names them`() {
        // Given
        val storage = aShelfOfBooks(taleSays = "precedence: [zed]\n")
        val expected = listOf(
            "tale:trick/x", "tale:trick/y", "zed:foe/m", "zed:trick/a", "amber:trick/c", "amber:trick/z",
        )

        // When
        val actual = storage.read("tale").entryIds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book the adventure's precedence names twice comes where it is first named`() {
        // Given
        val storage = aShelfOfBooks(taleSays = "precedence: [zed, amber, zed]\n")
        val expected = listOf(
            "tale:trick/x", "tale:trick/y", "zed:foe/m", "zed:trick/a", "amber:trick/c", "amber:trick/z",
        )

        // When
        val actual = storage.read("tale").entryIds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rule system's rank orders the books the adventure does not name`() {
        // Given
        val storage = aShelfOfBooks()
        val zedFirst = D6Entries(ranks = mapOf("zed" to 0, "amber" to 1))
        val expected = listOf(
            "tale:trick/x", "tale:trick/y", "zed:foe/m", "zed:trick/a", "amber:trick/c", "amber:trick/z",
        )

        // When
        val actual = storage.read("tale", files = zedFirst).entryIds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the adventure played comes first whatever the system ranks it`() {
        // Given
        val storage = aShelfOfBooks()
        val taleLast = D6Entries(ranks = mapOf("tale" to 9, "amber" to 1, "zed" to 0))
        val expected = listOf(
            "tale:trick/x", "tale:trick/y", "zed:foe/m", "zed:trick/a", "amber:trick/c", "amber:trick/z",
        )

        // When
        val actual = storage.read("tale", files = taleLast).entryIds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rules plugin that sets a precedence is told so even when it names nothing`() {
        // Given
        val storage = aShelfOfBooks(zedSays = "precedence: []\n")
        val expected = listOf(Issue("zed", null, "only an adventure can set precedence"))

        // When
        val actual = storage.read("tale").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each rules plugin's precedence is told as they load then each plugin the adventure names that the run does not load`() {
        // Given
        val storage = aShelfOfBooks(
            taleSays = "precedence: [nowhere, amber]\n",
            zedSays = "precedence: [amber]\n",
            amberSays = "precedence: [zed]\n",
        )
        val expected = listOf(
            Issue("amber", null, "only an adventure can set precedence"),
            Issue("zed", null, "only an adventure can set precedence"),
            Issue("tale", null, "precedence names \"nowhere\", which this run doesn't load"),
        )

        // When
        val actual = storage.read("tale").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin the adventure's precedence names that is installed but outside the run is told`() {
        // Given
        val storage = aShelfOfBooks(taleSays = "precedence: [other]\n") {
            plugin("plugins/rules/other")
        }
        val expected = listOf(Issue("tale", null, "precedence names \"other\", which this run doesn't load"))

        // When
        val actual = storage.read("tale").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry that plays as another is listed in its place among its plugin's entries`() {
        // Given
        val storage = aShelfOfBooks {
            file("plugins/adventures/tale/foes/a.yaml", "- { id: tale:foe/twin, playsAs: zed:foe/m }\n")
        }
        val expected = listOf(
            "tale:foe/twin", "tale:trick/x", "tale:trick/y", "amber:trick/c", "amber:trick/z", "zed:foe/m", "zed:trick/a",
        )

        // When
        val actual = storage.read("tale").entryIds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what is wrong with the precedence is told before what reading the files finds`() {
        // Given
        val storage = aShelfOfBooks(zedSays = "precedence: []\n") {
            file("plugins/rules/amber/tricks/a.yaml", "{}\n")
        }
        val expected = listOf(
            Issue("zed", null, "only an adventure can set precedence"),
            Issue("amber", "plugins/rules/amber/tricks/a.yaml", "must be a list"),
        )

        // When
        val actual = storage.read("tale").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the books neither played nor named go by id whatever order they load in`() {
        // Given
        val storage = aShelfOfBooks(requires = mapOf("tale" to listOf("amber"), "amber" to listOf("zed"))) {
            file("plugins/adventures/tale/tricks/a.yaml", "- { id: tale:trick/y, name: Y }\n")
        }
        val expected = listOf(
            "tale:trick/y", "amber:trick/c", "amber:trick/z", "zed:foe/m", "zed:trick/a", "zed:trick/b",
        )

        // When
        val actual = storage.read("tale").entryIds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run of a rules plugin puts no plugin first`() {
        // Given
        val storage = aShelfOfBooks(requires = mapOf("zed" to listOf("amber")))
        val expected = listOf("amber:trick/c", "amber:trick/z", "zed:foe/m", "zed:trick/a", "zed:trick/b")

        // When
        val actual = storage.read("zed").entryIds()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `what is wrong with the precedence is told before what the library finds`() {
        // Given
        val storage = aShelfOfBooks(zedSays = "precedence: []\n") {
            file("plugins/rules/amber/tricks/b.yaml", "- { id: amber:trick/z, name: Z2 }\n")
        }
        val expected = listOf(
            Issue("zed", null, "only an adventure can set precedence"),
            Issue("amber", "plugins/rules/amber/tricks/b.yaml", "duplicate id \"amber:trick/z\""),
        )

        // When
        val actual = storage.read("tale").issues()

        // Then
        assertEquals(expected, actual)
    }
}
