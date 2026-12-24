package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A walk dragging a goblin, played: the goblin dragged along makes no Opportunity Attack, and once the walk finishes it
// comes along to its square without spending movement, if the walker still holds it. The fighter on 5,5 holding a
// goblin warrior on 5,4, its turn first, on open ground of 30 by 30.

private val PLAYER = ActorId.PLAYER
private val TO = Square(5, 7)
private val NOTHING = emptyList<Occurrence<DndEvent>>()
private val THE_GOBLIN_BEHIND = listOf(draggedTo(GOBLIN, 5, 6))

/** What the fighter walking to [to] in this fight gives: what happened, and the frames to run next. */
private fun DndState.walking(to: Square) =
    TACTIC_RULES.runFrame(DndFrame.Move(PLAYER, to), this, noDice()).let { it.events to it.next }

/** What the fighter's walk to 5,7 finishing gives, dragging [dragged]. */
private fun DndState.finishing(dragged: List<Walk.Dragged>) =
    TACTIC_RULES.runFrame(DndFrame.FinishMove(PLAYER, TO, 20, dragged), this, noDice()).events

/** The squares the fighter is offered to move to, the first [count], each written as "x,y label". */
private fun DndState.squaresOffered(count: Int): List<String> {
    val moving = TACTIC_RULES.runFrame(DndFrame.TakeAction(PLAYER, TurnChoice.Move(30)), this, noDice())
    val asked = moving.next.filterIsInstance<Next.Ask<*, *>>().single().decision
    return asked.options.take(count).map { "${it.id.value} ${it.label}" }
}

private fun moved(actor: ActorId, x: Int, y: Int, feet: Int) = Occurrence.Own(DndEvent.Moved(actor, Square(x, y), feet))

