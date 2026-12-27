package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.character.Pregen
import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.dice.Edge
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import kotlin.test.Test
import kotlin.test.assertEquals

// A hit dealt with a weapon the character has mastered is followed by its mastery, given the damage the hit dealt, and
// then by whether the fight is over. A hit on a goblin warrior on 5,4 by the player on 5,5, the damage dice showing 3
// and 4 (Savage Attacker keeps the 4 where it plays).

private val PLAYER = ActorId.PLAYER
private val THEN_THE_END = Next.Run(DndFrame.CheckCombatEnd)

private fun DndState.hitting(attacker: ActorId, action: KnownAction.Id, target: ActorId) = TACTIC_RULES.runFrame(
    DndFrame.ApplyHit(attacker, action, target, critical = false, edge = Edge.None), this, ScriptedDice(listOf(3, 4)),
).next

private fun thePlayerHitting(
    pregen: Pregen,
    action: KnownAction.Id,
    goblin: Actor = aGoblin(),
    carrying: List<String>? = null,
): List<Next<DndFrame, DndResume>> {
    val player = thePlayer(pregen).let { player ->
        carrying?.let { player.copy(inventory = Actor.Inventory(it.map(::srdItem), emptyList())) } ?: player
    }
    return anArena(player to Square(5, 5), goblin to Square(5, 4)).hitting(PLAYER, action, GOBLIN)
}

private fun mastery(action: KnownAction.Id, dealt: Int) = Next.Run(DndFrame.MasteryHit(PLAYER, action, GOBLIN, dealt))

class MasteryQueuedTest {
    @Test
    fun `the fighter's longsword hit is followed by its mastery with the 7 it dealt`() {
        // Given
        val expected = listOf(mastery(LONGSWORD, 7), THEN_THE_END)

        // When
        val actual = thePlayerHitting(SRD_FIGHTER, LONGSWORD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's shortbow hit is followed by its mastery with the 5 it dealt`() {
        // Given
        val expected = listOf(mastery(SHORTBOW, 5), THEN_THE_END)

        // When
        val actual = thePlayerHitting(SRD_FIGHTER, SHORTBOW)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's dagger hit is followed by its mastery`() {
        // Given
        val expected = listOf(mastery(DAGGER, 7), THEN_THE_END)

        // When
        val actual = thePlayerHitting(SRD_FIGHTER, DAGGER, carrying = listOf("dagger"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's thrown dagger is mastered as the dagger is`() {
        // Given
        val expected = listOf(mastery(THROWN_DAGGER, 7), THEN_THE_END)

        // When
        val actual = thePlayerHitting(SRD_FIGHTER, THROWN_DAGGER, carrying = listOf("dagger"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit that drops the goblin is still followed by the mastery`() {
        // Given
        val expected = listOf(mastery(LONGSWORD, 7), THEN_THE_END)

        // When
        val actual = thePlayerHitting(SRD_FIGHTER, LONGSWORD, aGoblin(hp = 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's unarmed strike has no mastery`() {
        // Given
        val expected = listOf(THEN_THE_END)

        // When
        val actual = thePlayerHitting(SRD_FIGHTER, UNARMED_STRIKE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the rogue's shortsword hit is followed by its mastery`() {
        // Given
        val expected = listOf(mastery(SHORTSWORD, 7), THEN_THE_END)

        // When
        val actual = thePlayerHitting(SRD_ROGUE, SHORTSWORD)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the cleric masters no weapon, so its mace hit has no mastery`() {
        // Given
        val expected = listOf(THEN_THE_END)

        // When
        val actual = thePlayerHitting(SRD_CLERIC, MACE)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin's scimitar hit has no mastery`() {
        // Given
        val fight = anArena(aGoblin() to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = listOf(THEN_THE_END)

        // When
        val actual = fight.hitting(GOBLIN, SCIMITAR, PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter's longsword hit on a goblin keeping concentration is followed by its save before the mastery`() {
        // Given
        val expected = listOf(Next.Run(DndFrame.ConcentrationSave(GOBLIN, Dc.of(10))), mastery(LONGSWORD, 7), THEN_THE_END)

        // When
        val actual = thePlayerHitting(SRD_FIGHTER, LONGSWORD, goblin = aGoblin().copy(concentratingOn = BLESSING))

        // Then
        assertEquals(expected, actual)
    }
}
