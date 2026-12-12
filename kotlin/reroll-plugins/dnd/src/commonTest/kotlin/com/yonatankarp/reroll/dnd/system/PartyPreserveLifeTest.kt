package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.feature.PRESERVE_LIFE
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Preserve Life by the party's policy: weighed as if each of the most it may heal of the Bloodied in reach got all 15
// Hit Points ([healWorth]), less a little for the use of Channel Divinity, against Divine Spark and the rest; given up
// to make a dying friend beside it stable, as a feature used with the action on another is; and whom it then picks, one
// by one. The level 3 Life cleric pregen as a companion on 5,5 with its slots spent unless the test
// says otherwise, a goblin warrior beside it on 5,4, and the fighter pregen as the player on 6,5.

private val PLAYER = ActorId.PLAYER

private val PRESERVING_LIFE = Option.Id("feature:srd52:feature/preserve-life:0|pick")
private val SPARKING_THE_PLAYER = Option.Id("feature:srd52:feature/channel-divinity:0|player")
private val A_RADIANT_SPARK_AT_THE_GOBLIN = Option.Id("feature:srd52:feature/channel-divinity:1|goblin")
private val HEALING_WORD_ON_THE_PLAYER_WITH_A_LEVEL_2_SLOT = Option.Id("spell:srd52:spell/healing-word|player|2")

private val SLOTS_SPENT = slotsSpent(1 to 4, 2 to 2)

private val THE_COMPANIONS_PRESERVE_LIFE =
    TurnChoice.UseFeature(ALLY, PRESERVE_LIFE.id, 0, "Preserve Life", TurnChoice.UseFeature.Aim.Choose(20))

/** The fight: the Life cleric companion [cleric] on 5,5, a goblin on 5,4, the fighter player on 6,5 at [playerHp]. */
private fun theFight(cleric: Actor = aClericCompanion(spent = SLOTS_SPENT), playerHp: Int? = null) =
    theCompanionAmong(cleric, aGoblin() to Square(5, 4), playerAt = Square(6, 5), playerHp = playerHp)

private val DYING_CLERIC = ActorId("cleric-1")
private val ANOTHER_DYING_CLERIC = ActorId("cleric-2")
private val THE_WEAKEST = ActorId("ally-2")

/** The Life cleric as the player at 20, two dying clerics of 24 Hit Points on 6,5 and 7,5, an ally at 3 on 5,6, and a goblin. */
private fun twoDyingClerics() = anArena(
    theLifeCleric(hp = 20) to Square(5, 5),
    aClericCompanion(DYING_CLERIC, hp = 0) to Square(6, 5),
    aClericCompanion(ANOTHER_DYING_CLERIC, hp = 0) to Square(7, 5),
    anAlly(hp = 3) to Square(5, 6),
    aGoblin() to Square(5, 3),
)

/** The Life cleric as the player at 10, an ally at 5 on 6,5, another at 2 on 7,5, and a goblin. */
private fun threeStandingBloodied() = anArena(
    theLifeCleric(hp = 10) to Square(5, 5),
    anAlly(hp = 5) to Square(6, 5),
    anAlly(THE_WEAKEST, hp = 2) to Square(7, 5),
    aGoblin() to Square(5, 3),
)

/** What the rules pick next for the player choosing whom Preserve Life heals, having [picked] those. */
private fun DndState.picking(picked: List<ActorId> = emptyList()): Option.Id =
    PARTY_RULES.decidePolicy(askedBy(choosingWhomToPreserve(picked)), this, noDice())

