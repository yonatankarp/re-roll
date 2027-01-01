package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.yaml.content.Content
import com.yonatankarp.reroll.yaml.plugin.Storage
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FOES = "- { id: a:foe/ghost, name: Ghost, menace: 1 }\n- { id: a:foe/wolf, name: Wolf, menace: 1 }\n"
private const val NPCS = "- { id: ada, name: Ada, pronouns: p, motive: m, statsId: a:foe/ghost }\n" +
    "- { id: bo, name: Bo, pronouns: p, motive: m, statsId: a:foe/wolf }\n- { id: cy, name: Cy, pronouns: p, motive: m }\n"

// The picture a run shows each person by: the one an art index names them in (`people`), a plugin's own index before
// the books' indexes; else, for an npc whose stats are a monster's, that monster's token; else none. The books' indexes
// under the plugins' roots draw monsters too, where no plugin of the run does.
class PortraitsTest {
    private fun read(index: String? = null, write: Storage.() -> Unit = {}): Content.Read<*, *, *, *, *> {
        val files = mapOf("foes/a.yaml" to FOES, "npcs.yaml" to NPCS) + (index?.let { mapOf("assets/index.json" to it) } ?: emptyMap())
        return when (val content = anAdventure(files, write).read()) {
            is Content.Read -> content
            is Content.Refused -> error("Refused: ${content.issues}")
        }
    }

    private fun Content.Read<*, *, *, *, *>.portraitsByName() = portraits.entries.associate { (person, picture) -> "$person" to picture.path.value }

    @Test
    fun `a person named in an index's people is shown by that picture, over their monster's token`() {
        // Given
        val index = """[{"file": "ghost.webp", "monster": "a:foe/ghost"},
            {"file": "ada.webp", "kind": "portrait", "people": ["a:npc/ada", "a:pregen/hero"]}]"""
        val expected = mapOf("a:npc/ada" to "$A/assets/ada.webp", "a:pregen/hero" to "$A/assets/ada.webp")

        // When
        val actual = read(index).portraitsByName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an npc no index names is shown by the token of the monster its stats are, and one with no token by none`() {
        // Given
        val index = """[{"file": "ghost.webp", "monster": "a:foe/ghost"}]"""
        val expected = mapOf("a:npc/ada" to "$A/assets/ghost.webp")

        // When
        val actual = read(index).portraitsByName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an npc listed as borrowing no picture is shown by none of their monster's, while another still is`() {
        // Given
        val index = """[{"file": "ghost.webp", "monster": "a:foe/ghost"}, {"file": "wolf.webp", "monster": "a:foe/wolf"},
            {"noBorrowedPicture": ["a:npc/ada"]}]"""
        val expected = mapOf("a:npc/bo" to "$A/assets/wolf.webp")

        // When
        val actual = read(index).portraitsByName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an npc listed as borrowing no picture is still shown by the one an index names them in`() {
        // Given
        val index = """[{"noBorrowedPicture": ["a:npc/ada"]}, {"file": "ghost.webp", "monster": "a:foe/ghost"}, {"file": "ada.webp", "people": ["a:npc/ada"]}]"""
        val expected = mapOf("a:npc/ada" to "$A/assets/ada.webp")

        // When
        val actual = read(index).portraitsByName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's index cannot keep an adventure's npc from their monster's picture`() {
        // Given
        val book = """[{"file": "ghost.webp", "monster": "a:foe/ghost"}, {"noBorrowedPicture": ["a:npc/ada"]}]"""
        val expected = mapOf("a:npc/ada" to "plugins/assets/tome/ghost.webp")

        // When
        val actual = read { file("plugins/assets/tome/index.json", book) }.portraitsByName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an adventure the played one requires cannot list who borrows no picture in it`() {
        // Given
        val prequel = """[{"noBorrowedPicture": ["a:npc/ada", "bridge:ghost-1"]}]"""
        val expected = mapOf("a:npc/ada" to "$A/assets/ghost.webp") to emptySet<String>()

        // When
        val content = read("""[{"file": "ghost.webp", "monster": "a:foe/ghost"}]""") {
            d6Plugin(A, requires = listOf("b"))
            d6Plugin("plugins/adventures/b")
            file("plugins/adventures/b/adventure.yaml", "title: T\nstartScene: start\n")
            file("plugins/adventures/b/scenes.yaml", "- { id: start, text: S }\n")
            file("plugins/adventures/b/assets/index.json", prequel)
        }
        val actual = content.portraitsByName() to content.borrowingNone

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no art at all nobody has a portrait`() {
        // Given
        val expected = emptyMap<String, String>()

        // When
        val actual = read().portraitsByName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's index under the plugins' root draws people and monsters no plugin draws, a plugin's own winning`() {
        // Given
        val index = """[{"file": "own.webp", "people": ["a:npc/ada"]}]"""
        val book = """[{"file": "bo.webp", "people": ["a:npc/bo", "a:npc/ada"]}, {"file": "wolf.webp", "monster": "a:foe/wolf"},
            {"file": "ghost.webp", "monster": "a:foe/ghost"}]"""
        val expected = mapOf(
            "people" to mapOf("a:npc/ada" to "$A/assets/own.webp", "a:npc/bo" to "plugins/assets/tome/bo.webp"),
            "tokens" to mapOf("a:foe/wolf" to "plugins/assets/tome/wolf.webp", "a:foe/ghost" to "plugins/assets/tome/ghost.webp"),
        )

        // When
        val content = read(index) { file("plugins/assets/tome/index.json", book) }
        val actual = mapOf(
            "people" to content.portraitsByName(),
            "tokens" to content.tokens.entries.associate { (monster, picture) -> "$monster" to picture.path.value },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a book's index damaged anywhere shows nobody by it`() {
        // Given
        val book = """[{"file": "bo.webp", "people": ["a:npc/bo"]}, {"file": "x.webp", "people": "a:npc/ada"}]"""
        val expected = emptyMap<String, String>()

        // When
        val actual = read { file("plugins/assets/tome/index.json", book) }.portraitsByName()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an entry that is a portrait and names a monster draws the monster's token as well as the people`() {
        // Given
        val index = """[{"file": "wolf.webp", "kind": "portrait", "monster": "a:foe/wolf", "people": ["a:npc/cy"]}]"""
        val expected = mapOf(
            "tokens" to mapOf("a:foe/wolf" to "$A/assets/wolf.webp"),
            "people" to mapOf("a:npc/bo" to "$A/assets/wolf.webp", "a:npc/cy" to "$A/assets/wolf.webp"),
        )

        // When
        val content = read(index)
        val actual = mapOf(
            "tokens" to content.tokens.entries.associate { (monster, picture) -> "$monster" to picture.path.value },
            "people" to content.portraitsByName(),
        )

        // Then
        assertEquals(expected, actual)
    }
}
