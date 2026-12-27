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
            "0.id: expected text, found a number",
            "0.foes: expected a list, found text",
            "1.id: missing, expected text",
            "1.foes: must list at least 1 item",
            "2.foes: expected a list, found text",
            "2.foes: must be at least 1 character long",
            "3.foes: expected a list, found text",
            "4.foes.0: must look like plugin:kind/name",
            "4.foes.1: expected text, found a number",
            "4.foes.3: expected text, found null",
            "5.foes: missing, expected a list",
            "6.foes: expected a list, found null",
            "7.foes: expected a list, found a map",
            "8.id: expected text, found a list",
            "8.foes: expected a list, found a number",
            "9.foes: must list at least 1 item",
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
