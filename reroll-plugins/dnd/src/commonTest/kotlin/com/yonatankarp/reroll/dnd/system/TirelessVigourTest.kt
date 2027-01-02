package com.yonatankarp.reroll.dnd.system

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
import kotlin.test.assertNotEquals

// Tireless' Temporary Hit Points in a fight: the ranger of Wisdom 14, its modifier 2, with two uses between Long Rests.

private val PLAYER = ActorId.PLAYER

private const val TIRELESS_OPTION = "feature:srd52:feature/tireless:0|player"

private val USING_TIRELESS = DndFrame.TakeAction(PLAYER, TurnChoice.UseFeature(PLAYER, TIRELESS_VIGOUR.id, 0, "Tireless"))

/** The tireless ranger at [hp], holding [tempHp] Temporary Hit Points, having spent [spent] uses, with [budget] of its turn left. */
private fun aTirelessRanger(hp: Int = 12, tempHp: Int = 0, spent: Int = 0, budget: Actor.Budget = Actor.Budget.Whole): Actor {
    val used = if (spent > 0) usesSpent("tireless" to spent) else Actor.Spent.Nothing
    return aRanger(used).knowing(TIRELESS_VIGOUR).copy(hp = hp, tempHp = tempHp, budget = budget)
}

private fun DndState.usingTireless(face: Int): List<Occurrence<DndEvent>> =
    ARENA_RULES.runFrame(USING_TIRELESS, this, ScriptedDice(listOf(face))).events

/** The [ranger] among four goblins, each one beside it. */
private fun surrounded(ranger: Actor): DndState = anArena(
    ranger to Square(5, 5), aGoblin() to Square(5, 4), aGoblin(goblinNumbered(2)) to Square(4, 5),
    aGoblin(goblinNumbered(3)) to Square(6, 5), aGoblin(goblinNumbered(4)) to Square(5, 6),
)

class TirelessVigourTest {
    @Test
    fun `a ranger's six on the d8 and wisdom of two give it eight temporary hit points for its action and a use`() {
        // Given
        val fight = theRangerBesideTheGoblins(aTirelessRanger())
        val expected = listOf(8, 1, false)

        // When
        val actual = fight.after(fight.usingTireless(face = 6)).actors.getValue(PLAYER)
            .let { listOf(it.tempHp, it.spent[Actor.Resource.of("tireless")], it.budget.action) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `temporary hit points don't add up, the larger number standing`() {
        // Given
        val expected = listOf(5, 9)

        // When
        val actual = listOf(5, 7).map { held ->
            val fight = theRangerBesideTheGoblins(aTirelessRanger(tempHp = held))
            fight.after(fight.usingTireless(face = if (held == 5) 1 else 7)).actors.getValue(PLAYER).tempHp
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `it is offered while a use and the action are left`() {
        // Given
        val rangers = listOf(
            aTirelessRanger(spent = 1), aTirelessRanger(spent = 2),
            aTirelessRanger(budget = Actor.Budget(action = false, bonusAction = true, reaction = true)),
        )
        val expected = listOf(listOf(TIRELESS_OPTION), emptyList(), emptyList())

        // When
        val actual = rangers.map { ranger ->
            checkNotNull(ARENA_RULES.nextDecision(theRangerBesideTheGoblins(ranger))).options.map { it.id.value }
                .filter { it.startsWith("feature:${TIRELESS_VIGOUR.id}") }
        }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sensible ranger one blow from falling among four goblins uses it`() {
        // Given
        val expected = Option.Id(TIRELESS_OPTION)

        // When
        val actual = surrounded(aTirelessRanger(hp = 3)).partyAnswer()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sensible ranger already holding as many as it could gain does not`() {
        // Given
        val expected = Option.Id(TIRELESS_OPTION)

        // When
        val actual = surrounded(aTirelessRanger(hp = 3, tempHp = 10)).partyAnswer()

        // Then
        assertNotEquals(expected, actual)
    }
}
