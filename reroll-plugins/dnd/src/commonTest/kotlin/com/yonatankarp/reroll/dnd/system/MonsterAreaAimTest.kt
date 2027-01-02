package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.condition.Condition
import com.yonatankarp.reroll.dnd.damage.DamageType
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// Where a monster aims an area save (the breather, BreatherFixture) to catch the foe it picked: at that foe, or at
// another it sees where that still catches the first, spares more of its own side, and then catches more foes. The
// breather on 1,3, its turn, first in the Initiative order; the others in the order given. Its Bolt is a 30-foot line 5
// feet wide, its Ball a 10-foot sphere bursting at the corner south-east of the square aimed at, within 60 feet.

private val BREATHER = ActorId("breather")
private val PLAYER = ActorId.PLAYER
private val RIVAL = ActorId("rival")
private val BREATH = KnownAction.Id.Printed(0)
private val BOLT = KnownAction.Id.Printed(1)
private val BALL = KnownAction.Id.Printed(2)

/** The breather on 1,3 and [others] each on its square, in that Initiative order, on [terrain]. */
private fun theBreatherAmong(vararg others: Pair<Actor, Square>, terrain: Terrain = openGround(30, 30)): DndState =
    anArena(fighter(BREATHER, Actor.Side.Enemy, hp = 40, statBlock = A_BREATHER) to Square(1, 3), *others, terrain = terrain)

/** At whom the breather aims its [action] to catch the fighter, and whom it catches, in the order they save. */
private fun DndState.aimed(action: KnownAction.Id.Printed): Pair<ActorId, List<ActorId>>? {
    val breather = actors.getValue(BREATHER)
    val printed = requireNotNull(breather.saveActionOf(action, ARENA_RULEBOOK))
    return aimedToCatch(breather, printed, action.index, actors.getValue(PLAYER), ARENA_RULEBOOK)?.let { aim -> aim.at.id to aim.caught.map { it.id } }
}

