package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.application.port.input.play.SaveFlaw
import com.yonatankarp.reroll.application.port.output.SaveFormat
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.kernel.actor.ActorId
import kotlin.test.Test
import kotlin.test.assertEquals

// A move's path as a save keeps it: the squares a walk went through, in order, on the move and on the walk still to
// finish, written only where the move kept one, so a save written before moves kept their paths reads as it was.

private val PLAYER = ActorId.PLAYER

/** The fighter's walk from 3,3 round to 3,6. */
private val THE_WALK = listOf(Square(3, 3), Square(2, 4), Square(2, 5), Square(3, 6))

private val THE_MOVE = DndEvent.Moved(PLAYER, Square(3, 6), 15, THE_WALK)

class MovePathSavedTest {
    @Test
    fun `a move that kept its path reads back with its squares in order`() {
        // Given
        val save = aSaveHolding(events = listOf(THE_MOVE))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walk still to finish reads back with its path`() {
        // Given
        val save = aSaveHolding(frames = listOf(DndFrame.FinishMove(PLAYER, Square(3, 6), 15, path = THE_WALK)))
        val expected = SaveFormat.Read.Saved(save)

        // When
        val actual = storedAndRead(save)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move that kept its path is written with each square of it after the feet`() {
        // Given
        val expected = """{"kind":"dnd5.5e:moved","actor":"player","to":{"x":3,"y":6},"feet":15,""" +
            """"path":[{"x":3,"y":3},{"x":2,"y":4},{"x":2,"y":5},{"x":3,"y":6}]}"""

        // When
        val actual = theJsonOfTheOneIn(aSaveHolding(events = listOf(THE_MOVE)))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move that kept no path is written without one`() {
        // Given
        val expected = """{"kind":"dnd5.5e:moved","actor":"player","to":{"x":3,"y":6},"feet":0}"""

        // When
        val actual = theJsonOfTheOneIn(aSaveHolding(events = listOf(DndEvent.Moved(PLAYER, Square(3, 6), 0))))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a move saved before moves kept their paths reads as one with no path`() {
        // Given
        val expected = SaveFormat.Read.Saved(aSaveHolding(events = listOf(DndEvent.Moved(PLAYER, Square(3, 6), 15))))

        // When
        val actual = dndJsonSaves.read(aSaveTextWith("""{"kind":"dnd5.5e:moved","actor":"player","to":{"x":3,"y":6},"feet":15}"""))

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a path that ends anywhere but where the move went is malformed at the move`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1"))

        // When
        val actual = dndJsonSaves.read(
            aSaveTextWith(
                """{"kind":"dnd5.5e:moved","actor":"player","to":{"x":3,"y":6},"feet":5,"path":[{"x":3,"y":5},{"x":3,"y":4}]}""",
            ),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walk still to finish whose path ends anywhere but where it goes is malformed at the walk`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.frame"))

        // When
        val actual = dndJsonSaves.read(
            aSaveTextWith(
                pushed(
                    """{"kind":"dnd5.5e:finishMove","actor":"player","to":{"x":3,"y":6},"feet":5,"dragged":[],""" +
                        """"path":[{"x":3,"y":5},{"x":3,"y":4}]}""",
                ),
            ),
        )

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a walk offered whose way ends anywhere but on its square is malformed at the walk`() {
        // Given
        val expected = SaveFormat.Read.Unreadable(SaveFlaw.Malformed("save.log.0.events.1.frame.decision.resume.walks.0"))

        // When
        val actual = dndJsonSaves.read(
            aSaveTextWith(
                waitingOn(
                    """{"kind":"dnd5.5e:moveTo","actor":"player","walks":[{"square":{"x":3,"y":6},"feet":10,""" +
                        """"path":[{"x":2,"y":6},{"x":2,"y":7}],"dragged":[]}]}""",
                ),
            ),
        )

        // Then
        assertEquals(expected, actual)
    }
}
