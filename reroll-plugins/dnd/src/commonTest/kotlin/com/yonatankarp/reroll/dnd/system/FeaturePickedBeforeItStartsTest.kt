package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.abilityScores
import com.yonatankarp.reroll.dnd.character.FIGHTER
import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.buildOf
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.levels
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.featureId
import com.yonatankarp.reroll.dnd.formula.Amount
import com.yonatankarp.reroll.dnd.formula.Formula
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// An invented people's trait that heals the Bloodied allies its user picks, taken one of two ways, and starting at
// character level 3: before that level it is not offered and picking for it is refused, and from it on it asks whom. The
// fighter on 5,5 at 1 Hit Point, a goblin on 5,2.

private val PLAYER = ActorId.PLAYER

private val KINDLING = Feature(
    featureId("emberkin-kindling"), "Kindling", emptyList(), null,
    listOf(
        Feature.Activation(
            Feature.Activation.Cost.Action, null, Feature.Activation.Effect.SharedHeal(Amount(null, Formula(5, emptyList(), null))), null,
            Feature.Activation.Reach.BloodiedAllies(30, 20), magic = true,
        ),
    ),
    listOf(Feature.Variant("warm", "Warm", emptyList()), Feature.Variant("bright", "Bright", emptyList())),
    starts = Level.of(3),
)

private val EMBERKIN = Species(srdSpecies("emberkin"), 30, listOf(KINDLING))

/** The fight of an emberkin fighter of [level]. */
private fun anEmberkinOf(level: Int): DndState {
    val build = buildOf(abilityScores(15, 13, 14, 8, 12, 10), levels = levels(FIGHTER, level), species = EMBERKIN).built()
    return anArena(thePlayer(SRD_FIGHTER, hp = 1).copy(build = build) to Square(5, 5), aGoblin() to Square(5, 2))
}

private fun choosingWhomToKindle(activation: Int = 0) = DndFrame.ChooseFeatureTargets(PLAYER, KINDLING.id, activation, emptyList())

/** Whether the fighter's turn offers the trait. */
private fun DndState.offersKindling(): Boolean =
    checkNotNull(ARENA_RULES.nextDecision(this)).options.any { it.id.value.startsWith("feature:${KINDLING.id}") }

class FeaturePickedBeforeItStartsTest {
    @Test
    fun `the trait is offered from the level it starts at, not before`() {
        // Given
        val expected = mapOf(2 to false, 3 to true)

        // When
        val actual = expected.mapValues { (level, _) -> anEmberkinOf(level).offersKindling() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking for the trait before the level it starts at is refused`() {
        // Given
        val fight = anEmberkinOf(2)
        val expected = "player has no ${KINDLING.id}"

        // When
        val actual = assertFailsWith<Refusal> { fight.askedBy(choosingWhomToKindle()) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking for a way the trait has not is refused`() {
        // Given
        val fight = anEmberkinOf(3)
        val expected = "${KINDLING.id} has no way of being used at 1"

        // When
        val actual = assertFailsWith<Refusal> { fight.askedBy(choosingWhomToKindle(activation = 1)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `picking for the trait at the level it starts at asks whom`() {
        // Given
        val fight = anEmberkinOf(3)
        val expected = "Kindling: choose up to 20 targets (0 of 20)."

        // When
        val actual = fight.askedBy(choosingWhomToKindle()).prompt

        // Then
        assertEquals(expected, actual)
    }
}
