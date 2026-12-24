package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.ability.Ability
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.dice.DiceExpression
import com.yonatankarp.reroll.dnd.dice.Die
import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A crate on 5,4 that bursts as it is destroyed, 10 feet out, a Dexterity save against DC 15 or 2d6 lightning, half on a
// success. The fighter (longsword +5, 1d8+3) stands beside it on 5,5 with the turn, and destroys the crate's 5 Hit
// Points with a 15 and a 2 on the dice; then the burst's 2d6 are rolled, then each creature caught saves in turn. A
// goblin warrior's Dexterity save adds 2.

private val PLAYER = ActorId.PLAYER
private val NEAR = ActorId("goblin-near")
private val FAR = ActorId("goblin-far")
private val DESTROYING = intArrayOf(15, 2)
private val BOLT = MapObject.Burst(10, Ability.Dexterity, Dc.of(15), DiceExpression(2, Die.D6), DamageType.Lightning, half = true)

/** The crate on 5,4, of [hp] Hit Points, that bursts as [burst] does. */
private fun aBurstingCrate(burst: MapObject.Burst = BOLT, hp: Int = 5) =
    MapObject(THE_CRATE, setOf(Square(5, 4)), 15, hp, emptySet(), emptySet(), emptySet(), null, false, burst)

/** The fighter on 5,5 with the turn beside [crate], and each of [others] on its square, on [terrain]. */
private fun aFightBeside(crate: MapObject, vararg others: Pair<Actor, Square>, terrain: Terrain = openGround(30, 30)): DndState =
    anArenaWith(listOf(Combat.Thing(crate, crate.maxHp)), thePlayer(SRD_FIGHTER) to Square(5, 5), *others, terrain = terrain)

/**
 * The fighter's longsword at the crate on dice showing [faces], and every frame it gives after it, depth first, until
 * the turn passes, the fight ends or the player is asked: what happened.
 */
private fun smashedIn(state: DndState, vararg faces: Int): List<DndEvent> {
    val dice = ScriptedDice(faces.toList())
    var now = state
    val events = mutableListOf<DndEvent>()
    val frames = ArrayDeque(listOf<DndFrame>(DndFrame.TakeAction(PLAYER, TurnChoice.Smash(WITH_THE_LONGSWORD, THE_CRATE))))
    while (frames.isNotEmpty()) {
        val result = TACTIC_RULES.runFrame(frames.removeFirst(), now, dice)
        events += result.events.mapNotNull { (it as? Occurrence.Own)?.event }
        now = now.after(result.events)
        if (events.any { it == DndEvent.TurnAdvanced || it == DndEvent.CombatEnded }) break
        result.next.reversed().forEach { if (it is Next.Run) frames.addFirst(it.frame) }
    }
    return events
}

/** Who saved against the burst, in turn. */
private fun List<DndEvent>.savers(): List<ActorId> =
    filterIsInstance<DndEvent.RollReported>().filter { it.against is DndEvent.RollReported.Against.Save }.map { it.actor }

/** The lightning each creature took, in turn. */
private fun List<DndEvent>.struck(): List<Pair<ActorId, Int>> =
    filterIsInstance<DndEvent.Damaged>().filter { it.type == DamageType.Lightning }.map { it.actor to it.amount }

