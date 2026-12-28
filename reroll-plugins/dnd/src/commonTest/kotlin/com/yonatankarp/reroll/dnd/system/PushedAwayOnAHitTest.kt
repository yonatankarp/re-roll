package com.yonatankarp.reroll.dnd.system

import com.yonatankarp.reroll.dnd.action.KnownAction
import com.yonatankarp.reroll.dnd.creature.size.Size
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// A stat block's hit that pushes its target straight away, as the SRD's satyr's Hooves push a Medium or smaller creature
// 10 feet (srd52 satyr; HitEffectFixture): as far as the ground lets it go, and never a creature larger than the size
// printed. The satyr on 5,4, its turn; the creature it kicks beside it on 5,5, with open ground behind it unless a goblin
// stands there.

private val SATYR = ActorId("satyr")
private val PLAYER = ActorId.PLAYER

/** A fight in which the satyr stands beside [target], with [others] standing where they stand. */
private fun theSatyrBeside(target: Actor, vararg others: Pair<Actor, Square>): DndState =
    anArena(fighter(SATYR, Actor.Side.Enemy, hp = 31, statBlock = SRD_SATYR) to Square(5, 4), target to Square(5, 5), *others)

/** What the satyr's Hooves leave on [target] once they hit. */
private fun DndState.kicked(target: ActorId): List<DndEvent> =
    leftOnAHit(actors.getValue(SATYR), KnownAction.Id.Printed(0), target, emptyList(), ARENA_RULEBOOK).mapNotNull { (it as? Occurrence.Own)?.event }

class PushedAwayOnAHitTest {
    @Test
    fun `the satyr's hooves push their target 10 feet straight away`() {
        // Given
        val expected = listOf(DndEvent.Moved(PLAYER, Square(5, 7), 0, listOf(Square(5, 5), Square(5, 6), Square(5, 7))))

        // When
        val actual = theSatyrBeside(thePlayer(SRD_FIGHTER)).kicked(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a push stops short of a creature standing in the way`() {
        // Given
        val expected = listOf(DndEvent.Moved(PLAYER, Square(5, 6), 0, listOf(Square(5, 5), Square(5, 6))))

        // When
        val actual = theSatyrBeside(thePlayer(SRD_FIGHTER), aGoblin() to Square(5, 7)).kicked(PLAYER)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the hooves push a creature of the size printed or smaller, and none larger or of no known size`() {
        // Given
        val sizes = Size.entries + null
        val expected = sizes.associateWith { it != null && it <= Size.Medium }

        // When
        val actual = sizes.associateWith { theSatyrBeside(aSizedGoblin(it)).kicked(GOBLIN).isNotEmpty() }

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a second push on the same hit goes on from where the first left its target`() {
        // Given
        val kicker = fighter(SATYR, Actor.Side.Enemy, hp = 31, statBlock = A_SATYR_KICKING_TWICE)
        val fight = anArena(kicker to Square(5, 4), thePlayer(SRD_FIGHTER) to Square(5, 5))
        val expected = listOf(
            DndEvent.Moved(PLAYER, Square(5, 6), 0, listOf(Square(5, 5), Square(5, 6))),
            DndEvent.Moved(PLAYER, Square(5, 7), 0, listOf(Square(5, 6), Square(5, 7))),
        )

        // When
        val actual = fight.kicked(PLAYER)

        // Then
        assertEquals(expected, actual)
    }
}
