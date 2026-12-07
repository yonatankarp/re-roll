package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// The ally to stabilise, and the ally that makes helping against a foe worth it, wherever it stands among three: the
// fighter on 5,5 with three allies (on 5,6, 4,6 and 6,6 beside it, or far off), and a goblin warrior.

private val PASS = TurnChoice.Pass.option
private val MOVE = moveOption(30)
private val SHOOTING_THE_FAR_GOBLIN = attackOption("weapon:srd52:item/shortbow", GOBLIN, "unhurt")
private val AT_THE_GOBLIN =
    listOf("weapon:srd52:item/longsword", "weapon:srd52:item/shortbow").map { attackOption(it, GOBLIN, "unhurt") } +
        SECOND_WIND_OPTION + attackOption("unarmed-strike", GOBLIN, "unhurt")

/** The fighter with [allies] beside it on 5,6, 4,6 and 6,6, and a goblin 50 feet off. */
private fun theFighterBeside(vararg allies: Actor) = anArena(
    thePlayer(SRD_FIGHTER) to Square(5, 5), allies[0] to Square(5, 6), allies[1] to Square(4, 6),
    allies[2] to Square(6, 6), aGoblin() to Square(15, 15),
)

/** The tactics offered when the dying ally is [dying] and the others, standing, are [standing]. */
private fun stabilisingThenHelping(dying: Option, vararg standing: Option) =
    listOf(SHOOTING_THE_FAR_GOBLIN, SECOND_WIND_OPTION, MOVE, dashOption(), DODGE_OPTION, dying, DISENGAGE_OPTION, studyOption(GOBLIN)) +
        standing + PASS

class HelpAmongAlliesTest {
    @Test
    fun `the dying ally first of three is the one offered to stabilise`() {
        // Given
        val fight = theFighterBeside(anAlly(hp = 0), anAlly(ALLY_2), anAlly(ALLY_3))
        val expected = stabilisingThenHelping(stabiliseOption(ALLY), helpCheckOption(ALLY_2), helpCheckOption(ALLY_3))

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dying ally second of three is the one offered to stabilise`() {
        // Given
        val fight = theFighterBeside(anAlly(), anAlly(ALLY_2, hp = 0), anAlly(ALLY_3))
        val expected = stabilisingThenHelping(stabiliseOption(ALLY_2), helpCheckOption(ALLY), helpCheckOption(ALLY_3))

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dying ally third of three is the one offered to stabilise`() {
        // Given
        val fight = theFighterBeside(anAlly(), anAlly(ALLY_2), anAlly(ALLY_3, hp = 0))
        val expected = stabilisingThenHelping(stabiliseOption(ALLY_3), helpCheckOption(ALLY), helpCheckOption(ALLY_2))

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one ally still standing, last of three and far off, makes helping against the goblin worth it`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly(hp = 0) to Square(15, 16), anAlly(ALLY_2, hp = 0) to Square(16, 16),
            anAlly(ALLY_3) to Square(20, 20), aGoblin() to Square(5, 4),
        )
        val expected = AT_THE_GOBLIN + MOVE + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + helpAttackOption(GOBLIN) +
            grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `one ally still standing, first of three and far off, makes helping against the goblin worth it`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), anAlly() to Square(20, 20), anAlly(ALLY_2, hp = 0) to Square(15, 16),
            anAlly(ALLY_3, hp = 0) to Square(16, 16), aGoblin() to Square(5, 4),
        )
        val expected = AT_THE_GOBLIN + MOVE + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + helpAttackOption(GOBLIN) +
            grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }
}
