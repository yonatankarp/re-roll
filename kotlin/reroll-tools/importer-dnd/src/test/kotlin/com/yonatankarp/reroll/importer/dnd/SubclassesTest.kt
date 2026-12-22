package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's subclasses read from its saved page, each level's features granted by their ids.
class SubclassesTest {
    @Test
    fun `a chapter's subclasses group their features by level as printed and note a feature with no level`() {
        // Given
        val slugs = listOf(
            "ashwarden-",
            "ashwarden-path-of-soot",
            "ashwarden-path-of-flame",
        )
        val expected = ClassesPage.expected("ember-classes", "subclasses", slugs)

        // When
        val actual = ClassesPage.actual("ember-classes", "subclasses", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class with a chapter of its own reads its subclasses from plain headings`() {
        // Given
        val slugs = listOf(
            "hexweaver-hollow-patron",
            "hexweaver-ember-patron",
        )
        val expected = ClassesPage.expected("ember-classes", "subclasses", slugs)

        // When
        val actual = ClassesPage.actual("ember-classes", "subclasses", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass printed apart takes its casting table's slots and columns at each level, in order of level`() {
        // Given
        val slugs = listOf(
            "ashwarden-circle-of-cinders",
        )
        val expected = ClassesPage.expected("ember-classes", "subclasses", slugs)

        // When
        val actual = ClassesPage.actual("ember-classes", "subclasses", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass printed apart names its class among the known ids`() {
        // Given
        val slugs = listOf(
            "paladin-oath-of-embers",
        )
        val expected = ClassesPage.expected("ember-classes", "subclasses", slugs)

        // When
        val actual = ClassesPage.actual("ember-classes", "subclasses", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no known ids a subclass printed apart names the page's own class`() {
        // Given
        val slugs = listOf(
            "ashwarden-",
            "ashwarden-path-of-soot",
            "ashwarden-path-of-flame",
            "hexweaver-hollow-patron",
            "hexweaver-ember-patron",
            "ashwarden-circle-of-cinders",
            "paladin-oath-of-embers",
            "rogue-thief-of-sparks",
        )
        val expected = ClassesPage.expected("ember-classes", "subclasses-no-ids", slugs)

        // When
        val actual = ClassesPage.actual("ember-classes", "subclasses-no-ids", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 2014 handbook's subclass takes each feature's level from its text, the first for one that gives none`() {
        // Given
        val slugs = listOf(
            "druid-circle-of-the-kiln",
        )
        val expected = ClassesPage.expected("ember-handbook", "subclasses", slugs)

        // When
        val actual = ClassesPage.actual("ember-handbook", "subclasses", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 2014 handbook's subclass read with no known ids names the page's own class`() {
        // Given
        val slugs = listOf(
            "druid-circle-of-the-kiln",
        )
        val expected = ClassesPage.expected("ember-handbook", "subclasses-no-ids", slugs)

        // When
        val actual = ClassesPage.actual("ember-handbook", "subclasses-no-ids", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older book's subclass is a heading under a class with features at three levels or more`() {
        // Given
        val slugs = listOf(
            "druid-circle-of-smolder",
            "druid-circle-of-soot",
        )
        val expected = ClassesPage.expected("ember-options", "subclasses", slugs)

        // When
        val actual = ClassesPage.actual("ember-options", "subclasses", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older book's subclass read with no known ids names the page's own class`() {
        // Given
        val slugs = listOf(
            "druid-circle-of-smolder",
            "druid-circle-of-soot",
            "monk-way-of-cinders",
        )
        val expected = ClassesPage.expected("ember-options", "subclasses-no-ids", slugs)

        // When
        val actual = ClassesPage.actual("ember-options", "subclasses-no-ids", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass of an unknown class, a chapter heading, one with no levelled feature and the older shapes on a page with whole classes are left out`() {
        // Given
        val reads = listOf(
            "ember-classes" to "subclasses",
            "ember-classes" to "subclasses-no-ids",
            "ember-handbook" to "subclasses",
            "ember-handbook" to "subclasses-no-ids",
            "ember-options" to "subclasses",
            "ember-options" to "subclasses-no-ids",
            "ember-guards" to "subclasses",
            "ember-guards" to "subclasses-no-ids",
        )
        val expected = reads.map { (page, parser) -> ClassesPage.expectedSlugs(page, parser) }

        // When
        val actual = reads.map { (page, parser) -> ClassesPage.slugs(page, parser) }

        // Then
        assertEquals(expected, actual)
    }
}
