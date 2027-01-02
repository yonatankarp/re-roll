package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.Modifier
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's Reaction that raises its Armor Class against a hit until the start of its next turn, as a mage's Shield
// (the shielding mage, three times a day, SaveReactionFixture): +5 to its Armor Class of 12. The fighter (longsword +5)
// on 5,5, the mage beside it on 5,4.

private val MAGE = ActorId("mage")
private val PLAYER = ActorId.PLAYER

private fun aMage(usesSpent: Int = 0) = fighter(MAGE, Actor.Side.Enemy, hp = 30, statBlock = A_SHIELDING_MAGE)
    .let { if (usesSpent > 0) it.copy(spent = it.spent.plus(Actor.Resource.of(THE_SHIELDS_USES.name), usesSpent)) else it }

private fun aFight(mage: Actor = aMage()): DndState = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), mage to Square(5, 4))

private fun DndState.swing(vararg faces: Int) = ARENA_RULES.runFrame(DndFrame.AttackRoll(PLAYER, LONGSWORD, MAGE), this, ScriptedDice(faces.toList()))

private val SHIELD_KEPT = ActiveEffect(
    ActiveEffect.Source.ofPrinted(REACTION_PLACE), MAGE, ActiveEffect.What.Changes(Modifier.ArmorClassBonus(5)), ActiveEffect.Lasts.UntilCastersNextTurn,
)

class LastingParryTest {
    @Test
    fun `a longsword hit short of the shielded armor class misses, a use spent and the bonus kept on the mage`() {
        // Given
        val expected = listOf(
            reported(PLAYER, LONGSWORD, 11, 16, MAGE, 17, A_MISS),
            Occurrence.Own(DndEvent.BudgetSpent(MAGE, Actor.Budget.Part.Reaction, place = REACTION_PLACE)),
            Occurrence.Own(DndEvent.ResourceSpent(MAGE, Actor.Resource.of(THE_SHIELDS_USES.name), 1)),
            Occurrence.Own(DndEvent.EffectAdded(MAGE, SHIELD_KEPT)),
        )

        // When
        val actual = aFight().swing(11).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shield's bonus holds against the next attack, the mage's armor class 17 after it`() {
        // Given
        val expected = 17

        // When
        val shielded = aFight().let { it.after(it.swing(11).events) }
        val actual = shielded.actors.getValue(MAGE).armorClass(ARENA_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mage with its three uses spent takes the hit`() {
        // Given
        val expected = listOf(reported(PLAYER, LONGSWORD, 11, 16, MAGE, 12, A_HIT))

        // When
        val actual = aFight(aMage(usesSpent = 3)).swing(11).events

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a mage with a use of its three left still shields`() {
        // Given
        val expected = reported(PLAYER, LONGSWORD, 11, 16, MAGE, 17, A_MISS)

        // When
        val actual = aFight(aMage(usesSpent = 2)).swing(11).events.first()

        // Then
        assertEquals(expected, actual)
    }
}
