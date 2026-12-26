package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.decision.Next
import com.yonatankarp.reroll.kernel.decision.Option
import kotlin.test.Test
import kotlin.test.assertEquals

// Beside the safest way to a square, the player may walk the shorter way that gives more Opportunity Attacks (#416,
// the owner's option b): the rules offer it as a second answer for the square, walk it when chosen and count the
// attacks on the way walked, while the creatures the rules move keep the safest way. On open ground of 30 by 30.

private val PLAYER = ActorId.PLAYER

/** The fighter on 3,5, 10 feet from a goblin on 5,4, having moved [moved] feet. */
private fun theFighterNearAGoblin(moved: Int = 0) =
    anArena(thePlayer(SRD_FIGHTER) to Square(3, 5), aGoblin() to Square(5, 4)).standing(PLAYER, Square(3, 5), moved)

/** The walk to [to] the rules offer [actor]. */
private fun DndState.walkOffered(to: Square, actor: ActorId = PLAYER): Walk =
    READS.squaresToMove(this, actors.getValue(actor)).single { it.reach.square == to }

/** The shorter way to [to]'s feet and the foes it provokes, none where there is no shorter way. */
private fun DndState.shorterWayTo(to: Square): Pair<Int, List<ActorId>>? =
    walkOffered(to).shorter?.let { it.reach.feet to READS.provokedBy(this, actors.getValue(PLAYER), it) }

/** The rolls and the finished move [frame] pushes. */
private fun DndState.started(frame: DndFrame.Move): List<DndFrame> =
    moveStarted(frame, this, SRD_RULEBOOK).next.filterIsInstance<Next.Run<DndFrame>>().map { it.frame }

class ShorterWayTest {
    @Test
    fun `round the goblin's reach the safe way is 25 feet, and the shorter way past it 20 feet, provoking it`() {
        // Given
        val expected = 25 to (20 to listOf(GOBLIN))

        // When
        val fight = theFighterNearAGoblin()
        val actual = fight.walkOffered(Square(7, 4)).reach.feet to fight.shorterWayTo(Square(7, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with too few feet to go round, the only way provokes and there is no shorter one`() {
        // Given
        val expected = null

        // When
        val actual = theFighterNearAGoblin(moved = 10).shorterWayTo(Square(7, 4))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `where every way provokes alike, the cheapest is walked and there is no shorter one`() {
        // Given
        val fight = anArena(thePlayer(SRD_FIGHTER) to Square(5, 5), aGoblin() to Square(5, 4))
        val expected = null

        // When
        val actual = fight.shorterWayTo(Square(5, 8))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the shorter way is offered right after the safe one, and answers a move by it`() {
        // Given
        val fight = theFighterNearAGoblin()
        val asked = whereTo(fight, PLAYER, SRD_RULEBOOK).resume as MoveTo
        val ids = asked.options.map { it.id.value }
        val expected = listOf("7,4,shorter") to DndFrame.Move(PLAYER, Square(7, 4), shorter = true)

        // When
        val actual = listOf(ids[ids.indexOf("7,4") + 1]) to asked.answered(Option.Id("7,4,shorter"))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the creatures the rules move answer with the safe way`() {
        // Given
        val asked = whereTo(theFighterNearAGoblin(), PLAYER, SRD_RULEBOOK).resume as MoveTo
        val expected = DndFrame.Move(PLAYER, Square(7, 4))

        // When
        val actual = asked.answered(asked.toward(Square(7, 4)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking the shorter way, the goblin's Opportunity Attack comes first and the walk goes by the diagonal`() {
        // Given
        val fight = theFighterNearAGoblin()
        val shorter = checkNotNull(fight.walkOffered(Square(7, 4)).shorter)
        val expected = listOf(GOBLIN) to shorter.pathFrom(Square(3, 5))

        // When
        val frames = fight.started(DndFrame.Move(PLAYER, Square(7, 4), shorter = true))
        val actual = frames.filterIsInstance<DndFrame.AttackRoll>().map { it.attacker } to
            frames.filterIsInstance<DndFrame.FinishMove>().single().path

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `walking the safe way provokes nothing and goes round`() {
        // Given
        val fight = theFighterNearAGoblin()
        val expected = emptyList<ActorId>() to 25

        // When
        val frames = fight.started(DndFrame.Move(PLAYER, Square(7, 4)))
        val actual = frames.filterIsInstance<DndFrame.AttackRoll>().map { it.attacker } to
            frames.filterIsInstance<DndFrame.FinishMove>().single().feet

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a goblin the party can't see in the dark doesn't bend the way, and still makes its attack`() {
        // Given: from 0,3 every 15-foot way to 3,5 goes into and out of the goblin's reach on 1,5; a 20-foot one keeps off it
        val fight = aGoblinInTheDarkBesideTheFighter().standing(PLAYER, Square(0, 3))
        val expected = Triple(15, null, listOf(GOBLIN))

        // When
        val walk = fight.walkOffered(Square(3, 5))
        val actual = Triple(walk.reach.feet, walk.shorter, READS.provokedBy(fight, fight.actors.getValue(PLAYER), walk))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `with no fog, the party knows of the goblin, so the safe way goes round it and the shorter one is offered`() {
        // Given
        val fight = aGoblinInTheDarkBesideTheFighter().unfogged().standing(PLAYER, Square(0, 3))
        val expected = 20 to 15

        // When
        val walk = fight.walkOffered(Square(3, 5))
        val actual = walk.reach.feet to walk.shorter?.reach?.feet

        // Then
        assertEquals(expected, actual)
    }
}
