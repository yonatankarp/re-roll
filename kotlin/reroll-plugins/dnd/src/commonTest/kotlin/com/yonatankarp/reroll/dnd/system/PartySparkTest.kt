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

// A companion cleric's Radiant and Necrotic sparks by the party's policy: weighed as the share of the foe's Hit Points
// it likely takes, half on a successful Constitution save, less a little for the use of Channel Divinity. The level 2
// cleric pregen as a companion on 5,5 at its 17 Hit Points with its level 1 slots spent, a goblin warrior beside it on
// 5,4, and the fighter pregen as the player on 6,5, at full health.

private val SECOND = ActorId("goblin-2")

private val A_RADIANT_SPARK_AT_THE_GOBLIN = Option.Id("feature:srd52:feature/channel-divinity:1|goblin")
private val A_NECROTIC_SPARK_AT_THE_GOBLIN = Option.Id("feature:srd52:feature/channel-divinity:2|goblin")
private val BLESSING_THE_PARTY = Option.Id("$BLESS_KEY|pick")

/** The level 2 cleric pregen as the companion, having spent [spent]. */
private fun aLevelTwoCleric(spent: Actor.Spent = slotsSpent(1 to 3)) =
    aCompanion(pregen = SRD_CLERIC, build = clericPregen(2).built(), spent = spent)

/** The fight: the cleric on 5,5, [goblin] on 5,4 and anyone [besides], the fighter player beside the cleric at [playerHp]. */
private fun theFight(
    goblin: Actor = aGoblin(),
    vararg besides: Pair<Actor, Square>,
    cleric: Actor = aLevelTwoCleric(),
    playerHp: Int? = null,
) = theCompanionAmong(cleric, goblin to Square(5, 4), *besides, playerAt = Square(6, 5), playerHp = playerHp)

/** The companion's spark of [way] (1 Radiant, 2 Necrotic) at the goblin. */
private fun sparkingTheGoblin(way: Int, kind: String) = TurnChoice.UseFeature(
    ALLY, CHANNEL_DIVINITY.id, way, "Channel Divinity (Divine Spark, $kind)",
    TurnChoice.UseFeature.Aim.At(GOBLIN, TurnChoice.Use.Looks.HitPoints(10)),
)

private val RADIANT = sparkingTheGoblin(1, "Radiant")
private val NECROTIC = sparkingTheGoblin(2, "Necrotic")

class PartySparkTest {
    @Test
    fun `a radiant spark at the goblin is worth the share of its hit points it likely takes, less the use`() {
        // Given
        val fight = theFight()
        val expected = 1.201921875

        // When
        val actual = fight.worthOfTheTurns(RADIANT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at a goblin resisting radiant damage the radiant spark is worth less`() {
        // Given
        val fight = theFight(aGoblin(statBlock = BRIGHT))
        val expected = 0.422296875

        // When
        val actual = fight.worthOfTheTurns(RADIANT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `at a goblin resisting only radiant damage the necrotic spark keeps its worth`() {
        // Given
        val fight = theFight(aGoblin(statBlock = BRIGHT))
        val expected = 1.201921875

        // When
        val actual = fight.worthOfTheTurns(NECROTIC)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin resisting radiant damage takes the necrotic spark`() {
        // Given
        val fight = theFight(aGoblin(statBlock = BRIGHT))
        val expected = A_NECROTIC_SPARK_AT_THE_GOBLIN

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin at 3 hit points is worth sparking all the more`() {
        // Given
        val fight = theFight(aGoblin(hp = 3))
        val expected = 1.8407812500000003

        // When
        val actual = fight.worthOfTheTurns(RADIANT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with two goblins it sparks the first in the order`() {
        // Given
        val fight = theFight(aGoblin(), aGoblin(SECOND) to Square(5, 9))
        val expected = A_RADIANT_SPARK_AT_THE_GOBLIN

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player down the spark at the goblin weighs more, as the goblin's round does`() {
        // Given
        val fight = theFight(playerHp = 0)
        val expected = 1.4423062500000003

        // When
        val actual = fight.worthOfTheTurns(RADIANT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its slots fresh it blesses rather than spark`() {
        // Given
        val fight = theFight(cleric = aLevelTwoCleric(spent = Actor.Spent.Nothing))
        val expected = BLESSING_THE_PARTY

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
