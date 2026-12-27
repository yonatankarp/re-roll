package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Standing up from Prone, offered first among the tactics while half the creature's speed, rounded up to the square, is
// left to spend (or it has no square to spend it on), and spending it. The fighter on 5,5 knocked Prone and a goblin
// warrior beside it on 5,4, the first creature's turn.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option
private val AT_THE_GOBLIN =
    listOf("weapon:srd52:item/longsword", "weapon:srd52:item/shortbow").map { attackOption(it, GOBLIN, "unhurt") } +
        SECOND_WIND_OPTION + attackOption("unarmed-strike", GOBLIN, "unhurt")
private val AT_THE_FIGHTER = listOf("monster:0", "monster:1").map { attackOption(it, PLAYER, "12 HP") }

private fun aProneFighter(vararg more: Condition) =
    thePlayer(SRD_FIGHTER, effects = (listOf(Condition.Prone) + more).map { given(it, by = GOBLIN) })

private fun aProneFighterBesideAGoblin(moved: Int = 0): DndState =
    anArena(aProneFighter() to Square(5, 5), aGoblin() to Square(5, 4)).standing(PLAYER, Square(5, 5), moved)

class StandUpTest {
    @Test
    fun `a prone fighter is offered to stand up for half its speed first among its tactics`() {
        // Given
        val fight = aProneFighterBesideAGoblin()
        val expected = AT_THE_GOBLIN + moveOption(30) + standUpOption(15) + THE_PLAYERS_TACTICS + studyOption(GOBLIN) +
            grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone fighter with just half its speed left may still stand up`() {
        // Given
        val fight = aProneFighterBesideAGoblin(moved = 15)
        val expected = AT_THE_GOBLIN + moveOption(15) + standUpOption(15) + THE_PLAYERS_TACTICS + studyOption(GOBLIN) +
            grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone fighter with less than half its speed left may not stand up`() {
        // Given
        val fight = aProneFighterBesideAGoblin(moved = 16)
        val expected = AT_THE_GOBLIN + moveOption(14) + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone fighter held in place may not stand up`() {
        // Given
        val fight = anArena(aProneFighter(Condition.Grappled) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = AT_THE_GOBLIN + DODGE_OPTION + escapeOption(GOBLIN, 9) + DISENGAGE_OPTION + studyOption(GOBLIN) +
            grapplingAndShoving(GOBLIN) +
            PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone fighter with no square may stand up whatever it has left`() {
        // Given
        val fight = anArena(aProneFighter() to Square(5, 5), aGoblin() to Square(5, 4)).withoutSquare(PLAYER)
        val expected = AT_THE_GOBLIN + standUpOption(15) + THE_PLAYERS_TACTICS + studyOption(GOBLIN) +
            grapplingAndShoving(GOBLIN, away = false) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone goblin is offered to stand up before its bonus action's tactics`() {
        // Given
        val prone = aGoblin(effects = listOf(given(Condition.Prone, by = PLAYER)))
        val fight = anArena(prone to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = AT_THE_FIGHTER + moveOption(30) + standUpOption(15) + A_GOBLINS_TACTICS + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a prone goblin that walks 5 feet stands up for 5 feet, half its speed rounded up`() {
        // Given
        val prone = aSlowGoblin().copy(effects = listOf(given(Condition.Prone, by = PLAYER)))
        val fight = anArena(prone to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = AT_THE_FIGHTER + standUpOption(5) + BONUS_DISENGAGE_OPTION + dashOption(5) + DODGE_OPTION + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `standing up ends prone and spends the feet where the fighter stands, and the turn goes on`() {
        // Given
        val expected = listOf(
            Occurrence.Own(DndEvent.ConditionRemoved(PLAYER, Condition.Prone)),
            Occurrence.Own(DndEvent.Moved(PLAYER, Square(5, 5), 15)),
        ) to emptyList<Next<DndFrame, DndResume>>()

        // When
        val actual = aProneFighterBesideAGoblin().taking(PLAYER, TurnChoice.StandUp(15))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `standing up ends prone however many effects made the fighter prone`() {
        // Given
        val twice = thePlayer(
            SRD_FIGHTER,
            effects = listOf(given(Condition.Prone, by = GOBLIN), given(Condition.Prone, by = PLAYER)),
        )
        val fight = anArena(twice to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = false

        // When
        val actual = fight.after(fight.taking(PLAYER, TurnChoice.StandUp(15)).first).player.has(Condition.Prone)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with no square stands up spending nothing`() {
        // Given
        val fight = anArena(aProneFighter() to Square(5, 5), aGoblin() to Square(5, 4)).withoutSquare(PLAYER)
        val expected = listOf(Occurrence.Own(DndEvent.ConditionRemoved(PLAYER, Condition.Prone)))

        // When
        val actual = fight.taking(PLAYER, TurnChoice.StandUp(15)).first

        // Then
        assertEquals(expected, actual)
    }
}
