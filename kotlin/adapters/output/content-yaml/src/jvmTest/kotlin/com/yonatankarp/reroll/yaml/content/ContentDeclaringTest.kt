package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// An entry the library will not read is told in the file it was read from: the second and each later declaration of
// an id, and an id that is not of its plugin and the kind of its folder.
class ContentDeclaringTest {
    @Test
    fun `each later declaration of an id is told in its own file`() {
        // Given
        val storage = aStorage {
            coinsPlugin("plugins/rules/p")
            file(
                "plugins/rules/p/cards/a.yaml",
                "- { id: p:card/x, name: a1 }\n- { id: p:card/y, name: a2 }\n- { id: p:card/x, name: a3 }\n",
            )
            file("plugins/rules/p/cards/b.yaml", "- { id: p:card/y, name: b1 }\n- { id: p:card/x, name: b2 }\n")
        }
        val expected = listOf(
            issue("p", "plugins/rules/p/cards/a.yaml", "duplicate id \"p:card/x\""),
            issue("p", "plugins/rules/p/cards/b.yaml", "duplicate id \"p:card/y\""),
            issue("p", "plugins/rules/p/cards/b.yaml", "duplicate id \"p:card/x\""),
        )

        // When
        val actual = storage.content("p").issues()

        // Then
        assertEquals(expected, actual)
    }

    // The card x is in tokens/ first, then of the wrong shape, then read, then declared again: only the last is told
    // as a duplicate, since the first two were never declared.
    @Test
    fun `an entry refused for its kind or its shape declares nothing`() {
        // Given
        val storage = aStorage {
            coinsPlugin("plugins/rules/p")
            file("plugins/rules/p/tokens/a.yaml", "- { id: p:card/x, name: t }\n")
            file("plugins/rules/p/cards/b.yaml", "- { id: p:card/x, name: 5 }\n")
            file("plugins/rules/p/cards/c.yaml", "- { id: p:card/x, name: c }\n")
            file("plugins/rules/p/cards/d.yaml", "- { id: p:card/x, name: d }\n")
        }
        val expected = listOf(
            issue("p", "plugins/rules/p/cards/b.yaml", "0.name: Invalid input: expected string, received number"),
            issue("p", "plugins/rules/p/cards/d.yaml", "duplicate id \"p:card/x\""),
            issue("p", "plugins/rules/p/tokens/a.yaml", "id \"p:card/x\" must start with \"p:token/\""),
        )

        // When
        val actual = storage.content("p").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an id of another plugin or of another kind than its folder is told where it is read`() {
        // Given
        val storage = aStorage {
            coinsPlugin("plugins/rules/p")
            coinsPlugin("plugins/rules/q")
            file("plugins/rules/p/cards/a.yaml", "- { id: q:card/z, name: a z }\n")
            file("plugins/rules/p/cards/b.yaml", "- { id: p:card/ok, name: b ok }\n- { id: q:token/z, name: b qz }\n")
            file("plugins/rules/p/cards/c.yaml", "- { id: q:card/z, name: c z }\n- { id: p:token/w, name: c w }\n")
            file("plugins/rules/p/tokens/d.yaml", "- { id: p:token/w, name: d w }\n- { id: q:card/z, name: d z }\n")
        }
        val expected = listOf(
            issue("p", "plugins/rules/p/cards/a.yaml", "id \"q:card/z\" must start with \"p:card/\""),
            issue("p", "plugins/rules/p/cards/b.yaml", "id \"q:token/z\" must start with \"p:card/\""),
            issue("p", "plugins/rules/p/cards/c.yaml", "id \"q:card/z\" must start with \"p:card/\""),
            issue("p", "plugins/rules/p/cards/c.yaml", "id \"p:token/w\" must start with \"p:card/\""),
            issue("p", "plugins/rules/p/tokens/d.yaml", "id \"q:card/z\" must start with \"p:token/\""),
        )

        // When
        val actual = storage.content("p").issues()

        // Then
        assertEquals(expected, actual)
    }
}
