package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.THE_VIEW
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.event.Occurrence
import kotlin.test.Test
import kotlin.test.assertEquals

// What the journal tells of the story setting the hero, Hollis Brand, apart from the party and bringing them back,
// which it does only between fights.

private val SET_APART = DndEvent.ApartChanged(ActorId.PLAYER, apart = true)
private val BROUGHT_BACK = DndEvent.ApartChanged(ActorId.PLAYER, apart = false)

class ApartLinesTest {
    @Test
    fun `a member set apart is told by name`() {
        // Given
        val expected = "Hollis Brand is set apart from the party."

        // When
        val actual = told(SET_APART, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a member brought back is told rejoining the party`() {
        // Given
        val expected = "Hollis Brand rejoins the party."

        // When
        val actual = told(BROUGHT_BACK, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a member set apart plays no cue`() {
        // Given
        val expected = null

        // When
        val actual = THE_VIEW.cue(Occurrence.Own(SET_APART), HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }
}
