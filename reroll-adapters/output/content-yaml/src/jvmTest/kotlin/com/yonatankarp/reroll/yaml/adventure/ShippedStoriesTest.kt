package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.FileText
import com.yonatankarp.reroll.yaml.plugin.Folders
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
            when (val text = fileText(Folders(repository), "plugins/adventures/$adventure/${file.fileName}")) {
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

    // A scene's picture is looked for among its plugin's files, so it is read as written.
    @Test
    fun `each shipped scenes picture is read as written`() {
        // Given
        fun pictures(vararg scenes: String) = scenes.map { "assets/$it.webp" }
        val expected = listOf(
            pictures("road", "fight", "village", "camp", "safe-road"),
            pictures("hallway", "cellar-door", "footsteps-above", "doors-seal", "escape"),
        )

        // When
        val actual = listOf("goblin-ambush", "haunted-house").map { adventure -> drafted(adventure).scenes.map { it.art } }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the haunted house keeps what its drowned brother secret says`() {
        // Given
        val expected = "The thing behind the cellar door is the caretaker's drowned brother." to
            listOf("drowned brother", "her brother", "caretaker's brother")

        // When
        val actual = drafted("haunted-house").secrets.last().let { it.truth to it.spoilerTerms }

        // Then
        assertEquals(expected, actual)
    }
}
