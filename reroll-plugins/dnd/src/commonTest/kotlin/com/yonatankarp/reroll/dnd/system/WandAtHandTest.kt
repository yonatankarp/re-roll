package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import com.yonatankarp.reroll.kernel.event.Occurrence
import com.yonatankarp.reroll.kernel.system.Refusal
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// Which humming wand the fighter casts from (7 charges, its last one's d20 of 1 destroying it): only a copy at hand,
// never one in its pack, the copies stowed being the first it carries; and what its fold refuses. The fighter on 5,5
// beside goblin warriors on 5,4, of 20 Hit Points so every dart strikes it, and 6,4. Each dart rolls 1d4 + 1.

private val PLAYER = ActorId.PLAYER
private val AT_THE_GOBLIN = TurnChoice.Cast.Aim.At(GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt))

// The fighter carrying its longsword and two humming wands, the first [stowed] in its pack, having spent [spent] from
// each in turn, with [effects] on it.
private fun twoWands(spent: List<Int>, stowed: Boolean = false, effects: List<ActiveEffect> = emptyList()): DndState {
    val fighter = carrying(
        thePlayer(SRD_FIGHTER, effects), SrdItems.longsword, A_HUMMING_WAND, A_HUMMING_WAND,
        stowed = if (stowed) listOf(A_HUMMING_WAND) else emptyList(),
    )
    return facingTwoGoblins(fighter.copy(chargesSpent = if (spent.any { it > 0 }) mapOf(A_HUMMING_WAND to spent) else emptyMap()), goblin = 20)
}

// The fighter carrying its longsword and three humming wands, the first two in its pack and the third at hand and
// empty.
private fun twoWandsStowedBesideAnEmptyOne(): DndState {
    val fighter = carrying(
        thePlayer(SRD_FIGHTER), SrdItems.longsword, A_HUMMING_WAND, A_HUMMING_WAND, A_HUMMING_WAND,
        stowed = listOf(A_HUMMING_WAND, A_HUMMING_WAND),
    )
    return facingTwoGoblins(fighter.copy(chargesSpent = mapOf(A_HUMMING_WAND to listOf(0, 0, 7))), goblin = 20)
}

private fun DndState.wandOptions(): List<String> =
    checkNotNull(WAND_RULES.nextDecision(this)).options.map { it.id.value }.filter { it.startsWith("item:$A_HUMMING_WAND|") }

private fun casting(copy: Int): DndFrame = DndFrame.TakeAction(PLAYER, TurnChoice.Read(A_HUMMING_WAND, "Humming Wand", AT_THE_GOBLIN, copy))

private fun Played.owned(): List<DndEvent> = events.filterIsInstance<Occurrence.Own<DndEvent>>().map { it.event }

// The charges spent, the copies used up and the damage each dart dealt, in order.
private fun Played.told(): List<Any> = owned().mapNotNull { event ->
    (event as? DndEvent.Damaged)?.amount ?: event.takeIf { it is DndEvent.ChargesSpent || it is DndEvent.ItemUsed }
}

