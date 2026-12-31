package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.aStorage
import kotlin.test.Test
import kotlin.test.assertEquals

// The token pictures a run draws its monsters with: each art index entry of the run's plugins that names a monster
// gives it the entry's file, under the plugin's assets; in one index the first entry to name a monster keeps it, and of
// two plugins the one that loads last, as an adventure loads after the rules it requires. An index damaged anywhere
// gives no token, and a plugin not in the run gives none.
class TokensTest {
    private fun tokensOf(index: String, write: Storage.() -> Unit = {}): Map<String, String> =
        when (val content = anAdventure(mapOf("assets/index.json" to index), write).read()) {
            is Content.Read -> content.tokens.entries.associate { (monster, picture) -> monster.toString() to picture.path.value }
            is Content.Refused -> error("Refused: ${content.issues}")
        }

    @Test
    fun `each entry naming a monster draws it by its file, the first entry to name it keeping it`() {
        // Given
        val index = """[{"file": "cover.png", "cover": ["a"]},
            {"file": "goblin.webp", "monster": "a:monster/goblin", "face": {"x": 0.5, "y": 0.5, "size": 0.7}},
            {"file": "chief.png", "monster": "a:monster/chief", "subjects": ["chief"]},
            {"file": "other.png", "monster": "a:monster/goblin"}]"""
        val expected = mapOf(
            "a:monster/goblin" to "$A/assets/goblin.webp",
            "a:monster/chief" to "$A/assets/chief.png",
        )

        // When
        val actual = tokensOf(index)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a monster named by no content id, or a file that is no picture, draws nothing`() {
        // Given
        val index = """[{"file": "goblin.png", "monster": "goblin"}, {"file": "chief.txt", "monster": "a:monster/chief"},
            {"file": "../up.png", "monster": "a:monster/up"}, {"file": "ok.png", "monster": "a:monster/ok"}]"""
        val expected = mapOf("a:monster/ok" to "$A/assets/ok.png")

        // When
        val actual = tokensOf(index)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an index damaged in any entry draws no token at all`() {
        // Given
        val index = """[{"file": "goblin.png", "monster": "a:monster/goblin"}, {"file": "chief.png", "monster": 3}]"""
        val expected = emptyMap<String, String>()

        // When
        val actual = tokensOf(index)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a plugin not in the run draws none of its monsters`() {
        // Given
        val index = """[{"file": "goblin.png", "monster": "a:monster/goblin"}]"""
        val expected = mapOf("a:monster/goblin" to "$A/assets/goblin.png")

        // When
        val actual = tokensOf(index) {
            d6Plugin("plugins/adventures/b")
            file("plugins/adventures/b/adventure.yaml", "title: B\nstartScene: start\n")
            file("plugins/adventures/b/scenes.yaml", "- { id: start, text: S }\n")
            file("plugins/adventures/b/assets/index.json", """[{"file": "b.png", "monster": "a:monster/chief"}]""")
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two plugins in the run that draw one monster, the one that loads last draws it`() {
        // Given
        val storage = aStorage {
            plugin("plugins/adventures/b", kind = "adventure", system = "d6")
            file("plugins/adventures/b/adventure.yaml", "title: B\nstartScene: start\n")
            file("plugins/adventures/b/scenes.yaml", "- { id: start, text: S }\n")
            file("plugins/adventures/b/assets/index.json", """[{"file": "b.png", "monster": "a:monster/goblin"}]""")
            d6Plugin(A, requires = listOf("b"))
            file("$A/adventure.yaml", "title: T\nstartScene: start\n")
            file("$A/scenes.yaml", "- { id: start, text: S }\n")
            file("$A/assets/index.json", """[{"file": "a.png", "monster": "a:monster/goblin"}]""")
        }
        val expected = mapOf("a:monster/goblin" to "$A/assets/a.png")

        // When
        val actual = when (val content = storage.read()) {
            is Content.Read -> content.tokens.entries.associate { (monster, picture) -> monster.toString() to picture.path.value }
            is Content.Refused -> error("Refused: ${content.issues}")
        }

        // Then
        assertEquals(expected, actual)
    }
}
