package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// A plugin's files are read in the order the scan lists them, by path, so cards/a-b.yaml comes before cards/a.yaml,
// and each file's items in the order written. Of two declarations of an id the first read is the one that counts.
class ContentOrderTest {
    private fun aPluginDeclaringCardsTwice() = aStorage {
        coinsPlugin("plugins/rules/p")
        file("plugins/rules/p/cards/b.yaml", "- { id: p:card/x, name: b x }\n- { id: p:card/y, name: b y }\n")
        file("plugins/rules/p/cards/a-b.yaml", "- { id: p:card/x, name: a-b x }\n")
        file("plugins/rules/p/cards/a.yaml", "- { id: p:card/y, name: a y }\n- { id: p:card/x, name: a x }\n")
        file("plugins/rules/p/tokens/a.yaml", "- { id: p:token/x, name: token x }\n")
    }

    @Test
    fun `entries are read in the order their files are listed and their items written`() {
        // Given
        val storage = aPluginDeclaringCardsTwice()
        val expected = listOf(
            issue("p", "plugins/rules/p/cards/a.yaml", "duplicate id \"p:card/x\""),
            issue("p", "plugins/rules/p/cards/b.yaml", "duplicate id \"p:card/x\""),
            issue("p", "plugins/rules/p/cards/b.yaml", "duplicate id \"p:card/y\""),
        )

        // When
        val actual = storage.content("p").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the system is handed each item of the files it reads once and in order`() {
        // Given
        val storage = aPluginDeclaringCardsTwice()
        val files = CardFiles()
        val expected = listOf("cards a-b x", "cards a y", "cards a x", "cards b x", "cards b y", "tokens token x")

        // When
        storage.content("p", files)
        val actual = files.handed

        // Then
        assertEquals(expected, actual)
    }

    // The adventure tale requires zed and amber, which load by id; left is installed and not part of the run.
    @Test
    fun `plugins are read in the order they load and one outside the run is not read`() {
        // Given
        val storage = aStorage {
            coinsPlugin("plugins/rules/zed")
            coinsPlugin("plugins/rules/amber")
            coinsPlugin("plugins/rules/left")
            coinsPlugin("plugins/adventures/tale", requires = listOf("zed", "amber"))
            story("plugins/adventures/tale")
            for (plugin in listOf("rules/zed", "rules/amber", "rules/left", "adventures/tale")) {
                file("plugins/$plugin/cards/a.yaml", "{}\n")
            }
        }
        val expected = listOf(
            issue("amber", "plugins/rules/amber/cards/a.yaml", "must be a list"),
            issue("zed", "plugins/rules/zed/cards/a.yaml", "must be a list"),
            issue("tale", "plugins/adventures/tale/cards/a.yaml", "must be a list"),
        )

        // When
        val actual = storage.content("tale").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a run whose content reads well plays every entry of every plugin`() {
        // Given
        val storage = aStorage {
            coinsPlugin("plugins/rules/base")
            coinsPlugin("plugins/rules/over", requires = listOf("base"))
            file(
                "plugins/rules/base/cards/all.yaml",
                "- { id: base:card/x, name: base x, links: [base:token/t] }\n- { id: base:card/y, name: base y }\n",
            )
            file("plugins/rules/base/tokens/all.yaml", "- { id: base:token/t, name: base t }\n")
            file(
                "plugins/rules/over/cards/all.yaml",
                "- { id: over:card/x, replaces: base:card/x, name: over x, links: [base:card/y] }\n" +
                    "- { id: over:card/z, name: over z }\n",
            )
        }
        val expected = mapOf(
            "base:card/x" to "over x",
            "base:card/y" to "base y",
            "base:token/t" to "base t",
            "over:card/x" to "over x",
            "over:card/z" to "over z",
            "base:card/none" to null,
        )

        // When
        val actual = storage.content("over").plays(expected.keys.toList())

        // Then
        assertEquals(expected, actual)
    }
}