class WandAtHandTest {
    @Test
    fun `with a full wand in its pack and an empty one at hand the fighter is offered no wand`() {
        // Given
        val fight = twoWands(spent = listOf(0, 7), stowed = true)
        val expected = emptyList<String>()

        // When
        val actual = fight.wandOptions()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the full wand drawn from the pack is offered by its own copy, the first`() {
        // Given
        val drawn = twoWands(spent = listOf(0, 7), stowed = true).apply(DndEvent.GearChanged(PLAYER, emptyList()))
        val expected = true

        // When
        val offered = drawn.wandOptions()
        val actual = offered.isNotEmpty() && offered.none { it.endsWith("|1") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting from the wand in the pack is refused`() {
        // Given
        val fight = twoWands(spent = listOf(0, 0), stowed = true)
        val expected = "player holds no copy 0 of $A_HUMMING_WAND at hand"

        // When
        val actual = assertFailsWith<Refusal> { fight.played(casting(0), 4, 4, 4, rules = WAND_RULES) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with two full wands in its pack and an empty one at hand the fighter is offered no wand`() {
        // Given
        val fight = twoWandsStowedBesideAnEmptyOne()
        val expected = emptyList<String>()

        // When
        val actual = fight.wandOptions()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting from the second of two wands in the pack is refused`() {
        // Given
        val fight = twoWandsStowedBesideAnEmptyOne()
        val expected = "player holds no copy 1 of $A_HUMMING_WAND at hand"

        // When
        val actual = assertFailsWith<Refusal> { fight.played(casting(1), 4, 4, 4, rules = WAND_RULES) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a charge spent from a second wand with none left is refused`() {
        // Given
        val fight = twoWands(spent = listOf(0, 7))
        val expected = "$A_HUMMING_WAND holds no more than 7 charges"

        // When
        val actual = assertFailsWith<Refusal> { WAND_RULES.applyEvent(fight, DndEvent.ChargesSpent(PLAYER, A_HUMMING_WAND, 1, 1)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting from a copy it does not carry is refused`() {
        // Given
        val fight = twoWands(spent = listOf(0, 0))
        val expected = "player holds no copy 2 of $A_HUMMING_WAND at hand"

        // When
        val actual = assertFailsWith<Refusal> { fight.played(casting(2), 4, 4, 4, rules = WAND_RULES) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the second wand destroyed by its last charge is the one taken, leaving the full first`() {
        // Given
        val fight = twoWands(spent = listOf(0, 6))
        val expected = listOf(SrdItems.longsword, A_HUMMING_WAND) to emptyMap<ContentId, List<Int>>()

        // When
        val after = fight.played(casting(1), 1, 4, 4, 4, rules = WAND_RULES).state.actors.getValue(PLAYER)
        val actual = after.inventory.items to after.chargesSpent

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting from a full second wand beside one with a charge left rolls no d20 for a last charge`() {
        // Given: the darts roll 1, 4 and 4
        val fight = twoWands(spent = listOf(6, 0))
        val expected = listOf(DndEvent.ChargesSpent(PLAYER, A_HUMMING_WAND, 1, 1), 2, 5, 5)

        // When
        val actual = fight.played(casting(1), 1, 4, 4, rules = WAND_RULES).told()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `casting from a wand gives the hidden fighter away`() {
        // Given
        val fight = twoWands(spent = listOf(0, 0), effects = hiding(PLAYER))
        val expected = true

        // When
        val actual = DndEvent.EffectEnded(PLAYER, HIDE_SOURCE, null) in fight.played(casting(0), 4, 4, 4, rules = WAND_RULES).owned()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a charge spent from a longsword, which holds none, is refused`() {
        // Given
        val fight = twoWands(spent = listOf(0, 0))
        val expected = "${SrdItems.longsword} holds no charges"

        // When
        val actual = assertFailsWith<Refusal> { WAND_RULES.applyEvent(fight, DndEvent.ChargesSpent(PLAYER, SrdItems.longsword, 0, 1)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a charge spent from a wand with none left is refused`() {
        // Given
        val fight = twoWands(spent = listOf(7, 0))
        val expected = "$A_HUMMING_WAND holds no more than 7 charges"

        // When
        val actual = assertFailsWith<Refusal> { WAND_RULES.applyEvent(fight, DndEvent.ChargesSpent(PLAYER, A_HUMMING_WAND, 0, 1)) }.message

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the last charge spent from a wand is taken`() {
        // Given
        val fight = twoWands(spent = listOf(6, 0))
        val expected = listOf(7, 0)

        // When
        val actual = WAND_RULES.applyEvent(fight, DndEvent.ChargesSpent(PLAYER, A_HUMMING_WAND, 0, 1)).actors.getValue(PLAYER).chargesSpent.getValue(A_HUMMING_WAND)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a charge regained by a longsword, which spent none, is refused`() {
        // Given
        val fight = twoWands(spent = listOf(0, 0))
        val expected = "player's ${SrdItems.longsword} regains more charges than it spent"

        // When
        val actual = assertFailsWith<Refusal> { WAND_RULES.applyEvent(fight, DndEvent.ChargesRegained(PLAYER, SrdItems.longsword, 0, 1)) }.message

        // Then
        assertEquals(expected, actual)
    }
}
