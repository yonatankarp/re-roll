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

    @Test
    fun `no reading surface is tilted, lifted or stacked`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = linesOf(UI.walk().filter { file -> READING.any { file.startsWith(UI.resolve(it)) } })
            .filter { (_, line) -> TILTED_LIFTED_OR_STACKED.containsMatchIn(line) }
            .map { it.first }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `no words anywhere are set in gold`() {
        // Given
        val expected = emptyList<String>()

        // When
        val actual = linesOf(UI.walk().filter { it.extension == "kt" }).groupBy { it.first.substringBefore(':') }
            .flatMap { (_, lines) -> wordsInGold(lines) }

        // Then
        assertEquals(expected, actual)
    }

    /**
     * Where [lines] of one file colour words with a gold role: the colour given to a text, a text style, a style's copy or
     * the content colour, read across lines to the call's closing bracket, as a role or as a local value set from one.
     */
    private fun wordsInGold(lines: List<Pair<String, String>>): List<String> {
        val goldLocals = lines.mapNotNull { (_, line) -> GOLD_LOCAL.find(line)?.takeIf { GOLD.containsMatchIn(line) }?.groupValues?.get(1) }
        val gold = Regex((listOf(GOLD.pattern) + goldLocals.map { """(?<![\w.])$it\b(?!\.)""" }).joinToString("|"))
        return lines.indices
            .filter { start -> COLOURED.findAll(colouring(lines, start) ?: "").any { gold.containsMatchIn(it.groupValues[1]) } }
            .map { lines[it].first }
    }

    /** The words' colouring that opens on [lines]' line [start]: a call up to the bracket that closes it, or the rest of the line. */
    private fun colouring(lines: List<Pair<String, String>>, start: Int): String? {
        val opened = WORDS.find(lines[start].second) ?: return null
        val text = lines.subList(start, minOf(lines.size, start + CALL_LINES)).joinToString("\n") { it.second }.substring(opened.range.first)
        if (!opened.value.endsWith("(")) return text.substringBefore("\n")
        var depth = 0
        text.forEachIndexed { at, c ->
            if (c == '(') depth++
            if (c == ')' && --depth == 0) return text.substring(0, at + 1)
        }
        return text
    }

    /** Every line of code outside the look, where it is ("board/Token.kt:12"), comments left out. */
    private fun linesOutsideTheLook(): List<Pair<String, String>> = linesOf(UI.walk().filter { !it.startsWith(UI.resolve("look")) })

    /** Every line of code in the Kotlin [files], where it is ("board/Token.kt:12"), comments left out. */
    private fun linesOf(files: Sequence<Path>): List<Pair<String, String>> = files
        .filter { it.extension == "kt" }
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

        /**
         * Gold leaf, which is never words: the gold rule and foil, the slip's cut edge, the wash, gold, brass and gilt, read
         * off a scheme or bare, as the look's own extensions of the scheme read them, but not named as an argument.
         */
        val GOLD = Regex("""(?:\.|(?<![\w.]))(edge|foil|cardEdge|wash|gold|brass|brassDeep|giltLight|gilt|giltDeep)\b(?!\s*=[^=])""")

        /** A local value set from a colour: `val ink = …`. */
        val GOLD_LOCAL = Regex("""\bval\s+(\w+)\s*=""")

        /** The most lines a call that colours words is read across. */
        const val CALL_LINES = 40

        /** A call that colours words. */
        val WORDS = Regex("""\b(Text|BasicText|TextStyle|SpanStyle)\(|\.copy\(|\bLocalContentColor\s+provides\b|\bcontentColor\s*=""")

        /** The colour given in a call that colours words, or the content colour provided. */
        val COLOURED = Regex("""(?:\bcolor\s*=|\bprovides|\bcontentColor\s*=)\s*([^,\n]+)""")

        /**
         * The reading surfaces, flat and straight (D1): the story page's words and choices, the folios and what they
         * hold (the journal, the sheet, the menu, the rulings), the moment over the choices, and the ruled page itself;
         * and a fight's actions, a list on the DM's screen (the desktop's panel and the phone's sheet, the actions aimed
         * at a fighter, the pick bar) with the seal of each row's key.
         */
        val READING = listOf(
            "frame/Drawer.kt", "frame/About.kt", "frame/SoundPanel.kt", "table/JournalDrawer.kt", "table/ChoiceList.kt",
            "table/StoryLines.kt", "table/Prompt.kt", "table/TurnHead.kt", "sheet", "library/RulingsDrawer.kt",
            "moment/MomentCard.kt", "look/Ruled.kt", "look/LineToPress.kt",
            "table/Battlefield.kt", "table/AimedAt.kt", "table/PickBar.kt", "look/Seal.kt",
        )

        /**
         * A tilt, a lift off the page (a shadow, an elevation, a lifted slip or the lifted strip pinned at a page's foot)
         * or a stack (one thing laid over another).
         */
        val TILTED_LIFTED_OR_STACKED = Regex(
            """\brotat(e|ion[XYZ]?)\b|\bshadow\(|\b(shadow|tonal)Elevation\b|\bBookCard\(|\bSizes\.(lift|cardLift|float)\b|\.offset\(|\bzIndex\(|\bPinned\b""",
        )

        /** Where type is sized to what it is drawn on: a token's letters, a die's numbers, a title shrunk to fit its cover. */
        val SIZED_TO_A_DRAWING = listOf("board/Token.kt", "dice/Die.kt", "shelf/Fitting.kt")
    }
}
