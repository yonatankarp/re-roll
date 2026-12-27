package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.marked
import com.yonatankarp.reroll.dnd.grid.terrainOf
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// Walking over the ground the wizard's Entangle roughened round 12,5, columns 11 to 14 of rows 4 to 7: each square of it
// costs double to enter, for foe and friend alike, until the wizard stops concentrating. The wizard stands on 2,2.

private val AIMED = Square(12, 5)

/** The wizard holding its Entangle round 12,5, on 2,2. */
private fun theEntanglingWizard() =
    anEntanglingWizard().copy(effects = listOf(roughGroundOf(AIMED)), concentratingOn = ENTANGLING) to Square(2, 2)

/** A goblin on [square] with the wizard's ground about. */
private fun aGoblinOn(square: Square) = anArena(aGoblin(goblinNumbered(1)) to square, theEntanglingWizard())

/** The feet [creature] walks to each of [squares], or null for one it can't reach this turn. */
private fun DndState.feetTo(creature: ActorId, vararg squares: Square): List<Int?> {
    val walks = actors.getValue(creature).squaresToMove(this, SRD_RULEBOOK).associate { it.reach.square to it.reach.feet }
    return squares.map { walks[it] }
}

/** The fighter companion with nothing in hand on 12,1 and a goblin on [goblin], with or without the wizard's ground. */
private fun theUnarmedFighterToward(goblin: Square, ground: Boolean): Pair<DndState, Actor> {
    val wizard = if (ground) theEntanglingWizard() else anEntanglingWizard() to Square(2, 2)
    val fight = anArena(anAlly() to Square(12, 1), aGoblin(goblinNumbered(1)) to goblin, wizard)
    return fight to fight.actors.getValue(ALLY)
}

/** The fighter player on [from] looking for a goblin in the fogged room, a wizard companion's Entangle round [aimed] when [ground]. */
private fun lookingInTheRoom(from: Square, ground: Boolean, aimed: Square = Square(4, 3)): Square? {
    val caster = ActorId("w")
    val wizard = aCompanion(caster, pregen = SRD_WIZARD, build = anEntanglingWizardsBuild())
        .let { if (ground) it.copy(effects = listOf(roughGroundOf(aimed, caster))) else it }
    val fight = aFoggedFight(thePlayer(SRD_FIGHTER) to from, aGoblin() to Square(9, 1), wizard to Square(0, 6))
    return fight.searchStep(fight.actors.getValue(ActorId.PLAYER), SRD_RULEBOOK)
}

/** Where the fighter companion with nothing in hand on [from] steps toward a goblin on [goblin] round the wall of column 8, rows 0 to 8, the wizard's Entangle round [ground] if any. */
private fun steppingRoundTheWall(from: Square, goblin: Square, ground: Square?): Square? {
    val wall = terrainOf(List(30) { ".".repeat(30) }.marked('#', *(0..8).map { Square(8, it) }.toTypedArray()))
    val wizard = anEntanglingWizard().let { wizard -> ground?.let { wizard.copy(effects = listOf(roughGroundOf(it))) } ?: wizard }
    val fight = anArena(anAlly() to from, aGoblin(goblinNumbered(1)) to goblin, wizard to Square(0, 20), terrain = wall)
    return fight.stepToward(fight.actors.getValue(ALLY), SRD_RULEBOOK)
}

class EntangleGroundTest {
    @Test
    fun `a goblin walking east into the ground pays double for each square of it`() {
        // Given
        val fight = aGoblinOn(Square(8, 5))
        val expected = listOf(5, 10, 20, 30)

        // When
        val actual = fight.feetTo(goblinNumbered(1), Square(9, 5), Square(10, 5), Square(11, 5), Square(12, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin walks round the ground where that is cheaper`() {
        // Given
        val fight = aGoblinOn(Square(8, 5))
        val expected = listOf(15, 15, 15, 20, 25)

        // When
        val actual = fight.feetTo(goblinNumbered(1), Square(9, 8), Square(10, 8), Square(11, 8), Square(12, 8), Square(13, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin inside the ground pays double until it steps out`() {
        // Given
        val fight = aGoblinOn(AIMED)
        val expected = listOf(10, 20, 25, 25, 25, 25)

        // When
        val actual = fight.feetTo(goblinNumbered(1), Square(13, 5), Square(14, 5), Square(15, 5), Square(16, 5), Square(12, 8), Square(12, 9))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ground is gone once the wizard stops concentrating`() {
        // Given
        val fight = aGoblinOn(Square(8, 5)).apply(DndEvent.ConcentrationEnded(ActorId.PLAYER))
        val expected = listOf(10, 15, 20, 25, 30)

        // When
        val actual = fight.feetTo(goblinNumbered(1), Square(10, 5), Square(11, 5), Square(12, 5), Square(13, 5), Square(14, 5))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the ground and the wizard's concentration are gone once the fight ends`() {
        // Given
        val fight = aGoblinOn(Square(8, 5))
        val expected = emptyList<ActiveEffect>() to null

        // When
        val actual = fight.apply(DndEvent.CombatEnded).actors.getValue(ActorId.PLAYER).let { it.effects to it.concentratingOn }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter reaching a goblin beside the ground stops off it`() {
        // Given
        val (fight, fighter) = theUnarmedFighterToward(Square(9, 6), ground = true)
        val expected = Square(10, 5)

        // When
        val actual = fight.stepToward(fighter, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no ground that fighter stops where it is found first`() {
        // Given
        val (fight, fighter) = theUnarmedFighterToward(Square(9, 6), ground = false)
        val expected = Square(8, 5)

        // When
        val actual = fight.stepToward(fighter, SRD_RULEBOOK)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `looking for a foe in the fog the fighter walks the ground as dearer`() {
        // Given
        val expected = listOf(Square(7, 2), Square(5, 2), Square(7, 2), Square(5, 2))

        // When
        val actual = listOf(
            lookingInTheRoom(Square(1, 0), ground = false), lookingInTheRoom(Square(1, 0), ground = true),
            lookingInTheRoom(Square(1, 3), ground = false), lookingInTheRoom(Square(1, 3), ground = true),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `round a wall the fighter weighs the walk through the ground as dearer`() {
        // Given
        val expected = listOf(Square(9, 8), Square(8, 9))

        // When
        val actual = listOf(
            steppingRoundTheWall(Square(6, 4), Square(10, 4), ground = null), steppingRoundTheWall(Square(6, 4), Square(10, 4), ground = Square(7, 10)),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `round a wall the fighter steps short of the ground where the walk on through it is dearer`() {
        // Given
        val expected = listOf(Square(9, 6), Square(9, 7))

        // When
        val actual = listOf(
            steppingRoundTheWall(Square(6, 6), Square(10, 4), ground = null), steppingRoundTheWall(Square(6, 6), Square(10, 4), ground = Square(8, 10)),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `looking for a foe in the fog the fighter takes the walk to the nearest unseen square round the ground`() {
        // Given
        val expected = Square(5, 4)

        // When
        val actual = lookingInTheRoom(Square(0, 0), ground = true, aimed = Square(3, 1))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `round a wall the fighter reckons the walk still to go through the ground as dearer`() {
        // Given
        val expected = listOf(Square(4, 9), Square(9, 10))

        // When
        val actual = listOf(
            steppingRoundTheWall(Square(4, 3), Square(12, 6), ground = Square(7, 8)), steppingRoundTheWall(Square(4, 4), Square(9, 2), ground = Square(6, 9)),
        )

        // Then
        assertEquals(expected, actual)
    }
}
