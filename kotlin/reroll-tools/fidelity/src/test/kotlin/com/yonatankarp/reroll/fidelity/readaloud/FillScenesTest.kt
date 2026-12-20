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
