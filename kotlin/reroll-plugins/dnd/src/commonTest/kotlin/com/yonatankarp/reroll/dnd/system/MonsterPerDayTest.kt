package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// An action used so many times a day: a goblin warrior made up with its Scimitar (+4, 1d6 + 2 Slashing) used twice a
// day. Each use spends one of the two; with both spent it is not offered, and nothing gives one back as its turn
// starts. The goblin on 5,4, its turn, beside the fighter (Armor Class 19) on 5,5. Its threat, reckoned free of what it
// spends, leaves its Scimitar out, so it is the Shortbow's, with Disadvantage beside the fighter.

private val PLAYER = ActorId.PLAYER
private val THE_SCIMITARS_USES = Actor.Resource.of("day:scimitar")

private fun theGoblinWithScimitarUsesSpent(spent: Int): DndState {
    val goblin = aGoblin(statBlock = TWICE_A_DAY)
    val uses = if (spent > 0) Actor.Spent(mapOf(THE_SCIMITARS_USES to spent)) else Actor.Spent.Nothing
    return anArena(goblin.copy(spent = uses) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
}

private fun DndState.attacksOffered(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

class MonsterPerDayTest {
    @Test
    fun `with one of its two uses spent the goblin is still offered its scimitar`() {
        // Given
        val expected = listOf("monster:0|player", "monster:1|player")

        // When
        val actual = theGoblinWithScimitarUsesSpent(1).attacksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both its uses spent the goblin is offered only its shortbow`() {
        // Given
        val expected = listOf("monster:1|player")

        // When
        val actual = theGoblinWithScimitarUsesSpent(2).attacksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the scimitar spends a use after the goblin's action`() {
        // Given
        val fight = theGoblinWithScimitarUsesSpent(1)
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(GOBLIN, Actor.Budget.Part.Action)),
            Occurrence.Own(DndEvent.ResourceSpent(GOBLIN, THE_SCIMITARS_USES, 1)),
            reported(GOBLIN, KnownAction.Id.Printed(0), 15, 19, PLAYER, 19, A_HIT),
            Occurrence.Own(DndEvent.Damaged(PLAYER, 5, false, false, DamageType.Slashing)),
        )

        // When
        val answer = requireNotNull(ARENA_RULES.nextDecision(fight)).answered(Option.Id("monster:0|player"))
        val actual = fight.played(answer, 15, 3).events.take(expected.size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin beside the fighter threatens with its scimitar while it has a use, but freely only with its shortbow`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin(statBlock = TWICE_A_DAY) to Square(5, 4))
        val expected = 1.7325000000000002 to 0.51975

        // When
        val goblin = fight.actors.getValue(GOBLIN)
        val actual = fight.threat(goblin, JUDGE_RULEBOOK) to fight.threat(goblin, JUDGE_RULEBOOK, Reckoning.Free)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin's turn starts with nothing given back and nothing rolled`() {
        // Given
        val expected = listOf(Occurrence.Own(DndEvent.TurnAdvanced)) to listOf(6)

        // When
        val dice = ScriptedDice(listOf(6))
        val events = ARENA_RULES.runFrame(DndFrame.EndTurn, theGoblinWithScimitarUsesSpent(1).atTurnOf(PLAYER), dice).events
        val actual = events to dice.left

        // Then
        assertEquals(expected, actual)
    }
}
