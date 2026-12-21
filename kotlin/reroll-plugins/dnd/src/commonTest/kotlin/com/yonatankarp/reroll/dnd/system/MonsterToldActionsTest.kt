package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's actions after one the rules leave out play at their printed places: a goblin warrior made up with a
// Roar left out, then its Scimitar (+4, 1d6 + 2 Slashing) used twice a day, then its Shortbow. And a stat block none of
// whose actions plays still fights as any creature does with nothing to attack. Each goblin on 5,4, its turn, beside
// the fighter (Armor Class 19) on 5,5.

private val PLAYER = ActorId.PLAYER
private val THE_SCIMITARS_USES = Actor.Resource.of("day:scimitar")

private fun theRoaringGoblinWithScimitarUsesSpent(spent: Int): DndState {
    val goblin = aGoblin(statBlock = ROARING_TWICE_A_DAY)
    val uses = if (spent > 0) Actor.Spent(mapOf(THE_SCIMITARS_USES to spent)) else Actor.Spent.Nothing
    return anArena(goblin.copy(spent = uses) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
}

private fun DndState.attacksOffered(): List<String> =
    requireNotNull(ARENA_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("monster:") }

class MonsterToldActionsTest {
    @Test
    fun `the goblin is offered its scimitar and shortbow at their printed places after the roar`() {
        // Given
        val expected = listOf("monster:1|player", "monster:2|player")

        // When
        val actual = theRoaringGoblinWithScimitarUsesSpent(1).attacksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with both uses of the scimitar after the roar spent the goblin is offered only its shortbow`() {
        // Given
        val expected = listOf("monster:2|player")

        // When
        val actual = theRoaringGoblinWithScimitarUsesSpent(2).attacksOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the scimitar after the roar spends a use of its own`() {
        // Given
        val fight = theRoaringGoblinWithScimitarUsesSpent(0)
        val expected = listOf(
            Occurrence.Own(DndEvent.BudgetSpent(GOBLIN, Actor.Budget.Part.Action)),
            Occurrence.Own(DndEvent.ResourceSpent(GOBLIN, THE_SCIMITARS_USES, 1)),
            reported(GOBLIN, KnownAction.Id.Printed(1), 15, 19, PLAYER, 19, A_HIT),
            Occurrence.Own(DndEvent.Damaged(PLAYER, 5, false, false, DamageType.Slashing)),
        )

        // When
        val answer = requireNotNull(ARENA_RULES.nextDecision(fight)).answered(Option.Id("monster:1|player"))
        val actual = fight.played(answer, 15, 3).events.take(expected.size)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin with no action to take beside the fighter dodges`() {
        // Given
        val fight = anArena(aGoblin(statBlock = testMonster("unarmed")) to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = DODGE_OPTION.id

        // When
        val actual = fight.policyAnswer()

        // Then
        assertEquals(expected, actual)
    }
}
