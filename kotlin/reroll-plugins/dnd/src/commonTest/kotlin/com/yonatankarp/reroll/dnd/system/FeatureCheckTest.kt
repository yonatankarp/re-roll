package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.ability.Skill
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.check.DndCheck
import com.yonatankarp.reroll.dnd.check.FeatureCheck
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.NarrativeEvent
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A scene's check against a dungeon feature is the check the feature asks, made against the DC the scene sets: the
// same roll as that check written out, on the same dice.

private val HIDDEN_DOOR = requireNotNull(ContentId.parse("test:dungeon-feature/hidden-door"))
private val COLD_DRAFT = requireNotNull(ContentId.parse("test:dungeon-feature/cold-draft"))
private val BARRED_DOOR = requireNotNull(ContentId.parse("test:dungeon-feature/barred-door"))

private val RULES_WITH_FEATURES = DndSystem(
    when (
        val result = Rulebook.of(
            listOf(SRD_CLERIC, SRD_FIGHTER, SRD_ROGUE, SRD_WIZARD), SRD_ARMOUR, SRD_WEAPONS, SRD_SHIELDS, SRD_MONSTERS,
            SrdItems.catalogue,
            featureChecks = mapOf(
                HIDDEN_DOOR to FeatureCheck.WithSkill(Skill.Perception),
                COLD_DRAFT to FeatureCheck.OfAbility(Ability.Constitution),
            ),
        )
    ) {
        is Rulebook.Result.Built -> result.rulebook
        is Rulebook.Result.Refused -> error("Refused: ${result.findings}")
    },
)

// The player's [check] on the seed named, under rules that know the test's dungeon features.
private fun checkedAgainstFeatures(state: DndState, check: DndCheck, seed: String): Checked {
    val dice = seeded(seed)
    val result = RULES_WITH_FEATURES.resolveCheck(check, state, dice)
    return Checked(result.outcome, result.events, dice.rolls)
}

class FeatureCheckTest {
    @Test
    fun `the fighter finds a hidden door with perception on exactly the scene's dc`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER, RULES_WITH_FEATURES)
        val perception = DndCheck.OfSkill(Skill.Perception, Dc.of(12))
        val expected = Checked(SUCCESS, listOf(rolled(perception, natural = 9, total = 12)), listOf(d20(9)))

        // When
        val actual = checkedAgainstFeatures(fighter, DndCheck.AgainstFeature(HIDDEN_DOOR, Dc.of(12)), "check-6")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the same roll misses a hidden door the scene sets one higher`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER, RULES_WITH_FEATURES)
        val perception = DndCheck.OfSkill(Skill.Perception, Dc.of(13))
        val expected = Checked(
            FAILURE,
            listOf(rolled(perception, natural = 9, total = 12), Occurrence.Told(NarrativeEvent.GmOpportunity)),
            listOf(d20(9)),
        )

        // When
        val actual = checkedAgainstFeatures(fighter, DndCheck.AgainstFeature(HIDDEN_DOOR, Dc.of(13)), "check-6")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a feature asking a plain constitution check takes the wizard's constitution alone`() {
        // Given
        val wizard = aRunAs(SRD_WIZARD, RULES_WITH_FEATURES)
        val constitution = DndCheck.OfAbility(Ability.Constitution, Dc.of(12))
        val expected = Checked(SUCCESS, listOf(rolled(constitution, natural = 19, total = 21)), listOf(d20(19)))

        // When
        val actual = checkedAgainstFeatures(wizard, DndCheck.AgainstFeature(COLD_DRAFT, Dc.of(12)), "check-0")

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a check against a feature the content holds no check for is a fault in the content`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER, RULES_WITH_FEATURES)
        val expected = "No dungeon feature $BARRED_DOOR with a check in the content"

        // When
        val actual = assertFailsWith<IllegalStateException> {
            checkedAgainstFeatures(fighter, DndCheck.AgainstFeature(BARRED_DOOR, Dc.of(12)), "check-6")
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
