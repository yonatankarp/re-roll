package com.yonatankarp.reroll.fidelity.readaloud

import com.yonatankarp.reroll.importer.json.jsonText
import com.yonatankarp.reroll.importer.yaml.readYamlValue
import kotlin.test.Test
import kotlin.test.assertEquals

// Read-aloud text set into an adventure's scenes.
class FillScenesTest {
    @Test
    fun `each mapped scene takes its read-aloud text and the others are kept`() {
        // Given
        val filled = """[{"id":"a","text":"One & done—truly.\n\nTwo's here, \"now\".","choices":[{"label":"Go","effects":[{"kind":"goto","scene":"b"}]}]},""" +
            """{"id":"b","text":"kept"},{"id":"c","art":"assets/c.webp","text":"Under next."}]"""
        val expected = jsonText(readYamlValue(filled))

        // When
        val actual = jsonText(readYamlValue(fillScenes(SAVED_PAGE, SCENES, FIRST_AND_NEXT)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the comments and the lines of what is not filled are kept as written`() {
        // Given
        val expected = listOf("# The scenes.", "- id: a", "    - { label: Go, effects: [{ kind: goto, scene: b }] }", "# Part two", "- id: b", "  text: kept", "- id: c", "  art: assets/c.webp")

        // When
        val actual = fillScenes(SAVED_PAGE, SCENES, FIRST_AND_NEXT).lines().filter { it in expected }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene whose old text carries a comment on its line takes paragraphs of read-aloud text as the TypeScript filler gave them`() {
        // Given
        val scenes = "- id: a\n  text: old # a stand-in until the book's words are copied\n"
        val expected = jsonText(readYamlValue("""[{"id":"a","text":"One & done—truly.\n\nTwo's here, \"now\"."}]"""))

        // When
        val actual = runCatching { jsonText(readYamlValue(fillScenes(SAVED_PAGE, scenes, mapOf("a" to ReadAloudSource("First", listOf(1), null))))) }
            .getOrElse { it.message }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a flow map scene an anchored scene an indented list and windows line ends are filled as the TypeScript filler filled them`() {
        // Given
        val files = listOf(
            "# Scenes\n- {id: a, text: old}\n# After a\n- id: b\n  text: kept\n",
            "- &first\n  id: a\n  text: old\n- id: b\n  text: kept\n",
            "# Scenes\n  - id: a\n    text: old\n  - id: b\n    text: kept\n",
            "# Scenes\r\n- id: a\r\n  text: old\r\n- id: b\r\n  text: kept\r\n",
        )
        val filled = jsonText(readYamlValue("""[{"id":"a","text":"One & done—truly.\n\nTwo's here, \"now\"."},{"id":"b","text":"kept"}]"""))
        val expected = List(files.size) { filled }

        // When
        val actual = files.map { jsonText(readYamlValue(fillScenes(SAVED_PAGE, it, mapOf("a" to ReadAloudSource("First", listOf(1), null))))) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene written again whole keeps the comments after it and a file written again whole the comments before it`() {
        // Given
        val files = listOf(
            "# Scenes\n- {id: a, text: old}\n# After a\n- id: b\n  text: kept\n",
            "# Scenes\n  - id: a\n    text: old\n  - id: b\n    text: kept\n",
        )
        val expected = listOf(listOf("# Scenes", "# After a"), listOf("# Scenes"))

        // When
        val actual = files.map { file ->
            fillScenes(SAVED_PAGE, file, mapOf("a" to ReadAloudSource("First", listOf(1), null))).lines().filter { it.startsWith("#") }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `windows line ends come out as the line ends of unix`() {
        // Given
        val scenes = "# Scenes\r\n- id: a\r\n  text: old\r\n- id: b\r\n  text: kept\r\n"
        val expected = false

        // When
        val actual = '\r' in fillScenes(SAVED_PAGE, scenes, mapOf("a" to ReadAloudSource("First", listOf(1), null)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a scene the file has not and a file that is not a list are refused`() {
        // Given
        val cases = listOf(SCENES to mapOf("missing" to ReadAloudSource("Next", listOf(0), null)), "id: a\n" to emptyMap())
        val expected = listOf("Unknown scenes in the map: missing", "scenes.yaml must be a list")

        // When
        val actual = cases.map { (scenes, map) -> runCatching { fillScenes(SAVED_PAGE, scenes, map) }.exceptionOrNull()?.message }

        // Then
        assertEquals(expected, actual)
    }
}
