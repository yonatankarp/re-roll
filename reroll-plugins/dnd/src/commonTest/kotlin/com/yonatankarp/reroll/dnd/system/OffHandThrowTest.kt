package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.character.srdItem
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.health.Wounds
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// The off-hand attack with a Light weapon thrown: a dagger may be thrown off-hand at a foe its throw reaches, when it is
// another weapon than the one the first attack was made with, judged by the item: a dagger stabbed with is not thrown
// off-hand unless a second is at hand, and once a dagger is thrown any other at hand is another. The rogue (or fighter)
// on 5,5, its action spent, and a goblin warrior 15 feet off on 5,2.

private val PLAYER = ActorId.PLAYER
private val PASS = TurnChoice.Pass.option
private val MOVE_30_FEET = moveOption(30)
private val FAR = Square(5, 2)

/** The mark of the first dagger thrown this turn. */
private val DAGGER_THROWN = Actor.TurnMark.LightAttack(THROWN_DAGGER)

/** The off-hand throw of the dagger at the goblin, free with Nick when [nick]. */
private fun offHandThrow(nick: Boolean = false) = Option(
    Option.Id("tactic:offhand|goblin|throw:srd52:item/dagger"),
    "Off-hand throw:srd52:item/dagger: goblin (unhurt)" + if (nick) ", with Nick" else "",
)

class OffHandThrowTest {
    @Test
    fun `after the shortsword the dagger may be thrown off-hand at a goblin beyond its reach`() {
        // Given
        val expected = listOf(MOVE_30_FEET, offHandThrow(), PASS)

        // When
        val actual = aPlayerAfterItsAttack(thePlayer(SRD_ROGUE), listOf("shortsword", "dagger"), SHORTSWORD_SWUNG, goblinAt = FAR)
            .offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the one dagger stabbed with is not thrown off-hand`() {
        // Given
        val expected = listOf(MOVE_30_FEET, PASS)

        // When
        val actual = aPlayerAfterItsAttack(thePlayer(SRD_ROGUE), listOf("dagger"), DAGGER_SWUNG, goblinAt = FAR).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second dagger at hand is thrown off-hand after one stabbed with`() {
        // Given
        val expected = listOf(MOVE_30_FEET, offHandThrow(), PASS)

        // When
        val actual = aPlayerAfterItsAttack(thePlayer(SRD_ROGUE), listOf("dagger", "dagger"), DAGGER_SWUNG, goblinAt = FAR).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `after one dagger thrown the last at hand may be thrown off-hand`() {
        // Given: the first dagger gone from hand
        val expected = listOf(MOVE_30_FEET, offHandThrow(), PASS)

        // When
        val actual = aPlayerAfterItsAttack(thePlayer(SRD_ROGUE), listOf("dagger"), DAGGER_THROWN, goblinAt = FAR).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `nick lets the fighter throw its second dagger off-hand with its bonus action spent`() {
        // Given
        val expected = listOf(MOVE_30_FEET, offHandThrow(nick = true), PASS)

        // When
        val actual = aPlayerAfterItsAttack(
            thePlayer(SRD_FIGHTER), listOf("dagger", "dagger"), DAGGER_SWUNG, budget = ACTION_AND_BONUS_ACTION_SPENT, goblinAt = FAR,
        ).offeredTurn()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the dagger thrown off-hand lands on the goblin's square`() {
        // Given
        val fight = aPlayerAfterItsAttack(thePlayer(SRD_ROGUE), listOf("shortsword", "dagger"), SHORTSWORD_SWUNG, goblinAt = FAR)
        val choice = TurnChoice.OffHand(THROWN_DAGGER, GOBLIN, TurnChoice.Use.Looks.Hurt(Wounds.Unhurt), nick = false)
        val expected = listOf(DndEvent.WeaponThrown(PLAYER, srdItem("dagger"), FAR))

        // When
        val actual = fight.played(DndFrame.TakeAction(PLAYER, choice), 2).events
            .mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.WeaponThrown }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin 65 feet off, past the dagger's long range of 60, gets no off-hand throw`() {
        // When
        val actual = aPlayerAfterItsAttack(thePlayer(SRD_ROGUE), listOf("shortsword", "dagger"), SHORTSWORD_SWUNG, goblinAt = Square(5, 18))
            .offeredTurn()

        // Then
        assertEquals(listOf(MOVE_30_FEET, PASS), actual)
    }

    @Test
    fun `a goblin behind total cover gets no off-hand throw`() {
        // Given: a wall across row 3, between the rogue and the goblin
        val wall = List(30) { ".".repeat(30) }.marked('#', *(0..29).map { Square(it, 3) }.toTypedArray())
        val rogue = thePlayer(SRD_ROGUE).copy(
            inventory = Actor.Inventory(listOf(srdItem("shortsword"), srdItem("dagger")), emptyList()),
            budget = ACTION_SPENT, usedThisTurn = listOf(SHORTSWORD_SWUNG),
        )
        val fight = anArena(rogue to Square(5, 5), aGoblin() to FAR, terrain = terrainOf(wall))

        // When
        val actual = fight.offeredTurn().any { it.id.value.startsWith("tactic:offhand") }

        // Then
        assertEquals(false, actual)
    }
}
