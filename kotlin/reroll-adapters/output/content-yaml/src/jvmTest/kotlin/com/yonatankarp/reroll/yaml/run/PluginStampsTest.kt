package com.yonatankarp.reroll.yaml.run

import com.yonatankarp.reroll.application.port.output.PluginStamp
import com.yonatankarp.reroll.kernel.plugin.PluginId
import com.yonatankarp.reroll.kernel.version.Version
import com.yonatankarp.reroll.yaml.plugin.Storage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

// The stamps of a run's plugins, handed to its table with its content. The tale, at 2.1.0, requires the book zed, of
// a foe, whose menace is 2, written as zed's author wrote it unless a test writes it another way.
class PluginStampsTest {
    private val zed = PluginId.of("zed")
    private val tale = PluginId.of("tale")

    private fun aTaleOfZed(foes: String = "- { id: zed:foe/x, menace: 2 }\n", more: Storage.() -> Unit = {}) = aTale {
        manifest("main/rules/zed")
        file("main/rules/zed/foes/a.yaml", foes)
        manifest("main/adventures/tale", version = "2.1.0", requires = listOf("zed" to "^1"))
        more()
    }

    private fun Storage.stamps(): List<PluginStamp> {
        val tables = Tables()
        source("main", tables = tables).open(tale)
        return tables.contents.single().plugins
    }

    private fun Storage.fingerprints(): Map<PluginId, String> = stamps().associate { it.plugin to it.fingerprint }

    @Test
    fun `each plugin of the run is stamped with its id and version in the order they load`() {
        // Given
        val expected = listOf(zed to Version.of("1.0.0"), tale to Version.of("2.1.0"))

        // When
        val actual = aTaleOfZed().stamps().map { it.plugin to it.version }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `content written with comments its keys in another order and another layout keeps its fingerprints`() {
        // Given
        val expected = aTaleOfZed().fingerprints()

        // When
        val actual = aTaleOfZed(foes = "# zed's foes\n-   menace: 2   # how fierce\n    id: \"zed:foe/x\"\n").fingerprints()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a value changed in a plugin changes that plugins fingerprint`() {
        // Given
        val expected = aTaleOfZed().fingerprints().getValue(zed)

        // When
        val actual = aTaleOfZed(foes = "- { id: zed:foe/x, menace: 3 }\n").fingerprints().getValue(zed)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a value changed in a plugin leaves the other plugins fingerprint as it was`() {
        // Given
        val expected = aTaleOfZed().fingerprints().getValue(tale)

        // When
        val actual = aTaleOfZed(foes = "- { id: zed:foe/x, menace: 3 }\n").fingerprints().getValue(tale)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a number written as text changes the fingerprint`() {
        // Given
        val expected = aTaleOfZed().fingerprints().getValue(zed)

        // When
        val actual = aTaleOfZed(foes = "- { id: zed:foe/x, menace: \"2\" }\n").fingerprints().getValue(zed)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `the clips an adventure lists for reading it aloud change nothing of its fingerprint`() {
        // Given
        val expected = aTaleOfZed().fingerprints().getValue(tale)

        // When
        val actual = aTaleOfZed { file("main/adventures/tale/narration/index.yaml", "start: 1a2b.ogg\n") }
            .fingerprints().getValue(tale)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a story file changed changes its adventures fingerprint`() {
        // Given
        val expected = aTaleOfZed().fingerprints().getValue(tale)

        // When
        val actual = aTaleOfZed { file("main/adventures/tale/scenes.yaml", "- { id: start, text: Another }\n") }
            .fingerprints().getValue(tale)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `story written with windows line endings keeps its adventures fingerprint`() {
        // Given
        val scenes = "- id: start\n  text: |\n    The road bends.\n    A lantern swings.\n"
        val expected = aTaleOfZed { file("main/adventures/tale/scenes.yaml", scenes) }.fingerprints().getValue(tale)

        // When
        val actual = aTaleOfZed { file("main/adventures/tale/scenes.yaml", scenes.replace("\n", "\r\n")) }
            .fingerprints().getValue(tale)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line added to a storys text changes its adventures fingerprint`() {
        // Given
        val scenes = "- id: start\n  text: |\n    The road bends.\n"
        val expected = aTaleOfZed { file("main/adventures/tale/scenes.yaml", scenes) }.fingerprints().getValue(tale)

        // When
        val actual = aTaleOfZed { file("main/adventures/tale/scenes.yaml", scenes + "    A lantern swings.\n") }
            .fingerprints().getValue(tale)

        // Then
        assertNotEquals(expected, actual)
    }

    @Test
    fun `a whole number written as a decimal keeps the fingerprint`() {
        // Given
        val expected = aTaleOfZed().fingerprints().getValue(zed)

        // When
        val actual = aTaleOfZed(foes = "- { id: zed:foe/x, menace: 2.0 }\n").fingerprints().getValue(zed)

        // Then
        assertEquals(expected, actual)
    }

    // What a file says is read by where it lies, a story file's name above all, so the same words elsewhere are a change.
    @Test
    fun `the same content in a file of another name changes the fingerprint`() {
        // Given
        val expected = aTaleOfZed().fingerprints().getValue(zed)

        // When
        val actual = aTale {
            manifest("main/rules/zed")
            file("main/rules/zed/foes/b.yaml", "- { id: zed:foe/x, menace: 2 }\n")
            manifest("main/adventures/tale", version = "2.1.0", requires = listOf("zed" to "^1"))
        }.fingerprints().getValue(zed)

        // Then
        assertNotEquals(expected, actual)
    }
}
