package com.yonatankarp.reroll.dnd.save

import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.system.DndEffect
import com.yonatankarp.reroll.dnd.system.DndFrame
import com.yonatankarp.reroll.dnd.system.DndResume
import kotlin.test.Test
import kotlin.test.assertEquals

// Every kind of the D&D rules' own events, steps, questions and story effects is among the samples a save holds, so a
// kind added to the rules is saved and read back, and written in the golden save, before any player's save holds it.
class EveryKindSampledTest {
    @Test
    fun `every kind of event the rules tell is among the events saved`() {
        // Given
        val expected = kindsOf(DndEvent::class.java)

        // When
        val actual = kindsAmong(EVERY_EVENT)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every kind of step the rules run is among the steps saved`() {
        // Given
        val expected = kindsOf(DndFrame::class.java)

        // When
        val actual = kindsAmong(EVERY_FRAME)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every kind of question the rules ask is among the questions saved`() {
        // Given
        val expected = kindsOf(DndResume::class.java)

        // When
        val actual = kindsAmong(EVERY_RESUME)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `every kind of effect a story makes the rules do is among the effects saved`() {
        // Given
        val expected = kindsOf(DndEffect::class.java)

        // When
        val actual = kindsAmong(EVERY_EFFECT_OF_A_STORY)

        // Then
        assertEquals(expected, actual)
    }
}
