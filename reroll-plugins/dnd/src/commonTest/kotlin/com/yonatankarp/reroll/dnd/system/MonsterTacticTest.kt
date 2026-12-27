package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The tactics a monster takes: standing up from Prone before anything else, escaping a grapple when there is nothing to
// attack, and hiding with its Bonus Action once it has nothing else to do.

private val PLAYER = ActorId.PLAYER

class MonsterTacticTest {
    @Test
    fun `a prone goblin beside the fighter stands up before attacking`() {
        // Given
        val prone = aGoblin(effects = listOf(given(Condition.Prone, by = PLAYER)))
        val fight = anArena(prone to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = standUpOption().id

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappled goblin beside the fighter attacks rather than escape`() {
        // Given
        val held = aPikeGoblin().copy(effects = listOf(grappledBy(PLAYER)))
        val fight = anArena(held to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = Option.Id("monster:0|player")

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grappled goblin with no foe in reach escapes`() {
        // Given
        val held = aPikeGoblin().copy(effects = listOf(grappledBy(PLAYER)))
        val fight = anArena(held to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 9))
        val expected = escapeOption(PLAYER, dc = 0, source = "tactic:grapple").id

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that has attacked in the open ends its turn`() {
        // Given
        val fight = anArena(aGoblin().copy(budget = ACTION_SPENT) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = PASS_ANSWER

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin that has attacked from behind cover hides with its bonus action`() {
        // Given
        val fight = anArena(
            aGoblin().copy(budget = ACTION_SPENT) to Square(5, 2),
            thePlayer(SRD_FIGHTER) to Square(5, 6),
            terrain = groundWith(threeQuarters = setOf(Square(5, 4))),
        )
        val expected = BONUS_HIDE_OPTION.id

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin hidden already ends its turn`() {
        // Given
        val hidden = aGoblin(effects = hiding(GOBLIN)).copy(budget = ACTION_SPENT)
        val fight = anArena(hidden to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = PASS_ANSWER

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin held by two grapplers escapes the first grapple`() {
        // Given
        val ally = ActorId("a")
        val held = aPikeGoblin().copy(effects = listOf(grappledBy(PLAYER), grappledBy(ally)))
        val fight = anArena(held to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 9), anAlly(ally) to Square(9, 4))
        val expected = escapeOption(PLAYER, dc = 0, source = "tactic:grapple").id

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
