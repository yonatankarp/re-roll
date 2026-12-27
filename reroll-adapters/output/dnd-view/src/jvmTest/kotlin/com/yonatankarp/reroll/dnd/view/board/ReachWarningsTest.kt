package com.yonatankarp.reroll.dnd.view.board

import com.yonatankarp.reroll.application.port.input.shown.Combat
import com.yonatankarp.reroll.dnd.check.Dc
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.grid.battlemap.Picture
import com.yonatankarp.reroll.dnd.grid.ground.Terrain
import com.yonatankarp.reroll.dnd.state.ActiveEffect
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import com.yonatankarp.reroll.dnd.system.FightReads
import com.yonatankarp.reroll.dnd.system.MoveTo
import com.yonatankarp.reroll.dnd.system.SRD_RULEBOOK
import com.yonatankarp.reroll.dnd.system.TurnChoice
import com.yonatankarp.reroll.dnd.system.TurnOf
import com.yonatankarp.reroll.dnd.system.Walk
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.anEffect
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Decision
import com.yonatankarp.reroll.kernel.decision.Option
import com.yonatankarp.reroll.run.turn.Pending
import kotlin.test.Test
import kotlin.test.assertEquals

// Hollis Brand walking out of goblins' reach, on the turn or once asked where to: the words warning of who may strike, three
// goblin warriors numbered as they joined and named in the order the walk leaves their reach.

private val ON_THE_TURN = TurnOf(ActorId.PLAYER, listOf(TurnChoice.Move(30), TurnChoice.Pass))

/** A third goblin warrior. */
private val GOBLIN_3 = ActorId("goblin-3")

private fun theBoardWhile(resume: DndResume, state: DndState, options: List<Option>): Combat.Board? =
    THE_VIEW.combat(Pending.OfSystem(Decision<DndFrame, DndResume>("dnd5.5e:test", ActorId.PLAYER, "Asked", options, resume)), state)?.board

private fun theWarningOnTheTurnAt(state: DndState, x: Int, y: Int): String? =
    theBoardWhile(ON_THE_TURN, state, ON_THE_TURN.choices.map { it.option })?.spots.orEmpty().first { it.square == Combat.Square(x, y) }.warning

/** Hollis on 0,0 of a room five squares by two, beside a goblin warrior on 1,1. */
private val BESIDE_A_GOBLIN = aFightOn(groundOf(listOf(".....", ".....")), HOLLIS to Square(0, 0), aGoblin() to Square(1, 1))

/** Hollis on 1,1 of a room six squares by three, three goblin warriors around him on 0,0, 0,2 and 2,2. */
private val AMONG_THREE_GOBLINS = aFightOn(
    groundOf(listOf("......", "......", "......")),
    HOLLIS to Square(1, 1),
    aGoblin() to Square(0, 0),
    aGoblin(GOBLIN_2) to Square(0, 2),
    aGoblin(GOBLIN_3) to Square(2, 2),
)

/**
 * Hollis on 3,1 of a room five squares by two, goblin warrior 1 on 2,0 and goblin warrior 2 on 4,0: walking west to 0,1
 * leaves warrior 2's reach at the first step and warrior 1's at the last.
 */
private val BETWEEN_TWO_GOBLINS = aFightOn(
    groundOf(listOf(".....", ".....")),
    HOLLIS to Square(3, 1),
    aGoblin() to Square(2, 0),
    aGoblin(GOBLIN_2) to Square(4, 0),
)

/**
 * Hollis on 3,5 of open ground with goblin warrior 1 on 5,4 and goblin warrior 2 beside him on 2,5: to 7,4 the safe way
 * goes round warrior 1's reach and leaves warrior 2's alone, the shorter way leaves both.
 */
private val PAST_A_GOBLIN_AWAY_FROM_ANOTHER = aFightOn(
    groundOf(List(9) { "........." }),
    HOLLIS to Square(3, 5),
    aGoblin() to Square(5, 4),
    aGoblin(GOBLIN_2) to Square(2, 5),
)

