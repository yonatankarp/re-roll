package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Who may Hide: one not hidden already, from whom each foe still standing is Blinded or sees it only from behind at
// least Three-Quarters Cover. The player Hides with its action, after Disengage; a goblin with Nimble Escape's Bonus
// Action. The fighter on 5,5 and a goblin warrior beside it on 5,4, the first creature's turn.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option
private val AT_THE_GOBLIN =
    listOf("weapon:srd52:item/longsword", "weapon:srd52:item/shortbow").map { attackOption(it, GOBLIN, "unhurt") } +
        SECOND_WIND_OPTION + attackOption("unarmed-strike", GOBLIN, "unhurt")
private val AT_THE_FIGHTER = listOf("monster:0", "monster:1").map { attackOption(it, PLAYER, "12 HP") }
private val A_WALL_DOWN_COLUMN_3 = terrainOf(List(30) { ".".repeat(30) }.marked('#', *(0..4).map { Square(3, it) }.toTypedArray()))

private fun aBlindedGoblin(id: ActorId = GOBLIN) = aGoblin(id, effects = listOf(given(Condition.Blinded, by = PLAYER)))

private fun atThreeGoblins(key: String) = listOf(GOBLIN, GOBLIN_2, GOBLIN_3).map { attackOption(key, it, "unhurt") }

private val AT_THREE_GOBLINS = atThreeGoblins("weapon:srd52:item/longsword") +
    atThreeGoblins("weapon:srd52:item/shortbow") + SECOND_WIND_OPTION + atThreeGoblins("unarmed-strike")

/** The fighter on 5,5 with three goblins beside it, on 5,4, 6,4 and 4,4 in turn. */
private fun theFighterAmong(first: Actor, second: Actor, third: Actor) = anArena(
    thePlayer(SRD_FIGHTER) to Square(5, 5), first to Square(5, 4), second to Square(6, 4), third to Square(4, 4),
)

private fun theFighterHidden() = thePlayer(SRD_FIGHTER, effects = hiding(PLAYER))

private fun aBlindedFighter(): Actor = thePlayer(SRD_FIGHTER, effects = listOf(given(Condition.Blinded, by = GOBLIN)))

