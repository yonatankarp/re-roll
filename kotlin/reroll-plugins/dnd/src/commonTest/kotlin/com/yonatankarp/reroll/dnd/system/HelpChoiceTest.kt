package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Whom a turn offers to help. The player alone Helps: with an ally still standing, a foe within 5 feet for the next
// attack against it, then an ally within 5 feet with its next check. Anyone with its action may make a dying ally
// within 5 feet Stable, offered after Dodge. The fighter on 5,5 and a goblin warrior on 5,4, the first creature's
// turn.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option
private val MOVE = moveOption(30)
private val AT_THE_GOBLIN =
    listOf("weapon:srd52:item/longsword", "weapon:srd52:item/shortbow").map { attackOption(it, GOBLIN, "unhurt") } +
        SECOND_WIND_OPTION + attackOption("unarmed-strike", GOBLIN, "unhurt")

class HelpChoiceTest {
    @Test
    fun `the fighter beside a goblin and an ally may help against the goblin or help the ally, after its other tactics`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly() to Square(5, 6), aGoblin() to Square(5, 4))
        val expected = AT_THE_GOBLIN + MOVE + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + helpAttackOption(GOBLIN) + helpCheckOption(ALLY) +
            grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter with an ally far off may still help against the goblin beside it`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly() to Square(15, 15), aGoblin() to Square(5, 4))
        val expected = AT_THE_GOBLIN + MOVE + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + helpAttackOption(GOBLIN) +
            grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter beside two goblins and two allies may help against each goblin, then help each ally`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly() to Square(5, 6), anAlly(ALLY_2) to Square(4, 6),
            aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(6, 4),
        )
        fun atBoth(key: String) = listOf(GOBLIN, GOBLIN_2).map { attackOption(key, it, "unhurt") }
        val attacks = atBoth("weapon:srd52:item/longsword") + atBoth("weapon:srd52:item/shortbow") + SECOND_WIND_OPTION +
            atBoth("unarmed-strike")
        val helps = listOf(helpAttackOption(GOBLIN), helpAttackOption(GOBLIN_2), helpCheckOption(ALLY), helpCheckOption(ALLY_2))
        val expected = attacks + MOVE + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + studyOption(GOBLIN_2) + helps +
            grapplingAndShoving(GOBLIN) + grapplingAndShoving(GOBLIN_2) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin at 0 hit points beside the fighter is no one to help against`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly() to Square(5, 6), aGoblin(hp = 0) to Square(5, 4),
            aGoblin(GOBLIN_2) to Square(9, 9),
        )
        val expected = listOf(attackOption("weapon:srd52:item/shortbow", GOBLIN_2, "unhurt"), SECOND_WIND_OPTION, MOVE) +
            THE_PLAYERS_TACTICS + studyOption(GOBLIN_2) + helpCheckOption(ALLY) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter beside a dying ally may make it stable after dodging, and has no one standing to help`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly(hp = 0) to Square(5, 6), aGoblin() to Square(5, 4))
        val expected = AT_THE_GOBLIN + MOVE + dashOption() + DODGE_OPTION + stabiliseOption(ALLY) + DISENGAGE_OPTION + studyOption(GOBLIN) +
            grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying ally 10 feet off is out of reach to make stable`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly(hp = 0) to Square(5, 7), aGoblin() to Square(5, 4))
        val expected = AT_THE_GOBLIN + MOVE + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stable ally needs no stabilising`() {
        // Given
        val stable = fighter(ALLY, hp = 0, successes = 3)
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), stable to Square(5, 6), aGoblin() to Square(5, 4))
        val expected = AT_THE_GOBLIN + MOVE + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead ally is beyond stabilising`() {
        // Given
        val dead = fighter(ALLY, hp = 0, failures = 3)
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), dead to Square(5, 6), aGoblin() to Square(5, 4))
        val expected = AT_THE_GOBLIN + MOVE + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally the rules play may make the dying player stable`() {
        // Given
        val fight = anArena(
            anAlly() to Square(5, 6), thePlayer(SRD_FIGHTER, hp = 0) to Square(5, 5), aGoblin() to Square(15, 15),
        )
        val expected = listOf(secondWindOption(ALLY), MOVE) + THE_PLAIN_TACTICS + stabiliseOption(PLAYER) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its action spent the fighter may not make a dying ally stable`() {
        // Given
        val spent = thePlayer(SRD_FIGHTER).copy(budget = ACTION_SPENT)
        val fight = anArena(spent to Square(5, 5), anAlly(hp = 0) to Square(5, 6), aGoblin() to Square(5, 4))
        val expected = listOf(SECOND_WIND_OPTION, MOVE, PASS)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `stabilising comes before hiding`() {
        // Given
        val blinded = aGoblin(effects = listOf(given(Condition.Blinded, by = PLAYER)))
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly(hp = 0) to Square(5, 6), blinded to Square(5, 4))
        val expected = AT_THE_GOBLIN + MOVE + dashOption() + DODGE_OPTION + stabiliseOption(ALLY) + DISENGAGE_OPTION +
            HIDE_OPTION + studyOption(GOBLIN) + grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }
}
