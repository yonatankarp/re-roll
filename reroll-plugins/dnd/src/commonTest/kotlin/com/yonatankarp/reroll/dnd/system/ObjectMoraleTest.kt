package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.dice.ScriptedDice
import com.yonatankarp.reroll.dnd.encounter.Break
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.MapObject
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.Combat
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndEvent.LeftFight.Way
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.state.FightPlan
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// A monster written to give up once so many of the objects on its map are destroyed, as Rudolph surrenders once two of
// the three power lines are. The fighter (longsword +5, 1d8+3) stands on 5,5 with the turn, the lines north of it on
// 5,4, 4,4 and 6,4, each Armor Class 14 with 40 Hit Points; the goblins stand far off.

private val PLAYER = ActorId.PLAYER
private val FIRST = ActorId("goblin-1")
private val SECOND = ActorId("goblin-2")
private val NORTH = MapObject.Id("line-north")
private val EAST = MapObject.Id("line-east")
private val SOUTH = MapObject.Id("line-south")
private val TWO_OF_THREE = Break.Destroyed(listOf(NORTH, EAST, SOUTH), count = 2)

private fun aLine(id: MapObject.Id, at: Square) = aCrate(at, ac = 14, hp = 40, id = id)

/** The three lines, north with [north] Hit Points left, east with [east] and south whole. */
private fun theLines(north: Int = 40, east: Int = 40) = listOf(
    Combat.Thing(aLine(NORTH, Square(5, 4)), north),
    Combat.Thing(aLine(EAST, Square(4, 4)), east),
    Combat.Thing(aLine(SOUTH, Square(6, 4)), 40),
)

/** The fighter with the turn beside [lines], and each of [goblins] far off, under the [breaks] their encounter set. */
private fun aFightBy(lines: List<Combat.Thing>, vararg goblins: Actor, breaks: Map<ActorId, FightPlan.Breaks>): DndState =
    anArenaWith(
        lines, thePlayer(SRD_FIGHTER) to Square(5, 5),
        *goblins.mapIndexed { place, it -> it to Square(20 + place * 2, 20) }.toTypedArray(),
        plan = FightPlan(emptyList(), breaks, emptyList()),
    )

private fun surrendersAt(at: Break) = FightPlan.Breaks(null, at)

/**
 * [first] run in [state] on dice showing [faces], and every frame it gives after it, depth first, until the turn passes,
 * the fight ends or the player is asked: what happened, and the state then.
 */
private fun ran(state: DndState, first: DndFrame, vararg faces: Int): Pair<List<DndEvent>, DndState> {
    val dice = ScriptedDice(faces.toList())
    var now = state
    val events = mutableListOf<DndEvent>()
    val frames = ArrayDeque(listOf(first))
    while (frames.isNotEmpty()) {
        val result = TACTIC_RULES.runFrame(frames.removeFirst(), now, dice)
        events += result.events.mapNotNull { (it as? Occurrence.Own)?.event }
        now = now.after(result.events)
        if (events.any { it == DndEvent.TurnAdvanced || it == DndEvent.CombatEnded }) break
        result.next.reversed().forEach { if (it is Next.Run) frames.addFirst(it.frame) }
    }
    return events to now
}

/** Who left the fight as the turn going on in [state] ended, and how. */
private fun leftAsTheTurnEnds(state: DndState): List<DndEvent.LeftFight> =
    ran(state, DndFrame.EndTurn).first.filterIsInstance<DndEvent.LeftFight>()

/**
 * The fighter's longsword at [line], the attack and damage on dice showing [faces], until it is asked what next: the
 * lines destroyed, who left the fight and whether it ended, and the state then.
 */
private fun smashingThrough(state: DndState, line: MapObject.Id, vararg faces: Int): Pair<List<DndEvent>, DndState> =
    ran(state, DndFrame.TakeAction(PLAYER, TurnChoice.Smash(WITH_THE_LONGSWORD, line)), *faces).let { (events, after) ->
        events.filter { it is DndEvent.ObjectDestroyed || it is DndEvent.LeftFight || it == DndEvent.CombatEnded } to after
    }

