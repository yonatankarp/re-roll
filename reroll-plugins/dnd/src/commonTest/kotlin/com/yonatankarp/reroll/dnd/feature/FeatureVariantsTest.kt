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

/** A made-up feature that follows the one above, its variants under the same ids. */
private val LATER_FIRST = Feature.Variant("first", "first, later", listOf(Passive.AdvantageOnChecks(Skill.Insight)))
private val LATER_SECOND = Feature.Variant("second", "second, later", listOf(Passive.AdvantageOnChecks(Skill.Medicine)))
private val ONE_THAT_FOLLOWS = aFollower("follower", of = "ordered")

/** A made-up feature that follows the follower. */
private val LAST_IN_THE_CHAIN = aFollower("last", of = "follower")

private fun aFollower(name: String, of: String) = Feature(
    Feature.Id(requireNotNull(ContentId.parse("test:feature/$name"))),
    name, listOf(OWN), null, emptyList(), listOf(LATER_FIRST, LATER_SECOND),
    follows = Feature.Id(requireNotNull(ContentId.parse("test:feature/$of"))),
)

class FeatureVariantsTest {
    @Test
    fun `its own passives come before the picked variant's`() {
        // Given
        val expected = listOf(OWN) + SECOND.passives

        // When
        val actual = A_FEATURE_WITH_VARIANTS.passivesWith(listOf(SECOND), emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with none of its variants picked it takes its first`() {
        // Given
        val expected = listOf(OWN) + FIRST.passives

        // When
        val actual = A_FEATURE_WITH_VARIANTS.passivesWith(listOf(ANOTHER_FEATURES), emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `variants picked out of order come in the order the feature lists them`() {
        // Given
        val expected = listOf(OWN) + SECOND.passives + THIRD.passives

        // When
        val actual = A_FEATURE_WITH_VARIANTS.passivesWith(listOf(THIRD, ANOTHER_FEATURES, SECOND), emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the last variant alone picked is the one taken`() {
        // Given
        val expected = listOf(OWN) + THIRD.passives

        // When
        val actual = A_FEATURE_WITH_VARIANTS.passivesWith(listOf(THIRD), emptyList())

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
        val actual = plain.passivesWith(listOf(FIRST), emptyList())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one that follows another takes the variant picked there`() {
        // Given
        val expected = listOf(OWN) + LATER_SECOND.passives

        // When
        val actual = ONE_THAT_FOLLOWS.passivesWith(listOf(SECOND), listOf(ONE_THAT_FOLLOWS, A_FEATURE_WITH_VARIANTS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one that follows another takes the other's first where none was picked there`() {
        // Given
        val expected = listOf(OWN) + LATER_FIRST.passives

        // When
        val actual = ONE_THAT_FOLLOWS.passivesWith(emptyList(), listOf(A_FEATURE_WITH_VARIANTS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one that follows another takes no variant where the one picked there has no match`() {
        // Given
        val expected = listOf(OWN)

        // When
        val actual = ONE_THAT_FOLLOWS.passivesWith(listOf(THIRD), listOf(A_FEATURE_WITH_VARIANTS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one that follows a feature its bearer lacks takes no variant`() {
        // Given
        val expected = listOf(OWN)

        // When
        val actual = ONE_THAT_FOLLOWS.passivesWith(listOf(FIRST), listOf(ONE_THAT_FOLLOWS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one that follows a follower takes the variant picked at the start of the chain`() {
        // Given
        val expected = listOf(OWN) + LATER_SECOND.passives

        // When
        val actual = LAST_IN_THE_CHAIN.passivesWith(listOf(SECOND), listOf(LAST_IN_THE_CHAIN, ONE_THAT_FOLLOWS, A_FEATURE_WITH_VARIANTS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one that follows a follower takes no variant where the start of the chain is not had`() {
        // Given
        val expected = listOf(OWN)

        // When
        val actual = LAST_IN_THE_CHAIN.passivesWith(listOf(SECOND), listOf(LAST_IN_THE_CHAIN, ONE_THAT_FOLLOWS))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `features that follow each other take no variant`() {
        // Given
        val circle = listOf(aFollower("one", of = "other"), aFollower("other", of = "one"))
        val expected = listOf(listOf(OWN), listOf(OWN))

        // When
        val actual = circle.map { it.passivesWith(listOf(FIRST), circle) }

        // Then
        assertEquals(expected, actual)
    }
}
