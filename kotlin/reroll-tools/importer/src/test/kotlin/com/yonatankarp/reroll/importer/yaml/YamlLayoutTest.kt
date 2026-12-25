package com.yonatankarp.reroll.importer.yaml

import com.yonatankarp.reroll.importer.value.Value
import kotlin.test.Test
import kotlin.test.assertEquals

// How a draft's values are laid out as YAML.
class YamlLayoutTest {
    @Test
    fun `mappings and sequences nest in block style with empty ones written inline`() {
        // Given
        val moth = mappingOf(
            "name" to textOf("Gloomwing"),
            "size" to textOf("small"),
            "tags" to sequenceOf(textOf("beast"), textOf("flying")),
            "senses" to sequenceOf(),
            "extra" to mappingOf(),
            "speed" to mappingOf("walk" to numberOf(10.0), "fly" to numberOf(40.0)),
            "attacks" to sequenceOf(
                mappingOf("name" to textOf("Bite"), "bonus" to numberOf(4.0)),
                sequenceOf(textOf("nested"), textOf("list")),
            ),
            "legendary" to Value.Null,
            "flies" to Value.Flag(true),
            "swims" to Value.Flag(false),
        )
        val expected =
            "name: Gloomwing\n" +
                "size: small\n" +
                "tags:\n" +
                "  - beast\n" +
                "  - flying\n" +
                "senses: []\n" +
                "extra: {}\n" +
                "speed:\n" +
                "  walk: 10\n" +
                "  fly: 40\n" +
                "attacks:\n" +
                "  - name: Bite\n" +
                "    bonus: 4\n" +
                "  - - nested\n" +
                "    - list\n" +
                "legendary: null\n" +
                "flies: true\n" +
                "swims: false\n"

        // When
        val actual = yamlText(moth)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `numbers are written in their fewest digits with negative zero and the ones not finite in their own words`() {
        // Given
        val numbers = sequenceOf(
            *listOf(0.0, -0.0, 0.125, -3.0, 1e21, 1.5e-7, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 123456789.5)
                .map(::numberOf).toTypedArray(),
        )
        val expected =
            "- 0\n" +
                "- -0\n" +
                "- 0.125\n" +
                "- -3\n" +
                "- 1e+21\n" +
                "- 1.5e-7\n" +
                "- .nan\n" +
                "- .inf\n" +
                "- -.inf\n" +
                "- 123456789.5\n"

        // When
        val actual = yamlText(numbers)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mapping's index names come first in number order`() {
        // Given
        val names = mappingOf("name" to textOf("n"), "10" to textOf("ten"), "2" to textOf("two"), "01" to textOf("z"))
        val expected =
            "\"2\": two\n" +
                "\"10\": ten\n" +
                "name: n\n" +
                "\"01\": z\n"

        // When
        val actual = yamlText(names)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a draft file is its hash status notes and entry`() {
        // Given
        val draft = mappingOf(
            "sourceHash" to textOf("027ae52ecfc796215593990d4b41437c"),
            "status" to textOf("textOnly"),
            "notes" to sequenceOf(),
            "entry" to mappingOf(
                "id" to textOf("gloomwing-moth"),
                "name" to textOf("Gloomwing Moth"),
                "cr" to numberOf(0.25),
                "ac" to numberOf(12.0),
                "text" to textOf(MOTH),
            ),
        )
        val expected =
            "sourceHash: 027ae52ecfc796215593990d4b41437c\n" +
                "status: textOnly\n" +
                "notes: []\n" +
                "entry:\n" +
                "  id: gloomwing-moth\n" +
                "  name: Gloomwing Moth\n" +
                "  cr: 0.25\n" +
                "  ac: 12\n" +
                "  text: The gloomwing moth circles its prey in widening spirals, shedding a fine\n" +
                "    silver dust that dulls the senses of anything breathing it.\n"

        // When
        val actual = yamlText(draft)

        // Then
        assertEquals(expected, actual)
    }
}
