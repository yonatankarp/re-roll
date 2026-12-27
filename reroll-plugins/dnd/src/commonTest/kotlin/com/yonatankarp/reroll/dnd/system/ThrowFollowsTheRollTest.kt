package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A thrown weapon lands by the creature its attack roll went to, once the hit or the miss is dealt: a lost throw is not
// made and the weapon stays in hand, and so does one whose hit ends the fight. A miss kept rather than rerolled still
// does what a miss does, Graze's damage and the weapon landing. The wizard (a dagger at hand) on 5,5 on its turn.

private val PLAYER = ActorId.PLAYER
private val THE_DAGGER = srdItem("dagger")

/** Where each weapon thrown in [this] landed. */
private fun Played.landings(): List<Square> =
    events.mapNotNull { ((it as? Occurrence.Own)?.event as? DndEvent.WeaponThrown)?.at }

/** How many daggers the wizard has at hand once [this] is played. */
private fun Played.daggersAtHand(): Int = state.actors.getValue(PLAYER).atHand().count { it == THE_DAGGER }

private fun throwingAt(target: ActorId) = DndFrame.AttackRoll(PLAYER, THROWN_DAGGER, target)

private fun theWizardAnd(vararg goblins: Pair<Actor, Square>): DndState = anArena(thePlayer(SRD_WIZARD) to Square(5, 5), *goblins)

class ThrowFollowsTheRollTest {
    @Test
    fun `a throw at a downed goblin lands by the goblin it went to instead`() {
        // Given: the downed goblin on 5,9, another on 5,12
        val fight = theWizardAnd(aGoblin(hp = 0) to Square(5, 9), aGoblin(GOBLIN_2) to Square(5, 12))
        val expected = listOf(Square(5, 12))

        // When
        val actual = fight.played(throwingAt(GOBLIN), 15, 1).landings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a lost throw leaves the dagger in hand`() {
        // Given: the only goblin down
        val fight = theWizardAnd(aGoblin(hp = 0) to Square(5, 9))
        val expected = 1

        // When
        val actual = fight.played(throwingAt(GOBLIN), 15, 1).daggersAtHand()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a throw whose hit drops the last goblin leaves the dagger with the wizard`() {
        // Given
        val fight = theWizardAnd(aGoblin(hp = 1) to Square(5, 9))
        val expected = 1

        // When
        val actual = fight.played(throwingAt(GOBLIN), 15, 3).daggersAtHand()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss the inspired wizard may reroll leaves the dagger in hand while it is asked`() {
        // Given
        val fight = anArena(thePlayer(SRD_WIZARD).copy(heroicInspiration = true) to Square(5, 5), aGoblin() to Square(5, 9))
        val expected = 1

        // When
        val actual = fight.played(throwingAt(GOBLIN), 2).daggersAtHand()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a miss the inspired wizard may reroll is followed by the question alone, nothing thrown before it`() {
        // Given
        val fight = anArena(thePlayer(SRD_WIZARD).copy(heroicInspiration = true) to Square(5, 5), aGoblin() to Square(5, 9))
        val expected = listOf("dnd5.5e:inspiration:player")

        // When
        val actual = ARENA_RULES.runFrame(throwingAt(GOBLIN), fight, ScriptedDice(listOf(2))).next
            .map { (it as? Next.Ask)?.decision?.id ?: it.toString() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a thrown miss kept lands on the goblin's square`() {
        // Given
        val fight = theWizardAnd(aGoblin() to Square(5, 9))
        val expected = listOf(Square(5, 9))

        // When
        val actual = fight.played(DndFrame.KeepTheMiss(PLAYER, THROWN_DAGGER, GOBLIN)).landings()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a greatsword miss kept still grazes the goblin`() {
        // Given
        val fight = aFighterWithA("greatsword")
        val expected = listOf(Occurrence.Own(DndEvent.Damaged(GOBLIN, 3, critical = false, massive = false, type = DamageType.Slashing)))

        // When
        val actual = fight.played(DndFrame.KeepTheMiss(PLAYER, swinging("greatsword"), GOBLIN), rules = MASTERY_RULES).events

        // Then
        assertEquals(expected, actual)
    }
}
