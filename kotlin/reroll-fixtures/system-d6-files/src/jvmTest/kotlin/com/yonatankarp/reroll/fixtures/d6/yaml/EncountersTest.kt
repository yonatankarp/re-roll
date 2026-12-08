package com.yonatankarp.reroll.fixtures.d6.yaml

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.kernel.plugin.PluginId
import kotlin.test.Test
import kotlin.test.assertEquals

private fun content(id: String) = requireNotNull(ContentId.parse(id))

// An encounter of d6 is a map of an id and its foes, one or more, each a content id; what else it holds is the
// story's, or passed over.
class EncountersTest {
    @Test
    fun `each flaw of an encounter is told at its place and keys d6 does not read are passed over`() {
        // Given
        val storage = fighting(
            "{ id: 3, foes: x }",
            "{ foes: [] }",
            "{ id: e1, foes: '' }",
            "{ id: e2, foes: 'abc' }",
            "{ id: e3, foes: [bad, 3, 'a:foe/x', ~] }",
            "{ id: e4 }",
            "{ id: e5, foes: ~ }",
            "{ id: e6, foes: { a: 1 } }",
            "{ foes: 3, id: [x] }",
            "{ id: e7, foes: [] }",
            "{ id: e, foes: ['a:foe/x'], extra: 1, zeta: [2] }",
        )
        val expected = inAdventure(
            "encounters.yaml",
            "0.id: Invalid input: expected string, received number",
            "0.foes: Invalid input: expected array, received string",
            "1.id: Invalid input: expected string, received undefined",
            "1.foes: Too small: expected array to have >=1 items",
            "2.foes: Invalid input: expected array, received string",
            "2.foes: Too small: expected string to have >=1 characters",
            "3.foes: Invalid input: expected array, received string",
            "4.foes.0: must look like plugin:kind/name",
            "4.foes.1: Invalid input: expected string, received number",
            "4.foes.3: Invalid input: expected string, received null",
            "5.foes: Invalid input: expected array, received undefined",
            "6.foes: Invalid input: expected array, received null",
            "7.foes: Invalid input: expected array, received object",
            "8.id: Invalid input: expected string, received array",
            "8.foes: Invalid input: expected array, received number",
            "9.foes: Too small: expected array to have >=1 items",
        )

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an encounter names its foes as often and in the order it lists them`() {
        // Given
        val storage = fighting(
            "{ id: e, foes: ['a:foe/y', 'a:foe/x', 'a:foe/y'] }",
            foes = items(A_FOE, "{ id: 'a:foe/y', name: Y, menace: 3 }"),
        )
        val tables = D6Tables()
        val expected = listOf(listOf(content("a:foe/y"), content("a:foe/x"), content("a:foe/y")))

        // When
        d6Adventures(storage, "plugins", tables = tables).open(PluginId.of("a"))
        val actual = tables.adventures.map { it.references }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a foe an encounter names that the run does not hold is told with no file`() {
        // Given
        val storage = fighting("{ id: e, foes: ['a:foe/x', 'a:foe/gone'] }")
        val expected = listOf(Issue("a", null, "unknown reference \"a:foe/gone\""))

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }

    // A scene can name an encounter only by lower case words, so one whose id is written with spaces around it is no
    // encounter a scene can start.
    @Test
    fun `an encounters id is kept as written spaces and all`() {
        // Given
        val storage = fighting("{ id: ' e ', foes: ['a:foe/x'] }")
        val expected = inAdventure("scenes.yaml", "unknown encounter \"e\"")

        // When
        val actual = storage.told()

        // Then
        assertEquals(expected, actual)
    }
}
