package com.yonatankarp.reroll.importer.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// Text written in double quotes: its escapes, and how it folds.
class YamlDoubleQuotedTest {
    // A control character or a lone surrogate forces double quotes; the bell has its own escape, the others \x; a tab
    // stays plain. Past forty characters a line break is written as two and folding keeps escapes whole; a space
    // either side of a break is escaped.
    @Test
    fun `text with a control character is double quoted with its escapes`() {
        // Given
        val texts = mappingOf(
            "bell" to textOf("ring\u0007bell"),
            "tab" to textOf("a\ttab"),
            "longControl" to textOf("\u0001 $MOTH"),
            "breaks" to textOf("short\u0001\nline"),
            "longBreaks" to textOf("first line with a control \u0001 char in it\n second line follows here\n\n third"),
            "space" to textOf("x \ny\u0001 and more text to pass the forty limit"),
            "lone" to textOf("half \uD800 pair"),
            "del" to textOf("del\u007F"),
        )
        val expected =
            "bell: \"ring\\abell\"\n" +
                "tab: a\u0009tab\n" +
                "longControl: \"\\x01 The gloomwing moth circles its prey in widening spirals,\n" +
                "  shedding a fine silver dust that dulls the senses of anything breathing it.\"\n" +
                "breaks: \"short\\x01\\nline\"\n" +
                "longBreaks: \"first line with a control \\x01 char in it\n" +
                "\n" +
                "  \\ second line follows here\n" +
                "\n" +
                "\n" +
                "  \\ third\"\n" +
                "space: \"x\\ \n" +
                "\n" +
                "  y\\x01 and more text to pass the forty limit\"\n" +
                "lone: \"half \\ud800 pair\"\n" +
                "del: \"del\u007F\"\n"

        // When
        val actual = yamlText(texts)

        // Then
        assertEquals(expected, actual)
    }

    // Forty characters of JSON, quotes included, is where a line break starts being written as two.
    @Test
    fun `double-quoted text of exactly forty characters writes its line break as two`() {
        // Given
        val text = mappingOf("q" to textOf("\u0001 first line\nsecond" + "x".repeat(13)))
        val expected = "q: \"\\x01 first line\n\n  second${"x".repeat(13)}\"\n"

        // When
        val actual = yamlText(text)

        // Then
        assertEquals(expected, actual)
    }
}
