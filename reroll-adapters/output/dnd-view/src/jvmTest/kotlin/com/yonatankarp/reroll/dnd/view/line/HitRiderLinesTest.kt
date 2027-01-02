package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.character.Species
import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.fighterPregen
import com.yonatankarp.reroll.dnd.character.srdSpecies
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.Passive
import com.yonatankarp.reroll.dnd.feature.Pool
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the player is told when a companion, Bram, spends a use of the giant-ancestry pool: the one feature of his that
// uses it on a hit by its name, as Fire's Burn, and the pool where he has no such feature or two share it.

private val BRAM = ActorId("bram")
private val GIANT_ANCESTRY = Pool.of("giant-ancestry")

private val A_USE_SPENT = DndEvent.ResourceSpent(BRAM, Actor.Resource.of(GIANT_ANCESTRY.name), 1)

private fun aRider(name: String, id: String, type: DamageType) = Feature(
    Feature.Id(requireNotNull(ContentId.parse("test:feature/$id"))), name,
    listOf(Passive.HitRider(GIANT_ANCESTRY, listOf(Passive.HitRider.Does.Damage(DiceExpression(1, Die.D10), type)), null, 120)),
    null, emptyList(),
)

private val FIRES_BURN = aRider("Fire’s Burn", "fires-burn", DamageType.Fire)
private val FROSTS_CHILL = aRider("Frost’s Chill", "frosts-chill", DamageType.Cold)

/** Bram, a goliath companion with [riders] as his traits. */
private fun bramWith(vararg riders: Feature) = DndState(
    listOf(
        Actor(
            BRAM, Actor.Side.Party, 12, 0, Actor.DeathSaves.None, emptyList(), Actor.Exhaustion.of(0), Actor.Budget.Whole,
            emptyList(), Actor.Spent.Nothing, Actor.Inventory(emptyList(), emptyList()),
            fighterPregen(1, Species(srdSpecies("test-goliath"), 35, riders.toList())).built(),
            heroicInspiration = false, monster = null, name = "Bram",
        ),
    ),
)

class HitRiderLinesTest {
    @Test
    fun `a use spent by the one feature on a hit that spends the pool names the feature`() {
        // Given
        val expected = "Bram uses Fire’s Burn."

        // When
        val actual = told(A_USE_SPENT, bramWith(FIRES_BURN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a use of another pool than fire's burn's, second wind's, names that pool`() {
        // Given
        val expected = "Bram uses second wind."

        // When
        val actual = told(DndEvent.ResourceSpent(BRAM, Actor.Resource.of("second-wind"), 1), bramWith(FIRES_BURN))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a use spent with no feature on a hit that spends the pool names the pool`() {
        // Given
        val expected = "Bram uses giant ancestry."

        // When
        val actual = told(A_USE_SPENT, bramWith())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a use spent where two features on a hit share the pool names the pool`() {
        // Given
        val expected = "Bram uses giant ancestry."

        // When
        val actual = told(A_USE_SPENT, bramWith(FIRES_BURN, FROSTS_CHILL))

        // Then
        assertEquals(expected, actual)
    }
}