/** Asked where Hollis walks in [state], as the rules ask it. */
private fun whereTo(state: DndState): MoveTo =
    MoveTo(ActorId.PLAYER, FightReads.of(SRD_RULEBOOK).squaresToMove(state, state.actors.getValue(ActorId.PLAYER)))

class ReachWarningsTest {
    @Test
    fun `walking out of a goblin's reach on the turn warns that it may strike, naming it`() {
        // Given
        val expected = "Leaving the reach of Goblin Warrior: it may strike you"

        // When
        val actual = theWarningOnTheTurnAt(BESIDE_A_GOBLIN, 3, 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walk that stays in a goblin's reach warns of nothing`() {
        // Given
        val expected: String? = null

        // When
        val actual = theWarningOnTheTurnAt(BESIDE_A_GOBLIN, 1, 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking out of three goblins' reach names each of them and warns that they may strike`() {
        // Given
        val expected = "Leaving the reach of Goblin Warrior 1, Goblin Warrior 2 and Goblin Warrior 3: they may strike you"

        // When
        val actual = theWarningOnTheTurnAt(AMONG_THREE_GOBLINS, 5, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking out of the reach of a goblin hidden from the party warns of nothing`() {
        // Given
        val hidden = aGoblin(effects = listOf(anEffect("tactic:hide", ActiveEffect.What.Hidden(Dc.of(30)))))
        val room = Picture.of("room.webp", Picture.Crop(0, 0, 500, 200), 5, 2)
        val unseen = aFightOn(groundOf(listOf(".....", ".....")), HOLLIS to Square(0, 0), hidden to Square(1, 1), picture = room)
        val expected: String? = null

        // When
        val actual = theWarningOnTheTurnAt(unseen, 3, 0)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked where to walk, a walk out of a goblin's reach warns that it may strike, naming it`() {
        // Given
        val walk = Walk(requireNotNull(Terrain.Reach.parse(Square(3, 0), 15, listOf(Square(1, 0), Square(2, 0), Square(3, 0)))), emptyList())
        val asked = MoveTo(ActorId.PLAYER, listOf(walk))
        val expected = "Leaving the reach of Goblin Warrior: it may strike you"

        // When
        val actual = theBoardWhile(asked, BESIDE_A_GOBLIN, asked.options)?.spots?.single()?.warning

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking out of two goblins' reach names them in the order the walk leaves their reach`() {
        // Given
        val expected = "Leaving the reach of Goblin Warrior 2 and Goblin Warrior 1: they may strike you"

        // When
        val actual = theWarningOnTheTurnAt(BETWEEN_TWO_GOBLINS, 0, 1)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `on the turn, a square with a shorter way warns of the foes its safe way leaves, not those of the shorter way`() {
        // Given
        val expected = true to "Leaving the reach of Goblin Warrior 2: it may strike you"

        // When
        val spot = theBoardWhile(ON_THE_TURN, PAST_A_GOBLIN_AWAY_FROM_ANOTHER, ON_THE_TURN.choices.map { it.option })?.spots.orEmpty().first { it.square == Combat.Square(7, 4) }
        val actual = (spot.shorter != null) to spot.warning

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `asked where to walk, a square with a shorter way warns of the foes its safe way leaves, not those of the shorter way`() {
        // Given
        val asked = whereTo(PAST_A_GOBLIN_AWAY_FROM_ANOTHER)
        val expected = true to "Leaving the reach of Goblin Warrior 2: it may strike you"

        // When
        val spot = theBoardWhile(asked, PAST_A_GOBLIN_AWAY_FROM_ANOTHER, asked.options)?.spots.orEmpty().first { it.square == Combat.Square(7, 4) }
        val actual = (spot.shorter != null) to spot.warning

        // Then
        assertEquals(expected, actual)
    }
}
