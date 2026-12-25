package com.yonatankarp.reroll.importer.yaml

import kotlin.test.Test
import kotlin.test.assertEquals

// A sequence or mapping placed more than once: written once under an anchor, referred to after.
class YamlAnchorsTest {
    @Test
    fun `a value placed again is anchored where first written and numbered as it is met again`() {
        // Given
        val cost = mappingOf("amount" to numberOf(1.0), "unit" to textOf("action"))
        val onHit = sequenceOf()
        val damage = sequenceOf(mappingOf("dice" to textOf("1d6"), "type" to textOf("piercing")))
        val actions = mappingOf(
            "actions" to sequenceOf(
                mappingOf("name" to textOf("Bite"), "cost" to cost, "onHit" to onHit, "damage" to damage),
                mappingOf("name" to textOf("Claw"), "cost" to cost, "onHit" to onHit, "damage" to damage),
            ),
        )
        val expected =
            "actions:\n" +
                "  - name: Bite\n" +
                "    cost: &a1\n" +
                "      amount: 1\n" +
                "      unit: action\n" +
                "    onHit: &a2 []\n" +
                "    damage: &a3\n" +
                "      - dice: 1d6\n" +
                "        type: piercing\n" +
                "  - name: Claw\n" +
                "    cost: *a1\n" +
                "    onHit: *a2\n" +
                "    damage: *a3\n"

        // When
        val actual = yamlText(actions)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `values placed again in a sequence are anchored and referred to there and deeper`() {
        // Given
        val inner = mappingOf("a" to numberOf(1.0))
        val tags = sequenceOf(textOf("swift"), textOf("small"))
        val items = sequenceOf(inner, textOf(MOTH), inner, tags, textOf(MOTH), tags, sequenceOf(tags))
        val expected =
            "- &a1\n" +
                "  a: 1\n" +
                "- The gloomwing moth circles its prey in widening spirals, shedding a fine\n" +
                "  silver dust that dulls the senses of anything breathing it.\n" +
                "- *a1\n" +
                "- &a2\n" +
                "  - swift\n" +
                "  - small\n" +
                "- The gloomwing moth circles its prey in widening spirals, shedding a fine\n" +
                "  silver dust that dulls the senses of anything breathing it.\n" +
                "- *a2\n" +
                "- - *a2\n"

        // When
        val actual = yamlText(items)

        // Then
        assertEquals(expected, actual)
    }

    // The anchor before the first item moves on where the sequence's later items start folding, so the text after
    // it folds four columns sooner than it would alone.
    @Test
    fun `an anchored item moves the fold of the text after it`() {
        // Given
        val inner = mappingOf("a" to numberOf(1.0))
        val text = textOf("H" + "a".repeat(60) + " bee cee dee eee fff ggg hhh")
        val items = sequenceOf(inner, text, inner)
        val expected =
            "- &a1\n" +
                "  a: 1\n" +
                "- H${"a".repeat(60)} bee cee dee\n" +
                "  eee fff ggg hhh\n" +
                "- *a1\n"

        // When
        val actual = yamlText(items)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `anchors are numbered in the order their values are met again not first`() {
        // Given
        val bite = mappingOf("dice" to textOf("1d6"))
        val claw = mappingOf("dice" to textOf("1d4"))
        val attacks = mappingOf("bite" to bite, "claw" to claw, "again" to sequenceOf(claw, bite))
        val expected =
            "bite: &a2\n" +
                "  dice: 1d6\n" +
                "claw: &a1\n" +
                "  dice: 1d4\n" +
                "again:\n" +
                "  - *a1\n" +
                "  - *a2\n"

        // When
        val actual = yamlText(attacks)

        // Then
        assertEquals(expected, actual)
    }
}
