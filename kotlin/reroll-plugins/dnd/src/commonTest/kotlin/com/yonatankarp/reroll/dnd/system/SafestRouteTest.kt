package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.Tactic
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A mover picks its own way, and leaving a reach is what provokes, so the way the rules walk a creature to a square
// is the one that provokes the fewest Opportunity Attacks within the movement it has left, the cheapest of those; the
// board's marks read that way. On open ground of 30 by 30, the fighter's turn, with its 30 feet.

private val PLAYER = ActorId.PLAYER

/** The feet [actor]'s walk to [to] costs, and the foes it provokes, as the board reads them. */
private fun DndState.wayTo(to: Square, actor: ActorId = PLAYER): Pair<Int, List<ActorId>> {
    val mover = actors.getValue(actor)
    val walk = READS.squaresToMove(this, mover).single { it.reach.square == to }
    return walk.reach.feet to READS.provokedBy(this, mover, walk)
}

/** The fighter on 3,5, 10 feet from a goblin on 5,4, having moved [moved] feet. */
private fun theFighterNearAGoblin(moved: Int = 0) =
    anArena(thePlayer(SRD_FIGHTER) to Square(3, 5), aGoblin() to Square(5, 4)).standing(PLAYER, Square(3, 5), moved)

/** The toll of a goblin's step from [from] to [to], away from the fighter on 5,5 with a glaive (10 feet) and a dagger (5 feet). */
private fun aGoblinSteppingAwayFromTheGlaive(from: Square, to: Square): Int {
    val fight = anArena(theFighterMastering("glaive", "dagger") to Square(5, 5), aGoblin() to from)
    return fight.provocations(fight.actors.getValue(GOBLIN), MASTERY_RULEBOOK)(from, to)
}

class SafestRouteTest {
    @Test
    fun `the fighter walks round the goblin's reach to a square past it for 5 feet more, provoking nothing`() {
        // Given: the straight way, 20 feet, goes into the goblin's reach and out of it
        val expected = 25 to emptyList<ActorId>()

        // When
        val actual = theFighterNearAGoblin().wayTo(Square(7, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with 20 feet left, too few to go round, the walk past the goblin still provokes it`() {
        // Given
        val expected = 20 to listOf(GOBLIN)

        // When
        val actual = theFighterNearAGoblin(moved = 10).wayTo(Square(7, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a square reached only by a way that provokes is still offered, the way provoking`() {
        // Given: 15 feet left, so 6,2 only by the diagonal through 4,4 and 5,3, inside the goblin's reach
        val expected = 15 to listOf(GOBLIN)

        // When
        val actual = theFighterNearAGoblin(moved = 15).wayTo(Square(6, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `beside one goblin, a walk away provokes only it, going round the second's reach that every 20-foot way crosses`() {
        // Given: the fighter on 5,5, a goblin beside it on 5,6 and another on 3,3; every 20-foot way to 1,3 goes into
        // and out of the second's reach, a 25-foot one keeps 10 feet off it
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 6), aGoblin(GOBLIN_2) to Square(3, 3))
        val expected = 25 to listOf(GOBLIN)

        // When
        val actual = fight.wayTo(Square(1, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two ways that provoke the same, the cheaper is walked`() {
        // Given: beside the goblin, every way to 5,8 leaves its reach; the straight one is the cheapest
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = 15 to listOf(GOBLIN)

        // When
        val actual = fight.wayTo(Square(5, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two ways as cheap that provoke the same, the walk keeps the one found first, so the board's route holds still`() {
        // Given: 5,6 is 10 feet from 3,5 by 4,5 or by 4,6, the goblin far off; the search goes through 4,5 first
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(3, 5), aGoblin() to Square(20, 20))
        val expected = listOf(Square(4, 5), Square(5, 6))

        // When
        val actual = READS.squaresToMove(fight, fight.actors.getValue(PLAYER)).single { it.reach.square == Square(5, 6) }.reach.path

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `having Disengaged, the fighter walks the cheapest way, through the goblin's reach`() {
        // Given
        val fight = theFighterNearAGoblin()
            .withPlayer { it.copy(effects = it.effects + tookThe(Tactic.Disengage, by = PLAYER)) }
        val expected = 20 to emptyList<ActorId>()

        // When
        val actual = fight.wayTo(Square(7, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin out of Reactions is no reason to go round its reach`() {
        // Given
        val spent = aGoblin().let { it.copy(budget = it.budget.copy(reaction = false)) }
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(3, 5), spent to Square(5, 4))
        val expected = 20 to emptyList<ActorId>()

        // When
        val actual = fight.wayTo(Square(7, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a climber goes round the reach on the way that provokes fewer, though walking is as cheap`() {
        // Given: brambles all round the goblin but the way through its reach; the fighter, with a Climb Speed, climbs them at no extra cost
        val brambles = (2..8).flatMap { x -> (2..7).map { y -> Square(x, y) } }
            .filter { it.feetTo(Square(5, 4)) > 5 && it != Square(3, 5) && it != Square(7, 4) }
        val map = List(30) { ".".repeat(30) }.marked('~', *brambles.toTypedArray())
        val climber = aSwimmingFighter(A_CLIMBING_SWIMMING_FIGHTER)
        val fight = anArena(climber to Square(3, 5), aGoblin() to Square(5, 4), terrain = terrainOf(map))
        val expected = 25 to emptyList<ActorId>()

        // When
        val actual = fight.wayTo(Square(7, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step out of the glaive's 10 feet is tolled, though the dagger's 5 feet were already behind`() {
        // Given: from 10 feet off the fighter to 15
        val expected = 1

        // When
        val actual = aGoblinSteppingAwayFromTheGlaive(Square(5, 3), Square(5, 2))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a step out of the dagger's 5 feet is tolled, as the attack it provokes is made with the dagger`() {
        // Given: from beside the fighter to 10 feet off, still in the glaive's reach
        val expected = 1

        // When
        val actual = aGoblinSteppingAwayFromTheGlaive(Square(5, 4), Square(5, 3))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a climber beside the goblin climbs the brambles in its reach for the shorter way, not the walk that leaves the reach at once`() {
        // Given: brambles on 5,4, 6,4, 6,5 and 6,6, in the reach of the goblin on 5,5; walking, the cheapest way from
        // 4,4 to 7,5 leaves the reach on its first step, round the brambles, for 20 feet; climbing, the way through them
        // leaves it on its last for 15, and each gives the goblin one attack
        val map = List(30) { ".".repeat(30) }.marked('~', Square(5, 4), Square(6, 4), Square(6, 5), Square(6, 6))
        val climber = aSwimmingFighter(A_CLIMBING_SWIMMING_FIGHTER)
        val fight = anArena(climber to Square(4, 4), aGoblin() to Square(5, 5), terrain = terrainOf(map))
        val expected = 15 to listOf(GOBLIN)

        // When
        val actual = fight.wayTo(Square(7, 5))

        // Then
        assertEquals(expected, actual)
    }
}
