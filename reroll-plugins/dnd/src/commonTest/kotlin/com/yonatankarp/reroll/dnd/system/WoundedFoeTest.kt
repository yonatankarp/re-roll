package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Colossus Slayer: the ranger's weapon deals 1d8 more, of its own type, to a creature missing any of its Hit Points, once
// a turn. The ranger's rapier (1d8 and 3) at the goblin warrior beside it, of 10 Hit Points and Armor Class 15.

private val PLAYER = ActorId.PLAYER

private val USED: Occurrence<DndEvent> = Occurrence.Own(DndEvent.OncePerTurnUsed(PLAYER, Actor.TurnMark.of("wounded-foe")))

private val A_COLOSSUS_SLAYER = aRanger().knowing(COLOSSUS_SLAYER)

private fun theSlayerBesideAGoblinAt(hp: Int, slayer: Actor = A_COLOSSUS_SLAYER): DndState =
    theRangerBesideTheGoblins(slayer, aGoblin(hp = hp))

/** Whether the ranger's attack with [action] uses the extra die, and the damage it deals, on dice showing [faces]. */
private fun DndState.striking(action: KnownAction.Id, vararg faces: Int): List<Occurrence<DndEvent>> =
    played(DndFrame.AttackRoll(PLAYER, action, GOBLIN), *faces, rules = RANGER_RULES).events.filter {
        it == USED || (it is Occurrence.Own && it.event is DndEvent.Damaged)
    }

class WoundedFoeTest {
    @Test
    fun `a hit on a goblin missing a hit point rolls a d8 first and adds it to the rapier's damage`() {
        // Given: 6 on the extra die, then 4 on the rapier's
        val expected = listOf(USED, damagedBy(GOBLIN, 13, DamageType.Piercing))

        // When
        val actual = theSlayerBesideAGoblinAt(hp = 9).striking(RAPIER, 15, 6, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit on a goblin missing no hit points deals no more`() {
        // Given
        val expected = listOf(damagedBy(GOBLIN, 7, DamageType.Piercing))

        // When
        val actual = theSlayerBesideAGoblinAt(hp = 10).striking(RAPIER, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the extra die is dealt once a turn`() {
        // Given
        val slayer = A_COLOSSUS_SLAYER.copy(usedThisTurn = listOf(Actor.TurnMark.of("wounded-foe")))
        val expected = listOf(damagedBy(GOBLIN, 7, DamageType.Piercing))

        // When
        val actual = theSlayerBesideAGoblinAt(hp = 9, slayer).striking(RAPIER, 15, 4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a critical hit rolls the extra die twice`() {
        // Given: 6 and 5 on the extra dice, then 4 and 2 on the rapier's
        val expected = listOf(USED, damagedBy(GOBLIN, 20, DamageType.Piercing, critical = true))

        // When
        val actual = theSlayerBesideAGoblinAt(hp = 9).striking(RAPIER, 20, 6, 5, 4, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dagger thrown carries the extra die`() {
        // Given: two d20s, thrown with a foe beside it, then 6 on the extra die and 2 on the dagger's
        val slayer = A_COLOSSUS_SLAYER.copy(inventory = Actor.Inventory(items("dagger"), emptyList()))
        val expected = listOf(USED, damagedBy(GOBLIN, 11, DamageType.Piercing))

        // When
        val actual = theSlayerBesideAGoblinAt(hp = 9, slayer).striking(THROWN_DAGGER, 15, 16, 6, 2)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an unarmed strike deals no extra die`() {
        // Given: 1 and a Strength modifier of -1 come to no damage
        val expected = emptyList<Occurrence<DndEvent>>()

        // When
        val actual = theSlayerBesideAGoblinAt(hp = 9).striking(KnownAction.Id.UnarmedStrike, 18)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the tactics reckon a wounded goblin takes 12 where a whole one takes 7 and a half`() {
        // Given: 4.5 and 3 from the rapier, and 4.5 more from the extra die
        val expected = 12 / 7.5
        val aRoundingError = 1e-9

        // When
        val (wounded, whole) = listOf(9, 10).map { hp ->
            val fight = theSlayerBesideAGoblinAt(hp)
            val ranger = fight.actors.getValue(PLAYER)
            val rapier = ranger.knownActions(RANGER_RULEBOOK).single { it.id == RAPIER }
            fight.likelyDamage(ranger, fight.actors.getValue(GOBLIN), rapier, RANGER_RULEBOOK)
        }
        val actual = wounded / whole

        // Then
        assertEquals(expected, actual, absoluteTolerance = aRoundingError)
    }
}
