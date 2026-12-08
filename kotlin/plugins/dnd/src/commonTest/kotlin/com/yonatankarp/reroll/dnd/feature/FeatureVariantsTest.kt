package com.yonatankarp.reroll.dnd.feature

import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// What a feature with variants does all the time: its own passives, then the picked variants' in the order the feature
// lists them, or its first variant's when none of its own is picked. A made-up feature with one passive of its own and
// three variants, each with one passive.

private val OWN = Passive.AdvantageOnChecks(Skill.Athletics)
private val FIRST = Feature.Variant("first", "first", listOf(Passive.AdvantageOnChecks(Skill.Arcana)))
private val SECOND = Feature.Variant("second", "second", listOf(Passive.AdvantageOnChecks(Skill.Nature)))
private val THIRD = Feature.Variant("third", "third", listOf(Passive.AdvantageOnChecks(Skill.Religion)))
private val ANOTHER_FEATURES = Feature.Variant("another features", "another features", listOf(Passive.AdvantageOnChecks(Skill.History)))

private val A_FEATURE_WITH_VARIANTS = Feature(
    Feature.Id(requireNotNull(ContentId.parse("test:feature/ordered"))),
    "Ordered", listOf(OWN), null, emptyList(), listOf(FIRST, SECOND, THIRD),
)

class FeatureVariantsTest {
    @Test
    fun `its own passives come before the picked variant's`() {
        // Given
        val expected = listOf(OWN) + SECOND.passives

        // When
        val actual = A_FEATURE_WITH_VARIANTS.passivesWith(listOf(SECOND))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with none of its variants picked it takes its first`() {
        // Given
        val expected = listOf(OWN) + FIRST.passives

        // When
        val actual = A_FEATURE_WITH_VARIANTS.passivesWith(listOf(ANOTHER_FEATURES))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `variants picked out of order come in the order the feature lists them`() {
        // Given
        val expected = listOf(OWN) + SECOND.passives + THIRD.passives

        // When
        val actual = A_FEATURE_WITH_VARIANTS.passivesWith(listOf(THIRD, ANOTHER_FEATURES, SECOND))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the last variant alone picked is the one taken`() {
        // Given
        val expected = listOf(OWN) + THIRD.passives

        // When
        val actual = A_FEATURE_WITH_VARIANTS.passivesWith(listOf(THIRD))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature with no variants keeps only its own passives`() {
        // Given
        val plain = Feature(
            Feature.Id(requireNotNull(ContentId.parse("test:feature/plain"))),
            "Plain", listOf(OWN), null, emptyList(),
        )
        val expected = listOf(OWN)

        // When
        val actual = plain.passivesWith(listOf(FIRST))

        // Then
        assertEquals(expected, actual)
    }
}
