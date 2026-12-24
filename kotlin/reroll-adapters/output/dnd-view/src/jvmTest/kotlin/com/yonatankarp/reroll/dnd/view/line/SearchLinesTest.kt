package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.view.THE_ROADSIDE
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// What the player is told of a Search that saw none of the foes that hid.

private val SEARCHED_BLIND = DndEvent.SearchedBlind(ActorId.PLAYER)

class SearchLinesTest {
    @Test
    fun `a search that sees no one is told`() {
        // Given
        val expected = "You search, but can see nothing."

        // When
        val actual = told(SEARCHED_BLIND)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a search that sees no one plays no cue`() {
        // When
        val actual = THE_VIEW.cue(Occurrence.Own(SEARCHED_BLIND), THE_ROADSIDE)

        // Then
        assertNull(actual)
    }
}
