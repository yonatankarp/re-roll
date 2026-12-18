package com.yonatankarp.reroll.yaml.adventure

import com.yonatankarp.reroll.application.port.input.sound.Ambience
import com.yonatankarp.reroll.application.port.input.sound.SoundPath
import com.yonatankarp.reroll.application.port.output.Presentation
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.encounter.Encounter
import com.yonatankarp.reroll.yaml.plugin.Decoded
import com.yonatankarp.reroll.yaml.plugin.FileText
import com.yonatankarp.reroll.yaml.plugin.Folders
import com.yonatankarp.reroll.yaml.plugin.Yaml
import com.yonatankarp.reroll.yaml.plugin.YamlDocument
import com.yonatankarp.reroll.yaml.plugin.fileText
import java.nio.file.Path
import kotlin.io.path.isRegularFile
import kotlin.test.Test
import kotlin.test.assertEquals

private val repository: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")) { "No repository" })

/** An encounter of another rule system, known only by its place. */
private class Unread(override val id: Encounter.Id) : Encounter {
    override val references: List<ContentId> get() = emptyList()
}

// What the adventures the game ships sound like, and where their recorded readings are kept: the goblin ambush out
// in the wind but for its camp, the haunted house indoors throughout.
class ShippedSoundsTest {
    private fun scenesOf(adventure: String): List<SceneDraft> {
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
        return StoryDrafts.of(documents) { Decoded.Read(Unread(Encounter.Id("${count++}"))) }.scenes
    }

    private fun shown(adventure: String): Pair<List<SceneDraft>, Presentation> =
        scenesOf(adventure).let { it to presentationOf("plugins/adventures/$adventure", it) }

    private fun texts(scene: SceneDraft): List<String> = listOf(scene.text) + scene.textVariants.map { it.second }

    private fun readings(adventure: String): List<String?> = shown(adventure).let { (scenes, presentation) ->
        scenes.flatMap(::texts).map { presentation.reading(it)?.value?.substringAfterLast('/') }
    }

    private fun ambiences(adventure: String): List<Ambience> = shown(adventure).let { (scenes, presentation) ->
        scenes.flatMap { scene -> texts(scene).map { presentation.ambience(scene.id, it) } }
    }

    @Test
    fun `each text of the goblin ambush is read from the recording named for it`() {
        // Given
        val expected = listOf(
            "bbabfafd9dc0d.ogg", "1b43481aedafb7.ogg", "e7d1206a96ff4.ogg", "1d1166ccf3d52f.ogg", "c412f108e893e.ogg",
            "1e616eb988b700.ogg",
        )

        // When
        val actual = readings("goblin-ambush")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each text of the haunted house is read from the recording named for it`() {
        // Given
        val expected = listOf(
            "e5a5b7da32077.ogg", "500ec746a79e6.ogg", "1d08100b2d3107.ogg", "15bc91486ce71a.ogg", "134cb5c53e8b44.ogg",
            "1cf1cd6ff7c2e7.ogg", "515a387e5f6d7.ogg",
        )

        // When
        val actual = readings("haunted-house")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every recording a shipped text is read from is there`() {
        // Given
        val expected = emptyList<SoundPath>()

        // When
        val actual = listOf("goblin-ambush", "haunted-house").flatMap { adventure ->
            shown(adventure).let { (scenes, presentation) -> scenes.flatMap(::texts).mapNotNull(presentation::reading) }
        }.filterNot { repository.resolve(it.value).isRegularFile() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin ambush is heard in the wind but for its camp by the fire`() {
        // Given
        val expected = listOf(
            Ambience.Wind, Ambience.Wind, Ambience.Wind, Ambience.Wind, Ambience.Campfire, Ambience.Wind,
        )

        // When
        val actual = ambiences("goblin-ambush")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the haunted house is heard indoors throughout`() {
        // Given
        val expected = List(7) { Ambience.Interior }

        // When
        val actual = ambiences("haunted-house")

        // Then
        assertEquals(expected, actual)
    }
}
