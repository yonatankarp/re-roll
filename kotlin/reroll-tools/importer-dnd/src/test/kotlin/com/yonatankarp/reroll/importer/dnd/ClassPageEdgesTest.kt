package com.yonatankarp.reroll.importer.dnd

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

// Pages the class parsers lose whole: one number or one name refused stops every class, subclass and feature on it.
// The expected reads were recorded over the same edited pages (books audit/importer-review-17-18.md).
class ClassPageEdgesTest {
    private val pages = File(System.getProperty("reroll.repository"), "kotlin/testing/importer/pages")

    private fun aPage(name: String, printed: String, edited: String) = File(pages, "$name.html").readText().replace(printed, edited)

    @Test
    fun `a chapter feature at a level past the largest int is read with that level, not the page refused`() {
        // Given
        val page = aPage("ember-classes", "Level 6: Soot Step", "Level 99999999999: Soot Step")
        val expected = "ashwarden-path-of-soot-soot-step-99999999999"

        // When
        val actual = parseFeaturesFromHtml(page, "ember-classes").map { it.slug }.firstOrNull { it.endsWith("99999999999") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older book's feature at a level past the largest int is read with that level, not the page refused`() {
        // Given
        val page = aPage("ember-options", "When you reach 6th level", "When you reach 99999999999th level")
        val expected = listOf(
            "druid-circle-of-smolder-circle-spells", "druid-circle-of-smolder-smolder-sight", "druid-circle-of-smolder-banked-fire",
            "druid-circle-of-smolder-ash-cloak", "druid-circle-of-smolder-ash-cloak-14", "druid-circle-of-smolder-circle-spells-null",
            "druid-circle-of-smolder-blaze", "druid-circle-of-soot-soot-sight", "druid-circle-of-soot-soot-step", "druid-circle-of-soot-soot-storm",
            "warlock-ember-pact", "warlock-pact-of-flame", "warlock-pact-of-ash", "warlock-hex-reach", "warlock-sear", "warlock-sear-2",
            "sootling-soot-lungs", "feat-smokewise",
        )

        // When
        val actual = parseFeaturesFromHtml(page, "ember-options").map { it.slug }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class printed among a book's chapters with a bracket in its name is still read`() {
        // Given
        val page = aPage("ember-classes", "Ashwarden", "Ash(warden")
        val expected = listOf("ash-warden", "kilnguard", "hexweaver")

        // When
        val actual = parseClassesFromHtml(page, "ember-classes", null).map { it.slug }

        // Then
        assertEquals(expected, actual)
    }
}
