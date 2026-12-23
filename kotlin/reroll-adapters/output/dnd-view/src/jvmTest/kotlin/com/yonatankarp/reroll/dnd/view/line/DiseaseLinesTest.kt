package com.yonatankarp.reroll.dnd.view.line

import com.yonatankarp.reroll.dnd.state.Actor
import com.yonatankarp.reroll.dnd.state.DndEvent
import com.yonatankarp.reroll.dnd.view.HOLLIS_CHOSEN
import com.yonatankarp.reroll.dnd.view.told
import com.yonatankarp.reroll.kernel.actor.ActorId
import com.yonatankarp.reroll.kernel.content.ContentId
import kotlin.test.Test
import kotlin.test.assertEquals

// What the player is told of a disease caught, fought and cured, and of time passing.

private val SIGHT_ROT = requireNotNull(ContentId.parse("srd52:disease/sight-rot"))

class DiseaseLinesTest {
    @Test
    fun `a disease caught is told by its name`() {
        // Given
        val caught = DndEvent.DiseaseCaught(ActorId.PLAYER, Actor.Infection(SIGHT_ROT, 0))
        val expected = "Hollis Brand catches Sight Rot."

        // When
        val actual = told(caught, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a disease cured is told by its name`() {
        // Given
        val cured = DndEvent.DiseaseCured(ActorId.PLAYER, SIGHT_ROT)
        val expected = "Hollis Brand is cured of Sight Rot."

        // When
        val actual = told(cured, HOLLIS_CHOSEN)

        // Then
        assertEquals(expected, actual)
    }

    @Test
    fun `a disease nearer its symptoms or fought, and hours passing, are silent, told by the saves and what they did`() {
        // Given
        val changed = DndEvent.DiseaseChanged(ActorId.PLAYER, Actor.Infection(SIGHT_ROT, 0, saved = 1, streak = 1))
        val expected = listOf<String?>(null, null)

        // When
        val actual = listOf(told(changed, HOLLIS_CHOSEN), told(DndEvent.TimePassed(1), HOLLIS_CHOSEN))

        // Then
        assertEquals(expected, actual)
    }
}
