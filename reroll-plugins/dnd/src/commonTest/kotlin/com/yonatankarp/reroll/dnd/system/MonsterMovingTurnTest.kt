package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// A monster with nothing to attack: with its action left it moves when a step brings it nearer a foe it can hurt,
// Dashing with its Bonus Action first when the step would still leave every foe out of reach; with no movement left
// it Dashes with its action toward foes still standing, and after a Dash it walks on.

private val PLAYER = ActorId.PLAYER
private val DASH = Option.Id("tactic:dash")
private val BONUS_DASH = Option.Id("tactic:bonus-dash")
private val DODGE = Option.Id("tactic:dodge")

/** The goblin whose scimitar reaches 10 feet, on 5, 0, and the fighter on 5, [row]. */
private fun aPikeGoblinFacingTheFighter(row: Int, pike: Actor = aPikeGoblin()) =
    anArena(pike to Square(5, 0), thePlayer(SRD_FIGHTER) to Square(5, row))

/** The goblin able to Dash with its Bonus Action on 0, 0, and the fighter on [square]. */
private fun aSwiftGoblinFacingTheFighter(square: Square, swift: Actor = aSwiftGoblin()) =
    anArena(swift to Square(0, 0), thePlayer(SRD_FIGHTER) to square)

class MonsterMovingTurnTest {
    @Test
    fun `a goblin with no foe in reach moves`() {
        // Given
        val expected = MOVE_ANSWER

        // When
        val actual = aPikeGoblinFacingTheFighter(12).policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an archer with the fighter in range shoots rather than move`() {
        // Given
        val fight = anArena(anArcherGoblin() to Square(5, 0), thePlayer(SRD_FIGHTER) to Square(5, 12))
        val expected = Option.Id("monster:0|player")

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with no foe standing ends its turn`() {
        // Given
        val fight = anArena(aPikeGoblin() to Square(5, 0), thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 12))
        val expected = PASS_ANSWER

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with no attack at all has nothing to step toward and ends its turn`() {
        // Given
        val fight = anArena(aGoblin(statBlock = testMonster("unarmed")) to Square(5, 0), thePlayer(SRD_FIGHTER) to Square(5, 12))
        val expected = PASS_ANSWER

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with its action spent does not move toward a foe`() {
        // Given
        val fight = aPikeGoblinFacingTheFighter(12, aPikeGoblin().copy(budget = ACTION_SPENT))
        val expected = PASS_ANSWER

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin out of movement dashes toward the fighter`() {
        // Given
        val fight = aPikeGoblinFacingTheFighter(25).havingMoved(30)
        val expected = DASH

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin out of movement does not dash with no foe standing`() {
        // Given
        val fight = anArena(aPikeGoblin() to Square(5, 0), thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 25)).havingMoved(30)
        val expected = PASS_ANSWER

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beside the dying fighter does not dodge`() {
        // Given
        val fight = anArena(aPikeGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5))
        val expected = PASS_ANSWER

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that dashed walks on with its action spent`() {
        // Given
        val dashed = aPikeGoblin().copy(budget = ACTION_SPENT, effects = listOf(tookThe(Tactic.Dash, GOBLIN)))
        val fight = aPikeGoblinFacingTheFighter(25, dashed).havingMoved(30)
        val expected = MOVE_ANSWER

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin far off dashes with its bonus action when a step leaves the fighter out of range`() {
        // Given
        val expected = BONUS_DASH

        // When
        val actual = aSwiftGoblinFacingTheFighter(Square(25, 25)).policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin a step from range moves without dashing`() {
        // Given
        val expected = MOVE_ANSWER

        // When
        val actual = aSwiftGoblinFacingTheFighter(Square(20, 20)).policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin far off with its bonus action spent moves`() {
        // Given
        val fight = aSwiftGoblinFacingTheFighter(Square(25, 25), aSwiftGoblin().copy(budget = BONUS_ACTION_SPENT))
        val expected = MOVE_ANSWER

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin charmed by the only foe beside it dodges`() {
        // Given
        val charmed = aPikeGoblin().copy(effects = listOf(given(Condition.Charmed, by = PLAYER)))
        val fight = anArena(charmed to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = DODGE

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin charmed by a foe 10 feet off does not dodge`() {
        // Given
        val charmed = aPikeGoblin().copy(effects = listOf(given(Condition.Charmed, by = PLAYER)))
        val fight = anArena(charmed to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 6))
        val expected = PASS_ANSWER

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin charmed by both its foes dodges beside the one last in the order`() {
        // Given
        val ally = ActorId("a")
        val charmed = aPikeGoblin().copy(effects = listOf(given(Condition.Charmed, by = ally), given(Condition.Charmed, by = PLAYER)))
        val fight = anArena(charmed to Square(5, 4), anAlly(ally) to Square(5, 20), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = DODGE

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
