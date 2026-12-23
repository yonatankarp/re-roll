package com.yonatankarp.reroll.yaml.content

import com.yonatankarp.reroll.kernel.content.Issue
import com.yonatankarp.reroll.yaml.plugin.aStorage
import com.yonatankarp.reroll.yaml.plugin.outside
import kotlin.test.Test
import kotlin.test.assertEquals

// Every way a file of a plugin's content is read or refused: its folder, its type, whether it can be read, and
// whether it is a list. A symlink the scan has told is read all the same when it leads inside the storage.
class ContentFilesTest {
    private fun aPluginOfEveryFile() = aStorage {
        coinsPlugin("plugins/rules/p")
        file("plugins/rules/p/cards/empty.yaml", "")
        file("plugins/rules/p/cards/comment.yaml", "# nothing\n")
        file("plugins/rules/p/cards/tilde.yaml", "~\n")
        file("plugins/rules/p/cards/map.yaml", "{}\n")
        file("plugins/rules/p/cards/none.yaml", "[]\n")
        file("plugins/rules/p/cards/text.yaml", "cards\n")
        file("plugins/rules/p/cards/upper.YAML", "- { id: p:card/upper, name: upper }\n")
        file("plugins/rules/p/cards/short.yml", "[]\n")
        file("plugins/rules/p/cards/data.json", "[]\n")
        file("plugins/rules/p/cards/notes.md", "x\n")
        file("plugins/rules/p/cards/deep/down.yaml", "- { id: p:card/deep, name: deep }\n")
        file("plugins/rules/p/cards/twice.yaml", "- { id: p:card/t, name: t, name: u }\n")
        file("plugins/rules/p/cards/target.yaml", "- { id: p:card/near, name: near }\n")
        file("plugins/rules/p/assets/art.png")
        file("plugins/rules/p/narration/index.json", "{}")
        link("plugins/rules/p/cards/near.yaml", "target.yaml")
        link("plugins/rules/p/cards/far.yaml", outside.toString())
        link("plugins/rules/p/cards/gone.yaml", "missing.yaml")
    }

    @Test
    fun `every content file that cannot be read for entries is told`() {
        // Given
        val storage = aPluginOfEveryFile()
        val expected = listOf(
            issue("p", "plugins/rules/p/assets/art.png", "unknown content folder \"assets\" for system coins"),
            issue("p", "plugins/rules/p/cards/comment.yaml", "must be a list"),
            issue("p", "plugins/rules/p/cards/data.json", "content files must be .yaml"),
            issue("p", "plugins/rules/p/cards/empty.yaml", "must be a list"),
            issue(
                "p",
                "plugins/rules/p/cards/far.yaml",
                "cannot read: path escapes storage root: plugins/rules/p/cards/far.yaml",
            ),
            issue("p", "plugins/rules/p/cards/map.yaml", "must be a list"),
            issue("p", "plugins/rules/p/cards/notes.md", "content files must be .yaml"),
            issue("p", "plugins/rules/p/cards/short.yml", "content files must be .yaml"),
            issue("p", "plugins/rules/p/cards/target.yaml", "duplicate id \"p:card/near\""),
            issue("p", "plugins/rules/p/cards/text.yaml", "must be a list"),
            issue("p", "plugins/rules/p/cards/tilde.yaml", "must be a list"),
            issue("p", "plugins/rules/p/cards/twice.yaml", "cannot read"),
            issue("p", "plugins/rules/p/narration/index.json", "unknown content folder \"narration\" for system coins"),
        )

        // When
        val actual = storage.content("p").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a rules plugin's book library is not read for entries`() {
        // Given
        val storage = aStorage {
            coinsPlugin("plugins/rules/p")
            file("plugins/rules/p/cards/a.yaml", "- { id: p:card/a, name: a }\n")
            file("plugins/rules/p/library/index.json", "{}")
            file("plugins/rules/p/library/0001-a.md", "### A\n")
        }
        val expected = emptyList<Issue>()

        // When
        val actual = storage.content("p").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure's library is a folder of no content kind`() {
        // Given
        val storage = aStorage {
            coinsPlugin("plugins/rules/p")
            coinsPlugin("plugins/adventures/tale", requires = listOf("p"))
            story("plugins/adventures/tale")
            file("plugins/adventures/tale/library/index.json", "{}")
        }
        val expected = listOf(issue("tale", "plugins/adventures/tale/library/index.json", "unknown content folder \"library\" for system coins"))

        // When
        val actual = storage.content("tale").issues()

        // Then
        assertEquals(expected, actual)
    }

    // An empty list, a file in a folder inside cards/, one whose type is .YAML, and one through a symlink are read.
    @Test
    fun `the system is handed only the items of files read for entries`() {
        // Given
        val storage = aPluginOfEveryFile()
        val files = CardFiles()
        val expected = listOf("cards deep", "cards near", "cards near", "cards upper")

        // When
        storage.content("p", files)
        val actual = files.handed

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventures pictures and clips are not its content`() {
        // Given
        val storage = aStorage {
            coinsPlugin("plugins/rules/p")
            coinsPlugin("plugins/adventures/tale", requires = listOf("p"))
            story("plugins/adventures/tale")
            file("plugins/adventures/tale/assets/art.png")
            file("plugins/adventures/tale/assets/index.json", "{}")
            file("plugins/adventures/tale/assets/cards.yaml", "{}")
            file("plugins/adventures/tale/narration/index.json", "{}")
            file("plugins/adventures/tale/narration/start.mp3")
            file("plugins/adventures/tale/narration/clips.yaml", "{}")
            file("plugins/adventures/tale/cards/a.yaml", "- { id: tale:card/a, name: tale a }\n")
        }
        val expected = mapOf("tale:card/a" to "tale a")

        // When
        val actual = storage.content("tale").plays(expected.keys.toList())

        // Then
        assertEquals(expected, actual)
    }

    // World lore is not played yet, so a folder named for one of its kinds is of no kind of the system's.
    @Test
    fun `a folder of world lore is no content folder`() {
        // Given
        val storage = aStorage {
            coinsPlugin("plugins/rules/p")
            file("plugins/rules/p/places/a.yaml", "[]\n")
            file("plugins/rules/p/rulings/a.yaml", "[]\n")
        }
        val expected = listOf(
            issue("p", "plugins/rules/p/places/a.yaml", "unknown content folder \"places\" for system coins"),
            issue("p", "plugins/rules/p/rulings/a.yaml", "unknown content folder \"rulings\" for system coins"),
        )

        // When
        val actual = storage.content("p").issues()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a folder is of a content kind only by its name as written`() {
        // Given
        val storage = aStorage {
            coinsPlugin("plugins/rules/p")
            file("plugins/rules/p/Cards/a.yaml", "- { id: p:card/a, name: a }\n")
        }
        val expected = listOf(issue("p", "plugins/rules/p/Cards/a.yaml", "unknown content folder \"Cards\" for system coins"))

        // When
        val actual = storage.content("p").issues()

        // Then
        assertEquals(expected, actual)
    }
}
