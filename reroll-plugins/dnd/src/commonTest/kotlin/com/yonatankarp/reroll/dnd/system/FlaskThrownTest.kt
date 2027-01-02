package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A flask thrown in a fight: the fighter pregen (Dexterity 13, Proficiency Bonus +2, so the throw's DC is 11) on 5,5
// beside goblin warriors (Dexterity 15, +2 to the save) of 20 Hit Points on 5,4 and 6,4. The damage is rolled first,
// then the goblin's save: a d20 of 8 fails it, one of 9 makes it.

private val PLAYER = ActorId.PLAYER
private val AT_THE_GOBLIN = TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))

private fun theFighterCarrying(vararg items: ContentId, stowed: List<ContentId> = emptyList()): Actor =
    carrying(thePlayer(SRD_FIGHTER), SrdItems.longsword, *items, stowed = stowed)

private fun inAFight(fighter: Actor): DndState = facingTwoGoblins(fighter, goblin = 20, hurtGoblin = 20)

private fun DndState.throwsOffered(flask: ContentId = A_STINGING_VIAL): List<String> =
    checkNotNull(FLASK_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("item:$flask|") }

private fun throwing(flask: ContentId = A_STINGING_VIAL, name: String = "Stinging Vial"): DndFrame =
    DndFrame.TakeAction(PLAYER, TurnChoice.UseItem(PLAYER, flask, name, AT_THE_GOBLIN))

// The flasks used up and the damage each blow dealt, in order.
private fun Played.told(): List<Any> = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.mapNotNull { event ->
    (event as? DndEvent.Damaged)?.amount ?: event.takeIf { it is DndEvent.ItemUsed }
}

class FlaskThrownTest {
    @Test
    fun `a goblin hidden from the fighter is not offered, the other is`() {
        // Given
        val fight = anArena(
            theFighterCarrying(A_STINGING_VIAL) to Square(5, 5),
            aGoblin(hp = 20, effects = hiding(GOBLIN)) to Square(5, 4), aGoblin(GOBLIN_2, hp = 20) to Square(6, 4),
        )
        val expected = listOf("item:$A_STINGING_VIAL|${GOBLIN_2.value}")

        // When
        val actual = fight.throwsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mace used as a flask is refused, as it is not thrown so`() {
        // Given
        val fight = inAFight(theFighterCarrying(SrdItems.mace))
        val expected = "${SrdItems.mace} is not thrown"

        // When
        val actual = assertFailsWith<Refusal> { fight.played(throwing(SrdItems.mace, "Mace"), rules = FLASK_RULES) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with a vial at hand is offered to throw it at each goblin it sees`() {
        // Given
        val fight = inAFight(theFighterCarrying(A_STINGING_VIAL))
        val expected = listOf("item:$A_STINGING_VIAL|${GOBLIN.value}", "item:$A_STINGING_VIAL|${GOBLIN_2.value}")

        // When
        val actual = fight.throwsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vial in the pack is not offered`() {
        // Given
        val fight = inAFight(theFighterCarrying(A_STINGING_VIAL, stowed = listOf(A_STINGING_VIAL)))
        val expected = emptyList<String>()

        // When
        val actual = fight.throwsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beyond the throw's twenty feet is not offered`() {
        // Given
        val fight = anArena(
            theFighterCarrying(A_STINGING_VIAL) to Square(5, 5), aGoblin(hp = 20) to Square(5, 4), aGoblin(GOBLIN_2, hp = 20) to Square(5, 0),
        )
        val expected = listOf("item:$A_STINGING_VIAL|${GOBLIN.value}")

        // When
        val actual = fight.throwsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter with its action spent is not offered a throw`() {
        // Given
        val fighter = theFighterCarrying(A_STINGING_VIAL)
        val fight = inAFight(fighter.copy(budget = fighter.budget.copy(action = false)))
        val expected = emptyList<String>()

        // When
        val actual = fight.throwsOffered()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the blessed flask is offered only at an undead`() {
        // Given
        val fight = anArena(
            theFighterCarrying(A_BLESSED_FLASK) to Square(5, 5), aGoblin(hp = 20) to Square(5, 4),
            aGoblin(GOBLIN_2, hp = 20, statBlock = testMonster("undead")) to Square(6, 4),
        )
        val expected = listOf("item:$A_BLESSED_FLASK|${GOBLIN_2.value}")

        // When
        val actual = fight.throwsOffered(A_BLESSED_FLASK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin failing its save takes all the damage rolled before it`() {
        // Given
        val fight = inAFight(theFighterCarrying(A_STINGING_VIAL))
        val expected = listOf(DndEvent.ItemUsed(PLAYER, A_STINGING_VIAL), 7)

        // When
        val actual = fight.played(throwing(), 3, 4, 8, rules = FLASK_RULES).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin making its save against the thrower's DC takes none`() {
        // Given
        val fight = inAFight(theFighterCarrying(A_STINGING_VIAL))
        val expected = listOf<Any>(DndEvent.ItemUsed(PLAYER, A_STINGING_VIAL))

        // When
        val actual = fight.played(throwing(), 3, 4, 9, rules = FLASK_RULES).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a vial thrown is carried no more`() {
        // Given
        val fight = inAFight(theFighterCarrying(A_STINGING_VIAL))
        val expected = listOf(SrdItems.longsword)

        // When
        val actual = fight.played(throwing(), 3, 4, 8, rules = FLASK_RULES).state.actors.getValue(PLAYER).inventory.items

        // Then
        assertEquals(expected, actual)
    }
}
