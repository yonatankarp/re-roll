package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Who a Cleric's Radiant and Necrotic sparks are offered at: from level 2, with a use of Channel Divinity and its action
// left, each foe within 30 feet still standing, not behind Total Cover and not having the cleric Charmed, in the
// Initiative order, the Radiant spark at each before the Necrotic, after the sparks that heal. The level 2 cleric pregen
// on 5,5 at its 17 Hit Points, and goblin warriors where the test puts them.

private val PLAYER = ActorId.PLAYER
private val NEAR = ActorId("near")
private val FAR = ActorId("far")
private val CHARMER = ActorId("charmer")
private val WALLED = ActorId("walled")

private val THE_SPARK_ON_ITSELF = divineSparkOption(PLAYER, 17)

/** The sparks the turn going on in [fight] offers: Channel Divinity's options. */
private fun sparksOffered(fight: DndState) =
    requireNotNull(ARENA_RULES.nextDecision(fight)).options.filter { it.id.value.startsWith("feature:") }

private fun theClericFacing(vararg foes: Pair<Actor, Square>, cleric: Actor = theClericAt(2)) =
    anArena(cleric to Square(5, 5), *foes)

/** The sparks offered at the one goblin, after the one on the cleric itself. */
private val AT_THE_GOBLIN = listOf(THE_SPARK_ON_ITSELF, radiantSparkOption(GOBLIN), necroticSparkOption(GOBLIN))

class SparkOfferTest {
    @Test
    fun `each foe in reach may take either spark, all the radiant ones first`() {
        // Given
        val fight = theClericFacing(aGoblin(NEAR) to Square(5, 3), aGoblin(FAR) to Square(5, 10))
        val expected = listOf(
            THE_SPARK_ON_ITSELF,
            radiantSparkOption(NEAR), radiantSparkOption(FAR),
            necroticSparkOption(NEAR), necroticSparkOption(FAR),
        )

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 30 feet off is in reach`() {
        // Given
        val fight = theClericFacing(aGoblin() to Square(5, 11))
        val expected = AT_THE_GOBLIN

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 35 feet off is out of reach`() {
        // Given
        val fight = theClericFacing(aGoblin() to Square(5, 12))
        val expected = listOf(THE_SPARK_ON_ITSELF)

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin down is no one to spark, the one standing behind it is`() {
        // Given
        val fight = theClericFacing(aGoblin(ActorId("down"), hp = 0) to Square(5, 3), aGoblin() to Square(5, 4))
        val expected = AT_THE_GOBLIN

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin hidden where the cleric knows it may be sparked`() {
        // Given
        val fight = theClericFacing(aGoblin(effects = hiding(GOBLIN, stealth = 25)) to Square(5, 1))
        val expected = AT_THE_GOBLIN

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin that has the cleric charmed is not sparked, another is`() {
        // Given
        val charmed = theClericAt(2, effects = listOf(given(Condition.Charmed, by = CHARMER)))
        val fight = theClericFacing(aGoblin(CHARMER) to Square(5, 3), aGoblin() to Square(5, 4), cleric = charmed)
        val expected = AT_THE_GOBLIN

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin behind a wall is beyond it, one in sight is not`() {
        // Given
        val wall = terrainOf(List(30) { ".".repeat(30) }.marked('#', Square(6, 4), Square(6, 5), Square(6, 6)))
        val fight = anArena(
            theClericAt(2) to Square(5, 5), aGoblin(WALLED) to Square(7, 5), aGoblin() to Square(5, 3), terrain = wall,
        )
        val expected = AT_THE_GOBLIN

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both uses spent no spark is offered`() {
        // Given
        val cleric = theClericAt(2, spent = usesSpent("cleric-channel-divinity" to 2))
        val fight = theClericFacing(aGoblin() to Square(5, 3), cleric = cleric)
        val expected = emptyList<Option>()

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent no spark is offered`() {
        // Given
        val cleric = theClericAt(2, budget = Actor.Budget(action = false, bonusAction = true, reaction = true))
        val fight = theClericFacing(aGoblin() to Square(5, 3), cleric = cleric)
        val expected = emptyList<Option>()

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the turn's slot spent does not stop the sparks`() {
        // Given
        val cleric = theClericAt(2).copy(usedThisTurn = listOf(Actor.TurnMark.of("slotSpent")))
        val fight = theClericFacing(aGoblin() to Square(5, 3), cleric = cleric)
        val expected = AT_THE_GOBLIN

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hurt ally beside the cleric is offered the healing spark before the goblin its sparks`() {
        // Given
        val fight = theClericFacing(anAlly(hp = 3) to Square(6, 5), aGoblin() to Square(5, 3))
        val expected = listOf(THE_SPARK_ON_ITSELF, divineSparkOption(ALLY, 3), radiantSparkOption(GOBLIN), necroticSparkOption(GOBLIN))

        // When
        val actual = sparksOffered(fight)

        // Then
        assertEquals(expected, actual)
    }
}
