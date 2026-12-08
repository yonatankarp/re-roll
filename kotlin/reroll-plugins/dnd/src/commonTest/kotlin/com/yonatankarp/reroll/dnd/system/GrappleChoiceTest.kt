package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// What a turn offers with an Unarmed Strike and against a grapple. The player alone grapples and shoves, last of its
// tactics: each foe still standing within 5 feet, grappled unless it holds it already, shoved Prone unless Prone,
// shoved away where it can go. Anyone with its action may escape each grapple holding it, one for each grappler and
// source, after Dodge, naming the grappler while it is still in the run. The fighter (DC 13) on 5,5 and a goblin
// warrior (DC 9) on 5,4, the first creature's turn.

private val PLAYER = ActorId.PLAYER
private val GHOST_GRAPPLER = ActorId("ghost")
private val PASS = TurnChoice.Pass.option
private val AT_THE_GOBLIN =
    listOf("weapon:srd52:item/longsword", "weapon:srd52:item/shortbow").map { attackOption(it, GOBLIN, "unhurt") } +
        SECOND_WIND_OPTION + attackOption("unarmed-strike", GOBLIN, "unhurt")
private val AT_THE_FIGHTER = listOf("monster:0", "monster:1").map { attackOption(it, PLAYER, "12 HP") }

class GrappleChoiceTest {
    @Test
    fun `a prone goblin is not offered to shove prone`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(effects = listOf(given(Condition.Prone, by = PLAYER))) to Square(5, 4))
        val expected = AT_THE_GOBLIN + moveOption(30) + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + grappleOption(GOBLIN) +
            shoveAwayOption(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the fighter holds is not offered to grapple again`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(effects = listOf(grappledBy(PLAYER))) to Square(5, 4))
        val expected = AT_THE_GOBLIN + moveOption(30) + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + shoveProneOption(GOBLIN) +
            shoveAwayOption(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin another holds may still be grappled`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(effects = listOf(grappledBy(ALLY))) to Square(5, 4))
        val expected = AT_THE_GOBLIN + moveOption(30) + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin against the grid's edge cannot be shoved away`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 1), aGoblin() to Square(5, 0))
        val expected = AT_THE_GOBLIN + moveOption(30) + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + grapplingAndShoving(GOBLIN, away = false) +
            PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 10 feet off can be neither grappled nor shoved`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 6), aGoblin() to Square(5, 4))
        val expected = listOf(attackOption("weapon:srd52:item/shortbow", GOBLIN, "unhurt"), SECOND_WIND_OPTION, moveOption(30)) +
            THE_PLAYERS_TACTICS + studyOption(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter held twice by the same grapple escapes it once`() {
        // Given
        val held = thePlayer(SRD_FIGHTER, effects = listOf(grappledBy(GOBLIN), grappledBy(GOBLIN)))
        val fight = anArena(held to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = AT_THE_GOBLIN + DODGE_OPTION + escapeOption(GOBLIN, 9, "tactic:grapple") + DISENGAGE_OPTION + studyOption(GOBLIN) +
            grapplingAndShoving(GOBLIN) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter held by two goblins may escape either, in the order they came`() {
        // Given
        val held = thePlayer(SRD_FIGHTER, effects = listOf(grappledBy(GOBLIN), grappledBy(GOBLIN_2)))
        val fight = anArena(held to Square(5, 5), aGoblin() to Square(5, 4), aGoblin(GOBLIN_2) to Square(6, 4))
        fun atBoth(key: String) = listOf(GOBLIN, GOBLIN_2).map { attackOption(key, it, "unhurt") }
        val attacks = atBoth("weapon:srd52:item/longsword") + atBoth("weapon:srd52:item/shortbow") + SECOND_WIND_OPTION +
            atBoth("unarmed-strike")
        val expected = attacks + DODGE_OPTION + escapeOption(GOBLIN, 9, "tactic:grapple") +
            escapeOption(GOBLIN_2, 9, "tactic:grapple") + DISENGAGE_OPTION + studyOption(GOBLIN) + studyOption(GOBLIN_2) + grapplingAndShoving(GOBLIN) +
            grapplingAndShoving(GOBLIN_2) + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a grapple whose grappler is gone is offered as the grapple, unnamed, against dc 10`() {
        // Given
        val held = thePlayer(SRD_FIGHTER, effects = listOf(grappledBy(GHOST_GRAPPLER)))
        val fight = anArena(held to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = Option(
            Option.Id("tactic:escape|ghost|tactic:grapple"),
            "Escape the grapple (Athletics or Acrobatics, DC 10)",
        )

        // When
        val actual = fight.offeredTurn().single { it.id.value.startsWith("tactic:escape") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter held with its action spent may not escape`() {
        // Given
        val held = thePlayer(SRD_FIGHTER, effects = listOf(grappledBy(GOBLIN))).copy(budget = ACTION_SPENT)
        val fight = anArena(held to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = listOf(SECOND_WIND_OPTION, PASS)

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the fighter holds may escape it against the fighter's dc`() {
        // Given
        val fight = anArena(aGoblin(effects = listOf(grappledBy(PLAYER))) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = AT_THE_FIGHTER + BONUS_DISENGAGE_OPTION + DODGE_OPTION +
            escapeOption(PLAYER, 13, "tactic:grapple") + PASS

        // When
        val actual = fight.offeredTurn()

        // Then
        assertEquals(expected, actual)
    }
}