class ObjectBurstTest {
    @Test
    fun `a burst catches the fighter that destroyed the crate and a goblin 10 feet off, not one 15 feet off`() {
        // Given
        val fight = aFightBeside(aBurstingCrate(), aGoblin(NEAR) to Square(7, 4), aGoblin(FAR) to Square(8, 4))
        val expected = listOf(PLAYER, NEAR)

        // When
        val actual = smashedIn(fight, *DESTROYING, 3, 3, 10, 10).savers()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the damage is rolled once, all of it taken on a failed save and half on a success`() {
        // Given
        val fight = aFightBeside(aBurstingCrate(), aGoblin(NEAR) to Square(7, 4))
        val expected = listOf(PLAYER to 11, NEAR to 5)

        // When
        val actual = smashedIn(fight, *DESTROYING, 6, 5, 1, 20).struck()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst that does no half damage leaves a creature saving untouched`() {
        // Given
        val fight = aFightBeside(aBurstingCrate(BOLT.copy(half = false)), aGoblin(NEAR) to Square(7, 4))
        val expected = listOf(PLAYER to 11)

        // When
        val actual = smashedIn(fight, *DESTROYING, 6, 5, 1, 20).struck().filter { (_, amount) -> amount > 0 }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin behind a wall from the crate is not caught`() {
        // Given
        val wall = walledOn(*(0 until 30).map { Square(6, it) }.toTypedArray())
        val fight = aFightBeside(aBurstingCrate(), aGoblin(NEAR) to Square(7, 4), terrain = wall)
        val expected = listOf(PLAYER)

        // When
        val actual = smashedIn(fight, *DESTROYING, 3, 3, 10).savers()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `half cover from the crate adds 2 to a goblin's dexterity save`() {
        // Given
        val low = groundWith(half = setOf(Square(6, 4)))
        val fight = aFightBeside(aBurstingCrate(), aGoblin(NEAR) to Square(7, 4), terrain = low)
        val expected = listOf(PLAYER to 11, NEAR to 5)

        // When
        val actual = smashedIn(fight, *DESTROYING, 6, 5, 1, 11).struck()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst that drops the last goblin ends the fight`() {
        // Given
        val fight = aFightBeside(aBurstingCrate(), aGoblin(NEAR, hp = 4) to Square(7, 4))
        val expected = DndEvent.CombatEnded

        // When
        val actual = smashedIn(fight, *DESTROYING, 6, 5, 20, 1).last()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a crate with no burst destroyed rolls nothing more`() {
        // Given
        val fight = aFightBeside(aCrate(hp = 5), aGoblin(NEAR) to Square(7, 4))
        val expected = emptyList<ActorId>()

        // When
        val actual = smashedIn(fight, *DESTROYING).savers()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a hit that leaves the crate standing sets off nothing`() {
        // Given
        val fight = aFightBeside(aBurstingCrate(hp = 10))
        val expected = emptyList<ActorId>()

        // When
        val actual = smashedIn(fight, *DESTROYING, 3, 3, 10).savers()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a barricade's burst reaches a goblin on its far side once its squares open`() {
        // Given
        val barricade = MapObject(THE_CRATE, setOf(Square(5, 4)), 15, 5, emptySet(), emptySet(), emptySet(), null, true, BOLT)
        val fight = aFightBeside(barricade, aGoblin(NEAR) to Square(5, 2))
        val expected = listOf(PLAYER, NEAR)

        // When
        val actual = smashedIn(fight, *DESTROYING, 3, 3, 10, 10).savers()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin saves from the square of a large crate where it has the least cover, a low wall before the other`() {
        // Given
        val large = MapObject(
            THE_CRATE, setOf(Square(6, 3), Square(6, 4)), 15, 5, emptySet(), emptySet(), emptySet(), null, false, BOLT.copy(radius = 15),
        )
        val low = groundWith(half = setOf(Square(7, 3)))
        val fight = aFightBeside(large, aGoblin(NEAR, hp = 20) to Square(9, 3), terrain = low)
        val expected = listOf(PLAYER to 11, NEAR to 11)

        // When
        val actual = smashedIn(fight, *DESTROYING, 6, 5, 1, 11).struck()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a burst from a 2 by 2 crate catches only those within its radius of every square of it`() {
        // Given
        val large = MapObject(
            THE_CRATE, setOf(Square(5, 3), Square(6, 3), Square(5, 4), Square(6, 4)), 15, 5, emptySet(), emptySet(), emptySet(),
            null, false, BOLT,
        )
        val fight = aFightBeside(large, aGoblin(NEAR) to Square(7, 4), aGoblin(FAR) to Square(8, 4))
        val expected = listOf(PLAYER, NEAR)

        // When
        val actual = smashedIn(fight, *DESTROYING, 3, 3, 10, 10).savers()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a dead goblin beside the crate is not caught`() {
        // Given
        val fight = aFightBeside(aBurstingCrate(), aGoblin(NEAR, hp = 0) to Square(6, 4), aGoblin(FAR) to Square(7, 4))
        val expected = listOf(PLAYER to 6, FAR to 6)

        // When
        val actual = smashedIn(fight, *DESTROYING, 3, 3, 10, 10).struck()

        // Then
        assertEquals(expected, actual)
    }
}
