package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.CHANNEL_DIVINITY
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Divine Spark points at "another creature you can see": it is offered only at a creature its cleric sees itself, not at
// a foe Invisible to it (as one that hid is) nor at an ally in Darkness its own senses don't reach, but still at one it
// sees. The same choices are what the party's policy weighs for a companion cleric. Each cleric is the level 2 cleric
// pregen, with no Darkvision.

private val SECOND_ALLY = ActorId("ally-2")

/** Whom [user] is offered Divine Spark's way [way] at on its turn: 0 heals, 1 is the Radiant spark. */
private fun DndState.sparkedBy(user: ActorId, way: Int): List<ActorId> =
    actors.getValue(user).turnChoices(this, checkNotNull(combat), ARENA_RULEBOOK).filterIsInstance<TurnChoice.UseFeature>()
        .filter { it.feature == CHANNEL_DIVINITY.id && it.activation == way }
        .mapNotNull { (it.aim as? TurnChoice.UseFeature.Aim.At)?.id }

/** A goblin that hid on 5,1 and another in plain sight on 9,1, before [cleric] on 5,5. */
private fun aHiddenGoblinBefore(cleric: Actor) =
    anArena(cleric to Square(5, 5), aGoblin(effects = hiding(GOBLIN)) to Square(5, 1), aGoblin(GOBLIN_2) to Square(9, 1))

class DivineSparkSightTest {
    @Test
    fun `the radiant spark is offered at no goblin that hid, only at the one the cleric sees`() {
        // Given
        val fight = aHiddenGoblinBefore(theClericAt(2))
        val expected = listOf(GOBLIN_2)

        // When
        val actual = fight.sparkedBy(ActorId.PLAYER, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the healing spark is offered at no ally in darkness the cleric can't see, only at the one in the light`() {
        // Given: the cleric on 2,4 in the light, an ally in the darkness on 1,5, another in the light on 3,4
        val fight = aFoggedFight(
            theClericAt(2) to Square(2, 4), aCompanion() to Square(1, 5), aCompanion(SECOND_ALLY) to Square(3, 4),
            rows = THE_DARK_ROOM,
        )
        val expected = listOf(SECOND_ALLY)

        // When
        val actual = fight.sparkedBy(ActorId.PLAYER, 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a companion cleric's policy is given no spark at a goblin that hid`() {
        // Given
        val fight = aHiddenGoblinBefore(aClericCompanion(level = 2))
        val expected = listOf(GOBLIN_2)

        // When
        val actual = fight.sparkedBy(ALLY, 1)

        // Then
        assertEquals(expected, actual)
    }
}
