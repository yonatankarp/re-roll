package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Who a Cleric's Divine Spark is offered at: from level 2, with a use of Channel Divinity and its action left, each
// creature of its side within 30 feet in the Initiative order, itself and the dying included but not the dead, none
// behind Total Cover. The cleric pregen on 5,5 (17 Hit Points at level 2), an ally on the square the test names and a
// goblin on 5,3; only the sparks that heal are looked at (the sparks at foes have their own tests).

private val PLAYER = ActorId.PLAYER

private fun theClericWith(ally: Pair<Actor, Square>, cleric: Actor = theClericAt(2)) =
    anArena(cleric to Square(5, 5), ally, aGoblin() to Square(5, 3))

/** The options of the turn going on in [fight] that use Divine Spark to heal. */
private fun sparksOffered(fight: DndState) = requireNotNull(ARENA_RULES.nextDecision(fight)).options
    .filter { it.id.value.startsWith("feature:srd52:feature/channel-divinity:0|") }

class ChannelDivinityOfferTest {
    @Test
    fun `a level 2 cleric may spark itself or its hurt ally beside it, in the initiative order`() {
        // Given
        val fight = theClericWith(anAlly(hp = 3) to Square(6, 5))
        val expected = listOf(divineSparkOption(PLAYER, 17), divineSparkOption(ALLY, 3))

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally 30 feet off is in reach`() {
        // Given
        val fight = theClericWith(anAlly(hp = 3) to Square(11, 5))
        val expected = listOf(divineSparkOption(PLAYER, 17), divineSparkOption(ALLY, 3))

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally 35 feet off is out of reach`() {
        // Given
        val fight = theClericWith(anAlly(hp = 3) to Square(12, 5))
        val expected = listOf(divineSparkOption(PLAYER, 17))

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying ally may be sparked`() {
        // Given
        val fight = theClericWith(anAlly(hp = 0) to Square(6, 5))
        val expected = listOf(divineSparkOption(PLAYER, 17), divineSparkOption(ALLY, 0))

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead ally may not`() {
        // Given
        val fight = theClericWith(anAlly(hp = 0, failures = 3) to Square(6, 5))
        val expected = listOf(divineSparkOption(PLAYER, 17))

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally behind a wall is beyond it`() {
        // Given
        val wall = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(6, 4), Square(6, 5), Square(6, 6)))
        val fight = anArena(theClericAt(2) to Square(5, 5), anAlly(hp = 3) to Square(7, 5), aGoblin() to Square(5, 1), terrain = wall)
        val expected = listOf(divineSparkOption(PLAYER, 17))

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one use of channel divinity left the spark is still offered`() {
        // Given
        val cleric = theClericAt(2, spent = usesSpent("cleric-channel-divinity" to 1))
        val fight = theClericWith(anAlly(hp = 3) to Square(6, 5), cleric)
        val expected = listOf(divineSparkOption(PLAYER, 17), divineSparkOption(ALLY, 3))

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both uses spent it is not`() {
        // Given
        val cleric = theClericAt(2, spent = usesSpent("cleric-channel-divinity" to 2))
        val fight = theClericWith(anAlly(hp = 3) to Square(6, 5), cleric)
        val expected = emptyList<Option>()

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent it is not`() {
        // Given
        val cleric = theClericAt(2, budget = Actor.Budget(action = false, bonusAction = true, reaction = true))
        val fight = theClericWith(anAlly(hp = 3) to Square(6, 5), cleric)
        val expected = emptyList<Option>()

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn's slot spent does not stop it`() {
        // Given
        val cleric = theClericAt(2).copy(usedThisTurn = listOf(Actor.TurnMark.of("slotSpent")))
        val fight = theClericWith(anAlly(hp = 3) to Square(6, 5), cleric)
        val expected = listOf(divineSparkOption(PLAYER, 17), divineSparkOption(ALLY, 3))

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a level 1 cleric has no channel divinity`() {
        // Given
        val fight = theClericWith(anAlly(hp = 3) to Square(6, 5), theClericAt(1))
        val expected = emptyList<Option>()

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }
}
