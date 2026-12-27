package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.built
import com.yonatankarp.reroll.dnd.character.clericPregen
import com.yonatankarp.reroll.dnd.feature.CHANNEL_DIVINITY
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A companion cleric's Divine Spark by the party's policy: weighed as healing worked out from the cleric (1d8 plus 3),
// less a little for the use of Channel Divinity, against its sparks at the goblin. The level 2 cleric pregen as a companion on 5,5 at its 17 Hit Points
// unless the test says otherwise (it never sparks itself: Divine Spark heals another creature, #345), a goblin warrior beside it on 5,4, and the fighter pregen as the player on 6,5.

private val PLAYER = ActorId.PLAYER

private val SPARKING_THE_PLAYER = Option.Id("feature:srd52:feature/channel-divinity:0|player")
private val SACRED_FLAME_AT_THE_GOBLIN = Option.Id("spell:srd52:spell/sacred-flame|goblin")
private val A_RADIANT_SPARK_AT_THE_GOBLIN = Option.Id("feature:srd52:feature/channel-divinity:1|goblin")
private val HEALING_WORD_ON_THE_PLAYER = Option.Id("spell:srd52:spell/healing-word|player")
private val ENDING_THE_TURN = Option.Id("pass")

/** Its three level 1 slots spent, and [sparks] of Channel Divinity's two uses. */
private fun slotsAndSparks(sparks: Int = 0) =
    if (sparks == 0) slotsSpent(1 to 3) else slotsSpent(1 to 3).plus(CHANNEL_DIVINITY_POOL, sparks)

/** The level 2 cleric pregen as the companion, at [hp], with [budget] of its turn left, having spent [spent]. */
private fun aLevelTwoCleric(hp: Int = 17, spent: Actor.Spent = Actor.Spent.Nothing, budget: Actor.Budget = Actor.Budget.Whole) =
    aCompanion(pregen = SRD_CLERIC, build = clericPregen(2).built(), hp = hp, spent = spent, budget = budget)

/** The fight: [cleric] on 5,5, a goblin on 5,4, the fighter player on [playerAt] at [playerHp]. */
private fun theFight(cleric: Actor, playerHp: Int? = null, playerAt: Square = Square(6, 5)) =
    theCompanionAmong(cleric, aGoblin() to Square(5, 4), playerAt = playerAt, playerHp = playerHp)

/** The companion's Divine Spark on [target], which has [hp] Hit Points. */
private fun sparking(target: ActorId, hp: Int) = TurnChoice.UseFeature(
    ALLY, CHANNEL_DIVINITY.id, 0, "Channel Divinity (Divine Spark)",
    TurnChoice.UseFeature.Aim.At(target, TurnChoice.Use.Looks.HitPoints(hp)),
)

class PartyChannelDivinityTest {
    @Test
    fun `with the player at 3 and a slot left the cleric casts healing word first`() {
        // Given
        val fight = theFight(aLevelTwoCleric(), playerHp = 3)
        val expected = HEALING_WORD_ON_THE_PLAYER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its slots spent it sparks the player at 3`() {
        // Given
        val fight = theFight(aLevelTwoCleric(spent = slotsAndSparks()), playerHp = 3)
        val expected = SPARKING_THE_PLAYER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one use of channel divinity left it still sparks the player`() {
        // Given
        val fight = theFight(aLevelTwoCleric(spent = slotsAndSparks(1)), playerHp = 3)
        val expected = SPARKING_THE_PLAYER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both uses spent too it calls down sacred flame`() {
        // Given
        val fight = theFight(aLevelTwoCleric(spent = slotsAndSparks(2)), playerHp = 3)
        val expected = SACRED_FLAME_AT_THE_GOBLIN

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it sparks the player back up when it is down`() {
        // Given
        val fight = theFight(aLevelTwoCleric(spent = slotsAndSparks()), playerHp = 0)
        val expected = SPARKING_THE_PLAYER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no one hurt it sparks the goblin`() {
        // Given
        val fight = theFight(aLevelTwoCleric(spent = slotsAndSparks()))
        val expected = A_RADIANT_SPARK_AT_THE_GOBLIN

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hurt itself at 4 it sparks the goblin, never itself`() {
        // Given
        val fight = theFight(aLevelTwoCleric(hp = 4, spent = slotsAndSparks()))
        val expected = A_RADIANT_SPARK_AT_THE_GOBLIN

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `hurt itself at 4 with the player at 3 it sparks the player`() {
        // Given
        val fight = theFight(aLevelTwoCleric(hp = 4, spent = slotsAndSparks()), playerHp = 3)
        val expected = SPARKING_THE_PLAYER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the hurt player 40 feet off, out of reach, it sparks the goblin`() {
        // Given
        val fight = theFight(aLevelTwoCleric(spent = slotsAndSparks()), playerHp = 3, playerAt = Square(5, 13))
        val expected = A_RADIANT_SPARK_AT_THE_GOBLIN

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent it ends its turn`() {
        // Given
        val spentAction = Actor.Budget(action = false, bonusAction = true, reaction = true)
        val fight = theFight(aLevelTwoCleric(spent = slotsAndSparks(), budget = spentAction), playerHp = 3)
        val expected = ENDING_THE_TURN

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the spark on the player at 3 is worth what it keeps it standing through, less the use`() {
        // Given
        val fight = theFight(aLevelTwoCleric(), playerHp = 3)
        val expected = 4.7088017578125

        // When
        val actual = fight.worthOfTheTurns(sparking(PLAYER, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the spark on the player down is worth getting it back up, less the use`() {
        // Given
        val fight = theFight(aLevelTwoCleric(spent = slotsAndSparks()), playerHp = 0)
        val expected = 10.06149375

        // When
        val actual = fight.worthOfTheTurns(sparking(PLAYER, 0))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the spark on the player at full health is worth nothing`() {
        // Given
        val fight = theFight(aLevelTwoCleric(spent = slotsAndSparks()))
        val expected = 0.0

        // When
        val actual = fight.worthOfTheTurns(sparking(PLAYER, 12))

        // Then
        assertEquals(expected, actual)
    }
}
