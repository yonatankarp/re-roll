package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A wand cast from in a fight (the SRD's Wand of Magic Missiles: 7 charges, a level 1 Magic Missile for one, a d20
// rolled as the last is spent, a 1 destroying it): the fighter pregen, with no spell list, on 5,5 beside goblin warriors
// on 5,4, of 20 Hit Points so every dart strikes it, and 6,4. Each dart rolls 1d4 + 1, so a 4 deals 5.

private fun inAFight(fighter: Actor): DndState = facingTwoGoblins(fighter, goblin = 20)

private val PLAYER = ActorId.PLAYER
private val AT_THE_GOBLIN = TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))

// The fighter carrying [wands] beside its longsword, each copy having spent as many as [spent] says, in turn.
private fun theFighterCarrying(vararg wands: ContentId, spent: List<Int> = emptyList()): Actor {
    val carrying = carrying(thePlayer(SRD_FIGHTER), SrdItems.longsword, *wands)
    return if (spent.any { it > 0 }) carrying.copy(chargesSpent = mapOf(wands.first() to spent)) else carrying
}

private fun DndState.wandOptions(wand: ContentId = A_HUMMING_WAND): List<String> =
    checkNotNull(WAND_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("item:$wand|") }

private fun casting(wand: ContentId, copy: Int = 0, name: String = "Humming Wand"): DndFrame =
    DndFrame.TakeAction(PLAYER, TurnChoice.Read(wand, name, AT_THE_GOBLIN, copy))

// The charges spent, the copies used up and the damage each dart dealt, in order.
private fun Played.told(): List<Any> = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }.mapNotNull { event ->
    (event as? DndEvent.Damaged)?.amount ?: event.takeIf { it is DndEvent.ChargesSpent || it is DndEvent.ItemUsed }
}

class ChargedWandTest {
    @Test
    fun `a fighter with no spell list is offered the wand while a charge is left`() {
        // Given
        val fight = inAFight(theFighterCarrying(A_HUMMING_WAND, spent = listOf(6)))
        val expected = true

        // When
        val actual = fight.wandOptions().isNotEmpty()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wand with no charge left is not offered`() {
        // Given
        val fight = inAFight(theFighterCarrying(A_HUMMING_WAND, spent = listOf(7)))
        val expected = emptyList<String>()

        // When
        val actual = fight.wandOptions()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an empty wand adds nothing to the fighter's threat`() {
        // Given
        val expected = inAFight(theFighterCarrying()).let { it.threat(it.actors.getValue(PLAYER), WAND_RULEBOOK) }

        // When
        val actual = inAFight(theFighterCarrying(A_HUMMING_WAND, spent = listOf(7))).let { it.threat(it.actors.getValue(PLAYER), WAND_RULEBOOK) }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting from a full wand spends one charge, keeps the wand and sends three darts`() {
        // Given
        val fight = inAFight(theFighterCarrying(A_HUMMING_WAND))
        val expected = listOf(DndEvent.ChargesSpent(PLAYER, A_HUMMING_WAND, 0, 1), 5, 5, 5)

        // When
        val actual = fight.played(casting(A_HUMMING_WAND), 4, 4, 4, rules = WAND_RULES).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a full wand has six charges left once cast from`() {
        // Given
        val fight = inAFight(theFighterCarrying(A_HUMMING_WAND))
        val expected = listOf(6)

        // When
        val actual = fight.played(casting(A_HUMMING_WAND), 4, 4, 4, rules = WAND_RULES).state.actors.getValue(PLAYER)
            .chargesLeft(A_HUMMING_WAND, WAND_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its last charge rolls a d20 before the darts, and a 1 destroys the wand`() {
        // Given
        val fight = inAFight(theFighterCarrying(A_HUMMING_WAND, spent = listOf(6)))
        val expected = listOf(DndEvent.ChargesSpent(PLAYER, A_HUMMING_WAND, 0, 1), DndEvent.ItemUsed(PLAYER, A_HUMMING_WAND), 5, 5, 5)

        // When
        val actual = fight.played(casting(A_HUMMING_WAND), 1, 4, 4, 4, rules = WAND_RULES).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wand destroyed by its last charge is carried no more and keeps no charges`() {
        // Given
        val fight = inAFight(theFighterCarrying(A_HUMMING_WAND, spent = listOf(6)))
        val expected = listOf(SrdItems.longsword) to emptyMap<ContentId, List<Int>>()

        // When
        val after = fight.played(casting(A_HUMMING_WAND), 1, 4, 4, 4, rules = WAND_RULES).state.actors.getValue(PLAYER)
        val actual = after.inventory.items to after.chargesSpent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `its last charge on a d20 of 2 leaves the wand carried with none left`() {
        // Given
        val fight = inAFight(theFighterCarrying(A_HUMMING_WAND, spent = listOf(6)))
        val expected = listOf(0)

        // When
        val actual = fight.played(casting(A_HUMMING_WAND), 2, 4, 4, 4, rules = WAND_RULES).state.actors.getValue(PLAYER)
            .chargesLeft(A_HUMMING_WAND, WAND_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a wand whose last charge does nothing rolls no d20 for it`() {
        // Given
        val fight = inAFight(theFighterCarrying(A_QUIET_WAND, spent = listOf(6)))
        val expected = listOf(DndEvent.ChargesSpent(PLAYER, A_QUIET_WAND, 0, 1), 5, 5, 2)

        // When
        val actual = fight.played(casting(A_QUIET_WAND, name = "Quiet Wand"), 4, 4, 1, rules = WAND_RULES).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with its first wand empty the fighter is offered only its second, by that copy`() {
        // Given
        val fight = inAFight(theFighterCarrying(A_HUMMING_WAND, A_HUMMING_WAND, spent = listOf(7, 0)))
        val expected = true

        // When
        val offered = fight.wandOptions()
        val actual = offered.isNotEmpty() && offered.all { it.endsWith("|1") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two wands with as many charges left are offered as one`() {
        // Given
        val one = inAFight(theFighterCarrying(A_HUMMING_WAND, spent = listOf(2))).wandOptions()
        val expected = one.size

        // When
        val actual = inAFight(theFighterCarrying(A_HUMMING_WAND, A_HUMMING_WAND, spent = listOf(2, 2))).wandOptions().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `two wands with different charges left are offered a copy each`() {
        // Given
        val one = inAFight(theFighterCarrying(A_HUMMING_WAND, spent = listOf(2))).wandOptions()
        val expected = one.size * 2

        // When
        val actual = inAFight(theFighterCarrying(A_HUMMING_WAND, A_HUMMING_WAND, spent = listOf(2, 0))).wandOptions().size

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting from the second wand spends that copy's charge`() {
        // Given
        val fight = inAFight(theFighterCarrying(A_HUMMING_WAND, A_HUMMING_WAND, spent = listOf(7, 0)))
        val expected = listOf(7, 1)

        // When
        val actual = fight.played(casting(A_HUMMING_WAND, copy = 1), 4, 4, 4, rules = WAND_RULES).state.actors.getValue(PLAYER)
            .chargesSpent.getValue(A_HUMMING_WAND)

        // Then
        assertEquals(expected, actual)
    }
}
