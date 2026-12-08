package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What a fight asks of whoever's turn it is: a dying creature rolls its Death Saving Throw, and anyone else may only
// attack, move where it can, or end its turn. A creature is named by its id.

private val PLAYER = ActorId.PLAYER
private val PASS = listOf(TurnChoice.Pass.option)
private val DEATH_SAVE = listOf(TurnChoice.DeathSave.option)

private fun DndState.question() = THE_RULES.nextDecision(this)?.question()

class TurnDecisionTest {
    @Test
    fun `on the player's turn it may strike the goblin, take a tactic or end its turn`() {
        // Given: neither has a square, so they stand 0 feet apart, and the fighter here carries nothing
        val fight = aFight(fighter(PLAYER), goblin())
        val strike = attackOption("unarmed-strike", GOBLIN, "unhurt")
        val expected = Question(
            "dnd5.5e:turn:player:1:ab0", PLAYER, "Round 1: player's turn (12 HP).",
            listOf(SECOND_WIND_OPTION, strike) + THE_PLAYERS_TACTICS + studyOption(GOBLIN) + grapplingAndShoving(GOBLIN, away = false) + PASS,
        )

        // When
        val actual = fight.question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on a goblin's turn in round 2 it may attack the player, take a tactic or end its turn`() {
        // Given
        val fight = aFight(fighter(PLAYER), goblin(), index = 1, round = 2)
        val scimitar = attackOption("monster:0", PLAYER, "12 HP")
        val shortbow = attackOption("monster:1", PLAYER, "12 HP")
        val expected = Question(
            "dnd5.5e:turn:goblin:2:ab0", GOBLIN, "Round 2: goblin's turn (10 HP).",
            listOf(scimitar, shortbow) + A_GOBLINS_TACTICS + PASS,
        )

        // When
        val actual = fight.question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dying player is asked to roll its death saving throw`() {
        // Given
        val fight = aFight(fighter(PLAYER, hp = 0, successes = 1, failures = 2), goblin())
        val expected = Question("dnd5.5e:deathSave:player:1", PLAYER, "player is dying.", DEATH_SAVE)

        // When
        val actual = fight.question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stable player whose turn it is still rolls a death saving throw`() {
        // Given
        val fight = aFight(fighter(PLAYER, hp = 0, successes = 3), goblin())
        val expected = Question("dnd5.5e:deathSave:player:1", PLAYER, "player is dying.", DEATH_SAVE)

        // When
        val actual = fight.question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a stunned player may only end its turn`() {
        // Given
        val fight = aFight(fighter(PLAYER, effects = listOf(conditioned(Condition.Stunned))), goblin())
        val expected = Question("dnd5.5e:turn:player:1:ab0", PLAYER, "Round 1: player's turn (12 HP).", PASS)

        // When
        val actual = fight.question()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a turn whose action is spent is told apart from one whose bonus action is`() {
        // Given
        val noAction = aFight(fighter(PLAYER, budget = Actor.Budget(false, true, true)), goblin())
        val noBonus = aFight(fighter(PLAYER, budget = Actor.Budget(true, false, true)), goblin())
        val expected = listOf("dnd5.5e:turn:player:1:b0", "dnd5.5e:turn:player:1:a0")

        // When
        val actual = listOf(noAction, noBonus).map { it.question()?.id }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `out of a fight a player with a character is asked nothing`() {
        // Given
        val fighter = aRunAs(SRD_FIGHTER)

        // When
        val actual = fighter.question()

        // Then
        assertNull(actual)
    }

    @Test
    fun `the policy has an ally with nothing to hand strike the goblin with its bare hands`() {
        // Given
        val fight = aFight(fighter(PLAYER), fighter(ALLY), goblin(), index = 1)
        val turn = requireNotNull(THE_RULES.nextDecision(fight))
        val expected = Option.Id("unarmed-strike|goblin")

        // When
        val actual = THE_RULES.decidePolicy(turn, fight, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the policy rolls a dying ally's death saving throw`() {
        // Given
        val fight = aFight(fighter(PLAYER), fighter(ALLY, hp = 0), goblin(), index = 1)
        val turn = requireNotNull(THE_RULES.nextDecision(fight))
        val expected = TurnChoice.DeathSave.option.id

        // When
        val actual = THE_RULES.decidePolicy(turn, fight, noDice())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an answer the turn does not offer is refused`() {
        // Given
        val turn = requireNotNull(THE_RULES.nextDecision(aFight(fighter(PLAYER), goblin())))
        val expected = "Not a choice this turn: deathSave"

        // When
        val actual = kotlin.test.assertFailsWith<IllegalArgumentException> {
            turn.resume.answered(TurnChoice.DeathSave.option.id)
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
