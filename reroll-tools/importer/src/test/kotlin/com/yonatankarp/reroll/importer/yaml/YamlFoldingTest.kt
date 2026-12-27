package com.yonatankarp.reroll.importer.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// Where long text is folded, and how text over several lines is written.
class YamlFoldingTest {
    // A value folds from where its name leaves off, a sequence's item from its dash, deeper ones at their indent; a
    // word longer than the line is left whole.
    @Test
    fun `long text folds at eighty columns between words`() {
        // Given
        val moth = mappingOf(
            "description" to textOf(MOTH),
            "deeply" to mappingOf("nested" to mappingOf("text" to textOf(MOTH))),
            "list" to sequenceOf(textOf(MOTH), sequenceOf(textOf("inner $MOTH"))),
            "unbroken" to textOf("x".repeat(100)),
            "spaced" to textOf("word ".repeat(30).trim()),
        )
        val expected =
            "description: The gloomwing moth circles its prey in widening spirals, shedding a\n" +
                "  fine silver dust that dulls the senses of anything breathing it.\n" +
                "deeply:\n" +
                "  nested:\n" +
                "    text: The gloomwing moth circles its prey in widening spirals, shedding a fine\n" +
                "      silver dust that dulls the senses of anything breathing it.\n" +
                "list:\n" +
                "  - The gloomwing moth circles its prey in widening spirals, shedding a fine\n" +
                "    silver dust that dulls the senses of anything breathing it.\n" +
                "  - - inner The gloomwing moth circles its prey in widening spirals, shedding a\n" +
                "      fine silver dust that dulls the senses of anything breathing it.\n" +
                "unbroken: xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx\n" +
                "spaced: word word word word word word word word word word word word word word\n" +
                "  word word word word word word word word word word word word word word word\n" +
                "  word\n"

        // When
        val actual = yamlText(moth)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line width of zero folds nothing`() {
        // Given
        val moth = mappingOf("text" to textOf(MOTH), "list" to sequenceOf(textOf(MOTH)))
        val expected =
            "text: The gloomwing moth circles its prey in widening spirals, shedding a fine silver dust that dulls the senses of anything breathing it.\n" +
                "list:\n" +
                "  - The gloomwing moth circles its prey in widening spirals, shedding a fine silver dust that dulls the senses of anything breathing it.\n"

        // When
        val actual = yamlText(moth, lineWidth = 0)

        // Then
        assertEquals(expected, actual)
    }

    // Literal where every line fits and folded where one does not; the chomping and indent indicators follow the
    // text's ends; more-indented lines are not folded; a last line of spaces is quoted; a document marker at the top
    // forces the block's indent.
    @Test
    fun `text over several lines is written as a block`() {
        // Given
        val blocks = mappingOf(
            "literal" to textOf("First line.\nSecond line."),
            "clip" to textOf("Ends with a break.\n"),
            "keep" to textOf("Ends with two.\n\n"),
            "leading" to textOf("  indented first\nsecond"),
            "folded" to textOf("$MOTH\n$MOTH"),
            "moreIndented" to textOf(
                "Intro\n  indented line that is long enough to matter here, yes indeed it is quite long indeed\nOutro $MOTH",
            ),
            "trailingSpaces" to textOf("line\n   "),
            "blank" to textOf("a\n\n\nb"),
            "top" to sequenceOf(textOf("--- start\nnext")),
        )
        val expected =
            "literal: |-\n" +
                "  First line.\n" +
                "  Second line.\n" +
                "clip: |\n" +
                "  Ends with a break.\n" +
                "keep: |+\n" +
                "  Ends with two.\n" +
                "\n" +
                "leading: |2-\n" +
                "    indented first\n" +
                "  second\n" +
                "folded: >-\n" +
                "  The gloomwing moth circles its prey in widening spirals, shedding a fine\n" +
                "  silver dust that dulls the senses of anything breathing it.\n" +
                "\n" +
                "  The gloomwing moth circles its prey in widening spirals, shedding a fine\n" +
                "  silver dust that dulls the senses of anything breathing it.\n" +
                "moreIndented: >-\n" +
                "  Intro\n" +
                "    indented line that is long enough to matter here, yes indeed it is quite long indeed\n" +
                "  Outro The gloomwing moth circles its prey in widening spirals, shedding a fine\n" +
                "  silver dust that dulls the senses of anything breathing it.\n" +
                "trailingSpaces: \"line\\n   \"\n" +
                "blank: |-\n" +
                "  a\n" +
                "\n" +
                "\n" +
                "  b\n" +
                "top:\n" +
                "  - |-\n" +
                "    --- start\n" +
                "    next\n"

        // When
        val actual = yamlText(blocks)

        // Then
        assertEquals(expected, actual)
    }

    // A name so long that fewer than twenty columns are left after it puts its value on the next line.
    @Test
    fun `a value after a name leaving under twenty columns starts on the next line`() {
        // Given
        val long = mappingOf("k".repeat(59) to textOf("The ash falls slowly over the cinder plains and the old roads beneath them, and nothing grows there"))
        val expected = "k".repeat(59) + ":\n  The ash falls slowly over the cinder plains and the old roads beneath them,\n  and nothing grows there\n"

        // When
        val actual = yamlText(long)

        // Then
        assertEquals(expected, actual)
    }
}