class MonsterAreaAimTest {
    @Test
    fun `a line is aimed at a farther foe where that catches the foe picked as well`() {
        // Given: the ally five squares past the fighter and one south, off the line straight east; the line toward it
        // passes a third of a square south of the fighter's middle, two thirds of the fighter's square still in it
        val fight = theBreatherAmong(anAlly() to Square(7, 4), thePlayer(SRD_FIGHTER) to Square(3, 3))
        val expected = ALLY to listOf(PLAYER, ALLY)

        // When
        val actual = fight.aimed(BOLT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a cone is aimed at another foe where that catches the foe picked and spares the breather's own side`() {
        // Given: aimed east at the fighter the cone also catches the ally and a goblin, each at its far edge; aimed at the
        // ally, a square south for every three east, it leaves the goblin out
        val fight = theBreatherAmong(aGoblin() to Square(4, 2), thePlayer(SRD_FIGHTER) to Square(3, 3), anAlly() to Square(4, 4))
        val expected = ALLY to listOf(PLAYER, ALLY)

        // When
        val actual = fight.aimed(BREATH)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area is aimed to spare the breather's own side before it is aimed to catch more foes`() {
        // Given: straight east the line catches the fighter, two rivals and a goblin; toward the ally on 7,4 it catches the
        // fighter and the ally, with about a third of the nearer rival's square in it, a sixth of the other's and none of
        // the goblin's
        val fight = theBreatherAmong(
            thePlayer(SRD_FIGHTER) to Square(3, 3), anAlly(RIVAL) to Square(5, 3), anAlly(ActorId("another rival")) to Square(6, 3),
            aGoblin() to Square(7, 3), anAlly() to Square(7, 4),
        )
        val expected = ALLY to listOf(PLAYER, ALLY)

        // When
        val actual = fight.aimed(BOLT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area that bursts is aimed to spare the breather itself`() {
        // Given: the sphere centred on the fighter, one square off, catches the breather; centred on the ally it does not
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(2, 3), anAlly() to Square(3, 3))
        val expected = ALLY to listOf(PLAYER, ALLY)

        // When
        val actual = fight.aimed(BALL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area is not aimed at the creature that charmed the breather, though that would catch more foes`() {
        // Given: toward the ally the line catches the fighter and the ally, but the ally has charmed the breather
        val fight = anArena(
            fighter(BREATHER, Actor.Side.Enemy, hp = 40, statBlock = A_BREATHER).copy(effects = listOf(given(Condition.Charmed, by = ALLY))) to Square(1, 3),
            anAlly() to Square(7, 4), thePlayer(SRD_FIGHTER) to Square(3, 3),
        )
        val expected = PLAYER to listOf(PLAYER)

        // When
        val actual = fight.aimed(BOLT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area that would catch the creature that charmed the breather is not used`() {
        // Given: the ally that has charmed the breather in the line behind the fighter, and no other aim to catch the fighter
        val fight = anArena(
            fighter(BREATHER, Actor.Side.Enemy, hp = 40, statBlock = A_BREATHER).copy(effects = listOf(given(Condition.Charmed, by = ALLY))) to Square(1, 3),
            thePlayer(SRD_FIGHTER) to Square(3, 3), anAlly() to Square(6, 3),
        )
        val expected = null

        // When
        val actual = fight.aimed(BOLT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area is offered at a foe that only an aim at another foe catches`() {
        // Given: the cone aimed at the fighter, three squares east and two south, misses its square; the cone aimed at
        // the ally, one square off both ways, catches it
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(4, 5), anAlly() to Square(2, 4))
        val expected = listOf("monster:0|player", "monster:0|ally")

        // When
        val actual = requireNotNull(ARENA_RULES.nextDecision(fight)).options.map { it.id.value }.filter { it.startsWith("monster:0|") }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area is aimed at the foe picked where another aim is no better`() {
        // Given: straight east the line catches the fighter and a rival, and toward the ally the fighter and the ally
        val fight = theBreatherAmong(anAlly() to Square(7, 4), thePlayer(SRD_FIGHTER) to Square(3, 3), anAlly(RIVAL) to Square(7, 3))
        val expected = PLAYER to listOf(PLAYER, RIVAL)

        // When
        val actual = fight.aimed(BOLT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area is not aimed at a foe where that misses the foe picked`() {
        // Given: two rivals side by side to the south, whom one line catches, far from the line to the fighter
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(3, 3), anAlly() to Square(1, 5), anAlly(RIVAL) to Square(1, 6))
        val expected = PLAYER to listOf(PLAYER)

        // When
        val actual = fight.aimed(BOLT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a sphere is centred on another foe in range where that catches the foe picked as well`() {
        // Given: the ball round the fighter spans columns 9 to 12, missing the ally on 8; round the ally, columns 7 to 10
        val fight = theBreatherAmong(anAlly() to Square(8, 3), thePlayer(SRD_FIGHTER) to Square(10, 3))
        val expected = ALLY to listOf(PLAYER, ALLY)

        // When
        val actual = fight.aimed(BALL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the foe picked saves with the cover it has from the corner a sphere centred on another foe bursts at`() {
        // Given: the ball bursts at the corner south-east of the ally on 8,3; a wall on 9,3 in the way of two of the lines
        // from there to the fighter's corners; the 2d6 shows 3 and 4; the fighter's save 10, +1 and +2 for its half cover,
        // meets DC 13 and halves the 7, the ally's shows 1
        val walled = groundWith(walls = setOf(Square(9, 3)))
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(10, 3), anAlly() to Square(8, 3), terrain = walled)
        val expected = listOf(fire(PLAYER, 3), fire(ALLY, 7))

        // When
        val actual = fight.played(DndFrame.TakeAction(BREATHER, TurnChoice.Use(BALL, PLAYER, TurnChoice.Use.Looks.HitPoints(12))), 3, 4, 10, 1).damaged()

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area is not aimed at a foe the breather does not see`() {
        // Given: the ally the ball would be centred on invisible
        val unseen = anAlly().copy(effects = listOf(given(Condition.Invisible, by = ALLY)))
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(10, 3), unseen to Square(8, 3))
        val expected = PLAYER to listOf(PLAYER)

        // When
        val actual = fight.aimed(BALL)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area is not aimed at a foe past its feet`() {
        // Given: straight east the line catches the fighter and a goblin; toward the ally 35 feet off, past the line's 30,
        // it would spare the goblin
        val fight = theBreatherAmong(thePlayer(SRD_FIGHTER) to Square(3, 3), aGoblin() to Square(6, 3), anAlly() to Square(8, 4))
        val expected = PLAYER to listOf(PLAYER, GOBLIN)

        // When
        val actual = fight.aimed(BOLT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `an area is not aimed at a foe behind total cover from the breather`() {
        // Given: walls on 7,2 and 7,3 hide the ally on 8,2, round whom the ball would catch the fighter and spare the
        // goblin that the ball round the fighter catches
        val walled = groundWith(walls = setOf(Square(7, 2), Square(7, 3)))
        val fight = theBreatherAmong(
            thePlayer(SRD_FIGHTER) to Square(9, 1), anAlly() to Square(8, 2), aGoblin() to Square(11, 1), terrain = walled,
        )
        val expected = PLAYER to listOf(PLAYER, ALLY, GOBLIN)

        // When
        val actual = fight.aimed(BALL)

        // Then
        assertEquals(expected, actual)
    }
}

private fun Played.damaged(): List<DndEvent.Damaged> = events.mapNotNull { (it as? Occurrence.Own)?.event as? DndEvent.Damaged }

private fun fire(creature: ActorId, amount: Int) = DndEvent.Damaged(creature, amount, critical = false, massive = false, type = DamageType.Fire)
