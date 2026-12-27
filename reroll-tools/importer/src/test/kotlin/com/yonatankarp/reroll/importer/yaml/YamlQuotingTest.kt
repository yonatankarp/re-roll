package com.yonatankarp.reroll.importer.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// Which text is written plain and which is quoted, and in which quotes.
class YamlQuotingTest {
    // Each row is text that would read back as null, a flag or a number, starts with an indicator, holds ': ' or ' #',
    // ends in a space or a colon, or holds quotes of one kind or both; a document marker in a sequence stays plain.
    @Test
    fun `text that would read back as something else is quoted`() {
        // Given
        val texts = sequenceOf(
            textOf("true"),
            textOf("False"),
            textOf("123"),
            textOf("-7"),
            textOf(""),
            textOf("null"),
            textOf("~"),
            textOf("0x1F"),
            textOf("0o17"),
            textOf("1e3"),
            textOf(".5"),
            textOf(".inf"),
            textOf("- item"),
            textOf("-"),
            textOf("?"),
            textOf("key: value"),
            textOf("#tag"),
            textOf("a #b"),
            textOf("a#b"),
            textOf("trailing "),
            textOf("colon:"),
            textOf("*star"),
            textOf("&amp"),
            textOf("@at"),
            textOf("`tick"),
            textOf("%pc"),
            textOf("it's"),
            textOf("say \"hi\""),
            textOf("both ' and \""),
            textOf("plain words"),
            textOf("1."),
            textOf("+12"),
            textOf("--- marker"),
        )
        val expected =
            "- \"true\"\n" +
                "- \"False\"\n" +
                "- \"123\"\n" +
                "- \"-7\"\n" +
                "- \"\"\n" +
                "- \"null\"\n" +
                "- \"~\"\n" +
                "- \"0x1F\"\n" +
                "- \"0o17\"\n" +
                "- \"1e3\"\n" +
                "- \".5\"\n" +
                "- \".inf\"\n" +
                "- \"- item\"\n" +
                "- \"-\"\n" +
                "- \"?\"\n" +
                "- \"key: value\"\n" +
                "- \"#tag\"\n" +
                "- \"a #b\"\n" +
                "- a#b\n" +
                "- \"trailing \"\n" +
                "- \"colon:\"\n" +
                "- \"*star\"\n" +
                "- \"&amp\"\n" +
                "- \"@at\"\n" +
                "- \"`tick\"\n" +
                "- \"%pc\"\n" +
                "- it's\n" +
                "- say \"hi\"\n" +
                "- both ' and \"\n" +
                "- plain words\n" +
                "- \"1.\"\n" +
                "- \"+12\"\n" +
                "- --- marker\n"

        // When
        val actual = yamlText(texts)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a name is quoted where it would read back as something else`() {
        // Given
        val names = mappingOf(
            "1" to textOf("one"),
            "with space" to textOf("x"),
            "a: b" to textOf("y"),
            "true" to textOf("z"),
            "" to textOf("empty"),
            "-dash" to textOf("d"),
        )
        val expected =
            "\"1\": one\n" +
                "with space: x\n" +
                "\"a: b\": y\n" +
                "\"true\": z\n" +
                "\"\": empty\n" +
                "-dash: d\n"

        // When
        val actual = yamlText(names)

        // Then
        assertEquals(expected, actual)
    }
}
