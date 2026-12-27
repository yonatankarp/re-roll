package com.yonatankarp.reroll.dnd.view.cue

import com.yonatankarp.reroll.application.port.input.shown.Cue
import com.yonatankarp.reroll.dnd.grid.Square
import com.yonatankarp.reroll.dnd.state.DndState
import com.yonatankarp.reroll.dnd.system.DRAKE
import com.yonatankarp.reroll.dnd.system.LEGENDARY_RULEBOOK
import com.yonatankarp.reroll.dnd.system.aDrake
import com.yonatankarp.reroll.dnd.system.legendarySpent
import com.yonatankarp.reroll.dnd.system.openGround
import com.yonatankarp.reroll.dnd.view.DndView
import com.yonatankarp.reroll.dnd.view.ShippedWords
import com.yonatankarp.reroll.dnd.view.board.HOLLIS
import com.yonatankarp.reroll.dnd.view.board.aFightOn
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// A Legendary Action plays on the board as the option taken, from the use of the option's own pool, and the log tells
// both uses: Hollis facing a drake made up with a Tail Swipe, its option after one told.

private val THE_LAIR_VIEW = DndView(LEGENDARY_RULEBOOK, ShippedWords)

/** Hollis on 5,5 facing the swiping drake on 5,4. */
private fun hollisFacingTheDrake(): DndState =
    aFightOn(openGround(10, 10), HOLLIS to Square(5, 5), aDrake() to Square(5, 4))

class LegendaryActionCueTest {
    @Test
    fun `the use of the tail swipe's own pool plays as the tail swipe`() {
        // Given: the made-up stat block prints no name, so the line names the drake by its id
        val expected = Cue.Legendary(DRAKE, "Tail Swipe", "drake uses Tail Swipe.")

        // When
        val actual = THE_LAIR_VIEW.cue(Occurrence.Own(legendarySpent().last()), hollisFacingTheDrake())

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `the use of a legendary action plays nothing of its own`() {
        // Given
        val legendary = Occurrence.Own(legendarySpent().first())

        // When
        val actual = THE_LAIR_VIEW.cue(legendary, hollisFacingTheDrake())

        // Then
        assertNull(actual)
    }

    @Test
    fun `the use of a legendary action is told in the log`() {
        // Given
        val expected = "drake takes a Legendary Action."

        // When
        val actual = THE_LAIR_VIEW.line(Occurrence.Own(legendarySpent().first()), hollisFacingTheDrake())

        // Then
        assertEquals(expected, actual)
    }
}
