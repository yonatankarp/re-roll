package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// What reading a plugin's content finds is told file by file, among the entries the library would not declare, and
// what the library finds past declaring follows, each in the file of the entry it names.
class ContentFindingsTest {
    @Test
    fun `what reading a file finds is told among the entries the library would not declare`() {
        // Given
        val storage = aStorage {
            coinsPlugin("plugins/rules/p")
            coinsPlugin("plugins/adventures/tale", requires = listOf("p"))
            file(
                "plugins/rules/p/cards/a.yaml",
                "- { id: p:card/one, name: one }\n- { id: p:token/w, name: w }\n- { name: 3 }\n" +
                    "- { id: p:card/one, name: again }\n- { id: q:card/v, name: v }\n- { id: p:card/two, name: two }\n",
            )
            file("plugins/rules/p/cards/b.json", "[]")
            file("plugins/rules/p/cards/c.yaml", "a: 1\n")
            file("plugins/rules/p/cards/d.yaml", "- [ :\n")
            file("plugins/rules/p/cards/f.yaml", "- { id: p:card/two, name: two again }\n")
            file("plugins/rules/p/notes/e.yaml", "- { id: p:card/three, name: three }\n")
            story("plugins/adventures/tale")
            file("plugins/adventures/tale/cards/a.yaml", "- { id: tale:card/one, name: tale one, extra: 1 }\n")
            file("plugins/adventures/tale/hands/a.yaml", "[]\n")
        }
        val expected = listOf(
            issue("p", "plugins/rules/p/cards/a.yaml", "id \"p:token/w\" must start with \"p:card/\""),
            issue("p", "plugins/rules/p/cards/a.yaml", "2.id: Invalid input: expected string, received undefined"),
            issue("p", "plugins/rules/p/cards/a.yaml", "2.name: Invalid input: expected string, received number"),
            issue("p", "plugins/rules/p/cards/a.yaml", "duplicate id \"p:card/one\""),
            issue("p", "plugins/rules/p/cards/a.yaml", "id \"q:card/v\" must start with \"p:card/\""),
            issue("p", "plugins/rules/p/cards/b.json", "content files must be .yaml"),
            issue("p", "plugins/rules/p/cards/c.yaml", "must be a list"),
            issue("p", "plugins/rules/p/cards/d.yaml", "cannot read"),
            issue("p", "plugins/rules/p/cards/f.yaml", "duplicate id \"p:card/two\""),
            issue("p", "plugins/rules/p/notes/e.yaml", "unknown content folder \"notes\" for system coins"),
            issue("tale", "plugins/adventures/tale/cards/a.yaml", "0: Unrecognized key: \"extra\""),
            issue("tale", "plugins/adventures/tale/hands/a.yaml", "unknown content folder \"hands\" for system coins"),
        )

        // When
        val actual = storage.content("tale").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item that does not fit is told each thing wrong at its place in the file`() {
        // Given
        val storage = aStorage {
            coinsPlugin("plugins/rules/p")
            file(
                "plugins/rules/p/cards/a.yaml",
                "- text\n- { id: p:card/a, name: a }\n" +
                    "- { id: 4, name: [b], links: [p:card/a, nope, 3], other: 1, more: 2 }\n" +
                    "- { name: c, replaces: bad }\n- ~\n- { id: p:card/d, name: d, links: x }\n",
            )
        }
        val expected = listOf(
            issue("p", "plugins/rules/p/cards/a.yaml", "0: Invalid input: expected object, received string"),
            issue("p", "plugins/rules/p/cards/a.yaml", "2.id: Invalid input: expected string, received number"),
            issue("p", "plugins/rules/p/cards/a.yaml", "2.name: Invalid input: expected string, received array"),
            issue("p", "plugins/rules/p/cards/a.yaml", "2.links.1: must look like plugin:kind/name"),
            issue("p", "plugins/rules/p/cards/a.yaml", "2.links.2: Invalid input: expected string, received number"),
            issue("p", "plugins/rules/p/cards/a.yaml", "2: Unrecognized keys: \"other\", \"more\""),
            issue("p", "plugins/rules/p/cards/a.yaml", "3.id: Invalid input: expected string, received undefined"),
            issue("p", "plugins/rules/p/cards/a.yaml", "3.replaces: must look like plugin:kind/name"),
            issue("p", "plugins/rules/p/cards/a.yaml", "4: Invalid input: expected object, received null"),
            issue("p", "plugins/rules/p/cards/a.yaml", "5.links: Invalid input: expected array, received string"),
        )

        // When
        val actual = storage.content("p").issues()

        // Then
        assertEquals(expected, actual)
    }

    // base declares over's card r, and side does too, besides over's own two: over's first is the card the library
    // reads, so what it finds of that card is told in over's file. tale's c1 and c2 replace each other in a ring,
    // which c3, in a file of its own, leads into.
    @Test
    fun `what the library finds is told in the file of the entry it names`() {
        // Given
        val storage = aStorage {
            coinsPlugin("plugins/rules/base")
            coinsPlugin("plugins/rules/side")
            coinsPlugin("plugins/rules/over", requires = listOf("base"))
            coinsPlugin("plugins/adventures/tale", requires = listOf("over", "side"))
            file(
                "plugins/rules/base/cards/a.yaml",
                "- { id: base:card/x, name: base x }\n- { id: base:card/y, name: base y }\n" +
                    "- { id: over:card/r, name: base r }\n",
            )
            file("plugins/rules/base/tokens/a.yaml", "- { id: base:token/t, name: base t }\n")
            file(
                "plugins/rules/side/cards/a.yaml",
                "- { id: side:card/s, name: side s }\n- { id: over:card/r, name: side r }\n",
            )
            file(
                "plugins/rules/over/cards/a.yaml",
                "- { id: over:card/zu, replaces: base:card/none, name: u }\n" +
                    "- { id: over:card/v, replaces: side:card/s, name: v }\n",
            )
            file(
                "plugins/rules/over/cards/b.yaml",
                "- { id: over:card/w, replaces: base:token/t, name: w }\n" +
                    "- { id: over:card/x, replaces: base:card/x, name: x }\n",
            )
            file(
                "plugins/rules/over/cards/c.yaml",
                "- { id: over:card/y, replaces: base:card/x, name: y }\n" +
                    "- { id: over:card/r, name: over r, links: [base:card/gone, side:card/s, base:card/y] }\n",
            )
            file(
                "plugins/rules/over/cards/d.yaml",
                "- { id: over:card/r, name: over r again, links: [base:card/gone] }\n",
            )
            story("plugins/adventures/tale")
            file(
                "plugins/adventures/tale/cards/a.yaml",
                "- { id: tale:card/c1, replaces: tale:card/c2, name: c1 }\n" +
                    "- { id: tale:card/c2, replaces: tale:card/c1, name: c2 }\n",
            )
            file(
                "plugins/adventures/tale/cards/b.yaml",
                "- { id: tale:card/c3, replaces: tale:card/c1, name: c3, links: [tale:card/c2] }\n",
            )
        }
        val expected = listOf(
            issue("base", "plugins/rules/base/cards/a.yaml", "id \"over:card/r\" must start with \"base:card/\""),
            issue("over", "plugins/rules/over/cards/d.yaml", "duplicate id \"over:card/r\""),
            issue("side", "plugins/rules/side/cards/a.yaml", "id \"over:card/r\" must start with \"side:card/\""),
            issue("over", "plugins/rules/over/cards/a.yaml", "over:card/zu: replaces unknown entry \"base:card/none\""),
            issue(
                "over",
                "plugins/rules/over/cards/a.yaml",
                "over:card/v: replaces \"side:card/s\" without requiring its plugin",
            ),
            issue("over", "plugins/rules/over/cards/b.yaml", "over:card/w: replaces a different kind"),
            issue(
                "over",
                "plugins/rules/over/cards/c.yaml",
                "over:card/y: \"base:card/x\" is already replaced by \"over:card/x\"",
            ),
            issue(
                "tale",
                "plugins/adventures/tale/cards/b.yaml",
                "tale:card/c3: \"tale:card/c1\" is already replaced by \"tale:card/c2\"",
            ),
            issue("over", "plugins/rules/over/cards/c.yaml", "unknown reference \"base:card/gone\""),
            issue("over", "plugins/rules/over/cards/c.yaml", "reference \"side:card/s\" needs its plugin in requires"),
            issue("tale", "plugins/adventures/tale/cards/b.yaml", "replacement cycle through \"tale:card/c3\""),
            issue("tale", "plugins/adventures/tale/cards/b.yaml", "replacement cycle through \"tale:card/c2\""),
        )

        // When
        val actual = storage.content("tale").issues()

        // Then
        assertEquals(expected, actual)
    }

    // p's second card replaces itself, and its first and third replace each other, in files of their own. Nothing
    // leads into either ring.
    @Test
    fun `each entry of a ring nothing leads into is told in its own file`() {
        // Given
        val storage = aStorage {
            coinsPlugin("plugins/rules/p")
            file(
                "plugins/rules/p/cards/a.yaml",
                "- { id: p:card/one, replaces: p:card/three, name: one }\n" +
                    "- { id: p:card/two, replaces: p:card/two, name: two }\n",
            )
            file("plugins/rules/p/cards/b.yaml", "- { id: p:card/three, replaces: p:card/one, name: three }\n")
        }
        val expected = listOf(
            issue("p", "plugins/rules/p/cards/a.yaml", "replacement cycle through \"p:card/one\""),
            issue("p", "plugins/rules/p/cards/a.yaml", "replacement cycle through \"p:card/two\""),
            issue("p", "plugins/rules/p/cards/b.yaml", "replacement cycle through \"p:card/three\""),
        )

        // When
        val actual = storage.content("p").issues()

        // Then
        assertEquals(expected, actual)
    }
}
