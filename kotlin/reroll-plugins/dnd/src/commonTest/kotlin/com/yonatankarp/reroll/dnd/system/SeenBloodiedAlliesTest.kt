package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.Subclass
import com.yonatankarp.reroll.dnd.character.subclassId
import com.yonatankarp.reroll.dnd.feature.DISCIPLE_OF_LIFE
import com.yonatankarp.reroll.dnd.feature.Feature
import com.yonatankarp.reroll.dnd.feature.LIFE_DOMAIN_SPELLS
import com.yonatankarp.reroll.dnd.feature.PRESERVE_LIFE
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.progression.Level
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// `seen` on a reach of Bloodied creatures of the user's side (#380 K2): each must be one its user sees itself, so a
// Bloodied ally in Darkness its own senses don't reach is neither among the creatures it may choose nor weighed in what
// the use is worth, while the user itself always is. A level 3 cleric pregen with no Darkvision whose Preserve Life
// reaches up to 5 Bloodied creatures it sees within 30 feet, in the dark room.

private val SECOND_ALLY = ActorId("ally-2")

private val SEEING_PRESERVE_LIFE = PRESERVE_LIFE.activations.single().let { printed ->
    Feature(
        PRESERVE_LIFE.id, PRESERVE_LIFE.name, emptyList(), null,
        listOf(Feature.Activation(printed.cost, printed.spends, printed.effect, printed.label, Feature.Activation.Reach.BloodiedAllies(30, 5, seen = true), printed.magic)),
    )
}

private val SEEING_LIFE_DOMAIN = Subclass(
    subclassId("srd52:subclass/life-domain"), "Life Domain",
    mapOf(Level.of(3) to listOf(DISCIPLE_OF_LIFE, LIFE_DOMAIN_SPELLS, SEEING_PRESERVE_LIFE)),
)

/** The cleric's Preserve Life choices on its turn. */
private fun DndState.preserveLifeChoices(): List<TurnChoice.UseFeature> = actors.getValue(ActorId.PLAYER)
    .turnChoices(this, checkNotNull(combat), ARENA_RULEBOOK).filterIsInstance<TurnChoice.UseFeature>()
    .filter { it.feature == PRESERVE_LIFE.id }

/** The cleric, at [hp], on [at], among [others] in the dark room. */
private fun theClericOn(at: Square, vararg others: Pair<Actor, Square>, hp: Int? = null) =
    aFoggedFight(theClericAt(3, SEEING_LIFE_DOMAIN, hp = hp) to at, *others, rows = THE_DARK_ROOM)

/** What the cleric's judge weighs its Preserve Life worth in [this] fight. */
private fun DndState.preserveLifeWorth(): Double? {
    val cleric = actors.getValue(ActorId.PLAYER)
    return Judge(this, cleric, ARENA_RULEBOOK).worth(cleric, preserveLifeChoices().single())
}

class SeenBloodiedAlliesTest {
    @Test
    fun `it is offered at no bloodied ally in darkness, only at one in the light`() {
        // Given: the cleric on 2,4 in the light, the bloodied ally in the darkness on 1,5 or in the light on 3,4
        val rows = mapOf(
            "in darkness" to Square(1, 5),
            "in the light" to Square(3, 4),
        )
        val expected = mapOf("in darkness" to 0, "in the light" to 1)

        // When
        val actual = rows.mapValues { (_, at) -> theClericOn(Square(2, 4), aCompanion(hp = 1) to at).preserveLifeChoices().size }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a bloodied ally in darkness adds nothing to its worth`() {
        // Given: a bloodied ally in the light on 3,4, and another in the darkness on 1,5, bloodied or not
        val fights = listOf(1, null).map { hp ->
            theClericOn(Square(2, 4), aCompanion(hp = 1) to Square(3, 4), aCompanion(SECOND_ALLY, hp = hp) to Square(1, 5))
        }

        // When
        val worths = fights.map { it.preserveLifeWorth() }

        // Then
        assertEquals(worths[1], worths[0])
        checkNotNull(worths[0])
    }

    @Test
    fun `the cleric bloodied in darkness itself is still offered it`() {
        // Given: the cleric alone at 1 Hit Point on 1,5, in the darkness
        val fight = theClericOn(Square(1, 5), hp = 1)
        val expected = 1

        // When
        val actual = fight.preserveLifeChoices().size

        // Then
        assertEquals(expected, actual)
    }
}
