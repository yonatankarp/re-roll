package com.yonatankarp.reroll.importer.yaml

import com.yonatankarp.reroll.importer.approve.valueOf
import com.yonatankarp.reroll.importer.value.Value
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// A rules file rewritten to hold a merged entry, only the values that changed written again.
class YamlRewriteTest {
    private val rewrite = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/rewrite")

    private fun file(name: String) = rewrite.resolve(name).readText()

    // The merged entry is the file's own text with [edit] made, read as a value.
    private fun rewritten(name: String, edit: (String) -> String): Rewrite {
        val text = file(name)
        val merged = (valueOf(edit(text)) as? Value.Sequence)?.items?.firstOrNull()
        return rewriteEntry(text, merged)
    }

    private fun expected(name: String) = Rewrite.Rewritten(file("expected/$name.yaml"))

    // A value changed beside its comment keeps it; a name taken away goes with its line's comment; a name added
    // comes after the last; the comments and blank line before a name stay.
    @Test
    fun `comments and blank lines are kept around the values that change`() {
        // Given
        val expected = expected("comments")

        // When
        val actual = rewritten("comments.yaml") { it.replace("hp: 26", "hp: 30").replace("  speed: 30 # fast for its size\n", "") + "  cr: 1\n" }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `quoted text keeps its quotes unless it is the value that changed`() {
        // Given
        val expected = listOf(expected("quotedOther"), expected("quotedItself"))

        // When
        val actual = listOf(
            rewritten("quoted.yaml") { it.replace("hp: 9", "hp: 11") },
            rewritten("quoted.yaml") { it.replace("\"Ember Imp\"", "Ember Imp Elder") },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `folded and literal blocks are kept unless the block is the value that changed`() {
        // Given
        val expected = listOf(expected("blocksOther"), expected("blocksItself"))

        // When
        val actual = listOf(
            rewritten("blocks.yaml") { it.replace("hp: 40", "hp: 45") },
            rewritten("blocks.yaml") { it.replace("whispering of", "murmuring of") },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `flow collections are kept and a change inside one is not placed`() {
        // Given
        val expected = listOf(expected("flowOther"), Rewrite.Unplaced(listOf(".bite", ".tags")))

        // When
        val actual = listOf(
            rewritten("flow.yaml") { it.replace("hp: 12", "hp: 14") },
            rewritten("flow.yaml") { it.replace("dice: 1d6", "dice: 2d6").replace("[beast, small]", "[beast]") },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an item of a list changes in place and a list of another length is written again`() {
        // Given
        val expected = listOf(expected("listsItem"), expected("listsLength"))

        // When
        val actual = listOf(
            rewritten("lists.yaml") { it.replace("damage: 2d6", "damage: 3d6") },
            rewritten("lists.yaml") { it.replace("    - acid\n", "    - acid\n    - lightning\n") },
        )

        // Then
        assertEquals(expected, actual)
    }

    // An anchored value changed would change its aliases too; a sequence's item's first name shares its line's dash.
    @Test
    fun `a change under an anchor and taking away an item's first name are not placed`() {
        // Given
        val expected = listOf(Rewrite.Unplaced(listOf(".reach")), Rewrite.Unplaced(listOf(".id")))

        // When
        val actual = listOf(
            rewritten("shared.yaml") {
                it.replace("&reach\n    normal: 5\n  bite:\n    reach: *reach", "\n    normal: 10\n  bite:\n    reach:\n      normal: 5")
            },
            rewritten("quoted.yaml") { it.replace("- id: ashfall-bestiary:monster/ember-imp\n  name", "- name") },
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a file that holds the merged entry already is unchanged`() {
        // Given
        val expected = Rewrite.Unchanged

        // When
        val actual = rewritten("comments.yaml") { it }

        // Then
        assertEquals(expected, actual)
    }
}
