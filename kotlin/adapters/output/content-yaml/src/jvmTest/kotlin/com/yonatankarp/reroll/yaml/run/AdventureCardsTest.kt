package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.application.port.input.content.AdventureCard
import com.yonatankarp.reroll.application.port.input.content.PicturePath
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.yaml.plugin.Storage
import com.yonatankarp.reroll.yaml.plugin.aStorage
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

private val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

// Each adventure's card, as the menu lists them: its title, blurb and levels from its adventure.yaml, read only so far
// as the menu needs, and its cover from the art indexes.
class AdventureCardsTest {
    @Test
    fun `the shipped adventures are carded with their titles blurbs and covers and no levels`() {
        // Given
        val expected = listOf(
            AdventureCard(
                PluginId.of("goblin-ambush"), "Ambush on the Old Road",
                "Something is wrong on the old road through the pines. A short first adventure, with a fight, for a new character.",
                null, PicturePath.of("plugins/adventures/goblin-ambush/assets/cover.webp"),
            ),
            AdventureCard(
                PluginId.of("haunted-house"), "The House on Mere Lane",
                "The house on Mere Lane has a caretaker, a cellar door and footsteps where there should be none. A short tale of dread and secrets.",
                null, PicturePath.of("plugins/adventures/haunted-house/assets/cover.webp"),
            ),
        )

        // When
        val actual = Storage(repository).source("plugins").adventures()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the d6 packs are carded by their titles alone`() {
        // Given
        val expected = listOf(
            AdventureCard(PluginId.of("goblin-ambush"), "Ambush on the Old Road", null, null, null),
            AdventureCard(PluginId.of("haunted-house"), "The House on Mere Lane", null, null, null),
        )

        // When
        val actual = Storage(repository).source("tests/fixtures").adventures()

        // Then
        assertEquals(expected, actual)
    }

    // What the menu reads of adventure.yaml: a title of text, and a blurb and levels of text where it has them; any
    // other key, or none, is not asked after. Anything else, or no file at all, gives a card of the id alone.
    @Test
    fun `a card takes its words from adventure yaml when it reads as the menu reads it and is the id otherwise`() {
        // Given
        val files = listOf(
            "stray" to "title: Stray Keys\nblurb: B\nx: 1\n",
            "nofile" to null,
            "broken" to "title: [\n",
            "numbered" to "title: 3\nstartScene: s\n",
            "levelled" to "title: Levelled\nlevels: 3\n",
            "ranged" to "title: Ranged\nlevels: 1-3\nblurb: A blurb.\n",
            "nulls" to "title: Nulls\nblurb: ~\n",
            "listed" to "- title: Listed\n",
            "empty" to "",
        )
        val storage = aStorage { files.forEach { (id, info) -> anAdventure(id, info) } }
        val expected = listOf(
            Triple("Stray Keys", "B", null),
            Triple("nofile", null, null),
            Triple("broken", null, null),
            Triple("numbered", null, null),
            Triple("levelled", null, null),
            Triple("Ranged", "A blurb.", "1-3"),
            Triple("nulls", null, null),
            Triple("listed", null, null),
            Triple("empty", null, null),
        )

        // When
        val cards = storage.source("p").adventures().associateBy { it.id.value }
        val actual = files.map { (id) -> cards.getValue(id).let { Triple(it.title, it.blurb, it.levels) } }

        // Then
        assertEquals(expected, actual)
    }

    // The old menu shows a blank title as a card with no name; a card here always has one, so it is the id.
    @Test
    fun `a blank title is the id and a blank blurb or levels are none`() {
        // Given
        val storage = aStorage { anAdventure("blank", "title: ''\nblurb: ' '\nlevels: ''\n") }
        val expected = listOf(Triple("blank", null, null))

        // When
        val actual = storage.source("p").adventures().map { Triple(it.title, it.blurb, it.levels) }

        // Then
        assertEquals(expected, actual)
    }

    // Every plugin's index is read in the order the scan met them, rules before adventures, and the first picture
    // named as an adventure's cover keeps it. Only a picture with a bare name is a cover, and an index with an entry
    // that is not an index's entry gives none.
    @Test
    fun `each adventures cover is the first picture an art index names as its cover`() {
        // Given
        val storage = aStorage {
            anAdventure("first", "title: First\n")
            file(
                "p/adventures/first/assets/index.json",
                """[{"file": "own.webp", "cover": ["first"]}, {"file": "notes.txt", "cover": ["second"]},""" +
                    """ {"file": "sub/dir.png", "cover": ["third"]}, {"file": "back\\slash.png", "cover": ["fourth"]}]""",
            )
            anAdventure("second", "title: Second\n")
            file("p/adventures/second/assets/index.json", """[{"file": "Second.JPG", "cover": ["second", "first"]}]""")
            anAdventure("third", "title: Third\n")
            file(
                "p/adventures/third/assets/index.json",
                """[{"file": "third.png", "cover": ["third"]}, {"file": "bad.png", "monster": 3}]""",
            )
            anAdventure("fourth", "title: Fourth\n")
            file("p/adventures/fourth/assets/index.json", """[{ "file": "x.png", cover: [""")
            anAdventure("fifth", "title: Fifth\n")
            plugin("p/rules/lore")
            file(
                "p/rules/lore/assets/index.json",
                """[{"file": "lore.gif", "cover": ["fifth", "first"]},""" +
                    """ {"file": "face.png", "face": {"x": 0.5, "y": 0.5, "size": 1}, "cover": ["fourth"]}]""",
            )
        }
        val expected = mapOf(
            "fifth" to "p/rules/lore/assets/lore.gif",
            "first" to "p/rules/lore/assets/lore.gif",
            "fourth" to "p/rules/lore/assets/face.png",
            "second" to "p/adventures/second/assets/Second.JPG",
            "third" to null,
        )

        // When
        val actual = storage.source("p").adventures().associate { it.id.value to it.cover?.value }

        // Then
        assertEquals(expected, actual)
    }

    private fun Storage.anAdventure(id: String, info: String?) {
        plugin("p/adventures/$id", kind = "adventure")
        if (info != null) file("p/adventures/$id/adventure.yaml", info)
    }
}