class HideChoiceTest {
    @Test
    fun `the fighter beside a blinded goblin may hide, after disengaging`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aBlindedGoblin() to Square(5, 4))
        val expected = AT_THE_GOBLIN + moveOption(30) + THE_PLAYERS_TACTICS + HIDE_OPTION + studyOption(GOBLIN) +
            grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter with no foe standing may hide`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(hp = 0) to Square(5, 4))
        val expected = listOf(SECOND_WIND_OPTION, moveOption(30)) + THE_PLAYERS_TACTICS + HIDE_OPTION + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter behind half cover may not hide`() {
        // Given
        val half = terrainOf(List(30) { ".".repeat(30) }.marked('h', Square(3, 2)))
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(1, 2), aGoblin() to Square(5, 2), terrain = half)
        val expected = listOf(attackOption("weapon:srd52:item/shortbow", GOBLIN, "unhurt"), SECOND_WIND_OPTION, moveOption(30)) +
            THE_PLAYERS_TACTICS + studyOption(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter behind a wall from the goblin may hide`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(1, 2), aGoblin() to Square(5, 2), terrain = A_WALL_DOWN_COLUMN_3,
        )
        val expected = listOf(SECOND_WIND_OPTION, moveOption(30)) + THE_PLAYERS_TACTICS + HIDE_OPTION + studyOption(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter behind a wall from one goblin but seen by another may not hide`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(1, 2), aGoblin() to Square(5, 2), aGoblin(GOBLIN_2) to Square(1, 8),
            terrain = A_WALL_DOWN_COLUMN_3,
        )
        val expected = listOf(attackOption("weapon:srd52:item/shortbow", GOBLIN_2, "unhurt"), SECOND_WIND_OPTION, moveOption(30)) +
            THE_PLAYERS_TACTICS + studyOption(GOBLIN) + studyOption(GOBLIN_2) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter seen by a goblin that is not blinded may not hide`() {
        // Given
        val fight = anArena(
            thePlayer(SRD_FIGHTER) to Square(5, 5), aBlindedGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(9, 9),
        )
        val expected = AT_THE_GOBLIN.take(2) + attackOption("weapon:srd52:item/shortbow", GOBLIN_2, "unhurt") +
            AT_THE_GOBLIN.drop(2) + moveOption(30) + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + studyOption(GOBLIN_2) + grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter already hidden may not hide again`() {
        // Given
        val fight = anArena(theFighterHidden() to Square(5, 5), aBlindedGoblin() to Square(5, 4))
        val expected = AT_THE_GOBLIN + moveOption(30) + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter with no square may not hide from a goblin with one`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4)).withoutSquare(PLAYER)
        val expected = AT_THE_GOBLIN + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + grapplingAndShoving(GOBLIN, away = false) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an ally the rules play may not hide`() {
        // Given
        val fight = anArena(
            anAlly() to Square(5, 6), thePlayer(SRD_FIGHTER) to Square(9, 9), aBlindedGoblin() to Square(5, 5),
        )
        val expected = listOf(secondWindOption(ALLY), attackOption("unarmed-strike", GOBLIN, "unhurt"), moveOption(30)) +
            THE_PLAIN_TACTICS + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beside a blinded fighter may hide with its bonus action`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), aBlindedFighter() to Square(5, 5))
        val expected = AT_THE_FIGHTER + moveOption(30) + BONUS_DISENGAGE_OPTION + BONUS_HIDE_OPTION + THE_PLAIN_TACTICS + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin already hidden may not hide again`() {
        // Given
        val hidden = aGoblin(effects = hiding(GOBLIN))
        val fight = anArena(hidden to Square(5, 4), aBlindedFighter() to Square(5, 5))
        val expected = AT_THE_FIGHTER + moveOption(30) + A_GOBLINS_TACTICS + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with its action spent may still hide with its bonus action`() {
        // Given
        val fight = anArena(aGoblin().copy(budget = ACTION_SPENT) to Square(5, 4), aBlindedFighter() to Square(5, 5))
        val expected = listOf(moveOption(30), BONUS_DISENGAGE_OPTION, BONUS_HIDE_OPTION, PASS)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter seen by the first of three goblins, the others blinded, may not hide`() {
        // Given
        val fight = theFighterAmong(aGoblin(), aBlindedGoblin(GOBLIN_2), aBlindedGoblin(GOBLIN_3))
        val expected = AT_THREE_GOBLINS + moveOption(30) + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + studyOption(GOBLIN_2) + studyOption(GOBLIN_3) +
            grapplingAndShoving(GOBLIN) + grapplingAndShoving(GOBLIN_2) + grapplingAndShoving(GOBLIN_3) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter seen by the second of three goblins, the others blinded, may not hide`() {
        // Given
        val fight = theFighterAmong(aBlindedGoblin(), aGoblin(GOBLIN_2), aBlindedGoblin(GOBLIN_3))
        val expected = AT_THREE_GOBLINS + moveOption(30) + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + studyOption(GOBLIN_2) + studyOption(GOBLIN_3) +
            grapplingAndShoving(GOBLIN) + grapplingAndShoving(GOBLIN_2) + grapplingAndShoving(GOBLIN_3) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter seen by the third of three goblins, the others blinded, may not hide`() {
        // Given
        val fight = theFighterAmong(aBlindedGoblin(), aBlindedGoblin(GOBLIN_2), aGoblin(GOBLIN_3))
        val expected = AT_THREE_GOBLINS + moveOption(30) + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + studyOption(GOBLIN_2) + studyOption(GOBLIN_3) +
            grapplingAndShoving(GOBLIN) + grapplingAndShoving(GOBLIN_2) + grapplingAndShoving(GOBLIN_3) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }
}