class PartyPreserveLifeTest {
    @Test
    fun `with itself and the player bloodied it is worth each healed by all of it, less the use`() {
        // Given
        val fight = theFight(aClericCompanion(hp = 8, spent = SLOTS_SPENT), playerHp = 3)
        val expected = 5.857552734375001

        // When
        val actual = fight.worthOfTheTurns(THE_COMPANIONS_PRESERVE_LIFE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with itself and the player bloodied it preserves life`() {
        // Given
        val fight = theFight(aClericCompanion(hp = 8, spent = SLOTS_SPENT), playerHp = 3)
        val expected = PRESERVING_LIFE

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with only the player bloodied it is worth healing the player by all of it, less the use`() {
        // Given
        val fight = theFight(playerHp = 3)
        val expected = 5.670052734375001

        // When
        val actual = fight.worthOfTheTurns(THE_COMPANIONS_PRESERVE_LIFE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with only the player bloodied it preserves life rather than spark the player`() {
        // Given
        val fight = theFight(playerHp = 3)
        val expected = PRESERVING_LIFE

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with one use of channel divinity left it still preserves life`() {
        // Given
        val fight = theFight(aClericCompanion(spent = SLOTS_SPENT.plus(CHANNEL_DIVINITY_POOL, 1)), playerHp = 3)
        val expected = PRESERVING_LIFE

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player down it is worth getting it back up, as the spark is`() {
        // Given
        val fight = theFight(playerHp = 0)
        val expected = 10.06149375

        // When
        val actual = fight.worthOfTheTurns(THE_COMPANIONS_PRESERVE_LIFE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player down it sparks the player, offered first of equals`() {
        // Given
        val fight = theFight(playerHp = 0)
        val expected = SPARKING_THE_PLAYER

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player dying beside it, worth preserving life or not, it makes the player stable first`() {
        // Given
        val fight = theFight(aClericCompanion(hp = 8, spent = SLOTS_SPENT), playerHp = 0)
        val expected = Option.Id("tactic:help|player")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter's second wind, taken with its bonus action, comes before making a dying friend stable`() {
        // Given
        val fight = anArena(
            aCompanion(hp = 4) to Square(5, 5),
            aGoblin() to Square(5, 4),
            thePlayer(SRD_FIGHTER) to Square(6, 6),
            aCompanion(ActorId("down"), hp = 0, failures = 1) to Square(4, 5),
        )
        val expected = Option.Id("feature:srd52:feature/second-wind:0|ally")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player dying beside it preserving life is worth more than sparking it`() {
        // Given
        val fight = theFight(aClericCompanion(hp = 8, spent = SLOTS_SPENT), playerHp = 0)
        val expected = 10.24899375

        // When
        val actual = fight.worthOfTheTurns(THE_COMPANIONS_PRESERVE_LIFE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with a fighter dying beside it after a failed save it makes the fighter stable rather than preserve life`() {
        // Given
        val fighter = ActorId("fighter")
        val fight = anArena(
            aClericCompanion(hp = 8, spent = SLOTS_SPENT) to Square(5, 5),
            aGoblin() to Square(5, 4),
            thePlayer(SRD_FIGHTER, hp = 3) to Square(6, 5),
            aCompanion(fighter, hp = 0, failures = 1) to Square(4, 5),
        )
        val expected = Option.Id("tactic:help|fighter")

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player at exactly half it is worth what the spark on it is`() {
        // Given
        val fight = theFight(playerHp = 6)
        val expected = 1.1038007812500008

        // When
        val actual = fight.worthOfTheTurns(THE_COMPANIONS_PRESERVE_LIFE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with the player at exactly half it sparks the goblin`() {
        // Given
        val fight = theFight(playerHp = 6)
        val expected = A_RADIANT_SPARK_AT_THE_GOBLIN

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with only itself bloodied it is worth a little`() {
        // Given
        val fight = theFight(aClericCompanion(hp = 8, spent = SLOTS_SPENT))
        val expected = 0.090046875

        // When
        val actual = fight.worthOfTheTurns(THE_COMPANIONS_PRESERVE_LIFE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with only itself bloodied it sparks the goblin`() {
        // Given
        val fight = theFight(aClericCompanion(hp = 8, spent = SLOTS_SPENT))
        val expected = A_RADIANT_SPARK_AT_THE_GOBLIN

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its slots fresh it casts healing word with a level 2 slot first`() {
        // Given
        val fight = theFight(aClericCompanion(), playerHp = 3)
        val expected = HEALING_WORD_ON_THE_PLAYER_WITH_A_LEVEL_2_SLOT

        // When
        val actual = fight.partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it picks the one standing first, before the dying`() {
        // Given
        val fight = twoDyingClerics()
        val expected = Option.Id("+ally")

        // When
        val actual = fight.picking()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `then the dying, the first in the initiative order`() {
        // Given
        val fight = twoDyingClerics()
        val expected = Option.Id("+cleric-1")

        // When
        val actual = fight.picking(listOf(ALLY))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `then the other dying`() {
        // Given
        val fight = twoDyingClerics()
        val expected = Option.Id("+cleric-2")

        // When
        val actual = fight.picking(listOf(ALLY, DYING_CLERIC))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with every bloodied picked it uses it`() {
        // Given
        val fight = twoDyingClerics()
        val expected = Option.Id("cast")

        // When
        val actual = fight.picking(listOf(ALLY, DYING_CLERIC, ANOTHER_DYING_CLERIC))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of those standing it picks the fewest hit points first`() {
        // Given
        val fight = threeStandingBloodied()
        val expected = Option.Id("+ally-2")

        // When
        val actual = fight.picking()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `then the next fewest`() {
        // Given
        val fight = threeStandingBloodied()
        val expected = Option.Id("+ally")

        // When
        val actual = fight.picking(listOf(THE_WEAKEST))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `then itself`() {
        // Given
        val fight = threeStandingBloodied()
        val expected = Option.Id("+player")

        // When
        val actual = fight.picking(listOf(THE_WEAKEST, ALLY))

        // Then
        assertEquals(expected, actual)
    }
}
