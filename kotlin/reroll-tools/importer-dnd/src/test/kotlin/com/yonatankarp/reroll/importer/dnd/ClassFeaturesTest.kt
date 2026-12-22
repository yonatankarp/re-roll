package com.yonatankarp.reroll.importer.dnd

import kotlin.test.Test
import kotlin.test.assertEquals

// A book's features read from its saved page as their printed text.
class ClassFeaturesTest {
    @Test
    fun `a class chapter's features read to the next feature heading, one improved at a later level told apart by it`() {
        // Given
        val slugs = listOf(
            "ashwarden-spellcasting",
            "ashwarden-ember-lore",
            "ashwarden-weapon-mastery",
            "ashwarden-brutal-flare",
            "ashwarden-eldritch-invocations",
            "ashwarden-ashwarden-subclass",
            "ashwarden-brutal-flare-4",
            "kilnguard-weapon-mastery",
        )
        val expected = ClassesPage.expected("ember-classes", "features", slugs)

        // When
        val actual = ClassesPage.actual("ember-classes", "features", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the options of a class's options section are features`() {
        // Given
        val slugs = listOf(
            "ashwarden-ember-sight",
            "ashwarden-cinder-tongue",
        )
        val expected = ClassesPage.expected("ember-classes", "features", slugs)

        // When
        val actual = ClassesPage.actual("ember-classes", "features", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a chapter's subclass features keep the headings below them in their text`() {
        // Given
        val slugs = listOf(
            "ashwarden--stray",
            "ashwarden-path-of-soot-soot-cloak",
            "ashwarden-path-of-soot-soot-step",
            "ashwarden-path-of-soot-soot-step-6",
            "ashwarden-path-of-soot-smoke-lore",
            "ashwarden-path-of-flame-flame-crown",
            "ashwarden-path-of-flame-flame-heart",
        )
        val expected = ClassesPage.expected("ember-classes", "features", slugs)

        // When
        val actual = ClassesPage.actual("ember-classes", "features", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a class with a chapter of its own reads its features one heading lower`() {
        // Given
        val slugs = listOf(
            "hexweaver-pact-magic",
            "hexweaver-weapon-mastery",
            "hexweaver-hexweaver-subclass",
            "hexweaver-hollow-patron-hollow-gift",
            "hexweaver-hollow-patron-hollow-echo",
            "hexweaver-ember-patron-spark",
        )
        val expected = ClassesPage.expected("ember-classes", "features", slugs)

        // When
        val actual = ClassesPage.actual("ember-classes", "features", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a subclass printed apart reads each feature past a stat block's title to the next levelled heading`() {
        // Given
        val slugs = listOf(
            "ashwarden-circle-of-cinders-cinder-sight",
            "ashwarden-circle-of-cinders-cinder-sight-3",
            "ashwarden-circle-of-cinders-ember-step",
            "paladin-oath-of-embers-ember-oath",
            "rogue-thief-of-sparks-spark-hands",
        )
        val expected = ClassesPage.expected("ember-classes", "features", slugs)

        // When
        val actual = ClassesPage.actual("ember-classes", "features", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 2014 handbook's features and their options are features, a table's title alone and the rules of casting are not`() {
        // Given
        val slugs = listOf(
            "druid-hit-points",
            "druid-spellcasting",
            "druid-wild-ember",
            "druid-ember-form",
            "druid-kindle",
            "druid-ability-score-improvement",
            "druid-ability-score-improvement-2",
            "druid-rite-of-ash",
            "druid-ash-chant",
            "druid-rite-of-coal",
            "warlock-pact-magic",
            "warlock-font-of-magic",
            "warlock-eldritch-invocations",
            "warlock-invocation-list",
        )
        val expected = ClassesPage.expected("ember-handbook", "features", slugs)

        // When
        val actual = ClassesPage.actual("ember-handbook", "features", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a 2014 handbook's subclass features read past a table's title`() {
        // Given
        val slugs = listOf(
            "druid-circle-of-the-kiln-kiln-spells",
            "druid-circle-of-the-kiln-kiln-heart",
            "druid-circle-of-the-kiln-kiln-fire",
            "druid-circle-of-the-kiln-kiln-crown",
        )
        val expected = ClassesPage.expected("ember-handbook", "features", slugs)

        // When
        val actual = ClassesPage.actual("ember-handbook", "features", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each eldritch invocation and a background's feature are features`() {
        // Given
        val slugs = listOf(
            "hearthkeeper-ember-haven",
            "warlock-ember-sight",
            "warlock-cinder-tongue",
        )
        val expected = ClassesPage.expected("ember-handbook", "features", slugs)

        // When
        val actual = ClassesPage.actual("ember-handbook", "features", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an older book's subclass features take their level from their first line or their text, a repeated name told apart by its level`() {
        // Given
        val slugs = listOf(
            "druid-circle-of-smolder-circle-spells",
            "druid-circle-of-smolder-smolder-sight",
            "druid-circle-of-smolder-banked-fire",
            "druid-circle-of-smolder-ash-cloak",
            "druid-circle-of-smolder-ash-cloak-14",
            "druid-circle-of-smolder-circle-spells-null",
            "druid-circle-of-smolder-blaze",
            "druid-circle-of-soot-soot-sight",
            "druid-circle-of-soot-soot-step",
            "druid-circle-of-soot-soot-storm",
            "monk-way-of-cinders-cinder-step",
            "monk-way-of-cinders-cinder-fist",
            "monk-way-of-cinders-cinder-calm",
        )
        val expected = ClassesPage.expected("ember-options", "features", slugs)

        // When
        val actual = ClassesPage.actual("ember-options", "features", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a later book's optional features and options are features, each option of one under it`() {
        // Given
        val slugs = listOf(
            "warlock-ember-pact",
            "warlock-pact-of-flame",
            "warlock-pact-of-ash",
            "warlock-hex-reach",
            "warlock-sear",
            "warlock-sear-2",
        )
        val expected = ClassesPage.expected("ember-options", "features", slugs)

        // When
        val actual = ClassesPage.actual("ember-options", "features", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a species' traits and the features feats grant are features too`() {
        // Given
        val slugs = listOf(
            "sootling-soot-lungs",
            "feat-smokewise",
        )
        val expected = ClassesPage.expected("ember-options", "features", slugs)

        // When
        val actual = ClassesPage.actual("ember-options", "features", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a page with whole classes reads its chapters' features alone`() {
        // Given
        val slugs = listOf(
            "flintguard-guard",
        )
        val expected = ClassesPage.expected("ember-guards", "features", slugs)

        // When
        val actual = ClassesPage.actual("ember-guards", "features", slugs)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an invocation, a spell, a table's title and the older shapes on a page with whole classes are no features`() {
        // Given
        val reads = listOf(
            "ember-classes" to "features",
            "ember-handbook" to "features",
            "ember-options" to "features",
            "ember-guards" to "features",
        )
        val expected = reads.map { (page, parser) -> ClassesPage.expectedSlugs(page, parser) }

        // When
        val actual = reads.map { (page, parser) -> ClassesPage.slugs(page, parser) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `each entry prints into its draft as recorded, a list offered at several levels referred back to`() {
        // Given
        val reads = ClassesPage.PAGES.flatMap { page -> ClassesPage.PARSERS.map { page to it } }
        val expected = reads.map { (page, parser) -> ClassesPage.expectedYaml(page, parser) }

        // When
        val actual = reads.map { (page, parser) -> ClassesPage.yaml(page, parser) }

        // Then
        assertEquals(expected, actual)
    }
}
