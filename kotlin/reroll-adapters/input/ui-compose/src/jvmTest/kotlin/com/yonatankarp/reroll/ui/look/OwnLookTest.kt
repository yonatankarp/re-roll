package com.yonatankarp.reroll.ui.look

import java.nio.file.Path
import kotlin.io.path.extension
import kotlin.io.path.readLines
import kotlin.io.path.relativeTo
import kotlin.io.path.walk
import kotlin.test.Test
import kotlin.test.assertEquals

// The UI's code outside the look takes its colours, sizes and buttons from the theme in `look`, read from its source.
class OwnLookTest {
    @Test
    fun `no composable outside the look sets a colour of its own`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = linesOutsideTheLook().filter { (_, line) -> RAW_COLOUR.containsMatchIn(line) }.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no composable outside the look sets a size of type or of space of its own`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = linesOutsideTheLook().filter { (_, line) -> RAW_SIZE.containsMatchIn(line) }.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `type is sized by hand outside the look only where it is sized to a drawing`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = linesOutsideTheLook()
            .filter { (at, line) -> FONT_SIZE.containsMatchIn(line) && SIZED_TO_A_DRAWING.none { at.startsWith("$it:") } }
            .map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no composable outside the look draws a button but the book's own`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = linesOutsideTheLook().filter { (_, line) -> MATERIAL_BUTTON.containsMatchIn(line) }.map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    /** Every line of code outside the look, where it is ("board/Token.kt:12"), comments left out. */
    private fun linesOutsideTheLook(): List<Pair<String, String>> = UI.walk()
        .filter { it.extension == "kt" && !it.startsWith(UI.resolve("look")) }
        .sorted()
        .flatMap { file ->
            val at = file.relativeTo(UI).toString().replace('\\', '/')
            file.readLines().mapIndexed { index, line -> "$at:${index + 1}" to line.substringBefore("//") }
                .filterNot { (_, line) -> line.trimStart().startsWith("*") || line.trimStart().startsWith("/*") }
        }
        .toList()

    private companion object {
        val UI: Path = Path.of(requireNotNull(System.getProperty("reroll.repository")))
            .resolve("kotlin/reroll-adapters/input/ui-compose/src/commonMain/kotlin/com/yonatankarp/reroll/ui")

        /** A colour written out: a number, or one of Compose's named colours other than none. */
        val RAW_COLOUR = Regex("""\bColor\(\s*(0x|\d)|\bColor\.(White|Black|Red|Green|Blue|Yellow|Cyan|Magenta|Gray|DarkGray|LightGray)\b""")

        /** A size of type, or of space other than none, written out. */
        val RAW_SIZE = Regex("""\b\d+(\.\d+)?\.(sp|em)\b|\b(\d*[1-9]\d*(\.\d+)?|0\.\d*[1-9]\d*)\.dp\b""")

        /** Type sized by hand. */
        val FONT_SIZE = Regex("""\bfontSize\s*=""")

        /** A button of Material's drawn in place of the book's. */
        val MATERIAL_BUTTON = Regex("""(^|[^\w.]|material3\.)(Button|TextButton|OutlinedButton|ElevatedButton|FilledTonalButton|IconButton|FilledIconButton|OutlinedIconButton)\(""")

        /** Where type is sized to what it is drawn on: a token's letters, a die's numbers, a title shrunk to fit its cover. */
        val SIZED_TO_A_DRAWING = listOf("board/Token.kt", "dice/D20.kt", "shelf/Fitting.kt")
    }
}