class ObjectMoraleTest {
    @Test
    fun `a goblin written to surrender once two of three lines are destroyed fights on while one is`() {
        // Given
        val fight = aFightBy(theLines(north = 0), aGoblin(FIRST), aGoblin(SECOND), breaks = mapOf(FIRST to surrendersAt(TWO_OF_THREE)))
        val expected = emptyList<DndEvent.LeftFight>()

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin written to surrender once two of three lines are destroyed surrenders as the turn ends once two are`() {
        // Given
        val fight = aFightBy(
            theLines(north = 0, east = 0), aGoblin(FIRST), aGoblin(SECOND), breaks = mapOf(FIRST to surrendersAt(TWO_OF_THREE)),
        )
        val expected = listOf(DndEvent.LeftFight(FIRST, Way.Surrendered))

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line hurt but not destroyed counts for nothing`() {
        // Given
        val fight = aFightBy(
            theLines(north = 0, east = 1), aGoblin(FIRST), aGoblin(SECOND), breaks = mapOf(FIRST to surrendersAt(TWO_OF_THREE)),
        )
        val expected = emptyList<DndEvent.LeftFight>()

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a line not listed in the break counts for nothing`() {
        // Given
        val fight = aFightBy(
            theLines(north = 0, east = 0), aGoblin(FIRST), aGoblin(SECOND),
            breaks = mapOf(FIRST to surrendersAt(Break.Destroyed(listOf(NORTH, SOUTH), count = 2))),
        )
        val expected = emptyList<DndEvent.LeftFight>()

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin written to flee once a line is destroyed flees as the turn ends`() {
        // Given
        val fight = aFightBy(
            theLines(east = 0), aGoblin(FIRST), aGoblin(SECOND),
            breaks = mapOf(FIRST to FightPlan.Breaks(Break.Destroyed(listOf(EAST)), null)),
        )
        val expected = listOf(DndEvent.LeftFight(FIRST, Way.Fled))

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a whole line written to give up together surrenders once the lines are destroyed`() {
        // Given
        val together = surrendersAt(Break.Destroyed(listOf(NORTH, EAST, SOUTH), count = 2, group = true))
        val fight = aFightBy(
            theLines(north = 0, east = 0), aGoblin(FIRST), aGoblin(SECOND), aGoblin(ActorId("goblin-3")),
            breaks = mapOf(FIRST to together, SECOND to together),
        )
        val expected = listOf(DndEvent.LeftFight(FIRST, Way.Surrendered), DndEvent.LeftFight(SECOND, Way.Surrendered))

        // When
        val actual = leftAsTheTurnEnds(fight)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter destroying the second line makes the goblin surrender as its turn ends, not the first`() {
        // Given
        val fight = aFightBy(
            theLines(north = 0, east = 5), aGoblin(FIRST), aGoblin(SECOND), breaks = mapOf(FIRST to surrendersAt(TWO_OF_THREE)),
        )
        val expected = listOf(DndEvent.ObjectDestroyed(EAST, emptySet()), DndEvent.LeftFight(FIRST, Way.Surrendered))

        // When
        val (smashed, after) = smashingThrough(fight, EAST, 15, 2)
        val actual = smashed + leftAsTheTurnEnds(after)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the last foe surrendering as its line is destroyed wins the fight at once`() {
        // Given
        val fight = aFightBy(
            theLines(north = 0, east = 5), aGoblin(FIRST), breaks = mapOf(FIRST to surrendersAt(TWO_OF_THREE)),
        )
        val expected = listOf(DndEvent.ObjectDestroyed(EAST, emptySet()), DndEvent.LeftFight(FIRST, Way.Surrendered), DndEvent.CombatEnded)

        // When
        val actual = smashingThrough(fight, EAST, 15, 2).first

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fight holds no break on an object its map does not have`() {
        // Given
        val onACart = surrendersAt(Break.Destroyed(listOf(NORTH, MapObject.Id("cart"))))
        val expected = "A break waits on an object the fight's map does not have"

        // When
        val actual = assertFailsWith<IllegalArgumentException> {
            aFightBy(theLines(), aGoblin(FIRST), breaks = mapOf(FIRST to onACart))
        }.message

        // Then
        assertEquals(expected, actual)
    }
}
