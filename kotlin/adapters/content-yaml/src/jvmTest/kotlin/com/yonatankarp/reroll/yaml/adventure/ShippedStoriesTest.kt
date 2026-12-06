package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.FileText
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.YamlDocument
import com.yonatankarp.reroll.yaml.plugin.fileText
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals

private val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

/** An encounter of another rule system, known only by its place. */
private class Elsewhere(override val id: Encounter.Id) : Encounter {
    override val references: List<ContentId> get() = emptyList()
}

// The adventures the game ships are written for the D&D rule system, which these tests do not read; the story's own
// parts of them read whole.
class ShippedStoriesTest {
    private fun drafted(adventure: String): StoryDrafts<Elsewhere> {
        val documents = StoryFile.entries.mapNotNull { file ->
            when (val text = fileText(repository, "plugins/adventures/$adventure/${file.fileName}")) {
                FileText.Missing -> null
                is FileText.Failed -> error(text.reason)
                is FileText.Read -> file to when (val document = YamlDocument.of(text.text)) {
                    is YamlDocument.Read -> document.yaml
                    is YamlDocument.Unreadable -> error(document.reason)
                }
            }
        }.toMap<StoryFile, Yaml?>()
        var count = 0
        return StoryDrafts.of(documents) { Decoded.Read(Elsewhere(Encounter.Id("${count++}"))) }
    }

    @Test
    fun `the story of each shipped adventure reads whole`() {
        // Given
        val expected = listOf(emptyList<StoryRead.Finding>() to 5, emptyList<StoryRead.Finding>() to 5)

        // When
        val actual = listOf("goblin-ambush", "haunted-house").map { drafted(it).let { it.findings to it.scenes.size } }

        // Then
        assertEquals(expected, actual)
    }

    // A screen shows an adventure's title and blurb, and each scene's title and picture, so each is kept as written.
    @Test
    fun `what only a screen shows of each shipped adventure is kept as written`() {
        // Given
        fun scenes(vararg scenes: Pair<String, String>) = scenes.map { (id, title) -> listOf(title, "assets/$id.webp") }
        val expected = listOf(
            listOf(
                "Ambush on the Old Road",
                "Something is wrong on the old road through the pines. A short first adventure, with a fight, for a " +
                    "new character.",
            ) to scenes(
                "road" to "The Old Road", "fight" to "Ambush", "village" to "Back to the Village",
                "camp" to "Camp in the Pines", "safe-road" to "The Road Is Safe",
            ),
            listOf(
                "The House on Mere Lane",
                "The house on Mere Lane has a caretaker, a cellar door and footsteps where there should be none. A " +
                    "short tale of dread and secrets.",
            ) to scenes(
                "hallway" to "The Hallway", "cellar-door" to "The Cellar Door", "footsteps-above" to "Footsteps Above",
                "doors-seal" to "The Doors Seal", "escape" to "Escape",
            ),
        )

        // When
        val actual = listOf("goblin-ambush", "haunted-house").map { adventure ->
            val drafts = drafted(adventure)
            val info = requireNotNull(drafts.info)
            listOf(info.title, info.blurb) to drafts.scenes.map { listOf(it.title, it.art) }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scenes sound is kept as written or not at all`() {
        // Given
        val scenes = "- { id: a, text: A, ambience: cave }\n- { id: b, text: B, ambience: none }\n- { id: c, text: C }\n"
        val expected = listOf(Ambience.Cave, Ambience.None, null)

        // When
        val yaml = when (val document = YamlDocument.of(scenes)) {
            is YamlDocument.Read -> document.yaml
            is YamlDocument.Unreadable -> error(document.reason)
        }
        val actual = StoryDrafts.of<Elsewhere>(mapOf(StoryFile.Scenes to yaml)) { error("No encounter") }
            .scenes.map { it.ambience }

        // Then
        assertEquals(expected, actual)
    }
}