class DraggedMoveTest {
    @Test
    fun `the fighter dragging the goblin provokes nothing and finishes its walk with the goblin`() {
        // Given
        val fight = theFighterHolding()
        val expected = NOTHING to listOf(
            Next.Run(DndFrame.FinishMove(PLAYER, TO, 20, listOf(draggedTo(GOBLIN, 4, 6)), path = through("5,5 4,6 5,7"))),
            Next.Run(DndFrame.CheckCombatEnd),
        )

        // When
        val actual = fight.walking(TO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the fighter walking off letting go of the goblin is slashed at by it`() {
        // Given
        val fight = theFighterHolding()
        val expected = emptyList<Occurrence<DndEvent>>() to listOf(
            Next.Run(DndFrame.AttackRoll(GOBLIN, SCIMITAR, PLAYER, opportunity = true, provokedFrom = Square(5, 5))),
            Next.Run(DndFrame.FinishMove(PLAYER, Square(5, 9), 20, path = through("5,5 4,6 3,7 4,8 5,9"))),
            Next.Run(DndFrame.CheckCombatEnd),
        )

        // When
        val actual = fight.walking(Square(5, 9))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin beside the walk that isn't dragged still makes its opportunity attack`() {
        // Given
        val fight = theFighterHolding(aGoblin(GOBLIN_2) to Square(6, 5))
        val expected = emptyList<Occurrence<DndEvent>>() to listOf(
            Next.Run(DndFrame.AttackRoll(GOBLIN_2, SCIMITAR, PLAYER, opportunity = true, provokedFrom = Square(5, 5))),
            Next.Run(DndFrame.FinishMove(PLAYER, TO, 20, listOf(draggedTo(GOBLIN, 4, 6)), path = through("5,5 4,6 5,7"))),
            Next.Run(DndFrame.CheckCombatEnd),
        )

        // When
        val actual = fight.walking(TO)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the goblin still held comes along without spending movement`() {
        // Given
        val fight = theFighterHolding()
        val expected = listOf(moved(PLAYER, 5, 7, 20), moved(GOBLIN, 5, 6, 0))

        // When
        val actual = fight.finishing(THE_GOBLIN_BEHIND)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin no longer held stays where it is`() {
        // Given
        val fight = theFighterHolding(goblin = aGoblin())
        val expected = listOf(moved(PLAYER, 5, 7, 20))

        // When
        val actual = fight.finishing(THE_GOBLIN_BEHIND)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin held by another creature instead stays where it is`() {
        // Given
        val fight = theFighterHolding(goblin = aGoblin(effects = listOf(grappledBy(ALLY))))
        val expected = listOf(moved(PLAYER, 5, 7, 20))

        // When
        val actual = fight.finishing(THE_GOBLIN_BEHIND)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two goblins dragged, the first no longer held stays and the second comes along`() {
        // Given
        val fight = theFighterHolding(aGoblin(GOBLIN_2) to Square(6, 4))
        val expected = listOf(moved(PLAYER, 5, 7, 20), moved(GOBLIN, 5, 6, 0))

        // When
        val actual = fight.finishing(listOf(draggedTo(GOBLIN_2, 4, 6)) + THE_GOBLIN_BEHIND)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `of two goblins dragged, the first comes along and the second no longer held stays`() {
        // Given
        val fight = theFighterHolding(aGoblin(GOBLIN_2) to Square(6, 4))
        val expected = listOf(moved(PLAYER, 5, 7, 20), moved(GOBLIN, 5, 6, 0))

        // When
        val actual = fight.finishing(THE_GOBLIN_BEHIND + draggedTo(GOBLIN_2, 4, 6))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a fighter dropped to 0 hit points drags nothing`() {
        // Given
        val fight = theFighterHolding(fighter = thePlayer(SRD_FIGHTER, hp = 0))
        val expected = NOTHING

        // When
        val actual = fight.finishing(THE_GOBLIN_BEHIND)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the squares offered say which walks drag the goblin`() {
        // Given
        val fight = theFighterHolding()
        val expected = listOf(
            "4,4 E5 (5 ft)", "4,5 E6 (5 ft)", "6,4 G5 (5 ft)", "6,5 G6 (5 ft)", "4,3 E4 (10 ft)", "5,3 F4 (10 ft)",
            "6,3 G4 (10 ft)", "4,6 E7 (10 ft, dragging goblin)", "5,6 F7 (10 ft, dragging goblin)",
            "6,6 G7 (10 ft, dragging goblin)", "3,3 D4 (20 ft, dragging goblin)", "3,4 D5 (20 ft, dragging goblin)",
        )

        // When
        val actual = fight.squaresOffered(12)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the squares offered dragging two goblins name both`() {
        // Given
        val fight = theFighterHolding(aHeldGoblin(GOBLIN_2) to Square(6, 4))
        val expected = listOf(
            "4,4 E5 (10 ft, dragging goblin and goblin-2)", "4,5 E6 (10 ft, dragging goblin and goblin-2)",
            "4,3 E4 (20 ft, dragging goblin and goblin-2)", "7,4 H5 (20 ft, dragging goblin and goblin-2)",
        )

        // When
        val actual = fight.squaresOffered(Int.MAX_VALUE).filter { "dragging" in it }.take(4)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the fighter holds first of three grapples comes along`() {
        // Given
        val fight = theFighterHolding(goblin = aGoblinHeldBy(listOf(PLAYER, ALLY, GOBLIN_2)))
        val expected = listOf(moved(PLAYER, 5, 7, 20), moved(GOBLIN, 5, 6, 0))

        // When
        val actual = fight.finishing(THE_GOBLIN_BEHIND)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the fighter holds second of three grapples comes along`() {
        // Given
        val fight = theFighterHolding(goblin = aGoblinHeldBy(listOf(ALLY, PLAYER, GOBLIN_2)))
        val expected = listOf(moved(PLAYER, 5, 7, 20), moved(GOBLIN, 5, 6, 0))

        // When
        val actual = fight.finishing(THE_GOBLIN_BEHIND)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the fighter holds last of three grapples comes along`() {
        // Given
        val fight = theFighterHolding(goblin = aGoblinHeldBy(listOf(ALLY, GOBLIN_2, PLAYER)))
        val expected = listOf(moved(PLAYER, 5, 7, 20), moved(GOBLIN, 5, 6, 0))

        // When
        val actual = fight.finishing(THE_GOBLIN_BEHIND)

        // Then
        assertEquals(expected, actual)
    }
}
